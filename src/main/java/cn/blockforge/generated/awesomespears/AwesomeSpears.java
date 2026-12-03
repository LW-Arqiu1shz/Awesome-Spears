package cn.blockforge.generated.awesomespears;

import cn.blockforge.generated.awesomespears.client.AwesomeSpearsClient;
import cn.blockforge.generated.awesomespears.compat.SpearMods;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 1.20.1 没有原版长矛，本版本改的是前置模组的长矛：Spear Core（矛核心）或 Backported Spears，装哪个用哪个。
 * 改动与 26.x 版一致：判定加宽、贴脸半伤、蓄力击退、撞到不减速、突进只在蓄力中左键刺击时触发。
 */
@Mod(AwesomeSpears.MOD_ID)
public final class AwesomeSpears {
    public static final String MOD_ID = "awesome_spears";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public AwesomeSpears() {
        SpearConfig.load();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            AwesomeSpearsClient.register();
        }
        if (!SpearMods.SPEAR_CORE && !SpearMods.BACKPORTED_SPEARS) {
            LOGGER.warn("Awesome Spears 需要 Spear Core 或 Backported Spears 提供长矛，两个都没装，本模组不起作用");
            return;
        }
        LOGGER.info("Awesome Spears 已加载（适配：{}）", SpearMods.SPEAR_CORE && SpearMods.BACKPORTED_SPEARS
                ? "Spear Core、Backported Spears" : SpearMods.SPEAR_CORE ? "Spear Core" : "Backported Spears");
    }
}
