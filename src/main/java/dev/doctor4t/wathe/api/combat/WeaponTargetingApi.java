package dev.doctor4t.wathe.api.combat;

import dev.doctor4t.wathe.api.visibility.TargetVisibilityApi;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/**
 * 客户端武器选人和服务端命中几何复核的公共工具。
 *
 * <p>这里把“准心显示目标”和“真实攻击目标”拆成两条明确入口：
 * 准心 / HUD / 名字提示只应使用 TARGET 语义，真实发包 / 命中结算才使用 ATTACK 语义。
 * 这样扩展职业如果让玩家隐藏准心身份，例如伪装成尸体，也不会顺手获得不合理的无敌窗口。</p>
 */
public final class WeaponTargetingApi {
    private static final double DISTANCE_EPSILON = 1.0E-4D;

    /** 有碰撞的非完整方块只在射线切到碰撞形状时拦截。枪械另外忽略树叶标签。 */
    public enum BlockPolicy {
        STANDARD,
        FIREARM
    }

    private WeaponTargetingApi() {
    }

    /**
     * 获取准心显示用的局内存活玩家目标。
     *
     * <p>扩展的准心图标、玩家名提示和“是否高亮为可锁定”反馈应调用这个方法。
     * 它会尊重 {@link TargetVisibilityApi#canTargetPlayer(PlayerEntity, PlayerEntity)}，
     * 因此不会暴露那些只隐藏 TARGET 语义的伪装状态。</p>
     */
    public static @Nullable EntityHitResult getVisibleAlivePlayerTarget(@NotNull PlayerEntity user, double range) {
        return getAlivePlayerTarget(user, range, false);
    }

    /**
     * 获取真实攻击发包用的局内存活玩家目标。
     *
     * <p>扩展武器客户端准备发送 C2S 命中包时应调用这个方法。
     * 服务端仍必须再次校验距离、遮挡、手持物、冷却和 {@link TargetVisibilityApi#canAttackPlayer(PlayerEntity, PlayerEntity)}；
     * 客户端这里只负责避免“准心隐藏”和“真实攻击”共用同一条错误判定。</p>
     */
    public static @Nullable EntityHitResult getAttackableAlivePlayerTarget(@NotNull PlayerEntity user, double range) {
        return getAlivePlayerTarget(user, range, true);
    }

    /**
     * 判断两个目标解析结果是否命中了同一个实体。
     *
     * <p>准心 provider 可以分别解析 VISIBLE 与 ATTACK 目标，再用本方法确认两条语义
     * 最终指向同一实体。这样“客户端看得见但当前规则禁止攻击”的目标不会继续点亮
     * 可命中准心；本方法本身不代替服务端权威校验。</p>
     */
    public static boolean isSameEntityTarget(@Nullable HitResult first, @Nullable HitResult second) {
        return first instanceof EntityHitResult firstEntity
                && second instanceof EntityHitResult secondEntity
                && firstEntity.getEntity().getId() == secondEntity.getEntity().getId();
    }

    /**
     * 按客户端射线相同的几何口径校验实体距离，边界值视为命中。
     *
     * @see #isWithinTargetingRange(Entity, Entity, double, boolean)
     */
    public static boolean isWithinTargetingRange(@NotNull Entity source,
                                                 @NotNull Entity target,
                                                 double range) {
        return isWithinTargetingRange(source, target, range, true);
    }

    /**
     * 按“攻击者眼睛到目标可瞄准碰撞箱最近点”校验距离。
     *
     * <p>武器射线命中目标碰撞箱表面；如果服务端随后改用 {@link Entity#distanceTo(Entity)} 比较两个实体
     * 的位置点，目标中心位于极限距离外时就会出现准心已变化、攻击却被拒绝的假反馈。
     * 这里把目标碰撞箱按 targeting margin 扩张，再取眼睛到盒子的最近点，使客户端准心、
     * C2S 发包与服务端验收共享同一种距离定义。</p>
     *
     * <p>本方法只校验距离，不校验视线、墙体、主手物品、冷却、存活状态或 ATTACK 权限；
     * 包接收器和扩展 handler 仍必须分别完成这些权威检查。</p>
     */
    public static boolean isWithinTargetingRange(@NotNull Entity source,
                                                 @NotNull Entity target,
                                                 double range,
                                                 boolean inclusive) {
        if (!Double.isFinite(range) || range < 0.0D || source.getWorld() != target.getWorld()) {
            return false;
        }

        Vec3d eyePos = source.getEyePos();
        Box targetBox = target.getBoundingBox().expand(target.getTargetingMargin());
        double distanceSquared = eyePos.squaredDistanceTo(closestPoint(targetBox, eyePos));
        double rangeSquared = range * range;
        return inclusive
                ? distanceSquared <= rangeSquared + DISTANCE_EPSILON
                : distanceSquared < rangeSquared;
    }

