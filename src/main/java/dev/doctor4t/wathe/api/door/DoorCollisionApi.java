package dev.doctor4t.wathe.api.door;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.block.DoorPartBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** 按玩家和门类型决定是否跳过门的方块碰撞；不会改变门自身的状态。 */
public final class DoorCollisionApi {
    public static final int DEFAULT_PRIORITY = 0;
    private static volatile List<Entry> rules = List.of();
    private static long order;

    private DoorCollisionApi() {}

    /** 优先级越大越先判断，同优先级后注册者优先；相同 ID 替换。两端均需注册。 */
    public static synchronized void registerRule(Identifier id, int priority, Rule rule) {
        List<Entry> entries = new ArrayList<>(rules);
        entries.removeIf(entry -> entry.id().equals(id));
        entries.add(new Entry(Objects.requireNonNull(id), priority, order++, Objects.requireNonNull(rule)));
        entries.sort(Comparator.comparingInt(Entry::priority).thenComparingLong(Entry::order).reversed());
        rules = List.copyOf(entries);
    }

    /** Wathe 的列车门和本模组注册的普通门都归入 WATHE，其余原版类型门另行分类。 */
    public static @Nullable DoorType getDoorType(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof DoorPartBlock) return DoorType.WATHE;
        if (block instanceof DoorBlock) {
            // 金属薄板门、驾驶舱门使用原版 DoorBlock，但玩法上仍是 Wathe 门。
            return state.getRegistryEntry().matches(key -> key.getValue().getNamespace().equals(Wathe.MOD_ID))
                    ? DoorType.WATHE : DoorType.MINECRAFT_DOOR;
        }
        if (block instanceof TrapdoorBlock) return DoorType.MINECRAFT_TRAPDOOR;
        if (block instanceof FenceGateBlock) return DoorType.MINECRAFT_FENCE_GATE;
        return null;
    }

    /** DEFAULT 保留原方块碰撞（例如门已打开时仍可正常通过）。 */
    public static boolean canPassThrough(PlayerEntity player, BlockState state, BlockView world, BlockPos pos) {
        List<Entry> entries = rules;
        if (entries.isEmpty()) return false;
        DoorType type = getDoorType(state);
        if (type == null) return false;
        Context context = new Context(player, state, world, pos, type);
        for (Entry entry : entries) {
            Decision decision = entry.rule().resolve(context);
            if (decision == Decision.ALLOW) return true;
            if (decision == Decision.KEEP_COLLISION) return false;
        }
        return false;
    }

    public enum DoorType { WATHE, MINECRAFT_DOOR, MINECRAFT_TRAPDOOR, MINECRAFT_FENCE_GATE }

    public enum Decision { DEFAULT, ALLOW, KEEP_COLLISION }

    public record Context(PlayerEntity player, BlockState state, BlockView world, BlockPos pos, DoorType type) {}

    @FunctionalInterface
    public interface Rule {
        Decision resolve(Context context);
    }

    private record Entry(Identifier id, int priority, long order, Rule rule) {}
}
