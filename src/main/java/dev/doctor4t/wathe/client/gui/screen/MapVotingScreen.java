package dev.doctor4t.wathe.client.gui.screen;

import dev.doctor4t.wathe.cca.MapVotingComponent;
import dev.doctor4t.wathe.cca.MapVotingComponent.VotingMapEntry;
import dev.doctor4t.wathe.client.WatheClient;
import dev.doctor4t.wathe.client.gui.menu.MenuArt;
import dev.doctor4t.wathe.client.gui.menu.MenuTheme;
import dev.doctor4t.wathe.client.gui.voting.MapVotingLayout;
import dev.doctor4t.wathe.client.gui.voting.MapVotingLayout.Rect;
import dev.doctor4t.wathe.util.MapVotePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static dev.doctor4t.wathe.client.gui.menu.MapVotingArt.*;

/** 只处理选票。轮盘由独立 HUD 显示，不能让 Screen 在结果阶段继续占用键鼠。 */
public class MapVotingScreen extends Screen {
    private final double opened = MenuTheme.frameTime();
    private double lastFrame = opened;
    private int scroll, focus = -1, lastVote = -1;
    private double votedAt;
    private MapVotingLayout layout;
    private final List<Hit> hits = new ArrayList<>();
    private final List<Motion> motion = new ArrayList<>();

    // 绘制完成后保存实际位姿和地图身份。两帧间 CCA 可能重新抽取候选，旧位置不能投给新地图。
    private record Hit(Rect rect, int index, VotingMapEntry map) {}
    private static class Motion {
        float hover, share;
        String description;
        List<OrderedText> lines;
        float probability = -1;
        Text percent;
    }

    public MapVotingScreen() {
        super(Text.translatable("gui.wathe.map_voting.title"));
    }

