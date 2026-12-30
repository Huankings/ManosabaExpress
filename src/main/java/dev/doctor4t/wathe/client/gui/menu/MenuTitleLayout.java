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

/** 从原生标题页已经组好的按钮行推导 V2.2.1 居中排版，角落的模组入口继续使用自己的布局。 */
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
        // 以真实 GUI 高度应用原型 6.42vh、1.67vh。宽度另受左右独立的图标热区约束。
        int height = MathHelper.clamp(Math.round(screen.height * .0642F), 16, 46);
        int gap = MathHelper.clamp(Math.round(screen.height * .0167F), 4, 12);
        int sideFree = Math.max(8, Math.round(screen.width*.035F));
        int maxWidth = screen.width - 2*(sideFree+height+gap);
        float proportion = ExpressScene.chinese() ? .546F : .588F;
        float wide = Math.min(screen.width*(ExpressScene.chinese()?.67F:.70F), screen.height*proportion);
        float horizontal = Math.min(maxWidth,MathHelper.clamp(wide, 130, 405)) / 200;
        int stackHeight = rows.size() * (height + gap) - gap;
        // 下排图标和音量面板水平不重叠时利用两侧余白，避免仅因高 GUI 缩放压扁标题。
        int stackRight=center+Math.round(horizontal*100)+gap+height;
        int limit=stackRight+5 < screen.width-32-MenuTheme.titleVolumeWidth(screen) ?
                screen.height-Math.max(17,Math.round(screen.height*.064F)) : audioY-3;
        int top = Math.min(Math.round(screen.height * .5325F), limit - stackHeight);
        if (top < 42) {
            // 极小窗口优先保住原版已排好的操作区，标题和音量再根据实际空间压缩。
            return result;
        }
        for (List<ClickableWidget> row : rows) {
            for (ClickableWidget widget : row) {
                int width = Math.max(Math.min(widget.getWidth(), 15), Math.round(widget.getWidth() * horizontal));
                float offset = (widget.getX() + widget.getWidth() * .5F - center) * horizontal;
                int x = Math.round(center + offset - width * .5F);
                if (widget.getWidth() <= 22) {
                    // 语言、辅助功能和 ReplayMod 的方形入口有独立热区，不能跟随长按钮压成窄条。
                    // 保留模组原本选择的一侧。非标准位置仍由该模组掌握。
                    if (Math.abs(offset) >= 99 * horizontal) {
                        width = height;
                        x = center + (offset < 0 ? -1 : 1) * (Math.round(100 * horizontal) + gap)
                                - (offset < 0 ? width : 0);
                    }
                }
                result.put(widget, new Slot(x, top, width, height));
            }
            top += height + gap;
        }
        return result;
    }

    record Slot(int x, int y, int width, int height) {
    }
}
