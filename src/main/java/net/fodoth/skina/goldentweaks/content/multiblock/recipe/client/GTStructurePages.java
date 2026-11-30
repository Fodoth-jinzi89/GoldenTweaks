package net.fodoth.skina.goldentweaks.content.multiblock.recipe.client;

/**
 * Whether the structure page can be offered at all.
 *
 * <p>Separate from {@link GTStructureJeiCategory} on purpose: that class extends LDLib2's
 * {@code ModularUIRecipeCategory}, so touching it resolves LDLib2 classes while the class is loaded.
 * A guard inside it would therefore run too late — the failure would happen at load, before any
 * method body executes. Asking here instead keeps the check on a class that names nothing optional.
 */
public final class GTStructurePages {

    private GTStructurePages() {
    }

    /** Whether LDLib2 is on the classpath, which is what the structure page is built from. */
    public static boolean available() {
        try {
            Class.forName("com.lowdragmc.lowdraglib2.gui.ui.elements.Scene", false,
                    GTStructurePages.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException absent) {
            return false;
        }
    }
}
