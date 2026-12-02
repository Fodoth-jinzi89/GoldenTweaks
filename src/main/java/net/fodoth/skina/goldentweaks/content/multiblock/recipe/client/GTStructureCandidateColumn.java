package net.fodoth.skina.goldentweaks.content.multiblock.recipe.client;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The column of blocks a selected position accepts, drawn down the right edge of the scene.
 *
 * <p>Each entry is a real EMI {@link SlotWidget}, not an item rendered by hand: that is what gives
 * the column the same treatment as the material grid below the scene — the standard frame, tooltip
 * and R/U lookup. A hand-drawn icon would show the item but leave EMI unaware of it, so hovering
 * would produce nothing and a click would not reach the recipe.</p>
 *
 * <p>The first entry is pinned: it is always the shell, and it stays at the top while the ports
 * beneath it scroll. One wheel notch therefore moves the list by exactly one row instead of sliding
 * the shell away.</p>
 */
public class GTStructureCandidateColumn {

    /** Size of one row: an item icon plus a little breathing room. */
    private static final int ROW_HEIGHT = 18;

    /** Width of the column, item plus the scroll bar. */
    public static final int WIDTH = 20;

    private static final int BAR_X = WIDTH - 1;

    /** Minimum thumb height, so a long list still shows something grabbable. */
    private static final int BAR_MIN_THUMB = 6;

    /** How far the frame extends past the rows it holds; shared with the scene's own frame. */
    private static final int BOTTOM_EXTRA = GTStructurePreview.FRAME_EXTRA;

    /** One row of the list; also the pinned row at index 0. */
    private final List<PinnedSlot> slots = new ArrayList<>();

    private final int x;

    private final int y;

    private final int height;

    private List<ItemStack> stacks = List.of();

    private int scroll;

    /** Called with the block the player clicked; the page swaps that cell and redraws. */
    @Nullable
    private Consumer<Block> pickListener;

    /**
     * @param x      left edge, in page coordinates
     * @param y      top edge, in page coordinates
     * @param height how tall the column may grow, which is the scene's own height
     * @param holder the page's widget holder, which registers the slots with EMI
     */
    public GTStructureCandidateColumn(int x, int y, int height, WidgetHolder holder) {
        this.x = x;
        this.y = y;
        this.height = height;

        // The frame first: EMI paints widgets in insertion order, so it has to be behind the icons.
        holder.add(new Frame());
        for (int row = 0; row < visibleRows() + 1; row++) {
            PinnedSlot slot = holder.add(new PinnedSlot(
                    this.x + 1, this.y + row * ROW_HEIGHT + 1));
            // The whole grid sits in one well, as on the reaction pages.
            slot.drawBack(false);
            this.slots.add(slot);
        }
    }

    /** Registers what a left click on an entry should do. */
    public void onPick(Consumer<Block> listener) {
        this.pickListener = listener;
    }

    /** Points the column at a new position's candidates; also resets the scroll. */
    public void setCandidates(@Nullable List<ItemStack> candidates) {
        this.stacks = candidates == null ? List.of() : candidates;
        this.scroll = 0;
        applyContents();
    }

    /** The entries that scroll, i.e. everything except the pinned first row. */
    private List<ItemStack> scrollable() {
        return this.stacks.size() <= 1 ? List.of() : this.stacks.subList(1, this.stacks.size());
    }

    /** How many of the scrollable rows fit, after the pinned one takes its place. */
    private int visibleRows() {
        return Math.max(1, this.height / ROW_HEIGHT - 1);
    }

    /** Points every slot at the entry it should show under the current scroll. */
    private void applyContents() {
        List<ItemStack> scrollable = scrollable();
        for (int row = 0; row < this.slots.size(); row++) {
            ItemStack content;
            if (this.stacks.isEmpty()) {
                content = null;
            } else if (row == 0) {
                content = this.stacks.getFirst();
            } else {
                int index = this.scroll + row - 1;
                content = index < scrollable.size() ? scrollable.get(index) : null;
            }
            this.slots.get(row).setContent(content);
        }
    }

