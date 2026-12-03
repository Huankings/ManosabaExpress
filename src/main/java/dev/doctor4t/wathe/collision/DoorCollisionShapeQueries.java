package dev.doctor4t.wathe.collision;

import net.minecraft.util.shape.VoxelShape;

import java.util.function.Supplier;

/** 射线也会读取碰撞 shape，在这次查询内保留门形状及原本的实体上下文。 */
public final class DoorCollisionShapeQueries {
    private static final ThreadLocal<Boolean> RAYCAST = new ThreadLocal<>();

    private DoorCollisionShapeQueries() {}

    public static boolean isRaycast() {
        return Boolean.TRUE.equals(RAYCAST.get());
    }

    public static VoxelShape forRaycast(Supplier<VoxelShape> shape) {
        // 嵌套射线沿用外层作用域，仅由最外层清理，异常也不会把标记留给下一次移动。
        if (isRaycast()) return shape.get();
        RAYCAST.set(true);
        try {
            return shape.get();
        } finally {
            RAYCAST.remove();
        }
    }
}
