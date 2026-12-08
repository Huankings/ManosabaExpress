package dev.doctor4t.wathe.mixin.client.menu;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.doctor4t.wathe.client.gui.menu.MenuPackMotion;
import net.minecraft.client.gui.screen.pack.PackListWidget;
import net.minecraft.client.gui.screen.pack.PackScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(PackScreen.class)
abstract class MenuPackMotionMixin implements MenuPackMotion.Host {
    @Shadow private PackListWidget availablePackList;
    @Shadow private PackListWidget selectedPackList;
    @Unique private final MenuPackMotion wathe$motion = new MenuPackMotion();

    @Override
    public MenuPackMotion wathe$packMotion() {
        return wathe$motion;
    }

    @WrapMethod(method = "updatePackLists")
    private void wathe$pairPackRowsAcrossColumns(Operation<Void> original) {
        // 以原版同时更新可用/已选两列为边界，鼠标、键盘和兼容性确认后的启用都走同一条路径。
        wathe$motion.rebuild((PackScreen) (Object) this, availablePackList, selectedPackList, original::call);
    }
}
