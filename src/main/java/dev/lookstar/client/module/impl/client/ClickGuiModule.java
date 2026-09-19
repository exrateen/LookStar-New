package dev.lookstar.client.module.impl.client;

import dev.lookstar.client.gui.clickgui.ClickGuiScreen;
import dev.lookstar.client.gui.csgui.CsGuiScreen;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.KeyBindSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.util.sound.GuiSoundPlayer;
import org.lwjgl.glfw.GLFW;

@ModuleMetadata(name = "ClickGui", description = "Открывает главное меню настроек клиента", category = ModuleCategory.CLIENT)
public class ClickGuiModule extends ClientModule {

    public static ClickGuiModule INSTANCE;

    public final KeyBindSetting key = new KeyBindSetting("Бинд", GLFW.GLFW_KEY_RIGHT_SHIFT, true);

    public final ModeSetting guiType = new ModeSetting("Стиль GUI", "Modern", "Modern","CS:GO");

    public final BooleanSetting guiSounds = new BooleanSetting("Звуки GUI", true);
    public final BooleanSetting toggleSounds = new BooleanSetting("Звуки модулей", true);
    public final NumberSetting guiVolume = new NumberSetting("Громкость GUI", 0, 50, 100);
    public final NumberSetting moduleVolume = new NumberSetting("Громкость Модулей", 0, 50, 100);
    public final ModeSetting soundMode = new ModeSetting("Звук модуля", "sound8", "sound", "sound2", "sound3", "sound4","sound5","sound6", "sound7","sound8");

    public ClickGuiModule() {
        INSTANCE = this;
        addSettings(key, guiType, soundMode, toggleSounds, guiVolume,moduleVolume, guiSounds);
    }

    @Override
    public void toggle() {
        if (mc.screen instanceof ClickGuiScreen || mc.screen instanceof CsGuiScreen) {
            mc.setScreen(null);
        } else {
            boolean csgo = guiType.getCurrentMode().equals("CS:GO");
            mc.setScreen(csgo ? new CsGuiScreen() : new ClickGuiScreen());
            GuiSoundPlayer.playGuiSound(true);
        }
    }

    @Override
    public void onEnable() {
    }
}