package net.fodoth.skina.goldentweaks.content.multiblock.common;

import net.fodoth.skina.goldentweaks.content.multiblock.port.GTPortKind;
import net.weibai.avaritia_more_items.common.blocks.abstracts.multiblock.port.PortMode;
import org.jetbrains.annotations.Nullable;

/**
 * The families the structure page's block picker offers, one entry per kind and direction.
 *
 * <p>Derived from the port enums rather than listed by hand, so a new port kind appears in the
 * picker as soon as it is registered. The order is fixed and matters: the picker builds its first
 * column by walking this enum, and a stable order keeps the icons where the player expects them
 * between openings.</p>
 *
 * <p>A family is a <em>label</em>, not a capability. {@link GTPortPlaceholderBlock} carries one so
 * the picker can ask "which real ports belong under this icon", and nothing in the machine ever
 * reads it.</p>
 */
public enum GTPortFamily {

    /**
     * Every input the cell accepts, with no kind claimed.
     *
     * <p>Drawn with the blank input art, and its second level lists the union of every input family's
     * ports. It exists because a player often knows they want "a hatch here" long before they have
     * decided which kind — and because the blank art already reads as a place-holder.</p>
     *
     * <p>Input and output stay apart even here: the blank art itself is drawn in two colours, one per
     * direction, so a single "any" tile would have to pick one and would then be wrong half the
     * time.</p>
     */
    ANY_INPUT(GTPortKind.ITEM, PortMode.INPUT, true),

    /** Every output the cell accepts; see {@link #ANY_INPUT}. */
    ANY_OUTPUT(GTPortKind.ITEM, PortMode.OUTPUT, true),

    ITEM_INPUT(GTPortKind.ITEM, PortMode.INPUT),
    ITEM_OUTPUT(GTPortKind.ITEM, PortMode.OUTPUT),
    FLUID_INPUT(GTPortKind.FLUID, PortMode.INPUT),
    FLUID_OUTPUT(GTPortKind.FLUID, PortMode.OUTPUT),
    ENERGY_INPUT(GTPortKind.ENERGY, PortMode.INPUT),
    ENERGY_OUTPUT(GTPortKind.ENERGY, PortMode.OUTPUT),
    CHEMICAL_INPUT(GTPortKind.CHEMICAL, PortMode.INPUT),
    CHEMICAL_OUTPUT(GTPortKind.CHEMICAL, PortMode.OUTPUT),
    ESSENTIA_INPUT(GTPortKind.ESSENTIA, PortMode.INPUT),
    ESSENTIA_OUTPUT(GTPortKind.ESSENTIA, PortMode.OUTPUT),
    GENERAL_INPUT(GTPortKind.GENERAL, PortMode.INPUT),
    GENERAL_OUTPUT(GTPortKind.GENERAL, PortMode.OUTPUT);

    /** The kind this family covers. Meaningless for the ANY families, which cover every kind. */
    private final GTPortKind kind;

    /** The direction this family covers. Every family has one, including the ANY ones. */
    private final PortMode mode;

    /**
     * Whether this family stands for every kind in its direction.
     *
     * <p>Kept apart from {@link #kind} rather than encoded as a null there: the picker compares kinds
     * when it filters ports, and a null would make that comparison its own special case at every call
     * site instead of one flag checked once.</p>
     */
    private final boolean unrestricted;

    GTPortFamily(GTPortKind kind, PortMode mode) {
        this(kind, mode, false);
    }

    GTPortFamily(GTPortKind kind, PortMode mode, boolean unrestricted) {
        this.kind = kind;
        this.mode = mode;
        this.unrestricted = unrestricted;
    }

    /** Whether this family stands for every port in its direction rather than one kind. */
    public boolean unrestricted() {
        return this.unrestricted;
    }

    public GTPortKind kind() {
        return this.kind;
    }

    public PortMode mode() {
        return this.mode;
    }

    /** Id fragment used in the block and item ids. */
    public String id() {
        if (this.unrestricted) {
            return "any_" + this.mode.name().toLowerCase(java.util.Locale.ROOT);
        }
        return this.kind.id() + "_" + this.mode.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Translation key for the family's display name. */
    public String nameKey() {
        return "block.goldentweaks.port_placeholder." + id();
    }

    /**
     * The family a real port belongs to.
     *
     * <p>Used the other way round as well: the picker asks this of the cell's current block so it can
     * highlight the family that is already there.</p>
     */
    @Nullable
    public static GTPortFamily of(GTPortKind kind, PortMode mode) {
        for (GTPortFamily family : values()) {
            // The ANY families carry a kind only so they have one to show; they must not answer for
            // a specific port, or a real item bus would report itself as "any".
            if (!family.unrestricted && family.kind == kind && family.mode == mode) {
                return family;
            }
        }
        return null;
    }
}