    /**
     * 解析枪械准心显示用目标。
     *
     * <p>枪械还需要经过 {@link GunShotApi#registerTargetRule} 注册的客户端目标覆写链，
     * 例如假左轮强制 miss、扩展职业修改射线来源等。解析完成后仍用 TARGET 语义做最后兜底，
     * 避免覆写规则意外把被准心隐藏的玩家重新暴露出来。</p>
     */
    public static @Nullable HitResult resolveVisibleGunTarget(@NotNull PlayerEntity user,
                                                              @NotNull ItemStack stack,
                                                              double range) {
        return resolveGunTarget(user, stack, range, false);
    }

    /**
     * 解析枪械真实攻击发包用目标。
     *
     * <p>这条路径同样会经过枪械目标覆写链，但最后使用 ATTACK 语义验收。
     * 因此假左轮等“本次必须 miss”的扩展规则仍然生效，而尸体伪装这类只拒绝 TARGET 的目标
     * 仍可以被正常发包攻击。</p>
     */
    public static @Nullable HitResult resolveAttackableGunTarget(@NotNull PlayerEntity user,
                                                                 @NotNull ItemStack stack,
                                                                 double range) {
        return resolveGunTarget(user, stack, range, true);
    }

    private static @Nullable EntityHitResult getAlivePlayerTarget(@NotNull PlayerEntity user, double range, boolean attack) {
        HitResult hitResult = raycast(user, range, BlockPolicy.STANDARD, entity -> isPlayerCandidate(user, entity, attack));
        return hitResult instanceof EntityHitResult entityHitResult ? entityHitResult : null;
    }

    private static @Nullable HitResult resolveGunTarget(@NotNull PlayerEntity user,
                                                        @NotNull ItemStack stack,
                                                        double range,
                                                        boolean attack) {
        HitResult hit = raycast(user, range, BlockPolicy.FIREARM, entity -> isPlayerCandidate(user, entity, attack));
        // 保留公开覆写链的旧默认值语义：攻击未命中实体用 null，准心仍可读取方块或 MISS。
        HitResult defaultTarget = attack && !(hit instanceof EntityHitResult) ? null : hit;
        var purpose = attack ? GunTargetContext.Purpose.ATTACK : GunTargetContext.Purpose.VISIBLE;
        HitResult resolvedTarget = GunShotApi.resolveTarget(new GunTargetContext(user, stack, range, defaultTarget, purpose));
        if (resolvedTarget instanceof EntityHitResult entityHitResult
                && !canUseEntity(user, entityHitResult.getEntity(), attack)) {
            return null;
        }
        return resolvedTarget;
    }

    /** 使用发起者眼位和朝向搜索扩展目标。predicate 负责实体类型及 TARGET 或 ATTACK 权限。 */
    public static @NotNull HitResult raycast(@NotNull Entity source, double range, @NotNull BlockPolicy policy,
                                             @NotNull Predicate<Entity> predicate) {
        Vec3d start = source.getEyePos();
        Vec3d end = start.add(source.getRotationVec(1.0F).normalize().multiply(range));
        return raycast(source, start, end, policy, predicate);
    }

    /** 自定义起点和方向的武器射线，例如职业的后坐力偏移。返回最近的实体、遮挡面或 MISS。 */
    public static @NotNull HitResult raycast(@NotNull Entity source, @NotNull Vec3d start, @NotNull Vec3d end,
                                             @NotNull BlockPolicy policy, @NotNull Predicate<Entity> predicate) {
        BlockHitResult blockHit = raycastBlockingBlock(source, start, end, policy);
        boolean blocked = blockHit.getType() == HitResult.Type.BLOCK;
        EntityHitResult entityHit = raycastEntities(source, start, blocked ? blockHit.getPos() : end, predicate);
        if (entityHit != null && (!blocked
                || start.squaredDistanceTo(entityHit.getPos()) < start.squaredDistanceTo(blockHit.getPos()))) {
            return entityHit;
        }
        return blockHit;
    }

    /**
     * 仅计算实体交点。需要按方块落点施放的能力可先找候选，再单独计算遮挡面。
     * 普通武器直接调用 raycast，避免漏做遮挡裁剪。ATTACK 的调用者不需要询问 canHit，
     * 因为客户端 canHit 包含 TARGET 伪装规则。
     */
    public static @Nullable EntityHitResult raycastEntities(@NotNull Entity source, @NotNull Vec3d start,
                                                             @NotNull Vec3d end, @NotNull Predicate<Entity> predicate) {
        Box searchBox = new Box(start, end).expand(1.0D);
        double nearestDistanceSquared = start.squaredDistanceTo(end);
        EntityHitResult nearest = null;
        for (Entity entity : source.getWorld().getOtherEntities(source, searchBox, predicate)) {
            Box targetBox = entity.getBoundingBox().expand(entity.getTargetingMargin());
            Vec3d hitPos = targetBox.contains(start) ? start : targetBox.raycast(start, end).orElse(null);
            if (hitPos == null) {
                continue;
            }

            double distanceSquared = start.squaredDistanceTo(hitPos);
            if (nearest == null || distanceSquared < nearestDistanceSquared) {
                nearestDistanceSquared = distanceSquared;
                nearest = new EntityHitResult(entity, hitPos);
            }
        }

        return nearest;
    }

