package net.fodoth.skina.goldentweaks.content.multiblock.recipe.client;

import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEvent;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEventDispatcher;
import com.lowdragmc.lowdraglib2.integration.xei.emi.EMIUIEvents;
import com.lowdragmc.lowdraglib2.integration.xei.emi.ModularUIEMIRecipe;
import com.lowdragmc.lowdraglib2.integration.xei.emi.ModularUIEMIWidget;
import com.lowdragmc.lowdraglib2.integration.xei.emi.handler.EMIRecipeWidgetHandler;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.fodoth.skina.goldentweaks.content.multiblock.basic_chemical_plant.GTChemicalReactorMultiblock;
import net.fodoth.skina.goldentweaks.content.multiblock.common.GTMultiblockBlocks;
import net.fodoth.skina.goldentweaks.content.multiblock.common.GTReactionStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The structure page for the basic chemical kettle, as an EMI recipe.
 *
 * <p>Built the way LDLib2's own adapter builds its page, step for step, because that sequence is
 * what keeps the UI's layout tree consistent: create the widget, dispatch a {@code recipeWidget}
 * event so every slot registers itself, add those slots, and add the UI widget last. Assembling a
 * bare {@code ModularUIEMIWidget} by hand skipped the dispatch, and the first frame then threw
 * inside taffy with a null node.</p>
 *
 * <p>The difference from the stock adapter is the material grid: it is this mod's
 * {@link GTChemicalReactionPagedGrid}, the same widget the reaction pages use, so the structure page
 * shows ingredients identically — one bordered well, a scrollbar on its right, and the same count
 * badges and R/U lookups.</p>
 */
public final class GTStructureEmiRecipe extends ModularUIEMIRecipe {

    /**
     * The structure page's own sidebar entry, kept apart from the recipe categories.
     *
     * <p>Built on first use rather than in a static field: a static initialiser would run as soon as
     * this class is touched, which is also when LDLib2 has to be resolvable.</p>
     */
    @Nullable
    private static EmiRecipeCategory category;

    public static EmiRecipeCategory category() {
        if (category == null) {
            category = new EmiRecipeCategory(
                    ResourceLocation.fromNamespaceAndPath("goldentweaks", "structure"),
                    EmiStack.of(icon()));
        }
        return category;
    }

    private final GTStructurePreview page;

    private final ResourceLocation id;

    /** Shows what the clicked position accepts; built in {@link #addWidgets}. */
    @Nullable
    private GTStructureCandidateColumn candidates;

    /** The cell the player last clicked, so a pick in the column knows where to go. */
    @Nullable
    private BlockPos selectedPos;

    /** The material grid, rebuilt when a pick changes what the structure needs. */
    @Nullable
    private GTChemicalReactionPagedGrid materialGrid;

    /** The tier picker, present only for a machine with more than one shape. */
    @Nullable
    private GTStructureTierSlider tierSlider;

    /** Breathing room either side of the slider, and between it and the grid's scrollbar. */
    private static final int GAP_AFTER_GRID = 4;

    public GTStructureEmiRecipe(GTStructurePreview page, ResourceLocation id) {
        // The provider receives the recipe being built; the page is captured instead, because one
        // preview owns one camera and this recipe is that page's only entry.
        super(recipe -> page.ui());
        this.page = page;
        this.id = id;
    }

    /**
     * The page this category shows.
     *
     * <p>A second instance rather than JEI's: EMI puts this mod's paged grid beside the scene
     * itself, so its copy of the page must not also lay one out — otherwise LDLib2 dispatches the
     * UI's own slots straight into EMI's widget list and the two grids land on top of each other.</p>
     */
    public static GTStructureEmiRecipe of(ResourceLocation id) {
        // Two tiers: holding one projector builds the base shape, holding more builds the larger
        // one, so the page offers both and the slider picks between them.
        GTStructurePreview page = new GTStructurePreview(
                ResourceLocation.fromNamespaceAndPath("goldentweaks", "chemical_reactor"),
                "gui.goldentweaks.structure.chemical_reactor", false, 2);
        return new GTStructureEmiRecipe(page, id);
    }

