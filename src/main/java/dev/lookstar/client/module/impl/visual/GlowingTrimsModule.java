package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.ArmorLightEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;

@ModuleMetadata(name = "GlowingTrims", description = "Делает броню и предметы в руках ярче", category = ModuleCategory.VISUAL)
public class GlowingTrimsModule extends ClientModule {

    @SubscribeEvent
    public void onArmorLight(ArmorLightEvent event) {
        event.setLight(15728880);
    }
}
