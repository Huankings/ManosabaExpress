package dev.doctor4t.wathe.client.gui.menu;

import static dev.doctor4t.wathe.client.gui.menu.ExpressDossier.*;
import static dev.doctor4t.wathe.client.gui.menu.ExpressDraw.*;
import static dev.doctor4t.wathe.client.gui.menu.ExpressJourney.*;
import static dev.doctor4t.wathe.client.gui.menu.ExpressScene.text;
import static dev.doctor4t.wathe.client.gui.menu.ExpressSprite.*;
import static java.lang.Math.*;

/**
 * 第十三盏灯。以设计稿高度 1000 为坐标基准，p、q、r 分别控制传唤、质证、开庭。
 * 展开与收束的每个采样点都能由时钟独立还原，不向世界添加实体、粒子或任务。
 */
final class ExpressTrialArt {
    private record Guide(double x,double y,double radius,double tilt,double yaw,double spread,double alpha) {}
    private record Butterfly(double x,double y,double delay,double angle,double depth,double radius,double phase) {}
    private static final Butterfly[] SWARM=new Butterfly[224];

    static {
        Seed seed=new Seed(67013);
        for (int i=0;i<SWARM.length;i++) {
            SWARM[i]=new Butterfly(seed.next(),seed.next(),seed.next(),seed.next()*.79,
                    .2+.79*seed.next(),i%23==0?.116:i%7==0?.049:.008+.023*seed.next(),seed.next()*TAU);
        }
    }

    private ExpressTrialArt() {}

    private static double bezier(double a,double b,double c,double d,double t) {
        double u=1-t;
        return a*u*u*u+3*b*t*u*u+3*c*t*t*u+d*t*t*t;
    }

    private static Guide guide(double w,double scene,double clock,boolean narrow,boolean fast) {
        double p=unit(scene,0,HALL),q=unit(scene,HALL,FLIGHT),r=unit(scene,FLIGHT,END);
        double s=min(1000,w*.946),spread=out(p,.57,.75);
        Card l=card(w,.278,false,true,narrow),right=card(w,.60,true,true,narrow);
        double lx=narrow?w*.297:l.px()-.152*s,ly=narrow?317:l.py()-s*.117;
        double rx=narrow?w*.705:right.px()+.153*s,ry=narrow?328:right.py()-s*.138;
        double x,y,radius,a,m;
        if (p<1) {
            Paper paper=paper(w,p,false);
            m=smooth(p,.68,1);
            x=bezier(paper.sealX(),w*.50,w*.747,w*.632,m);
            y=bezier(paper.sealY(),310,473,231,m);
            radius=mix(43*paper.scale(),.095*s,spread)+sin(m*PI)*s*.038;
            a=.44*sin(m*TAU);
        } else if (fast) {
            // 快连只留下从封缄到中央空席的连续弧线，略过读不完的证词。
            m=ease(q,0,1);
            x=mix(w*.632,w*.5,m); y=mix(231,392,m);
            radius=mix(.095,.262,m)*s; a=-.203*sin(m*PI);
        } else if (q<.232) {
            m=ease(q,0,.232);
            x=bezier(w*.632,w*.586,lx-.064*s,lx,m); y=bezier(231,64,ly-.049*s,ly,m);
            radius=mix(.095,.062,m)*s; a=-.41*sin(PI*m)-m*.12;
        } else if (q<.546) {
            m=ease(q,.232,.546);
            x=bezier(lx,lx+.21*s,rx-.247*s,rx,m); y=bezier(ly,ly+.155*s,ry-.196*s,ry,m);
            radius=(.062+.048*sin(m*PI))*s; a=.52*sin(PI*m)-.12;
        } else if (q<.79) {
            m=smooth(q,.546,.79);
            x=rx+.019*s*sin(m*TAU); y=ry-.027*s*sin(m*PI);
            radius=.062*s; a=-.12-.20*sin(m*PI);
        } else {
            m=ease(q,.79,1);
            x=bezier(rx,rx+.245*s,w*.476,w*.5,m); y=bezier(ry,ry-.13*s,346,392,m);
            radius=mix(.062,.262,m)*s; a=-.12*(1-m)-.52*sin(PI*m);
        }
        double pulse=smooth(r,0,.332),lift=smooth(r,.343,.835);
        x+=w*(.60*lift-.048*sin(lift*PI));
        y+=21*pulse-540*lift+89*sin(lift*TAU);
        radius+=s*(.094*pulse+.22*lift); a+=.31*sin(PI*lift);
        double sway=s*spread*(1-smooth(r,.24,.72));
        x+=.0082*sway*sin(clock*2.88);
        y+=.0105*sway*sin(clock*3.37);
        return new Guide(x,y,radius,a,.21*sin(clock*3.33),.096+.78*smooth(q,.81,1)-.77*lift,
                smooth(p,.548,.644)*(1-smooth(r,.54,.861)));
    }

