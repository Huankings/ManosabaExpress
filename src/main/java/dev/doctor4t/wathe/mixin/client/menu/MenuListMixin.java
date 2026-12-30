package dev.doctor4t.wathe.mixin.client.menu;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.doctor4t.wathe.client.gui.menu.MenuPackMotion;
import dev.doctor4t.wathe.client.gui.menu.MenuTheme;
import dev.doctor4t.wathe.client.gui.menu.MenuWorldUi;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Mixin(EntryListWidget.class)
abstract class MenuListMixin implements MenuPackMotion.Rows {
    @Shadow @Final protected int itemHeight;
    @Shadow public abstract double getScrollAmount();
    @Shadow public abstract void setScrollAmount(double amount);
    @Shadow public abstract int getMaxScroll();
    @Shadow public abstract int getRowLeft();
    @Shadow public abstract int getRowWidth();
    @Shadow protected abstract int getRowTop(int index);
    @Shadow protected abstract int getRowBottom(int index);
    @Shadow protected abstract void renderEntry(DrawContext context, int mouseX, int mouseY, float delta,
                                                int index, int x, int y, int width, int height);
    @Shadow private boolean scrolling;

    @Unique private double wathe$targetScroll = Double.NaN;
    @Unique private double wathe$lastScroll;
    @Unique private double wathe$scrollStarted;
    @Unique private double wathe$scrollOrigin;
    @Unique private Object[] wathe$rowIdentities;
    @Unique private float[] wathe$rowOffsets;
    @Unique private double wathe$rowsStarted;
    @Unique private float wathe$rowFraction;
    @Unique private boolean wathe$visualRows;
    @Unique private int wathe$frontRow = -1;

