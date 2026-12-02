package net.fodoth.skina.goldentweaks.content.multiblock.recipe.client;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import net.fodoth.skina.goldentweaks.GoldenTweaks;
import net.fodoth.skina.goldentweaks.content.multiblock.advanced_chemical_plant.GTAdvancedChemicalReactionRecipes;
import net.fodoth.skina.goldentweaks.content.multiblock.advanced_chemical_plant.GTAdvancedChemicalReactorMultiblock;
import net.fodoth.skina.goldentweaks.content.multiblock.common.GTChemicalReactionRecipes;
import net.fodoth.skina.goldentweaks.content.multiblock.vacuum_cooler.GTVacuumCoolerMultiblock;
import net.fodoth.skina.goldentweaks.content.multiblock.vacuum_cooler.GTVacuumCoolingRecipes;
import net.fodoth.skina.goldentweaks.content.multiblock.advanced_chemical_plant.GTAdvancedChemicalReactorScreen;
import net.fodoth.skina.goldentweaks.content.multiblock.client.GTMachineScreen;
import net.fodoth.skina.goldentweaks.content.multiblock.vacuum_cooler.GTVacuumCoolerScreen;
import net.fodoth.skina.goldentweaks.content.multiblock.basic_chemical_plant.GTChemicalReactorMultiblock;
import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/**
 * Registers the chemical reaction page with EMI.
 *
 * <p>Guarded on {@code avaritia_more_items}: without AMI the kettle is not registered at all, so
 * touching its recipe type here would fail.</p>
 */
@EmiEntrypoint
public final class GTChemicalReactionEmiPlugin implements EmiPlugin {

    private static final String AMI = "avaritia_more_items";

