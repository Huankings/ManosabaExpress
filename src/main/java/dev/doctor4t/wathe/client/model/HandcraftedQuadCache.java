package dev.doctor4t.wathe.client.model;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.ModelBakeSettings;
import net.minecraft.client.render.model.ModelLoader;
import net.minecraft.client.render.model.json.ModelElement;
import net.minecraft.client.render.model.json.ModelElementFace;
import net.minecraft.client.render.model.json.ModelVariant;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.math.AffineTransformation;
import net.minecraft.util.math.Direction;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Handcrafted 的同一张长椅有许多木材和靠垫组合。原版按完整模型缓存，换了靠垫后，
 * 即使椅脚来自完全相同的父模型、使用同一张木材贴图，也会重新计算每一个顶点。
 * 这里在原版已经完成继承、贴图解析和变体选择后，只识别重复的单个面。
 * 各模型的粒子、覆盖项、剔除列表、权重、光照和 Fabric 回调继续由原版构建。
 */
public final class HandcraftedQuadCache {
    // 缓存的所有权只属于当前线程这一轮 bake。其它线程（包括异步按需烘焙）未进入作用域就走原版。
    // 不以资源名作为跨重载的键。哪怕资源包只改了一张同名贴图，也必须使用新图集的 Sprite 和 UV。
    private static final ThreadLocal<HandcraftedQuadCache> CURRENT = new ThreadLocal<>();
    private static final int MAX_FACES = 131_072;
    // 一轮约有一百六十万次工厂调用。按旋转、实际图集对象、父模型面分层查引用，
    // 让命中路径不需要临时组合键，也不计算可变向量、UV 数组的内容哈希。
    private final Map<AffineTransformation, Map<Sprite, Map<ModelElementFace, Face>>> rotations = new IdentityHashMap<>();
    private int size;

    private HandcraftedQuadCache() {
    }

    public static void bake(ModelLoader.SpriteGetter sprites, Operation<Void> original) {
        HandcraftedQuadCache previous = CURRENT.get();
        CURRENT.set(new HandcraftedQuadCache());
        try {
            original.call(sprites);
        } finally {
            // 资源包加载失败也要清理；其它模组若在同一线程嵌套调用 bake，则恢复外层的独立表。
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        }
    }

    public static BakedQuad create(ModelElement element, ModelElementFace face, Sprite sprite, Direction side,
                                   ModelBakeSettings settings, Operation<BakedQuad> original) {
        // 不干预生成式物品模型、其它命名空间、自定义的烘焙参数和 Sprite 实现。
        if (settings.getClass() != ModelVariant.class || settings.isUvLocked()
                || element.getClass() != ModelElement.class || sprite.getClass() != Sprite.class) {
            return original.call(element, face, sprite, side, settings);
        }
        ModelVariant variant = (ModelVariant) settings;
        if (!"handcrafted".equals(variant.getLocation().getNamespace())
                || !variant.getLocation().getPath().startsWith("block/")) {
            return original.call(element, face, sprite, side, settings);
        }
        HandcraftedQuadCache cache = CURRENT.get();
        if (cache == null) return original.call(element, face, sprite, side, settings);

        // 原版的 UV 锁定还要换算方向，数量很少，已在上面直接交回工厂处理。
        // 只有相同引用的元素、面、贴图及旋转才可能命中，贴图名称相同也不能替代引用判断。
        AffineTransformation rotation = variant.getRotation();
        var materials = cache.rotations.get(rotation);
        var faces = materials == null ? null : materials.get(sprite);
        Face cached = faces == null ? null : faces.get(face);
        if (cached != null && cached.element == element && cached.side == side) return cached.quad;

        // 首次仍执行完整工厂及其它模组的顶点处理。自定义返回类型、替换过的贴图一律不收录。
        // 上限只阻止新增条目，不清空热数据；额外资源包再大也不会让临时表无限增长。
        BakedQuad baked = original.call(element, face, sprite, side, settings);
        if (cached == null && cache.size < MAX_FACES && baked.getClass() == BakedQuad.class && baked.getSprite() == sprite) {
            if (materials == null) {
                materials = new IdentityHashMap<>();
                cache.rotations.put(rotation, materials);
            }
            if (faces == null) {
                faces = new IdentityHashMap<>();
                materials.put(sprite, faces);
            }
            faces.put(face, new Face(element, side, baked));
            cache.size++;
        }
        return baked;
    }

    // 即使某个模型生成器在多个元素之间手工共享了同一个 ModelElementFace，也不能串用
    // 不同位置、元素旋转、shade 或方向的结果。发生这种碰撞保留首条，其它面走原版。
    private record Face(ModelElement element, Direction side, BakedQuad quad) {
    }
}
