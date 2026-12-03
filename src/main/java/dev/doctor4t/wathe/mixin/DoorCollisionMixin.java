package dev.doctor4t.wathe.mixin;

import dev.doctor4t.wathe.api.door.DoorCollisionApi;
import dev.doctor4t.wathe.collision.DoorCollisionShapeQueries;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.EntityShapeContext;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractBlock.AbstractBlockState.class)
abstract class DoorCollisionMixin {
    @Shadow
    protected abstract BlockState asBlockState();

    /**
     * 原版移动、自动跳跃和 Lithium 的替代扫描器都从这里读带实体上下文的碰撞形状。
     * 挂在原版扫描器会让启用了 Lithium 的玩家在地面移动时仍被关门挡住。
     */
    @Inject(method = "getCollisionShape(Lnet/minecraft/world/BlockView;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/ShapeContext;)Lnet/minecraft/util/shape/VoxelShape;",
            at = @At("HEAD"), cancellable = true)
    private void wathe$resolvePlayerDoorCollision(BlockView world, BlockPos pos, ShapeContext context,
                                                   CallbackInfoReturnable<VoxelShape> callback) {
        if (context instanceof EntityShapeContext entityContext
                && entityContext.getEntity() instanceof PlayerEntity player
                && !DoorCollisionShapeQueries.isRaycast()
                && DoorCollisionApi.canPassThrough(player, asBlockState(), world, pos)) {
            callback.setReturnValue(VoxelShapes.empty());
        }
    }
}
