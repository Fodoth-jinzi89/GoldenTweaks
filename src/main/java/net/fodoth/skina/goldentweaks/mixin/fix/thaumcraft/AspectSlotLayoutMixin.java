package net.fodoth.skina.goldentweaks.mixin.fix.thaumcraft;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import net.fodoth.skina.goldentweaks.compat.thaumcraft.GTAspectSlotCarousel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.integration.jei.JeiAspect;

import java.util.List;

/**
 * 配方页面上要素的分行排布，两种版式：
 *
 * <ul>
 *   <li><b>坩埚</b>：3 / 3 / 2 三行，格子 20 像素，整块落在坩埚图形中间——与魔导手册里
 *       「坩埚炼金」页的排布一致（见 {@code ThaumonomiconAspectCosts.crucible}）。</li>
 *   <li><b>奥术 / 注魔</b>：每行 7 个，行内按可用宽度居中。</li>
 * </ul>
 *
 * <p>Thaumcraft 0.3.0-port.281 起，要素不再由分类自己画：{@code addAspectSlots} 把每个要素注册
 * 成 JEI 原生槽位，绘制、数量角标和悬浮提示都交给 JEI。原方法只排一行，要素一多就超出页面。
 * 这里接管排布，槽位本身仍是 JEI 的，所以悬浮提示、点击跳转、R/U 全都照旧。</p>
 *
 * <p>两种版式靠调用方传入的 {@code y} 区分：坩埚是 {@link #CRUCIBLE_Y}（页面高 182，要素区顶边
 * 140），奥术 142、注魔 192。这几个数字来自三个分类自己的 {@code setRecipe}，改动时一并复核。</p>
 */
@Mixin(targets = "thaumcraft.integration.jei.JeiCategoryDrawing", remap = false)
public abstract class AspectSlotLayoutMixin {

    /** 图标的格子宽，与 Thaumcraft 自己的 {@code ASPECT_SIZE} 相同。 */
    @Unique
    private static final int ASPECT_SIZE = 18;
    /** 奥术 / 注魔每行几个。 */
    @Unique
    private static final int ROW_CAP = 7;
    /** 行间距：图标高 + 1。 */
    @Unique
    private static final int ROW_GAP = 19;

    /** 坩埚每行几个；与魔导手册页相同。 */
    @Unique
    private static final int CRUCIBLE_COLUMNS = 3;
    /** 坩埚每页几个（3 + 3 + 2）。 */
    @Unique
    private static final int CRUCIBLE_PER_PAGE = 8;
    /** 坩埚格子步距；魔导手册页用 20，比 18 的图标略松，三行加起来正好铺满坩埚图形。 */
    @Unique
    private static final int CRUCIBLE_STEP = 20;
    /** 坩埚要素区顶边：{@code CrucibleRecipeCategory.setRecipe} 传给这里的那一个 y。 */
    @Unique
    private static final int CRUCIBLE_Y = 140;
    /** 坩埚要素整块在原行基础上上移的像素数（相对区间 50~70，按实测收进坩埚图形）。 */
    @Unique
    private static final int CRUCIBLE_SHIFT_UP = 60;

    /**
     * 接管 {@code addAspectSlots(builder, aspects, x, y, width)}。
     *
     * <p>{@code x..x+width} 是可用宽度，{@code y} 是原本那一行的顶边。</p>
     */
    @Inject(method = "addAspectSlots", at = @At("HEAD"), cancellable = true, require = 0)
    private static void gt$layoutAspectRows(IRecipeLayoutBuilder builder, AspectList aspects,
                                            int x, int y, int width, CallbackInfo ci) {
        ci.cancel();
        if (builder == null || aspects == null || aspects.isEmpty()) {
            return;
        }
        List<Aspect> list = aspects.sortedByTag();
        if (list.isEmpty()) {
            return;
        }
        if (y == CRUCIBLE_Y) {
            gt$layoutCrucible(builder, aspects, list, x, y, width);
        } else {
            gt$layoutRows(builder, aspects, list, x, y, width);
        }
    }

    /**
     * 内容的身份：由要素种类和数量决定。
     *
     * <p>轮播游标按它分桶。两个不同的配方即使行数相同，也不该共用同一个计时器。</p>
     */
    @Unique
    private static String gt$contentKey(List<Aspect> list) {
        StringBuilder key = new StringBuilder(Integer.toString(list.size()));
        for (Aspect aspect : list) {
            key.append('|').append(aspect.getTag());
        }
        return Integer.toHexString(key.toString().hashCode());
    }

