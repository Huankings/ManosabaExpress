package dev.doctor4t.wathe.client.gui.welcome;

import dev.doctor4t.wathe.client.gui.menu.MenuArt;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

import java.util.Random;

import static dev.doctor4t.wathe.client.gui.welcome.WelcomeAnimation.*;
import static dev.doctor4t.wathe.client.gui.welcome.WelcomeTextLayout.unit;

/** 使用菜单星芒图集和按时间回溯的短拖尾。每颗星点只抽一次参数，不保存历史帧、不创建世界粒子。 */
final class WelcomeParticleRenderer {
    private static final int[] PALETTE = {0xFFC2D6, 0xBAA3ED, 0x8CD1D9, 0xFFD0A6, 0xFFF0F4};
    private static final int RELEASE = STINGER * 50 - 400;
    private final Star[] stars = new Star[92];
    private final WelcomeTextLayout layout;

    private record Star(WelcomeTextLayout.Glyph source, float birth, float phase, float speed, float x, float y,
                        float dx, float dy, float delay, float size, int color, int samples, float trail) {}

    WelcomeParticleRenderer(WelcomeTextLayout layout, long seed) {
        this.layout = layout;
        Random random = new Random(seed);
        for (int i = 0; i < stars.length; i++) {
            // 以互质步长交错三批星点，低配取前 40 颗仍覆盖三拍。标准档三行分别为 42、28、22。
            int order = i * 37 % stars.length;
            int row = order < 42 ? 0 : order < 70 ? 1 : 2;
            float angle = random.nextFloat(MathHelper.TAU);
            float r = random.nextFloat(.47F, 1);
            float direction = angle + random.nextFloat(-.85F, .85F);
            float distance = random.nextFloat(1.1F, 2.1F);
            stars[i] = new Star(layout.source(row, random), beat(row) * 50 + random.nextFloat(180),
                    random.nextFloat(MathHelper.TAU), random.nextFloat(.001F, .0026F),
                    r * MathHelper.cos(angle), r * MathHelper.sin(angle),
                    distance * MathHelper.cos(direction), distance * MathHelper.sin(direction),
                    random.nextFloat(145), random.nextFloat(2.3F, 5.2F), PALETTE[i % PALETTE.length],
                    random.nextInt(3, 6), random.nextFloat(100, 180));
        }
    }

    void render(DrawContext context, float ms, boolean reduced, boolean low) {
        int count = reduced ? 18 : low ? 40 : stars.length;
        for (int i = 0; i < count; i++) {
            Star star = stars[i];
            if (ms < star.birth) continue;
            int samples = reduced ? 0 : low ? 1 + i % 2 : star.samples;
            for (int j = samples; j >= 0; j--) {
                float fraction = j == 0 ? 0 : (float) j / samples;
                float lag = fraction * star.trail * (low ? .6F : 1);
                sample(context, star, ms - lag, fraction, reduced, unit((END - ms) / 500));
            }
        }
    }

    private void sample(DrawContext context, Star star, float ms, float tail, boolean reduced, float fade) {
        float age = ms - star.birth;
        if (age < 0) return;
        // 进场先跟随正在展开的字，随后平滑脱离，停留在文字外缘附近独立漂浮。
        float remain = reduced ? 0 : 1 - unit(age / 970);
        float drift = reduced ? 0 : 1 - remain * remain * remain;
        float phase = star.phase + age * star.speed;
        float x = layout.cx + layout.halfWidth * (star.x + .09F * drift * MathHelper.cos(phase));
        float y = layout.cy + layout.halfHeight * (star.y + .19F * drift * MathHelper.sin(phase));
        float follow = remain * remain * remain;
        x = MathHelper.lerp(follow, x, star.source.x);
        y = MathHelper.lerp(follow, y, star.source.y);
        // 字向内收、星向外飞，第四拍后只剩逐渐变暗的星尾。延迟与方向独立，避免整圈同步放大。
        if (!reduced) {
            float flight = unit((ms - RELEASE - star.delay) / (END - RELEASE - star.delay));
            float travel = flight * flight * (2 - flight);
            x += layout.halfWidth * star.dx * travel;
            y += (layout.halfHeight + 30) * star.dy * travel;
        }
        float alpha = unit(age / 140) * fade * (.70F + drift * .14F * MathHelper.sin(phase * 2));
        if (tail > 0) alpha *= .49F * (1 - .9F * tail);
        if (alpha < .01F) return;
        MenuArt.spark(context, x, y, star.size * (1 - .45F * tail), (Math.round(alpha * 255) << 24) | star.color);
    }
}