    static void paint(ExpressDraw g,double scene,double clock,ExpressJourney journey,boolean fast,boolean reveal) {
        double w=g.width*1000/g.height;
        double p=unit(scene,0,HALL),q=unit(scene,HALL,FLIGHT),r=unit(scene,FLIGHT,END);
        boolean narrow=w<1130 || g.width*g.density<680 || g.height*g.density<355;
        if (g.still) {
            staticScene(g,w,scene,journey,narrow);
            return;
        }
        double cross=reveal?ease(r,.443,1):0;
        if (cross>=.99999) return;
        double curtain=1-smooth(p,.573,.877);
        double t=clock;
        Guide butterfly=guide(w,scene,t,narrow,fast);
        // 只在真实世界首帧后裁掉庭审层，不能裁到世界或其他 HUD。异常退出也要恢复当前着色器状态。
        if (cross>0) MenuCanvas.veil(g.ctx,(float)cross,(float)(w/1000));
        g.push().scale(g.height/1000);
        try {
            if (curtain<1) {
                ExpressCourt.draw(g,w,t,smooth(p,.66,1),q,r,journey.courtRoute);
                hearing(g,w,t,q,r,journey.clues,narrow,fast,butterfly);
            }
            if (curtain>0) {
                if (scene<.32) {
                    g.push().scale(1000/g.height);
                    ExpressScene.behindLetter(g,t);
                    g.pop();
                }
                double deskWidth=max(1550,min(w,2480));
                g.push().fade(curtain*smooth(scene,0,.32));
                if (w>deskWidth) g.rect(0,0,w,1000,0xFF0B0711);
                g.image(WRITING_DESK,(w-deskWidth)*.5,0,deskWidth,1000,-1);
                g.pop();
            }
            if (p<1) summons(g,w,p,journey.destination,curtain);
            if (p>.54 && r<.92) {
                if (p>.706 && !g.low) {
                    // 沿同一条三次贝塞尔曲线回溯拖尾。真实连接瞬间完成时缩短拖尾，防止掠过整个屏幕。
                    for (int i=0;i<23;i++) {
                        double f=i/23.,delay=(reveal?.19:.38)*f;
                        Guide prev=guide(w,max(0,scene-delay),t-delay,narrow,fast);
                        double x=prev.x+f*26*cos(t+i*1.72),y=prev.y+sin(t*3+i*1.55)*f*23;
                        double a=(1-f)*.74*butterfly.alpha;
                        if (i%4==0) g.star(x,y,3.7,rgba(0xFFCFAC,a));
                        else g.dot(x,y,2.4,rgba(0xEF1845,a));
                    }
                }
                g.push().fade(butterfly.alpha);
                g.glow(butterfly.x,butterfly.y,butterfly.radius*1.53,0xFF062C,.24,.82);
                ExpressWings.insect(g,butterfly.x,butterfly.y,butterfly.radius,t*8.18+1.35,
                        butterfly.tilt,butterfly.yaw,butterfly.spread,.78+.17*cos(t*5),true);
                g.pop();
                double title=smooth(q,.899,1)*(1-smooth(r,.338,.546));
                if (title>.001 && !fast) {
                    double size=min(45,w*.074);
                    g.push().move(w*.5,706).fade(title);
                    g.glow(0,0,size*6.45,0x170714,.93,.25);
                    g.label(text("trial.session","开 庭","IN SESSION"),0,0,w*.49,size,0xFFFFEAD6,true,true);
                    ExpressScene.ornaments(g,0,size*(ExpressScene.chinese()?1.84:3.66),size*1.45,1.26);
                    g.pop();
                }
            }
        } finally {
            g.pop();
            if (cross>0) MenuCanvas.veil(g.ctx,0,1);
        }
        if (cross>0) {
            g.push().scale(g.height/1000);
            flock(g,w,cross,t);
            g.pop();
        }
    }

