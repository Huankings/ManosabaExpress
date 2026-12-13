package dev.doctor4t.wathe.client.gui.welcome;

import dev.doctor4t.wathe.cca.WelcomeColorComponent;
import dev.doctor4t.wathe.client.gui.RoleAnnouncementTexts.RoleAnnouncementText;
import dev.doctor4t.wathe.client.gui.menu.MenuArt;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Language;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.regex.Pattern;

import static dev.doctor4t.wathe.client.gui.welcome.WelcomeAnimation.*;

/** 所有宽度以当前 Minecraft 字体实测，禁止用菜单字库或固定中文宽度替代 Modern UI 的排版。 */
final class WelcomeTextLayout {
    private static final Pattern CLUSTER = Pattern.compile("\\X");
    private static final float[] SCALE = {2.6F, 1.2F, 1};
    private static final float[] FLOAT = {1.4F, .8F, .6F};
    private static final int[] ENTER = {680, 580, 520};
    private static final int[] COLOR = {0xFFF0F4, 0xF3ECF8, 0xE5D4FA};
    // 最终只额外增加约 3% 字高的字距。收束时缩短字符中心距，允许字面重叠，不压扁字形。
    private static final float TRACKING = .28F, COMPACT = .56F;
    private final Language language = Language.getInstance();
    private final TextRenderer font;
    private final int width, height;
    private final List<Line> lines = new ArrayList<>();
    private final float panSize;
    final float cx, cy;
    float halfWidth, halfHeight;

    /** 缓存每个字的最终中心与当前姿态，供同一帧的文字、天平和星尘一起使用。 */
    static final class Glyph {
        final OrderedText text, mixed;
        final float width, phase, speed;
        float offset, x, y, angle, scale, opacity;
        Glyph(OrderedText text, OrderedText mixed, float width, Random random) {
            this.text = text;
            this.mixed = mixed;
            this.width = width;
            phase = random.nextFloat(MathHelper.TAU);
            speed = MathHelper.TAU / random.nextFloat(2600, 4900);
        }
    }

    private record Line(int row, List<Glyph> glyphs, float scale, float y) {}

    WelcomeTextLayout(TextRenderer font, int width, int height, RoleAnnouncementText role,
                      int killers, int targets, long seed) {
        this.font = font;
        this.width = width;
        this.height = height;
        cx = width * .5F;
        cy = height * .5F;
        Random random = new Random(seed);
        float safe = width - 28;
        panSize = Math.min(32, width * .075F);
        // 主标题左右各预留横梁、挂盘摇摆及留白。三段沿用注册的富文本，不写死职业名和目标。
        // 先给翻译模板设置固定魔法色，带独立样式的 %s 保留职业原色。即使职业色恰好等于旧模板
        // 的灰白色，也不能把“欢迎登岛”认成职业名。只改副本，避免污染其它模式共用的公告对象。
        addLine(0, role.welcomeText.copy().withColor(COLOR[0]).asOrderedText(),
                safe - 2 * (panSize + 10), -17, role.colour, random);
        addLine(1, role.premiseText.apply(killers).asOrderedText(), safe, 9, role.colour, random);
        Text goal = role.welcomeGoal(targets);
        // 一行放不下时先略缩字号，仍超宽交给当前字体换行；所有续行共用第三拍。
        List<OrderedText> wrapped = font.wrapLines(goal, (int) (safe / .86F));
        float gap = font.fontHeight + 3;
        for (int i = 0; i < wrapped.size(); i++) {
            addLine(2, wrapped.get(i), safe, 24 + i * gap, role.colour, random);
        }
        halfWidth = Math.min(cx - 6, halfWidth * 1.14F);
        halfHeight = Math.max(40, 29 + wrapped.size() * gap);
    }

    boolean matches(TextRenderer renderer, int w, int h, Language current) {
        return font == renderer && width == w && height == h && language == current;
    }

    private void addLine(int row, OrderedText text, float available, float y, int roleColor, Random random) {
        StringBuilder string = new StringBuilder();
        List<Style> styles = new ArrayList<>();
        // 先按本地化后的显示顺序访问字符，保留粗体、字体 ID、图标及分段样式。样式下标对应 UTF-16。
        text.accept((index, style, cp) -> {
            string.appendCodePoint(cp);
            int rgb = style.getColor() == null ? COLOR[row] : style.getColor().getRgb();
            // 白色职业也有自己的原色，不能被普通模板的白色回退规则覆盖。
            if ((row == 1 || rgb != (roleColor & 0xFFFFFF)) && (rgb == 0xF0F0F0 || rgb == 0xFFFFFF)) {
                rgb = COLOR[row];
            }
            if (row == 1 && Character.isDigit(cp)) rgb = 0xFFD0A6;
            Style painted = style.withColor(rgb);
            styles.add(painted);
            if (Character.isSupplementaryCodePoint(cp)) styles.add(painted);
            return true;
        });
        List<Glyph> glyphs = new ArrayList<>();
        // 按字形簇而非 char 切分；长音符、组合重音和带连接符的表情不会被拆开漂移。
        var matcher = CLUSTER.matcher(string);
        float advance = 0;
        while (matcher.find()) {
            // 仅职业色字形需要额外缓存一份混色文本。两种颜色共用同一个位置、字宽、随机相位和粒子锚点。
            String value = matcher.group();
            Style style = styles.get(matcher.start());
            OrderedText cluster = OrderedText.styledForwardsVisitedString(value, style);
            OrderedText mixed = cluster;
            if (row != 1 && style.getColor().getRgb() == (roleColor & 0xFFFFFF)) {
                int tint = ColorHelper.Argb.lerp(row == 0 ? .30F : .46F, roleColor & 0xFFFFFF, COLOR[row]);
                mixed = OrderedText.styledForwardsVisitedString(value, style.withColor(tint));
            }
            Glyph glyph = new Glyph(cluster, mixed, font.getWidth(cluster), random);
            glyph.offset = advance + glyph.width * .5F;
            advance += glyph.width;
            glyphs.add(glyph);
        }
        if (glyphs.isEmpty()) return;
        // 字体引擎逐字测宽可能分别向上取整。以完整行的宽度校准累计误差，长职业名先减少额外字距。
        float natural = Math.max(1, font.getWidth(text));
        float tracking = MathHelper.clamp((available / SCALE[row] - natural) / Math.max(1, glyphs.size() - 1), 0, TRACKING);
        float extent = natural + tracking * (glyphs.size() - 1);
        float scale = Math.min(SCALE[row], available / extent);
        for (int i = 0; i < glyphs.size(); i++) {
            Glyph glyph = glyphs.get(i);
            glyph.offset = (glyph.offset * natural / Math.max(1, advance) + tracking * i - extent * .5F) * scale;
        }
        halfWidth = Math.max(halfWidth, extent * scale * .5F + (row == 0 ? panSize + 10 : 0));
        lines.add(new Line(row, glyphs, scale, y));
    }

