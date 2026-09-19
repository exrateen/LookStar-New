package dev.lookstar.client.module.impl.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.gui.clickgui.ClickGuiStyle;
import dev.lookstar.client.hud.HudColors;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.theme.ThemeManager;

import java.awt.*;

@ModuleMetadata(name = "Theme", description = "Позволяет настраивать цвета и визуальную тему интерфейса клиента", category = ModuleCategory.CLIENT)
public class ThemeModule extends ClientModule {

    public ModeSetting guiMode = new ModeSetting("GUI Theme", "OldClassic", "Classic", "OldClassic", "Neon", "Toxic", "Vampire", "Midnight", "Sky", "Custom");
    public ModeSetting hudMode = new ModeSetting("HUD Theme", "Classic", "Classic", "OldClassic", "Neon", "Toxic", "Vampire", "Midnight", "Sky", "Custom");

    public ColorSetting customHud1 = new ColorSetting("HUD Primary", new Color(0, 255, 255));
    public ColorSetting customHud2 = new ColorSetting("HUD Secondary", new Color(0, 150, 255));
    public ColorSetting customHudGradTop = new ColorSetting("HUD Grad Top", new Color(75, 75, 80));
    public ColorSetting customHudGradBot = new ColorSetting("HUD Grad Bot", new Color(30, 30, 32));

    public ColorSetting customGuiBg = new ColorSetting("ModuleCategoryPanel Background", new Color(20, 20, 20));
    public ColorSetting customGuiOutline = new ColorSetting("ModuleCategoryPanel Outline", new Color(45, 45, 45));

    public ColorSetting customGradOnTop = new ColorSetting("Button On Top", new Color(75, 75, 80));
    public ColorSetting customGradOnBot = new ColorSetting("Button On Bot", new Color(30, 30, 32));

    public ColorSetting customToggleOn = new ColorSetting("Toggle On Color", new Color(0, 255, 100));
    public ColorSetting customToggleOff = new ColorSetting("Toggle Off Color", new Color(60, 60, 60));

    public ColorSetting customTextColor = new ColorSetting("Main Text", new Color(255, 255, 255));
    public ColorSetting customTextDim = new ColorSetting("Dimmed Text", new Color(160, 160, 160));

    public ThemeModule() {
        addSettings(guiMode, hudMode, customHud1, customHud2, customHudGradTop, customHudGradBot, customGuiBg, customGuiOutline, customGradOnTop, customGradOnBot, customToggleOn, customToggleOff, customTextColor, customTextDim);
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent e) {
        if (e.getStage() != LocalPlayerTickEvent.Stage.PRE) return;

        ThemeManager tm = LookStarClient.getInstance().getThemeManager();
        ThemeManager.CustomTheme ct = tm.customTheme;

        ct.hud1 = customHud1.getColor().getRGB();
        ct.hud2 = customHud2.getColor().getRGB();
        ct.bg = customGuiBg.getColor().getRGB();
        ct.outline = customGuiOutline.getColor().getRGB();
        ct.gradOn1 = customGradOnTop.getColor().getRGB();
        ct.gradOn2 = customGradOnBot.getColor().getRGB();
        ct.gradOff1 = new Color(ct.bg).brighter().getRGB();
        ct.gradOff2 = ct.bg;
        ct.toggleOn = customToggleOn.getColor().getRGB();
        ct.toggleOff = customToggleOff.getColor().getRGB();
        ct.textColor = customTextColor.getColor().getRGB();
        ct.textDim = customTextDim.getColor().getRGB();

        tm.setCombinedTheme(guiMode.getCurrentMode(), hudMode.getCurrentMode());

        ClickGuiStyle.update(tm);
        ClickGuiStyle.HUD_COLOR_1 = customHud1.getColor().getRGB();
        ClickGuiStyle.HUD_COLOR_2 = customHud2.getColor().getRGB();
        ClickGuiStyle.HUD_GRAD_TOP = customHudGradTop.getColor().getRGB();
        ClickGuiStyle.HUD_GRAD_BOT = customHudGradBot.getColor().getRGB();
        HudColors.update(tm);
    }
}
