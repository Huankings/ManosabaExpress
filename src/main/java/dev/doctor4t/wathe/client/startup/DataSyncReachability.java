package dev.doctor4t.wathe.client.startup;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;

/**
 * 客户端启动期间，只提前执行 DataSync 原有的无参数连通性 GET。
 * 不能在后台预先加载 DataSyncMod 本身，它的静态初始化还注册数据类型，必须保留原来的主线程顺序。
 * 这个类不引用 Minecraft、玩家资料或账号，也不替 DataSync 判断在线状态。
 */
public final class DataSyncReachability {
    private static final URI ENDPOINT = URI.create("https://sessionserver.mojang.com");
    private static FutureTask<HttpResponse<Void>> pending;
    private static boolean consumed;

    private DataSyncReachability() {
    }

    /** 只有游戏客户端正常进入原版初始化时才启动。重复进入、提前加载过 DataSync 都不得再发一次。 */
    public static synchronized void prepare() {
        if (consumed || pending != null) return;
        FutureTask<HttpResponse<Void>> task = new FutureTask<>(() -> {
            // 和已核对的 DataSync 版本一样使用 JDK 默认代理、证书验证和请求策略。
            // 不携带凭据，不加短超时，不使用后台线程池排队，也不向任何其它地址发送请求。
            try (HttpClient client = HttpClient.newHttpClient()) {
                HttpRequest request = HttpRequest.newBuilder(ENDPOINT).build();
                return client.send(request, HttpResponse.BodyHandlers.discarding());
            }
        });
        Thread.ofVirtual().name("Wathe-DataSync-Reachability").start(task);
        pending = task;
    }

    private static synchronized FutureTask<HttpResponse<Void>> take() {
        consumed = true;
        FutureTask<HttpResponse<Void>> result = pending;
        pending = null;
        return result;
    }

    /**
     * 只交接给原先的那一次空 GET。其它模组若改了地址、方法、请求头或请求体，照常执行它的调用。
     * 如果原版初始化比网络先结束，仍在原调用点等真实结果，绝不提前放行、伪造响应或延后到进服。
     */
    public static HttpResponse<Void> send(HttpClient client, HttpRequest request, HttpResponse.BodyHandler<Void> handler,
                                          Operation<HttpResponse<Void>> original) throws IOException, InterruptedException {
        FutureTask<HttpResponse<Void>> task = take();
        if (task == null || !ENDPOINT.equals(request.uri()) || !"GET".equals(request.method())
                || !request.headers().map().isEmpty() || request.bodyPublisher().isPresent()
                || request.timeout().isPresent() || request.version().isPresent() || request.expectContinue()) {
            if (task != null) task.cancel(true);
            return original.call(client, request, handler);
        }
        try {
            return task.get();
        } catch (InterruptedException interrupted) {
            task.cancel(true);
            throw interrupted;
        } catch (ExecutionException failed) {
            // 保留 DataSync 对 IOException / InterruptedException 的离线处理，不把网络失败误报为成功。
            Throwable cause = failed.getCause();
            if (cause instanceof IOException io) throw io;
            if (cause instanceof InterruptedException interrupted) throw interrupted;
            if (cause instanceof RuntimeException runtime) throw runtime;
            if (cause instanceof Error error) throw error;
            throw new IOException(cause);
        }
    }
}
