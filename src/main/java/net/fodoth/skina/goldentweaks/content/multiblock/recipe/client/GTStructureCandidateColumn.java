package net.fodoth.skina.goldentweaks.content.multiblock.recipe.client;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.fodoth.skina.goldentweaks.content.multiblock.common.GTPortFamily;
import net.fodoth.skina.goldentweaks.content.multiblock.common.GTPortPlaceholderBlock;
import net.fodoth.skina.goldentweaks.content.multiblock.common.GTMultiblockBlocks;
import net.fodoth.skina.goldentweaks.content.multiblock.port.GTPortBlock;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The block picker beside the structure scene, in two levels.
 *
 * <p>One wall cell accepts a whole family of parts — a casing, or any hatch — and there are over a
 * hundred real parts across six kinds, two directions and fifteen tiers. Listing them all in one
 * column would be unreadable, so the first level names the families and the second names the real
 * ports inside whichever family was chosen.</p>
 *
 * <p>The second level is drawn over the scene. There is no room for three more columns beside the
 * first, and the scene is the one thing a player is not reading while choosing a part. It is
 * registered after the scene so it paints on top, and the scroll mixin asks it before the scene —
 * otherwise the scene's zoom would swallow the wheel.</p>
 *
 * <p>Every entry is a real EMI {@link SlotWidget}: that is what gives the picker the standard frame,
 * tooltip and R/U lookup. A hand-drawn icon would show the item but leave EMI unaware of it, so
 * hovering would do nothing and a click would never reach the page.</p>
 */
public class GTStructureCandidateColumn {

    /** Size of one row: an item icon plus a little breathing room. */
    private static final int ROW_HEIGHT = 18;

    /** Width of the first level, item plus the scroll bar. */
    public static final int WIDTH = 20;

    /** Columns and slot pitch of the second level. Three, matching the material grid below. */
    private static final int SECOND_COLUMNS = 3;

    private static final int SLOT = 18;

    /**
     * Row pitch of the second level, one pixel tighter than the first's.
     *
     * <p>Seven rows have to fit the same height the first level does, and seven eighteens do not —
     * so the pitch gives a pixel each. The icons are sixteen wide, so nothing overlaps at
     * seventeen.</p>
     */
    private static final int SECOND_ROW_HEIGHT = 17;

    /**
     * The second level's width: two pixels shy of three of the first level's inner columns.
     *
     * <p>The first level's entries are drawn inside a one-pixel border, so its usable width is
     * {@code WIDTH - 2}. Three of those is the second level's shape, narrowed by two so the scroll
     * bar sits on its edge rather than stealing a column's worth of room.</p>
     */
    public static final int SECOND_WIDTH = 3 * (WIDTH - 2) - 2;

    /** Pitch of one second-level column: what is left inside the border, divided three ways. */
    private static final int SECOND_SLOT = (SECOND_WIDTH - 2) / SECOND_COLUMNS;

    private static final int BAR_X = WIDTH - 1;

    /**
     * The second level's bar, on its right edge like the first level's.
     *
     * <p>Both are one pixel wide and sit on the frame's own right side, so the two levels read as the
     * same kind of control rather than one having a bar floating inside its padding.</p>
     */
    private static final int SECOND_BAR_X = SECOND_WIDTH - 1;

    /** Minimum thumb height, so a long list still shows something grabbable. */
    private static final int BAR_MIN_THUMB = 6;

    /** How far a frame extends past the entries it holds; shared with the scene's own frame. */
    private static final int BOTTOM_EXTRA = GTStructurePreview.FRAME_EXTRA;

    /** The first level's rows; row 0 is pinned to the casing. */
    private final List<PinnedSlot> firstLevel = new ArrayList<>();

    /** The second level's fixed block of slots; only their contents change. */
    private final List<PinnedSlot> secondLevel = new ArrayList<>();

    private final int x;

    private final int y;

    private final int height;

    /** Everything the cell accepts, as the model reports it. */
    private List<ItemStack> accepted = List.of();

    /** The first level's entries: the casings first, then one stand-in per family present. */
    private List<ItemStack> families = List.of();

    /** The family whose real ports the second level is showing, or {@code null} when it is shut. */
    @Nullable
    private GTPortFamily openFamily;

