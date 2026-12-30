package dev.doctor4t.wathe.client.gui.menu;

import dev.doctor4t.wathe.mixin.client.menu.MenuScreenAccess;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.DirectConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerServerListWidget;
import net.minecraft.client.gui.screen.pack.PackListWidget;
import net.minecraft.client.gui.screen.pack.PackScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.screen.world.WorldListWidget;
import net.minecraft.client.gui.widget.AlwaysSelectedEntryListWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;

import java.util.List;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;

/** 临时快照只用于客户端返回页面，服务器地址和存档目录名不写入配置或日志。 */
public final class MenuNavigation {
    private static final WeakHashMap<Screen, Restore> RESTORES = new WeakHashMap<>();
    private static Origin joining;
    private static Origin playing;
    private static Origin leaving;
    private static PackReload applyingPacks;
    private static PackReload reloadingPacks;

    private MenuNavigation() {
    }

    public static void beginMultiplayer(MinecraftClient client, Screen parent, boolean quickPlay) {
        joining = null;
        if (quickPlay || !(parent instanceof MultiplayerScreen multi)) {
            return;
        }
        MenuScreenAccess.Multiplayer access = (MenuScreenAccess.Multiplayer) multi;
        MultiplayerServerListWidget list = access.wathe$servers();
        if (list == null) {
            return;
        }
        boolean direct = client.currentScreen instanceof DirectConnectScreen;
        String focus = direct && list.getSelectedOrNull() == null ? "selectServer.direct" : focusedButton(multi);
        joining = new ServerOrigin(access.wathe$parent(), capture(list, MenuNavigation::serverIdentity), focus);
    }

    public static void beginWorld(SelectWorldScreen screen, WorldListWidget.WorldEntry entry) {
        // 点击、双击及键盘启动存档最终都到这个入口；仅传可见名称，不取本机目录名。
        String displayName=((MenuScreenAccess.WorldEntry) (Object) entry).wathe$level().getDisplayName();
        ExpressJourney.begin(displayName);
        MenuScreenAccess.Worlds access = (MenuScreenAccess.Worlds) screen;
        WorldListWidget list = access.wathe$worlds();
        if (list == null) {
            return;
        }
        Selection selected = new Selection(worldIdentity(entry), list.children().indexOf(entry), list.getScrollAmount());
        joining = new WorldOrigin(access.wathe$parent(), selected, access.wathe$search().getText(), focusedButton(screen), displayName);
    }

    static void tick(MinecraftClient client) {
        if (joining != null && client.world != null) {
            // 加入请求直到真实世界建立前都只是候选来源，失败和取消不会污染下一次进入。
            playing = joining;
            joining = null;
        }
    }

    public static void beforeScreenChange(Screen from, Screen to) {
        if (to instanceof MultiplayerScreen || to instanceof SelectWorldScreen || to instanceof TitleScreen) {
            joining = null;
            if (leaving == null && MinecraftClient.getInstance().world == null) {
                playing = null;
            }
        }
        if (from instanceof PackScreen pack && to != null
                && to.getClass().getName().equals("traben.entity_texture_features.config.screens.ETFConfigScreenMain")) {
            MenuScreenAccess.Packs access = (MenuScreenAccess.Packs) pack;
            RESTORES.put(pack, capturePackScreen(pack, access));
        }
    }

    public static void applyingPacks(MinecraftClient client, Screen parent, Runnable apply,
                                     Consumer<ResourcePackManager> applyPacks) {
        if (!(client.currentScreen instanceof PackScreen source)) {
            apply.run();
            return;
        }
        Restore restore = capturePackScreen(source, (MenuScreenAccess.Packs) source);
        var world = client.world;
        Runnable reopen = () -> {
            if (client.currentScreen == parent && client.world == world) {
                // 旧页面的文件监听在离开时已关闭。用回退后的资源配置新建原生列表，再恢复可用的选择和滚动。
                PackScreen target = new PackScreen(client.getResourcePackManager(), applyPacks,
                        client.getResourcePackDir(), Text.translatable("resourcePack.title"));
                RESTORES.put(target, restore);
                client.setScreen(target);
            }
        };
        applyingPacks = new PackReload(parent, List.copyOf(client.options.resourcePacks),
                List.copyOf(client.options.incompatibleResourcePacks), reopen);
        try {
            apply.run();
        } finally {
            applyingPacks = null;
        }
    }

