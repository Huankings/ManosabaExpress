package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Language;

import static dev.doctor4t.wathe.client.gui.menu.ExpressDraw.*;
import static dev.doctor4t.wathe.client.gui.menu.ExpressSprite.*;
import static java.lang.Math.*;

/**
 * V2.2.1 共用舞台。屏幕尺寸取真实 GUI 尺寸，动效按原型秒数推进。
 * 窗口缩放只改变投影；星盘、列车、前景蝶在首启、等待确认、标题和选服之间共用同一时钟。
 */
final class ExpressScene {
    private static final ExpressSprite[] MAIN=letters("MAIN",8), SUB=letters("SUB",7);
    private static final ExpressSprite[] ZH_TOP=letters("ZH_TOP",5), ZH_TITLE=letters("ZH_TITLE",6);
    private static final ExpressSprite[] EN_TOP=letters("EN_TOP",12), EN_TITLE=letters("EN_TITLE",19);
    private record Star(double x,double y,double phase,double size) {}
    private static final Star[] LIGHTS=new Star[89];
    static {
        Seed light=new Seed(133);
        for (int i=0;i<LIGHTS.length;i++) {
            LIGHTS[i]=new Star(light.next(),light.next()*.776,light.next()*6,.9+pow(light.next(),3)*4.2);
        }
    }

    private static double lastHeading=.5325;
    private static double lastSky;
    private static double pointerX,pointerY,lastMotion;
    private static double firstReady=-1;
    private ExpressScene() {}

    static boolean chinese() {
        var client=MinecraftClient.getInstance();
        return client!=null && client.options!=null && client.options.language!=null
                ? client.options.language.startsWith("zh") : "zh".equals(java.util.Locale.getDefault().getLanguage());
    }

    static String text(String key,String zh,String en) {
        // 首启加载完成前可能还没有模组的语言表。这里不显示翻译键，也不强迫重载字体。
        return Language.getInstance().get("wathe.menu."+key,chinese()?zh:en);
    }

    static void sky(ExpressDraw g,double t) {
        double w=g.width,h=g.height,ratio=max(.5/g.density,min(h/1000,w/1100));
        g.image(NIGHT,0,0,w,h,-1);
        for (int i=0;i<(g.low?27:LIGHTS.length);i++) {
            Star light=LIGHTS[i];
            double p=light.phase,k=g.still?.64:.48+.46*sin(t*(.62+p*.23)+p*4);
            if (k<.12) continue;
            double x=w*light.x,y=h*light.y,r=light.size*ratio;
            if (light.size>3.9) g.flare(x,y,r+.45*ratio,i%3==0?0xB6D1FF:0xFFBDC9,k*.77);
            else g.star(x,y,r,rgba(0xFFDFCD,k));
        }
        if (g.still || g.low) return;
        for (int j=0;j<2;j++) {
            double cycle=8.45+j*1.72,p=unit(fract((t+5.1*j)/cycle)*cycle,0,1.31);
            if (p<=0 || p>=1) continue;
            double x=w*(j==0?.38:.955)-p*h*.48,y=h*(.07+p*.32),a=sin(PI*p)*.67;
            for (int i=0;i<18;i++) {
                double f=i/18.0;
                g.line(x+h*.16*f,y-h*.107*f,x+h*.16*(f+1/18.0),y-h*.107*(f+1/18.0),
                        1.3*ratio,rgba(0xFFE5DC,a*(1-f)));
            }
            g.flare(x,y,3.5*ratio,0xFFC99D,a);
        }
    }

    static void frame(ExpressDraw g) {
        frame(g,false);
    }

    private static void frame(ExpressDraw g,boolean reserveCorner) {
        double side=min(g.width,g.height);
        double margin=clamp(side*.023,2.75,29/g.density);
        double r=clamp(side/860,.54/g.density,1.35/g.density);
        for (int i=0;i<4;i++) {
            g.push().move(i%2==0?margin:g.width-margin,i<2?margin:g.height-margin)
                    .scale(i%2==0?1:-1,i<2?1:-1);
            if (i==1 && reserveCorner) {
                // ReplayMod 的原生录制开关在右上角自绘。只让开金线，按钮和点击区域不移动。
                g.line(min(114,g.width*.43),0,g.width*.5-margin,0,.85/g.density,0x57E1B078);
                g.line(0,30,0,g.height*.5-margin,.85/g.density,0x55E1B078);
                g.pop();
                continue;
            }
            g.line(0,0,g.width*.5-margin,0,.85/g.density,0x57E1B078);
            g.line(0,0,0,g.height*.5-margin,.85/g.density,0x55E1B078);
            g.scale(r).part(CORNER);
            g.pop();
        }
    }

