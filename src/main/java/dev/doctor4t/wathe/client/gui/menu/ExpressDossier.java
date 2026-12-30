package dev.doctor4t.wathe.client.gui.menu;

import static dev.doctor4t.wathe.client.gui.menu.ExpressDraw.*;
import static dev.doctor4t.wathe.client.gui.menu.ExpressSprite.*;
import static dev.doctor4t.wathe.client.gui.menu.ExpressScene.text;
import static java.lang.Math.*;

/** 传唤状和两张卷宗。纸张只含底纹，当前语言和真实目的地在本帧叠印。 */
final class ExpressDossier {
    private ExpressDossier() {}
    private static final double[] TORN=new double[48];

    static {
        Seed random=new Seed(277);
        for (int i=0;i<TORN.length;i++) {
            double x=-490+980*i/47.;
            TORN[i]=127-x*.327+13*sin(x*.021)*cos(x*.048)+random.next()*16-8;
        }
    }

    private static double seam(double x) {
        double f=clamp((x+490)*47/980,0,46.9999);
        int i=(int)f;
        return mix(TORN[i],TORN[i+1],f-i);
    }

    /** 纸上蝶印和蝴蝶起飞共用此姿态，不能用两个分别估算的屏幕坐标。 */
    record Paper(double x,double y,double scale,double angle) {
        double sealX() { return x-sin(angle)*142*scale; }
        double sealY() { return y+cos(angle)*142*scale; }
    }

    static Paper paper(double width,double p,boolean still) {
        double q=still?1:out(p,0,.263);
        return new Paper(width*.5,429+230*(1-q),min(width/1080,1000./883)*(.82+.18*q),
                still?0:-.045-.24*(1-q)+.027*p);
    }

    private static void piece(ExpressDraw g,ExpressSprite s,int side) {
        // 火漆与信纸用同一条世界坐标撕痕。在火漆本地坐标中迭代两次，抵消落印角度。
        double half=s.h*.5;
        int n=s==WAX?18:48;
        double lastX=0,lastY=0;
        for (int i=0;i<=n;i++) {
            double x=s.x+s.w*i/n,y=seam(x);
            if (s==WAX) {
                double c=cos(-.122),r=sin(-.122);
                y-=142;
                for (int j=0;j<3;j++) y=(seam(x*c-r*y)-142-r*x)/c;
            }
            y=clamp(y,-half,half);
            if (i>0) {
                if (side<0) g.strip(s,lastX,x,-half,-half,lastY,y,-1);
                else g.strip(s,lastX,x,lastY,y,half,half,-1);
                if (s==LETTER && abs(y)<half && abs(lastY)<half) {
                    g.line(lastX,lastY,x,y,5,0xFFFFF4D2);
                    g.line(lastX,lastY,x,y,1.94,0xFFA1002C);
                }
            }
            lastX=x;
            lastY=y;
        }
    }

    static void summons(ExpressDraw g,double width,double p,String dest,double opacity) {
        Paper at=paper(width,p,g.still);
        double stamp=g.still?1:out(p,.223,.315),tear=g.still?0:pow(smooth(p,.754,1),1.43);
        double hit=g.still?0:sin(PI*unit(p,.315,.378));
        double a=g.still?opacity:smooth(p,.015,.138)*(1-smooth(p,.886,1));
        if (a<.001) return;
        g.push().move(at.x,at.y+hit*at.scale*4).scale(at.scale).turn(at.angle).fade(a);
        if (tear<.15) {
            g.push().turn(.103).fade(.75*(1-tear/.15));
            g.rect(-439,-230,866,490,0xB0130C12);
            g.rect(-430,-236,858,478,0xFF946049);
            g.rect(-422,-228,842,462,0xFF55172B);
            g.pop();
            g.rect(-422,-234,860,493,rgba(0x130719,.64*(1-tear/.15)));
        }
        for (int side=tear>0?1:-1;side>=-1;side-=2) {
            g.push().move(side*133*tear,side*715*tear).turn(tear*(side<0?.32:-.24));
            if (tear==0) g.part(LETTER);
            else piece(g,LETTER,side);
            if (side<0) {
                g.label(text("trial.title","审 判 传 唤 状","SUMMONS"),0,-97,548,
                        ExpressScene.chinese()?63:70,0xFF391724,true,true);
                String display=dest.isBlank()?text("trial.island","魔女岛","Witch Island"):dest;
                g.label(display,0,-.8,555,32,0xFF9A1231,true,true);
                g.label(text("trial.call","第十三盏烛火亮起前，请入席。","Take your seat before the last candle is lit."),
                        0,55,643,24,0xFF5C2B2C,true,false);
            }
            if (stamp>0) {
                g.push().move(0,142).turn(-.122).scale(1+.44*pow(1-stamp,2)).fade(stamp*2);
                if (tear==0) g.part(WAX);
                else piece(g,WAX,side);
                g.pop();
            }
            g.pop();
        }
        if (tear==0 && stamp>0) {
            double b=unit(p,.28,.488);
            if (b<1 && !g.still) for (int j=0;j<24;j++) {
                double f=j*2.399,r=68+out(b,0,1)*(31+28*sin(j*16));
                g.dot(cos(f)*r,142+sin(f)*r,(1-b)*(1.85+j%6*.62),0xFF9F1532);
            }
            g.glow(0,142,92,0xFF3547,.14+.14*hit,1);
        }
        g.pop();
    }

