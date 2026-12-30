package dev.doctor4t.wathe.client.gui.menu;

import static dev.doctor4t.wathe.client.gui.menu.ExpressDraw.*;
import static dev.doctor4t.wathe.client.gui.menu.ExpressSprite.*;
import static java.lang.Math.*;

/**
 * 月蚀封印。进度取自首启 SplashOverlay，资源就绪只改变弧线和提示，
 * 确认才触发引路蝶。三者的时间相互独立，玩家立即确认也能从未展开完的弧线平滑衔接。
 */
final class ExpressMoon {
    private static final ExpressSprite[] NUMBERS=letters("NUM",11);
    private static final int[] COLORS={0xFFDA9F,0xFFEDCC,0xFFA6BA,0xE3C2FF};
    private record Particle(double phase,double angle,double distance,double offset,double speed,double size) {}
    private static final Particle[] DUST=new Particle[91];

    static {
        Seed next=new Seed(230419);
        for (int i=0;i<DUST.length;i++) DUST[i]=new Particle(TAU*next.next(),TAU*next.next(),
                .91+next.next()*.44,next.next(),.13+.36*next.next(),i%9==0?3.3:.65+next.next()*.98);
    }

    private ExpressMoon() {}

    static void draw(ExpressDraw g,double time,double anchor,double progress,double ready,double enter) {
        if (enter>.808) return;
        double w=g.width,h=g.height,x=w*.5,y=h*.675,r=min(h*.086,w*.151),s=r/100;
        double q=g.still?(ready>=0?1:0):silk(ready,0,.61);
        double drop=g.still?(enter>=0?1:0):silk(enter,0,.265);
        double promptScale=min(h/1000,w/850);
        g.push().move(x,y).scale(s);
        g.glow(0,0,234,0x14091E,.87*(1-drop),.73);
        if (q<1) {
            g.push().fade(1-q);
            face(g,time,clamp(progress,0,1),q);
            g.pop();
        }
        if (drop<1) {
            // 半圆向两侧展开到 Enter 键帽两边。窄窗缩短末端，金线不穿过文字和边框。
            double a=min(w*.43,max(r*1.19,267*promptScale)),b=min(w*.46,a+min(84/g.density,r*1.24));
            g.push().fade((1-drop)*(1-.76*q*(1-silk((b-a)*g.density,7,30))));
            arcs(g,q,a/s,b/s,h*.139/s);
            g.pop();
        }
        if (!g.still) {
            for (int i=0;i<(g.low?38:DUST.length);i++) {
                Particle d=DUST[i];
                double u=unit(enter,d.offset*.077,.381+d.offset*.16);
                double a=d.angle+time*(d.speed+.16)+.36*u;
                double range=100*d.distance+6*sin(d.phase+time*1.86)-q*35+u*u*(127+d.offset*81);
                double xx=cos(a)*range,yy=sin(a)*range*(1-.4*q)-u*u*44;
                double opacity=(.56+.4*sin(time*1.94+d.phase))*(1-silk(u,.31,.92));
                int rgb=COLORS[i%4];
                if (i%9==0) {
                    g.star(xx,yy,d.size,rgba(rgb,opacity));
                    g.glow(xx,yy,13,rgb,.4*opacity,1);
                } else g.dot(xx,yy,d.size,rgba(rgb,opacity));
            }
        }
        g.pop();
        double travel=g.still?0:silk(enter,.012,.528);
        double opacity=max(silk(q,.12,.67),silk(enter,0,.088))*(1-silk(enter,.381,.537));
        if (opacity>.001) {
            double distance=min(w,h),pulse=g.still?0:cos(time*2);
            double px=path(x,distance,travel),py=mix(y+2*pulse/g.density,anchor,travel);
            g.push().fade(opacity);
            if (travel>0) {
                double xx=px,yy=py;
                for (int j=1;j<=24;j++) {
                    double u=max(0,travel-j*.013),xs=path(x,distance,u),ys=mix(y+2*pulse/g.density,anchor,u);
                    double light=1-j/24.;
                    g.line(xs,ys,xx,yy,1.28/g.density,rgba(0xF3C58C,light));
                    if (j%3==0) g.star(xs+sin(j)*8/g.density,ys,2*light/g.density,0xFFFFF1CA);
                    xx=xs; yy=ys;
                }
            }
            g.glow(px,py,r*.89,0xF43B58,.39,1);
            ExpressWings.insect(g,px,py,(.48+.115*sin(travel*PI))*r,time*4.23+travel*5,
                    .4*sin(TAU*travel)+.045*pulse,.13,.53,.97,false);
            g.pop();
        }
        double shock=silk(enter,.29,.801);
        if (!g.still && shock>0 && shock<1) {
            g.push().move(x,anchor).fade(sin(PI*shock));
            double d=shock*r*2.21;
            g.flare(0,0,min(h,w)*.046,0xFF9B58,.68);
            g.arc(d,0,TAU,1.07/g.density,0x74F9BD86);
            for (int i=0;i<13;i++) {
                double a=i*TAU/13-.4;
                g.star(d*cos(a),d*sin(a),3.4/g.density,0xFFFFF4BC);
            }
            g.pop();
        }
        if (enter<.175) prompt(g,ready,enter,promptScale);
    }

