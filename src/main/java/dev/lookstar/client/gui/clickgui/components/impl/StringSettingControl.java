package dev.lookstar.client.gui.clickgui.components.impl;

import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
import dev.lookstar.client.gui.clickgui.components.SettingControl;
import dev.lookstar.client.module.setting.impl.StringSetting;
import dev.lookstar.client.render.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import java.awt.*;

import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.*;

public class StringSettingControl extends SettingControl {
    private static final int MAX_LENGTH = 16;

    public static StringSettingControl focusedControl = null;

    private String lastText;
    private long lastAnimStart;

    public StringSettingControl(StringSetting s) {
        super(s);
        this.height = 30f;
        this.lastText = s.getText();
    }

    private boolean isFocused() {
        return focusedControl == this;
    }

    @Override
    public void draw(GuiGraphics context, Matrix4f matrix, int mouseX, int mouseY) {
        StringSetting s = (StringSetting) setting;
        String currentText = s.getText();

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, s.getName(), x + 10, y + 2, 8.5f, TEXT_COLOR, false);

        GuiRenderer.drawRoundedRect(matrix, x + 10, y + 14, width - 20, 14, 4, SETTING_BG, false);

        int borderColor = isFocused() ? Color.WHITE.getRGB() : COLOR_OUTLINE;
        GuiRenderer.drawOutline(matrix, x + 10, y + 14, width - 20, 14, 4, 0.8f, borderColor, false);

        float textX = x + 15;
        float textY = y + 17.5f;
        float fontSize = 7.5f;

        int textColor = isFocused() ? Color.WHITE.getRGB() : TEXT_DIM;
        if (RollingTextRenderer.draw(context, currentText, lastText, lastAnimStart, textX, textY, fontSize, 4.0f, textColor)) {
            lastText = currentText;
        }

        if (isFocused() && (System.currentTimeMillis() % 1000 < 500)) {
            float cursorX = textX + MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, currentText, fontSize) + 1;
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, "_", cursorX, textY, fontSize, Color.WHITE.getRGB(), false);
        }
    }

    @Override
    public void mouseClicked(double mouseX, double mouseY, int button) {
        boolean hovered = mouseX >= x + 10 && mouseX <= x + width - 10 && mouseY >= y + 14 && mouseY <= y + 28;

        if (hovered) {
            focusedControl = this;
        } else if (isFocused()) {
            focusedControl = null;
        }
    }

    public void onChar(char codePoint) {
        if (isFocused()) {
            StringSetting s = (StringSetting) setting;
            if (s.getText().length() < MAX_LENGTH) {
                lastText = s.getText();
                s.setText(s.getText() + codePoint);
                lastAnimStart = System.currentTimeMillis();
            }
        }
    }

    public void onKey(int key) {
        if (!isFocused()) return;
        StringSetting s = (StringSetting) setting;

        if (key == 259) {
            if (!s.getText().isEmpty()) {
                lastText = s.getText();
                s.setText(s.getText().substring(0, s.getText().length() - 1));
                lastAnimStart = System.currentTimeMillis();
            }
        } else if (key == 256 || key == 257) {
            focusedControl = null;
        }
    }
}

//package dev.lookstar.client.gui.clickgui.components.impl;
//
//import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
//import dev.lookstar.client.gui.clickgui.components.SettingControl;
//import dev.lookstar.client.module.setting.impl.StringSetting;
//import dev.lookstar.client.render.GuiRenderer;
//import dev.lookstar.client.render.font.MsdfTextRenderer;
//import net.minecraft.client.gui.GuiGraphics;
//import org.joml.Matrix4f;
//
//import java.awt.*;
//
//import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.*;
//
//public class StringSettingControl extends SettingControl {
//    private static final int MAX_LENGTH = 16;
//    private boolean focused = false;
//
//
//    private String lastText;
//    private long lastAnimStart;
//
//    public StringSettingControl(StringSetting s) {
//        super(s);
//        this.height = 30f;
//        this.lastText = s.getText();
//    }
//
//    @Override
//    public void draw(GuiGraphics context, Matrix4f matrix, int mouseX, int mouseY) {
//        StringSetting s = (StringSetting) setting;
//        String currentText = s.getText();
//
//
//        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, s.getName(), x + 10, y + 2, 8.5f, TEXT_COLOR, false);
//
//
//        GuiRenderer.drawRoundedRect(matrix, x + 10, y + 14, width - 20, 14, 4, SETTING_BG, false);
//
//        int borderColor = focused ? Color.WHITE.getRGB() : COLOR_OUTLINE;
//        GuiRenderer.drawOutline(matrix, x + 10, y + 14, width - 20, 14, 4, 0.8f, borderColor, false);
//
//
//        float textX = x + 15;
//        float textY = y + 17.5f;
//        float fontSize = 7.5f;
//
//        int textColor = focused ? Color.WHITE.getRGB() : TEXT_DIM;
//        if (RollingTextRenderer.draw(context, currentText, lastText, lastAnimStart, textX, textY, fontSize, 4.0f, textColor)) {
//            lastText = currentText;
//        }
//
//
//        if (focused && (System.currentTimeMillis() % 1000 < 500)) {
//            float cursorX = textX + MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, currentText, fontSize) + 1;
//            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, "_", cursorX, textY, fontSize, Color.WHITE.getRGB(), false);
//        }
//    }
//
//    @Override
//    public void mouseClicked(double mouseX, double mouseY, int button) {
//        focused = mouseX >= x + 10 && mouseX <= x + width - 10 && mouseY >= y + 14 && mouseY <= y + 28;
//    }
//
//    public void onChar(char codePoint) {
//        if (focused) {
//            StringSetting s = (StringSetting) setting;
//            if (s.getText().length() < MAX_LENGTH) {
//                lastText = s.getText();
//                s.setText(s.getText() + codePoint);
//                lastAnimStart = System.currentTimeMillis();
//            }
//        }
//    }
//
//    public void onKey(int key) {
//        if (!focused) return;
//        StringSetting s = (StringSetting) setting;
//
//        if (key == 259) {
//            if (!s.getText().isEmpty()) {
//                lastText = s.getText();
//                s.setText(s.getText().substring(0, s.getText().length() - 1));
//                lastAnimStart = System.currentTimeMillis();
//            }
//        } else if (key == 256 || key == 257) {
//            focused = false;
//        }
//    }
//}
