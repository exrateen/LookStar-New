package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.KeyBindSetting;

/**
 * Автор exrateen
 * Дата создания: 05.08.2026, в 15:24
 */
@ModuleMetadata(name = "SpecBind", description = "Пишет спек по бинду", category = ModuleCategory.UTILITIES)
public class SpecBindModule extends ClientModule {

    private final KeyBindSetting bind = new KeyBindSetting("Бинд", 67);
    private static final BooleanSetting nick = new BooleanSetting("Писать и ник", false);

    private long lastUse = 0;
    private static final long COOLDOWN = 1000;


    public  SpecBindModule() {
        addSettings(bind,nick);
    }

    @SubscribeEvent
    private void onTick(ClientTickEvent event) {
        if (!this.isState() || mc.player == null || mc.screen != null) return;

        long window = mc.getWindow().handle();

        if (bind.isPressed(window)) {
            long currentTime = System.currentTimeMillis();

            if (currentTime - lastUse >= COOLDOWN) {
                lastUse = currentTime;
                if (!nick.isEnabled()) {
                    mc.player.connection.sendChat("!spec");
                } else {
                    mc.player.connection.sendChat("!spec " + mc.getGameProfile().name());
                }
            }
        }
    }
}
