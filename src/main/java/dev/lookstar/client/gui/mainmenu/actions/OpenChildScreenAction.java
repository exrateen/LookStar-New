package dev.lookstar.client.gui.mainmenu.actions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.util.function.Function;

public class OpenChildScreenAction implements MenuAction {

    private final Function<Screen, Screen> factory;

    public OpenChildScreenAction(Function<Screen, Screen> factory) {
        this.factory = factory;
    }

    @Override
    public void perform(Screen parent) {
        Minecraft.getInstance().setScreen(factory.apply(parent));
    }
}