    /**
     * 坩埚：3 / 3 / 2 三行，整块落在坩埚图形中间。
     *
     * <p>三行共 {@code 2 * CRUCIBLE_STEP} 高，整块垂直居中于原行后再上移
     * {@link #CRUCIBLE_SHIFT_UP}。末行不满 3 个时右移半个步距居中——与魔导手册页的末行处理
     * 一致，否则末行会贴左边，看上去像掉了对齐。</p>
     *
     * <p>所有页的槽位都在这里一次性注册：每页版式相同，所以各页的坐标彼此重叠，只有页号不同。
     * 之所以不能只注册当前页——注册只发生一次，那样翻页永远不会发生；也不能按行滚动，3 / 3 / 2
     * 的版式下三行已经占满图形，按行滚会把相邻两页的行混在一起显示。渲染时由
     * {@link GTAspectSlotCarousel#visible} 按页号筛选，同一时刻只有一页可见。</p>
     */
    @Unique
    private static void gt$layoutCrucible(IRecipeLayoutBuilder builder, AspectList aspects,
                                          List<Aspect> list, int x, int y, int width) {
        String key = gt$contentKey(list);
        int pages = (list.size() + CRUCIBLE_PER_PAGE - 1) / CRUCIBLE_PER_PAGE;
        int blockWidth = (CRUCIBLE_COLUMNS - 1) * CRUCIBLE_STEP + ASPECT_SIZE;
        int originX = x + Math.max(0, (width - blockWidth) / 2);

        for (int page = 0; page < pages; page++) {
            int start = page * CRUCIBLE_PER_PAGE;
            int end = Math.min(start + CRUCIBLE_PER_PAGE, list.size());
            int count = end - start;

            int rows = (count + CRUCIBLE_COLUMNS - 1) / CRUCIBLE_COLUMNS;
            int lastRow = rows - 1;
            int lastRowCount = count - lastRow * CRUCIBLE_COLUMNS;
            int nudge = (CRUCIBLE_COLUMNS - lastRowCount) * CRUCIBLE_STEP / 2;

            int originY = y - CRUCIBLE_SHIFT_UP - (rows - 1) * CRUCIBLE_STEP / 2;

            for (int index = 0; index < count; index++) {
                int row = index / CRUCIBLE_COLUMNS;
                int column = index % CRUCIBLE_COLUMNS;
                boolean onLastRow = row == lastRow && lastRowCount < CRUCIBLE_COLUMNS;
                int slotX = originX + column * CRUCIBLE_STEP + (onLastRow ? nudge : 0);
                int slotY = originY + row * CRUCIBLE_STEP;
                gt$addSlot(builder, aspects, list.get(start + index),
                        GTAspectSlotCarousel.pageSlot(key, page, pages), slotX, slotY);
            }
        }
    }

    /**
     * 奥术 / 注魔：每行 {@link #ROW_CAP} 个，行内按可用宽度居中。
     *
     * <p>所有行共用一个间距，取各行中较紧的那个。只有一格的行不参与，否则它会算出 0，
     * 把整块挤到最左。</p>
     */
    @Unique
    private static void gt$layoutRows(IRecipeLayoutBuilder builder, AspectList aspects,
                                      List<Aspect> list, int x, int y, int width) {
        String key = gt$contentKey(list);
        int rows = (list.size() + ROW_CAP - 1) / ROW_CAP;
        int step = gt$step(list, width);

        for (int row = 0; row < rows; row++) {
            int start = row * ROW_CAP;
            int end = Math.min(start + ROW_CAP, list.size());
            int count = end - start;
            int totalWidth = ASPECT_SIZE + step * (count - 1);
            int rowX = x + Math.max(0, (width - totalWidth) / 2);
            int rowY = y + (row * 2 - (rows - 1)) * ROW_GAP / 2;

            for (int i = 0; i < count; i++) {
                gt$addSlot(builder, aspects, list.get(start + i),
                        GTAspectSlotCarousel.rowSlot(key, row, rows),
                        rowX + i * step, rowY);
            }
        }
    }

    /**
     * 注册一个要素槽位。
     *
     * <p>槽位名带上「模式 + 内容身份 + 序号」，渲染层据此判断此刻可不可见。名字跟着槽位走，
     * 不会被别的配方页覆盖，这也是这里不另建一张表的原因。</p>
     */
    @Unique
    private static void gt$addSlot(IRecipeLayoutBuilder builder, AspectList aspects, Aspect aspect,
                                   String slotName, int slotX, int slotY) {
        // +1 是图标在格子里的内边距，与 Thaumcraft 原实现一致。
        IRecipeSlotBuilder slot = builder.addInputSlot(slotX + 1, slotY + 1);
        slot.addIngredient(JeiAspect.TYPE, new JeiAspect(aspect));
        slot.setOverlay(new AmountOverlay(aspects.amount(aspect)), 0, 0);
        slot.setSlotName(slotName);
    }

    /** 各行共用的图标间距，13..24 之间；没有多要素行时为 0。 */
    @Unique
    private static int gt$step(List<Aspect> list, int width) {
        int step = Integer.MAX_VALUE;
        for (int start = 0; start < list.size(); start += ROW_CAP) {
            int count = Math.min(ROW_CAP, list.size() - start);
            if (count <= 1) {
                continue;
            }
            step = Math.min(step, Math.max(13, Math.min(24, (width - ASPECT_SIZE) / (count - 1))));
        }
        return step == Integer.MAX_VALUE ? 0 : step;
    }

    /**
     * 数量角标：格子右下角的一小串数字。
     *
     * <p>原版那个是包私有的内部类，取不到，这里按它一模一样的方式重画：16×16 的槽位尺寸、
     * 从 (x+17, y+11) 起、0.75 倍缩放、右对齐并带阴影。</p>
     *
     * <p>不用 Thaumcraft 的 {@code drawCount}：它按自己的基线绘制，位置比槽位右下角更靠外，
     * 悬浮时那串数字会盖在提示框上面。这里与槽位同尺寸并内缩，始终裁在格子里。</p>
     */
    private record AmountOverlay(int amount) implements IDrawable {

        @Override
        public int getWidth() {
            return 16;
        }

        @Override
        public int getHeight() {
            return 16;
        }

        @Override
        public void draw(GuiGraphics graphics, int xOffset, int yOffset) {
            Font font = Minecraft.getInstance().font;
            String text = Integer.toString(this.amount);
            graphics.pose().pushPose();
            graphics.pose().translate(xOffset + 17, yOffset + 11, 0.0F);
            graphics.pose().scale(0.75F, 0.75F, 1.0F);
            graphics.drawString(font, text, -font.width(text), 0, 0xFFFFFF, true);
            graphics.pose().popPose();
        }
    }
}
