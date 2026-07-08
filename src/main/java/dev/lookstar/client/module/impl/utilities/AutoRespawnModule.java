package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.module.setting.impl.StringSetting;
import net.minecraft.client.gui.screens.DeathScreen;

@ModuleMetadata(name = "AutoRespawn", description = "Автоматически возрождает игрока", category = ModuleCategory.UTILITIES)
public class AutoRespawnModule extends ClientModule {

    private final NumberSetting delay = new NumberSetting("Делей", 0, 1, 20);
    private final BooleanSetting sendMessage = new BooleanSetting("Отправлять", true);
    private final StringSetting text = new StringSetting("Сообщение", "/back");

    private boolean waiting;
    private long respawnTime;

    public AutoRespawnModule() {
        addSettings(delay, sendMessage, text);
    }

    @SubscribeEvent
    private void onTick(ClientTickEvent event) {

        if (mc.player == null) {
            return;
        }

        if (mc.screen instanceof DeathScreen) {
            mc.player.respawn();
            mc.setScreen(null);

            waiting = true;
            respawnTime = System.currentTimeMillis();
        }

        if (!waiting) {
            return;
        }

        long passed = System.currentTimeMillis() - respawnTime;
        long need = (long) (delay.getValue() * 1000L);

        if (passed < need) {
            return;
        }

        if (sendMessage.isEnabled()) {

            String value = text.getText();

            if (value != null && !value.isBlank()) {
                if (value.startsWith("/")) {
                    String command = value.substring(1);
                    if (!command.isBlank()) {
                        mc.player.connection.sendCommand(command);
                    }

                } else {
                    mc.player.connection.sendChat(value);
                }
            }
        }

        waiting = false;
    }
}