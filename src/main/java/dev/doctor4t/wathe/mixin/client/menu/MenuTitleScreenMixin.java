package dev.doctor4t.wathe.mixin.client.menu;

import dev.doctor4t.wathe.client.gui.menu.MenuTheme;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.LogoDrawer;
import net.minecraft.client.gui.screen.SplashTextRenderer;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
abstract class MenuTitleScreenMixin {
    @Shadow private boolean doBackgroundFade;
    @Shadow private float backgroundAlpha;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void wathe$hideTitleUnderInitialOverlay(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        TitleScreen screen = (TitleScreen) (Object) this;
        if (MenuTheme.drawBootIfWaiting(screen, context)) {
            ci.cancel();
        } else {
            // 覆盖层会直接调 render，不能依赖 Screen.renderWithTooltip 才装配主题与遮住原版全景。
            MenuTheme.beforeScreenRender(screen, context, mouseX, mouseY);
            if (MenuTheme.renderingThemedTitle(screen)) {
                // 原版淡入前半段只画全景并直接 return，绕过主题背景和控件。首启交接由主题统一混合。
                doBackgroundFade = false;
                backgroundAlpha = 1;
            }
        }
    }

    @Inject(method = "renderPanoramaBackground", at = @At("HEAD"), cancellable = true)
    private void wathe$skipVanillaPanorama(DrawContext context, float delta, CallbackInfo ci) {
        // TitleScreen 会额外调用一次全景绘制。主题已经填满视口，跳过旧图可避免空画面和重复的全景渲染开销。
        if (MenuTheme.renderingThemedTitle((TitleScreen) (Object) this)) {
            ci.cancel();
        }
    }

    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void wathe$drawTitleBackground(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (MenuTheme.renderBackground((TitleScreen) (Object) this, context)) {
            ci.cancel();
        }
    }

    // 只替换当前标题页的美术绘制。Iris 的初始化、Realms 通知和版本文字仍经过 TitleScreen。
    @Redirect(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/LogoDrawer;draw(Lnet/minecraft/client/gui/DrawContext;IF)V"))
    private void wathe$drawVanillaLogo(LogoDrawer logo, DrawContext context, int width, float alpha) {
        if (!MenuTheme.renderingThemedTitle((TitleScreen) (Object) this)) {
            logo.draw(context, width, alpha);
        }
    }

    @Redirect(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screen/SplashTextRenderer;render(Lnet/minecraft/client/gui/DrawContext;ILnet/minecraft/client/font/TextRenderer;I)V"))
    private void wathe$drawVanillaSplash(SplashTextRenderer renderer, DrawContext context, int width, TextRenderer font, int color) {
        if (!MenuTheme.renderingThemedTitle((TitleScreen) (Object) this)) {
            renderer.render(context, width, font, color);
        }
    }
}
