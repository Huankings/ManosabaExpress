package dev.doctor4t.wathe.client;

import com.google.common.collect.Maps;
import dev.doctor4t.ratatouille.client.util.OptionLocker;
import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.WatheConfig;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.client.tooltip.ItemTooltipApi;
import dev.doctor4t.wathe.api.combat.GrenadeApi;
import dev.doctor4t.wathe.api.client.inventory.InventoryPageState;
import dev.doctor4t.wathe.api.client.invisibility.HeldItemInvisibilityApi;
import dev.doctor4t.wathe.api.client.psycho.PsychoModeClientApi;
import dev.doctor4t.wathe.api.client.sound.BackgroundAmbienceApi;
import dev.doctor4t.wathe.api.bed.BedParticleRegistry;
import dev.doctor4t.wathe.api.tray.TrayParticleRegistry;
import dev.doctor4t.wathe.api.event.GameEvents;
import dev.doctor4t.wathe.api.instinct.InstinctApi;
import dev.doctor4t.wathe.api.visibility.TargetVisibilityApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.MapEnhancementsWorldComponent;
import dev.doctor4t.wathe.cca.MapVotingComponent;
import dev.doctor4t.wathe.cca.PlayerGrenadeComponent;
import dev.doctor4t.wathe.cca.PlayerInstinctComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.cca.TrainWorldComponent;
import dev.doctor4t.wathe.client.gui.RoundTextRenderer;
import dev.doctor4t.wathe.client.appearance.DebugDisguiseClientHandler;
import dev.doctor4t.wathe.client.gui.BlackoutOverlayRenderer;
import dev.doctor4t.wathe.client.gui.MoodRenderer;
import dev.doctor4t.wathe.client.gui.StaminaHud;
import dev.doctor4t.wathe.client.gui.StoreRenderer;
import dev.doctor4t.wathe.client.gui.TimeRenderer;
import dev.doctor4t.wathe.client.gui.menu.MenuTheme;
import dev.doctor4t.wathe.client.gui.screen.MapVotingScreen;
import dev.doctor4t.wathe.client.gui.voting.MapRouletteHud;
import dev.doctor4t.wathe.client.input.WatheClientInputRules;
import dev.doctor4t.wathe.client.task.TaskPointClientState;
import dev.doctor4t.wathe.client.task.TaskPointOverlayRenderer;
import dev.doctor4t.wathe.client.model.WatheModelLayers;
import dev.doctor4t.wathe.client.model.item.KnifeModelLoadingPlugin;
import dev.doctor4t.wathe.client.render.block_entity.PlateBlockEntityRenderer;
import dev.doctor4t.wathe.client.render.block_entity.SmallDoorBlockEntityRenderer;
import dev.doctor4t.wathe.client.render.block_entity.WheelBlockEntityRenderer;
import dev.doctor4t.wathe.client.render.entity.FirecrackerEntityRenderer;
import dev.doctor4t.wathe.client.render.entity.HornBlockEntityRenderer;
import dev.doctor4t.wathe.client.render.entity.NoteEntityRenderer;
import dev.doctor4t.wathe.client.util.WatheItemTooltips;
import dev.doctor4t.wathe.entity.FirecrackerEntity;
import dev.doctor4t.wathe.entity.NoteEntity;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.*;
import dev.doctor4t.wathe.util.*;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.render.entity.EmptyEntityRenderer;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.client.render.model.UnbakedModel;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.ModelIdentifier;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

import java.util.*;

public class WatheClient implements ClientModInitializer {
    // START_WORLD_TICK 写入的淡入比例和 END_CLIENT_TICK 读到的 CCA 可能相差一帧，公告按实际已应用的值判断。
    private static boolean roundFadeMuted;

    public static boolean isRoundFadeMuted() {
        return roundFadeMuted;
    }
    public static HandParticleManager handParticleManager;
    public static Map<PlayerEntity, Vec3d> particleMap;
    private static boolean prevGameRunning;
    public static GameWorldComponent gameComponent;
    public static TrainWorldComponent trainComponent;
    public static PlayerMoodComponent moodComponent;
    public static MapEnhancementsWorldComponent mapEnhancementsWorldComponent;

    public static final Map<UUID, PlayerListEntry> PLAYER_ENTRIES_CACHE = Maps.newHashMap();

    public static KeyBinding instinctKeybind;
    public static KeyBinding taskPointKeybind;
    public static KeyBinding mapVoteKeybind;
    public static float prevInstinctLightLevel = -.04f;
    public static float instinctLightLevel = -.04f;
    private static int lastGrenadeSelectedSlot = -1;
    private static boolean grenadeThrowModeToggleHeld = false;
    private static boolean instinctToggleActive = false;
    private static boolean hasAutoOpenedVotingScreen = false;
    private static int previousVotingTicks = -1;
    private static boolean wasHoldingInvisibleHeldItem = false;
    private static boolean defaultInstinctHandlersRegistered = false;

    public static boolean shouldDisableHudAndDebug() {
        MinecraftClient client = MinecraftClient.getInstance();
        return (client == null || (client.player != null && !client.player.isCreative() && !client.player.isSpectator()));
    }

