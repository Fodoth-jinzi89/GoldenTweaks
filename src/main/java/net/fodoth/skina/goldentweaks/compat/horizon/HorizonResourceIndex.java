package net.fodoth.skina.goldentweaks.compat.horizon;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceMetadata;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;

/**
 * 把一个命名空间的包栈压成单层索引，对应 Horizon 的 {@code ResourceSource::layered}
 * 与 {@code read_winning_resource}。
 *
 * <p>原版每次查找都沿包栈逐层问 {@link PackResources#getResource}，每次列目录都让每一层重新
 * 枚举一遍自己的 zip 中央目录 —— 层数越多，这两件事的代价乘得越多。这里把「哪个路径归哪一层」
 * 算一次记住，之后直接落到那一层。</p>
 *
 * <p><b>只记层号，不记数据源。</b>索引里保存的是 {@code ResourceLocation} 与层下标，命中后再向
 * 那一层要 {@link IoSupplier}。{@code PackResources} 给出的数据源是闭包，会捕获 zip 表项或
 * {@code Path}；把它们长期留下等于让整套路径对象跟着索引常驻，代价远高于每次重新取一个
 * （那只是一次哈希查找）。</p>
 *
 * <p>索引挂在 {@code FallbackResourceManager} 实例上，随每轮重载一起换新，动态资源包重新生成后
 * 不会留下过期结果。缓存另设总量上限，超出后只算不存，速度仍与原版持平而不会更差。</p>
 */
public final class HorizonResourceIndex {

    /** 整个栈都没有这个路径（被过滤规则挡住时同样记这个值）。 */
    public static final int ABSENT = -2;

    /**
     * 单文件结果最多记住多少条。
     *
     * <p>刻意压得比较小：zip 包的单文件查找本身就是一次表项哈希，缓存省下的有限，
     * 而每条都要占一个映射节点外加一个常驻的 {@code ResourceLocation}。</p>
     */
    private static final int FILE_BUDGET = 1 << 14;

    /**
     * 目录结果最多记住多少个。
     *
     * <p>这才是真正值钱的一项 —— 命中一次就省掉「该命名空间每一层各扫一遍 zip 中央目录」，
     * 而 {@code FilePackResources} 的列目录是把整个中央目录从头走一遍。空目录同样计入上限：
     * 它们不占条目，但一样占一个缓存节点，任由其增长会堆出几十万个对象。</p>
     */
    private static final int DIRECTORY_BUDGET = 1 << 15;

    /** 小目录直接线性比较，超过这个规模才建查找表。 */
    private static final int LINEAR_SCAN_LIMIT = 24;

    private static final Dir EMPTY = new Dir(Map.of(), Map.of());

    private final PackType type;
    private final List<Layer> layers;

    private final Map<ResourceLocation, Integer> files = new ConcurrentHashMap<>();
    private final Map<String, Dir> directories = new ConcurrentHashMap<>();
    private final AtomicLong cachedDirectories = new AtomicLong();

    public HorizonResourceIndex(PackType type, List<Layer> layers) {
        this.type = type;
        this.layers = layers;
    }

    // =========================
    // 单文件
    // =========================

    /**
     * 单文件查找，索引里没有就现算一次。
     *
     * <p>扫描顺序与原版一致：从栈顶往下，第一个答得出的层就是胜者；若中途遇到把它过滤掉的层，
     * 查找就地结束，按「没有」记下。这里只做一次层栈探测，不枚举任何目录，
     * 所以不会把原本惰性的读取变成预读。</p>
     *
     * @return 资源；整个栈都没有时返回 {@code null}
     */
    public Resource getResource(ResourceLocation location) {
        Integer cached = this.files.get(location);
        if (cached == null) {
            cached = this.resolve(location);
            if (this.files.size() < FILE_BUDGET) {
                this.files.putIfAbsent(location, cached);
            }
        }

        int layer = cached;
        if (layer == ABSENT) {
            return null;
        }

        Layer winner = this.layers.get(layer);
        IoSupplier<InputStream> stream = winner.resources().getResource(this.type, location);
        if (stream == null) {
            // 同一轮重载内包内容不该变；真变了就丢掉这条重新算。
            this.files.remove(location);
            return null;
        }

        return new Resource(winner.resources(),
                this.withUnderlay(location, layer, stream),
                this.metadataFinder(location, layer));
    }

