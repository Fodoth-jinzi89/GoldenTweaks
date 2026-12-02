package net.fodoth.skina.goldentweaks.content.multiblock.recipe.client;

import net.fodoth.skina.goldentweaks.content.multiblock.common.GTMultiblockBuilder;
import net.fodoth.skina.goldentweaks.content.multiblock.common.GTMultiblockPattern;
import net.fodoth.skina.goldentweaks.content.multiblock.common.GTMultiblockStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A structure laid out in world coordinates, ready to be dropped into a preview world.
 *
 * <p>Kept free of LDLib2 so the shape can be inspected and counted without a GUI: the XEI page
 * builds the scene from this, and the material list is derived from the same cells. That way the
 * blocks a page draws and the ingredients it quotes cannot drift apart.</p>
 *
 * <p>Coordinates start at the origin and grow east, up and south, matching the structure file's own
 * axes. The controller sits wherever the file puts its master symbol.</p>
 *
 * <p>The cells are mutable on purpose: a player may swap a wall block for one of the ports that
 * position accepts, and both the scene and the material list have to follow. {@link #replace} is the
 * only way in, so the two can never disagree.</p>
 */
public final class GTStructureModel {

    /** One block of the structure, at its own world coordinate. */
    public record Cell(BlockPos pos, BlockState state, List<ItemStack> candidates) {
    }

    /** How many of one block the whole structure needs. */
    public record Ingredient(ItemStack display, int count) {
    }

    private final List<Cell> cells;

    private final BlockPos controller;

    private final int width;

    private final int height;

    private final int depth;

    /** Recomputed by {@link #replace}; the one field that follows the edits. */
    private List<Ingredient> ingredients;

    /**
     * The block a shell position shows.
     *
     * <p>A structure file marks its wall cells with a tag that deliberately also accepts ports: the
     * player may put a hatch there. Previewing whichever member the tag happens to list first
     * therefore drew a wall of item ports. The shell is what the player actually fills the wall
     * with, so the page names it explicitly.</p>
     */
    private static final ResourceLocation SHELL_ID =
            ResourceLocation.fromNamespaceAndPath("goldentweaks", "shell_pe");

    /**
     * AMI's namespace.
     *
     * <p>Its ports are registered into the same {@code c:multiblock} tags ours are, and that mod is
     * dropping them, so they are filtered out of the candidate lists rather than offered as parts
     * the player could pick.</p>
     */
    private static final String AMI_NAMESPACE = "avaritia_more_items";

    /**
     * Reads a structure file into a model.
     *
     * @param structureId the structure's id, e.g. {@code goldentweaks:chemical_reactor}
     * @return the model, or {@code null} when the file is missing or names an unknown block
     */
    @Nullable
    public static GTStructureModel of(ResourceLocation structureId) {
        GTMultiblockPattern pattern;
        try {
            pattern = GTMultiblockStructures.layout(structureId);
        } catch (RuntimeException missing) {
            // Nothing loaded yet, or the file was rejected: a page without a preview is better than
            // a crashed recipe list.
            return null;
        }
        if (pattern == null) {
            return null;
        }

        Block shell = BuiltInRegistries.BLOCK.getOptional(SHELL_ID).orElse(null);

        List<Cell> cells = new ArrayList<>();

        for (int layer = 0; layer < pattern.height(); layer++) {
            for (int row = 0; row < pattern.depth(); row++) {
                for (int column = 0; column < pattern.width(); column++) {
                    char symbol = pattern.symbolAt(column, layer, row);
                    if (pattern.isWildcard(symbol)) {
                        // The wildcard means "anything may go here"; drawing a placeholder would be
                        // a lie, and counting it would inflate the material list.
                        continue;
                    }
                    BlockState state = resolve(pattern.keyAt(symbol), pattern.stateAt(symbol), shell);
                    if (state == null) {
                        continue;
                    }
                    // Rows run north to south and layers bottom up, so the row index is the Z offset
                    // and the layer index the Y one.
                    BlockPos pos = new BlockPos(column, layer, row);
                    // A declared state was authored in the structure file's own frame, which the
                    // preview's plain (column, layer, row) layout does not share — so its directions
                    // have to be carried across. A symbol that pins no orientation is instead turned
                    // to face the camera, which is what makes the controller read as a machine
                    // rather than a blank wall.
                    BlockState drawn = pattern.stateAt(symbol) == null
                            ? faceCamera(state)
                            : GTMultiblockBuilder.reorientForPreview(state);
                    cells.add(new Cell(pos, drawn, candidates(pattern.keyAt(symbol))));
                }
            }
        }

        if (cells.isEmpty()) {
            return null;
        }

        GTMultiblockPattern.Master master = pattern.master();
        BlockPos controller = new BlockPos(master.column(), master.layer(), master.row());

        return new GTStructureModel(cells, controller,
                pattern.width(), pattern.height(), pattern.depth());
    }

    private GTStructureModel(List<Cell> cells, BlockPos controller, int width, int height, int depth) {
        this.cells = cells;
        this.controller = controller;
        this.width = width;
        this.height = height;
        this.depth = depth;
        this.ingredients = tally(cells);
    }

    /** Counts the current cells, so the material list always matches what is drawn. */
    private static List<Ingredient> tally(List<Cell> cells) {
        // Keyed by block, not by ItemStack: a stack carries a count and a mutable component map, so
        // two stacks of the same block do not reliably compare equal and the tally would split into
        // one entry per cell.
        Map<Block, Integer> counted = new LinkedHashMap<>();
        for (Cell cell : cells) {
            counted.merge(cell.state().getBlock(), 1, Integer::sum);
        }
        List<Ingredient> ingredients = new ArrayList<>(counted.size());
        for (Map.Entry<Block, Integer> entry : counted.entrySet()) {
            ingredients.add(new Ingredient(new ItemStack(entry.getKey()), entry.getValue()));
        }
        return List.copyOf(ingredients);
    }

    /**
     * Swaps one cell for a block the player picked, and recalculates the material list.
     *
     * <p>Only a block this position already accepts is allowed: the structure file is the authority
     * on what a cell may hold, and quietly writing anything else would advertise a build that does
     * not form.</p>
     *
     * @return whether anything changed
     */
    public boolean replace(BlockPos pos, Block block) {
        for (int index = 0; index < this.cells.size(); index++) {
            Cell cell = this.cells.get(index);
            if (!cell.pos().equals(pos) || cell.state().getBlock() == block) {
                continue;
            }
            boolean allowed = cell.candidates().stream()
                    .anyMatch(stack -> stack.getItem() instanceof BlockItem item
                            && item.getBlock() == block);
            if (!allowed) {
                return false;
            }
            this.cells.set(index, new Cell(pos, faceCamera(block.defaultBlockState()), cell.candidates()));
            this.ingredients = tally(this.cells);
            return true;
        }
        return false;
    }

    /** Every cell, in the order the structure file listed them. */
    public List<Cell> cells() {
        return this.cells;
    }

    /** Where the controller sits. */
    public BlockPos controller() {
        return this.controller;
    }

    public int width() {
        return this.width;
    }

    public int height() {
        return this.height;
    }

    public int depth() {
        return this.depth;
    }

    /** The blocks the structure needs, one entry per distinct block. */
    public List<Ingredient> ingredients() {
        return this.ingredients;
    }

    /**
     * Every block the structure file accepts at one position.
     *
     * <p>A {@code #tag} key is a family — the casing tag lists ports as well as the shell, because a
     * player may put a hatch there — so this expands the tag. An explicit block id yields itself
     * alone.</p>
     *
     * <p>Two edits are applied to the result. AMI's own multiblock ports are dropped: that mod
     * registers them into the same {@code c:multiblock} tags and plans to remove them, so offering
     * them here would advertise parts that are going away. And the shell is moved to the front,
     * because it is what a wall is made of — the ports are the exception a player picks on purpose,
     * not the default the list should suggest.</p>
     */
    private static List<ItemStack> candidates(@Nullable String key) {
        if (key == null) {
            return List.of();
        }
        if (key.startsWith("#")) {
            ResourceLocation tagId = ResourceLocation.tryParse(key.substring(1));
            if (tagId == null) {
                return List.of();
            }
            TagKey<Block> tag = TagKey.create(Registries.BLOCK, tagId);
            List<ItemStack> shells = new ArrayList<>();
            List<ItemStack> others = new ArrayList<>();
            BuiltInRegistries.BLOCK.getTag(tag).ifPresent(holders -> holders.forEach(holder -> {
                Block block = holder.value();
                if (AMI_NAMESPACE.equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace())) {
                    return;
                }
                if (SHELL_ID.equals(BuiltInRegistries.BLOCK.getKey(block))) {
                    shells.add(new ItemStack(block));
                } else {
                    others.add(new ItemStack(block));
                }
            }));
            List<ItemStack> ordered = new ArrayList<>(shells.size() + others.size());
            ordered.addAll(shells);
            ordered.addAll(others);
            return List.copyOf(ordered);
        }
        ResourceLocation id = ResourceLocation.tryParse(key);
        if (id == null) {
            return List.of();
        }
        return BuiltInRegistries.BLOCK.getOptional(id)
                .map(block -> List.of(new ItemStack(block)))
                .orElse(List.of());
    }

    /** What may go at a position, or an empty list when nothing of the structure is there. */
    public List<ItemStack> candidatesAt(BlockPos pos) {
        for (Cell cell : this.cells) {
            if (cell.pos().equals(pos)) {
                return cell.candidates();
            }
        }
        return List.of();
    }

    /**
     * Resolves a structure key to the state the preview draws for it.
     *
     * <p>A tag stands for a family that includes ports, so it resolves to the shell rather than to
     * whichever member the registry lists first. An explicit block id is honoured as written — that
     * is how the controller and any deliberately distinct part is named.</p>
     *
     * <p>A symbol that declares a {@code state} is drawn in exactly that state: stairs keep their
     * {@code facing} and {@code half}, slabs their {@code type}, boilers their {@code axis}. Without
     * this every decorative block in a tier-two shape came out in its default state, which turned a
     * furnished interior into a pile of unoriented cubes.</p>
     */
    @Nullable
    private static BlockState resolve(@Nullable String key, @Nullable String declared,
                                      @Nullable Block shell) {
        if (key == null) {
            return null;
        }
        if (key.startsWith("#")) {
            // A tag is an "any of these" wall cell: show the shell the player fills it with.
            return shell == null ? firstTagMember(key) : shell.defaultBlockState();
        }
        ResourceLocation id = ResourceLocation.tryParse(key);
        if (id == null) {
            return null;
        }
        return BuiltInRegistries.BLOCK.getOptional(id)
                .map(block -> GTMultiblockBuilder.applyDeclaredState(declared, block))
                .orElse(null);
    }

    /**
     * Points a block's front at the viewer.
     *
     * <p>The controller's model is a plain casing with its panel on one face, so which way it faces
     * decides whether the page shows a machine or a blank wall. LDLib2's scene camera starts at
     * yaw −135° and so looks in from the northeast, which makes a {@code south} front the one facing
     * the viewer. A block with no facing property — every shell — is returned unchanged.</p>
     */
    private static BlockState faceCamera(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof DirectionProperty facing && facing.getName().equals("facing")) {
                return state.setValue(facing, Direction.SOUTH);
            }
        }
        return state;
    }

    /** Fallback when the shell is not registered: the tag's first member, as before. */
    @Nullable
    private static BlockState firstTagMember(String key) {
        ResourceLocation tagId = ResourceLocation.tryParse(key.substring(1));
        if (tagId == null) {
            return null;
        }
        TagKey<Block> tag = TagKey.create(Registries.BLOCK, tagId);
        return BuiltInRegistries.BLOCK.getTag(tag)
                .flatMap(holders -> holders.stream().findFirst())
                .map(holder -> holder.value().defaultBlockState())
                .orElse(null);
    }
}
