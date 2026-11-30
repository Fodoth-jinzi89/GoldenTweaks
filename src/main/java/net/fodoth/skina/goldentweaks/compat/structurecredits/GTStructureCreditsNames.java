package net.fodoth.skina.goldentweaks.compat.structurecredits;

import net.fodoth.skina.goldentweaks.GoldenTweaks;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * 结构名与作者名该显示成什么。
 *
 * <p>Structure Credits 自己把 {@code namespace:path} 拆成两段，各自按 {@code _} 分词、首字母
 * 大写后拼起来，从不查翻译。于是世界语言文件里本来就有名字的结构——{@code structure.minecraft.
 * village_plains} 是「平原村庄」——在提示里却显示成 {@code PlainsVillage}。</p>
 *
 * <p>这里优先取那座结构的本地化名；语言文件里没有的（多数模组结构就不写这一条）才退回原来的
 * 字面形式，这样既修好了有译名的，也不会让没译名的变差。</p>
 */
public final class GTStructureCreditsNames {

    /** 结构名的翻译键前缀，与游戏语言文件的惯例一致。 */
    private static final String STRUCTURE_KEY = "structure.";

    private GTStructureCreditsNames() {
    }

    /**
     * 结构的显示名：优先翻译，缺失时回退到按 {@code _} 分词的字面名。
     *
     * @param id 形如 {@code minecraft:village_plains}
     */
    public static String displayName(ResourceLocation id) {
        String key = STRUCTURE_KEY + id.getNamespace() + "." + id.getPath();
        Language language = Language.getInstance();
        if (language.has(key)) {
            return language.getOrDefault(key);
        }
        return capitaliseWords(id.getPath());
    }

    /**
     * 把名字包进方括号，整串同色。
     *
     * <p>先拼好再上色，所以括号和内容一定一致——分开着色正是原来看起来「不匹配」的原因。</p>
     */
    public static Component bracketed(String name, ChatFormatting colour) {
        MutableComponent text = Component.literal("[" + name + "]");
        return text.withStyle(colour);
    }

    /** 作者名：命名空间本身，缺失翻译时按 {@code _} 分词。 */
    public static String authorName(String raw) {
        String namespace = raw.substring(0, raw.indexOf(':'));
        String key = "structurecredits.author." + namespace;
        Language language = Language.getInstance();
        if (language.has(key)) {
            return language.getOrDefault(key);
        }
        return capitaliseWords(namespace);
    }

    /** 这个 id 是否形如 {@code namespace:path}；只有这种才拆得出结构与作者。 */
    public static boolean isQualified(String raw) {
        if (raw == null) {
            return false;
        }
        int colon = raw.indexOf(':');
        return colon > 0 && colon < raw.length() - 1;
    }

    /** 把 {@code village_plains} 变成 {@code Village Plains}。 */
    static String capitaliseWords(String path) {
        return Arrays.stream(path.split("_"))
                .filter(word -> !word.isEmpty())
                .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
                .collect(Collectors.joining(" "));
    }

    /**
     * 保存 Structure Credits 的配置。
     *
     * <p>它的配置对象来自 {@code carrasconlib}，那个类只在运行期存在，编译期引用会让整个
     * mod 无法构建。这里按名字取字段再调 {@code save()}，同一件事，只是不把依赖带进
     * 编译期。</p>
     *
     * <p>失败只记 debug：保存失败最多让「只提示一次」的记忆丢失，不值得打断提示流程。</p>
     */
    public static void saveConfig() {
        try {
            Class<?> client = Class.forName("com.eccarrascon.structurecredits.StructureCreditsClient");
            Object config = client.getField("CONFIG").get(null);
            config.getClass().getMethod("save").invoke(config);
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            GoldenTweaks.LOGGER.debug("[structurecredits] could not save config", unavailable);
        }
    }
}
