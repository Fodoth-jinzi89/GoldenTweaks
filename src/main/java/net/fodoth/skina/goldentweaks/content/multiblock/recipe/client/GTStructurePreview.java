package net.fodoth.skina.goldentweaks.content.multiblock.recipe.client;

import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Scene;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ScrollerView;
import com.lowdragmc.lowdraglib2.gui.ui.elements.TextElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.ScrollDisplay;
import com.lowdragmc.lowdraglib2.integration.xei.IngredientIO;
import com.lowdragmc.lowdraglib2.utils.data.BlockInfo;
import com.lowdragmc.lowdraglib2.utils.virtuallevel.TrackedDummyWorld;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.appliedenergistics.yoga.YogaFlexDirection;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

/**
 * The 3D structure page shared by the JEI and EMI categories.
 *
 * <p>The rendering is LDLib2's {@link Scene}: a GUI element that draws a real {@code Level}, so
 * blocks, models and block entities come out exactly as they do in game instead of being
 * re-implemented here. All this class does is build a throwaway world holding one structure and
 * hand it a scene.</p>
 *
 * <p>One instance per recipe: the scene keeps camera state, and two pages must not share a camera.
 * The instance is created when the entry is registered and its UI is built lazily, because a page
 * that is never opened never needs a scene.</p>
 */
public final class GTStructurePreview {

    /** Page size: the scene on top, the material grid under it. */
    public static final int WIDTH = 180;

    /** Title strip above the scene. */
    public static final int TITLE_HEIGHT = 12;

    /**
     * The 3D scene, stopping short of the right edge.
     *
     * <p>The gap is the candidate column's: a scene that covered the whole width would sit under
     * the column and swallow the wheel for zooming, so the column could never be scrolled. Keeping
     * them side by side is what lets each handle its own wheel.</p>
     */
    public static final int SCENE_WIDTH = WIDTH - 20;

    /**
     * Tall enough for the shape to dominate the page without crowding the material grid at the
     * bottom. At 126 the page comes to 194 pixels, three quarters of the previous height.
     */
    public static final int SCENE_HEIGHT = 126;

    /** Distance between the scene and the grid. */
    public static final int GAP = 2;

    /** The material grid: three columns of standard 18px slots, like the recipe pages. */
    private static final int GRID_COLUMNS = 3;

    private static final int SLOT_SIZE = 18;

    /** Height of the shared paged grid, which is three rows of {@link #SLOT_SIZE}. */
    public static final int GRID_HEIGHT = SLOT_SIZE * 3;

    /** Width the scroll view reserves for its bar, matching {@code GTChemicalReactionLayout}. */
    private static final int SCROLLBAR_WIDTH = 10;

    /** Top edge of the grid, directly under the scene. */
    public static final int GRID_Y = TITLE_HEIGHT + SCENE_HEIGHT + GAP;

    public static final int HEIGHT = TITLE_HEIGHT + SCENE_HEIGHT + GAP + GRID_HEIGHT;

    private final ResourceLocation structureId;

    private final String titleKey;

    /**
     * Whether the UI carries its own slot grid.
     *
     * <p>JEI draws this page as a ModularUI, so the slots have to be inside it. EMI adds this mod's
     * {@code GTChemicalReactionPagedGrid} beside the scene instead — and that grid would be covered
     * by a second one if the UI also laid slots out, since LDLib2 dispatches every {@code ItemSlot}
     * it finds straight into EMI's widget list.</p>
     */
    private final boolean withSlotGrid;

    /** Resolved on first use, because the structure files load with the resource reload. */
    @Nullable
    private GTStructureModel model;

    private boolean modelResolved;

    @Nullable
    private ModularUI ui;

    @Nullable
    private Scene scene;

    /** The throwaway world behind the scene, kept so an edit can be written into it. */
    @Nullable
    private TrackedDummyWorld world;

    /** Asked whenever a cell is clicked, so a page can show what may go there. */
    @Nullable
    private BiConsumer<BlockPos, Direction> selectionListener;

    /** Registers the click listener; the page wires it to whatever shows the candidates. */
    public void onSelected(BiConsumer<BlockPos, Direction> listener) {
        this.selectionListener = listener;
        if (this.scene != null) {
            this.scene.setOnSelected(listener);
        }
    }

