package dev.doctor4t.wathe.mixin.client.ui;

import dev.doctor4t.wathe.WatheConfig;
import dev.doctor4t.wathe.WatheConfig.StaminaHudMode;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screen.option.GameOptionsScreen;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.option.GameOptions;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AccessibilityOptionsScreen.class)
public abstract class AccessibilityOptionsScreenMixin extends GameOptionsScreen {
    protected AccessibilityOptionsScreenMixin(Screen parent, GameOptions options, Text title) {
        super(parent, options, title);
    }

    @Inject(method = "addOptions", at = @At("TAIL"))
    private void wathe$addStaminaHudMode(CallbackInfo ci) {
        // 让原版选项列表处理滚动、键盘选择和叙述。设置只写 Wathe 的本机配置，不触发渲染距离重设。
        CyclingButtonWidget<StaminaHudMode> option = CyclingButtonWidget.<StaminaHudMode>builder(
                        mode -> Text.translatable("wathe.stamina_hud", Text.translatable(mode.translationKey())))
                .values(StaminaHudMode.values())
                .initially(WatheConfig.getStaminaHudMode())
                .omitKeyText()
                .narration(button -> Text.translatable("gui.narrate.button", button.getMessage()))
                .build(0, 0, this.body.getRowWidth(), 20, Text.empty(),
                        (button, mode) -> WatheConfig.setStaminaHudMode(mode));
        this.body.addWidgetEntry(option, null);
    }
}
