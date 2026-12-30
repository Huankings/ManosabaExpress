package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;

import static dev.doctor4t.wathe.client.gui.menu.ExpressSprite.*;
import static java.lang.Math.*;

/**
 * 原型场景用的二维绘制工具。所有尺寸仍在 Minecraft 的 GUI 投影内，局部坐标可以切换到
 * 高度为 1000 的原型坐标、车轴、翼根或纸张坐标。这里不创建窗口、不读取文件、也不接管输入。
 */
final class ExpressDraw {
    final DrawContext ctx;
    final double width, height;
    final boolean low, still;
    final double density;
    private final Matrix4f matrix;
    private final float atlasFlag;
    private final double[] saved = new double[16 * 7];
    private int cursor;
    private double xx = 1, xy, yx, yy = 1, tx, ty, alpha = 1;

    ExpressDraw(DrawContext context, int w, int h) {
        ctx = context;
        width = w;
        height = h;
        matrix = context.getMatrices().peek().getPositionMatrix();
        // U 的整数段只用于当前主题的下采样分支。首启核心着色器还未就绪时必须传普通 UV。
        atlasFlag = MenuCanvas.hasSpriteProgram() && !MenuTheme.lowDetail() ? 2 : 0;
        density = MinecraftClient.getInstance().getWindow().getScaleFactor();
        low = MenuTheme.lowDetail();
        still = MenuTheme.reducedMotion();
    }

    static double unit(double t, double a, double b) {
        return max(0, min(1, (t - a) / (b - a)));
    }

    static double smooth(double t, double a, double b) {
        double u = unit(t, a, b);
        return u * u * (3 - 2 * u);
    }

    static double out(double t, double a, double b) {
        double v = 1 - unit(t, a, b);
        return 1 - v * v * v;
    }

    static double ease(double t, double a, double b) {
        return .5 - .5 * cos(PI * unit(t, a, b));
    }

    /** 网页中的五次缓动。用于合册、弧线变形等需要两端速度、加速度同时为零的动作。 */
    static double silk(double t, double a, double b) {
        double u = unit(t, a, b);
        return u * u * u * (10 + u * (-15 + 6 * u));
    }

    static double bend(double a, double b, double c, double d, double t) {
        double u = 1 - t;
        return u*u*u*a + 3*u*u*t*b + 3*u*t*t*c + t*t*t*d;
    }

    static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    static double fract(double t) {
        // 时钟回拨至上一圈的拖尾也用正余数。
        return t - floor(t);
    }

    static int rgba(int rgb, double opacity) {
        return (int) round(255 * max(0, min(1, opacity))) << 24 | (rgb & 0xFFFFFF);
    }

    static int white(double opacity) {
        return rgba(0xFFFFFF, opacity);
    }

    // 变换仅保留当前帧的六个仿射系数与透明度。所有位置最后写入顶点时才转成 float。
    ExpressDraw push() {
        saved[cursor++] = xx; saved[cursor++] = xy;
        saved[cursor++] = yx; saved[cursor++] = yy;
        saved[cursor++] = tx; saved[cursor++] = ty;
        saved[cursor++] = alpha;
        return this;
    }

    void pop() {
        alpha = saved[--cursor];
        ty = saved[--cursor]; tx = saved[--cursor];
        yy = saved[--cursor]; yx = saved[--cursor];
        xy = saved[--cursor]; xx = saved[--cursor];
    }

    ExpressDraw fade(double opacity) {
        alpha *= max(0, min(1, opacity));
        return this;
    }

    ExpressDraw move(double x, double y) {
        tx += xx * x + yx * y;
        ty += xy * x + yy * y;
        return this;
    }

    ExpressDraw scale(double x, double y) {
        xx *= x; xy *= x;
        yx *= y; yy *= y;
        return this;
    }

    ExpressDraw scale(double size) {
        return scale(size, size);
    }

    ExpressDraw turn(double angle) {
        double s = sin(angle), c = cos(angle);
        return axes(c, s, -s, c);
    }

    ExpressDraw axes(double a, double b, double c, double d) {
        double x = xx * a + yx * b, y = xy * a + yy * b;
        yx = xx * c + yx * d;
        yy = xy * c + yy * d;
        xx = x; xy = y;
        return this;
    }

