package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;

import java.awt.*;

@ModuleMetadata(name = "ChinaHat", description = "Рисует декоративную шляпу над головой игрока", category = ModuleCategory.VISUAL)
public class ChinaHatModule extends ClientModule {
    private static ChinaHatModule instance;
    public final ColorSetting color1 = new ColorSetting("Цвет 1", new Color(131, 166, 232, 100));
    public final ColorSetting color2 = new ColorSetting("Цвет 2", new Color(100, 200, 255, 100));
    public final NumberSetting speedanim = new NumberSetting("Скорость анимации", 0.01, 0.05, 10.0);
    public final BooleanSetting self = new BooleanSetting("На себя", true);
    public final BooleanSetting friends = new BooleanSetting("На друзей", true);
    public final BooleanSetting onlyF5 = new BooleanSetting("Только F5", true);

    public ChinaHatModule() {
        instance = this;
        addSettings(color1, color2, speedanim, self, friends, onlyF5);
    }

    public static ChinaHatModule getInstance() {
        return ChinaHatModule.instance;
    }
}
