package net.fodoth.skina.goldentweaks.mixin.fix.sepals;

import com.github.cao.awa.sepals.mixin.world.WorldMixin;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * sepals 的 {@code Level#getEntities(EntityTypeTest, AABB, Predicate)} 加速缓存的键<b>只由 AABB
 * 六个坐标组成</b>（see sepals 的 {@code boxHashCode}），完全没有把实体类型算进去：
 *
 * <pre>
 * key    = boxHashCode(box)          // minX/minY/minZ/maxX/maxY/maxZ
 * cached = cachedGetByType(key)      // 「苦力怕周围 8 格」与「老鼠周围 8 格」共用同一个键
 * </pre>
 *
 * <p>于是同一 AABB 上的第二次查询（类型不同）会拿到上一次查询（例如 {@code Animal}）的结果，
 * 调用方按自己的泛型直接消费，触发
 * {@code ClassCastException: Mouse cannot be cast to Creeper}。</p>
 *
 * <p>实际触发场景：烟火凡人心（Flavor Immersed Daily）的「产气」效果对 {@code WaterAnimal}、
 * {@code Animal}、{@code Creeper} 用<b>同一个 AABB</b> 依次查询并 {@code forEach}；老鼠
 * （{@code flavor_immersed_daily_argo:Mouse}）是 {@code Animal} 的子类，所以吃过白萝卜获得
 * 产气效果后一靠近老鼠，Creeper 那次查询就命中 Animal 的缓存列表并崩服。</p>
 *
 * <p>修法：让 {@code cachedGetByType} 恒返回 {@code null}。sepals 的 handler 拿到 null 时
 * 直接 return（不设置返回值），原版完整查询照常执行——语义完全正确，只是放弃这一处
 * 按类型查询的缓存；同类的 AABB 级缓存 {@code cached(AABB)} 不受影响。</p>
 */
@Mixin(value = WorldMixin.class, remap = false)
public abstract class SepalsEntityTypeCacheMixin {

    @Inject(method = "cachedGetByType", at = @At("HEAD"), cancellable = true)
    private void gt$neverHitTypeCache(long key, CallbackInfoReturnable<List<Entity>> cir) {
        cir.setReturnValue(null);
    }
}
