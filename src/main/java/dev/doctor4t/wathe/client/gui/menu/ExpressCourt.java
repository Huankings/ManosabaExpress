package dev.doctor4t.wathe.client.gui.menu;

import static dev.doctor4t.wathe.client.gui.menu.ExpressDraw.*;
import static dev.doctor4t.wathe.client.gui.menu.ExpressSprite.*;
import static java.lang.Math.*;

/**
 * 十三席。高窗与座椅各自随镜头移动，吊灯、蜡烛、帷幔、流尘使用独立时钟。
 * 所有席位和点灯顺序只影响客户端画面，与职业、票数或服务器同步没有关系。
 */
final class ExpressCourt {
    private record Seat(double x,double y,double scale,int order) {}
    private record Mote(double x,double y,double phase,double size) {}
    private static final Seat[] SEATS=new Seat[13];
    private static final Mote[] MOTES=new Mote[162];

    static {
        SEATS[0]=new Seat(0,567,1.3,12);
        for (int i=1;i<=6;i++) {
            double x=51+78*i+3.8*i*i,y=587+i*i*4.55,scale=.89+i*.088;
            SEATS[2*i-1]=new Seat(-x,y,scale,2*(6-i));
            SEATS[2*i]=new Seat(x,y,scale,2*(6-i)+1);
        }
        Seed seed=new Seed(7658);
        for (int i=0;i<MOTES.length;i++) {
            MOTES[i]=new Mote(seed.next(),seed.next(),seed.next()*TAU,.35+seed.next()*1.45);
        }
    }

    private ExpressCourt() {}

    static double lights(double q) {
        // 两侧十二席从远端依次亮起，中央的第十三盏独占最后一拍。
        return 12*smooth(q,0,.816)+smooth(q,.843,.994);
    }

    private static void candle(ExpressDraw g,double x,double y,double size,double light,double phase) {
        g.push().move(x,y).scale(size);
        g.part(CANDLE);
        if (light>.001) {
            double wave=sin(phase*2.3)*.84+cos(phase*5.31)*.43;
            g.push().fade(light).move(0,-45).scale(.96+light*.04,max(.1,light)*(.94+wave*.048))
                    .axes(1,0,.12*wave,1);
            g.part(FIRE);
            if (light<.99) g.flare(0,-11,15,0xFFBA70,sin(light*PI));
            g.pop();
        }
        g.pop();
    }

    static void draw(ExpressDraw g,double width,double t,double opening,double q,double r,int route) {
        double ratio=min(1,width/1500),pad=min(width*.44,685),pan=g.still?0:sin(t*.41)*5;
        double zoom=g.still?1:1+.058*(1-out(opening,0,1))+.022*smooth(r,.06,.7);
        double light=lights(q);
        g.push().move(width*.5,0);
        g.rect(-width*.5,0,width,1000,0xFF0C0712);
        g.push().move(pan*.48,g.still?0:25*(1-opening)).scale(zoom);
        // 超宽屏只轻微拉开两侧廊柱；下面的席位、文字和蝶翼仍按等比绘制。
        double wallWidth=max(2440,width+8);
        g.image(WALL,-wallWidth*.5,-42,wallWidth,1100,-1);
        g.glow(0,292,632,route==2?0x8BB7EC:route==1?0xAB8CFF:0xEF4964,.103+.043*sin(t*.81),.78);
        g.pop();
        for (int d=-1;d<=1;d+=2) {
            g.push().scale(d,1).move(pan*d*.64,0);
            if (width>790) {
                double lx=min(pad*.833,514);
                g.line(lx,-32,lx,125,1.7,0xFF976751);
                g.push().move(lx,118).turn(sin(t*.93+d)*.019).move(0,90).scale(.92);
                g.part(LAMP);
                g.pop();
            }
            double begin=min(253,width*.38);
            g.image(CHAIN,begin,-43,width*.57+24-begin,171,-1);
            g.pop();
        }
        // 以原型桌面的 600 高度为缩放中心。窄屏同时收拢座椅、烛台及其反光。
        g.push().move(pan*1.3,600+31*(1-ratio)+21*(1-opening)).scale(ratio,min(1,ratio*1.21)).move(0,-600);
        g.glow(0,514,674,0x2D0D29,.48,.42);
        g.part(DESKS);
        for (Seat seat:SEATS) {
            double k=g.still?1:smooth(light,seat.order,seat.order+1);
            double x=seat.x,y=seat.y,size=seat.scale;
            candle(g,x,y-17*size,size*(seat.order==12?1.09:.92),k,t*2.35+seat.order*4);
            if (k>.01) {
                g.glow(x,y-22*size,77*size,0xEF4535,.16*k,.74);
                g.glow(x*1.09,y+91*size,26*size,0xFF894F,.20*k,2.28);
            }
        }
        g.pop();
        for (int i=0;i<5;i++) g.glow(cos(t*.23+2*i)*490,605+i*27,421,0xA34A75,.059,.12);
        for (int i=0;i<(g.low?45:MOTES.length);i++) {
            Mote m=MOTES[i];
            double x=(m.x-.5)*min(width,2180)+14*sin(t*.59+m.phase);
            double y=fract(m.y+1-t*.016*(.6+m.size))*904;
            double a=(.38+.23*sin(m.phase+t*1.4))*smooth(y,14,93)*(1-smooth(y,673,883));
            g.dot(x,y,m.size,rgba(i%3==0?0xDBAFDC:0xFFD093,a));
        }
        for (int d=-1;d<=1;d+=2) {
            g.push().scale(d,1);
            double edge=width*.5;
            g.push().move(edge-min(136,edge*.13)+pan*d*1.36,0).scale(min(1.36,edge/720),1);
            g.part(DRAPE);
            g.pop();
            if (width>=1200) {
                double x=min(944,edge*.937)+pan*d*.7;
                g.fade(.79);
                candle(g,x,870,1.96,1,t*3+1);
                candle(g,x+57,909,3.13,1,t*3.7);
                candle(g,x-41,928,1.64,.94,t);
                g.glow(x,862,121,0xFF5F2E,.08,1);
            }
            g.pop();
        }
        g.image(MIST,-width*.5,0,width,1000,-1);
        g.pop();
    }
}
