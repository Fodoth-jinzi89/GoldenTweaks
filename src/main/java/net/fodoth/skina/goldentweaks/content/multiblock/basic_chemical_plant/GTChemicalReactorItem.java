package net.fodoth.skina.goldentweaks.content.multiblock.basic_chemical_plant;

import net.fodoth.skina.goldentweaks.content.multiblock.common.GTMachineItem;
import net.minecraft.world.level.block.Block;

/**
 * The base kettle's item, which is the one machine with more than one authored shape.
 *
 * <p>Tier two wraps the same 3×3×3 machinery in a copper shell. The breakdown describes whichever
 * tier the tooltip is currently showing; {@link #shapeOf(int)} is where the two differ, so nothing
 * else in the item has to know there are two.</p>
 */
public class GTChemicalReactorItem extends GTMachineItem {

    /**
     * The copper decoration tier two adds around the machinery.
     *
     * <p>Counted from the authored schematic rather than estimated: the shell is 204 blocks across
     * twelve copper types, and the tooltip quotes the total because the player is buying a count,
     * not a shopping list.</p>
     */
    private static final int TIER_TWO_EXTRA_BLOCKS = 204;

    public GTChemicalReactorItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public int tierCount() {
        return 2;
    }

    /**
     * Tier two differs from tier one in exactly two figures: the extent grows to the shell's 9×9×7,
     * and the extra-block count stops being zero. The controller, the coil and every hatch line stay
     * as the base describes them, because the machinery inside is untouched — which is why this
     * builds on {@code super} rather than restating the list.
     */
    @Override
    protected Shape shapeOf(int tier) {
        Shape base = super.shapeOf(tier);
        if (tier < 2) {
            return base;
        }
        return new Shape(2, 9, 9, 7, base.controller(), base.coils(), base.shells(),
                TIER_TWO_EXTRA_BLOCKS, base.parts());
    }
}
