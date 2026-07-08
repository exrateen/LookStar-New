package dev.lookstar.client.gui.mainmenu.actions;

import net.minecraft.client.gui.screens.Screen;

public class OpenModMenuScreenAction implements MenuAction {
    @Override
    public void perform(Screen parent) {
        try {
            Class<?> clazz = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
            java.lang.reflect.Constructor<?> constructor = clazz.getConstructor(Screen.class);
            net.minecraft.client.Minecraft.getInstance().setScreen((Screen) constructor.newInstance(parent));
        } catch (Exception ignored) {
        }
    }
}
