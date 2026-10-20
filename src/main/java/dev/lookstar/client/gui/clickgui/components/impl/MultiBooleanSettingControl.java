package dev.lookstar.client.gui.clickgui.components.impl;

import dev.lookstar.client.gui.clickgui.components.SettingControl;
import dev.lookstar.client.module.setting.impl.MultiBooleanSetting;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.*;

public class MultiBooleanSettingControl extends SettingControl {
    private final MultiBooleanSetting multiSetting;

    public MultiBooleanSettingControl(MultiBooleanSetting s) {
        super(s);
        this.multiSetting = s;
    }

    @Override
    public float getHeight() {
        return 18f + (multiSetting.getOptions().length * 14f);
    }

    @Override
    public void draw(GuiGraphics context, Matrix4f matrix, int mouseX, int mouseY) {
        MultiBooleanSetting s = (MultiBooleanSetting) setting;
        String[] options = s.getOptions();
        boolean[] states = s.getStates();

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, s.getDisplayName(), x + 10, y + 4, 8.5f, TEXT_COLOR, false);

        float sy = y + 20;
        for (int i = 0; i < options.length; i++) {
            boolean active = states[i];

            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, TranslationManager.translatePresent(TranslationManager.valueKey(options[i]), options[i]), x + 18, sy, 7.5f, active ? TEXT_COLOR : TEXT_DIM, false);

            float rx = x + width - 18, rs = 7.5f;
            GuiRenderer.drawRoundedRect(matrix, rx, sy, rs, rs, rs / 2f, COLOR_OUTLINE, false);

            if (active) {
                GuiRenderer.drawRoundedRect(matrix, rx + 1.5f, sy + 1.5f, rs - 3, rs - 3, (rs - 3) / 2f, 0xFFFFFFFF, false);
            }

            sy += 14;
        }
    }

    @Override
    public void mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            MultiBooleanSetting s = (MultiBooleanSetting) setting;
            float sy = y + 20;

            for (int i = 0; i < s.getOptions().length; i++) {
                if (mouseX >= x && mouseX <= x + width && mouseY >= sy && mouseY <= sy + 14) {
                    s.toggle(i);
                    break;
                }
                sy += 14;
            }
        }
    }
}