package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.render.gui.GuiRenderer;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

/**
 * Автор exrateen
 * Дата создания: 12.09.2026, в 4:10
 */
public class DrawSettings implements RenderGui {

    private final CsGuiManager manager;

    public DrawSettings(CsGuiManager manager) {
        this.manager = manager;
    }

    private int al(int color) {
        return CsGuiStyle.withAlpha(color, manager.getOpenProgress());
    }

    private float getX() {
        return CsGuiLayout.x + 120f;
    }

    private float getY() {
        return CsGuiLayout.y + 38.5f;
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        // Проверяем, выбрана ли именно вкладка Theme (индекс 1 в extraItems)
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 3) {
            return;
        }

        float x = getX();
        float y = getY();

        // Пример квадрата-заготовки для настроек темы
        float rectWidth = 150f;
        float rectHeight = 100f;
        float rectX = x + 12f;
        float rectY = y - 20f;

        GuiRenderer.drawRoundedRect(projection, rectX, rectY, rectWidth, rectHeight, 5f, al(CsGuiStyle.COL_DESIGN_BG), false);
        GuiRenderer.drawOutline(projection, rectX, rectY, rectWidth, rectHeight, 5f, 1.0f, CsGuiStyle.COL_DESIGN_OUTLINE, false);
    }

    @Override
    public void mouseClicked(float mouseX, float mouseY, int button) {
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 3 || button != 0) {
            return;
        }
        // Здесь можно обрабатывать клики внутри вкладки Theme
    }
}
