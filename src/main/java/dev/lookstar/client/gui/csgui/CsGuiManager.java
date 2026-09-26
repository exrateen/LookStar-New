package dev.lookstar.client.gui.csgui;

import dev.lookstar.client.gui.csgui.component.*;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public class CsGuiManager {
    public final List<RenderGui> renderGuis = new ArrayList<>();

    private static ModuleCategory selectedCategory = ModuleCategory.VISUAL;
    private static boolean extraSelected = false;
    private static int selectedExtraIndex = 0;
    private static String searchQuery = "";

    private final Animation openAnim = new Animation(220, Easing.CUBIC_OUT);
    private final Animation bgAnim = new Animation(450, Easing.SINE_IN_OUT);

    public CsGuiManager() {
        init();
        openAnim.start();
        bgAnim.start();
    }

    private void init() {
        add(new DrawBackground(this));
        add(new DrawMainPanel(this));
        add(new DrawSidebarCategory(this));
        add(new DrawLogo(this));
        add(new DrawSearch(this));
        add(new DrawCategory(this));
        add(new DrawUserInfo(this));
        add(new DrawModule(this));
        add(new DrawPanelSetting(this));
        add(new DrawSetting(this));
        add(new DrawEvents(this));
        add(new DrawTheme(this));
        add(new DrawConfig(this));
        add(new DrawFriends(this));
        add(new DrawWaypoints(this));
        add(new DrawInventory(this));
        add(new DrawSetting(this));
    }

    private void add(RenderGui renderGui) {
        renderGuis.add(renderGui);
        renderGui.init(this);
    }

    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        CsGuiLayout.compute();
        float p = getOpenProgress();

        float centerX = CsGuiLayout.x + CsGuiLayout.w / 2f;
        float centerY = CsGuiLayout.y + CsGuiLayout.h / 2f;
        Matrix4f zoomed = new Matrix4f(projection);
        zoomed.scaleAround(p, p, 1f, centerX, centerY, 0f);

        for (RenderGui gui : renderGuis) {
            if (gui instanceof DrawBackground) {
                GuiRenderer.withProjection(projection, () -> gui.render(context, projection, mouseX, mouseY, delta));
                continue;
            }
            GuiRenderer.withProjection(zoomed, () -> gui.render(context, zoomed, mouseX, mouseY, delta));
        }
    }

    public void mouseClicked(float mouseX, float mouseY, int button) {
        for (int i = renderGuis.size() - 1; i >= 0; i--) {
            renderGuis.get(i).mouseClicked(mouseX, mouseY, button);
        }
    }

    public void mouseReleased(float mouseX, float mouseY, int button) {
        for (RenderGui gui : renderGuis) {
            gui.mouseReleased(mouseX, mouseY, button);
        }
    }

    public void mouseDragged(float mouseX, float mouseY, int button) {
        for (int i = renderGuis.size() - 1; i >= 0; i--) {
            renderGuis.get(i).mouseDragged(mouseX, mouseY, button);
        }
    }

    public void mouseScrolled(float mouseX, float mouseY, double amount) {
        for (RenderGui gui : renderGuis) {
            gui.mouseScrolled(mouseX, mouseY, amount);
        }
    }

    public void onClose() {
        openAnim.reverse();
        bgAnim.reverse();
        for (RenderGui gui : renderGuis) {
            gui.onClose();
        }
    }

    public float getOpenProgress() {
        return (float) openAnim.getOutput();
    }

    public float getBackgroundProgress() {
        return (float) bgAnim.getOutput();
    }

    public boolean isCloseFinished() {
        return openAnim.isReversed() && openAnim.isFinished();
    }

    public ModuleCategory getSelectedCategory() {
        return selectedCategory;
    }

    public void setSelectedCategory(ModuleCategory selectedCategory) {
        CsGuiManager.selectedCategory = selectedCategory;
    }

    public void setExtraSelected(boolean extraSelected) {
        CsGuiManager.extraSelected = extraSelected;
    }

    public boolean isExtraSelected() {
        return extraSelected;
    }

    public void setSelectedExtra(int index) {
        CsGuiManager.extraSelected = true;
        CsGuiManager.selectedExtraIndex = index;
    }

    public int getSelectedExtraIndex() {
        return selectedExtraIndex;
    }

    public static String getSearchQuery() {
        return searchQuery;
    }

    public static void setSearchQuery(String query) {
        searchQuery = query;
    }
}
