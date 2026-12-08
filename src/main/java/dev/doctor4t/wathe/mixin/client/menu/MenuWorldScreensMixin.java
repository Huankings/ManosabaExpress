package dev.doctor4t.wathe.mixin.client.menu;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.doctor4t.wathe.client.gui.menu.MenuTheme;
import dev.doctor4t.wathe.client.gui.menu.MenuWorldTabs;
import dev.doctor4t.wathe.client.gui.menu.MenuWorldUi;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.advancement.AdvancementsScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.tab.Tab;
import net.minecraft.client.gui.tab.TabManager;
import net.minecraft.client.gui.widget.LockButtonWidget;
import net.minecraft.client.gui.widget.TabButtonWidget;
import net.minecraft.client.gui.widget.TabNavigationWidget;
import net.minecraft.client.gui.widget.TextWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

final class MenuWorldScreensMixin {
    private MenuWorldScreensMixin() {
    }

    @Mixin(CreateWorldScreen.class)
    abstract static class Creation implements MenuWorldTabs.Host {
        @Shadow @Final private TabManager tabManager;
        @Shadow private TabNavigationWidget tabNavigation;
        @Unique private final MenuWorldTabs wathe$tabs = new MenuWorldTabs();

        @Override
        public MenuWorldTabs wathe$worldTabs() {
            return wathe$tabs;
        }

        @Override
        public TabManager wathe$worldTabManager() {
            return tabManager;
        }

        @Override
        public List<? extends Element> wathe$worldTabButtons() {
            return tabNavigation == null ? List.of() : tabNavigation.children();
        }

        @Inject(method = {"init", "initTabNavigation"}, at = @At("HEAD"))
        private void wathe$forgetPreviousTabLayout(CallbackInfo ci) {
            // 屏幕实例会从子页返回，也可能因 GUI 缩放重排。旧控件坐标只在本次布局内有效。
            wathe$tabs.clear();
        }

        @Inject(method = "render", at = @At("TAIL"))
        private void wathe$drawLeavingTab(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
            if (MenuWorldUi.creatingWorld()) {
                wathe$tabs.renderDeparting(context, delta);
            }
        }

        @WrapOperation(method = "render", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;drawTexture(Lnet/minecraft/util/Identifier;IIFFIIII)V"))
        private void wathe$drawCreationFooterDivider(DrawContext context, Identifier atlas, int x, int y, float u,
                                                      float v, int width, int height, int textureWidth, int textureHeight,
                                                      Operation<Void> original) {
            if (MenuWorldUi.creatingWorld()) {
                MenuWorldUi.drawDivider(context, x, y, width);
            } else {
                original.call(context, atlas, x, y, u, v, width, height, textureWidth, textureHeight);
            }
        }
    }

    @Mixin(TabManager.class)
    abstract static class Tabs {
        @Shadow public abstract Tab getCurrentTab();

        @WrapMethod(method = "setCurrentTab")
        private void wathe$moveWorldControls(Tab next, boolean sound, Operation<Void> original) {
            Tab previous = getCurrentTab();
            original.call(next, sound);
            Screen screen = MinecraftClient.getInstance().currentScreen;
            if (screen instanceof MenuWorldTabs.Host host && host.wathe$worldTabManager() == (Object) this) {
                // 原版更新网格后再读取动画终点。鼠标、快捷键、焦点与翻页声音共用原版 setCurrentTab。
                host.wathe$worldTabs().switchPages(screen, host.wathe$worldTabButtons(), previous, next);
            }
        }
    }

    @Mixin(TabNavigationWidget.class)
    abstract static class NavigationBar {
        @WrapOperation(method = "render", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;drawTexture(Lnet/minecraft/util/Identifier;IIFFIIII)V"))
        private void wathe$drawCreationHeaderDivider(DrawContext context, Identifier atlas, int x, int y, float u,
                                                      float v, int width, int height, int textureWidth, int textureHeight,
                                                      Operation<Void> original) {
            if (MenuWorldUi.creatingWorld()) {
                MenuWorldUi.drawDivider(context, x, y, width);
            } else {
                original.call(context, atlas, x, y, u, v, width, height, textureWidth, textureHeight);
            }
        }
    }

    @Mixin(TabButtonWidget.class)
    abstract static class TabButton {
        @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
        private void wathe$drawWorldTab(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
            if (MenuWorldUi.drawTab(context, (TabButtonWidget) (Object) this)) {
                ci.cancel();
            }
        }
    }

    @Mixin(TextWidget.class)
    abstract static class Label {
        @Shadow private float horizontalAlignment;

        @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
        private void wathe$drawThemedLabel(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
            if (MenuTheme.renderThemedText(context, (TextWidget) (Object) this, horizontalAlignment)) {
                ci.cancel();
            }
        }
    }

    @Mixin(LockButtonWidget.class)
    abstract static class DifficultyLock {
        @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
        private void wathe$drawVisibleDifficultyLock(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
            if (MenuWorldUi.drawDifficultyLock(context, (LockButtonWidget) (Object) this)) {
                ci.cancel();
            }
        }
    }

    @Mixin(AdvancementsScreen.class)
    abstract static class Advancements {
        @Inject(method = "drawAdvancementTree", at = @At("HEAD"))
        private void wathe$backAdvancementTree(DrawContext context, int mouseX, int mouseY, int x, int y, CallbackInfo ci) {
            if (MenuWorldUi.drawingAdvancements()) {
                MenuWorldUi.drawAdvancementWindow(context, x, y);
            }
        }

        @WrapOperation(method = "drawAdvancementTree", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;fill(IIIII)V"))
        private void wathe$skipEmptyTreeBackplate(DrawContext context, int x1, int y1, int x2, int y2, int color,
                                                 Operation<Void> original) {
            if (!MenuWorldUi.drawingAdvancements()) {
                original.call(context, x1, y1, x2, y2, color);
            }
        }

        @WrapOperation(method = "drawWindow", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;drawTexture(Lnet/minecraft/util/Identifier;IIIIII)V"))
        private void wathe$skipVanillaAdvancementFrame(DrawContext context, Identifier atlas, int x, int y,
                                                        int u, int v, int width, int height, Operation<Void> original) {
            // 外框已经在树内容之前绘制。仅省去旧窗框，原有节点、连线、图标和可拖动区域留在同一坐标。
            if (!MenuWorldUi.drawingAdvancements()) {
                original.call(context, atlas, x, y, u, v, width, height);
            }
        }

        @WrapOperation(method = "drawWindow", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)I"))
        private int wathe$paintAdvancementCaption(DrawContext context, TextRenderer renderer, Text title,
                                                    int x, int y, int color, boolean shadow, Operation<Integer> original) {
            return MenuWorldUi.drawAdvancementHeading(context, renderer, title, x, y)
                    ? x + renderer.getWidth(title) : original.call(context, renderer, title, x, y, color, shadow);
        }
    }

    @Mixin(targets = "net.minecraft.client.gui.screen.advancement.AdvancementTabType")
    abstract static class AdvancementTabs {
        @WrapOperation(method = "drawBackground", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lnet/minecraft/util/Identifier;IIII)V"))
        private void wathe$drawAdvancementTab(DrawContext context, Identifier texture, int x, int y, int width, int height,
                                               Operation<Void> original, DrawContext suppliedContext, int baseX, int baseY,
                                               boolean selected, int index) {
            if (MenuWorldUi.drawingAdvancements()) {
                MenuWorldUi.drawAdvancementTab(context, x, y, width, height, selected);
            } else {
                original.call(context, texture, x, y, width, height);
            }
        }
    }
}
