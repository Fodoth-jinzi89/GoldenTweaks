package net.fodoth.skina.goldentweaks.content.multiblock.recipe.client;

import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * A horizontal slider that picks which tier shape the structure page draws.
 *
 * <p>Only shown for a machine that has more than one tier. Drawn in the same two-tone grey the
 * material grid and the candidate column use, so it reads as part of the page rather than a control
 * dropped on top of it.</p>
 *
 * <p>It fills the strip to the right of the material grid: the label sits at the left of that space
 * and the track takes whatever is left, so the row of controls spans the page exactly. The width is
 * therefore a constructor argument rather than a constant.</p>
 *
 * <p>EMI does not deliver drag to widgets, so dragging is forwarded by
 * {@code GTChemicalReactionScrollMixin}, the same way the paged grid's scrollbar is. A click on the
 * track jumps, which is enough for a two-tier machine and keeps the control usable without dragging
 * at all.</p>
 */
public final class GTStructureTierSlider extends Widget {

    private static final int TRACK_HEIGHT = 9;

    private static final int BORDER = 1;

    /** Minimum thumb length, so a two-tier track still shows something grabbable. */
    private static final int MIN_THUMB = 8;

    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    /** Gap between the label and the track. */
    private static final int LABEL_GAP = 3;

    private final int x;

    private final int y;

    /** How much room this control may use, label included. */
    private final int width;

    /** The page this slider drives; it owns the model and the scene. */
    private final GTStructurePreview page;

    public GTStructureTierSlider(GTStructurePreview page, int x, int y, int width) {
        this.page = page;
        this.x = x;
        this.y = y;
        this.width = width;
    }

    /** Registers the slider itself; EMI paints widget groups in insertion order. */
    public static GTStructureTierSlider add(GTStructurePreview page, int x, int y, int width,
                                            WidgetHolder holder) {
        GTStructureTierSlider slider = new GTStructureTierSlider(page, x, y, width);
        holder.add(slider);
        return slider;
    }

    /** The label's own width, which is what the track is laid out after. */
    private int labelWidth() {
        return Minecraft.getInstance().font.width(label());
    }

    private Component label() {
        return Component.translatable("gui.goldentweaks.structure.tier", this.page.tier());
    }

    private int trackLeft() {
        return this.x + labelWidth() + LABEL_GAP;
    }

    private int trackWidth() {
        return Math.max(MIN_THUMB, this.width - labelWidth() - LABEL_GAP);
    }

    /** Vertically centred in the strip the material grid occupies. */
    private int trackTop() {
        return this.y + (GTStructurePreview.GRID_HEIGHT - TRACK_HEIGHT) / 2;
    }

    @Override
    public Bounds getBounds() {
        return new Bounds(this.x, this.y, this.width, GTStructurePreview.GRID_HEIGHT);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int left = trackLeft();
        int top = trackTop();
        int right = left + trackWidth();
        int bottom = top + TRACK_HEIGHT;

        // Track: a dark well inside a light border, matching the grids' framing.
        graphics.fill(left, top, right, bottom, GTChemicalReactionPagedGrid.TRACK_BORDER_COLOUR);
        graphics.fill(left + BORDER, top + BORDER, right - BORDER, bottom - BORDER,
                GTChemicalReactionPagedGrid.TRACK_COLOUR);

        int innerLeft = left + BORDER;
        int innerWidth = trackWidth() - BORDER * 2;
        int thumb = Math.max(MIN_THUMB, innerWidth / Math.max(1, this.page.tierCount()));
        int travel = innerWidth - thumb;
        int steps = Math.max(1, this.page.tierCount() - 1);
        int offset = Math.round(travel * (this.page.tier() - 1) / (float) steps);

        graphics.fill(innerLeft + offset, top + BORDER + 1,
                innerLeft + offset + thumb, bottom - BORDER - 1,
                GTChemicalReactionPagedGrid.MARKER_COLOUR);

        // "等级：x", white with a drop shadow, vertically centred against the track.
        Component text = label();
        int textY = top + (TRACK_HEIGHT - 8) / 2;
        graphics.drawString(Minecraft.getInstance().font, text, this.x, textY, TEXT_COLOUR, true);
    }

    @Override
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0 || !getBounds().contains(mouseX, mouseY)) {
            return false;
        }
        return pickAt(mouseX);
    }

    /**
     * Moves the tier to wherever the pointer is horizontally.
     *
     * <p>Called on click and, through the mixin, on drag. Returns whether the tier changed, so the
     * mixin only consumes the drag it actually used.</p>
     */
    public boolean pickAt(int mouseX) {
        if (this.page.tierCount() <= 1) {
            return false;
        }
        int innerLeft = trackLeft() + BORDER;
        int innerWidth = Math.max(1, trackWidth() - BORDER * 2);
        double progress = (mouseX - innerLeft) / (double) innerWidth;
        int steps = this.page.tierCount() - 1;
        int tier = 1 + (int) Math.round(Math.clamp(progress, 0.0, 1.0) * steps);
        return this.page.setTier(tier);
    }
}
