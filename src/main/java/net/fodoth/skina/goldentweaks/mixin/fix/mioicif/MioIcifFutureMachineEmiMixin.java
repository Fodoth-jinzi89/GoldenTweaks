package net.fodoth.skina.goldentweaks.mixin.fix.mioicif;

import dev.emi.emi.screen.EmiScreenBase;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps EMI out of Singularity Iteration's futures machine window.
 *
 * <p>That window is an ordinary container screen, so EMI treats it as a crafting window and lays its
 * search bar and item sidebar over its own panels — where they also swallow clicks meant for the
 * machine. A market terminal has no crafting grid to fill, so the overlay is only ever in the way.</p>
 *
 * <p><b>Why this is patched here.</b> {@code EmiScreenBase.of} is the single place EMI asks "is this
 * screen mine", and everything downstream follows it: the sidebar is not drawn when the answer is
 * empty, and none of EMI's input is bound either. There is no public way to make that answer empty —
 * a bounds provider returning empty bounds is explicitly skipped by both the per-class and the
 * generic lookup, and the screen then falls through to EMI's default handling for container
 * screens.</p>
 *
 * <p>{@link #EMPTY} is EMI's own "no screen" instance, the same one it returns for a null screen, so
 * this reuses its existing meaning rather than inventing a second one.</p>
 */
@Mixin(value = EmiScreenBase.class, remap = false)
public abstract class MioIcifFutureMachineEmiMixin {

    @Shadow
    @Final
    private static EmiScreenBase EMPTY;

    @Inject(method = "of", at = @At("HEAD"), cancellable = true)
    private static void gt$hideFromEmi(Screen screen, CallbackInfoReturnable<EmiScreenBase> cir) {
        if (screen != null && gt$isFuturesMachine(screen.getClass().getName())) {
            cir.setReturnValue(EMPTY);
        }
    }

    /** Matched by name so this mixin keeps working even if the screen is renamed away. */
    private static boolean gt$isFuturesMachine(String className) {
        return "com.miophas.singularity_iteration.common.client.screen.mio_icif_gui_future_elc"
                .equals(className);
    }
}
