package cn.blockforge.generated.awesomespears.mixin.backported;

import cn.blockforge.generated.awesomespears.SpearTuning;
import cn.blockforge.generated.awesomespears.compat.backported.BackportedSpearsCompat;
import com.notunanancyowen.spears.Spears;
import com.notunanancyowen.spears.dataholders.SpearUser;
import com.notunanancyowen.spears.items.SpearItem;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Backported Spears 1.6.0 起，左键刺击 stab 是 SpearLike 接口的默认方法，接口里没法注入。
 * 这里给 SpearItem 补一个自己的 stab，照着它的默认实现写，再加上本模组的改动
 * （蓄力中左键只突进、普通刺击的突进换成本模组的、贴脸半伤）。只在这种版本上生效，见 AwesomeSpearsMixinPlugin。
 */
@Mixin(SpearItem.class)
public abstract class BackportedStabOverrideMixin {
    public boolean stab(LivingEntity attacker, EquipmentSlot slot) {
        SpearItem self = (SpearItem) (Object) this;
        // 蓄力中左键：只突进，不刺击
        if (attacker instanceof ServerPlayer player && slot == EquipmentSlot.MAINHAND && SpearTuning.braceLungeEnabled()
                && SpearTuning.lungeLevel(player, player.getMainHandItem()) > 0 && SpearTuning.canLunge(player)) {
            BackportedSpearsCompat.runLunge(player);
            return false;
        }
        BackportedSpearsCompat.stabbingEntity = attacker;
        try {
            float damage = (float) attacker.getAttributeValue(Attributes.ATTACK_DAMAGE);
            boolean hit = false;
            if (attacker instanceof SpearUser user) {
                for (EntityHitResult result : SpearItem.collectPiercingCollisions(attacker, self.attackReachMin(),
                        self.attackReachMax(), self.hitboxMargin(), entity -> SpearItem.canHit(attacker, entity))) {
                    hit |= user.pierce(slot, result.getEntity(),
                            BackportedSpearsCompat.pointBlankDamage(user, result.getEntity(), damage), true, true, false);
                }
            }

            if (attacker instanceof ServerPlayer player) {
                // 玩家：换成本模组的突进（普通刺击不突进、鞘翅/水中/饥饿/方向看配置）
                if (BackportedSpearsCompat.passesBraceGate(player)) {
                    BackportedSpearsCompat.runLunge(player);
                }
            } else {
                awesome_spears$originalLunge(attacker, slot);
            }

            if (attacker.level() instanceof ServerLevel server) {
                SoundEvent hitSound = self.hitSound();
                SoundEvent attackSound = self.attackSound();
                if (hit && hitSound != null) {
                    server.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), hitSound, attacker.getSoundSource(), 1.0F, 1.0F);
                }
                if (attackSound != null) {
                    server.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), attackSound, attacker.getSoundSource(), 1.0F, 1.0F);
                }
            }
            attacker.swing(InteractionHand.MAIN_HAND, false);
            return hit;
        } finally {
            BackportedSpearsCompat.stabbingEntity = null;
        }
    }

    /** 非玩家（生物等）照旧：和 Backported Spears 原来的突进一样 */
    @Unique
    private static void awesome_spears$originalLunge(LivingEntity attacker, EquipmentSlot slot) {
        ItemStack stack = attacker.getItemBySlot(slot);
        int lunge = Spears.LUNGE == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(Spears.LUNGE, stack);
        if (lunge <= 0) {
            return;
        }
        Map<String, Boolean> config = Spears.makeConfig();
        if (attacker.isFallFlying() && !config.getOrDefault("can_use_lunge_while_gliding", false)
                || attacker.isInWater() && !config.getOrDefault("can_use_lunge_while_in_water", false)
                || attacker instanceof Player player && player.getFoodData().getFoodLevel() <= 5) {
            return;
        }
        Vec3 push = SpearItem.transformLocalPos(SpearItem.getYawAndPitch(attacker.getLookAngle()), new Vec3(0.0, 0.0, 1.0))
                .multiply(1.0, 0.0, 1.0).scale(lunge * 0.458);
        attacker.addDeltaMovement(push);
        attacker.hurtMarked = true;
        attacker.hasImpulse = true;
        if (attacker.level() instanceof ServerLevel server) {
            server.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), Spears.SPEAR_LUNGE, attacker.getSoundSource(), 1.0F, 1.0F);
        }
        if (attacker instanceof Player player && !player.isCreative() && config.getOrDefault("lunge_hunger_cutoff", true)) {
            player.causeFoodExhaustion(lunge * 4.0F);
        }
        stack.hurtAndBreak(1, attacker, user -> user.broadcastBreakEvent(slot));
    }
}
