package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;

import static dev.doctor4t.wathe.client.gui.menu.ExpressDraw.*;
import static java.lang.Math.*;

/**
 * V2.2.1 transition.js。以秒为单位在同一条时间线上计算每层的位置和速度。
 * 只有一组当前参数，不引用已关闭的 Screen。快速 Esc 时复用在途速度，不倒放进场曲线。
 */
final class ExpressMotion {
    private enum Shape { SILK, EARLY, DIAL, RAIL, BUTTON }
    private static final class Track {
        double p,v,a,b,initial,begin,end,tau;
        Shape shape=Shape.SILK;

        Track(double value) { freeze(value); }

        void freeze(double value) {
            a=b=p=value;
            begin=end=initial=v=0;
        }

        void run(double target,double delay,double finish,Shape next) {
            if (abs(target-p)<1e-7 && abs(v)<1e-6) {
                freeze(target);
                return;
            }
            // 改向时消除滞后，避免先停一拍才折返。用距边沿的剩余空间约束速度衰减时间。
            a=p; b=target; initial=v;
            double free=v>0?1-a:a;
            tau=min(.062,max(.00001,free/max(.001,abs(v))));
            boolean reduced=MenuTheme.reducedMotion();
            begin=clock+(reduced || abs(v)>.001 || p>0 && p<1?0:delay);
            end=clock+(reduced?.16:finish);
            shape=reduced?Shape.SILK:next;
        }

        void sample() {
            if (clock>=end) { p=b; v=0; return; }
            if (clock<begin) { p=a; v=0; return; }
            double span=end-begin,z=clock-begin,u=z/span,k=1-u;
            double progress,slope;
            if (shape==Shape.SILK) {
                progress=silk(u,0,1); slope=30*k*k*u*u;
            } else if (shape==Shape.EARLY) {
                progress=1-k*k*k*k*(1+4*u); slope=20*u*k*k*k;
            } else {
                // 速度为两条幂函数之差。头部极短加速，前四分之一完成约 60.5%，末端降到零。
                double power=shape==Shape.DIAL?3.45:shape==Shape.RAIL?2.68:2.96;
                double lead=shape==Shape.DIAL?52:shape==Shape.RAIL?36:35;
                double faster=power+lead,slow=pow(k,power-1),fast=pow(k,faster-1);
                progress=1-k*(faster*slow-power*fast)/lead;
                slope=power*faster*(slow-fast)/lead;
            }
            double bias=initial*exp(-z/tau),x=a+bias*z;
            p=mix(x,b,progress);
            v=(b-x)*slope/span+(1-progress)*bias*(1-z/tau);
        }
    }

    private static final Track DIAL=new Track(0), RAIL=new Track(0), WASH=new Track(0), THREAD=new Track(0);
    private static final Track LOGO=new Track(1), BEAM=new Track(1), HEAD=new Track(0), FRAME=new Track(0), FOOT=new Track(0);
    private static final Track[] PARTS={DIAL,RAIL,WASH,THREAD,LOGO,BEAM,HEAD,FRAME,FOOT};
    private static final Track[] BUTTONS=new Track[6], ROWS=new Track[7];
    private static double lastFrame=Double.NaN,clock,start,confirmAt=-1;
    private static double lift;
    private static boolean toList, solo, listPath;
    private static final int HOME=0, MULTI=1, SOLO=2, OTHER=3;
    private static int destination=HOME;

    static {
        for (int i=0;i<BUTTONS.length;i++) BUTTONS[i]=new Track(1);
        for (int i=0;i<ROWS.length;i++) ROWS[i]=new Track(0);
    }

    private ExpressMotion() {}

    /** 仅从菜单渲染推进。窗口重建、异步扫描和服务器列表初次创建不允许吞掉整段启动和减速。 */
    static void frame(double ms) {
        if (!Double.isNaN(lastFrame)) clock+=clamp((ms-lastFrame)*.001,0,.064);
        lastFrame=ms;
        for (Track t:PARTS) t.sample();
        for (Track t:BUTTONS) t.sample();
        for (Track t:ROWS) t.sample();
        lift=DIAL.p;
    }

    static void confirm() {
        confirmAt=clock;
        for (int i=0;i<BUTTONS.length;i++) {
            BUTTONS[i].freeze(0);
            BUTTONS[i].run(1,.308+i*.041,.707+i*.041,Shape.EARLY);
        }
    }

