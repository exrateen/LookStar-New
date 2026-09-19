package dev.lookstar.client.module.impl.client;

import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;

import java.awt.*;

@ModuleMetadata(name = "MainMenu", description = "Настройка фона главного меню", category = ModuleCategory.CLIENT)
public class MainMenuModule extends ClientModule {

    public ModeSetting background = new ModeSetting("Background", "Old", "Old", "New");
    public ColorSetting accentColor = new ColorSetting("Accent Color", new Color(132, 123, 217)).setVisible(() -> background.is("New"));
    public ColorSetting baseColor1 = new ColorSetting("Base Color 1", new Color(18, 18, 57)).setVisible(() -> background.is("New"));
    public ColorSetting baseColor2 = new ColorSetting("Base Color 2", new Color(29, 29, 77)).setVisible(() -> background.is("New"));
    public NumberSetting speed = new NumberSetting("Speed", 0.0, 1.0, 3.0).setVisible(() -> background.is("New"));
    public NumberSetting alpha = new NumberSetting("Alpha", 0.0, 1.0, 1.0).setVisible(() -> background.is("New"));

    public MainMenuModule() {
        addSettings(background, accentColor, baseColor1, baseColor2, speed, alpha);
    }
}
