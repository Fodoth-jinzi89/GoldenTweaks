package net.fodoth.skina.goldentweaks.compat.mioicif;

import com.miophas.singularity_iteration.common.blockentity.generator.mio_icif_nuclear_reactor_generator;
import com.miophas.singularity_iteration.core.runtime.energy.CustomEUEnergyStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * 核裂变反应堆对外的 FE 输出。
 *
 * <p>反应堆产的是 SI 自己的 EU，模组没给它注册 {@code Capabilities.EnergyStorage.BLOCK}，
 * 所以外接的 FE 容器看不到这台机器，只有 SI 自己的线缆能取电。而且容器大多是拉取方——
 * 它们不会主动来问，等着也没用。</p>
 *
 * <p>因此这里走推送：每 tick 按反应堆当前的产出速率，逐个面把电塞给能接收 FE 的邻居。
 * 速率就是反应堆自己的产出，库存不够时自然塞不满，所以实际速度仍由反应堆产能决定。</p>
 */
public final class GTMioIcifReactorEnergyCompat {

    private GTMioIcifReactorEnergyCompat() {
    }

    /**
     * 把本 tick 的产出推给六面邻居。
     *
     * @param reactor the reactor whose output is being shared
     */
    public static void push(mio_icif_nuclear_reactor_generator reactor) {
        Level level = reactor.getLevel();
        if (level == null || level.isClientSide) {
            return;
        }

        // 每秒产出速率；反应堆未运转或不在发电机模式时它就是 0，无需另判门控。
        long budget = reactor.getCurrentEnergyGeneration();
        if (budget <= 0) {
            return;
        }

        CustomEUEnergyStorage storage = reactor.ownedEnergy();
        BlockPos pos = reactor.getBlockPos();

        for (Direction side : Direction.values()) {
            if (budget <= 0) {
                return;
            }
            IEnergyStorage target = level.getCapability(
                    Capabilities.EnergyStorage.BLOCK, pos.relative(side), side.getOpposite());
            if (target == null || !target.canReceive()) {
                continue;
            }
            int accepted = target.receiveEnergy((int) Math.min(budget, Integer.MAX_VALUE), false);
            if (accepted <= 0) {
                continue;
            }
            // 只扣真正送出去的那部分；simulate 为 false，库存同步减少。
            long taken = storage.extract(accepted, false);
            if (taken > 0) {
                budget -= taken;
            }
        }
    }
}
