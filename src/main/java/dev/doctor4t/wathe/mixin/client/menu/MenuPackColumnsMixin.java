package dev.doctor4t.wathe.mixin.client.menu;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.pack.PackScreen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(PackScreen.class)
abstract class MenuPackColumnsMixin extends Screen {
    protected MenuPackColumnsMixin(Text title) {
        super(title);
    }

    @Unique
    private int wathe$columnWidth(int vanilla) {
        // 两边各留 8 个逻辑像素给外框和卡片。小窗与高 GUI 缩放时，图标也要完整落在视口内。
        return Math.min(vanilla, Math.max(45, (width - 46) / 2));
    }

    @ModifyArg(method = "init", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screen/pack/PackListWidget;<init>(Lnet/minecraft/client/MinecraftClient;Lnet/minecraft/client/gui/screen/pack/PackScreen;IILnet/minecraft/text/Text;)V"),
            index = 2)
    private int wathe$sizePackColumns(int vanilla) {
        return wathe$columnWidth(vanilla);
    }

    @ModifyArg(method = "initTabNavigation", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screen/pack/PackListWidget;position(ILnet/minecraft/client/gui/widget/ThreePartsLayoutWidget;)V"),
            index = 0)
    private int wathe$keepPackColumnWidthOnResize(int vanilla) {
        return wathe$columnWidth(vanilla);
    }

    @ModifyArg(method = "initTabNavigation", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screen/pack/PackListWidget;setX(I)V", ordinal = 0))
    private int wathe$alignAvailablePacks(int vanilla) {
        return vanilla + 200 - wathe$columnWidth(200);
    }
}
