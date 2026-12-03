package cn.blockforge.generated.awesomespears.mixin.backported;

import cn.blockforge.generated.awesomespears.SpearConfig;
import com.notunanancyowen.spears.enchantmentfx.ApplyImpulse;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 突进的推力（lunge.json 里的 apply_impulse）：朝准星方向突进，包括上下；力度沿用 Backported Spears */
@Mixin(ApplyImpulse.class)
public abstract class ApplyImpulseMixin {
    @Inject(method = "apply", at = @At("HEAD"), cancellable = true)
    private void awesome_spears$followLook(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity user, Vec3 pos,
                                           CallbackInfo ci) {
        if (user instanceof Player && SpearConfig.isEnabled(SpearConfig.Option.LUNGE_FOLLOW_LOOK)) {
            float strength = ((ApplyImpulse) (Object) this).magnitude().calculate(enchantmentLevel);
            user.addDeltaMovement(user.getLookAngle().scale(strength));
            user.hurtMarked = true;
            user.hasImpulse = true;
            ci.cancel();
        }
    }
}
