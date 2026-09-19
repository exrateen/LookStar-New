package dev.lookstar.client.gui.mainmenu.components;

import dev.lookstar.client.gui.mainmenu.actions.MenuAction;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

public class SocialLinkButton {

    private final String label;
    private final String icon;
    private final float size;
    private final MenuAction action;
    private float hoverProgress = 0f;

    public SocialLinkButton(String label, String icon, float size, MenuAction action) {
        this.label = label;
        this.icon = icon;
        this.size = size;
        this.action = action;
    }

    public void draw(GuiGraphics context, float x, float y, int mx, int my) {
        int colorNormal = 0x08FFFFFF;
        int colorHover = 0x704a205a;

        boolean hovered = mx >= x && mx <= x + size && my >= y && my <= y + size;

        hoverProgress = Math.max(0, Math.min(1, hoverProgress + (hovered ? 0.20f : -0.20f)));

        float expand = hoverProgress * 6.0f;

        float renderX = x - expand / 2f;
        float renderY = y - expand / 2f;
        float renderSize = size + expand;

        int color = ColorUtil.lerpColor(colorNormal, colorHover, hoverProgress);

        GuiRenderer.drawRoundedRect(context, renderX, renderY, renderSize, renderSize, 4, color, false);
        GuiRenderer.drawOutline(context, renderX, renderY, renderSize, renderSize, 4, 1.0f, 0x22FFFFFF, false);

        float iconFontSize = 10.0f + hoverProgress * 2.0f;
        float iconOffsetY = hoverProgress * -0.5f;

        float iconWidth = MsdfTextRenderer.width(MsdfTextRenderer.MAINMENUICON, icon, iconFontSize);

        float iconX = renderX + (renderSize - iconWidth) / 2f;
        float iconY = renderY + (renderSize - iconFontSize) / 2f + iconOffsetY;

        MsdfTextRenderer.text(context, MsdfTextRenderer.MAINMENUICON, icon, iconX, iconY, iconFontSize, 0xFFFFFFFF, false);
    }

    public boolean contains(float x, float y, float px, float py) {
        return px >= x && px <= x + size && py >= y && py <= y + size;
    }

    public void trigger(Screen parent) {
        if (action != null) action.perform(parent);
    }

    public String getLabel() {
        return label;
    }
}
