package dev.lookstar.client.gui.clickgui.components.impl;

import dev.lookstar.client.gui.clickgui.components.SettingControl;
import dev.lookstar.client.module.setting.impl.KeyBindSetting;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.*;

public class KeyBindSettingControl extends SettingControl {
    private boolean listening = false;
    private float lastBtnX, lastBtnW;

    public KeyBindSettingControl(KeyBindSetting s) {
        super(s);
    }

    @Override
    public float getHeight() {
        return 16f;
    }


    @Override
    public void draw(GuiGraphics context, Matrix4f matrix, int mouseX, int mouseY) {
        KeyBindSetting s = (KeyBindSetting) setting;


        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, s.getDisplayName(), x + 10, y + 2, 8.5f, TEXT_COLOR, false);


        String keyName = listening ? "..." : s.getKeyName();

        float tw = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, keyName, 7f);
        this.lastBtnW = Math.max(32, tw + 10);
        this.lastBtnX = x + width - lastBtnW - 10;


        int borderColor = listening ? 0xFF808080 : COLOR_OUTLINE;


        GuiRenderer.drawRoundedRect(matrix, lastBtnX, y + 2, lastBtnW, 11, 3, SETTING_BG, false);


        GuiRenderer.drawOutline(matrix, lastBtnX, y + 2, lastBtnW, 11, 3, 1.0f, borderColor, false);


        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, keyName, lastBtnX + (lastBtnW / 2f - tw / 2f), y + 3.5f, 7f, TEXT_COLOR, false);
    }


    public void mouseClicked(double mouseX, double mouseY, int button) {

        if (button == 0 && mouseX >= lastBtnX && mouseX <= lastBtnX + lastBtnW && mouseY >= y + 2 && mouseY <= y + 13) {
            listening = !listening;
            return;
        }

        if (listening) {
            captureMouseButton(button);
        }
    }

    public boolean onKey(int key) {
        if (!listening) {
            return false;
        }

        KeyBindSetting s = (KeyBindSetting) setting;

        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
            s.setKeyCode(0);
        } else {
            s.setKeyCode(key);
        }
        listening = false;
        return true;
    }

    public boolean isListening() {
        return listening;
    }

    public boolean captureMouseButton(int button) {
        if (!listening) {
            return false;
        }

        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            KeyBindSetting s = (KeyBindSetting) setting;
            s.setMouseButton(button);
        }

        listening = false;
        return true;
    }
}
