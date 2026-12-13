package orbita.render;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Font implements AutoCloseable {
    public static final String CHARS;

    static {
        StringBuilder sb = new StringBuilder();
        for (char c = 32; c < 127; c++) sb.append(c);
        sb.append("АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ");
        sb.append("абвгдеёжзийклмнопрстуфхцчшщъыьэюя");
        sb.append("«»—–…№·°Δµ×→←↑↓≈±");
        CHARS = sb.toString();
    }

    public static final class Glyph {
        public final float u0, v0, u1, v1;
        public final float offsetX, offsetY, width, height;
        public final float advance;
        public final boolean visible;

        Glyph(float u0, float v0, float u1, float v1, float offsetX, float offsetY,
              float width, float height, float advance, boolean visible) {
            this.u0 = u0;
            this.v0 = v0;
            this.u1 = u1;
            this.v1 = v1;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.width = width;
            this.height = height;
            this.advance = advance;
            this.visible = visible;
        }
    }

    private final Texture texture;
    private final Map<Character, Glyph> glyphs = new HashMap<>();
    private final float lineHeight;
    private final float fontSize;
    private final float ascent;
    private final float descent;

    public Font(String preferred, int style, int size) {
        java.awt.Font awtFont = new java.awt.Font(preferred, style, size);
        if (!awtFont.canDisplay('Ж')) {
            awtFont = new java.awt.Font("Segoe UI", style, size);
        }
        if (!awtFont.canDisplay('Ж')) {
            awtFont = new java.awt.Font("Arial", style, size);
        }
        if (!awtFont.canDisplay('Ж')) {
            awtFont = new java.awt.Font(java.awt.Font.SANS_SERIF, style, size);
        }
        this.fontSize = size;

        Set<Character> used = new LinkedHashSet<>();
        for (char c : CHARS.toCharArray()) {
            if (awtFont.canDisplay(c)) used.add(c);
        }
        List<Character> chars = new ArrayList<>(used);

        BufferedImage probe = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pg = probe.createGraphics();
        pg.setFont(awtFont);
        FontMetrics fm = pg.getFontMetrics();
        int pad = Math.max(2, size / 12);
        int cellW = 0;
        for (char c : chars) cellW = Math.max(cellW, fm.charWidth(c));
        cellW += pad * 2 + 2;
        int cellH = fm.getAscent() + fm.getDescent() + pad * 2 + 2;
        int cols = 16;
        int rows = (chars.size() + cols - 1) / cols;
        int width = Integer.highestOneBit(Math.max(64, cols * cellW - 1)) * 2;
        int height = Integer.highestOneBit(Math.max(64, rows * cellH - 1)) * 2;

        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
        g.setFont(awtFont);
        g.setColor(Color.WHITE);

        int ascentPx = fm.getAscent();
        for (int i = 0; i < chars.size(); i++) {
            char c = chars.get(i);
            int col = i % cols;
            int row = i / cols;
            int baseX = col * cellW + pad;
            int baseY = row * cellH + pad + ascentPx;
            g.drawString(String.valueOf(c), baseX, baseY);
        }
        g.dispose();
        pg.dispose();

        int[] pixels = img.getRGB(0, 0, width, height, null, 0, width);
        for (int i = 0; i < chars.size(); i++) {
            char c = chars.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = col * cellW;
            int cy = row * cellH;
            int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
            for (int y = 0; y < cellH; y++) {
                for (int x = 0; x < cellW; x++) {
                    int px = cx + x;
                    int py = cy + y;
                    if (px >= width || py >= height) continue;
                    if (((pixels[py * width + px] >> 24) & 0xFF) > 8) {
                        if (x < minX) minX = x;
                        if (y < minY) minY = y;
                        if (x > maxX) maxX = x;
                        if (y > maxY) maxY = y;
                    }
                }
            }
            float advance = fm.charWidth(c);
            if (maxX < minX) {
                glyphs.put(c, new Glyph(0, 0, 0, 0, 0, 0, 0, 0, advance, false));
            } else {
                float inkW = maxX - minX + 1;
                float inkH = maxY - minY + 1;
                glyphs.put(c, new Glyph(
                        (float) (cx + minX) / width,
                        (float) (cy + minY) / height,
                        (float) (cx + maxX + 1) / width,
                        (float) (cy + maxY + 1) / height,
                        minX - pad,
                        minY,
                        inkW,
                        inkH,
                        advance,
                        true));
            }
        }

        texture = Texture.fromImage(img, false);
        lineHeight = cellH - pad;
        ascent = ascentPx + pad;
        descent = fm.getDescent() + pad;
    }

    public Glyph glyph(char c) {
        Glyph gl = glyphs.get(c);
        if (gl == null) gl = glyphs.get('?');
        return gl;
    }

    public Texture texture() {
        return texture;
    }

    public float lineHeight() {
        return lineHeight;
    }

    public float ascent() {
        return ascent;
    }

    public float fontSize() {
        return fontSize;
    }

    public float measure(String text, float scale) {
        float w = 0;
        for (int i = 0; i < text.length(); i++) {
            w += glyph(text.charAt(i)).advance * scale;
        }
        return w;
    }

    public boolean has(char c) {
        return glyphs.containsKey(c);
    }

    @Override
    public void close() {
        texture.dispose();
    }
}
