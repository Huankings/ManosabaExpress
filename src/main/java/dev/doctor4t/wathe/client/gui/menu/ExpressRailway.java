package dev.doctor4t.wathe.client.gui.menu;

import static dev.doctor4t.wathe.client.gui.menu.ExpressDraw.*;
import static java.lang.Math.*;

/**
 * V2.1.2 星轨。仅客户端渲染线程访问这套坐标，不使用游戏 tick、世界时间或真实列车速度。
 * 原型 railway.js 的横向、进深和高度保持三个独立投影轴，弯心不再做任何方向修正。
 */
final class ExpressRailway {
    static final double P = .54, UP = sqrt(1 - P * P), GAUGE = 7.45;
    private static final double PERIOD = 21.8, PHASE = .32, STILL = 6.68;
    private static final double ENGINE = 102, COACH = 82;
    private static final int N = 1024;
    private static final double STEP = TAU / N;
    private static final Car[] TRAIN = new Car[4];
    private static final Passage[] PASSES = new Passage[2];
    private static Track current;
    private ExpressRailway() {}

    private record Point(double x, double y, double k, double c, double s, double rate) {}

    private static Point point(double a, double rx, double ry) {
        // 先把纵向压缩还原到轨道平面再求导。两条钢轨和枕木沿同一条法线偏移。
        double u = cos(a), du = -sin(a), z = sin(2*a), dz = 2*cos(2*a), k = .9 + .165*z;
        double x = rx*u*(.977-.058*z), y = ry*z*(.9+.34*u*u) - rx*.126*u*u + 3*k;
        double dx = rx*(du*(.977-.058*z)-.058*u*dz);
        double depth = (ry*(dz*(.9+.34*u*u)+.68*z*u*du)-rx*.252*u*du+.495*dz)/P;
        double speed = hypot(dx, depth);
        return new Point(x,y,k,dx/speed,depth/speed,speed/k);
    }

    private record Rail(double x, double y, double k, double dx, double dy, double alpha) {}

    private static final class Track {
        final double rx, ry, length;
        final double[] distances = new double[N+1], rates = new double[N+1];
        private Rail[] rails;

        Track(double rx, double ry) {
            this.rx = rx;
            this.ry = ry;
            for (int i=0; i<=N; ++i) {
                rates[i] = point(i*STEP,rx,ry).rate;
                if (i>0) distances[i] = distances[i-1] + STEP*.5*(rates[i-1]+rates[i]);
            }
            length = distances[N];
        }

        Point at(double distance) {
            // 沿弧长逆查参数，用两侧导数作三次 Hermite 插值。前轴越过一圈终点时后轴仍在上一圈。
            double d = distance-floor(distance/length)*length;
            int i=0,j=N;
            while (j-i>1) {
                int m=(i+j)>>>1;
                if (distances[m]<=d) i=m;
                else j=m;
            }
            double h=distances[j]-distances[i], t=(d-distances[i])/h, v=1-t;
            return point((i+t*t*(3-2*t))*STEP + h*t*v*(v/rates[i]-t/rates[j]),rx,ry);
        }

        void rails(ExpressDraw g) {
            int count=g.low?232:464;
            if (rails==null || rails.length!=count) {
                rails = new Rail[count];
                for (int i=0;i<count;i++) {
                    Point p=at(length*i/count);
                    rails[i]=new Rail(p.x,p.y,p.k,-p.s*GAUGE*p.k,P*p.c*GAUGE*p.k,
                            smooth(abs(p.x),194,412)*(.5+.47*smooth(p.k,.73,1.07)));
                }
            }
            for (int i=0;i<count;i++) {
                Rail a=rails[i], b=rails[(i+1)%count];
                double opacity=.5*(a.alpha+b.alpha);
                if (opacity<.002) continue;
                if (g.low || i%2==0) g.line(a.x-a.dx*1.14,a.y-a.dy*1.14,a.x+a.dx*1.14,a.y+a.dy*1.14,
                        1.12*a.k,rgba(0xFFC89D,.44*opacity));
                g.line(a.x-a.dx,a.y-a.dy,b.x-b.dx,b.y-b.dy,1.23*a.k,rgba(0xFF9C94,opacity));
                g.line(a.x+a.dx,a.y+a.dy,b.x+b.dx,b.y+b.dy,1.13*a.k,rgba(0xDB6D86,opacity));
                if (i%(g.low?16:32)==0) g.star(a.x,a.y,3.45*a.k,rgba(0xFFEBC1,opacity));
            }
        }
    }

    private static Track track(double rx, double ry) {
        if (current==null || current.rx!=rx || current.ry!=ry) current = new Track(rx,ry);
        return current;
    }

    /** 局部纵、横、高三轴投影，车灯、翼根、蒸汽、车钩均不根据屏幕左右分支补偿。 */
    record Car(boolean engine, double x, double y, double c, double s, double k,
               double ax, double ay, double bx, double by, double up, double alpha) {
        double x(double l, double w) { return x + ax*l + bx*w; }
        double y(double l, double w, double h) { return y + ay*l + by*w - up*h; }
        void side(ExpressDraw g,double l,double w,double h) {
            g.push().move(x(l,w),y(l,w,h)).axes(ax,ay,0,up);
        }
        void end(ExpressDraw g,double l,double h) {
            g.push().move(x(l,0),y(l,0,h)).axes(bx,by,0,up);
        }
        void top(ExpressDraw g,double l,double h) {
            g.push().move(x(l,0),y(l,0,h)).axes(ax,ay,bx,by);
        }
    }

