package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tab.Tab;
import net.minecraft.client.gui.tab.TabManager;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TabButtonWidget;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** 创建世界三页的横向转场。TabManager 仍然独占选页、焦点和控件注册。 */
public final class MenuWorldTabs {
    private static final int ROW_DELAY = 23;
    private static final int EXIT_TIME = 192;
    private static final int ENTER_TIME = 258;
    private static final int ENTER_DELAY = 82;
    private static final int OUTSIDE_PADDING = 12;

    private final Map<ClickableWidget, Flight> flights = new IdentityHashMap<>();

    public interface Host {
        MenuWorldTabs wathe$worldTabs();

        TabManager wathe$worldTabManager();

        List<? extends Element> wathe$worldTabButtons();
    }

    public static float offset(ClickableWidget widget) {
        return !MenuTheme.reducedMotion() && MinecraftClient.getInstance().currentScreen instanceof Host host
                ? host.wathe$worldTabs().offsetAt(widget, MenuTheme.frameTime()) : 0;
    }

    public void clear() {
        flights.clear();
    }

    public void switchPages(Screen screen, List<? extends Element> tabs, Tab previous, Tab selected) {
        if (MenuTheme.reducedMotion() || previous == null || previous == selected) {
            return;
        }
        int previousIndex = indexOf(tabs, previous);
        int nextIndex = indexOf(tabs, selected);
        if (previousIndex < 0 || nextIndex < 0) {
            return; // 初始化及窗口重排会重建标签控件，不触发横向转场。
        }
        int direction = nextIndex > previousIndex ? 1 : -1;
        double time = MenuTheme.frameTime();
        stage(previous, screen.width, -direction, time, true);
        stage(selected, screen.width, direction, time, false);
    }

    private static int indexOf(List<? extends Element> buttons, Tab tab) {
        for (int i = 0; i < buttons.size(); i++) {
            if (buttons.get(i) instanceof TabButtonWidget button && button.getTab() == tab) {
                return i;
            }
        }
        return -1;
    }

    private void stage(Tab tab, int width, int side, double time, boolean exiting) {
        var widgets = new ArrayList<ClickableWidget>();
        tab.forEachChild(widgets::add);
        widgets.sort(Comparator.comparingInt(ClickableWidget::getY).thenComparingInt(ClickableWidget::getX));
        if (widgets.isEmpty()) {
            return;
        }
        int left = widgets.stream().mapToInt(ClickableWidget::getX).min().orElseThrow();
        int right = widgets.stream().mapToInt(ClickableWidget::getRight).max().orElseThrow();
        // 整页使用统一水平距离。同一行的两个按钮飞行时依旧保持间隔，不会在屏幕边缘互相穿过。
        float outside = side < 0 ? -right - OUTSIDE_PADDING : width - left + OUTSIDE_PADDING;
        int row = 0;
        int rowY = widgets.getFirst().getY();
        for (ClickableWidget widget : widgets) {
            if (widget.getY() - rowY > 7) {
                row++;
                rowY = widget.getY();
            }
            // 同一横排共用时序，标签、输入框和操作按钮按从上到下错峰。
            Flight earlier = flights.get(widget);
            boolean hasVisiblePose = earlier != null && !earlier.done(time);
            float start = hasVisiblePose ? earlier.offset(time) : exiting ? 0 : outside;
            int delay = Math.min(row, 8) * ROW_DELAY;
            // 快速回切时用仍在飞行的当前位置起步，避免跳回屏幕边缘，同时保持已经输入的内容。
            flights.put(widget, new Flight(start, exiting ? outside : 0,
                    time + delay + (exiting || hasVisiblePose ? 0 : ENTER_DELAY),
                    exiting ? EXIT_TIME : ENTER_TIME, exiting));
        }
    }

    private float offsetAt(ClickableWidget widget, double time) {
        Flight flight = flights.get(widget);
        return flight == null ? 0 : flight.offset(time);
    }

    public void renderDeparting(DrawContext context, float delta) {
        if (MenuTheme.reducedMotion()) {
            clear();
            return;
        }
        double time = MenuTheme.frameTime();
        flights.entrySet().removeIf(entry -> entry.getValue().done(time));
        for (var entry : flights.entrySet()) {
            if (entry.getValue().exiting) {
                // 原页已从 Screen 的输入和读屏列表移除，这里只绘制它的原生控件，没有额外的交互副本。
                entry.getKey().render(context, -10000, -10000, delta);
            }
        }
    }

    private record Flight(float origin, float destination, double start, int duration, boolean exiting) {
        float offset(double time) {
            return MathHelper.lerp(MenuTheme.listEase(time - start, duration), origin, destination);
        }

        boolean done(double time) {
            return time >= start + duration;
        }
    }
}
