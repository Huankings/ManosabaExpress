package dev.doctor4t.wathe.mixin.client.menu;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.doctor4t.wathe.client.gui.menu.MenuNavigation;
import dev.doctor4t.wathe.client.gui.menu.MenuPackMotion;
import dev.doctor4t.wathe.client.gui.menu.MenuTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DownloadingTerrainScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.LevelLoadingScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.screen.world.WorldListWidget;
import net.minecraft.client.network.CookieStorage;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.sound.MusicTracker;
import net.minecraft.server.WorldGenerationProgressTracker;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

final class MenuLifecycleMixin {
    private MenuLifecycleMixin() {
    }

    @Mixin(MinecraftClient.class)
    abstract static class Client {
        // 只在首次资源加载时给游戏线程留出时间。玩家如果设置了更低的上限，继续使用较低值。
        @Unique private static final int WATHE_STARTUP_FPS = 90;
        @Shadow public Screen currentScreen;

        @Inject(method = "setScreen", at = @At("HEAD"))
        private void wathe$rememberScreenContext(Screen next, CallbackInfo ci) {
            MenuTheme.screenChanging(currentScreen, next);
            MenuNavigation.beforeScreenChange(currentScreen, next);
            MenuTheme.resetWorldPreparation(next);
        }

        @Inject(method = "getFramerateLimit", at = @At("HEAD"), cancellable = true)
        private void wathe$respectMenuFrameLimit(CallbackInfoReturnable<Integer> cir) {
            MinecraftClient client = (MinecraftClient) (Object) this;
            if (MenuTheme.usesMenuFrameLimit(client)) {
                int limit = client.getWindow().getFramerateLimit();
                // 原版的 260 档实际表示不限帧。在首启时无意义地提交数千帧会和模型解析、烘焙争用资源。
                // 加载回调完成就恢复玩家设置，等待确认、标题动画、局内重载与后台窗口都沿用既有策略。
                cir.setReturnValue(!client.isFinishedLoading() && client.getOverlay() instanceof SplashOverlay
                        ? Math.min(limit, WATHE_STARTUP_FPS) : limit);
            }
        }
    }

    @Mixin(OptionsScreen.class)
    abstract static class Options {
        @Inject(method = "close", at = @At("HEAD"), cancellable = true)
        private void wathe$animateReturnToOptionsParent(CallbackInfo ci) {
            // 完成和 Esc 共用 close。打开内部页面走 setScreen，不进入这个退场分支。
            if (MenuTheme.deferOptionsClose((OptionsScreen) (Object) this)) {
                ci.cancel();
            }
        }
    }

    @Mixin(ConnectScreen.class)
    abstract static class Connect {
        @Shadow private Text status;

        @Inject(method = "connect(Lnet/minecraft/client/gui/screen/Screen;Lnet/minecraft/client/MinecraftClient;Lnet/minecraft/client/network/ServerAddress;Lnet/minecraft/client/network/ServerInfo;ZLnet/minecraft/client/network/CookieStorage;)V",
                at = @At("HEAD"))
        private static void wathe$captureServerList(Screen parent, MinecraftClient client, ServerAddress address,
                                                     ServerInfo server, boolean quickPlay, CookieStorage cookies, CallbackInfo ci) {
            MenuNavigation.beginMultiplayer(client, parent, quickPlay);
        }

        @Inject(method = "connect(Lnet/minecraft/client/gui/screen/Screen;Lnet/minecraft/client/MinecraftClient;Lnet/minecraft/client/network/ServerAddress;Lnet/minecraft/client/network/ServerInfo;ZLnet/minecraft/client/network/CookieStorage;)V",
                at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MinecraftClient;disconnect()V"))
        private static void wathe$startSummons(Screen parent, MinecraftClient client, ServerAddress address,
                                                ServerInfo server, boolean quickPlay, CookieStorage cookies, CallbackInfo ci) {
            // 原版已通过重复发起检查。先接续 disconnect 短暂设置的 ProgressScreen，再交给 ConnectScreen。
            // 直接连接的默认名字有时是地址，这种情况使用通用称呼，不把地址印在纸面上。
            MenuTheme.beginConnection(server == null || java.util.Objects.equals(server.name, server.address) ? "" : server.name);
        }

        @Inject(method = "render", at = @At("HEAD"))
        private void wathe$observeRealStatus(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
            // 连接线程提供实际状态，绘制线程只记录变更时间，不改动网络任务或连接错误。
            MenuTheme.noteConnectionStatus((ConnectScreen) (Object) this, status);
        }

        @Redirect(method = "render", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;drawCenteredTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)V"))
        private void wathe$useAnimatedStatus(DrawContext context, TextRenderer font, Text text, int x, int y, int color) {
            // 主题从同一个状态绘制逐字文本，连接页自带的读屏和取消按钮仍照常运行。
            if (!MenuTheme.renderingLoadingScreen((ConnectScreen) (Object) this)) {
                context.drawCenteredTextWithShadow(font, text, x, y, color);
            }
        }
    }

    @Mixin(LevelLoadingScreen.class)
    abstract static class WorldProgress {
        @Shadow @Final private WorldGenerationProgressTracker progressProvider;

