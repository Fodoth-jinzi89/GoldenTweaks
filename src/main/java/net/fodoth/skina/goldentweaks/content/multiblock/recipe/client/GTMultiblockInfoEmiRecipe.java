package net.fodoth.skina.goldentweaks.content.multiblock.recipe.client;

import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.fodoth.skina.goldentweaks.GoldenTweaks;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * An info page for one multiblock: what it is and how it works.
 *
 * <p>Modelled on EMI's own {@code emi:info} page — a picture, then wrapped prose — but living in this
 * mod's category so all the machine write-ups sit together. EMI's own class cannot be reused: its
 * category is hard-wired to {@code emi:info}, and it cannot place a machine in the corner.</p>
 *
 * <p>Only the machine is indexed, as the machine itself. Nothing else is declared as an input or
 * output: EMI indexes inputs for the uses key, so naming the building materials there would make
 * "uses" on a casing block answer with every machine's page instead of the page for the machine the
 * player is looking at.</p>
 *
 * <p>The prose is a language key rather than something read out of the structure file. What a kettle
 * is for is writing, not data; the structure file already has its own page that draws the shape.</p>
 */
public final class GTMultiblockInfoEmiRecipe extends BasicEmiRecipe {

    /** Width the prose wraps at, matching EMI's own info page. */
    private static final int WIDTH = 200;

    /** Room for the machine icon and its name above the prose. */
    private static final int HEADER = 24;

    private static final int LINE = 10;

    private static final int PADDING = 4;

    /** Ink for the prose. */
    private static final int BODY_COLOR = 0xFF000000;

    @Nullable
    private static EmiRecipeCategory category;

    /** The machine this page is about, drawn at the top left and used as the catalyst. */
    private final EmiStack icon;

    /** Translation key for the machine's own name, shown beside the icon. */
    private final String nameKey;

    /** The prose, wrapped once at construction. */
    private final List<FormattedCharSequence> lines;

    public GTMultiblockInfoEmiRecipe(ResourceLocation id, ItemStack machine, String nameKey,
                                     String bodyKey) {
        // Height is provisional: it depends on how many lines the prose wraps into, which is only
        // known once the font has measured it, so it is assigned after that below.
        super(category(), id, WIDTH, HEADER + PADDING);
        this.icon = EmiStack.of(machine);
        this.nameKey = nameKey;
        this.lines = wrap(Component.translatable(bodyKey));

        this.catalysts = List.of(this.icon);
        this.outputs = List.of(this.icon);
        // Left empty on purpose; see the class comment.
        this.inputs = List.of();

        this.height = HEADER + PADDING + this.lines.size() * LINE + PADDING;
    }

    /**
     * The category, built on first use.
     *
     * <p>Lazy for the same reason every other category here is: a static field would be initialised
     * while the registries are still being frozen, and building an {@code EmiStack} that early
     * touches item components that do not exist yet.</p>
     */
    public static EmiRecipeCategory category() {
        if (category == null) {
            category = new EmiRecipeCategory(
                    ResourceLocation.fromNamespaceAndPath(GoldenTweaks.MODID, "multiblock_info"),
                    // Full texture path: blit goes through the TextureManager, not an atlas sprite,
                    // so it needs the whole "textures/.../x.png" location.
                    new GTTextureEmiStack("textures/gui/multiblock_info.png",
                            "emi.category.goldentweaks.multiblock_info"));
        }
        return category;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(this.icon, 2, 2);
        widgets.addText(Component.translatable(this.nameKey).withStyle(ChatFormatting.WHITE),
                24, 7, 0xFFFFFFFF, true);

        int y = HEADER + PADDING;
        for (FormattedCharSequence line : this.lines) {
            widgets.addText(line, PADDING, y, BODY_COLOR, false);
            y += LINE;
        }
    }

    /**
     * Splits a component into as many lines as the page width allows.
     *
     * <p>The authored text breaks into paragraphs with newlines, so those are honoured first and
     * each paragraph is then wrapped on its own. Wrapping the whole string as one run would swallow
     * the breaks and run the paragraphs together.</p>
     *
     * <p>Done once in the constructor rather than per frame: the wrap depends only on the text and
     * the fixed page width, so repeating it in {@code addWidgets} would re-measure every frame.</p>
     */
    private static List<FormattedCharSequence> wrap(Component text) {
        Minecraft minecraft = Minecraft.getInstance();
        List<FormattedCharSequence> lines = new ArrayList<>();
        if (minecraft.font == null) {
            lines.add(text.getVisualOrderText());
            return lines;
        }
        for (String paragraph : text.getString().split("\n", -1)) {
            if (paragraph.isBlank()) {
                // An empty paragraph is the blank line between bodies of text: it takes a full
                // line of height and draws nothing.
                lines.add(FormattedCharSequence.EMPTY);
                continue;
            }
            lines.addAll(minecraft.font.split(
                    Component.literal(paragraph).withStyle(text.getStyle()),
                    WIDTH - PADDING * 2));
        }
        return lines;
    }
}
