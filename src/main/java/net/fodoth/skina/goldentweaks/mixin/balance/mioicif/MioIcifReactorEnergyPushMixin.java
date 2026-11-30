package net.fodoth.skina.goldentweaks.mixin.balance.mioicif;

import com.miophas.singularity_iteration.common.blockentity.generator.mio_icif_nuclear_reactor_generator;
import net.fodoth.skina.goldentweaks.compat.mioicif.GTMioIcifReactorEnergyCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 核裂变反应堆每 tick 把产出推给外部 FE 容器。
 *
 * <p>反应堆没有注册 {@code Capabilities.EnergyStorage.BLOCK}，外接的 FE 容器看不到它；
 * 而容器多是拉取方，不会主动来问。所以在它自己的 tick 末尾把产出推出去，
 * 具体见 {@link GTMioIcifReactorEnergyCompat#push}。</p>
 */
@Mixin(value = mio_icif_nuclear_reactor_generator.class, remap = false)
public abstract class MioIcifReactorEnergyPushMixin {

    /**
     * 挂在 {@code tick} 末尾。
     *
     * <p>前面几条 early return 都是「没运转」的分支，那时产出为 0，不推送本来就等价。
     * 用 TAIL 而不是逐条路径插入，是为了只留一个挂点。</p>
     */
    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private static void gt$pushEnergy(Level level, BlockPos pos, BlockState state,
                                      mio_icif_nuclear_reactor_generator reactor, CallbackInfo ci) {
        GTMioIcifReactorEnergyCompat.push(reactor);
    }
}
