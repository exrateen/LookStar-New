package dev.lookstar.client.gui.clickgui.components.impl;

import dev.lookstar.client.gui.clickgui.components.SettingControl;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.*;

public class ModeSettingControl extends SettingControl {
    private static final int CHECK_WHITE = 0xFFFFFFFF;
    private final ModeSetting modeSetting;

    public ModeSettingControl(ModeSetting s) {
        super(s);
        this.modeSetting = s;
    }

    @Override
    public float getHeight() {
        return 18f + (modeSetting.getModes().length * 14f);
    }

    @Override
    public void draw(GuiGraphics context, Matrix4f matrix, int mouseX, int mouseY) {
        ModeSetting s = (ModeSetting) setting;
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, s.getDisplayName(), x + 10, y + 4, 8.5f, TEXT_COLOR, false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, TranslationManager.translatePresent(TranslationManager.valueKey(s.getCurrentMode()), s.getCurrentMode()), x + width - 40, y + 4, 8.5f, TEXT_DIM, false);

        float sy = y + 20;
        for (String m : s.getModes()) {
            boolean active = s.is(m);
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, TranslationManager.translatePresent(TranslationManager.valueKey(m), m), x + 18, sy, 7.5f, active ? TEXT_COLOR : TEXT_DIM, false);

            float rx = x + width - 18, rs = 7.5f;
            GuiRenderer.drawRoundedRect(matrix, rx, sy, rs, rs, rs / 2f, COLOR_OUTLINE, false);
            if (active)
                GuiRenderer.drawRoundedRect(matrix, rx + 2, sy + 2, rs - 4, rs - 4, (rs - 4) / 2f, CHECK_WHITE, false);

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