    @Override
    public void onInitializeClient() {
        // 自动更新沿用相同文件名和版本号。用这一行辨认客户端实际载入的构建，不接触存档或配置。
        Wathe.LOGGER.info("[WatheSave/B] client 1230-B");
        // 加载 config
        WatheConfig.init(Wathe.MOD_ID, WatheConfig.class);
        // 菜单偏好只在客户端加载，独立于会改动局内渲染距离的 WatheConfig。
        MenuTheme.register();
        MapRouletteHud.register();
        WatheClientInputRules.register();
        ensureDefaultInstinctHandlersRegistered();
        PsychoModeClientApi.registerDefaultClientHandlers();
        // 管理员调试变形作为最低优先级兜底接入，不覆盖扩展模组的正常职业变形。
        DebugDisguiseClientHandler.register();
        BlackoutOverlayRenderer.register();
        StaminaHud.register();
        MoodRenderer.register();

        // Initialize ScreenParticle
        // 初始化屏幕粒子
        handParticleManager = new HandParticleManager();
        particleMap = new HashMap<>();

        // Register particle factories
        // 实体工厂注册
        WatheParticles.registerFactories();
        // Wathe 原生蝎子床粒子由公共床粒子 API 统一调度，扩展 provider 可按优先级叠加。
        BedParticleRegistry.registerDefaultProvider();
        // Wathe 原生毒药粒子由公共托盘粒子 API 统一调度，扩展 provider 可按优先级叠加。
        TrayParticleRegistry.registerDefaultProvider();

        // Entity renderer registration
        // 实体渲染器注册
        EntityRendererRegistry.register(WatheEntities.SEAT, EmptyEntityRenderer::new);
        EntityRendererRegistry.register(WatheEntities.FIRECRACKER, FirecrackerEntityRenderer::new);
        EntityRendererRegistry.register(WatheEntities.GRENADE, FlyingItemEntityRenderer::new);
        EntityRendererRegistry.register(WatheEntities.NOTE, NoteEntityRenderer::new);

        // Register entity model layers
        // 注册实体模型层
        WatheModelLayers.initialize();

        // Custom Baked Models
        // 定制Baked模型
        ModelLoadingPlugin.register(new KnifeModelLoadingPlugin());

        // Block render layers
        // 方块渲染层
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(),
                WatheBlocks.STAINLESS_STEEL_VENT_HATCH,
                WatheBlocks.DARK_STEEL_VENT_HATCH,
                WatheBlocks.TARNISHED_GOLD_VENT_HATCH,
                WatheBlocks.METAL_SHEET_WALKWAY,
                WatheBlocks.STAINLESS_STEEL_LADDER,
                WatheBlocks.COCKPIT_DOOR,
                WatheBlocks.METAL_SHEET_DOOR,
                WatheBlocks.GOLDEN_GLASS_PANEL,
                WatheBlocks.CULLING_GLASS,
                WatheBlocks.STAINLESS_STEEL_WALKWAY,
                WatheBlocks.DARK_STEEL_WALKWAY,
                WatheBlocks.PANEL_STRIPES,
                WatheBlocks.RAIL_BEAM,
                WatheBlocks.TRIMMED_RAILING_POST,
                WatheBlocks.DIAGONAL_TRIMMED_RAILING,
                WatheBlocks.TRIMMED_RAILING,
                WatheBlocks.TRIMMED_EBONY_STAIRS,
                WatheBlocks.WHITE_LOUNGE_COUCH,
                WatheBlocks.WHITE_OTTOMAN,
                WatheBlocks.WHITE_TRIMMED_BED,
                WatheBlocks.BLUE_LOUNGE_COUCH,
                WatheBlocks.GREEN_LOUNGE_COUCH,
                WatheBlocks.BAR_STOOL,
                WatheBlocks.WALL_LAMP,
                WatheBlocks.SMALL_BUTTON,
                WatheBlocks.ELEVATOR_BUTTON,
                WatheBlocks.STAINLESS_STEEL_SPRINKLER,
                WatheBlocks.GOLD_SPRINKLER,
                WatheBlocks.GOLD_ORNAMENT,
                WatheBlocks.WHEEL,
                WatheBlocks.RUSTED_WHEEL,
                WatheBlocks.BARRIER_PANEL,
                WatheBlocks.FOOD_PLATTER,
                WatheBlocks.DRINK_TRAY,
                WatheBlocks.LIGHT_BARRIER,
                WatheBlocks.HORN
        );
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getTranslucent(),
                WatheBlocks.RHOMBUS_GLASS,
                WatheBlocks.PRIVACY_GLASS_PANEL,
                WatheBlocks.CULLING_BLACK_HULL,
                WatheBlocks.CULLING_WHITE_HULL,
                WatheBlocks.HULL_GLASS,
                WatheBlocks.RHOMBUS_HULL_GLASS
        );

        // 本体没有需要替换的方块模型。注册空的 CustomModelProvider 会让整包每次加载模型时
        // 都经过一次无效查询。保留下方公开的 provider 类供扩展按需实例化，匕首仍由独立插件处理。

        // Block Entity Renderers
        // 方块实体渲染
        BlockEntityRendererFactories.register(
                WatheBlockEntities.SMALL_GLASS_DOOR,
                ctx -> new SmallDoorBlockEntityRenderer(Wathe.id("textures/entity/small_glass_door.png"), ctx)
        );
        BlockEntityRendererFactories.register(
                WatheBlockEntities.SMALL_WOOD_DOOR,
                ctx -> new SmallDoorBlockEntityRenderer(Wathe.id("textures/entity/small_wood_door.png"), ctx)
        );
        BlockEntityRendererFactories.register(
                WatheBlockEntities.ANTHRACITE_STEEL_DOOR,
                ctx -> new SmallDoorBlockEntityRenderer(Wathe.id("textures/entity/anthracite_steel_door.png"), ctx)
        );
        BlockEntityRendererFactories.register(
                WatheBlockEntities.KHAKI_STEEL_DOOR,
                ctx -> new SmallDoorBlockEntityRenderer(Wathe.id("textures/entity/khaki_steel_door.png"), ctx)
        );
        BlockEntityRendererFactories.register(
                WatheBlockEntities.MAROON_STEEL_DOOR,
                ctx -> new SmallDoorBlockEntityRenderer(Wathe.id("textures/entity/maroon_steel_door.png"), ctx)
        );
        BlockEntityRendererFactories.register(
                WatheBlockEntities.MUNTZ_STEEL_DOOR,
                ctx -> new SmallDoorBlockEntityRenderer(Wathe.id("textures/entity/muntz_steel_door.png"), ctx)
        );
        BlockEntityRendererFactories.register(
                WatheBlockEntities.NAVY_STEEL_DOOR,
                ctx -> new SmallDoorBlockEntityRenderer(Wathe.id("textures/entity/navy_steel_door.png"), ctx)
        );
        BlockEntityRendererFactories.register(
                WatheBlockEntities.WHEEL,
                ctx -> new WheelBlockEntityRenderer(Wathe.id("textures/entity/wheel.png"), ctx)
        );
        BlockEntityRendererFactories.register(
                WatheBlockEntities.RUSTED_WHEEL,
                ctx -> new WheelBlockEntityRenderer(Wathe.id("textures/entity/rusted_wheel.png"), ctx)
        );
        BlockEntityRendererFactories.register(
                WatheBlockEntities.BEVERAGE_PLATE,
                PlateBlockEntityRenderer::new
        );
        BlockEntityRendererFactories.register(WatheBlockEntities.HORN, HornBlockEntityRenderer::new);

        // Ambience
        // 氛围
        // 环境音管理器可能早于下方的组件缓存回调执行。首刻直接查当前世界，避免旧列车状态串到新地图。
        BackgroundAmbienceApi.register(WatheSounds.AMBIENT_TRAIN_INSIDE,
                player -> isTrainMoving(GameWorldComponent.KEY.get(player.getWorld()), TrainWorldComponent.KEY.get(player.getWorld()))
                        && !Wathe.isSkyVisibleAdjacent(player), 20);
        BackgroundAmbienceApi.register(WatheSounds.AMBIENT_TRAIN_OUTSIDE,
                player -> isTrainMoving(GameWorldComponent.KEY.get(player.getWorld()), TrainWorldComponent.KEY.get(player.getWorld()))
                        && Wathe.isSkyVisibleAdjacent(player), 20);