        @Inject(method = "render", at = @At("HEAD"))
        private void wathe$realWorldProgress(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
            // 进度来自真实区块追踪器，和原版 getPercentage 使用同一份数据。
            MenuTheme.setWorldPercent((LevelLoadingScreen) (Object) this, progressProvider.getProgressPercentage());
        }

        @WrapOperation(method = "render", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;drawCenteredTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)V"))
        private void wathe$movePercentToMeter(DrawContext context, TextRenderer font, Text value, int x, int y,
                                               int color, Operation<Void> original) {
            // 只在新进场页省略原坐标的百分比，保留读屏和原版进度追踪。
            if (!MenuTheme.drawingTrial((LevelLoadingScreen) (Object) this)) original.call(context,font,value,x,y,color);
        }

        // 原版在主题背景之后把黑色区块图画到屏幕中央，会挡住星系上半部。仅省略主题页的这一次绘制，
        // 百分比、进度跟踪、读屏和加载结束仍完全交给原版，其他调用 drawChunkMap 的界面不受影响。
        @WrapOperation(method = "render", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/screen/world/LevelLoadingScreen;drawChunkMap(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/server/WorldGenerationProgressTracker;IIII)V"))
        private void wathe$keepGalaxyVisible(DrawContext context, WorldGenerationProgressTracker tracker,
                                             int x, int y, int size, int gap, Operation<Void> original) {
            if (!MenuTheme.renderingLoadingScreen((LevelLoadingScreen) (Object) this)) {
                original.call(context, tracker, x, y, size, gap);
            }
        }
    }

    @Mixin(DownloadingTerrainScreen.class)
    abstract static class Terrain {
        @WrapOperation(method = "render", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;drawCenteredTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)V"))
        private void wathe$moveTerrainStatus(DrawContext context, TextRenderer font, Text value, int x, int y,
                                              int color, Operation<Void> original) {
            // 原地形状态移到传唤状下方；局内换维度继续走原来分支。
            if (!MenuTheme.drawingTrial((DownloadingTerrainScreen) (Object) this)) original.call(context,font,value,x,y,color);
        }

        @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
        private void wathe$drawTerrainBackground(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
            if (MenuTheme.renderBackground((DownloadingTerrainScreen) (Object) this, context)) {
                ci.cancel();
            }
        }
    }

    @Mixin(WorldListWidget.WorldEntry.class)
    abstract static class WorldEntry {
        @Shadow @Final private SelectWorldScreen screen;

        @Inject(method = "play", at = @At("HEAD"))
        private void wathe$captureWorldList(CallbackInfo ci) {
            MenuNavigation.beginWorld(screen, (WorldListWidget.WorldEntry) (Object) this);
        }
    }

    @Mixin(GameMenuScreen.class)
    abstract static class Disconnect {
        @WrapMethod(method = "disconnect")
        private void wathe$trackActualDisconnect(Operation<Void> original) {
            // 举报草稿确认完成后才真正进入这里。退出方法中途被取消或抛错时同样需要收回
            // 已提交的暂停页动画，否则下一帧仍会把所有 Wathe 按钮的透明度算成零。
            MenuNavigation.runDisconnect(original::call);
        }

        @ModifyArg(method = "disconnect",
                at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MinecraftClient;setScreen(Lnet/minecraft/client/gui/screen/Screen;)V"))
        private Screen wathe$restoreOrigin(Screen vanilla) {
            // 只改变保存或断开完成后打开的页面。Realms、举报草稿和服务器清理都保留原分支。
            return MenuNavigation.disconnectTarget(vanilla);
        }
    }

    @Mixin(MusicTracker.class)
    abstract static class Music {
        @Shadow @Final private MinecraftClient client;

        @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
        private void wathe$yieldTitleTrack(CallbackInfo ci) {
            if (MenuTheme.ownsTitleMusic(client)) {
                ci.cancel();
            }
        }
    }

    @Mixin(GameRenderer.class)
    abstract static class WorldReveal {
        @Shadow @Final private MinecraftClient client;

        @WrapMethod(method = "render")
        private void wathe$sampleMenuFrame(RenderTickCounter tickCounter, boolean tick, Operation<Void> original) {
            MenuTheme.beginFrame(client);
            try {
                original.call(tickCounter, tick);
            } finally {
                MenuTheme.endFrame(client);
            }
        }

        @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;draw()V",
                shift = At.Shift.AFTER))
        private void wathe$drawPackFlightsAfterGuiBatches(RenderTickCounter tickCounter, boolean tick, CallbackInfo ci) {
            // 结算世界和 HUD 后仍处于原 GUI 投影中。用独立批次揭幕，避免 HUD 穿透审判庭。
            MenuTheme.afterGameRender(client);
            if (client.getOverlay() == null && client.currentScreen instanceof MenuPackMotion.Host packs
                    && packs.wathe$packMotion().hasFlights()) {
                // ModernUI 等模组可能在 Screen 返回后才提交列表文字。等游戏绘制完 GUI 后再画飞行卡片，
                // 使用独立的 DrawContext，让底板、图标和文字的裁剪和顺序互不干扰。
                var context = new DrawContext(client, client.getBufferBuilders().getEntityVertexConsumers());
                packs.wathe$packMotion().render(context);
            }
        }
    }
}
