package cn.blockforge.generated.awesomespears.client;

import cn.blockforge.generated.awesomespears.AwesomeSpears;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * 仅客户端加载（专用服务器不会加载此类）：
 * 把配置界面挂到模组列表的「配置」按钮上；模组列表里的名称由内嵌的阿秋模组核心（arqiucore）按当前语言显示，
 * 描述沿用 NeoForge 默认的 {@code neoforge.screen.mods.info.description.<modid>} 翻译键。
 */
@Mod(value = AwesomeSpears.MOD_ID, dist = Dist.CLIENT)
public final class AwesomeSpearsClient {

    public AwesomeSpearsClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (modContainer, parent) -> new AwesomeSpearsConfigScreen(parent));
    }
}