    static float unit(float t) {
        return MathHelper.clamp(t, 0, 1);
    }

    /** 每行从中心往两端略微错峰。收束用三次方加速，所有字在收尾音前一 tick 归零。 */
    void position(float ms, boolean reduced) {
        // 在完全透明前留出约两帧到五帧的重叠姿态，避免只有看不见的最后一帧才真正聚紧。
        float close = reduced ? 0 : unit((ms - CLOSE) / (TEXT_END - CLOSE - 85));
        float gather = close * close * close;
        float fade = unit((TEXT_END - ms) / 205);
        for (Line line : lines) {
            int row = line.row;
            for (Glyph glyph : line.glyphs) {
                float age = ms - beat(row) * 50 - (reduced ? 0 : Math.min(110, Math.abs(glyph.offset) * 1.2F));
                // 显形初段先能看见紧凑字面，再展开；两端只略微滞后，不拉长整行入场时间。
                float rest = reduced ? 0 : 1 - unit((age - 55) / (ENTER[row] - 55));
                float open = (1 - rest * rest * rest) * (1 - gather);
                float phase = glyph.phase + ms * glyph.speed;
                float drift = reduced ? 0 : FLOAT[row] * open;
                glyph.x = cx + glyph.offset * MathHelper.lerp(open, COMPACT, 1) + drift * .28F * MathHelper.cos(phase);
                glyph.y = cy + line.y * (1 - .6F * gather) + drift * MathHelper.sin(phase);
                glyph.angle = drift * .85F * MathHelper.sin(phase * .83F);
                glyph.scale = line.scale * MathHelper.lerp(open, .85F, 1);
                glyph.opacity = unit(age / 135) * fade;
            }
        }
    }

    // 粒子出发时沿该行真实字形分布选择落点。长文换行后的每一行都有机会发出星点。
    Glyph source(int row, Random random) {
        int first = row == 2 && lines.size() > 2 ? random.nextInt(2, lines.size()) : Math.min(row, lines.size() - 1);
        List<Glyph> glyphs = lines.get(first).glyphs;
        return glyphs.get(random.nextInt(glyphs.size()));
    }

    void draw(DrawContext context, float ms, boolean reduced, WelcomeColorComponent colors) {
        var matrices = context.getMatrices();
        for (Line line : lines) {
            if (ms < beat(line.row) * 50) continue;
            if (line.row == 0) drawPans(context, line, ms, reduced);
            boolean mix = line.row == 0 ? colors.mixRole() : line.row == 2 && colors.mixGoal();
            for (Glyph glyph : line.glyphs) {
                int alpha = Math.round(glyph.opacity * 255);
                // 原版会把极低的 alpha 当作未传透明度，显式跳过，防止最后一帧闪白。
                if (alpha < 5) continue;
                matrices.push();
                try {
                    matrices.translate(glyph.x, glyph.y, 0);
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(glyph.angle));
                    matrices.scale(glyph.scale, glyph.scale, 1);
                    matrices.translate(-glyph.width * .5F, -font.fontHeight * .5F, 0);
                    context.drawText(font, mix ? glyph.mixed : glyph.text, 0, 0, (alpha << 24) | 0xFFFFFF, true);
                } finally {
                    matrices.pop();
                }
            }
        }
    }

    private void drawPans(DrawContext context, Line line, float ms, boolean reduced) {
        // 左右各自跟随最外字形。横梁内端约占 0.53 个天平宽度，额外留出摆动和文字阴影的空间。
        float age = ms - FIRST * 50;
        float alpha = unit(age / 180) * unit((TEXT_END - ms) / 205);
        float size = panSize * (reduced ? 1 : .7F + .3F * unit(age / 520));
        for (int side = -1; side <= 1; side += 2) {
            Glyph edge = side < 0 ? line.glyphs.getFirst() : line.glyphs.getLast();
            float x = edge.x + side * (edge.width * edge.scale * .5F + size * .54F + 6);
            MenuArt.scalePan(context, x, edge.y - size * .19F, size, ms + side * 270, side > 0, alpha);
        }
    }
}
