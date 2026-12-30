package dev.doctor4t.wathe.client.gui.menu;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.api.client.input.ClientInputApi;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DownloadingTerrainScreen;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.ProgressScreen;
import net.minecraft.client.gui.screen.ReconfiguringScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.world.LevelLoadingScreen;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import static dev.doctor4t.wathe.client.gui.menu.ExpressDraw.*;
import static java.lang.Math.*;

/**
 * 仅处理客户端的一次入场。既不修改握手与存档流程，也不把模拟进度写回原版界面。
 * 连接 / 读取 / 建图 / 下载地形之间可以替换 Screen，整次传唤共用一个时钟。
 */
final class ExpressJourney {
    static final double HALL=2.46, FLIGHT=6.56, END=8.40;
    private static final double WAIT=FLIGHT+.45;
    private static final String[] CUES={"paper","stamp","tear","clue","clue","snap","bell","wings"};
    private static final double[] AT={0,HALL*.315,HALL*.674,HALL+.111*(FLIGHT-HALL),
            HALL+.313*(FLIGHT-HALL),HALL+.80*(FLIGHT-HALL),FLIGHT,FLIGHT+.52*(END-FLIGHT)};
    private static ExpressJourney active;
    private final List<PositionedSoundInstance> sounds=new ArrayList<>();
    // 一次传唤共用这三项。目的地负责信纸抬头和原有庭审灯色，纸签有自己独立的随机顺序。
    final String destination;
    final int courtRoute;
    final ExpressClues clues = new ExpressClues();
    private double lastFrame=Double.NaN, clock, scene;
    private double readyAt=-1, readyScene, revealDuration;
    // 记录已真正显示的时间。不能用进入世界以来的墙钟直接求值，主线程阻塞时玩家看不到中间帧。
    private final boolean complete=MenuTheme.completeTransitions() && !MenuTheme.reducedMotion();
    private double displayElapsed, displayScene;
    private int nextSound;
    private boolean drawn;
    private RevealBuffer revealBuffer;

    // 世界帧中共用的实体缓冲可能被 ImmediatelyFast 按纹理重新分批，导致帷幔、火焰和座席反序。
    // 揭幕和归档各使用没有固定分层缓冲的原版 Immediate。切换纹理即按提交顺序结算，
    // 不改第三方的全局批处理开关，也不为每帧创建直接内存。
    static final class RevealBuffer extends VertexConsumerProvider.Immediate {
        RevealBuffer() { super(new BufferAllocator(96 * 1024), new LinkedHashMap<>()); }
        void release() { allocator.close(); }
    }

    private ExpressJourney(String name) {
        // 只使用玩家看见的显示名，不记录或渲染服务器地址、端口、登录信息或存档路径。
        String safe=name==null?"":name.strip().replace('\n',' ').replace('\r',' ');
        destination=safe.codePointCount(0,safe.length())>24?safe.substring(0,safe.offsetByCodePoints(0,23))+"…":safe;
        // 保留原型中钟塔、湖畔和雪原的三种环境光。这里只传给 ExpressCourt，不再用来选证词。
        courtRoute=switch (destination) {
            case "绯红钟塔","Crimson Belfry" -> 0;
            case "月影湖畔","Moonlit Lake" -> 1;
            case "白夜雪原","Snowbound" -> 2;
            default -> Math.floorMod(destination.hashCode(),3);
        };
    }

    static void begin(String displayName) {
        cancel();
        ExpressReturn.cancel();
        ExpressMotion.toJourney();
        active=new ExpressJourney(displayName);
    }

    /** 仅在完整播放、世界已就绪且仍被动画盖住时生效。使用现有输入 API，不接管原版加载界面。 */
    static void registerSkip() {
        var id=Identifier.of("wathe","menu_transition");
        ClientInputApi.registerKeyboardRule(id,ClientInputApi.DEFAULT_PRIORITY, event -> {
            if (event.action()!=GLFW.GLFW_PRESS || !canSkip(event.client())) return ClientInputApi.Decision.PASS;
            // 空格只消费这次按下，避免跳过时同时跳跃。移动、物品栏、聊天和 Esc 正常派发并立即露出世界。
            // 截图、音量和 F11 等系统操作不提前结束动画。
            int key=event.key();
            if (key==GLFW.GLFW_KEY_SPACE) {
                cancel();
                return ClientInputApi.Decision.BLOCK;
            }
            var options=event.client().options;
            int scan=event.scanCode();
            if (options.forwardKey.matchesKey(key,scan) || options.backKey.matchesKey(key,scan)
                    || options.leftKey.matchesKey(key,scan) || options.rightKey.matchesKey(key,scan)
                    || options.sneakKey.matchesKey(key,scan) || options.jumpKey.matchesKey(key,scan)
                    || options.attackKey.matchesKey(key,scan) || options.useKey.matchesKey(key,scan)) cancel();
            return ClientInputApi.Decision.PASS;
        });
        ClientInputApi.registerMouseButtonRule(id,ClientInputApi.DEFAULT_PRIORITY,event -> {
            // 首次点击只揭幕，避免在看不到准星时误攻击或使用物品。释放事件始终交回原版。
            if (event.action()==GLFW.GLFW_PRESS && canSkip(event.client())
                    && (event.button()==GLFW.GLFW_MOUSE_BUTTON_LEFT || event.button()==GLFW.GLFW_MOUSE_BUTTON_RIGHT)) {
                cancel();
                return ClientInputApi.Decision.BLOCK;
            }
            return ClientInputApi.Decision.PASS;
        });
    }

