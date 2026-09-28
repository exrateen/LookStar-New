package dev.lookstar.client.gui.csgui;

import dev.lookstar.client.util.color.ColorUtil;

import java.awt.*;

public class CsGuiStyle {

    public static final int COLOR_OUTLINE = new Color(38, 33, 33, 255).getRGB();
    public static final int MODULE_BG = new Color(24, 22, 23, 255).getRGB();
    public static final int MODULE_ACTIVE_BG = new Color(28, 26, 27, 255).getRGB();

    public static final int COL_SIDEBAR_HOVER = new Color(32, 32, 40).getRGB();
    public static final int COL_SIDEBAR_ACTIVE_BG = new Color(28, 28, 36).getRGB();
    public static final int COL_TEXT_MUTED = new Color(90, 90, 100).getRGB();

    public static final int COL_DESIGN_BG = new Color(19, 17, 17).getRGB();
    public static final int COL_DESIGN_OUTLINE = new Color(38, 33, 33).getRGB();
    public static final int COL_DESIGN_SIDEBAR = new Color(19, 17, 31).getRGB();
    public static final int COL_DESIGN_LABEL = new Color(164, 164, 164).getRGB();
    public static final int COL_DESIGN_VALUE = new Color(224, 224, 224).getRGB();
    public static final int COL_DESIGN_LOGO_ICON = new Color(132, 123, 217).getRGB();
    public static final int COL_DESIGN_LOGO_TEXT = new Color(200, 195, 200).getRGB();

    public static int withAlpha(int color, float alpha) {
        return ColorUtil.withAlpha(color, (int) (Math.clamp(alpha, 0f, 1f) * 255f));
    }

    public static int withAlpha(int color, int alpha) {
        return withAlpha(color, (float) alpha);
    }

    public static int lerpColor(int from, int to, float t) {
        return ColorUtil.lerpColor(from, to, Math.clamp(t, 0f, 1f));
    }
}
