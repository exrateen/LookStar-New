package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.render.gui.GuiRenderer;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

/**
 * Главное окно нового дизайна: фон и обводка.
 * Автор exrateen
 */
public class DrawMainPanel implements RenderGui {

    private final CsGuiManager manager;

    public DrawMainPanel(CsGuiManager manager) {
        this.manager = manager;
    }

    private int al(int color) {
        return CsGuiStyle.withAlpha(color, manager.getOpenProgress());
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        GuiRenderer.drawRoundedRect(projection, CsGuiLayout.x, CsGuiLayout.y, CsGuiLayout.w, CsGuiLayout.h, CsGuiLayout.radius, al(CsGuiStyle.COL_DESIGN_BG), false);
        GuiRenderer.drawOutline(projection, CsGuiLayout.x, CsGuiLayout.y, CsGuiLayout.w, CsGuiLayout.h, CsGuiLayout.radius, 1.0f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);
    }
}
