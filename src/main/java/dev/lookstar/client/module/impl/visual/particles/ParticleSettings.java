package dev.lookstar.client.module.impl.visual.particles;

import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.MultiBooleanSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;

public record ParticleSettings(
        MultiBooleanSetting particleTypes,
        BooleanSetting physics,
        ModeSetting glowMode,
        NumberSetting glowIntensity,
        NumberSetting spread,
        NumberSetting speed,
        NumberSetting lifeTime,
        NumberSetting size,
        BooleanSetting randomColor,
        ColorSetting color) {
}
