package orbita.render;

import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

public final class UiRenderer implements AutoCloseable {
    private static final int FLOATS = 8;

    private final Shader shader;
    private final int vao;
    private final int vbo;
    private final Texture white;

    private float[] solid = new float[FLOATS * 6 * 512];
    private int solidCount;

    private final Map<Font, TextBatch> textBatches = new LinkedHashMap<>();
    private final Matrix4f projection = new Matrix4f();
    private int width;
    private int height;

    private static final class TextBatch {
        final Font font;
        float[] data = new float[FLOATS * 6 * 512];
        int count;

        TextBatch(Font font) {
            this.font = font;
        }

        void reset() {
            count = 0;
        }

        void ensure(int floats) {
            if (count + floats > data.length) {
                float[] n = new float[Math.max(data.length * 2, count + floats)];
                System.arraycopy(data, 0, n, 0, count);
                data = n;
            }
        }
    }

    public UiRenderer() {
        shader = new Shader("ui", Shaders.UI_VERT, Shaders.UI_FRAG);
        white = Texture.white();
        vao = glGenVertexArrays();
        vbo = glGenBuffers();
        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, (long) FLOATS * 4 * 6 * 512, GL_DYNAMIC_DRAW);
        int stride = FLOATS * 4;
        glVertexAttribPointer(0, 2, GL_FLOAT, false, stride, 0);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(1, 2, GL_FLOAT, false, stride, 2 * 4L);
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(2, 4, GL_FLOAT, false, stride, 4 * 4L);
        glEnableVertexAttribArray(2);
        glBindVertexArray(0);
    }

    public void begin(int width, int height) {
        this.width = width;
        this.height = height;
        projection.identity().ortho(0, width, height, 0, -1, 1);
        solidCount = 0;
        for (TextBatch b : textBatches.values()) b.reset();

        glDisable(GL_DEPTH_TEST);
        glDisable(GL_CULL_FACE);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
    }

    private void vertex(float[] buf, int index, float x, float y, float u, float v,
                        float r, float g, float b, float a) {
        int o = index * FLOATS;
        buf[o] = x;
        buf[o + 1] = y;
        buf[o + 2] = u;
        buf[o + 3] = v;
        buf[o + 4] = r;
        buf[o + 5] = g;
        buf[o + 6] = b;
        buf[o + 7] = a;
    }

    public void rect(float x, float y, float w, float h, float r, float g, float b, float a) {
        if (w <= 0 || h <= 0 || a <= 0) return;
        if (solidCount + 6 * FLOATS > solid.length) {
            float[] n = new float[Math.max(solid.length * 2, solidCount + 6 * FLOATS)];
            System.arraycopy(solid, 0, n, 0, solidCount);
            solid = n;
        }
        int i = solidCount / FLOATS;
        vertex(solid, i, x, y, 0, 0, r, g, b, a);
        vertex(solid, i + 1, x + w, y, 1, 0, r, g, b, a);
        vertex(solid, i + 2, x + w, y + h, 1, 1, r, g, b, a);
        vertex(solid, i + 3, x, y, 0, 0, r, g, b, a);
        vertex(solid, i + 4, x + w, y + h, 1, 1, r, g, b, a);
        vertex(solid, i + 5, x, y + h, 0, 1, r, g, b, a);
        solidCount += 6 * FLOATS;
    }

    public void line(float x1, float y1, float x2, float y2, float thickness,
                     float r, float g, float b, float a) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.0001f) return;
        float nx = -dy / len * thickness * 0.5f;
        float ny = dx / len * thickness * 0.5f;
        if (solidCount + 6 * FLOATS > solid.length) {
            float[] n = new float[Math.max(solid.length * 2, solidCount + 6 * FLOATS)];
            System.arraycopy(solid, 0, n, 0, solidCount);
            solid = n;
        }
        int i = solidCount / FLOATS;
        vertex(solid, i, x1 + nx, y1 + ny, 0, 0, r, g, b, a);
        vertex(solid, i + 1, x2 + nx, y2 + ny, 0, 0, r, g, b, a);
        vertex(solid, i + 2, x2 - nx, y2 - ny, 0, 0, r, g, b, a);
        vertex(solid, i + 3, x1 + nx, y1 + ny, 0, 0, r, g, b, a);
        vertex(solid, i + 4, x2 - nx, y2 - ny, 0, 0, r, g, b, a);
        vertex(solid, i + 5, x1 - nx, y1 - ny, 0, 0, r, g, b, a);
        solidCount += 6 * FLOATS;
    }

    public void circle(float cx, float cy, float radius, float thickness,
                       float r, float g, float b, float a) {
        int seg = 48;
        float prevX = cx + radius;
        float prevY = cy;
        for (int i = 1; i <= seg; i++) {
            float ang = (float) (Math.PI * 2 * i / seg);
            float x = cx + (float) Math.cos(ang) * radius;
            float y = cy + (float) Math.sin(ang) * radius;
            line(prevX, prevY, x, y, thickness, r, g, b, a);
            prevX = x;
            prevY = y;
        }
    }

    public float text(Font font, String text, float x, float y, float scale,
                      float r, float g, float b, float a) {
        TextBatch batch = textBatches.computeIfAbsent(font, TextBatch::new);
        float penX = x;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n') continue;
            Font.Glyph gl = font.glyph(c);
            if (gl.visible) {
                float gx = penX + gl.offsetX * scale;
                float gy = y + gl.offsetY * scale;
                float gw = gl.width * scale;
                float gh = gl.height * scale;
                batch.ensure(6 * FLOATS);
                int idx = batch.count / FLOATS;
                vertex(batch.data, idx, gx, gy, gl.u0, gl.v0, r, g, b, a);
                vertex(batch.data, idx + 1, gx + gw, gy, gl.u1, gl.v0, r, g, b, a);
                vertex(batch.data, idx + 2, gx + gw, gy + gh, gl.u1, gl.v1, r, g, b, a);
                vertex(batch.data, idx + 3, gx, gy, gl.u0, gl.v0, r, g, b, a);
                vertex(batch.data, idx + 4, gx + gw, gy + gh, gl.u1, gl.v1, r, g, b, a);
                vertex(batch.data, idx + 5, gx, gy + gh, gl.u0, gl.v1, r, g, b, a);
                batch.count += 6 * FLOATS;
            }
            penX += gl.advance * scale;
        }
        return penX - x;
    }

    public float textCentered(Font font, String text, float cx, float y, float scale,
                              float r, float g, float b, float a) {
        float w = font.measure(text, scale);
        text(font, text, cx - w / 2, y, scale, r, g, b, a);
        return w;
    }

    public float textRight(Font font, String text, float right, float y, float scale,
                           float r, float g, float b, float a) {
        float w = font.measure(text, scale);
        text(font, text, right - w, y, scale, r, g, b, a);
        return w;
    }

    public void textBlock(Font font, String text, float x, float y, float maxWidth, float scale,
                          float lineGap, float r, float g, float b, float a) {
        String[] paragraphs = text.split("\n");
        float penY = y;
        for (String paragraph : paragraphs) {
            StringBuilder line = new StringBuilder();
            String[] words = paragraph.split(" ");
            for (String word : words) {
                String candidate = line.length() == 0 ? word : line + " " + word;
                if (font.measure(candidate, scale) > maxWidth && line.length() > 0) {
                    text(font, line.toString(), x, penY, scale, r, g, b, a);
                    penY += font.lineHeight() * scale + lineGap;
                    line.setLength(0);
                    line.append(word);
                } else {
                    line.setLength(0);
                    line.append(candidate);
                }
            }
            if (line.length() > 0) {
                text(font, line.toString(), x, penY, scale, r, g, b, a);
                penY += font.lineHeight() * scale + lineGap;
            }
        }
    }

    private void drawBatches() {
        shader.use();
        shader.set("uProj", projection);
        shader.set("uTex", 0);
        glBindVertexArray(vao);

        if (solidCount > 0) {
            shader.set("uUseTex", 0);
            upload(solid, solidCount);
            glDrawArrays(GL_TRIANGLES, 0, solidCount / FLOATS);
        }

        for (TextBatch batch : textBatches.values()) {
            if (batch.count == 0) continue;
            batch.font.texture().bind(GL_TEXTURE0);
            shader.set("uUseTex", 1);
            upload(batch.data, batch.count);
            glDrawArrays(GL_TRIANGLES, 0, batch.count / FLOATS);
        }

        glBindVertexArray(0);
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    public void flush() {
        drawBatches();
        solidCount = 0;
        for (TextBatch b : textBatches.values()) b.reset();
    }

    public void end() {
        flush();
        glEnable(GL_DEPTH_TEST);
        glEnable(GL_CULL_FACE);
    }

    private void upload(float[] data, int floats) {
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        FloatBuffer fb = MemoryUtil.memAllocFloat(floats);
        fb.put(data, 0, floats).flip();
        glBufferData(GL_ARRAY_BUFFER, fb, GL_DYNAMIC_DRAW);
        MemoryUtil.memFree(fb);
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    @Override
    public void close() {
        shader.dispose();
        white.dispose();
        glDeleteBuffers(vbo);
        glDeleteVertexArrays(vao);
    }
}