    private static void staticScene(ExpressDraw g,double w,double scene,ExpressJourney journey,boolean narrow) {
        // 静态档每一帧最多画一份纸面。先将整幕向墨色过渡，再更换静帧，
        // 杜绝半透的传唤状、印章、卷宗在小窗口中同时透出两套文字。
        g.push().scale(g.height/1000);
        if (scene<HALL) {
            g.image(WRITING_DESK,0,0,w,1000,-1);
            summons(g,w,1,journey.destination,1);
        } else {
            ExpressCourt.draw(g,w,0,1,1,0,journey.courtRoute);
            if (scene<FLIGHT) {
                // 减少动态只替换构图和姿态，仍然使用本次传唤自己的两张签。
                hearing(g,w,0,.7,0,journey.clues,narrow,false,new Guide(0,0,0,0,0,0,0));
            } else {
                g.rect(0,0,w,1000,0x770D0514);
                ExpressWings.insect(g,w*.5,392,min(w,1000)*.265,PI,0,0,1,.60,true);
                g.label(text("trial.session","开 庭","IN SESSION"),w*.5,706,w*.52,45,0xFFFFEAD6,true,true);
            }
        }
        double distance=min(abs(scene-HALL),abs(scene-FLIGHT));
        if (distance<.26) g.rect(0,0,w,1000,rgba(0x140A19,1-smooth(distance,0,.26)));
        g.pop();
    }

    private static void hearing(ExpressDraw g,double w,double t,double q,double r,ExpressClues clues,boolean narrow,
                                boolean fast,Guide butterfly) {
        double show=fast?0:g.still?1:smooth(q,.077,.222)*(1-smooth(q,.853,.975));
        g.rect(0,0,w,1000,rgba(0x0D0514,min(.79,.12+.36*show+.34*smooth(q,.8,1)+.21*smooth(r,.19,.56))));
        if (!fast && (r<=0 || g.still)) {
            Card left=card(w,q,false,g.still,narrow),right=card(w,q,true,g.still,narrow);
            thread(g,left,right,q,t,w,butterfly.x,butterfly.y);
            clue(g,left,false,q,clues);
            clue(g,right,true,q,clues);
        }
        if (g.still || q<.767 || r>=.64) return;
        double intensity=smooth(q,.76,1)*(1-smooth(r,.22,.64));
        g.glow(w*.5,410,min(w,1000)*.48,0xBD0625,.36*intensity,1);
        // 十三条发光丝线向翼根收束。线宽随真实 GUI 像素抗锯齿。
        for (int i=0;i<13;i++) {
            double x=w*.5+(i-6)*min(w*.066,103),y=525+pow(abs(i-6)/6.,2)*143;
            double x0=w*.5+min(w,1000)*.039*cos(t*2.16+i*.48),y0=373;
            double f=smooth(q,.756+.044*sin(i*4),1);
            double sx=x,sy=y;
            int n=g.low?7:17;
            for (int j=1;j<=n;j++) {
                double m=j/(double)n;
                double nx=bezier(x,x,x0+178*cos(i*.76),mix(x,x0,f),m);
                double ny=bezier(y,y-125,y0-100,mix(y,y0,f),m);
                g.line(sx,sy,nx,ny,i%3==0?1.84:1.17,rgba(0xFF2043,.55*intensity*sin(m*PI)));
                sx=nx; sy=ny;
            }
        }
        double a=smooth(q,.838,.925)*(1-smooth(r,0,.21));
        g.flare(w*.5,mix(542,394,smooth(q,.835,1)),min(w,1000)*.046,0xFFCC8C,a*.86);
    }

    // 与 menu_sprite.fsh 使用同一个高度函数，保证墨迹、飞蝶及原版渲染出的世界没有第二条边。
    private static double edge(double x,double w,double v) {
        double u=x/w;
        return 1360+u*w*.49-v*(w*.49+1770)+min(w,1000)*
                (.065*sin(u*9+v*5)+.024*cos(u*19-v*4)+.005*sin(u*53)+.002*sin(u*161));
    }

