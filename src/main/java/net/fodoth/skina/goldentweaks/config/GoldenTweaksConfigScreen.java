package net.fodoth.skina.goldentweaks.config;

import net.fodoth.skina.goldentweaks.GoldenTweaks;
import net.fodoth.skina.goldentweaks.util.EarthShockHarmMode;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import static net.fodoth.skina.goldentweaks.config.GoldenTweaksClientConfig.*;
import static net.fodoth.skina.goldentweaks.config.GoldenTweaksCommonConfig.*;

public class GoldenTweaksConfigScreen {

    public static Screen create(Screen parent) {

        try {

            Class<?> configBuilderClass = Class.forName(
                    "me.shedaniel.clothconfig2.api.ConfigBuilder"
            );

            Object builder = configBuilderClass
                    .getMethod("create")
                    .invoke(null);

            configBuilderClass
                    .getMethod("setParentScreen", Screen.class)
                    .invoke(builder, parent);

            configBuilderClass
                    .getMethod("setTitle", Component.class)
                    .invoke(builder, Component.translatable("config.goldentweaks.title"));

            Object eb = configBuilderClass
                    .getMethod("entryBuilder")
                    .invoke(builder);

            var getOrCreateCategory = configBuilderClass
                    .getMethod("getOrCreateCategory", Component.class);

            // =========================================================
            // Pickup
            // =========================================================
            Object pickup = getOrCreateCategory.invoke(
                    builder,
                    Component.translatable("config.goldentweaks.pickup")
            );

            ConfigScreenHelper.addBool(pickup, eb,
                    "config.goldentweaks.pickup.enable",
                    ENABLE_PICKUP, false);

            ConfigScreenHelper.addDouble(pickup, eb,
                    "config.goldentweaks.pickup.base_pickup_reach",
                    BASE_PICKUP_REACH, 5.0, 1.0, 128.0);

            ConfigScreenHelper.addDouble(pickup, eb,
                    "config.goldentweaks.pickup.extended_reach_bonus",
                    EXTENDED_REACH_BONUS, 17.0, 0.0, 128.0);

            ConfigScreenHelper.addDouble(pickup, eb,
                    "config.goldentweaks.pickup.search_box_inflate",
                    SEARCH_BOX_INFLATE, 1.2, 0.0, 16.0);

            ConfigScreenHelper.addDouble(pickup, eb,
                    "config.goldentweaks.pickup.trace_bias",
                    TRACE_BIAS, 1.0, 0.0, 64.0);

            ConfigScreenHelper.addInt(pickup, eb,
                    "config.goldentweaks.pickup.max_targets",
                    MAX_TARGETS, 64, 1, 1024);

            ConfigScreenHelper.addBool(pickup, eb,
                    "config.goldentweaks.pickup.allow_through_walls",
                    ALLOW_THROUGH_WALLS, false);

            ConfigScreenHelper.addBool(pickup, eb,
                    "config.goldentweaks.pickup.allow_standing_pickup",
                    ALLOW_STANDING_PICKUP, true);

            ConfigScreenHelper.addBool(pickup, eb,
                    "config.goldentweaks.pickup.allow_sneak_pickup",
                    ALLOW_SNEAK_PICKUP, false);

            ConfigScreenHelper.addBool(pickup, eb,
                    "config.goldentweaks.pickup.allow_full_inventory_pickup",
                    ALLOW_FULL_INVENTORY_PICKUP, false);

            ConfigScreenHelper.addBool(pickup, eb,
                    "config.goldentweaks.pickup.block_use",
                    BLOCK_USE, true);

            ConfigScreenHelper.addBool(pickup, eb,
                    "config.goldentweaks.pickup.allow_continuous_pickup",
                    ALLOW_CONTINUOUS_PICKUP, true);

            ConfigScreenHelper.addInt(pickup, eb,
                    "config.goldentweaks.pickup.continuous_pickup_interval",
                    CONTINUOUS_PICKUP_INTERVAL, 2, 1, Integer.MAX_VALUE);

            ConfigScreenHelper.addBool(pickup, eb,
                    "config.goldentweaks.pickup.allow_experience_orb_pickup",
                    ALLOW_EXPERIENCE_ORB_PICKUP, true);

            ConfigScreenHelper.addInt(pickup, eb,
                    "config.goldentweaks.pickup.pickup_delay_threshold",
                    PICKUP_DELAY_THRESHOLD, 32766, 0, 32766);

            ConfigScreenHelper.addBool(pickup, eb,
                    "config.goldentweaks.pickup.allow_infinite_delay",
                    ALLOW_INFINITE_DELAY, false);

            ConfigScreenHelper.addBool(pickup, eb,
                    "config.goldentweaks.pickup.lootr_quick_loot",
                    LOOTR_QUICK_LOOT, false);
            ConfigScreenHelper.addBool(pickup, eb, "config.goldentweaks.pickup.lootr_play_open_animation", LOOTR_PLAY_OPEN_ANIMATION, true);
            ConfigScreenHelper.addBool(pickup, eb, "config.goldentweaks.pickup.lootr_show_flying_items", LOOTR_SHOW_FLYING_ITEMS, true);
            ConfigScreenHelper.addInt(pickup, eb, "config.goldentweaks.pickup.lootr_pickup_groups", LOOTR_PICKUP_GROUPS, 0, 0, 64);
            ConfigScreenHelper.addInt(pickup, eb, "config.goldentweaks.pickup.lootr_hold_pickup_interval", LOOTR_HOLD_PICKUP_INTERVAL, 5, 1, Integer.MAX_VALUE);

            // =========================================================
            // Feature
            // =========================================================
            Object feature = getOrCreateCategory.invoke(
                    builder,
                    Component.translatable("config.goldentweaks.category.feature")
            );

            ConfigScreenHelper.addBool(feature, eb,
                    "config.goldentweaks.feature.always_edible_food",
                    ALWAYS_EDIBLE_FOOD, true);

            ConfigScreenHelper.addBool(feature, eb,
                    "config.goldentweaks.feature.generate_aerofreight_list",
                    GENERATE_AEROFREIGHT_LIST, true);

            ConfigScreenHelper.addBool(feature, eb,
                    "config.goldentweaks.feature.disable_yue_linglan_structure_trail",
                    DISABLE_YUE_LINGLAN_STRUCTURE_TRAIL, true);

            ConfigScreenHelper.addBool(feature, eb,
                    "config.goldentweaks.feature.lost_maid_drop",
                    LOST_MAID_DROP, true);

            ConfigScreenHelper.addDouble(feature, eb,
                    "config.goldentweaks.feature.lost_maid_drop_chance",
                    LOST_MAID_DROP_CHANCE, 0.05D, 0.0D, 1.0D);


            // =========================================================
            // Misc
            // =========================================================
            Object misc = getOrCreateCategory.invoke(
                    builder,
                    Component.translatable("config.goldentweaks.category.misc")
            );

            ConfigScreenHelper.addBool(misc, eb,
                    "config.goldentweaks.disable_building_wands_block_preview",
                    DISABLE_BUILDING_WANDS_BLOCK_PREVIEW, true);

            ConfigScreenHelper.addBool(misc, eb,
                    "config.goldentweaks.disable_maid_soul_tutorial_popup",
                    DISABLE_MAID_SOUL_TUTORIAL_POPUP, true);

            ConfigScreenHelper.addBool(misc, eb,
                    "config.goldentweaks.fix_maid_soul_aui_ime",
                    FIX_MAID_SOUL_AUI_IME, true);

            ConfigScreenHelper.addBool(misc, eb,
                    "config.goldentweaks.block_maid_hotkeys_in_gui",
                    BLOCK_MAID_HOTKEYS_IN_GUI, true);

            ConfigScreenHelper.addBool(misc, eb,
                    "config.goldentweaks.enable_maid_llm",
                    ENABLE_MAID_LLM, false);

            ConfigScreenHelper.addBool(misc, eb,
                    "config.goldentweaks.suppress_maid_logs",
                    SUPPRESS_MAID_LOGS, true);

            ConfigScreenHelper.addBool(misc, eb,
                    "config.goldentweaks.optimize_error_block",
                    OPTIMIZE_ERROR_BLOCK, true);

            // =========================================================
            // Dango Music
            // =========================================================
            Object dangoMusic = getOrCreateCategory.invoke(
                    builder, Component.translatable("config.goldentweaks.category.dangomusic"));
            ConfigScreenHelper.addBool(dangoMusic, eb,
                    "config.goldentweaks.dango_stop_on_world_leave", DANGO_STOP_ON_WORLD_LEAVE, true);
            ConfigScreenHelper.addInt(dangoMusic, eb,
                    "config.goldentweaks.dango_island_x", DANGO_ISLAND_X, 0, -32768, 32768);
            ConfigScreenHelper.addInt(dangoMusic, eb,
                    "config.goldentweaks.dango_island_y", DANGO_ISLAND_Y, 18, -32768, 32768);
            ConfigScreenHelper.addEnum(dangoMusic, eb,
                    "config.goldentweaks.dango_island_alignment", DANGO_ISLAND_ALIGNMENT,
                    HudAlignment.TOP_CENTER, HudAlignment.values());

            // =========================================================
            // Multiblock
            // =========================================================
            Object multiblock = getOrCreateCategory.invoke(
                    builder, Component.translatable("config.goldentweaks.category.multiblock"));
            ConfigScreenHelper.addInt(multiblock, eb,
                    "config.goldentweaks.multiblock.projection_duration_ms",
                    MULTIBLOCK_PROJECTION_DURATION_MS, 10000, 0, 300000);

            ConfigScreenHelper.addInt(multiblock, eb,
                    "config.goldentweaks.multiblock.batch_min_ticks",
                    CHEMICAL_REACTOR_BATCH_MIN_TICKS, 128, 1, 72000);

            // =========================================================
            // Balance
            // =========================================================
            Object balance = getOrCreateCategory.invoke(
                    builder,
                    Component.translatable("config.goldentweaks.category.balance")
            );

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.evolved_mekanism_solar_multiplier",
                    EVOLVED_MEKANISM_SOLAR_MULTIPLIER,
                    1, 1, Integer.MAX_VALUE);

            ConfigScreenHelper.addDouble(balance, eb,
                    "config.goldentweaks.balance.argo_aquatic_spawn_chance",
                    ARGO_AQUATIC_SPAWN_CHANCE, 0.1D, 0.0D, 1.0D);

            ConfigScreenHelper.addDouble(balance, eb,
                    "config.goldentweaks.balance.vanilla_fish_spawn_chance",
                    VANILLA_FISH_SPAWN_CHANCE, 0.1D, 0.0D, 1.0D);

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.mekanism.compact_space_power_percent",
                    MEKANISM_COMPACT_SPACE_POWER_PERCENT,
                    25, 0, Integer.MAX_VALUE);

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.mio_icif.compact_space_solar_percent",
                    MIO_ICIF_COMPACT_SPACE_SOLAR_PERCENT,
                    100, 0, Integer.MAX_VALUE);

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.mio_icif.compact_space_wind_percent",
                    MIO_ICIF_COMPACT_SPACE_WIND_PERCENT,
                    100, 0, Integer.MAX_VALUE);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.mio_icif.oil_rig_infinite",
                    MIO_ICIF_OIL_RIG_INFINITE, true);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.mio_icif.tesla_coil_hostile_only",
                    MIO_ICIF_TESLA_COIL_HOSTILE_ONLY, true);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.mio_icif.tesla_coil_wear_armor",
                    MIO_ICIF_TESLA_COIL_WEAR_ARMOR, true);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.mio_icif.reactor_output_adjustment",
                    MIO_ICIF_REACTOR_OUTPUT_ADJUSTMENT, true);

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.mio_icif.reactor_multiplier",
                    MIO_ICIF_REACTOR_MULTIPLIER, 10, 1, 1000);

            ConfigScreenHelper.addLong(balance, eb,
                    "config.goldentweaks.balance.mio_icif.fusion_multiplier",
                    MIO_ICIF_FUSION_MULTIPLIER, 1000000L, 1L, 1_000_000_000L);

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.mio_icif.steam_reactor_multiplier",
                    MIO_ICIF_STEAM_REACTOR_MULTIPLIER, 10, 1, 1000);

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.mio_icif.steam_tunnel_multiplier",
                    MIO_ICIF_STEAM_TUNNEL_MULTIPLIER, 10, 1, 1000);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.mio_icif.disable_uu_solver",
                    MIO_ICIF_DISABLE_UU_SOLVER, true);

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.mekanism.transporter_transit_cap",
                    MEKANISM_TRANSPORTER_TRANSIT_CAP,
                    256, 0, Integer.MAX_VALUE);

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.mekanism.transporter_flowing_cap",
                    MEKANISM_TRANSPORTER_FLOWING_CAP,
                    1024, 0, Integer.MAX_VALUE);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.recycler_factory_stack_upgrades",
                    RECYCLER_FACTORY_STACK_UPGRADES, true);

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.ae2cs.max_speed_multiplier",
                    ENTROPY_REACTION_MAX_SPEED_MULTIPLIER,
                    2, 1, 16);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.cataclysm_balance",
                    CATACLYSM_BALANCE, true);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.disable_advanced_infusion_items",
                    DISABLE_ADVANCED_INFUSION_ITEMS, true);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.remove_thaumonomicon_research_highlight",
                    REMOVE_THAUMONOMICON_RESEARCH_HIGHLIGHT, true);

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.haggler_max_discount",
                    HAGGLER_MAX_DISCOUNT,
                    10, 0, 64);

            ConfigScreenHelper.addDouble(balance, eb,
                    "config.goldentweaks.balance.haggler_max_discount_percentage",
                    HAGGLER_MAX_DISCOUNT_PERCENTAGE,
                    0.5D, 0.0D, 1.0D);

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.thaumcraft.arcane_crafting_cache_size",
                    ARCANE_CRAFTING_CACHE_SIZE,
                    64, 0, 256);

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.thaumcraft.thaumonomicon_aspect_source_items_per_frame",
                    THAUMONOMICON_ASPECT_SOURCE_ITEMS_PER_FRAME,
                    256, 1, Integer.MAX_VALUE);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.thaumcraft.thaumonomicon_aspect_source_auto_page",
                    THAUMONOMICON_ASPECT_SOURCE_AUTO_PAGE, false);

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.thaumcraft.thaumonomicon_aspect_source_page_interval",
                    THAUMONOMICON_ASPECT_SOURCE_PAGE_INTERVAL,
                    2000, 250, 60000);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.thaumcraft.arcane_workbench_vanilla_crafting",
                    ARCANE_WORKBENCH_VANILLA_CRAFTING, true);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.thaumcraft.tc_object_tags_cache",
                    TC_OBJECT_TAGS_CACHE, true);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.thaumcraft.tc_crucible_recipe_cache",
                    TC_CRUCIBLE_RECIPE_CACHE, true);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.thaumcraft.tc_research_cache",
                    TC_RESEARCH_CACHE, true);

            ConfigScreenHelper.addEnum(balance, eb,
                    "config.goldentweaks.balance.thaumcraft.earth_shock_harm_mode",
                    EARTH_SHOCK_HARM_MODE,
                    EarthShockHarmMode.OnlyLiving, EarthShockHarmMode.values());

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.thaumcraft.hungry_node_breaks_blocks",
                    HUNGRY_NODE_BREAKS_BLOCKS, false);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.thaumcraft.horizons_vortex_breaks_blocks",
                    HORIZONS_VORTEX_BREAKS_BLOCKS, false);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.thaumcraft.simplified_golems",
                    SIMPLIFIED_GOLEMS, true);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.thaumcraft.disable_taint_spread",
                    DISABLE_TAINT_SPREAD, true);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.thaumcraft.disable_pure_node_biome_conversion",
                    DISABLE_PURE_NODE_BIOME_CONVERSION, false);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.thaumcraft.disable_sinister_node_biome_conversion",
                    DISABLE_SINISTER_NODE_BIOME_CONVERSION, true);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.thaumcraft.disable_tainted_node_biome_conversion",
                    DISABLE_TAINTED_NODE_BIOME_CONVERSION, true);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.thaumicbases.furnace_fuel_first",
                    FURNACE_FUEL_FIRST, true);

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.thaumicconcilium.thaumaturge_spawn_weight",
                    THAUMICCONCILIUM_THAUMATURGE_SPAWN_WEIGHT,
                    -1, -1, Integer.MAX_VALUE);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.oei.ore_unification_guard",
                    ORE_UNIFICATION_GUARD, true);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.oei.ore_unification_self_heal",
                    ORE_UNIFICATION_SELF_HEAL, true);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.academy.magic_attack_damage",
                    ACADEMY_MAGIC_ATTACK_DAMAGE, true);

            ConfigScreenHelper.addDouble(balance, eb,
                    "config.goldentweaks.balance.academy.magic_attack_per_step",
                    ACADEMY_MAGIC_ATTACK_PER_STEP, 5.0D, 0.1D, 10000.0D);

            ConfigScreenHelper.addDouble(balance, eb,
                    "config.goldentweaks.balance.academy.magic_attack_bonus_per_step",
                    ACADEMY_MAGIC_ATTACK_BONUS_PER_STEP, 0.10D, 0.0D, 100.0D);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.academy.skill_block_claim_protection",
                    ACADEMY_SKILL_BLOCK_CLAIM_PROTECTION, true);

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.astralsorcery.perk_point_cap",
                    ASTRAL_SORCERY_PERK_POINT_CAP,
                    364, 1, Integer.MAX_VALUE);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.astralsorcery.smooth_perk_curve",
                    ASTRAL_SORCERY_SMOOTH_PERK_CURVE, true);

            ConfigScreenHelper.addBool(balance, eb,
                    "config.goldentweaks.balance.createoreexcavation.encourage_vein_sharing",
                    ORE_VEIN_SHARING, true);

            ConfigScreenHelper.addDouble(balance, eb,
                    "config.goldentweaks.balance.createoreexcavation.vein_speed_bonus",
                    ORE_VEIN_SPEED_BONUS, 0.20D, 0.0D, 1.0D);

            ConfigScreenHelper.addDouble(balance, eb,
                    "config.goldentweaks.balance.createoreexcavation.vein_yield_bonus",
                    ORE_VEIN_YIELD_BONUS, 0.20D, 0.0D, 1.0D);

            ConfigScreenHelper.addDouble(balance, eb,
                    "config.goldentweaks.balance.createoreexcavation.vein_speed_floor",
                    ORE_VEIN_SPEED_FLOOR, 0.50D, 0.0D, 1.0D);

            ConfigScreenHelper.addDouble(balance, eb,
                    "config.goldentweaks.balance.createoreexcavation.vein_double_output_cap",
                    ORE_VEIN_DOUBLE_OUTPUT_CAP, 1.00D, 0.0D, 1.0D);

            ConfigScreenHelper.addInt(balance, eb,
                    "config.goldentweaks.balance.createoreexcavation.vein_finder_radius",
                    ORE_VEIN_FINDER_RADIUS, 2500, 0, 10000);

            // =========================================================
            // 把未来带回现实
            // =========================================================
            Object future = getOrCreateCategory.invoke(
                    builder,
                    Component.translatable("config.goldentweaks.category.future")
            );

            ConfigScreenHelper.addBool(future, eb,
                    "config.goldentweaks.horizon_resource_loading",
                    HORIZON_RESOURCE_LOADING, true);

            // =========================================================
            // Debug
            // =========================================================
            Object debug = getOrCreateCategory.invoke(
                    builder,
                    Component.translatable("config.goldentweaks.category.debug")
            );

            ConfigScreenHelper.addBool(debug, eb,
                    "config.goldentweaks.debug.debug_gui_inspector",
                    DEBUG_GUI_INSPECTOR, false);

            ConfigScreenHelper.addBool(debug, eb,
                    "config.goldentweaks.debug.debug_gui_copy_to_clipboard",
                    DEBUG_GUI_COPY_TO_CLIPBOARD, false);

            // =========================================================
            // Save
            // =========================================================
            configBuilderClass
                    .getMethod("setSavingRunnable", Runnable.class)
                    .invoke(builder, (Runnable) () -> {
                        GoldenTweaksClientConfig.SPEC.save();
                        GoldenTweaksCommonConfig.SPEC.save();
                    });

            return (Screen) configBuilderClass
                    .getMethod("build")
                    .invoke(builder);

        } catch (Exception ignored) {
            GoldenTweaks.LOGGER.error("Cloth Config API is NOT installed!");
        }
        return parent;
    }
}
