package dev.doctor4t.wathe.client.gui.menu;

import dev.doctor4t.wathe.mixin.client.menu.MenuScreenAccess;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerServerListWidget;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.screen.world.WorldListWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.List;

import static dev.doctor4t.wathe.client.gui.menu.ExpressDraw.*;
import static dev.doctor4t.wathe.client.gui.menu.ExpressSprite.GEM;
import static java.lang.Math.*;

/**
 * 传唤名册与记忆卷宗。只布置已存在的原版控件，并给真实条目加装饰，不重建或模拟服务器数据。
 * 标题、单人搜索、列表和按钮均以 GUI 尺寸排布。进入另一页时还原，避免污染模组复用的父页。
 */
final class ExpressArchive {
    private static final List<String> MULTI=List.of("selectServer.select","selectServer.direct","selectServer.add");
    private static final List<String> SOLO=List.of("selectWorld.select","selectWorld.create");
    private static final List<String> EDIT_MULTI=List.of("selectServer.edit","selectServer.delete","selectServer.refresh","gui.back");
    private static final List<String> EDIT_SOLO=List.of("selectWorld.edit","selectWorld.delete","selectWorld.recreate","gui.back");
    private static final double[] PIN_X={.214,.214},PIN_Y={.565,.645};
    private static double lastTop=.19;
    private final Screen screen;
    final EntryListWidget<?> list;
    final TextFieldWidget search;
    private final boolean solo;
    private final MenuTitleLayout.Slot originalList, originalSearch;
    private final int panelWidth, rowWidth, gap, buttonHeight, searchHeight;
    private int top,bottom,buttonTop;
    private Object lastChosen;
    private Point from,previous;
    private double glideAt,glideTime;
    private boolean first=true;
    private boolean fitted;
    private double fitAt;
    private int startTop,startBottom;

    record Point(double x,double y,double radius,double alpha) {}

    static ExpressArchive create(Screen screen) {
        if (screen instanceof SelectWorldScreen s) {
            var data=(MenuScreenAccess.Worlds)s;
            if (data.wathe$worlds()!=null && data.wathe$search()!=null)
                return new ExpressArchive(screen,data.wathe$worlds(),data.wathe$search());
        } else if (screen instanceof MultiplayerScreen s) {
            var list=((MenuScreenAccess.Multiplayer)s).wathe$servers();
            if (list!=null) return new ExpressArchive(screen,list,null);
        }
        return null;
    }

    private static MenuTitleLayout.Slot capture(ClickableWidget widget) {
        return new MenuTitleLayout.Slot(widget.getX(),widget.getY(),widget.getWidth(),widget.getHeight());
    }

    private static void restore(ClickableWidget widget,MenuTitleLayout.Slot box) {
        widget.setDimensions(box.width(),box.height());
        widget.setPosition(box.x(),box.y());
    }

    private ExpressArchive(Screen screen,EntryListWidget<?> list,TextFieldWidget search) {
        this.screen=screen;
        this.list=list;
        this.search=search;
        solo=search!=null;
        originalList=capture(list);
        originalSearch=solo?capture(search):null;
        int h=screen.height;
        panelWidth=width(screen.width,h);
        // 原版行的左上角要容纳 32×32 图标和操作热区。额外左栏给蝶印，右栏留出滚动条。
        rowWidth=panelWidth-26;
        gap=clamp(round(h*.0113F),3,7);
        buttonHeight=clamp(round(h*.058F),16,25);
        searchHeight=clamp(round(h*.054F),15,22);
        top=round(h*.19F);
        bottom=h-round(h*.1114F)-buttonHeight*2-gap-max(5,round(h*.0256F));
        if (bottom-top<116) {
            top=max(36,min(top,bottom-116));
            bottom=max(bottom,top+105);
        }
        startTop=top;startBottom=bottom;
        buttonTop=bottom+max(5,round(h*.0256F));
        layout();
    }

    static int width(int w,int h) {
        // 两侧留给 No Chat Reports 的按钮和原生滚动条。小窗口仍允许显示原版服务器状态列。
        return min(max(212,w-64),clamp(round(h*.91F),272,458));
    }

    static double panelWidth(ExpressDraw g) { return width((int)g.width,(int)g.height); }
    int widthFor(EntryListWidget<?> current,int fallback) { return current==list?rowWidth:fallback; }
    int buttonTop() { return buttonTop; }