    @Override
    protected void init() {
        layout = null;
        hits.clear();
    }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext ctx, int x, int y, float delta) {}

    private MapVotingComponent voting() {
        if (client == null || client.world == null || client.player == null) return null;
        var vote = MapVotingComponent.KEY.get(client.world.getScoreboard());
        return vote.isVotingActive() && !vote.isRoulettePhase() ? vote : null;
    }

    private boolean canVote(MapVotingComponent vote) {
        return !vote.isOnlyOpVoting() || client.player.hasPermissionLevel(2);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        var vote = voting();
        if (vote == null) return;
        var maps = vote.getAvailableMaps();
        var unavailable = vote.getUnavailableMaps();
        int count = maps.size() + unavailable.size();
        if (layout == null || layout.total() != count) {
            layout = MapVotingLayout.create(width, height, count);
            scroll = Math.min(layout.maxScroll(), scroll);
            motion.clear();
            for (int i = 0; i < count; i++) motion.add(new Motion());
        }
        if (focus >= maps.size()) focus = -1;
        double now = MenuTheme.frameTime(), time = now - opened;
        float dt = (float) Math.max(0, now - lastFrame);
        lastFrame = now;
        boolean reduced = MenuTheme.reducedMotion();
        background(ctx, width, height, time);
        title(ctx, textRenderer, title, width / 2, time);
        int sec = Math.max(0, (vote.getVotingTicksRemaining() + 19) / 20);
        center(ctx, textRenderer, Text.literal(String.format(Locale.ROOT, "%02d:%02d", sec / 60, sec % 60)),
                width / 2, 31, timerColor(sec));
        diamond(ctx, width / 2F - 25, 35, 6, AQUA);
        diamond(ctx, width / 2F + 25, 35, 6, ROSE);

        int[] votes = vote.getVoteCounts();
        int sum = 0;
        for (int n : votes) sum += n;
        int mine = vote.getVotedMapIndex(client.player.getUuid());
        if (mine != lastVote) {
            lastVote = mine;
            votedAt = now;
        }
        hits.clear();
        List<OrderedText> tooltip = null;
        int first = scroll * layout.columns();
        int end = Math.min(count, first + layout.rows() * layout.columns());
        for (int i = first; i < end; i++) {
            boolean available = i < maps.size();
            Motion state = motion.get(i);
            double delay = reduced ? 0 : Math.min(180, (i - first) * 40);
            float p = MathHelper.clamp((float) ((time - delay) / (reduced ? 140 : 320)), 0, 1);
            float alpha = 1 - (1 - p) * (1 - p) * (1 - p);
            if (alpha <= .02F) continue;
            int entry = reduced ? 0 : Math.round((1 - alpha) * 14);
            Rect base = layout.rect(i, scroll, entry);
            boolean over = base.contains(mouseX, mouseY);
            state.hover = MathHelper.stepTowards(state.hover, over && canVote(vote) ? 1 : 0, reduced ? 1 : dt / 140);
            Rect box = layout.rect(i, scroll, entry - (reduced || !available ? 0 : Math.round(state.hover * 3)));
            int x = box.x(), y = box.y(), w = box.w(), h = box.h(), cx = x + w / 2;
            boolean selected = mine == i && available;
            card(ctx, x, y, w, h, available, selected, state.hover, i == focus, alpha);
            String name = available ? maps.get(i).displayName() : unavailable.get(i - maps.size()).displayName();
            center(ctx, textRenderer, fit(textRenderer, name, w - 30), cx, y + 11,
                    tint(selected ? ROSE : available ? WHITE : MUTED, alpha));
            diamond(ctx, x + 9, y + 15, 6, tint(available ? ROSE : MUTED, alpha));
            diamond(ctx, x + w - 9, y + 15, 6, tint(available ? AQUA : MUTED, alpha));
            if (!available) {
                var reason = reason(unavailable.get(i - maps.size()).reason());
                center(ctx, textRenderer, reason, cx, y + h / 2, tint(MUTED, alpha));
                if (over) tooltip = textRenderer.wrapLines(Text.literal(name).append("\n").append(reason), width / 2);
                continue;
            }
            var map = maps.get(i);
            hits.add(new Hit(box, i, map));
            center(ctx, textRenderer, Text.translatable("gui.wathe.map_voting.player_range", map.minPlayers(), map.maxPlayers()),
                    cx, y + 25, tint(AQUA, alpha));
            // 每秒 CCA 可能重建等值的记录，按内容缓存换行。窗口或 GUI 缩放变化由 init 重建布局。
            if (!map.description().equals(state.description)) {
                state.description = map.description();
                state.lines = textRenderer.wrapLines(Text.literal(map.description()), w - 18);
            }
            var lines = state.lines;
            int maxLines = Math.max(0, (h - 66) / 10);
            int visible = Math.min(maxLines, lines.size());
            for (int j = 0; j < visible; j++) {
                OrderedText line = lines.get(j);
                ctx.drawText(textRenderer, line, cx - textRenderer.getWidth(line) / 2,
                        y + 38 + (maxLines - visible) * 5 + j * 10, tint(MUTED, alpha), false);
            }
            if ((over || i == focus) && (lines.size() > visible || textRenderer.getWidth(name) > w - 30)) {
                tooltip = textRenderer.wrapLines(Text.literal(name + "\n" + map.description()), Math.min(260, width - 48));
            }
            // 与服务端 selectMapWeighted 保持一致。票数为零时均分概率，已投印记只认服务端回传。
            int n = i < votes.length ? votes[i] : 0;
            float share = sum == 0 ? 1F / maps.size() : n / (float) sum;
            state.share = MathHelper.stepTowards(state.share, share, reduced ? 1 : dt / 220);
            bar(ctx, x + 10, y + h - 25, w - 20, state.share, alpha);
            if (state.probability != share) {
                state.probability = share;
                state.percent = Text.literal(String.format(Locale.ROOT, "%.1f%%", share * 100));
            }
            Text percent = state.percent;
            ctx.drawText(textRenderer, Text.translatable("gui.wathe.map_voting.votes", n), x + 10, y + h - 16, tint(WHITE, alpha), false);
            ctx.drawText(textRenderer, percent, x + w - 10 - textRenderer.getWidth(percent), y + h - 16, tint(AQUA, alpha), false);
            if (selected) {
                center(ctx, textRenderer, Text.translatable("gui.wathe.map_voting.voted_stamp"), cx, y + h - 16, tint(ROSE, alpha));
                float burst = MathHelper.clamp((float) ((now - votedAt) / 260), 0, 1);
                if (!reduced && burst < 1) MenuArt.spark(ctx, cx, y + h - 24 - burst * 16, 15, tint(ROSE, 1 - burst));
            }
        }
        String key = !canVote(vote) ? "only_op" : maps.isEmpty() ? "waiting" : layout.maxScroll() > 0 ? "scroll" : "close";
        // 快捷栏保持游戏自己的显示状态，给操作提示单独留一个底板，避免背包物品透过文字。
        Text hint = Text.translatable("gui.wathe.map_voting." + key);
        int hintWidth = textRenderer.getWidth(hint) + 22;
        card(ctx, (width - hintWidth) / 2, height - 23, hintWidth, 18, true, false, 0, false, 1);
        center(ctx, textRenderer, hint, width / 2, height - 18, MUTED);
        if (layout.maxScroll() > 0) center(ctx, textRenderer, Text.literal((scroll + 1) + " / " + (layout.maxScroll() + 1)), width - 36, height - 18, ROSE);
        if (tooltip != null) ctx.drawOrderedTooltip(textRenderer, tooltip, mouseX, mouseY);
    }

    private Text reason(String reason) {
        if ("random_excluded".equals(reason)) return Text.translatable("gui.wathe.map_voting.unavailable.random_excluded");
        if (reason != null) {
            String[] parts = reason.split(":", 2);
            if (parts.length == 2 && ("min_players".equals(parts[0]) || "max_players".equals(parts[0])))
                return Text.translatable("gui.wathe.map_voting.unavailable." + parts[0], parts[1]);
        }
        return Text.translatable("gui.wathe.map_voting.unavailable");
    }

    private boolean cast(Hit hit) {
        var vote = voting();
        if (vote == null || !canVote(vote) || hit.index >= vote.getAvailableMaps().size()
                || !vote.getAvailableMaps().get(hit.index).equals(hit.map)) return false;
        ClientPlayNetworking.send(new MapVotePayload(hit.index));
        client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), 1F));
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT)
            for (Hit hit : hits) if (hit.rect.contains(x, y)) return cast(hit);
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (layout == null || vertical == 0) return false;
        int next = MathHelper.clamp(scroll - (int) Math.signum(vertical), 0, layout.maxScroll());
        if (next == scroll) return false;
        scroll = next;
        focus = -1;
        hits.clear();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        // Screen 打开时原版不会把普通按键交给游戏 KeyBinding，使用玩家实际绑定处理关闭。
        if (WatheClient.mapVoteKeybind.matchesKey(key, scan)) {
            close();
            return true;
        }
        var vote = voting();
        if (vote != null && layout != null && !vote.getAvailableMaps().isEmpty()) {
            int size = vote.getAvailableMaps().size();
            if (key == GLFW.GLFW_KEY_TAB) {
                focus = focus < 0 ? (hasShiftDown() ? size - 1 : 0) : Math.floorMod(focus + (hasShiftDown() ? -1 : 1), size);
                int line = focus / layout.columns();
                scroll = MathHelper.clamp(scroll, Math.max(0, line - layout.rows() + 1), Math.min(line, layout.maxScroll()));
                return true;
            }
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE)
                for (Hit hit : hits) if (hit.index == focus) return cast(hit);
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
