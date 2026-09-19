package dev.lookstar.client.gui.csgui;

import net.minecraft.client.Minecraft;

/**
 * Геометрия окна нового дизайна. Пересчитывается один раз за кадр
 * в {@link CsGuiManager#render} до отрисовки компонентов.
 *
 * Окно всегда полного размера; эффект открытия достигается тем,
 * что весь контент масштабируется из центра через матрицу проекции.
 */
public final class CsGuiLayout {
    public static final float SIDEBAR_W = 122.5f;
    public static final float SETTINGS_SPLIT = 350f;
    public static final float RADIUS = 23f / 2f;

    public static float x;
    public static float y;
    public static float w;
    public static float h;
    public static float radius;

    private CsGuiLayout() {
    }

    public static void compute() {
        int vw = Minecraft.getInstance().getWindow().getScreenWidth() / (int) dev.lookstar.client.render.gui.GuiRenderer.FIXED_SCALE;
        int vh = Minecraft.getInstance().getWindow().getScreenHeight() / (int) dev.lookstar.client.render.gui.GuiRenderer.FIXED_SCALE;

        w = 1013f / 2f;
        h = 602f / 2f;
        x = (vw - w) / 2f;
        y = (vh - h) / 2f;
        radius = RADIUS;
    }
}
