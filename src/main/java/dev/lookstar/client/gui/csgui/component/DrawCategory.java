package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.scissor.ScissorStack;
import dev.lookstar.client.util.animation.AnimationMath;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import java.awt.*;

public class DrawCategory implements RenderGui {

    private static final int CATEGORY_COLOR = new Color(28, 26, 27, 255).getRGB();

    public static final String[][] EXTRA_ITEMS = {
            {"S", "Events"},
            {"P", "Theme"},
            {"C", "Configs"},
            {"F", "Friends"},
            {"W", "Waypoints"},
            {"I", "Inventory"}
    };

    private static final float PANEL_W = 224f / 2f;
    private static final float PANEL_H = 445f / 2f;

    private static final float SPACING_Y = 25f;
    private static final float ITEM_H = 48f / 2f;
    private static final float ITEM_W = 100f;
    private static final float ITEM_TOP_PAD = 5f;
    private static final float BLOCK_GAP = 10f;

    private static final float ICON_X = 15f;
    private static final float TEXT_SIZE = 10f;

    private static final float LIST_TOP = 45.5f;
    private static final float LIST_BOTTOM = 255f;
    private static final float LIST_START_Y = LIST_TOP + ITEM_TOP_PAD;

    private static final float SCROLL_STEP = 12f;

    private final CsGuiManager manager;
    private float animY = -1f;
    private float animAlpha = 0f;
    private float scrollOffset;
    private float targetScrollOffset;
    private float maxScroll;

    public DrawCategory(CsGuiManager manager) {
        this.manager = manager;
    }

    private int al(int color) {
        return CsGuiStyle.withAlpha(color, manager.getOpenProgress());
    }

    private float panelX() {
        return CsGuiLayout.x + 5f;
    }

    private float panelY() {
        return CsGuiLayout.y + 38.5f;
    }

    private float listViewTop() {
        return CsGuiLayout.y + LIST_TOP;
    }

    private float listViewBottom() {
        return CsGuiLayout.y + LIST_BOTTOM;
    }

    private float itemX() {
        return CsGuiLayout.x + 11f;
    }

    private float categoryNameX(int index) {
        return switch (index) {
            case 0 -> 45f;
            case 1 -> 53f;
            case 2 -> 51f;
            case 3 -> 51f;
            default -> 47f;
        };
    }

    private float extraNameX(int index) {
        return switch (index) {
            case 0 -> 45f;
            case 1 -> 45f;
            case 2 -> 43f;
            case 3 -> 44f;
            case 4 -> 38f;
            default -> 40f;
        };
    }

    private float extrasTop(int categoryCount) {
        return CsGuiLayout.y + LIST_START_Y + (categoryCount * SPACING_Y) + BLOCK_GAP;
    }

    private float dividerY(int categoryCount) {
        return extrasTop(categoryCount) - BLOCK_GAP;
    }

    private void updateScrollBounds(int categoryCount) {
        if (categoryCount <= 0) {
            maxScroll = 0f;
            return;
        }
        float firstTop = CsGuiLayout.y + LIST_START_Y - ITEM_TOP_PAD;
        float lastBottom = extrasTop(categoryCount) + ((EXTRA_ITEMS.length - 1) * SPACING_Y)
                + ITEM_H - ITEM_TOP_PAD;
        maxScroll = Math.max(0f, (lastBottom - firstTop) - (listViewBottom() - listViewTop()));
        targetScrollOffset = Math.clamp(targetScrollOffset, -maxScroll, 0f);
        scrollOffset = Math.clamp(scrollOffset, -maxScroll, 0f);
    }

    private void scrollIntoView(float textY) {
        float top = textY - ITEM_TOP_PAD;
        float bottom = top + ITEM_H;

        if (top < listViewTop()) {
            targetScrollOffset += top - listViewTop();
        } else if (bottom > listViewBottom()) {
            targetScrollOffset -= bottom - listViewBottom();
        }
        targetScrollOffset = Math.clamp(targetScrollOffset, -maxScroll, 0f);
    }

