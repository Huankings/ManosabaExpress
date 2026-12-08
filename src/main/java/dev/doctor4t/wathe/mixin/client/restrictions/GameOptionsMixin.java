package dev.doctor4t.wathe.mixin.client.restrictions;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.doctor4t.wathe.client.WatheClient;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.Perspective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameOptions.class)
public class GameOptionsMixin {
    @Shadow
    public boolean advancedItemTooltips;

    @ModifyVariable(method = "setPlayerModelPart", at = @At("HEAD"), argsOnly = true)
    private boolean wathe$forceModelPartEnabled(boolean enabled) {
        // 原版读取 options.txt 和界面修改部件都经过此处，旧配置里的 false 也会在加载时纠正。
        return true;
    }

    @Inject(method = "load", at = @At("RETURN"))
    private void wathe$clearUnauthorizedAdvancedTooltips(CallbackInfo ci) {
        if (!WatheClient.canUsePrivilegedDebugTools()) {
            this.advancedItemTooltips = false;
        }
    }

    @ModifyReturnValue(method = "getPerspective", at = @At("RETURN"))
    public Perspective getPerspective(Perspective original) {
        if (GameFunctions.isPlayerAliveAndSurvival(MinecraftClient.getInstance().player)) {
            return Perspective.FIRST_PERSON;
        } else {
            return original;
        }
    }
}
