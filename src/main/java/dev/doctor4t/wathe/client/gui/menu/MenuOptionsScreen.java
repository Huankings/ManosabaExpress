package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;

/** 从原版选项页及标题页都能返回同一个父页。 */
final class MenuOptionsScreen extends Screen {
    private final Screen parent;

    MenuOptionsScreen(Screen parent) {
        super(Text.translatable("wathe.menu.options"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        MenuPreferences preferences = MenuTheme.preferences();
        int left = width / 2 - 100;
        int top = Math.max(28, height / 2 - 52);
        // 用原生切换控件提供鼠标、键盘焦点、翻译及读屏语义。
        var performance = CyclingButtonWidget.<Boolean>builder(low ->
                        Text.translatable(low ? "wathe.menu.low" : "wathe.menu.standard"))
                .values(false, true)
                .initially(preferences.lowDetail)
                .build(left, top, 200, 20, Text.translatable("wathe.menu.performance"),
                        (button, value) -> {
                            preferences.lowDetail = value;
                            preferences.changed();
                        });
        addDrawableChild(performance);
        addDrawableChild(CyclingButtonWidget.onOffBuilder(preferences.reducedMotion)
                .build(left, top + 25, 200, 20, Text.translatable("wathe.menu.motion"),
                        (button, value) -> {
                            preferences.reducedMotion = value;
                            preferences.changed();
                        }));
        addDrawableChild(new MenuVolumeSlider(left, top + 50, 200));
        addDrawableChild(ButtonWidget.builder(ScreenTexts.DONE, button -> close())
                .dimensions(left, top + 80, 200, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        MenuArt.drawLabel(context, title.getString(), width / 2F, Math.max(10, height / 2F - 81),
                width - 22, 15, true, true, 0xFFF4E6EF, 1);
    }

    @Override
    public void close() {
        MenuTheme.preferences().save();
        if (client != null) {
            client.setScreen(parent);
        }
    }
}
