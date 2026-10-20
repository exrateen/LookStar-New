package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

public class DrawWaypoints implements RenderGui {

    private final CsGuiManager manager;

    public DrawWaypoints(CsGuiManager manager) {
        this.manager = manager;
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 4) {
            return;
        }

        float progress = manager.getOpenProgress();
        int value = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_VALUE, progress);
        int label = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_LABEL, progress);

        float x = CsGuiLayout.x + 130f;
        float y = CsGuiLayout.y + 150f;

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, TranslationManager.translate("lookstar.page.waypoints"), x, y, 10, value, false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, TranslationManager.translate("lookstar.place.development"), x, y + 14f, 6f, label, false);
    }
}
