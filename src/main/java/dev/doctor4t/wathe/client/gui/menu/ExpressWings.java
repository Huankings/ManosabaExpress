package dev.doctor4t.wathe.client.gui.menu;

import static dev.doctor4t.wathe.client.gui.menu.ExpressDraw.*;
import static dev.doctor4t.wathe.client.gui.menu.ExpressSprite.*;
import static java.lang.Math.*;

/** 菜单、封印和审判庭共用的蝶翼关节。振翅相位与路径参数分离，减速和转向时不会突然合翅。 */
final class ExpressWings {
    private ExpressWings() {}

    static void insect(ExpressDraw g,double x,double y,double radius,double beat,double angle,
                       double yaw,double spread,double light,boolean large) {
        if (radius<.1) return;
        g.push().move(x,y).turn(angle).scale(radius/267);
        g.glow(0,0,292,0xD40636,.26*light,.67);
        for (int upper=0;upper<2;upper++) {
            ExpressSprite sprite=upper==1?(large?FORE:FORE_SMALL):(large?HIND:HIND_SMALL);
            for (int s=-1;s<=1;s+=2) {
                double phase=beat+(upper==1?0:-.52)+s*.081;
                double fold=(.5+.5*cos(phase))*(1-spread)*1.36;
                double lean=fold+s*yaw*.52;
                double sx=max(.038,cos(lean))*(1-.11*s*yaw);
                g.push().move(s*4,upper==1?-6:3)
                        .axes(s*sx,-.184*sin(lean),s*.044*sin(phase+.54),1-.084*abs(yaw))
                        .turn((upper==1?-.057:.082)*sin(phase+.83));
                g.fade(.86+.14*sx).part(sprite);
                if (large && light>.46 && !g.low) {
                    g.glow(upper==1?142:105,upper==1?-80:62,85,0xFF715D,.17*light*(1+cos(phase))*.54,.66);
                }
                g.pop();
            }
        }
        g.part(BODY);
        g.flare(0,-3,10,0xFF9568,light*.66);
        g.pop();
    }

    static void shadow(ExpressDraw g,double x,double y,double radius,double angle,double phase,boolean dark) {
        if (radius<.1) return;
        double flap=.14+.86*abs(cos(phase));
        g.push().move(x,y).turn(angle).scale(radius/268);
        for (int s=-1;s<=1;s+=2) {
            g.push().scale(s*flap,1).turn(.135*sin(phase));
            g.part(HIND_SHADE,dark?0xFF130B1A:0xFFB5123E);
            g.part(FORE_SHADE,dark?0xFF130B1A:0xFFE32349);
            if (!dark && !g.low && radius>g.height*.015) {
                g.line(0,2,234,-140,9,0xFF490A27);
                g.line(5,1,145,104,9,0xFF490A27);
                g.dot(197,-68,11,0xFFFFE6BB);
                g.dot(103,72,8,0xFFFFB593);
            }
            g.pop();
        }
        g.centered(GEM,0,4,26,154,0xFF170B1A);
        g.pop();
    }

    static void garden(ExpressDraw g,double t,double s,double menuScale,double menuY,double opacity,double list) {
        // 场景单位换算到 GUI 投影，翼展的物理像素下限只在极小窗口生效。
        double w=g.width,h=g.height,tiny=1/g.density;
        g.push().fade(opacity);
        for (int i=0;i<(g.low||w<h?2:5);i++) {
            int sign=i%2==0?-1:1;
            double u=i*2.3+t*.43;
            double dx=sign*(34*cos(u*.93)+10*sin(2.1*u)),dy=41*sin(u)*cos(u*.35);
            double px=i<2?.341:i<4?.222:.385;
            double py=switch (i) { case 0 -> .52; case 1 -> .22; case 2 -> .216; case 3 -> .665; default -> .69; };
            double x=w*.5+sign*min(w*px,(i<2?555:420)*max(s,.46*tiny))+s*dx;
            double y=h*py+s*dy;
            double bank=0;
            if (w<h) {
                x=w*(i==0?.109:.892);
                y=h*(i==0?.17:.54)+s*23*cos(u);
            } else if (i<2) {
                ExpressRailway.Drift drift=ExpressRailway.wing(g,i,t,menuScale,menuY,dx,dy);
                x+=drift.x()*menuScale;
                y+=drift.y()*menuScale;
                bank=drift.bank();
            }
            if (i<2) {
                // 名册显现后移至可读区域外，保留原来的振翅、轻摆和避让。返回时不重新求一次起点。
                double edge=min(w*.445,ExpressArchive.panelWidth(g)*.5+h*.078);
                x=mix(x,w*.5+sign*edge+.55*s*dx,list*.85);
                y=mix(y,h*(i==1?.302:.575)+s*dy*.73,list*.66);
                insect(g,x,y,(i==1?31:26)*max(.63*tiny,s),t*3.28+i*1.49,
                        sign*(.43+.26*sin(u))+bank,.17*cos(u),.18,.39,false);
            } else {
                double beat=t+i*5.01;
                double flap=.21+.79*(.5+.5*cos(beat*5.1+.85*sin(beat*1.7)));
                g.push().move(x,y).turn(sign*(.42+.29*sin(u))).scale(13*max(.58*tiny,s)/22);
                for (int d=-1;d<=1;d+=2) {
                    g.push().scale(d*flap,1).axes(1,0,.12,1);
                    g.part(SMALL_WING,i==4?0xFFFFD6B3:-1);
                    g.pop();
                }
                g.centered(GEM,0,0,2.4,18,0xFF230E25);
                g.pop();
            }
        }
        g.pop();
    }
}
