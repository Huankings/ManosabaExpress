package dev.doctor4t.wathe.mixin.client.menu;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.doctor4t.wathe.client.gui.menu.MenuTheme;
import net.minecraft.client.font.MultilineText;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(ConfirmScreen.class)
abstract class MenuConfirmationMixin extends Screen {
    protected MenuConfirmationMixin(Text title) {
        super(title);
    }

    @Shadow private int getTitleY() { throw new AssertionError(); }
    @Shadow private int getMessagesHeight() { throw new AssertionError(); }

    @ModifyArg(method = "init", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/font/MultilineText;create(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;I)Lnet/minecraft/client/font/MultilineText;"),
            index = 2)
    private int wathe$wrapWarningInsidePanel(int vanilla) {
        // 原版负责换行及格式化，长存档名、服务器名和难度警告按相同面板宽度排版。
        return MenuTheme.isMenuConfirmation(this) ? MenuTheme.confirmPanelWidth(this) - 26 : vanilla;
    }

    @Inject(method = "getTitleY", at = @At("HEAD"), cancellable = true)
    private void wathe$centerConfirmation(CallbackInfoReturnable<Integer> cir) {
        if (MenuTheme.isMenuConfirmation(this)) {
            cir.setReturnValue(Math.max(17, (height - getMessagesHeight() - 79) / 2 + 15));
        }
    }

    @ModifyArgs(method = "addButtons", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/widget/ButtonWidget$Builder;dimensions(IIII)Lnet/minecraft/client/gui/widget/ButtonWidget$Builder;"))
    private void wathe$layoutNativeConfirmationButtons(Args args) {
        if (MenuTheme.isMenuConfirmation(this)) {
            int panelWidth = MenuTheme.confirmPanelWidth(this);
            int gap = 8;
            int buttonWidth = (panelWidth - 26 - gap) / 2;
            int left = (width - 2 * buttonWidth - gap) / 2;
            boolean confirm = args.<Integer>get(0) < width / 2;
            args.set(0, confirm ? left : left + buttonWidth + gap);
            args.set(1, Math.min(height - 35, getTitleY() + 20 + getMessagesHeight() + 12));
            args.set(2, buttonWidth);
            args.set(3, 22);
        }
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;drawCenteredTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)V"))
    private void wathe$drawThemedConfirmationHeading(DrawContext context, TextRenderer renderer, Text title,
                                                    int x, int y, int color, Operation<Void> original) {
        if (!MenuTheme.isMenuConfirmation(this)) {
            original.call(context, renderer, title, x, y, color);
            return;
        }
        var matrices = context.getMatrices();
        matrices.push();
        try {
            matrices.translate(0, MenuTheme.confirmOffset(this), 0);
            if (!MenuTheme.renderConfirmTitle(context, this, title, x, y)) {
                original.call(context, renderer, title, x, y, color);
            }
        } finally {
            matrices.pop();
        }
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/font/MultilineText;drawCenterWithShadow(Lnet/minecraft/client/gui/DrawContext;II)V"))
    private void wathe$moveNativeWarning(MultilineText warning, DrawContext context, int x, int y,
                                                Operation<Void> original) {
        float offset = MenuTheme.confirmOffset(this);
        if (offset == 0) {
            original.call(warning, context, x, y);
            return;
        }
        var matrices = context.getMatrices();
        matrices.push();
        try {
            // 已排版的警告文字跟随面板，动作确认仍由原版按钮处理。
            matrices.translate(0, offset, 0);
            original.call(warning, context, x, y);
        } finally {
            matrices.pop();
        }
    }
}