    public static void trackPackReload(CompletableFuture<Void> future) {
        PackReload request = applyingPacks;
        if (request == null) {
            return; // F3+T、服务器下发和世界自带的资源包保留各自的原版流程。
        }
        reloadingPacks = request;
        future.whenComplete((result, failure) -> {
            if (reloadingPacks == request && !request.recovering) {
                reloadingPacks = null;
            }
        });
    }

    public static List<String> recoverPackSelection(MinecraftClient client, List<String> vanilla) {
        PackReload request = reloadingPacks;
        if (request == null || client.currentScreen != request.parent) {
            return vanilla;
        }
        request.recovering = true;
        // 原版仍负责真正的回退重载。用打开列表前已应用的顺序作为回退集，避免清空玩家原有选择。
        return request.enabled;
    }

    public static void saveRecoveredPacks(MinecraftClient client) {
        if (reloadingPacks == null || !reloadingPacks.recovering) {
            return;
        }
        var enabled = client.getResourcePackManager().getEnabledIds();
        reloadingPacks.enabled.stream().filter(enabled::contains).forEach(client.options.resourcePacks::add);
        reloadingPacks.incompatible.stream().filter(enabled::contains).forEach(client.options.incompatibleResourcePacks::add);
    }

    public static void finishPackRecovery(boolean usable) {
        PackReload request = reloadingPacks;
        reloadingPacks = null;
        if (usable && request != null && request.recovering) {
            request.reopen.run();
        }
    }

    private static final class PackReload {
        private final Screen parent;
        private final List<String> enabled;
        private final List<String> incompatible;
        private final Runnable reopen;
        private boolean recovering;

        private PackReload(Screen parent, List<String> enabled, List<String> incompatible, Runnable reopen) {
            this.parent = parent;
            this.enabled = enabled;
            this.incompatible = incompatible;
            this.reopen = reopen;
        }
    }

    private static Restore capturePackScreen(PackScreen source, MenuScreenAccess.Packs access) {
        Selection available = capture(access.wathe$available(), PackListWidget.ResourcePackEntry::getName);
        Selection selected = capture(access.wathe$selected(), PackListWidget.ResourcePackEntry::getName);
        String focus = focusedButton(source);
        return screen -> {
            var current = (MenuScreenAccess.Packs) screen;
            apply(current.wathe$available(), available, PackListWidget.ResourcePackEntry::getName);
            apply(current.wathe$selected(), selected, PackListWidget.ResourcePackEntry::getName);
            restoreButton(screen, focus);
            return true;
        };
    }

    static String worldDisplayName() {
        return playing instanceof WorldOrigin world ? world.displayName : "";
    }

    public static void beginLeaving() {
        // 只有主动退出在这里提交卷宗。先保留显示名，再交接实际列表的恢复快照。
        ExpressReturn.commit();
        leaving = playing;
        playing = null;
        joining = null;
    }

    /** 将临时来源严格限制在这一次同步退出内，保存、断开连接及目标页决定权仍归原版。 */
    public static void runDisconnect(Runnable disconnect) {
        MinecraftClient client = MinecraftClient.getInstance();
        var world = client.world;
        beginLeaving();
        try {
            disconnect.run();
        } finally {
            // 正常到达目标页时 disconnectTarget 已取走来源，合册继续播放。若其它模组中止
            // 本次退出，只有仍在同一世界且连接未关闭时才保留来源，供用户稍后正常重试。
            var handler = client.getNetworkHandler();
            if (leaving != null && world != null && client.world == world && handler != null
                    && handler.getConnection().isOpen() && playing == null && joining == null) {
                playing = leaving;
            }
            leaving = null;
            // 不吞异常、不重复断开、不强行切页。实际页面并未落地时撤回遮罩，恢复暂停页可见性。
            if (!ExpressReturn.landing(client.currentScreen)) {
                ExpressReturn.cancel();
            }
        }
    }

