package dev.doctor4t.wathe.client.gui.menu;

import static dev.doctor4t.wathe.client.gui.menu.ExpressDraw.*;
import static dev.doctor4t.wathe.client.gui.menu.ExpressScene.text;
import static dev.doctor4t.wathe.client.gui.menu.ExpressSprite.*;
import static java.lang.Math.*;

/** 退庭与归档。投影、翻页和动线沿用 V2.2.1 return.js。这里不读取存档、不修改任何连接状态。 */
final class ExpressReturnArt {
    private static final int GOLD=0xFFF0BE86, IVORY=0xFFFFE9B3;
    private record Dust(double angle,double radius,double size,double lag,double tilt) {}
    private static final Dust[] DUST=new Dust[78];
    static {
        Seed s=new Seed(5221);
        for (int i=0;i<DUST.length;i++) DUST[i]=new Dust(i*2.4,.34+.61*s.next(),1+5*s.next(),s.next()*.21,s.next()*TAU);
    }

    private ExpressReturnArt() {}

    static void paint(ExpressDraw g,double e,double t,boolean solo,String name,boolean landed) {
        double w=g.width,h=g.height,s=min(w/744,h/856),tail=e-.66;
        double open=silk(e,.005,.31),fold=silk(e,.14,.59),seal=silk(e,.405,.637);
        double expand=silk(tail,.018,.515),fade=1-silk(tail,0,.393);
        if (fade>.001) {
            // 暂停背景先收暗，两个实心深色光晕铺成桌面。等待位只旋转外环，封皮和书名保持静止。
            g.push().fade(silk(e,.001,.258)*fade);
            g.wash(0xFF090610);
            double r=max(h*.75,w*.648);
            g.glow(w*.5,h*.46,r,0x35122D,.95,1);
            g.glow(w*.5,h*.46,r*.68,solo?0x503668:0x852145,.70,1);
            g.push().move(w*.5,h*.46).scale(s);
            g.glow(0,5,470,solo?0x8C62AD:0xBA4257,.245,1);
            for (int sign=-1;sign<=1;sign+=2) {
                g.push().scale(sign,1);
                ribbon(g);
                for (int i=0;i<3;i++) {
                    int x=301+i*126,y=i%2==0?58:114;
                    g.line(x,-690,x,y,.92,0x8EEEB77D);
                    g.centered(GEM,x,y,8.94,22,GOLD);
                    g.centered(GEM,x,y,6.7,18,0xFF361725);
                    g.star(x,y,3.44,IVORY);
                }
                g.pop();
            }
            g.push().scale(.76+.24*open+.26*expand).fade(.78*(1-expand));
            dial(g,t);
            g.pop();
            g.pop();
            g.pop();

            g.push().fade(open*fade);
            g.push().move(w*.5,h*.46);
            drift(g,t,e,solo);
            g.pop();
            // 底部的完成文案必须以原版目标 Screen 已装好为前提。没有成功信号时不以动画时长推测。
            double y=h*.46+s*353;
            String label=landed
                    ? solo?text("return.saved","已归档","Archived"):text("return.closed","已退庭","Session closed")
                    : solo?text("return.saving","正在保存世界…","Saving world…"):text("return.leaving","正在断开连接…","Disconnecting…");
            g.label(label,w*.5,y,s*323,clamp(h*.023,5.8,16),0xFFFFDDB8,false,false);
            for (int d=-1;d<=1;d+=2) {
                double x=w*.5+d*183*s;
                g.centered(GEM,x,y,7*s,11*s,GOLD);
                g.line(x,y,x+d*min(w*.086,93*s),y,s,0xBBE6A371);
            }
            g.pop();
        }
        if (open>0 && tail<.419) {
            double v=silk(tail,0,.405),k=s*(.71+.29*open)*(1-v*.62);
            g.push().fade(open*(1-silk(tail,.007,.355)));
            g.move(w*.5,h*(.46+.074*(1-open))+(1-k/s)*20*s).scale(k).turn(.07*(1-fold)-.089*v);
            book(g,solo,name,fold,seal);
            if (!solo && seal<.95) {
                double u=silk(e,.034,.555);
                g.fade(open*(1-silk(seal,.022,.91)));
                ExpressWings.insect(g,-264*(1-u)+sin(PI*u)*246,20-cos(PI*u*.5)*198,59-14*u,
                        t*8,-.38*sin(u*TAU),.1,.36,.96,false);
            }
            g.pop();
        }
        if (landed && tail>0) {
            // 落点来自实际列表的选中行。直连、搜索结果为空或目标在视口外时，改向框头淡出。
            var dest=ExpressArchive.landing(g);
            double k=silk(tail,.042,.558),d=min(w,h);
            g.push().fade(silk(tail,.002,.086));
            for (int i=17;i>=0;i--) {
                double u=max(0,k-i*.016);
                double x=bend(w*.5,w*.5-d*.16,dest.x()-d*.027,dest.x(),u);
                double y=bend(h*.46+s*20,h*.24,dest.y()+d*.124,dest.y(),u);
                if (i==0) {
                    ExpressArchive.pointer(g,ExpressMotion.time(),x,y,mix(52*s,dest.radius(),k),
                            mix(1,dest.alpha(),k),-sin(PI*k)*.62);
                } else g.star(x+sin(i*2)*6*s,y+cos(i)*7*s,3.5*s,rgba(0xFFE5AA,sin(PI*k)*(1-i/18.)));
            }
            g.pop();
        }
    }

