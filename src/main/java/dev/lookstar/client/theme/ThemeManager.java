package dev.lookstar.client.theme;

import dev.lookstar.client.theme.impl.PresetTheme;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import static dev.lookstar.client.theme.impl.PresetTheme.rgb;
import static dev.lookstar.client.theme.impl.PresetTheme.rgba;

public class ThemeManager {
    private final List<Theme> themes = new ArrayList<>();
    public CustomTheme customTheme = new CustomTheme();
    private Theme currentGuiTheme;
    private Theme currentHudTheme;

    public ThemeManager() {
        themes.add(new PresetTheme("Classic", rgb(19, 17, 31), rgb(30, 30, 30), rgb(26, 24, 40), rgb(132, 123, 217), rgb(100, 90, 180), rgb(30, 27, 45), rgb(22, 20, 36), -1, rgb(90, 90, 110), rgb(132, 123, 217), rgb(100, 90, 180), rgb(132, 123, 217), rgb(30, 27, 45)));
        themes.add(new PresetTheme("OldClassic", rgb(20, 20, 20), rgb(45, 45, 45), rgb(26, 26, 26), rgb(75, 75, 80), rgb(30, 30, 32), rgb(40, 40, 42), rgb(20, 20, 22), -1, rgb(160, 160, 160), rgb(160, 160, 160), rgb(30, 30, 32), rgb(115, 115, 115), rgb(55, 55, 55)));
        themes.add(new PresetTheme("Neon", rgb(10, 12, 18), rgba(0, 180, 255, 100), rgb(15, 18, 28), rgb(0, 200, 255), rgb(0, 100, 255), rgb(30, 35, 50), rgb(15, 18, 25), -1, rgb(120, 140, 180), rgb(0, 255, 255), rgb(0, 100, 255), rgb(0, 220, 255), rgb(25, 30, 45)));
        themes.add(new PresetTheme("Toxic", rgb(15, 18, 15), rgba(57, 255, 20, 80), rgb(20, 25, 20), rgb(57, 255, 20), rgb(20, 150, 0), rgb(35, 40, 35), rgb(18, 20, 18), -1, rgb(140, 180, 140), rgb(57, 255, 20), rgb(150, 255, 100), rgb(57, 255, 20), rgb(25, 30, 25)));
        themes.add(new PresetTheme("Valentine", rgb(35, 25, 30), rgba(255, 105, 180, 100), rgb(45, 30, 38), rgb(255, 150, 200), rgb(255, 80, 150), rgb(60, 45, 52), rgb(30, 20, 25), rgb(255, 240, 245), rgb(200, 150, 170), rgb(255, 182, 193), rgb(255, 105, 180), rgb(255, 105, 180), rgb(50, 35, 42)));
        themes.add(new PresetTheme("Vampire", rgb(15, 5, 5), rgba(150, 0, 0, 150), rgb(25, 8, 8), rgb(200, 0, 0), rgb(80, 0, 0), rgb(40, 20, 20), rgb(20, 10, 10), -1, rgb(160, 100, 100), rgb(255, 0, 0), rgb(50, 0, 0), rgb(220, 0, 0), rgb(35, 15, 15)));
        themes.add(new PresetTheme("Midnight", rgb(12, 10, 25), rgba(100, 80, 255, 120), rgb(18, 15, 35), rgb(140, 100, 255), rgb(70, 40, 200), rgb(30, 30, 50), rgb(15, 15, 30), -1, rgb(140, 140, 200), rgb(180, 150, 255), rgb(100, 50, 255), rgb(145, 110, 255), rgb(25, 22, 45)));
        themes.add(new PresetTheme("Sky", rgb(15, 25, 40), rgba(100, 200, 255, 100), rgb(20, 32, 50), rgb(80, 180, 255), rgb(40, 130, 220), rgb(30, 45, 65), rgb(18, 30, 48), -1, rgb(160, 200, 230), rgb(130, 210, 255), rgb(100, 180, 255), rgb(80, 180, 255), rgb(25, 38, 58)));
        themes.add(new PresetTheme("Random", rgb(35, 15, 35), rgba(220, 130, 255, 100), rgb(25, 18, 40), rgb(220, 120, 255), rgb(150, 50, 220), rgb(40, 25, 55), rgb(20, 15, 35), -1, rgb(200, 160, 230), rgb(230, 150, 255), rgb(180, 80, 255), rgb(220, 120, 255), rgb(35, 22, 50)));
        themes.add(customTheme);
        currentGuiTheme = themes.get(0);
        currentHudTheme = themes.get(0);
    }

    public Theme getGuiTheme() {
        return currentGuiTheme;
    }

    public Theme getHudTheme() {
        return currentHudTheme;
    }

    public void setCombinedTheme(String guiName, String hudName) {
        this.currentGuiTheme = findTheme(guiName);
        this.currentHudTheme = findTheme(hudName);
    }

    private Theme findTheme(String name) {
        return themes.stream().filter(t -> t.name().equalsIgnoreCase(name)).findFirst().orElse(themes.get(0));
    }

    public List<Theme> getThemes() {
        return this.themes;
    }

    public static class CustomTheme implements Theme {
        public int bg = 0;
        public int hud1 = 0;
        public int hud2 = 0;
        public int outline = 0;
        public int gradOn1 = 0;
        public int gradOn2 = 0;
        public int gradOff1 = 0;
        public int gradOff2 = 0;
        public int textColor = -1;
        public int textDim = 0;
        public int toggleOn = 0;
        public int toggleOff = 0;

        public String name() {
            return "Custom";
        }

        public int bgPanel() {
            return bg;
        }

        public int outline() {
            return outline;
        }

        public int settingBg() {
            return new Color(bg).brighter().getRGB();
        }

        public int gradOnTop() {
            return gradOn1;
        }

        public int gradOnBot() {
            return gradOn2;
        }

        public int gradOffTop() {
            return gradOff1;
        }

        public int gradOffBot() {
            return gradOff2;
        }

        public int textColor() {
            return textColor;
        }

        public int textDim() {
            return textDim;
        }

        @Override
        public int toggleOn() {
            return toggleOn;
        }

        @Override
        public int toggleOff() {
            return toggleOff;
        }

        public int hudColor1() {
            return hud1;
        }

        public int hudColor2() {
            return hud2;
        }
    }
}
