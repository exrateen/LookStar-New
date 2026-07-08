package dev.lookstar.client.util.server;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;


public class ServerMatcher {
    private static final Minecraft mc = Minecraft.getInstance();

    public static String getCurrentServerIP() {
        if (mc.isSingleplayer()) return "Singleplayer";

        ServerData serverData = mc.getCurrentServer();
        if (serverData != null) {
            return serverData.ip.toLowerCase();
        }
        return "Unknown";
    }

    public static boolean isOnServer(String ipPart) {
        return getCurrentServerIP().contains(ipPart.toLowerCase());
    }
}
