package cn.blockforge.generated.awesomespears.compat;

import net.minecraftforge.fml.loading.LoadingModList;

/**
 * 1.20.1 没有原版长矛，长矛来自前置模组。两个前置都支持，装哪个用哪个（都装也可以）：
 * Spear Core（矛核心，mod id spearcore）和 Backported Spears（mod id spears）。
 * 用 LoadingModList 判断，混入插件加载时就能用。
 */
public final class SpearMods {
    public static final boolean SPEAR_CORE = isLoaded("spearcore");
    public static final boolean BACKPORTED_SPEARS = isLoaded("spears");

    private SpearMods() {
    }

    private static boolean isLoaded(String modId) {
        LoadingModList list = LoadingModList.get();
        return list != null && list.getModFileById(modId) != null;
    }
}
