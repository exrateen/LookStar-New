package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.render.gui.GuiRenderer;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

/**
 * Вертикальный разделитель перед панелью настроек.
 * Автор exrateen
 */
public class DrawPanelSetting implements RenderGui {

    private final CsGuiManager manager;

    public DrawPanelSetting(CsGuiManager manager) {
        this.manager = manager;
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        if (manager.isExtraSelected()) {
            return;
        }

        int color = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_OUTLINE, manager.getOpenProgress());
        GuiRenderer.drawRoundedRect(projection, CsGuiLayout.x + CsGuiLayout.SETTINGS_SPLIT, CsGuiLayout.y, 1, CsGuiLayout.h, 0, color, false);
    }
}

//package dev.lookstar.client.gui.csgui.component;
//
//import dev.lookstar.client.gui.csgui.CsGuiLayout;
//import dev.lookstar.client.gui.csgui.CsGuiManager;
//import dev.lookstar.client.gui.csgui.CsGuiStyle;
//import dev.lookstar.client.gui.csgui.RenderGui;
//import dev.lookstar.client.render.gui.GuiRenderer;
//import net.minecraft.client.gui.GuiGraphics;
//import org.joml.Matrix4f;
//
///**
// * Вертикальный разделитель перед панелью настроек.
// * Автор exrateen
// */
//public class DrawPanelSetting implements RenderGui {
//
//    private final CsGuiManager manager;
//
//    public DrawPanelSetting(CsGuiManager manager) {
//        this.manager = manager;
//    }
//
//    @Override
//    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
//        int color = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_OUTLINE, manager.getOpenProgress());
//        GuiRenderer.drawRoundedRect(projection, CsGuiLayout.x + CsGuiLayout.SETTINGS_SPLIT, CsGuiLayout.y, 1, CsGuiLayout.h, 0, color, false);
//    }
//}
