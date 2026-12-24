package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

/** 投票页和轮盘共用菜单的材质与装饰图集，不让局内 Screen 进入主菜单导航、音乐和转场。 */
public final class MapVotingArt {
    public static final int WHITE = 0xFFF4EEF4, MUTED = 0xFFC9BACC, ROSE = 0xFFFFC2D6, AQUA = 0xFF8CD1D9;
    private MapVotingArt() {}

    public static void background(DrawContext ctx, int w, int h, double time) {
        float a = MenuArt.clampProgress(time, 220);
        MenuCanvas.surface(ctx, 0, 0, w, h, MenuCanvas.IN_GAME, 0, 0, a);
        float size = Math.min(w * .82F, h * 1.25F);
        MenuCanvas.ornament(ctx, (w - size) / 2, (h - size) / 2, size, size,
                0, 0, 512, 512, MenuArt.opacity(0x54FFDFEE, a));
        MenuArt.stars(ctx, w, h, time, a);
        MenuArt.frame(ctx, w, h, MenuArt.opacity(0xC6C88CA3, a));
    }

    public static void title(DrawContext ctx, TextRenderer font, Text title, int cx, double time) {
        float p = MenuArt.easeOut(MenuArt.clampProgress(time, 380));
        float s = MenuTheme.reducedMotion() ? 1.4F : 1.2F + .2F * p;
        float offset = font.getWidth(title) * s / 2 + 22;
        MenuArt.scalePan(ctx, cx - offset, 13, 34, time, true, p);
        MenuArt.scalePan(ctx, cx + offset, 13, 34, time, false, p);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(cx, 12, 0);
        ctx.getMatrices().scale(s, s, 1);
        center(ctx, font, title, 0, 0, tint(WHITE, p));
        ctx.getMatrices().pop();
    }

    public static void card(DrawContext ctx, int x, int y, int w, int h, boolean enabled, boolean selected,
                            float hover, boolean focus, float alpha) {
        // PRIMARY 与选中卡片同色，并为圆角外发光预留像素，避免高光在矩形边缘被切断。
        int style = !enabled ? MenuCanvas.DISABLED : selected ? MenuCanvas.PRIMARY : MenuCanvas.GLASS;
        MenuCanvas.surface(ctx, x, y, w, h, style, selected ? 1 : hover, .14F, alpha);
        if (focus) MenuCanvas.surface(ctx, x + 2, y + 2, w - 4, h - 4, MenuCanvas.KEY_FOCUS, 0, 0, alpha);
    }

    public static void bar(DrawContext ctx, int x, int y, int w, float fraction, float alpha) {
        MenuCanvas.surface(ctx, x, y, w, 3, MenuCanvas.TRACK, 0, 0, alpha);
        MenuCanvas.surface(ctx, x, y, w * fraction, 3, MenuCanvas.TRACK_FILL, 0, .06F, alpha);
    }

    public static void diamond(DrawContext ctx, float x, float y, float size, int color) {
        MenuArt.diamond(ctx, x, y, size, color);
    }

    // TextRenderer 对 alpha < 4 的颜色会补全不透明度，因此淡入首帧从 4 开始。
    public static int tint(int color, float alpha) {
        return (color & 0xFFFFFF) | MathHelper.clamp((int) (alpha * 255), 4, 255) << 24;
    }

    public static void center(DrawContext ctx, TextRenderer font, Text text, int x, int y, int color) {
        ctx.drawText(font, text, x - font.getWidth(text) / 2, y, color, false);
    }

    public static Text fit(TextRenderer font, String name, int width) {
        if (font.getWidth(name) <= width) return Text.literal(name);
        return Text.literal(font.trimToWidth(name, Math.max(0, width - font.getWidth("…"))) + "…");
    }

    public static int timerColor(int seconds) {
        if (seconds > 10) return WHITE;
        if (seconds > 5 || MenuTheme.reducedMotion()) return ROSE;
        return net.minecraft.util.math.ColorHelper.Argb.lerp(.5F + .5F * MathHelper.sin((float) (MenuTheme.frameTime() % 1200) * .005236F),
                0xFFFF809F, 0xFFFFC2D6);
    }
}
