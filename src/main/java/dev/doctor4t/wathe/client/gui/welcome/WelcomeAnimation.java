package dev.doctor4t.wathe.client.gui.welcome;

import dev.doctor4t.wathe.api.WatheGameModes;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.WelcomeColorComponent;
import dev.doctor4t.wathe.client.WatheClient;
import dev.doctor4t.wathe.client.gui.RoleAnnouncementTexts.RoleAnnouncementText;
import dev.doctor4t.wathe.client.gui.menu.MenuTheme;
import dev.doctor4t.wathe.game.GameConstants;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Language;
import net.minecraft.util.math.MathHelper;

import java.util.Random;

/** 一次公告拥有自己的文字、随机轨迹、声音实例。只在客户端创建，不影响服务端安全时间或职业分配。 */
public final class WelcomeAnimation {
    // 沿用原版剩余 200/180/120/60/1 tick 的五次触发。统一用 tick 做拍点，渲染时再插值得到毫秒。
    static final int RISER = GameConstants.FADE_TIME * 2;
    static final int FIRST = RISER + 20;
    static final int STINGER = RISER + 199;
    static final int TEXT_END = (STINGER - 1) * 50;
    static final int CLOSE = TEXT_END - 700;
    static final int END = STINGER * 50 + 650;

    private final RoleAnnouncementText role;
    private final int killers;
    private final int targets;
    private final long seed = new Random().nextLong();
    private final WelcomeSoundController sounds = new WelcomeSoundController();
    private int tick = -1;
    private int waitTicks;
    private boolean wasActive;
    private WelcomeTextLayout layout;
    private WelcomeParticleRenderer particles;

    public WelcomeAnimation(RoleAnnouncementText role, int killers, int targets) {
        this.role = role;
        this.killers = killers;
        this.targets = targets;
    }

    public static boolean supports(GameWorldComponent game) {
        var mode = game.getGameMode();
        return mode != null && (WatheGameModes.MURDER_ID.equals(mode.identifier)
                || GameConstants.HARPY_MODDED_GAME_MODE_ID.equals(mode.identifier));
    }

    static int beat(int row) {
        return FIRST + row * 60;
    }

    /** 暂停时与本地声音一起暂停。重复公告、停局、切模式或断线由外层清理，正常结束则留足原声尾音。 */
    public boolean tick(MinecraftClient client, GameWorldComponent game) {
        if (!supports(game) || game.getGameStatus() == GameWorldComponent.GameStatus.STOPPING) return false;
        // 服务端可能在欢迎包之后才完成 ACTIVE 同步，不能因开局尚未同步就丢弃；一旦正式开局则不跨局保留。
        if (game.getGameStatus() == GameWorldComponent.GameStatus.ACTIVE) wasActive = true;
        else if (wasActive) return false;
        if (client.isPaused()) return true;
        // 加载阻塞或服务器同步较晚时，黑幕可能仍把声音总线压到零。只在起奏前短暂等待，绝不重写用户音量。
        if (tick + 1 == RISER && (client.player == null || WatheClient.isRoundFadeMuted())
                && waitTicks++ < 20) return true;
        sounds.tick(client, ++tick);
        if (tick * 50 >= END) {
            layout = null;
            particles = null;
            return sounds.playing(client.getSoundManager());
        }
        return true;
    }

    public void stop() {
        sounds.stop(MinecraftClient.getInstance().getSoundManager());
    }

    public void render(TextRenderer font, DrawContext context, float delta) {
        float ms = (tick + MathHelper.clamp(delta, 0, 1)) * 50;
        if (ms < FIRST * 50 || ms >= END) return;
        int width = context.getScaledWindowWidth(), height = context.getScaledWindowHeight();
        // 语言包重载与 GUI 缩放改变字宽。重新排版时沿用随机种子，不重播声音也不重置漂浮相位。
        if (layout == null || !layout.matches(font, width, height, Language.getInstance())) {
            layout = new WelcomeTextLayout(font, width, height, role, killers, targets, seed);
            particles = new WelcomeParticleRenderer(layout, seed);
        }
        boolean reduced = MenuTheme.reducedMotion();
        layout.position(ms, reduced);
        particles.render(context, ms, reduced, MenuTheme.lowDetail());
        if (ms < TEXT_END) {
            // 每帧读同步后的开关，正在播放的公告也能直接换色，不重播音乐或重新生成星尘。
            var world = MinecraftClient.getInstance().world;
            if (world != null) layout.draw(context, ms, reduced, WelcomeColorComponent.KEY.get(world.getScoreboard()));
        }
    }
}
