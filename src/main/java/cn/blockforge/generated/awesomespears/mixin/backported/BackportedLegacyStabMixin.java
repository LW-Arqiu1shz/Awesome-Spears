package cn.blockforge.generated.awesomespears.mixin.backported;

import cn.blockforge.generated.awesomespears.SpearTuning;
import cn.blockforge.generated.awesomespears.compat.backported.BackportedSpearsCompat;
import com.notunanancyowen.spears.dataholders.SpearUser;
import com.notunanancyowen.spears.items.SpearItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Backported Spears 1.6.0 以前：左键刺击 stab 还写在 SpearItem 里（只在这种版本上生效，见 AwesomeSpearsMixinPlugin） */
@Mixin(SpearItem.class)
public abstract class BackportedLegacyStabMixin {
    // ========== 左键刺击与突进 ==========

    /** 蓄力中左键：只突进，不刺击 */
    @Inject(remap = false, method = "stab", at = @At("HEAD"), cancellable = true)
    private void awesome_spears$braceStab(LivingEntity attacker, EquipmentSlot slot, CallbackInfoReturnable<Boolean> cir) {
        if (attacker instanceof ServerPlayer player && slot == EquipmentSlot.MAINHAND && SpearTuning.braceLungeEnabled()
                && SpearTuning.lungeLevel(player, player.getMainHandItem()) > 0 && SpearTuning.canLunge(player)) {
            BackportedSpearsCompat.runLunge(player);
            cir.setReturnValue(false);
            return;
        }
        BackportedSpearsCompat.stabbingEntity = attacker;
    }

    @Inject(remap = false, method = "stab", at = @At("RETURN"))
    private void awesome_spears$stabDone(LivingEntity attacker, EquipmentSlot slot, CallbackInfoReturnable<Boolean> cir) {
        BackportedSpearsCompat.stabbingEntity = null;
    }

    /** 玩家刺击时自带的突进换成本模组的（普通刺击不突进、鞘翅/水中/饥饿/方向看配置） */
    @Redirect(remap = false, method = "stab", at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"))
    private int awesome_spears$replaceLunge(Enchantment enchantment, ItemStack stack) {
        if (BackportedSpearsCompat.stabbingEntity instanceof ServerPlayer player) {
            if (BackportedSpearsCompat.passesBraceGate(player)) {
                BackportedSpearsCompat.runLunge(player);
            }
            return 0;
        }
        return EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack);
    }

    /** 贴脸半伤 */
    @Redirect(remap = false, method = "stab", at = @At(value = "INVOKE", remap = false,
            target = "Lcom/notunanancyowen/spears/dataholders/SpearUser;pierce(Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/Entity;FZZZ)Z"))
    private boolean awesome_spears$halfDamageAtPointBlank(SpearUser user, EquipmentSlot slot, Entity target, float damage,
                                                          boolean dealDamage, boolean knockback, boolean dismount) {
        return user.pierce(slot, target, BackportedSpearsCompat.pointBlankDamage(user, target, damage), dealDamage, knockback, dismount);
    }

}
