package cn.blockforge.generated.awesomespears.mixin.backported;

import cn.blockforge.generated.awesomespears.SpearConfig;
import cn.blockforge.generated.awesomespears.SpearTuning;
import cn.blockforge.generated.awesomespears.compat.backported.BackportedHitScan;
import com.notunanancyowen.spears.Spears;
import java.util.Collection;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Backported Spears 的刺击、冲锋都用这里找目标：贴脸也能打到、判定箱更宽、补判移动目标 */
@Mixin(Spears.class)
public abstract class SpearsMixin {
    @Unique
    private static boolean awesome_spears$inner;

    @Inject(method = "collectPiercingCollisions(Lnet/minecraft/world/entity/LivingEntity;FFFLjava/util/function/Predicate;)Ljava/util/Collection;",
            at = @At("HEAD"), cancellable = true)
    private static void awesome_spears$widenHits(LivingEntity entity, float minReach, float maxReach, float hitboxMargin,
                                                 Predicate<Entity> hitPredicate,
                                                 CallbackInfoReturnable<Collection<EntityHitResult>> cir) {
        if (awesome_spears$inner || !SpearTuning.holdsSpear(entity)) {
            return;
        }
        boolean pointBlank = SpearConfig.isEnabled(SpearConfig.Option.HIT_POINT_BLANK);
        boolean wider = SpearConfig.isEnabled(SpearConfig.Option.HIT_WIDER_BOX);
        boolean moving = SpearConfig.isEnabled(SpearConfig.Option.HIT_MOVING_TARGETS);
        if (!pointBlank && !wider && !moving) {
            return;
        }
        float min = pointBlank ? 0.0F : minReach;
        float margin = wider ? Math.max(hitboxMargin, SpearTuning.HITBOX_MARGIN) : hitboxMargin;
        Collection<EntityHitResult> hits;
        awesome_spears$inner = true;
        try {
            hits = Spears.collectPiercingCollisions(entity, min, maxReach, margin, hitPredicate);
        } finally {
            awesome_spears$inner = false;
        }
        if (moving) {
            hits = BackportedHitScan.augment(entity, min, maxReach, margin, hitPredicate, hits);
        }
        cir.setReturnValue(hits);
    }
}
