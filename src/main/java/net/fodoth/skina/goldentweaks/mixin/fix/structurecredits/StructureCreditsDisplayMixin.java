package net.fodoth.skina.goldentweaks.mixin.fix.structurecredits;

import com.eccarrascon.structurecredits.ConfigData;
import com.eccarrascon.structurecredits.StructureCreditsClient;
import com.eccarrascon.structurecredits.event.DisplayNameClient;
import net.fodoth.skina.goldentweaks.compat.structurecredits.GTStructureCreditsNames;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Objects;

/**
 * 结构进入提示：结构名用本地化名，方括号与名字同色。
 *
 * <p>原实现把 {@code namespace:path} 的字面形式按 {@code _} 分词后直接拼进消息，于是</p>
 * <ul>
 *   <li>有官方译名的结构仍显示成 {@code PlainsVillage} 这种英文拼接名；</li>
 *   <li>模板 {@code §7Welcome to: %1$s} 只给前文上色，插进来的名字保持默认色，与周围的灰色
 *       对不上。</li>
 * </ul>
 *
 * <p>这里整体接管该方法的显示部分，但把原方法的所有判断照搬过来——开关是否激活、是否只提示
 * 一次、{@code dontShowAll} / {@code dontShow} 两个屏蔽表、是否显示作者、走聊天栏还是物品栏
 * 上方——这些配置的语义必须与原模组一致，否则玩家改配置会得到意外结果。</p>
 */
@Mixin(value = DisplayNameClient.class, remap = false)
public abstract class StructureCreditsDisplayMixin {

    /** 上一次提示过的结构 id。与原类同名，保证状态只有一份。 */
    @Shadow
    private static String lastStructure;

    /**
     * 接管 {@code updateStructureName(String, boolean)}。
     *
     * @param id     形如 {@code minecraft:village_plains}
     * @param notify 是否来自「进入结构」事件；手动回看时为 {@code false}
     */
    @Inject(method = "updateStructureName", at = @At("HEAD"), cancellable = true, require = 0)
    private static void gt$updateStructureName(String id, boolean notify, CallbackInfo ci) {
        ci.cancel();

        if (Objects.equals(lastStructure, id) && notify) {
            return;
        }
        ConfigData config = StructureCreditsClient.CONFIG_VALUES;
        if (!config.isActive() && !notify) {
            return;
        }
        // 只认 namespace:path；其余形状原实现也直接返回，保持同样行为。
        if (!GTStructureCreditsNames.isQualified(id)) {
            return;
        }
        lastStructure = id;

        if (notify) {
            String namespace = id.substring(0, id.indexOf(':'));
            for (String blocked : config.getDontShowAll()) {
                // 屏蔽表里写的是「namespace:」这种半个 id，按前缀匹配命名空间。
                if (blocked.endsWith(":") && blocked.startsWith(namespace + ":")) {
                    return;
                }
            }
            if (config.getDontShow().contains(id)) {
                return;
            }
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }

        // 结构名优先本地化，取不到才回退到按 _ 分词的字面名。
        Component structure = GTStructureCreditsNames.bracketed(
                GTStructureCreditsNames.displayName(ResourceLocation.parse(id)),
                ChatFormatting.WHITE);

        // 沿用原模组自己的两个模板，只是把名字换成我们算好的那段。
        // 模板里的 §7 只覆盖前文，插入的名字自带颜色，所以整句读起来是一致的。
        MutableComponent message = Component.translatable(
                config.isShowCreator()
                        ? "text.structurecredits.message"
                        : "text.structurecredits.message_no_creator",
                structure,
                config.isShowCreator()
                        ? GTStructureCreditsNames.bracketed(
                                GTStructureCreditsNames.authorName(id), ChatFormatting.WHITE)
                        : Component.empty());
        minecraft.player.displayClientMessage(message, !config.isChatMessage());

        if (notify && config.isOnlyOneTime() && !config.getDontShow().contains(id)) {
            config.getDontShow().add(id);
            GTStructureCreditsNames.saveConfig();
        }
    }
}
