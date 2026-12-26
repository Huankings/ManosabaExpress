package dev.doctor4t.wathe.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.block.BlockModels;
import net.minecraft.client.render.model.BlockStatesLoader;
import net.minecraft.registry.Registries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Handcrafted 的长椅、床和书堆为每种颜色、朝向等组合各写一个完整的 variant。
 * 1.21.1 的原版加载器在每条 variant 上遍历该方块的全部状态，状态越多重复比较越多。
 * 只为这批大表按原版规范的属性串查找候选。模型解析、条件校验、冲突处理与烘焙仍走原版。
 */
@Mixin(BlockStatesLoader.class)
abstract class HandcraftedBlockStatesMixin {
    // 缓存只属于本次资源加载器，按引用识别 StateManager 返回的不可变列表。
    // 每次换方块就丢弃上一张表，绝不跨资源重载缓存模型、贴图或来自资源包的 JSON。
    @Unique private List<BlockState> wathe$indexedStates;
    @Unique private Map<String, BlockState> wathe$exactVariants;

    // method_61064 是 loadBlockStates 中处理单条 variant 的 lambda。限定到该方法的 List.stream，
    // 不干预 multipart、不改变其它命名空间。如果别的优化模组替换了遍历，允许原注入点消失。
    @WrapOperation(method = "method_61064", require = 0, at = @At(value = "INVOKE",
            target = "Ljava/util/List;stream()Ljava/util/stream/Stream;"))
    private Stream<BlockState> wathe$findFurnitureState(List<BlockState> states,
                                                       Operation<Stream<BlockState>> original,
                                                       @Local(argsOnly = true) String variant) {
        if (states.size() < 128 || variant.isEmpty()
                || !"handcrafted".equals(Registries.BLOCK.getId(states.getFirst().getBlock()).getNamespace())) {
            return original.call(states);
        }
        if (wathe$indexedStates != states) {
            Map<String, BlockState> index = HashMap.newHashMap(states.size());
            for (BlockState state : states) {
                index.put(BlockModels.propertyMapToString(state.getEntries()), state);
            }
            wathe$exactVariants = index;
            wathe$indexedStates = states;
        }
        // 部分条件可能匹配多个状态，资源包也可能调整键顺序。只有完整字符串精确匹配才缩小范围，
        // 其它输入（包括非法属性）继续全量匹配，让原版正常给出诊断并保留资源覆盖顺序。
        BlockState exact = wathe$exactVariants.get(variant);
        return original.call(exact == null ? states : List.of(exact));
    }
}
