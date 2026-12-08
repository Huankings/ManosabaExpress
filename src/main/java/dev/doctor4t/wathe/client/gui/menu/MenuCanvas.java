package dev.doctor4t.wathe.client.gui.menu;

import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderPhase;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/** 逻辑坐标保留小数，轮廓抗锯齿由实际 framebuffer 像素上的 fwidth 计算。 */
final class MenuCanvas {
    static final int GLASS = 0;
    static final int PRIMARY = 1;
    static final int DISABLED = 2;
    static final int CARD = 3;
    static final int SELECTED = 4;
    static final int INPUT = 5;
    static final int ICON = 6;
    static final int TRACK = 7;
    static final int TRACK_FILL = 8;
    static final int RING = 9;
    static final int THEATRE = 10;
    static final int BOOT = 11;
    static final int SCRIM = 12;
    static final int IN_GAME = 13;
    static final int KNOB = 14;
    static final int FRAME = 15;
    static final int FLYING_CARD = 16;
    static final int KEY_FOCUS = 17;
    static final Identifier ART = Identifier.of("wathe", "textures/gui/menu/ornaments.png");
    private static final Identifier SURFACE_ID = Identifier.of("wathe", "menu_surface");
    private static final Identifier SPRITE_ID = Identifier.of("wathe", "menu_sprite");
    private static final RenderLayer ART_LAYER = spriteLayer(ART);
    private static final RenderLayer SURFACES = RenderLayer.of(
            "wathe_menu_surfaces", VertexFormats.POSITION_TEXTURE_COLOR_LIGHT, VertexFormat.DrawMode.QUADS, 4096,
            RenderLayer.MultiPhaseParameters.builder()
                    .program(new RenderPhase.ShaderProgram(() -> MenuCanvas.surfaceProgram))
                    .transparency(RenderPhase.TRANSLUCENT_TRANSPARENCY)
                    .depthTest(RenderPhase.ALWAYS_DEPTH_TEST)
                    .cull(RenderPhase.DISABLE_CULLING)
                    .writeMaskState(RenderPhase.COLOR_MASK).build(false));
    private static final Map<Identifier, RenderLayer> IMAGES = new HashMap<>();
    private static ShaderProgram surfaceProgram;
    private static ShaderProgram spriteProgram;

    private MenuCanvas() {
    }

    static void register() {
        CoreShaderRegistrationCallback.EVENT.register(loader -> {
            loader.register(SURFACE_ID, VertexFormats.POSITION_TEXTURE_COLOR_LIGHT, program -> surfaceProgram = program);
            loader.register(SPRITE_ID, VertexFormats.POSITION_TEXTURE_COLOR, program -> spriteProgram = program);
        });
    }

    static void surface(DrawContext context, float x, float y, float width, float height, int material,
                        float highlight, float phase, float opacity) {
        if (width <= 0 || height <= 0 || opacity <= 0) {
            return;
        }
        if (surfaceProgram == null) {
            // 游戏最初准备核心着色器时仍可显示启动底色；资源初始化完成后自动进入平滑渲染路径。
            int base = material >= THEATRE ? 0xFF0C080F : 0xDF251829;
            context.fill((int) x, (int) y, (int) (x + width), (int) (y + height), MenuArt.opacity(base, opacity));
            return;
        }
        var matrix = context.getMatrices().peek().getPositionMatrix();
        var vertices = context.getVertexConsumers().getBuffer(SURFACES);
        // UV0 是相对中心的实际逻辑坐标，UV2 保存四分之一像素精度的尺寸。
        // 颜色四通道作为材质、悬停、色相和不透明度参数，多个控件可以共用一个原生批次。
        float inset = switch (material) {
            case GLASS, PRIMARY, ICON, RING, KNOB -> MenuTheme.preferences().lowDetail ? 2 : 5;
            default -> 0;
        };
        float u = width * .5F + inset;
        float v = height * .5F + inset;
        int encodedWidth = Math.min(32767, Math.round(width * 4));
        int encodedHeight = Math.min(32767, Math.round(height * 4));
        int intensity = Math.round(MathHelper.clamp(highlight, 0, 1) * 255);
        int hue = Math.round((phase - (float) Math.floor(phase)) * 255);
        int a = Math.round(MathHelper.clamp(opacity, 0, 1) * 255);
        surfaceVertex(vertices, matrix, x - inset, y - inset, -u, -v, material, intensity, hue, a, encodedWidth, encodedHeight);
        surfaceVertex(vertices, matrix, x - inset, y + height + inset, -u, v, material, intensity, hue, a, encodedWidth, encodedHeight);
        surfaceVertex(vertices, matrix, x + width + inset, y + height + inset, u, v, material, intensity, hue, a, encodedWidth, encodedHeight);
        surfaceVertex(vertices, matrix, x + width + inset, y - inset, u, -v, material, intensity, hue, a, encodedWidth, encodedHeight);
    }

    private static void surfaceVertex(VertexConsumer vertices, Matrix4f matrix, float x, float y, float u, float v,
                                      int material, int strength, int hue, int alpha, int width, int height) {
        vertices.vertex(matrix, x, y, 0).texture(u, v).color(material, strength, hue, alpha).light(width, height);
    }

    static void ornament(DrawContext context, float x, float y, float width, float height,
                         int u, int v, int regionWidth, int regionHeight, int tint) {
        sprite(context.getVertexConsumers().getBuffer(ART_LAYER), context.getMatrices().peek().getPositionMatrix(),
                x, y, width, height, u / 1024F, v / 1024F,
                (u + regionWidth) / 1024F, (v + regionHeight) / 1024F, tint);
    }

    private static void sprite(VertexConsumer vertices, Matrix4f matrix, float x, float y, float width, float height,
                               float u0, float v0, float u1, float v1, int tint) {
        vertices.vertex(matrix, x, y, 0).texture(u0, v0).color(tint);
        vertices.vertex(matrix, x, y + height, 0).texture(u0, v1).color(tint);
        vertices.vertex(matrix, x + width, y + height, 0).texture(u1, v1).color(tint);
        vertices.vertex(matrix, x + width, y, 0).texture(u1, v0).color(tint);
    }

    static void image(DrawContext context, Identifier identifier, float x, float y, float width, float height,
                      float u0, float v0, float u1, float v1, int tint) {
        if (width <= 0 || height <= 0 || (tint >>> 24) == 0) {
            return;
        }
        var layer = IMAGES.computeIfAbsent(identifier, MenuCanvas::spriteLayer);
        sprite(context.getVertexConsumers().getBuffer(layer), context.getMatrices().peek().getPositionMatrix(),
                x, y, width, height, u0, v0, u1, v1, tint);
    }

    static void forgetImage(Identifier identifier) {
        IMAGES.remove(identifier);
    }

    private static RenderLayer spriteLayer(Identifier texture) {
        // 原版 position_tex_color 会硬切低透明度像素；菜单布景保留完整的光晕尾部与字形覆盖率。
        return RenderLayer.of("wathe_menu_sprite", VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS, 4096,
                RenderLayer.MultiPhaseParameters.builder()
                        .program(new RenderPhase.ShaderProgram(() -> spriteProgram == null
                                ? GameRenderer.getPositionTexColorProgram() : spriteProgram))
                        .texture(new RenderPhase.Texture(texture, true, false))
                        .transparency(RenderPhase.TRANSLUCENT_TRANSPARENCY)
                        .depthTest(RenderPhase.ALWAYS_DEPTH_TEST)
                        .cull(RenderPhase.DISABLE_CULLING)
                        .writeMaskState(RenderPhase.COLOR_MASK).build(false));
    }
}
