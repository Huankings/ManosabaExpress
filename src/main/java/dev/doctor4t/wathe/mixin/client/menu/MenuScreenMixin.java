package dev.doctor4t.wathe.mixin.client.menu;

import dev.doctor4t.wathe.client.gui.menu.MenuTheme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
abstract class MenuScreenMixin {
    @Inject(method = "renderWithTooltip", at = @At("HEAD"), cancellable = true)
    private void wathe$layoutWidgets(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Screen screen = (Screen) (Object) this;
        // 仅替换已确认主动退出所产生的原版进度 / 保存页。其他 ProgressScreen 仍走连接或原版流程。
        if (MenuTheme.drawLeaving(screen, context)) {
            ci.cancel();
            return;
        }
        if (MenuTheme.isWorldPreparation(screen)) {
            MenuTheme.renderWorldPreparation(screen, context, mouseX, mouseY);
            ci.cancel();
            return;
        }
        if (MenuTheme.drawBootIfWaiting(screen, context)) {
            ci.cancel();
            return;
        }
        MenuTheme.beforeScreenRender(screen, context, mouseX, mouseY);
    }

    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void wathe$drawMenuBackground(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        // 在实际背景阶段接管已登记的界面，避免覆盖列表、输入框和模组自绘按钮。
        if (MenuTheme.renderBackground((Screen) (Object) this, context)) {
            ci.cancel();
        }
    }

    @Inject(method = "renderWithTooltip", at = @At("TAIL"))
    private void wathe$drawTransition(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        MenuTheme.afterScreenRender((Screen) (Object) this, context);
    }
}
