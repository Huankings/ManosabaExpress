package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.ProgressScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.text.TranslatableTextContent;

import static java.lang.Math.*;

/**
 * 一次主动退出只创建一本卷宗。三段依次为暂停页退场、原版断开 / 保存、真实目标页上的落印。
 * 不根据 world == null 猜测断线成功。连接初始化也会调用 disconnect，但不会经过暂停页的确认入口。
 */
final class ExpressReturn {
    private static ExpressReturn active;
    private final boolean solo, complete, still;
    private final String name;
    private final double speed;
    private final Screen origin;
    private Screen target;
    private boolean committed;
    private double lastFrame=Double.NaN, readyAt=-1, clock, displayScene;
    private PositionedSoundInstance openSound, closeSound;
    private ExpressJourney.RevealBuffer buffer;

    private ExpressReturn(MinecraftClient client) {
        origin=client.currentScreen;
        solo=client.isInSingleplayer();
        // 只认显示名。直连的默认名称可能就是地址；局域网、快速进入或拿不到存档摘要时留空。
        var server=client.getCurrentServerEntry();
        String label=solo ? MenuNavigation.worldDisplayName() :
                server==null || server.isLocal() || server.name==null || server.name.equalsIgnoreCase(server.address)
                        ? "" : server.name;
        label=label.strip().replace('\n',' ').replace('\r',' ');
        name=label.codePointCount(0,label.length())>22?label.substring(0,label.offsetByCodePoints(0,21))+"…":label;
        still=MenuTheme.reducedMotion();
        complete=MenuTheme.completeTransitions() && !still;
        speed=complete?1:1.24/.80;
    }

    /** 在已有的暂停按钮退场时就开始显影，绝不为合册再推迟真正的退出回调。 */
    static void preview() {
        var client=MinecraftClient.getInstance();
        var server=client.getCurrentServerEntry();
        if (!(client.currentScreen instanceof GameMenuScreen) || client.world==null
                || server!=null && server.isRealm()) return;
        if (active==null) active=new ExpressReturn(client);
    }

    static void commit() {
        preview();
        if (active!=null) active.committed=true;
    }

    static void withdraw() {
        if (active!=null && !active.committed) cancel();
    }

    static Screen land(Screen screen) {
        if (active!=null && active.committed) {
            if (screen instanceof TitleScreen || screen instanceof SelectWorldScreen || screen instanceof MultiplayerScreen) {
                active.target=screen;
            } else cancel();
        }
        return screen;
    }

    static boolean landing(Screen screen) {
        return active!=null && screen!=null && active.target==screen;
    }

    static boolean active() { return active!=null; }

    static boolean stagingList() {
        // 关闭完整播放时，菜单一到就恢复正常操作。保留原有的短淡出，但不延后任何真实热区。
        return active!=null && active.complete && active.target!=null
                && active.target==MinecraftClient.getInstance().currentScreen;
    }

    static float pauseOpacity(Screen screen) {
        if (active==null || active.origin!=screen || active.still) return 1;
        return (float)(1-ExpressDraw.silk(active.displayScene,0,.176));
    }

    /** 原版只会在退出阶段设置这两种过渡页。模组弹窗、举报确认、失败页等要立即获得完整控制。 */
    private static boolean interim(Screen screen) {
        return screen!=null && (screen.getClass()==ProgressScreen.class
                || screen instanceof MessageScreen && screen.getTitle().getContent() instanceof TranslatableTextContent t
                && "menu.savingLevel".equals(t.getKey()));
    }

    static void changing(Screen next) {
        if (active==null || next==active.origin || landing(next)) return;
        if (active.committed && active.target==null && (next==null || interim(next))) return;
        cancel();
    }

    static void cancel() {
        if (active==null) return;
        var manager=MinecraftClient.getInstance().getSoundManager();
        if (active.openSound!=null) manager.stop(active.openSound);
        if (active.closeSound!=null) manager.stop(active.closeSound);
        finish();
    }

    private static void finish() {
        if (active.buffer!=null) active.buffer.release();
        active=null;
    }

