package dev.doctor4t.wathe.client.gui;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.WatheConfig;
import dev.doctor4t.wathe.WatheConfig.MoodWarningMode;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.client.mood.MoodHudApi;
import dev.doctor4t.wathe.api.client.mood.MoodHudBar;
import dev.doctor4t.wathe.api.client.mood.MoodHudContext;
import dev.doctor4t.wathe.api.client.mood.MoodHudStyle;
import dev.doctor4t.wathe.api.client.mood.PsychoMoodHudStyle;
import dev.doctor4t.wathe.api.mood.PlayerMoodTypeApi;
import dev.doctor4t.wathe.api.task.MoodTaskApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.cca.PlayerPsychoComponent;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.texture.Sprite;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class MoodRenderer {
    public static final Identifier ARROW_UP = Wathe.id("hud/arrow_up");
    public static final Identifier ARROW_DOWN = Wathe.id("hud/arrow_down");
    public static final Identifier MOOD_HAPPY = Wathe.id("hud/mood_happy");
    public static final Identifier MOOD_MID = Wathe.id("hud/mood_mid");
    public static final Identifier MOOD_DEPRESSIVE = Wathe.id("hud/mood_depressive");
    public static final Identifier MOOD_KILLER = Wathe.id("hud/mood_killer");
    public static final Identifier MOOD_PSYCHO = Wathe.id("hud/mood_psycho");
    public static final Identifier MOOD_PSYCHO_HIT = Wathe.id("hud/mood_psycho_hit");
    public static final Identifier MOOD_PSYCHO_EYES = Wathe.id("hud/mood_psycho_eyes");

    private static final long MAX_FRAME_GAP_NS = 500_000_000L;
    private static final float ARROW_DURATION = 0.70f;
    private static final float MOOD_RESPONSE = 0.085f;
    private static final float ALPHA_RESPONSE = 0.15f;
    private static final float ROW_RESPONSE = 0.13f;
    private static final float WIDTH_RESPONSE = 0.16f;
    private static final float MIN_TEXT_ALPHA = 0.075f;
    private static final float DEFAULT_TEXT_WIDTH = 100f;
    private static final float PALETTE_BLEND_RANGE = 0.12f;
    private static final int PSYCHO_MOTION_PERIOD = 64;
    private static final int PSYCHO_TRAIL_INTERVAL = 2;
    private static final int PSYCHO_TRAIL_LIFETIME = 12;
    private static final float PSYCHO_EYE_SPREAD = 0.8f;

    private static final int HAPPY_LEFT = 0xFFA8F0D7;
    private static final int HAPPY_RIGHT = 0xFF6DB9CB;
    private static final int MID_LEFT = 0xFFF0D294;
    private static final int MID_RIGHT = 0xFFB597E4;
    private static final int LOW_LEFT = 0xFFAC95E7;
    private static final int LOW_RIGHT = 0xFF64528E;
    private static final int FAKE_LEFT = 0xFF97395A;
    private static final int FAKE_RIGHT = 0xFFEA83A9;
    private static final int PSYCHO_LEFT = 0xFF7D49D4;

    private static final Map<Identifier, TaskRenderer> renderers = new LinkedHashMap<>();
    // 旧客户端渲染字段继续保留，扩展的正式接入仍从 MoodHudContext 读取同一帧的数据。
    public static final Random random = new Random();
    // 疯魔残影会按出生 tick 重设旧随机源的种子。警告每帧取样使用独立随机源，避免互相干扰。
    private static final Random WARNING_RANDOM = new Random();
    public static float arrowProgress = 0f;
    public static float moodRender = 0f;
    public static float moodOffset = 0f;
    public static float moodTextWidth = DEFAULT_TEXT_WIDTH;
    public static float moodAlpha = 0f;

    private static PlayerEntity hudPlayer;
    private static World hudWorld;
    private static Role.MoodType previousMoodType;
    private static long lastFrameNanos;
    private static long lastCompletionNanos;
    private static float motionTime;
    private static float arrowElapsed;
    private static boolean queuedMoodDrop;
    private static MoodHudContext currentMoodHudContext;

    private static boolean psychoVisible;
    private static double lastPsychoGameTick;
    private static int lastPsychoMaxTicks;
    private static float lastPsychoRawRatio;
    private static float psychoTimerCorrection;
    private static float psychoTime;

    private static final MoodHudStyle DEFAULT_REAL_STYLE = MoodHudStyle
            .builder(MoodRenderer::getDefaultRealMoodSprite)
            .arrows()
            .bar((context, width, alpha) -> drawDefaultBar(context, alpha,
                    realMoodColor(context.moodRender(), LOW_LEFT, MID_LEFT, HAPPY_LEFT),
                    realMoodColor(context.moodRender(), LOW_RIGHT, MID_RIGHT, HAPPY_RIGHT)))
            .build();
    private static final MoodHudStyle DEFAULT_FAKE_STYLE = MoodHudStyle
            .builder(MOOD_KILLER)
            .bar((context, width, alpha) -> drawDefaultBar(context, alpha, FAKE_LEFT, FAKE_RIGHT))
            .build();

    @Environment(EnvType.CLIENT)
    public static void register() {
        // 切世界、死亡和停局时 HUD 可能不会再进渲染回调。用客户端 tick 清理上一局的任务行和箭头，
        // 防止重新进场时用旧心情与新组件比较。正常渲染和动画计时仍全部留在帧回调。
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (hudPlayer != null && (client.player != hudPlayer || client.world != hudWorld
                    || !canShowHud(hudPlayer, GameWorldComponent.KEY.get(hudWorld)))) {
                reset();
            }
        });
    }

    @Environment(EnvType.CLIENT)
    public static void onTaskCompleted(PlayerEntity player) {
        // 只有已有的任务完成包会触发上箭头。同步调心情或清除任务只更新显示值和任务行。
        usePlayer(player);
        lastCompletionNanos = Util.getMeasuringTimeNano();
        startArrow(true);
    }

    private static void usePlayer(PlayerEntity player) {
        if (hudPlayer != player || hudWorld != player.getWorld()) {
            reset();
            hudPlayer = player;
            hudWorld = player.getWorld();
        }
    }

    private static boolean canShowHud(PlayerEntity player, GameWorldComponent gameWorld) {
        return gameWorld.isRunning() && GameFunctions.isPlayerAliveAndSurvival(player)
                && MoodHudApi.shouldRenderInGameMode(gameWorld.getGameMode());
    }

    private static void reset() {
        hudPlayer = null;
        hudWorld = null;
        previousMoodType = null;
        lastFrameNanos = 0L;
        lastCompletionNanos = 0L;
        motionTime = 0f;
        currentMoodHudContext = null;
        renderers.clear();
        moodRender = 0f;
        moodOffset = 0f;
        moodTextWidth = DEFAULT_TEXT_WIDTH;
        moodAlpha = 0f;
        clearArrow();
        psychoVisible = false;
    }

    @Environment(EnvType.CLIENT)
    public static void renderHud(@NotNull PlayerEntity player, TextRenderer textRenderer, DrawContext context, RenderTickCounter tickCounter) {
        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(player.getWorld());
        if (!canShowHud(player, gameWorld)) {
            reset();
            return;
        }

        usePlayer(player);
        long now = Util.getMeasuringTimeNano();
        long frameNanos = now - lastFrameNanos;
        boolean firstFrame = lastFrameNanos == 0L;
        boolean frameGap = !firstFrame && frameNanos > MAX_FRAME_GAP_NS;
        lastFrameNanos = now;
        // tickDelta 是当前 tick 内的位置，用它重复 lerp 会让 144 FPS 比 30 FPS 动得更快。
        // 用单调时间求帧间秒数，暂停时冻结动效，长时间隐藏后重新取样以免补播旧动画。
        float seconds = firstFrame || frameGap || MinecraftClient.getInstance().isPaused()
                ? 0f : frameNanos / 1_000_000_000f;
        motionTime = (motionTime + seconds) % 64f;
        if (frameGap) {
            // 只清除中断前的动画。恢复画面前刚收到的任务完成包仍然需要播放。
            boolean freshCompletion = arrowProgress > 0f && lastCompletionNanos >= now - frameNanos
                    && now - lastCompletionNanos < ARROW_DURATION * 1_000_000_000L;
            if (!freshCompletion) {
                clearArrow();
            }
        } else {
            advanceArrow(seconds);
        }

        PlayerMoodComponent component = PlayerMoodComponent.KEY.get(player);
        PlayerPsychoComponent psycho = PlayerPsychoComponent.KEY.get(player);
        Role role = gameWorld.getRole(player);
        Role.MoodType moodType = PlayerMoodTypeApi.resolveMoodType(player, role, component);
        float targetMood = MathHelper.clamp(component.getMood(), 0f, 1f);
        if (firstFrame || frameGap || previousMoodType != moodType || psychoVisible) {
            // 入局、补同步或有效心情类型切换时对齐当前值。只有正常展示过程中的下穿才算掉档。
            moodRender = targetMood;
        }
        previousMoodType = moodType;
        float oldMood = moodRender;
        moodRender = follow(moodRender, targetMood, seconds, MOOD_RESPONSE);

        float warning = getMoodWarningProgress(component, gameWorld, moodType);
        float shakeStrength = warning * GameConstants.MOOD_BREAKDOWN_SHAKE_STDDEV;
        MoodWarningMode warningMode = WatheConfig.getMoodWarningMode();
        // 每帧只算一次 X/Y。图标、心情条、任务、警告文字与扩展样式共享同一对偏移。
        float shakeX = sampleWarningShake(warningMode, motionTime, 0.35f, shakeStrength);
        float shakeY = sampleWarningShake(warningMode, motionTime, 1.85f, shakeStrength);

        updateTasks(component, textRenderer, seconds, moodType == Role.MoodType.FAKE);
        moodAlpha = follow(moodAlpha, renderers.isEmpty() && warning <= 0f ? 0f : 1f, seconds, ALPHA_RESPONSE);

        // 普通、疯魔和扩展回调都读同一帧。保留原有整数条宽、矩阵原点、样式优先级和可见性语义。
        currentMoodHudContext = new MoodHudContext(player, textRenderer, context, tickCounter, gameWorld, component,
                role, oldMood, moodRender, moodAlpha, moodOffset, moodTextWidth, warning, shakeX, shakeY);
        if (psycho.getPsychoTicks() > 0) {
            renderPsycho(psycho, currentMoodHudContext, seconds, !psychoVisible || frameGap);
            psychoVisible = true;
            clearArrow();
            return;
        }
        psychoVisible = false;

        for (TaskRenderer task : renderers.values()) {
            if (task.alpha >= MIN_TEXT_ALPHA) {
                context.getMatrices().push();
                context.getMatrices().translate(shakeX, shakeY + 10 * task.offset, 0);
                context.drawTextWithShadow(textRenderer, task.text, 22, 6, withAlpha(0xFFFFFF, task.alpha));
                context.getMatrices().pop();
            }
        }

        if (role != null) {
            MoodHudStyle style = MoodHudApi.resolveMoodStyle(currentMoodHudContext);
            if (style != null) {
                renderMoodStyle(currentMoodHudContext, style);
            } else if (moodType == Role.MoodType.FAKE) {
                renderKiller(textRenderer, context);
            } else if (moodType == Role.MoodType.REAL) {
                renderCivilian(textRenderer, context, oldMood);
            }
        }
    }

    private static void updateTasks(PlayerMoodComponent component, TextRenderer textRenderer, float seconds, boolean fake) {
        for (Identifier taskId : component.getActiveMoodTaskIds()) {
            if (!renderers.containsKey(taskId)) {
                renderers.values().forEach(task -> task.index++);
                renderers.put(taskId, new TaskRenderer());
            }
        }
        boolean removed = renderers.entrySet().removeIf(entry ->
                entry.getValue().update(entry.getKey(), component.getMoodTask(entry.getKey()) != null, seconds, fake));
        if (removed) {
            // 退出中的行留在布局里直到淡出结束，之后再压紧其余任务的目标位置。
            List<TaskRenderer> rows = renderers.values().stream().sorted(Comparator.comparingInt(task -> task.index)).toList();
            for (int i = 0; i < rows.size(); i++) {
                rows.get(i).index = i;
            }
        }
        TaskRenderer lastRow = null;
        for (TaskRenderer row : renderers.values()) {
            if (lastRow == null || row.offset > lastRow.offset) {
                lastRow = row;
            }
        }
        moodOffset = follow(moodOffset, lastRow == null ? 0f : lastRow.offset, seconds, ROW_RESPONSE);
        // 最后一条任务退出后条宽回到默认长度，同时由独立的 alpha 收尾。假心情不会因任务集合变空而突然截断。
        moodTextWidth = follow(moodTextWidth, lastRow == null ? DEFAULT_TEXT_WIDTH : textRenderer.getWidth(lastRow.text),
                seconds, WIDTH_RESPONSE);
    }

    private static float follow(float current, float target, float seconds, float response) {
        // 指数缓动只依赖总耗时。组件在相邻 tick 连续变化时也能追随，且到达极小误差后完全收敛。
        float next = target + (current - target) * (float) Math.exp(-seconds / response);
        return Math.abs(next - target) <= 0.0001f ? target : next;
    }

    private static Identifier getDefaultRealMoodSprite(MoodHudContext context) {
        if (context.moodRender() < GameConstants.DEPRESSIVE_MOOD_THRESHOLD) {
            return MOOD_DEPRESSIVE;
        }
        if (context.moodRender() < GameConstants.MID_MOOD_THRESHOLD) {
            return MOOD_MID;
        }
        return MOOD_HAPPY;
    }

    private static int realMoodColor(float mood, int low, int mid, int high) {
        // 三档各保留主色。靠近边界的窄区间连续混色，表情仍按原阈值切换。
        float lowToMid = (mood - GameConstants.DEPRESSIVE_MOOD_THRESHOLD) / PALETTE_BLEND_RANGE + 0.5f;
        float midToHigh = (mood - GameConstants.MID_MOOD_THRESHOLD) / PALETTE_BLEND_RANGE + 0.5f;
        int base = ColorHelper.Argb.lerp(MathHelper.clamp(lowToMid, 0f, 1f), low, mid);
        return ColorHelper.Argb.lerp(MathHelper.clamp(midToHigh, 0f, 1f), base, high);
    }

    private static void drawDefaultBar(MoodHudContext context, float alpha, int left, int right) {
        MoodHudBar.draw(context.drawContext(), context.moodBarWidthExact(), context.moodBarFullWidth(), left, right, alpha);
    }

    private static float getMoodWarningProgress(PlayerMoodComponent component, GameWorldComponent gameWorld, Role.MoodType moodType) {
        if (moodType != Role.MoodType.REAL || !gameWorld.isMoodEffectDeathEnabled()) {
            return 0f;
        }
        float threshold = GameConstants.MOOD_BREAKDOWN_WARNING_THRESHOLD;
        return MathHelper.clamp((threshold - component.getMood()) / threshold, 0f, 1f);
    }

    private static float sampleWarningShake(MoodWarningMode mode, float time, float phase, float strength) {
        if (strength <= 0f) {
            return 0f;
        }
        // 随机模式恢复旧版高斯分布，每个渲染帧重新取样。连续模式保留原有单调帧时间波形。
        float offset = mode == MoodWarningMode.RANDOM
                ? (float) (WARNING_RANDOM.nextGaussian() * strength)
                : motionWave(time, phase) * strength;
        float maxShake = GameConstants.MOOD_BREAKDOWN_SHAKE_MAX_OFFSET;
        return MathHelper.clamp(offset, -maxShake, maxShake);
    }

    private static float motionWave(float time, float phase) {
        // 两个连续波形叠加成抖动。时间在 64 秒处循环，频率取整保证首尾位置一致。
        double angle = time * (2 * Math.PI / 64);
        return (float) (0.68 * Math.sin(angle * 1127 + phase) + 0.32 * Math.sin(angle * 1999 + 2 * phase));
    }

    // 保留旧版渲染签名和调用位置，早期扩展的注入点与现有 MoodHudApi 都可沿用。
    private static void renderCivilian(TextRenderer textRenderer, DrawContext context, float prevMood) {
        renderMoodStyle(currentMoodHudContext, DEFAULT_REAL_STYLE);
    }

    private static void renderKiller(TextRenderer textRenderer, DrawContext context) {
        renderMoodStyle(currentMoodHudContext, DEFAULT_FAKE_STYLE);
    }

    private static void renderMoodStyle(MoodHudContext mood, MoodHudStyle style) {
        DrawContext context = mood.drawContext();
        TextRenderer textRenderer = mood.textRenderer();
        context.getMatrices().push();
        context.getMatrices().translate(mood.shakeX(), mood.shakeY() + 3 * mood.moodOffset(), 0);

        MoodHudStyle.IconRenderer iconRenderer = style.iconRenderer();
        if (iconRenderer != null) {
            iconRenderer.render(mood);
        } else {
            Identifier icon = style.sprite(mood);
            if (icon != null) {
                context.drawGuiTexture(icon, 5, 6, 14, 17);
            }
        }
        if (style.renderArrows()) {
            if (crossedDown(mood, GameConstants.MID_MOOD_THRESHOLD) || crossedDown(mood, GameConstants.DEPRESSIVE_MOOD_THRESHOLD)) {
                // 同一帧跨两档只显示一次。如果完成任务的提示正在播，就让下降提示接在其后，避免互相截断。
                if (arrowProgress > 0f) {
                    queuedMoodDrop = true;
                } else {
                    startArrow(false);
                }
            }
            renderMoodArrow(mood, style);
        }
        for (Identifier overlay : style.overlays(mood)) {
            if (overlay != null) {
                context.drawGuiTexture(overlay, 5, 6, 14, 17);
            }
        }
        MoodHudStyle.IconRenderer overlayRenderer = style.overlayRenderer();
        if (overlayRenderer != null) {
            overlayRenderer.render(mood);
        }
        context.getMatrices().pop();

        if (style.shouldRenderBar(mood)) {
            context.getMatrices().push();
            context.getMatrices().translate(26 + mood.shakeX(), 8 + textRenderer.fontHeight + mood.shakeY() + 10 * mood.moodOffset(), 0);
            style.barRenderer().render(mood, mood.moodBarWidth(), mood.moodAlpha());
            context.getMatrices().pop();
        }
        if (mood.warningProgress() > 0f && mood.moodAlpha() >= MIN_TEXT_ALPHA && style.renderWarningText()) {
            renderWarningText(mood);
        }
    }

    private static boolean crossedDown(MoodHudContext mood, float threshold) {
        return mood.previousMood() >= threshold && mood.moodRender() < threshold;
    }

    private static void startArrow(boolean up) {
        arrowElapsed = 0f;
        arrowProgress = up ? 1f : -1f;
    }

    private static void clearArrow() {
        arrowProgress = 0f;
        arrowElapsed = 0f;
        queuedMoodDrop = false;
    }

    private static void advanceArrow(float seconds) {
        if (arrowProgress == 0f) {
            return;
        }
        arrowElapsed += seconds;
        if (arrowElapsed >= ARROW_DURATION) {
            boolean playDrop = queuedMoodDrop;
            clearArrow();
            if (playDrop) {
                startArrow(false);
            }
        } else {
            arrowProgress = Math.copySign(1f - arrowElapsed / ARROW_DURATION, arrowProgress);
        }
    }

    private static void renderMoodArrow(MoodHudContext mood, MoodHudStyle style) {
        if (arrowProgress == 0f) {
            return;
        }
        boolean up = arrowProgress > 0f;
        Identifier sprite = up ? style.arrowUp(mood) : style.arrowDown(mood);
        if (sprite == null) {
            return;
        }
        float t = arrowElapsed / ARROW_DURATION;
        float travel = 4f * (1f - (1f - t) * (1f - t));
        DrawContext context = mood.drawContext();
        context.getMatrices().push();
        context.getMatrices().translate(0, up ? 4f - travel : travel, 0);
        context.drawSprite(7, 6, 0, 10, 13, context.guiAtlasManager.getSprite(sprite),
                1f, 1f, 1f, MathHelper.sin(t * MathHelper.PI));
        context.getMatrices().pop();
    }

    private static void renderWarningText(MoodHudContext mood) {
        float strength = mood.warningProgress();
        float pulse = MathHelper.sin(motionTime * (float) (2 * Math.PI * 113 / 64)) * 0.5f + 0.5f;
        float hue = MathHelper.lerp(strength, 0.08f, 0f);
        float saturation = MathHelper.lerp(strength, 0.75f, 1f);
        float brightness = MathHelper.lerp(strength, 0.95f - pulse * 0.1f, 0.65f + pulse * 0.35f);
        DrawContext context = mood.drawContext();
        context.getMatrices().push();
        context.getMatrices().translate(mood.shakeX(), mood.shakeY() + 10 * mood.moodOffset(), 0);
        context.drawTextWithShadow(mood.textRenderer(), Text.translatable("hud.mood.breakdown_warning"),
                22, 12 + mood.textRenderer().fontHeight, withAlpha(MathHelper.hsvToRgb(hue, saturation, brightness), mood.moodAlpha()));
        context.getMatrices().pop();
    }

    private static void renderPsycho(PlayerPsychoComponent component, MoodHudContext mood, float seconds, boolean entering) {
        DrawContext context = mood.drawContext();
        TextRenderer renderer = mood.textRenderer();
        PsychoMoodHudStyle style = MoodHudApi.resolvePsychoStyle(mood, component);
        // 跑马灯沿用原来 64 tick 一圈的节奏，疯魔图层另外使用带 tickDelta 的残影时间。
        double gameTick = mood.player().age + (double) mood.tickCounter().getTickDelta(true);
        if (entering) {
            psychoTime = 0f;
        } else {
            psychoTime = (psychoTime + seconds) % PSYCHO_MOTION_PERIOD;
        }
        float shakeX = motionWave(psychoTime, 2f) / 3f;
        float shakeY = motionWave(psychoTime, 3.5f) / 3f;

        Text text = style.text(mood, component);
        int width = text == null ? 0 : renderer.getWidth(text);
        if (width > 0) {
            int step = width + 4;
            float shift = (float) (step * (1 - (gameTick / 64) % 1));
            int color = withAlpha(style.textColour(mood, component), 1f);
            context.enableScissor(22, 6, 180, 23);
            context.getMatrices().push();
            context.getMatrices().translate(shift + shakeX, 6 + shakeY, 0);
            for (int x = 22 - step; x < 180; x += step) {
                context.drawTextWithShadow(renderer, text, x, 0, color);
            }
            context.getMatrices().pop();
            context.disableScissor();
        }

        float ratio = psychoTimerRatio(component, mood, gameTick, seconds, entering);
        int right = style.timerBarColour(mood, component);
        int left = style == PsychoMoodHudStyle.defaults() ? PSYCHO_LEFT : right;
        context.getMatrices().push();
        context.getMatrices().translate(26 + shakeX, 8 + renderer.fontHeight + shakeY, 0);
        MoodHudBar.draw(context, 150f * ratio, 150f, left, right, 0.9f);
        context.getMatrices().pop();

        // 完整与破损按当前护盾层数判定。扩展的 0 护盾模式从开启起即用破损图，眼睛仍是独立图层。
        Identifier body = component.getArmour() > 0 ? style.body(mood, component) : style.hitBody(mood, component);
        Identifier eyes = style.eyes(mood, component);
        Sprite bodySprite = body == null ? null : context.guiAtlasManager.getSprite(body);
        Sprite eyesSprite = eyes == null ? null : context.guiAtlasManager.getSprite(eyes);
        float bodySpread = 0.2f + Math.max(0, component.getInitialArmour() - component.getArmour()) * 0.8f;
        int newestTick = MathHelper.floor(gameTick / PSYCHO_TRAIL_INTERVAL) * PSYCHO_TRAIL_INTERVAL;

        // 还原原先每两 tick 发出一组、十二 tick 后消失的分层。每组只在出生时确定方向，
        // 后续用小数年龄连续外移和淡出，出生的第一 tick 渐显，避免原先奇偶帧直接换层。
        for (int offset = PSYCHO_TRAIL_LIFETIME - PSYCHO_TRAIL_INTERVAL; offset >= 0; offset -= PSYCHO_TRAIL_INTERVAL) {
            int birthTick = newestTick - offset;
            float age = (float) (gameTick - birthTick);
            float alpha = Math.min(age, 1f) * (1f - age / PSYCHO_TRAIL_LIFETIME);
            if (alpha <= 0f) {
                continue;
            }
            random.setSeed(birthTick * 40L);
            float x = shakeX + trailOffset(age * bodySpread);
            float y = shakeY + trailOffset(age * bodySpread);
            float z = -age * 3f;
            if (bodySprite != null) {
                drawPsychoLayer(context, bodySprite, z, alpha, x, y);
            }
            if (eyesSprite != null) {
                // 眼睛在对应面具残影上叠加独立的小幅偏移。沿用旧版的三角分布，让亮层聚在脸部，
                // 飞散较远的眼睛留给透明度更低的旧残影，保留原来的眼睛拖尾。
                drawPsychoLayer(context, eyesSprite, z + 1f, alpha,
                        x + trailOffset(age * PSYCHO_EYE_SPREAD), y + trailOffset(age * PSYCHO_EYE_SPREAD));
            }
        }
    }

    private static void drawPsychoLayer(DrawContext context, Sprite sprite, float z, float alpha, float x, float y) {
        context.getMatrices().push();
        context.getMatrices().translate(x, y, z);
        context.drawSprite(5, 6, 0, 14, 17, sprite, 1f, 1f, 1f, alpha);
        context.getMatrices().pop();
    }

    private static float trailOffset(float spread) {
        return (random.nextFloat() - random.nextFloat()) * spread;
    }

    private static float psychoTimerRatio(PlayerPsychoComponent component, MoodHudContext mood, double gameTick,
                                         float seconds, boolean entering) {
        int maxTicks = Math.max(1, component.getMaxPsychoTicks());
        float raw = MathHelper.clamp((component.getPsychoTicks() - mood.tickCounter().getTickDelta(true)) / maxTicks, 0f, 1f);
        if (entering) {
            psychoTimerCorrection = 0f;
        } else {
            // 日常倒数直接使用已插值的 tick。只有加时、校正或上限变化造成的额外跳差需要逐帧消除，
            // 避免普通倒计时持续落后于组件，服务端停用时也不会保留上一轮的显示进度。
            float naturalStep = (float) Math.max(0, gameTick - lastPsychoGameTick) / lastPsychoMaxTicks;
            float projected = Math.max(0f, lastPsychoRawRatio - naturalStep);
            psychoTimerCorrection = follow(projected + psychoTimerCorrection - raw, 0f, seconds, MOOD_RESPONSE);
        }
        lastPsychoRawRatio = raw;
        lastPsychoGameTick = gameTick;
        lastPsychoMaxTicks = maxTicks;
        return MathHelper.clamp(raw + psychoTimerCorrection, 0f, 1f);
    }

    private static int withAlpha(int rgbOrArgb, float alpha) {
        // 扩展既能传 RGB，也能传 Color#getRGB()。这里统一使用动画的透明度。
        return (rgbOrArgb & 0xFFFFFF) | (MathHelper.floor(MathHelper.clamp(alpha, 0f, 1f) * 255f) << 24);
    }

    private static class TaskRenderer {
        private int index;
        private float offset = -1f;
        private float alpha = MIN_TEXT_ALPHA;
        private Text text = Text.empty();

        private boolean update(Identifier taskId, boolean active, float seconds, boolean fake) {
            if (active) {
                text = Text.translatable("task." + (fake ? "fake" : "feel"))
                        .append(Text.translatable(MoodTaskApi.getTranslationKey(taskId)));
            }
            alpha = follow(alpha, active ? 1f : 0f, seconds, ALPHA_RESPONSE);
            offset = follow(offset, index, seconds, ROW_RESPONSE);
            return !active && alpha < MIN_TEXT_ALPHA;
        }
    }
}
