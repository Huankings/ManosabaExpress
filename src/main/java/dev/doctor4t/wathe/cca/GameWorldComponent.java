package dev.doctor4t.wathe.cca;

import dev.doctor4t.wathe.api.event.GameEvents;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.api.*;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.game.KillerStartingEconomy;
import dev.doctor4t.wathe.game.MapResetTask;
import dev.doctor4t.wathe.record.GameRecordManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;



public class GameWorldComponent implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
// 1. 变量定义
private int fixedKillerCount = -1;
    // 2. Getter/Setter
public void setFixedKillerCount(int count) { this.fixedKillerCount = count; }
public int getFixedKillerCount() { return this.fixedKillerCount; }

    public static final ComponentKey<GameWorldComponent> KEY = ComponentRegistry.getOrCreate(Wathe.id("game"), GameWorldComponent.class);
    private final World world;

    private boolean lockedToSupporters = false;
    /**
     * 职业分配权重默认开启。
     *
     * <p>它只影响开局时的抽取概率，不会阻止管理员用 forceRole 或调试转职指令手动改身份。
     * 如果服务器想回到完全随机，可以用 /wathe:gameSettings set weights false 或 Harpy 的权重指令关闭。</p>
     */
    private boolean enableWeights = true;
    /**
     * 当前世界各个游戏模式允许自动/手动开局的准备区玩家人数。
     *
     * <p>这里按 game mode id 分开保存，而不是共用一份全局数字：
     * 1. Discovery 可以固定 1 人；
     * 2. Murder 和 Harpy 的 modded murder 可以各自调默认值；
     * 3. Loose Ends 维持 2 人底线；
     * 4. 管理员还能按模式单独覆盖，方便调试。</p>
     *
     * <p>这个 map 只保存“覆盖值”。未覆盖的模式会回退到
     * {@link GameConstants#getDefaultStartPlayerCount(Identifier)}。</p>
     */
    private final HashMap<Identifier, Integer> requiredStartPlayerCounts = new HashMap<>();
    /**
     * 旧版本单值开局人数配置的兼容兜底。
     *
     * <p>读取旧存档时，如果还没有新的按模式配置，就把这份单值作为全局兜底，
     * 避免升级后立刻把老世界的调试人数丢掉。</p>
     */
    private Integer legacyRequiredStartPlayerCount = null;
    /**
     * 心情死亡机制开关。
     * 默认开启；关闭后心情归零不会死亡，同时客户端也不会显示崩溃预警。
     */
    private boolean moodEffectDeathEnabled = true;
    /**
     * 多任务叠加心情扣除倍率开关。
     * 开启后玩家当前有几个任务，就按几个任务的倍数扣除心情；默认关闭以兼容原玩法。
     */
    private boolean moodTaskDrainMultiplierEnabled = GameConstants.DEFAULT_MOOD_TASK_DRAIN_MULTIPLIER_ENABLED;
    /**
     * 是否使用随机事件发放后续心情任务。
     * false 为原有的固定心情阈值模式，true 为首个任务后按 35~55 秒随机事件发放。
     */
    private boolean randomMoodTaskSpawnEnabled = GameConstants.DEFAULT_RANDOM_MOOD_TASK_SPAWN_ENABLED;
    /**
     * 当前世界实际允许的最大心情任务槽位。
     * 最低值由 GameConstants.MIN_CONFIGURED_MOOD_TASK_SLOTS 统一限制，允许高于历史默认的 3 个。
     */
    private int configuredMoodTaskSlots = GameConstants.DEFAULT_CONFIGURED_MOOD_TASK_SLOTS;
    /**
     * 卡死任务自动清理开关。
     * 关闭期间只暂停累计和清理，不清空本局已经积累的计数，重新开启后可以继续累计。
     */
    private boolean stuckMoodTaskCleanupEnabled = GameConstants.DEFAULT_STUCK_TASK_CLEANUP_ENABLED;
    /**
     * 是否允许普通“购买后给予物品”的商品在物品冷却期间继续购买。
     * 即时 ACTION 商品无论该值如何都仍受冷却限制。
     */
    private boolean shopItemCooldownBypassEnabled = GameConstants.DEFAULT_SHOP_ITEM_COOLDOWN_BYPASS_ENABLED;
    /**
     * 中等心情体力惩罚开关。
     *
     * <p>默认关闭。开启后，心情低于 MID 阈值时会使用中等惩罚：
     * 疾跑消耗提高、恢复速度降低，但走路仍然可以恢复体力。
     * 如果低落惩罚关闭，而这个开关开启，则低落心情也会沿用中等惩罚。</p>
     */
    private boolean midMoodStaminaPenaltyEnabled = GameConstants.DEFAULT_MID_MOOD_STAMINA_PENALTY_ENABLED;
    /**
     * 低落心情体力惩罚开关。
     *
     * <p>默认关闭。开启后，心情到达并低于 DEPRESSIVE 阈值时会禁止疾跑，
     * 走路改为消耗体力，静止休息按低速恢复体力。</p>
     */
    private boolean depressiveMoodStaminaPenaltyEnabled = GameConstants.DEFAULT_DEPRESSIVE_MOOD_STAMINA_PENALTY_ENABLED;
    /**
     * 控制“正在进行中的 Wathe 对局”里，存活玩家是否允许跳跃。
     *
     * <p>这里的“存活玩家”沿用 Wathe 现有定义：
     * 只要玩家不是 spectator、也不是 creative，就仍然算局内存活。
     *
     * <p>默认值为 true，
     * 这样切换地图时不需要再手动改源码去放开 jumpKey；
     * 真正想禁跳时，直接用 /wathe:allowjump false 即可动态关闭。
     */
    private boolean allowAlivePlayersJump = true;
    /**
     * 所有局内存活玩家共用的疾跑起跳额外水平速度。
     *
     * <p>这是世界级玩法配置，不属于某个玩家、职业或词条的临时状态。服务端通过指令修改后会
     * 同步到客户端，让双方在 {@code LivingEntity#jump()} 的移动预测中使用完全相同的数值，
     * 避免只在服务端改速度导致玩家落地前持续回弹。</p>
     */
    private float extraSprintJumpSpeed = GameConstants.DEFAULT_EXTRA_SPRINT_JUMP_SPEED;
    /**
     * 控制“正在进行中的 Wathe 对局”里，存活玩家之间是否启用实体碰撞体积。
     *
     * <p>默认值为 true，
     * 也就是保持当前玩法：局内仍然存活的玩家彼此不能直接穿过。
     *
     * <p>关闭后会恢复原版 {@code Entity#collidesWith} 的返回结果，
     * 不再由 Wathe 强制把玩家当作“实体墙”来阻挡彼此。
     */
    private boolean alivePlayersCollisionEnabled = true;
    /**
     * 开局后多久才恢复存活玩家之间的碰撞体积，单位：秒。
     *
     * <p>这个值只在“碰撞体积开关已经开启”时生效。
     * 例如设为 30，就表示本局真正进入 ACTIVE 后的前 30 秒内不强制启用玩家碰撞。
     * 设为 0 则表示开局就直接开始碰撞。
     */
    private int alivePlayersCollisionStartDelaySeconds = 30;
    /**
     * 记录本局真正进入 ACTIVE 状态时的世界时间（tick）。
     *
     * <p>碰撞保护期不是按指令执行时刻算，而是按“本局真正开局的世界时间”算。
     * 这样即使开局前后改了别的时间相关设置，也不会影响这段免碰撞窗口。
     */
    private long alivePlayersCollisionRoundStartTick = -1L;

    public void setWeightsEnabled(boolean enabled) {
        /* 权重状态已经迁移到全局 scoreboard；保留本字段只为旧存档/旧调用兼容。 */
        this.enableWeights = enabled;
        ScoreboardRoleSelectorComponent.KEY.get(this.world.getScoreboard()).setWeightsEnabled(enabled);
    }

    public boolean areWeightsEnabled() {
        return ScoreboardRoleSelectorComponent.KEY.get(this.world.getScoreboard()).areWeightsEnabled();
    }

    /**
     * 返回当前激活模式对应的开局人数配置。
     *
     * <p>如果玩家还没切出当前模式，或者需要做兼容旧接口的查询，
     * 就会直接看当前世界的 gameMode 作为 key。</p>
     */
    public int getRequiredStartPlayerCountSetting() {
        return getRequiredStartPlayerCountSetting(this.gameMode == null ? null : this.gameMode.identifier);
    }

    /**
     * 返回指定模式的开局人数配置。
     *
     * <p>优先读取模式覆盖值；如果没有覆盖，则回退到旧版单值兜底；
     * 再没有就使用 {@link GameConstants#getDefaultStartPlayerCount(Identifier)}。</p>
     */
    public int getRequiredStartPlayerCountSetting(@Nullable Identifier gameModeId) {
        if (gameModeId != null) {
            Integer count = this.requiredStartPlayerCounts.get(gameModeId);
            if (count != null) {
                return count;
            }
        }
        if (this.legacyRequiredStartPlayerCount != null) {
            return this.legacyRequiredStartPlayerCount;
        }
        return GameConstants.getDefaultStartPlayerCount(gameModeId);
    }

    /**
     * 修改当前激活模式的开局人数配置。
     *
     * <p>这个重载保留给旧调用点使用，行为等同于
     * {@link #setRequiredStartPlayerCountSetting(Identifier, int)} 作用到当前 gameMode。</p>
     */
    public void setRequiredStartPlayerCountSetting(int requiredStartPlayerCount) {
        setRequiredStartPlayerCountSetting(this.gameMode == null ? null : this.gameMode.identifier, requiredStartPlayerCount);
    }

    /**
     * 修改指定模式的开局人数配置。
     *
     * <p>最小值限制为 1，避免配置成 0 后准备区没人也能触发开局；
     * 修改后立即同步，保证 LobbyPlayersRenderer 下一帧就能显示新人数。</p>
     */
    public void setRequiredStartPlayerCountSetting(@Nullable Identifier gameModeId, int requiredStartPlayerCount) {
        if (gameModeId == null) {
            this.legacyRequiredStartPlayerCount = Math.max(1, requiredStartPlayerCount);
        } else {
            this.requiredStartPlayerCounts.put(gameModeId, Math.max(1, requiredStartPlayerCount));
        }
        this.sync();
    }

    /**
     * 返回所有已保存的模式开局人数覆盖值。
     *
     * <p>这个副本只用于指令列表展示，外部不要直接改它。</p>
     */
    public Map<Identifier, Integer> getRequiredStartPlayerCountSettings() {
        return Collections.unmodifiableMap(this.requiredStartPlayerCounts);
    }

    public boolean isMoodEffectDeathEnabled() {
        return moodEffectDeathEnabled;
    }

    /**
     * 动态切换心情死亡机制。
     * 该值会立刻同步到客户端，方便游戏中直接调试。
     */
    public void setMoodEffectDeathEnabled(boolean moodEffectDeathEnabled) {
        this.moodEffectDeathEnabled = moodEffectDeathEnabled;
        this.sync();
    }

    public boolean isMoodTaskDrainMultiplierEnabled() {
        return this.moodTaskDrainMultiplierEnabled;
    }

    /** 修改多任务心情扣除倍率开关，并立即同步到所有客户端。 */
    public void setMoodTaskDrainMultiplierEnabled(boolean enabled) {
        this.moodTaskDrainMultiplierEnabled = enabled;
        this.sync();
    }

    public boolean isRandomMoodTaskSpawnEnabled() {
        return this.randomMoodTaskSpawnEnabled;
    }

    /** 修改任务发放模式，并立即同步；已有任务不会因为切换模式被删除。 */
    public void setRandomMoodTaskSpawnEnabled(boolean enabled) {
        this.randomMoodTaskSpawnEnabled = enabled;
        this.sync();
    }

    public int getConfiguredMoodTaskSlots() {
        return this.configuredMoodTaskSlots;
    }

    /**
     * 修改当前世界的最大任务槽位。
     *
     * <p>槽位降低时必须立刻收缩所有玩家已经存在的超额任务，避免新的上限只影响后续发放，
     * 却让当前任务数量暂时突破设置。收缩只做“删除任务”语义，不奖励心情、不写完成回放。</p>
     */
    public void setConfiguredMoodTaskSlots(int slots) {
        int sanitizedSlots = Math.max(GameConstants.MIN_CONFIGURED_MOOD_TASK_SLOTS, slots);
        this.configuredMoodTaskSlots = sanitizedSlots;
        for (PlayerEntity player : this.world.getPlayers()) {
            PlayerMoodComponent.KEY.get(player).trimActiveTasksToLimit(sanitizedSlots);
        }
        this.sync();
    }

    public boolean isStuckMoodTaskCleanupEnabled() {
        return this.stuckMoodTaskCleanupEnabled;
    }

    /** 修改卡死任务清理开关；关闭时保留已累计的计数。 */
    public void setStuckMoodTaskCleanupEnabled(boolean enabled) {
        this.stuckMoodTaskCleanupEnabled = enabled;
        this.sync();
    }

    public boolean isShopItemCooldownBypassEnabled() {
        return shopItemCooldownBypassEnabled;
    }

    /** 修改后立即同步，并随当前世界保存，方便管理员只对目标地图开启调试。 */
    public void setShopItemCooldownBypassEnabled(boolean enabled) {
        this.shopItemCooldownBypassEnabled = enabled;
        this.sync();
    }

    public boolean isMidMoodStaminaPenaltyEnabled() {
        return midMoodStaminaPenaltyEnabled;
    }

    public void setMidMoodStaminaPenaltyEnabled(boolean midMoodStaminaPenaltyEnabled) {
        this.midMoodStaminaPenaltyEnabled = midMoodStaminaPenaltyEnabled;
        this.sync();
    }

    public boolean isDepressiveMoodStaminaPenaltyEnabled() {
        return depressiveMoodStaminaPenaltyEnabled;
    }

    public void setDepressiveMoodStaminaPenaltyEnabled(boolean depressiveMoodStaminaPenaltyEnabled) {
        this.depressiveMoodStaminaPenaltyEnabled = depressiveMoodStaminaPenaltyEnabled;
        this.sync();
    }

    /**
     * 返回“局内存活玩家是否允许跳跃”的当前配置。
     *
     * <p>该值只应在“对局正在运行中”时参与客户端按键限制判断；
     * 非对局状态下不应借此限制玩家在大厅、切图或调试时的正常跳跃。
     */
    public boolean isAlivePlayerJumpAllowed() {
        return allowAlivePlayersJump;
    }

    /**
     * 动态切换“局内存活玩家是否允许跳跃”。
     *
     * <p>因为客户端跳跃拦截逻辑要实时读取这个值，
     * 所以每次修改后都立刻同步，确保正在游戏中的玩家马上生效。
     */
    public void setAlivePlayerJumpAllowed(boolean allowAlivePlayersJump) {
        this.allowAlivePlayersJump = allowAlivePlayersJump;
        this.sync();
    }

    /**
     * 返回当前世界对所有局内存活玩家统一使用的疾跑起跳额外水平速度。
     */
    public float getExtraSprintJumpSpeed() {
        return extraSprintJumpSpeed;
    }

    /**
     * 修改全局疾跑起跳额外水平速度，并立即同步到所有客户端。
     *
     * <p>负数、NaN 和无穷值都没有有效玩法语义，因此统一回退到默认值。指令本身也限制了最小值为 0，
     * 这里的校验用于保护未来 API 调用、旧存档或其它代码直接调用 setter 的情况。</p>
     */
    public void setExtraSprintJumpSpeed(float extraSprintJumpSpeed) {
        this.extraSprintJumpSpeed = Float.isFinite(extraSprintJumpSpeed) && extraSprintJumpSpeed >= 0.0F
                ? extraSprintJumpSpeed
                : GameConstants.DEFAULT_EXTRA_SPRINT_JUMP_SPEED;
        this.sync();
    }

    /**
     * 返回“局内存活玩家是否启用碰撞体积”的当前配置。
     *
     * <p>该值只用于 Wathe 额外注入的玩家碰撞逻辑；
     * 当它为 false 时，系统会退回原版实体碰撞判断，而不是继续强制拦住玩家。
     */
    public boolean isAlivePlayerCollisionEnabled() {
        return alivePlayersCollisionEnabled;
    }

    /**
     * 动态切换“局内存活玩家是否启用碰撞体积”。
     *
     * <p>由于碰撞判断在服务端与客户端都会参与移动/预测，
     * 所以这里和跳跃开关一样，修改后要立即同步，确保当前在线玩家立刻生效。
     */
    public void setAlivePlayerCollisionEnabled(boolean alivePlayersCollisionEnabled) {
        this.alivePlayersCollisionEnabled = alivePlayersCollisionEnabled;
        this.sync();
    }

    /**
     * 返回“开局无碰撞”的持续秒数。
     *
     * <p>这个值只影响开局保护期，不会改变对局中后段的碰撞逻辑。
     */
    public int getAlivePlayersCollisionStartDelaySeconds() {
        return alivePlayersCollisionStartDelaySeconds;
    }

    /**
     * 动态修改“开局无碰撞”的持续秒数。
     *
     * <p>只要碰撞体积开关处于开启状态，这个值就会立刻参与后续碰撞判断；
     * 设为 0 则表示取消开局免碰撞窗口。
     */
    public void setAlivePlayersCollisionStartDelaySeconds(int alivePlayersCollisionStartDelaySeconds) {
        this.alivePlayersCollisionStartDelaySeconds = Math.max(0, alivePlayersCollisionStartDelaySeconds);
        this.sync();
    }

    /**
     * 记录本局真正进入 ACTIVE 的世界 tick。
     *
     * <p>这个值由开局流程写入，供“开局无碰撞秒数”计算使用。
     * 它是运行时标记，不需要单独暴露给命令。
     */
    public void markAlivePlayersCollisionRoundStart(long worldTime) {
        this.alivePlayersCollisionRoundStartTick = worldTime;
    }

    /**
     * 清理本局开局 tick 标记。
     *
     * <p>对局结束后把旧局起点清掉，避免下一局误读到上一次的起始时间。
     */
    public void clearAlivePlayersCollisionRoundStart() {
        this.alivePlayersCollisionRoundStartTick = -1L;
    }

    /**
     * 判断当前是否仍处于“开局无碰撞”保护期。
     *
     * <p>这里会同时检查三个条件：
     * 1. 对局是否真的已经进入 ACTIVE；
     * 2. 玩家碰撞体积开关是否开启；
     * 3. 从本局开局到现在是否还没超过配置的秒数。
     */
    public boolean isAlivePlayerCollisionStartDelayActive() {
        if (this.gameStatus != GameStatus.ACTIVE) {
            return false;
        }
        if (!this.alivePlayersCollisionEnabled) {
            return false;
        }
        if (this.alivePlayersCollisionStartDelaySeconds <= 0) {
            return false;
        }
        if (this.alivePlayersCollisionRoundStartTick < 0) {
            return false;
        }

        long elapsedTicks = Math.max(0L, this.world.getTime() - this.alivePlayersCollisionRoundStartTick);
        long startDelayTicks = this.alivePlayersCollisionStartDelaySeconds * 20L;
        return elapsedTicks < startDelayTicks;
    }

    public enum GameStatus {
        INACTIVE, STARTING, ACTIVE, STOPPING
    }

    private GameMode gameMode = WatheGameModes.MURDER;
    private MapEffect mapEffect = WatheMapEffects.GENERIC;

    private boolean bound = true;

    private GameStatus gameStatus = GameStatus.INACTIVE;
    private int fade = 0;

    private final HashMap<UUID, Role> roles = new HashMap<>();
    private final HashMap<Integer, RoomData> rooms = new HashMap<>();

    /**
     * 当前对局的房间分配数据。
     *
     * <p>地图 JSON 可以声明任意数量的房间；这里把玩家 UUID 记录到对应房间里，
     * 供扩展职业、信件或后续调试指令查询“这个玩家被分到了哪个房间”。</p>
     */
    public static class RoomData {
        private final int index;
        private final String name;
        private final List<UUID> players = new ArrayList<>();

        public RoomData(int index, String name) {
            this.index = index;
            this.name = name;
        }

        public int getIndex() {
            return index;
        }

        public String getName() {
            return name;
        }

        public List<UUID> getPlayers() {
            return players;
        }

        public void addPlayer(UUID player) {
            if (!players.contains(player)) {
                players.add(player);
            }
        }

        public boolean hasPlayer(UUID player) {
            return players.contains(player);
        }
    }

    private int ticksUntilNextResetAttempt = -1;

    /**
     * 控制新开局时是否启用渐进式地图重置。
     * 为 false 时仍走原版的一次性重置逻辑。
     */
    private boolean gradualResetEnabled = true;

    /**
     * 控制渐进式地图重置是否先扫描模板区与游玩区，并且只恢复存在差异的位置。
     *
     * <p>这是渐进式重置的子开关：只有 {@link #gradualResetEnabled} 同时开启时才会生效。
     * 默认开启，让大地图在绝大多数方块没有变化时跳过昂贵的方块写入、邻居更新和客户端同步。</p>
     */
    private boolean differentialResetEnabled = true;

    /**
     * 当前正在运行的渐进式重置任务。
     * 该字段只在运行期使用，不写入 NBT。
     */
    private @Nullable MapResetTask activeResetTask = null;

    /**
     * 记录下一次 {@link dev.doctor4t.wathe.game.GameFunctions#initializeGame(ServerWorld)}
     * 是否需要跳过原版的一次性排队重置。
     * 这样即使在准备开局期间切换了开关，也不会导致地图被重复重置。
     */
    private boolean skipQueuedMapResetOnce = false;

    /**
     * 仅用于运行时检测“旁观 -> 存活模式”的切换。
     * 不写入 NBT，专门服务于调试时自动回满心情的需求。
     */
    private final HashMap<UUID, Boolean> lastAliveAndSurvivalStates = new HashMap<>();

    private int psychosActive = 0;

    private UUID looseEndWinner;

    /**
     * 世界组件不再每秒无条件广播完整 NBT。
     * 职业表等少数仍可由旧扩展直接改动的运行态先标脏，在本 tick 末尾合并成一次同步。
     */
    private boolean networkDirty = false;

    private float backfireChance = 0f;

    private int killerDividend = GameConstants.DEFAULT_KILLER_DIVIDEND;
    private int vigilanteDividend = 5;
    private int killerStartMoneyPerRemainderPlayer = GameConstants.DEFAULT_KILLER_START_MONEY_PER_REMAINDER_PLAYER;

    /** 只供服务端调试下一场适用模式；null 表示按实际人数取余，不写入 NBT 或同步到客户端。 */
    private @Nullable Integer killerStartingRemainderOverride;

    public GameWorldComponent(World world) {
        this.world = world;
    }

    public void sync() {
        GameWorldComponent.KEY.sync(this.world);
        this.networkDirty = false;
    }

    private void markNetworkDirty() {
        if (!this.world.isClient()) {
            this.networkDirty = true;
        }
    }

    public boolean isBound() {
        return bound;
    }

    public void setBound(boolean bound) {
        this.bound = bound;
        this.sync();
    }

    public int getFade() {
        return fade;
    }

    public void setFade(int fade) {
        this.fade = MathHelper.clamp(fade, 0, GameConstants.FADE_TIME + GameConstants.FADE_PAUSE);
    }

    public void setGameStatus(GameStatus gameStatus) {
        this.gameStatus = gameStatus;
        this.sync();
    }

    public GameStatus getGameStatus() {
        return gameStatus;
    }

    public boolean isRunning() {
        return this.gameStatus == GameStatus.ACTIVE || this.gameStatus == GameStatus.STOPPING;
    }

    public void addRole(PlayerEntity player, Role role) {
        this.addRole(player.getUuid(), role);
    }

    public void addRole(UUID player, Role role) {
        Role oldRole = this.roles.put(player, role);

        if (oldRole != role) {
            this.markNetworkDirty();
        }

        /*
         * 对局已经开始时，角色变化要实时记录下来。
         * 这样后续像 noellesroles 的换职、叛变、中立转杀手等流程，
         * 只要最终仍然走本体的角色映射，就会自动留下新旧职业记录。
         */
        if (this.world instanceof ServerWorld serverWorld && this.isRunning() && oldRole != role) {
            GameRecordManager.recordRoleChange(serverWorld, player, oldRole, role);
            GameEvents.ON_ASSIGNED_ROLE_CHANGED.invoker().onAssignedRoleChanged(serverWorld, player, oldRole, role);
        }
    }

    public void resetRole(Role role) {
        boolean changed = roles.entrySet().removeIf(entry -> entry.getValue() == role);
        if (changed) {
            this.markNetworkDirty();
        }
    }

    public void setRoles(List<UUID> players, Role role) {
        resetRole(role);

        for (UUID player : players) {
            addRole(player, role);
        }
    }

    public HashMap<UUID, Role> getRoles() {
        return roles;
    }

    public Role getRole(PlayerEntity player) {
        return getRole(player.getUuid());
    }

    public @Nullable Role getRole(UUID uuid) {
        return dev.doctor4t.wathe.api.PlayerParticipationApi.effectiveRole(this.world, uuid, getAssignedRole(uuid));
    }

    /** 原始身份供结算与记录使用，不受局内权限覆盖影响。 */
    public @Nullable Role getAssignedRole(UUID uuid) {
        return roles.get(uuid);
    }

    public List<UUID> getAllKillerTeamPlayers() {
        List<UUID> ret = new ArrayList<>();
        roles.forEach((uuid, playerRole) -> {
            if (playerRole.canUseKiller()) {
                ret.add(uuid);
            }
        });

        return ret;
    }
    public List<UUID> getAllWithRole(Role role) {
        List<UUID> ret = new ArrayList<>();
        roles.forEach((uuid, playerRole) -> {
            if (getRole(uuid) == role) {
                ret.add(uuid);
            }
        });

        return ret;
    }

    public boolean isRole(@NotNull PlayerEntity player, Role role) {
        return isRole(player.getUuid(), role);
    }

    public boolean isRole(@NotNull UUID uuid, Role role) {
        return getRole(uuid) == role;
    }

    public boolean canUseKillerFeatures(@NotNull PlayerEntity player) {
        return getRole(player) != null && getRole(player).canUseKiller();
    }
    public boolean isInnocent(@NotNull PlayerEntity player) {
        return getRole(player) != null && getRole(player).isInnocent();
    }

    /**
     * 判断玩家当前是否属于指定阵营。
     *
     * <p>后续像结算页、欢迎文本、扩展职业联动左轮冷却这类逻辑，
     * 都应该优先走阵营判断，而不是继续混用 {@code isInnocent()} /
     * {@code canUseKiller()} / “是否等于原版职业对象” 这些旧语义。</p>
     */
    public boolean isFaction(@NotNull PlayerEntity player, @NotNull Faction faction) {
        Role role = getRole(player);
        return role != null && role.getFaction() == faction;
    }

    /**
     * 统计当前对局内某个阵营的玩家数量。
     *
     * <p>这里统计的是“当前被映射到该阵营的角色数”，
     * 适合扩展模组在开局分配阶段按阵营位数做额外限制。</p>
     */
    public int getFactionPlayerCount(@NotNull Faction faction) {
        int count = 0;
        for (Role role : this.roles.values()) {
            if (role != null && role.getFaction() == faction) {
                count++;
            }
        }
        return count;
    }

    public void clearRoleMap() {
        this.roles.clear();
        this.rooms.clear();
        this.markNetworkDirty();
        setPsychosActive(0);
    }

    public RoomData getOrCreateRoom(int roomIndex, String roomName) {
        return this.rooms.computeIfAbsent(roomIndex, index -> new RoomData(index, roomName));
    }

    public void addPlayerToRoom(int roomIndex, String roomName, PlayerEntity player) {
        addPlayerToRoom(roomIndex, roomName, player.getUuid());
    }

    public void addPlayerToRoom(int roomIndex, String roomName, UUID playerUuid) {
        RoomData room = getOrCreateRoom(roomIndex, roomName);
        room.addPlayer(playerUuid);
        this.sync();
    }

    @Nullable
    public RoomData getRoom(int roomIndex) {
        return this.rooms.get(roomIndex);
    }

    public HashMap<Integer, RoomData> getRooms() {
        return this.rooms;
    }

    @Nullable
    public RoomData getPlayerRoom(PlayerEntity player) {
        return getPlayerRoom(player.getUuid());
    }

    @Nullable
    public RoomData getPlayerRoom(UUID playerUuid) {
        for (RoomData room : this.rooms.values()) {
            if (room.hasPlayer(playerUuid)) {
                return room;
            }
        }
        return null;
    }

    public int getPlayerRoomIndex(UUID playerUuid) {
        RoomData room = getPlayerRoom(playerUuid);
        return room != null ? room.getIndex() : -1;
    }

    public void clearRooms() {
        this.rooms.clear();
        this.sync();
    }

    public void queueMapReset() {
        ticksUntilNextResetAttempt = 10;
    }

    /**
     * 返回新开局是否使用渐进式地图重置流程。
     */
    public boolean isGradualResetEnabled() {
        return gradualResetEnabled;
    }

    /**
     * 更新渐进式重置开关。
     * 新值只影响后续开局，不会取消已经在运行中的渐进式重置任务。
     */
    public void setGradualResetEnabled(boolean gradualResetEnabled) {
        this.gradualResetEnabled = gradualResetEnabled;
        this.sync();
    }

    /**
     * 返回渐进式地图重置是否使用“先比较、后只恢复差异”的优化模式。
     */
    public boolean isDifferentialResetEnabled() {
        return differentialResetEnabled;
    }

    /**
     * 更新差异重置开关。
     * 新值只影响后续创建的重置任务，不会改变已经运行到一半的扫描或恢复流程。
     */
    public void setDifferentialResetEnabled(boolean differentialResetEnabled) {
        this.differentialResetEnabled = differentialResetEnabled;
        this.sync();
    }

    /**
     * 返回当前是否有渐进式重置任务正在执行。
     */
    public boolean isGradualResetInProgress() {
        return activeResetTask != null && !activeResetTask.isFinished();
    }

    /**
     * 启动一个新的渐进式重置任务。
     * 调用方负责提前构造好带完成回调的任务对象。
     */
    public void startGradualReset(MapResetTask task) {
        this.activeResetTask = task;
    }

    /**
     * 取消当前正在执行的渐进式重置任务。
     * 用于开局流程在重置完成前被中断的情况。
     */
    public void cancelGradualReset() {
        this.activeResetTask = null;
        this.skipQueuedMapResetOnce = false;
    }

    /**
     * 标记下一次初始化时跳过一次原版排队重置。
     * 该标记会在渐进式重置完成、即将进入 STARTING 前被设置。
     */
    public void setSkipQueuedMapResetOnce(boolean skipQueuedMapResetOnce) {
        this.skipQueuedMapResetOnce = skipQueuedMapResetOnce;
    }

    /**
     * 读取并消费“跳过下一次排队重置”的标记。
     *
     * @return 如果接下来的初始化应该跳过一次 {@link #queueMapReset()} 则返回 {@code true}
     */
    public boolean consumeSkipQueuedMapResetOnce() {
        boolean shouldSkip = this.skipQueuedMapResetOnce;
        this.skipQueuedMapResetOnce = false;
        return shouldSkip;
    }

    public int getPsychosActive() {
        return psychosActive;
    }

    public boolean isPsychoActive() {
        return psychosActive > 0;
    }

    public void setPsychosActive(int psychosActive) {
        this.psychosActive = Math.max(0, psychosActive);
        this.sync();
    }

    public GameMode getGameMode() {
        return gameMode;
    }

    public void setGameMode(GameMode gameMode) {
        this.gameMode = gameMode;
        this.sync();
    }

    public MapEffect getMapEffect() {
        return mapEffect;
    }

    public void setMapEffect(MapEffect mapEffect) {
        this.mapEffect = mapEffect;
        this.sync();
    }

    public UUID getLooseEndWinner() {
        return this.looseEndWinner;
    }

    public void setLooseEndWinner(UUID looseEndWinner) {
        this.looseEndWinner = looseEndWinner;
        this.sync();
    }

    public boolean isLockedToSupporters() {
        //return lockedToSupporters;
        return false;
    }

    public void setLockedToSupporters(boolean lockedToSupporters) {
        //this.lockedToSupporters = lockedToSupporters;
        this.lockedToSupporters = false;
    }

    public float getBackfireChance() {
        return backfireChance;
    }

    public void setBackfireChance(float backfireChance) {
        this.backfireChance = backfireChance;
        this.sync();
    }

    public int getKillerDividend() {
        return killerDividend;
    }

    public void setKillerDividend(int killerDividend) {
        this.updateKillerDividend(killerDividend);
        this.sync();
    }

    /** 存档加载与指令共用分母校验；直接更新字段，避免读入客户端同步包时再次调用 sync。 */
    private void updateKillerDividend(int dividend) {
        this.killerDividend = dividend > 0 ? dividend : GameConstants.DEFAULT_KILLER_DIVIDEND;
        if (this.killerStartingRemainderOverride != null && this.killerStartingRemainderOverride >= this.killerDividend) {
            this.killerStartingRemainderOverride = null;
        }
    }

    /** 单价属于世界设置；只在服务端计算开局补贴，不需要为这条指令单独广播完整世界组件。 */
    public void setKillerStartMoneyPerRemainderPlayer(int coins) {
        this.killerStartMoneyPerRemainderPlayer = Math.max(0, coins);
    }

    public @Nullable Integer getKillerStartingRemainderOverride() {
        return this.killerStartingRemainderOverride;
    }

    /** 只允许自然余数的合法范围，避免覆盖值等价于跨入下一个杀手人数档。 */
    public boolean setKillerStartingRemainderOverride(@Nullable Integer remainder) {
        if (remainder != null && (remainder < 0 || remainder >= this.killerDividend)) {
            return false;
        }
        this.killerStartingRemainderOverride = remainder;
        return true;
    }

    /** 查询和开局都取一份计算快照；查询本身不会消费下一局的余数覆盖。 */
    public KillerStartingEconomy previewKillerStartingEconomy(int playerCount) {
        return new KillerStartingEconomy(playerCount, this.killerDividend,
                this.killerStartMoneyPerRemainderPlayer, this.killerStartingRemainderOverride);
    }

    public int getVigilanteDividend() {
        return vigilanteDividend;
    }

    public void setVigilanteDividend(int vigilanteDividend) {
        this.vigilanteDividend = vigilanteDividend;
        this.sync();
    }

    @Override
    public void readFromNbt(@NotNull NbtCompound nbtCompound, RegistryWrapper.WrapperLookup wrapperLookup) {


// 3. NBT 读取 (readFromNbt)
this.fixedKillerCount = nbtCompound.contains("FixedKillerCount") ? nbtCompound.getInt("FixedKillerCount") : -1;


        this.lockedToSupporters = false;
        this.enableWeights = !nbtCompound.contains("EnableWeights") || nbtCompound.getBoolean("EnableWeights");
        this.requiredStartPlayerCounts.clear();
        this.legacyRequiredStartPlayerCount = null;
        if (nbtCompound.contains("RequiredStartPlayerCounts")) {
            NbtList startCounts = nbtCompound.getList("RequiredStartPlayerCounts", NbtElement.COMPOUND_TYPE);
            for (NbtElement element : startCounts) {
                if (!(element instanceof NbtCompound startCountNbt)) {
                    continue;
                }
                if (!startCountNbt.contains("id") || !startCountNbt.contains("count")) {
                    continue;
                }
                Identifier modeId = Identifier.tryParse(startCountNbt.getString("id"));
                if (modeId == null) {
                    continue;
                }
                this.requiredStartPlayerCounts.put(modeId, Math.max(1, startCountNbt.getInt("count")));
            }
        } else if (nbtCompound.contains("RequiredStartPlayerCount")) {
            // 旧版单值配置兼容：只有当新按模式配置不存在时，才把旧值当成全局兜底。
            this.legacyRequiredStartPlayerCount = Math.max(1, nbtCompound.getInt("RequiredStartPlayerCount"));
        }
        this.moodEffectDeathEnabled = !nbtCompound.contains("MoodEffectDeathEnabled") || nbtCompound.getBoolean("MoodEffectDeathEnabled");
        this.moodTaskDrainMultiplierEnabled = nbtCompound.contains("MoodTaskDrainMultiplierEnabled")
                ? nbtCompound.getBoolean("MoodTaskDrainMultiplierEnabled")
                : GameConstants.DEFAULT_MOOD_TASK_DRAIN_MULTIPLIER_ENABLED;
        this.randomMoodTaskSpawnEnabled = nbtCompound.contains("RandomMoodTaskSpawnEnabled")
                && nbtCompound.getBoolean("RandomMoodTaskSpawnEnabled");
        this.configuredMoodTaskSlots = nbtCompound.contains("ConfiguredMoodTaskSlots")
                ? Math.max(GameConstants.MIN_CONFIGURED_MOOD_TASK_SLOTS, nbtCompound.getInt("ConfiguredMoodTaskSlots"))
                : GameConstants.DEFAULT_CONFIGURED_MOOD_TASK_SLOTS;
        this.stuckMoodTaskCleanupEnabled = nbtCompound.contains("StuckMoodTaskCleanupEnabled")
                ? nbtCompound.getBoolean("StuckMoodTaskCleanupEnabled")
                : GameConstants.DEFAULT_STUCK_TASK_CLEANUP_ENABLED;
        this.shopItemCooldownBypassEnabled = nbtCompound.contains("ShopItemCooldownBypassEnabled")
                && nbtCompound.getBoolean("ShopItemCooldownBypassEnabled");
        this.midMoodStaminaPenaltyEnabled = nbtCompound.contains("MidMoodStaminaPenaltyEnabled")
                ? nbtCompound.getBoolean("MidMoodStaminaPenaltyEnabled")
                : GameConstants.DEFAULT_MID_MOOD_STAMINA_PENALTY_ENABLED;
        this.depressiveMoodStaminaPenaltyEnabled = nbtCompound.contains("DepressiveMoodStaminaPenaltyEnabled")
                ? nbtCompound.getBoolean("DepressiveMoodStaminaPenaltyEnabled")
                : GameConstants.DEFAULT_DEPRESSIVE_MOOD_STAMINA_PENALTY_ENABLED;
        this.allowAlivePlayersJump = !nbtCompound.contains("AllowAlivePlayersJump") || nbtCompound.getBoolean("AllowAlivePlayersJump");
        float savedExtraSprintJumpSpeed = nbtCompound.contains("ExtraSprintJumpSpeed")
                ? nbtCompound.getFloat("ExtraSprintJumpSpeed")
                : GameConstants.DEFAULT_EXTRA_SPRINT_JUMP_SPEED;
        /*
         * 世界存档和 CCA 网络同步共用这一条读取路径，所以这里也必须防御非法浮点数。
         * 不能在 readFromNbt 中调用 setter，否则客户端接收同步包时会再次触发 sync，形成无意义的回传。
         */
        this.extraSprintJumpSpeed = Float.isFinite(savedExtraSprintJumpSpeed) && savedExtraSprintJumpSpeed >= 0.0F
                ? savedExtraSprintJumpSpeed
                : GameConstants.DEFAULT_EXTRA_SPRINT_JUMP_SPEED;
        this.alivePlayersCollisionEnabled = !nbtCompound.contains("AlivePlayersCollisionEnabled") || nbtCompound.getBoolean("AlivePlayersCollisionEnabled");
        this.alivePlayersCollisionStartDelaySeconds = nbtCompound.contains("AlivePlayersCollisionStartDelaySeconds") ? Math.max(0, nbtCompound.getInt("AlivePlayersCollisionStartDelaySeconds")) : 30;

        this.gameMode = WatheGameModes.GAME_MODES.get(Identifier.of(nbtCompound.getString("GameMode")));
        this.mapEffect = WatheMapEffects.MAP_EFFECTS.get(Identifier.of(nbtCompound.getString("MapEffect")));
        this.gameStatus = GameStatus.valueOf(nbtCompound.getString("GameStatus"));
        if (nbtCompound.contains("AlivePlayersCollisionRoundStartTick")) {
            this.alivePlayersCollisionRoundStartTick = nbtCompound.getLong("AlivePlayersCollisionRoundStartTick");
        } else if (this.gameStatus == GameStatus.ACTIVE) {
            /*
             * 老存档升级时可能还没有这个字段。
             * 如果当前世界本来就处于 ACTIVE，就把“当前时间”当作新的起点，
             * 这样至少不会把旧局的碰撞保护期错误地延长到下一局。
             */
            this.alivePlayersCollisionRoundStartTick = this.world.getTime();
        } else {
            this.alivePlayersCollisionRoundStartTick = -1L;
        }

        this.fade = nbtCompound.getInt("Fade");
        this.psychosActive = nbtCompound.getInt("PsychosActive");

        this.backfireChance = nbtCompound.getFloat("BackfireChance");

        /* 已保存的正数分母（包括旧默认值 5）继续生效；缺失或非正数才回退到新默认值。 */
        this.updateKillerDividend(nbtCompound.getInt("KillerDividend"));
        this.vigilanteDividend = nbtCompound.getInt("VigilanteDividend");
        this.killerStartMoneyPerRemainderPlayer = nbtCompound.contains("KillerStartMoneyPerRemainderPlayer", NbtElement.INT_TYPE)
                ? Math.max(0, nbtCompound.getInt("KillerStartMoneyPerRemainderPlayer"))
                : GameConstants.DEFAULT_KILLER_START_MONEY_PER_REMAINDER_PLAYER;

        if (nbtCompound.contains("GradualResetEnabled")) {
            this.gradualResetEnabled = nbtCompound.getBoolean("GradualResetEnabled");
        } else {
            this.gradualResetEnabled = true;
        }

        // 旧存档没有该字段时按默认开启处理，升级 jar 后无需管理员逐个世界重新执行指令。
        if (nbtCompound.contains("DifferentialResetEnabled")) {
            this.differentialResetEnabled = nbtCompound.getBoolean("DifferentialResetEnabled");
        } else {
            this.differentialResetEnabled = true;
        }

        for (Role role : WatheRoles.ROLES) {
            this.setRoles(uuidListFromNbt(nbtCompound, role.identifier().toString()), role);
        }

        if (nbtCompound.contains("LooseEndWinner")) {
            this.looseEndWinner = nbtCompound.getUuid("LooseEndWinner");
        } else {
            this.looseEndWinner = null;
        }

        this.rooms.clear();
        if (nbtCompound.contains("Rooms")) {
            NbtList roomsList = nbtCompound.getList("Rooms", NbtElement.COMPOUND_TYPE);
            for (NbtElement element : roomsList) {
                NbtCompound roomNbt = (NbtCompound) element;
                RoomData room = new RoomData(roomNbt.getInt("index"), roomNbt.getString("name"));

                NbtList playersList = roomNbt.getList("players", NbtElement.INT_ARRAY_TYPE);
                for (NbtElement playerElement : playersList) {
                    room.addPlayer(NbtHelper.toUuid(playerElement));
                }

                this.rooms.put(room.getIndex(), room);
            }
        }
    }

    private ArrayList<UUID> uuidListFromNbt(NbtCompound nbtCompound, String listName) {
        ArrayList<UUID> ret = new ArrayList<>();
        for (NbtElement e : nbtCompound.getList(listName, NbtElement.INT_ARRAY_TYPE)) {
            ret.add(NbtHelper.toUuid(e));
        }
        return ret;
    }

    @Override
    public void writeToNbt(@NotNull NbtCompound nbtCompound, RegistryWrapper.WrapperLookup wrapperLookup) {
    // 4. NBT 写入 (writeToNbt)
        nbtCompound.putInt("FixedKillerCount", fixedKillerCount);
        nbtCompound.putBoolean("LockedToSupporters", lockedToSupporters);
        nbtCompound.putBoolean("EnableWeights", enableWeights);
        NbtList startCounts = new NbtList();
        for (Map.Entry<Identifier, Integer> entry : this.requiredStartPlayerCounts.entrySet()) {
            NbtCompound startCountNbt = new NbtCompound();
            startCountNbt.putString("id", entry.getKey().toString());
            startCountNbt.putInt("count", entry.getValue());
            startCounts.add(startCountNbt);
        }
        nbtCompound.put("RequiredStartPlayerCounts", startCounts);
        if (this.legacyRequiredStartPlayerCount != null && this.requiredStartPlayerCounts.isEmpty()) {
            nbtCompound.putInt("RequiredStartPlayerCount", this.legacyRequiredStartPlayerCount);
        }
        nbtCompound.putBoolean("MoodEffectDeathEnabled", moodEffectDeathEnabled);
        nbtCompound.putBoolean("MoodTaskDrainMultiplierEnabled", moodTaskDrainMultiplierEnabled);
        nbtCompound.putBoolean("RandomMoodTaskSpawnEnabled", randomMoodTaskSpawnEnabled);
        nbtCompound.putInt("ConfiguredMoodTaskSlots", configuredMoodTaskSlots);
        nbtCompound.putBoolean("StuckMoodTaskCleanupEnabled", stuckMoodTaskCleanupEnabled);
        nbtCompound.putBoolean("ShopItemCooldownBypassEnabled", shopItemCooldownBypassEnabled);
        nbtCompound.putBoolean("MidMoodStaminaPenaltyEnabled", midMoodStaminaPenaltyEnabled);
        nbtCompound.putBoolean("DepressiveMoodStaminaPenaltyEnabled", depressiveMoodStaminaPenaltyEnabled);
        nbtCompound.putBoolean("AllowAlivePlayersJump", allowAlivePlayersJump);
        nbtCompound.putFloat("ExtraSprintJumpSpeed", extraSprintJumpSpeed);
        nbtCompound.putBoolean("AlivePlayersCollisionEnabled", alivePlayersCollisionEnabled);
        nbtCompound.putInt("AlivePlayersCollisionStartDelaySeconds", alivePlayersCollisionStartDelaySeconds);
        nbtCompound.putLong("AlivePlayersCollisionRoundStartTick", alivePlayersCollisionRoundStartTick);

        nbtCompound.putString("GameMode", this.gameMode != null ? this.gameMode.identifier.toString() : "");
        nbtCompound.putString("MapEffect", this.mapEffect != null ? this.mapEffect.identifier.toString() : "");
        nbtCompound.putString("GameStatus", this.gameStatus.toString());

        nbtCompound.putInt("Fade", fade);
        nbtCompound.putInt("PsychosActive", psychosActive);

        nbtCompound.putFloat("BackfireChance", backfireChance);

        nbtCompound.putInt("KillerDividend", killerDividend);
        nbtCompound.putInt("VigilanteDividend", vigilanteDividend);
        nbtCompound.putInt("KillerStartMoneyPerRemainderPlayer", killerStartMoneyPerRemainderPlayer);
        nbtCompound.putBoolean("GradualResetEnabled", gradualResetEnabled);
        nbtCompound.putBoolean("DifferentialResetEnabled", differentialResetEnabled);

        for (Role role : WatheRoles.ROLES) {
            nbtCompound.put(role.identifier().toString(), nbtFromUuidList(getAllWithRole(role)));
        }

        if (this.looseEndWinner != null) nbtCompound.putUuid("LooseEndWinner", this.looseEndWinner);

        NbtList roomsList = new NbtList();
        for (RoomData room : this.rooms.values()) {
            NbtCompound roomNbt = new NbtCompound();
            roomNbt.putInt("index", room.getIndex());
            roomNbt.putString("name", room.getName());

            NbtList playersList = new NbtList();
            for (UUID playerUuid : room.getPlayers()) {
                playersList.add(NbtHelper.fromUuid(playerUuid));
            }
            roomNbt.put("players", playersList);
            roomsList.add(roomNbt);
        }
        nbtCompound.put("Rooms", roomsList);
    }

    private NbtList nbtFromUuidList(List<UUID> list) {
        NbtList ret = new NbtList();
        for (UUID player : list) {
            ret.add(NbtHelper.fromUuid(player));
        }
        return ret;
    }

    /**
     * 检测玩家是否刚刚从旁观/非存活状态切回到游戏内存活状态。
     * 一旦发生这种切换，就把心情直接回满，方便联机或本地调试。
     */
    private void refreshMoodForPlayersReturningToLife(@NotNull ServerWorld serverWorld) {
        if (!this.isRunning()) {
            this.lastAliveAndSurvivalStates.clear();
            return;
        }

        ArrayList<UUID> currentPlayers = new ArrayList<>();
        for (ServerPlayerEntity player : serverWorld.getPlayers()) {
            UUID uuid = player.getUuid();
            currentPlayers.add(uuid);

            boolean aliveAndSurvival = GameFunctions.isPlayerAliveAndSurvival(player);
            Boolean lastState = this.lastAliveAndSurvivalStates.put(uuid, aliveAndSurvival);
            if (lastState != null && !lastState && aliveAndSurvival) {
                PlayerMoodComponent.KEY.get(player).setMood(1f);
            }
        }

        this.lastAliveAndSurvivalStates.keySet().removeIf(uuid -> !currentPlayers.contains(uuid));
    }

    @Override
    public void clientTick() {
        tickCommon();

        if (this.isRunning()) {
            gameMode.tickClientGameLoop();
        }
    }


    @Override
    public void serverTick() {
        tickCommon();

        if (!(this.world instanceof ServerWorld serverWorld)) {
            return;
        }

        refreshMoodForPlayersReturningToLife(serverWorld);

        MapVariablesWorldComponent areas = MapVariablesWorldComponent.KEY.get(serverWorld);

        // 先推进渐进式重置任务，再处理原版的一次性重置队列。
        // 任务完成后会在这里自动清掉运行期引用。
        if (activeResetTask != null) {
            if (activeResetTask.tick()) {
                activeResetTask = null;
            }
        }

        // attempt to reset the play area
        if (--ticksUntilNextResetAttempt == 0) {
            if (GameFunctions.tryResetTrain(serverWorld)) {
                queueMapReset();
            } else {
                ticksUntilNextResetAttempt = -1;
            }
        }

        // if not running and spectators or not in lobby reset them
        if (serverWorld.getTime() % 20 == 0) {
            for (ServerPlayerEntity player : serverWorld.getPlayers()) {
                boolean spectatorOutsideReadyArea = player.isSpectator()
                        && serverWorld.getServer().getPermissionLevel(player.getGameProfile()) < 2
                        && !areas.readyArea.contains(player.getPos());
                boolean alivePlayerInPlayArea = GameFunctions.isPlayerAliveAndSurvival(player)
                        && areas.playArea.contains(player.getPos());

                // 旁观玩家如果已经进了准备区，应当允许参与下一局，而不是立刻被重置走。
                if (!isRunning() && (spectatorOutsideReadyArea || alivePlayerInPlayArea)) {
                    GameFunctions.resetPlayer(player);
                }
            }
        }

        /*
         * 地图投票会把对局放到数据包维度里，所以这里不能再限制为主世界。
         * 但 STARTING 黑屏阶段还没有正式选取 readyArea 玩家；如果此时限制创造/旁观，
         * 他们会被提前夹进 playArea，随后初始化时因为已离开准备区而被排除。
         */
        if (this.isRunning()) {
            for (ServerPlayerEntity player : serverWorld.getPlayers()) {
                if (!GameFunctions.isPlayerAliveAndSurvival(player) && isBound()) {
                    GameFunctions.limitPlayerToBox(player, areas.playArea);
                }
            }
        }

        if (this.isRunning()) {
            for (ServerPlayerEntity player : serverWorld.getPlayers()) {
                if (GameFunctions.isPlayerAliveAndSurvival(player)) {
                    // kill players who fell off the train
                    if (player.getY() < areas.playArea.minY) {
                        GameFunctions.killPlayer(player, false, player.getLastAttacker() instanceof PlayerEntity killerPlayer ? killerPlayer : null, GameConstants.DeathReasons.FELL_OUT_OF_TRAIN);
                    }

                    // put players with no role in spectator mode
                    if (this.getRole(player) == null) {
                        /*
                         * 无职业玩家没有参与本局，不能携带“特殊旁观仍存活”标记。
                         * 这样调试指令或旧状态不会把真正的旁观者计入胜负和存活列表。
                         */
                        PlayerLifeStateApi.clearAliveOverride(player);
                        player.changeGameMode(net.minecraft.world.GameMode.SPECTATOR);
                    }
                }

            }

            // run game loop logic
            gameMode.tickServerGameLoop(serverWorld, this);
        }

        if (this.networkDirty) {
            /*
             * 这里只在职业表等真正发生变化的 tick 同步一次。
             * fade 在客户端也会本地推进，普通对局期间不需要每秒重复发送整份世界 NBT。
             */
            this.sync();
        }
    }

    private void tickCommon() {
        if (gameMode == null) {
            gameMode = WatheGameModes.MURDER;
        }
        if (mapEffect == null) {
            mapEffect = WatheMapEffects.HARPY_EXPRESS_NIGHT;
        }

        // fade and start / stop game
        if (this.getGameStatus() == GameStatus.STARTING || this.getGameStatus() == GameStatus.STOPPING) {
            this.setFade(fade + 1);

            if (this.getFade() >= GameConstants.FADE_TIME + GameConstants.FADE_PAUSE) {
                if (world instanceof ServerWorld serverWorld) {
                    if (this.getGameStatus() == GameStatus.STARTING)
                        GameFunctions.initializeGame(serverWorld);
                    if (this.getGameStatus() == GameStatus.STOPPING)
                        GameFunctions.finalizeGame(serverWorld);
                }
            }
        } else if (this.getGameStatus() == GameStatus.ACTIVE || this.getGameStatus() == GameStatus.INACTIVE) {
            this.setFade(fade - 1);
        }

        if (this.isRunning()) {
            gameMode.tickCommonGameLoop();
        }
    }

}
