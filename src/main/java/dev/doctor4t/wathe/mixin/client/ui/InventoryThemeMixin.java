package dev.doctor4t.wathe.mixin.client.ui;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.doctor4t.wathe.client.gui.InventoryTheme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.AbstractInventoryScreen;
import net.minecraft.client.gui.screen.ingame.AnvilScreen;
import net.minecraft.client.gui.screen.ingame.BlastFurnaceScreen;
import net.minecraft.client.gui.screen.ingame.BrewingStandScreen;
import net.minecraft.client.gui.screen.ingame.CraftingScreen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.FurnaceScreen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.ingame.SmokerScreen;
import net.minecraft.client.texture.GuiAtlasManager;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

final class InventoryThemeMixin {
    private InventoryThemeMixin() {
    }

    @Mixin(DrawContext.class)
    abstract static class Textures {
        // 两段箱子 UV、创造分页贴图以及书页均汇合到此重载，只替换明确登记的资源 ID。
        @ModifyVariable(method = "drawTexture(Lnet/minecraft/util/Identifier;IIIIIIIFFII)V",
                at = @At("HEAD"), argsOnly = true)
        private Identifier wathe$useThemedTexture(Identifier texture) {
            return InventoryTheme.texture(texture);
        }
    }

    @Mixin(GuiAtlasManager.class)
    abstract static class Sprites {
        @ModifyVariable(method = "getSprite", at = @At("HEAD"), argsOnly = true)
        private Identifier wathe$useThemedSprite(Identifier sprite) {
            return InventoryTheme.sprite(sprite);
        }
    }

    @Mixin(HandledScreen.class)
    abstract static class ContainerContent {
        @ModifyConstant(method = "drawForeground", constant = @Constant(intValue = 0x404040))
        private int wathe$lightTextOnThemedPanel(int original) {
            Object screen = this;
            return screen instanceof GenericContainerScreen || screen instanceof CraftingScreen
                    || screen instanceof FurnaceScreen || screen instanceof BlastFurnaceScreen || screen instanceof SmokerScreen
                    || screen instanceof BrewingStandScreen || screen instanceof AnvilScreen
                    ? InventoryTheme.LABEL_COLOR : original;
        }

        @WrapOperation(method = "drawSlot", at = @At(value = "INVOKE", target =
                "Lnet/minecraft/client/gui/DrawContext;drawSprite(IIIIILnet/minecraft/client/texture/Sprite;)V"))
        private void wathe$drawEmptyEquipmentSlot(DrawContext context, int x, int y, int z, int width, int height,
                                                  Sprite sprite, Operation<Void> original) {
            Object screen = this;
            Identifier silhouette = screen instanceof InventoryScreen || screen instanceof CreativeInventoryScreen
                    ? InventoryTheme.emptyEquipmentSlot(sprite.getContents().getId()) : null;
            if (silhouette != null) {
                // 空装备槽原来从物品图集取灰色轮廓，在深色框内改用单独的亮色 GUI 精灵。
                context.drawGuiTexture(silhouette, x, y, z, width, height);
            } else {
                original.call(context, x, y, z, width, height, sprite);
            }
        }
    }

    @Mixin({InventoryScreen.class, CreativeInventoryScreen.class})
    abstract static class InventoryLabels {
        @ModifyConstant(method = "drawForeground", constant = @Constant(intValue = 0x404040))
        private int wathe$lightInventoryText(int original) {
            return InventoryTheme.LABEL_COLOR;
        }
    }

    @Mixin(AbstractInventoryScreen.class)
    abstract static class EffectLabels {
        @ModifyConstant(method = "drawStatusEffectDescriptions", constant = @Constant(intValue = 0x7F7F7F))
        private int wathe$lightEffectDuration(int original) {
            // 宽版卡片的剩余时间使用浅薰衣草色，在深紫底板上保留足够对比。
            return 0xC6B6D2;
        }
    }
}