    private int tint(int color) {
        return alpha >= 1 ? color : MenuArt.opacity(color, (float) alpha);
    }

    private void vertex(VertexConsumer out, double x, double y, double u, double v, int color) {
        out.vertex(matrix, (float) (tx + x * xx + y * yx), (float) (ty + x * xy + y * yy), 0)
                .texture((float) u + (u < 0 ? 0 : atlasFlag), (float) v).color(color);
    }

    void part(ExpressSprite sprite) {
        part(sprite, 0xFFFFFFFF);
    }

    void part(ExpressSprite s, int color) {
        image(s, s.x, s.y, s.w, s.h, color);
    }

    void centered(ExpressSprite s, double x, double y, double w, double h, int color) {
        image(s, x - w * .5, y - h * .5, w, h, color);
    }

    void image(ExpressSprite s, double x, double y, double w, double h, int color) {
        int c = tint(color);
        if (c >>> 24 == 0 || w == 0 || h == 0) return;
        var buf = MenuCanvas.spriteBuffer(ctx, s.atlas);
        vertex(buf, x, y, s.u, s.v, c);
        vertex(buf, x, y + h, s.u, s.v + s.dv, c);
        vertex(buf, x + w, y + h, s.u + s.du, s.v + s.dv, c);
        vertex(buf, x + w, y, s.u + s.du, s.v, c);
    }

    // 同一张纸的上、下半幅使用同一对断口。逐列裁出梯形，UV 与几何使用相同的参数，
    // 翻转或撕开纸页时文字不会随斜边拉伸。车顶分段也复用此入口。
    void strip(ExpressSprite s, double left, double right, double topL, double topR,
               double bottomL, double bottomR, int color) {
        int c = tint(color);
        if (c >>> 24 == 0) return;
        var buf = MenuCanvas.spriteBuffer(ctx, s.atlas);
        mapped(buf, s, left, topL, c);
        mapped(buf, s, left, bottomL, c);
        mapped(buf, s, right, bottomR, c);
        mapped(buf, s, right, topR, c);
    }

    void sector(ExpressSprite s,double a,double b) {
        int c=tint(-1);
        if (c >>> 24 == 0) return;
        var buf=MenuCanvas.spriteBuffer(ctx,s.atlas);
        double r=s.w*.498;
        mapped(buf,s,0,0,c);
        mapped(buf,s,r*cos(a),r*sin(a),c);
        mapped(buf,s,r*cos(b),r*sin(b),c);
        mapped(buf,s,0,0,c);
    }

    /** 绕书脊翻动的纸页。顶点共享相邻切片的边界，过中线后换另一面，禁止镜像书名。 */
    void leafStrip(ExpressSprite page, double u0, double u1, double x0, double x1,
                   double top0, double top1, double bottom0, double bottom1) {
        int c = tint(-1);
        if (c >>> 24 == 0) return;
        var buf = MenuCanvas.spriteBuffer(ctx, page.atlas);
        double a = page.u + u0 * page.du, b = page.u + u1 * page.du;
        vertex(buf, x0, top0, a, page.v, c);
        vertex(buf, x0, bottom0, a, page.v + page.dv, c);
        vertex(buf, x1, bottom1, b, page.v + page.dv, c);
        vertex(buf, x1, top1, b, page.v, c);
    }

    /** 以圆心为原点，按弧长控制细分数。低配减少顶点，缩放时仍使用 line 的物理像素抗锯齿。 */
    void arc(double radius, double begin, double end, double weight, int color) {
        if (radius <= 0 || end <= begin) return;
        int n = max(2, (int) ceil((end - begin) * (low ? 8 : 16)));
        double x = cos(begin)*radius, y = sin(begin)*radius;
        for (int j = 1; j <= n; j++) {
            double a = mix(begin, end, j/(double)n);
            double u = cos(a)*radius, v = sin(a)*radius;
            line(x,y,u,v,weight,color);
            x=u; y=v;
        }
    }

    private void mapped(VertexConsumer buf, ExpressSprite s, double x, double y, int color) {
        vertex(buf, x, y, s.u + s.du * (x - s.x) / s.w, s.v + s.dv * (y - s.y) / s.h, color);
    }