    static void boot(DrawContext ctx,int w,int h,double age,boolean ready,double exit,double progress) {
        ExpressDraw g=new ExpressDraw(ctx,w,h);
        double seconds=g.still?9.32:age*.001;
        sky(g,seconds);
        if (ready && firstReady<0) {
            firstReady=age;
            ExpressJourney.cue("ring");
        }
        // 同一舞台由原版的资源进度驱动。首帧就有读数，确认后切到 menu 接续原有角度与蝶翼相位。
        double open=g.still?1:unit(age,0,1242);
        double anchor=figure(g,seconds,0,0,0,h*lastHeading,open,0,1,1,-1,true);
        ExpressMoon.draw(g,seconds,anchor,progress,ready?(age-firstReady)*.001:-1,-1);
        frame(g);
    }

    static void menu(DrawContext ctx,int w,int h,double age,int top,boolean title,double exit,
                     double highlight,int mouseX,int mouseY,boolean reserveCorner,boolean compat) {
        ExpressDraw g=new ExpressDraw(ctx,w,h);
        double now=MenuTheme.frameTime(),seconds=g.still?9.32:age*.001;
        lastSky=seconds;
        double list=ExpressMotion.lift(),confirm=exit<0?-1:exit*.001;
        if (title && top>0 && top<h) lastHeading=(double)top/h;
        double awake=confirm<0?1:silk(confirm,0,g.still?.15:.785);
        double approach=g.still?1:1-exp(-9*min(.05,max(0,(now-lastMotion)*.001)));
        lastMotion=now;
        boolean follow=!g.low&&!g.still;
        pointerX+=approach*((follow?clamp(mouseX/(double)w-.5,-.5,.5):0)-pointerX);
        pointerY+=approach*((follow?clamp(mouseY/(double)h-.5,-.5,.5):0)-pointerY);
        sky(g,seconds);
        double depth=awake*(1-.5*list);
        g.push().move(pointerX*h*.006*depth,pointerY*h*.004*depth);
        if (g.still) {
            // 减少动态只在固定构图间溶解，不把原来的镜头位移加速压到 150 毫秒。
            if (awake<1) {
                g.push().fade(1-awake);
                double anchor=figure(g,seconds,0,0,0,lastHeading*h,1,0,1,1,-1,true);
                ExpressMoon.draw(g,seconds,anchor,1,1,-1);
                g.pop();
            }
            if (awake>0 && list<1) {
                g.push().fade(awake*(1-list));
                figure(g,seconds,1,0,0,lastHeading*h,1,0,1,1,-1,false);
                g.pop();
            }
            if (list>0) {
                g.push().fade(awake*list);
                figure(g,seconds,1,1,1,lastHeading*h,1,0,0,0,-1,false);
                g.pop();
            }
        } else {
            double anchor=figure(g,seconds,awake,list,ExpressMotion.orbit(),lastHeading*h,1,highlight,
                    ExpressMotion.beam(),ExpressMotion.logo(),confirm,false);
            if (confirm>=0 && confirm<.81) {
                ExpressMoon.draw(g,seconds,anchor,1,max(0,(age-firstReady)*.001),confirm);
            }
        }
        g.pop();
        if (ExpressMotion.wash()>0) g.wash(rgba(0x0A0512,.127*ExpressMotion.wash()));
        if (!compat) frame(g,reserveCorner);
    }

