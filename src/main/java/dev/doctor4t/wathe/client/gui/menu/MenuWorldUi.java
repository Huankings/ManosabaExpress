package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.advancement.AdvancementsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.client.gui.widget.LockButtonWidget;
import net.minecraft.client.gui.widget.TabButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** 本体控件中有独立绘制实现的部件。输入、焦点和原生列表数据仍由原控件持有。 */
public final class MenuWorldUi {
    private MenuWorldUi() {
    }

    public static boolean creatingWorld() {
        return MinecraftClient.getInstance().currentScreen instanceof CreateWorldScreen screen && MenuTheme.drawing(screen);
    }

    public static boolean drawingAdvancements() {
        return MinecraftClient.getInstance().currentScreen instanceof AdvancementsScreen screen && MenuTheme.drawing(screen);
    }

    public static boolean drawTab(DrawContext context, TabButtonWidget tab) {
        if (!creatingWorld()) {
            return false;
        }
        float hover = MenuTheme.highlight(tab);
        float x = tab.getX();
        float y = tab.getY();
        float width = tab.getWidth();
        float height = tab.getHeight();
        float phase = MenuTheme.hue(7400);
        boolean selected = tab.isCurrentTab();
        MenuCanvas.surface(context, x + 2, y + 2, width - 4, height - 5,
                selected ? MenuCanvas.SELECTED : MenuCanvas.GLASS, selected ? Math.max(.57F, hover) : hover, phase, 1);
        MenuTheme.drawKeyboardFocus(context, tab, .84F);
        if (!MenuFonts.buttonLabel(context, tab.getMessage(), x + width * .5F, y + height * .5F - 5.8F,
                width - 14, 9.3F, hover, 0xFFFCE8EE)) {
            tab.drawMessage(context, MinecraftClient.getInstance().textRenderer, 0xFFFCE8EE);
        }
        return true;
    }

    public static void drawDivider(DrawContext context, int x, int y, int width) {
        MenuCanvas.surface(context, x, y + .55F, width, .85F, MenuCanvas.FRAME, 0, 0, .77F);
    }

    public static boolean drawDifficultyLock(DrawContext context, LockButtonWidget lock) {
        if (!(MinecraftClient.getInstance().currentScreen instanceof OptionsScreen screen) || !MenuTheme.drawing(screen)) {
            return false;
        }
        float hover = lock.active ? MenuTheme.highlight(lock) : 0;
        MenuCanvas.surface(context, lock.getX(), lock.getY(), lock.getWidth(), lock.getHeight(),
                lock.active ? MenuCanvas.GLASS : MenuCanvas.DISABLED, hover, MenuTheme.hue(7400), 1);
        MenuTheme.drawKeyboardFocus(context, lock, 1);
        float center = lock.getX() + lock.getWidth() * .5F;
        float top = lock.getY() + 4.0F;
        float opacity = lock.active ? 1 : .69F;
        // 内置锁纹理可被资源包替换为空白。用同一抗锯齿画布画锁梁和锁体，
        // 打开时将锁梁偏向右上方，关闭时让它正好贴合锁体。状态仍然直接读取 LockButtonWidget。
        float shackleX = center + (lock.isLocked() ? 0 : 1.8F);
        MenuCanvas.surface(context, shackleX - 3.0F, top, 6.0F, 6.0F, MenuCanvas.KEY_FOCUS, 0, 0, opacity);
        MenuCanvas.surface(context, center - 4.4F, top + 4.5F, 8.8F, 6.6F,
                MenuCanvas.ICON, .44F + hover * .26F, .05F, opacity);
        MenuCanvas.surface(context, center - .65F, top + 6.5F, 1.3F, 2.4F, MenuCanvas.KNOB, 0, 0, opacity);
        return true;
    }

    public static boolean drawWorldScrollbar(EntryListWidget<?> list, DrawContext context, Identifier texture,
                                              int x, int y, int width, int height) {
        if (MenuTheme.expressControls() && MenuTheme.decoratesList(list)) {
            // 选服及存档列表的轨道仍占据原来的 6px 热区，只收窄可见的金色滑块。
            ExpressDraw g = new ExpressDraw(context, context.getScaledWindowWidth(), context.getScaledWindowHeight());
            boolean rail = texture.getPath().equals("widget/scroller_background");
            if (MenuTheme.travelRows(list)) g.fade(ExpressDraw.silk(ExpressMotion.panel(),.52,1));
            g.rect(x + width*.5 - (rail?.48:1.06),y,rail?.96:2.12,height,rail?0xAA6E4356:0xFFC98D7B);
            return true;
        }
        if (!MenuTheme.drawingWorldControls() || !MenuTheme.decoratesList(list)) {
            return false;
        }
        boolean track = texture.getPath().equals("widget/scroller_background");
        // 绘制与原生滚动条完全相同的外框，拖动方向、比例和命中范围仍取自 EntryListWidget。
        MenuCanvas.surface(context, x + 1, y, width - 2, height,
                track ? MenuCanvas.INPUT : MenuCanvas.CARD, track ? 0 : .58F, MenuTheme.hue(8600), 1);
        return true;
    }

    public static void drawAdvancementWindow(DrawContext context, int x, int y) {
        MenuCanvas.surface(context, x, y, AdvancementsScreen.WINDOW_WIDTH, AdvancementsScreen.WINDOW_HEIGHT,
                MenuCanvas.CARD, .3F, MenuTheme.hue(8800), .98F);
    }

    public static boolean drawAdvancementHeading(DrawContext context, TextRenderer renderer, Text title, int x, int y) {
        if (!drawingAdvancements()) {
            return false;
        }
        float width = Math.min(AdvancementsScreen.PAGE_WIDTH - 8, MenuFonts.width(title.getString(), 8.9F, false, true));
        if (!MenuFonts.center(context, title, x + width * .5F, y - 1, width, 8.9F, false, true, 0xFFFCE8EE)) {
            context.drawText(renderer, title, x, y, 0xFFFCE8EE, false);
        }
        return true;
    }

    public static void drawAdvancementTab(DrawContext context, int x, int y, int width, int height, boolean selected) {
        MenuCanvas.surface(context, x + 1, y + 1, width - 2, height - 2,
                selected ? MenuCanvas.SELECTED : MenuCanvas.GLASS, selected ? .65F : .1F,
                MenuTheme.hue(8600), 1);
    }
}