//        AmbienceUtil.registerBlockEntityAmbience(WatheBlockEntities.SPRINKLER, new BlockEntityAmbience(WatheSounds.BLOCK_SPRINKLER_RUN, 0.5f, blockEntity -> blockEntity instanceof SprinklerBlockEntity sprinklerBlockEntity && sprinklerBlockEntity.isPowered(), 20));

        // Caching components
        // 缓存组件
        ClientTickEvents.START_WORLD_TICK.register(clientWorld -> {
            gameComponent = GameWorldComponent.KEY.get(clientWorld);
            trainComponent = TrainWorldComponent.KEY.get(clientWorld);
            mapEnhancementsWorldComponent = MapEnhancementsWorldComponent.KEY.get(clientWorld);
            ClientPlayerEntity player = MinecraftClient.getInstance().player;
            moodComponent = player == null ? null : PlayerMoodComponent.KEY.get(player);
        });

        // Lock options
        // 选项锁
        OptionLocker.overrideOption("gamma", 0d);
        OptionLocker.overrideOption("renderDistance", getLockedRenderDistance(WatheConfig.ultraPerfMode)); // mfw 15 fps on a 3050 - Cup // haha 🫵 brokie - RAT // buy me a better one then - Cup // okay nvm I fixed it I was actually rendering a lot of empty chunks we didn't need my bad LMAO - RAT
        OptionLocker.overrideOption("showSubtitles", false);
        OptionLocker.overrideOption("autoJump", false);
        OptionLocker.overrideOption("renderClouds", CloudRenderMode.OFF);
        OptionLocker.overrideSoundCategoryVolume("music", 0.0);
        OptionLocker.overrideSoundCategoryVolume("record", 0.1);
        OptionLocker.overrideSoundCategoryVolume("weather", 1.0);
        OptionLocker.overrideSoundCategoryVolume("block", 1.0);
        OptionLocker.overrideSoundCategoryVolume("hostile", 1.0);
        OptionLocker.overrideSoundCategoryVolume("neutral", 1.0);
        OptionLocker.overrideSoundCategoryVolume("player", 1.0);
        OptionLocker.overrideSoundCategoryVolume("ambient", 1.0);
        OptionLocker.overrideSoundCategoryVolume("voice", 1.0);


        // Item tooltips
        ItemTooltipApi.initialize();
        WatheItemTooltips.addTooltips();

        ClientPreAttackCallback.EVENT.register((client, player, clickCount) -> {
            /*
             * 左键切换手雷模式，而不是执行原本的攻击动作。
             *
             * 这里使用客户端“预攻击”回调的原因是：
             * 1. 可以在攻击真正发生前直接拦截；
             * 2. 不会误打玩家、误打方块；
             * 3. 只在主手拿着手雷时生效，其它物品完全不受影响。
             */
            if (!GrenadeApi.isThrowableItem(player.getMainHandStack())) {
                return false;
            }

            /*
             * 死亡后的玩家会被 Wathe 切到原版 spectator，用左键点击其他玩家时，
             * Minecraft 原本会进入“附身该玩家视角”的旁观逻辑。
             *
             * 如果这里仍然吞掉左键并切换手雷模式，就会出现：
             * 玩家死亡时手里刚好残留一颗手雷 -> 想左键附身观战 -> 实际只切了手雷模式。
             *
             * 因此只有“Wathe 玩法层仍算存活”的玩家才允许左键切手雷模式。
             * 注意不要简单禁止所有 spectator / creative：
             * 部分扩展玩法会通过 PlayerLifeStateApi 授权“旁观/创造但仍按存活处理”，
             * GameFunctions.isPlayerAliveAndSurvival 会保留这些特殊存活状态的正常操作。
             */
            if (!GameFunctions.isPlayerAliveAndSurvival(player)) {
                return false;
            }

            /*
             * Fabric 的预攻击回调在“左键持续按住”时会重复触发，
             * 如果不做额外限流，就会出现：
             * 1. 点一下左键，因为按下时间稍长而连续切换两次；
             * 2. 长按左键时，模式在直投 / 蓄力之间疯狂来回跳。
             *
             * 这里加一个“本次按住是否已经处理过”的锁：
             * 1. 同一次按住左键，只允许切换一次；
             * 2. 必须先松开左键，下一次重新按下才允许再次切换；
             * 3. 在锁未释放前，后续重复回调仍继续返回 true，保证攻击动作也会被吞掉。
             */
            if (grenadeThrowModeToggleHeld) {
                return true;
            }
            grenadeThrowModeToggleHeld = true;

            PlayerGrenadeComponent component = PlayerGrenadeComponent.KEY.get(player);
            component.toggleLocal();
            ClientPlayNetworking.send(new GrenadeThrowModePayload(component.isDirectThrowMode()));
            showGrenadeThrowModeSwitchMessage(player);
            return true;
        });

        ClientTickEvents.START_WORLD_TICK.register(clientWorld -> {
            prevInstinctLightLevel = instinctLightLevel;
            // instinct night vision
            if (WatheClient.isInstinctEnabled()) {
                instinctLightLevel += .1f;
            } else {
                instinctLightLevel -= .1f;
            }
            instinctLightLevel = MathHelper.clamp(instinctLightLevel, -.04f, .5f);

            // Cache player entries
            for (AbstractClientPlayerEntity player : clientWorld.getPlayers()) {
                ClientPlayNetworkHandler networkHandler = MinecraftClient.getInstance().getNetworkHandler();
                if (networkHandler != null) {
                    PLAYER_ENTRIES_CACHE.put(player.getUuid(), networkHandler.getPlayerListEntry(player.getUuid()));
                }
            }
            if (!prevGameRunning && gameComponent.isRunning()) {
                MinecraftClient.getInstance().player.getInventory().selectedSlot = 8;
            }
            prevGameRunning = gameComponent.isRunning();

            // 黑幕包含额外的 FADE_PAUSE，fade 上限是 60 而渐变长度只有 40。旧 map 会外推到负增益，
            // OpenAL 留下的非法参数错误可能使下一次申请声源失败，恰好漏掉最先播放的 riser。
            // 只调整实际监听器，绝不回写选项。每帧直接读取用户音量，不沿用上一世界或前一帧的缓存。
            GameWorldComponent component = GameWorldComponent.KEY.get(clientWorld);
            float gain = 1 - MathHelper.clamp((float) component.getFade() / GameConstants.FADE_TIME, 0, 1);
            roundFadeMuted = gain == 0;
            MinecraftClient audioClient = MinecraftClient.getInstance();
            audioClient.getSoundManager().updateSoundVolume(SoundCategory.MASTER,
                    audioClient.options.getSoundVolume(SoundCategory.MASTER) * gain);

            ClientPlayerEntity player = MinecraftClient.getInstance().player;
            if (player != null) {
                maybeShowGrenadeThrowModeHint(player);
                StoreRenderer.tick();
                TimeRenderer.tick();
            }

            handleMapVotingScreen(MinecraftClient.getInstance(), MapVotingComponent.KEY.get(clientWorld.getScoreboard()));
        });

        ClientTickEvents.END_CLIENT_TICK.register((client) -> {
            WatheClient.handParticleManager.tick();
            RoundTextRenderer.tick();
            handleInstinctKeybind(client);

            if (client.player != null) {
                maybeShowHeldItemInvisibilityNotice(client.player);
            } else {
                wasHoldingInvisibleHeldItem = false;
            }

            /*
             * 左键松开后再解除“本次按住已处理”的锁。
             *
             * 这样就能实现：
             * - 按住期间无论回调触发多少次，都只切一次；
             * - 松开后下一次点击，才允许再次切换。
             */
            if (!client.options.attackKey.isPressed()) {
                grenadeThrowModeToggleHeld = false;
            }

            while (taskPointKeybind != null && taskPointKeybind.wasPressed() && client.player != null) {
                boolean enabled = TaskPointClientState.toggleTaskPointOverlayEnabled();
                client.player.sendMessage(
                        Text.translatable(enabled ? "hud.task_point.toggle.enabled" : "hud.task_point.toggle.disabled")
                                .formatted(enabled ? Formatting.GREEN : Formatting.RED),
                        true
                );
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(ShootMuzzleS2CPayload.ID, new ShootMuzzleS2CPayload.Receiver());
        ClientPlayNetworking.registerGlobalReceiver(PoisonUtils.PoisonOverlayPayload.ID, new PoisonUtils.PoisonOverlayPayload.Receiver());
        ClientPlayNetworking.registerGlobalReceiver(GunDropPayload.ID, new GunDropPayload.Receiver());
        ClientPlayNetworking.registerGlobalReceiver(AnnounceWelcomePayload.ID, new AnnounceWelcomePayload.Receiver());
        ClientPlayNetworking.registerGlobalReceiver(AnnounceEndingPayload.ID, new AnnounceEndingPayload.Receiver());
        ClientPlayNetworking.registerGlobalReceiver(TaskCompletePayload.ID, new TaskCompletePayload.Receiver());
        // Fabric 在客户端线程回调。服务端指令更新的是与辅助功能按钮相同的本机偏好。
        ClientPlayNetworking.registerGlobalReceiver(MoodWarningModePayload.ID,
                (payload, context) -> WatheConfig.setMoodWarningMode(payload.mode()));
        ClientPlayNetworking.registerGlobalReceiver(TaskPointSyncPayload.ID, new TaskPointSyncPayload.Receiver());
        /*
         * 背包分页页码只在当前连接/当前对局内有意义。
         * 在 Wathe 本体统一清理后，扩展 mod 只需要使用 InventoryPageState，
         * 不必再各自注册一套分页 reset。
         */
        GameEvents.ON_GAME_START.register(gameMode -> {
            InventoryPageState.reset();
            if (moodComponent != null) {
                moodComponent.clearPsychosisVisuals();
            }
        });
        GameEvents.ON_GAME_STOP.register(gameMode -> {
            InventoryPageState.reset();
            if (moodComponent != null) {
                moodComponent.clearPsychosisVisuals();
            }
        });
        GameEvents.ON_FINISH_FINALIZE.register((world, gameComponent) -> {
            InventoryPageState.reset();
            if (moodComponent != null) {
                moodComponent.clearPsychosisVisuals();
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            MapRouletteHud.clear();
            previousVotingTicks = -1;
            hasAutoOpenedVotingScreen = false;
            roundFadeMuted = false;
            RoundTextRenderer.clearWelcome();
            TaskPointClientState.clear();
            InventoryPageState.reset();
            if (moodComponent != null) {
                moodComponent.clearPsychosisVisuals();
            }
            moodComponent = null;
            instinctToggleActive = false;
            wasHoldingInvisibleHeldItem = false;
        });
        WorldRenderEvents.AFTER_TRANSLUCENT.register(TaskPointOverlayRenderer::render);

        // Instinct keybind
        instinctKeybind = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key." + Wathe.MOD_ID + ".instinct",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_LEFT_ALT,
                "category." + Wathe.MOD_ID + ".keybinds"
        ));

        // 任务点透视开关键：按一下切换开/关，而不是像本能那样长按生效。
        taskPointKeybind = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key." + Wathe.MOD_ID + ".task_points",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_Y,
                "category." + Wathe.MOD_ID + ".keybinds"
        ));

        // 默认 U 仅切换选票；抽签阶段的 HUD 不参与输入。
        mapVoteKeybind = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key." + Wathe.MOD_ID + ".map_vote",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_U,
                "category." + Wathe.MOD_ID + ".keybinds"
        ));
    }

    public static TrainWorldComponent getTrainComponent() {
        return trainComponent;
    }

    public static float getTrainSpeed() {
        return trainComponent.getSpeed();
    }

    public static boolean isTrainMoving() {
        return isTrainMoving(gameComponent, trainComponent);
    }

    // 环境音和已有视觉效果共用同一移动判定，静态图及零速列车仍不播放行驶声。
    private static boolean isTrainMoving(GameWorldComponent gameComponent, TrainWorldComponent trainComponent) {
        return gameComponent != null
                && gameComponent.getGameStatus() != GameWorldComponent.GameStatus.INACTIVE
                && trainComponent != null
                && trainComponent.getSpeed() > 0;
    }

    private static void handleMapVotingScreen(@NotNull MinecraftClient client, @NotNull MapVotingComponent voting) {
        MapRouletteHud.tick(voting);
        boolean pressed = false;
        // 清掉轮盘和非投票时段积压的按键事件，防止下一轮刚开始就误触。
        while (mapVoteKeybind != null && mapVoteKeybind.wasPressed()) pressed = true;
        if (!voting.isVotingActive() || voting.isRoulettePhase()) {
            // 结束投票只收回自己的 Screen。保留聊天、背包、暂停等页面与原版鼠标焦点。
            if (client.currentScreen instanceof MapVotingScreen) client.setScreen(null);
            previousVotingTicks = -1;
            return;
        }

        // 人数变化/管理员重开可能在同一 tick 连续同步 reset 和 start，不能只看 active 边沿。
        int remaining = voting.getVotingTicksRemaining();
        if (remaining > previousVotingTicks) hasAutoOpenedVotingScreen = false;
        previousVotingTicks = remaining;
        if (client.currentScreen instanceof MapVotingScreen) {
            hasAutoOpenedVotingScreen = true;
            if (pressed) client.setScreen(null);
            return;
        }
        if (client.currentScreen != null || client.getOverlay() != null) return;
        // 仅玩家主动打开时可略过上一局公告。自动打开一次后，Esc 关闭不会被反复打断。
        if (pressed || (!hasAutoOpenedVotingScreen && !RoundTextRenderer.isEndAnimationPlaying())) {
            if (pressed) RoundTextRenderer.clearEndAnimation();
            client.setScreen(new MapVotingScreen());
            hasAutoOpenedVotingScreen = true;
        }
    }

    public static class CustomModelProvider implements ModelLoadingPlugin {

        private final Map<Identifier, UnbakedModel> modelIdToBlock = new Object2ObjectOpenHashMap<>();
        private final Set<Identifier> withInventoryVariant = new HashSet<>();

        public void register(Block block, UnbakedModel model) {
            this.register(Registries.BLOCK.getId(block), model);
        }

        public void register(Identifier id, UnbakedModel model) {
            this.modelIdToBlock.put(id, model);
        }

        public void markInventoryVariant(Block block) {
            this.markInventoryVariant(Registries.BLOCK.getId(block));
        }

        public void markInventoryVariant(Identifier id) {
            this.withInventoryVariant.add(id);
        }

        @Override
        public void onInitializeModelLoader(Context ctx) {
            ctx.modifyModelOnLoad().register((model, context) -> {
                ModelIdentifier topLevelId = context.topLevelId();
                if (topLevelId == null) {
                    return model;
                }
                Identifier id = topLevelId.id();
                if (topLevelId.getVariant().equals("inventory") && !this.withInventoryVariant.contains(id)) {
                    return model;
                }
                if (this.modelIdToBlock.containsKey(id)) {
                    return this.modelIdToBlock.get(id);
                }
                return model;
            });
        }
    }

    public static boolean isPlayerAliveAndInSurvival() {
        return GameFunctions.isPlayerAliveAndSurvival(MinecraftClient.getInstance().player);
    }

    public static boolean canUsePrivilegedDebugTools() {
        MinecraftClient client = MinecraftClient.getInstance();
        // 与 Wathe 管理指令使用相同的 OP 等级。客户端读取服务器同步的权限，创造和旁观本身不授予权限。
        return client != null && client.player != null && client.player.hasPermissionLevel(2);
    }

    public static void clearPrivilegedDebugTools(MinecraftClient client) {
        // 离开连接或失去权限后清除开关，旧状态不能带进下一次登录或在重新获权时自动开启。
        client.options.advancedItemTooltips = false;
        client.getEntityRenderDispatcher().setRenderHitboxes(false);
    }

    public static boolean isPlayerSpectatingOrCreative() {
        return GameFunctions.isPlayerSpectatingOrCreative(MinecraftClient.getInstance().player);
    }

    public static boolean isKiller() {
        return gameComponent != null && gameComponent.canUseKillerFeatures(MinecraftClient.getInstance().player);
    }

    private static void ensureDefaultInstinctHandlersRegistered() {
        if (defaultInstinctHandlersRegistered) {
            return;
        }
        defaultInstinctHandlersRegistered = true;

        // 尸体观察者规则在独立最高级入口处理，身份覆盖由公开 API 再按 priority 解析。
        dev.doctor4t.wathe.client.instinct.ObserverBodyInstinctHandler.register();

        /*
         * Wathe 原生本能资格：杀手活着且本能键激活，或旁观/创造视角且本能键激活。
         *
         * 这里作为 priority 0 的“默认 handler”注册进公开 API。
         * 扩展职业如果也用 priority 0 注册，会在同优先级下排到这个默认逻辑前面；
         * 这样 Jester 一类非杀手本能不需要用更高优先级硬压 Wathe，只要正常返回 ENABLE 即可。
         */
        InstinctApi.registerDefaultAvailability(Wathe.id("default_instinct_availability"), InstinctApi.DEFAULT_PRIORITY, viewer -> {
            if (!isInstinctInputActive()) {
                return InstinctApi.AvailabilityResult.PASS;
            }

            GameWorldComponent component = GameWorldComponent.KEY.get(viewer.getWorld());
            boolean canUseKillerInstinct = component.canUseKillerFeatures(viewer)
                    && GameFunctions.isPlayerAliveAndSurvival(viewer);
            boolean canUseObserverInstinct = GameFunctions.isPlayerSpectatingOrCreative(viewer);
            return canUseKillerInstinct || canUseObserverInstinct
                    ? InstinctApi.AvailabilityResult.ENABLE
                    : InstinctApi.AvailabilityResult.PASS;
        });

        /*
         * Wathe 原生本能高亮 fallback。
         *
         * 注意：这里不再由 getInstinctHighlight 在最外层统一判断 isInstinctEnabled()。
         * 只有“依赖本能开启”的 handler 自己调用 isInstinctEnabled()；
         * 不依赖本能键的职业能力标记可以继续通过 highlight API 显示，
         * 因此 Convener 的本能压制只会关掉本能链路，不会误伤那些独立能力描边。
         */
        InstinctApi.registerDefaultHighlight(Wathe.id("default_instinct_highlight"), InstinctApi.DEFAULT_PRIORITY, (viewer, target) -> {
            if (!isInstinctEnabled()) {
                return InstinctApi.HighlightResult.pass();
            }

            GameWorldComponent component = GameWorldComponent.KEY.get(viewer.getWorld());

            if (target instanceof ItemEntity || target instanceof NoteEntity || target instanceof FirecrackerEntity) {
                return InstinctApi.HighlightResult.color(0xDB9D00);
            }
            if (target instanceof PlayerEntity player) {
                if (GameFunctions.isPlayerSpectatingOrCreative(player)) {
                    return InstinctApi.HighlightResult.pass();
                }
                if (component.canUseKillerFeatures(viewer) && component.canUseKillerFeatures(player)) {
                    return InstinctApi.HighlightResult.color(MathHelper.hsvToRgb(0F, 1.0F, 0.6F));
                }
                if (component.isInnocent(player)) {
                    // 此处读取的是目标客户端组件；服务端 InstinctMoodSyncHandler 必须为合法观察者授权同步。
                    // 保留原有严格小于阈值的颜色判定，不用默认满值或观察者自己的心情代替目标真实心情。
                    float mood = PlayerMoodComponent.KEY.get(player).getMood();
                    if (mood < GameConstants.DEPRESSIVE_MOOD_THRESHOLD) {
                        return InstinctApi.HighlightResult.color(0x171DC6);
                    } else if (mood < GameConstants.MID_MOOD_THRESHOLD) {
                        return InstinctApi.HighlightResult.color(0x1FAFAF);
                    } else {
                        return InstinctApi.HighlightResult.color(0x4EDD35);
                    }
                }
                if (GameFunctions.isPlayerSpectatingOrCreative(viewer)) {
                    return InstinctApi.HighlightResult.color(0xFFFFFF);
                }
            }
            return InstinctApi.HighlightResult.pass();
        });
    }

    /**
     * 每 tick 统一处理本能键的“按下事件”。
     *
     * <p>这里不直接决定玩家是否真的能看到本能透视，只负责把“玩家怎么按键”
     * 转换成一个稳定的输入状态：
     * 1. 开关模式：按一下翻转本地 {@link #instinctToggleActive}；
     * 2. 长按模式：消费掉 {@code wasPressed()}，但真实输入状态仍由 {@code isPressed()} 决定。</p>
     *
     * <p>长按模式也要消费 {@code wasPressed()} 是一个容易漏掉的小细节。
     * 如果不消费，玩家在长按模式按过几次键后，再用指令切回开关模式，
     * 旧的按键次数可能会被一次性处理，导致本能开关突然连续翻转。</p>
     */
    private static void handleInstinctKeybind(@NotNull MinecraftClient client) {
        if (instinctKeybind == null || client.player == null) {
            instinctToggleActive = false;
            return;
        }

        boolean toggleMode = isInstinctToggleModeEnabled();
        while (instinctKeybind.wasPressed()) {
            if (toggleMode) {
                instinctToggleActive = !instinctToggleActive;
            }
        }

        if (!toggleMode) {
            /*
             * 长按模式下不保留本地开关状态。
             * 这样玩家从“开关已开启”切到“长按模式”时，本能会立刻回到按住才生效的语义。
             */
            instinctToggleActive = false;
        }
    }

    /**
     * 返回本地玩家选择的本能键输入模式。
     *
     * <p>该值来自 {@link PlayerInstinctComponent}，由服务端上的 /instinct 指令修改并同步到客户端。
     * 客户端刚进入世界、组件尚未同步完成时，沿用默认的开关模式 true。</p>
     */
    public static boolean isInstinctToggleModeEnabled() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        return player == null || PlayerInstinctComponent.KEY.get(player).isToggleModeEnabled();
    }

    /**
     * 扩展职业应该统一调用这个方法来判断“本能键输入是否处于激活状态”。
     *
     * <p>不要在扩展里直接读取 {@code instinctKeybind.isPressed()} / {@code isDown()}：
     * 直接读物理按键只会得到长按语义，无法跟随玩家通过 /instinct 选择的开关模式。
     * 这个方法只表达输入状态，具体职业是否有资格使用本能仍由各自的角色判断负责。</p>
     */
    public static boolean isInstinctInputActive() {
        if (instinctKeybind == null || MinecraftClient.getInstance().player == null) {
            return false;
        }
        return isInstinctToggleModeEnabled() ? instinctToggleActive : instinctKeybind.isPressed();
    }

    /**
     * 按“角色表里登记的真实职业”取本能透视颜色。
     *
     * <p>这里故意不复用活人那套“杀手红 / 心情色 / 旁观白”的显示逻辑，
     * 因为尸体需要表达的是“死者到底是什么职业”，而不是活着时给本能看的
     * 那套玩法语义。这样原版职业和后续通过 {@code WatheRoles.registerRole(...)}
     * 注册的扩展职业，都会自动继承各自的职业颜色。</p>
     *
     * @param playerUuid 尸体绑定的原玩家 UUID
     * @return 对应职业的 24 位 RGB；如果当前客户端还拿不到该玩家职业，则返回 -1 表示不高亮
     */
    public static int getInstinctRoleHighlight(UUID playerUuid) {
        if (gameComponent == null) return -1;

        Role role = gameComponent.getRole(playerUuid);
        // 职业注册允许带 Alpha 的 ARGB。确认有职业后再去掉 Alpha，避免有效颜色被当成隐藏描边。
        return role == null ? -1 : role.color() & 0x00FFFFFF;
    }

    public static int getInstinctHighlight(Entity target) {
        ensureDefaultInstinctHandlersRegistered();
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return -1;
        }

        if (!TargetVisibilityApi.canRenderEntity(player, target)) {
            /*
             * 隐藏玩家 / 隐藏尸体不应该被本能描边重新暴露。
             * 具体职业如果希望“本体不可见但仍有特殊标记”，应注册更具体的 HUD 或粒子表现，
             * 不要让通用 instinct outline 把不可见规则绕回来。
             */
            return -1;
        }

        InstinctApi.HighlightResult result = InstinctApi.resolveHighlight(player, target);
        return result.action() == InstinctApi.HighlightResult.Action.COLOR ? result.color() : -1;
    }

    public static boolean isInstinctEnabled() {
        ensureDefaultInstinctHandlersRegistered();
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return false;
        }
        return InstinctApi.resolveAvailability(player) == InstinctApi.AvailabilityResult.ENABLE;
    }

    public static int getLockedRenderDistance(boolean ultraPerfMode) {
        return ultraPerfMode ? 2 : 32;
    }

    /**
     * 切到手雷栏位时，在屏幕下方提示当前投掷模式。
     *
     * <p>这里只在“刚切到手雷”那一刻提示一次：
     * 1. 避免玩家一直拿着手雷时每 tick 刷屏；
     * 2. 只要从别的物品切回手雷，就能再次确认当前模式；
     * 3. 如果玩家连续持有同一格手雷，则不重复打扰。</p>
     */
    private static void maybeShowGrenadeThrowModeHint(@NotNull ClientPlayerEntity player) {
        int currentSlot = player.getInventory().selectedSlot;
        boolean isHoldingGrenade = GrenadeApi.isThrowableItem(player.getMainHandStack());
        boolean canUseGrenadeThrowMode = GameFunctions.isPlayerAliveAndSurvival(player);
        if (isHoldingGrenade && canUseGrenadeThrowMode && lastGrenadeSelectedSlot != currentSlot) {
            showGrenadeThrowModeMessage(player, "tip.grenade.current_throw_mode");
            lastGrenadeSelectedSlot = currentSlot;
        } else if (!isHoldingGrenade || !canUseGrenadeThrowMode) {
            lastGrenadeSelectedSlot = -1;
        }
    }

    /**
     * 当本地玩家刚拿出“会对其他局内存活玩家不可见”的物品时，给一次 actionbar 提示。
     *
     * <p>这里故意做成“状态边沿触发”：
     * 1. 第一次拿出隐藏物品时提示；
     * 2. 一直拿着时不重复刷屏；
     * 3. 收起后再次拿出，会重新提示。</p>
     */
    private static void maybeShowHeldItemInvisibilityNotice(@NotNull ClientPlayerEntity player) {
        boolean holdingInvisibleItem = gameComponent != null
                && gameComponent.isRunning()
                && GameFunctions.isPlayerAliveAndSurvival(player)
                && HeldItemInvisibilityApi.hasActiveHiddenHeldItem(player);

        if (holdingInvisibleItem && !wasHoldingInvisibleHeldItem) {
            player.sendMessage(Text.translatable("tip.wathe.held_item_invisible_to_others").formatted(Formatting.GRAY), true);
        }
        wasHoldingInvisibleHeldItem = holdingInvisibleItem;
    }

    public static void showGrenadeThrowModeSwitchMessage(@NotNull PlayerEntity player) {
        showGrenadeThrowModeMessage(player, "tip.grenade.switch_throw_mode");
    }

    public static void showGrenadeThrowModeMessage(@NotNull PlayerEntity player, @NotNull String translationKey) {
        PlayerGrenadeComponent.ThrowMode throwMode = PlayerGrenadeComponent.KEY.get(player).getThrowMode();
        MutableText message = Text.translatable(translationKey, throwMode.getDisplayText()).formatted(Formatting.WHITE);
        player.sendMessage(message, true);
    }
}
