package dev.lookstar.client.gui.mainmenu.components;

import dev.lookstar.client.gui.mainmenu.actions.MenuAction;
import dev.lookstar.client.gui.mainmenu.data.MainMenuIcons;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;

public class ExitMenuButton {

    private final int width;
    private final int height;
    private final MenuAction action;
    private float hoverProgress = 0f;

    public ExitMenuButton(int width, int height, MenuAction action) {
        this.width = width;
        this.height = height;
        this.action = action;
    }

    public void draw(GuiGraphics context, float x, float y, int mx, int my) {
        boolean hovered = mx >= x && mx <= x + width && my >= y && my <= y + height;
        hoverProgress = Math.clamp(hoverProgress + (hovered ? 0.20f : -0.20f), 0, 1);

        float expand = hoverProgress * 4.0f;
        float renderX = x - expand / 2f;
        float renderY = y - expand / 2f;
        float renderW = width + expand;
        float renderH = height + expand;

        int bgColor = ColorUtil.lerpColor(0x1A444444, 0x55FF4444, hoverProgress);

        GuiRenderer.drawRoundedRect(context, renderX, renderY, renderW, renderH, 4, bgColor, false);
        GuiRenderer.drawOutline(context, renderX, renderY, renderW, renderH, 4, 1.0f, 0x33FFFFFF, false);

        float animatedFontSize = 9.0f + hoverProgress * 2.0f;
        float textOffsetY = hoverProgress * -0.5f;

        float iconWidth = MsdfTextRenderer.width(MsdfTextRenderer.MAINMENUICON, MainMenuIcons.EXIT_GAME, animatedFontSize);
        float iconX = renderX + (renderW - iconWidth) / 2f;
        float iconY = renderY + (renderH - animatedFontSize) / 2f + textOffsetY;

        MsdfTextRenderer.text(context, MsdfTextRenderer.MAINMENUICON, MainMenuIcons.EXIT_GAME, iconX, iconY, animatedFontSize, 0xFFFF5555, false);
    }

    public boolean contains(float x, float y, float px, float py) {
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }

    public void trigger(net.minecraft.client.gui.screens.Screen parent) {
        if (action != null) action.perform(parent);
    }
}