    private static boolean canSkip(MinecraftClient client) {
        return active!=null && active.complete && active.readyAt>=0 && active.displayScene<END
                && client.currentScreen==null && client.getOverlay()==null && client.world!=null && !MenuTheme.reducedMotion();
    }

    private static boolean preparation(Screen screen) {
        if (!(screen instanceof MessageScreen) ||
                !(screen.getTitle().getContent() instanceof TranslatableTextContent tr)) return false;
        return switch (tr.getKey()) {
            case "selectWorld.data_read", "selectWorld.resource_load", "createWorld.preparing" -> true;
            default -> false;
        };
    }

    static void changing(Screen next) {
        if (active==null || next==null) return;
        // 1.21.1 在读档与真正建图之间会短暂使用 ProgressScreen。它必须继承同一个名称和落印拍点。
        if (active.readyAt<0 && (next instanceof ConnectScreen || next instanceof ProgressScreen || next instanceof DownloadingTerrainScreen
                || next instanceof LevelLoadingScreen || next instanceof ReconfiguringScreen || preparation(next))) return;
        // 失败、取消、回退、另开屏幕或进入局内菜单立即放弃本次残影。保存退出和普通重载不借用它。
        cancel();
    }

    static void cancel() {
        if (active==null) return;
        var manager=MinecraftClient.getInstance().getSoundManager();
        for (var cue:active.sounds) manager.stop(cue);
        if (active.revealBuffer!=null) active.revealBuffer.release();
        active=null;
    }

    static boolean active() { return active!=null; }

    static boolean loading(Screen screen, DrawContext context, Text status, int percent) {
        // 直接启动单人存档可能没有先经过列表。已有世界内的复活、传送沿用原有地形页。
        if (active==null && (screen instanceof ConnectScreen || screen instanceof LevelLoadingScreen || preparation(screen))) {
            begin("");
        }
        if (active==null || active.readyAt>=0) return false;
        double now=MenuTheme.frameTime();
        ExpressJourney j=active;
        double step=Double.isNaN(j.lastFrame)?0:clamp((now-j.lastFrame)*.001,0,j.complete?.05:.15);
        j.lastFrame=now;
        j.clock+=step;
        // 早已完成握手时适当加快放映。长时间等待则停在展翼处，保留摆灯、烛焰、尘埃和真实状态。
        double rate=!j.complete && screen instanceof DownloadingTerrainScreen?1.68:1;
        j.scene=min(WAIT,j.scene+step*rate);
        j.displayScene=j.scene;
        j.drawn=true;
        j.soundsUntil(j.scene,false,false);
        ExpressDraw g=new ExpressDraw(context,screen.width,screen.height);
        String line=status==null?"":status.getString();
        if (screen instanceof DownloadingTerrainScreen) line=Text.translatable("multiplayer.downloadingTerrain").getString();
        if (screen instanceof LevelLoadingScreen) line=ExpressScene.text("trial.terrain","正在生成地形…","Preparing terrain…");
        if (screen instanceof ProgressScreen && line.isBlank()) line=Text.translatable("menu.working").getString();
        if (line.isBlank()) line=Text.translatable("connect.joining").getString();
        j.paint(g,j.scene,0,false);
        ExpressTrialArt.status(g,line,percent,j.scene,j.clock);
        return true;
    }

