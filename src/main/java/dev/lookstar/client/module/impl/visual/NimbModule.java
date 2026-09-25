package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;

import java.awt.*;

@ModuleMetadata(name = "Nimb", description = "Рисует светящийся нимб над головой игрока", category = ModuleCategory.VISUAL)
public class NimbModule extends ClientModule {
    private static NimbModule instance;
    public final ColorSetting color1 = new ColorSetting("Цвет 1", new Color(255, 220, 100, 150));
    public final ColorSetting color2 = new ColorSetting("Цвет 2", new Color(255, 150, 50, 150));
    public final NumberSetting height = new NumberSetting("Высота", 0.5, 0.5, 1.5);
    public final NumberSetting radius = new NumberSetting("Размер", 0.1, 0.32, 0.8);
    public final NumberSetting thickness = new NumberSetting("Толщина", 0.01, 0.05, 0.25);
    public final NumberSetting speedanim = new NumberSetting("Скорость анимации", 0.01, 0.05, 10.0);
    public final BooleanSetting self = new BooleanSetting("На себя", true);
    public final BooleanSetting friends = new BooleanSetting("На друзей", true);
    public final BooleanSetting onlyF5 = new BooleanSetting("Только F5", true);

    public NimbModule() {
        instance = this;
        addSettings(color1, color2, height, radius, thickness, speedanim, self, friends, onlyF5);
    }

    public static NimbModule getInstance() {
        return NimbModule.instance;
    }
}