    /**
     * Swaps one cell for a block the player picked and redraws the page.
     *
     * <p>The dummy world is edited in place — its {@code addBlock} overwrites — and then the scene's
     * compiled buffer is invalidated. Rebuilding the whole scene instead would be simpler but would
     * also throw away the camera the player had just aimed.</p>
     *
     * @return whether the cell changed
     */
    public boolean replaceCell(BlockPos pos, Block block) {
        GTStructureModel resolved = model();
        if (resolved == null || !resolved.replace(pos, block)) {
            return false;
        }
        if (this.world != null) {
            this.world.addBlock(pos, BlockInfo.fromBlock(block));
        }
        if (this.scene != null) {
            this.scene.needCompileCache();
        }
        return true;
    }

    /** The model after any edits, so a page can re-read the material list. */
    @Nullable
    public GTStructureModel currentModel() {
        return model();
    }

    /**
     * @param structureId   the structure file to draw, e.g. {@code goldentweaks:chemical_reactor}
     * @param titleKey      a translation key naming the machine, shown above the scene
     * @param withSlotGrid  whether the page lays out its materials itself
     */
    public GTStructurePreview(ResourceLocation structureId, String titleKey, boolean withSlotGrid) {
        this.structureId = structureId;
        this.titleKey = titleKey;
        this.withSlotGrid = withSlotGrid;
    }

    /**
     * The model this page draws.
     *
     * <p>Read lazily: JEI and EMI register their categories before the client has finished its
     * resource reload, so resolving the structure at registration time would find nothing and the
     * page would be permanently empty.</p>
     */
    @Nullable
    public GTStructureModel model() {
        if (!this.modelResolved) {
            this.model = GTStructureModel.of(this.structureId);
            this.modelResolved = true;
        }
        return this.model;
    }

    /**
     * Builds the page, once.
     *
     * <p>Cached because {@link Scene} holds a camera and a compiled render buffer; rebuilding it on
     * every redraw would reset the view the player just rotated.</p>
     *
     * <p>{@code init} is what builds the layout tree. Without it the first render throws inside
     * taffy with a null node, because {@code calculateStyleAndLayout} has nothing to walk. LDLib2's
     * own adapters call it from their cache loader; a page assembled by hand — which is what this
     * one is on the EMI side — has to call it too.</p>
     */
    public ModularUI ui() {
        if (this.ui == null) {
            ModularUI built = ModularUI.of(UI.of(this.buildRoot()));
            built.setTickWhileRending(true);
            built.setAllowDebugMode(false);
            // The grid inside the page draws its own stacks, so the UI must not also draw tooltips.
            built.setDrawTooltips(false);
            built.init(WIDTH, HEIGHT);
            this.ui = built;
        }
        return this.ui;
    }

    private UIElement buildRoot() {
        UIElement root = new UIElement().layout(style -> style
                .width(GTStructurePreview.WIDTH)
                .height(GTStructurePreview.HEIGHT));

        TextElement title = new TextElement()
                .setText(Component.translatable(this.titleKey).withStyle(ChatFormatting.WHITE));
        title.layout(style -> style
                .widthPercent(100)
                .height(TITLE_HEIGHT));
        root.addChild(title);

        // Scene on top, material grid underneath and flush left. A column rather than a row: the
        // structure preview is wide and shallow, and a grid beside it left a tall empty strip on
        // whichever side lost the race for space.
        UIElement column = new UIElement().layout(style -> style
                .widthPercent(100)
                .height(HEIGHT - TITLE_HEIGHT)
                .flexDirection(YogaFlexDirection.COLUMN));
        root.addChild(column);

        column.addChild(this.buildScene());
        if (this.withSlotGrid) {
            column.addChild(this.buildMaterialList());
        }
        return root;
    }