    static double confirmed() { return confirmAt<0?-1:clock-confirmAt; }
    static double time() { return clock; }
    static double lift() { return lift; }
    static double orbit() { return RAIL.p; }
    static double wash() { return WASH.p; }
    static double beam() { return BEAM.p; }
    static double logo() { return LOGO.p; }
    static double thread() { return THREAD.p; }
    static boolean returning() { return !toList; }
    static boolean solo() { return solo; }
    static boolean turning() { return listPath && clock-start<.69; }

    static double button(int row) { return BUTTONS[clamp(row,0,BUTTONS.length-1)].p; }
    static double header() { return onLanding()?silk(ExpressReturn.tail(),.028,.393):HEAD.p; }
    static double panel() { return onLanding()?silk(ExpressReturn.tail(),0,.365):FRAME.p; }
    static double actions() { return onLanding()?silk(ExpressReturn.tail(),.185,.55):FOOT.p; }
    static double row(int i,boolean selected) {
        if (onLanding()) return silk(ExpressReturn.tail(),selected?.082:.126,selected?.447:.491);
        return ROWS[clamp(i,0,6)].p;
    }
    private static boolean onLanding() {
        return ExpressReturn.stagingList();
    }

    /** 按下按钮即起步。原版回调稍后换页，不能在新页第一次绘制时再开一段相同动画。 */
    static boolean navigate(Screen current,String key) {
        if (current instanceof TitleScreen) {
            if ("menu.multiplayer".equals(key) || "menu.singleplayer".equals(key)) {
                to("menu.singleplayer".equals(key)?SOLO:MULTI);
                return true;
            }
        } else if ((current instanceof MultiplayerScreen || current instanceof SelectWorldScreen)
                && ("gui.back".equals(key) || "gui.cancel".equals(key))) {
            to(HOME);
            return true;
        }
        return false;
    }

    /** 模组重开、直连取消、键盘返回和窗口重排也校准目标。退出卷宗背后的镜头直接位于名册处。 */
    static void sync(Screen screen) {
        int next=screen instanceof TitleScreen?HOME:screen instanceof SelectWorldScreen?SOLO:
                screen instanceof MultiplayerScreen?MULTI:OTHER;
        if (ExpressReturn.landing(screen)) {
            destination=next;
            listPath=false;
            toList=next!=HOME;
            solo=next==SOLO;
            double q=toList?1:0;
            for (Track part:PARTS) part.freeze(part==LOGO || part==BEAM?1-q:q);
            for (Track b:BUTTONS) b.freeze(1-q);
            for (Track r:ROWS) r.freeze(q);
            lift=q;
        } else if (next!=destination) to(next);
    }

    private static void to(int next) {
        if (destination==next) return;
        boolean back=next==HOME,wasList=destination==SOLO || destination==MULTI;
        boolean in=next==SOLO || next==MULTI;
        listPath=in && destination==HOME || back && wasList;
        if (in) solo=next==SOLO;
        destination=next;
        toList=!back;
        start=clock;
        double k=back?0:1;
        DIAL.run(k,0,back?.568:.68,Shape.DIAL);
        RAIL.run(k,.014,back?.568:.68,Shape.RAIL);
        WASH.run(k,.032,back?.44:.48,Shape.RAIL);
        BEAM.run(1-k,back?.086:0,back?.491:.27,Shape.BUTTON);
        LOGO.run(1-k,back?.091:0,back?.458:.146,Shape.BUTTON);
        THREAD.run(k,0,back?.52:.594,Shape.RAIL);
        for (int i=0;i<BUTTONS.length;i++) {
            double d=i*(back?.033:.025);
            BUTTONS[i].run(1-k,(back?.098:.006)+d,(back?.469:.197)+d,back?Shape.BUTTON:Shape.SILK);
        }
        HEAD.run(in?1:0,in?.082:0,in?.383:.178,in?Shape.BUTTON:Shape.EARLY);
        // 原生图标、MOTD 与录制插件不属于同一个可透明合成的 DOM。
        // 让边框在卡片显影之后才开始收束，仍在网页的 234 毫秒落点结束。
        FRAME.run(in?1:0,in?.116:.058,in?.502:.234,in?Shape.BUTTON:Shape.SILK);
        FOOT.run(in?1:0,in?.26:.001,in?.64:.188,in?Shape.EARLY:Shape.SILK);
        for (int i=0;i<ROWS.length;i++) ROWS[i].run(in?1:0,in?.207+i*.028:i*.012,
                in?.50+i*.028:.174+i*.012,in?Shape.EARLY:Shape.SILK);
        if (listPath && in) ExpressJourney.cue("sheet");
    }

    static void toJourney() {
        // 只收起名册，星轨、月环和天幕保留到传唤状铺开。双击 / 键盘直入无需重复等待。
        if (destination==SOLO || destination==MULTI) to(OTHER);
    }
}
