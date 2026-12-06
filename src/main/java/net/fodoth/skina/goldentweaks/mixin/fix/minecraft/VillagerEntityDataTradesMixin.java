package net.fodoth.skina.goldentweaks.mixin.fix.minecraft;

import net.fodoth.skina.goldentweaks.util.GTVillagerProfessionLock;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 用刷怪蛋生成的村民会掉成「无业」，或者右键只摇头。两个症状同源，都出在
 * {@link CustomData#loadInto(Entity)} 这条刷怪蛋专有的写入路径上。
 *
 * <h2>症状一：交易为空</h2>
 * {@code loadInto} 为了合并 NBT 先调 {@code entity.saveWithoutId()}，而
 * {@code AbstractVillager#addAdditionalSaveData()} 开头就会 {@code getOffers()}。此时实体刚
 * {@code finalizeSpawn} 完，职业还是 {@code none}，于是 {@code getOffers()} 把
 * {@code new MerchantOffers()}（空表）缓存下来。随后 {@code entity.load()} 才把
 * {@code VillagerData} 里的职业写进去，但 {@code offers} 已非 null，懒加载不会重建。
 * {@code /summon} 不走 {@code saveWithoutId}，所以没有这个问题。
 *
 * <h2>症状二：掉成无业</h2>
 * {@code VillagerGoalPackages#getCorePackage} 里无条件挂了 {@code ResetProfession}，
 * 它在村民没有 JOB_SITE 记忆、职业不是 none/nitwit、{@code getVillagerXp() == 0}
 * 且 {@code level <= 1} 时把职业抹成 none。1 级刷怪蛋村民恰好命中全部条件，
 * 表现为「职业闪一下变无业」。见 {@link ResetProfessionKeepProfessionMixin}。
 */
@Mixin(CustomData.class)
public class VillagerEntityDataTradesMixin {

    @Inject(method = "loadInto(Lnet/minecraft/world/entity/Entity;)V", at = @At("TAIL"))
    private void gt$rebuildVillagerTrades(Entity entity, CallbackInfo ci) {
        if (!(entity instanceof Villager villager)) {
            return;
        }
        if (villager.level().isClientSide) {
            return;
        }

        VillagerData data = villager.getVillagerData();
        if (data.getProfession() == VillagerProfession.NONE) {
            return;
        }

        GTVillagerProfessionLock.mark(villager);

        // offers 由 getOffers() 懒加载；为 null 时会按当前职业重建，
        // 只有已经被缓存成空表时才需要干预。
        if (!villager.getOffers().isEmpty()) {
            return;
        }

        // 置回 null 让懒加载重建。不走 setVillagerData：它靠「职业发生变化」清缓存，
        // 会让职业短暂变成别的值，正好被 ResetProfession 抓住。
        ((VillagerOffersAccessor) villager).goldentweaks$setOffers(null);
    }
}
