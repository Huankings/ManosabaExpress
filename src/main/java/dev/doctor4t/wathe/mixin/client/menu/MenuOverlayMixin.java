package dev.doctor4t.wathe.mixin.client.menu;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.doctor4t.wathe.client.gui.menu.MenuTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SplashOverlay.class)
abstract class MenuOverlayMixin {
    @Shadow @Final private MinecraftClient client;
    @Shadow @Final private boolean reloading;
    @Shadow private float progress;
    @Shadow private long reloadCompleteTime;

    @Unique private static boolean wathe$initialSplashRendered;
    @Unique private boolean wathe$startup;
    @Unique private boolean wathe$startupSucceeded;
    @Unique private double wathe$started = Double.NaN;

    @Inject(method = "render", at = @At("HEAD"))
    private void wathe$startVisibleAnimation(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (Double.isNaN(wathe$started)) {
            wathe$started = MenuTheme.frameTime();
            // 强制回退重载也使用 reloading=false。只有进程第一张原版启动遮罩能使用首启画面。
            wathe$startup = !wathe$initialSplashRendered && !reloading;
            wathe$initialSplashRendered = true;
        }
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screen/Screen;render(Lnet/minecraft/client/gui/DrawContext;IIF)V"))
    private void wathe$omitUnderlyingScreen(Screen screen, DrawContext context, int mouseX, int mouseY, float delta,
                                             Operation<Void> original) {
        // 原版 SplashOverlay 会绕过 renderWithTooltip 直接绘制选项页。其文字批次可能晚于遮罩提交。
        // 全屏加载阶段不提交父页，退场时在下方用正式入口完整绘制一次。
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;fill(Lnet/minecraft/client/render/RenderLayer;IIIII)V"))
    private void wathe$omitVanillaTint(DrawContext context, RenderLayer layer, int x1, int y1, int x2, int y2,
                                       int color, Operation<Void> original) {
        // 避免带深度的原版品牌色盖住主题与文字。原版回调和计时仍在原方法中执行。
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;drawTexture(Lnet/minecraft/util/Identifier;IIIIFFIIII)V"))
    private void wathe$omitVanillaLogo(DrawContext context, Identifier texture, int x, int y, int width, int height,
                                       float u, float v, int regionWidth, int regionHeight, int textureWidth,
                                       int textureHeight, Operation<Void> original) {
        // 主题负责标志和进度条，避免原标志残留在交接的第一帧。
    }

    @Inject(method = "renderProgressBar", at = @At("HEAD"), cancellable = true)
    private void wathe$omitVanillaProgress(DrawContext context, int minX, int minY, int maxX, int maxY, float opacity,
                                           CallbackInfo ci) {
        ci.cancel();
    }

    // 1.21.1 的第一个 accept 接收 Optional.empty()，第二个处理异常。必须在成功回调正常返回后
    // 才做标记。原版失败路径也会写 reloadCompleteTime，单靠完成时间会误收起故障回退界面。
    // 其它模组若替换了这处回调，放弃快速收尾，继续使用原版的移除时机。
    @Inject(method = "render", at = @At(value = "INVOKE", ordinal = 0,
            target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V", shift = At.Shift.AFTER), require = 0)
    private void wathe$recordStartupSuccess(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        wathe$startupSucceeded = wathe$startup;
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void wathe$drawLoadingTheme(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        // 到达这里后，原版已完成异常检查、加载回调以及 Screen.init。首启的品牌淡出被主题完全遮住，
        // 无需再等待两秒。只移除自己的遮罩，复用下方同帧绘制就绪提示的分支，不替玩家确认。
        // 快速进服、首次辅助功能设置、第三方替换页面以及失败时新装上的遮罩仍由原版掌管。
        if (wathe$startupSucceeded && reloadCompleteTime >= 0 && client.isFinishedLoading()
                && client.getOverlay() == (Object) this && client.currentScreen != null
                && client.currentScreen.getClass() == TitleScreen.class) {
            client.setOverlay(null);
        }
        // 原版仍负责进度、成功/失败回调和回收。用当前帧时间给这一轮重载独立计时。
        double now = MenuTheme.frameTime();
        double finishing = reloadCompleteTime < 0 || now - reloadCompleteTime < 1640
                ? -1 : now - reloadCompleteTime - 1640;
        if (!wathe$startup && (finishing >= 0 || client.getOverlay() == null) && client.currentScreen != null) {
            client.currentScreen.renderWithTooltip(context, mouseX, mouseY, delta);
        }
        context.draw(); // 先结算父界面，避免其延迟提交的文字穿透加载遮罩。
        if (client.getOverlay() == (Object) this) {
            MenuTheme.renderSplash(context, wathe$startup, progress, now - wathe$started, finishing);
        } else if (client.getOverlay() instanceof SplashOverlay) {
            // 失败后同帧可能已经安装回退遮罩。旧遮罩最后一帧保持覆盖，下一帧由回退遮罩接手。
            MenuTheme.renderSplash(context, false, progress, now - wathe$started, -1);
        } else if (wathe$startup && client.getOverlay() == null && client.currentScreen != null
                && !MenuTheme.drawBootIfWaiting(client.currentScreen, context)) {
            client.currentScreen.renderWithTooltip(context, mouseX, mouseY, delta);
        }
        context.draw();
    }
}
