package dev.lookstar.client.gui.clickgui.components.impl;

import dev.lookstar.client.gui.clickgui.components.SettingControl;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import java.awt.*;

import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.TEXT_COLOR;

public class ColorSettingControl extends SettingControl {
    private boolean extended = false;
    private boolean draggingHue = false;
    private boolean draggingAlpha = false;
    private boolean draggingSB = false;

    public ColorSettingControl(ColorSetting s) {
        super(s);
    }

    @Override
    public float getHeight() {
        return extended ? 116f : 16f;
    }

    private float clamp(double mousePos, float start, float width) {
        return (float) Math.min(1, Math.max(0, (mousePos - start) / width));
    }

    @Override
    public void draw(GuiGraphics context, Matrix4f matrix, int mouseX, int mouseY) {
        ColorSetting s = (ColorSetting) setting;
        Color c = s.getColor();
        float[] hsb = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);


        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, s.getName(), x + 10, y + 2, 8.5f, TEXT_COLOR, false);
        float previewX = x + width - 22;
        GuiRenderer.drawRoundedRect(matrix, previewX + 4, y + 3, 10, 10, 3, c.getRGB(), false);
        GuiRenderer.drawOutline(matrix, previewX + 4, y + 3, 10, 10, 3, 1f, 0x40FFFFFF, false);

        if (extended) {
            float pX = x + 10, pY = y + 18, pW = width - 20, pH = 60;


            int hueColor = Color.getHSBColor(hsb[0], 1f, 1f).getRGB();
            GuiRenderer.drawRoundedRect(matrix, pX, pY, pW, pH, 4, hueColor, false);


            GuiRenderer.drawRoundedRect(matrix, pX, pY, pW, pH, 4, 4, 4, 4, false, 0xFFFFFFFF, 0x00FFFFFF, 0x00FFFFFF, 0xFFFFFFFF);
            GuiRenderer.drawRoundedRect(matrix, pX, pY, pW, pH, 4, 4, 4, 4, false, 0xFF000000, 0xFF000000, 0x00000000, 0x00000000);


            float sbX = pX + (hsb[1] * pW);
            float sbY = pY + ((1f - hsb[2]) * pH);
            GuiRenderer.drawOutline(matrix, sbX - 2, sbY - 2, 4, 4, 2, 1.5f, Color.WHITE.getRGB(), false);


            float sliderH = 8f;
            float hueY = pY + pH + 6;
            float segW = pW / 6f;
            for (int i = 0; i < 6; i++) {
                int c1 = Color.HSBtoRGB(i / 6f, 1f, 1f);
                int c2 = Color.HSBtoRGB((i + 1f) / 6f, 1f, 1f);
                GuiRenderer.drawRoundedRect(matrix, pX + i * segW, hueY, segW + 0.5f, sliderH, 0, 0, 0, 0, false, c1, c2, c2, c1);
            }
            float hX = pX + (hsb[0] * pW);
            GuiRenderer.drawRoundedRect(matrix, hX - 1.5f, hueY - 1, 3, 10, 1, 0xFFFFFFFF, false);


            float alphaY = hueY + 14;

            for (float cx = 0; cx < pW; cx += 4f) {
                for (float cy = 0; cy < sliderH; cy += 4f) {
                    int col = (((int) (cx / 4f) + (int) (cy / 4f)) % 2 == 0) ? 0xFFFFFFFF : 0xFFB0B0B0;
                    GuiRenderer.drawRoundedRect(matrix, pX + cx, alphaY + cy, Math.min(4f, pW - cx), Math.min(4f, sliderH - cy), 0, col, false);
                }
            }

            int colorNoAlpha = c.getRGB() & 0x00FFFFFF;
            GuiRenderer.drawRoundedRect(matrix, pX, alphaY, pW, sliderH, 0, 0, 0, 0, false, colorNoAlpha, c.getRGB(), c.getRGB(), colorNoAlpha);

            float aX = pX + ((c.getAlpha() / 255f) * pW);
            GuiRenderer.drawRoundedRect(matrix, aX - 1.5f, alphaY - 1, 3, 10, 1, 0xFFFFFFFF, false);


            if (draggingSB) {
                float sat = clamp(mouseX, pX, pW);
                float bri = 1f - clamp(mouseY, pY, pH);
                s.setColor(copyAlpha(Color.getHSBColor(hsb[0], sat, bri), c.getAlpha()));
            } else if (draggingHue) {
                float hue = clamp(mouseX, pX, pW);
                s.setColor(copyAlpha(Color.getHSBColor(hue, hsb[1], hsb[2]), c.getAlpha()));
            } else if (draggingAlpha) {
                int nextAlpha = (int) (clamp(mouseX, pX, pW) * 255);
                s.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), nextAlpha));
            }
        }
    }

    private Color copyAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    @Override
    public void mouseClicked(double mouseX, double mouseY, int button) {
        float previewX = x + width - 22;
        if (button == 0) {

            if (mouseX >= previewX && mouseX <= previewX + 12 && mouseY >= y + 3 && mouseY <= y + 13) {
                extended = !extended;
                return;
            }

            if (extended) {
                float pX = x + 10, pY = y + 18, pW = width - 20;
                if (mouseX >= pX && mouseX <= pX + pW) {
                    if (mouseY >= pY && mouseY <= pY + 60) draggingSB = true;
                    else if (mouseY >= pY + 66 && mouseY <= pY + 74) draggingHue = true;
                    else if (mouseY >= pY + 80 && mouseY <= pY + 88) draggingAlpha = true;
                }
            }
        }
    }

    @Override
    public void mouseReleased(double mouseX, double mouseY, int button) {
        draggingHue = draggingAlpha = draggingSB = false;
    }
}