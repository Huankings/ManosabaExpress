package dev.doctor4t.wathe.client.gui.menu;

import dev.doctor4t.wathe.mixin.client.menu.MenuScreenAccess;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.DownloadingTerrainScreen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.OpenToLanScreen;
import net.minecraft.client.gui.screen.ProgressScreen;
import net.minecraft.client.gui.screen.ReconfiguringScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.SleepingChatScreen;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.StatsScreen;
import net.minecraft.client.gui.screen.advancement.AdvancementsScreen;
import net.minecraft.client.gui.screen.ingame.AbstractCommandBlockScreen;
import net.minecraft.client.gui.screen.ingame.BookEditScreen;
import net.minecraft.client.gui.screen.ingame.BookScreen;
import net.minecraft.client.gui.screen.multiplayer.AddServerScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.DirectConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerServerListWidget;
import net.minecraft.client.gui.screen.option.GameOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.pack.PackScreen;
import net.minecraft.client.gui.screen.pack.PackListWidget;
import net.minecraft.client.gui.screen.pack.ExperimentalWarningScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.screen.world.CustomizeBuffetLevelScreen;
import net.minecraft.client.gui.screen.world.CustomizeFlatLevelScreen;
import net.minecraft.client.gui.screen.world.EditGameRulesScreen;
import net.minecraft.client.gui.screen.world.ExperimentsScreen;
import net.minecraft.client.gui.screen.world.LevelLoadingScreen;
import net.minecraft.client.gui.screen.world.PresetsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.screen.world.WorldListWidget;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.client.gui.widget.LockButtonWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.gui.widget.PressableTextWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TabButtonWidget;
import net.minecraft.client.gui.widget.TexturedButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.TextWidget;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** 菜单的输入与绘制共用原生控件实例。每次重建页面都会重新读取原布局。 */
public final class MenuTheme {
    private static final Set<String> MULTIPLAYER_NAVIGATION = Set.of(
            "selectServer.direct", "selectServer.add", "selectServer.edit", "selectServer.delete", "selectServer.select",
            "selectServer.refresh", "gui.back", "gui.cancel");
    private static final Set<String> WORLD_NAVIGATION = Set.of(
            "selectWorld.select", "selectWorld.create", "selectWorld.edit", "selectWorld.recreate",
            "selectWorld.delete", "selectWorld.deleteButton", "gui.back", "gui.cancel");
    private static final Set<String> WORLD_MESSAGES = Set.of(
            "selectWorld.data_read", "selectWorld.resource_load", "createWorld.preparing",
            "menu.savingLevel", "dataPack.validation.working");
    private static final Set<String> CONFIRM_TITLES = Set.of(
            "selectServer.deleteQuestion", "selectWorld.deleteQuestion", "difficulty.lock.title",
            "dataPack.validation.failed");
    private static final Set<String> CONFIRM_CANCEL = Set.of("gui.cancel", "gui.no");
    private static final double BOOT_TIME = animationTime();
    private static final int BOOT_LEAVE = 842;
    private static final int TITLE_CORNERS_ENTER = 380;
    private static final int TITLE_EDGE_PADDING = 8;
    private static final String MUSIC_TOGGLE_KEY = "wathe.menu.music.toggle";
    private static final String FULLSCREEN_KEY = "options.fullscreen";
    private static final boolean REPLAY_PRESENT = FabricLoader.getInstance().isModLoaded("replaymod");
    private static final MenuAudio AUDIO = new MenuAudio();
    private static MenuPreferences preferences = new MenuPreferences();
    private static Page page;
    private static Screen entranceTarget;
    private static boolean bootAccepted;
    private static double bootExitAt = -1;
    private static double bootFrameAt = Double.NaN;
    private static double bootVisualAge = 160;
    private static double currentFrame = Double.NaN;
    private static Pending pending;
    private static Pending queuedAction;
    private static boolean runningAction;
    private static double theatreStarted = -1;
    private static double worldRevealAt = -1;
    private static double lastWorldOrbit = -1;
    private static boolean showingSave;
    private static boolean saveReleasePending;
    private static double saveReleaseAt = -1;
    private static boolean sawWorldLoading;

    private MenuTheme() {
    }

