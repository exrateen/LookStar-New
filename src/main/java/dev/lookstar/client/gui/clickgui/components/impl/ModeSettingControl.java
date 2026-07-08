package dev.lookstar.client.gui.clickgui.components.impl;

import dev.lookstar.client.gui.clickgui.components.SettingControl;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.render.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import java.awt.*;

import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.*;

public class ModeSettingControl extends SettingControl {
    public ModeSettingControl(ModeSetting s) {
        super(s);
        this.height = 18f + (s.getModes().length * 14f);
    }

    @Override
    public void draw(GuiGraphics context, Matrix4f matrix, int mouseX, int mouseY) {
        ModeSetting s = (ModeSetting) setting;
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, s.getName(), x + 10, y + 4, 8.5f, TEXT_COLOR, false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, s.getCurrentMode(), x + width - 40, y + 4, 8.5f, TEXT_DIM, false);

        float sy = y + 20;
        for (String m : s.getModes()) {
            boolean active = s.is(m);
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, m, x + 18, sy, 7.5f, active ? TEXT_COLOR : TEXT_DIM, false);

            float rx = x + width - 18, rs = 7.5f;
            GuiRenderer.drawRoundedRect(matrix, rx, sy, rs, rs, rs / 2f, COLOR_OUTLINE, false);
            if (active)
                GuiRenderer.drawRoundedRect(matrix, rx + 2, sy + 2, rs - 4, rs - 4, (rs - 4) / 2f, Color.WHITE.getRGB(), false);

            sy += 14;
        }
    }

    @Override
    public void mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            ModeSetting s = (ModeSetting) setting;
            float sy = y + 20;
            for (String m : s.getModes()) {
                if (mouseX >= x && mouseX <= x + width && mouseY >= sy && mouseY <= sy + 14) {
                    s.setCurrentMode(m);
                    break;
                }
                sy += 14;
            }
        }
    }
}