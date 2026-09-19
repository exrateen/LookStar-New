package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.gui.csgui.component.events.DrawFunTime;
import dev.lookstar.client.gui.csgui.component.events.DrawHollyWorld;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.util.animation.AnimationMath;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import java.awt.*;

public class DrawEvents implements RenderGui {

    private final CsGuiManager manager;

    private static int networkTab = 0;

    private final float[] tabAlphas = new float[NETWORK_TABS.length];

    private static final String[] NETWORK_TABS = {"FunTime", "HollyWorld"};



    private static final int NETWORK_ACTIVE_COLOR = new Color(28, 26, 27, 255).getRGB();
    private static final int NETWORK_INACTIVE_COLOR = new Color(24, 22, 23, 255).getRGB();

    private static final float NETWORK_TAB_WIDTH = 181f;
    private static final float NETWORK_TAB_HEIGHT = 24f;
    private static final float NETWORK_RADIUS = 5f;
    private static final float NETWORK_TEXT_Y = 7f;
    private static final float NETWORK_X = 12f;
    private static final float NETWORK_Y = -30f;
    private static final float NETWORK_TAB_GAP = 4f;
    private static final float NETWORK_TEXT_X = 75f;
    private static final float NETWORK_TEXT_SIZE = 6.5f;

    private final DrawFunTime funTime;
    private final DrawHollyWorld hollyWorld;

    public DrawEvents(CsGuiManager manager) {
        this.manager = manager;
        this.funTime = new DrawFunTime(manager);
        this.hollyWorld = new DrawHollyWorld(manager);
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

    private void renderNetworkTabs(GuiGraphics context, Matrix4f projection, float x, float y, int textColor) {
        float currentX = x + NETWORK_X;
        float currentY = y + NETWORK_Y;

        for (int i = 0; i < NETWORK_TABS.length; i++) {
            float target = (i == networkTab) ? 1f : 0f;
            tabAlphas[i] = AnimationMath.lerp(tabAlphas[i], target, 0.2f);
            if (Math.abs(tabAlphas[i] - target) < 0.01f) tabAlphas[i] = target;

            int bg = ColorUtil.lerpColor(NETWORK_INACTIVE_COLOR, NETWORK_ACTIVE_COLOR, tabAlphas[i]);
            GuiRenderer.drawRoundedRect(projection, currentX, currentY, NETWORK_TAB_WIDTH, NETWORK_TAB_HEIGHT, NETWORK_RADIUS, al(bg), false);
            GuiRenderer.drawOutline(projection, currentX, currentY, NETWORK_TAB_WIDTH, NETWORK_TAB_HEIGHT, NETWORK_RADIUS, 1.0F, CsGuiStyle.COL_DESIGN_OUTLINE, false);

            int alpha = (int) (150 + tabAlphas[i] * 105) & 0xFF;
            int color = CsGuiStyle.withAlpha(textColor, alpha);

            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, NETWORK_TABS[i], currentX + NETWORK_TEXT_X, currentY + NETWORK_TEXT_Y, NETWORK_TEXT_SIZE, color, false);

            currentX += NETWORK_TAB_WIDTH + NETWORK_TAB_GAP;
        }
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 0) {
            return;
        }

        float progress = manager.getOpenProgress();
        int textColor = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_VALUE, progress);

        float x = getX();
        float y = getY();

        renderNetworkTabs(context, projection, x, y, textColor);

        if (networkTab == 0) {
            funTime.render(context, projection);
        } else {
            hollyWorld.render(context, projection);
        }
    }

    @Override
    public void mouseClicked(float mouseX, float mouseY, int button) {
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 0 || button != 0) {
            return;
        }

        float x = getX();
        float y = getY();

        float networkX = x + NETWORK_X;
        float networkY = y + NETWORK_Y;

        for (int i = 0; i < NETWORK_TABS.length; i++) {
            if (isInside(mouseX, mouseY, networkX, networkY, NETWORK_TAB_WIDTH, NETWORK_TAB_HEIGHT)) {
                if (networkTab != i) {
                    networkTab = i;
                }
                return;
            }
            networkX += NETWORK_TAB_WIDTH + NETWORK_TAB_GAP;
        }

        if (networkTab == 0) {
            funTime.mouseClicked(mouseX, mouseY, button);
        } else {
            hollyWorld.mouseClicked(mouseX, mouseY, button);
        }
    }

    @Override
    public void mouseScrolled(float mouseX, float mouseY, double amount) {
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 0) {
            return;
        }

        if (networkTab == 0) {
            funTime.mouseScrolled(mouseX, mouseY, amount);
        } else {
            hollyWorld.mouseScrolled(amount);
        }
    }

    private boolean isInside(float mouseX, float mouseY, float x, float y, float width, float height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }
}
