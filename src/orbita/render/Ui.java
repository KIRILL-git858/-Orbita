package orbita.render;

import orbita.core.Input;
import org.joml.Vector4f;

public final class Ui {
    public static final Vector4f TEXT = new Vector4f(0.87f, 0.93f, 0.98f, 1f);
    public static final Vector4f MUTED = new Vector4f(0.55f, 0.65f, 0.74f, 1f);
    public static final Vector4f ACCENT = new Vector4f(0.32f, 0.78f, 0.96f, 1f);
    public static final Vector4f ORANGE = new Vector4f(1f, 0.72f, 0.32f, 1f);
    public static final Vector4f SUCCESS = new Vector4f(0.44f, 0.91f, 0.66f, 1f);
    public static final Vector4f DANGER = new Vector4f(1f, 0.44f, 0.40f, 1f);
    public static final Vector4f DARK = new Vector4f(0.03f, 0.08f, 0.12f, 1f);
    public static final Vector4f PANEL = new Vector4f(0.035f, 0.065f, 0.095f, 0.90f);
    public static final Vector4f PANEL_LIGHT = new Vector4f(0.07f, 0.115f, 0.16f, 0.96f);
    public static final Vector4f BORDER = new Vector4f(0.15f, 0.26f, 0.35f, 1f);

    public final UiRenderer gfx;
    public final Font font;
    public final Font bold;
    public final Input in;

    private int width;
    private int height;
    private float mx;
    private float my;
    private boolean clicked;
    private boolean clickConsumed;
    private boolean hoverAny;

    public Ui(UiRenderer gfx, Font font, Font bold, Input in) {
        this.gfx = gfx;
        this.font = font;
        this.bold = bold;
        this.in = in;
    }

    public void begin(int width, int height) {
        this.width = width;
        this.height = height;
        this.mx = (float) in.mouseX();
        this.my = (float) in.mouseY();
        this.clicked = in.isMousePressed(0);
        this.clickConsumed = false;
        this.hoverAny = false;
        gfx.begin(width, height);
    }

    public void flushLayer() {
        gfx.flush();
    }

