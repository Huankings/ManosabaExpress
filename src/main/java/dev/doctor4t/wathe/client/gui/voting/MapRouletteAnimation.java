package dev.doctor4t.wathe.client.gui.voting;

import dev.doctor4t.wathe.cca.MapVotingComponent;
import dev.doctor4t.wathe.cca.MapVotingComponent.VotingMapEntry;
import net.minecraft.util.math.MathHelper;
import java.util.List;

/** 服务端已完成抽签。序列仅决定经过指针的装饰卡片，最后一个位置严格使用服务端索引。 */
final class MapRouletteAnimation {
    static final int LANDING = 30;
    static final int SCROLL = MapVotingComponent.ROULETTE_DURATION_TICKS - 2 * 20;
    final List<VotingMapEntry> maps;
    final int selected;
    private int remaining;
    private int elapsed;

    MapRouletteAnimation(MapVotingComponent vote) {
        maps = List.copyOf(vote.getAvailableMaps());
        selected = vote.getSelectedMapIndex();
        remaining = vote.getRouletteTicksRemaining();
    }

    boolean matches(MapVotingComponent vote) {
        return selected == vote.getSelectedMapIndex() && remaining >= vote.getRouletteTicksRemaining()
                && maps.equals(vote.getAvailableMaps());
    }

    void tick(int syncedRemaining) {
        // CCA 每秒校准一次，包间按客户端世界 tick 推进。首包可能是半途入服，不能一律从零播放。
        if (remaining != syncedRemaining) {
            remaining = syncedRemaining;
            elapsed = 0;
        } else {
            elapsed = Math.min(20, elapsed + 1);
        }
    }

    float time(float delta) {
        return MapVotingComponent.ROULETTE_DURATION_TICKS - remaining + Math.min(20, elapsed + delta);
    }

    float position(float ticks) {
        // 前段加速，尾段平顺停稳，位置以卡片间距为单位，不依赖窗口宽度。
        float p = MathHelper.clamp(ticks / SCROLL, 0, 1);
        float rest = 1 - p;
        return LANDING * (1 - rest * rest * rest * (1 + 3 * p));
    }

    VotingMapEntry entry(int slot) {
        return maps.get(Math.floorMod(selected + slot - LANDING, maps.size()));
    }
}