    /** Swallows clicks that land on the column, so they never reach the scene behind it. */
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        return !this.stacks.isEmpty() && getBounds().contains(mouseX, mouseY);
    }

    /** The column's area, or an empty one while nothing is selected. */
    public Bounds getBounds() {
        if (this.stacks.isEmpty()) {
            return new Bounds(0, 0, 0, 0);
        }
        return new Bounds(this.x, this.y, WIDTH, this.height + BOTTOM_EXTRA);
    }

    /**
     * Wheel handling for the column.
     *
     * @return whether the wheel was used, so the caller can stop the page from also scrolling
     */
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        int rows = visibleRows();
        int maxScroll = Math.max(0, scrollable().size() - rows);
        if (maxScroll <= 0 || !getBounds().contains((int) mouseX, (int) mouseY)) {
            return false;
        }
        int next = Math.clamp(this.scroll - (int) Math.signum(amount), 0, maxScroll);
        if (next == this.scroll) {
            return false;
        }
        this.scroll = next;
        applyContents();
        return true;
    }

    /**
     * One row: an EMI slot whose content the column points at.
     *
     * <p>{@code SlotWidget} reads its ingredient through {@code getStack()} for drawing, tooltips
     * and recipe lookups alike, so overriding that one method keeps every one of those paths
     * correct without touching EMI's internals.</p>
     */
    private final class PinnedSlot extends SlotWidget {

        private EmiIngredient content = EmiStack.EMPTY;

        @Nullable
        private ItemStack backing;

        private PinnedSlot(int x, int y) {
            super(EmiStack.EMPTY, x, y);
        }

        private void setContent(@Nullable ItemStack stack) {
            this.backing = stack;
            this.content = stack == null ? EmiStack.EMPTY : EmiStack.of(stack);
        }

        @Override
        public EmiIngredient getStack() {
            return this.content;
        }

        @Override
        public boolean mouseClicked(int mouseX, int mouseY, int button) {
            if (this.backing == null || button != 0 || !getBounds().contains(mouseX, mouseY)) {
                return super.mouseClicked(mouseX, mouseY, button);
            }
            if (GTStructureCandidateColumn.this.pickListener != null
                    && this.backing.getItem() instanceof BlockItem item) {
                GTStructureCandidateColumn.this.pickListener.accept(item.getBlock());
            }
            return true;
        }
    }

    /**
     * Lets the scroll mixin find the column through the widget list.
     *
     * <p>The column registers a frame and several slots with EMI rather than one widget, so there is
     * no single object to match on. This interface gives the frame a way to hand its column over
     * without the mixin needing to know the frame's type.</p>
     */
    public interface Holder {
        GTStructureCandidateColumn column();
    }

    /**
     * The well the slots sit in, plus the one-pixel bar on its right.
     *
     * <p>Drawn as a single widget behind the slots rather than per-slot frames: the column reads as
     * one list, matching the material grid's box.</p>
     */
    private final class Frame extends Widget implements Holder {

        @Override
        public GTStructureCandidateColumn column() {
            return GTStructureCandidateColumn.this;
        }

        /**
         * The frame's area, which is claimed whether or not there is anything to show.
         *
         * <p>The well is part of the page's layout, so it stays put: a box that appeared and
         * disappeared with each selection made the page jump. Only the contents change.</p>
         */
        @Override
        public Bounds getBounds() {
            return new Bounds(GTStructureCandidateColumn.this.x, GTStructureCandidateColumn.this.y,
                    WIDTH, GTStructureCandidateColumn.this.height + BOTTOM_EXTRA);
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            int left = GTStructureCandidateColumn.this.x;
            int top = GTStructureCandidateColumn.this.y;
            int right = left + WIDTH;
            int bottom = top + GTStructureCandidateColumn.this.height + BOTTOM_EXTRA;

            graphics.fill(left, top, right, bottom, GTChemicalReactionPagedGrid.FRAME_FILL_COLOUR);
            graphics.fill(left, top, right, top + 1, GTChemicalReactionPagedGrid.FRAME_BORDER_COLOUR);
            graphics.fill(left, bottom - 1, right, bottom, GTChemicalReactionPagedGrid.FRAME_BORDER_COLOUR);
            graphics.fill(left, top, left + 1, bottom, GTChemicalReactionPagedGrid.FRAME_BORDER_COLOUR);
            graphics.fill(right - 1, top, right, bottom, GTChemicalReactionPagedGrid.FRAME_BORDER_COLOUR);

            renderBar(graphics, left, top, bottom);
        }

        /**
         * The scroll indicator: a one-pixel track with a thumb sized to the visible fraction.
         *
         * <p>Deliberately not the framed bar the material grid uses; this is a hint at how much is
         * below, not a control the player is expected to aim at.</p>
         */
        private void renderBar(GuiGraphics graphics, int left, int top, int bottom) {
            int rows = visibleRows();
            List<ItemStack> scrollable = scrollable();
            if (scrollable.size() <= rows) {
                return;
            }
            int barX = left + BAR_X;
            int barHeight = bottom - top;
            graphics.fill(barX, top, barX + 1, bottom, GTChemicalReactionPagedGrid.TRACK_COLOUR);

            int thumb = Math.max(BAR_MIN_THUMB, barHeight * rows / scrollable.size());
            int travel = barHeight - thumb;
            int maxScroll = Math.max(1, scrollable.size() - rows);
            int thumbY = top + travel * GTStructureCandidateColumn.this.scroll / maxScroll;
            graphics.fill(barX, thumbY, barX + 1, thumbY + thumb,
                    GTChemicalReactionPagedGrid.MARKER_COLOUR);
        }
    }
}