    private static double path(double center,double d,double u) {
        return center+sin(TAU*u)*d*.085*sin(PI*(.1+.8*u));
    }

    private static void face(ExpressDraw g,double t,double p,double q) {
        // 深色的圆面只在读数下方。用扇形填充避免低配下正方形底色穿出外圈。
        int n=g.low?32:64;
        for (int i=0;i<n;i++) {
            double a=TAU*i/n,b=TAU*(i+1)/n;
            g.quad(0,0,97*cos(a),97*sin(a),97*cos(b),97*sin(b),0,0,0xF2221027);
        }
        g.arc(95,0,TAU,.8,0xA8EDA777);
        g.arc(81,0,TAU,.95,0x88F5B88A);
        g.arc(63,0,TAU,.86,0x77E79684);
        for (int i=0;i<9;i++) {
            g.push().turn(i*TAU/9-t*.142);
            for (int side=-1;side<=1;side+=2) {
                g.line(23*side,-62,10*side,-78,.8,0x63F1C083);
                g.line(10*side,-78,0,-80,.8,0x63F1C083);
                g.line(23*side,-62,0,-73,.8,0x63F1C083);
            }
            g.centered(GEM,0,-73,4.6,8.2,i%3==0?0xFFF3C58C:0xFFD3806E);
            g.pop();
        }
        for (int i=0;i<104;i+=g.low?2:1) {
            g.push().turn(t*.163+i*TAU/104);
            boolean large=i%8==0;
            g.line(0,large?-84:i%2==0?-88:-90,0,-93,large?1.9:.85,large?0xFFFFF1CA:0xB6F3C58C);
            g.pop();
        }
        double end=-PI*.5+p*TAU;
        g.arc(99,0,TAU,1.22,0xA2D98957);
        for (int i=0;i<12;i++) {
            double a=-PI*.5+TAU*i/12;
            if (a>=end) break;
            g.arc(99,a,min(end,a+TAU/12),3.2,i<3?0xFFE56479:i<5?0xFFFFAC73:i<9?0xFFFFF1CA:0xFFFFA968);
        }
        if (p>0) g.flare(cos(end)*99,sin(end)*99,11,0xFFD88E,.98);
        for (int i=0;i<13;i++) {
            double k=silk(p*13,i+.25,i+1);
            g.push().turn(TAU*(i+1)/13);
            g.centered(GEM,0,-109,11.2,18,0xFFFCC293);
            g.centered(GEM,0,-109,8.4,15.4,0xFF30132A);
            g.centered(GEM,0,-109,5.8,10.6,0xFF8B3A51);
            g.glow(0,-109,14,0xF15F4E,.83*k,1);
            g.star(0,-109,5.4,rgba(0xFFF1CA,k));
            g.pop();
        }
        for (int i=0;i<2;i++) {
            double a=t*.79+i*PI;
            g.arc(121,a-.57,a+.56,.97,0x8AFCB07F);
            g.push().move(121*cos(a),121*sin(a)).turn(a+.1);
            g.dot(0,0,6.8,0xFFFFF1CA);
            g.dot(2.6,-2.9,6.25,0xFF1D1025);
            g.pop();
        }
        // 数字来自资源加载器的单次快照。按字符取图，不对不同百分比生成运行时纹理。
        int percent=(int)floor(p*100+.0001);
        int digits=percent==100?3:percent>=10?2:1;
        g.push().fade(1-smooth(q,0,.52));
        double z=digits==3?.85:1;
        g.scale(z);
        for (int i=0;i<digits;i++) {
            int value=i==0?percent%10:i==1?percent/10%10:1;
            g.centered(NUMBERS[value],-10+((digits-1)*.5-i)*24,0,36,52,0xFFFFF1CA);
        }
        g.centered(NUMBERS[10],digits*12+1,5,22,31.8,0xFFFFCF99);
        g.centered(GEM,0,-36,5.6,12,0xFFF3C58C);
        g.centered(GEM,0,36,5.6,10,0xFFF3C58C);
        g.pop();
    }

