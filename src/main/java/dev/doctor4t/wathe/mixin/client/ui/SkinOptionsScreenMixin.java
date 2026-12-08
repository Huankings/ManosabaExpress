package dev.doctor4t.wathe.mixin.client.ui;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.screen.option.SkinOptionsScreen;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(SkinOptionsScreen.class)
public class SkinOptionsScreenMixin {
    @WrapOperation(method = "addOptions", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/widget/CyclingButtonWidget$Builder;build(Lnet/minecraft/text/Text;Lnet/minecraft/client/gui/widget/CyclingButtonWidget$UpdateCallback;)Lnet/minecraft/client/gui/widget/CyclingButtonWidget;"))
    private CyclingButtonWidget<Boolean> wathe$lockModelPartButton(CyclingButtonWidget.Builder<Boolean> builder,
            Text label, CyclingButtonWidget.UpdateCallback<Boolean> callback, Operation<CyclingButtonWidget<Boolean>> original) {
        // 只锁这一循环创建的皮肤部件按钮，主手控件走后面的 SimpleOption。单值列表也能挡住滚轮切换。
        builder.values(List.of(true)).initially(true);
        CyclingButtonWidget<Boolean> button = original.call(builder, label, callback);
        button.active = false;
        return button;
    }
}
