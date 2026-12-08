package net.fodoth.skina.goldentweaks.content.multiblock.common;

/**
 * A stand-in part that names a family of ports without being one.
 *
 * <p>The structure page's block picker lists what a wall cell can hold. Listing every real port
 * would mean well over a hundred entries — six kinds, two modes, fifteen tiers — most of which are
 * minor variants of each other. This block stands for one family, so the picker shows a short first
 * column and expands the real ports only once a family is chosen.</p>
 *
 * <p>It is a real block with a real item, because the first column is built out of slot widgets and
 * a slot needs an item behind it. Placing one puts a plain casing in the world: it carries no
 * capability and no block entity, so it can never be mistaken for a working part.</p>
 */
public class GTPortPlaceholderBlock extends GTShellBlock {

    private final GTPortFamily family;

    public GTPortPlaceholderBlock(Properties properties, GTPortFamily family) {
        super(properties, "OMNIDIRECTIONAL");
        this.family = family;
    }

    public GTPortFamily family() {
        return this.family;
    }
}
