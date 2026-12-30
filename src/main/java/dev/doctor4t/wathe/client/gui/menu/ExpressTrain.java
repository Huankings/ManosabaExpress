package dev.doctor4t.wathe.client.gui.menu;

import dev.doctor4t.wathe.client.gui.menu.ExpressRailway.Car;

import static dev.doctor4t.wathe.client.gui.menu.ExpressDraw.*;
import static dev.doctor4t.wathe.client.gui.menu.ExpressRailway.*;
import static dev.doctor4t.wathe.client.gui.menu.ExpressSprite.*;
import static java.lang.Math.*;

/** 微缩蒸汽列车。长度沿前后轴、宽度沿枕木、高度沿重力反向测量，所有零件共用 Car。 */
final class ExpressTrain {
    private static final int GOLD=0xFFF7C681, BRASS=0xFFE3A263, PALE=0xFFFFEBC1, BLACK=0xFF170F20;
    private static final int[] DRIVERS={-30,-10,10,26,36}, BOGIES={-30,-20,20,30}, HOOPS={-11,2,16,27,36};
    private static final ExpressSprite[] PIPES={STACK_0,STACK_1,STACK_2};
    private static final int[] PIPE_X={-6,7,25};

    private ExpressTrain() {}

    static void draw(ExpressDraw g,Car p,double turn) {
        g.push().fade(p.alpha());
        runningGear(g,p,turn);
        if (p.engine()) {
            pilot(g,p);
            // 驾驶室与锅炉在同一个隔板处交接。近侧表面最后绘制。
            if (p.s()>=0) cabin(g,p);
            boiler(g,p);
            for (int i=0;i<3;i++) {
                g.push().move(p.x(PIPE_X[i],0),p.y(PIPE_X[i],0,31.56)).scale(p.k());
                g.part(PIPES[i]);
                g.pop();
            }
            if (p.s()<0) cabin(g,p);
            double x=p.x(40.4,0),y=p.y(40.4,0,27.1),k=p.k();
            double lit=smooth(p.s(),-.39,.21);
            g.push().fade(lit);
            g.line(p.x(37,0),p.y(37,0,27.1),x,y,6.3*k,BRASS);
            g.dot(x,y,3.75*k,0xFF733331);
            g.dot(x,y,3.18*k,GOLD);
            g.glow(x,y,22*k,0xFF9F56,.54,1);
            g.dot(x,y,2.42*k,0xFFFFF7D6);
            g.flare(x,y,(5.3+1.76*lit)*k,0xFFB468,.88);
            g.pop();
        } else cabin(g,p);
        g.pop();
    }