    /** 返回剑柄的纵坐标，供同一帧的引路蝶追踪。星盘上升、列车稍后跟随，轨道本身始终等比。 */
    private static double figure(ExpressDraw g,double t,double menu,double list,double orbit,double heading,
                                 double open,double highlight,double beam,double mark,double confirm,boolean boot) {
        double w=g.width,h=g.height;
        double horizontal=w/(w/h<.94?1080:1250);
        double sb=min(horizontal,h/1000),sm=min(horizontal,min(h/984,max(.135/g.density,(heading-12/g.density)/535)));
        double menuY=heading-sm*190,s=mix(sb,sm,menu);
        double base=mix(h*(w<h?.354:.349),menuY,menu);
        double y=mix(base,h*(w<h?.19:.122),list),scale=s*(1-.11*list);
        double opening=out(open,.025,.72),visible=out(open,.38,.88);
        g.push().move(w*.5,y).scale(scale);
        g.glow(0,12,430,0xA53768,.16,1);
        dial(g,t,mix(.84,.61,list),opening);
        g.pop();
        // 只在窗口尺寸变化时重建弧长表。保持相同的半径，避免列车在近乎竖直处瞬移。
        double rx=min(w*.467/sm,692);
        double zoom=s*(1+orbit*min(.088,max(0,w*.48/(sm*rx)-1)));
        g.push().move(w*.5,mix(base+44*s,h*.414,orbit)).scale(zoom);
        ExpressRailway.draw(g,t,rx,176,out(open,.30,.935)*(1-orbit*.24));
        g.pop();
        g.push().move(w*.5,y).scale(scale);
        g.glow(0,0,416,0x0D071A,(1-.48*list)*.92,.425);
        g.glow(0,0,357,0x1C0D21,(1-.54*list)*.83,.385);
        if (beam>.001) {
            g.push().fade(beam*opening);
            balance(g,t,out(open,.18,.65)*(1+.065*(1-beam)),highlight);
            g.pop();
        }
        // 只用首次确认的时间决定中英文艺术字交接。列表反向移动时不能把中文标题重新带回。
        double fade=confirm>=0?smooth(confirm,.035,.283):boot?0:1;
        double formed=confirm>=0?smooth(confirm,.216,.536):boot?0:1;
        double appear=confirm>=0?(confirm-.167)*2.24:1.18;
        if (mark>.001) logo(g,t,(1-fade)*visible*mark,(open-.24)*1.65,fade,formed*mark,appear);
        if (confirm>=0 && confirm<.63) {
            g.flare(0,mix(165,-164,smooth(confirm,.1,.479)),16,0xFFB075,sin(PI*unit(confirm,.05,.63)));
        }
        g.pop();
        if (visible>.001) ExpressWings.garden(g,t,s,sm,menuY,(1-.18*list)*visible,list);
        return y-scale*164;
    }

    static void behindLetter(ExpressDraw g,double elapsed) {
        // 新一张信纸出现前沿用点击时的列车里程和星盘位置，不能在加载的第一帧重置为零时刻的空夜景。
        double t=lastSky+elapsed;
        sky(g,t);
        figure(g,t,1,1,1,lastHeading*g.height,1,0,0,0,-1,false);
        g.wash(0x200A0512);
        frame(g);
    }

    private static void dial(ExpressDraw g,double t,double alpha,double opening) {
        if (opening<.001) return;
        g.push().fade(alpha);
        // 星盘的刻度、月相、内圈和固定的四方星并非一张整体转动的画。首启沿顶点向两侧展开。
        g.push().turn(t*TAU/113-.25);
        sector(g,DIAL_OUTER,opening,t*TAU/113-.25);
        g.pop();
        g.push().turn(-t*TAU/74);
        sector(g,DIAL_INNER,opening,-t*TAU/74);
        g.pop();
        sector(g,DIAL_MARKS,opening,0);
        for (int i=0;i<3;i++) {
            double a=t*.31+i*TAU/3;
            if (abs(atan2(cos(a),-sin(a)))>PI*opening) continue;
            for (int j=0;j<8;j++) {
                double b=a-.24+j*.03;
                g.line(298*cos(b),298*sin(b),298*cos(b+.03),298*sin(b+.03),1.5,0xABF8CE9E);
            }
            g.flare(298*cos(a),298*sin(a),8,0xFFBC7D,.92);
        }
        g.pop();
    }

    private static void sector(ExpressDraw g,ExpressSprite sprite,double progress,double rotation) {
        if (progress>.998) {
            g.part(sprite);
            return;
        }
        double a=-PI*.5-rotation-PI*progress;
        int count=max(2,(int)ceil(progress*56));
        double step=progress*TAU/count;
        for (int i=0;i<count;i++,a+=step) g.sector(sprite,a,a+step);
    }

