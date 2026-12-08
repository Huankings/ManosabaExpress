package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.pack.PackListWidget;
import net.minecraft.client.gui.screen.pack.PackScreen;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.util.math.MathHelper;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** 每个资源包页面单独记录跨栏中的卡片。包是否启用、插入顺序和确认框仍由原版处理。 */
public final class MenuPackMotion {
    private static final int TRANSFER_MILLIS = 470;
    private final Map<String, Flight> flights = new LinkedHashMap<>();

    public boolean hasFlights() {
        return !flights.isEmpty();
    }

    public interface Host {
        MenuPackMotion wathe$packMotion();
    }

    /** 读取列表已经插值的行坐标，保留此前补位、滚动或连续换序时的真实起点。 */
    public interface Rows {
        float wathe$menuRowY(int index);
        int wathe$menuRowHeight();
    }

    public void rebuild(PackScreen screen, PackListWidget available, PackListWidget selected, Runnable rebuild) {
        if (available == null || selected == null || MenuTheme.preferences().reducedMotion
                || MinecraftClient.getInstance().currentScreen != screen) {
            flights.clear();
            rebuild.run();
            return;
        }
        Map<String, PreviousSlot> before = new HashMap<>();
        double beforeRebuild = MenuTheme.frameTime();
        collectBefore(before, available, beforeRebuild);
        collectBefore(before, selected, beforeRebuild);
        rebuild.run();
        if (before.isEmpty()) {
            flights.clear(); // 原版第一次初始化或缩放时会同时构造两列，旧坐标已无效。
            return;
        }
        double time = MenuTheme.frameTime();
        Map<String, Flight> nextFlights = new LinkedHashMap<>();
        collectAfter(before, nextFlights, available, time);
        collectAfter(before, nextFlights, selected, time);
        flights.clear();
        flights.putAll(nextFlights);
    }

    private void collectBefore(Map<String, PreviousSlot> before, PackListWidget list, double time) {
        for (int i = 0; i < list.children().size(); i++) {
            String id = list.children().get(i).getName();
            Flight flight = flights.get(id);
            Point position = flight == null || flight.finished(time)
                    ? new Point(list.getRowLeft(), rowY(list, i)) : flight.drawn;
            before.put(id, new PreviousSlot(list, i, position));
        }
    }

    private void collectAfter(Map<String, PreviousSlot> before, Map<String, Flight> nextFlights,
                              PackListWidget list, double time) {
        // 两个原版列表会在同一次刷新中重建全部行。用资源包 ID 配对，在目标栏保留真实条目占位。
        for (int i = 0; i < list.children().size(); i++) {
            var entry = list.children().get(i);
            String id = entry.getName();
            PreviousSlot source = before.get(id);
            if (source == null) {
                continue;
            }
            Flight existing = flights.get(id);
            Slot destination = new Slot(list, i, entry);
            if (source.list != list || (existing != null && !existing.finished(time) && source.index != i)) {
                // 连续点击或键盘反向切换时从最近绘制的位置接续，避免飞回原来的列再出发。
                nextFlights.put(id, new Flight(destination, source.point, time));
            } else if (existing != null && !existing.finished(time)) {
                existing.destination = destination;
                nextFlights.put(id, existing);
            }
        }
    }

    public static boolean isFlying(EntryListWidget<?> list, Object entry) {
        if (!(list instanceof PackListWidget) || !(entry instanceof PackListWidget.ResourcePackEntry pack)
                || !(MinecraftClient.getInstance().currentScreen instanceof Host screen)
                || MenuTheme.preferences().reducedMotion) {
            return false;
        }
        Flight flight = screen.wathe$packMotion().flights.get(pack.getName());
        return flight != null && flight.destination.list == list && !flight.finished(MenuTheme.frameTime());
    }

