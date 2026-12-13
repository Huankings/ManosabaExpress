package dev.doctor4t.wathe.api.combat;

import dev.doctor4t.wathe.api.psycho.PsychoModeApi;
import dev.doctor4t.wathe.api.psycho.PsychoModeProfile;
import dev.doctor4t.wathe.api.visibility.TargetVisibilityApi;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheItems;
import dev.doctor4t.wathe.index.WatheSounds;
import dev.doctor4t.wathe.record.GameRecordManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/** 扩展球棒的命中模式与共享客户端表现。 */
public final class BatAttackApi {
    private static final Map<Item, Registration> BATS = new ConcurrentHashMap<>();

    private BatAttackApi() {
    }

    /**
     * 为一个物品注册独立球棒规则。应在通用初始化入口注册，使客户端与服务端使用同一规则。
     * 同一物品的后续注册替换之前的注册；原版球棒与已有疯魔近战可返回 PASS 保留内置行为。
     */
    public static void registerBat(@NotNull Item item, @NotNull ModeResolver modeResolver,
                                   @NotNull CustomHitHandler customHitHandler) {
        BATS.put(Objects.requireNonNull(item),
                new Registration(Objects.requireNonNull(modeResolver), Objects.requireNonNull(customHitHandler)));
    }

    /** 准心、持握姿势、隐藏目标选择和右键蓄力保护使用同一资格判定。 */
    public static boolean isBatWeapon(@NotNull PlayerEntity player, @NotNull ItemStack stack) {
        HitMode mode = resolveMode(BATS.get(stack.getItem()), player, stack);
        return mode == HitMode.PASS ? PsychoModeApi.isMeleeKillWeapon(player, stack) : mode != HitMode.DISABLED;
    }

    /** 以原版蓄力进度展示球棒；明确获准的调试球棒始终显示就绪。 */
    public static float getAttackProgress(@NotNull PlayerEntity player, @NotNull ItemStack stack, float tickDelta) {
        return resolveMode(BATS.get(stack.getItem()), player, stack).isDebug()
                ? GameConstants.BAT_FULL_CHARGE : player.getAttackCooldownProgress(tickDelta);
    }

    /** 球棒左键使用近战碰撞形状；原版已经选中更近的非玩家实体时，仍把点击交回原版。 */
    public static @Nullable EntityHitResult getAttackTarget(@NotNull PlayerEntity player, @Nullable HitResult vanillaTarget) {
        EntityHitResult target = WeaponTargetingApi.getAttackableAlivePlayerTarget(player, player.getEntityInteractionRange());
        if (target != null && vanillaTarget instanceof EntityHitResult vanillaHit
                && !(vanillaHit.getEntity() instanceof PlayerEntity)
                && player.getEyePos().squaredDistanceTo(vanillaHit.getPos()) <= player.getEyePos().squaredDistanceTo(target.getPos())) {
            return null;
        }
        return target;
    }

    /** 准心与真实攻击必须指向同一玩家，避免通过球棒高亮识破伪装。 */
    public static boolean hasVisibleAttackTarget(@NotNull PlayerEntity player, @Nullable HitResult vanillaTarget) {
        return WeaponTargetingApi.isSameEntityTarget(
                WeaponTargetingApi.getVisibleAlivePlayerTarget(player, player.getEntityInteractionRange()),
                getAttackTarget(player, vanillaTarget));
    }

    /**
     * Wathe 的玩家攻击入口。返回 true 表示本次调用已由球棒规则处理。
     * 注册物品被禁止、未蓄满或没有合法目标时不回退为普通原版攻击。
     */
    public static boolean handleAttack(@NotNull PlayerEntity attacker, @NotNull Entity target, @NotNull ItemStack stack) {
        Registration registration = BATS.get(stack.getItem());
        HitMode mode = resolveMode(registration, attacker, stack);
        if (mode == HitMode.PASS) {
            return handleBuiltinAttack(attacker, target, stack);
        }

        // 非玩家目标和原版旁观交互不进入扩展结算；隐藏状态与存活资格在服务端再核验。
        if (mode == HitMode.DISABLED || !(target instanceof PlayerEntity playerTarget)
                || playerTarget == attacker || !GameFunctions.isPlayerAliveAndSurvival(playerTarget)
                || !TargetVisibilityApi.canAttackPlayer(attacker, playerTarget)
                || !passesServerObstruction(attacker, playerTarget)) {
            return true;
        }
        if (!mode.isDebug() && !isFullyCharged(attacker)) {
            return true;
        }
        if (attacker instanceof ServerPlayerEntity serverAttacker && playerTarget instanceof ServerPlayerEntity serverTarget) {
            if (mode == HitMode.CUSTOM || mode == HitMode.DEBUG_CUSTOM) {
                // 自定义效果单独结算，跳过 Wathe 的致死请求以及致死命中回放。
                registration.customHitHandler.onHit(new HitContext(serverAttacker, serverTarget, stack.copy()));
            } else {
                applyLethalHit(serverAttacker, serverTarget, stack, GameConstants.DeathReasons.BAT);
            }
            // 扩展命中从服务端向所有观察者播放标准球棒声音，两端不会各播放一遍。
            playHitSound(attacker, playerTarget, null, WatheSounds.ITEM_BAT_HIT);
        }
        if (!mode.isDebug()) {
            // 直接调用 attack 的扩展也要消费本次蓄力，避免一次满蓄力连续命中。
            attacker.resetLastAttackedTicks();
        }
        return true;
    }

