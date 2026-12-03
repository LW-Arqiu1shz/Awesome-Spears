package cn.blockforge.generated.awesomespears.mixin.backported;

import cn.blockforge.generated.awesomespears.SpearTuning;
import cn.blockforge.generated.awesomespears.compat.backported.BackportedSpearsCompat;
import com.notunanancyowen.spears.components.PiercingWeapon;
import com.notunanancyowen.spears.dataholders.SpearUser;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.ConditionalEffect;
import net.minecraft.world.level.storage.loot.LootContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Backported Spears 的左键刺击（服务端），突进也在这里结算 */
@Mixin(PiercingWeapon.class)
public abstract class PiercingWeaponMixin {
    /** 蓄力中左键：只突进，不刺击 */
    @Inject(method = "stab", at = @At("HEAD"), cancellable = true)
    private void awesome_spears$braceStab(LivingEntity attacker, EquipmentSlot slot, CallbackInfoReturnable<Boolean> cir) {
        if (attacker instanceof ServerPlayer player && slot == EquipmentSlot.MAINHAND && SpearTuning.braceLungeEnabled()
                && SpearTuning.lungeLevel(player, player.getMainHandItem()) > 0 && SpearTuning.canLunge(player)) {
            BackportedSpearsCompat.runLunge(player);
            cir.setReturnValue(false);
            return;
        }
        BackportedSpearsCompat.stabbingEntity = attacker;
    }

    @Inject(method = "stab", at = @At("RETURN"))
    private void awesome_spears$stabDone(LivingEntity attacker, EquipmentSlot slot, CallbackInfoReturnable<Boolean> cir) {
        BackportedSpearsCompat.stabbingEntity = null;
    }

    /** 玩家的突进条件换成本模组的：普通刺击不突进（开着「蓄力时突进」时），鞘翅、水中看配置 */
    @Redirect(method = "stab", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/ConditionalEffect;matches(Lnet/minecraft/world/level/storage/loot/LootContext;)Z"))
    private boolean awesome_spears$lungeConditions(ConditionalEffect<?> effect, LootContext context) {
        if (BackportedSpearsCompat.stabbingEntity instanceof Player player) {
            return BackportedSpearsCompat.gateLunge(player);
        }
        return effect.matches(context);
    }

    /** 贴脸半伤 */
    @Redirect(method = "stab", at = @At(value = "INVOKE",
            target = "Lcom/notunanancyowen/spears/dataholders/SpearUser;pierce(Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/Entity;FZZZ)Z"))
    private boolean awesome_spears$halfDamageAtPointBlank(SpearUser user, EquipmentSlot slot, Entity target, float damage,
                                                          boolean dealDamage, boolean knockback, boolean dismount) {
        return user.pierce(slot, target, BackportedSpearsCompat.pointBlankDamage(user, target, damage), dealDamage, knockback, dismount);
    }
}
