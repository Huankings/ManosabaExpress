package dev.doctor4t.wathe.mixin.client.menu;

import dev.doctor4t.wathe.client.gui.menu.MenuTheme;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Pseudo
@Mixin(targets = "com.replaymod.recording.gui.GuiRecordingControls$1", remap = false)
abstract class MenuReplayRecordingMixin {
    @ModifyArgs(method = "layout(Lcom/replaymod/lib/de/johni0702/minecraft/gui/container/GuiScreen;II)V",
            at = @At(value = "INVOKE", target = "Lcom/replaymod/recording/gui/GuiRecordingControls$1;pos(Lcom/replaymod/lib/de/johni0702/minecraft/gui/element/GuiElement;II)V"),
            require = 0)
    private void wathe$moveReplayRecordingPanel(Args args) {
        var screen = net.minecraft.client.MinecraftClient.getInstance().currentScreen;
        if (screen != null) {
            // ReplayMod 的绘制和事件都读取自己的布局位置。只移动录制面板，原点击与录制状态继续由它处理。
            args.set(1, (Integer) args.get(1) + MenuTheme.recordingPanelOffset(screen.width, true));
            args.set(2, (Integer) args.get(2) + MenuTheme.recordingPanelOffset(screen.height, false));
        }
    }
}