    void layout() {
        // 单人目录扫描是异步的。只在本次初始化确认条数后调整一次，不让搜索输入、滚动和在线数变动牵动版面。
        if (!fitted && (!solo || ((MenuScreenAccess.WorldList)list).wathe$levels().isDone())) {
            boolean ready=!solo || list.children().isEmpty() || list.children().getFirst() instanceof WorldListWidget.WorldEntry;
            if (ready) {
                fitted=true;
                int count=list.children().size();
                if (count<=(solo?2:3)) {
                    int need=solo?max(2,count)*36+searchHeight+34:max(2,count)*36+23;
                    int spare=max(0,bottom-top-max(need,round(screen.height*.38F)));
                    startTop=top+spare/2;
                    startBottom=bottom-spare/2;
                }
                fitAt=ExpressMotion.time()-(first || ExpressMotion.panel()<.05?.28:0);
            }
        }
        double fit=MenuTheme.reducedMotion()?1:silk(ExpressMotion.time()-fitAt,0,.28);
        int baseTop=round(screen.height*.19F);
        int baseBottom=screen.height-round(screen.height*.1114F)-buttonHeight*2-gap-max(5,round(screen.height*.0256F));
        if (fitted && baseBottom-baseTop>=116) {
            top=(int)round(mix(baseTop,startTop,fit));
            bottom=(int)round(mix(baseBottom,startBottom,fit));
        }
        buttonTop=bottom+max(5,round(screen.height*.0256F));
        lastTop=(double)top/screen.height;
        int y=top+2+(solo?searchHeight+gap:0);
        int height=max(36,bottom-y-2);
        // 原版用 4 像素上边距加等高行。正好只有几像素能留给下一张普通卡片时，收进整行，
        // 余量对分到上下，避免静止的名册露出半行名字。局域网扫描可以单行紧凑显示，单独保留。
        int stride=((MenuPackMotion.Rows)list).wathe$menuRowHeight()+4;
        int whole=(height-4)/stride,spare=(height-4)%stride;
        boolean scan=whole<list.children().size() && list.children().get(whole) instanceof MultiplayerServerListWidget.ScanningEntry;
        if (whole>0 && list.children().size()>whole && (!scan || spare<11)) {
            y+=spare/2;
            height-=spare;
        }
        if (first || list.getY()!=y || list.getHeight()!=height) list.position(screen.width,height,y);
        if (solo) {
            search.setDimensions(rowWidth-10,searchHeight);
            search.setPosition((screen.width-rowWidth)/2+11,top+5);
        }
        first=false;
    }

    void close() {
        restore(list,originalList);
        if (solo) restore(search,originalSearch);
    }

    MenuTitleLayout.Slot actionSlot(ClickableWidget widget) {
        String key=MenuTheme.translationKey(widget);
        if ("gui.cancel".equals(key)) key="gui.back";
        if ("selectWorld.deleteButton".equals(key)) key="selectWorld.delete";
        List<String> upper=solo?SOLO:MULTI,lower=solo?EDIT_SOLO:EDIT_MULTI;
        boolean second=lower.contains(key);
        List<String> row=second?lower:upper;
        int col=row.indexOf(key);
        int left=(screen.width-panelWidth)/2;
        if (col<0) {
            // 已知右侧辅助按钮随操作栏留出间隙。第三方按钮内部的点击处理、图标及 tooltip 保持原样。
            if (!solo && widget.getWidth()<=22 && widget.getX()>=screen.width/2+150
                    && widget.getY()>=screen.height-58 && widget.getY()<screen.height-5) {
                int y=buttonTop+(widget.getY()>=screen.height-34?buttonHeight+gap:0);
                return new MenuTitleLayout.Slot(left+panelWidth+gap,y,buttonHeight,buttonHeight);
            }
            return null;
        }
        int span=panelWidth+gap;
        int a=span*col/row.size(),b=span*(col+1)/row.size()-gap;
        return new MenuTitleLayout.Slot(left+a,buttonTop+(second?buttonHeight+gap:0),b-a,buttonHeight);
    }

    static void measure(Screen screen,List<ClickableWidget> buttons) {
        // 记录标题页两只真实按钮端点，不保留 ButtonWidget 引用。反向时仍回到原来那一行。
        for (var button:buttons) {
            String key=MenuTheme.translationKey(button);
            int i="menu.multiplayer".equals(key)?0:"menu.singleplayer".equals(key)?1:-1;
            if (i<0) continue;
            PIN_X[i]=(button.getWidth()*.5-button.getHeight()*.28)/screen.height;
            PIN_Y[i]=(button.getY()+button.getHeight()*.5)/screen.height;
        }
    }

