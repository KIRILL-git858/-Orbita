package orbita.core;

import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;

import java.nio.IntBuffer;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.system.MemoryUtil.NULL;

public final class Window {
    private long handle;
    private int width;
    private int height;
    private boolean visible;

    public Window(String title, int width, int height, boolean visible) {
        this.width = width;
        this.height = height;
        this.visible = visible;

        GLFWErrorCallback.createPrint(System.err).set();
        if (!glfwInit()) {
            throw new IllegalStateException("Не удалось инициализировать GLFW");
        }
        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);
        glfwWindowHint(GLFW_SAMPLES, 4);
        glfwWindowHint(GLFW_VISIBLE, visible ? GLFW_TRUE : GLFW_FALSE);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);

        handle = glfwCreateWindow(width, height, title, NULL, NULL);
        if (handle == NULL) {
            glfwTerminate();
            throw new IllegalStateException("Не удалось создать окно OpenGL 3.3");
        }

        GLFWVidMode vid = glfwGetVideoMode(glfwGetPrimaryMonitor());
        if (vid != null) {
            glfwSetWindowPos(handle, (vid.width() - width) / 2, (vid.height() - height) / 2);
        }

        glfwMakeContextCurrent(handle);
        glfwSwapInterval(1);
        GL.createCapabilities();

        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer fbw = stack.mallocInt(1);
            IntBuffer fbh = stack.mallocInt(1);
            glfwGetFramebufferSize(handle, fbw, fbh);
            this.width = fbw.get(0);
            this.height = fbh.get(0);
        }

        Input.attach(handle);

        glfwSetFramebufferSizeCallback(handle, (win, w, h) -> {
            this.width = Math.max(1, w);
            this.height = Math.max(1, h);
        });
    }

    public long handle() {
        return handle;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public boolean shouldClose() {
        return glfwWindowShouldClose(handle);
    }

    public void requestClose() {
        glfwSetWindowShouldClose(handle, true);
    }

    public void pollEvents() {
        glfwPollEvents();
    }

    public void swapBuffers() {
        glfwSwapBuffers(handle);
    }

    public void show() {
        if (!visible) {
            glfwShowWindow(handle);
            visible = true;
        }
    }

    public void destroy() {
        glfwDestroyWindow(handle);
        glfwTerminate();
        GLFWErrorCallback cb = glfwSetErrorCallback(null);
        if (cb != null) cb.free();
    }

    public double time() {
        return glfwGetTime();
    }

    public void setTitle(String title) {
        glfwSetWindowTitle(handle, title);
    }

    public void iconify() {
        glfwIconifyWindow(handle);
    }

    public static void checkGlError(String where) {
        int err = glGetError();
        if (err != 0) {
            throw new IllegalStateException("OpenGL error 0x" + Integer.toHexString(err) + " в " + where);
        }
    }
}
