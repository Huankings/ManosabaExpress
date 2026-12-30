package dev.doctor4t.wathe.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.doctor4t.wathe.client.startup.DataSyncReachability;
import dev.upcraft.datasync.DataSyncMod;
import net.minecraft.client.main.Main;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * DataSync 在静态初始化中同步探测连通性，没有提供异步接口。只对核对过的两个版本启用这对注入，
 * 通用初始化、支持者资格、资料预载、登录和所有服务端逻辑仍在原处执行。
 */
@Mixin(DataSyncMod.class)
abstract class DataSyncStartupMixin {
    // 只包裹库中 checkInternetAccess 自己的 send，不拦截其它 HttpClient 或游戏登录流量。
    @WrapOperation(method = "checkInternetAccess", remap = false, require = 0, at = @At(value = "INVOKE",
            target = "Ljava/net/http/HttpClient;send(Ljava/net/http/HttpRequest;Ljava/net/http/HttpResponse$BodyHandler;)Ljava/net/http/HttpResponse;"))
    private static HttpResponse<Void> wathe$collectCheck(HttpClient client, HttpRequest request,
                                                          HttpResponse.BodyHandler<Void> handler,
                                                          Operation<HttpResponse<Void>> original)
            throws IOException, InterruptedException {
        return DataSyncReachability.send(client, request, handler, original);
    }

    @Mixin(Main.class)
    abstract static class Prepare {
        // 只在真正的游戏主入口、即将进入原版注册时发起。未经过此入口时，消费端自动走原流程。
        @Inject(method = "main", require = 0, at = @At(value = "INVOKE",
                target = "Lnet/minecraft/Bootstrap;initialize()V"))
        private static void wathe$prepareCheck(String[] args, CallbackInfo ci) {
            DataSyncReachability.prepare();
        }
    }
}