    // 原型中的同一对穿线孔既是纸面纹样，也是红线的几何锚点。
    record Card(double x,double y,double tilt,double scale,double px,double py,double alpha) {}

    static Card card(double w,double q,boolean right,boolean still,boolean narrow) {
        double width=narrow?min(.825*w,1032):min(.407*w,851);
        double in=still?1:out(q,right?.275:.052,right?.406:.213);
        double leave=still?0:pow(unit(q,right?.827:.802,right?.99:.974),1.91);
        double side=right?1:-1;
        double x=w*.5+side*((narrow?.032*w:width*.538)+(1-in)*width*.8+leave*width*.25);
        double y=(narrow?(right?461:230):(right?424:306))+(in-1)*104+leave*637;
        double tilt=side*(still?.018:.059+(1-in)*.175+leave*.49+.009*sin(q*7+(right?1:0)));
        double dx=-side*width*.457,dy=-width*.04;
        return new Card(x,y,tilt,width/660,x+cos(tilt)*dx-sin(tilt)*dy,
                y+sin(tilt)*dx+cos(tilt)*dy,(1-leave)*min(1,in*1.64));
    }

    static void clue(ExpressDraw g,Card pose,boolean right,double q,ExpressClues clues) {
        if (pose.alpha<.001) return;
        g.push().move(pose.x,pose.y).scale(pose.scale).turn(pose.tilt).fade(pose.alpha);
        g.glow(0,10,388,0x090310,.81,.24);
        g.part(right?EVIDENCE:TESTIMONY);
        String tag=right?text("trial.proof","物 证","EVIDENCE"):text("trial.witness","证 词","TESTIMONY");
        boolean cn=ExpressScene.chinese();
        g.label(tag,right?-220:-256,0,97,cn?27:18,0xFFFFF1D1,true,true);
        double x=right?84:45;
        double width=cn?436:422;
        // 等卡片有可见内容再取签。文字、测宽与圈注使用同一次翻译，保留资源包和 Modern UI 字体支持。
        ExpressClues.Line line=clues.line(right);
        String words=text(line.key(),line.zh(),line.en());
        g.label(words,x,-1,width,30,right?0xFF65132A:0xFF391724,true,true);
        double mark=g.still?1:out(q,right?.62:.706,right?.746:.805);
        if (mark>0) {
            double a=x-width*(right?.43:.16),b=x+width*(right?.45:.27);
            g.line(a,27,mix(a,b,mark),26,3.94,0xFFAD1034);
            if (mark>.7) g.line(mix(b,a,.06),30,mix(b,a,.61),32,1.85,0xC99A1733);
            if (!right) {
                double rx=min(width,MenuFonts.width(words,15,true,true)*2)*.5+13;
                double prevX=0,prevY=0;
                for (int i=0;i<=44;i++) {
                    double t=-PI/3+TAU*1.1*mark*i/44;
                    double nx=x+rx*cos(t),ny=38*sin(t)-.014*rx*cos(t);
                    if (i>0) g.line(prevX,prevY,nx,ny,2.56,0xFF961332);
                    prevX=nx; prevY=ny;
                }
            }
        }
        g.pop();
    }

    static void thread(ExpressDraw g,Card left,Card right,double q,double time,double w,double wingX,double wingY) {
        if ((q<.235&&!g.still) || q>.956) return;
        double t=g.still?1:ease(q,.235,.375),lock=g.still?1:ease(q,.424,.563);
        double snap=g.still?0:smooth(q,.789,.948);
        double dx=t*(mix(wingX,right.px,lock)-left.px),dy=t*(mix(wingY,right.py,lock)-left.py);
        double slack=g.still?.047:(.08+.023*sin(q*10))*(1-smooth(q,.58,.78));
        g.push().fade(1-snap);
        // 先牵线再收紧，最后从中间断开。用两根独立折线，让断口朝不同方向抛落。
        int n=g.low?18:42;
        for (int i=0;i<2;i++) {
            double lastX=0,lastY=0;
            for (int j=0;j<=n;j++) {
                double l=i==0?.5*j/n:1-.5*j/n;
                double a=sin(PI*l),swing=snap*(i==0?-1:1)*185*a;
                double x=left.px+dx*l+t*a*min(w,1000)*.013*cos(time+l*5)*(1-smooth(q,.435,.714))+swing;
                double y=left.py+dy*l+t*a*min(w,1000)*slack+snap*a*(340+102*sin(l*16));
                if (j>0) {
                    g.line(lastX,lastY,x,y,5.2,0xFF240914);
                    g.line(lastX,lastY,x,y,3.6,0xFFB50F29);
                    g.line(lastX,lastY,x,y,.93,0xFFFF7172);
                }
                lastX=x; lastY=y;
            }
        }
        g.pop();
        if (snap>0 && snap<1) {
            double x=.5*(left.px+right.px),y=.5*(left.py+right.py);
            g.flare(x,y,42,0xFF4A62,1-snap);
            for (int i=0;i<22;i++) {
                double a=i*2.399,d=(127+i*3.5)*snap;
                g.line(x+cos(a)*d*.88,y+sin(a)*d*.88,x+cos(a)*d,y+sin(a)*d,1.7-snap,0xFFFF8492);
            }
        }
    }
}