    public static boolean hasFlyingRows(EntryListWidget<?> list) {
        if (!(list instanceof PackListWidget) || !(MinecraftClient.getInstance().currentScreen instanceof Host screen)
                || MenuTheme.preferences().reducedMotion) {
            return false;
        }
        for (Flight flight : screen.wathe$packMotion().flights.values()) {
            if (flight.destination.list == list && !flight.finished(MenuTheme.frameTime())) {
                return true;
            }
        }
        return false;
    }

    public boolean covers(double x, double y) {
        // 飞行画面只做过渡。避免点穿飞过的卡片误操作底下的行，键盘焦点仍留在原版列表。
        if (MenuTheme.preferences().reducedMotion) {
            return false;
        }
        double time = MenuTheme.frameTime();
        for (Flight flight : flights.values()) {
            var list = flight.destination.list;
            Point p = flight.drawn;
            if (!flight.finished(time) && x >= p.x && x < p.x + list.getRowWidth()
                    && y >= list.getY() && y < list.getBottom() && y >= p.y && y < p.y + rows(list).wathe$menuRowHeight()) {
                return true;
            }
        }
        return false;
    }

    public void render(DrawContext context) {
        if (flights.isEmpty()) {
            return;
        }
        if (MenuTheme.preferences().reducedMotion) {
            flights.clear();
            return;
        }
        double time = MenuTheme.frameTime();
        flights.values().removeIf(flight -> flight.finished(time));
        for (Flight flight : flights.values()) {
            Slot target = flight.destination;
            var list = target.list;
            int width = list.getRowWidth();
            int height = rows(list).wathe$menuRowHeight();
            float progress = MenuTheme.listEase(time - flight.started, TRANSFER_MILLIS);
            float left = MathHelper.lerp(progress, flight.origin.x, list.getRowLeft());
            float top = MathHelper.lerp(progress, flight.origin.y, rowY(list, target.index))
                    - 28 * progress * (1 - progress);
            flight.drawn = new Point(left, top);
            // 放在两列原版渲染之后。只沿列表的共同上下边缘裁剪，让卡片可以穿过中缝，
            // 同时避免滚到视口外的目标行把飞行动画直接拉到屏幕外。
            int clipTop = Math.max(list.getY(), MathHelper.floor(top));
            int clipBottom = Math.min(list.getBottom(), MathHelper.ceil(top + height));
            if (clipBottom <= clipTop) {
                continue;
            }
            context.draw(); // 先提交两栏的文字，再绘制飞行卡片，避免字体批次晚于前景底板。
            context.enableScissor(MathHelper.floor(left - 1), clipTop, MathHelper.ceil(left + width), clipBottom);
            context.getMatrices().push();
            try {
                context.getMatrices().translate(left, top, 0);
                MenuCanvas.surface(context, -1, -.4F, width + 1.6F, height - .6F,
                        MenuCanvas.FLYING_CARD, .42F * (1 - progress), 0, 1);
                context.draw(); // 图标使用原版纹理绘制，确保底板已经提交，再开始绘制内容。
                target.entry.render(context, target.index, 0, 0, width, height, width, height, false, 0);
                context.draw();
            } finally {
                context.getMatrices().pop();
                context.disableScissor();
            }
        }
    }

    private static Rows rows(PackListWidget list) {
        return (Rows) (Object) list;
    }

    private static float rowY(PackListWidget list, int index) {
        return MathHelper.clamp(rows(list).wathe$menuRowY(index),
                list.getY() - rows(list).wathe$menuRowHeight(), list.getBottom());
    }

    private record Point(float x, float y) {
    }

    private record PreviousSlot(PackListWidget list, int index, Point point) {
    }

    private record Slot(PackListWidget list, int index, PackListWidget.ResourcePackEntry entry) {
    }

    private static final class Flight {
        private Slot destination;
        private final Point origin;
        private final double started;
        private Point drawn;

        private Flight(Slot destination, Point origin, double started) {
            this.destination = destination;
            this.origin = origin;
            this.started = started;
            this.drawn = origin;
        }

        private boolean finished(double time) {
            return time - started >= TRANSFER_MILLIS;
        }
    }
}