    private static void ribbon(ExpressDraw g) {
        double x=0,y=17,a=0,b=-12;
        int n=g.low?20:44;
        for (int i=1;i<=n;i++) {
            double u=i/(double)n;
            double xx=bend(0,236,608,1162,u),yy=bend(17,-178,283,-83,u);
            double aa=bend(0,236,550,1258,u),bb=bend(-12,-82,204,-186,u);
            g.line(x,y,xx,yy,7.4,0xFF140919);
            g.line(x,y,xx,yy,3.38,0xFFAC2943);
            g.line(a,b,aa,bb,1.05,0x88FFB977);
            x=xx;y=yy;a=aa;b=bb;
        }
    }

    private static void dial(ExpressDraw g,double t) {
        g.arc(245,0,TAU,.76,0xFFDB895C);
        g.arc(249,0,TAU,1.21,IVORY);
        g.arc(266,0,TAU,.76,GOLD);
        g.arc(276,0,TAU,.76,0xFFB96A46);
        for (int j=0;j<13;j++) {
            g.push().turn(t*.14+j*TAU/13);
            for (int d=-1;d<=1;d+=2) {
                g.line(d*43,-240,0,-256,.88,0xB0EAA778);
                double x=-59*d,y=-236;
                for(int i=1;i<=7;i++) {
                    double u=i/7.,v=1-u;
                    double nx=d*(-59*v*v-28*u*v),ny=-236*v*v-474*u*v-268*u*u;
                    g.line(x,y,nx,ny,.88,0xB0EAA778); x=nx;y=ny;
                }
            }
            g.centered(GEM,0,-258,12,28,IVORY);
            g.centered(GEM,0,-258,9,24,0xFF552436);
            g.star(0,-258,4.6,IVORY);
            g.pop();
        }
        for (int j=0;j<4;j++) {
            double a=j*PI*.5-t*.27;
            g.arc(286,a,a+.84,1,0x94FDCA99);
            g.flare(cos(a)*286,sin(a)*286,8,0xF4AB67,1);
        }
        if (!g.low) for (int i=0;i<156;i++) {
            double a=TAU*i/156-t*.19;
            g.dot(cos(a)*264,sin(a)*264,i%6==0?1.9:1,0x95FFDFA3);
        }
    }