    static void ribbon(ExpressDraw g) {
        double u=ExpressMotion.thread();
        if (g.still || !ExpressMotion.turning() || u<=0 || u>=1) return;
        int pin=ExpressMotion.solo()?1:0;
        double h=g.height,cx=g.width*.5,dx=h*PIN_X[pin],y=h*PIN_Y[pin];
        double end=panelWidth(g)*.5-2/g.density,top=h*lastTop;
        double s=h/900,trail=ExpressMotion.returning()?1:-1;
        g.push().fade(.76*min(1,sin(PI*u)*2));
        for (int d=-1;d<=1;d+=2) {
            double px=cx+d*bend(dx,dx*1.46,-.18*dx,end,u),py=bend(y,y-h*.12,top-h*.27,top,u);
            g.flare(px,py,9*s,0xFF8C65,1);
            for (int j=1;j<=32;j++) {
                double k=j/32.,p=clamp(u+trail*k*.274,0,1);
                double x=cx+d*bend(dx,dx*1.46,-.18*dx,end,p),yy=bend(y,y-h*.12,top-h*.27,top,p);
                g.line(px,py,x,yy,1.24*s,rgba(0xFFC895,1-k));
                if (j%5==1) g.star(x+3*s*sin(j),yy+4*s*cos(j),2.7*s,rgba(0xFFF6BC,1-k));
                px=x;py=yy;
            }
        }
        g.pop();
    }

    void heading(DrawContext ctx) {
        ExpressDraw g=new ExpressDraw(ctx,screen.width,screen.height);
        double k=ExpressMotion.header(),h=g.height;
        if (k<.004) return;
        double y=top-clamp(h*.081,20,40);
        double size=clamp(min(h*.0456,g.width*.049),10.4,21);
        String title=Text.translatable(solo?"menu.singleplayer":"menu.multiplayer").getString();
        double titleSpan=min(g.width*.48,MenuFonts.width(title,(float)size,false,false)+size*.78);
        g.push().move(g.width*.5,y+(g.still?0:h*.0144*(1-k))).fade(k);
        g.glow(0,3,size*7,0x16091D,.91,.25);
        g.label(title,0,0,titleSpan,size,0xFFFFF1DE,false,false);
        double bandSize=clamp(size*.345,4.25,8.6),by=size*1.01;
        // 小字对应网页保留的英文装饰题签。可由资源包独立改写，不以艺术字替代游戏字体。
        String band=solo?ExpressScene.text("archive.worlds","M E M O R Y   A R C H I V E","M E M O R Y   A R C H I V E"):
                ExpressScene.text("archive.servers","B O O K   O F   S U M M O N S","B O O K   O F   S U M M O N S");
        double span=min(g.width*.36,MenuFonts.width(band,(float)bandSize,false,false));
        g.label(band,0,by,span,bandSize,0xFFECC198,false,false);
        for (int sign=-1;sign<=1;sign+=2) {
            g.push().scale(sign,1);
            double x=titleSpan*.5+size*.35;
            g.centered(GEM,span*.5+size*.46,by,size*.36,size*.36,0xFFBE805B);
            g.centered(GEM,span*.5+size*.46,by,size*.21,size*.21,0xFF321623);
            g.centered(GEM,span*.5+size*.46,by,size*.11,size*.11,0xFFFFDA9D);
            g.move(x,0).scale(min(size/32,(g.width*.455-x)/127));
            flourish(g);
            g.pop();
        }
        g.pop();
    }

    private static void flourish(ExpressDraw g) {
        g.centered(GEM,0,0,18,24,0xFFDFAC7A);
        g.centered(GEM,0,0,15,20,0xFF231124);
        g.centered(GEM,0,0,10,15,0xFFFFE0A5);
        g.line(8,0,123,0,.8,0xBADDAC7B);
        for (int side=-1;side<=1;side+=2) {
            double x=5,y=0;
            for (int j=1;j<=26;j++) {
                double p=j/26.,xx=5+p*86,yy=side*sin(p*PI)*(.5+.5*cos(PI*(p-.12)))*17;
                g.line(x,y,xx,yy,.8,0xFFEDBF8D);
                g.line(x,y*.67,xx,yy*.67,.7,0xCFFFDA95);
                x=xx;y=yy;
            }
        }
        g.centered(GEM,91,0,13,5,0xFFF6C989);
        g.star(108,0,3,0xFFFFECB2);
    }

