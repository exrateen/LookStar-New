package dev.lookstar.client.util.server.funtime;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.hud.notifications.NotificationType;
import dev.lookstar.client.util.lang.TranslationManager;
import dev.lookstar.client.util.server.ServerMatcher;
import net.minecraft.client.Minecraft;

/**
 * Автор exrateen
 * Дата создания: 28.08.2026, в 0:37
 */
public final class FunTimeConnect {

    private FunTimeConnect() {}

    public static void join(String serverId) {
        join(serverId,
                TranslationManager.translatePresent("lookstar.service.error.title", "Ошибка"),
                TranslationManager.translatePresent("lookstar.service.ft.wrong_server", "Эта функция доступна только на сервере FunTime!"));
    }

    public static void join(String serverId, String title, String message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        String currentIp = ServerMatcher.getCurrentServerIP();
        boolean isFunTime = currentIp.toLowerCase().contains("funtime");

        if (!isFunTime) {
            LookStarClient.getInstance().getNotificationManager().post(title, message, NotificationType.ERROR);
            return;
        }

        String num = digits(serverId);
        if (!num.isEmpty()) {
            mc.player.connection.sendCommand("an" + num);
        }
        mc.setScreen(null);
    }

    private static String digits(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isDigit(c)) b.append(c);
        }
        return b.toString();
    }
}