    private static void drift(ExpressDraw g,double t,double e,boolean solo) {
        if (e>.73) return;
        double r=min(g.width,g.height);
        for (int i=0;i<(g.low?34:DUST.length);i++) {
            Dust d=DUST[i];
            double u=silk(e,d.lag*.41,.51+d.lag);
            if (u>=1) continue;
            double x=cos(d.angle)*d.radius*g.width*(1-u)+sin(u*PI)*r*.178*cos(d.angle+1);
            double y=sin(d.angle)*d.radius*g.height*(1-u)+sin(u*PI)*r*.178*sin(d.angle+1);
            double size=r/875*d.size*(1-.56*u);
            g.push().fade(sin(PI*u)*.89);
            if (solo && i%4==0) {
                g.move(x,y).turn(d.tilt+t*2.9).scale(size,size*(.6+.39*cos(d.tilt+u*11)));
                g.rect(-2,-3,4,6,0xFFF8DDB3);
                g.line(-1,-1,1,-1,.65,0xFF832835);
                g.line(-1,1,1,1,.65,0xFF832835);
            } else if (!solo && i%5==0) ExpressWings.shadow(g,x,y,size*5.55,d.angle+PI/2+u,t*6+d.angle,false);
            else g.star(x,y,size,solo?IVORY:0xFFFA967E);
            g.pop();
        }
    }

    private static void book(ExpressDraw g,boolean solo,String name,double close,double seal) {
        ExpressSprite skin=solo?VIOLET_COVER:RED_COVER;
        g.push().move(-131*close,0);
        g.rect(2,-159,262,342,0xC0190616);
        g.image(skin,0,-171,262,342,-1);
        for (int i=0;i<4;i++) g.rect(0,-167,262-i*1.77,334,i%2==0?0xFF854435:0xFFEFC985);
        g.image(RIGHT_PAGE,1,-166,254,332,-1);
        if (close<.999) {
            leaf(g,silk(close,0,.705),RIGHT_PAGE,253,329,8,2);
            leaf(g,silk(close,.073,.867),RIGHT_PAGE,255,331,13,1);
        }
        leaf(g,silk(close,.17,1),skin,262,342,1,0);
        if (close>.64) {
            g.push().move(131,0).fade(silk(close,.77,1));
            boolean zh=ExpressScene.chinese();
            g.label(solo?text("return.solo","归　档","ARCHIVE"):text("return.multi","退　庭","RECESS"),
                    0,-88,184,zh?30:23,IVORY,true,false);
            g.label(name,0,119,182,17,0xFFFFE5C3,false,false);
            if (seal>0) {
                g.move(0,20).turn(-.076).fade(smooth(seal,.05,.44));
                g.glow(0,0,109,0xFC7B4B,sin(PI*seal)*.66,1);
                double radius=53+17*(1-seal);
                g.centered(WAX,0,0,radius*2.48,radius*2.48,-1);
            }
            g.pop();
        }
        g.pop();
    }

    /** 书脊在原点。每片纸独立转动，外缘越靠近观察者就越大，薄纸另外有轻微弯曲。 */
    private static void leaf(ExpressDraw g,double u,ExpressSprite back,double w,double h,double curve,double dy) {
        double dx=-cos(u*PI),depth=sin(u*PI);
        if (abs(dx)<.004) return;
        ExpressSprite side=dx<0?LEFT_PAGE:back;
        if (depth<.002) {
            g.image(side,dx<0?-w:0,-h*.5+dy,w,h,-1);
            return;
        }
        int n=g.low?14:36;
        double x=0,y=-h*.5+dy,z=y+h;
        for (int i=1;i<=n;i++) {
            double q=i/(double)n,p=(i-1)/(double)n;
            double a=1/(1-q*depth*.145),xx=dx*w*q*a;
            double yy=-h*a*.5-curve*sin(q*PI)*depth-5*depth*q+dy,zz=yy+h*a;
            g.leafStrip(side,dx<0?1-p:p,dx<0?1-q:q,x,xx,y,yy,z,zz);
            x=xx;y=yy;z=zz;
        }
    }
}
