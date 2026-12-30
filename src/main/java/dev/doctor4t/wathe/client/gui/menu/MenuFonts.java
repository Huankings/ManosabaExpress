package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.MinecraftClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * 菜单正文与按钮交给客户端当前的 TextRenderer。Modern UI 可以按玩家设置替换字体，关闭模组时
 * 仍由原版和资源包决定可见字形。艺术字标在 ExpressScene 中逐字绘制，不经过这里。
 */
final class MenuFonts {
    private static final Pattern CLUSTER=Pattern.compile("\\X");
    private static final LinkedHashMap<String,String[]> PIECES=new LinkedHashMap<>(48,.75F,true);
    private static final boolean MODERN=FabricLoader.getInstance().isModLoaded("modernui");

    private MenuFonts() {}

    static boolean canStyle(Text text) {
        // 带物品字形、独立字体、键位冲突颜色的按钮沿用自己的 drawMessage 及滚动逻辑。
        return text.visit((style, part) -> {
            if (style.getColor()!=null || !Style.DEFAULT_FONT_ID.equals(style.getFont())
                    || style.isObfuscated() || style.isStrikethrough() || style.isUnderlined()) {
                return Optional.of(Boolean.FALSE);
            }
            return Optional.empty();
        },Style.EMPTY).orElse(Boolean.TRUE);
    }

    private static float scale(TextRenderer font,float size) {
        // GUI 中可见字面约占行高的 9/10。只等比缩放，永不通过横向拉伸模拟悬停字距。
        float factor=size / Math.max(1,font.fontHeight-.65F);
        if (!MODERN && size>=5.4F && size<10) {
            // 原版汉字图集使用点采样。小窗口的标签尽量保留 16 个物理像素，减轻横竖笔画被抽掉的问题。
            // 宽度仍受当前控件限制，国际化长标签继续走原版滚动路径。
            double density=MinecraftClient.getInstance().getWindow().getScaleFactor();
            factor=Math.max(factor,Math.min(factor*1.32F,(float)(2/density)));
        }
        return factor;
    }

    /** 无论整行或逐簇显影，都从同一个局部中心计算实际文字位置。 */
    private static void draw(DrawContext ctx,TextRenderer font,Text text,float cx,float cy,float width,float size,int color) {
        if ((color>>>24)<4 || width<=0 || size<=0) return;
        float pixels=font.getWidth(text);
        if (pixels<=0) return;
        float factor=Math.min(scale(font,size),width/pixels);
        var m=ctx.getMatrices();
        m.push();
        try {
            m.translate(cx,cy,0);
            m.scale(factor,factor,1);
            m.translate(-pixels*.5F,-font.fontHeight*.5F,0);
            ctx.drawText(font,text,0,0,color,false);
        } finally {
            m.pop();
        }
    }

    static boolean center(DrawContext ctx,Text text,float center,float top,float width,float size,
                          boolean serif,boolean strong,int color) {
        if (text.getString().isBlank() || (color>>>24)<4 || width<=0) return true;
        var font=MinecraftClient.getInstance().textRenderer;
        if (font==null) return false;
        // 中间参数保留各个旧主题调用点的尺寸约定，不强制指定字体、加粗或清掉分段样式。
        draw(ctx,font,text,center,top+size*.62F,width,size,color);
        return true;
    }

    static boolean center(DrawContext ctx,String value,float center,float top,float width,float size,
                          boolean serif,boolean strong,int color,float reveal) {
        if (reveal<=0 || value.isBlank() || width<=0 || (color>>>24)<4) return true;
        var font=MinecraftClient.getInstance().textRenderer;
        if (font==null) return false;
        float visible=Math.min(width,font.getWidth(value)*scale(font,size));
        if (reveal<1) {
            // 只在顶层加载状态使用屏幕裁剪。保持整行排版不变，组合字符和右到左文本交给原字体引擎塑形。
            int left=(int)Math.floor(center-visible*.5F);
            ctx.enableScissor(left,(int)Math.floor(top-size*.5F),
                    (int)Math.ceil(left+visible*reveal),(int)Math.ceil(top+size*1.7F));
        }
        try {
            draw(ctx,font,Text.literal(value),center,top+size*.62F,width,size,color);
        } finally {
            if (reveal<1) ctx.disableScissor();
        }
        return true;
    }

