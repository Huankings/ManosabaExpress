package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

import java.util.Random;

/** 仅在客户端 GUI 上绘制的加载星系。所有坐标都由时间直接求出，不依赖世界 tick、进度百分比或上一帧。 */
final class MenuGalaxyParticles {
    private static final int STANDARD = 92, LOW = 40, REDUCED = 18;
    private static final int[] COLORS = {0xFFF68DB4, 0xFFD9A8FF, 0xFFA7E1EC, 0xFFF4C198, 0xFFFCD2DF, 0xFFA165BC};
    // 资源重载最后约 360 ms 才开始揭开父页。最晚出发的星点也要在遮罩回收前消失。
    static final int RELEASE_MS = 360;
    private static final Star[] STARS = new Star[STANDARD];

    private record Star(float radius, float angle, float speed, float phase, float frequency,
                        float size, int color, int samples, float trailMs,
                        float delayMs, float direction, float distance) {}

    static {
        // 参数只抽取一次。交错安排内、中、外圈，让低配取数组前段时也保留中心亮点与外围星尘。
        Random random = new Random();
        for (int i = 0; i < STANDARD; i++) {
            boolean core = i % 4 == 0;
            boolean outer = i % 4 == 3;
            float radius = core ? random.nextFloat(.09F, .39F)
                    : outer ? random.nextFloat(.71F, .96F) : random.nextFloat(.32F, .76F);
            float period = core ? random.nextFloat(3, 5)
                    : outer ? random.nextFloat(6, 10) : random.nextFloat(4.5F, 7);
            STARS[i] = new Star(radius, random.nextFloat(MathHelper.TAU), MathHelper.TAU / period,
                    random.nextFloat(MathHelper.TAU), random.nextFloat(.65F, 1.65F),
                    random.nextFloat(2.1F, 3.6F) * (i % 11 == 0 ? 1.55F : 1),
                    COLORS[i % COLORS.length], random.nextInt(3, 6), random.nextFloat(100, 190),
                    random.nextFloat(65), random.nextFloat(-1.2F, 1.2F), random.nextFloat(1.2F, 3.5F));
        }
    }

    private MenuGalaxyParticles() {}

    /** 连接、读档、资源重载和世界揭幕共用同一圆心与半径。首启需避让双行字标，另由 MenuArt 给定边界。 */
    static void loading(DrawContext context, int width, int height, double age, double exit) {
        render(context, width * .5F, height * .60F, Math.min(width * .28F, height * .19F), age, exit, 1);
    }

    /** age 为星系时钟，exit 为退场经过的毫秒数，负数表示仍在旋转。首启等待输入时也保持负数。 */
    static void render(DrawContext context, float cx, float cy, float radius, double age, double exit, float alpha) {
        MenuPreferences options = MenuTheme.preferences();
        boolean reduced = options.reducedMotion;
        if (exit >= RELEASE_MS || alpha <= 0) return;
        if (reduced) {
            // 减少动态时只显示静态星点，离场只淡出，禁用漂移、闪烁、散射和拖尾。
            age = 0;
            alpha *= 1 - MenuArt.smooth(MenuArt.clampProgress(exit, 125));
            if (alpha <= 0) return;
            exit = -1;
        }
        // 飞出速度高于公转速度，缩短采样窗口防止残影断成几颗独立星点；末段统一收净仍在轨道上的旧拖尾。
        float release = MenuArt.smooth(MenuArt.clampProgress(exit, 100));
        alpha *= 1 - MenuArt.smooth(MenuArt.clampProgress(exit - (RELEASE_MS - 85), 85));
        int count = reduced ? REDUCED : options.lowDetail ? LOW : STANDARD;
        // 首启标题下留给星系的空间较小，保证缩小后仍能分辨星点与弧形余光。
        float scale = MathHelper.clamp(radius / 37, .78F, 1.45F);
        for (int i = 0; i < count; i++) {
            Star star = STARS[i];
            int samples = reduced ? 0 : options.lowDetail ? 1 + i % 2 : star.samples;
            float trail = options.lowDetail ? star.trailMs * .62F : star.trailMs;
            // 反向采样真实轨迹，先画尾端再画主体。退场时同时回拨两个时钟，跨过出发点也能接上原轨道。
            for (int j = samples; j >= 0; j--) {
                float fraction = j == 0 ? 0 : (float) j / samples;
                float lag = trail * fraction * (1 - .80F * release);
                float brightness = j == 0 ? 1 : .52F * (1 - .90F * fraction);
                drawSample(context, star, cx, cy, radius, age - lag, exit - lag,
                        scale * (1 - .46F * fraction), alpha * brightness);
            }
        }
    }

    private static void drawSample(DrawContext context, Star star, float cx, float cy, float radius,
                                   double age, double exit, float scale, float alpha) {
        // 延迟期内照常绕行。各自起飞后固定在离轨瞬间的极坐标，避免飞行时仍被整团旋转拖走。
        double flight = Math.max(0, exit - star.delayMs);
        double seconds = (age - flight) * .001;
        float wave = (float) ((seconds * star.frequency + star.phase) % MathHelper.TAU);
        float orbit = (float) ((seconds * star.speed + star.angle) % MathHelper.TAU);
        // GUI 的 Y 轴向下，角度递增即顺时针。对相位做弱扰动形成两段松散旋臂，内外圈仍可相互超越。
        // 旋臂以 1 rad/s 漂移，扰动的导数小于基础角速度，长期等待也不会出现反转或全体同步收缩。
        float arm = orbit - (float) (seconds % MathHelper.TAU) + 2.7F * star.radius;
        float angle = orbit + .29F * MathHelper.sin(2 * arm) + .08F * MathHelper.sin(wave);
        float r = star.radius + .04F * MathHelper.sin(wave);
        float x = r * MathHelper.cos(angle);
        float y = r * MathHelper.sin(angle);
        if (flight > 0) {
            float t = (float) Math.min(1, flight / (RELEASE_MS - star.delayMs));
            // 保留一段顺时针切向惯性，叠加独立的向外偏角、距离与起飞延迟。头部和尾迹一起缩小淡出。
            float tangent = t * (1 - t) * .60F;
            float travel = star.distance * t * (1.6F - .6F * t);
            x += travel * MathHelper.cos(angle + star.direction) - tangent * MathHelper.sin(angle);
            y += travel * MathHelper.sin(angle + star.direction) + tangent * MathHelper.cos(angle);
            alpha *= 1 - MenuArt.smooth(t);
            scale *= 1 - .58F * t;
        }
        float glow = .89F - .23F * star.radius + .11F * MathHelper.sin(2 * wave);
        MenuArt.spark(context, cx + radius * x, cy + radius * y, star.size * scale,
                MenuArt.opacity(star.color, alpha * glow));
    }
}
