package net.fodoth.skina.goldentweaks.content.multiblock.common;

import net.fodoth.skina.goldentweaks.GoldenTweaks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;
import net.fodoth.skina.goldentweaks.content.multiblock.basic_chemical_plant.GTChemicalReactorOrientation;

/**
 * Builds a multiblock shape out of the blocks a player is carrying.
 *
 * <p>The structure file names each cell by symbol, and the projector fills in only the cells that
 * stand for casing. Ports are left alone: a port has a function and a facing, so the player has to
 * place those themselves. That distinction comes straight from the structure file — the port
 * symbol maps to the {@code multiblock/ports} tag — which is why the layout is read from
 * {@link GTMultiblockStructures} rather than from AMI's opaque pattern object.</p>
 */
public final class GTMultiblockBuilder {

    /** Tag whose members are ports; every other named cell is casing. */
    private static final TagKey<Block> PORTS =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("goldentweaks", "multiblock/ports"));

    /** Main inventory plus hotbar; armour and offhand are excluded. */
    private static final int MAIN_INVENTORY_SIZE = 36;

    private GTMultiblockBuilder() {
    }

    /**
     * Outcome of a build attempt.
     *
     * @param placed  how many casing blocks were placed
     * @param missing how many casing cells are still empty afterwards
     */
    public record Result(int placed, int missing) {
        /** True when the build could not finish, so the player still needs to see the gaps. */
        public boolean incomplete() {
            return this.missing > 0;
        }
    }

    /**
     * Fills every casing cell of the given structure that is currently empty.
     *
     * <p>Runs to completion even when the player runs out of blocks: whatever fits gets placed and
     * the rest is simply skipped, so a partial build still saves effort.</p>
     */
    public static Result build(Level level, BlockPos masterPos, GTMultiblockPattern layout,
                               Direction forwards, Direction up, boolean mirrored, Player player) {
        if (level.isClientSide) {
            return new Result(0, 0);
        }

        boolean creative = player.getAbilities().instabuild;

        GTMultiblockPattern.Master master = layout.master();
        // The same anchor the matcher uses, so the shape lands exactly where it will be validated.
        // frontTopLeft wants AMI indices, which are flipped relative to ours.
        BlockPos anchor = GTChemicalReactorOrientation.frontTopLeft(
                masterPos, forwards, up, mirrored,
                master.column(),
                layout.height() - 1 - master.layer(),
                layout.depth() - 1 - master.row());

        // Per cell, not per structure: a higher tier wraps its machinery in a decorative shell built
        // from a dozen block types, and each of those carries its own facing, so the state is
        // resolved per cell as well.
        Map<BlockPos, BlockState> targets = new LinkedHashMap<>();
        for (int layer = 0; layer < layout.height(); layer++) {
            for (int row = 0; row < layout.depth(); row++) {
                for (int column = 0; column < layout.width(); column++) {
                    if (!isCasing(layout, column, layer, row)) {
                        continue;
                    }
                    BlockState state = stateFor(layout, layout.symbolAt(column, layer, row),
                            forwards.getOpposite(), mirrored);
                    if (state == null) {
                        continue;
                    }
                    BlockPos pos = GTChemicalReactorOrientation.cell(
                            anchor, forwards, up, mirrored,
                            layout.height(), layout.depth(), column, layer, row);
                    if (pos.equals(masterPos)) {
                        continue;
                    }
                    // Only fill cells that are free. Anything already standing there — a port the
                    // player placed, or some unrelated block — is left untouched, so running the
                    // projector again never overwrites existing work.
                    if (!level.getBlockState(pos).canBeReplaced()) {
                        continue;
                    }
                    targets.put(pos, state);
                }
            }
        }

        int placed = 0;
        List<BlockPos> written = new ArrayList<>();
        for (Map.Entry<BlockPos, BlockState> target : targets.entrySet()) {
            BlockState state = target.getValue();
            if (!creative && !consume(player, state.getBlock())) {
                break;
            }
            level.setBlock(target.getKey(), state, Block.UPDATE_ALL);
            written.add(target.getKey());
            placed++;
        }

        // Second pass: let every block that derives its shape from its neighbours see the finished
        // shell. Fences and bars recompute their connection bits from the surroundings, so a state
        // written during the first pass describes an empty neighbourhood and leaves them unjoined.
        // One pass at the end is enough and costs nothing extra — the alternative is storing
        // connection bits in the structure file, which would go stale the moment a player removes one
        // block from a partially built shape.
        for (BlockPos pos : written) {
            BlockState current = level.getBlockState(pos);
            BlockState derived = Block.updateFromNeighbourShapes(current, level, pos);
            if (derived != current) {
                // Flag 2 only: the neighbours were already recalculated by the loop itself, and a
                // full update here would re-enter every one of them for each block.
                level.setBlock(pos, derived, Block.UPDATE_CLIENTS);
            }
        }

        if (!creative && placed > 0) {
            // One inventory refresh for the whole batch rather than one per block.
            player.getInventory().setChanged();
        }
        return new Result(placed, targets.size() - placed);
    }

    /**
     * Whether the builder should fill this cell.
     *
     * <p>A named cell is fillable unless it is a port tag — ports are the player's choice, since
     * each one carries a function. A plain block id is fillable too: a higher tier names its
     * decorative shell that way, one symbol per block type, so the build can place it.</p>
     */
    private static boolean isCasing(GTMultiblockPattern layout, int column, int layer, int row) {
        char symbol = layout.symbolAt(column, layer, row);
        if (layout.isWildcard(symbol)) {
            return false;
        }
        String key = layout.keyAt(symbol);
        if (key == null) {
            return false;
        }
        if (!key.startsWith("#")) {
            // A fixed block: included now that tiers decorate their shell this way. The host cell is
            // filtered by position instead, because it is named the same way.
            return true;
        }
        TagKey<Block> tag = TagKey.create(Registries.BLOCK,
                ResourceLocation.parse(key.substring(1)));
        return !tag.equals(PORTS);
    }

    /**
     * The block a single structure cell stands for.
     *
     * <p>Resolved per symbol rather than once for the whole structure: a shape may name several
     * casing symbols, and each cell should preview with what its own letter means.</p>
     *
     * <p>A tag resolves to its first member that is not a port. The casing tag deliberately also
     * contains the ports tag, so a cell accepting either is legal; drawing a port as shell filler
     * would mislead, and a port is placed by the player with a function in mind.</p>
     *
     * @return the block, or {@code null} when the symbol has no usable member
     */
    @Nullable
    public static Block casingFor(GTMultiblockPattern layout, char symbol) {
        if (layout.isWildcard(symbol)) {
            return null;
        }
        String key = layout.keyAt(symbol);
        if (key == null) {
            return null;
        }
        if (!key.startsWith("#")) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            return id == null ? null : BuiltInRegistries.BLOCK.get(id);
        }

        TagKey<Block> tag = TagKey.create(Registries.BLOCK, ResourceLocation.parse(key.substring(1)));
        if (tag.equals(PORTS)) {
            return null;
        }
        var holders = BuiltInRegistries.BLOCK.getTag(tag);
        if (holders.isEmpty()) {
            return null;
        }
        for (var holder : holders.get()) {
            Block candidate = holder.value();
            if (!candidate.defaultBlockState().is(PORTS)) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * The exact state a cell should hold, rotated into the machine's orientation.
     *
     * <p>The structure file is authored facing north, so a stair written as {@code facing=east} means
     * "east of the machine's own front", not east of the world. Vanilla's rotate would turn it about
     * the block's own axis, which is the wrong pivot here, so the horizontal direction is rebuilt
     * from the machine's frame instead.</p>
     *
     * <p>A symbol with no {@code state} keeps the block's default state, which is what every casing
     * and port symbol wants.</p>
     */
    @Nullable
    public static BlockState stateFor(GTMultiblockPattern layout, char symbol,
                                      Direction facing, boolean mirrored) {
        Block block = casingFor(layout, symbol);
        if (block == null) {
            return null;
        }

        BlockState parsed = applyDeclaredState(layout.stateAt(symbol), block);
        return reorient(parsed, facing, mirrored);
    }

    /**
     * Applies a {@code prop=value,...} list to a block's default state.
     *
     * <p>Hand-rolled rather than going through {@code BlockStateParser}: that parser wants a registry
     * lookup it resolves the block id against, and the id is already known here. Only the properties
     * the file names are set, so anything it leaves out keeps the default — which is what lets a
     * slab say {@code type=bottom} without having to spell out {@code waterlogged}.</p>
     *
     * <p>An unknown property or value is reported and skipped rather than throwing: one bad entry
     * should cost one cell, not the whole build.</p>
     */
    public static BlockState applyDeclaredState(@Nullable String declared, Block block) {
        BlockState state = block.defaultBlockState();
        if (declared == null) {
            return state;
        }

        String body = declared;
        int open = body.indexOf('[');
        if (open >= 0) {
            int close = body.lastIndexOf(']');
            body = close > open ? body.substring(open + 1, close) : body.substring(open + 1);
        }
        if (body.isBlank()) {
            return state;
        }

        for (String pair : body.split(",")) {
            int equals = pair.indexOf('=');
            if (equals < 0) {
                continue;
            }
            String name = pair.substring(0, equals).trim();
            String value = pair.substring(equals + 1).trim();
            state = withProperty(state, block, name, value);
        }
        return state;
    }

    /** Sets one property by name, or returns the state unchanged when it does not apply. */
    private static BlockState withProperty(BlockState state, Block block,
                                           String name, String value) {
        Property<?> property = block.getStateDefinition().getProperty(name);
        if (property == null) {
            GoldenTweaks.LOGGER.warn("[GT] Structure names unknown property '{}' on {}",
                    name, BuiltInRegistries.BLOCK.getKey(block));
            return state;
        }
        return setValue(state, property, value);
    }

    /** Sets a property from its text form, matched the way the command parser matches it. */
    private static <T extends Comparable<T>> BlockState setValue(BlockState state,
                                                                 Property<T> property,
                                                                 String text) {
        Optional<T> parsed = property.getValue(text);
        if (parsed.isEmpty()) {
            GoldenTweaks.LOGGER.warn("[GT] Structure names unknown value '{}' for property '{}'",
                    text, property.getName());
            return state;
        }
        return state.setValue(property, parsed.get());
    }

    /**
     * Carries a structure's declared directions into the frame the preview draws in.
     *
     * <p>The preview lays a structure out as {@code pos = (column, layer, row)} in a plain world,
     * with no host orientation involved. Working backwards through {@code cell()}, that layout is
     * exactly what a host with {@code forwards = north} would produce — that is, a host whose own
     * {@code facing} is south. So the preview is the {@code facing = SOUTH, mirrored = false} case,
     * and a declared direction has to be carried across with the same mapping the builder uses.</p>
     *
     * <p>Without this step a structure's own directions were read as if they were already world
     * directions, which rotates every authored block ninety degrees: north becomes south, east and
     * west stay put. The corner bolts are what made it visible — every one of them pointed inward
     * instead of out.</p>
     */
    public static BlockState reorientForPreview(BlockState state) {
        return reorient(state, Direction.SOUTH, false);
    }

    /**
     * Carries a state's directions from the file's frame into the machine's.
     *
     * <p>Three kinds of property can hold a direction and all are remapped: {@code facing} (stairs,
     * bolts, lanterns), {@code axis} (pillars, grates), and the four boolean connection bits a bar
     * carries (north/east/south/west). Everything else — a stair's shape, a slab's half, a lantern's
     * hanging bit, waterlogged — is either relative to a facing that already moved, or
     * axis-independent, so it is left as authored.</p>
     *
     * <p>The connection bits are stored in the structure file rather than left to be derived from
     * neighbours. Deriving them works in a real level, but the projection draws into a dummy world
     * that never runs a neighbour update, and recomputing there did not pick them up — the preview
     * showed a row of loose posts. Rotating the four bits together is the same mapping a single
     * {@code facing} gets, applied to each name.</p>
     */
    private static BlockState reorient(BlockState state, Direction facing, boolean mirrored) {
        BlockState result = state;
        if (result.hasProperty(BlockStateProperties.FACING)) {
            result = result.setValue(BlockStateProperties.FACING,
                    toWorld(result.getValue(BlockStateProperties.FACING), facing, mirrored));
        }
        if (result.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            result = result.setValue(BlockStateProperties.HORIZONTAL_FACING,
                    toWorld(result.getValue(BlockStateProperties.HORIZONTAL_FACING), facing, mirrored));
        }
        if (result.hasProperty(BlockStateProperties.AXIS)) {
            Direction.Axis authored = result.getValue(BlockStateProperties.AXIS);
            // An axis is a line, not a direction, so either end names it: rotating one end maps it.
            Direction oneEnd = authored == Direction.Axis.Y ? Direction.UP
                    : Direction.fromAxisAndDirection(authored, Direction.AxisDirection.POSITIVE);
            Direction.Axis mapped = toWorld(oneEnd, facing, mirrored).getAxis();
            result = result.setValue(BlockStateProperties.AXIS, mapped);
        }
        result = rotateConnections(result, facing, mirrored);
        return result;
    }

    /**
     * Rotates a block's four horizontal connection bits with the machine.
     *
     * <p>Read as a whole before anything is written: setting one bit while reading another would
     * let the first write corrupt the second, and a ninety-degree turn is a rotation of all four at
     * once rather than four independent moves.</p>
     *
     * <p>Only blocks that actually carry a full set are touched — bars, fences, panes, walls. A
     * block with a single {@code north} property is left alone, since that is not a connection
     * pattern.</p>
     */
    private static BlockState rotateConnections(BlockState state, Direction facing, boolean mirrored) {
        boolean[] authored = new boolean[4];
        Direction[] directions = {
                Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
        };
        boolean any = false;
        for (int i = 0; i < directions.length; i++) {
            BooleanProperty property = connectionProperty(directions[i]);
            if (property == null || !state.hasProperty(property)) {
                return state;
            }
            authored[i] = state.getValue(property);
            any = true;
        }
        if (!any) {
            return state;
        }

        BlockState result = state;
        for (int i = 0; i < directions.length; i++) {
            // The machine's direction is where this file direction ends up, so read the bit back
            // from the authored one that lands there.
            Direction target = toWorld(directions[i], facing, mirrored);
            result = result.setValue(connectionProperty(directions[i]), authored[indexOf(target)]);
        }
        return result;
    }

    /** The connection property for a horizontal direction, or {@code null} for up and down. */
    @Nullable
    private static BooleanProperty connectionProperty(Direction direction) {
        return switch (direction) {
            case NORTH -> BlockStateProperties.NORTH;
            case EAST -> BlockStateProperties.EAST;
            case SOUTH -> BlockStateProperties.SOUTH;
            case WEST -> BlockStateProperties.WEST;
            default -> null;
        };
    }

    /** Index into the north/east/south/west arrays. */
    private static int indexOf(Direction direction) {
        return switch (direction) {
            case NORTH -> 0;
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
    }

    /**
     * Maps a direction authored in the file into the machine's frame.
     *
     * <p>The file's north is {@code -forwards} and its east is {@code right}, because the rows run
     * from the machine's front backwards. Both are derived from {@code forwards} and {@code up}
     * rather than from a yaw angle, which is what lets a mirrored machine come out right: a mirror
     * is a reflection, and no rotation can express one.</p>
     */
    private static Direction toWorld(Direction authored, Direction facing, boolean mirrored) {
        Direction forwards = GTChemicalReactorOrientation.patternForwards(facing);
        Direction up = GTChemicalReactorOrientation.baseUp(facing);
        Direction right = GTChemicalReactorOrientation.right(forwards, up);
        if (mirrored) {
            right = right.getOpposite();
        }
        return switch (authored) {
            case NORTH -> forwards.getOpposite();
            case SOUTH -> forwards;
            case EAST -> right;
            case WEST -> right.getOpposite();
            case UP -> up;
            case DOWN -> up.getOpposite();
        };
    }

    /**
     * The block used as casing, resolved from whatever the structure calls its casing.
     *
     * <p>The casing tag includes the ports tag, so taking "the first block in the tag" could pick a
     * port block and build the whole shell out of it. Members that belong to the ports tag are
     * therefore skipped, and the first remaining block wins.</p>
     *
     * <p>Shared with the projection, which draws its ghost blocks from the same answer: a preview
     * that disagreed with what the builder would place would be worse than no preview.</p>
     */
    public static Block casingBlock(GTMultiblockPattern layout) {
        for (char symbol : layout.symbols()) {
            String key = layout.keyAt(symbol);
            if (key == null || !key.startsWith("#")) {
                continue;
            }
            TagKey<Block> tag = TagKey.create(Registries.BLOCK,
                    ResourceLocation.parse(key.substring(1)));
            if (tag.equals(PORTS)) {
                continue;
            }
            var holders = BuiltInRegistries.BLOCK.getTag(tag);
            if (holders.isEmpty()) {
                continue;
            }
            for (var holder : holders.get()) {
                Block candidate = holder.value();
                if (!candidate.defaultBlockState().is(PORTS)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    /**
     * Takes one matching block from the player's main inventory.
     *
     * <p>Only the thirty-six main and hotbar slots are searched:
     * {@code getContainerSize()} also counts armour and offhand, and pulling casing out of an
     * armour slot would be surprising.</p>
     */
    private static boolean consume(Player player, Block type) {
        var inventory = player.getInventory();
        int slots = Math.min(inventory.getContainerSize(), MAIN_INVENTORY_SIZE);
        for (int slot = 0; slot < slots; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
                continue;
            }
            if (!blockItem.getBlock().equals(type)) {
                continue;
            }
            stack.shrink(1);
            return true;
        }
        return false;
    }
}
