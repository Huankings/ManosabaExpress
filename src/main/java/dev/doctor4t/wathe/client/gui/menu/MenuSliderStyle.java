package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.util.math.MathHelper;

/** 复用菜单音量的主题纹理，原生滑块仍负责输入与数值。 */
final class MenuSliderStyle {
    private MenuSliderStyle() {
    }

    static void draw(DrawContext context, SliderWidget slider, double value, float opacity,
                     boolean adjusting, boolean titlePanel) {
        int x = slider.getX();
        int y = slider.getY();
        int width = slider.getWidth();
        int height = slider.getHeight();
        if (opacity <= 0 || width < 8 || height <= 0) {
            return;
        }
        float hover = slider.active ? MenuTheme.highlight(slider) : 0;
        // 与原版 setValueFromMouse 使用同样的起点和宽度，圆形拇指中心准确指向实际值。
        float travel = width - 8F;
        float fill = travel * (float) MathHelper.clamp(value, 0, 1);
        float knob = x + 4 + fill;
        float trackHeight = height * .145F;
        float trackY = y + height * .72F - trackHeight / 2;
        float trackOpacity = slider.active ? opacity : opacity * .43F;
        if (!titlePanel) {
            MenuCanvas.surface(context, x, y, width, height, slider.active ? MenuCanvas.GLASS : MenuCanvas.DISABLED,
                    hover, MenuTheme.hue(7100), opacity);
        }
        MenuTheme.drawKeyboardFocus(context, slider, opacity);
        MenuCanvas.surface(context, x + 4, trackY, travel, trackHeight, MenuCanvas.TRACK, 0, MenuTheme.hue(1700), trackOpacity);
        MenuCanvas.surface(context, x + 4, trackY, fill, trackHeight, MenuCanvas.TRACK_FILL, 0, MenuTheme.hue(2300), trackOpacity);
        float knobSize = Math.min(6, height * (.23F + hover * .040F + (adjusting ? .025F : 0)));
        if (slider.active && (titlePanel || adjusting || hover > .01F)) {
            float glow = knobSize * 2.8F;
            MenuCanvas.ornament(context, knob - glow / 2, y + height * .72F - glow / 2, glow, glow,
                    200, 512, 128, 128, MenuArt.opacity(0xCCF2AEDC, opacity * (titlePanel ? .9F : .25F + .75F * hover)));
        }
        MenuCanvas.surface(context, knob - knobSize / 2, y + height * .72F - knobSize / 2,
                knobSize, knobSize, MenuCanvas.KNOB, 0, 0, trackOpacity);
        int tint = MenuArt.opacity(slider.active ? 0xFFF7E9F1 : 0xFFC0B8C1, opacity);
        float labelSize = MathHelper.clamp(height * .37F, 5.8F, 9F);
        if (!MenuFonts.canStyle(slider.getMessage()) || !MenuFonts.center(context, slider.getMessage(), x + width / 2F,
                y + height * .06F, width - 8, labelSize, false, false, tint)) {
            var font = MinecraftClient.getInstance().textRenderer;
            context.drawCenteredTextWithShadow(font, slider.getMessage(), x + width / 2, y + 2, tint);
        }
    }
}
