package net.fodoth.skina.goldentweaks.mixin.fix.emi;

import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.screen.RecipeScreen;
import dev.emi.emi.screen.WidgetGroup;
import net.fodoth.skina.goldentweaks.content.multiblock.recipe.client.GTChemicalReactionPagedGrid;
import net.fodoth.skina.goldentweaks.content.multiblock.recipe.client.GTStructureCandidateColumn;
import net.fodoth.skina.goldentweaks.content.multiblock.recipe.client.GTStructureTierSlider;
import net.fodoth.skina.goldentweaks.content.multiblock.recipe.client.GTStructurePreview;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Delivers the wheel and drag to the reaction page's own paged grids.
 *
 * <p>EMI only forwards {@code mouseClicked} and {@code keyPressed} to recipe widgets — its
 * {@code Widget} base class has no scroll or drag hooks at all — so a widget that pages its own
 * contents can never see either event. {@code RecipeScreen.mouseScrolled} would otherwise turn the
 * wheel into "next recipe", which is exactly wrong while the pointer is over a paged grid.</p>
 *
 * <p>The hit test is done in the widget group's own coordinates, because widget rectangles are
 * relative to the group that owns them, while the screen reports absolute mouse positions. This
 * mirrors what {@code TmrvRecipeScreenScrollMixin} already does for the JEI-aspect source page.</p>
 */
@Mixin(value = RecipeScreen.class, remap = false)
public abstract class GTChemicalReactionScrollMixin {

    /** Fractional wheel movement is accumulated; only whole pages are applied. */
    @Unique
    private static double gt$chemicalScrollAccumulator;

    @Shadow
    private List<WidgetGroup> currentPage;

    /**
     * Converts the screen's mouse position into the widget's own coordinate space.
     *
     * <p>EMI renders a recipe group at whatever scale fits the panel, so a group's on-screen size
     * need not equal the recipe's logical size. Dividing by that ratio is what makes a hit test
     * against a widget's own {@code x}/{@code y} land where the player sees the widget.</p>
     */
    @Unique
    private static double[] gt$toWidgetSpace(WidgetGroup group, double mouseX, double mouseY,
                                             int logicalWidth, int logicalHeight) {
        int onScreenWidth = group.getWidth();
        int onScreenHeight = group.getHeight();
        double scaleX = onScreenWidth > 0 ? onScreenWidth / (double) logicalWidth : 1.0;
        double scaleY = onScreenHeight > 0 ? onScreenHeight / (double) logicalHeight : 1.0;
        return new double[]{
                (mouseX - group.x()) / scaleX,
                (mouseY - group.y()) / scaleY
        };
    }

    @Unique
    private static GTChemicalReactionPagedGrid gt$gridAt(WidgetGroup group, double mouseX, double mouseY) {
        double localX = mouseX - group.x();
        double localY = mouseY - group.y();

        for (Widget widget : group.widgets) {
            if (widget instanceof GTChemicalReactionPagedGrid grid
                    && grid.getBounds().contains((int) localX, (int) localY)) {
                return grid;
            }
        }
        return null;
    }

    /** The structure page's candidate column under the pointer, if any. */
    @Unique
    private static GTStructureCandidateColumn gt$columnAt(WidgetGroup group, double mouseX, double mouseY) {
        for (Widget widget : group.widgets) {
            if (!(widget instanceof GTStructureCandidateColumn.Holder holder)) {
                continue;
            }
            GTStructureCandidateColumn column = holder.column();
            double[] local = gt$toWidgetSpace(group, mouseX, mouseY,
                    GTStructurePreview.WIDTH, GTStructurePreview.HEIGHT);
            if (column.getBounds().contains((int) local[0], (int) local[1])) {
                return column;
            }
        }
        return null;
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void gt$scrollReactionGrids(double mouseX, double mouseY, double horizontalAmount,
                                        double verticalAmount, CallbackInfoReturnable<Boolean> cir) {
        if (verticalAmount == 0.0 || this.currentPage == null) {
            return;
        }

        for (WidgetGroup group : this.currentPage) {
            // The candidate column scrolls its own list, one row per notch. Divided by the group's
            // scale, because EMI renders a page at whatever size fits the panel.
            GTStructureCandidateColumn column = gt$columnAt(group, mouseX, mouseY);
            if (column != null) {
                double[] local = gt$toWidgetSpace(group, mouseX, mouseY,
                        GTStructurePreview.WIDTH, GTStructurePreview.HEIGHT);
                column.mouseScrolled(local[0], local[1], verticalAmount);
                cir.setReturnValue(true);
                return;
            }

            GTChemicalReactionPagedGrid grid = gt$gridAt(group, mouseX, mouseY);
            if (grid == null) {
                continue;
            }

            gt$chemicalScrollAccumulator += verticalAmount;
            int pages = (int) gt$chemicalScrollAccumulator;
            gt$chemicalScrollAccumulator -= pages;
            if (pages != 0) {
                grid.scrollPages(-pages);
            }

            // Consume the event even when it did not add up to a whole page, otherwise EMI would
            // switch recipes from under the pointer.
            cir.setReturnValue(true);
            return;
        }
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void gt$dragReactionScrollbar(double mouseX, double mouseY, int button,
                                          double dragX, double dragY, CallbackInfoReturnable<Boolean> cir) {
        if (this.currentPage == null) {
            return;
        }

        for (WidgetGroup group : this.currentPage) {
            // The structure page's tier slider: dragging it picks a tier, the same as clicking.
            GTStructureTierSlider slider = gt$sliderAt(group, mouseX, mouseY);
            if (slider != null) {
                double[] local = gt$toWidgetSpace(group, mouseX, mouseY,
                        GTStructurePreview.WIDTH, GTStructurePreview.HEIGHT);
                slider.pickAt((int) local[0]);
                cir.setReturnValue(true);
                return;
            }

            GTChemicalReactionPagedGrid grid = gt$gridAt(group, mouseX, mouseY);
            if (grid == null) {
                continue;
            }
            if (grid.scrollTo(mouseX - group.x(), mouseY - group.y())) {
                cir.setReturnValue(true);
                return;
            }
        }
    }

    /** The tier slider under the pointer, if the pointer is on the structure page's control. */
    @Unique
    private static GTStructureTierSlider gt$sliderAt(WidgetGroup group, double mouseX, double mouseY) {
        GTStructureTierSlider found = null;
        for (Widget widget : group.widgets) {
            if (widget instanceof GTStructureTierSlider slider) {
                found = slider;
                break;
            }
        }
        if (found == null) {
            return null;
        }
        double[] local = gt$toWidgetSpace(group, mouseX, mouseY,
                GTStructurePreview.WIDTH, GTStructurePreview.HEIGHT);
        return found.getBounds().contains((int) local[0], (int) local[1]) ? found : null;
    }
}