    private static void runningGear(ExpressDraw g,Car p,double turn) {
        boolean engine=p.engine();
        double half=engine?44:34,deck=engine?12.2:8.6;
        int[] wheels=engine?DRIVERS:BOGIES;
        p.top(g,0,2.1);
        for (int x:wheels) for (int d=-1;d<=1;d+=2) {
            double r=engine && x<20?9.25:5;
            g.rect(x-r*.73,d*GAUGE-1.68,r*1.46,3.36,BLACK);
        }
        g.pop();
        for (int d=-1;d<=1;d+=2) {
            if (p.c()*d>0) {
                p.side(g,0,d*9,deck);
                g.rect(-half,0,2*half,deck-2,BLACK);
                g.pop();
            }
            if (p.s()*d>0) {
                p.end(g,d*half,deck);
                g.rect(-9,0,18,deck-2,BLACK);
                g.pop();
            }
        }
        p.top(g,0,deck);
        g.rect(-half,-10.84,half*2,21.68,0xFF382132);
        g.pop();

        for (int d=-1;d<=1;d+=2) {
            if (p.c()*d>0) {
                p.side(g,0,d*(GAUGE+1.26),0);
                g.fade(smooth(p.c()*d,0,.05));
                for (int x:wheels) {
                    double r=engine&&x<20?9.25:4.81;
                    // 一圈分别转 83 和 160 周，连杆曲柄与大轮共用同一转角，跨圈也不会跳变。
                    g.push().move(x,-r).scale(r/12).turn(turn*(r>5?83:160));
                    g.part(TRAIN_WHEEL);
                    g.pop();
                }
                if (engine) {
                    double px=cos(turn*83)*4.76,py=sin(turn*83)*4.76-9.25;
                    g.line(-30+px,py,10+px,py,3.49,BLACK);
                    g.line(-30+px,py,10+px,py,1.56,GOLD);
                    g.line(10+px,py,30+px,-10,2.24,0xFFBC744E);
                    g.line(10+px,py,30+px,-10,.85,PALE);
                    for (int x=-30;x<=10;x+=20) {
                        g.dot(x+px,py,1.82,0xFF8A3731);
                        g.dot(x+px,py,.97,PALE);
                    }
                } else if (!g.low) {
                    for (int x=-25;x<=25;x+=50) g.line(x-7,-5.26,x+7,-5.26,1.86,0xFF84534D);
                }
                g.pop();
                p.side(g,0,d*10.92,deck);
                g.rect(-half,-.7,half*2,1.84,0xFF501A2B);
                g.rect(-half,-.66,half*2,.84,GOLD);
                g.pop();
            }
            if (p.s()*d>0) {
                p.end(g,d*half,deck);
                g.rect(-11,-.68,22,3.74,0xFF951D31);
                g.rect(-11,-.66,22,.88,GOLD);
                g.pop();
            }
        }
    }

    private static void cabin(ExpressDraw g,Car p) {
        boolean engine=p.engine();
        double l=engine?-28.5:0,half=engine?15:33.5,level=engine?24:19.4,roof=engine?37:30.4;
        for (int d=-1;d<=1;d+=2) {
            // 只对投影面积趋零的一对面做背面剔除，不移动悬点或改变车身朝向。
            if (p.c()*d>0) {
                p.side(g,l,d*11,level);
                g.fade(smooth(p.c()*d,0,.031)).part(engine?TRAIN_CAB:TRAIN_COACH);
                g.pop();
                p.side(g,l,d*12.5,roof);
                g.rect(-half-1.5,-1.21,2*half+3,2.63,0xFF271826);
                g.rect(-half-1.5,.28,2*half+3,.86,GOLD);
                g.pop();
            }
            if (p.s()*d>0) {
                p.end(g,l+d*half,level);
                g.fade(smooth(p.s()*d,0,.066)).part(engine?TRAIN_CAB_END:TRAIN_COACH_END);
                g.pop();
                p.end(g,l+d*(half+1.5),roof);
                g.rect(-12.5,-1.21,25,2.63,0xFF271826);
                g.rect(-12.5,.28,25,.86,GOLD);
                g.quad(-12.5,-1,-5,-3.55,5,-3.55,12.5,-1,0xFF28172B);
                g.pop();
            }
        }
        ExpressSprite panel=engine?TRAIN_CAB_ROOF:TRAIN_COACH_ROOF;
        // 按三个坡面投影同一张拱顶。最外侧的垂直弯道上，车顶仍有完整的横向面积。
        for (int d=-1;d<=1;d++) {
            double w=d<0?-12.5:d>0?5:-5,span=d==0?10:7.5;
            double h=roof+(d<0?1.08:3.56),slope=d*(2.48/7.5);
            g.push().move(p.x(l,w),p.y(l,w,h)).axes(p.ax(),p.ay(),p.bx(),p.by()+slope*p.up()).move(0,-w);
            g.strip(panel,panel.x,-panel.x,w,w,w+span,w+span,-1);
            if (d!=0) g.rect(panel.x,w,panel.w,span,rgba(0x170C1E,.13+.1*p.c()*d));
            g.pop();
        }
    }

