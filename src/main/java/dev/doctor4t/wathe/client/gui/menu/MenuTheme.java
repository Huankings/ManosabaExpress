package dev.doctor4t.wathe.client.gui.menu;

import dev.doctor4t.wathe.mixin.client.menu.MenuScreenAccess;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.DownloadingTerrainScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.OpenToLanScreen;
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
    private static final int BOOT_LEAVE = 640;
    private static final int BOOT_OVERLAP = 230;
    private static final int TITLE_CORNERS_ENTER = 380;
    private static final int TITLE_EDGE_PADDING = 8;
    private static final String MUSIC_TOGGLE_KEY = "wathe.menu.music.toggle";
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
                if (blockingBoot(current)) {
                    // 首启就绪后只有左键或 Enter 能触发散开。保持拦截其他按键，防止误操作底下的主菜单。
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
                        pending = null;
                    }
                    return false;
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
        }
        if ((screen instanceof OptionsScreen || screen instanceof TitleScreen)
                && buttons.stream().noneMatch(button -> "wathe.menu.options".equals(translationKey(button)))) {
            ButtonWidget appearance = ButtonWidget.builder(Text.translatable("wathe.menu.options"), button ->
                    MinecraftClient.getInstance().setScreen(new MenuOptionsScreen(screen)))
                    .dimensions(screen.width - 106, 8, 98, 20).build();
            buttons.add(appearance);
        }
    }

    private static int titleAudioY(Screen screen) {
        return screen.height - 32;
    }

    private static int titleVolumeWidth(Screen screen) {
        return MathHelper.clamp(Math.round(screen.width * .138F), 68, 110);
    }

    static boolean isTitleUtility(ClickableWidget widget) {
        String key = translationKey(widget);
        return "wathe.menu.options".equals(key) || "title.credits".equals(key) || MUSIC_TOGGLE_KEY.equals(key);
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

    private static double bootArtTime() {
        if (bootExitAt >= 0) {
            return bootVisualAge + bootElapsed();
        }
        double now = frameTime();
        // 从玩家实际看到的第一帧计时，接续到「点击进入」阶段。资源应用可能短暂阻塞渲染线程；
        // 限制阻塞后的单帧跳跃。就绪提示只改变文案，轨道持续到 acceptBoot 接受输入为止。
        if (!Double.isNaN(bootFrameAt)) {
            bootVisualAge += MathHelper.clamp(now - bootFrameAt, 0, 64);
        }
        bootFrameAt = now;
        return bootVisualAge;
    }

    public static void beginFrame(MinecraftClient client) {
        // 只在实际渲染一帧时采样。位姿、滚动、色带与离场共用这个时刻，与 20 Hz 游戏 tick 解耦。
        currentFrame = animationTime();
        if (!bootAccepted && (client.world != null
                || (bootExitAt >= 0 && client.getOverlay() == null && bootElapsed() >= bootDuration()))) {
            bootAccepted = true;
            // 首启离场后不再绘制这三行。释放排版缓存，不影响其它界面仍在使用的字形纹理。
            MenuArt.clearBootLines();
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

    private static int bootRevealAt() {
        return preferences.reducedMotion ? 0 : BOOT_LEAVE - BOOT_OVERLAP;
    }

    private static double bootElapsed() {
        return bootExitAt < 0 ? -1 : Math.max(0, frameTime() - bootExitAt);
    }

    public static boolean drawBootIfWaiting(Screen screen, DrawContext context) {
        var client = MinecraftClient.getInstance();
        if (client.currentScreen != screen || !blockingBoot(screen)
                || (client.getOverlay() == null && bootElapsed() >= bootRevealAt())) {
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
        if (page.kind != Kind.TITLE && page.kind != Kind.LOAD && page.kind != Kind.PAUSE
                && !(screen instanceof OptionsScreen) && age < 180) {
            int overlay = MenuArt.opacity(0x62160A1A, 1 - MenuArt.easeOut(MenuArt.clampProgress(age, 180)));
            context.fill(0, 0, screen.width, screen.height, overlay);
        }
        if (pending != null && pending.screen == screen && page.kind != Kind.TITLE && page.kind != Kind.PAUSE
                && !(screen instanceof OptionsScreen)) {
            float fade = MenuArt.smooth(MenuArt.clampProgress(time - pending.start, pending.duration));
            context.fill(0, 0, screen.width, screen.height, MenuArt.opacity(0x7D160A1A, fade));
        }
        if (blockingBoot(screen) && bootElapsed() >= bootRevealAt()) {
            float alpha = 1 - MenuArt.smooth(MenuArt.clampProgress(bootElapsed() - bootRevealAt(), bootDuration() - bootRevealAt()));
            // 在同一帧先画完整的主题主菜单，再叠加正在消退的首启画面，切换中不会露出原版的空底图。
            MenuArt.boot(context, screen.width, screen.height, bootArtTime(), true, bootElapsed(), alpha);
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
        boolean decorations = page.kind != Kind.COMPAT;
        MenuArt.background(context, screen.width, screen.height, world, decorations, frameTime() - theatreStarted);
        if (page.kind == Kind.TITLE) {
            double leaving = pending == null ? -1 : frameTime() - pending.start;
            MenuArt.title(context, screen.width, screen.height, page.titleButtonsTop, elapsed, leaving);
            drawTitleAudioPanel(context, screen, page.audioPanelPose());
        } else if (page.kind == Kind.FORM) {
            drawFormPanel(screen, context);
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
            MenuCanvas.surface(context, screen.width - volumeWidth - 35, titleAudioY(screen) - 2,
                    volumeWidth + 27, 23, MenuCanvas.CARD, .04F, hue(7600), .98F);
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
            if (child instanceof ClickableWidget widget && widget.visible && widget.getWidth() >= 100) {
                left = Math.min(left, widget.getX());
                right = Math.max(right, widget.getX() + widget.getWidth());
                top = Math.min(top, widget.getY());
                bottom = Math.max(bottom, widget.getY() + widget.getHeight());
            }
        }
        if (right > left && bottom > top) {
            MenuCanvas.surface(context, left - 13F, top - 16F, right - left + 26F, bottom - top + 28F,
                    MenuCanvas.CARD, .14F, hue(8000), .90F);
        }
    }

    public static boolean renderNativeHeading(DrawContext context, Text title, int x, int y) {
        if (page == null || MinecraftClient.getInstance().currentScreen != page.screen
                || !title.equals(page.screen.getTitle()) || x != page.screen.width / 2 || y > (page.kind == Kind.WORLD ? 58 : 32)
                || (page.kind != Kind.OPTIONS && page.kind != Kind.FORM && page.kind != Kind.LIST && page.kind != Kind.WORLD)) {
            return false;
        }
        return MenuFonts.center(context, title, x, y - 3.0F, page.screen.width - 22, 13.4F,
                true, true, 0xFFFCE8EE);
    }

    public static boolean renderThemedText(DrawContext context, TextWidget widget, float alignment) {
        if (page == null || MinecraftClient.getInstance().currentScreen != page.screen) {
            return false;
        }
        Text text = widget.getMessage();
        if ((page.kind == Kind.PAUSE || page.kind == Kind.WORLD) && text.equals(page.screen.getTitle())) {
            // 暂停标题是独立 TextWidget，不经过 drawCenteredTextWithShadow。保留其原生占位，
            // 由同一组飞行动画平移它，文字仍以屏幕中央对齐。
            return MenuFonts.center(context, text, page.screen.width * .5F, widget.getY() - 2,
                    page.screen.width - 22, 13.4F, true, true, 0xFFFCE8EE);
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
        float width = Math.min(page.screen.width - 135F, MenuFonts.width(edition, 6.9F, false, true));
        MenuCanvas.ornament(context, 12, 12, 8, 8, 340, 512, 128, 128, 0xFFEEAAC2);
        return MenuFonts.center(context, edition, 23 + width * .5F, 12, width, 6.9F,
                false, true, 0xFFBDAABB, 1);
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
        double changeAge = page == null || page.status == null ? age : now - page.statusAt;
        // 连续连接、读档和下载地形会更换 Screen。文字按页面重新计时，星系在各页间共享同一时钟。
        lastWorldOrbit = now - BOOT_TIME;
        MenuArt.loading(context, screen.width, screen.height, status, lastWorldOrbit, changeAge, -1);
    }

    public static void noteConnectionStatus(Screen screen, Text status) {
        if (page != null && page.screen == screen && !status.equals(page.status)) {
            page.status = status;
            page.statusAt = frameTime();
        }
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
        lastWorldOrbit = frameTime() - BOOT_TIME;
        MenuArt.loading(context, screen.width, screen.height, worldMessage(screen), lastWorldOrbit, Double.POSITIVE_INFINITY, -1);
    }

    private static Text worldMessage(Screen screen) {
        Text title = screen.getTitle();
        return title.getContent() instanceof TranslatableTextContent text && "selectWorld.resource_load".equals(text.getKey())
                ? Text.translatable("selectWorld.data_read") : title;
    }

    public static void resetWorldPreparation(Screen next) {
        // 只允许从保存界面接到正常返回页，后续切页立即清理。失败页和其他重载不借用保存退场。
        saveReleasePending = showingSave && (next instanceof TitleScreen || next instanceof SelectWorldScreen
                || next instanceof MultiplayerScreen);
        saveReleaseAt = -1;
        showingSave = false;
    }

    public static void renderSplash(DrawContext context, boolean startup, float progress, double age, double finishing) {
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        if (startup) {
            MenuArt.boot(context, width, height, bootArtTime(), false, -1, 1);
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
        if (client.currentScreen != null || client.getOverlay() != null || client.world == null) {
            return;
        }
        double time = frameTime();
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
            case TITLE -> !MUSIC_TOGGLE_KEY.equals(key);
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
        int duration = preferences.reducedMotion ? 95 : switch (page.kind) {
            case TITLE -> Math.max(520, 366 + Math.max(0, ranks.size() - 1) * 30);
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
        pending = new Pending(screen, button, run, time, duration, rippleX, rippleY,
                java.util.concurrent.ThreadLocalRandom.current().nextBoolean() ? 1 : -1, enteringWorld, ranks);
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
        MenuCanvas.surface(context, x, y, width, height, style, highlight, phase, 1);
        drawKeyboardFocus(context, button, 1);
        ripple(context, button);
        if (page.kind == Kind.TITLE && MUSIC_TOGGLE_KEY.equals(key)) {
            // 音量可由鼠标拖动、键盘或静音键修改，图标逐帧读取播放器使用的同一份菜单音量。
            int u = preferences.music == 0 ? 384 : 256;
            float size = height * .69F;
            MenuCanvas.ornament(context, x + (width - size) / 2F, y + (height - size) / 2F,
                    size, size, u, 760, 128, 128, 0xFFF7CEE3);
            return true;
        }
        int color = button.active ? animatedLabelTint(highlight, phase) : 0xFFC0B8C1;
        float fontSize = MathHelper.clamp(height * (page.kind == Kind.TITLE ? .41F : .46F), 6.4F, 10.8F);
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
        MenuCanvas.surface(context, button.getX(), button.getY(), button.getWidth(), button.getHeight(),
                MenuCanvas.ICON, highlight(button), hue(5200), 1);
        MenuCanvas.ornament(context, button.getX() + (button.getWidth() - size) / 2, button.getY() + (button.getHeight() - size) / 2,
                size, size, u, 760, 128, 128, 0xFFF3C6D9);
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
        MenuCanvas.surface(context, x, y, width, height, MenuCanvas.INPUT, field.isFocused() ? .88F : .05F, hue(5400), 1);
        return true;
    }

    static float highlight(ClickableWidget widget) {
        WidgetHover hover = page == null ? null : page.hoverOf(widget);
        return hover == null ? 0 : hover.amount;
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
                    widget.getWidth() + 2.2F, widget.getHeight() + 2.2F, MenuCanvas.KEY_FOCUS, 0, 0, opacity);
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

    public static void listSurface(EntryListWidget<?> list, DrawContext context) {
        MenuCanvas.surface(context, list.getRowLeft() - 7.5F, list.getY() + 1.5F, list.getRowWidth() + 15F,
                list.getBottom() - list.getY() - 3F, MenuCanvas.CARD, .18F, hue(9400), .73F);
    }

    public static void row(EntryListWidget<?> list, DrawContext context, int index, int x, int y, int width, int height) {
        if (!decoratesList(list)) {
            return;
        }
        Object entry = list.children().get(index);
        if (entry == list.getSelectedOrNull()) {
            return; // 选中行由 drawSelectionHighlight 在同一层绘制，沿用原生焦点逻辑。
        }
        // 统计项的原生行高很密，正文接近卡片下边缘。利用原版行距多留几像素的底板。
        float cardHeight = page.screen instanceof StatsScreen ? height + 2.5F : height - .6F;
        MenuCanvas.surface(context, x - 1, y - .4F, width + 1.6F, cardHeight,
                MenuCanvas.CARD, 0, hue(9000), .91F);
    }

    public static void selectedRow(DrawContext context, int x, int y, int width, int height, boolean focused) {
        MenuCanvas.surface(context, x - 1, y - .4F, width + 1.6F, height - .6F,
                MenuCanvas.SELECTED, focused ? .82F : .41F, hue(7400), .95F);
    }

    private static void releasePage() {
        if (page != null) {
            page.restorePositions();
            if (pending != null && pending.screen == page.screen) {
                pending = null;
            }
            page = null;
        }
    }

    private record Pending(Screen screen, ButtonWidget button, Runnable run, double start, int duration,
                           float x, float y, int direction, boolean enteringWorld,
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
        private double previousFrame = Double.NaN;
        private int renderFrame;
        private Text status;
        private double statusAt;
        private float clickX;
        private float clickY;
        private double clickTime = Double.NEGATIVE_INFINITY;

        Page(Screen screen, Kind kind, double time) {
            this.screen = screen;
            this.kind = kind;
            this.startedAt = time;
            boolean animateEntrance = entranceTarget == screen;
            this.scatterEntrance = kind == Kind.PAUSE || kind == Kind.OPTIONS && animateEntrance;
            this.titleCornerEntrance = kind == Kind.TITLE && animateEntrance;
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
                    int targetY = slot == null ? widget.getY() + (utility ? 0 : footerShift) : slot.y();
                    // 原版连接页取消按钮在高窗口会压到正圆星系。只下移这一个按钮，并同步真实命中区域。
                    if (screen instanceof ConnectScreen && "gui.cancel".equals(translationKey(widget))) {
                        targetY = Math.max(targetY, Math.round(screen.height * .82F));
                    }
                    boolean mute = kind == Kind.TITLE && MUSIC_TOGGLE_KEY.equals(translationKey(widget));
                    boolean credits = kind == Kind.TITLE && "title.credits".equals(translationKey(widget));
                    if (mute || credits) {
                        // 某些模组在 init 末尾整体平移标题按钮。页脚工具重新对齐到各自的真实可点击位置。
                        targetY = mute ? titleAudioY(screen) + 2 : screen.height - 11;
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
                        widget.setX(screen.width - widget.getWidth() - 9);
                    }
                    widget.setY(targetY);
                    if (kind == Kind.TITLE && !utility && widget.visible && widget.getWidth() >= 100) {
                        firstMenuButton = Math.min(firstMenuButton, targetY);
                    }
                }
            }
            titleButtonsTop = firstMenuButton;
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
            double dt = Double.isNaN(previousFrame) ? 0 : MathHelper.clamp(time - previousFrame, 0, 50);
            previousFrame = time;
            renderFrame++;
            boolean moving = !preferences.reducedMotion && kind != Kind.COMPAT && kind != Kind.OPTIONS
                    && kind != Kind.LOAD && !(screen instanceof CreateWorldScreen);
            boolean exiting = pending != null && pending.screen == screen;
            boolean scatter = !preferences.reducedMotion
                    && (kind == Kind.PAUSE || screen instanceof OptionsScreen && (scatterEntrance || exiting));
            double elapsed = time - startedAt;
            float cornersRemaining = moving && titleCornerEntrance
                    ? 1 - MenuArt.easeOut(MenuArt.clampProgress(elapsed, TITLE_CORNERS_ENTER)) : 0;
            for (int i = 0; i < order.size(); i++) {
                Position position = order.get(i);
                ClickableWidget widget = position.widget;
                float dx = 0;
                float dy = 0;
                float angle = 0;
                float pauseFlight = 0;
                if (scatter) {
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
                } else if (moving && exiting) {
                    int rank = pending.ranks.getOrDefault(widget, 0);
                    int stagger = switch (kind) {
                        case TITLE -> 56 + rank * 30;
                        default -> Math.min(rank, 8) * 9;
                    };
                    int flight = kind == Kind.TITLE ? 310 : Math.max(1, pending.duration - stagger);
                    float t = MenuArt.clampProgress(time - pending.start - stagger, flight);
                    float progress = MenuArt.smooth(t);
                    if (kind == Kind.TITLE) {
                        int horizontal = (rank % 2 == 0 ? pending.direction : -pending.direction);
                        dx = progress * horizontal * (screen.width + widget.getWidth());
                        angle = progress * horizontal * .085F;
                    } else if (pending.enteringWorld) {
                        dy = progress * (screen.height + widget.getHeight());
                    } else {
                        dy = progress * 10;
                    }
                } else if (moving && !position.utility) {
                    int delay = kind == Kind.TITLE ? 115 + Math.min(i, 12) * 33 : Math.min(i, 8) * 20;
                    float entrance = MenuArt.easeOut(MenuArt.clampProgress(elapsed - delay, 350));
                    dy = (1 - entrance) * 24;
                    if (kind == Kind.TITLE) {
                        // 浮动相位在悬停时逐渐放慢，离开后接着走。保留小数坐标，不再逐帧写控件整数位置。
                        position.idleTime += dt * (1 - position.hover.amount);
                        float wave = (float) Math.sin(position.idleTime / 840.0 + i * 1.6);
                        dy += entrance * wave * (preferences.lowDetail ? .43F : .94F);
                        angle = .008F * wave * entrance;
                    }
                }
                if (position.utility && cornersRemaining > 0) {
                    // 起点以实际控件边缘计算。页脚以音乐面板的上沿为基准，版权字样与面板同时从下方入场。
                    int outside = "wathe.menu.options".equals(translationKey(widget))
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
            if (kind == Kind.COMPAT || kind == Kind.OPTIONS || kind == Kind.LOAD) {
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
        private final WidgetHover hover = new WidgetHover();
        private double idleTime;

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
        TITLE, PAUSE, LIST, WORLD, FORM, CONFIRM, OPTIONS, LOAD, COMPAT;

        static Kind of(Screen screen) {
            if (screen == null) return null;
            if (screen instanceof TitleScreen) return TITLE;
            if (isWorldPreparation(screen)) return LOAD;
            if (screen instanceof GameMenuScreen pause && pause.shouldShowMenu()) return PAUSE;
            if (screen instanceof MultiplayerScreen || screen instanceof SelectWorldScreen || screen instanceof PackScreen) return LIST;
            if (screen instanceof DirectConnectScreen || screen instanceof AddServerScreen) return FORM;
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
