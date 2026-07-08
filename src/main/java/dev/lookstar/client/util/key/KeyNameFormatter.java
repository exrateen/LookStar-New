package dev.lookstar.client.util.key;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

public class KeyNameFormatter {
    private static final Map<Integer, String> CUSTOM_NAMES = new HashMap<>();

    static {
        CUSTOM_NAMES.put(GLFW.GLFW_KEY_LEFT_CONTROL, "LCTRL");
        CUSTOM_NAMES.put(GLFW.GLFW_KEY_RIGHT_CONTROL, "RCTRL");
        CUSTOM_NAMES.put(GLFW.GLFW_KEY_LEFT_SHIFT, "LSHIFT");
        CUSTOM_NAMES.put(GLFW.GLFW_KEY_RIGHT_SHIFT, "RSHIFT");
        CUSTOM_NAMES.put(GLFW.GLFW_KEY_LEFT_ALT, "LALT");
        CUSTOM_NAMES.put(GLFW.GLFW_KEY_RIGHT_ALT, "RALT");
        CUSTOM_NAMES.put(GLFW.GLFW_KEY_PRINT_SCREEN, "PRTSC");
        CUSTOM_NAMES.put(GLFW.GLFW_KEY_CAPS_LOCK, "CAPS");
        CUSTOM_NAMES.put(GLFW.GLFW_KEY_BACKSPACE, "BACK");
        CUSTOM_NAMES.put(GLFW.GLFW_KEY_INSERT, "INS");
        CUSTOM_NAMES.put(GLFW.GLFW_KEY_DELETE, "DEL");
        CUSTOM_NAMES.put(GLFW.GLFW_KEY_PAGE_UP, "PGUP");
        CUSTOM_NAMES.put(GLFW.GLFW_KEY_PAGE_DOWN, "PGDN");
        CUSTOM_NAMES.put(GLFW.GLFW_KEY_KP_ENTER, "NP_ENT");

        CUSTOM_NAMES.put(InputBindCode.fromMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT), "LMB");
        CUSTOM_NAMES.put(InputBindCode.fromMouseButton(GLFW.GLFW_MOUSE_BUTTON_RIGHT), "RMB");
        CUSTOM_NAMES.put(InputBindCode.fromMouseButton(GLFW.GLFW_MOUSE_BUTTON_MIDDLE), "MMB");
        CUSTOM_NAMES.put(InputBindCode.fromMouseButton(GLFW.GLFW_MOUSE_BUTTON_4), "M4");
        CUSTOM_NAMES.put(InputBindCode.fromMouseButton(GLFW.GLFW_MOUSE_BUTTON_5), "M5");
        CUSTOM_NAMES.put(InputBindCode.fromMouseButton(GLFW.GLFW_MOUSE_BUTTON_6), "M6");
        CUSTOM_NAMES.put(InputBindCode.fromMouseButton(GLFW.GLFW_MOUSE_BUTTON_7), "M7");
        CUSTOM_NAMES.put(InputBindCode.fromMouseButton(GLFW.GLFW_MOUSE_BUTTON_8), "M8");
    }

    public static String getKeyName(int keyCode, boolean isMouse) {
        if (!isMouse && keyCode <= 0) return "NONE";

        if (CUSTOM_NAMES.containsKey(keyCode)) {
            return CUSTOM_NAMES.get(keyCode);
        }

        try {
            int cleanCode = (isMouse && keyCode < 0) ? InputBindCode.toMouseButton(keyCode) : keyCode;

            InputConstants.Key key = isMouse
                    ? InputConstants.Type.MOUSE.getOrCreate(cleanCode)
                    : InputConstants.Type.KEYSYM.getOrCreate(cleanCode);

            String name = key.getDisplayName().getString().toUpperCase();

            if (name.isEmpty()) return "ID:" + keyCode;

            return name;
        } catch (Exception e) {
            if (isMouse && keyCode < 0) {
                return "M" + (InputBindCode.toMouseButton(keyCode) + 1);
            }
            String glfwName = GLFW.glfwGetKeyName(keyCode, 0);
            return (glfwName != null ? glfwName : "ID:" + keyCode).toUpperCase();
        }
    }

    public static String getKeyName(int keyCode) {
        return getKeyName(keyCode, keyCode < 0);
    }
}
