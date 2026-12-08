package dev.doctor4t.wathe.client.gui;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.WatheConfig;
import dev.doctor4t.wathe.WatheConfig.StaminaHudMode;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.client.hud.HudOverlayApi;
import dev.doctor4t.wathe.api.client.hud.HudOverlayContext;
import dev.doctor4t.wathe.api.client.hud.HudOverlayLayer;
import dev.doctor4t.wathe.api.stamina.PlayerStaminaApi;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.joml.Matrix4f;

/** 局内体力显示。每帧读取现有 Wathe 体力组件，动画只作用于显示比例。 */
public final class StaminaHud {
    private static final Identifier FRAME = Wathe.id("hud/stamina_frame");
    private static final int FRAME_WIDTH = 174;
    private static final int FRAME_HEIGHT = 11;
    private static final int FRAME_INSET = 4;
    private static final int BORDERLESS_WIDTH = 132;
    private static final int TRACK_HEIGHT = 3;
    private static final int BOTTOM_OFFSET = 44;
    private static final long TRANSITION_NS = 140_000_000L;
    private static final long MAX_FRAME_GAP_NS = 500_000_000L;
    private static final long COLOR_PERIOD_NS = 4_800_000_000L;
    private static final int[] COLORS = {0xFFF3A6D0, 0xFFC4A3F2, 0xFF91CBEE, 0xFF87DFBD, 0xFFF4DA98, 0xFFF5A4AC};

    private ClientPlayerEntity player;
    private World world;
    private Role role;
    private boolean roundInitialized;
    private boolean infinite;
    private long lastFrame;
    private long transitionStart;
    private float from;
    private float target;

    private StaminaHud() {
    }