    /**
     * 只找胜者，一趟扫描，与原版一致 —— 冷路径不会比原版更慢。
     *
     * <p>underlay 不在这里算：绝大多数文件都读得出来，为了少数损坏文件先多扫一遍整个栈不划算，
     * 改成真正读取失败时再往下找。</p>
     */
    private int resolve(ResourceLocation location) {
        for (int i = this.layers.size() - 1; i >= 0; i--) {
            Layer layer = this.layers.get(i);
            if (layer.resources() != null
                    && layer.resources().getResource(this.type, location) != null) {
                return i;
            }
            if (layer.filtered(location)) {
                return ABSENT;
            }
        }
        return ABSENT;
    }

    /**
     * 高层读不出来时回退到它下面那一层，对应 Horizon 索引里的 {@code underlay}。
     *
     * <p>原版在这种情况把异常直接抛给调用方；这里先用被它盖住的层，全都失败才放弃。
     * 这段只有真正读取失败时才会执行，正常路径上没有任何额外开销。</p>
     */
    private IoSupplier<InputStream> withUnderlay(ResourceLocation location, int winner,
                                                 IoSupplier<InputStream> primary) {
        return () -> {
            try {
                return primary.get();
            } catch (IOException | RuntimeException first) {
                for (int i = winner - 1; i >= 0; i--) {
                    Layer layer = this.layers.get(i);
                    if (layer.resources() == null) {
                        continue;
                    }
                    IoSupplier<InputStream> standby = layer.resources().getResource(this.type, location);
                    if (standby == null) {
                        continue;
                    }
                    try {
                        return standby.get();
                    } catch (IOException | RuntimeException ignored) {
                        // 这一层也坏了，继续往下
                    }
                }
                throw first;
            }
        };
    }

    /**
     * 元数据查找，与原版 {@code createStackMetadataFinder} 一致：从栈顶往下找到第一个提供该
     * {@code .mcmeta} 的层，且不越过胜者层。
     */
    private IoSupplier<ResourceMetadata> metadataFinder(ResourceLocation location, int winner) {
        return () -> {
            ResourceLocation meta = metadataLocation(location);
            for (int i = this.layers.size() - 1; i >= winner; i--) {
                Layer layer = this.layers.get(i);
                if (layer.resources() != null) {
                    IoSupplier<InputStream> supplier = layer.resources().getResource(this.type, meta);
                    if (supplier != null) {
                        return parseMetadata(supplier);
                    }
                }
                if (layer.filtered(meta)) {
                    break;
                }
            }
            return ResourceMetadata.EMPTY;
        };
    }

    // =========================
    // 目录列表
    // =========================

    /**
     * 目录列表，同一个 {@code path} 只合并一次。
     *
     * <p>重载期间同一个目录会被贴图、模型、语言文件等监听器反复索要，而每次索要都要让每一层
     * 重新枚举一遍 zip。这里把「哪个路径归哪一层」按 path 缓存，调用方的过滤条件留到返回前再套。</p>
     *
     * <p>不能一次性枚举整个命名空间：{@code PathPackResources} 的 {@code FileUtil.decomposePath}
     * 对空字符串返回错误，只有具体目录才合法。</p>
     */
    public Map<ResourceLocation, Resource> listResources(String path, Predicate<ResourceLocation> filter) {
        Dir dir = this.directories.get(path);
        if (dir == null) {
            dir = this.build(path);
            if (this.cachedDirectories.get() < DIRECTORY_BUDGET) {
                this.cachedDirectories.incrementAndGet();
                this.directories.putIfAbsent(path, dir);
            }
        }
        return dir.isEmpty() ? new TreeMap<>() : this.materialize(dir, filter);
    }

