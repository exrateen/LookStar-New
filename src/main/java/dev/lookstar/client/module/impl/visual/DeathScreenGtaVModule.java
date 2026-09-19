package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.DeathScreenInitEvent;
import dev.lookstar.client.gui.screen.WastedScreen;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.client.Minecraft;

@ModuleMetadata(name = "DeathScreenGtaV", description = "GTA V стиль экрана смерти", category = ModuleCategory.VISUAL)
public class DeathScreenGtaVModule extends ClientModule {

    public final NumberSetting textureDelay = new NumberSetting("Задержка текстуры (сек)", 0, 2.50, 10);
    public final NumberSetting soundVolume = new NumberSetting("Громкость звука", 0, 1, 1);

    public DeathScreenGtaVModule() {
        addSettings(textureDelay, soundVolume);
    }

    @SubscribeEvent
    public void onDeathScreenInit(DeathScreenInitEvent event) {
        event.cancel();
        Minecraft.getInstance().setScreen(new WastedScreen(event.isHardcore(), textureDelay.getValue(), soundVolume.getValue()));
    }
}
