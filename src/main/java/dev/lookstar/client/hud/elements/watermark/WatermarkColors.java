package dev.lookstar.client.hud.elements.watermark;

import dev.lookstar.client.hud.HudColors;
import dev.lookstar.client.util.color.ColorUtil;

public class WatermarkColors {
    private final int bg;
    private final int border;
    private final int line;
    private final int icon;
    private final int text;
    private final int muted;

    public WatermarkColors(float alpha) {
        this.bg = ColorUtil.reAlphaInt(HudColors.BG, (int) (240 * alpha));
        this.border = ColorUtil.reAlphaInt(HudColors.BORDER, (int) (255 * alpha));
        this.line = ColorUtil.reAlphaInt(HudColors.LINE, (int) (255 * alpha));
        this.icon = ColorUtil.reAlphaInt(HudColors.ICON, (int) (255 * alpha));
        this.text = ColorUtil.reAlphaInt(HudColors.TEXT, (int) (255 * alpha));
        this.muted = ColorUtil.reAlphaInt(HudColors.MUTED, (int) (255 * alpha));
    }

    public int getBg() {
        return bg;
    }

    public int getBorder() {
        return border;
    }

    public int getLine() {
        return line;
    }

    public int getIcon() {
        return icon;
    }

    public int getText() {
        return text;
    }

    public int getMuted() {
        return muted;
    }
}
