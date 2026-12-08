package net.fodoth.skina.goldentweaks.content.multiblock.common;

import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Which tier of a machine the hovered tooltip is describing.
 *
 * <p>{@code Item.appendHoverText} is given no input state and no clock, so a breakdown that cycles
 * has to keep its own. The clock is advanced from {@link #tier} itself, which the tooltip calls
 * once per frame while it is on screen: the tooltip is then both the reason the cycle runs and the
 * thing that reads it, and the two cannot disagree about which stack is being described.</p>
 *
 * <p>Driving it from the client tick was the first attempt and did not work: the tick knows the
 * <em>held</em> stack, while the tooltip describes the <em>hovered</em> one, and those differ as
 * soon as the pointer is over a hotbar slot that is not selected.</p>
 */
public final class GTStructureTierPreview {

    /** How long each tier stays on screen. */
    private static final long CYCLE_MS = 2_000L;

    /** The item the current cycle belongs to, or {@code null} when nothing has been described yet. */
    @Nullable
    private static ItemStack owner;

    private static int tier = 1;

    /** When the tier now showing started showing. */
    private static long shownAt;

    private GTStructureTierPreview() {
    }

    /**
     * The tier to describe for this stack, advancing the cycle when its dwell time has passed.
     *
     * <p>Restarts whenever the described stack changes, so a fresh hover opens on tier one instead
     * of resuming wherever the previous machine left off.</p>
     */
    public static int tier(ItemStack stack, int tierCount) {
        if (tierCount <= 1) {
            return 1;
        }

        long now = System.currentTimeMillis();
        if (!sameItem(owner, stack)) {
            owner = stack.copyWithCount(1);
            tier = 1;
            shownAt = now;
            return 1;
        }

        long elapsed = now - shownAt;
        if (elapsed >= CYCLE_MS) {
            // Integer division rather than one step at a time: a stalled frame or a paused game must
            // not leave the cycle permanently behind the clock.
            long steps = elapsed / CYCLE_MS;
            shownAt += steps * CYCLE_MS;
            tier = (int) ((tier - 1 + steps) % tierCount) + 1;
        }
        return Math.max(1, Math.min(tierCount, tier));
    }

    /** Forgets the cycle, so the next hover starts at tier one. */
    public static void reset() {
        owner = null;
        tier = 1;
        shownAt = 0L;
    }

    private static boolean sameItem(@Nullable ItemStack left, ItemStack right) {
        return left != null && !left.isEmpty() && ItemStack.isSameItem(left, right);
    }
}
