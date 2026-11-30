package net.fodoth.skina.goldentweaks.content.multiblock.recipe.client;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.fodoth.skina.goldentweaks.content.multiblock.advanced_chemical_plant.GTAdvancedChemicalReactionRecipes;
import net.fodoth.skina.goldentweaks.content.multiblock.advanced_chemical_plant.GTAdvancedChemicalReactorMultiblock;
import net.fodoth.skina.goldentweaks.content.multiblock.common.GTChemicalReactionRecipe;
import java.util.List;
import net.fodoth.skina.goldentweaks.content.multiblock.common.GTChemicalReactionRecipes;
import net.fodoth.skina.goldentweaks.content.multiblock.basic_chemical_plant.GTChemicalReactorMultiblock;
import net.fodoth.skina.goldentweaks.content.multiblock.vacuum_cooler.GTVacuumCoolerMultiblock;
import net.fodoth.skina.goldentweaks.content.multiblock.vacuum_cooler.GTVacuumCoolingRecipes;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.NotNull;

/**
 * Registers the chemical reaction page with a real JEI.
 *
 * <p>Does nothing when TMRV is installed. TMRV re-implements the JEI API on top of EMI, so this
 * plugin would run there too and each reaction would end up with two pages: the native EMI page
 * written for this machine, and TMRV's conversion of the JEI category below.</p>
 *
 * <p>The check is on {@code toomanyrecipeviewers} rather than on {@code emi}: TMRV deliberately
 * makes JEI's own mod lookups report EMI as absent, so asking for EMI here answers "no" while EMI
 * is in fact drawing the screen.</p>
 *
 * <p>The plugin uid lives in the {@code goldentweaks_jei} namespace, like the other JEI plugins in
 * this package.</p>
 */
@JeiPlugin
public final class GTChemicalReactionJeiPlugin implements IModPlugin {

    private static final String AMI = "avaritia_more_items";

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath("goldentweaks_jei", "chemical_reaction");

    @Override
    public @NotNull ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(@NotNull IRecipeCategoryRegistration registration) {
        if (!shouldLoad()) {
            return;
        }
        var guiHelper = registration.getJeiHelpers().getGuiHelper();
        var categories = new java.util.ArrayList<mezz.jei.api.recipe.category.IRecipeCategory<?>>();
        categories.add(new GTChemicalReactionJeiCategory(guiHelper));
        categories.add(new GTChemicalReactionJeiCategory(guiHelper,
                GTChemicalReactionJeiCategory.ADVANCED_TYPE, "advanced_chemical_reaction",
                new ItemStack(GTAdvancedChemicalReactorMultiblock.MACHINE_ITEM.get())));
        categories.add(new GTChemicalReactionJeiCategory(guiHelper,
                GTChemicalReactionJeiCategory.VACUUM_TYPE, "vacuum_cooling",
                new ItemStack(GTVacuumCoolerMultiblock.MACHINE_ITEM.get())));
        // Only when LDLib2 is present: the structure page is built out of its scene element, and
        // registering the class without it would throw while the category is constructed.
        if (GTStructurePages.available()) {
            categories.add(new GTStructureJeiCategory(guiHelper, GTStructureJeiCategory.icon()));
        }
        registration.addRecipeCategories(categories.toArray(
                new mezz.jei.api.recipe.category.IRecipeCategory<?>[0]));
    }

    @Override
    public void registerRecipes(@NotNull IRecipeRegistration registration) {
        if (!shouldLoad()) {
            return;
        }

        var level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        // addRecipes takes the recipe values, not the holders; the page needs no id.
        registration.addRecipes(GTChemicalReactionJeiCategory.TYPE,
                valuesOf(level, GTChemicalReactionRecipes.TYPE.get()));
        registration.addRecipes(GTChemicalReactionJeiCategory.ADVANCED_TYPE,
                valuesOf(level, GTAdvancedChemicalReactionRecipes.TYPE.get()));
        registration.addRecipes(GTChemicalReactionJeiCategory.VACUUM_TYPE,
                valuesOf(level, GTVacuumCoolingRecipes.TYPE.get()));

        // The structure page exists only when its file was loaded; a missing one is skipped rather
        // than turning into an empty category.
        GTStructurePreview structure = GTStructureJeiCategory.page();
        if (structure != null) {
            registration.addRecipes(GTStructureJeiCategory.TYPE, List.of(structure));
        }
    }

    @Override
    public void registerRecipeCatalysts(@NotNull IRecipeCatalystRegistration registration) {
        if (!shouldLoad()) {
            return;
        }
        // Both machines serve the basic page: the advanced kettle runs the basic set too.
        registration.addRecipeCatalyst(
                new ItemStack(GTChemicalReactorMultiblock.MACHINE_ITEM.get()),
                GTChemicalReactionJeiCategory.TYPE);
        registration.addRecipeCatalyst(
                new ItemStack(GTAdvancedChemicalReactorMultiblock.MACHINE_ITEM.get()),
                GTChemicalReactionJeiCategory.TYPE);
        registration.addRecipeCatalyst(
                new ItemStack(GTAdvancedChemicalReactorMultiblock.MACHINE_ITEM.get()),
                GTChemicalReactionJeiCategory.ADVANCED_TYPE);
        // The cooler is its own machine and runs only its own set, so it is a catalyst for that
        // page alone.
        registration.addRecipeCatalyst(
                new ItemStack(GTVacuumCoolerMultiblock.MACHINE_ITEM.get()),
                GTChemicalReactionJeiCategory.VACUUM_TYPE);
        // The structure page hangs off the basic kettle's item, so the shape is reachable from
        // where a player looks for the machine.
        registration.addRecipeCatalyst(
                new ItemStack(GTChemicalReactorMultiblock.MACHINE_ITEM.get()),
                GTStructureJeiCategory.TYPE);
    }

    /** The recipes of one type, as plain values. */
    private static List<GTChemicalReactionRecipe> valuesOf(
            net.minecraft.world.level.Level level,
            net.minecraft.world.item.crafting.RecipeType<GTChemicalReactionRecipe> type) {
        return level.getRecipeManager().getAllRecipesFor(type).stream()
                .map(RecipeHolder::value)
                .toList();
    }

    /**
     * Real JEI only, and only when the machine itself exists.
     *
     * <p>EMI's presence is what decides this, not whether TMRV reports itself: TMRV runs the JEI
     * API on top of EMI and hides its own mod id from the very lookups this check would use. With
     * EMI on the classpath the native pages already cover every recipe, so this plugin stands
     * down; otherwise it is the only viewer integration there is.</p>
     */
    private static boolean shouldLoad() {
        return ModList.get().isLoaded(AMI) && !hasEmi();
    }

    /** Whether EMI is present. Asked of the classpath, which no shim can disguise. */
    private static boolean hasEmi() {
        try {
            Class.forName("dev.emi.emi.api.EmiPlugin", false,
                    GTChemicalReactionJeiPlugin.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException absent) {
            return false;
        }
    }
}