    void quad(double x1, double y1, double x2, double y2, double x3, double y3,
              double x4, double y4, int color) {
        int c = tint(color);
        if (c >>> 24 == 0) return;
        var buf = MenuCanvas.spriteBuffer(ctx, PIXEL.atlas);
        double u = PIXEL.u + PIXEL.du * .5, v = PIXEL.v + PIXEL.dv * .5;
        vertex(buf, x1, y1, u, v, c); vertex(buf, x2, y2, u, v, c);
        vertex(buf, x3, y3, u, v, c); vertex(buf, x4, y4, u, v, c);
    }

    void rect(double x, double y, double w, double h, int color) {
        quad(x,y, x,y+h, x+w,y+h, x+w,y, color);
    }

    void wash(int color) {
        rect(0, 0, width, height, color);
    }

    void line(double x, double y, double a, double b, double weight, int color) {
        double length = hypot(a - x, b - y);
        if (length < .0001 || weight <= 0 || color >>> 24 == 0) return;
        // 极细的轨道与红线保留亚像素覆盖率，避免 GUI 缩放造成忽明忽暗的断点。
        double scale = max(.001, density * sqrt(abs(xx * yy - xy * yx)));
        double stroke = max(weight, 1.27 / scale);
        int c = tint(MenuArt.opacity(color, (float) (weight / stroke)));
        if (c >>> 24 == 0) return;
        boolean antialias = MenuCanvas.hasSpriteProgram();
        double k = stroke * (antialias ? .76 : .5) / length, dx = (b - y) * k, dy = (x - a) * k;
        if (!antialias) {
            quad(x+dx,y+dy, x-dx,y-dy, a-dx,b-dy, a+dx,b+dy, MenuArt.opacity(color,(float)(weight/stroke)));
            return;
        }
        var buf = MenuCanvas.spriteBuffer(ctx, PIXEL.atlas);
        vertex(buf, x+dx, y+dy, -2, -1, c);
        vertex(buf, x-dx, y-dy, -2,  1, c);
        vertex(buf, a-dx, b-dy, -2,  1, c);
        vertex(buf, a+dx, b+dy, -2, -1, c);
    }

    void glow(double x, double y, double r, int rgb, double opacity, double aspect) {
        if (r > 0 && opacity > 0) centered(GLOW,x,y,2*r,2*r*aspect,rgba(rgb,opacity));
    }

    void star(double x, double y, double radius, int color) {
        centered(SPARK,x,y,2.9*radius,2.9*radius,color);
    }

    void dot(double x, double y, double radius, int color) {
        centered(POINT,x,y,2.15*radius,2.15*radius,color);
    }

    void flare(double x, double y, double r, int rgb, double opacity) {
        if (opacity <= .001 || r <= 0) return;
        glow(x,y,r*2.1,rgb,opacity*.26,1);
        glow(x,y,r*.78,rgb,opacity*.5,1);
        glow(x,y,r*2.9,rgb,opacity*.34,.052);
        star(x,y,r*.88,rgba(0xFFF5DA,opacity));
    }

    void label(String text, double x, double y, double maxWidth, double size, int color, boolean serif, boolean bold) {
        // 用稳定的字号排版后跟随局部矩阵缩放。长服名只影响自身宽度，不为每一帧创建不同的字体纹理。
        if (text.isBlank() || maxWidth <= 0 || size <= 0 || tint(color) >>> 24 == 0) return;
        var matrices = ctx.getMatrices();
        matrices.push();
        try {
            var transform = new Matrix4f().m00((float) xx).m01((float) xy)
                    .m10((float) yx).m11((float) yy).m30((float) tx).m31((float) ty);
            matrices.peek().getPositionMatrix().mul(transform);
            matrices.translate(x, y, 0);
            MenuFonts.inscription(ctx, text, (float) maxWidth, (float) size, serif, bold, tint(color));
        } finally {
            matrices.pop();
        }
    }

    // 与网页相同的无符号 32 位序列。星尘、撕痕和蝶群均由固定种子生成，不随帧数改变。
    static final class Seed {
        private int state;
        Seed(int seed) { state = seed; }
        double next() {
            state = state * 1664525 + 1013904223;
            return Integer.toUnsignedLong(state) / 4294967296.0;
        }
    }
}
