package dev.lookstar.client.module.api;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.hud.notifications.NotificationType;
import dev.lookstar.client.util.sound.GuiSoundPlayer;

/**
 * Автор exrateen
 * Дата создания: 22.06.2026, в 10:40
 */
public class ModuleEffectHandler {
    public static void handle(ClientModule module, boolean enabled) {
        GuiSoundPlayer.playToggleSound(enabled);

        LookStarClient.getInstance().getNotificationManager().post(
                module.getName(),
                module.getName() + " was " + (enabled ? "enabled" : "disabled"),
                enabled ? NotificationType.ENABLE : NotificationType.DISABLE
        );


    }
}