    @Override
    public @NotNull EmiRecipeCategory getCategory() {
        return category();
    }

    @Override
    public @NotNull ResourceLocation getId() {
        return this.id;
    }

    @Override
    public int getDisplayWidth() {
        return GTStructurePreview.WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return GTStructurePreview.HEIGHT;
    }

    /**
     * The materials the structure is built from.
     *
     * <p>Reported so AE2's encoder has something to fill the pattern with: its transfer reads this
     * list, and an empty one is exactly why the encoded pattern arrived with no inputs. Each entry
     * is a stack carrying its count, because the pattern records amounts, not just items.</p>
     */
    @Override
    public @NotNull List<EmiIngredient> getInputs() {
        return ingredients();
    }

    /**
     * A single named paper, standing for the machine the structure builds.
     *
     * <p>A pattern-transfer to AE2's encoding terminal needs somewhere to put the result, and an
     * empty output list gives it nothing, which is why the transfer arrived blank. The paper is
     * named after the machine so the encoded pattern still says what it is for; it carries no real
     * item meaning, which is fine — the pattern is a plan, not a recipe.</p>
     */
    @Override
    public @NotNull List<EmiStack> getOutputs() {
        return List.of(EmiStack.of(machinePaper()));
    }

    /** The paper this page reports as its product, named after the machine. */
    private static ItemStack machinePaper() {
        ItemStack paper = new ItemStack(Items.PAPER);
        paper.set(DataComponents.CUSTOM_NAME,
                Component.translatable("gui.goldentweaks.structure.chemical_reactor"));
        return paper;
    }

    /**
     * The page's widgets, laid out as LDLib2's adapter does it.
     *
     * <p>Overridden rather than inherited so this mod's material grid can sit beside the scene. The
     * sequence below is the adapter's own, copied deliberately from
     * {@code ModularUIEMIRecipe#addWidgets}: the dispatch is what lets the slots inside the UI
     * register themselves, and the UI widget is added last because EMI paints widgets in insertion
     * order.</p>
     */
    @Override
    public void addWidgets(@NotNull WidgetHolder widgets) {
        ModularUI ui = this.page.ui();
        ModularUIEMIWidget uiWidget = new ModularUIEMIWidget(ui);

        // The candidate column registers its own slots with the holder, so EMI owns them: that is
        // what gives them the standard frame, tooltip and R/U lookup. It sits just outside the
        // scene, since a scene covering it would swallow the wheel for zooming.
        this.candidates = new GTStructureCandidateColumn(
                GTStructurePreview.SCENE_WIDTH,
                GTStructurePreview.TITLE_HEIGHT,
                GTStructurePreview.SCENE_HEIGHT,
                widgets);

        // The scene's own frame, drawn in the same two-tone the candidate column and the material
        // grid use. Registered before the UI widget so it paints underneath the model. It spans the
        // full pane height, which is what the column beside it occupies once its own frame is added.
        GTStructurePaneFrame.add(0, GTStructurePreview.TITLE_HEIGHT,
                GTStructurePreview.SCENE_WIDTH, GTStructurePreview.FRAME_HEIGHT, widgets);

        // Clicking a cell fills the candidate column with everything that position accepts.
        this.page.onSelected((pos, face) -> {
            this.selectedPos = pos;
            GTStructureModel model = this.page.model();
            this.candidates.setCandidates(model == null ? List.of() : model.candidatesAt(pos));
        });

        // Clicking an entry swaps that cell, then the grid re-reads the tally.
        this.candidates.onPick(block -> this.swap(block));

        // Collects the slots the UI's own ItemSlots register during the dispatch below.
        EMIRecipeWidgetHandler handler = new EMIRecipeWidgetHandler(uiWidget::getLocalToWorld);
        UIEvent event = UIEvent.create(EMIUIEvents.RECIPE_WIDGET);
        event.target = ui.ui.rootElement;
        event.customData = handler;
        UIEventDispatcher.dispatchAllChildren(event);

        for (dev.emi.emi.api.widget.Widget slot : handler.slots) {
            widgets.add(slot);
            if (slot instanceof SlotWidget slotWidget) {
                slotWidget.recipeContext(this);
            }
        }

        // This mod's paged grid, under the scene and flush with its left edge — the same widget and
        // the same position the reaction pages use for their input grid.
        this.materialGrid = new GTChemicalReactionPagedGrid(
                ingredients(), entries(),
                0, GTStructurePreview.GRID_Y, widgets);
        widgets.add(this.materialGrid);

        // The tier slider, filling the strip to the right of the grid. The grid uses its three
        // slots plus the scrollbar beside them; everything from there to the page's edge is the
        // slider's, so the row of controls spans the full width.
        if (this.page.tierCount() > 1) {
            int sliderX = GTChemicalReactionLayout.GRID_WIDTH + 2
                    + GTChemicalReactionLayout.SCROLLBAR_WIDTH + GAP_AFTER_GRID;
            this.tierSlider = GTStructureTierSlider.add(this.page,
                    sliderX, GTStructurePreview.GRID_Y,
                    GTStructurePreview.WIDTH - sliderX - GAP_AFTER_GRID, widgets);
            // Switching tiers replaces the shape, so the material tally has to follow it.
            this.page.onTierChanged(tier -> {
                if (this.materialGrid != null) {
                    this.materialGrid.setContents(ingredients(), entries());
                }
            });
        }

        // Last, so it paints under the grid and the column's slots.
        widgets.add(uiWidget);
    }

