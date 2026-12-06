package net.fodoth.skina.goldentweaks.compat.mioicif;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 用自定义列表替换期货商人的全部交易。
 *
 * <p>SI 在 {@link VillagerTradesEvent} 里把每个等级的交易写进同一个 map，后注册的会覆盖先注册的
 * ——这个事件按职业触发一次，而 GoldenTweaks 的监听器在 SI 之后执行，所以直接 {@code put}
 * 就能整表替换，不需要逐个删除。</p>
 *
 * <p>代价是失去 SI 原本的交易内容。这是有意的：那套交易卖的是线圈、橡胶、转子这类早期材料，
 * 与「期货商人」这个定位不符。</p>
 *
 * <p>每一项都在解析失败时静默跳过：整合包里少一个模组就让整个职业的交易表崩掉，
 * 比少一条交易糟糕得多。</p>
 */
public final class GTFutureTraderTrades {

    /** SI 的职业注册名。带命名空间，和原版 {@code minecraft:farmer} 的纯名字写法不同。 */
    private static final ResourceLocation PROFESSION = ResourceLocation.fromNamespaceAndPath("mio_icif", "future_trader");

    private GTFutureTraderTrades() {
    }

    /**
     * 挂到 {@code FMLCommonSetupEvent} 而不是模组构造器。
     *
     * <p>SI 自己的交易监听器也是在 {@code commonSetup} 里才挂上的。如果在构造器阶段就挂，
     * 本模组的监听器会排在 SI 前面先跑，写进去的表随后被 SI 的 {@code put} 覆盖掉，
     * 改动等于没做。挂到同一个阶段才能保证排在 SI 之后执行。</p>
     *
     * <p>这里不用 {@code @SubscribeEvent}：本方法是作为方法引用交给 {@code addListener} 的，
     * 注解只有在线注册整个类时才生效，混用会让人以为优先级起了作用而其实没有。</p>
     */
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        NeoForge.EVENT_BUS.addListener(GTFutureTraderTrades::register);
    }

    private static void register(VillagerTradesEvent event) {
        ResourceLocation actual = BuiltInRegistries.VILLAGER_PROFESSION.getKey(event.getType());
        if (!PROFESSION.equals(actual)) {
            return;
        }

        Builder level1 = new Builder();
        // 绿宝石 -> 500 工业硬币
        level1.buy(Items.EMERALD, 1, "normal/item_coin", 500, 12);
        // 1000 工业硬币 -> 绿宝石
        level1.sell("normal/item_coin", 1000, Items.EMERALD, 1, 12);
        event.getTrades().put(1, level1.build());

        Builder level2 = new Builder();
        // 钛锭来自 northstar
        level2.buy(Items.EMERALD, 8, "northstar:titanium_ingot", 1, 8);
        level2.buy(Items.EMERALD, 8, "resource/item_niobium_ingot", 1, 8);
        event.getTrades().put(2, level2.build());

        Builder level3 = new Builder();
        level3.buy(Items.EMERALD, 4, "normal/item_id_card", 1, 12);
        level3.buy(Items.EMERALD, 4, "producer/block_trade_box", 1, 8);
        level3.buy(Items.EMERALD, 8, "producer/block_trade_box_advanced", 1, 6);
        level3.buy(Items.EMERALD, 16, "producer/block_trade_terminal", 1, 4);
        event.getTrades().put(3, level3.build());

        Builder level4 = new Builder();
        level4.buy(Items.EMERALD, 24, "resource/item_nano_living_metal", 1, 4);
        level4.buy(Items.EMERALD, 24, "resource/item_sunnarium", 1, 4);
        level4.buy(Items.EMERALD, 24, "resource/item_iridium", 1, 4);
        event.getTrades().put(4, level4.build());

        Builder level5 = new Builder();
        // 智能核心：右键可查看期货行情与事件（normal/item_intelligence，不是纳米装甲的算力核心）
        level5.trade("extendedcrafting:the_ultimate_ingot", 1, "normal/item_intelligence", 1, 2);
        // 超级锭 -> 修改器
        level5.trade("extendedcrafting:the_ultimate_ingot", 4, "normal/item_modify", 1, 1);
        event.getTrades().put(5, level5.build());
    }

    /** 收集一个等级的交易，跳过物品缺失的条目。 */
    private static final class Builder {

        private final List<VillagerTrades.ItemListing> listings = new ArrayList<>();

        void buy(Item cost, int costCount, String resultId, int resultCount, int maxUses) {
            add(cost, costCount, item(resultId), resultCount, maxUses);
        }

        void sell(String costId, int costCount, Item result, int resultCount, int maxUses) {
            add(item(costId), costCount, result, resultCount, maxUses);
        }

        void trade(String costId, int costCount, String resultId, int resultCount, int maxUses) {
            add(item(costId), costCount, item(resultId), resultCount, maxUses);
        }

        private void add(@Nullable Item cost, int costCount, @Nullable Item result, int resultCount, int maxUses) {
            if (cost == null || result == null || costCount <= 0 || resultCount <= 0) {
                return;
            }
            this.listings.add((entity, random) -> new MerchantOffer(
                    new ItemCost(cost, costCount),
                    new ItemStack(result, resultCount),
                    maxUses,
                    2,
                    0.05F
            ));
        }

        List<VillagerTrades.ItemListing> build() {
            return List.copyOf(this.listings);
        }
    }

    /** SI 的物品 id 省略了命名空间；原版与其它模组必须写全。 */
    @Nullable
    private static Item item(String id) {
        ResourceLocation key = id.contains(":")
                ? ResourceLocation.parse(id)
                : ResourceLocation.fromNamespaceAndPath("mio_icif", id);
        return BuiltInRegistries.ITEM.getOptional(key).orElse(null);
    }
}