    /**
     * 按层从低到高合并，同名由高层覆盖，于是留下的就是优先级最高的那个。
     *
     * <p>每进入新的一层，先把这一层过滤器命中的既有条目剔除，时机与原版
     * {@code listResources} 里的 {@code filterAll} 一致。</p>
     *
     * <p>枚举时只保留层号：回调给的数据源直接丢弃，避免它们捕获的 zip 表项或 {@code Path}
     * 跟着缓存一起常驻。</p>
     *
     * <p>元数据不在这里按调用方的过滤条件筛除 —— 合并结果要跨多次不同过滤条件的调用复用；
     * 「该文件的元数据算不算数」最终由 {@code metaLayerOf} 的层级比较决定，与原版等价。</p>
     */
    private Dir build(String path) {
        Map<ResourceLocation, Integer> fileMap = new HashMap<>();
        Map<ResourceLocation, Integer> metaMap = new HashMap<>();

        for (int i = 0; i < this.layers.size(); i++) {
            Layer layer = this.layers.get(i);
            if (layer.filter() != null) {
                fileMap.keySet().removeIf(layer::filtered);
                metaMap.keySet().removeIf(layer::filtered);
            }
            PackResources pack = layer.resources();
            if (pack == null) {
                continue;
            }
            int index = i;
            pack.listResources(this.type, layer.namespace(), path, (location, stream) -> {
                if (!staysInside(location.getPath())) {
                    return;
                }
                if (isMetadata(location)) {
                    metaMap.put(location, index);
                } else {
                    fileMap.put(location, index);
                }
            });
        }

        if (fileMap.isEmpty() && metaMap.isEmpty()) {
            return EMPTY;
        }
        return new Dir(fileMap, metaMap);
    }

    /**
     * 按调用方的过滤条件挑出条目，并现场向胜者层要一个数据源。
     *
     * <p>这里重新取 {@link IoSupplier} 而不复用建索引时的那一份：zip 包的取法只是一次表项查找，
     * 很便宜，而留着旧的那一份意味着整套路径对象要跟缓存活得一样久。</p>
     */
    private Map<ResourceLocation, Resource> materialize(Dir dir, Predicate<ResourceLocation> filter) {
        Map<ResourceLocation, Resource> out = new TreeMap<>();

        for (int i = 0; i < dir.files.length; i++) {
            ResourceLocation location = dir.files[i];
            if (!filter.test(location)) {
                continue;
            }
            int layer = dir.fileLayers[i];
            Layer winner = this.layers.get(layer);
            if (winner.resources() == null) {
                continue;
            }
            IoSupplier<InputStream> stream = winner.resources().getResource(this.type, location);
            if (stream == null) {
                continue;
            }
            out.put(location, new Resource(winner.resources(), stream,
                    this.metadataFor(dir, location, layer)));
        }

        return out;
    }

    /**
     * 目录里的元数据供应器。
     *
     * <p>与原版一致，要同时满足两点才会采用：元数据所在层不低于文件自身所在层；以及调用方的
     * 过滤条件接受该路径 —— 原版是用「去掉 {@code .mcmeta} 的路径」去测的，那正好等于文件的
     * 路径，而 {@link #materialize} 在调用本方法前已经筛过一次，所以这里不必重复。</p>
     *
     * <p>数据源保持惰性：大部分监听器根本不读元数据。</p>
     */
    private IoSupplier<ResourceMetadata> metadataFor(Dir dir, ResourceLocation location, int fileLayer) {
        int metaLayer = dir.metaLayerOf(location);
        if (metaLayer < fileLayer) {
            return ResourceMetadata.EMPTY_SUPPLIER;
        }
        Layer owner = this.layers.get(metaLayer);
        if (owner.resources() == null) {
            return ResourceMetadata.EMPTY_SUPPLIER;
        }
        return () -> {
            IoSupplier<InputStream> stream =
                    owner.resources().getResource(this.type, metadataLocation(location));
            return stream == null ? ResourceMetadata.EMPTY : parseMetadata(stream);
        };
    }

    public static boolean isMetadata(ResourceLocation location) {
        return location.getPath().endsWith(".mcmeta");
    }

    private static ResourceLocation metadataLocation(ResourceLocation location) {
        return location.withPath(location.getPath() + ".mcmeta");
    }

    private static ResourceMetadata parseMetadata(IoSupplier<InputStream> supplier) throws IOException {
        try (InputStream stream = supplier.get()) {
            return ResourceMetadata.fromJsonStream(stream);
        }
    }

    /**
     * 一个目录的合并结果，用并行数组保存而不是每个目录两个 {@code HashMap}。
     *
     * <p>绝大多数目录只有一两个条目，为它们各建两个哈希表，开销比条目本身还大得多。
     * 数组由构建时的映射一次性摊平而成，两者天然一一对应。</p>
     */
    private static final class Dir {