    public static Screen disconnectTarget(Screen vanilla) {
        Origin source = leaving;
        leaving = null;
        if (source instanceof ServerOrigin server && vanilla instanceof MultiplayerScreen) {
            MultiplayerScreen screen = new MultiplayerScreen(server.parent);
            RESTORES.put(screen, target -> {
                MultiplayerServerListWidget list = ((MenuScreenAccess.Multiplayer) target).wathe$servers();
                apply(list, server.selection, MenuNavigation::serverIdentity);
                if (server.focus == null && list.getSelectedOrNull() != null) {
                    target.setFocused(list);
                } else {
                    restoreButton(target, server.focus);
                }
                return true;
            });
            return ExpressReturn.land(screen);
        }
        if (source instanceof WorldOrigin world && vanilla instanceof TitleScreen) {
            SelectWorldScreen screen = new SelectWorldScreen(world.parent);
            RESTORES.put(screen, target -> {
                var access = (MenuScreenAccess.Worlds) target;
                WorldListWidget list = access.wathe$worlds();
                if (!access.wathe$search().getText().equals(world.search)) {
                    access.wathe$search().setText(world.search);
                }
                // 扫描线程只负责产出摘要，原版 renderWidget 下一次取到结果才把占位行换成存档。
                // 两者可能跨帧：若恰好在列表绘制后、帧尾恢复前扫描完成，仅判断 isDone 会把唯一
                // 的恢复机会用在 LoadingEntry 上。保留快照到真实行出现，不在渲染线程等待磁盘。
                var scan = ((MenuScreenAccess.WorldList) list).wathe$levels();
                if (!scan.isDone()) {
                    return false;
                }
                if (scan.isCompletedExceptionally()) {
                    // 原版负责扫描失败或取消后的回退，不能持续写回旧搜索词和焦点。
                    return true;
                }
                if (list.children().stream().anyMatch(WorldListWidget.LoadingEntry.class::isInstance)) {
                    return false;
                }
                // 已经完成显示但目标移除或筛选结果确实为空时，也正常消费快照，不误选其他世界。
                apply(list, world.selection, MenuNavigation::worldIdentity);
                if (world.focus == null) {
                    target.setFocused(access.wathe$search());
                } else {
                    restoreButton(target, world.focus);
                }
                return true;
            });
            return ExpressReturn.land(screen);
        }
        return ExpressReturn.land(vanilla);
    }

    static void restore(Screen screen) {
        Restore restore = RESTORES.get(screen);
        if (restore != null && restore.apply(screen)) {
            RESTORES.remove(screen);
        }
    }

    private static String serverIdentity(MultiplayerServerListWidget.Entry entry) {
        if (entry instanceof MultiplayerServerListWidget.ServerEntry server) {
            ServerInfo data = server.getServer();
            return data.address + '\0' + data.name;
        }
        return null;
    }

    private static String worldIdentity(WorldListWidget.Entry entry) {
        return entry instanceof WorldListWidget.WorldEntry world
                ? ((MenuScreenAccess.WorldEntry) (Object) world).wathe$level().getName() : null;
    }

    private static <E extends AlwaysSelectedEntryListWidget.Entry<E>> Selection capture(AlwaysSelectedEntryListWidget<E> list,
                                                                                          Function<E, String> identity) {
        E selected = list.getSelectedOrNull();
        String key = selected == null ? null : identity.apply(selected);
        return new Selection(key, selected == null ? -1 : list.children().indexOf(selected), list.getScrollAmount());
    }

    private static <E extends AlwaysSelectedEntryListWidget.Entry<E>> void apply(AlwaysSelectedEntryListWidget<E> list,
                                                                                      Selection selection, Function<E, String> identity) {
        if (selection.key != null) {
            List<E> entries = list.children();
            int index = selection.index;
            E match = index >= 0 && index < entries.size() && selection.key.equals(identity.apply(entries.get(index)))
                    ? entries.get(index) : entries.stream().filter(entry -> selection.key.equals(identity.apply(entry)))
                            .findFirst().orElse(null);
            if (match != null) {
                list.setSelected(match);
            }
        }
        list.setScrollAmount(selection.scroll);
    }

    private static String focusedButton(Screen screen) {
        Element focused = screen.getFocused();
        return focused instanceof ClickableWidget widget && !(focused instanceof EntryListWidget<?>)
                ? buttonKey(widget) : null;
    }

    private static String buttonKey(ClickableWidget widget) {
        if (widget.getMessage().getContent() instanceof TranslatableTextContent translated) {
            return translated.getKey();
        }
        return widget.getClass().getName() + '|' + widget.getMessage().getString();
    }

    private static void restoreButton(Screen screen, String key) {
        if (key == null) {
            return;
        }
        for (ClickableWidget button : Screens.getButtons(screen)) {
            if (button.visible && button.active && Objects.equals(key, buttonKey(button))) {
                screen.setFocused(button);
                return;
            }
        }
    }

    @FunctionalInterface
    private interface Restore {
        boolean apply(Screen screen);
    }

    private interface Origin {
    }

    private record ServerOrigin(Screen parent, Selection selection, String focus) implements Origin {
    }

    private record WorldOrigin(Screen parent, Selection selection, String search, String focus, String displayName) implements Origin {
    }

    private record Selection(String key, int index, double scroll) {
    }
}