    private boolean outsideItem(float mouseX, float mouseY, float textY) {
        float btnX = itemX();
        float btnY = textY - ITEM_TOP_PAD;
        return mouseX < btnX || mouseX > btnX + ITEM_W
                || mouseY < btnY || mouseY > btnY + ITEM_H;
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        float x = panelX();
        float y = panelY();

        GuiRenderer.drawRoundedRect(projection, x, y, PANEL_W, PANEL_H, 0, al(CsGuiStyle.COL_DESIGN_BG), false);
        GuiRenderer.drawOutline(projection, x, y, PANEL_W, PANEL_H, 0, 1.0f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);

        ModuleCategory[] categories = ModuleCategory.values();

        updateScrollBounds(categories.length);
        scrollOffset = AnimationMath.lerp(scrollOffset, targetScrollOffset, 0.25f);
        if (Math.abs(scrollOffset - targetScrollOffset) < 0.1f) {
            scrollOffset = targetScrollOffset;
        }

        float firstY = CsGuiLayout.y + LIST_START_Y + scrollOffset;
        float extrasY = extrasTop(categories.length) + scrollOffset;

        boolean extraSelected = manager.isExtraSelected();

        float targetY = -1f;
        float targetAlpha = 0f;

        for (int i = 0; i < categories.length; i++) {
            if (!extraSelected && manager.getSelectedCategory() == categories[i]) {
                targetY = CsGuiLayout.y + LIST_START_Y + (i * SPACING_Y);
                targetAlpha = 1f;
            }
        }

        for (int i = 0; i < EXTRA_ITEMS.length; i++) {
            if (extraSelected && manager.getSelectedExtraIndex() == i) {
                targetY = extrasTop(categories.length) + (i * SPACING_Y);
                targetAlpha = 1f;
            }
        }

        if (targetY < 0f) {
            animAlpha = AnimationMath.lerp(animAlpha, 0f, 0.2f);
            if (animAlpha < 0.01f) animAlpha = 0f;
        } else {
            if (animY < 0f) animY = targetY;
            animY = AnimationMath.lerp(animY, targetY, 0.2f);
            if (Math.abs(animY - targetY) < 0.1f) animY = targetY;
            animAlpha = AnimationMath.lerp(animAlpha, targetAlpha, 0.2f);
        }

        ScissorStack.enable(x, listViewTop(), PANEL_W, listViewBottom() - listViewTop());

        if (animAlpha > 0.01f) {
            int baseAlpha = (int) (animAlpha * 255) & 0xFF;
            int openAlpha = (int) (baseAlpha * manager.getOpenProgress()) & 0xFF;
            float highlightY = animY + scrollOffset;
            float rectX = itemX();
            GuiRenderer.drawRoundedRect(projection, rectX, highlightY - ITEM_TOP_PAD, ITEM_W, ITEM_H, 10f / 2f, ColorUtil.withAlpha(CATEGORY_COLOR, openAlpha), false);
            GuiRenderer.drawOutline(projection, rectX, highlightY - ITEM_TOP_PAD, ITEM_W, ITEM_H, 10f / 2f, 1.0f, ColorUtil.withAlpha(CsGuiStyle.COL_DESIGN_OUTLINE, openAlpha), false);
        }

        for (int i = 0; i < categories.length; i++) {
            float currentY = firstY + (i * SPACING_Y);
            if (currentY < listViewTop() - 10 || currentY > listViewBottom()) continue;

            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, categories[i].getIcon(), CsGuiLayout.x + ICON_X, currentY, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_LABEL), false);
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, categories[i].getName(), CsGuiLayout.x + categoryNameX(i), currentY, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_VALUE), false);
        }

        GuiRenderer.drawRoundedRect(projection, x, dividerY(categories.length) - 1 + scrollOffset, PANEL_W, 1, 0, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);

        for (int i = 0; i < EXTRA_ITEMS.length; i++) {
            float currentY = extrasY + (i * SPACING_Y);
            if (currentY < listViewTop() || currentY > listViewBottom()) continue;

            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, EXTRA_ITEMS[i][0], CsGuiLayout.x + ICON_X, currentY, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_LABEL), false);
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, EXTRA_ITEMS[i][1], CsGuiLayout.x + extraNameX(i), currentY, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_VALUE), false);
        }

        ScissorStack.disable();
    }

    @Override
    public void mouseClicked(float mouseX, float mouseY, int button) {
        if (button != 0) return;

        ModuleCategory[] categories = ModuleCategory.values();
        updateScrollBounds(categories.length);

        if (mouseX < panelX() || mouseX > panelX() + PANEL_W) return;
        if (mouseY < listViewTop() || mouseY > listViewBottom()) return;

        float firstY = CsGuiLayout.y + LIST_START_Y + scrollOffset;
        for (int i = 0; i < categories.length; i++) {
            float currentY = firstY + (i * SPACING_Y);
            if (outsideItem(mouseX, mouseY, currentY)) continue;

            manager.setSelectedCategory(categories[i]);
            manager.setExtraSelected(false);
            scrollIntoView(currentY);
            return;
        }

        float extrasY = extrasTop(categories.length) + scrollOffset;
        for (int i = 0; i < EXTRA_ITEMS.length; i++) {
            float currentY = extrasY + (i * SPACING_Y);
            if (outsideItem(mouseX, mouseY, currentY)) continue;

            manager.setSelectedExtra(i);
            scrollIntoView(currentY);
            return;
        }
    }

    @Override
    public void mouseScrolled(float mouseX, float mouseY, double amount) {
        if (mouseX < panelX() || mouseX > panelX() + PANEL_W) return;
        if (mouseY < panelY() || mouseY > panelY() + PANEL_H) return;

        updateScrollBounds(ModuleCategory.values().length);
        if (maxScroll <= 0f) return;

        targetScrollOffset = Math.clamp(targetScrollOffset + (float) (amount * SCROLL_STEP), -maxScroll, 0f);
    }
}
