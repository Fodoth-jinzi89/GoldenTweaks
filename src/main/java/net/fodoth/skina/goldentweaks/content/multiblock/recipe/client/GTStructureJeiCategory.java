package net.fodoth.skina.goldentweaks.content.multiblock.recipe.client;

import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.integration.xei.jei.ModularUIRecipeCategory;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.fodoth.skina.goldentweaks.content.multiblock.common.GTMultiblockBlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The structure page for the basic chemical kettle, as a JEI category.
 *
 * <p>Rendering is delegated to LDLib2's {@code ModularUIRecipeCategory}: the page is a
 * {@link GTStructurePreview}, which is a ModularUI holding a 3D scene. That is the same mechanism
 * {@code neoecoae} uses for its own machine blueprints, so the two pages behave alike — drag to
 * rotate, scroll to zoom, hover for block names.</p>
 *
 * <p>The page is registered with an empty recipe layout. Its content is the structure itself, so
 * there are no ingredients to place; the material list lives inside the UI instead.</p>
 */
public final class GTStructureJeiCategory extends ModularUIRecipeCategory<GTStructurePreview> {

    /** The one structure this category shows. */
    public static final RecipeType<GTStructurePreview> TYPE =
            RecipeType.create("goldentweaks", "structure", GTStructurePreview.class);

    private final mezz.jei.api.gui.drawable.IDrawable icon;

    public GTStructureJeiCategory(IGuiHelper guiHelper, ItemStack icon) {
        // The page builds its own UI from its model; the recipe argument is unused, because one
        // preview owns one camera and this category holds that single page.
        super(page -> page.ui());
        this.icon = guiHelper.createDrawableItemStack(icon);
    }

    /** The page this machine projects, or {@code null} when LDLib2 is absent. */
    @Nullable
    public static GTStructurePreview page() {
        if (!GTStructurePages.available()) {
            return null;
        }
        // The structure itself is resolved later: registration runs before the resource reload, so
        // reading it here would find nothing.
        // JEI draws the page as a ModularUI, so this copy carries its own slot grid.
        return new GTStructurePreview(
                ResourceLocation.fromNamespaceAndPath("goldentweaks", "chemical_reactor"),
                "gui.goldentweaks.structure.chemical_reactor", true);
    }

    @Override
    public @NotNull RecipeType<GTStructurePreview> getRecipeType() {
        return TYPE;
    }

    @Override
    public @NotNull Component getTitle() {
        return Component.translatable("gui.goldentweaks.structure.title");
    }

    @Override
    public int getWidth() {
        return GTStructurePreview.WIDTH;
    }

    @Override
    public int getHeight() {
        return GTStructurePreview.HEIGHT;
    }

    @Override
    public @NotNull mezz.jei.api.gui.drawable.IDrawable getIcon() {
        return this.icon;
    }

    /**
     * No slots.
     *
     * <p>The category exists to show a structure, and everything it has to say is drawn by the
     * ModularUI inside it. Adding slots here would put empty boxes on top of the scene.</p>
     */
    @Override
    public void setRecipe(@NotNull IRecipeLayoutBuilder builder, GTStructurePreview recipe,
                          @NotNull IFocusGroup focuses) {
        // Deliberately empty; the page draws its own material list.
    }

    /** The category's icon: the projector, since that is what shows a structure at all. */
    public static ItemStack icon() {
        return new ItemStack(GTMultiblockBlocks.PROJECTOR.get());
    }

    /**
     * The item that opens this page.
     *
     * <p>The machine itself, not the projector: a player looks the structure up from the block they
     * are about to build, and the projector is reachable from its own item anyway.</p>
     */
    public static ItemStack catalyst() {
        return GTStructureEmiRecipe.catalyst();
    }
}
