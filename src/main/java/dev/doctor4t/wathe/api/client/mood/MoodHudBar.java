package dev.doctor4t.wathe.api.client.mood;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

import java.util.function.DoubleToIntFunction;

/** 在当前心情条原点绘制一像素高的连续进度条。 */
@Environment(EnvType.CLIENT)
public final class MoodHudBar {
    private static final float GRADIENT_STEP = 2f;

    private MoodHudBar() {
    }

    /** 左右色按整条宽度定位，填充缩短时裁掉后段。 */
    public static void draw(DrawContext context, float width, float fullWidth, int left, int right, float alpha) {
        draw(context, width, fullWidth, alpha, fullWidth,
                x -> ColorHelper.Argb.lerp((float) x / fullWidth, left, right));
    }

    static void drawGradient(MoodHudContext context, float alpha, DoubleToIntFunction colors) {
        float width = context.moodBarWidthExact();
        // 扩展渐变按可见条的 0~1 取色，召集者原有的整段流动配色随条长伸缩。
        draw(context.drawContext(), width, context.moodBarFullWidth(), alpha, GRADIENT_STEP,
                x -> colors.applyAsInt(Math.min(1.0, x / width)));
    }

    private static void draw(DrawContext context, float width, float fullWidth, float alpha,
                             float step, DoubleToIntFunction colorAtX) {
        if (!(fullWidth > 0f && width > 0f && alpha > 0f)) {
            return;
        }
        width = Math.min(width, fullWidth);
        float pixel = 1f / (float) MinecraftClient.getInstance().getWindow().getScaleFactor();
        float halfPixel = pixel * 0.5f;
        float solid = width == fullWidth ? fullWidth : Math.max(0f, width - halfPixel);
        float edge = Math.min(fullWidth, width + halfPixel);
        Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();
        VertexConsumer vertices = context.getVertexConsumers().getBuffer(RenderLayer.getGui());

        int left = colorAtX.applyAsInt(0);
        for (float x = 0f; x < solid; ) {
            float rightX = Math.min(solid, x + step);
            int right = colorAtX.applyAsInt(rightX);
            quad(vertices, matrix, x, rightX, withAlpha(left, alpha), withAlpha(right, alpha));
            left = right;
            x = rightX;
        }
        if (edge > solid) {
            // 末端覆盖约一个物理像素，保留亚像素移动。快到满条时裁到边界并保留相应透明度。
            float startAlpha = Math.min(1f, width / halfPixel);
            float endAlpha = MathHelper.clamp((width + halfPixel - edge) / pixel, 0f, startAlpha);
            quad(vertices, matrix, solid, edge, withAlpha(left, alpha * startAlpha),
                    withAlpha(colorAtX.applyAsInt(edge), alpha * endAlpha));
        }
    }

    private static int withAlpha(int rgbOrArgb, float alpha) {
        // 职业颜色可以带 ARGB 高位，淡出透明度统一由本帧 HUD 状态覆盖。
        return (rgbOrArgb & 0xFFFFFF) | (MathHelper.floor(MathHelper.clamp(alpha, 0f, 1f) * 255f) << 24);
    }

    private static void quad(VertexConsumer vertices, Matrix4f matrix, float left, float right, int leftColor, int rightColor) {
        vertices.vertex(matrix, left, 0, 0).color(leftColor);
        vertices.vertex(matrix, left, 1, 0).color(leftColor);
        vertices.vertex(matrix, right, 1, 0).color(rightColor);
        vertices.vertex(matrix, right, 0, 0).color(rightColor);
    }
}
