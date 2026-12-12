package cn.blockforge.generated.awesomespears.mixin.backported;

import cn.blockforge.generated.awesomespears.SpearConfig;
import cn.blockforge.generated.awesomespears.SpearTuning;
import cn.blockforge.generated.awesomespears.compat.backported.BackportedHitScan;
import cn.blockforge.generated.awesomespears.compat.backported.BackportedSpearsCompat;
import com.notunanancyowen.spears.dataholders.SpearUser;
import com.notunanancyowen.spears.items.SpearItem;
import java.util.Collection;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Backported Spears 的 SpearItem：右键冲锋 onUseTick、找目标 collectPiercingCollisions（各版本都一样）。
 * 左键刺击 stab 在 1.6.0 挪进了 SpearLike 接口，分开处理：旧版见 BackportedLegacyStabMixin，1.6.0 起见 BackportedStabOverrideMixin。
 * 这些都是它自己的方法名（remap = false）；onUseTick 是重写原版的方法，正式环境里叫 m_5929_。
 */
@Mixin(SpearItem.class)
public abstract class BackportedSpearItemMixin {
    @Unique
    private static boolean awesome_spears$inner;

    // ========== 右键冲锋 ==========

    /** 冲锋击退、贴脸半伤 */
    @Redirect(remap = false, method = {"onUseTick", "m_5929_"}, at = @At(value = "INVOKE", remap = false,
            target = "Lcom/notunanancyowen/spears/dataholders/SpearUser;pierce(Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/Entity;FZZZ)Z"))
    private boolean awesome_spears$chargeHit(SpearUser user, EquipmentSlot slot, Entity target, float damage,
                                             boolean dealDamage, boolean knockback, boolean dismount) {
        boolean push = knockback || SpearConfig.isEnabled(SpearConfig.Option.CHARGE_KNOCKBACK);
        return user.pierce(slot, target, BackportedSpearsCompat.pointBlankDamage(user, target, damage), dealDamage, push, dismount);
    }

    // ========== 判定：贴脸也能打到、判定箱更宽、补判移动目标 ==========

    @Inject(remap = false,
            method = "collectPiercingCollisions(Lnet/minecraft/world/entity/LivingEntity;FFFLjava/util/function/Predicate;)Ljava/util/Collection;",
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
            hits = SpearItem.collectPiercingCollisions(entity, min, maxReach, margin, hitPredicate);
        } finally {
            awesome_spears$inner = false;
        }
        if (moving) {
            hits = BackportedHitScan.augment(entity, min, maxReach, margin, hitPredicate, hits);
        }
        cir.setReturnValue(hits);
    }
}
