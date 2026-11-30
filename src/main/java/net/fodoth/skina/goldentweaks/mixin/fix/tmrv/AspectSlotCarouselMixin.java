package net.fodoth.skina.goldentweaks.mixin.fix.tmrv;

import dev.nolij.toomanyrecipeviewers.impl.jei.api.gui.ingredient.TMRVSlotWidget;
import net.fodoth.skina.goldentweaks.compat.thaumcraft.GTAspectSlotCarousel;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 让要素槽位按轮播窗口显示。
 *
 * <p>槽位在配方页构建时定位一次，之后没法移动；但它的可见性可以逐帧改。这里在每帧渲染前读
 * 槽位名（由 {@code AspectSlotLayoutMixin} 写成 {@code gt$aspect/行/总行数}），不在当前
 * 窗口内的行就地隐藏。</p>
 *
 * <p>隐藏用 {@code setVisible(false)} 而不是直接跳过绘制：TMRV 的 {@code getBounds} 在不可见时
 * 返回 {@code Bounds.EMPTY}，于是鼠标命中、悬浮提示、点击跳转也一并失效——这正是“这一行此刻
 * 不存在”该有的效果。</p>
 *
 * <p>不加 {@code require}：Thaumcraft 或 TMRV 改了这个方法名时，注入落空只意味着轮播退化成
 * 静态分行，功能还在。让它悄悄跳过，比连带崩掉整个配方页要好。</p>
 */
@Mixin(value = TMRVSlotWidget.class, remap = false)
public abstract class AspectSlotCarouselMixin {

    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void gt$carouselVisibility(GuiGraphics graphics, int mouseX, int mouseY,
                                       float delta, CallbackInfo ci) {
        TMRVSlotWidget self = (TMRVSlotWidget) (Object) this;
        // 名字里编了模式与序号，判断逻辑全部在组件里：坩埚按页、注魔与奥术按行窗口。
        // 不是本模组标记的槽位会原样返回 true，不会被误隐藏。
        self.setVisible(GTAspectSlotCarousel.visible(self.getSlotName().orElse(null)));
    }
}
