package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.text.Bidi;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;

/** 用本机轮廓字体生成抗锯齿字形，作用域仅限主题文字和普通按钮标签。 */
final class MenuFonts {
    private static final int CACHE_SIZE = 104;
    private static final int PADDING = 3;
    private static final Font SANS = new Font("Microsoft YaHei UI", Font.PLAIN, 1);
    private static final Font SERIF = new Font("SimSun", Font.PLAIN, 1);
    private static final Font FALLBACK = new Font(Font.DIALOG, Font.PLAIN, 1);
    private static final FontRenderContext FONT_CONTEXT = new FontRenderContext(null, true, true);
    private static final LinkedHashMap<Key, Glyphs> CACHE = new LinkedHashMap<>(CACHE_SIZE, .75F, true);

    private MenuFonts() {
    }

    static boolean canStyle(Text text) {
        // 带物品字形、独立字体或键位冲突颜色的文本继续由 Minecraft 和扩展 Mod 绘制。
        return text.visit((style, part) -> {
            if (style.getColor() != null || !Style.DEFAULT_FONT_ID.equals(style.getFont())
                    || style.isObfuscated() || style.isStrikethrough() || style.isUnderlined()) {
                return java.util.Optional.of(Boolean.FALSE);
            }
            return java.util.Optional.empty();
        }, Style.EMPTY).orElse(Boolean.TRUE);
    }

    static boolean center(DrawContext context, Text text, float center, float top, float width, float fontSize,
                          boolean serif, boolean strong, int tint) {
        return center(context, text.getString(), center, top, width, fontSize, serif, strong, tint, 1);
    }

    static boolean center(DrawContext context, String text, float center, float top, float width, float fontSize,
                          boolean serif, boolean strong, int tint, float reveal) {
        if (text.isBlank() || (tint >>> 24) < 2 || reveal <= 0) {
            return true;
        }
        if (text.length() > 100) {
            return false;
        }
        Glyphs glyphs = glyphs(text, fontSize, serif, strong, false);
        if (glyphs == null) {
            return false;
        }
        float visible = Math.min(width, glyphs.width);
        float ratio = visible / glyphs.width;
        float x = center - visible / 2;
        if (ratio < .84F) {
            // 保持长按钮标签的字形比例，裁剪多出来的部分，原控件仍提供其 tooltip 和读屏名称。
            int left = (int) Math.floor(x);
            int right = (int) Math.ceil(x + visible);
            context.enableScissor(left, (int) Math.floor(top), right, (int) Math.ceil(top + glyphs.height));
            try {
                MenuCanvas.image(context, glyphs.id, x, top, glyphs.width * reveal, glyphs.height,
                        0, 0, reveal, 1, tint);
            } finally {
                context.disableScissor();
            }
        } else {
            MenuCanvas.image(context, glyphs.id, x, top, visible * reveal, glyphs.height,
                    0, 0, reveal, 1, tint);
        }
        return true;
    }

    static boolean buttonLabel(DrawContext context, Text text, float center, float top, float width,
                               float size, float highlight, int tint) {
        String label = text.getString();
        if (label.isBlank()) {
            return true;
        }
        if (label.length() > 100) {
            return false;
        }
        Glyphs glyphs = glyphs(label, size, false, true, true);
        if (glyphs == null) {
            return false;
        }
        int gaps = Math.max(0, glyphs.groups - 1);
        float spacing = buttonTracking(size, highlight, width - glyphs.width, gaps);
        float runWidth = glyphs.width + gaps * spacing;
        float x = center - Math.min(width, runWidth) / 2;
        boolean clip = runWidth > width;
        if (clip) {
            context.enableScissor((int) Math.floor(x), (int) Math.floor(top),
                    (int) Math.ceil(x + width), (int) Math.ceil(top + glyphs.height));
        }
        try {
            if (glyphs.slices.isEmpty()) {
                MenuCanvas.image(context, glyphs.id, x, top, glyphs.width, glyphs.height, 0, 0, 1, 1, tint);
            } else {
                for (Slice slice : glyphs.slices) {
                    // 只改字形块起点。相邻字形共享一个图集，悬停阶段不会新造纹理或更改字形宽高。
                    MenuCanvas.image(context, glyphs.id, x + slice.x + slice.index * spacing, top,
                            slice.width, glyphs.height, slice.u0, 0, slice.u1, 1, tint);
                }
            }
        } finally {
            if (clip) {
                context.disableScissor();
            }
        }
        return true;
    }

    private static float buttonTracking(float size, float highlight, float space, int gaps) {
        // 约从 .04 em 增长到 .14 em。狭窄按钮优先保证字形边界，只使用实际剩余空间增加字距。
        return gaps == 0 ? 0 : Math.min(size * (.04F + .10F * highlight), Math.max(0, space) / gaps);
    }

    static float width(String text, float size, boolean serif, boolean strong) {
        if (text.isBlank()) {
            return size * .34F;
        }
        Glyphs glyphs = glyphs(text, size, serif, strong, false);
        return glyphs == null ? MinecraftClient.getInstance().textRenderer.getWidth(text) : glyphs.width;
    }

