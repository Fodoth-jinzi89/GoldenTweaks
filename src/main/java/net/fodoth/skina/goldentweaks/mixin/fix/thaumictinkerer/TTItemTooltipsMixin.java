package net.fodoth.skina.goldentweaks.mixin.fix.thaumictinkerer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import thaumic.tinkerer.common.item.TTItemTooltips;

import java.util.List;

/**
 * 修 Thaumic Tinkerer 的用法提示在取 tooltip 时崩溃。
 *
 * <p>原实现判断「要不要展开说明」用的是
 * {@code TooltipFlag.shouldDisplayAllInformation()}。这个方法不是原版的，而是 NeoForge 的
 * {@code TooltipFlagExtension} 与 Fabric API 的 {@code FabricTooltipType} 各自补上的默认方法。
 * 两者同时在场时，{@code TooltipFlag$Default} 继承到两个同签名、同为 default 的实现，JVM 判定为
 * 冲突，一调就抛</p>
 *
 * <pre>
 * IncompatibleClassChangeError: Conflicting default methods:
 *   net/neoforged/neoforge/common/extensions/TooltipFlagExtension.shouldDisplayAllInformation
 *   net/fabricmc/fabric/api/item/v1/FabricTooltipType.shouldDisplayAllInformation
 * </pre>
 *
 * <p>它平时不发作，因为只有少数物品会在 tooltip 里调它；但任何遍历全部创造物品并取 tooltip 的
 * 界面都会踩到——FTB 的智能过滤器新建条目时正是这样，于是「选物品」一按就崩。</p>
 *
 * <p>这里接管 {@code usage}，改用原版自带的两个判断：按住 Shift，或当前处于高级提示模式。
 * 语义与原意一致——两者都表示「玩家想看完整信息」。</p>
 */
@Mixin(value = TTItemTooltips.class, remap = false)
public abstract class TTItemTooltipsMixin {

    /**
     * 接管 {@code usage(List<Component>, TooltipFlag, String...)}。
     *
     * <p>原方法在两个条件任一成立时，把每条翻译键以灰色加进 tooltip；否则追加一行深灰色的
     * 「按住 Shift」。这里逐条照搬，只把那个会崩的调用换掉。</p>
     */
    @Inject(method = "usage", at = @At("HEAD"), cancellable = true, require = 0)
    private static void gt$usageWithoutConflictingDefault(List<Component> tooltip, TooltipFlag flag,
                                                          String[] keys, CallbackInfo ci) {
        ci.cancel();
        if (tooltip == null || flag == null || keys == null) {
            return;
        }
        if (flag.hasShiftDown() || flag.isAdvanced()) {
            for (String key : keys) {
                tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
            }
            return;
        }
        tooltip.add(Component.translatable("tooltip.thaumic_tinkerer.hold_shift")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