    /** The real ports under {@link #openFamily}, in the order the model listed them. */
    private List<ItemStack> ports = List.of();

    /** First visible row of the first level. */
    private int scroll;

    /** First visible row of the second level. */
    private int secondScroll;

    /** Called with the block the player clicked; the page swaps that cell and redraws. */
    @Nullable
    private Consumer<Block> pickListener;

    /**
     * Called whenever the picker's footprint changes.
     *
     * <p>The page uses it to re-declare the covered areas to the scene's ModularUI: opening or
     * closing a level moves the boundary between "the picker's" and "the scene's" input, and the
     * scene has no other way to learn that.</p>
     */
    @Nullable
    private Runnable layoutListener;

    /** Registers what to run after the picker's footprint changes. */
    public void onLayoutChanged(Runnable listener) {
        this.layoutListener = listener;
    }

    private void notifyLayout() {
        if (this.layoutListener != null) {
            this.layoutListener.run();
        }
    }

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

        // The first level's frame first: EMI paints widgets in insertion order, so it has to be
        // behind the icons. The second level cannot be registered here — see attachSecondLevel.
        holder.add(new Frame(false));

        for (int row = 0; row < visibleRows() + 1; row++) {
            PinnedSlot slot = holder.add(new PinnedSlot(
                    this.x + 1, this.y + row * ROW_HEIGHT + 1));
            // The whole list sits in one well, as on the reaction pages.
            slot.drawBack(false);
            this.firstLevel.add(slot);
        }
    }

    /**
     * Registers the second level, which has to happen after the scene.
     *
     * <p>The page adds the scene's widget last so it paints under everything else, and EMI paints in
     * insertion order. The second level is the one thing meant to cover the scene, so it has to be
     * added after it — hence this call rather than doing it in the constructor.</p>
     */
    public void attachSecondLevel(WidgetHolder holder) {
        // The well first, so it sits behind its own icons.
        holder.add(new Frame(true));

        for (int index = 0; index < secondPageSize(); index++) {
            int column = index % SECOND_COLUMNS;
            int row = index / SECOND_COLUMNS;
            PinnedSlot slot = holder.add(new PinnedSlot(
                    this.x - SECOND_WIDTH + 1 + column * SECOND_SLOT,
                    this.y + row * SECOND_ROW_HEIGHT + 1));
            slot.drawBack(false);
            this.secondLevel.add(slot);
        }
        applySecondLevel();
    }

    /** Registers what a left click on an entry should do. */
    public void onPick(Consumer<Block> listener) {
        this.pickListener = listener;
    }

    /**
     * Points the picker at a new position's candidates, and shuts the second level.
     *
     * <p>Shut because the real ports under a family depend on what this cell accepts: leaving it open
     * would show the previous cell's list against the new cell's rules.</p>
     */
    public void setCandidates(@Nullable List<ItemStack> candidates) {
        this.accepted = candidates == null ? List.of() : candidates;
        this.families = buildFamilies(this.accepted);
        this.openFamily = null;
        this.ports = List.of();
        this.scroll = 0;
        this.secondScroll = 0;
        applyFirstLevel();
        applySecondLevel();
        notifyLayout();
    }

    /**
     * Clears both levels.
     *
     * <p>Called when the player clicks somewhere that is not part of the picker: the first level
     * belongs to the cell that was selected, and that selection is gone once they look elsewhere.</p>
     */
    public void collapse() {
        setCandidates(List.of());
    }

    /** Whether the second level is showing anything. */
    public boolean secondOpen() {
        return this.openFamily != null && !this.ports.isEmpty();
    }

    /**
     * The first level's entries: the casings first, then one stand-in per family present.
     *
     * <p>Read out of what the cell accepts rather than listed blindly, so a cell that only takes
     * casings offers no hatches at all.</p>
     */
    private static List<ItemStack> buildFamilies(List<ItemStack> accepted) {
        List<ItemStack> entries = new ArrayList<>();
        for (ItemStack stack : accepted) {
            if (isCasing(stack)) {
                entries.add(stack);
            }
        }
        for (GTPortFamily family : GTPortFamily.values()) {
            // The ANY families stay out of the first level: they would duplicate what every other
            // entry on it already says, and picking one only to be shown yet another list is a step
            // for nothing. Their art is still registered and still used, just not offered here.
            if (family.unrestricted()) {
                continue;
            }
            if (acceptsFamily(accepted, family)) {
                ItemStack placeholder = placeholderFor(family);
                if (!placeholder.isEmpty()) {
                    entries.add(placeholder);
                }
            }
        }
        return entries;
    }

    /**
     * Whether the cell accepts any real port of this family.
     *
     * <p>An unrestricted family matches on direction alone — that is what "any hatch" means. The
     * direction still matters: the blank art is drawn per direction, so an input tile cannot stand
     * for an output.</p>
     */
    private static boolean acceptsFamily(List<ItemStack> accepted, GTPortFamily family) {
        for (ItemStack stack : accepted) {
            if (matches(stack, family)) {
                return true;
            }
        }
        return false;
    }

    /** Whether one entry belongs under a family. */
    private static boolean matches(ItemStack stack, GTPortFamily family) {
        if (!(portOf(stack) instanceof GTPortBlock port)) {
            return false;
        }
        if (port.mode() != family.mode()) {
            return false;
        }
        return family.unrestricted() || port.kind() == family.kind();
    }

    /** The port block behind a stack, or {@code null} when it is not a port. */
    @Nullable
    private static GTPortBlock portOf(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item
                && item.getBlock() instanceof GTPortBlock port ? port : null;
    }

    private static boolean isCasing(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item)) {
            return false;
        }
        for (var shell : GTMultiblockBlocks.CASINGS) {
            if (shell.get() == item.getBlock()) {
                return true;
            }
        }
        return false;
    }

    /** The stand-in item for a family, so the first level can draw it in a slot. */
    private static ItemStack placeholderFor(GTPortFamily family) {
        var item = GTMultiblockBlocks.PORT_PLACEHOLDER_ITEMS.get(family);
        return item == null ? ItemStack.EMPTY : new ItemStack(item.get());
    }

    /** The real ports under a family that this cell accepts. */
    private static List<ItemStack> portsOf(List<ItemStack> accepted, GTPortFamily family) {
        List<ItemStack> ports = new ArrayList<>();
        for (ItemStack stack : accepted) {
            if (matches(stack, family)) {
                ports.add(stack);
            }
        }
        return ports;
    }

    /** The entries that scroll in the first level, i.e. everything except the pinned first row. */
    private List<ItemStack> scrollable() {
        return this.families.size() <= 1 ? List.of() : this.families.subList(1, this.families.size());
    }

    /** How many of the scrollable rows fit, after the pinned one takes its place. */
    private int visibleRows() {
        return Math.max(1, this.height / ROW_HEIGHT - 1);
    }

    /**
     * Rows the second level shows at once.
     *
     * <p>Derived from the same height the first level occupies, at the tighter pitch: seven rows fill
     * it exactly, which is one more than the first level's own count.</p>
     */
    private int secondVisibleRows() {
        return Math.max(1, (this.height - 1) / SECOND_ROW_HEIGHT);
    }

    /** Slots the second level shows at once: three columns of those rows. */
    private int secondPageSize() {
        return SECOND_COLUMNS * secondVisibleRows();
    }

    /** Left edge of the second level: it grows leftward out of the first, over the scene. */
    public int secondLeft() {
        return this.x - SECOND_WIDTH;
    }

    /** Points every first-level slot at the entry it should show under the current scroll. */
    private void applyFirstLevel() {
        List<ItemStack> scrollable = scrollable();
        for (int row = 0; row < this.firstLevel.size(); row++) {
            ItemStack content;
            if (this.families.isEmpty()) {
                content = null;
            } else if (row == 0) {
                content = this.families.getFirst();
            } else {
                int index = this.scroll + row - 1;
                content = index < scrollable.size() ? scrollable.get(index) : null;
            }
            this.firstLevel.get(row).setContent(content);
        }
    }

    /** Points every second-level slot at the current page of real ports. */
    private void applySecondLevel() {
        int start = this.secondScroll * SECOND_COLUMNS;
        for (int index = 0; index < this.secondLevel.size(); index++) {
            int portIndex = start + index;
            boolean present = secondOpen() && portIndex < this.ports.size();
            this.secondLevel.get(index).setContent(present ? this.ports.get(portIndex) : null);
        }
    }

    /** Swallows clicks that land on the picker, so they never reach the scene behind it. */
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        return contains(mouseX, mouseY);
    }

    /**
     * Handles a click on either level, before EMI or the scene gets it.
     *
     * <p>Needed because a {@link SlotWidget}'s own {@code mouseClicked} is only called from EMI's
     * <em>release</em> path, and only for a slot that was recorded as pressed. A slot drawn over the
     * scene never gets recorded: the scene's widget is asked first and answers "handled", so the
     * press never reaches this level. Doing the hit test here, ahead of both, is what makes the
     * second level's entries clickable at all.</p>
     *
     * @return whether the click was consumed
     */
    public boolean handleClick(int mouseX, int mouseY, int button) {
        boolean inSecond = secondBounds().contains(mouseX, mouseY);
        boolean inFirst = getBounds().contains(mouseX, mouseY);
        if (button != 0) {
            return false;
        }
        if (inSecond) {
            return clickSecond(mouseX, mouseY);
        }
        if (inFirst) {
            return clickFirst(mouseX, mouseY);
        }
        return false;
    }

    /**
     * A click on the second level: pick the real port under the pointer.
     *
     * <p>Resolved against {@link #ports} rather than against the registered slots. The slots are a
     * view — and a view that is registered later than the page's other widgets, deliberately — so
     * asking it here would make a click depend on that registration having happened. The data is
     * always there once the level is open.</p>
     */
    private boolean clickSecond(int mouseX, int mouseY) {
        int column = (mouseX - (secondLeft() + 1)) / SECOND_SLOT;
        int row = (mouseY - (this.y + 1)) / SECOND_ROW_HEIGHT;
        if (column < 0 || column >= SECOND_COLUMNS || row < 0 || row >= secondVisibleRows()) {
            return false;
        }
        // applySecondLevel maps slot i to port (secondScroll * columns + i), so the inverse is this.
        int portIndex = this.secondScroll * SECOND_COLUMNS + row * SECOND_COLUMNS + column;
        if (portIndex < 0 || portIndex >= this.ports.size()) {
            return false;
        }
        ItemStack stack = this.ports.get(portIndex);
        if (!(stack.getItem() instanceof BlockItem item)) {
            return false;
        }
        if (this.pickListener != null) {
            this.pickListener.accept(item.getBlock());
        }
        return true;
    }

    /** A click on the first level: a stand-in opens its family, a casing is picked directly. */
    private boolean clickFirst(int mouseX, int mouseY) {
        int row = (mouseY - (this.y + 1)) / ROW_HEIGHT;
        if (row < 0 || row >= this.firstLevel.size()) {
            return false;
        }
        ItemStack stack = this.firstLevel.get(row).backingOrNull();
        if (stack == null || !(stack.getItem() instanceof BlockItem item)) {
            return false;
        }
        if (item.getBlock() instanceof GTPortPlaceholderBlock placeholder) {
            openFamily(placeholder.family());
            return true;
        }
        if (this.pickListener != null) {
            this.pickListener.accept(item.getBlock());
        }
        return true;
    }

    /** Whether a point is inside either level, which is what keeps a click from collapsing them. */
    public boolean contains(int mouseX, int mouseY) {
        return getBounds().contains(mouseX, mouseY) || secondBounds().contains(mouseX, mouseY);
    }

    /**
     * The areas this picker covers, in page coordinates.
     *
     * <p>Handed to the scene's {@code ModularUI} as input exclusions so it stops claiming clicks and
     * wheel movement aimed at the picker. The second level is the one that matters — it is drawn over
     * the scene, whose elements still answer hover underneath — but both are listed because either
     * can overlap the scene's frame.</p>
     */
    public List<net.minecraft.client.renderer.Rect2i> inputExclusions() {
        List<net.minecraft.client.renderer.Rect2i> areas = new ArrayList<>();
        areas.add(new net.minecraft.client.renderer.Rect2i(
                this.x, this.y, WIDTH, this.height + BOTTOM_EXTRA));
        if (secondOpen()) {
            areas.add(new net.minecraft.client.renderer.Rect2i(
                    secondLeft(), this.y, SECOND_WIDTH, this.height + BOTTOM_EXTRA));
        }
        return areas;
    }

    /**
     * The first level's area.
     *
     * <p>Always the full well, even with nothing in it: the box is drawn whether or not a cell is
     * selected, and a hit area that appeared later would disagree with what the player sees.</p>
     */
    public Bounds getBounds() {
        return new Bounds(this.x, this.y, WIDTH, this.height + BOTTOM_EXTRA);
    }

    /** The second level's area, or an empty one while it is shut. */
    public Bounds secondBounds() {
        if (!secondOpen()) {
            return new Bounds(0, 0, 0, 0);
        }
        return new Bounds(secondLeft(), this.y, SECOND_WIDTH, this.height + BOTTOM_EXTRA);
    }

    /**
     * Wheel handling for both levels.
     *
     * <p>The second level is asked first: it lies over the scene, and the scene would otherwise claim
     * the wheel for zooming. Asking both here, in this order, is what lets the second level scroll at
     * all — the scene's own handler never gets the chance.</p>
     *
     * @return whether the wheel was used, so the caller can stop the page from also scrolling
     */
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (secondBounds().contains((int) mouseX, (int) mouseY)) {
            return scrollSecond(amount);
        }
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
        applyFirstLevel();
        return true;
    }

    /** One notch moves the second level by a whole row of three. */
    private boolean scrollSecond(double amount) {
        int rows = secondVisibleRows();
        int totalRows = (this.ports.size() + SECOND_COLUMNS - 1) / SECOND_COLUMNS;
        int maxScroll = Math.max(0, totalRows - rows);
        if (maxScroll <= 0) {
            return false;
        }
        int next = Math.clamp(this.secondScroll - (int) Math.signum(amount), 0, maxScroll);
        if (next == this.secondScroll) {
            return false;
        }
        this.secondScroll = next;
        applySecondLevel();
        return true;
    }

    /**
     * Opens the second level on a family, or switches it if another is already open.
     *
     * <p>Switch rather than toggle: clicking a different stand-in while one is open should show that
     * family, not close the level and make the player click twice.</p>
     */
    private void openFamily(GTPortFamily family) {
        List<ItemStack> found = portsOf(this.accepted, family);
        if (found.isEmpty()) {
            // Nothing to show under this family; leave the level as it was rather than opening an
            // empty box.
            return;
        }
        this.openFamily = family;
        this.ports = found;
        this.secondScroll = 0;
        applySecondLevel();
        notifyLayout();
    }

    /**
     * One entry: an EMI slot whose content the picker points at.
     *
     * <p>{@code SlotWidget} reads its ingredient through {@code getStack()} for drawing, tooltips
     * and recipe lookups alike, so overriding that one method keeps every one of those paths
     * correct without touching EMI's internals.</p>
     */
    private final class PinnedSlot extends SlotWidget {

        private EmiIngredient content = EmiStack.EMPTY;

        @Nullable
        private ItemStack backing;

        /** Which level this slot belongs to; only used to place it at construction time. */
        private PinnedSlot(int x, int y) {
            super(EmiStack.EMPTY, x, y);
        }

        private void setContent(@Nullable ItemStack stack) {
            this.backing = stack;
            this.content = stack == null ? EmiStack.EMPTY : EmiStack.of(stack);
        }

        /** The entry this slot is showing, or {@code null} when it is empty. */
        @Nullable
        private ItemStack backingOrNull() {
            return this.backing;
        }

        @Override
        public EmiIngredient getStack() {
            return this.content;
        }

        /**
         * Draws nothing at all when the slot has no entry.
         *
         * <p>EMI still paints the stack's frame and tint for an empty ingredient, which left a grid
         * of empty boxes on the page whenever a level was shut. Skipping the whole call is simpler
         * than blanking each layer, and an empty slot has nothing to show or to hover.</p>
         */
        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            if (this.backing == null) {
                return;
            }
            super.render(graphics, mouseX, mouseY, delta);
        }
    }

    /**
     * Lets the scroll mixin find the picker through the widget list.
     *
     * <p>The picker registers frames and slots with EMI rather than one widget, so there is no single
     * object to match on. This interface gives a frame a way to hand its picker over without the
     * mixin needing to know the frame's type.</p>
     */
    public interface Holder {
        GTStructureCandidateColumn column();
    }

    /**
     * The wells the entries sit in, plus the scroll bar each level carries.
     *
     * <p>One frame per level, drawn behind its own slots. The second level's frame is what tells the
     * player the panel belongs to the scene rather than to the page.</p>
     */
    private final class Frame extends Widget implements Holder {

        private final boolean second;

        private Frame(boolean second) {
            this.second = second;
        }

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
            if (this.second) {
                return GTStructureCandidateColumn.this.secondBounds();
            }
            return new Bounds(GTStructureCandidateColumn.this.x, GTStructureCandidateColumn.this.y,
                    WIDTH, GTStructureCandidateColumn.this.height + BOTTOM_EXTRA);
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            if (this.second) {
                renderSecond(graphics);
                return;
            }
            // The first level's well is always drawn, empty or not: it is part of the page's layout,
            // and a box that appeared only once a cell was picked made the whole page shift. Only the
            // entries inside it come and go.
            int left = GTStructureCandidateColumn.this.x;
            int top = GTStructureCandidateColumn.this.y;
            int right = left + WIDTH;
            int bottom = top + GTStructureCandidateColumn.this.height + BOTTOM_EXTRA;

            well(graphics, left, top, right, bottom);

            int rows = visibleRows();
            List<ItemStack> scrollable = scrollable();
            if (scrollable.size() > rows) {
                bar(graphics, left + BAR_X, top, bottom,
                        rows, scrollable.size(), GTStructureCandidateColumn.this.scroll,
                        scrollable.size() - rows);
            }
        }

        /** The second level's well and its own scroll indicator. */
        private void renderSecond(GuiGraphics graphics) {
            GTStructureCandidateColumn owner = GTStructureCandidateColumn.this;
            if (!owner.secondOpen()) {
                return;
            }
            int left = owner.secondLeft();
            int top = owner.y;
            int right = left + SECOND_WIDTH;
            int bottom = top + owner.height + BOTTOM_EXTRA;

            well(graphics, left, top, right, bottom);

            int rows = owner.secondVisibleRows();
            int totalRows = (owner.ports.size() + SECOND_COLUMNS - 1) / SECOND_COLUMNS;
            if (totalRows > rows) {
                bar(graphics, left + SECOND_BAR_X, top, bottom,
                        rows, totalRows, owner.secondScroll, totalRows - rows);
            }
        }

        /** A light fill inside a dark one-pixel border, the two-tone every well on the page uses. */
        private void well(GuiGraphics graphics, int left, int top, int right, int bottom) {
            graphics.fill(left, top, right, bottom, GTChemicalReactionPagedGrid.FRAME_FILL_COLOUR);
            graphics.fill(left, top, right, top + 1, GTChemicalReactionPagedGrid.FRAME_BORDER_COLOUR);
            graphics.fill(left, bottom - 1, right, bottom, GTChemicalReactionPagedGrid.FRAME_BORDER_COLOUR);
            graphics.fill(left, top, left + 1, bottom, GTChemicalReactionPagedGrid.FRAME_BORDER_COLOUR);
            graphics.fill(right - 1, top, right, bottom, GTChemicalReactionPagedGrid.FRAME_BORDER_COLOUR);
        }

        /**
         * A one-pixel track with a thumb sized to the visible fraction.
         *
         * <p>Deliberately not the framed bar the material grid uses; this is a hint at how much is
         * below, not a control the player is expected to aim at.</p>
         */
        private void bar(GuiGraphics graphics, int barX, int top, int bottom,
                         int visible, int total, int offset, int maxScroll) {
            int barHeight = bottom - top;
            graphics.fill(barX, top, barX + 1, bottom, GTChemicalReactionPagedGrid.TRACK_COLOUR);

            int thumb = Math.max(BAR_MIN_THUMB, barHeight * visible / total);
            int travel = barHeight - thumb;
            int thumbY = top + (maxScroll <= 0 ? 0 : travel * offset / maxScroll);
            graphics.fill(barX, thumbY, barX + 1, thumbY + thumb,
                    GTChemicalReactionPagedGrid.MARKER_COLOUR);
        }
    }
}
