package dev.lookstar.client.gui.clickgui.components.impl;

import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
import dev.lookstar.client.gui.clickgui.components.SettingControl;
import dev.lookstar.client.module.setting.impl.StringSetting;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.*;

public class StringSettingControl extends SettingControl {
    private static final int MAX_LENGTH = 18;
    private static final int BORDER_FOCUSED = 0xFFFFFFFF;
    private static final int TEXT_FOCUSED = 0xFFFFFFFF;
    private static final int DOT_FOCUSED = 0x64FFFFFF;
    private static final int DOT_UNFOCUSED = 0x3CA0A0A0;
    public static StringSettingControl focusedControl = null;

    private String lastText;
    private long lastAnimStart;

    public StringSettingControl(StringSetting s) {
        super(s);
        this.lastText = s.getText();
    }

    @Override
    public float getHeight() {
        return 30f;
    }

    private boolean isFocused() {
        return focusedControl == this;
    }

    @Override
    public void draw(GuiGraphics context, Matrix4f matrix, int mouseX, int mouseY) {
        StringSetting s = (StringSetting) setting;
        String currentText = s.getText();

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, s.getDisplayName(), x + 10, y + 2, 8.5f, TEXT_COLOR, false);

        GuiRenderer.drawRoundedRect(matrix, x + 10, y + 14, width - 20, 14, 4, SETTING_BG, false);

        int borderColor = isFocused() ? BORDER_FOCUSED : COLOR_OUTLINE;
        GuiRenderer.drawOutline(matrix, x + 10, y + 14, width - 20, 14, 4, 0.8f, borderColor, false);

        float textX = x + 15;
        float textY = y + 17.5f;
        float fontSize = 7.5f;

        String displayText = currentText;
        if (currentText.isEmpty()) {
            displayText = isFocused() ? " " : "";
        }

        int textColor = isFocused() ? TEXT_FOCUSED : TEXT_DIM;

        boolean animating = lastAnimStart > 0 && !currentText.equals(lastText);

        if (animating) {
            boolean done = RollingTextRenderer.draw(context, displayText, lastText, lastAnimStart,
                    textX, textY, fontSize, 4f, textColor);
            if (done) {
                lastAnimStart = 0;
                lastText = currentText;
            }
        } else {
            float currentX = textX;
            for (int i = 0; i < displayText.length(); i++) {
                char c = displayText.charAt(i);
                String charStr = String.valueOf(c);

                if (c == ' ') {
                    int dotColor = isFocused() ? DOT_FOCUSED : DOT_UNFOCUSED;
                    GuiRenderer.drawRoundedRect(matrix, currentX + 2, textY + 4, 2, 2, 1, dotColor, false);
                    currentX += MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, " ", fontSize);
                } else {
                    MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, charStr, currentX, textY, fontSize, textColor, false);
                    currentX += MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, charStr, fontSize);
                }
            }

            if (isFocused() && (System.currentTimeMillis() % 1000 < 500)) {
                float cursorX = currentX + 1;
                MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, "_", cursorX, textY, fontSize, TEXT_FOCUSED, false);
            }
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