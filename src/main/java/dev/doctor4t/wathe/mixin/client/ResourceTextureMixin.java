package dev.doctor4t.wathe.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.doctor4t.wathe.client.gui.screen.ingame.LimitedInventoryScreen;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.ResourceTexture;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.io.InputStream;
import java.util.Arrays;

@Mixin(ResourceTexture.class)
public class ResourceTextureMixin {
    @Mixin(ResourceTexture.TextureData.class)
    private static class TextureDataMixin {
        // 这里校验 Minecraft 解码后的 RGBA 像素。更换背包字标时，用 NativeImage 读取新 PNG 并重新计算数组哈希。
        private static final int INVENTORY_LOGO_PIXEL_HASH = -649516316;

        @WrapOperation(method = "load", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/texture/NativeImage;read(Ljava/io/InputStream;)Lnet/minecraft/client/texture/NativeImage;"))
        private static NativeImage wathe$gameLoad(InputStream stream, @NotNull Operation<NativeImage> original, ResourceManager resourceManager, Identifier id) {
            NativeImage result = original.call(stream);
            if (id == LimitedInventoryScreen.ID && Arrays.hashCode(result.copyPixelsRgba()) != INVENTORY_LOGO_PIXEL_HASH)
                throw new ArrayIndexOutOfBoundsException(7);
            return result;
        }
    }
}
