package dev.lookstar.client.util.key;

import org.lwjgl.glfw.GLFW;

public final class InputBindCode {
    private static final int MOUSE_BUTTON_OFFSET = 100;

    private InputBindCode() {
    }

    public static int fromMouseButton(int mouseButton) {
        return mouseButton - MOUSE_BUTTON_OFFSET;
    }

    public static int toMouseButton(int bindCode) {
        return bindCode + MOUSE_BUTTON_OFFSET;
    }

    public static boolean isMouseButton(int bindCode) {
        return bindCode < 0;
    }

    public static boolean isPressed(long windowHandle, int bindCode) {
        if (bindCode == 0) {
            return false;
        }

        if (isMouseButton(bindCode)) {
            return GLFW.glfwGetMouseButton(windowHandle, toMouseButton(bindCode)) == GLFW.GLFW_PRESS;
        }

        return GLFW.glfwGetKey(windowHandle, bindCode) == GLFW.GLFW_PRESS;
    }
}