    public static void register() {
        preferences = MenuPreferences.load();
        MenuCanvas.register();
        ExpressJourney.registerSkip();
        ScreenEvents.BEFORE_INIT.register((client, screen, width, height) -> {
            if (page != null && page.screen == screen) {
                releasePage();
            }
        });
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            Kind kind = Kind.of(screen);
            if (kind == null) {
                return;
            }
            addWatheButtons(screen);
            ScreenMouseEvents.allowMouseClick(screen).register((current, x, y, button) -> {
                if (ExpressReturn.skip(current)) return false;
                if (blockingBoot(current)) {
                    if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                        acceptBoot(client);
                    }
                    return false;
                }
                if (current instanceof MenuPackMotion.Host packs && packs.wathe$packMotion().covers(x, y)) {
                    return false;
                }
                if (page != null && page.screen == current) {
                    page.clickX = (float) x;
                    page.clickY = (float) y;
                    page.clickTime = animationTime();
                }
                return pending == null || pending.screen != current;
            });
            ScreenKeyboardEvents.allowKeyPress(screen).register((current, key, scancode, modifiers) -> {
                if (ExpressReturn.skip(current)) return false;
                if (blockingBoot(current)) {
                    // 首启就绪后只有左键或 Enter 能触发蝶印解封。保持拦截其他按键，防止误操作底下的主菜单。
                    if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                        acceptBoot(client);
                    }
                    return false;
                }
                if (key == GLFW.GLFW_KEY_ESCAPE && kind == Kind.CONFIRM && deferConfirmCancel(current)) {
                    return false;
                }
                if (pending != null && pending.screen == current) {
                    if (key == GLFW.GLFW_KEY_ESCAPE) {
                        ExpressReturn.withdraw();
                        pending = null;
                        if (client.world==null) ExpressMotion.sync(current);
                    }
                    return false;
                }
                // 列表 Esc 与返回按钮从同一帧开始减速。确认、直连、Mod 子页仍由它们自己的 close 处理。
                if (key==GLFW.GLFW_KEY_ESCAPE && (current instanceof MultiplayerScreen || current instanceof SelectWorldScreen)
                        && current.shouldCloseOnEsc()) {
                    return !defer(current,null,current::close,false);
                }
                if (key == GLFW.GLFW_KEY_ESCAPE && kind == Kind.PAUSE && current.shouldCloseOnEsc()) {
                    return !defer(current, null, current::close, true);
                }
                return true;
            });
            // 按需监听移除。离开页面即恢复坐标，避免父页面被模组重新打开时继承半途的动画。
            ScreenEvents.remove(screen).register(current -> {
                if (page != null && page.screen == current) {
                    releasePage();
                }
            });
        });
        ClientTickEvents.END_CLIENT_TICK.register(MenuTheme::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            ExpressJourney.cancel();
            ExpressReturn.cancel();
            preferences.save();
            MenuFonts.clear();
        });
    }

    private static void addWatheButtons(Screen screen) {
        // 选项按钮放在标题行一侧，保留视频设置等原版网格和 RuOK 的条件入口。
        List<ClickableWidget> buttons = Screens.getButtons(screen);
        if (screen instanceof TitleScreen && buttons.stream().noneMatch(button -> button instanceof MenuVolumeSlider)) {
            int y = titleAudioY(screen);
            int width = titleVolumeWidth(screen);
            int left = screen.width - width - 12;
            MenuVolumeSlider volume = new MenuVolumeSlider(left, y, width, true);
            Text toggleLabel = Text.translatable(MUSIC_TOGGLE_KEY);
            ButtonWidget mute = ButtonWidget.builder(toggleLabel, button -> {
                preferences.setVolume(preferences.music == 0 ? preferences.lastMusic : 0);
                volume.refreshVolume();
            }).dimensions(left - 19, y + 2, 16, 16)
                    .tooltip(Tooltip.of(toggleLabel)).build();
            buttons.add(volume);
            buttons.add(mute);
            // 右上角沿用 F11 对应的原生窗口操作，若其它模组已有同一翻译键的入口则不重复添加。
            if (buttons.stream().noneMatch(b -> FULLSCREEN_KEY.equals(translationKey(b)))) {
                Text fullscreen = Text.translatable(FULLSCREEN_KEY);
                buttons.add(ButtonWidget.builder(fullscreen, button -> {
                    MinecraftClient c = MinecraftClient.getInstance();
                    c.getWindow().toggleFullscreen();
                    c.options.getFullscreen().setValue(c.getWindow().isFullscreen());
                    c.options.write();
                }).dimensions(screen.width-31, titleTop(screen),19,19).tooltip(Tooltip.of(fullscreen)).build());
            }
        }
        if ((screen instanceof OptionsScreen || screen instanceof TitleScreen)
                && buttons.stream().noneMatch(button -> "wathe.menu.options".equals(translationKey(button)))) {
            ButtonWidget appearance = ButtonWidget.builder(Text.translatable("wathe.menu.options"), button ->
                    MinecraftClient.getInstance().setScreen(new MenuOptionsScreen(screen)))
                    .dimensions(screen.width - 106, screen instanceof TitleScreen ? titleTop(screen) : 8,
                            screen instanceof TitleScreen ? 72 : 98, 20).build();
            buttons.add(appearance);
        }
    }

    private static int titleMargin(Screen screen) {
        double scale = MinecraftClient.getInstance().getWindow().getScaleFactor();
        return (int) Math.ceil(Math.min(29/scale,Math.min(screen.width,screen.height)*.023));
    }

    private static int titleTop(Screen screen) {
        return Math.max(8, titleMargin(screen)+1);
    }

    private static int titleAudioY(Screen screen) {
        // 给最下方版权链接和金线边框分别留出空间。
        return screen.height - Math.max(37,titleMargin(screen)+34);
    }

    static int titleVolumeWidth(Screen screen) {
        return MathHelper.clamp(Math.round(screen.height * .157F), 62, 105);
    }

    static boolean expressControls() {
        if (page == null || page.screen != MinecraftClient.getInstance().currentScreen) return false;
        return page.kind == Kind.TITLE || page.kind == Kind.FORM || page.kind == Kind.LOAD || page.kind == Kind.FAILURE
                || page.screen instanceof MultiplayerScreen || page.screen instanceof SelectWorldScreen
                || page.screen instanceof MenuOptionsScreen;
    }

    private static boolean travelList() {
        return page != null && (page.screen instanceof MultiplayerScreen || page.screen instanceof SelectWorldScreen);
    }

    static ExpressArchive archive() {
        return page!=null && page.screen==MinecraftClient.getInstance().currentScreen?page.archive:null;
    }

    public static int travelRowWidth(EntryListWidget<?> list,int vanilla) {
        var a=archive();
        return a==null?vanilla:a.widthFor(list,vanilla);
    }

    public static boolean travelRows(EntryListWidget<?> list) {
        return page!=null && page.archive!=null && page.archive.list==list && drawing(page.screen);
    }

    public static float rowOpacity(EntryListWidget<?> list,int index) {
        return travelRows(list)?(float)page.archive.opacity(index):1;
    }

    public static float rowDrop(EntryListWidget<?> list,int index) {
        if (reducedMotion() || !travelRows(list)) return 0;
        return (1-rowOpacity(list,index))*page.screen.height*.0204F;
    }

    public static boolean scanningRow(EntryListWidget<?> list,DrawContext ctx,int index,int y,int height) {
        return travelRows(list) && page.archive.scan(ctx,index,y,height);
    }

    public static boolean movingRows(EntryListWidget<?> list) {
        return travelRows(list) && (ExpressMotion.turning() || ExpressReturn.landing(page.screen)
                || ExpressMotion.actions()<1 || ExpressMotion.row(6,false)<1);
    }

    /** 只供当前名册的文字测宽使用，第三方列表必须保留自己的几何信息。 */
    public static int currentArchiveWidth() {
        var current=archive();
        return current==null?0:current.list.getRowWidth();
    }

    static boolean isTitleUtility(ClickableWidget widget) {
        String key = translationKey(widget);
        return "wathe.menu.options".equals(key) || "title.credits".equals(key)
                || MUSIC_TOGGLE_KEY.equals(key) || FULLSCREEN_KEY.equals(key);
    }

    static MenuPreferences preferences() {
        return preferences;
    }

    static long now() {
        return Util.getMeasuringTimeMs();
    }

    private static double animationTime() {
        return Util.getMeasuringTimeNano() / 1_000_000.0;
    }

    public static double frameTime() {
        return Double.isNaN(currentFrame) ? animationTime() : currentFrame;
    }

    public static void screenChanging(Screen from, Screen to) {
        ExpressJourney.changing(to);
        ExpressReturn.changing(to);
        // 选项的父页与子页返回的都是同一个 OptionsScreen 实例。按真实来源判断进场，
        // 分辨主菜单 / 暂停菜单打开、子页返回以及窗口重排，避免返回时整组按钮再飞一次。
        boolean enteringOptions = to instanceof OptionsScreen && from != to
                && from == ((MenuScreenAccess.OptionsParent) to).wathe$optionsParent();
        // 返回主界面时即使复用原 TitleScreen，也只在首次绘制启动边角进场。首启与窗口重排走各自的流程。
        boolean returningToTitle = bootAccepted && to instanceof TitleScreen && from != null && !(from instanceof TitleScreen);
        entranceTarget = enteringOptions || returningToTitle ? to : null;
    }

    public static boolean deferOptionsClose(OptionsScreen screen) {
        if (runningAction || page == null || page.screen != screen) {
            return false;
        }
        return defer(screen, null, screen::close, false);
    }

    public static boolean lowDetail() {
        return preferences.lowDetail;
    }

    public static boolean reducedMotion() {
        return preferences.reducedMotion;
    }

    /** 辅助功能页显示玩家实际保存的选择。减少动态只约束本次播放，不改写偏好。 */
    public static boolean completeTransitions() {
        return preferences.completeTransitions;
    }

    public static void setCompleteTransitions(boolean enabled) {
        if (preferences.completeTransitions == enabled) return;
        preferences.completeTransitions = enabled;
        preferences.changed();
        // 与连续拖动的音量不同，开关只写一次。玩家切换后立刻进入世界、关闭窗口也能持久化。
        preferences.save();
    }

    private static double bootArtTime() {
        if (bootExitAt >= 0) {
            return bootVisualAge + bootElapsed();
        }
        double now = frameTime();
        // 从玩家实际看到的第一帧计时，接续到「点击进入」阶段。资源应用可能短暂阻塞渲染线程；
        // 限制阻塞后的单帧跳跃。就绪时弧线展成两道金线，蝶印和列车持续运动到下一页。
        if (!Double.isNaN(bootFrameAt)) {
            bootVisualAge += MathHelper.clamp(now - bootFrameAt, 0, 64);
        }
        bootFrameAt = now;
        return bootVisualAge;
    }

    public static void beginFrame(MinecraftClient client) {
        // 只在实际渲染一帧时采样。位姿、滚动、色带与离场共用这个时刻，与 20 Hz 游戏 tick 解耦。
        currentFrame = animationTime();
        if (client.world==null && (client.currentScreen!=null || client.getOverlay()!=null)) {
            ExpressMotion.frame(currentFrame);
        }
        if (!bootAccepted && (client.world != null
                || (bootExitAt >= 0 && client.getOverlay() == null && bootElapsed() >= bootDuration()))) {
            bootAccepted = true;
        }
    }

    public static void endFrame(MinecraftClient client) {
        double time = frameTime();
        currentFrame = Double.NaN;
        Pending action = pending;
        if (action == null) {
            return;
        }
        if (client.currentScreen != action.screen || client.getOverlay() != null) {
            ExpressReturn.withdraw();
            pending = null;
        } else if (queuedAction != action && time - action.start >= action.duration) {
            queuedAction = action;
            // 完整的最后一帧交给当前界面。排队在客户端循环处理切页或保存，避免渲染回调内拆除控件。
            client.send(() -> finishAction(client, action));
        }
    }

    private static void finishAction(MinecraftClient client, Pending action) {
        if (queuedAction == action) {
            queuedAction = null;
        }
        if (pending != action || client.currentScreen != action.screen || client.getOverlay() != null) {
            return;
        }
        pending = null;
        runningAction = true;
        try {
            if (action.button == null || (action.button.active && action.button.visible)) {
                action.run.run();
            }
        } finally {
            // 取消退出、被其他模组改写按钮或转去举报确认时，未提交的封皮必须马上撤下。
            ExpressReturn.withdraw();
            runningAction = false;
        }
    }

    public static boolean usesMenuFrameLimit(MinecraftClient client) {
        // 原版把无世界的屏幕和覆盖层固定在 60 FPS。主题界面使用玩家已有的帧率上限，
        // 并保留垂直同步、后台窗口策略以及其他未接管界面的原版行为。
        return client.world == null && client.isWindowFocused()
                && (client.getOverlay() instanceof SplashOverlay || Kind.of(client.currentScreen) != null);
    }

    private static boolean blockingBoot(Screen screen) {
        return screen instanceof TitleScreen && !bootAccepted;
    }

    private static int bootDuration() {
        return preferences.reducedMotion ? 150 : BOOT_LEAVE;
    }

    private static double bootElapsed() {
        return bootExitAt < 0 ? -1 : Math.max(0, ExpressMotion.confirmed()*1000);
    }

    public static boolean drawBootIfWaiting(Screen screen, DrawContext context) {
        var client = MinecraftClient.getInstance();
        if (client.currentScreen != screen || !blockingBoot(screen)
                || (client.getOverlay() == null && bootExitAt >= 0)) {
            return false;
        }
        // 首启覆盖层有时直接调用 TitleScreen.render。覆盖层仍在时由它负责绘制，不重复提交旧界面。
        if (client.getOverlay() == null) {
            MenuArt.boot(context, screen.width, screen.height, bootArtTime(), true, bootElapsed(), 1);
        }
        return true;
    }

    private static void acceptBoot(MinecraftClient client) {
        if (!bootAccepted && bootExitAt < 0 && client.getOverlay() == null) {
            bootArtTime();
            bootExitAt = animationTime();
            ExpressMotion.confirm();
        }
    }

    private static void tick(MinecraftClient client) {
        long time = now();
        preferences.tick(time);
        MenuNavigation.tick(client);
        if (client.currentScreen instanceof DownloadingTerrainScreen || client.currentScreen instanceof LevelLoadingScreen) {
            sawWorldLoading = true;
        } else if (client.currentScreen != null) {
            sawWorldLoading = false;
            worldRevealAt = -1;
        }
        AUDIO.tick(client, ownsTitleMusic(client) && bootAccepted && client.getOverlay() == null, preferences.music);
    }

    public static boolean ownsTitleMusic(MinecraftClient client) {
        Kind kind = Kind.of(client.currentScreen);
        if (client.world != null || kind == null || kind == Kind.LOAD || kind == Kind.PAUSE) {
            return false;
        }
        return pending == null || pending.screen != client.currentScreen || !pending.enteringWorld;
    }

    public static boolean smoothMenuList(EntryListWidget<?> list) {
        return !preferences.reducedMotion && decoratesList(list);
    }

    public static float listEase(double elapsed, int duration) {
        // 三次减速曲线有明显的起步速度，并在落位时减速到零。滚轮、同栏换序和跨栏飞行共用。
        return MenuArt.easeOut(MenuArt.clampProgress(elapsed, duration));
    }

    public static Object menuRowIdentity(Object entry) {
        if (entry instanceof MultiplayerServerListWidget.ServerEntry server) {
            // 同地址同名称的两条收藏也能区分，原版换序沿用各自的 ServerInfo 实例。
            return server.getServer();
        }
        if (entry instanceof PackListWidget.ResourcePackEntry pack) {
            return pack.getName();
        }
        return entry;
    }

    public static void beforeScreenRender(Screen screen, DrawContext context, int mouseX, int mouseY) {
        if (MinecraftClient.getInstance().currentScreen != screen) {
            return;
        }
        Kind kind = Kind.of(screen);
        if (kind == null) {
            return;
        }
        if (page == null || page.screen != screen) {
            releasePage();
            page = new Page(screen, kind, frameTime());
            if (theatreStarted < 0) {
                theatreStarted = page.startedAt;
            }
        }
        // 页面实例切换不重置舞台。只有前台菜单参与，防止游戏内选项、重生或换维度错误地改变星盘目标。
        if (pending==null && MinecraftClient.getInstance().world==null && kind!=Kind.LOAD) {
            ExpressMotion.sync(screen);
        }
        page.mouseX = mouseX;
        page.mouseY = mouseY;
        page.layout(frameTime());
        if (screen instanceof DownloadingTerrainScreen || screen instanceof LevelLoadingScreen) {
            sawWorldLoading = true;
        }
    }

    public static void afterScreenRender(Screen screen, DrawContext context) {
        if (MinecraftClient.getInstance().currentScreen != screen || page == null || page.screen != screen) {
            return;
        }
        double time = frameTime();
        double age = time - page.startedAt;
        MenuNavigation.restore(screen);
        if (page.kind==Kind.TITLE || page.archive!=null) {
            ExpressDraw art=new ExpressDraw(context,screen.width,screen.height);
            if (page.archive!=null) page.archive.mark(art);
            ExpressArchive.ribbon(art);
        }
        // 保存有时只显示一帧。第一帧目标页面才开始计时，既能接续保存画面，也不推迟原版切页和输入。
        if (saveReleasePending) {
            saveReleasePending = false;
            saveReleaseAt = MinecraftClient.getInstance().getOverlay() == null ? time : -1;
        }
        if (saveReleaseAt >= 0 && MinecraftClient.getInstance().getOverlay() == null) {
            double elapsed = time - saveReleaseAt;
            if (elapsed >= MenuGalaxyParticles.RELEASE_MS) {
                saveReleaseAt = -1;
            } else {
                MenuGalaxyParticles.loading(context, screen.width, screen.height, lastWorldOrbit + elapsed, elapsed);
            }
        }
        if (page.kind == Kind.COMPAT) {
            // Sodium/Reese 等可以直接绘制背景。只在边缘补框，内部面板和模组标志优先。
            MenuArt.frame(context, screen.width, screen.height, 0x967E4A6A);
        }
        if (!travelList() && page.kind != Kind.TITLE && page.kind != Kind.LOAD && page.kind != Kind.PAUSE
                && !(screen instanceof OptionsScreen) && age < 180) {
            int overlay = MenuArt.opacity(0x62160A1A, 1 - MenuArt.easeOut(MenuArt.clampProgress(age, 180)));
            context.fill(0, 0, screen.width, screen.height, overlay);
        }
        if (pending != null && pending.screen == screen && !ExpressMotion.turning() && !pending.enteringWorld
                && page.kind != Kind.TITLE && page.kind != Kind.PAUSE
                && !(screen instanceof OptionsScreen)) {
            float fade = MenuArt.smooth(MenuArt.clampProgress(time - pending.start, pending.duration));
            context.fill(0, 0, screen.width, screen.height, MenuArt.opacity(0x7D160A1A, fade));
        }
    }

    public static boolean renderBackground(Screen screen, DrawContext context) {
        if (page == null || page.screen != screen) {
            return false;
        }
        double elapsed = frameTime() - page.startedAt;
        if (page.kind == Kind.LOAD) {
            renderLoadingBackground(screen, context);
            return true;
        }
        boolean world = MinecraftClient.getInstance().world != null;
        if (page.kind == Kind.PAUSE && world) {
            float entrance = MenuArt.easeOut(MenuArt.clampProgress(elapsed, 340));
            float departure = pending == null ? 0 : MenuArt.smooth(MenuArt.clampProgress(frameTime() - pending.start, pending.duration));
            float alpha = Math.min(entrance, 1 - departure);
            MenuCanvas.surface(context, 0, 0, screen.width, screen.height, MenuCanvas.IN_GAME, 0, 0, alpha);
            MenuArt.frame(context, screen.width, screen.height, MenuArt.opacity(0xC6C88CA3, alpha));
            return true;
        }
        if (world) {
            // 世界中的选项、模组配置和存档确认只加原有暗幕，不把夜景盖到游戏世界上。
            MenuCanvas.surface(context, 0, 0, screen.width, screen.height, MenuCanvas.IN_GAME, 0, 0, 1);
            MenuArt.frame(context, screen.width, screen.height, 0xC6C88CA3);
        } else {
            double artAge = bootExitAt >= 0 ? bootArtTime() : frameTime() - theatreStarted;
            double glow = preferences.reducedMotion ? 0
                    : 1 - ExpressDraw.smooth(frameTime() - Math.max(page.clickTime,page.accentAt), 60, 610);
            // 确认后的第一帧起就在真实标题页接续同一舞台，主标始终使用原型艺术字图集。
            ExpressScene.menu(context, screen.width, screen.height, artAge, page.titleButtonsTop,
                    page.kind == Kind.TITLE, blockingBoot(screen) ? bootElapsed() : -1, glow, page.mouseX, page.mouseY,
                    REPLAY_PRESENT && travelList(), page.kind == Kind.COMPAT);
        }
        if (page.kind == Kind.TITLE) {
            drawTitleAudioPanel(context, screen, page.audioPanelPose());
        } else if (page.kind == Kind.FORM || page.kind == Kind.FAILURE) {
            drawFormPanel(screen, context);
        } else if (screen instanceof MenuOptionsScreen) {
            MenuCanvas.surface(context, screen.width*.5F-115, screen.height*.5F-93, 230, 159,
                    MenuCanvas.EXPRESS_PANEL, 0, 0, .98F);
        } else if (page.kind == Kind.CONFIRM) {
            int width = confirmPanelWidth(screen);
            int titleY = ((MenuScreenAccess.Confirmation) screen).wathe$confirmTitleY();
            int buttonBottom = page.order.stream().mapToInt(position -> position.widget.getY() + position.widget.getHeight())
                    .max().orElse(titleY + 64);
            // 底板、正文和按钮共用纵向位移，短转场里不会让按钮从边框里脱开。
            MenuCanvas.surface(context, (screen.width - width) / 2F, titleY - 15 + confirmOffset(screen),
                    width, buttonBottom - titleY + 28, MenuCanvas.CARD, .21F, hue(8600), .97F);
        }
        return true;
    }

    private static void drawTitleAudioPanel(DrawContext context, Screen screen, Pose pose) {
        int volumeWidth = titleVolumeWidth(screen);
        var matrices = context.getMatrices();
        matrices.push();
        try {
            // 外框、滑块与静音键使用同一个飞行位姿，进出场时保持各自在面板里的相对位置。
            pose.apply(context);
            // 只给音量条背后一层柔和暗衬，避免原面板盖住湖面。滑块范围与原生输入值保持一致。
            ExpressDraw g = new ExpressDraw(context, screen.width, screen.height);
            g.glow(screen.width - volumeWidth*.52 - 22, titleAudioY(screen) + 11,
                    volumeWidth*.95, 0x10091D, .67, .36);
        } finally {
            matrices.pop();
        }
    }

    private static void drawFormPanel(Screen screen, DrawContext context) {
        int left = screen.width;
        int right = 0;
        int top = screen.height;
        int bottom = 0;
        // 按字段真实布局定位外框，保留 ReplayMod 可能增加的录制选项空间。
        for (var child : screen.children()) {
            if (child instanceof ClickableWidget widget && widget.visible
                    && (widget.getWidth() >= 100 || page.kind == Kind.FAILURE)) {
                left = Math.min(left, widget.getX());
                right = Math.max(right, widget.getX() + widget.getWidth());
                top = Math.min(top, widget.getY());
                bottom = Math.max(bottom, widget.getY() + widget.getHeight());
            }
        }
        if (right > left && bottom > top) {
            // 给原版字段名留出上边距。失败页直接包住原版错误详情、报告和返回按钮，不替换其回调。
            int above = Math.max(1, top - 23);
            MenuCanvas.surface(context, left - 13F, above, right - left + 26F, bottom - above + 12F,
                    MenuCanvas.EXPRESS_PANEL, .14F, hue(8000), .98F);
        }
    }

    public static boolean renderNativeHeading(DrawContext context, Text title, int x, int y) {
        if (page == null || MinecraftClient.getInstance().currentScreen != page.screen
                || !title.equals(page.screen.getTitle()) || x != page.screen.width / 2 || y > (page.kind == Kind.WORLD ? 58 : 32)
                || (page.kind != Kind.OPTIONS && page.kind != Kind.FORM && page.kind != Kind.LIST && page.kind != Kind.WORLD)) {
            return false;
        }
        if (page.archive!=null && MenuFonts.canStyle(title)) {
            page.archive.heading(context);
            return true;
        }
        if (travelList() && MenuFonts.canStyle(title)) {
            ExpressDraw g = new ExpressDraw(context, page.screen.width, page.screen.height);
            double size = MathHelper.clamp(page.screen.height * .046F, 11, 14);
            boolean worlds = page.screen instanceof SelectWorldScreen;
            g.label(title.getString(), x, worlds ? 12 : 16, page.screen.width - 64, size, 0xFFFFE9D3, true, true);
            // 单人页的搜索框从 y=22 开始，装饰只能留在标题两侧，禁止压入输入区域。
            if (worlds) {
                g.push().move(x,12).scale(.38);
                ExpressScene.ornaments(g,0,Math.min(246,MenuFonts.width(title.getString(),(float)size,true,true)*1.4+18),65,1);
                g.pop();
                return true;
            }
            g.push().move(x, 26).scale(.38);
            ExpressScene.ornaments(g, 0, 14, 78, 1.3);
            g.centered(ExpressSprite.GEM, 0, 0, 10, 12, 0xFFFFD497);
            g.pop();
            return true;
        }
        return MenuFonts.center(context, title, x, y - 3.0F, page.screen.width - 22, 13.4F,
                true, true, 0xFFFCE8EE);
    }

    public static boolean renderThemedText(DrawContext context, TextWidget widget, float alignment) {
        if (page == null || MinecraftClient.getInstance().currentScreen != page.screen) {
            return false;
        }
        Text text = widget.getMessage();
        if (page.kind == Kind.FAILURE && text.equals(page.screen.getTitle()) && MenuFonts.canStyle(text)) {
            return MenuFonts.center(context, text, page.screen.width*.5F, widget.getY()-3,
                    page.screen.width-40, 13, true, true, 0xFFFFD69F);
        }
        if (page.screen instanceof ReconfiguringScreen && ExpressJourney.active() && text.equals(page.screen.getTitle())) {
            return true; // 仅隐藏重复绘制的文本；原生读屏、断开按钮和网络 tick 不变。
        }
        if ((page.kind == Kind.PAUSE || page.kind == Kind.WORLD) && text.equals(page.screen.getTitle())) {
            // 暂停标题是独立 TextWidget，不经过 drawCenteredTextWithShadow。保留其原生占位，
            // 由同一组飞行动画平移它，文字仍以屏幕中央对齐。
            return MenuFonts.center(context, text, page.screen.width * .5F, widget.getY() - 2,
                    page.screen.width - 22, 13.4F, true, true, MenuArt.opacity(0xFFFCE8EE,widgetOpacity(widget)));
        }
        if (!(page.screen instanceof CreateWorldScreen) || !MenuFonts.canStyle(text)) {
            return false;
        }
        float width = Math.min(widget.getWidth(), MenuFonts.width(text.getString(), 8.6F, false, true));
        return width > 0 && MenuFonts.center(context, text,
                widget.getX() + (widget.getWidth() - width) * alignment + width * .5F,
                widget.getY(), width, 8.6F, false, true, 0xFFF1DDE8);
    }

    public static boolean renderTitleEdition(DrawContext context, String edition, int x, int y) {
        if (page == null || page.kind != Kind.TITLE || MinecraftClient.getInstance().currentScreen != page.screen
                || x > 7 || y < page.screen.height - 20 || !edition.startsWith("Minecraft")) {
            return false;
        }
        // 在 Mod Menu 完成版本文字改写后绘制，所以运行时的模组计数会照常显示。
        float width = Math.min(page.screen.width - 135F, MenuFonts.width(edition, 5.7F, false, true));
        int inset = titleTop(page.screen)+4;
        MenuCanvas.ornament(context, inset+2, inset, 7, 7, 340, 512, 128, 128, 0xFFF3C495);
        return MenuFonts.center(context, edition, inset+12 + width * .5F, inset, width, 5.7F,
                false, true, 0xFFE9CCB8, 1);
    }

    public static boolean renderTitleLink(PressableTextWidget button, DrawContext context) {
        if (page == null || page.kind != Kind.TITLE || !page.widgets.containsKey(button)
                || !"title.credits".equals(translationKey(button))) {
            return false;
        }
        String credits = button.getMessage().getString();
        float width = Math.min(button.getWidth(), MenuFonts.width(credits, 6F, false, false));
        return MenuFonts.center(context, credits, button.getX() + button.getWidth() - width * .5F,
                button.getY(), width, 6F, false, false, button.isHovered() ? 0xFFF8D5E2 : 0xFF9B8497, 1);
    }

    public static boolean renderingThemedTitle(Screen screen) {
        return page != null && page.screen == screen && screen instanceof TitleScreen;
    }

    private static void renderLoadingBackground(Screen screen, DrawContext context) {
        double now = frameTime();
        double age = page == null ? 0 : now - page.startedAt;
        Text status = page != null && page.status != null ? page.status : screen.getTitle();
        if (ExpressJourney.loading(screen, context, status, page == null ? -1 : page.worldPercent)) return;
        double changeAge = page == null || page.status == null ? age : now - page.statusAt;
        // 局内切维度、重生等不属于一次新的进服，继续沿用原星系。
        lastWorldOrbit = now - BOOT_TIME;
        MenuArt.loading(context, screen.width, screen.height, status, lastWorldOrbit, changeAge, -1);
    }

    public static void noteConnectionStatus(Screen screen, Text status) {
        if (page != null && page.screen == screen && !status.equals(page.status)) {
            page.status = status;
            page.statusAt = frameTime();
        }
    }

    public static void beginConnection(String displayName) {
        // 原版已检查重复连接，并即将清理旧世界。此时开始便能覆盖中间那张短暂的原版进度页。
        ExpressJourney.begin(displayName);
    }

    public static void setWorldPercent(Screen screen, int percent) {
        if (page != null && page.screen == screen) page.worldPercent = MathHelper.clamp(percent, 0, 100);
    }

    public static boolean drawingTrial(Screen screen) {
        return renderingLoadingScreen(screen) && ExpressJourney.active();
    }

    public static boolean isWorldPreparation(Screen screen) {
        if (!(screen instanceof MessageScreen) || !(screen.getTitle().getContent() instanceof TranslatableTextContent text)) {
            return false;
        }
        return WORLD_MESSAGES.contains(text.getKey());
    }

    public static boolean isMenuConfirmation(Screen screen) {
        // ConfirmScreen 被多条游戏流程共用。根据稳定的翻译键接入当前菜单的确认页，保留各自的警告与回调。
        return screen instanceof ConfirmScreen && screen.getTitle().getContent() instanceof TranslatableTextContent text
                && CONFIRM_TITLES.contains(text.getKey());
    }

    public static int confirmPanelWidth(Screen screen) {
        // 小窗也给居中确认框留出背景边距，正文与两个原生按钮按同一个可用宽度重新排版。
        return Math.min(354, Math.round(screen.width * .79F));
    }

    public static float confirmOffset(Screen screen) {
        if (preferences.reducedMotion || page == null || page.screen != screen || page.kind != Kind.CONFIRM) {
            return 0;
        }
        double time = frameTime();
        if (pending != null && pending.screen == screen) {
            float origin = (1 - MenuArt.easeOut(MenuArt.clampProgress(pending.start - page.startedAt, 230))) * 16;
            return origin + 14 * MenuArt.smooth(MenuArt.clampProgress(time - pending.start, pending.duration));
        }
        return (1 - MenuArt.easeOut(MenuArt.clampProgress(time - page.startedAt, 230))) * 16;
    }

    public static boolean renderConfirmTitle(DrawContext context, Screen screen, Text title, int x, int y) {
        return MenuFonts.center(context, title, x, y - 2, confirmPanelWidth(screen) - 24,
                13.8F, true, true, 0xFFFCE8EE);
    }

    private static boolean deferConfirmCancel(Screen screen) {
        if (page == null || page.screen != screen) {
            return false;
        }
        for (Position position : page.order) {
            if (position.widget instanceof ButtonWidget button && button.active
                    && CONFIRM_CANCEL.contains(translationKey(button))) {
                if (pending != null && pending.screen == screen) {
                    if (pending.button == button) {
                        return true;
                    }
                    pending = null; // Esc 优先取消尚未执行的删除，仍然走原生取消按钮的回调。
                }
                return defer(screen, button, button::onPress, false);
            }
        }
        return false;
    }

    public static void renderWorldPreparation(Screen screen, DrawContext context, int mouseX, int mouseY) {
        // 原版在创建、读取和保存期间可能同步绘制 MessageScreen。主题只接管这一帧的显示，
        // 原有阻塞点和完成时机照常执行，保存也不会因为动效额外延迟。
        beforeScreenRender(screen, context, mouseX, mouseY);
        // 只记录实际显示过的保存画面，避免连接取消、数据包验证失败等路径带出一组无关粒子。
        showingSave = screen.getTitle().getContent() instanceof TranslatableTextContent text
                && "menu.savingLevel".equals(text.getKey());
        if (!showingSave && ExpressJourney.loading(screen, context, worldMessage(screen), -1)) return;
        lastWorldOrbit = frameTime() - BOOT_TIME;
        MenuArt.loading(context, screen.width, screen.height, worldMessage(screen), lastWorldOrbit, Double.POSITIVE_INFINITY, -1);
    }

    public static boolean drawLeaving(Screen screen, DrawContext context) {
        return ExpressReturn.preparation(screen,context);
    }

    private static Text worldMessage(Screen screen) {
        Text title = screen.getTitle();
        return title.getContent() instanceof TranslatableTextContent text && "selectWorld.resource_load".equals(text.getKey())
                ? Text.translatable("selectWorld.data_read") : title;
    }

    public static void resetWorldPreparation(Screen next) {
        // 只允许从保存界面接到正常返回页，后续切页立即清理。失败页和其他重载不借用保存退场。
        saveReleasePending = !ExpressReturn.active() && showingSave && (next instanceof TitleScreen || next instanceof SelectWorldScreen
                || next instanceof MultiplayerScreen);
        saveReleaseAt = -1;
        showingSave = false;
    }

    public static void renderSplash(DrawContext context, boolean startup, float progress, double age, double finishing) {
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        if (startup) {
            MenuArt.boot(context, width, height, bootArtTime(), false, -1, progress);
            return;
        } else {
            if (finishing < 0) {
                // 这是独立的加载画布。原菜单、游戏画面与 GUI 缓冲层都不能透到正在加载的画面里。
                context.fill(0, 0, width, height, 0xFF0C080F);
            }
            Screen screen = MinecraftClient.getInstance().currentScreen;
            boolean worldMessage = isWorldPreparation(screen);
            Text status = worldMessage ? worldMessage(screen) : MenuArt.reloadText();
            MenuArt.loading(context, width, height, status, age, worldMessage ? Double.POSITIVE_INFINITY : age, finishing);
            if (finishing >= 0) {
                return;
            }
        }
        int half = Math.min(70, width / 5);
        int x = width / 2 - half;
        int y = height * 89 / 100;
        MenuCanvas.surface(context, x, y, half * 2F, 1.4F, MenuCanvas.TRACK, 0, 0, .80F);
        MenuCanvas.surface(context, x, y, half * 2F * progress, 1.4F, MenuCanvas.TRACK_FILL, 0, hue(3700), 1);
    }

    public static boolean renderingLoadingScreen(Screen screen) {
        return page != null && page.screen == screen && page.kind == Kind.LOAD;
    }

    public static void afterGameRender(MinecraftClient client) {
        if (ExpressReturn.active()) ExpressReturn.afterFrame(client,frameTime());
        if (client.currentScreen != null || client.getOverlay() != null || client.world == null) {
            return;
        }
        double time = frameTime();
        if (ExpressJourney.reveal(client, time)) {
            // 同一次入场只有一个揭幕。不能在蝶群结束后再触发旧版星系下拉。
            sawWorldLoading = false;
            worldRevealAt = -1;
            return;
        }
        if (sawWorldLoading && worldRevealAt < 0) {
            sawWorldLoading = false;
            worldRevealAt = time;
        }
        if (worldRevealAt < 0) {
            return;
        }
        int duration = preferences.reducedMotion ? 125 : 600;
        float progress = MenuArt.clampProgress(time - worldRevealAt, duration);
        if (progress >= 1) {
            worldRevealAt = -1;
            return;
        }
        DrawContext context = new DrawContext(client, client.getBufferBuilders().getEntityVertexConsumers());
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        float top = preferences.reducedMotion ? 0 : MenuArt.smooth(progress) * height;
        MenuCanvas.surface(context, 0, top, width, height - top, MenuCanvas.BOOT, 0, 0,
                preferences.reducedMotion ? 1 - progress : 1);
        if (!preferences.reducedMotion) {
            context.enableScissor(0, (int) Math.floor(top), width, height);
            try {
                // 从最后真正画出的轨道位置散开，跨过世界构建阻塞的时间；保留揭幕裁剪，避免飞入游戏 HUD。
                double elapsed = time - worldRevealAt;
                MenuGalaxyParticles.loading(context, width, height, lastWorldOrbit + elapsed, elapsed);
            } finally {
                context.disableScissor();
            }
        }
        context.draw();
    }

    public static boolean interceptButton(ButtonWidget button) {
        if (page == null || page.screen != MinecraftClient.getInstance().currentScreen || runningAction
                || !page.widgets.containsKey(button) || !button.active) {
            return false;
        }
        if (blockingBoot(page.screen)) {
            return true;
        }
        String key = translationKey(button);
        // 第三方页面的内部提交、切换和原生警告保持即时。只延迟已识别的导航入口。
        boolean defer = switch (page.kind) {
            case TITLE -> !MUSIC_TOGGLE_KEY.equals(key) && !FULLSCREEN_KEY.equals(key);
            case PAUSE -> !key.isEmpty() || button.getClass().getName().contains("replaymod");
            case LIST -> page.screen instanceof MultiplayerScreen
                    ? MULTIPLAYER_NAVIGATION.contains(key) : WORLD_NAVIGATION.contains(key);
            case FORM -> "gui.cancel".equals(key) || "selectServer.select".equals(key) || "addServer.add".equals(key);
            case CONFIRM -> true;
            case COMPAT -> "gui.done".equals(key) || "gui.back".equals(key) || "gui.cancel".equals(key);
            default -> false;
        };
        if (!defer) {
            return false;
        }
        boolean enters = "selectServer.select".equals(key) || "selectWorld.select".equals(key);
        return defer(page.screen, button, button::onPress, enters);
    }

    static String translationKey(ClickableWidget button) {
        return button.getMessage().getContent() instanceof TranslatableTextContent content ? content.getKey() : "";
    }

    private static boolean defer(Screen screen, ButtonWidget button, Runnable run, boolean enteringWorld) {
        if (pending != null) {
            return true;
        }
        if (page == null || page.screen != screen || MinecraftClient.getInstance().getOverlay() != null) {
            return false;
        }
        int x = button == null ? screen.width / 2 : button.getX() + button.getWidth() / 2;
        int y = button == null ? screen.height / 2 : button.getY() + button.getHeight() / 2;
        var order = new ArrayList<>(page.order);
        IdentityHashMap<ClickableWidget, Integer> ranks = new IdentityHashMap<>();
        order.sort(Comparator.comparingLong(position -> position.widget == button ? -1 : position.distanceSquared(x, y)));
        for (int i = 0; i < order.size(); i++) {
            ranks.put(order.get(i).widget, i);
        }
        boolean switchList=MinecraftClient.getInstance().world==null &&
                ExpressMotion.navigate(screen,button==null?"gui.back":translationKey(button));
        if (enteringWorld && page.archive!=null) ExpressMotion.toJourney();
        int duration = preferences.reducedMotion ? 95 : switchList ? (page.kind==Kind.TITLE?191:164) : switch (page.kind) {
            case TITLE -> 194; // 网页的短上移离场，不能再等待旧版逐按钮横飞。
            case PAUSE -> scatterDuration(ranks.size());
            case OPTIONS -> scatterDuration(ranks.size());
            case LIST, FORM, CONFIRM -> enteringWorld ? 285 : 185;
            default -> 155;
        };
        double time = animationTime();
        float rippleX = x;
        float rippleY = y;
        if (button != null && time - page.clickTime < 130 && button.isMouseOver(page.clickX, page.clickY)) {
            var pose = pose(button);
            rippleX = pose.localX(page.clickX, page.clickY);
            rippleY = pose.localY(page.clickX, page.clickY);
        }
        pending = new Pending(screen, button, run, time, duration, rippleX, rippleY, enteringWorld, ranks);
        if (page.kind==Kind.PAUSE && button!=null &&
                ("menu.returnToMenu".equals(translationKey(button)) || "menu.disconnect".equals(translationKey(button)))) {
            ExpressReturn.preview();
        }
        return true;
    }

    private static int scatterDuration(int count) {
        return 205 + Math.min(10, Math.max(0, count - 1)) * 12;
    }

    public static boolean renderButton(PressableWidget button, DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        Screen screen = client.currentScreen;
        if (isInGameButton(screen, button)) {
            // 游戏内按钮沿用原版布局、焦点与回调，只在原位置绘制菜单材质和状态。
            float hover = button.active && button.isHovered() ? 1 : 0;
            MenuCanvas.surface(context, button.getX(), button.getY(), button.getWidth(), button.getHeight(),
                    button.active ? MenuCanvas.GLASS : MenuCanvas.DISABLED, hover, hue(9000), 1);
            drawKeyboardFocus(context, button, 1);
            button.drawMessage(context, client.textRenderer, button.active ? 0xFFF6EDF5 : 0xFFC0B8C1);
            return true;
        }
        if (page == null || screen != page.screen || !isTextButton(button)) {
            return false;
        }
        float highlight = button.active ? highlight(button) : 0;
        float opacity=widgetOpacity(button);
        int x = button.getX();
        int y = button.getY();
        int width = button.getWidth();
        int height = button.getHeight();
        String key = translationKey(button);
        int style = !button.active ? MenuCanvas.DISABLED
                : key.equals("menu.multiplayer") || key.equals("selectServer.select")
                || key.equals("selectWorld.select") || page.kind == Kind.CONFIRM && (key.endsWith(".deleteButton")
                || key.equals("gui.yes"))
                ? MenuCanvas.PRIMARY : MenuCanvas.GLASS;
        float phase = hue(highlight < .05F ? 9000 : 2400);
        boolean express = expressControls();
        boolean quiet = page.kind == Kind.TITLE && (MUSIC_TOGGLE_KEY.equals(key)
                || "wathe.menu.options".equals(key) || FULLSCREEN_KEY.equals(key));
        int material = !express ? style : !button.active ? MenuCanvas.EXPRESS_DISABLED
                : quiet ? MenuCanvas.EXPRESS_QUIET : style == MenuCanvas.PRIMARY ? MenuCanvas.EXPRESS_PRIMARY : MenuCanvas.EXPRESS;
        MenuCanvas.surface(context, x, y, width, height, material, highlight, phase, opacity);
        if (page.kind == Kind.TITLE && !quiet && button.active && width >= 100
                && button.getMessage().getString().length() <= 14) {
            // 只修饰主行，第三方图标和 Mod Menu 的更新徽记保留原生区域。
            ExpressDraw g = new ExpressDraw(context, screen.width, screen.height);
            g.fade(opacity);
            double s = height / 58.5;
            double space = width*.5 - MenuFonts.width(button.getMessage().getString(), height * .43F, true, true)*.55;
            if (space > height * .85) {
                for (int side = -1; side <= 1; side += 2) {
                    if (side > 0 && button.getClass().getName().startsWith("com.terraformersmc.")) continue;
                    g.push().move(x+width*.5+side*(width*.5-height*.28), y+height*.5).scale(-side*s,s);
                    boolean lit = style == MenuCanvas.PRIMARY || highlight > .45F;
                    double length = Math.min(space/s-13, (width/s)*(.19+.045*highlight));
                    for (int j=0;j<12;j++) g.line(j*length/12,0,(j+1)*length/12,0,1.18,
                            ExpressDraw.rgba(0xECAC80,.9-j*.075));
                    g.centered(ExpressSprite.GEM, 0,0,17,17,lit?0xFFFFDD96:0xFFCE986C);
                    g.centered(ExpressSprite.GEM, 0,0,14,14,0xFF39152B);
                    g.centered(ExpressSprite.GEM, 0,0,9,9,lit?0xFFFFE6B3:0xFFD99371);
                    g.centered(ExpressSprite.GEM, 23,0,5,5,0xFFFFD89C);
                    g.pop();
                }
            }
        }
        drawKeyboardFocus(context, button, opacity);
        ripple(context, button);
        if (page.kind == Kind.TITLE && FULLSCREEN_KEY.equals(key)) {
            ExpressDraw g = new ExpressDraw(context, screen.width, screen.height);
            g.move(x+width*.5, y+height*.5).scale(height/58.);
            for (int i=0;i<4;i++) {
                // 全屏时四角向内，窗口化时四角向外。按钮读取实际窗口状态，也响应玩家独立按下的 F11。
                double end = client.getWindow().isFullscreen() ? 4 : 11;
                double start = 15 - end;
                g.line(start,end,end,end,2.15,0xFFFFDEBA);
                g.line(end,start,end,end,2.15,0xFFFFDEBA);
                g.turn(Math.PI*.5);
            }
            return true;
        }
        if (page.kind == Kind.TITLE && MUSIC_TOGGLE_KEY.equals(key)) {
            // 音量可由鼠标拖动、键盘或静音键修改，图标逐帧读取播放器使用的同一份菜单音量。
            int u = preferences.music == 0 ? 384 : 256;
            float size = height * .69F;
            MenuCanvas.ornament(context, x + (width - size) / 2F, y + (height - size) / 2F,
                    size, size, u, 760, 128, 128, 0xFFF7CEE3);
            return true;
        }
        int color = !button.active ? 0xFFC0B8C1 : !express ? animatedLabelTint(highlight, phase)
                : style == MenuCanvas.PRIMARY || highlight > .6F ? 0xFFFFF3D9 : 0xFFFCE2D5;
        color=MenuArt.opacity(color,opacity);
        if (page.kind == Kind.TITLE && "wathe.menu.options".equals(key)) {
            // 中英文长度不同，颈部保留三个调节刻度的空间。仅更改绘制，不拆分原来的热区。
            ExpressDraw g = new ExpressDraw(context, screen.width, screen.height);
            double size = MathHelper.clamp(screen.height*.0185F,5.4F,8F);
            String label = button.getMessage().getString();
            double room = Math.min(width-16,MenuFonts.width(label,(float)size,false,true));
            g.label(label,x+width*.5+5,y+height*.5,room,size,color,false,true);
            g.move(x+width*.5-room*.5-1,y+height*.5).scale(size/16);
            for (int j=0;j<3;j++) {
                g.line(-7,(j-1)*4.4,7,(j-1)*4.4,1.45,0xFFFFDEBA);
                g.dot(j==1?3:-3,(j-1)*4.4,2,0xFFFFDEBA);
            }
            return true;
        }
        float titleRatio=width>height*5.4F ? (ExpressScene.chinese()?.422F:.371F) : (ExpressScene.chinese()?.36F:.33F);
        float fontSize = express ? MathHelper.clamp(height * (quiet ? .32F : page.kind==Kind.TITLE ? titleRatio : .38F), 5.8F, 18.4F)
                : MathHelper.clamp(height * .46F, 6.4F, 10.8F);
        float centerX = x + width / 2F;
        float centerY = y + height / 2F;
        var matrices = context.getMatrices();
        matrices.push();
        try {
            // 文字继承按钮的平移与转向。只抵消底板的悬停放大，保持每个字原本的宽高与清晰度。
            float zoom = pose(button).zoom;
            if (zoom != 1) {
                matrices.translate(centerX, centerY, 0);
                matrices.scale(1 / zoom, 1 / zoom, 1);
                matrices.translate(-centerX, -centerY, 0);
            }
            if (!MenuFonts.canStyle(button.getMessage())
                    || !MenuFonts.buttonLabel(context, button.getMessage(), centerX, centerY - fontSize * .645F,
                    width - 7F, fontSize, highlight, color)) {
                button.drawMessage(context, MinecraftClient.getInstance().textRenderer, color);
            }
        } finally {
            matrices.pop();
        }
        return true;
    }

    private static int animatedLabelTint(float highlight, float hue) {
        float t = hue * MathHelper.TAU;
        int r = Math.round(246 - highlight * (10 + 14 * MathHelper.sin(t)));
        int g = Math.round(237 - highlight * (11 + 8 * MathHelper.sin(t + 2.09F)));
        int b = Math.round(245 + highlight * (5 + 5 * MathHelper.sin(t + 4.19F)));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    static float hue(int period) {
        return preferences.reducedMotion ? .15F : (float) ((frameTime() % period) / period);
    }

    private static void ripple(DrawContext context, PressableWidget button) {
        Pending action = pending;
        if (action == null || action.button != button || preferences.reducedMotion) {
            return;
        }
        float progress = MenuArt.clampProgress(frameTime() - action.start, 430);
        if (expressControls()) {
            // 点击亮纹沿实际落点展开，材质自身裁剪切角，移动中的按钮不使用旧坐标的 scissor。
            float point = MathHelper.clamp((action.x - button.getX()) / Math.max(1,button.getWidth()), .001F, .999F);
            MenuCanvas.surface(context, button.getX(), button.getY(), button.getWidth(), button.getHeight(),
                    MenuCanvas.EXPRESS_PULSE, 1, point, .72F * (1 - MenuArt.clampProgress(frameTime() - action.start, action.duration)));
            return;
        }
        if (progress < 1) {
            float radius = 3 + MenuArt.easeOut(progress) * button.getWidth() * .52F;
            context.draw();
            context.enableScissor(button.getX() + 1, button.getY() + 1,
                    button.getX() + button.getWidth() - 1, button.getY() + button.getHeight() - 1);
            try {
                MenuCanvas.surface(context, action.x - radius, action.y - radius, radius * 2, radius * 2,
                        MenuCanvas.RING, 1, hue(2400), (1 - progress) * .80F);
                context.draw();
            } finally {
                context.disableScissor();
            }
        }
    }

    public static boolean renderNativeTitleIcon(ClickableWidget button, DrawContext context) {
        if (page == null || page.kind != Kind.TITLE || !page.widgets.containsKey(button)) {
            return false;
        }
        int u = switch (translationKey(button)) {
            case "options.language" -> 0;
            case "options.accessibility" -> 128;
            default -> -1;
        };
        if (u < 0) {
            return false;
        }
        float size = button.getHeight() * .72F;
        float opacity=widgetOpacity(button);
        MenuCanvas.surface(context, button.getX(), button.getY(), button.getWidth(), button.getHeight(),
                MenuCanvas.EXPRESS, highlight(button), hue(5200), opacity);
        MenuCanvas.ornament(context, button.getX() + (button.getWidth() - size) / 2, button.getY() + (button.getHeight() - size) / 2,
                size, size, u, 760, 128, 128, MenuArt.opacity(0xFFF3C6D9,opacity));
        return true;
    }

    private static boolean isTextButton(PressableWidget button) {
        // 已知能复用 drawMessage 的按钮可以重绘底板。模组的图标、徽标和自绘控件由原实现绘制。
        Class<?> type = button.getClass();
        return type == ButtonWidget.class || type == CyclingButtonWidget.class
                || type.getName().equals("com.terraformersmc.modmenu.gui.widget.ModMenuButtonWidget");
    }

    private static boolean isInGameButton(Screen screen, PressableWidget button) {
        Class<?> type = button.getClass();
        if (screen instanceof AbstractCommandBlockScreen) {
            // 命令方块和命令方块矿车的输出追踪与模式开关都使用原版循环按钮。
            return type == ButtonWidget.class || type == CyclingButtonWidget.class;
        }
        return type == ButtonWidget.class && (screen instanceof BookScreen || screen instanceof BookEditScreen
                || screen instanceof SleepingChatScreen && translationKey(button).equals("multiplayer.stopSleeping"));
    }

    public static void renderIconFrame(ClickableWidget button, DrawContext context) {
        if (page == null || !page.widgets.containsKey(button) || !button.visible) {
            return;
        }
        String name = button.getClass().getName();
        if (button instanceof TexturedButtonWidget || name.endsWith(".AdvancedImageButton")
                || name.endsWith(".LegacyTexturedButtonWidget") || name.endsWith(".UpdateCheckerTexturedButtonWidget")) {
            if (page.kind == Kind.TITLE && Set.of("options.language", "options.accessibility").contains(translationKey(button))) {
                return;
            }
            float x = button.getX() - .72F;
            float y = button.getY() - .72F;
            float w = button.getWidth() + 1.44F;
            float h = button.getHeight() + 1.44F;
            // 第三方状态图标使用原图。在外缘绘制细框，中央区域留给模组，自绘提示不会被盖住。
            MenuCanvas.surface(context, x, y, w, .65F, MenuCanvas.FRAME, 0, 0, .85F);
            MenuCanvas.surface(context, x, y + h, w, .65F, MenuCanvas.FRAME, 0, 0, .85F);
            MenuCanvas.surface(context, x, y, .65F, h, MenuCanvas.FRAME, 0, 0, .85F);
            MenuCanvas.surface(context, x + w, y, .65F, h, MenuCanvas.FRAME, 0, 0, .85F);
        }
    }

    public static boolean renderField(TextFieldWidget field, DrawContext context, int x, int y, int width, int height) {
        if (page == null || MinecraftClient.getInstance().currentScreen != page.screen) {
            return false;
        }
        if (page.archive!=null && field==page.archive.search) {
            float alpha=widgetOpacity(field);
            MenuCanvas.surface(context,x,y,width,height,MenuCanvas.ARCHIVE_SEARCH,field.isFocused()?1:0,0,alpha);
            if (field.getText().isEmpty()) {
                // 不修改原生文本、选区或输入焦点，提示留出光标宽度，输入任意字符立即消失。
                var font=MinecraftClient.getInstance().textRenderer;
                context.drawText(font,Text.translatable("wathe.menu.archive.filter"),x+9,y+(height-font.fontHeight)/2,
                        MenuArt.opacity(0xCFC9AFC2,alpha),false);
            }
            return true;
        }
        int style = expressControls() ? MenuCanvas.EXPRESS : MenuCanvas.INPUT;
        MenuCanvas.surface(context, x, y, width, height, style, field.isFocused() ? .68F : .05F, hue(5400), 1);
        return true;
    }

    static float highlight(ClickableWidget widget) {
        WidgetHover hover = page == null ? null : page.hoverOf(widget);
        return hover == null ? 0 : hover.amount;
    }

    /** 光标、文字、底板和命中读取相同显影值。半透明阶段的原版焦点仍可由键盘遍历。 */
    public static float widgetOpacity(ClickableWidget widget) {
        if (page==null || !drawing(page.screen)) return 1;
        if (page.archive!=null && widget==page.archive.search)
            return (float)ExpressDraw.silk(ExpressMotion.panel(),.50,.91);
        var position=page.widgets.get(widget);
        return position==null?1:position.opacity;
    }

    public static Pose prepareWidget(ClickableWidget widget, DrawContext context, int mouseX, int mouseY) {
        Page current = page;
        if (current == null || MinecraftClient.getInstance().currentScreen != current.screen
                || current.previousFrame != frameTime()) {
            return Pose.IDENTITY;
        }
        float tabOffset = MenuWorldTabs.offset(widget);
        if (tabOffset != 0) {
            // 原版在切页时已经替换输入控件。滑动期间临时屏蔽这组控件的鼠标命中，防止点到尚未入场的表单。
            return new Pose(0, 0, tabOffset, 0, 1, 0, 1);
        }
        Position position = current.widgets.get(widget);
        boolean textButton = widget instanceof PressableWidget button && isTextButton(button);
        if (position == null && !textButton && !(widget instanceof SliderWidget)
                && !(widget instanceof LockButtonWidget) && !(widget instanceof TabButtonWidget)) {
            return Pose.IDENTITY;
        }
        // 原版选项网格、Controlling 键位行等把控件嵌在列表项中。以本帧真正绘制的实例和坐标为准，
        // 不能从 Screen 直属按钮推断，更不能在没有状态时跳到 0 或 1。
        WidgetHover hover = position == null
                ? current.nestedHover.computeIfAbsent(widget, ignored -> new WidgetHover()) : position.hover;
        if (hover.seenFrame == current.renderFrame) {
            return hover.pose;
        }
        boolean exiting = pending != null && pending.screen == current.screen;
        boolean scales = !preferences.reducedMotion && !exiting && textButton;
        if (hover.seenFrame < current.renderFrame - 1) {
            hover.reset(); // 列表滚出视口、重新进入时，从静止状态开始；不会恢复当时已经作废的悬停。
        }
        Pose base = position == null ? Pose.IDENTITY.rescale(widget, scales ? 1 + .03F * hover.amount : 1) : hover.pose;
        boolean pointer = !exiting && widget.active && widget.visible && context.scissorContains(mouseX, mouseY)
                && base.contains(widget, mouseX, mouseY);
        // 只在真正进入主操作时点亮剑柄，停在按钮上不反复触发，也不改变原生键盘焦点。
        if (current.kind == Kind.TITLE && position != null && !position.utility && pointer && !hover.hovered) {
            current.accentAt = current.previousFrame;
        }
        hover.update(pointer, !widget.active || !widget.visible, current.previousFrame);
        hover.seenFrame = current.renderFrame;
        // 原生滑块的拇指位置和点击坐标共用 width-8；滑块只改变配色和光晕，保留拖动的原始坐标。
        hover.pose = scales ? base.rescale(widget, 1 + .03F * hover.amount) : base;
        return hover.pose;
    }

    public static Pose pose(ClickableWidget widget) {
        if (page == null || MinecraftClient.getInstance().currentScreen != page.screen) {
            return Pose.IDENTITY;
        }
        WidgetHover hover = page.hoverOf(widget);
        return hover == null || hover.seenFrame < page.renderFrame - 1 ? Pose.IDENTITY : hover.pose;
    }

    static void drawKeyboardFocus(DrawContext context, ClickableWidget widget, float opacity) {
        // 原版点击后的焦点继续负责 Tab、回车和读屏；只有键盘导航模式显示独立描边，
        // 鼠标离开或从子菜单返回时，焦点不会再把鼠标悬停或字距锁在展开状态。
        if (widget.active && widget.isFocused() && MinecraftClient.getInstance().getNavigationType().isKeyboard()) {
            MenuCanvas.surface(context, widget.getX() - 1.1F, widget.getY() - 1.1F,
                    widget.getWidth() + 2.2F, widget.getHeight() + 2.2F,
                    expressControls() ? MenuCanvas.EXPRESS_FOCUS : MenuCanvas.KEY_FOCUS, 0, 0, opacity);
        }
    }

    public static boolean renderVanillaSlider(DrawContext context, SliderWidget slider, double value, float alpha,
                                             boolean adjusting) {
        if (page == null || MinecraftClient.getInstance().currentScreen != page.screen) {
            return false;
        }
        MenuSliderStyle.draw(context, slider, value, alpha, adjusting, false);
        return true;
    }

    public static boolean decoratesList(EntryListWidget<?> list) {
        return page != null && MinecraftClient.getInstance().currentScreen == page.screen
                && (page.kind == Kind.LIST || page.kind == Kind.WORLD) && page.screen.children().contains(list);
    }

    static boolean drawing(Screen screen) {
        return page != null && page.screen == screen && MinecraftClient.getInstance().currentScreen == screen;
    }

    public static boolean drawingWorldControls() {
        return page != null && page.kind == Kind.WORLD && drawing(page.screen);
    }

    public static boolean insetsListIcons() {
        return page != null && page.kind == Kind.LIST && MinecraftClient.getInstance().currentScreen == page.screen;
    }

    /** 没有自定义图标的服务器显示火漆蝶印。真实服务器图标和原版排序、加入、举报图标照常绘制。 */
    public static void emptyServerSeal(DrawContext context, int x, int y) {
        ExpressDraw g = new ExpressDraw(context, context.getScaledWindowWidth(), context.getScaledWindowHeight());
        g.centered(ExpressSprite.WAX,x+16,y+15,31,31,-1);
    }

    public static void serverPing(DrawContext context, ServerInfo info, int left, int top) {
        // 只读取 Minecraft 已经取得的延迟，不发额外探测，不替换原版状态、版本提示和人数。
        // 长 MOTD、换行和自定义字体优先。最右端为 No Chat Reports、原版信号和兼容性图标留白。
        if (page == null || !(page.screen instanceof MultiplayerScreen multi)
                || info.getStatus() != ServerInfo.Status.SUCCESSFUL || info.ping < 0 || info.label == null) return;
        var list = ((MenuScreenAccess.Multiplayer) multi).wathe$servers();
        if (list == null || list.getRowWidth() < 221) return;
        var font = MinecraftClient.getInstance().textRenderer;
        if (info.label.getString().contains("\n") || font.getWidth(info.label) > list.getRowWidth()-115) return;
        String latency = Math.min(9999,info.ping)+" ms";
        int tint = info.ping <= 100 ? 0xFF9CE2CD : 0xFFFFCE89;
        int right = left+list.getRowWidth()-44;
        // 靠近实测延迟的信号条仅显示同一原版探测结果。与 No Chat Reports 图标保持独立间距。
        var ink=new ExpressDraw(context,context.getScaledWindowWidth(),context.getScaledWindowHeight());
        double edge=right-font.getWidth(latency)*.39-10;
        int bars=info.ping<=90?4:info.ping<=180?3:info.ping<=360?2:1;
        for (int i=0;i<4;i++) {
            ink.rect(edge+i*1.68,top+21-i*1.38,1.09,1.82+i*1.38,i<bars?tint:0x806E586D);
        }
        // 原生字形处理不断变化的数字，避免每个延迟值生成一张缓存纹理。
        context.getMatrices().push();
        try {
            context.getMatrices().translate(right,top+15,0);
            context.getMatrices().scale(.78F,.78F,1);
            context.drawText(font,latency,-font.getWidth(latency)/2,0,tint,false);
        } finally {
            context.getMatrices().pop();
        }
    }

    public static void listSurface(EntryListWidget<?> list, DrawContext context) {
        if (travelRows(list)) {
            page.archive.panel(context);
            return;
        }
        MenuCanvas.surface(context, list.getRowLeft() - 7.5F, list.getY() + 1.5F, list.getRowWidth() + 15F,
                list.getBottom() - list.getY() - 3F, travelList() ? MenuCanvas.EXPRESS_PANEL : MenuCanvas.CARD,
                .18F, hue(9400), travelList() ? 1 : .73F);
    }

    public static void row(EntryListWidget<?> list, DrawContext context, int index, int x, int y, int width, int height) {
        if (!decoratesList(list)) {
            return;
        }
        Object entry = list.children().get(index);
        if (travelRows(list)) {
            // 装订边在预览图左侧额外留白，不改变图标上半区/下半区的排序与进入热区。
            boolean selected=entry==list.getSelectedOrNull();
            boolean over=page.mouseX>=x && page.mouseX<x+width && page.mouseY>=y && page.mouseY<y+height;
            boolean record=entry instanceof MultiplayerServerListWidget.ServerEntry || entry instanceof WorldListWidget.WorldEntry;
            if (record || selected) {
                MenuCanvas.surface(context,x-9,y-.25F,width+9F,height+.5F,
                        selected?MenuCanvas.ARCHIVE_PICK:MenuCanvas.ARCHIVE_ROW,over?1:selected && list.isFocused()?.62F:0,0,1);
                var art=new ExpressDraw(context,page.screen.width,page.screen.height);
                if (!selected) {
                    art.centered(ExpressSprite.GEM,x-4.35,y+height*.5,5,6.2,0x85C68765);
                    art.centered(ExpressSprite.GEM,x-4.35,y+height*.5,3.5,4.7,0xFF27162A);
                    art.centered(ExpressSprite.GEM,x-4.35,y+height*.5,1.65,2.5,0xBAE99965);
                }
                if (record) {
                    int tint=selected?0xFFFECE90:0xC8C38467;
                    for (int d=-1;d<=1;d+=2) {
                        art.line(x+16+d*13.8,y+1.2,x+16+d*13.8,y+28.8,.45,tint);
                        art.line(x+2.2,y+15+d*13.8,x+29.8,y+15+d*13.8,.45,tint);
                    }
                }
            }
            return;
        }
        if (entry == list.getSelectedOrNull()) {
            return; // 选中行由 drawSelectionHighlight 在同一层绘制，沿用原生焦点逻辑。
        }
        // 统计项的原生行高很密，正文接近卡片下边缘。利用原版行距多留几像素的底板。
        float cardHeight = page.screen instanceof StatsScreen ? height + 2.5F : height - .6F;
        boolean over = travelList() && page.mouseX >= x && page.mouseX < x+width && page.mouseY >= y && page.mouseY < y+height;
        MenuCanvas.surface(context, x - 1, y - .4F, width + 1.6F, cardHeight,
                travelList() ? MenuCanvas.EXPRESS_ROW : MenuCanvas.CARD, over ? 1 : 0, hue(9000), .91F);
    }

    public static void selectedRow(DrawContext context, int x, int y, int width, int height, boolean focused) {
        if (archive()!=null) return; // 原生选中判定仍生效，名册已在 row 里绘制同位置的完整切角卡片。
        MenuCanvas.surface(context, x - 1, y - .4F, width + 1.6F, height - .6F,
                travelList() ? MenuCanvas.EXPRESS_CHOSEN : MenuCanvas.SELECTED, focused ? .82F : .41F, hue(7400), .95F);
    }

    private static void releasePage() {
        if (page != null) {
            page.restorePositions();
            if (pending != null && pending.screen == page.screen) {
                ExpressReturn.withdraw();
                pending = null;
            }
            page = null;
        }
    }

    private record Pending(Screen screen, ButtonWidget button, Runnable run, double start, int duration,
                           float x, float y, boolean enteringWorld,
                           Map<ClickableWidget, Integer> ranks) {
    }

    private static final class Page {
        private final Screen screen;
        private final Kind kind;
        private final IdentityHashMap<ClickableWidget, Position> widgets = new IdentityHashMap<>();
        private final Map<ClickableWidget, WidgetHover> nestedHover = new WeakHashMap<>();
        private final List<Position> order = new ArrayList<>();
        private final int titleButtonsTop;
        private Position volume;
        private Position mute;
        private final double startedAt;
        private final boolean scatterEntrance;
        private final boolean titleCornerEntrance;
        private final ExpressArchive archive;
        private final int initialButtonTop;
        private double previousFrame = Double.NaN;
        private int renderFrame;
        private Text status;
        private int worldPercent = -1;
        private double statusAt;
        private float clickX;
        private float clickY;
        private int mouseX;
        private int mouseY;
        private double clickTime = Double.NEGATIVE_INFINITY;
        private double accentAt = Double.NEGATIVE_INFINITY;

        Page(Screen screen, Kind kind, double time) {
            this.screen = screen;
            this.kind = kind;
            this.startedAt = time;
            boolean animateEntrance = entranceTarget == screen;
            this.scatterEntrance = kind == Kind.PAUSE || kind == Kind.OPTIONS && animateEntrance;
            this.titleCornerEntrance = kind == Kind.TITLE && animateEntrance;
            this.archive = ExpressArchive.create(screen);
            this.initialButtonTop=archive==null?0:archive.buttonTop();
            if (animateEntrance) {
                entranceTarget = null;
            }
            // 在首次绘制前读取一次，此时 Mod Menu 和 ReplayMod 的页面初始化监听都已运行。
            List<ClickableWidget> buttons = Screens.getButtons(screen);
            if (kind == Kind.TITLE) {
                MenuTitleLayout.prepare(screen, buttons);
            }
            Map<ClickableWidget, MenuTitleLayout.Slot> titleLayout = kind == Kind.TITLE
                    ? MenuTitleLayout.arrange(screen, buttons, titleAudioY(screen)) : Map.of();
            int footerShift = 0;
            if (kind == Kind.TITLE && titleLayout.isEmpty()) {
                int lowest = buttons.stream().filter(button -> button.visible && button instanceof ButtonWidget
                                && !isTitleUtility(button))
                        .mapToInt(button -> button.getY() + button.getHeight()).max().orElse(0);
                footerShift = Math.min(0, titleAudioY(screen) - 4 - lowest);
            }
            int firstMenuButton = screen.height;
            for (ClickableWidget widget : buttons) {
                if (kind == Kind.TITLE && widget instanceof MenuVolumeSlider) {
                    int width = titleVolumeWidth(screen);
                    volume = new Position(widget, widget.getX(), widget.getY(), widget.getWidth(),
                            widget.getHeight(), titleAudioY(screen), true);
                    widgets.put(widget, volume);
                    widget.setX(screen.width - width - 12);
                    widget.setY(titleAudioY(screen));
                    widget.setWidth(width);
                }
                boolean pauseHeading = kind == Kind.PAUSE && widget instanceof TextWidget
                        && widget.getMessage().equals(screen.getTitle());
                boolean optionsSlider = screen instanceof OptionsScreen && widget instanceof SliderWidget;
                if (widget instanceof ButtonWidget || widget instanceof CyclingButtonWidget<?> || pauseHeading || optionsSlider) {
                    boolean utility = kind == Kind.TITLE && isTitleUtility(widget);
                    MenuTitleLayout.Slot slot = titleLayout.get(widget);
                    if (archive!=null) slot=archive.actionSlot(widget);
                    int targetY = slot == null ? widget.getY() + (utility ? 0 : footerShift) : slot.y();
                    // 用真实的取消按钮放在十三烛刻度下方，尺寸和点击命中同时调整。
                    if (screen instanceof ConnectScreen && "gui.cancel".equals(translationKey(widget))) {
                        int cancelWidth = MathHelper.clamp(Math.round(screen.height * .148F), 66, 138);
                        int cancelHeight = MathHelper.clamp(Math.round(screen.height * .045F), 15, 24);
                        targetY = Math.min(screen.height - cancelHeight - 5, Math.round(screen.height * .893F));
                        slot = new MenuTitleLayout.Slot((screen.width-cancelWidth)/2, targetY, cancelWidth, cancelHeight);
                    } else if (screen instanceof ReconfiguringScreen && widget instanceof ButtonWidget) {
                        targetY = Math.min(screen.height-widget.getHeight()-5, Math.round(screen.height*.89F));
                    }
                    boolean mute = kind == Kind.TITLE && MUSIC_TOGGLE_KEY.equals(translationKey(widget));
                    boolean credits = kind == Kind.TITLE && "title.credits".equals(translationKey(widget));
                    if (mute || credits) {
                        // 某些模组在 init 末尾整体平移标题按钮。页脚工具重新对齐到各自的真实可点击位置。
                        targetY = mute ? titleAudioY(screen) + 2 : titleAudioY(screen) + 21;
                        utility = true;
                    }
                    Position position = new Position(widget, widget.getX(), widget.getY(), widget.getWidth(),
                            widget.getHeight(), targetY, utility);
                    widgets.put(widget, position);
                    if (pauseHeading) {
                        order.addFirst(position);
                    } else {
                        order.add(position);
                    }
                    if (slot != null) {
                        widget.setX(slot.x());
                        widget.setWidth(slot.width());
                        widget.setHeight(slot.height());
                    }
                    if (mute) {
                        this.mute = position;
                        widget.setX(screen.width - titleVolumeWidth(screen) - 31);
                    } else if (credits) {
                        widget.setX(screen.width - widget.getWidth() - Math.max(16, titleMargin(screen)+10));
                    }
                    widget.setY(targetY);
                    if (kind == Kind.TITLE && !utility && widget.visible && widget.getWidth() >= 100) {
                        firstMenuButton = Math.min(firstMenuButton, targetY);
                    }
                }
            }
            titleButtonsTop = firstMenuButton;
            if (kind==Kind.TITLE) ExpressArchive.measure(screen,buttons);
        }

        Pose audioPanelPose() {
            // 静音按钮自身的悬停放大不应改变音量滑轨的尺寸，也不影响滑块的拖动坐标。
            return mute == null ? Pose.IDENTITY : mute.hover.pose.rescale(mute.widget, 1);
        }

        WidgetHover hoverOf(ClickableWidget widget) {
            Position position = widgets.get(widget);
            return position == null ? nestedHover.get(widget) : position.hover;
        }

        void layout(double time) {
            if (previousFrame == time) {
                return; // TitleScreen.render 也会准备版面；同一个渲染帧只推进一次相位。
            }
            previousFrame = time;
            renderFrame++;
            if (archive!=null) archive.layout();
            boolean moving = !preferences.reducedMotion && kind != Kind.COMPAT && kind != Kind.OPTIONS
                    && kind != Kind.LOAD && !(screen instanceof CreateWorldScreen);
            boolean exiting = pending != null && pending.screen == screen;
            boolean scatter = !preferences.reducedMotion
                    && (kind == Kind.PAUSE || screen instanceof OptionsScreen && (scatterEntrance || exiting));
            double elapsed = time - startedAt;
            float cornersRemaining = !moving ? 0 : blockingBoot(screen) ?
                    (float)(1-ExpressDraw.silk(bootElapsed(),391,820)) : titleCornerEntrance
                    ? 1 - MenuArt.easeOut(MenuArt.clampProgress(elapsed, TITLE_CORNERS_ENTER)) : 0;
            for (int i = 0; i < order.size(); i++) {
                Position position = order.get(i);
                ClickableWidget widget = position.widget;
                if (archive!=null && position.layoutY>=initialButtonTop) {
                    widget.setY(position.layoutY+archive.buttonTop()-initialButtonTop);
                }
                float dx = 0;
                float dy = 0;
                float angle = 0;
                float pauseFlight = 0;
                position.opacity=1;
                if (scatter) {
                    if (kind==Kind.PAUSE) position.opacity=ExpressReturn.pauseOpacity(screen);
                    pauseFlight = scatterEntrance ? pauseEntranceRemaining(elapsed, i) : 0;
                    if (exiting) {
                        int delay = Math.min(pending.ranks.getOrDefault(widget, 0), 10) * 12;
                        float t = MenuArt.clampProgress(time - pending.start - delay, 205);
                        float origin = scatterEntrance ? pauseEntranceRemaining(pending.start - startedAt, i) : 0;
                        // 进场尚未结束就返回时，从玩家此刻看到的位置继续退场。
                        pauseFlight = MathHelper.lerp(t * t, origin, 1);
                    }
                } else if (kind == Kind.CONFIRM) {
                    dy = confirmOffset(screen);
                } else if (kind==Kind.TITLE && !position.utility && (!exiting || ExpressMotion.turning())) {
                    // 主行和它两侧的模组按钮共享一个显影值。先从屏幕底部轻抬，再在落位时慢慢收速。
                    int rank=Math.max(0,Math.round((position.layoutY-titleButtonsTop)/Math.max(1F,widget.getHeight()*1.25F)));
                    position.opacity=(float)ExpressMotion.button(rank);
                    if (moving) dy=(1-position.opacity)*screen.height*.03F;
                } else if (archive!=null && (!exiting || ExpressMotion.turning() || pending.enteringWorld)) {
                    position.opacity=(float)ExpressMotion.actions();
                    if (moving) dy=(1-position.opacity)*screen.height*.0231F;
                } else if (moving && exiting) {
                    int rank = pending.ranks.getOrDefault(widget, 0);
                    int stagger = switch (kind) {
                        case TITLE -> 0;
                        default -> Math.min(rank, 8) * 9;
                    };
                    int flight = Math.max(1, pending.duration - stagger);
                    float t = MenuArt.clampProgress(time - pending.start - stagger, flight);
                    float progress = MenuArt.smooth(t);
                    if (kind == Kind.TITLE) {
                        // V2 的中心菜单整体上移淡出。音量、静音和外观工具不参与中央控件的移动。
                        if (!position.utility) dy = -progress * screen.height * .024F;
                    } else if (pending.enteringWorld) {
                        // 选服后轻轻下沉，保留当前条目位置。原生确认时机、双击和取消仍走原路径。
                        dy = progress * 12;
                    } else {
                        dy = progress * 10;
                    }
                } else if (moving && !position.utility) {
                    // 同一行（含辅助功能、语言和回放图标）共享进场时钟。按钮稳定后只响应悬停。
                    int row = Math.max(0, Math.round((position.layoutY-titleButtonsTop) / Math.max(1F,widget.getHeight()*1.2F)));
                    int delay = kind == Kind.TITLE ? 32 + Math.min(row, 5) * 41 : Math.min(i, 8) * 20;
                    float entrance = MenuArt.easeOut(MenuArt.clampProgress(elapsed - delay, kind == Kind.TITLE ? 400 : 350));
                    dy = (1 - entrance) * (kind == Kind.TITLE ? screen.height * .041F : 24);
                }
                if (position.utility && cornersRemaining > 0) {
                    // 起点以实际控件边缘计算。页脚以音乐面板的上沿为基准，版权字样与面板同时从下方入场。
                    int outside = ("wathe.menu.options".equals(translationKey(widget)) || FULLSCREEN_KEY.equals(translationKey(widget)))
                            ? -widget.getBottom() - TITLE_EDGE_PADDING
                            : screen.height - (titleAudioY(screen) - 2) + TITLE_EDGE_PADDING;
                    dy += outside * cornersRemaining;
                }
                float zoom = !preferences.reducedMotion && !exiting && widget instanceof PressableWidget button
                        && isTextButton(button) ? 1 + .03F * position.hover.amount : 1;
                float centerX = widget.getX() + widget.getWidth() * .5F;
                float centerY = widget.getY() + widget.getHeight() * .5F;
                if (pauseFlight > 0) {
                    // 控件在飞行中会旋转并放大。用外接圆包住整个控件，再给描边和光晕留出 8 个逻辑像素，
                    // 让起终点的整个圆都越过两个视口边缘，包括很宽的按钮和四角的第三方按钮。
                    float visualWidth = widget instanceof TextWidget
                            ? MenuFonts.width(widget.getMessage().getString(), 13.4F, true, true) : widget.getWidth();
                    float margin = (float) Math.hypot(visualWidth, widget.getHeight()) * .515F + 8;
                    float outsideX = pauseHorizontal(i) < 0 ? -margin : screen.width + margin;
                    float outsideY = pauseVertical(i) < 0 ? -margin : screen.height + margin;
                    dx = (outsideX - centerX) * pauseFlight;
                    dy = (outsideY - centerY) * pauseFlight;
                    angle = pauseTurn(i) * pauseFlight;
                }
                position.hover.pose = dx == 0 && dy == 0 && angle == 0 && zoom == 1 ? Pose.IDENTITY
                        : new Pose(centerX, centerY, dx, dy, zoom, MathHelper.sin(angle), MathHelper.cos(angle));
            }
            if (volume != null) {
                volume.hover.pose = audioPanelPose();
            }
        }

        void restorePositions() {
            if (archive!=null) archive.close();
            if (kind == Kind.COMPAT || kind == Kind.OPTIONS) {
                return;
            }
            for (Position position : widgets.values()) {
                position.widget.setX(position.x);
                position.widget.setY(position.y);
                position.widget.setWidth(position.width);
                position.widget.setHeight(position.height);
                position.hover.pose = Pose.IDENTITY;
            }
        }
    }

    private static int pauseHorizontal(int index) {
        return index % 4 == 1 || index % 4 == 2 ? 1 : -1;
    }

    private static int pauseVertical(int index) {
        return index % 4 < 2 ? -1 : 1;
    }

    private static float pauseTurn(int index) {
        return (index % 2 == 0 ? -1 : 1) * .18F;
    }

    private static float pauseEntranceRemaining(double elapsed, int index) {
        return 1 - MenuArt.easeOut(MenuArt.clampProgress(elapsed - Math.min(index, 9) * 27, 345));
    }

    public static int recordingPanelOffset(int extent, boolean horizontal) {
        if (preferences.reducedMotion || page == null || page.kind != Kind.PAUSE
                || MinecraftClient.getInstance().currentScreen != page.screen) {
            return 0;
        }
        float flight;
        if (pending != null && pending.screen == page.screen) {
            float progress = MenuArt.clampProgress(frameTime() - pending.start - Math.max(0, pending.duration - 205), 205);
            float start = 1 - MenuArt.easeOut(MenuArt.clampProgress(pending.start - page.startedAt - 95, 345));
            flight = MathHelper.lerp(progress * progress, start, 1);
        } else {
            flight = 1 - MenuArt.easeOut(MenuArt.clampProgress(frameTime() - page.startedAt - 95, 345));
        }
        // ReplayMod 只暴露子元素锚点；移动一整个视口并保留安全距离能盖住成组控件的宽高。
        return Math.round(flight * (extent + 28) * (horizontal ? -1 : 1));
    }

    private static final class Position {
        private final ClickableWidget widget;
        private final int x;
        private final int y;
        private final int width;
        private final int height;
        private final int layoutY;
        private final boolean utility;
        private float opacity=1;
        private final WidgetHover hover = new WidgetHover();

        Position(ClickableWidget widget, int x, int y, int width, int height, int layoutY, boolean utility) {
            this.widget = widget;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.layoutY = layoutY;
            this.utility = utility;
        }

        long distanceSquared(int centerX, int centerY) {
            long dx = x + widget.getWidth() / 2 - centerX;
            long dy = layoutY + widget.getHeight() / 2 - centerY;
            return dx * dx + dy * dy;
        }
    }

    private static final class WidgetHover {
        private static final int DURATION_MS = 145;
        private Pose pose = Pose.IDENTITY;
        private int seenFrame = -1;
        private double changedAt;
        private float from;
        private float amount;
        private boolean hovered;

        void reset() {
            from = 0;
            amount = 0;
            hovered = false;
        }

        void update(boolean pointer, boolean disabled, double time) {
            if (disabled) {
                reset();
                return;
            }
            // 逐帧采样已走过的区间。中途移开时从当前进度收回，减少动态偏好继续即时切换。
            float progress = preferences.reducedMotion ? 1 : MenuArt.smooth(MenuArt.clampProgress(time - changedAt, DURATION_MS));
            amount = MathHelper.lerp(progress, from, hovered ? 1 : 0);
            if (pointer != hovered) {
                from = amount;
                changedAt = time;
                hovered = pointer;
                if (preferences.reducedMotion) {
                    amount = pointer ? 1 : 0;
                }
            }
        }
    }

    /** 同一份仿射位姿用于绘制和逆向命中，按钮的父级布局、Tab 焦点和回调保持原版语义。 */
    public record Pose(float centerX, float centerY, float dx, float dy, float zoom, float sin, float cos) {
        public static final Pose IDENTITY = new Pose(0, 0, 0, 0, 1, 0, 1);

        private Pose rescale(ClickableWidget widget, float scale) {
            if (scale == zoom) {
                return this;
            }
            if (scale == 1 && dx == 0 && dy == 0 && sin == 0) {
                return IDENTITY;
            }
            return new Pose(widget.getX() + widget.getWidth() * .5F, widget.getY() + widget.getHeight() * .5F,
                    dx, dy, scale, sin, cos);
        }

        public void apply(DrawContext context) {
            var matrices = context.getMatrices();
            matrices.translate(centerX + dx, centerY + dy, 0);
            if (sin != 0) {
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) Math.toDegrees(Math.atan2(sin, cos))));
            }
            matrices.scale(zoom, zoom, 1);
            matrices.translate(-centerX, -centerY, 0);
        }

        public float localX(double x, double y) {
            return centerX + (float) ((cos * (x - centerX - dx) + sin * (y - centerY - dy)) / zoom);
        }

        public float localY(double x, double y) {
            return centerY + (float) ((-sin * (x - centerX - dx) + cos * (y - centerY - dy)) / zoom);
        }

        public boolean contains(ClickableWidget widget, double x, double y) {
            float localX = localX(x, y);
            float localY = localY(x, y);
            return localX >= widget.getX() && localX < widget.getX() + widget.getWidth()
                    && localY >= widget.getY() && localY < widget.getY() + widget.getHeight();
        }
    }

    private enum Kind {
        TITLE, PAUSE, LIST, WORLD, FORM, CONFIRM, OPTIONS, LOAD, FAILURE, COMPAT;

        static Kind of(Screen screen) {
            if (screen == null) return null;
            if (screen instanceof TitleScreen) return TITLE;
            if (screen instanceof ProgressScreen && ExpressJourney.active()) return LOAD;
            if (isWorldPreparation(screen)) return LOAD;
            if (screen instanceof GameMenuScreen pause && pause.shouldShowMenu()) return PAUSE;
            if (screen instanceof MultiplayerScreen || screen instanceof SelectWorldScreen || screen instanceof PackScreen) return LIST;
            if (screen instanceof DirectConnectScreen || screen instanceof AddServerScreen) return FORM;
            // 网络失败只换前台外观，保留原生断开原因、上报按钮及第三方重连入口。
            if (screen.getClass() == DisconnectedScreen.class && screen.getTitle().getContent() instanceof TranslatableTextContent tr
                    && tr.getKey().startsWith("connect.failed")) return FAILURE;
            if (isMenuConfirmation(screen)) return CONFIRM;
            if (screen instanceof CreateWorldScreen || screen instanceof EditGameRulesScreen || screen instanceof ExperimentsScreen
                    || screen instanceof ExperimentalWarningScreen
                    || screen.getTitle().getContent() instanceof TranslatableTextContent text
                    && "selectWorld.experimental.details.title".equals(text.getKey())
                    || screen instanceof CustomizeFlatLevelScreen || screen instanceof CustomizeBuffetLevelScreen
                    || screen instanceof PresetsScreen || screen instanceof OpenToLanScreen
                    || screen instanceof StatsScreen || screen instanceof AdvancementsScreen) return WORLD;
            if (screen instanceof ConnectScreen || screen instanceof DownloadingTerrainScreen
                    || screen instanceof LevelLoadingScreen || screen instanceof ReconfiguringScreen) return LOAD;
            String name = screen.getClass().getName();
            // 同一套 JAR 可以直接在没有这些可选 Mod 的客户端上启动，无需加载它们的 Java 类型。
            if (name.startsWith("net.caffeinemc.mods.sodium.client.gui.")
                    || name.startsWith("me.flashyreese.mods.reeses_sodium_options.client.gui.")
                    || name.startsWith("net.irisshaders.iris.gui.screen.")
                    || name.equals("com.blamejared.controlling.client.NewKeyBindsScreen")
                    || name.startsWith("traben.entity_texture_features.config.screens.")
                    || name.startsWith("traben.tconfig.")
                    || name.startsWith("com.replaymod.lib.de.johni0702.minecraft.gui.container.AbstractGuiScreen$")
                    || name.startsWith("com.terraformersmc.modmenu.gui.")
                    || name.startsWith("team.teampotato.ruok.gui.")) {
                return COMPAT;
            }
            if (screen instanceof MenuOptionsScreen || screen instanceof OptionsScreen || screen instanceof GameOptionsScreen) return OPTIONS;
            return null;
        }
    }
}
