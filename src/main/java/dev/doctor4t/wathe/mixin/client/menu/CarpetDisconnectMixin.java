package dev.doctor4t.wathe.mixin.client.menu;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 仅补齐 Carpet 1.4.147+v240613 在 MC 1.21.1 主动退出多人时漏掉的客户端清理。
 * 该版监听 disconnect(Screen)，而暂停页的多人分支调用 disconnect()，直接转入
 * disconnect(Screen, boolean)。主动退出也未必经过被动掉线的 onDisconnected。
 * 若握手标志留到下一个单人世界，Carpet 会把本地服务器当作远端会话，用 null 关闭脚本。
 */
public final class CarpetDisconnectMixin {
    private CarpetDisconnectMixin() {
    }

    /** 通过两个公开静态方法交还会话，既不写 Carpet 的私有标志，也不引入必装依赖。 */
    @Pseudo
    @Mixin(targets = "carpet.network.CarpetClient", remap = false)
    public interface Hooks {
        @Invoker(value = "isCarpet", remap = false)
        static boolean wathe$isCarpet() {
            throw new AssertionError();
        }

        @Invoker(value = "disconnect", remap = false)
        static void wathe$disconnect() {
            throw new AssertionError();
        }
    }

    @Mixin(MinecraftClient.class)
    abstract static class Client {
        @Inject(method = "disconnect()V", at = @At("HEAD"))
        private void wathe$endRemoteCarpetSession(CallbackInfo ci) {
            MinecraftClient client = (MinecraftClient) (Object) this;
            var handler = client.getNetworkHandler();
            // ConnectScreen 建连前也会调用此重载。只在远端世界确实还挂在客户端时处理，
            // 排除空连接、内存连接、单人存档和作为局域网房主运行的集成服务器。
            if (client.world == null || client.getServer() != null || handler == null
                    || handler.getConnection().isLocal()) {
                return;
            }
            // 只在客户端主线程的原版退出路径同步归还已握手的那次会话。已清理、未装 Carpet
            // 的远端都不会再进一次 disconnect，尤其不能等到下一次本地服务器建立后才补做。
            if (Hooks.wathe$isCarpet()) {
                Hooks.wathe$disconnect();
            }
        }
    }
}
