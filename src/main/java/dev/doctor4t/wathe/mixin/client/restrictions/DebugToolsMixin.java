package dev.doctor4t.wathe.mixin.client.restrictions;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.doctor4t.wathe.client.WatheClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

final class DebugToolsMixin {
    @Mixin(EntityRenderDispatcher.class)
    static class Hitboxes {
        @ModifyVariable(method = "setRenderHitboxes", at = @At("HEAD"), argsOnly = true)
        private boolean wathe$checkPermissionWhenToggling(boolean enabled) {
            return enabled && WatheClient.canUsePrivilegedDebugTools();
        }

        @ModifyExpressionValue(method = {"render", "shouldRenderHitboxes"}, at = @At(value = "FIELD",
                target = "Lnet/minecraft/client/render/entity/EntityRenderDispatcher;renderHitboxes:Z"))
        private boolean wathe$checkPermissionWhenRendering(boolean enabled) {
            return enabled && WatheClient.canUsePrivilegedDebugTools();
        }
    }

    @Mixin(ClientPlayerEntity.class)
    static class Permissions {
        @Inject(method = "setClientPermissionLevel", at = @At("TAIL"))
        private void wathe$clearDebugToolsOnPermissionLoss(int level, CallbackInfo ci) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == (Object) this && !WatheClient.canUsePrivilegedDebugTools()) {
                WatheClient.clearPrivilegedDebugTools(client);
            }
        }
    }

    // F3+H 的设置还被普通物品、创造物品和聊天实体悬停读取。三处都按当前权限决定是否显示额外信息。
    @Mixin(Screen.class)
    static class ItemTooltips {
        @ModifyExpressionValue(method = "getTooltipFromItem", at = @At(value = "FIELD",
                target = "Lnet/minecraft/client/option/GameOptions;advancedItemTooltips:Z"))
        private static boolean wathe$allowAdvancedItemTooltip(boolean enabled) {
            return enabled && WatheClient.canUsePrivilegedDebugTools();
        }
    }

    @Mixin(CreativeInventoryScreen.class)
    static class CreativeTooltips {
        @ModifyExpressionValue(method = "getTooltipFromItem", at = @At(value = "FIELD",
                target = "Lnet/minecraft/client/option/GameOptions;advancedItemTooltips:Z"))
        private boolean wathe$allowAdvancedCreativeTooltip(boolean enabled) {
            return enabled && WatheClient.canUsePrivilegedDebugTools();
        }
    }

    @Mixin(DrawContext.class)
    static class HoverTooltips {
        @ModifyExpressionValue(method = "drawHoverEvent", at = @At(value = "FIELD",
                target = "Lnet/minecraft/client/option/GameOptions;advancedItemTooltips:Z"))
        private boolean wathe$allowEntityHoverTooltip(boolean enabled) {
            return enabled && WatheClient.canUsePrivilegedDebugTools();
        }
    }
}
