package orbita.render;

import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

public final class Mesh implements AutoCloseable {
    public static final int FLOATS_PER_VERTEX = 11;

    private final int vao;
    private final int vbo;
    private final int ebo;
    private int count;
    private int mode;
    private boolean dynamic;
    private int capacity;

    public Mesh(float[] vertices, int[] indices, int mode) {
        this(vertices, indices, mode, false);
    }

    public Mesh(float[] vertices, int[] indices, int mode, boolean dynamic) {
        this.mode = mode;
        this.dynamic = dynamic;
        this.count = (indices == null || indices.length == 0)
                ? vertices.length / FLOATS_PER_VERTEX
                : indices.length;
        this.capacity = vertices.length;

        vao = glGenVertexArrays();
        glBindVertexArray(vao);

        vbo = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        upload(vertices);
        glVertexAttribPointer(0, 3, GL_FLOAT, false, FLOATS_PER_VERTEX * 4, 0);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(1, 3, GL_FLOAT, false, FLOATS_PER_VERTEX * 4, 3 * 4L);
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(2, 2, GL_FLOAT, false, FLOATS_PER_VERTEX * 4, 6 * 4L);
        glEnableVertexAttribArray(2);
        glVertexAttribPointer(3, 3, GL_FLOAT, false, FLOATS_PER_VERTEX * 4, 8 * 4L);
        glEnableVertexAttribArray(3);

        if (indices != null && indices.length > 0) {
            ebo = glGenBuffers();
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ebo);
            IntBuffer ib = MemoryUtil.memAllocInt(indices.length);
            ib.put(indices).flip();
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, ib, GL_STATIC_DRAW);
            MemoryUtil.memFree(ib);
        } else {
            ebo = 0;
        }

        glBindVertexArray(0);
    }

    private void upload(float[] vertices) {
        FloatBuffer fb = MemoryUtil.memAllocFloat(vertices.length);
        fb.put(vertices).flip();
        glBufferData(GL_ARRAY_BUFFER, fb, dynamic ? GL_DYNAMIC_DRAW : GL_STATIC_DRAW);
        MemoryUtil.memFree(fb);
    }

    public void update(float[] vertices, int vertexCount) {
        if (!dynamic) throw new IllegalStateException("Меш не помечен динамическим");
        int floats = Math.min(vertices.length, vertexCount * FLOATS_PER_VERTEX);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        FloatBuffer fb = MemoryUtil.memAllocFloat(floats);
        fb.put(vertices, 0, floats).flip();
        if (floats > capacity) {
            glBufferData(GL_ARRAY_BUFFER, fb, GL_DYNAMIC_DRAW);
            capacity = floats;
        } else {
            glBufferSubData(GL_ARRAY_BUFFER, 0, fb);
        }
        MemoryUtil.memFree(fb);
        count = vertexCount;
    }

    public void draw() {
        glBindVertexArray(vao);
        if (ebo != 0) {
            glDrawElements(mode, count, GL_UNSIGNED_INT, 0);
        } else {
            glDrawArrays(mode, 0, count);
        }
        glBindVertexArray(0);
    }

    public int vertexCount() {
        return count;
    }

    @Override
    public void close() {
        glDeleteBuffers(vbo);
        if (ebo != 0) glDeleteBuffers(ebo);
        glDeleteVertexArrays(vao);
    }
}
