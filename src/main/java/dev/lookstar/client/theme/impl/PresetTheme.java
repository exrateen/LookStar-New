package dev.lookstar.client.theme.impl;

import dev.lookstar.client.theme.Theme;

import java.awt.*;

public record PresetTheme(String name, int bgPanel, int outline, int settingBg, int gradOnTop, int gradOnBot,
                          int gradOffTop, int gradOffBot, int textColor, int textDim, int hudColor1, int hudColor2,
                          int toggleOn, int toggleOff) implements Theme {

    public static int rgb(int red, int green, int blue) {
        return new Color(red, green, blue).getRGB();
    }

    public static int rgba(int red, int green, int blue, int alpha) {
        return new Color(red, green, blue, alpha).getRGB();
    }

}