    private static void flock(ExpressDraw g,double w,double v,double clock) {
        double s=min(w,1000);
        int n=g.low?80:222;
        for (int i=0;i<n;i++) {
            double x=(w+8)*i/n-4,u=(w+8)*(i+1)/n-4;
            double y=edge(x,w,v),z=edge(u,w,v);
            if (max(y,z)<-90 || min(y,z)>1090) continue;
            g.line(x,y,u,z,s*.078,0x6543061F);
            g.line(x,y,u,z,s*.047,0xE0220517);
            g.line(x,y,u,z,s*.014,0xFF810125);
            g.line(x,y,u,z,s*.0025,0xFFF98F6A);
        }
        for (int i=0;i<(g.low?48:136);i++) {
            Butterfly a=SWARM[i];
            double x=w*a.x,y=edge(x,w,v)+(a.delay-.5)*155;
            g.dot(x,y,(.001+.006*a.y)*s,i%3==0?0xFFAE0D3A:0xFF350419);
            if (i%9==0&&!g.low) g.flare(x,y,3.7+a.depth*5.18,0xFF876E,.82);
        }
        for (int j=0;j<(g.low?83:SWARM.length);j++) {
            Butterfly a=SWARM[j];
            double u=v+.225*(a.delay-.5);
            double x=fract((a.x+.34*(u-.5)+1.31)/1.28)*w*1.28-.11*w;
            double y=edge(x,w,u)+(a.y-.5)*s*.38+sin(clock*7+a.phase)*.032*s;
            double radius=s*a.radius*(.62+.73*a.depth);
            if (y< -radius*1.35 || y>1000+radius) continue;
            g.push().fade(smooth(v,0,.093)*(1-smooth(v,.911,1.06))*(.58+.42*a.depth));
            double tilt=a.angle+.37*sin(a.phase);
            if (radius>s*.073 && !g.low && j%2==1) {
                ExpressWings.insect(g,x,y,radius,clock*8.2+a.phase,tilt,.32,.13,.5,true);
            } else {
                ExpressWings.shadow(g,x,y,radius,tilt,clock*(3.9+a.depth*3.9)+a.phase,j%3==0);
            }
            g.pop();
        }
    }

    static void after(ExpressDraw g,double t,String destination) {
        if (t<0) return;
        // 与网页「已入席」相同的短字幕放在上方。游戏原有准星、物品栏和中央维度标题保留。
        // 不写游戏的标题队列；开启新菜单、隐藏 HUD 或对局已开始时调用端会停止本次入场。
        if (!destination.isBlank()) {
            double visible=smooth(t,0,.32)*(1-smooth(t,1.08,1.79));
            double scale=min(g.height/1000,g.width/1000);
            g.push().move(g.width*.5,g.height*.165).scale(scale).fade(visible);
            g.glow(0,20,410,0x160A20,.84,.24);
            g.label(text("trial.seated","已 入 席","ADMITTED"),0,-10,350,22,0xFFFFD5A4,true,true);
            g.label(destination,0,33,565,43,0xFFFFF2D9,true,true);
            ExpressScene.ornaments(g,72,18,85,1.1);
            g.centered(GEM,0,72,11,15,0xFFFFCF93);
            g.pop();
        }
        if (g.still || t>=1.15) return;
        for (int i=0;i<(g.low?2:5);i++) {
            Butterfly a=SWARM[i+15];
            double v=unit(t,0,.695+.40*a.delay);
            double x=g.width*(.06+.26*i+.32*v);
            double y=g.height*(1.20+.065*sin(a.phase)-1.41*v)+sin(a.phase+t*4)*g.height*.032;
            g.push().fade((1-smooth(v,.47,.98))*.91);
            ExpressWings.shadow(g,x,y,(.031+.033*a.depth)*min(g.width,g.height),.21+a.angle,t*6+a.phase,i==3);
            g.pop();
        }
    }

    static void status(ExpressDraw g,String message,int percent,double scene,double clock) {
        // 有真实区块进度时显示百分比；联网阶段没有可靠百分比，右侧只标「烛火」的装饰数量。
        // 不将演示动画时间当成连接完成度。按钮由原版 Screen 在背景之后独立绘制。
        double scale=min(g.height/1000,g.width/800);
        int count=g.still?(scene<HALL?0:13):(int)floor(ExpressCourt.lights(unit(scene,HALL,FLIGHT))+.0001);
        double position=percent>=0?percent/100.:count/13.;
        g.push().move(g.width*.5,g.height*.847).scale(scale);
        g.glow(0,0,448,0x0A0511,.91,.215);
        g.label(message,-76,0,393,23,0xFFFFE4CA,false,false);
        String suffix=percent>=0?percent+"%":text("trial.lights","烛火","Candles")+"  "+count+" / 13";
        g.label(suffix,197,0,154,19,0xFFFFD8A7,false,false);
        ExpressScene.meter(g,0,26,554,position,true);
        if (percent<0 && !g.still) {
            double x=-277+554*fract(clock*.385);
            g.flare(x,26,5.2,0xFFAE70,.72*sin(PI*fract(clock*.385)));
        }
        g.pop();
    }
}
