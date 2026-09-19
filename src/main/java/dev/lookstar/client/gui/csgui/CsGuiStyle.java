package dev.lookstar.client.gui.csgui;

import java.awt.*;

public class CsGuiStyle {




    public static final int COLOR_BG = new Color(19, 17, 17, 255).getRGB();
    public static final int COLOR_OUTLINE = new Color(38, 33, 33, 255).getRGB();
    public static final int COLOR_SIDEBAR_BG = new Color(19, 17, 31, 255).getRGB();

    public static final int COLOR_LABEL = new Color(164, 164, 164, 255).getRGB();
    public static final int COLOR_VALUE = new Color(224, 224, 224, 224).getRGB();
    public static final int COLOR_LOGO_ICON = new Color(132, 123, 217, 255).getRGB();
    public static final int COLOR_LOGO_TEXT = new Color(200, 195, 200, 255).getRGB();


    public static final int PANEL_RADIUS = 10;

    public static final int SIDEBAR_W = 170;
    public static final int SIDEBAR_ITEM_H = 34;
    public static final int LOGO_H = 54;
    public static final int PROFILE_H = 55;

    public static final int HEADER_H = 40;
    public static final int SEARCH_H = 30;

    public static final int PADDING = 12;

    public static final int COL_OVERLAY = 0x99000000;
    public static final int COL_PANEL_BG = new Color(22, 22, 28).getRGB();
    public static final int COL_PANEL_BORDER = new Color(42, 42, 50).getRGB();
    public static final int COL_SIDEBAR_BG = new Color(18, 18, 24).getRGB();
    public static final int COL_SIDEBAR_HOVER = new Color(32, 32, 40).getRGB();
    public static final int COL_SIDEBAR_ACTIVE_BG = new Color(28, 28, 36).getRGB();
    public static final int COL_ACCENT = new Color(139, 92, 246).getRGB();
    public static final int COL_ACCENT_DIM = new Color(100, 60, 200).getRGB();
    public static final int COL_TEXT = new Color(230, 230, 235).getRGB();
    public static final int COL_TEXT_DIM = new Color(130, 130, 140).getRGB();
    public static final int COL_TEXT_MUTED = new Color(90, 90, 100).getRGB();
    public static final int COL_DIVIDER = new Color(38, 38, 44).getRGB();
    public static final int COL_SEARCH_BG = new Color(32, 32, 38).getRGB();
    public static final int COL_BUTTON_BG = new Color(32, 32, 38).getRGB();

    // ── Палитра нового дизайна (порт GuiNewTestModule от exrateen) ──
    public static final int COL_DESIGN_BG = new Color(19, 17, 17).getRGB();
    public static final int COL_DESIGN_OUTLINE = new Color(38, 33, 33).getRGB();
    public static final int COL_DESIGN_SIDEBAR = new Color(19, 17, 31).getRGB();
    public static final int COL_DESIGN_LABEL = new Color(164, 164, 164).getRGB();
    public static final int COL_DESIGN_VALUE = new Color(224, 224, 224).getRGB();
    public static final int COL_DESIGN_LOGO_ICON = new Color(132, 123, 217).getRGB();
    public static final int COL_DESIGN_LOGO_TEXT = new Color(200, 195, 200).getRGB();

    public static int withAlpha(int color, float alpha) {
        int a = (int) (Math.max(0f, Math.min(1f, alpha)) * 255f);
        return (color & 0x00FFFFFF) | (a << 24);
    }

    public static int lerpColor(int from, int to, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) (((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * t);
        int r = (int) (((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t);
        int g = (int) (((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t);
        int b = (int) ((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
