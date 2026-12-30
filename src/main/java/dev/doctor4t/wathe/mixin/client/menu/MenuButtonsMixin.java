package dev.doctor4t.wathe.mixin.client.menu;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.doctor4t.wathe.client.gui.menu.MenuTheme;
import dev.doctor4t.wathe.client.gui.menu.MenuWorldTabs;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.gui.widget.PressableTextWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.TextIconButtonWidget;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

final class MenuButtonsMixin {
    private MenuButtonsMixin() {
    }

    @Mixin(PressableWidget.class)
    abstract static class TextButton {
        @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
        private void wathe$drawTextButton(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
            if (MenuTheme.renderButton((PressableWidget) (Object) this, context)) {
                ci.cancel();
            }
        }
    }

    @Mixin(ClickableWidget.class)
    abstract static class Icon {
        @WrapMethod(method = "render")
        private void wathe$renderAtVisualPosition(DrawContext context, int mouseX, int mouseY, float tickDelta,
                                                   Operation<Void> original) {
            var widget = (ClickableWidget) (Object) this;
            MenuTheme.Pose pose = MenuTheme.prepareWidget(widget, context, mouseX, mouseY);
            if (MenuTheme.widgetOpacity(widget)<.016F) return;
            if (pose == MenuTheme.Pose.IDENTITY) {
                original.call(context, mouseX, mouseY, tickDelta);
                return;
            }
            // 鼠标按同一个渲染矩阵反算到控件本地位置，原版悬停与 tooltip 仍然按控件逻辑计算。
            context.getMatrices().push();
            try {
                pose.apply(context);
                if (MenuWorldTabs.offset(widget) != 0) {
                    original.call(context, -10000, -10000, tickDelta);
                } else {
                    original.call(context, MathHelper.floor(pose.localX(mouseX, mouseY)),
                            MathHelper.floor(pose.localY(mouseX, mouseY)), tickDelta);
                }
            } finally {
                context.getMatrices().pop();
            }
        }

        @Inject(method = "isMouseOver", at = @At("HEAD"), cancellable = true)
        private void wathe$hitVisualPosition(double mouseX, double mouseY, CallbackInfoReturnable<Boolean> cir) {
            var widget = (ClickableWidget) (Object) this;
            if (MenuWorldTabs.offset(widget) != 0 || MenuTheme.widgetOpacity(widget)<.32F) {
                cir.setReturnValue(false);
                return;
            }
            MenuTheme.Pose pose = MenuTheme.pose(widget);
            if (pose != MenuTheme.Pose.IDENTITY) {
                cir.setReturnValue(widget.active && widget.visible && pose.contains(widget, mouseX, mouseY));
            }
        }

        @WrapOperation(method = "mouseClicked", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/widget/ClickableWidget;clicked(DD)Z"))
        private boolean wathe$clickVisualPosition(ClickableWidget widget, double mouseX, double mouseY, Operation<Boolean> original) {
            if (MenuWorldTabs.offset(widget) != 0 || MenuTheme.widgetOpacity(widget)<.32F) {
                return false;
            }
            MenuTheme.Pose pose = MenuTheme.pose(widget);
            return pose == MenuTheme.Pose.IDENTITY ? original.call(widget, mouseX, mouseY)
                    : original.call(widget, (double) pose.localX(mouseX, mouseY), (double) pose.localY(mouseX, mouseY));
        }

        @Inject(method = "render", at = @At("TAIL"))
        private void wathe$outlineIcon(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
            MenuTheme.renderIconFrame((ClickableWidget) (Object) this, context);
        }
    }

    @Mixin(SliderWidget.class)
    abstract static class Slider extends ClickableWidget {
        protected Slider(int x, int y, int width, int height, Text message) {
            super(x, y, width, height, message);
        }

        @Shadow protected double value;
        @Shadow private boolean sliderFocused;

        @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
        private void wathe$styleNativeSlider(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
            // 音量、视场角、鼠标灵敏度等仍由原生 SliderWidget 负责事件、步进值和设置写入。
            if (MenuTheme.renderVanillaSlider(context, (SliderWidget) (Object) this, value, alpha,
                    sliderFocused && isFocused())) {
                ci.cancel();
            }
        }

        @WrapMethod(method = "onClick")
        private void wathe$clickSliderAtItsVisualPosition(double x, double y, Operation<Void> original) {
            // 选项页的视场角会随按钮飞行。鼠标取值和命中共用相同的控件坐标变换。
            var pose = MenuTheme.pose(this);
            original.call(pose == MenuTheme.Pose.IDENTITY ? x : (double) pose.localX(x, y), y);
        }

        @WrapMethod(method = "onDrag")
        private void wathe$dragSliderAtItsVisualPosition(double x, double y, double dx, double dy,
                                                         Operation<Void> original) {
            var pose = MenuTheme.pose(this);
            original.call(pose == MenuTheme.Pose.IDENTITY ? x : (double) pose.localX(x, y), y, dx, dy);
        }
    }

    @Mixin(TextIconButtonWidget.IconOnly.class)
    abstract static class TitleIcon {
        @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
        private void wathe$drawNativeIcon(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
            if (MenuTheme.renderNativeTitleIcon((ClickableWidget) (Object) this, context)) {
                ci.cancel();
            }
        }
    }

    @Mixin(PressableTextWidget.class)
    abstract static class TitleLink {
        @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
        private void wathe$smoothCopyrightLink(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
            if (MenuTheme.renderTitleLink((PressableTextWidget) (Object) this, context)) {
                ci.cancel();
            }
        }
    }

    @Mixin(TextFieldWidget.class)
    abstract static class Field {
        @WrapOperation(method = "renderWidget", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lnet/minecraft/util/Identifier;IIII)V"))
        private void wathe$replaceFieldSurface(DrawContext context, Identifier atlas, int x, int y, int width,
                                               int height, Operation<Void> original) {
            // 仅换输入框底板。输入文本、光标、选区、IME 和复制粘贴继续由原生控件处理。
            if (!MenuTheme.renderField((TextFieldWidget) (Object) this, context, x, y, width, height)) {
                original.call(context, atlas, x, y, width, height);
            }
        }
    }

    @Mixin(ButtonWidget.class)
    abstract static class Action {
        @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
        private void wathe$animateRecognizedAction(CallbackInfo ci) {
            // 鼠标和键盘共用 onPress。原控件与回调都保留，客户端 tick 完成转场后继续调用。
            if (MenuTheme.interceptButton((ButtonWidget) (Object) this)) {
                ci.cancel();
            }
        }
    }

    @Mixin(DrawContext.class)
    abstract static class Heading {
        @Inject(method = "drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)I",
                at = @At("HEAD"), cancellable = true)
        private void wathe$smoothTitleVersion(TextRenderer renderer, String edition, int x, int y, int color,
                                               CallbackInfoReturnable<Integer> ci) {
            if (MenuTheme.renderTitleEdition((DrawContext) (Object) this, edition, x, y)) {
                ci.setReturnValue(x + renderer.getWidth(edition));
            }
        }

        @Inject(method = "drawCenteredTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)V",
                at = @At("HEAD"), cancellable = true)
        private void wathe$smoothPageTitle(TextRenderer renderer, Text title, int x, int y, int color, CallbackInfo ci) {
            if (MenuTheme.renderNativeHeading((DrawContext) (Object) this, title, x, y)) {
                ci.cancel();
            }
        }
    }
}
