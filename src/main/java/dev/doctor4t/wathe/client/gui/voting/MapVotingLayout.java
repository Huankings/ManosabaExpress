package dev.doctor4t.wathe.client.gui.voting;

import net.minecraft.util.math.MathHelper;

/** 统一使用 GUI 逻辑像素，少量候选居中，多余卡片按行滚动。 */
public record MapVotingLayout(int columns, int rows, int w, int h, int maxScroll, int width, int top, int total) {
    private static final int GAP = 9;

    public static MapVotingLayout create(int width, int height, int total) {
        int available = width - 32;
        int cols = MathHelper.clamp((available + GAP) / (112 + GAP), 1, Math.max(1, Math.min(total, 5)));
        int lines = Math.max(1, (total + cols - 1) / cols);
        int room = height - 77;
        // 360×256 逻辑窗口也能保留两排，最小高度仍为描述和概率条留出间隔。
        int rows = lines > 1 && room >= 2 * 84 + GAP ? 2 : 1;
        int w = Math.min(181, (available - GAP * (cols - 1)) / cols);
        int h = Math.min(145, (room - GAP * (rows - 1)) / rows);
        int top = 48 + (room - rows * h - (rows - 1) * GAP) / 2;
        return new MapVotingLayout(cols, rows, w, h, lines - rows, width, top, total);
    }

    public Rect rect(int index, int scroll, int dy) {
        int line = index / columns;
        int count = Math.min(columns, total - line * columns);
        int left = (width - count * (w + GAP) + GAP) / 2;
        return new Rect(left + index % columns * (w + GAP), top + (line - scroll) * (h + GAP) + dy, w, h);
    }

    public record Rect(int x, int y, int w, int h) {
        public boolean contains(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }
}
