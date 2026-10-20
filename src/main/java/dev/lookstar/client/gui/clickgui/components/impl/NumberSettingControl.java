package dev.lookstar.client.gui.clickgui.components.impl;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.gui.clickgui.components.SettingControl;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.*;

public class NumberSettingControl extends SettingControl {
    private static final int SLIDER_COLOR = 0xFFAAAAAA;
    private static final int KNOB_COLOR = 0xFFFFFFFF;

    private boolean dragging = false;
    private String valueText = "";
    private double valueTextCache = Double.NaN;

    public NumberSettingControl(NumberSetting s) {
        super(s);
    }

    @Override
    public float getHeight() {
        return 28f;
    }

    @Override
    public void draw(GuiGraphics context, Matrix4f matrix, int mouseX, int mouseY) {
        NumberSetting s = (NumberSetting) setting;
        float barX = x + 10, barY = y + 18, barW = width - 20;

        if (dragging) {
            double diff = s.getMax() - s.getMin();

            double pct = Math.clamp((mouseX - barX) / barW, 0, 1);
            s.setCurrent(s.getMin() + (pct * diff));
        }

        double current = s.getCurrent();
        if (current != valueTextCache) {
            valueTextCache = current;
            valueText = String.format("%.1f", current);
        }
        float progress = (float) ((current - s.getMin()) / (s.getMax() - s.getMin()));

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, s.getDisplayName(), x + 10, y + 4, 8.5f, TEXT_COLOR, false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, valueText, x + width - 30, y + 4, 8.5f, TEXT_DIM, false);

        GuiRenderer.drawRoundedRect(matrix, barX, barY, barW, 2.5f, 1.25f, COLOR_OUTLINE, false);
        GuiRenderer.drawRoundedRect(matrix, barX, barY, barW * progress, 2.5f, 1.25f, SLIDER_COLOR, false);
        GuiRenderer.drawRoundedRect(matrix, barX + (barW * progress) - 3.5f, barY - 2.5f, 7, 7, 3.5f, KNOB_COLOR, false);
    }

    @Override
    public void mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isHovered(mouseX, mouseY)) dragging = true;
    }

    @Override
    public void mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging) {
            dragging = false;
            LookStarClient.getInstance().getConfigManager().saveCurrentConfig();
        }
    }
}