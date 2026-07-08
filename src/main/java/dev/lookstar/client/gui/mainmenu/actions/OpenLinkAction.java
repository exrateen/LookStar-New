package dev.lookstar.client.gui.mainmenu.actions;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Util;

public class OpenLinkAction implements MenuAction {

    private final String uri;

    public OpenLinkAction(String uri) {
        this.uri = uri;
    }

    @Override
    public void perform(Screen parent) {
        Util.getPlatform().openUri(uri);
    }
}