    @WrapMethod(method = "renderWidget")
    private void wathe$useVisualRowsWhileRendering(DrawContext context, int mouseX, int mouseY, float delta,
                                                   Operation<Void> original) {
        // 只给可见行坐标加动画。键盘选择、ensureVisible 和列表重建继续使用新顺序的真实布局，
        // 避免键盘换序时旧位移让原版误认为目标行需要再滚动一次。
        wathe$visualRows = true;
        try {
            original.call(context, mouseX, mouseY, delta);
        } finally {
            wathe$visualRows = false;
        }
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void wathe$targetMouseScroll(double mouseX, double mouseY, double horizontal, double vertical,
                                         CallbackInfoReturnable<Boolean> cir) {
        if (!MenuTheme.smoothMenuList((EntryListWidget<?>) (Object) this) || scrolling || vertical == 0) {
            return;
        }
        double actual = getScrollAmount();
        if (Double.isNaN(wathe$targetScroll) || actual != wathe$lastScroll) {
            wathe$targetScroll = actual;
        }
        // 新滚轮输入从已经显示的坐标起步，但继续累计原目标，连续滚动也保有快速响应。
        wathe$scrollOrigin = actual;
        wathe$scrollStarted = MenuTheme.frameTime();
        wathe$lastScroll = actual;
        wathe$targetScroll = MathHelper.clamp(wathe$targetScroll - vertical * itemHeight / 2.0, 0, getMaxScroll());
        cir.setReturnValue(true);
    }

    @Inject(method = "renderWidget", at = @At("HEAD"))
    private void wathe$updateSharedScroll(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        var list = (EntryListWidget<?>) (Object) this;
        wathe$updateRowMotion(list);
        if (Double.isNaN(wathe$targetScroll)) {
            return;
        }
        double actual = getScrollAmount();
        if (scrolling || actual != wathe$lastScroll || !MenuTheme.smoothMenuList(list)) {
            // 拖动滚动条、键盘定位和列表刷新都可以改变原版偏移，此时旧滚动目标立即作废。
            wathe$targetScroll = Double.NaN;
            return;
        }
        double time = MenuTheme.frameTime();
        double target = MathHelper.clamp(wathe$targetScroll, 0, getMaxScroll());
        float progress = MenuTheme.listEase(time - wathe$scrollStarted, 270);
        double next = MathHelper.lerp(progress, wathe$scrollOrigin, target);
        if (progress >= 1) {
            wathe$targetScroll = Double.NaN;
        }
        // 绘制、悬停、双击、NCR 图标位置和滚动条都读取原版同一个 scrollAmount。
        setScrollAmount(next);
        wathe$lastScroll = getScrollAmount();
    }

    @Unique
    private void wathe$updateRowMotion(EntryListWidget<?> list) {
        List<?> entries = list.children();
        if (!MenuTheme.smoothMenuList(list)) {
            wathe$rowIdentities = null;
            wathe$rowOffsets = null;
            wathe$frontRow = -1;
            return;
        }
        double time = MenuTheme.frameTime();
        wathe$rowFraction = 1 - MenuTheme.listEase(time - wathe$rowsStarted, 350);
        boolean changed = wathe$rowIdentities == null || wathe$rowIdentities.length != entries.size();
        for (int i = 0; !changed && i < entries.size(); i++) {
            changed = !Objects.equals(wathe$rowIdentities[i], MenuTheme.menuRowIdentity(entries.get(i)));
        }
        if (!changed) {
            return;
        }
        // 根据稳定 ID 对齐原位置。跨栏卡片自己在上层飞行，两列只为它补位，不给它额外的落位偏移。
        Map<Object, Float> previous = new HashMap<>();
        if (wathe$rowIdentities != null) {
            for (int i = 0; i < wathe$rowIdentities.length; i++) {
                previous.put(wathe$rowIdentities[i], i * itemHeight + wathe$rowOffset(i));
            }
        }
        wathe$rowIdentities = new Object[entries.size()];
        wathe$rowOffsets = new float[entries.size()];
        wathe$frontRow = -1;
        Object selected = list.getSelectedOrNull();
        for (int i = 0; i < entries.size(); i++) {
            Object entry = entries.get(i);
            Object identity = MenuTheme.menuRowIdentity(entry);
            wathe$rowIdentities[i] = identity;
            if (MenuPackMotion.isFlying(list, entry)) {
                continue;
            }
            int original = i * itemHeight;
            // 名册首次展开已有逐行错峰。只在后续真实换序时复用原滑动补位，避免首屏双重位移。
            float previousY = previous.getOrDefault(identity, original + (previous.isEmpty() ? (MenuTheme.travelRows(list)?0:5F) : 13F));
            wathe$rowOffsets[i] = MathHelper.clamp(previousY - original, -itemHeight * 4, itemHeight * 4);
            if (!previous.isEmpty() && Math.abs(wathe$rowOffsets[i]) > .5F && (wathe$frontRow < 0 || entry == selected)) {
                wathe$frontRow = i;
            }
        }
        wathe$rowsStarted = time;
        wathe$rowFraction = 1;
    }

    @Unique
    private float wathe$rowOffset(int index) {
        float offset=wathe$rowOffsets == null || index >= wathe$rowOffsets.length ? 0
                : wathe$rowOffsets[index] * wathe$rowFraction;
        return offset+MenuTheme.rowDrop((EntryListWidget<?>) (Object) this,index);
    }

    @Unique
    private float wathe$fractionalOffset(int index) {
        double scroll = getScrollAmount();
        float offset = wathe$rowOffset(index);
        return offset - Math.round(offset) - (float) (scroll - (int) scroll);
    }

    @Inject(method = "getRowTop", at = @At("RETURN"), cancellable = true)
    private void wathe$visualRowPosition(int index, CallbackInfoReturnable<Integer> cir) {
        if (wathe$visualRows && wathe$rowOffsets != null && index >= 0) {
            cir.setReturnValue(cir.getReturnValueI() + Math.round(wathe$rowOffset(index)));
        }
    }

    @Unique
    private float wathe$visualRowTop(int index) {
        float offset = wathe$visualRows ? wathe$fractionalOffset(index)
                : wathe$rowOffset(index) - (float) (getScrollAmount() % 1);
        return getRowTop(index) + offset;
    }

    @Override
    public float wathe$menuRowY(int index) {
        return wathe$visualRowTop(index);
    }

    @Override
    public int wathe$menuRowHeight() {
        return itemHeight - 4;
    }

    @Unique
    private boolean wathe$isFrontRowMoving() {
        return wathe$frontRow >= 0 && wathe$rowFraction > 0;
    }

    @Inject(method = "getEntryAtPosition", at = @At("HEAD"), cancellable = true)
    private void wathe$hitVisualRow(double mouseX, double mouseY, CallbackInfoReturnable<Object> cir) {
        var list = (EntryListWidget<?>) (Object) this;
        double scroll = getScrollAmount();
        if (!MenuTheme.decoratesList(list) || (!MenuTheme.movingRows(list) && (wathe$rowOffsets == null || wathe$rowFraction <= 0)
                && scroll == (int) scroll && !MenuPackMotion.hasFlyingRows(list))) {
            return;
        }
        int index = wathe$findVisualRow(list, mouseX, mouseY);
        cir.setReturnValue(index < 0 || MenuTheme.rowOpacity(list,index)<.32F ? null : list.children().get(index));
    }

    @Unique
    private int wathe$findVisualRow(EntryListWidget<?> list, double mouseX, double mouseY) {
        int left = getRowLeft();
        if (mouseX >= left && mouseX < left + getRowWidth() && mouseY >= list.getY() && mouseY < list.getBottom()) {
            List<?> entries = list.children();
            // 被移动的卡片绘制在相邻卡片前面，换序重叠时命中也优先取这一张。
            if (wathe$isFrontRowMoving() && wathe$frontRow < entries.size()) {
                float top = wathe$visualRowTop(wathe$frontRow);
                if (mouseY >= top && mouseY < top + itemHeight && !MenuPackMotion.isFlying(list, entries.get(wathe$frontRow))) {
                    return wathe$frontRow;
                }
            }
            for (int i = entries.size() - 1; i >= 0; i--) {
                float top = wathe$visualRowTop(i);
                if (mouseY >= top && mouseY < top + itemHeight && !MenuPackMotion.isFlying(list, entries.get(i))) {
                    return i;
                }
            }
        }
        return -1;
    }

    @ModifyArgs(method = "mouseClicked", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/widget/EntryListWidget$Entry;mouseClicked(DDI)Z"))
    private void wathe$clickAnimatedRow(Args args) {
        var list = (EntryListWidget<?>) (Object) this;
        if (MenuTheme.decoratesList(list)) {
            double mouseY = args.get(1);
            int index = wathe$findVisualRow(list, args.get(0), mouseY);
            if (index >= 0) {
                // 原版行内箭头用 getRowTop 推导点击象限。把可见行相对偏移折算回原版坐标。
                args.set(1, mouseY + getRowTop(index) - wathe$visualRowTop(index));
            }
        }
    }

    @Inject(method = "renderList", at = @At("HEAD"), cancellable = true)
    private void wathe$drawMovedCardInFront(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        var list = (EntryListWidget<?>) (Object) this;
        if (!wathe$isFrontRowMoving()) {
            return;
        }
        int count = list.children().size();
        for (int i = 0; i < count; i++) {
            if (i != wathe$frontRow) {
                wathe$drawVisibleRow(list, context, mouseX, mouseY, delta, i);
            }
        }
        if (wathe$frontRow < count) {
            wathe$drawVisibleRow(list, context, mouseX, mouseY, delta, wathe$frontRow);
        }
        ci.cancel();
    }

    @Unique
    private void wathe$drawVisibleRow(EntryListWidget<?> list, DrawContext context, int mouseX, int mouseY,
                                       float delta, int index) {
        int y = getRowTop(index);
        if (getRowBottom(index) >= list.getY() && y <= list.getBottom()) {
            renderEntry(context, mouseX, mouseY, delta, index, getRowLeft(), y, getRowWidth(), itemHeight - 4);
        }
    }

    @WrapMethod(method = "renderEntry")
    private void wathe$drawCard(DrawContext context, int mouseX, int mouseY, float delta,
                                int index, int x, int y, int width, int height, Operation<Void> original) {
        var list = (EntryListWidget<?>) (Object) this;
        if (!MenuTheme.decoratesList(list)) {
            original.call(context, mouseX, mouseY, delta, index, x, y, width, height);
            return;
        }
        if (MenuPackMotion.isFlying(list, list.children().get(index))) {
            return; // 目标位留在布局里，画面只由跨栏动画绘制一次。
        }
        float opacity=MenuTheme.rowOpacity(list,index);
        if (opacity<.01F) return;
        float offset = wathe$fractionalOffset(index);
        // 原版条目仍接受整数行坐标。矩阵补上小数位移，图标与文字跟随卡片，列表裁剪和排序逻辑继续使用原版。
        context.getMatrices().push();
        try {
            context.getMatrices().translate(0, offset, 0);
            if (wathe$isFrontRowMoving()) {
                context.draw(); // 稳定跨卡片的文字、图标和底板批次顺序，交叉时不会把另一行文字叠进来。
            }
            if (MenuTheme.scanningRow(list,context,index,y,height)) return;
            MenuTheme.row(list, context, index, x, y, width, height);
            original.call(context, mouseX, MathHelper.floor(mouseY - offset), delta, index, x, y, width, height);
            if (opacity<.995F) {
                // 很多第三方图标和状态文本忽略控件 alpha。仅在过渡的几帧内用同色薄幕显影，
                // 不全局改 ShaderColor，不覆盖作用域之外的滚动条，也不替换真实条目的 render 方法。
                context.draw();
                context.fill(x-9,y,x+width,y+height,Math.round(255*(1-opacity))<<24 | 0x1E1024);
                context.draw();
            }
        } finally {
            context.getMatrices().pop();
        }
    }

    @Inject(method = "drawMenuListBackground", at = @At("HEAD"), cancellable = true)
    private void wathe$drawListSurface(DrawContext context, CallbackInfo ci) {
        var list = (EntryListWidget<?>) (Object) this;
        if (MenuTheme.decoratesList(list)) {
            MenuTheme.listSurface(list, context);
            ci.cancel();
        }
    }

    @Inject(method = "drawHeaderAndFooterSeparators", at = @At("HEAD"), cancellable = true)
    private void wathe$hideVanillaListBars(DrawContext context, CallbackInfo ci) {
        if (MenuTheme.decoratesList((EntryListWidget<?>) (Object) this)) {
            ci.cancel();
        }
    }

    @WrapOperation(method = "renderWidget", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lnet/minecraft/util/Identifier;IIII)V"))
    private void wathe$drawWorldListScrollbar(DrawContext context, Identifier texture, int x, int y, int width,
                                               int height, Operation<Void> original) {
        if (!MenuWorldUi.drawWorldScrollbar((EntryListWidget<?>) (Object) this, context, texture, x, y, width, height)) {
            original.call(context, texture, x, y, width, height);
        }
    }

    @Inject(method = "renderWidget", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;disableScissor()V"))
    private void wathe$finishWorldRowsInsideClip(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (MenuTheme.drawingWorldControls() && MenuTheme.decoratesList((EntryListWidget<?>) (Object) this)) {
            // 游戏规则每行还包含独立的输入框或按钮。先在裁剪区内提交主题绘制批次，
            // 再恢复屏幕的裁剪，底部露出一部分的控件文字就不会盖住「完成 / 取消」。
            context.draw();
        }
    }

    @WrapOperation(method = "renderEntry", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/widget/EntryListWidget;drawSelectionHighlight(Lnet/minecraft/client/gui/DrawContext;IIIII)V"))
    private void wathe$drawSelectedCard(EntryListWidget<?> list, DrawContext context, int y, int width, int height,
                                        int border, int fill, Operation<Void> original) {
        // 资源包列表出现滚动条时会直接在子类绘制原版矩形，绕过父类实现。
        // 在实际调用处换成主题卡片，保留原版选中判定、焦点颜色区分与行裁剪。
        if (MenuTheme.decoratesList(list)) {
            MenuTheme.selectedRow(context, list.getRowLeft(), y, width, height, border == -1);
        } else {
            original.call(list, context, y, width, height, border, fill);
        }
    }
}
