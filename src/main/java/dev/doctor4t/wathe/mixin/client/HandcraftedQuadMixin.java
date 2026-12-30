package dev.doctor4t.wathe.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.doctor4t.wathe.client.model.HandcraftedQuadCache;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.ModelBakeSettings;
import net.minecraft.client.render.model.ModelLoader;
import net.minecraft.client.render.model.json.JsonUnbakedModel;
import net.minecraft.client.render.model.json.ModelElement;
import net.minecraft.client.render.model.json.ModelElementFace;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Fabric 模型插件能替换整个模型，无法在贴图解析之后按面复用。限定到客户端的两处原版调用，
 * 不替换模型管理器，不碰方块注册和渲染线程。如果其它加载器绕开其中任何一步，直接使用原流程。
 */
@Mixin(JsonUnbakedModel.class)
abstract class HandcraftedQuadMixin {
    @WrapMethod(method = "createQuad", require = 0)
    private static BakedQuad wathe$reuseFurnitureFace(ModelElement element, ModelElementFace face, Sprite sprite,
                                                       Direction side, ModelBakeSettings settings,
                                                       Operation<BakedQuad> original) {
        return HandcraftedQuadCache.create(element, face, sprite, side, settings, original);
    }

    @Mixin(ModelLoader.class)
    abstract static class Scope {
        // 作用域包住一次完整的同步烘焙。异常处理由缓存的 finally 保证，异常本身仍交给原版回退。
        @WrapMethod(method = "bake", require = 0)
        private void wathe$bakeFurniture(ModelLoader.SpriteGetter sprites, Operation<Void> original) {
            HandcraftedQuadCache.bake(sprites, original);
        }
    }
}