    private static void boiler(ExpressDraw g,Car p) {
        // 取圆柱截面上平行视线的两条切线，筒壁位于切线之间，铜箍只绘制朝向观察者的半圈。
        double size=hypot(P,UP*p.c()),ew=-P/size,eh=UP*p.c()/size;
        double vx=p.bx()*ew,vy=p.by()*ew-p.up()*eh;
        double x=p.x(),y=p.y(0,0,23);
        double front=p.s()>=0?38:-13.5,back=p.s()>=0?-13.5:38;
        p.end(g,back,23);
        g.part(TRAIN_CAP);
        g.pop();
        g.push().move(x,y).axes(p.ax(),p.ay(),vx,vy);
        // 圆柱受光面也在弯心平滑过渡，不能在 c 穿过零时突然把亮带翻到另一侧。
        int light=white(smooth(p.c(),-.7,.7));
        g.image(BOILER,-13.5,10,40.5,-20,-1);
        g.image(SMOKEBOX,27,10,11,-20,-1);
        g.image(BOILER,-13.5,-10,40.5,20,light);
        g.image(SMOKEBOX,27,-10,11,20,light);
        g.pop();
        for (int l:HOOPS) {
            double sx=0,sy=0;
            int n=g.low?4:9;
            for (int i=0;i<=n;i++) {
                double a=(i/(double)n-.5)*PI;
                double w=10*(eh*cos(a)+ew*sin(a)),height=10*(-ew*cos(a)+eh*sin(a));
                double nx=x+p.ax()*l+p.bx()*w,ny=y+p.ay()*l+p.by()*w-p.up()*height;
                if (i>0) g.line(sx,sy,nx,ny,1.4*p.k(),GOLD);
                sx=nx; sy=ny;
            }
        }
        p.end(g,front,23);
        g.part(TRAIN_CAP);
        g.pop();
        double d=p.c()>=0?1:-1;
        p.side(g,0,d*10.26,23);
        g.fade(smooth(abs(p.c()),0,.085));
        g.line(-13.5,2,38,2,1.4,GOLD);
        g.pop();
    }

    private static void pilot(ExpressDraw g,Car p) {
        double tipX=p.x(50.1,0),tipY=p.y(50.1,0,1.56);
        double apexX=p.x(47,0),apexY=p.y(47,0,11.51);
        for (int d=-1;d<=1;d+=2) {
            double x=p.x(43.33,d*11),bottom=p.y(43.33,d*11,2.42),top=p.y(43.33,d*11,11.24);
            g.quad(x,bottom,x,top,apexX,apexY,tipX,tipY,0xFFA02C3C);
            g.line(x,bottom,tipX,tipY,p.k(),GOLD);
            g.line(x,top,apexX,apexY,p.k(),GOLD);
            for (int i=0;i<=5;i++) {
                double f=i/5.0;
                g.line(mix(x,apexX,f),mix(top,apexY,f),mix(x,tipX,f),mix(bottom,tipY,f),.73*p.k(),BRASS);
            }
            g.dot(p.x(42.85,8.65*d),p.y(42.85,8.65*d,13.65),1.53*p.k(),GOLD);
        }
    }

    static void couple(ExpressDraw g,Car a,Car b) {
        double l=a.engine()?-43:-32;
        double x=a.x(l,0),y=a.y(l,0,7),u=b.x(32,0),v=b.y(32,0,7);
        g.push().fade(min(a.alpha(),b.alpha()));
        g.line(x,y,u,v,5.2*a.k(),BLACK);
        g.line(x,y,u,v,1.63*a.k(),BRASS);
        if (!a.engine()) {
            double top=a.y(l,0,23.1),right=b.y(32,0,23.1);
            g.quad(x,top,u,right,u,v,x,y,0xFF261525);
            for (int i=1;i<5;i++) {
                double f=i/5.0,t=mix(x,u,f);
                g.line(t,mix(top,right,f),t,mix(y,v,f),.86*a.k(),0xFF643741);
            }
        }
        g.pop();
    }
}
