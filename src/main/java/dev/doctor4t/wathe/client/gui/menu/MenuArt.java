package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Language;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.util.Random;

/** 按网页原型的图层顺序组装布景、字样和粒子，所有运动保留逻辑坐标的小数部分。 */
final class MenuArt {
    static final int[] RIBBON = {0xFFF68DB4, 0xFFD9A8FF, 0xFFA7E1EC, 0xFFF4C198, 0xFFFCD2DF, 0xFFA165BC};
    private static final int[] WING_COLORS = {0xA67F1734, 0xBEA32345, 0xDCDE3159};
    private static final int[] PROP_TILES = {0, 2, 4, 1, 3, 5};
    private static final Identifier SWORD = Identifier.of("wathe", "textures/gui/menu/ritual_sword.png");
    private static final Identifier PROPS = Identifier.of("wathe", "textures/gui/menu/props.png");
    private static final Identifier TITLE = Identifier.of("wathe", "textures/gui/menu/wordmark.png");
    private static final Identifier TITLE_GLYPHS = Identifier.of("wathe", "textures/gui/menu/wordmark_letters.png");
    private static final float[] MAIN_ADVANCE = {103.85F, 56.44F, 66.17F, 60.38F, 48.40F, 56.44F, 62.73F, 56.44F};
    private static final float[] SUB_ADVANCE = {73.17F, 56.11F, 64.75F, 51.68F, 52.83F, 48.29F, 48.29F};
    private static final int STANDARD_PARTICLES = 92;
    private static final int LOW_PARTICLES = 40;
    private static final int STANDARD_BUTTERFLIES = 26;
    private static final int LOW_BUTTERFLIES = 8;
    private static final int SCATTER = 1160;
    private static final int OUTSIDE_HOLD = 150;
    private static final int GATHER = 1010;
    private static final int PARTICLE_CYCLE = SCATTER + OUTSIDE_HOLD + GATHER + 180;
    private static final float[] ANGLE = new float[STANDARD_PARTICLES];
    private static final float[] RADIUS = new float[STANDARD_PARTICLES];
    private static final float[] DRIFT = new float[STANDARD_PARTICLES];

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

    static void background(DrawContext context, int width, int height, boolean world, boolean decorations, double elapsed) {
        if (world) {
            // 使用当前世界做背景，只加原型配色的半透明暗幕，避免与 ModernUI/Iris 重复做全屏模糊。
            MenuCanvas.surface(context, 0, 0, width, height, MenuCanvas.IN_GAME, 0, 0, 1);
        } else {
            MenuCanvas.surface(context, 0, 0, width, height, MenuCanvas.THEATRE, 0, 0, 1);
            seal(context, width, height, .54F, .48F, .52F);
            stars(context, width, height, elapsed, 1);
            if (decorations) {
                sceneArt(context, width, height, elapsed);
            }
            MenuCanvas.surface(context, 0, 0, width, height, MenuCanvas.SCRIM, 0, 0, 1);
        }
        frame(context, width, height, 0xC6C88CA3);
    }

    private static void seal(DrawContext context, int width, int height, float centerX, float centerY, float alpha) {
        float size = Math.min(width * .72F, height * 1.65F);
        MenuCanvas.ornament(context, width * centerX - size / 2, height * centerY - size / 2,
                size, size, 0, 0, 512, 512, opacity(0xFFFFFFFF, alpha));
    }

    private static void stars(DrawContext context, int width, int height, double elapsed, float alpha) {
        MenuPreferences options = MenuTheme.preferences();
        int count = options.lowDetail ? 28 : 65;
        float time = options.reducedMotion ? 0 : (float) (elapsed / 1000);
        for (int i = 0; i < count; i++) {
            float x = width * ((i + 1) * .618034F % 1);
            float y = height * ((i + 1) * .754878F % 1);
            float twinkle = .46F + .28F * MathHelper.sin(time * .75F + DRIFT[i]);
            spark(context, x, y, 1.4F + RADIUS[i] * 1.2F, opacity(0x8DDBA5C5, twinkle * alpha));
        }
    }

