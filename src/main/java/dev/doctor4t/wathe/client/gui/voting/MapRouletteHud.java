package dev.doctor4t.wathe.client.gui.voting;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.api.client.hud.HudOverlayApi;
import dev.doctor4t.wathe.api.client.hud.HudOverlayContext;
import dev.doctor4t.wathe.api.client.hud.HudOverlayLayer;
import dev.doctor4t.wathe.cca.MapVotingComponent;
import dev.doctor4t.wathe.client.gui.RoundTextRenderer;
import dev.doctor4t.wathe.client.gui.menu.MenuArt;
import dev.doctor4t.wathe.client.gui.menu.MenuTheme;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import static dev.doctor4t.wathe.client.gui.menu.MapVotingArt.*;

/** 低优先级、无输入的选图条。禁止在这里 setScreen、解锁鼠标或强行清除上一局结算。 */
public final class MapRouletteHud {
    private static MapRouletteAnimation animation;
    private static int lastSlot;
    private static boolean resultPlayed;
    private MapRouletteHud() {}

    public static void register() {
        // 投票属于全服计分板，观察者、创造玩家和关闭地图职业 HUD 的玩家同样可以看到。
        HudOverlayApi.register(Wathe.id("map_roulette"), HudOverlayLayer.MAIN_HUD, -100, MapRouletteHud::render);
    }

    public static void clear() {
        animation = null;
        lastSlot = -1;
        resultPlayed = false;
    }

    public static void tick(MapVotingComponent vote) {
        if (!vote.isVotingActive() || !vote.isRoulettePhase() || vote.getSelectedMapIndex() < 0
                || vote.getSelectedMapIndex() >= vote.getAvailableMaps().size() || vote.getRouletteTicksRemaining() <= 0) {
            clear();
        } else if (animation == null || !animation.matches(vote)) {
            clear();
            animation = new MapRouletteAnimation(vote);
        } else {
            animation.tick(vote.getRouletteTicksRemaining());
        }
    }

    private static void render(HudOverlayContext hud) {
        var spin = animation;
        if (spin == null) return;
        // 菜单、聊天、背包、Tab 和 F1 优先。隐藏时仍推进时间，不在返回游戏时补放错过的整段声音。
        var mc = hud.client();
        float ticks = spin.time(hud.tickDelta());
        boolean landed = ticks >= MapRouletteAnimation.SCROLL;
        if (hud.hudHidden() || hud.currentScreen() != null || mc.getOverlay() != null
                || mc.options.playerListKey.isPressed() || RoundTextRenderer.isEndAnimationPlaying()) {
            lastSlot = -1;
            if (landed) resultPlayed = true;
            return;
        }
        var ctx = hud.drawContext();
        var font = hud.textRenderer();
        int w = Math.round(hud.width() * .55F), h = MathHelper.clamp(Math.round(hud.height() * .18F), 50, 86);
        // 滚动、落点和减少动态共用同一个中心，向上移到屏高的 17%，给准心上方留出视野。
        // 大 GUI 缩放下卡片仍有最小高度，顶部至少留 8 个逻辑像素，避免边框和外发光被裁切。
        int cx = hud.width() / 2, cy = Math.max(h / 2 + 8, Math.round(hud.height() * .17F));
        int left = cx - w / 2, top = cy - h / 2;
        int step = MathHelper.clamp(w / 3, 72, 130);
        int middle = cy + 7;
        boolean reduced = MenuTheme.reducedMotion();
        float pos = spin.position(ticks);
        int slot = Math.round(pos);
        if (!reduced && !landed && lastSlot >= 0 && lastSlot != slot)
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), .8F + .6F * ticks / MapRouletteAnimation.SCROLL, .35F));
        lastSlot = slot;
        if (landed && !resultPlayed) {
            resultPlayed = true;
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.2F, .7F));
        }

        card(ctx, left, top, w, h, true, false, .35F, false, .94F);
        Text caption = Text.translatable("gui.wathe.map_voting." + (landed ? "selected" : "selecting"));
        center(ctx, font, caption, cx, top + 4, landed ? AQUA : ROSE);
        int flank = font.getWidth(caption) / 2 + 9;
        diamond(ctx, cx - flank, top + 8, 6, ROSE);
        diamond(ctx, cx + flank, top + 8, 6, AQUA);

        // 裁剪仅限卡片条，恢复矩阵和裁剪后其它 HUD 才能正常绘制。
        ctx.enableScissor(left + 4, top + 14, left + w - 4, top + h - 2);
        try {
            if (reduced && !landed) {
                // 减少动态时只显示进度，不能在正式落点前提前揭晓抽签结果。
                bar(ctx, left + 15, middle, w - 30, ticks / MapRouletteAnimation.SCROLL, 1);
            } else {
                int radius = landed ? 0 : (w / step + 1) / 2 + 1;
                // 落点后短暂扩展中央卡。减少动态模式直接显示最终尺寸。
                float reveal = reduced ? 1 : MathHelper.clamp((ticks - MapRouletteAnimation.SCROLL) / 6, 0, 1);
                for (int i = slot - radius; i <= slot + radius; i++) {
                    float offset = (i - pos) * step;
                    if (Math.abs(offset) > (w + step) / 2F) continue;
                    float weight = 1 - Math.min(1, Math.abs(i - pos));
                    float fade = MathHelper.clamp(1 - Math.abs(offset) / (w * .63F), .18F, 1);
                    var map = spin.entry(i);
                    int cw = Math.round(MathHelper.lerp(reveal, step - 6, w * .72F));
                    int ch = h - 22;
                    float scale = .88F + .12F * weight;
                    var stack = ctx.getMatrices();
                    stack.push();
                    stack.translate(cx + offset, middle, 0);
                    stack.scale(scale, scale, 1);
                    card(ctx, -cw / 2, -ch / 2, cw, ch, true, landed, weight, false, fade);
                    center(ctx, font, fit(font, map.displayName(), cw - 9), 0, -10, tint(landed ? ROSE : WHITE, fade));
                    center(ctx, font, Text.translatable("gui.wathe.map_voting.player_range", map.minPlayers(), map.maxPlayers()),
                            0, 2, tint(AQUA, fade));
                    stack.pop();
                }
            }
        } finally {
            ctx.disableScissor();
        }
        if (!reduced || landed) {
            diamond(ctx, cx, top + 18, 7, ROSE);
            diamond(ctx, cx, top + h - 4, 7, AQUA);
        }
        if (landed && !reduced) {
            float p = MathHelper.clamp((ticks - MapRouletteAnimation.SCROLL) / 16, 0, 1);
            int count = MenuTheme.lowDetail() ? 4 : 10;
            for (int i = 0; i < count && p < 1; i++) {
                int sign = (i % 2 == 0 ? 1 : -1);
                MenuArt.spark(ctx, cx + sign * w * (.29F + p * .17F), middle + MathHelper.sin(i * 4) * h * .28F * p,
                        6 + i % 4, tint(i % 3 == 0 ? AQUA : ROSE, 1 - p));
            }
        }
    }
}
