package dev.lookstar.client.render.font;

import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

public class MsdfFontRegistry {

    private static final Map<String, MsdfFont> fonts = new HashMap<>();
    public static MsdfFont BIKO;
    public static MsdfFont BOLD;
    public static MsdfFont ICONS;
    public static MsdfFont HUDICONS;
    public static MsdfFont HUDICONSNEW;
    public static MsdfFont MUSIC;
    public static MsdfFont MEDIUM;
    public static MsdfFont REGULAR;
    public static MsdfFont ROUNDBOLD;
    public static MsdfFont SEMIBOLD;
    public static MsdfFont MAINMENUICON;
    private static MsdfFont defaultFont;
    private static boolean initialized = false;

    public static void init() {
        if (initialized)
            return;


        BIKO = register("biko", "biko.png", "biko.json");
        BOLD = register("bold", "bold.png", "bold.json");
        ICONS = register("icons", "icons.png", "icons.json");
        HUDICONS = register("hudicons", "hudicons.png", "hudicons.json");
        HUDICONSNEW = register("hudiconsnew", "hudiconsnew.png", "hudiconsnew.json");
        MUSIC = register("music", "music.png", "music.json");
        MEDIUM = register("medium", "medium.png", "medium.json");
        REGULAR = register("regular", "regular.png", "regular.json");
        ROUNDBOLD = register("roundbold", "roundbold.png", "roundbold.json");
        SEMIBOLD = register("semibold", "semibold.png", "semibold.json");
        MAINMENUICON = register("mainmenuicon", "mainmenuicon.png", "mainmenuicon.json");

        defaultFont = REGULAR;

        initialized = true;
    }

    public static MsdfFont register(String name, String atlasPath, String jsonPath) {
        MsdfFont font = new MsdfFont(name);
        font.load(Identifier.fromNamespaceAndPath("lookstar", atlasPath), Identifier.fromNamespaceAndPath("lookstar", jsonPath));
        fonts.put(name, font);
        return font;
    }

    public static MsdfFont get(String name) {
        return fonts.getOrDefault(name, defaultFont);
    }

    public static MsdfFont getDefault() {
        return defaultFont;
    }

    public static void setDefault(String name) {
        MsdfFont font = fonts.get(name);
        if (font != null)
            defaultFont = font;
    }

    public static void shutdown() {
        fonts.values().forEach(MsdfFont::shutdown);
        fonts.clear();
        defaultFont = null;
        initialized = false;
    }
}