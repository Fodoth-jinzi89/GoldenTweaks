package net.fodoth.skina.goldentweaks.mixin.fix.minecraft;

import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 直接清空村民的交易缓存。
 *
 * <p>只为 {@link VillagerEntityDataTradesMixin} 服务：那边需要用「把 {@code offers} 置回 null」
 * 来触发 {@code getOffers()} 的懒加载重建。默认做法是调 {@code setVillagerData} 制造一次职业变更，
 * 但那会让村民的职业短暂变成别的值，正好撞上 {@code ResetProfession} 的判定。
 * 直接改字段绕开这个问题。</p>
 */
@Mixin(AbstractVillager.class)
public interface VillagerOffersAccessor {

    @Accessor("offers")
    void goldentweaks$setOffers(MerchantOffers offers);
}
