package net.fodoth.skina.goldentweaks.mixin.horizon;

import net.fodoth.skina.goldentweaks.compat.horizon.HorizonResourceIndex;
import net.fodoth.skina.goldentweaks.config.GoldenTweaksClientConfig;
import net.fodoth.skina.goldentweaks.util.GTState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.FallbackResourceManager;
import net.minecraft.server.packs.resources.Resource;
import net.neoforged.fml.loading.FMLEnvironment;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * 让 {@code FallbackResourceManager} 走扁平索引，对应 Horizon 的 {@code ResourceSource::layered}。
 *
 * <p>原版 {@code getResource} 从栈顶逐层问下来，{@code listResources} 让每一层重新枚举一遍自己的
 * zip 中央目录。这个管理器按命名空间拆分，所以一次列目录的代价是「该命名空间的层数 × 每包全量
 * 枚举」，而重载期间同一个目录会被贴图、模型、语言文件等监听器反复索要。这里把结果算一次记住。</p>
 *
 * <p>层栈通过 {@code pushInternal} 的入参收集 —— {@code PackEntry} 是包内私有类型，直接读
 * {@code fallbacks} 在编译期拿不到，而 {@code pushInternal} 的参数全是公开类型。</p>
 */
@Mixin(FallbackResourceManager.class)
public abstract class FallbackResourceManagerIndexMixin {

    @Shadow
    @Final
    private PackType type;

    @Shadow
    @Final
    private String namespace;

    /** 入栈顺序即优先级顺序，低到高。构造完成后只读。 */
    @Unique
    private volatile List<HorizonResourceIndex.Layer> gt$layers;

    /** 资源重载走线程池，多个 worker 会同时查这里，必须确保发布可见。 */
    @Unique
    private volatile HorizonResourceIndex gt$index;

    @Unique
    private volatile int gt$indexedLayers = -1;

    /**
     * 是否接管。
     *
     * <p>只有拿到确定答案时才缓存。配置在模组加载期还读不到，若把那一刻的
     * {@code false} 记死，一个早被查询过的管理器就会永久停在原版路径上。</p>
     */
    @Unique
    private volatile boolean gt$enabled;

    @Unique
    private volatile boolean gt$enabledResolved;

    @Unique
    private boolean gt$isEnabled() {
        if (this.gt$enabledResolved) {
            return this.gt$enabled;
        }
        if (!GTState.isReady()) {
            return false;
        }
        boolean enabled = FMLEnvironment.dist.isClient()
                && GoldenTweaksClientConfig.isHorizonResourceLoadingEnabled();
        this.gt$enabled = enabled;
        this.gt$enabledResolved = true;
        return enabled;
    }

    /**
     * 收集一层。{@code pushInternal} 只在 {@code MultiPackResourceManager} 构造期间被调用，
     * 那时还没有任何 worker 线程在读这个管理器，因此不需要额外同步。
     */
    @Inject(method = "pushInternal", at = @At("TAIL"))
    private void gt$collectLayer(String name, PackResources resources,
                                 Predicate<ResourceLocation> filter, CallbackInfo ci) {
        List<HorizonResourceIndex.Layer> layers = this.gt$layers;
        if (layers == null) {
            layers = new ArrayList<>();
        } else {
            layers = new ArrayList<>(layers);
        }
        layers.add(new HorizonResourceIndex.Layer(resources, filter, this.namespace));
        this.gt$layers = layers;
    }

    /**
     * 取索引；层数变了就换一个新的。
     *
     * <p>索引本身惰性填充，换一个新的空壳没有代价。层栈在构造完成后不再变化，
     * 所以这里只在首次访问或新的一轮入栈时进入同步块。</p>
     */
    @Unique
    private HorizonResourceIndex gt$index() {
        List<HorizonResourceIndex.Layer> layers = this.gt$layers;
        int count = layers == null ? 0 : layers.size();

        HorizonResourceIndex index = this.gt$index;
        if (index != null && this.gt$indexedLayers == count) {
            return index;
        }

        synchronized (this) {
            if (this.gt$index == null || this.gt$indexedLayers != count) {
                List<HorizonResourceIndex.Layer> snapshot =
                        layers == null ? List.of() : List.copyOf(layers);
                this.gt$index = new HorizonResourceIndex(this.type, snapshot);
                this.gt$indexedLayers = count;
            }
            return this.gt$index;
        }
    }

    @Inject(
            method = "getResource",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void gt$flatGetResource(ResourceLocation location,
                                    CallbackInfoReturnable<Optional<Resource>> cir) {
        if (!this.gt$isEnabled()) {
            return;
        }
        cir.setReturnValue(Optional.ofNullable(this.gt$index().getResource(location)));
    }

    @Inject(
            method = "listResources",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void gt$flatListResources(String path, Predicate<ResourceLocation> filter,
                                      CallbackInfoReturnable<Map<ResourceLocation, Resource>> cir) {
        if (!this.gt$isEnabled()) {
            return;
        }
        // 空路径会让 PathPackResources 的 decomposePath 报错，原版同样不支持
        if (path == null || path.isEmpty()) {
            return;
        }
        cir.setReturnValue(this.gt$index().listResources(path, filter));
    }
}