    public void end() {
        gfx.end();
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public boolean hoverAny() {
        return hoverAny;
    }

    public boolean canClick(float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    public void panel(float x, float y, float w, float h) {
        gfx.rect(x, y, w, h, PANEL.x, PANEL.y, PANEL.z, PANEL.w);
        gfx.rect(x, y, w, 1, BORDER.x, BORDER.y, BORDER.z, 0.8f);
        gfx.rect(x, y + h - 1, w, 1, 0.02f, 0.04f, 0.06f, 0.9f);
    }

    public void panelLight(float x, float y, float w, float h) {
        gfx.rect(x, y, w, h, PANEL_LIGHT.x, PANEL_LIGHT.y, PANEL_LIGHT.z, PANEL_LIGHT.w);
        gfx.rect(x, y, w, 1, BORDER.x, BORDER.y, BORDER.z, 0.9f);
    }

    public void accentLine(float x, float y, float w) {
        gfx.rect(x, y, w, 2, ACCENT.x, ACCENT.y, ACCENT.z, 0.9f);
    }

    public void divider(float x, float y, float w) {
        gfx.rect(x, y, w, 1, BORDER.x, BORDER.y, BORDER.z, 0.55f);
    }

    public boolean button(String id, float x, float y, float w, float h, String label, boolean enabled) {
        return button(id, x, y, w, h, label, enabled, false);
    }

    public boolean button(String id, float x, float y, float w, float h, String label,
                          boolean enabled, boolean primary) {
        boolean hover = enabled && canClick(x, y, w, h);
        if (hover) hoverAny = true;
        boolean press = hover && clicked && !clickConsumed;
        if (press) clickConsumed = true;

        if (primary) {
            float r = hover ? 0.40f : 0.30f;
            float g = hover ? 0.86f : 0.76f;
            float b = hover ? 1f : 0.94f;
            gfx.rect(x, y, w, h, r, g, b, enabled ? 0.96f : 0.22f);
            gfx.rect(x, y, w, 2, 1f, 1f, 1f, enabled ? 0.30f : 0.08f);
            textCentered(label, x + w / 2, y + (h - font.lineHeight() * 0.85f) / 2 + 3,
                    bold, 0.62f, new Vector4f(0.02f, 0.09f, 0.13f, enabled ? 1f : 0.4f));
        } else {
            float base = hover ? 0.085f : 0.045f;
            gfx.rect(x, y, w, h, base, base + 0.025f, base + 0.04f, enabled ? 0.96f : 0.5f);
            gfx.rect(x, y, w, 1, BORDER.x, BORDER.y, BORDER.z, enabled ? 0.75f : 0.3f);
            gfx.rect(x, y + h - 1, w, 1, 0.01f, 0.02f, 0.03f, 0.8f);
            if (hover) {
                gfx.rect(x, y, 3, h, ACCENT.x, ACCENT.y, ACCENT.z, 0.95f);
            }
            Vector4f c = enabled ? (hover ? TEXT : TEXT) : MUTED;
            textCentered(label, x + w / 2, y + (h - font.lineHeight() * 0.82f) / 2 + 2,
                    font, 0.82f, c);
        }
        return press;
    }

    public boolean ghostButton(String id, float x, float y, float w, float h, String label,
                               boolean enabled) {
        boolean hover = enabled && canClick(x, y, w, h);
        if (hover) hoverAny = true;
        boolean press = hover && clicked && !clickConsumed;
        if (press) clickConsumed = true;
        if (hover) {
            gfx.rect(x, y, w, h, 0.06f, 0.10f, 0.14f, 0.55f);
        }
        textCentered(label, x + w / 2, y + (h - font.lineHeight() * 0.72f) / 2 + 2, font, 0.72f,
                enabled ? (hover ? TEXT : MUTED) : MUTED);
        return press;
    }

    public boolean tab(String id, float x, float y, float w, float h, String label, boolean active) {
        boolean hover = canClick(x, y, w, h);
        if (hover) hoverAny = true;
        boolean press = hover && clicked && !clickConsumed;
        if (press) clickConsumed = true;
        gfx.rect(x, y, w, h, active ? 0.10f : (hover ? 0.07f : 0.03f),
                active ? 0.18f : (hover ? 0.11f : 0.05f),
                active ? 0.24f : (hover ? 0.15f : 0.07f), 0.95f);
        if (active) gfx.rect(x, y + h - 2, w, 2, ACCENT.x, ACCENT.y, ACCENT.z, 1f);
        textCentered(label, x + w / 2, y + (h - font.lineHeight() * 0.72f) / 2 + 1, font, 0.72f,
                active ? TEXT : MUTED);
        return press;
    }

    public void bar(float x, float y, float w, float h, float fraction, Vector4f fill) {
        gfx.rect(x, y, w, h, 0.02f, 0.03f, 0.045f, 0.9f);
        gfx.rect(x, y, w, 1, 0.10f, 0.16f, 0.21f, 0.7f);
        float f = Math.max(0, Math.min(1, fraction));
        if (f > 0) gfx.rect(x + 1, y + 1, (w - 2) * f, h - 2, fill.x, fill.y, fill.z, 0.95f);
    }

    public void text(String text, float x, float y, float scale, Vector4f color) {
        gfx.text(font, text, x, y, scale, color.x, color.y, color.z, color.w);
    }

    public void textBold(String text, float x, float y, float scale, Vector4f color) {
        gfx.text(bold, text, x, y, scale, color.x, color.y, color.z, color.w);
    }

    public void textCentered(String text, float cx, float y, Font f, float scale, Vector4f color) {
        gfx.textCentered(f, text, cx, y, scale, color.x, color.y, color.z, color.w);
    }

    public void textRight(String text, float right, float y, float scale, Vector4f color) {
        gfx.textRight(font, text, right, y, scale, color.x, color.y, color.z, color.w);
    }

    public void textBlock(String text, float x, float y, float maxWidth, float scale,
                          float lineGap, Vector4f color) {
        gfx.textBlock(font, text, x, y, maxWidth, scale, lineGap, color.x, color.y, color.z, color.w);
    }

    public float measure(String text, float scale) {
        return font.measure(text, scale);
    }

    public float measureBold(String text, float scale) {
        return bold.measure(text, scale);
    }

    public void badge(String text, float x, float y, Vector4f color) {
        float w = font.measure(text, 0.68f) + 16;
        gfx.rect(x, y, w, 22, color.x * 0.22f, color.y * 0.22f, color.z * 0.22f, 0.9f);
        gfx.rect(x, y, 3, 22, color.x, color.y, color.z, 1f);
        gfx.text(font, text, x + 9, y + 2, 0.68f, color.x, color.y, color.z, 1f);
    }

    public void crosshair(float x, float y, float r) {
        gfx.line(x - r, y, x + r, y, 1.2f, 1f, 1f, 1f, 0.75f);
        gfx.line(x, y - r, x, y + r, 1.2f, 1f, 1f, 1f, 0.75f);
        gfx.circle(x, y, r * 0.7f, 1.2f, 1f, 1f, 1f, 0.55f);
    }
}
