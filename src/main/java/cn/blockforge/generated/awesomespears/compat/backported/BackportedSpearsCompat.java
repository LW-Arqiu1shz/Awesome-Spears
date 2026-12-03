package cn.blockforge.generated.awesomespears.compat.backported;

import cn.blockforge.generated.awesomespears.SpearConfig;
import cn.blockforge.generated.awesomespears.SpearPlayerState;
import cn.blockforge.generated.awesomespears.SpearTuning;
import cn.blockforge.generated.awesomespears.mixin.LivingEntityAccessor;
import com.notunanancyowen.spears.Spears;
import com.notunanancyowen.spears.components.KineticWeapon;
import com.notunanancyowen.spears.packets.PlayerStabC2SPacket;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ConditionalEffect;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 只在装了 Backported Spears 时才会被调用（见 SpearMods.BACKPORTED_SPEARS）。
 * 它的 1.21.1 版照着 26.x 原版写：长矛是 minecraft:*_spear，突进是 minecraft:lunge 附魔，
 * 突进效果写在 lunge.json 的 post_piercing_attack 里，在 PiercingWeapon.stab 中结算（只在服务端）。
 */
public final class BackportedSpearsCompat {
    public static final TagKey<Item> SPEARS = TagKey.create(Registries.ITEM, ResourceLocation.withDefaultNamespace("spears"));
    public static final ResourceKey<Enchantment> LUNGE =
            ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.withDefaultNamespace("lunge"));

    /** 正在结算刺击的实体（服务端线程），给 lunge.json 的条件判断用 */
    public static LivingEntity stabbingEntity;

    private BackportedSpearsCompat() {
    }

    public static boolean isSpear(ItemStack stack) {
        return stack.is(SPEARS) || Spears.KINETIC_WEAPON != null && stack.has(Spears.KINETIC_WEAPON);
    }

    public static int lungeLevel(Level level, ItemStack stack) {
        return level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(LUNGE)
                .map(stack::getEnchantmentLevel)
                .orElse(0);
    }

    /** 与 Backported Spears 的左键判断一致：攻击冷却要满（minimum_attack_charge） */
    public static boolean canPerformStab(Player player, ItemStack stack) {
        if (Spears.PIERCING_WEAPON == null || !stack.has(Spears.PIERCING_WEAPON)) {
            return false;
        }
        Float minCharge = stack.get(Spears.MINIMUM_ATTACK_CHARGE);
        return minCharge == null || player.getAttackStrengthScale(0.0F) >= minCharge;
    }

    /** 客户端：蓄力中左键，发 Backported Spears 自己的刺击包（突进由服务端结算） */
    public static void braceStab(Player player) {
        PacketDistributor.sendToServer(new PlayerStabC2SPacket(player.getId()));
    }

    /** 能不能突进：骑乘时不行（lunge.json 原本的条件）；鞘翅、水中看配置 */
    public static boolean lungeConditionsMet(Player player) {
        return !player.isPassenger()
                && (SpearConfig.isEnabled(SpearConfig.Option.LUNGE_IN_AIR) || !player.isFallFlying())
                && (SpearConfig.isEnabled(SpearConfig.Option.LUNGE_IN_WATER) || !player.isInWater());
    }

    /** 普通刺击时代替 lunge.json 的条件：开着「蓄力时突进」就不突进，只记下时间，紧接着右键蓄力时再补上 */
    public static boolean gateLunge(Player player) {
        if (SpearTuning.braceLungeEnabled()) {
            SpearPlayerState state = (SpearPlayerState) player;
            if (!SpearTuning.lungeAllowed(player, state.awesome_spears$pendingLungeTick())) {
                if (!player.isUsingItem() && SpearTuning.lungeLevel(player, player.getMainHandItem()) > 0) {
                    state.awesome_spears$setPendingLungeTick(player.tickCount);
                }
                return false;
            }
        }
        return lungeConditionsMet(player);
    }

    /** 只结算主手长矛的突进（post_piercing_attack），不刺击 */
    public static void runLunge(ServerPlayer player) {
        if (Spears.POST_PIERCING_ATTACK == null || !lungeConditionsMet(player)) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        ItemEnchantments enchantments = stack.get(DataComponents.ENCHANTMENTS);
        if (enchantments == null || enchantments.isEmpty() || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        EnchantedItemInUse context = new EnchantedItemInUse(stack, EquipmentSlot.MAINHAND, player);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
            Enchantment enchantment = entry.getKey().value();
            if (!enchantment.matchingSlot(EquipmentSlot.MAINHAND)) {
                continue;
            }
            List<ConditionalEffect<EnchantmentEntityEffect>> effects = enchantment.getEffects(Spears.POST_PIERCING_ATTACK);
            for (ConditionalEffect<EnchantmentEntityEffect> effect : effects) {
                effect.effect().apply(level, entry.getIntValue(), context, player, player.position());
            }
        }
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
        KineticWeapon kinetic = Spears.KINETIC_WEAPON == null ? null : stack.get(Spears.KINETIC_WEAPON);
        if (kinetic != null) {
            LivingEntityAccessor access = (LivingEntityAccessor) player;
            int duration = stack.getUseDuration(player);
            access.awesome_spears$setUseItemRemaining(
                    Math.min(access.awesome_spears$getUseItemRemaining(), duration - kinetic.delayTicks()));
        }
        runLunge(player);
    }
}
