package dev.doctor4t.wathe.mixin.client;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableListMultimap;
import com.google.common.collect.Multimaps;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Property;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Resourceful Lib 会在主线程为家具加载选中轮廓。Handcrafted 的一万多条带色号的轮廓
 * 每条都扫描一次该方块的全部状态。先按色号缩小候选，其余匹配和报错仍由库的原谓词负责。
 * 不改轮廓的几何、交互或方块注册。此处与原来的 blockstates JSON 索引是两条独立的加载路径。
 */
@Pseudo
@Mixin(targets = "com.teamresourceful.resourcefullib.client.highlights.state.StateVariant", remap = false)
abstract class HandcraftedHighlightMixin {
    // 仅弱引用上一个方块的表；表内没有资源包、模型、图集或轮廓对象，GC 可随时收回。
    // 一次发布同一份不可变的「状态列表引用 + 色号表」，并发解析不同方块也不会读到错配的两半。
    @Unique
    private static volatile WeakReference<Map.Entry<ImmutableList<BlockState>, ImmutableListMultimap<String, BlockState>>>
            wathe$lastColors = new WeakReference<>(null);

    @WrapOperation(method = "getStates", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/google/common/collect/ImmutableList;stream()Ljava/util/stream/Stream;"))
    private static Stream<BlockState> wathe$selectFurnitureColors(ImmutableList<BlockState> states,
                                                                  Operation<Stream<BlockState>> original,
                                                                  @Local(argsOnly = true) String variant) {
        int marker = variant.lastIndexOf(",color=");
        if (states.size() < 128 || marker < 0 || !variant.startsWith("facing=")
                || variant.indexOf(',', marker + 1) >= 0
                || !"handcrafted".equals(Registries.BLOCK.getId(states.getFirst().getBlock()).getNamespace())) {
            return original.call(states);
        }
        var table = wathe$lastColors.get();
        if (table == null || table.getKey() != states) {
            Property<?> color = states.getFirst().getBlock().getStateManager().getProperty("color");
            if (color == null) return original.call(states);
            table = Map.entry(states, Multimaps.index(states, state -> wathe$colorName(state, color)));
            wathe$lastColors = new WeakReference<>(table);
        }
        // 同一颜色下的方向、形状、含水状态等全部按原顺序保留。不认识的名字也要交回全量匹配。
        ImmutableList<BlockState> matches = table.getValue().get(variant.substring(marker + ",color=".length()));
        return original.call(matches.isEmpty() ? states : matches);
    }

    @Unique
    private static <T extends Comparable<T>> String wathe$colorName(BlockState state, Property<T> color) {
        return color.name(state.get(color));
    }
}
