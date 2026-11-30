package net.fodoth.skina.goldentweaks.mixin.fix.thaumcraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * 「注魔」JEI/EMI 页面：
 * 1) 结果物品（输出槽）向右下各移 1 像素；
 * 2) 「不稳定度」文字上移 10 像素；
 * 3) 注魔基座右移 2 像素。
 * JEI 与 EMI 共用 Thaumcraft 的 JEI 配方分类渲染，改这里两边同时生效。
 *
 * <p>要素的排布不在这里处理。Thaumcraft 0.3.0-port.281 起改用
 * {@code JeiCategoryDrawing.addAspectSlots} 把要素注册成 JEI 原生槽位，绘制和悬浮提示
 * 都交给 JEI 自己完成；原先对 {@code drawAspects} / {@code addAspectTooltip} 的注入
 * 已经没有调用点可挂，留着会在注入检查时抛 {@code InjectionError}，把整个
 * {@code ThaumcraftJeiPlugin} 的注册带崩，神秘时代所有 JEI 分类随之消失。</p>
 *
 * <p>四条注入都设了 {@code require = 0}。它们只是像素级的微调，目标随上游版本变化是常事；
 * 一旦哪个目标不见了，跳过这一条只让那处微调失效，不该把整个配方插件拖下水——这正是
 * 0.3.0-port.281 上踩过的坑（{@code drawCenteredString} 被换成 {@code drawString}，
 * 一条注入失败导致所有神秘时代分类消失）。</p>
 */
@Mixin(targets = "thaumcraft.integration.jei.InfusionRecipeCategory", remap = false)
public abstract class InfusionRecipeCategoryMixin {

    @ModifyArg(
            method = "draw",
            at = @At(
                    value = "INVOKE",
                    target = "Lthaumcraft/integration/jei/JeiCategoryDrawing;drawInfusionAltarBody(Lnet/minecraft/client/gui/GuiGraphics;II)V"
            ),
            index = 1,
            require = 0
    )
    private int gt$moveInfusionMatrixRight(int x) {
        return x + 2;
    }

    @ModifyArg(
            method = "setRecipe",
            at = @At(
                    value = "INVOKE",
                    target = "Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;addOutputSlot(II)Lmezz/jei/api/gui/builder/IRecipeSlotBuilder;"
            ),
            index = 0,
            require = 0
    )
    private int gt$outputRight(int x) {
        return x + 1;
    }

    @ModifyArg(
            method = "setRecipe",
            at = @At(
                    value = "INVOKE",
                    target = "Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;addOutputSlot(II)Lmezz/jei/api/gui/builder/IRecipeSlotBuilder;"
            ),
            index = 1,
            require = 0
    )
    private int gt$outputDown(int y) {
        return y + 1;
    }

    /**
     * 「不稳定度」文字上移 10 像素。
     *
     * <p>0.3.0-port.281 起这一行改由 {@code GuiGraphics.drawString} 绘制（原来是
     * {@code drawCenteredString}）。同一方法里 {@code drawString} 有三处——不稳定度、经验、
     * 研究——用 {@code ordinal = 0} 只改第一处。</p>
     */
    @ModifyArg(
            method = "draw",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)I",
                    ordinal = 0
            ),
            index = 3,
            require = 0
    )
    private int gt$instabilityUp(int y) {
        return y - 10;
    }
}
