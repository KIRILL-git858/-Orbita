package orbita.render;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryStack;

import java.util.HashMap;
import java.util.Map;

import static org.lwjgl.opengl.GL20.*;

public final class Shader {
    private final int program;
    private final Map<String, Integer> uniforms = new HashMap<>();

    public Shader(String name, String vertex, String fragment) {
        int vs = compile(name + ".vert", vertex, GL_VERTEX_SHADER);
        int fs = compile(name + ".frag", fragment, GL_FRAGMENT_SHADER);
        program = glCreateProgram();
        glAttachShader(program, vs);
        glAttachShader(program, fs);
        glLinkProgram(program);
        if (glGetProgrami(program, GL_LINK_STATUS) == 0) {
            throw new IllegalStateException("Ошибка линковки шейдера " + name + ":\n" + glGetProgramInfoLog(program));
        }
        glDeleteShader(vs);
        glDeleteShader(fs);
    }

    private static int compile(String label, String source, int type) {
        int id = glCreateShader(type);
        glShaderSource(id, source);
        glCompileShader(id);
        if (glGetShaderi(id, GL_COMPILE_STATUS) == 0) {
            throw new IllegalStateException("Ошибка компиляции " + label + ":\n" + glGetShaderInfoLog(id));
        }
        return id;
    }

    public void use() {
        glUseProgram(program);
    }

    private int loc(String name) {
        return uniforms.computeIfAbsent(name, n -> glGetUniformLocation(program, n));
    }

    public void set(String name, int value) {
        glUniform1i(loc(name), value);
    }

    public void set(String name, float value) {
        glUniform1f(loc(name), value);
    }

    public void set(String name, float x, float y, float z) {
        glUniform3f(loc(name), x, y, z);
    }

    public void set(String name, float x, float y, float z, float w) {
        glUniform4f(loc(name), x, y, z, w);
    }

    public void set(String name, Vector3f v) {
        glUniform3f(loc(name), v.x, v.y, v.z);
    }

    public void set(String name, Matrix4f m) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            glUniformMatrix4fv(loc(name), false, m.get(stack.mallocFloat(16)));
        }
    }

    public void dispose() {
        glDeleteProgram(program);
    }
}
