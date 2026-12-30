package dev.doctor4t.wathe.mixin;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public class TmmMixinPlugin implements IMixinConfigPlugin {
    @Override
    public void onLoad(String s) {

    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        // 只给正式包中核对过的 Carpet 构建补齐多人退出。两个注入必须一起启用或跳过，
        // 避免未安装 Carpet 时引用它的类，升级后也不能重复接管新版自己的清理逻辑。
        if (mixinClassName.startsWith("dev.doctor4t.wathe.mixin.client.menu.CarpetDisconnectMixin$")) {
            return resolvedVersion("carpet").equals("1.4.147+v240613");
        }
        // 以 Fabric 实际解析的依赖为准。整合包可能选用 Ratatouille 自带的 0.10.2，
        // 而单独使用 Wathe 时为 0.9.0。其它版本一律保留库自己的检查，避免猜测未来版本的请求。
        if (mixinClassName.startsWith("dev.doctor4t.wathe.mixin.client.DataSyncStartupMixin")) {
            String version = resolvedVersion("datasync_minecraft");
            return !Boolean.getBoolean("wathe.disableDataSyncOverlap")
                    && (version.equals("0.10.2") || version.equals("0.9.0"));
        }
        // Resourceful Lib 的匹配器是可选兼容点，未核对的版本不接管它的候选集合。
        if (mixinClassName.equals("dev.doctor4t.wathe.mixin.client.HandcraftedHighlightMixin")) {
            return !Boolean.getBoolean("wathe.disableFurnitureHighlightIndex")
                    && resolvedVersion("handcrafted").equals("4.0.3")
                    && resolvedVersion("resourcefullib").equals("3.0.12");
        }
        // 只在客户端安装了 Handcrafted 时启用单次烘焙内的家具面复用。兼容性排查时可用
        // -Dwathe.disableFurnitureReuse=true 成对关闭作用域和复用逻辑，不改变旧的方块状态索引。
        if (mixinClassName.startsWith("dev.doctor4t.wathe.mixin.client.HandcraftedQuadMixin")) {
            return resolvedVersion("handcrafted").equals("4.0.3")
                    && !Boolean.getBoolean("wathe.disableFurnitureReuse");
        }
        if (!FabricLoader.getInstance().isModLoaded("sodium")) {
            return !mixinClassName.contains("dev.doctor4t.wathe.mixin.compat.sodium");
        } else return !mixinClassName.equals("dev.doctor4t.wathe.mixin.client.scenery.SceneryWorldRendererMixin");
    }

    // 查询元数据不需要提前初始化可选模组的类。缺失或升级时默认走该模组自己的完整路径。
    private static String resolvedVersion(String modId) {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
                .orElse("");
    }

    @Override
    public void acceptTargets(Set<String> set, Set<String> set1) {

    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode classNode, String mixinClassName, IMixinInfo iMixinInfo) {

    }

    @Override
    public void postApply(String s, ClassNode classNode, String s1, IMixinInfo iMixinInfo) {

    }
}
