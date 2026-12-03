package cn.blockforge.generated.awesomespears.mixin.backported;

import cn.blockforge.generated.awesomespears.SpearConfig;
import cn.blockforge.generated.awesomespears.compat.backported.BackportedSpearsCompat;
import com.notunanancyowen.spears.components.KineticWeapon;
import com.notunanancyowen.spears.dataholders.SpearUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Backported Spears 的右键冲锋（服务端） */
@Mixin(KineticWeapon.class)
public abstract class KineticWeaponMixin {
    /** 冲锋击退、贴脸半伤 */
    @Redirect(method = "usageTick", at = @At(value = "INVOKE",
            target = "Lcom/notunanancyowen/spears/dataholders/SpearUser;pierce(Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/Entity;FZZZ)Z"))
    private boolean awesome_spears$chargeHit(SpearUser user, EquipmentSlot slot, Entity target, float damage,
                                             boolean dealDamage, boolean knockback, boolean dismount) {
        boolean push = knockback || SpearConfig.isEnabled(SpearConfig.Option.CHARGE_KNOCKBACK);
        return user.pierce(slot, target, BackportedSpearsCompat.pointBlankDamage(user, target, damage), dealDamage, push, dismount);
    }
}
