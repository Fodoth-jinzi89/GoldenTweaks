package net.fodoth.skina.goldentweaks.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.npc.Villager;

/**
 * 「这个村民来自刷怪蛋，别按失业规则重置职业」的标记。
 *
 * <p>标记放在实体持久数据里，方便跨存档保留；读写都集中在这里，避免 mixin 和普通类各写一遍字符串。</p>
 *
 * <p>之所以单独放到 util 而不是留在 mixin 类里：Mixin 不允许 mixin 类声明非 private 的静态字段，
 * 把常量暴露给另一个 mixin 会直接让启动崩在 {@code InvalidMixinException}。</p>
 */
public final class GTVillagerProfessionLock {

    private static final String TAG = "goldentweaks:keep_profession";

    private GTVillagerProfessionLock() {
    }

    public static void mark(Villager villager) {
        villager.getPersistentData().putBoolean(TAG, true);
    }

    public static boolean isMarked(Villager villager) {
        CompoundTag persistent = villager.getPersistentData();
        return persistent.getBoolean(TAG);
    }
}