    /** 随纸面或星盘转动的文字不再生成整行动态纹理。局部原点由 ExpressDraw 放到实际版心。 */
    static void inscription(DrawContext ctx,String value,float width,float size,boolean serif,boolean bold,int tint) {
        var client=MinecraftClient.getInstance();
        if (!client.isFinishedLoading() || client.textRenderer==null || value.isBlank() || (tint>>>24)<4) return;
        if (value.codePointCount(0,value.length())>64) value=value.substring(0,value.offsetByCodePoints(0,63))+"…";
        draw(ctx,client.textRenderer,Text.literal(value),0,0,width,size,tint);
    }

    private static String[] split(String value) {
        String[] existing=PIECES.get(value);
        if (existing!=null) return existing;
        // 缓存只保存 Unicode 字形簇，宽度和字库逐帧取当前 TextRenderer。字体或语言热切换后没有过期像素。
        var runs=new ArrayList<String>();
        var matcher=CLUSTER.matcher(value);
        while (matcher.find()) runs.add(matcher.group());
        String[] pieces=runs.toArray(String[]::new);
        if (PIECES.size()>=96) PIECES.pollFirstEntry();
        PIECES.put(value,pieces);
        return pieces;
    }

    static boolean buttonLabel(DrawContext ctx,Text text,float center,float top,float width,float size,float highlight,int tint) {
        String label=text.getString();
        if (label.isBlank() || (tint>>>24)<4) return true;
        var font=MinecraftClient.getInstance().textRenderer;
        if (font==null || label.length()>100 || width<=0) return false;
        float cy=top+size*.645F;
        float natural=font.getWidth(text);
        if (natural<=0) return true;
        float factor=Math.min(scale(font,size),width/natural);
        // 窄列的超长值仍用原控件的裁剪和滚动。带样式、需要连写和重排的语言整行交给游戏。
        if (factor<scale(font,size)*.76F) return false;
        boolean simple=text.getSiblings().isEmpty() && text.getStyle().isEmpty() && !font.isRightToLeft()
                && label.codePoints().allMatch(cp -> cp<128 || cp>=0x2E80 && cp<=0x9FFF || cp>=0xFF00 && cp<=0xFFEF || cp==0x2026);
        if (!simple || label.length()>32 || !canStyle(text)) {
            draw(ctx,font,text,center,cy,width,size,tint);
            return true;
        }
        String[] letters=split(label);
        int gaps=letters.length-1;
        float free=width-natural*factor;
        float step=gaps<=0?0:Math.min(Math.max(0,free/gaps),size*(MenuTheme.expressControls()?
                .14F+.07F*highlight:.04F+.10F*highlight));
        if (step<.01F) {
            draw(ctx,font,text,center,cy,width,size,tint);
            return true;
        }
        // 原版与 Modern UI 的逐字宽度可能分别向上取整。按整行实测结果校正起点，保持每个字宽高不变。
        float total=0;
        for (String part:letters) total+=font.getWidth(part);
        float ratio=natural/Math.max(1,total);
        var m=ctx.getMatrices();
        m.push();
        try {
            m.translate(center-(natural*factor+gaps*step)*.5F,cy,0);
            m.scale(factor,factor,1);
            m.translate(0,-font.fontHeight*.5F,0);
            for (String part:letters) {
                ctx.drawText(font,part,0,0,tint,false);
                m.translate(font.getWidth(part)*ratio+step/factor,0,0);
            }
        } finally {
            m.pop();
        }
        return true;
    }

    static float width(String value,float size,boolean serif,boolean strong) {
        var font=MinecraftClient.getInstance().textRenderer;
        return font==null || value.isBlank()?size*.34F:font.getWidth(value)*scale(font,size);
    }

    static void clear() { PIECES.clear(); }
}
