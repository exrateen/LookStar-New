package dev.lookstar.client.gui.clickgui.components;

import dev.lookstar.client.render.font.MsdfTextRenderer;
import net.minecraft.client.gui.GuiGraphics;

public final class RollingTextRenderer {
    private RollingTextRenderer() {
    }

    public static boolean draw(GuiGraphics ctx, String current, String old, long animStart,
                               float x, float y, float size, float offset, int color) {
        float progress = Math.min(1f, (System.currentTimeMillis() - animStart) / 150f);
        float eased = (float) (1.0 - Math.pow(1.0 - progress, 3));

        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        int a = (color >> 24) & 0xFF;

        int max = Math.max(current.length(), old.length());
        float currentX = x;

        for (int i = 0; i < max; i++) {
            char newChar = i < current.length() ? current.charAt(i) : ' ';
            char oldChar = i < old.length() ? old.charAt(i) : ' ';
            String newText = String.valueOf(newChar);

            if (newChar == oldChar) {
                if (newChar != ' ') {
                    MsdfTextRenderer.text(ctx, MsdfTextRenderer.ROUNDBOLD, newText, currentX, y, size, color, false);
                    currentX += MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, newText, size);
                }
            } else {
                if (oldChar != ' ' && progress < 1f) {
                    int alpha = (int) ((1f - eased) * a);
                    if (alpha > 5) {
                        MsdfTextRenderer.text(ctx, MsdfTextRenderer.ROUNDBOLD, String.valueOf(oldChar), currentX, y + (eased * offset),
                                size, argb(alpha, r, g, b), false);
                    }
                }

                if (newChar != ' ') {
                    int alpha = (int) (eased * a);
                    if (alpha > 5) {
                        MsdfTextRenderer.text(ctx, MsdfTextRenderer.ROUNDBOLD, newText, currentX, y - ((1f - eased) * offset),
                                size, argb(alpha, r, g, b), false);
                    }
                    currentX += MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, newText, size);
                }
            }
        }

        return progress >= 1f;
    }

    private static int argb(int alpha, int red, int green, int blue) {
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }
}
