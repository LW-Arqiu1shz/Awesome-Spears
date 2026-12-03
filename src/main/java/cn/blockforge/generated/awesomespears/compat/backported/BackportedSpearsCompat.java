package cn.blockforge.generated.awesomespears.compat.backported;

import cn.blockforge.generated.awesomespears.SpearConfig;
import cn.blockforge.generated.awesomespears.SpearPlayerState;
import cn.blockforge.generated.awesomespears.SpearTuning;
import cn.blockforge.generated.awesomespears.mixin.LivingEntityAccessor;
import com.notunanancyowen.spears.Spears;
import com.notunanancyowen.spears.SpearsClient;
import com.notunanancyowen.spears.items.SpearItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;

/**
 * 只在装了 Backported Spears 时才会被调用（见 SpearMods.BACKPORTED_SPEARS）。
 * 它的 1.20.1 版：长矛是 SpearItem，突进写在 SpearItem.stab 里（只在服务端），本模组把那段换成 runLunge。
 */
public final class BackportedSpearsCompat {
    /** 与 Backported Spears 一致：每级突进的力度、饥饿值低于 6 不能突进、每级消耗 4 点饥饿度 */
    private static final double STRENGTH_PER_LEVEL = 0.458;
    private static final int MIN_FOOD = 6;
    private static final float EXHAUSTION_PER_LEVEL = 4.0F;

    /** 正在结算刺击的实体（服务端线程） */
    public static LivingEntity stabbingEntity;

    private BackportedSpearsCompat() {
    }

    public static boolean isSpear(ItemStack stack) {
        return stack.getItem() instanceof SpearItem;
    }

    public static int lungeLevel(ItemStack stack) {
        return Spears.LUNGE == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(Spears.LUNGE, stack);
    }

    /** 与 Backported Spears 的左键判断一致：攻击冷却要满 */
    public static boolean canPerformStab(Player player, ItemStack stack) {
        return player.getAttackStrengthScale(0.0F) >= 1.0F;
    }

    /** 客户端：蓄力中左键，发 Backported Spears 自己的刺击包（突进由服务端结算） */
    public static void braceStab(Player player) {
        if (SpearsClient.syncSpears != null) {
            SpearsClient.syncSpears.apply(player.getId());
        }
    }

    /** 普通刺击：开着「蓄力时突进」就不突进，只记下时间，紧接着右键蓄力时再补上 */
    public static boolean passesBraceGate(Player player) {
        if (!SpearTuning.braceLungeEnabled()) {
            return true;
        }
        SpearPlayerState state = (SpearPlayerState) player;
        if (SpearTuning.lungeAllowed(player, state.awesome_spears$pendingLungeTick())) {
            return true;
        }
        if (!player.isUsingItem() && SpearTuning.lungeLevel(player, player.getMainHandItem()) > 0) {
            state.awesome_spears$setPendingLungeTick(player.tickCount);
        }
        return false;
    }

    /** 主手长矛突进一次：和 Backported Spears 的突进一样，限制条件和方向按配置 */
    public static void runLunge(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        int lunge = lungeLevel(stack);
        if (lunge <= 0 || !isSpear(stack)) {
            return;
        }
        boolean noHunger = SpearConfig.isEnabled(SpearConfig.Option.LUNGE_NO_HUNGER);
        if (!SpearConfig.isEnabled(SpearConfig.Option.LUNGE_IN_AIR) && player.isFallFlying()
                || !SpearConfig.isEnabled(SpearConfig.Option.LUNGE_IN_WATER) && player.isInWater()
                || !noHunger && player.getFoodData().getFoodLevel() < MIN_FOOD) {
            return;
        }
        Vec3 look = player.getLookAngle();
        Vec3 push = SpearConfig.isEnabled(SpearConfig.Option.LUNGE_FOLLOW_LOOK)
                ? look.scale(lunge * STRENGTH_PER_LEVEL)
                : SpearItem.transformLocalPos(SpearItem.getYawAndPitch(look), new Vec3(0, 0, 1))
                        .multiply(1, 0, 1).scale(lunge * STRENGTH_PER_LEVEL);
        player.setDeltaMovement(player.getDeltaMovement().add(push));
        player.hurtMarked = true;
        player.hasImpulse = true;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), Spears.SPEAR_LUNGE, player.getSoundSource(), 1.0F, 1.0F);
        if (!noHunger && !player.isCreative()) {
            player.causeFoodExhaustion(lunge * EXHAUSTION_PER_LEVEL);
        }
        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
    }

    /** 贴脸半伤：玩家拿着长矛、离目标不到 2 格时伤害减半 */
    public static float pointBlankDamage(Object attacker, Entity target, float damage) {
        if (SpearConfig.isEnabled(SpearConfig.Option.HIT_POINT_BLANK_HALF_DAMAGE) && attacker instanceof Player player
                && SpearTuning.isSpear(player.getMainHandItem()) && SpearTuning.isPointBlank(player, target)) {
            return damage * 0.5F;
        }
        return damage;
    }

    /** 刺击后马上右键蓄力：跳过蓄力起手并突进（服务端） */
    public static void lungeOnChargeStart(ServerPlayer player, ItemStack stack) {
        if (stack.getItem() instanceof SpearItem spear) {
            LivingEntityAccessor access = (LivingEntityAccessor) player;
            int duration = stack.getUseDuration();
            access.awesome_spears$setUseItemRemaining(
                    Math.min(access.awesome_spears$getUseItemRemaining(), duration - spear.delayTicks()));
        }
        runLunge(player);
    }
}