    private static boolean handleBuiltinAttack(PlayerEntity attacker, Entity target, ItemStack stack) {
        PsychoModeProfile profile = PsychoModeApi.getActiveProfile(attacker);
        boolean psychoWeapon = profile != null && profile.isMeleeWeapon(attacker, stack);
        if ((!psychoWeapon && !stack.isOf(WatheItems.BAT))
                || !(target instanceof PlayerEntity playerTarget) || !isFullyCharged(attacker)
                || !TargetVisibilityApi.canAttackPlayer(attacker, playerTarget)) {
            return false;
        }
        if (!passesServerObstruction(attacker, playerTarget)) {
            // 球棒命中被真实遮挡时消费这次攻击入口，不能继续落到普通攻击或其它击杀机制。
            return true;
        }
        // 原版球棒及现有疯魔近战的死因、声音和蓄力行为延续原流程。
        Identifier reason = psychoWeapon ? profile.meleeDeathReason() : GameConstants.DeathReasons.BAT;
        applyLethalHit(attacker, playerTarget, stack, reason);
        playHitSound(attacker, playerTarget, attacker, psychoWeapon ? profile.hitSound() : WatheSounds.ITEM_BAT_HIT);
        return true;
    }

    private static boolean passesServerObstruction(PlayerEntity attacker, PlayerEntity target) {
        // 原版实体攻击包只做粗距离检查。这里补上服务端的近战射程和遮挡复核，覆盖注册球棒和疯魔近战。
        return !(attacker instanceof ServerPlayerEntity)
                || WeaponTargetingApi.hasClearPathToTarget(attacker, target, attacker.getEntityInteractionRange(),
                        WeaponTargetingApi.BlockPolicy.STANDARD);
    }

    private static HitMode resolveMode(@Nullable Registration registration, PlayerEntity player, ItemStack stack) {
        if (registration == null || stack.isEmpty()) {
            return HitMode.PASS;
        }
        HitMode mode = registration.modeResolver.resolve(player, stack);
        if (mode != HitMode.PASS && (player.isSpectator()
                || (mode.isDebug() && !GameFunctions.isPlayerSpectatingOrCreative(player)))) {
            return HitMode.DISABLED;
        }
        return mode;
    }

    private static boolean isFullyCharged(PlayerEntity player) {
        return player.getAttackCooldownProgress(GameConstants.BAT_CHARGE_SAMPLE) >= GameConstants.BAT_FULL_CHARGE;
    }

    private static void applyLethalHit(PlayerEntity attacker, PlayerEntity target, ItemStack stack, Identifier reason) {
        if (attacker instanceof ServerPlayerEntity serverAttacker && target instanceof ServerPlayerEntity serverTarget) {
            GameRecordManager.recordItemHit(serverAttacker, stack, reason, serverTarget, null);
        }
        GameFunctions.killPlayer(target, true, attacker, reason, attacker instanceof ServerPlayerEntity serverAttacker
                ? GameFunctions.createReplayItemData(serverAttacker.getServerWorld(), stack) : null);
    }

    private static void playHitSound(PlayerEntity attacker, PlayerEntity target, @Nullable PlayerEntity source,
                                     @Nullable SoundEvent sound) {
        if (sound != null) {
            attacker.getWorld().playSound(source, target.getX(), target.getEyeY(), target.getZ(), sound,
                    SoundCategory.PLAYERS, GameConstants.BAT_HIT_VOLUME, GameConstants.BAT_HIT_PITCH);
        }
    }

    public enum HitMode {
        /** 回退至 Wathe 原版球棒或当前疯魔 profile。 */
        PASS,
        /** 拒绝所有攻击效果和球棒客户端表现。 */
        DISABLED,
        /** 满蓄力时发起标准 Wathe 球棒致死请求。 */
        LETHAL,
        /** 满蓄力时执行服务端自定义效果。 */
        CUSTOM,
        /** 非存活且允许正常攻击的玩家用来调试标准球棒致死请求，跳过蓄力。 */
        DEBUG_LETHAL,
        /** 非存活调试玩家免蓄力执行自定义命中。仍校验旁观、目标、射程与遮挡，绝不转入标准致死分支。 */
        DEBUG_CUSTOM;

        // 服务端蓄力门槛、蓄力消耗和客户端准心必须共享同一组调试资格。
        private boolean isDebug() {
            return this == DEBUG_LETHAL || this == DEBUG_CUSTOM;
        }
    }

    @FunctionalInterface
    public interface ModeResolver {
        /** 两端都可能调用，只读取职业、已同步组件或其它资格条件。 */
        @NotNull HitMode resolve(@NotNull PlayerEntity player, @NotNull ItemStack stack);
    }

    @FunctionalInterface
    public interface CustomHitHandler {
        /** 只在 CUSTOM 或 DEBUG_CUSTOM 模式于服务端成功命中存活玩家时调用。 */
        void onHit(@NotNull HitContext context);
    }

    /** 自定义命中的服务端数据。stack 是快照，不能用来修改玩家的实际物品。 */
    public record HitContext(@NotNull ServerPlayerEntity attacker, @NotNull ServerPlayerEntity target,
                             @NotNull ItemStack stack) {
    }

    private record Registration(ModeResolver modeResolver, CustomHitHandler customHitHandler) {
    }
}