    public static void register() {
        StaminaHud hud = new StaminaHud();
        HudOverlayApi.register(Wathe.id("hud/stamina"), HudOverlayLayer.MAIN_HUD, HudOverlayApi.DEFAULT_PRIORITY, hud::render);
        // 本地退出、换维度或重生时可能已没有 HUD 帧。按客户端实体和世界的真实切换清理旧缓存。
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (hud.player != null && (hud.player != client.player || hud.world != client.world)) {
                hud.reset();
            }
        });
    }

    private void render(HudOverlayContext context) {
        StaminaHudMode mode = WatheConfig.getStaminaHudMode();
        ClientPlayerEntity currentPlayer = context.player();
        if (mode == StaminaHudMode.OFF || context.hudHidden() || !context.isRunning()
                || !context.aliveAndSurvival() || currentPlayer.isCreative() || currentPlayer.isSpectator()) {
            reset();
            return;
        }
        Role currentRole = context.gameWorld().getRole(currentPlayer);
        if (currentRole == null) {
            reset();
            return;
        }

        var stamina = PlayerStaminaApi.getComponent(currentPlayer);
        float maximum = stamina.getMaxStamina();
        float value = stamina.getStamina();
        boolean currentInfinite = maximum < 0.0F;
        float ratio = currentInfinite ? 1.0F : maximum > 0.0F && Float.isFinite(maximum) && Float.isFinite(value)
                ? MathHelper.clamp(value / maximum, 0.0F, 1.0F) : 0.0F;
        long now = Util.getMeasuringTimeNano();
        World currentWorld = currentPlayer.getWorld();
        boolean initialized = stamina.isRoundInitialized();

        // 宽度的缓动缓存跟随当前玩家、世界和职业。切局、重生及有限/无限切换直接展示新值；
        // 每一帧仍从组件取值，首次同步较晚或资源重载后无需重启即可恢复显示。
        if (currentPlayer != this.player || currentWorld != this.world || currentRole != this.role
                || initialized != this.roundInitialized || currentInfinite != this.infinite || now - this.lastFrame > MAX_FRAME_GAP_NS) {
            this.player = currentPlayer;
            this.world = currentWorld;
            this.role = currentRole;
            this.roundInitialized = initialized;
            this.infinite = currentInfinite;
            this.from = ratio;
            this.target = ratio;
            this.transitionStart = now;
        } else if (ratio != this.target) {
            this.from = displayedRatio(now);
            this.target = ratio;
            this.transitionStart = now;
        }
        this.lastFrame = now;

        boolean framed = mode == StaminaHudMode.FRAMED;
        int width = Math.min(framed ? FRAME_WIDTH : BORDERLESS_WIDTH, context.width() - 8);
        if (width <= FRAME_INSET * 2) {
            return;
        }
        int x = (context.width() - width) / 2;
        int y = context.height() - BOTTOM_OFFSET;
        int trackX = framed ? x + FRAME_INSET : x;
        int trackY = y + FRAME_INSET;
        int trackWidth = framed ? width - FRAME_INSET * 2 : width;
        DrawContext draw = context.drawContext();
        draw.fill(trackX, trackY, trackX + trackWidth, trackY + TRACK_HEIGHT, framed ? 0xEE1C1324 : 0x9C1C1324);
        if (framed) {
            // 边框单独使用 Wathe 的 HUD 图集。缺少该精灵时画原版色块，彩色进度始终走原版 GUI 顶点。
            boolean frameAvailable;
            try {
                frameAvailable = FRAME.equals(context.client().getGuiAtlasManager().getSprite(FRAME).getContents().getId());
            } catch (IllegalStateException ignored) {
                // 图集尚未完成上传时原版查询会抛异常，下一帧重新取精灵。
                frameAvailable = false;
            }
            if (frameAvailable) {
                draw.drawGuiTexture(FRAME, x, y, width, FRAME_HEIGHT);
            } else {
                draw.drawBorder(x + 2, y + 2, width - 4, FRAME_HEIGHT - 4, 0xFFAA86B7);
            }
        }
        float display = displayedRatio(now);
        if (display > 0.0F) {
            drawFill(draw, trackX, trackY, trackWidth, display, now, (float) context.client().getWindow().getScaleFactor());
        }
    }

    private float displayedRatio(long now) {
        float progress = MathHelper.clamp((now - this.transitionStart) / (float) TRANSITION_NS, 0.0F, 1.0F);
        float remaining = 1.0F - progress;
        return progress == 1.0F ? this.target : MathHelper.lerp(1.0F - remaining * remaining, this.from, this.target);
    }

    private void reset() {
        this.player = null;
        this.world = null;
        this.role = null;
    }

    private static void drawFill(DrawContext draw, int x, int y, int width, float ratio, long now, float scale) {
        float filled = width * ratio;
        float halfPixel = 0.5F / scale;
        float solid = ratio == 1.0F ? width : Math.max(0.0F, filled - halfPixel);
        float edge = Math.min(width, filled + halfPixel);
        float phase = Math.floorMod(now, COLOR_PERIOD_NS) / (float) COLOR_PERIOD_NS;
        Matrix4f matrix = draw.getMatrices().peek().getPositionMatrix();
        VertexConsumer vertices = draw.getVertexConsumers().getBuffer(RenderLayer.getGui());

        // 相位沿全宽计算，缩短进度时只裁掉尾端，不压缩渐变。末端跨一个屏幕像素柔化，低 GUI 缩放下也能平滑移动。
        for (float left = 0.0F; left < solid; ) {
            float right = Math.min(solid, left + 6.0F);
            gradientQuad(vertices, matrix, x + left, x + right, y, colorAt(left / width - phase), colorAt(right / width - phase));
            left = right;
        }
        if (edge > solid) {
            int alpha = Math.round(255 * Math.min(1.0F, filled / halfPixel));
            int leftColor = (colorAt(solid / width - phase) & 0xFFFFFF) | (alpha << 24);
            int rightColor = colorAt(edge / width - phase) & 0xFFFFFF;
            gradientQuad(vertices, matrix, x + solid, x + edge, y, leftColor, rightColor);
        }
    }

    private static int colorAt(float position) {
        float index = (position - MathHelper.floor(position)) * COLORS.length;
        int left = (int) index;
        return ColorHelper.Argb.lerp(index - left, COLORS[left % COLORS.length], COLORS[(left + 1) % COLORS.length]);
    }

    private static void gradientQuad(VertexConsumer vertices, Matrix4f matrix, float left, float right, int y,
                                     int leftColor, int rightColor) {
        vertices.vertex(matrix, left, y, 0).color(leftColor);
        vertices.vertex(matrix, left, y + TRACK_HEIGHT, 0).color(leftColor);
        vertices.vertex(matrix, right, y + TRACK_HEIGHT, 0).color(rightColor);
        vertices.vertex(matrix, right, y, 0).color(rightColor);
    }
}
