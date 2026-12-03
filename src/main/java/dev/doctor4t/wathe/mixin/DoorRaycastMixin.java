package dev.doctor4t.wathe.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.doctor4t.wathe.api.door.DoorCollisionApi;
import dev.doctor4t.wathe.collision.DoorCollisionShapeQueries;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(RaycastContext.class)
abstract class DoorRaycastMixin {
    /** 关门继续遮挡准心、枪击和投喂射线，即使射线发起者能穿门。 */
    @WrapMethod(method = "getBlockShape")
    private VoxelShape wathe$keepDoorShapeForRaycasts(BlockState state, BlockView world, BlockPos pos,
                                                     Operation<VoxelShape> original) {
        if (DoorCollisionApi.getDoorType(state) == null) {
            return original.call(state, world, pos);
        }
        return DoorCollisionShapeQueries.forRaycast(() -> original.call(state, world, pos));
    }
}
