package dev.lookstar.client.gui.clickgui;

import dev.lookstar.client.theme.Theme;
import dev.lookstar.client.theme.ThemeManager;

import java.awt.*;

public class ClickGuiStyle {

    public static final float PANEL_W = 125;
    public static final float PANEL_H = 320;
    public static final float PANEL_GAP = 12;
    public static final float HEADER_H = 30;
    public static final float SPACING = 5;
    public static final float MODULE_H = 22;

    public static int COLOR_BG_PANEL = new Color(20, 20, 20).getRGB();
    public static int COLOR_OUTLINE = new Color(45, 45, 45).getRGB();
    public static int COLOR_RECT_OUTLINE = new Color(96, 96, 96).getRGB();
    public static int SETTING_BG = new Color(26, 26, 26).getRGB();

    public static int GRAD_ON_TOP = new Color(75, 75, 80).getRGB();
    public static int GRAD_ON_BOT = new Color(30, 30, 32).getRGB();
    public static int GRAD_OFF_TOP = new Color(40, 40, 42).getRGB();
    public static int GRAD_OFF_BOT = new Color(20, 20, 22).getRGB();

    public static int TEXT_COLOR = new Color(255, 255, 255).getRGB();
    public static int TEXT_DIM = new Color(160, 160, 160).getRGB();

    public static int TOGGLE_ON = new Color(115, 115, 115).getRGB();
    public static int TOGGLE_OFF = new Color(55, 55, 55).getRGB();

    public static int HUD_GRAD_TOP = new Color(75, 75, 80).getRGB();
    public static int HUD_GRAD_BOT = new Color(30, 30, 32).getRGB();
    public static int HUD_COLOR_1 = new Color(75, 75, 80).getRGB();
    public static int HUD_COLOR_2 = new Color(30, 30, 32).getRGB();

    public static void update(ThemeManager tm) {
        Theme gui = tm.getGuiTheme();
        Theme hud = tm.getHudTheme();

        COLOR_BG_PANEL = gui.bgPanel();
        COLOR_OUTLINE = gui.outline();
        SETTING_BG = gui.settingBg();

        GRAD_ON_TOP = gui.gradOnTop();
        GRAD_ON_BOT = gui.gradOnBot();
        GRAD_OFF_TOP = gui.gradOffTop();
        GRAD_OFF_BOT = gui.gradOffBot();

        TOGGLE_ON = gui.toggleOn();
        TOGGLE_OFF = gui.toggleOff();

        HUD_GRAD_TOP = hud.gradOnTop();
        HUD_GRAD_BOT = hud.gradOnBot();
        HUD_COLOR_1 = hud.hudColor1();
        HUD_COLOR_2 = hud.hudColor2();

        TEXT_COLOR = gui.textColor();
        TEXT_DIM = gui.textDim();
    }


    public static int mix(int color1, int color2, float ratio) {
        float r = Math.max(0, Math.min(1, ratio));

        int red = (int) (((color1 >> 16) & 0xFF) + ((((color2 >> 16) & 0xFF) - ((color1 >> 16) & 0xFF)) * r));
        int green = (int) (((color1 >> 8) & 0xFF) + ((((color2 >> 8) & 0xFF) - ((color1 >> 8) & 0xFF)) * r));
        int blue = (int) ((color1 & 0xFF) + (((color2 & 0xFF) - (color1 & 0xFF)) * r));
        int alpha = (int) (((color1 >> 24) & 0xFF) + ((((color2 >> 24) & 0xFF) - ((color1 >> 24) & 0xFF)) * r));

        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }
}
