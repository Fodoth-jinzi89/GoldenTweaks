package net.fodoth.skina.goldentweaks.content.multiblock.recipe.client;

import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The frame around the 3D preview pane.
 *
 * <p>Drawn here rather than by the scene so that it sits at exactly the same weight and colour as
 * the wells beside and below it: the candidate column and the material grid both frame themselves
 * with {@link GTChemicalReactionPagedGrid}'s two-tone border, and the preview was the one pane on
 * the page without one.</p>
 *
 * <p>It registers before the scene widget, so it paints underneath rather than over the model.</p>
 */
public final class GTStructurePaneFrame extends Widget {

    private final int x;

    private final int y;

    private final int width;

    private final int height;

    public GTStructurePaneFrame(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public static void add(int x, int y, int width, int height, WidgetHolder holder) {
        holder.add(new GTStructurePaneFrame(x, y, width, height));
    }

    @Override
    public Bounds getBounds() {
        return new Bounds(this.x, this.y, this.width, this.height);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int left = this.x;
        int top = this.y;
        int right = left + this.width;
        int bottom = top + this.height;

        // Same two-tone as the material grid's well: a light fill inside a dark one-pixel border.
        graphics.fill(left, top, right, bottom, GTChemicalReactionPagedGrid.FRAME_FILL_COLOUR);
        graphics.fill(left, top, right, top + 1, GTChemicalReactionPagedGrid.FRAME_BORDER_COLOUR);
        graphics.fill(left, bottom - 1, right, bottom, GTChemicalReactionPagedGrid.FRAME_BORDER_COLOUR);
        graphics.fill(left, top, left + 1, bottom, GTChemicalReactionPagedGrid.FRAME_BORDER_COLOUR);
        graphics.fill(right - 1, top, right, bottom, GTChemicalReactionPagedGrid.FRAME_BORDER_COLOUR);
    }
}