    private static void balance(ExpressDraw g,double t,double spread,double highlight) {
        double angle=sin(t*.78)*.016;
        for (int side=-1;side<=1;side+=2) {
            // 横梁绕剑柄转动，秤盘悬点跟随横梁，链条则抵消横梁角并叠加独立小幅摆动。
            g.push().move(0,-163).turn(angle).scale(side*spread,1);
            g.part(BEAM);
            g.move(406,79).turn(-angle*side+sin(t*1.09+side)*.033);
            g.part(side<0?MOON_PAN:STAR_PAN);
            if (highlight>.01) g.glow(0,122,39,0xFFBE81,.29*highlight,1);
            g.pop();
        }
        g.part(BLADE);
        g.flare(-3,-171,9+highlight*14,0xFF9C76,.45+highlight*.42);
        g.flare(0,167,7+sin(t)*1.1,0xFFB187,.46);
    }

    private static void logo(ExpressDraw g,double t,double boot,double entrance,double depart,double menu,double menuEntry) {
        if (boot>.001) {
            // 已确认的中英文字样按单字保留原型字形。资源包若改了翻译，优先显示用户的真实文案。
            String a=text("boot.first","魔法少女的","Magical Girl");
            String b=text("boot.second","魔女岛谋杀案","Witch Island Murder");
            ExpressSprite[] first=switch (a) { case "魔法少女的" -> ZH_TOP; case "Magical Girl" -> EN_TOP; default -> null; };
            ExpressSprite[] second=switch (b) { case "魔女岛谋杀案" -> ZH_TITLE; case "Witch Island Murder" -> EN_TITLE; default -> null; };
            if (first!=null) row(g,first,0,-63,t,boot,entrance,depart);
            else g.label(a,0,-63,408,47,rgba(0xFFB6BD,boot),true,true);
            if (second!=null) row(g,second,0,31,t+.29,boot,entrance-.065,depart);
            else g.label(b,0,31,640,92,rgba(0xFFF0DA,boot),true,true);
            g.push().move(0,106).fade(boot);
            g.part(SIGNATURE);
            ornaments(g,0,190,107,1);
            g.pop();
        }
        if (menu>.001) {
            row(g,MAIN,-10,-41,t,menu,menuEntry,0);
            row(g,SUB,27,74,t+.7,menu,menuEntry-.06,0);
        }
    }

    private static void row(ExpressDraw g,ExpressSprite[] row,double x,double y,double t,
                            double opacity,double entrance,double depart) {
        for (int i=0;i<row.length;i++) {
            ExpressSprite symbol=row[i];
            double k=g.still?1:out(entrance-i*.026,0,.66);
            double left=x+symbol.x*(.81+.19*k+.14*depart);
            double lift=(g.still?0:1.93*sin(t*1.25+i*2.7)+12*(1-k))-depart*(26+cos(i*2)*24);
            g.image(symbol,left,y+symbol.y+lift,symbol.w,symbol.h,white(opacity*k));
        }
    }

    static void ornaments(ExpressDraw g,double y,double x,double length,double size) {
        for (int d=-1;d<=1;d+=2) {
            g.centered(GEM,d*x,y,9*size,8*size,0xFFF7CA91);
            for (int j=0;j<12;j++) {
                g.line(d*(x+5+j*length/12),y,d*(x+5+(j+1)*length/12),y,1.26*size,rgba(0xF7CA91,1-j/12.0));
            }
        }
    }

    static void meter(ExpressDraw g,double x,double y,double width,double ratio,boolean notches) {
        double a=x-width*.5;
        g.rect(a,y-1.45,width,2.9,0x9F9E6375);
        double edge=clamp(ratio,0,1)*width;
        for (int j=0;j<12;j++) {
            int col=0xFF000000 | (int)(233+22*j/11.0)<<16 | (int)(149+77*j/11.0)<<8 | 0xA1;
            g.rect(a+edge*j/12,y-1.5,edge/12,3,col);
        }
        for (int i=0;i<=14;i++) {
            boolean end=i==0 || i==14;
            if (!end && !notches) continue;
            double xx=a+width*i/14;
            g.centered(GEM,xx,y,end?10:6,end?10:6,end||xx<=a+edge?0xFFF7D098:0xCCA8676C);
        }
        g.glow(a+edge,y,17,0xF27571,.78,1);
        g.centered(GEM,a+edge,y,10,10,0xFFFFEFC9);
    }
}