        final ResourceLocation[] files;
        final short[] fileLayers;
        final ResourceLocation[] metas;
        final short[] metaLayers;

        /** 目录很大时才建，键是 {@code .mcmeta} 的完整路径。小目录直接线性比较。 */
        private volatile Map<ResourceLocation, Integer> metaIndex;

        Dir(Map<ResourceLocation, Integer> fileMap, Map<ResourceLocation, Integer> metaMap) {
            this.files = new ResourceLocation[fileMap.size()];
            this.fileLayers = new short[fileMap.size()];
            int i = 0;
            for (Map.Entry<ResourceLocation, Integer> e : fileMap.entrySet()) {
                this.files[i] = e.getKey();
                this.fileLayers[i] = e.getValue().shortValue();
                i++;
            }

            this.metas = new ResourceLocation[metaMap.size()];
            this.metaLayers = new short[metaMap.size()];
            i = 0;
            for (Map.Entry<ResourceLocation, Integer> e : metaMap.entrySet()) {
                this.metas[i] = e.getKey();
                this.metaLayers[i] = e.getValue().shortValue();
                i++;
            }
        }

        boolean isEmpty() {
            return this.files.length == 0 && this.metas.length == 0;
        }

        /** 该文件的元数据所在层；没有则 -1。 */
        int metaLayerOf(ResourceLocation location) {
            if (this.metas.length == 0) {
                return -1;
            }
            if (this.metas.length <= LINEAR_SCAN_LIMIT) {
                for (int i = 0; i < this.metas.length; i++) {
                    if (isMetadataOf(this.metas[i], location)) {
                        return this.metaLayers[i];
                    }
                }
                return -1;
            }

            Map<ResourceLocation, Integer> index = this.metaIndex;
            if (index == null) {
                synchronized (this) {
                    if (this.metaIndex == null) {
                        Map<ResourceLocation, Integer> built = new HashMap<>(this.metas.length * 2);
                        for (int i = 0; i < this.metas.length; i++) {
                            built.put(this.metas[i], (int) this.metaLayers[i]);
                        }
                        this.metaIndex = built;
                    }
                    index = this.metaIndex;
                }
            }
            Integer layer = index.get(metadataLocation(location));
            return layer == null ? -1 : layer;
        }

        /** 不分配字符串地判断 {@code candidate} 是否是 {@code location} 的 {@code .mcmeta}。 */
        private static boolean isMetadataOf(ResourceLocation candidate, ResourceLocation location) {
            String text = candidate.getPath();
            String base = location.getPath();
            return candidate.getNamespace().equals(location.getNamespace())
                    && text.length() == base.length() + 7
                    && text.startsWith(base);
        }
    }

    /**
     * 一条包栈记录：这一层提供的资源、它的过滤规则、以及它服务的命名空间。
     *
     * <p>过滤规则沿用原版 {@code PackEntry.isFiltered} 的语义 —— 命中过滤的层即使自身没有
     * 该资源，也会让查找就地结束，而不是继续往低层找。</p>
     */
    public record Layer(PackResources resources, Predicate<ResourceLocation> filter, String namespace) {

        public boolean filtered(ResourceLocation location) {
            return this.filter != null && this.filter.test(location);
        }
    }

    /**
     * 路径是否可以被资源系统安全接受，对应 Horizon 的 {@code stays_inside}。
     *
     * <p>拒绝空段、{@code .} 与 {@code ..} 段、反斜杠、冒号与 NUL。资源 id 本身已由
     * {@link ResourceLocation} 约束过，这一步在建索引时再挡一次，不合法的名字直接不纳入索引，
     * 不必等读取方在运行时才发现。</p>
     */
    public static boolean staysInside(String path) {
        if (path == null || path.isEmpty()) {
            return false;
        }
        if (path.indexOf(':') >= 0 || path.indexOf('\0') >= 0 || path.indexOf('\\') >= 0) {
            return false;
        }
        int start = 0;
        while (true) {
            int slash = path.indexOf('/', start);
            String part = slash < 0 ? path.substring(start) : path.substring(start, slash);
            if (part.isEmpty() || part.equals(".") || part.equals("..")) {
                return false;
            }
            if (slash < 0) {
                return true;
            }
            start = slash + 1;
        }
    }
}
