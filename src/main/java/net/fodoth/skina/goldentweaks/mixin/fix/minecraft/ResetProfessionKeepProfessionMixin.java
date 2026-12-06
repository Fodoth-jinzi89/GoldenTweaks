package net.fodoth.skina.goldentweaks.mixin.fix.minecraft;

import net.fodoth.skina.goldentweaks.util.GTVillagerProfessionLock;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 让刷怪蛋生成的有职业村民不被原版的「失业重置」清成无业。
 *
 * <p>{@code ResetProfession}（村民 core brain 里无条件挂载的行为）在村民没有 JOB_SITE 记忆、
 * 职业不是 none/nitwit、{@code getVillagerXp() == 0} 且 {@code level <= 1} 时，会把职业抹成
 * {@code none} 并重建 brain。1 级刷怪蛋村民恰好 {@code Xp = 0}、{@code level = 1}，
 * 而职业刚写进实体的一瞬间还没认领工作站点，于是下一个 AI tick 就被抹掉，
 * 表现为「职业闪一下变无业」。</p>
 *
 * <p>拦截点选 {@code Villager#setVillagerData} 而不是 {@code ResetProfession} 里的 lambda：
 * 后者是合成方法（{@code lambda$create$0}），方法名不受混淆映射保护，跨版本容易失配导致启动崩溃。
 * {@code setVillagerData} 是公开的真实方法，且只有一个重载。</p>
 *
 * <p>判定条件与 {@code ResetProfession} 对齐，所以只会挡掉那一次重置；
 * 换职业、繁殖产生无业幼年村民等正常路径不受影响。</p>
 */
@Mixin(Villager.class)
public class ResetProfessionKeepProfessionMixin {

    @Inject(method = "setVillagerData", at = @At("HEAD"), cancellable = true)
    private void gt$keepSpawnEggProfession(VillagerData data, CallbackInfo ci) {
        Villager self = (Villager) (Object) this;

        if (data.getProfession() != VillagerProfession.NONE) {
            return;
        }
        if (self.getVillagerData().getProfession() == VillagerProfession.NONE) {
            return;
        }
        if (!GTVillagerProfessionLock.isMarked(self)) {
            return;
        }
        if (self.getVillagerXp() != 0 || data.getLevel() > 1) {
            return;
        }

        ci.cancel();
    }
}