    @Override
    public void register(EmiRegistry registry) {
        if (!ModList.get().isLoaded(AMI)) {
            return;
        }

        @Nullable HolderLookup.Provider registries = registries();

        registry.addCategory(GTChemicalReactionEmiRecipe.CATEGORY);
        // The advanced kettle accepts the basic recipe set as well, so it is a valid machine for
        // this page — a player reading a basic reaction should see both.
        registry.addWorkstation(GTChemicalReactionEmiRecipe.CATEGORY,
                EmiStack.of(new ItemStack(GTChemicalReactorMultiblock.MACHINE_ITEM.get())));
        registry.addWorkstation(GTChemicalReactionEmiRecipe.CATEGORY,
                EmiStack.of(new ItemStack(GTAdvancedChemicalReactorMultiblock.MACHINE_ITEM.get())));
        registry.getRecipeManager()
                .getAllRecipesFor(GTChemicalReactionRecipes.TYPE.get())
                .forEach(holder -> registry.addRecipe(
                        new GTChemicalReactionEmiRecipe(holder.id(), holder.value(), registries)));

        // The advanced kettle has its own entry: same panel, but filing its recipes under the basic
        // one would suggest the basic machine can run them.
        registry.addCategory(GTChemicalReactionEmiRecipe.ADVANCED_CATEGORY);
        registry.addWorkstation(GTChemicalReactionEmiRecipe.ADVANCED_CATEGORY,
                EmiStack.of(new ItemStack(GTAdvancedChemicalReactorMultiblock.MACHINE_ITEM.get())));
        registry.getRecipeManager()
                .getAllRecipesFor(GTAdvancedChemicalReactionRecipes.TYPE.get())
                .forEach(holder -> registry.addRecipe(new GTChemicalReactionEmiRecipe(
                        holder.id(), holder.value(), registries,
                        GTChemicalReactionEmiRecipe.ADVANCED_CATEGORY)));

        // The vacuum cooler: its own page, because filing a cooling reaction under the kettle would
        // suggest the kettle can run it.
        registry.addCategory(GTChemicalReactionEmiRecipe.VACUUM_CATEGORY);
        registry.addWorkstation(GTChemicalReactionEmiRecipe.VACUUM_CATEGORY,
                EmiStack.of(new ItemStack(GTVacuumCoolerMultiblock.MACHINE_ITEM.get())));
        registry.getRecipeManager()
                .getAllRecipesFor(GTVacuumCoolingRecipes.TYPE.get())
                .forEach(holder -> registry.addRecipe(new GTChemicalReactionEmiRecipe(
                        holder.id(), holder.value(), registries,
                        GTChemicalReactionEmiRecipe.VACUUM_CATEGORY)));

        // The structure page: one entry per machine, showing the shape a projector would build.
        // Registered last so it sits below the recipe pages rather than above them. Skipped when
        // LDLib2 is absent, since the page is built out of its scene element.
        if (GTStructurePages.available()) {
            registry.addCategory(GTStructureEmiRecipe.category());
            registry.addWorkstation(GTStructureEmiRecipe.category(),
                    EmiStack.of(GTStructureEmiRecipe.catalyst()));
            registry.addRecipe(GTStructureEmiRecipe.of(
                    ResourceLocation.fromNamespaceAndPath("goldentweaks", "structure/chemical_reactor")));
        }

        // Written pages about each machine: what it is for, what it takes, how big it is. Built from
        // the structure files rather than hand-written item lists, so the material tally cannot drift
        // away from the shape the projector builds.
        registry.addCategory(GTMultiblockInfoEmiRecipe.category());
        addInfoPage(registry, "chemical_reactor",
                GTChemicalReactorMultiblock.MACHINE_ITEM.get(), "block.goldentweaks.chemical_plant_controller");
        addInfoPage(registry, "advanced_chemical_reactor",
                GTAdvancedChemicalReactorMultiblock.MACHINE_ITEM.get(),
                "block.goldentweaks.advanced_chemical_plant_controller");
        addInfoPage(registry, "vacuum_cooler",
                GTVacuumCoolerMultiblock.MACHINE_ITEM.get(), "block.goldentweaks.vacuum_cooler_controller");

        // EMI places its own panels around whatever space a screen announces. The kettle draws a
        // side pane outside its main panel, so without this it lays the recipe list straight over
        // that pane — in both its collapsed and expanded sizes.
        //
        // Registered per screen class: EMI matches providers by exact class, so each window needs its
        // own entry or it would be laid out with no bounds and have its sidebar overlapped.
        registry.addScreenBoundsProvider(GTMachineScreen.class,
                GTChemicalReactionEmiPlugin::kettleBounds);
        registry.addScreenBoundsProvider(GTAdvancedChemicalReactorScreen.class,
                GTChemicalReactionEmiPlugin::kettleBounds);
        registry.addScreenBoundsProvider(GTVacuumCoolerScreen.class,
                GTChemicalReactionEmiPlugin::kettleBounds);
    }

    /** The area the kettle's window occupies, side pane included. */
    private static Bounds kettleBounds(GTMachineScreen screen) {
        return new Bounds(screen.panelLeft(), screen.panelTop(),
                screen.sidebarRight() - screen.panelLeft(),
                screen.sidebarBottom() - screen.panelTop());
    }

    /**
     * Adds one machine's info page.
     *
     * @param structure the structure file name, without namespace or extension
     * @param machine   the machine's item, shown on the page and indexed as its catalyst
     * @param nameKey   the machine's own name, already in the language files
     */
    private static void addInfoPage(EmiRegistry registry, String structure,
                                    Item machine, String nameKey) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(GoldenTweaks.MODID,
                "multiblock_info/" + structure);

        GTMultiblockInfoEmiRecipe page = new GTMultiblockInfoEmiRecipe(
                id, new ItemStack(machine), nameKey,
                "gui.goldentweaks.multiblock_info." + structure);

        // No workstation is registered on purpose. EMI maps a workstation to every recipe in its
        // category, so registering any of the three machines would make "uses" on one host answer
        // with all three pages. The machine is already the recipe's catalyst, which is indexed per
        // recipe, so the key lands on exactly the page for the machine that was looked up.
        registry.addRecipe(page);
    }

    /**
     * Registry access for the AE keys.
     *
     * <p>Only needed when a recipe mentions an AE stack, and only resolvable once a level exists;
     * returning {@code null} simply leaves those slots empty instead of breaking the whole page.</p>
     */
    @Nullable
    private static HolderLookup.Provider registries() {
        var level = Minecraft.getInstance().level;
        return level == null ? null : level.registryAccess();
    }
}
