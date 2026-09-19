package dev.lookstar.client.gui.mainmenu.components;

import dev.lookstar.client.gui.mainmenu.actions.MenuAction;
import dev.lookstar.client.gui.mainmenu.data.MainMenuIcons;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;

public class MainMenuButton {
    private static final int COLOR_NORMAL = 150994943;
    private static final int COLOR_HOVER = 1349137786;
    private static final float FONT_SIZE = 9.0F;
    private final String label;
    private final String icon;
    private final int width;
    private final int height;
    private final MenuAction action;
    private float hoverProgress = 0.0F;

    public MainMenuButton(String label, String icon, int width, int height, MenuAction action) {
        this.label = label;
        this.icon = icon;
        this.width = width;
        this.height = height;
        this.action = action;
    }

    public void draw(GuiGraphics context, float x, float y, int mx, int my) {
        boolean hovered = mx >= x && mx <= x + width && my >= y && my <= y + height;
        hoverProgress = Math.clamp(hoverProgress + (hovered ? 0.20F : -0.20F), 0.0F, 1.0F);
        float expand = hoverProgress * 4.0F;
        float renderX = x - expand / 2.0F;
        float renderY = y - expand / 2.0F;
        float renderW = width + expand;
        float renderH = height + expand;
        int color = ColorUtil.lerpColor(COLOR_NORMAL, COLOR_HOVER, hoverProgress);
        GuiRenderer.drawRoundedRect(context, renderX, renderY, renderW, renderH, 4, color, false);
        GuiRenderer.drawOutline(context, renderX, renderY, renderW, renderH, 4, 1.0F, 587202559, false);
        float animatedFontSize = FONT_SIZE + hoverProgress * 1.5F;
        float iconFontSize = determineIconFontSize(icon);
        iconFontSize += hoverProgress * 1.5F;
        float iconX = renderX + 10.0F;
        float iconY = renderY + (renderH - iconFontSize) / 2.0F;
        MsdfTextRenderer.text(context, MsdfTextRenderer.MAINMENUICON, icon, iconX, iconY, iconFontSize, -1, false);
        float textWidth = MsdfTextRenderer.width(MsdfTextRenderer.MEDIUM, label, animatedFontSize);
        float textX = renderX + (renderW - textWidth) / 2.0F;
        float textY = renderY + (renderH - animatedFontSize) / 2.0F;
        MsdfTextRenderer.text(context, MsdfTextRenderer.MEDIUM, label, textX, textY, animatedFontSize, -1, false);
    }

    public void trigger(net.minecraft.client.gui.screens.Screen parent) {
        if (action != null) action.perform(parent);
    }

    public boolean contains(float x, float y, float px, float py) {
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }

    private float determineIconFontSize(String icon) {
        if (MainMenuIcons.SINGLEPLAYER.equals(icon)) return 12.0F;
        if (MainMenuIcons.MODS.equals(icon) || MainMenuIcons.OPTIONS.equals(icon)) return 14.0F;
        return 16.0F;
    }

    public String getLabel() {
        return this.label;
    }
}