    private static Car pose(Track route, double d, boolean engine) {
        double axis=engine?31:25;
        Point front=route.at(d+axis), rear=route.at(d-axis);
        double dx=front.x-rear.x, dz=(front.y-rear.y)/P, span=hypot(dx,dz);
        double x=(front.x+rear.x)*.5, y=(front.y+rear.y)*.5, k=(front.k+rear.k)*.5;
        double c=dx/span, s=dz/span, stride=span/(2*axis);
        return new Car(engine,x,y,c,s,k,stride*c,stride*s*P,-s*k,c*k*P,UP*k,smooth(abs(x),90,325));
    }

    static void draw(ExpressDraw g, double time, double rx, double ry, double opacity) {
        if (opacity<.002 || rx<10) return;
        g.push().fade(opacity);
        Track route=track(rx,ry);
        route.rails(g);
        double t=g.still?STILL:time;
        double nose=route.length*(PHASE+t/PERIOD);
        int count=g.low?3:4;
        double cursor=nose;
        for (int i=0;i<count;i++) {
            double len=i==0?ENGINE:COACH;
            TRAIN[i]=pose(route,cursor-len*.5,i==0);
            cursor-=len;
        }
        if (!g.still) {
            // 每片星屑回溯到喷出瞬间的烟囱，避免转弯时尾迹继续直走。
            int total=g.low?14:36;
            for (int i=0;i<total;i++) {
                double age=fract(t*.87+i/(double)total);
                Car p=pose(route,nose-ENGINE*.5-age*route.length/(PERIOD*.87),true);
                double x=p.x(25,0),y=p.y(25,0,48)-age*(62+17*cos(7*i));
                double a=smooth(abs(x),90,325)*(1-age)*(1-age)*smooth(age,0,.085);
                x+=sin(i*5.31+age*2.71)*age*17;
                if (i%4==0) {
                    g.glow(x,y,(8+age*21)*p.k,0xEE978A,a*.36,.81);
                    g.glow(x,y,(8+age*21)*p.k*.65,0xFFDEAF,a*.27,.82);
                } else g.star(x,y,(1.05+i%4*.56)*p.k,rgba(i%3==0?0xFFEBC1:0xF7C681,a));
            }
        }
        for (int i=1;i<count;i++) ExpressTrain.couple(g,TRAIN[i-1],TRAIN[i]);
        // 先在编组顺序下接好车钩，再按进深从远到近绘制。缓冲只有四个槽，不需要每帧分配集合。
        for (int i=1;i<count;i++) {
            Car c=TRAIN[i];
            int j=i;
            while (j>0 && TRAIN[j-1].y>c.y) { TRAIN[j]=TRAIN[j-1]; j--; }
            TRAIN[j]=c;
        }
        double turn=fract(t/PERIOD)*TAU;
        for (int i=0;i<count;i++) if (TRAIN[i].alpha>.001) ExpressTrain.draw(g,TRAIN[i],turn);
        g.pop();
    }

    /** 计算一整列车通过固定飞行区域的时间，不取扇动中的翼尖或最近的一节车厢。 */
    private record Passage(double rx, double x, double y, double arrival, double speed, double distance) {
        static Passage measure(double rx,double x,double y) {
            Track route=track(rx,176);
            double sum=0,weighted=0,nearest=Double.POSITIVE_INFINITY;
            for (int i=0;i<192;i++) {
                double phase=i/192.0;
                Point p=route.at((PHASE+phase)*route.length);
                double dx=x-p.x, dy=y-p.y+19*p.k, d2=dx*dx+dy*dy;
                double weight=exp(-d2/(2*64*64));
                sum+=weight;
                weighted+=phase*weight;
                nearest=min(nearest,d2);
            }
            return new Passage(rx,x,y,PERIOD*weighted/max(1e-18,sum),route.length/PERIOD,sqrt(nearest));
        }
    }

    private static double driftEase(double time,double start,double end) {
        double u=unit(time,start,end);
        return u*u*u*(10+u*(6*u-15));
    }

    record Drift(double x,double y,double bank) {}

    static Drift wing(ExpressDraw g, int i, double t, double scale, double centerY, double swingX, double swingY) {
        // 宽高比与 GUI 缩放由调用端换算到原型坐标。切换选服页时沿用未收缩的标题坐标，
        // 避免收起按钮或星盘的半秒内把正在飞行的蝴蝶直接拉回原位。
        double homeX=(i==0?-1:1)*min(g.width*.341,555*max(scale,.46/g.density))/scale;
        double homeY=(g.height*(i==0?.52:.22)-centerY)/scale-44;
        double rx=min(g.width*.467/scale,692);
        Passage pass=PASSES[i];
        if (pass==null || rx!=pass.rx || homeX!=pass.x || homeY!=pass.y) {
            PASSES[i]=pass=Passage.measure(rx,homeX,homeY);
        }
        double dt=(g.still?STILL:t)-pass.arrival;
        double elapsed=dt-PERIOD*round(dt/PERIOD);
        double duration=(ENGINE+COACH*(g.low?2:3))/pass.speed;
        double lead=1.25*smooth(homeX,555,687);
        double depart=driftEase(elapsed,-3.6-1.2*lead,-.14-lead);
        double back=driftEase(elapsed-duration,.32,4.85);
        double lift=depart-back, bank=4*(depart*(1-depart)-back*(1-back));
        // 小窗口用实际帧缓冲尺寸算最小翼展。不能把高 GUI 缩放误当成 300 像素的物理窗口。
        double room=max(0,.63/(scale*g.density)-1);
        double amount=1-smooth(pass.distance,94+22*room,210+34*room);
        double dx=(i==0?-21:rx*.77-homeX-room*22)-.30*swingX;
        double dy=(i==0?77:max(45,-118-homeY))+room*32-.30*swingY;
        return new Drift(amount*(dx*lift+(i==0?-13:10)*bank),amount*(dy*lift+(i==0?-4:9)*bank),amount*.14*bank);
    }
}
