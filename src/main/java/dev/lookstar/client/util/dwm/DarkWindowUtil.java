package dev.lookstar.client.util.dwm;

import com.mojang.blaze3d.platform.Window;
import com.sun.jna.Memory;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.platform.win32.WinUser;
import dev.lookstar.client.LookStarClient;
import org.lwjgl.glfw.GLFWNativeWin32;

public class DarkWindowUtil {

    public static void applyDarkMode(Window window) {
        if (!System.getProperty("os.name").toLowerCase().contains("win")) {
            return;
        }

        try {
            long glfwWindowHandle = window.handle();
            long hwndLong = GLFWNativeWin32.glfwGetWin32Window(glfwWindowHandle);

            if (hwndLong == 0) return;

            WinDef.HWND hwnd = new WinDef.HWND(new Pointer(hwndLong));

            Memory darkModeValue = new Memory(4);
            darkModeValue.setInt(0, 1);

            DwmNative.INSTANCE.DwmSetWindowAttribute(hwnd, DwmNative.DWMWA_USE_IMMERSIVE_DARK_MODE, darkModeValue, new WinDef.DWORD(4));

            User32.INSTANCE.SetWindowPos(hwnd, null, 0, 0, 0, 0, WinUser.SWP_NOMOVE | WinUser.SWP_NOSIZE | WinUser.SWP_NOZORDER | WinUser.SWP_FRAMECHANGED);
        } catch (Exception e) {
            LookStarClient.LOGGER.error("Failed to apply dark mode to window header", e);
        }
    }
}