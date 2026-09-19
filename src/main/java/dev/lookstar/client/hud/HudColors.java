package dev.lookstar.client.hud;

import dev.lookstar.client.theme.Theme;
import dev.lookstar.client.theme.ThemeManager;

import java.awt.*;

public class HudColors {
    public static int BG = new Color(19, 17, 31).getRGB();
    public static int BORDER = new Color(30, 30, 30).getRGB();
    public static int LINE = new Color(42, 37, 70).getRGB();
    public static int ICON = new Color(132, 123, 217).getRGB();
    public static int TEXT = -1;
    public static int MUTED = new Color(90, 90, 110).getRGB();
    public static int LOW = new Color(255, 80, 80).getRGB();
    public static int HURT = 0xFFFF4444;
    public static int BAR_BG = 0xFF150020;
    public static int BAR_TOP = 0xFF4A0070;
    public static int BAR_BOTTOM = 0xFF8A00C2;
    public static int TIME_BG = new Color(19, 17, 31).getRGB();
    public static int LOW_TIME = new Color(255, 80, 80).getRGB();
    public static int SEP = new Color(60, 60, 70).getRGB();

    public static void update(ThemeManager tm) {
        Theme hud = tm.getHudTheme();
        BG = hud.bgPanel();
        BORDER = hud.outline();
        LINE = new Color(hud.outline()).brighter().getRGB();
        ICON = hud.hudColor1();
        TEXT = hud.textColor();
        MUTED = hud.textDim();
        BAR_TOP = hud.hudColor1();
        BAR_BOTTOM = hud.hudColor2();
        BAR_BG = new Color(hud.bgPanel()).darker().getRGB();
        SEP = hud.outline();
        TIME_BG = hud.bgPanel();
        LOW_TIME = hud.hudColor2();
    }
}
