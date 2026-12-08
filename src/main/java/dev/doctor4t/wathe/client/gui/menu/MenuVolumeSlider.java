package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;

final class MenuVolumeSlider extends SliderWidget {
    private final boolean titlePanel;

    MenuVolumeSlider(int x, int y, int width) {
        this(x, y, width, false);
    }

    MenuVolumeSlider(int x, int y, int width, boolean titlePanel) {
        super(x, y, width, 20, ScreenTexts.EMPTY, MenuTheme.preferences().music / 100.0);
        this.titlePanel = titlePanel;
        updateMessage();
    }

    void refreshVolume() {
        value = MenuTheme.preferences().music / 100.0;
        updateMessage();
    }

    @Override
    protected void updateMessage() {
        setMessage(Text.translatable("wathe.menu.music", Math.round(value * 100)));
    }

    @Override
    protected void applyValue() {
        MenuTheme.preferences().setVolume((int) Math.round(value * 100));
    }

    @Override
    public void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
        MenuSliderStyle.draw(context, this, value, alpha, false, titlePanel);
    }
}
