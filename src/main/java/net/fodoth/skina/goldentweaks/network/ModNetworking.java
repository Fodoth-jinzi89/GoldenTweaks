package net.fodoth.skina.goldentweaks.network;

import net.fodoth.skina.goldentweaks.GoldenTweaks;
import net.fodoth.skina.goldentweaks.network.packet.C2SSelectArcaneRecipePacket;
import net.fodoth.skina.goldentweaks.network.packet.C2SOpenSsContraptionStoragePacket;
import net.fodoth.skina.goldentweaks.network.packet.C2SMachineNamePacket;
import net.fodoth.skina.goldentweaks.network.packet.C2SMachineOverclockPacket;
import net.fodoth.skina.goldentweaks.network.packet.C2SMachineParallelPacket;
import net.fodoth.skina.goldentweaks.network.packet.C2SPickupItemPacket;
import net.fodoth.skina.goldentweaks.network.packet.C2SPortTextPacket;
import net.fodoth.skina.goldentweaks.network.packet.C2SPortTogglePacket;
import net.fodoth.skina.goldentweaks.network.packet.C2SSsContraptionAttackPacket;
import net.fodoth.skina.goldentweaks.network.packet.C2SUpdatePickupSettingsPacket;
import net.fodoth.skina.goldentweaks.network.packet.C2SMachineStructureTierPacket;
import net.fodoth.skina.goldentweaks.network.packet.S2CReactionProductsPacket;
import net.fodoth.skina.goldentweaks.network.packet.S2CRecipeLockPacket;
import net.fodoth.skina.goldentweaks.network.packet.S2CConsumableSyncPacket;
import net.fodoth.skina.goldentweaks.network.packet.S2COpenMaterialBookPacket;
import net.fodoth.skina.goldentweaks.network.packet.S2CSsStorageRenderPacket;
import net.fodoth.skina.goldentweaks.network.packet.S2CProviderIconsPacket;
import net.fodoth.skina.goldentweaks.network.packet.S2CShowMultiblockProjectionPacket;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = GoldenTweaks.MODID)
public class ModNetworking {


    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {

        PayloadRegistrar registrar = event.registrar("2");

        registrar.playToServer(
                C2SPickupItemPacket.TYPE,
                C2SPickupItemPacket.STREAM_CODEC,
                C2SPickupItemPacket::handle
        );

        registrar.playToServer(
                C2SUpdatePickupSettingsPacket.TYPE,
                C2SUpdatePickupSettingsPacket.STREAM_CODEC,
                C2SUpdatePickupSettingsPacket::handle
        );

        registrar.playToServer(
                C2SSelectArcaneRecipePacket.TYPE,
                C2SSelectArcaneRecipePacket.STREAM_CODEC,
                C2SSelectArcaneRecipePacket::handle
        );

        registrar.playToServer(
                C2SMachineStructureTierPacket.TYPE,
                C2SMachineStructureTierPacket.STREAM_CODEC,
                C2SMachineStructureTierPacket::handle
        );

        registrar.playToServer(
                C2SSsContraptionAttackPacket.TYPE,
                C2SSsContraptionAttackPacket.STREAM_CODEC,
                C2SSsContraptionAttackPacket::handle
        );

        registrar.playToServer(
                C2SOpenSsContraptionStoragePacket.TYPE,
                C2SOpenSsContraptionStoragePacket.STREAM_CODEC,
                C2SOpenSsContraptionStoragePacket::handle
        );

        registrar.playToClient(
                S2COpenMaterialBookPacket.TYPE,
                S2COpenMaterialBookPacket.STREAM_CODEC,
                S2COpenMaterialBookPacket::handle
        );

        registrar.playToClient(
                S2CSsStorageRenderPacket.TYPE,
                S2CSsStorageRenderPacket.STREAM_CODEC,
                S2CSsStorageRenderPacket::handle
        );

        // 该包（及其 codec）引用 familiarslib / iron's spellbooks 的类型，仅在 alshanex 魔宠存在时注册，
        // 避免未装这些模组时类加载链路抛 NoClassDefFoundError
        if (ModList.get().isLoaded("alshanex_familiars")) {
            registrar.playToClient(
                    S2CConsumableSyncPacket.TYPE,
                    S2CConsumableSyncPacket.STREAM_CODEC,
                    S2CConsumableSyncPacket::handle
            );
        }

        registrar.playToClient(
                S2CProviderIconsPacket.TYPE,
                S2CProviderIconsPacket.STREAM_CODEC,
                S2CProviderIconsPacket::handle
        );

        registrar.playToClient(
                S2CShowMultiblockProjectionPacket.TYPE,
                S2CShowMultiblockProjectionPacket.STREAM_CODEC,
                S2CShowMultiblockProjectionPacket::handle
        );

        registrar.playToClient(
                S2CReactionProductsPacket.TYPE,
                S2CReactionProductsPacket.STREAM_CODEC,
                S2CReactionProductsPacket::handle
        );

        registrar.playToClient(
                S2CRecipeLockPacket.TYPE,
                S2CRecipeLockPacket.STREAM_CODEC,
                S2CRecipeLockPacket::handle
        );

        registrar.playToServer(
                C2SPortTextPacket.TYPE,
                C2SPortTextPacket.STREAM_CODEC,
                C2SPortTextPacket::handle
        );

        registrar.playToServer(
                C2SPortTogglePacket.TYPE,
                C2SPortTogglePacket.STREAM_CODEC,
                C2SPortTogglePacket::handle
        );

        registrar.playToServer(
                C2SMachineNamePacket.TYPE,
                C2SMachineNamePacket.STREAM_CODEC,
                C2SMachineNamePacket::handle
        );

        registrar.playToServer(
                C2SMachineOverclockPacket.TYPE,
                C2SMachineOverclockPacket.STREAM_CODEC,
                C2SMachineOverclockPacket::handle
        );

        registrar.playToServer(
                C2SMachineParallelPacket.TYPE,
                C2SMachineParallelPacket.STREAM_CODEC,
                C2SMachineParallelPacket::handle
        );
    }
}
