package net.fodoth.skina.goldentweaks.content.multiblock.common;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * A multiblock coil: a casing that can be lit, and glows when it is.
 *
 * <p>Two things change with {@link #LIT}. The model switches between the cold and the lit art, and
 * the block emits light. Both are read from the same property, so a coil can never show lit art
 * without glowing or the other way round.</p>
 *
 * <p><b>Why the casing is not this block.</b> Connected textures are resolved per block id — the
 * behaviour looks for {@code <blockid>_ctm} — so one block can only ever have one connected sheet.
 * The lit art is a different sheet, so it belongs to a different block, and this one hands back
 * whichever of the two its state calls for. The pair is registered alongside this block; the ids
 * are passed in rather than looked up, so nothing here has to know the registry layout.</p>
 */
public class GTCoilBlock extends GTShellBlock {

    /** Whether the coil is powered and glowing. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    /** Light level while lit, one below a torch. */
    public static final int LIT_LIGHT = 14;

    private final Block unlitCasing;

    private final Block litCasing;

    public GTCoilBlock(Properties properties, String ctLayout, Block unlitCasing, Block litCasing) {
        super(properties, ctLayout);
        this.unlitCasing = unlitCasing;
        this.litCasing = litCasing;
        registerDefaultState(this.stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }

    /**
     * The casing this state draws — the lit or the unlit one, never this block.
     *
     * <p>Each of the two carries its own connected sheet, which is the point of splitting them.</p>
     */
    @Override
    public Block gtCasing(BlockState state) {
        return state.getValue(LIT) ? this.litCasing : this.unlitCasing;
    }
}
