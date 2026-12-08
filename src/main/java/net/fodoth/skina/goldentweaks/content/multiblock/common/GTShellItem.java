package net.fodoth.skina.goldentweaks.content.multiblock.common;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A casing item that says which rung of the ladder it belongs to.
 *
 * <p>The tier is not in the block state — a casing is a casing as far as building goes, and what
 * differs is only the material it is made of — so the item is the one place the player can read it.
 * Kept out of the block's {@code Properties} for the same reason {@code GTPortItem} carries its own
 * tier: a state would be invisible the moment the block is in a hand or a chest.</p>
 */
public class GTShellItem extends BlockItem {

    /** Label before the code; white, so the coloured code carries the meaning. */
    private static final String TIER_LABEL = "tooltip.goldentweaks.shell.tier";

    private final GTColorTier tier;

    public GTShellItem(Block block, Item.Properties properties, GTColorTier tier) {
        super(block, properties);
        this.tier = tier;
    }

    public GTColorTier tier() {
        return this.tier;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, Item.@NotNull TooltipContext context,
                                @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable(TIER_LABEL).withStyle(ChatFormatting.WHITE)
                .append(Component.literal(this.tier.code())
                        .withStyle(Style.EMPTY.withColor(this.tier.colour()))));
    }
}