    /** The 3D view: a dummy world holding the structure, wrapped in a draggable scene. */
    private UIElement buildScene() {
        // Built when the page is first drawn, which is after the resource reload — so this resolves
        // the structure even though the category was registered earlier.
        GTStructureModel resolved = model();
        TrackedDummyWorld world = new TrackedDummyWorld();
        this.world = world;
        if (resolved != null) {
            for (GTStructureModel.Cell cell : resolved.cells()) {
                world.addBlock(cell.pos(), BlockInfo.fromBlockState(cell.state()));
            }
        }

        Scene scene = new Scene()
                .createScene(world)
                .setDraggable(true)
                .setScalable(true)
                .setRenderSelect(true)
                .setRenderFacing(true)
                .setShowHoverBlockTips(true)
                .useCacheBuffer();

        // Only the structure's own cells are drawn; anything else in the dummy world stays hidden.
        if (resolved != null) {
            List<BlockPos> core = new ArrayList<>(resolved.cells().size());
            for (GTStructureModel.Cell cell : resolved.cells()) {
                core.add(cell.pos());
            }
            scene.setRenderedCore(core);

            // The middle of the occupied cells, not of the coordinate span: a structure whose
            // blocks start at 0 is centred at (n-1)/2, and using n/2 would push it off to one side.
            // The +0.5 lands on the centre of the middle block rather than its corner.
            scene.setCenter(new org.joml.Vector3f(
                    (resolved.width() - 1) / 2.0F + 0.5F,
                    (resolved.height() - 1) / 2.0F + 0.5F,
                    (resolved.depth() - 1) / 2.0F + 0.5F));
        }

        // Full width, fixed height: the grid sits underneath it rather than beside it.
        scene.layout(style -> style
                .width(SCENE_WIDTH)
                .height(SCENE_HEIGHT));
        this.scene = scene;
        if (this.selectionListener != null) {
            scene.setOnSelected(this.selectionListener);
        }
        return scene;
    }

    /**
     * The material grid: a three-column slot list inside a vertical scroller.
     *
     * <p>The scroll view is LDLib2's own container, so the page gets the same bordered well and
     * right-hand scrollbar the reaction pages show, and the bar appears only when the list is
     * longer than the box.</p>
     *
     * <p>Each cell is registered with {@code xeiRecipeSlot} rather than merely flagged as an
     * ingredient: that is what hands the slot to JEI or EMI, so it gets the standard frame, count
     * badge, tooltip and R/U lookup instead of being painted by hand.</p>
     */
    private UIElement buildMaterialList() {
        // Fixed to the grid's own size rather than stretching: it sits under the scene and is
        // aligned to the left edge, the same place the reaction pages put their input grid.
        ScrollerView scroller = new ScrollerView()
                .scrollerStyle(style -> style
                        .verticalScrollDisplay(ScrollDisplay.AUTO)
                        .horizontalScrollDisplay(ScrollDisplay.NEVER))
                .viewContainer(container -> container.layout(style -> style
                        .width(SLOT_SIZE * GRID_COLUMNS)
                        .flexDirection(YogaFlexDirection.COLUMN)));
        scroller.layout(style -> style
                .width(SLOT_SIZE * GRID_COLUMNS + SCROLLBAR_WIDTH)
                .height(GRID_HEIGHT));

        GTStructureModel resolved = model();
        if (resolved == null) {
            return scroller;
        }

        // One row per three entries; the scroll view scrolls the stack of rows as a whole.
        UIElement row = null;
        for (int index = 0; index < resolved.ingredients().size(); index++) {
            if (index % GRID_COLUMNS == 0) {
                row = new UIElement().layout(style -> style
                        .width(SLOT_SIZE * GRID_COLUMNS)
                        .height(SLOT_SIZE)
                        .flexDirection(YogaFlexDirection.ROW));
                scroller.addScrollViewChild(row);
            }
            GTStructureModel.Ingredient ingredient = resolved.ingredients().get(index);
            final ItemStack stack = ingredient.display().copyWithCount(ingredient.count());
            ItemSlot slot = new ItemSlot()
                    .xeiRecipeSlot(IngredientIO.INPUT, 1.0F, ingredient.count(), () -> Stream.of(stack))
                    .setItem(stack);
            slot.layout(style -> style.width(SLOT_SIZE).height(SLOT_SIZE));
            row.addChild(slot);
        }
        return scroller;
    }
}
