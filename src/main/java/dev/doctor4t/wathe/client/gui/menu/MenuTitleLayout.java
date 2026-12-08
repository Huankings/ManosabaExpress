package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableTextWidget;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** 从原生标题页已经组好的按钮行推导网页版紧凑排版，角落的模组入口继续使用自己的布局。 */
final class MenuTitleLayout {
    private MenuTitleLayout() {
    }

    static void prepare(Screen screen, List<ClickableWidget> widgets) {
        if (screen.getFocused() instanceof ClickableWidget focused && "menu.online".equals(MenuTheme.translationKey(focused))) {
            screen.setFocused(null);
        }
        // Fabric 的按钮列表同时维护绘制、输入和读屏入口。在其他模组装配完成后移除 Realms，
        // 紧凑布局会按照剩余按钮行重新计算位置，Mod Menu 和回放入口继续使用各自的原生控件。
        widgets.removeIf(widget -> "menu.online".equals(MenuTheme.translationKey(widget)));

        int singleplayerIndex = indexOf(widgets, "menu.singleplayer");
        int multiplayerIndex = indexOf(widgets, "menu.multiplayer");
        if (singleplayerIndex < 0 || multiplayerIndex < 0) {
            return; // 试玩版与只提供部分入口的标题页继续使用它们现有的按钮。
        }
        ClickableWidget singleplayer = widgets.get(singleplayerIndex);
        ClickableWidget multiplayer = widgets.get(multiplayerIndex);
        if (singleplayerIndex < multiplayerIndex) {
            // Tab 焦点和读屏按控件列表遍历，同步交换列表顺序与屏幕行位置。
            Collections.swap(widgets, singleplayerIndex, multiplayerIndex);
        }
        if (singleplayer.getY() < multiplayer.getY()) {
            int firstRow = singleplayer.getY();
            singleplayer.setY(multiplayer.getY());
            multiplayer.setY(firstRow);
        }
    }

    private static int indexOf(List<ClickableWidget> widgets, String key) {
        for (int i = 0; i < widgets.size(); i++) {
            if (key.equals(MenuTheme.translationKey(widgets.get(i)))) {
                return i;
            }
        }
        return -1;
    }

    static Map<ClickableWidget, Slot> arrange(Screen screen, List<ClickableWidget> widgets, int audioY) {
        int center = screen.width / 2;
        var stack = new ArrayList<ClickableWidget>();
        for (ClickableWidget widget : widgets) {
            if (widget instanceof ButtonWidget && !(widget instanceof PressableTextWidget)
                    && widget.visible && widget.getY() >= screen.height / 4 - 2
                    && widget.getY() < screen.height + 28 && Math.abs(widget.getX() + widget.getWidth() / 2 - center) <= 134
                    && !MenuTheme.isTitleUtility(widget)) {
                stack.add(widget);
            }
        }
        stack.sort(Comparator.comparingInt(ClickableWidget::getY).thenComparingInt(ClickableWidget::getX));
        var rows = new ArrayList<List<ClickableWidget>>();
        int anchor = Integer.MIN_VALUE / 2;
        for (ClickableWidget widget : stack) {
            if (widget.getY() - anchor > 5) {
                rows.add(new ArrayList<>());
                anchor = widget.getY();
            }
            rows.getLast().add(widget);
        }
        var result = new IdentityHashMap<ClickableWidget, Slot>();
        if (rows.isEmpty()) {
            return result;
        }
        int height = MathHelper.clamp(Math.round(screen.height * .058F), 17, 28);
        int gap = MathHelper.clamp(Math.round(screen.height * .017F), 5, 8);
        int stackHeight = rows.size() * (height + gap) - gap;
        int top = Math.min((int) (screen.height * .478F), audioY - 10 - stackHeight);
        if (top < 42) {
            // 极小窗口优先保住原版已排好的操作区，标题和音量再根据实际空间压缩。
            return result;
        }
        float horizontal = MathHelper.clamp(screen.width * .324F, 124, 217) / 200;
        for (List<ClickableWidget> row : rows) {
            for (ClickableWidget widget : row) {
                int width = Math.max(Math.min(widget.getWidth(), 15), Math.round(widget.getWidth() * horizontal));
                float offset = (widget.getX() + widget.getWidth() * .5F - center) * horizontal;
                int x = Math.round(center + offset - width * .5F);
                result.put(widget, new Slot(x, top, width, height));
            }
            top += height + gap;
        }
        return result;
    }

    record Slot(int x, int y, int width, int height) {
    }
}
