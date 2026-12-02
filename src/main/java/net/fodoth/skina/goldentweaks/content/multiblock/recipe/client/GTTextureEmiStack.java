package net.fodoth.skina.goldentweaks.content.multiblock.recipe.client;

import dev.emi.emi.api.stack.EmiStack;
import net.fodoth.skina.goldentweaks.GoldenTweaks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A category icon drawn from a texture rather than an item.
 *
 * <p>Every other category in this mod uses an item, which is what {@code EmiStack.of} gives for
 * free. This one is authored art — the info pictogram — and there is no item for it, so the stack
 * answers {@code getId} with the texture path and paints itself.</p>
 *
 * <p>The art is 32×32 while a category icon draws at 16×16, so the whole sheet is sampled into that
 * square: no downsized copy is kept on disk.</p>
 */
public final class GTTextureEmiStack extends EmiStack {

    private final ResourceLocation texture;
    private final String nameKey;

    public GTTextureEmiStack(String path, String nameKey) {
        this.texture = ResourceLocation.fromNamespaceAndPath(GoldenTweaks.MODID, path);
        this.nameKey = nameKey;
    }

    @Override
    public void render(GuiGraphics graphics, int x, int y, float delta, int flags) {
        // The whole 32×32 sheet scaled into the 16×16 square a category icon occupies. The eleven
        // argument overload is the only one that can scale: the shorter ones use the source size as
        // the destination size and would crop instead.
        graphics.blit(this.texture, x, y, 16, 16, 0.0F, 0.0F, 32, 32, 32, 32);
    }

    @Override
    public EmiStack copy() {
        return new GTTextureEmiStack(this.texture.getPath(), this.nameKey);
    }

    @Override
    public boolean isEmpty() {
        return false;
    }

    @Override
    public @NotNull DataComponentPatch getComponentChanges() {
        return DataComponentPatch.EMPTY;
    }

    @Override
    public @NotNull ResourceLocation getId() {
        return this.texture;
    }

    @Override
    public @NotNull Object getKey() {
        return this.texture.toString();
    }

    @Override
    public @NotNull Component getName() {
        return Component.translatable(this.nameKey);
    }

    @Override
    public @NotNull List<Component> getTooltipText() {
        return List.of(getName());
    }
}
