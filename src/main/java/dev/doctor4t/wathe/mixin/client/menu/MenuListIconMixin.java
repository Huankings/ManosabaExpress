package dev.doctor4t.wathe.mixin.client.menu;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.doctor4t.wathe.client.gui.menu.MenuTheme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerServerListWidget;
import net.minecraft.client.gui.screen.pack.PackListWidget;
import net.minecraft.client.gui.screen.world.WorldListWidget;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** 图标在卡片内留白，使用原纹理和原交互热区。仅调整左侧 32×32 的预览内容。 */
final class MenuListIconMixin {
    private MenuListIconMixin() {
    }

    @Mixin({PackListWidget.ResourcePackEntry.class, WorldListWidget.WorldEntry.class})
    abstract static class PackAndWorld {
        @WrapOperation(method = "render", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;drawTexture(Lnet/minecraft/util/Identifier;IIFFIIII)V"))
        private void wathe$insetPackOrWorldIcon(DrawContext context, Identifier texture, int x, int y, float u, float v,
                                                int width, int height, int textureWidth, int textureHeight,
                                                Operation<Void> original) {
            if (MenuTheme.insetsListIcons() && width == 32 && height == 32) {
                context.drawTexture(texture, x + 3, y + 2, 26, 26, u, v, width, height, textureWidth, textureHeight);
            } else {
                original.call(context, texture, x, y, u, v, width, height, textureWidth, textureHeight);
            }
        }
    }

    @Mixin(MultiplayerServerListWidget.ServerEntry.class)
    abstract static class Server {
        @WrapOperation(method = "draw", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;drawTexture(Lnet/minecraft/util/Identifier;IIFFIIII)V"))
        private void wathe$insetServerIcon(DrawContext context, Identifier texture, int x, int y, float u, float v,
                                          int width, int height, int textureWidth, int textureHeight,
                                          Operation<Void> original) {
            if (MenuTheme.insetsListIcons()) {
                context.drawTexture(texture, x + 3, y + 2, 26, 26, u, v, width, height, textureWidth, textureHeight);
            } else {
                original.call(context, texture, x, y, u, v, width, height, textureWidth, textureHeight);
            }
        }
    }

    @Mixin({PackListWidget.ResourcePackEntry.class, WorldListWidget.WorldEntry.class, MultiplayerServerListWidget.ServerEntry.class})
    abstract static class Controls {
        @ModifyArgs(method = "render", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lnet/minecraft/util/Identifier;IIII)V"))
        private void wathe$insetIconActions(Args args) {
            if (MenuTheme.insetsListIcons() && args.<Integer>get(3) == 32 && args.<Integer>get(4) == 32) {
                // 排序、加入和兼容性符号跟随预览留白。右侧延迟与 No Chat Reports 的图标尺寸不受影响。
                args.set(1, args.<Integer>get(1) + 3);
                args.set(2, args.<Integer>get(2) + 2);
                args.set(3, 26);
                args.set(4, 26);
            }
        }

        @ModifyArgs(method = "render", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;fill(IIIII)V"))
        private void wathe$insetIconShade(Args args) {
            int x = args.get(0);
            int y = args.get(1);
            if (MenuTheme.insetsListIcons() && args.<Integer>get(2) == x + 32 && args.<Integer>get(3) == y + 32) {
                args.set(0, x + 3);
                args.set(1, y + 2);
                args.set(2, x + 29);
                args.set(3, y + 28);
            }
        }
    }
}
