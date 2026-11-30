package net.fodoth.skina.goldentweaks.compat.emi;

import dev.emi.emi.data.EmiAlias;
import dev.emi.emi.registry.EmiStackList;

import java.util.ArrayList;
import java.util.List;

/**
 * 清掉 EMI 别名表里的 null 项。
 *
 * <p>EMI 的 {@code EmiSearch.bake()} 会直接遍历 {@link EmiStackList#registryAliases} 并调用
 * {@code alias.text()}，但没有判空。只要有模组往别名表里留下一个 null（某个 stack 解析失败的
 * 别名就会这样），整轮重载就以</p>
 *
 * <pre>
 * NullPointerException: Cannot invoke "EmiAlias$Baked.text()" because "alias" is null
 *     at dev.emi.emi.search.EmiSearch.bake
 * </pre>
 *
 * <p>崩在 {@code Critical error occured during reload} 上，搜索索引整个没建起来。别名只是搜索用的
 * 捷径，少一条不影响正确性，所以这里把 null 摘掉比让它中断整轮重载划算。</p>
 */
public final class GTAliasSanitiser {

    private GTAliasSanitiser() {
    }

    /**
     * 原地移除 null 项，返回是否改动过。
     *
     * <p>原地改而不是换成新列表：{@code registryAliases} 是 public 静态字段，别的模组可能已经
     * 拿著同一个列表的引用，换掉会让它们看到旧内容。</p>
     */
    public static boolean removeNulls() {
        List<EmiAlias.Baked> aliases = EmiStackList.registryAliases;
        if (aliases == null) {
            return false;
        }
        // 先扫一遍：绝大多数情况下没有 null，避免每次重载都复制一份列表。
        boolean hasNull = false;
        for (EmiAlias.Baked alias : aliases) {
            if (alias == null) {
                hasNull = true;
                break;
            }
        }
        if (!hasNull) {
            return false;
        }
        List<EmiAlias.Baked> clean = new ArrayList<>(aliases.size());
        for (EmiAlias.Baked alias : aliases) {
            if (alias != null) {
                clean.add(alias);
            }
        }
        aliases.clear();
        aliases.addAll(clean);
        return true;
    }
}
