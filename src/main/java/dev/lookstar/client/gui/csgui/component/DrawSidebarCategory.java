package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.render.gui.GuiRenderer;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

/**
 * Сайдбар нового дизайна: левая колонна со скруглением слева.
 * Автор exrateen
 */
public class DrawSidebarCategory implements RenderGui {

    private final CsGuiManager manager;

    public DrawSidebarCategory(CsGuiManager manager) {
        this.manager = manager;
    }

    private int al(int color) {
        return CsGuiStyle.withAlpha(color, manager.getOpenProgress());
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        float r = CsGuiLayout.radius;
        GuiRenderer.drawRoundedRect(projection, CsGuiLayout.x, CsGuiLayout.y, CsGuiLayout.SIDEBAR_W, CsGuiLayout.h, r, 0f, 0f, r, false, al(CsGuiStyle.COL_DESIGN_SIDEBAR));
        GuiRenderer.drawOutline(projection, CsGuiLayout.x, CsGuiLayout.y, CsGuiLayout.SIDEBAR_W, CsGuiLayout.h, r, 0f, 0f, r, 1.0f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);
    }
}
