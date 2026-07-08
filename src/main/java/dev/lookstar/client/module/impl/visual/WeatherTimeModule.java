package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.BiomePrecipitationEvent;
import dev.lookstar.client.event.payload.game.DayTimeUpdateEvent;
import dev.lookstar.client.event.payload.game.RainLevelEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.world.level.biome.Biome;


@ModuleMetadata(name = "WeatherTime", description = "Фиксирует клиентские погоду и время суток", category = ModuleCategory.VISUAL)
public class WeatherTimeModule extends ClientModule {

    public ModeSetting mode = new ModeSetting("Mode", "Rain", "Rain", "Snow", "Off");
    public BooleanSetting changeTime = new BooleanSetting("Change Time", false);
    public NumberSetting time = new NumberSetting("Time", 0, 12, 24);

    public WeatherTimeModule() {
        addSettings(mode, changeTime, time);
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent event) {
        if (mc.level == null) return;

        if (changeTime.isEnabled()) {
            long targetTicks = (long) (time.getCurrent() * 1000L);
            mc.level.getLevelData().setDayTime(targetTicks);
        }
    }

    @SubscribeEvent
    public void onRainLevel(RainLevelEvent event) {
        switch (mode.getCurrentMode()) {
            case "Rain", "Snow" -> event.setRainLevel(1.0f);
            case "Off" -> event.setRainLevel(0.0f);
        }
    }

    @SubscribeEvent
    public void onBiomePrecipitation(BiomePrecipitationEvent event) {
        switch (mode.getCurrentMode()) {
            case "Snow" -> event.setPrecipitation(Biome.Precipitation.SNOW);
            case "Rain" -> event.setPrecipitation(Biome.Precipitation.RAIN);
        }
    }

    @SubscribeEvent
    public void onDayTimeUpdate(DayTimeUpdateEvent event) {
        if (!changeTime.isEnabled()) {
            return;
        }

        long customTime = (long) (time.getCurrent() * 1000L);
        if (event.getTime() != customTime) {
            event.cancel();
        }
    }
}
