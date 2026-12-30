package dev.doctor4t.wathe.mixin.client.ui;

import dev.doctor4t.wathe.WatheConfig;
import dev.doctor4t.wathe.WatheConfig.MoodWarningMode;
import dev.doctor4t.wathe.WatheConfig.PotionHudBackground;
import dev.doctor4t.wathe.WatheConfig.StaminaHudMode;
import dev.doctor4t.wathe.client.gui.menu.MenuTheme;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screen.option.GameOptionsScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.option.GameOptions;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AccessibilityOptionsScreen.class)
public abstract class AccessibilityOptionsScreenMixin extends GameOptionsScreen {
    @Unique
    private CyclingButtonWidget<MoodWarningMode> wathe$moodWarningButton;

    protected AccessibilityOptionsScreenMixin(Screen parent, GameOptions options, Text title) {
        super(parent, options, title);
    }

    @Inject(method = "addOptions", at = @At("TAIL"))
    private void wathe$addHudOptions(CallbackInfo ci) {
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

        this.wathe$moodWarningButton = CyclingButtonWidget.<MoodWarningMode>builder(
                        mode -> Text.translatable("wathe.mood_warning", Text.translatable(mode.translationKey())))
                .values(MoodWarningMode.values())
                .initially(WatheConfig.getMoodWarningMode())
                .omitKeyText()
                .narration(button -> Text.translatable("gui.narrate.button", button.getMessage()))
                .build(0, 0, this.body.getRowWidth(), 20, Text.empty(),
                        (button, mode) -> WatheConfig.setMoodWarningMode(mode));
        this.body.addWidgetEntry(this.wathe$moodWarningButton, null);

        CyclingButtonWidget<PotionHudBackground> potionBackground = CyclingButtonWidget.<PotionHudBackground>builder(
                        mode -> Text.translatable("wathe.potion_hud_background", Text.translatable(mode.translationKey())))
                .values(PotionHudBackground.values())
                .initially(WatheConfig.getPotionHudBackground())
                .omitKeyText()
                .narration(button -> Text.translatable("gui.narrate.button", button.getMessage()))
                .build(0, 0, this.body.getRowWidth(), 20, Text.empty(),
                        (button, mode) -> WatheConfig.setPotionHudBackground(mode));
        this.body.addWidgetEntry(potionBackground, null);

        // 加入原版选项列表，沿用滚动、焦点和读屏。此项仅在客户端生效，游戏中修改只影响下一次交接。
        var transition = CyclingButtonWidget.onOffBuilder(MenuTheme.completeTransitions())
                .tooltip(value -> Tooltip.of(Text.translatable("wathe.menu.transition.tooltip")))
                .build(0, 0, this.body.getRowWidth(), 20, Text.translatable("wathe.menu.transition"),
                        (button, enabled) -> MenuTheme.setCompleteTransitions(enabled));
        this.body.addWidgetEntry(transition, null);
    }

    @Override
    public void tick() {
        super.tick();
        MoodWarningMode current = WatheConfig.getMoodWarningMode();
        // 玩家打开辅助功能时也可能收到全局指令。更新按钮的当前项，避免下一次按下时从旧值切换。
        if (this.wathe$moodWarningButton != null && this.wathe$moodWarningButton.getValue() != current) {
            this.wathe$moodWarningButton.setValue(current);
        }
    }
}
