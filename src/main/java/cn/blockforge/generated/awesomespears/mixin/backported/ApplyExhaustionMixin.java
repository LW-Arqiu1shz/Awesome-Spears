package cn.blockforge.generated.awesomespears.mixin.backported;

import cn.blockforge.generated.awesomespears.SpearConfig;
import com.notunanancyowen.spears.enchantmentfx.ApplyExhaustion;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 突进不消耗饥饿（lunge.json 里的 apply_exhaustion） */
@Mixin(ApplyExhaustion.class)
public abstract class ApplyExhaustionMixin {
    @Inject(method = "apply", at = @At("HEAD"), cancellable = true)
    private void awesome_spears$noExhaustion(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity user, Vec3 pos,
                                             CallbackInfo ci) {
        if (user instanceof Player && SpearConfig.isEnabled(SpearConfig.Option.LUNGE_NO_HUNGER)) {
            ci.cancel();
        }
    }
}
