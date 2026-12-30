package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.util.Random;

/** 按网页原型的图层顺序组装布景、字样和粒子，所有运动保留逻辑坐标的小数部分。 */
public final class MenuArt {
    // 原有 HUD 与投票页继续使用原有星点和秤盘，菜单 V2 的独立零件只由 ExpressScene 管理。

    private static final float[] ANGLE = new float[65];
    private static final float[] RADIUS = new float[ANGLE.length];
    private static final float[] DRIFT = new float[ANGLE.length];

    static {
        Random random = new Random(0x7ae498);
        for (int i = 0; i < ANGLE.length; i++) {
            ANGLE[i] = random.nextFloat() * MathHelper.TAU;
            RADIUS[i] = (float) Math.sqrt(random.nextFloat());
            DRIFT[i] = random.nextFloat() * MathHelper.TAU;
        }
    }

    private MenuArt() {
    }

    static float clampProgress(double elapsed, int duration) {
        return (float) MathHelper.clamp(elapsed / duration, 0, 1);
    }

    static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }

    static float easeOut(float t) {
        float rest = 1 - t;
        return 1 - rest * rest * rest;
    }

    static void frame(DrawContext context, int width, int height, int color) {
        float margin = MathHelper.clamp(width * .0125F, 3, 9);
        float alpha = (color >>> 24) / 255F;
        float length = MathHelper.clamp(width * .022F, 7, 14);
        frameSegment(context, margin, margin, width - 2 * margin, .7F, alpha * .28F);
        frameSegment(context, margin, height - margin, width - 2 * margin, .7F, alpha * .28F);
        frameSegment(context, margin, margin, .7F, height - 2 * margin, alpha * .28F);
        frameSegment(context, width - margin, margin, .7F, height - 2 * margin, alpha * .28F);
        for (int row = 0; row < 2; row++) {
            for (int column = 0; column < 2; column++) {
                float x = column == 0 ? margin : width - margin;
                float y = row == 0 ? margin : height - margin;
                frameSegment(context, column == 0 ? x : x - length, y, length, .75F, alpha);
                frameSegment(context, x, row == 0 ? y : y - length, .75F, length, alpha);
                diamond(context, x, y, 4.8F, opacity(0xEBC78C9E, alpha));
            }
        }
    }

    private static void frameSegment(DrawContext context, float x, float y, float width, float height, float alpha) {
        MenuCanvas.surface(context, x, y, width, height, MenuCanvas.FRAME, 0, 0, alpha);
    }

    static void stars(DrawContext context, int width, int height, double elapsed, float alpha) {
        MenuPreferences options = MenuTheme.preferences();
        int count = options.lowDetail ? 28 : ANGLE.length;
        float time = options.reducedMotion ? 0 : (float) (elapsed / 1000);
        for (int i = 0; i < count; i++) {
            float x = width * ((i + 1) * .618034F % 1);
            float y = height * ((i + 1) * .754878F % 1);
            float twinkle = .46F + .28F * MathHelper.sin(time * .75F + DRIFT[i]);
            spark(context, x, y, 1.4F + RADIUS[i] * 1.2F, opacity(0x8DDBA5C5, twinkle * alpha));
        }
    }

    static Text reloadText() {
        return Text.translatableWithFallback("wathe.menu.reload",
                ExpressScene.chinese() ? "正在重新加载资源…" : "Reloading resources…");
    }

    // 保留既有首启绘制入口，便于外部兼容和隔离测试。最后一个参数是原版 SplashOverlay 已计算的进度。
    static void boot(DrawContext context, int width, int height, double time, boolean ready, double exit, float progress) {
        ExpressScene.boot(context, width, height, time, ready, exit, progress);
    }

    // 公告只复用装饰图集与秤盘关节。与菜单正文一样，局内字体仍由当前 TextRenderer 决定。
    public static void scalePan(DrawContext context, float x, float y, float size, double time, boolean mirror, float alpha) {
        float direction = mirror ? -1 : 1;
        boolean reduced = MenuTheme.preferences().reducedMotion;
        float wobble = reduced ? 0 : MathHelper.sin((float) (time / 810) + (mirror ? 2.2F : 0));
        float swing = reduced ? 0 : MathHelper.sin((float) (time / 674) + (mirror ? 2.6F : 0));
        MatrixStack stack = context.getMatrices();
        stack.push();
        try {
            stack.translate(x, y + wobble * 2, 0);
            stack.scale(direction * size / 122, size / 122, 1);
            stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(wobble * 2.2F));
            MenuCanvas.ornament(context, -61, -10, 126, 38, 512, 0, 480, 144, opacity(0xFFFDF1F6, alpha));
            // 只在挂钩处摆动秤盘，横梁独立呼吸。贴图线条来自原型的 SVG 路径。
            stack.translate(32.2F, 8.1F, 0);
            stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(swing * 6));
            MenuCanvas.ornament(context, -30, -6, 64, 80, 512, 160, 256, 320, opacity(0xFFFDF1F6, alpha));
        } finally {
            stack.pop();
        }
    }

    static void loading(DrawContext context, int width, int height, Text status, double age, double statusAge, double finishing) {
        float alpha = finishing < 0 ? 1 : 1 - smooth(clampProgress(finishing - 100, 260));
        // 普通资源重载、保存退出及数据包校验保留原有圆形星系，避免误显示进服卷宗。
        ExpressDraw g = new ExpressDraw(context, width, height);
        if (alpha > .05F) {
            g.push().fade(alpha);
            ExpressScene.sky(g, g.still ? 9.32 : age / 1000);
            g.wash(0x440C0718);
            ExpressScene.frame(g);
            g.pop();
        }
        MenuGalaxyParticles.loading(context, width, height, age, finishing);
        if (alpha > .04F) {
            String message = status.getString();
            float reveal = MenuTheme.preferences().reducedMotion ? 1
                    : clampProgress(statusAge + 20, Math.max(20, message.length() * 18));
            drawLabel(context, message, width / 2F, height * .319F, width - 26,
                    MathHelper.clamp(width * .044F, 10, 24), true, true, opacity(0xFFFCE8EE, alpha), reveal);
        }
    }

    static void drawLabel(DrawContext context, String text, float x, float y, float width, float fontSize,
                          boolean serif, boolean bold, int tint, float reveal) {
        if (MenuFonts.center(context, text, x, y, width, fontSize, serif, bold, tint, reveal)) {
            return;
        }
        var font = MinecraftClient.getInstance().textRenderer;
        if (font != null) {
            int shown = Math.min(text.length(), (int) (text.length() * reveal));
            String fallback = font.trimToWidth(text.substring(0, shown), (int) width);
            context.getMatrices().push();
            try {
                context.getMatrices().translate(x - font.getWidth(fallback) / 2F, y, 0);
                context.drawText(font, fallback, 0, 0, tint, true);
            } finally {
                context.getMatrices().pop();
            }
        }
    }

    public static void spark(DrawContext context, float x, float y, float size, int tint) {
        MenuCanvas.ornament(context, x - size / 2, y - size / 2, size, size, 200, 512, 128, 128, tint);
    }

    static void diamond(DrawContext context, float x, float y, float size, int tint) {
        MenuCanvas.ornament(context, x - size / 2, y - size / 2, size, size, 340, 512, 128, 128, tint);
    }

    static int opacity(int color, float alpha) {
        return (color & 0xFFFFFF) | Math.round((color >>> 24) * MathHelper.clamp(alpha, 0, 1)) << 24;
    }
}
