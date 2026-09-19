package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.util.animation.AnimationMath;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import java.awt.*;

public class DrawCategory implements RenderGui {

    private static final int CATEGORY_COLOR = new Color(28, 26, 27, 255).getRGB();

    private final CsGuiManager manager;
    private float animY = -1f;
    private float animAlpha = 0f;

    public DrawCategory(CsGuiManager manager) {
        this.manager = manager;
    }

    private int al(int color) {
        return CsGuiStyle.withAlpha(color, manager.getOpenProgress());
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        float x = CsGuiLayout.x + 5f;
        float y = CsGuiLayout.y + 38.5f;
        float w = 224f / 2f;
        float h = 445f / 2f;
        float r = 0;

//        float r = CsGuiLayout.radius;

        // Фон панели
        GuiRenderer.drawRoundedRect(projection, x, y, w, h, r, al(CsGuiStyle.COL_DESIGN_BG), false);
        GuiRenderer.drawOutline(projection, x, y, w, h, r, 1.0f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);

        ModuleCategory[] categories = ModuleCategory.values();

        String[][] extraItems = {
                {"S", "Events"},
                {"P", "Theme"},
                {"C", "Configs"}
        };

        float startY = CsGuiLayout.y + 50.5f;
        float spacingY = 25f;
        float[] textXOffsets = {45f, 53f, 51f, 51f, 46f};

        // Вычисляем целевую позицию выделения
        float targetY = -1f;
        float targetAlpha = 0f;

        for (int i = 0; i < categories.length; i++) {
            float currentY = startY + (i * spacingY);
            boolean selected = manager.getSelectedCategory() == categories[i] && !manager.isExtraSelected();
            if (selected) {
                targetY = currentY;
                targetAlpha = 1f;
            }
        }

        float extraStartY = startY + (categories.length * spacingY) + 10f;
        float[] extraTextXOffsets = {45f, 45f, 43f};

        for (int i = 0; i < extraItems.length; i++) {
            float currentY = extraStartY + (i * spacingY);
            boolean selected = manager.isExtraSelected() && manager.getSelectedExtraIndex() == i;
            if (selected) {
                targetY = currentY;
                targetAlpha = 1f;
            }
        }

        // Анимация выделения
        if (targetY < 0f) {
            animAlpha = AnimationMath.lerp(animAlpha, 0f, 0.2f);
            if (animAlpha < 0.01f) animAlpha = 0f;
        } else {
            if (animY < 0f) animY = targetY;
            animY = AnimationMath.lerp(animY, targetY, 0.2f);
            if (Math.abs(animY - targetY) < 0.1f) animY = targetY;
            animAlpha = AnimationMath.lerp(animAlpha, targetAlpha, 0.2f);
        }

        // Фон выделения (рисуем ДО текста)
        if (animAlpha > 0.01f) {
            int baseAlpha = (int) (animAlpha * 255) & 0xFF;
            int openAlpha = (int) (baseAlpha * manager.getOpenProgress()) & 0xFF;
            int bgColor = (openAlpha << 24) | (CATEGORY_COLOR & 0x00FFFFFF);
            int outlineColor = (openAlpha << 24) | (CsGuiStyle.COL_DESIGN_OUTLINE & 0x00FFFFFF);
            float rectX = CsGuiLayout.x + 11f;
            GuiRenderer.drawRoundedRect(projection, rectX, animY - 5, 100.0f, 48f / 2f, 10f / 2f, bgColor, false);
            GuiRenderer.drawOutline(projection, rectX, animY - 5, 100.0f, 48f / 2f, 10f / 2f, 1.0f, outlineColor, false);
        }

        // 1. Отрисовка основных категорий (текст поверх выделения)
        for (int i = 0; i < categories.length; i++) {
            ModuleCategory category = categories[i];
            float currentY = startY + (i * spacingY);

            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, category.getIcon(), CsGuiLayout.x + 15f, currentY, 10, al(CsGuiStyle.COL_DESIGN_LABEL), false);
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, category.getName(), CsGuiLayout.x + textXOffsets[i], currentY, 10, al(CsGuiStyle.COL_DESIGN_VALUE), false);
        }

        // Разделитель
        GuiRenderer.drawRoundedRect(projection, x, CsGuiLayout.y + 175f, w, 1, 0, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);

        // 2. Отрисовка дополнительных элементов
        for (int i = 0; i < extraItems.length; i++) {
            float currentY = extraStartY + (i * spacingY);

            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, extraItems[i][0], CsGuiLayout.x + 15f, currentY, 10, al(CsGuiStyle.COL_DESIGN_LABEL), false);
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, extraItems[i][1], CsGuiLayout.x + extraTextXOffsets[i], currentY, 10, al(CsGuiStyle.COL_DESIGN_VALUE), false);
        }
    }

    @Override
    public void mouseClicked(float mouseX, float mouseY, int button) {
        if (button != 0) return;

        ModuleCategory[] categories = ModuleCategory.values();

        float startY = CsGuiLayout.y + 50.5f;
        float spacingY = 25f;

        float btnWidth = 100.0f;
        float btnHeight = 48f / 2f;
        float btnX = CsGuiLayout.x + 7f + 4f;

        for (int i = 0; i < categories.length; i++) {
            float currentY = startY + (i * spacingY);
            float btnY = currentY - 5f;

            if (mouseX >= btnX && mouseX <= btnX + btnWidth && mouseY >= btnY && mouseY <= btnY + btnHeight) {
                manager.setSelectedCategory(categories[i]);
                manager.setExtraSelected(false);
                return;
            }
        }

        float extraStartY = startY + (categories.length * spacingY) + 10f;
        for (int i = 0; i < 3; i++) {
            float currentY = extraStartY + (i * spacingY);
            float btnY = currentY - 5f;

            if (mouseX >= btnX && mouseX <= btnX + btnWidth && mouseY >= btnY && mouseY <= btnY + btnHeight) {
                manager.setSelectedExtra(i);
                return;
            }
        }
    }


}