    /**
     * 由真实世界首帧触发。默认在这一层续画完整动画，关闭后沿用快连分支，世界和网络照常 tick。
     * 若加载快到连首帧都没显示，完整模式仍从传唤状开始。受伤、死亡和已有对局必须让位。
     */
    static boolean reveal(MinecraftClient client,double now) {
        ExpressJourney j=active;
        if (j==null) return false;
        // 晚加入正在运行的对局时，优先显示真实游戏公告、视野和战斗 HUD。
        if ((!j.drawn && !j.complete) || client.options.hudHidden || client.player==null || !client.player.isAlive()
                || client.player.hurtTime>0 || client.player.isOnFire() || client.player.getAir()<=0
                || GameWorldComponent.KEY.get(client.world).isRunning()) {
            cancel();
            return true;
        }
        boolean still=MenuTheme.reducedMotion();
        if (j.readyAt<0) {
            j.readyAt=now;
            j.readyScene=j.scene;
            j.lastFrame=now;
            // 从上一张确实画出的纸页或庭审继续。世界构建期间的阻塞不能直接跳过最后的揭幕。
            j.revealDuration=still?.16:j.complete?END-j.scene:j.scene>=FLIGHT?1.20:j.scene>=HALL?1.30:1.11;
        }
        // 首帧只按最后画出的进度衔接。完整模式单帧至多推进 50 ms，进入世界的首次上传和着色器编译
        // 只会短暂停住动画。即使阻塞长达几秒，也不能把这段空白时间误认为玩家已经看过的帧。
        double wall=max(0,(now-j.readyAt)*.001);
        double elapsed=j.complete && !still?j.displayElapsed+clamp((now-j.lastFrame)*.001,0,.05):wall;
        j.displayElapsed=elapsed;
        j.lastFrame=now;
        double age=elapsed-j.revealDuration;
        if (age>=(still?0:1.8)) {
            // 正常播完允许开庭钟声的余韵结束；用户中途切屏则由 changing 精确停止自己的声源。
            if (j.revealBuffer!=null) j.revealBuffer.release();
            active=null;
            return true;
        }
        if (j.revealBuffer==null) j.revealBuffer=new RevealBuffer();
        var ctx=new DrawContext(client,j.revealBuffer);
        // 只抬高独立的交接图层，防止原版物品栏文字和第三方 HUD 在蝶群揭幕前穿透底幕。
        ctx.getMatrices().translate(0,0,750);
        ExpressDraw g=new ExpressDraw(ctx,ctx.getScaledWindowWidth(),ctx.getScaledWindowHeight());
        if (age>=0) {
            j.displayScene=END;
            ExpressTrialArt.after(g,age,j.destination);
        } else if (still) {
            // 首先收暗完整静态画面，随后才淡出覆盖色，不逐层改变透明度。
            double k=elapsed/j.revealDuration;
            if (k<.4) j.paint(g,j.readyScene,elapsed,true);
            g.wash(rgba(0x140A19,k<.4?smooth(k,0,.4):1-smooth(k,.4,1)));
        } else if (j.complete) {
            double e=j.readyScene+elapsed;
            j.displayScene=e;
            j.soundsUntil(e,false,false);
            // 这里的 reveal 只允许剪开底幕，禁止走快连捷径，证词、点灯与断线仍按完整拍点绘制。
            j.paint(g,e,elapsed,true);
            double opacity=1-silk(e,FLIGHT+.24,FLIGHT+.84);
            if (opacity>.001) {
                double size=clamp(g.height*.019,5.8,12);
                g.push().fade(opacity);
                g.glow(g.width*.5,g.height*.923,size*10,0x100814,.86,.21);
                g.label(ExpressScene.text("transition.skip","空格跳过","Space to skip"),g.width*.5,
                        g.height*.923,g.width*.54,size,0xFFF0C9AC,false,false);
                g.pop();
            }
        } else {
            double t=elapsed/j.revealDuration;
            boolean shortTrip=j.readyScene<HALL;
            double e;
            if (j.readyScene>=FLIGHT) {
                e=mix(j.readyScene,END,t);
            } else if (shortTrip && t<.215) {
                e=mix(j.readyScene,HALL,smooth(t,0,.215));
            } else {
                double start=shortTrip?.215:0;
                double join=shortTrip?.413:.335;
                e=t<join?mix(max(HALL,j.readyScene),FLIGHT,unit(t,start,join))
                        :mix(FLIGHT,END,unit(t,join,1));
            }
            j.displayScene=e;
            j.soundsUntil(e,true,shortTrip);
            j.paint(g,e,elapsed,true);
        }
        ctx.draw();
        return true;
    }

    private void paint(ExpressDraw g,double e,double elapsed,boolean reveal) {
        boolean shortTrip=reveal && !complete && readyScene<HALL;
        ExpressTrialArt.paint(g,e,clock+elapsed,this,shortTrip,reveal);
    }

    private void soundsUntil(double e,boolean revealing,boolean shortTrip) {
        // 只消费跨过的拍点。快连、省略的镜头与阻塞期间不堆放多段音效。静音和主音量与现有菜单相同。
        int selected=-1;
        while (nextSound<AT.length && e>=AT[nextSound]) {
            int i=nextSound++;
            if (revealing && i<(shortTrip?6:5)) continue;
            selected=i;
        }
        if (selected<0) return;
        var instance=cue(CUES[selected]);
        if (instance!=null) sounds.add(instance);
    }

    /** 菜单、卷宗与烛火均为独立短拟音。尊重主音量和菜单静音，不干预其他模组的声音分类。 */
    static PositionedSoundInstance cue(String name) {
        if (MenuTheme.reducedMotion() || MenuTheme.preferences().music<=0) return null;
        float level=(float)(.56*pow(MenuTheme.preferences().music/100.,1.25));
        var event=SoundEvent.of(Identifier.of("wathe","menu.trial."+name));
        var instance=PositionedSoundInstance.master(event,1,level);
        MinecraftClient.getInstance().getSoundManager().play(instance);
        return instance;
    }
}
