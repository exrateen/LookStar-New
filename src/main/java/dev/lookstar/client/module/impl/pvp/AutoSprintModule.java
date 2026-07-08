package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;


@ModuleMetadata(name = "AutoSprint", description = "Автоматически включает спринт во время движения", category = ModuleCategory.PVP)
public class AutoSprintModule extends ClientModule {

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent event) {
        if (mc.player != null) {
            mc.options.keySprint.setDown(mc.player.tickCount > 3);
        }
    }
}