    public static @NotNull BlockHitResult raycastBlockingBlock(@NotNull Entity source, @NotNull Vec3d start,
                                                                @NotNull Vec3d end, @NotNull BlockPolicy policy) {
        return raycastBlockingBlock(source, start, end, policy, state -> false);
    }

    /** 显式的额外跳过条件只供已有职业规则使用，例如迈尔斯屠刀允许穿 Wathe 门。 */
    public static @NotNull BlockHitResult raycastBlockingBlock(@NotNull Entity source, @NotNull Vec3d start,
                                                                @NotNull Vec3d end, @NotNull BlockPolicy policy,
                                                                @NotNull Predicate<BlockState> ignoreBlock) {
        return source.getWorld().raycast(new RaycastContext(start, end, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, source) {
            @Override
            public VoxelShape getBlockShape(BlockState state, BlockView world, BlockPos pos) {
                if ((policy == BlockPolicy.FIREARM && state.isIn(BlockTags.LEAVES)) || ignoreBlock.test(state)) {
                    return VoxelShapes.empty();
                }
                // 调用原上下文保留 Wathe 门的射线作用域。草花本身无碰撞，台阶和栏杆只遮住自己的实体部分。
                return super.getBlockShape(state, world, pos);
            }
        });
    }

    /** 实体 id 包由服务器复核。保留网络延迟下的碰撞箱容错，遮挡测试不依赖收包瞬间的精确视角。 */
    public static boolean hasClearPathToTarget(@NotNull Entity source, @NotNull Entity target, double range,
                                               @NotNull BlockPolicy policy) {
        if (source == target || source.getWorld() != target.getWorld() || !Double.isFinite(range) || range < 0.0D) {
            return false;
        }
        Vec3d eye = source.getEyePos();
        Box box = target.getBoundingBox().expand(target.getTargetingMargin());
        Vec3d aimedPoint = box.raycast(eye, eye.add(source.getRotationVec(1.0F).normalize().multiply(range))).orElse(null);
        if (aimedPoint != null && isClearToPoint(source, eye, aimedPoint, range, policy)) {
            return true;
        }
        return hasClearPathToBox(source, eye, target, box, range, policy);
    }

    /** 与眼位复核使用同样的实形规则，可从爆点检查溅射是否被相邻遮挡隔开。 */
    public static boolean hasClearPathToTarget(@NotNull Entity source, @NotNull Vec3d start, @NotNull Entity target,
                                               double range, @NotNull BlockPolicy policy) {
        return hasClearPathToBox(source, start, target, target.getBoundingBox(), range, policy);
    }

    private static boolean hasClearPathToBox(Entity source, Vec3d start, Entity target, Box box, double range,
                                             BlockPolicy policy) {
        return source != target && source.getWorld() == target.getWorld() && Double.isFinite(range) && range >= 0.0D
                && (isClearToPoint(source, start, closestPoint(box, start), range, policy)
                || isClearToPoint(source, start, target.getEyePos(), range, policy)
                || isClearToPoint(source, start, box.getCenter(), range, policy));
    }

    private static boolean isClearToPoint(Entity source, Vec3d start, Vec3d end, double range, BlockPolicy policy) {
        return start.squaredDistanceTo(end) <= range * range + DISTANCE_EPSILON
                && raycastBlockingBlock(source, start, end, policy).getType() == HitResult.Type.MISS;
    }

    private static Vec3d closestPoint(Box box, Vec3d point) {
        return new Vec3d(MathHelper.clamp(point.x, box.minX, box.maxX),
                MathHelper.clamp(point.y, box.minY, box.maxY), MathHelper.clamp(point.z, box.minZ, box.maxZ));
    }

    private static boolean isPlayerCandidate(PlayerEntity user, Entity entity, boolean attack) {
        return entity instanceof PlayerEntity target && !target.isSpectator()
                && GameFunctions.isPlayerAliveAndSurvival(target)
                && (attack ? TargetVisibilityApi.canAttackPlayer(user, target)
                : target.canHit() && TargetVisibilityApi.canTargetPlayer(user, target));
    }

    private static boolean canUseEntity(@NotNull PlayerEntity user, @NotNull Entity entity, boolean attack) {
        return attack
                ? TargetVisibilityApi.canAttackEntity(user, entity)
                : TargetVisibilityApi.canTargetEntity(user, entity);
    }
}