    /** 合册遮住了目标列表时，第一下操作只揭开该层，不能透过封皮误删存档、连接服务器或按下返回。 */
    static boolean skip(Screen screen) {
        if (!landing(screen)) return false;
        boolean consume=active.complete && active.displayScene<1.01;
        cancel();
        return consume;
    }

    /** 强制渲染的保存帧也走同一时钟；原版继续拥有存档读写、连接释放和 setScreen 时机。 */
    static boolean preparation(Screen screen, DrawContext ctx) {
        if (active==null || !active.committed || active.target!=null || !interim(screen)) return false;
        var g=new ExpressDraw(ctx,screen.width,screen.height);
        g.wash(0xFF110B1B);
        active.paint(g,MenuTheme.frameTime(),false);
        return true;
    }

    /** 在各模组已提交 GUI 后叠画，避免列表正文、第三方图标和读屏提示被混到书页上。 */
    static void afterFrame(MinecraftClient client,double time) {
        ExpressReturn r=active;
        if (r==null || client.getOverlay()!=null) return;
        boolean landed=landing(client.currentScreen);
        if (!landed && (client.currentScreen!=r.origin || r.committed)) return;
        if (r.buffer==null) r.buffer=new ExpressJourney.RevealBuffer();
        var ctx=new DrawContext(client,r.buffer);
        // Modern UI 的文字与 ReplayMod 复选框可能写过 GUI 深度。将整本卷宗置于它们前面，
        // 不清空世界深度，也不关闭渲染器全局深度测试。此矩阵仅属于独立的短期 DrawContext。
        ctx.getMatrices().translate(0,0,750);
        var g=new ExpressDraw(ctx,ctx.getScaledWindowWidth(),ctx.getScaledWindowHeight());
        boolean done=r.paint(g,time,landed);
        ctx.draw();
        if (done) finish();
    }

    private boolean paint(ExpressDraw g,double time,boolean landed) {
        double step=Double.isNaN(lastFrame)?0:max(0,(time-lastFrame)*.001);
        double before=displayScene;
        lastFrame=time;
        if (landed && readyAt<0) {
            readyAt=time;
            // 实际列表首次出现是独立交接点。快速流程直接接最后半拍，完整流程从上一次绘制位置继续。
            if (!complete && !still) displayScene=.66;
            step=0;
        }
        if (still) {
            // 少动态只在真正的保存阶段放静止印章，恢复列表后短暂淡出，不强制观看整本书。
            if (landed) displayScene+=step;
            if (!committed) return false;
            double k=1-ExpressDraw.silk(displayScene,0,.24);
            g.wash(ExpressDraw.rgba(0x130C1C,k));
            double size=min(g.width,g.height)*.18;
            g.centered(ExpressSprite.WAX,g.width*.5,g.height*.48,size,size,ExpressDraw.white(k));
            if (!landed) {
                String message=solo?ExpressScene.text("return.saving","正在保存世界…","Saving world…"):
                        ExpressScene.text("return.leaving","正在断开连接…","Disconnecting…");
                g.label(message,g.width*.5,g.height*.63,g.width*.7,clamp(g.height*.026,7,14),0xFFFFDDB8,false,false);
            }
            return k<.001;
        }
        double dt=complete?min(.05,step):step;
        clock+=dt;
        // 0.66 秒是封皮完全合拢的等待位。长存档只循环红线与烛光，不重复翻页和盖章。
        displayScene=min(landed?1.24:.66,displayScene+dt*speed);
        if (landed && displayScene>=1.24) return true;
        if (before==0 && displayScene>0) openSound=ExpressJourney.cue(solo?"leaf":"gather");
        if (before<.55 && displayScene>=.55) closeSound=ExpressJourney.cue("closebook");
        ExpressReturnArt.paint(g,displayScene,clock,solo,name,landed);
        return false;
    }

    /** 目标页与蝶印使用同一段时钟。即使加载中卡了一大帧，仍从封皮之后逐项显现。 */
    static double tail() {
        return active==null ? .58 : active.displayScene-.66;
    }
}
