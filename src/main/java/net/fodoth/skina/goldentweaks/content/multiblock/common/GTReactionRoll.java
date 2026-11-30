package net.fodoth.skina.goldentweaks.content.multiblock.common;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Rolls a reaction's chances, once per run and once per entry.
 *
 * <p>The roll is deliberately made here rather than inside the matcher or the delivery code. A run
 * has to consume and produce exactly what was rolled for it: the inputs are drawn at the moment the
 * craft starts, the products are handed over when it finishes, and the GUI previews the products in
 * between. Rolling again at any of those points would let a craft take one set of ingredients and
 * deliver another.</p>
 *
 * <p><b>One roll covers every copy.</b> A run of ten copies rolls each entry once and then consumes
 * or produces ten times the entry's amount, or nothing at all. Rolling per copy instead would turn a
 * {@code 1%} output into "practically one in ten" at a batch of ten, which is the opposite of what a
 * rare drop should feel like.</p>
 */
public final class GTReactionRoll {

    private GTReactionRoll() {
    }

    /**
     * The inputs a run actually consumes.
     *
     * <p>Only entries that win their roll are kept. The entries that lose it are still required to
     * start the craft — matching is deliberately done against the full list, so a {@code 0} chance
     * entry acts as a catalyst that must be present but is never spent.</p>
     *
     * @return the surviving entries, or {@code null} when nothing survived and there is therefore
     *         nothing to consume
     */
    @Nullable
    public static List<GTReactionStack> consumed(List<GTReactionStack> inputs, RandomSource random) {
        List<GTReactionStack> kept = new ArrayList<>(inputs.size());
        for (GTReactionStack entry : inputs) {
            if (entry.joins(random.nextDouble())) {
                kept.add(entry);
            }
        }
        return kept.isEmpty() ? null : kept;
    }

    /**
     * The outputs a run actually produces, with the losers dropped.
     *
     * <p>Returned as a list rather than filtered into the recipe so the callers can hold it for the
     * whole craft: the delivery at the end and the GUI preview in between must agree.</p>
     */
    public static List<GTReactionStack> produced(List<GTReactionStack> outputs, RandomSource random) {
        List<GTReactionStack> kept = new ArrayList<>(outputs.size());
        for (GTReactionStack entry : outputs) {
            if (entry.joins(random.nextDouble())) {
                kept.add(entry);
            }
        }
        return kept;
    }

    /**
     * Writes a rolled list so a craft that is saved and reloaded still hands over what it rolled.
     *
     * <p>Only the surviving entries are written, which is what carries the roll across the save: the
     * reader rebuilds the list exactly as it was, and nothing is re-rolled on load.</p>
     */
    public static void write(CompoundTag parent, String key, @Nullable List<GTReactionStack> stacks) {
        if (stacks == null) {
            return;
        }
        ListTag list = new ListTag();
        for (GTReactionStack stack : stacks) {
            list.add(writeOne(stack));
        }
        parent.put(key, list);
    }

    private static CompoundTag writeOne(GTReactionStack stack) {
        CompoundTag tag = new CompoundTag();
        tag.putString("kind", stack.kind().name());
        tag.putString("id", stack.id().toString());
        tag.putLong("amount", stack.amount());
        stack.tag().ifPresent(extra -> tag.put("tag", extra));
        return tag;
    }

    /**
     * Reads a rolled list back, or {@code null} for an absent or unreadable one.
     *
     * <p>An empty list is written when every entry lost its roll, so a present-but-empty list must
     * read back as "nothing survives" rather than as "nothing was ever rolled".</p>
     */
    @Nullable
    public static List<GTReactionStack> read(CompoundTag parent, String key) {
        if (!parent.contains(key, Tag.TAG_LIST)) {
            return null;
        }
        ListTag list = parent.getList(key, Tag.TAG_COMPOUND);
        List<GTReactionStack> stacks = new ArrayList<>(list.size());
        for (int index = 0; index < list.size(); index++) {
            CompoundTag tag = list.getCompound(index);
            GTReactionStack.Kind kind;
            try {
                kind = GTReactionStack.Kind.valueOf(tag.getString("kind"));
            } catch (IllegalArgumentException unknown) {
                continue;
            }
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("id"));
            if (id == null) {
                continue;
            }
            CompoundTag extra = tag.contains("tag", Tag.TAG_COMPOUND) ? tag.getCompound("tag") : null;
            stacks.add(new GTReactionStack(kind, id, tag.getLong("amount"),
                    extra == null ? Optional.empty() : Optional.of(extra)));
        }
        return stacks;
    }
}