    void panel(DrawContext ctx) {
        ExpressDraw g=new ExpressDraw(ctx,screen.width,screen.height);
        double p=ExpressMotion.panel();
        if (p<.004) return;
        // 名册收起时提前给行内容留出整幅宽度，避免卡片暂时突出金边。展开仍沿用原型曲线。
        double edge=ExpressMotion.returning()?silk(p,0,.55):p;
        double k=g.still?1:1-.88*pow(1-edge,2.65);
        double w=panelWidth*k,h=bottom-top,cx=screen.width*.5;
        double y=top+(g.still?0:screen.height*.0171*(1-p));
        MenuCanvas.surface(ctx,(float)(cx-w*.5),(float)y,(float)w,(float)h,MenuCanvas.ARCHIVE,
                0,0,(float)p);
        g.push().fade(p);
        for (int i=0;i<4;i++) {
            int a=i%2==0?1:-1,b=i<2?1:-1;
            g.push().move(cx-a*w*.5,y+(b<0?h:0)).scale(a,b).scale(clamp(screen.height/860.,.25, .64));
            g.quad(0,0,0,33,4,8,35,0,0xDEFFDB9E);
            g.quad(1,1,1,20,3,5,23,1,0xFD321820);
            g.star(3,3,3,0xFFFFD89C);
            g.pop();
        }
        if (solo && p>.32) {
            double sx=search.getX()-6,sy=search.getY()+search.getHeight()*.5;
            g.push().move(sx,sy).scale(.87);
            g.arc(2.5,0,TAU,.54,0xFFFFD69D);
            g.line(1.7,1.7,4,4,.6,0xFFFFD69D);
            g.pop();
        }
        int count=list.children().size();
        int used=count*(((MenuPackMotion.Rows)list).wathe$menuRowHeight()+4);
        int room=list.getHeight()-used;
        if (room>=17 && count<=(solo?2:3)) {
            double cy=list.getY()+used+room*.59;
            if (count==0 || !solo && count==1) {
                String empty=!solo?ExpressScene.text("archive.noServer","尚未添加服务器","No saved servers"):
                        search.getText().isBlank()?ExpressScene.text("archive.none","未找到存档","No worlds found"):
                        ExpressScene.text("archive.noMatch","没有匹配的存档","No matching worlds");
                g.label(empty,cx,cy,panelWidth*.72,clamp(g.height*.024,7,10),0xEAEAC6B1,false,false);
            } else {
                g.push().move(cx,cy).fade(.62);
                ExpressScene.ornaments(g,0,11,55,.42);
                for (int d=-1;d<=1;d+=2) {
                    if (solo) {
                        g.line(0,-2.7,4*d,-3.7,.6,0xFFFFD9A4);
                        g.line(0,3.1,4*d,2.3,.6,0xFFFFD9A4);
                        g.line(4*d,-3.7,4*d,2.3,.6,0xFFFFD9A4);
                        g.line(0,-2.7,0,3,.41,0xFFFFD9A4);
                    } else {
                        g.arc(4,0,TAU,.32,0xFFFFD9A4);
                        g.line(0,0,d*2.9,-d*2.9,.8,0xFFFFD9A4);
                    }
                }
                g.pop();
            }
        }
        g.pop();
        // 下一次原版调用会启用列表剪裁。先提交装订角和搜索图案，它们位于滚动视口外。
        ctx.draw();
    }

    boolean scan(DrawContext ctx,int index,int y,int height) {
        if (!(list.children().get(index) instanceof MultiplayerServerListWidget.ScanningEntry)) return false;
        // 仅替换局域网扫描占位的两行文字。扫描线程、在线主机行、读屏与选中均由原版处理。
        int upper=max(y,list.getY()),lower=min(y+height,list.getBottom());
        if (lower-upper<10) return true;
        var g=new ExpressDraw(ctx,screen.width,screen.height);
        double cy=(upper+lower)*.5;
        String label=Text.translatable("lanServer.scanning").getString();
        double size=clamp(screen.height*.0185,5.6,8.1);
        double span=min(rowWidth*.75,MenuFonts.width(label,(float)size,false,false));
        double cx=screen.width*.5+size*.73;
        g.push().move(cx,cy).fade(opacity(index));
        g.label(label,0,0,span,size,0xFFEBC9AB,false,false);
        g.move(-span*.5-size,0);
        double angle=g.still?.32:ExpressMotion.time()*3.38;
        g.arc(size*.39,angle,angle+4.5,.56,0xEAF3B67F);
        g.star(cos(angle)*size*.39,sin(angle)*size*.39,.93,0xFFFFE3A9);
        g.pop();
        return true;
    }