    private static void arcs(ExpressDraw g,double q,double a,double b,double dy) {
        int n=g.low?27:48;
        for (int side=-1;side<=1;side+=2) {
            g.push().scale(side,1);
            for (int band=0;band<2;band++) {
                double radius=102.5+6.7*band;
                double prevX=0,prevY=0;
                for (int i=0;i<=n;i++) {
                    double u=i/(double)n,angle=(u-.5)*PI;
                    double x=mix(cos(angle)*radius,mix(a,b,u),q);
                    double y=mix(sin(angle)*radius,dy+band*3,q)-sin(PI*u)*q*(1-q)*44;
                    if (i>0) g.line(prevX,prevY,x,y,band==0?1.4:.86,rgba(0xFFCD8D,(band==0?1:.62)*(1-u*.66)));
                    prevX=x;prevY=y;
                }
            }
            g.fade(silk(q,.45,1));
            g.centered(GEM,a,dy,9,7,0xFFF3C58C);
            g.star(a+10,dy,2,0xFFFFF1CA);
            g.pop();
        }
    }

    private static void prompt(ExpressDraw g,double ready,double enter,double s) {
        double light=g.still?1:silk(ready,0,.34);
        g.push().move(g.width*.5,g.height*.814).scale(s).fade(1-silk(enter,0,.175));
        g.glow(0,0,405,0x13091A,.86,.19);
        if (ready<0) {
            g.part(ExpressScene.chinese()?LOADING_ZH:LOADING_EN,0xFFF9DABB);
        } else {
            if (!g.still) g.move(0,6*(1-light)).fade((.61+.39*light)*(.938+.062*cos(ready*1.9)));
            String message=ExpressScene.text("boot.enter","点击鼠标或按 Enter 进入游戏","Click or press Enter to continue");
            boolean zh=message.equals("点击鼠标或按 Enter 进入游戏");
            if (zh || message.equals("Click or press Enter to continue")) {
                double key=zh?35:0;
                g.label(zh?"点击鼠标或按":"Click or press",key-149,0,186,26,0xFFFFE9D3,false,false);
                g.rect(key-49,-20,98,40,0xC2EFBE86);
                g.rect(key-47.6,-18.6,95.2,37.2,0xFF542639);
                g.label("Enter",key,0,83,29,0xFFFFE6C8,false,false);
                g.label(zh?"进入游戏":"to continue",key+(zh?121:144),0,zh?125:170,26,0xFFFFE9D3,false,false);
            } else g.label(message,0,0,496,26,0xFFFFE9D3,false,false);
        }
        g.pop();
    }
}
