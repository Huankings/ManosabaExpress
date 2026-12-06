package dev.doctor4t.wathe.api.combat;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.HitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 客户端枪械射线目标上下文。
 *
 * @param user          本地开火玩家
 * @param stack         当前手持枪械
 * @param range         Wathe 或物品给出的默认射线距离
 * @param defaultTarget 默认射线命中的目标；没有命中时为 {@code null}
 * @param purpose       准心预览和真实命中使用各自的实体权限；方块遮挡策略相同
 */
public record GunTargetContext(@NotNull PlayerEntity user,
                               @NotNull ItemStack stack,
                               double range,
                               @Nullable HitResult defaultTarget,
                               @NotNull Purpose purpose) {
    /** 保留旧扩展构造准心上下文的入口。 */
    public GunTargetContext(PlayerEntity user, ItemStack stack, double range, @Nullable HitResult defaultTarget) {
        this(user, stack, range, defaultTarget, Purpose.VISIBLE);
    }

    public enum Purpose {
        VISIBLE,
        ATTACK
    }
}