    double opacity(int i) {
        int stride=((MenuPackMotion.Rows)list).wathe$menuRowHeight()+4;
        int firstVisible=(int)floor(list.getScrollAmount()/stride);
        double p=ExpressMotion.row(i-firstVisible,i>=0 && i<list.children().size() && list.children().get(i)==list.getSelectedOrNull());
        // 合拢时让条目先隐去，防止金边经过尚在显示的图标。展开时不改变原来的错峰间隔。
        return p*silk(ExpressMotion.panel(),.41,.73);
    }

    /** 装饰层只观察条目的最终显示位置。移动、悬停和命中由同一个 MenuListMixin 管理。 */
    private Point position() {
        if (!(list instanceof MenuPackMotion.Rows rows) || list.getSelectedOrNull()==null) return null;
        int i=list.children().indexOf(list.getSelectedOrNull());
        if (i<0) return null;
        double r=rows.wathe$menuRowHeight()*.207;
        double y=rows.wathe$menuRowY(i)+rows.wathe$menuRowHeight()*.5;
        double alpha=silk(y-list.getY(),-r,r)*silk(list.getBottom()-y,-r,r)*opacity(i);
        return new Point(list.getRowLeft()-4.35,clamp(y,list.getY()+r,list.getBottom()-r),r,alpha);
    }

    static Point landing(ExpressDraw g) {
        ExpressArchive a=MenuTheme.archive();
        Point point=a==null?null:a.position();
        if (point!=null) return point;
        return new Point(g.width*.5,a==null?g.height*.27:a.top,4,0);
    }

    static void pointer(ExpressDraw g,double t,double x,double y,double r,double alpha,double sway) {
        if (alpha<.001) return;
        g.push().fade(alpha);
        g.glow(x,y,2.37*r,0xF2564D,.63,1);
        g.flare(x,y,r*.39,0xFFA05F,.88);
        ExpressWings.insect(g,x,y,r,g.still?2.44:t*4.69,.48+sway,0,g.still?.98:.57,.97,false);
        g.pop();
    }

    void mark(ExpressDraw g) {
        Point next=position();
        if (next==null) { previous=from=null;lastChosen=null;return; }
        double time=ExpressMotion.time();
        Object identity=MenuTheme.menuRowIdentity(list.getSelectedOrNull());
        if (identity!=lastChosen) {
            if (!g.still && previous!=null && !ExpressReturn.landing(screen)) {
                from=previous;
                glideAt=time;
                glideTime=clamp(.207+abs(next.y-from.y)*g.density*.00041,.22,.32);
                ExpressJourney.cue("tick");
            } else from=null;
            lastChosen=identity;
        }
        double bank=0;
        Point visible=next;
        if (from!=null && !g.still && time-glideAt<glideTime) {
            // 选择另一行时绕开图标，从上一帧的实际位置接续，连按方向键不会从旧目标重新起飞。
            double u=silk(time-glideAt,0,glideTime),k=sin(PI*u);
            double x=mix(from.x,next.x,u)-next.radius*1.10*k;
            visible=new Point(x,mix(from.y,next.y,u),next.radius*(1+.13*k),mix(from.alpha,next.alpha,u));
            bank=.36*k*signum(next.y-from.y);
            for (int j=1;j<=11;j++) {
                double p=silk(time-glideAt-j*.009,0,glideTime);
                g.dot(mix(from.x,next.x,p)-next.radius*1.1*sin(PI*p)+sin(j)*.8,
                        mix(from.y,next.y,p)+cos(j)*1.3,.53,rgba(0xFFC083,.87*(1-j/12.)));
            }
        }
        previous=visible;
        if (!ExpressReturn.landing(screen) || g.still)
            pointer(g,time,visible.x,visible.y,visible.radius,visible.alpha,bank);
    }
}
