package cn.blockforge.generated.awesomespears.compat;

import java.util.List;
import java.util.Set;
import org.apache.logging.log4j.LogManager;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

/**
 * mixin.spearcore.* 只在装了 Spear Core 时生效，mixin.backported.* 只在装了 Backported Spears 时生效。
 * Backported Spears 1.6.0 把 stab 从 SpearItem 挪进了 SpearLike 接口：SpearItem 自己有 stab 时用 BackportedLegacyStabMixin，
 * 没有时用 BackportedStabOverrideMixin。看的是类里有没有这个方法，不看版本号。
 */
public final class AwesomeSpearsMixinPlugin implements IMixinConfigPlugin {
    private static final String BS_SPEAR_ITEM = "com.notunanancyowen.spears.items.SpearItem";
    private static Boolean spearItemHasStab;

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.contains(".mixin.spearcore.")) {
            return SpearMods.SPEAR_CORE;
        }
        if (mixinClassName.contains(".mixin.backported.")) {
            if (!SpearMods.BACKPORTED_SPEARS) {
                return false;
            }
            if (mixinClassName.endsWith(".BackportedLegacyStabMixin")) {
                return spearItemHasStab();
            }
            if (mixinClassName.endsWith(".BackportedStabOverrideMixin")) {
                return !spearItemHasStab();
            }
            return true;
        }
        return true;
    }

    private static boolean spearItemHasStab() {
        if (spearItemHasStab == null) {
            boolean found = false;
            try {
                ClassNode node = MixinService.getService().getBytecodeProvider().getClassNode(BS_SPEAR_ITEM);
                found = node.methods.stream().anyMatch(method -> method.name.equals("stab"));
            } catch (Exception ignored) {
            }
            spearItemHasStab = found;
            LogManager.getLogger("awesome_spears").info("Backported Spears 的刺击写在{}里", found ? " SpearItem " : " SpearLike 接口");
        }
        return spearItemHasStab;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
