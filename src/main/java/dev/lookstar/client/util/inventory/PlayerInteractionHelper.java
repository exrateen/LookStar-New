package dev.lookstar.client.util.inventory;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;


public final class PlayerInteractionHelper {
    private static final Minecraft mc = Minecraft.getInstance();

    private PlayerInteractionHelper() {
    }


    public static boolean isKey(KeyMapping key) {
        if (key == null) return false;
        return isKey(key.getDefaultKey().getType(), key.getDefaultKey().getValue());
    }

    public static boolean isKey(InputConstants.Type type, int keyCode) {
        if (keyCode != -1) {
            long handle = mc.getWindow().handle();
            switch (type) {
                case KEYSYM -> {
                    return GLFW.glfwGetKey(handle, keyCode) == GLFW.GLFW_PRESS;
                }
                case MOUSE -> {
                    return GLFW.glfwGetMouseButton(handle, keyCode) == GLFW.GLFW_PRESS;
                }
            }
        }
        return false;
    }
}
