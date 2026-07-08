package dev.lookstar.client.gui.mainmenu.actions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public class ExitGameAction implements MenuAction {
    @Override
    public void perform(Screen parent) {
        Minecraft.getInstance().stop();
    }
}
