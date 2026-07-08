package dev.lookstar.client.gui.clickgui.components.impl;

import dev.lookstar.client.gui.clickgui.components.SettingControl;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import java.awt.*;

import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.*;

public class NumberSettingControl extends SettingControl {
    private boolean dragging = false;

    public NumberSettingControl(NumberSetting s) {
        super(s);
        this.height = 28f;
    }

    @Override
    public void draw(GuiGraphics context, Matrix4f matrix, int mouseX, int mouseY) {
        NumberSetting s = (NumberSetting) setting;
        float barX = x + 10, barY = y + 18, barW = width - 20;

        if (dragging) {
            double diff = s.getMax() - s.getMin();

            double pct = Math.min(1, Math.max(0, (mouseX - barX) / barW));
            s.setCurrent(s.getMin() + (pct * diff));
        }

        float progress = (float) ((s.getCurrent() - s.getMin()) / (s.getMax() - s.getMin()));

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, s.getName(), x + 10, y + 4, 8.5f, TEXT_COLOR, false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, String.format("%.1f", s.getCurrent()), x + width - 30, y + 4, 8.5f, TEXT_DIM, false);

        GuiRenderer.drawRoundedRect(matrix, barX, barY, barW, 2.5f, 1.25f, COLOR_OUTLINE, false);
        GuiRenderer.drawRoundedRect(matrix, barX, barY, barW * progress, 2.5f, 1.25f, new Color(170, 170, 170).getRGB(), false);
        GuiRenderer.drawRoundedRect(matrix, barX + (barW * progress) - 3.5f, barY - 2.5f, 7, 7, 3.5f, Color.WHITE.getRGB(), false);
    }

    @Override
    public void mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isHovered(mouseX, mouseY)) dragging = true;
    }

    @Override
    public void mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
    }
}