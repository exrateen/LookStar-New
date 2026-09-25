package dev.lookstar.client.theme.impl;

import dev.lookstar.client.theme.Theme;
import dev.lookstar.client.util.color.ColorUtil;

public record PresetTheme(String name, int bgPanel, int outline, int settingBg, int gradOnTop, int gradOnBot, int gradOffTop, int gradOffBot, int textColor, int textDim, int hudColor1, int hudColor2, int toggleOn, int toggleOff) implements Theme {

    public static int rgb(int red, int green, int blue) {
        return ColorUtil.rgb(red, green, blue);
    }

    public static int rgba(int red, int green, int blue, int alpha) {
        return ColorUtil.getColor(red, green, blue, alpha);
    }

}
