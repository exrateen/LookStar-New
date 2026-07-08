package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.util.math.ElapsedTimer;

@ModuleMetadata(name = "AutoNear", description = "Периодически отправляет /near max для поиска игроков рядом", category = ModuleCategory.PVP)
public class AutoNear extends ClientModule {

    private final ElapsedTimer counter = new ElapsedTimer();
    public NumberSetting delay = new NumberSetting("Задержка (sec)", 1.0, 5.0, 600.0);

    public AutoNear() {
        addSettings(delay);
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent e) {
        if (mc.player == null) return;

        long delayMs = (long) (delay.getValue() * 1000L);

        if (counter.passedMs(delayMs)) {
            mc.player.connection.sendCommand("near max");
            counter.reset();
        }
    }
}
