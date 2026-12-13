package orbita.core;

import java.util.Arrays;

import static org.lwjgl.glfw.GLFW.*;

public final class Input {
    private static Input instance;

    private final boolean[] down = new boolean[GLFW_KEY_LAST + 1];
    private final boolean[] pressed = new boolean[GLFW_KEY_LAST + 1];
    private final boolean[] released = new boolean[GLFW_KEY_LAST + 1];
    private final boolean[] mouseDown = new boolean[8];
    private final boolean[] mousePressed = new boolean[8];
    private final boolean[] mouseReleased = new boolean[8];

    private double mouseX;
    private double mouseY;
    private double lastMouseX;
    private double lastMouseY;
    private double mouseDX;
    private double mouseDY;
    private double scroll;
    private boolean dragging;

    private Input() {
    }

    public static void attach(long window) {
        if (instance == null) {
            instance = new Input();
            instance.install(window);
        }
    }

    public static Input get() {
        return instance;
    }

    private void install(long window) {
        glfwSetKeyCallback(window, (win, key, scancode, action, mods) -> {
            if (key < 0 || key > GLFW_KEY_LAST) return;
            if (action == GLFW_PRESS) {
                if (!down[key]) pressed[key] = true;
                down[key] = true;
            } else if (action == GLFW_RELEASE) {
                down[key] = false;
                released[key] = true;
            }
        });

        glfwSetMouseButtonCallback(window, (win, button, action, mods) -> {
            if (button < 0 || button >= mouseDown.length) return;
            if (action == GLFW_PRESS) {
                if (!mouseDown[button]) mousePressed[button] = true;
                mouseDown[button] = true;
                dragging = true;
            } else if (action == GLFW_RELEASE) {
                mouseDown[button] = false;
                mouseReleased[button] = true;
            }
        });

        glfwSetCursorPosCallback(window, (win, x, y) -> {
            mouseX = x;
            mouseY = y;
        });

        glfwSetScrollCallback(window, (win, xOffset, yOffset) -> scroll += yOffset);
    }

    public void beginFrame() {
        scroll = 0;
        Arrays.fill(pressed, false);
        Arrays.fill(released, false);
        Arrays.fill(mousePressed, false);
        Arrays.fill(mouseReleased, false);
        mouseDX = mouseX - lastMouseX;
        mouseDY = mouseY - lastMouseY;
        lastMouseX = mouseX;
        lastMouseY = mouseY;
    }

    public void endFrame() {
        dragging = false;
    }

    public boolean isKeyDown(int key) {
        return key >= 0 && key <= GLFW_KEY_LAST && down[key];
    }

    public boolean isKeyPressed(int key) {
        return key >= 0 && key <= GLFW_KEY_LAST && pressed[key];
    }

    public boolean isKeyReleased(int key) {
        return key >= 0 && key <= GLFW_KEY_LAST && released[key];
    }

    public boolean isMouseDown(int button) {
        return button >= 0 && button < mouseDown.length && mouseDown[button];
    }

    public boolean isMousePressed(int button) {
        return button >= 0 && button < mouseDown.length && mousePressed[button];
    }

    public boolean isMouseReleased(int button) {
        return button >= 0 && button < mouseDown.length && mouseReleased[button];
    }

    public double mouseX() {
        return mouseX;
    }

    public double mouseY() {
        return mouseY;
    }

    public double mouseDX() {
        return mouseDX;
    }

    public double mouseDY() {
        return mouseDY;
    }

    public double scroll() {
        return scroll;
    }

    public boolean anyDrag() {
        return dragging;
    }
}