    private static Glyphs glyphs(String text, float size, boolean serif, boolean strong, boolean tracked) {
        try {
            int supersample = MenuTheme.preferences().lowDetail ? 3 : 4;
            int pixels = Math.max(9, Math.round(size * supersample));
            Key key = new Key(text, pixels, supersample, serif, strong, tracked);
            Glyphs existing = CACHE.get(key);
            if (existing != null) {
                return existing;
            }
            Font base = serif ? SERIF : SANS;
            if (base.canDisplayUpTo(text) != -1) {
                base = FALLBACK;
            }
            if (base.canDisplayUpTo(text) != -1) {
                return null;
            }
            Font face = base.deriveFont(strong ? Font.BOLD : Font.PLAIN, (float) pixels);
            TextLayout layout = new TextLayout(text, face, FONT_CONTEXT);
            int width = (int) Math.ceil(layout.getAdvance()) + PADDING * 2;
            int height = (int) Math.ceil(layout.getAscent() + layout.getDescent()) + PADDING * 2;
            if (width > 1536 || height > 256) {
                return null;
            }
            Atlas atlas = tracked ? buttonAtlas(text, face, layout, height, supersample) : null;
            BufferedImage image = atlas == null ? new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB) : atlas.image;
            if (atlas == null) {
                Graphics2D graphics = image.createGraphics();
                try {
                    graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
                    graphics.setColor(Color.WHITE);
                    layout.draw(graphics, PADDING, PADDING + layout.getAscent());
                } finally {
                    graphics.dispose();
                }
            }
            int textureWidth = image.getWidth();
            NativeImage pixelsImage = new NativeImage(textureWidth, height, false);
            int[] rgba = image.getRGB(0, 0, textureWidth, height, null, 0, textureWidth);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < textureWidth; x++) {
                    // 字形蒙版的 RGB 同为白色；边缘只由 alpha 表达，RGBA/ABGR 通道顺序一致。
                    pixelsImage.setColor(x, y, rgba[y * textureWidth + x] | 0xFFFFFF);
                }
            }
            NativeImageBackedTexture texture = new NativeImageBackedTexture(pixelsImage);
            texture.setFilter(true, false);
            var textures = MinecraftClient.getInstance().getTextureManager();
            Identifier id = textures.registerDynamicTexture("wathe_menu_text", texture);
            Glyphs glyphs = new Glyphs(id, width / (float) supersample, height / (float) supersample,
                    atlas == null ? List.of() : atlas.slices, atlas == null ? 0 : atlas.groups);
            CACHE.put(key, glyphs);
            if (CACHE.size() > CACHE_SIZE) {
                Glyphs oldest = CACHE.pollFirstEntry().getValue();
                MenuCanvas.forgetImage(oldest.id);
                textures.destroyTexture(oldest.id);
            }
            return glyphs;
        } catch (RuntimeException | LinkageError unavailable) {
            // 精简 JRE 或缺少系统字形时保留原版字形和交互。
            return null;
        }
    }

    private static Atlas buttonAtlas(String text, Font font, TextLayout layout, int height, int supersample) {
        char[] chars = text.toCharArray();
        if (Bidi.requiresBidi(chars, 0, chars.length)) {
            return null; // 连写或需要双向重排的标签维持 TextLayout 的原整行排版。
        }
        int[] clusterAt = new int[chars.length];
        var boundaries = BreakIterator.getCharacterInstance(Locale.ROOT);
        boundaries.setText(text);
        for (int from = boundaries.first(), to = boundaries.next(); to != BreakIterator.DONE;
             from = to, to = boundaries.next()) {
            Arrays.fill(clusterAt, from, to, from);
        }
        var vector = font.layoutGlyphVector(FONT_CONTEXT, chars, 0, chars.length, Font.LAYOUT_LEFT_TO_RIGHT);
        var groups = new TreeMap<Integer, Path2D.Float>();
        for (int i = 0; i < vector.getNumGlyphs(); i++) {
            // 先对整行塑形保留字偶和连字。把同一个可见字的组合附标、代理对等保存在同一块再移动。
            int cluster = clusterAt[vector.getGlyphCharIndex(i)];
            groups.computeIfAbsent(cluster, ignored -> new Path2D.Float()).append(vector.getGlyphOutline(i), false);
        }
        int textureWidth = 0;
        var ink = new ArrayList<Ink>(groups.size());
        int index = 0;
        for (Path2D.Float outline : groups.values()) {
            Rectangle bounds = outline.getBounds();
            if (!bounds.isEmpty()) {
                int cellWidth = bounds.width + PADDING * 2;
                ink.add(new Ink(outline, bounds.x, textureWidth, cellWidth, index));
                textureWidth += cellWidth;
            }
            index++; // 空格自身没有像素，仍占据正常的字符宽度和字距。
        }
        if (textureWidth == 0 || textureWidth > 2048) {
            return null;
        }
        BufferedImage image = new BufferedImage(textureWidth, height, BufferedImage.TYPE_INT_ARGB);
        List<Slice> slices = new ArrayList<>(ink.size());
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(Color.WHITE);
            float baseline = PADDING + layout.getAscent();
            for (Ink cell : ink) {
                float translateX = cell.u + PADDING - cell.x;
                graphics.translate(translateX, baseline);
                graphics.fill(cell.outline);
                graphics.translate(-translateX, -baseline);
                slices.add(new Slice(cell.x / (float) supersample, cell.width / (float) supersample,
                        cell.u / (float) textureWidth, (cell.u + cell.width) / (float) textureWidth, cell.index));
            }
        } finally {
            graphics.dispose();
        }
        return new Atlas(image, List.copyOf(slices), groups.size());
    }

    static void clear() {
        var textures = MinecraftClient.getInstance().getTextureManager();
        for (Glyphs glyphs : CACHE.values()) {
            MenuCanvas.forgetImage(glyphs.id);
            textures.destroyTexture(glyphs.id);
        }
        CACHE.clear();
    }

    private record Key(String text, int pixels, int supersample, boolean serif, boolean strong, boolean tracked) {
    }

    private record Glyphs(Identifier id, float width, float height, List<Slice> slices, int groups) {
    }

    private record Atlas(BufferedImage image, List<Slice> slices, int groups) {
    }

    private record Ink(Path2D.Float outline, int x, int u, int width, int index) {
    }

    private record Slice(float x, float width, float u0, float u1, int index) {
    }
}