    /**
     * Swaps the selected cell for the block the player clicked, then refreshes what follows it.
     *
     * <p>Both things downstream of the change are updated: the scene redraws that one block, and the
     * material grid is handed the new tally. The candidate column is left alone — the position still
     * accepts exactly the same set of blocks, so showing it again would only reset the scroll
     * position under the player's cursor.</p>
     */
    private void swap(Block block) {
        if (this.selectedPos == null || !this.page.replaceCell(this.selectedPos, block)) {
            return;
        }
        if (this.materialGrid != null) {
            this.materialGrid.setContents(ingredients(), entries());
        }
    }

    /** The grid takes EMI ingredients; one per distinct block. */
    private List<EmiIngredient> ingredients() {
        List<EmiIngredient> stacks = new ArrayList<>();
        GTStructureModel model = this.page.model();
        if (model == null) {
            return stacks;
        }
        for (GTStructureModel.Ingredient ingredient : model.ingredients()) {
            stacks.add(EmiStack.of(ingredient.display().copyWithCount(ingredient.count())));
        }
        return stacks;
    }

    /**
     * The data-pack entries behind the grid's stacks, which is where it reads each amount from.
     *
     * <p>A structure quotes plain item counts, so every entry is the item itself.</p>
     */
    private List<GTReactionStack> entries() {
        List<GTReactionStack> entries = new ArrayList<>();
        GTStructureModel model = this.page.model();
        if (model == null) {
            return entries;
        }
        for (GTStructureModel.Ingredient ingredient : model.ingredients()) {
            entries.add(GTReactionStack.item(ingredient.display().copyWithCount(ingredient.count())));
        }
        return entries;
    }

    /** The sidebar icon: the projector, since that is what shows a structure at all. */
    public static ItemStack icon() {
        return new ItemStack(GTMultiblockBlocks.PROJECTOR.get());
    }

    /**
     * The workstation that opens this page — EMI's word for a catalyst.
     *
     * <p>The machine itself, not the projector: a player looks a structure up from the block they
     * are about to build.</p>
     */
    public static ItemStack catalyst() {
        return new ItemStack(GTChemicalReactorMultiblock.MACHINE_ITEM.get());
    }
}
