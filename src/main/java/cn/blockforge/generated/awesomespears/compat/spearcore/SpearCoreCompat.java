package cn.blockforge.generated.awesomespears.compat.spearcore;

import cn.blockforge.generated.awesomespears.mixin.LivingEntityAccessor;
import net.minecraft.spearcore.init.SpearEnchantments;
import net.minecraft.spearcore.item.SpearItem;
import net.minecraft.spearcore.network.SpearStabAttackPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** 只在装了 Spear Core 时才会被调用（见 SpearMods.SPEAR_CORE） */
public final class SpearCoreCompat {
    private SpearCoreCompat() {
    }

    public static boolean isSpear(ItemStack stack) {
        return stack.getItem() instanceof SpearItem;
    }

    /** 与 Spear Core 读取突进等级的方式一致 */
    public static int lungeLevel(ItemStack stack) {
        return EnchantmentHelper.getItemEnchantmentLevel(SpearEnchantments.LUNGE.get(), stack);
    }

    public static boolean canPerformStab(Player player, ItemStack stack) {
        return stack.getItem() instanceof SpearItem spear && SpearItem.canPlayerPerformStab(player, spear);
    }

    /** 刺击后马上右键蓄力：跳过蓄力起手并突进。两端都要跑（客户端负责位移，服务端负责耐久和音效） */
    public static void lungeOnChargeStart(Player player, ItemStack stack) {
        if (stack.getItem() instanceof SpearItem spear) {
            LivingEntityAccessor access = (LivingEntityAccessor) player;
            int duration = stack.getUseDuration();
            access.awesome_spears$setUseItemRemaining(
                    Math.min(access.awesome_spears$getUseItemRemaining(), duration - spear.getDelayTicks()));
        }
        SpearItem.jerotesLungeForwardMaybe(player);
    }

    /** 客户端：蓄力中左键，发刺击包，并在本地先做突进位移 */
    public static void braceStab(Player player) {
        SpearStabAttackPacket.CHANNEL.sendToServer(new SpearStabAttackPacket());
        SpearItem.jerotesLungeForwardMaybe(player);
    }
}
