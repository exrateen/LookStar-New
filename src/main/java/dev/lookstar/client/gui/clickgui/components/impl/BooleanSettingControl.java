package dev.lookstar.client.gui.clickgui.components.impl;

import dev.lookstar.client.gui.clickgui.components.SettingControl;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import java.awt.*;

import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.COLOR_OUTLINE;
import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.TEXT_COLOR;

public class BooleanSettingControl extends SettingControl {
    public BooleanSettingControl(BooleanSetting s) {
        super(s);
    }

    @Override
    public float getHeight() {
        return 16f;
    }

    @Override
    public void draw(GuiGraphics context, Matrix4f matrix, int mouseX, int mouseY) {
        BooleanSetting s = (BooleanSetting) setting;

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, s.getDisplayName(), x + 10, y + 2, 8.5f, TEXT_COLOR, false);

        float size = 10;
        float cx = x + width - 18;
        float cy = y + 3;

        int bg = s.isEnabled() ? new Color(110, 110, 110).getRGB() : COLOR_OUTLINE;

        GuiRenderer.drawRoundedRect(matrix, cx, cy, size, size, 2.5f, bg, false);

        if (s.isEnabled()) {
            MsdfTextRenderer.text(context, MsdfTextRenderer.ICONS, "S", cx + 1, cy + 1.0f, 8f, Color.WHITE.getRGB(), false);
        }
    }

    @Override
    public void mouseClicked(double mouseX, double mouseY, int button) {
        if (isHovered(mouseX, mouseY) && button == 0) {
            BooleanSetting s = (BooleanSetting) setting;
            s.setEnabled(!s.isEnabled());
        }
    }
}