    private static void sceneArt(DrawContext context, int width, int height, double elapsed) {
        MenuPreferences options = MenuTheme.preferences();
        boolean reduced = options.reducedMotion;
        float seconds = reduced ? 1.2F : (float) (elapsed / 1000);
        float in = reduced ? 1 : .12F + .88F * easeOut(clampProgress(elapsed, 950));
        float scale = pixelScale(width, height);
        float swordWidth = Math.min(width * .86F, height * 1.48F) * in;
        float swordHeight = swordWidth * 576F / 1024F;
        float swordX = width * .52F + MathHelper.sin(seconds * .9F) * 3.2F * scale;
        float swordY = height * .51F + MathHelper.sin(seconds * 1.15F) * 3.9F * scale;
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        try {
            matrices.translate(swordX, swordY, 0);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.sin(seconds * .78F) * .9F));
            if (!options.lowDetail) {
                spark(context, -swordWidth * .14F, -swordHeight * .06F, swordHeight * .96F, 0x4ECE537A);
            }
            MenuCanvas.image(context, SWORD, -swordWidth / 2, -swordHeight / 2, swordWidth, swordHeight,
                    0, 0, 1, 1, opacity(0xFFFFFFFF, .90F * in));
        } finally {
            matrices.pop();
        }

        if (!reduced && elapsed > 550) {
            int drops = options.lowDetail ? 3 : 6;
            for (int i = 0; i < drops; i++) {
                float fall = ((seconds - .55F) * .48F + i * .167F) % 1F;
                float blade = .14F + RADIUS[i] * .34F;
                float x = swordX + swordWidth * (blade - .50F);
                float y = swordY + swordHeight * (-.39F + blade * .80F) + height * fall * fall * .29F;
                float size = .7F + 1.3F * RADIUS[i];
                MenuCanvas.ornament(context, x - size, y - size, size * 2.0F, size * 3.1F, 200, 512, 128, 128,
                        opacity(0xFBCD2548, (1 - fall) * Math.min(1, fall * 10)));
            }
        }

        int count = reduced ? 5 : options.lowDetail ? LOW_BUTTERFLIES : STANDARD_BUTTERFLIES;
        float entry = reduced ? 0 : (float) Math.exp(-seconds / 1.35F) * height * .67F;
        for (int i = 0; i < count; i++) {
            // 左右位置和起飞相位使用独立的种子，避免两个互补数列把蝴蝶排成斜线。
            float flight = (DRIFT[i] / MathHelper.TAU + seconds * (.052F + (i % 4) * .013F)) % 1F;
            float x = ANGLE[i] / MathHelper.TAU * width + 7 * scale * MathHelper.sin(seconds * 1.1F + i);
            float y = height * (1.06F - flight * 1.13F) + entry;
            if (y > height + 13 || y < -13) {
                continue;
            }
            float flap = reduced ? .73F : .24F + .76F * Math.abs(MathHelper.cos(seconds * (5.4F + RADIUS[i] * 4) + i));
            float size = (1.8F + RADIUS[i] * 5.0F) * scale;
            matrices.push();
            try {
                matrices.translate(x, y, 0);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.sin(seconds * 1.1F + i) * 17.2F));
                // 左右使用同一个由网页贝塞尔路径生成的翅膀，分别绕身体枢轴缩放。
                int tint = opacity(WING_COLORS[i % WING_COLORS.length], Math.min(1, flight * 8));
                wing(context, matrices, size, flap, tint);
                wing(context, matrices, size, -flap, tint);
                MenuCanvas.ornament(context, -size * .14F, -size * .37F, size * .28F, size * .81F,
                        200, 512, 128, 128, 0xD7EF6893);
            } finally {
                matrices.pop();
            }
        }
    }

    private static void wing(DrawContext context, MatrixStack matrices, float size, float flap, int color) {
        matrices.push();
        try {
            matrices.scale(flap, 1, 1);
            MenuCanvas.ornament(context, -size * 1.50F, -size * .8125F, size * 2, size * 2,
                    0, 512, 192, 192, color);
        } finally {
            matrices.pop();
        }
    }

    private static float pixelScale(int width, int height) {
        return MathHelper.clamp(Math.min(width / 360F, height / 225F), .65F, 1.85F);
    }

    static void title(DrawContext context, int width, int height, int buttonsTop, double elapsed, double leaving) {
        boolean reduced = MenuTheme.preferences().reducedMotion;
        float in = reduced ? 1 : easeOut(clampProgress(elapsed, 680));
        float lineWidth = Math.min(270, Math.min(width * .375F, height * .84F));
        float preferredTop = height * .183F;
        // 第二行有斜体下伸字形，逐字浮动时还会向下摆。把这些范围和首行按钮的外发光一起计入留白。
        float tightTop = buttonsTop - lineWidth * .375F - 12;
        float top = Math.max(7, Math.min(preferredTop, tightTop));
        lineWidth = Math.min(lineWidth, Math.max(34, (buttonsTop - top - 12F) / .375F));
        float lineHeight = lineWidth * 144F / 768F;
        float ascent = (1 - in) * -45;
        float y1 = top + ascent;
        float y2 = top + lineHeight - 3 + ascent;
        float half = Math.min(width * .33F, lineWidth / 2 + width * .053F);
        float ornamentSize = MathHelper.clamp(width * .132F, 33, 80);
        scalePan(context, width / 2F - half, top + lineHeight * .40F + ascent
                - exitHeight(leaving, 24, top + lineHeight + 36), ornamentSize, elapsed, false, in);
        scalePan(context, width / 2F + half, top + lineHeight * .40F + ascent
                - exitHeight(leaving, 36, top + lineHeight + 36), ornamentSize, elapsed, true, in);
        spark(context, width / 2F, top + lineHeight * .76F + ascent,
                lineWidth * .69F, opacity(0x70BD4783, in * .62F));
        if (reduced) {
            float secondWidth = lineWidth * .70F;
            MenuCanvas.image(context, TITLE, (width - lineWidth) / 2 - 10, y1, lineWidth, lineHeight,
                    0, 0, 1, .5F, 0xFFFFFFFF);
            MenuCanvas.image(context, TITLE, (width - secondWidth) / 2 + 16, y2, secondWidth, lineHeight * .70F,
                    0, .5F, 1, 1, 0xFFFFFFFF);
        } else {
            titleLetters(context, MAIN_ADVANCE, 0, width / 2F - 10, y1, lineWidth * .88F, elapsed, leaving, in);
            titleLetters(context, SUB_ADVANCE, 1, width / 2F + 16, y2, lineWidth * .70F * .77F, elapsed, leaving, in);
        }
    }

    private static void titleLetters(DrawContext context, float[] advances, int row, float center, float y,
                                     float width, double time, double leaving, float alpha) {
        float tracking = -5.5F;
        float total = (advances.length - 1) * tracking;
        for (float advance : advances) {
            total += advance;
        }
        float scale = width / total;
        float x = center - width / 2;
        var matrices = context.getMatrices();
        // 图集储存独立的 Georgia 字形。每字有自己的频率、相位与枢轴，整行只负责对齐。
        for (int i = 0; i < advances.length; i++) {
            float pivot = advances[i] * scale * .5F;
            float phase = (float) (time / (730 + i * 43 + row * 31)) + i * 1.29F + row * 2.30F;
            float swayX = MathHelper.sin(phase * .81F + 1.7F) * .75F;
            float swayY = MathHelper.sin(phase) * (1.2F + (i % 3) * .37F);
            float flight = leaving < 0 ? 0 : smooth(clampProgress(leaving - 56 - i * 8 - row * 12, 405));
            float originY = y + 2 + swayY - flight * (y + scale * 163 + 10);
            matrices.push();
            try {
                matrices.translate(x + pivot + swayX, originY + 60 * scale, 0);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.sin(phase * .76F) * 1.35F - flight * (i % 2 == 0 ? 6 : -6)));
                MenuCanvas.image(context, TITLE_GLYPHS, -pivot - 9 * scale, -60 * scale, 128 * scale, 160 * scale,
                        i / 8F, row / 2F, (i + 1) / 8F, (row + 1) / 2F,
                        opacity(row == 0 ? 0xFFFFF5F6 : 0xFFF1BCCA, alpha * (1 - flight)));
            } finally {
                matrices.pop();
            }
            x += (advances[i] + tracking) * scale;
        }
    }

    private static float exitHeight(double time, int delay, float distance) {
        return time < 0 || MenuTheme.preferences().reducedMotion ? 0
                : smooth(clampProgress(time - 56 - delay, 405)) * distance;
    }

    private static String bootText(String suffix, String chinese, String english) {
        return Language.getInstance().get("wathe.menu.boot." + suffix, chineseAtStartup() ? chinese : english);
    }

    static Text reloadText() {
        return Text.translatableWithFallback("wathe.menu.reload", chineseAtStartup() ? "正在重新加载资源…" : "Reloading resources…");
    }

    private static boolean chineseAtStartup() {
        var client = MinecraftClient.getInstance();
        // 启动覆盖层在模组语言资源装入前就开始渲染。options.txt 的语言此时可读，用对应文案作兜底。
        return client != null && client.options != null && client.options.language != null
                ? client.options.language.startsWith("zh")
                : "zh".equals(java.util.Locale.getDefault().getLanguage());
    }

    static void boot(DrawContext context, int width, int height, double time, boolean ready, double exit, float alpha) {
        if (alpha <= .001F) {
            return;
        }
        MenuCanvas.surface(context, 0, 0, width, height, MenuCanvas.BOOT, 0, 0, alpha);
        seal(context, width, height, .50F, .47F, .66F * alpha);
        stars(context, width, height, time, alpha);
        frame(context, width, height, opacity(0xB8C990A5, alpha));
        float center = width / 2F;
        float top = height * .244F;
        float size = MathHelper.clamp(width * .075F, 14, 47);
        float rise = exit < 0 ? 0 : smooth(clampProgress(exit, 500)) * (top + size * 2.5F);
        float drop = exit < 0 ? 0 : smooth(clampProgress(exit, 465)) * (height * .25F + 20);
        float ornamentSize = MathHelper.clamp(width * .135F, 33, 80);
        scalePan(context, center - width * .287F, top + size * .94F - rise, ornamentSize, time, false, alpha);
        scalePan(context, center + width * .287F, top + size * .94F - rise, ornamentSize, time, true, alpha);
        spark(context, center, top + size, size * 4.4F, opacity(0x51D04C83, alpha));
        letters(context, bootText("first", "魔法少女的", "Magical Girl"), center, top, size * .48F, time, exit, top + size * 3,
                17, size * .11F, opacity(0xFFEFC0CD, alpha));
        letters(context, bootText("second", "魔女岛谋杀案", "Witch Island Murder"), center, top + size * .78F, size, time + 170,
                exit, top + size * 4, 17, size * .04F, opacity(0xFFFFF1F1, alpha));
        diamond(context, center, height * .773F + drop, size * .40F, opacity(0xEDFFC0D7, alpha));
        String prompt = ready ? bootText("enter", "点击鼠标或按 Enter 进入游戏", "Click or press Enter to continue")
                : bootText("loading", "正在加载中…", "Loading…");
        letters(context, prompt, center, height * .805F,
                MathHelper.clamp(width * .025F, 8.5F, 15), time, exit, -height * .26F - 24,
                20, .42F, opacity(0xFFF1CAD8, alpha));
        props(context, width, height, time, exit, alpha);
        particles(context, width, height, .655F, time, exit, alpha);
    }

    private static void props(DrawContext context, int width, int height, double time, double exit, float alpha) {
        float size = Math.min(108, Math.min(width / 5.7F, height / 4.5F));
        float seconds = MenuTheme.preferences().reducedMotion ? 0 : (float) (time / 1000);
        MatrixStack matrix = context.getMatrices();
        for (int i = 0; i < 6; i++) {
            boolean right = i >= 3;
            float drift = MathHelper.sin(seconds * 1.1F + i * 2F);
            float exitProgress = exit < 0 ? 0 : smooth(clampProgress(exit - i * 14L, 385));
            float offset = (width / 4F + size) * exitProgress;
            float x = (right ? width * .81F + offset : width * .19F - offset) + drift * 6;
            float y = height * (.23F + .23F * (i % 3)) + drift * 5;
            int tile = PROP_TILES[i];
            float u = (tile % 3) / 4F;
            float v = (tile / 3) / 2F;
            matrix.push();
            try {
                matrix.translate(x, y, 0);
                matrix.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(drift * (i % 2 == 0 ? 4.5F : -4F)));
                if (!MenuTheme.preferences().lowDetail) {
                    spark(context, 0, 0, size * .92F, opacity(0x63A96395, (1 - exitProgress) * alpha));
                }
                MenuCanvas.image(context, PROPS, -size / 2, -size / 2, size, size,
                        u, v, u + .25F, v + .5F, opacity(0xFFFFFFFF, .90F * (1 - exitProgress) * alpha));
            } finally {
                matrix.pop();
            }
        }
    }

    private static void scalePan(DrawContext context, float x, float y, float size, double time, boolean mirror, float alpha) {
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

    private static void letters(DrawContext context, String text, float center, float y, float fontSize,
                                double elapsed, double exit, float distance, int stagger, float tracking, int color) {
        boolean reduced = MenuTheme.preferences().reducedMotion;
        if (reduced || text.length() > 36) {
            drawLabel(context, text, center, y, context.getScaledWindowWidth() - 10, fontSize, true, true, color, 1);
            return;
        }
        // 按字形计宽并保存小数位移。逐字变换不影响画面外的首启键盘语义。
        int[] points = text.codePoints().toArray();
        float total = Math.max(0, points.length - 1) * tracking;
        for (int point : points) {
            total += Math.max(0, MenuFonts.width(Character.toString(point), fontSize, true, true) - 1.0F);
        }
        float x = center - total / 2;
        MatrixStack stack = context.getMatrices();
        for (int i = 0; i < points.length; i++) {
            String glyph = Character.toString(points[i]);
            float advance = Math.max(0, MenuFonts.width(glyph, fontSize, true, true) - 1.0F);
            float time = (float) (elapsed / (820 + i * 9)) + i * 1.67F;
            float hover = MathHelper.sin(time) * .9F;
            float lift = exit < 0 ? 0 : smooth(clampProgress(exit - Math.min(i * stagger, 225), 405)) * distance;
            stack.push();
            try {
                stack.translate(x + advance / 2, y + hover - lift, 0);
                stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.sin(time * .78F) * .9F));
                drawLabel(context, glyph, 0, 0, fontSize * 2, fontSize, true, true, color, 1);
            } finally {
                stack.pop();
            }
            x += advance + tracking;
        }
    }

    static void loading(DrawContext context, int width, int height, Text status, double age, double statusAge, double finishing) {
        float alpha = finishing < 0 ? 1 : 1 - smooth(clampProgress(finishing - 100, 260));
        MenuCanvas.surface(context, 0, 0, width, height, MenuCanvas.THEATRE, 0, 0, alpha);
        if (alpha > .05F) {
            seal(context, width, height, .5F, .61F, alpha * .76F);
            frame(context, width, height, opacity(0xFFC489A4, alpha));
        }
        particles(context, width, height, .60F, age, finishing, 1);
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

    static void particles(DrawContext context, int width, int height, float centerHeight, double age, double exit, float opacity) {
        MenuPreferences options = MenuTheme.preferences();
        boolean reduced = options.reducedMotion;
        int count = reduced ? 18 : options.lowDetail ? LOW_PARTICLES : STANDARD_PARTICLES;
        double pulseTime = Math.max(0, exit < 0 ? age : age - exit);
        float spread = reduced ? .72F : particleRadius(pulseTime);
        float release = exit < 0 ? 0 : easeOut(clampProgress(exit, 365));
        float alpha = opacity * (exit < 0 ? 1 : 1 - smooth(clampProgress(exit - 55, 310)));
        // 所有粒子用同一个径向包络，旋转只改变角度。最终散开从触发时的半径向外续接。
        float extent = .075F + spread + (1.52F - spread) * release;
        float radius = Math.min(Math.min(width * .36F, height * .62F), 290);
        float rotation = reduced ? 0 : (float) (age * .00037);
        float yMid = height * centerHeight;
        for (int i = 0; i < count; i++) {
            float drift = MathHelper.sin(rotation * 2 + DRIFT[i]);
            float angle = ANGLE[i] + rotation + drift * .22F;
            float r = radius * RADIUS[i] * extent * (1 + .14F * drift + .065F * MathHelper.sin(rotation + DRIFT[i] * 1.61F));
            float x = width / 2F + MathHelper.cos(angle) * r;
            float y = yMid + MathHelper.sin(angle) * r * .4F;
            float size = (i % 11 == 0 ? 3.7F : 2.1F) * (1 + .55F * RADIUS[i]);
            int tint = opacity(RIBBON[i % RIBBON.length], (.72F - .23F * spread + .25F * RADIUS[i]) * alpha);
            spark(context, x, y, size, tint);
        }
    }

    private static void spark(DrawContext context, float x, float y, float size, int tint) {
        MenuCanvas.ornament(context, x - size / 2, y - size / 2, size, size, 200, 512, 128, 128, tint);
    }

    private static void diamond(DrawContext context, float x, float y, float size, int tint) {
        MenuCanvas.ornament(context, x - size / 2, y - size / 2, size, size, 340, 512, 128, 128, tint);
    }

    private static float particleRadius(double age) {
        double step = Math.max(0, age) % PARTICLE_CYCLE;
        if (step < SCATTER) {
            float progress = smooth((float) (step / SCATTER));
            return progress * (2 - progress);
        }
        step -= SCATTER + OUTSIDE_HOLD;
        if (step < 0) {
            return 1;
        }
        float t = clampProgress(step, GATHER);
        return 1 - t * t * t * (10 + t * (6 * t - 15));
    }

    static int opacity(int color, float alpha) {
        return (color & 0xFFFFFF) | Math.round((color >>> 24) * MathHelper.clamp(alpha, 0, 1)) << 24;
    }
}
