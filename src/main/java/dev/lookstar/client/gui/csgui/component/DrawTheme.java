package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.scissor.ScissorStack;
import dev.lookstar.client.util.animation.AnimationMath;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import java.awt.*;

/**
 * Автор exrateen
 * Дата создания: 12.09.2026, в 2:24
 */
public class DrawTheme implements RenderGui {

    private static final int COLUMNS = 3;
    private static final float CARD_W = 114f;
    private static final float CARD_H = 74f;
    private static final float CARD_GAP = 8f;
    private static final float GRID_Y = 8f;

    private static final float CONTENT_W = 365f;
    private static final float SECTION_LABEL_H = 12f;
    private static final float ELEM_ROW_H = 18f;
    private static final float ELEM_ROW_GAP = 2f;
    private static final float CUSTOM_SECTION_GAP = 12f;

    private static final float PICKER_TOP_GAP = 6f;
    private static final float PICKER_BOTTOM_GAP = 8f;
    private static final float SB_H = 60f;
    private static final float SLIDER_H = 6f;
    private static final float HUE_GAP = 5f;
    private static final float SLIDER_GAP = 5f;


    private static final float SCROLL_PADDING_TOP = 35f;

    private static final float SCROLL_PADDING_BOTTOM = 25f;

    private static final float SCROLL_VIEWPORT_H = 284f;

    private static final String[] THEME_NAMES = {
            "Dark", "Midnight", "Crimson", "Emerald", "Ocean", "Rose",
            "Snow", "Paper", "Frost", "Cloud"
    };

    private static final int[][] THEME_PALETTES = {
            {0xFF131111, 0xFF8B5CF6, 0xFFE0E0E0, 0xFF262226},
            {0xFF0F1117, 0xFF6366F1, 0xFFE0E0FF, 0xFF1B1E2A},
            {0xFF160F10, 0xFFEF4444, 0xFFF0E0E0, 0xFF2A191B},
            {0xFF0F1712, 0xFF22C55E, 0xFFE0F0E6, 0xFF1A2A20},
            {0xFF0F141C, 0xFF38BDF8, 0xFFE0EDF5, 0xFF1A2530},
            {0xFF190F15, 0xFFF472B6, 0xFFF5E0EC, 0xFF2B1A24},
            {0xFFF5F5F7, 0xFF6D28D9, 0xFF1A1A1A, 0xFFE8E8EE},
            {0xFFFAFAF7, 0xFF0EA5E9, 0xFF202020, 0xFFEFEFE9},
            {0xFFEEF2F7, 0xFF2563EB, 0xFF1E293B, 0xFFDDE4EE},
            {0xFFF0F0F3, 0xFF10B981, 0xFF232323, 0xFFE0E0E6}
    };

    private static final int CUSTOM_INDEX = THEME_NAMES.length;

    private static final String[] CUSTOM_ELEMENTS = {
            "Background", "Panel", "Sidebar", "Accent", "Text", "Label", "Outline"
    };

    private final CsGuiManager manager;

    private final float[] hoverAnim = new float[THEME_NAMES.length + 1];
    private final float[] selectAnim = new float[THEME_NAMES.length + 1];

    private static int selectedTheme = 0;
    private static int customElement = 3;

    private static final int[] customColors = new int[CUSTOM_ELEMENTS.length];

    static {
        customColors[0] = THEME_PALETTES[0][0];
        customColors[1] = THEME_PALETTES[0][3];
        customColors[2] = ColorUtil.darkenColor(THEME_PALETTES[0][3], 0.85f);
        customColors[3] = THEME_PALETTES[0][1];
        customColors[4] = THEME_PALETTES[0][2];
        customColors[5] = ColorUtil.lerpColor(THEME_PALETTES[0][2], THEME_PALETTES[0][0], 0.35f);
        customColors[6] = ColorUtil.lerpColor(THEME_PALETTES[0][3], 0xFFFFFFFF, 0.18f);
    }

    private boolean draggingSB = false;
    private boolean draggingHue = false;
    private boolean draggingAlpha = false;
    private boolean draggingSBAlpha = false;

    private float scrollOffset = 0f;
    private float targetScrollOffset = 0f;
    private float maxScroll = 0f;

    public DrawTheme(CsGuiManager manager) {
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

    private float getContentX() {
        return getX() + 12f;
    }

    private float getContentY() {
        return getY() - 30f;
    }

    private float getBodyTop() {
        return getContentY() + GRID_Y;
    }

    private float getViewportBottom() {
        return getBodyTop() + SCROLL_VIEWPORT_H;
    }

    private int getRows() {
        return ((THEME_NAMES.length + 1) + COLUMNS - 1) / COLUMNS;
    }

    private float getGridRowsHeight() {
        int rows = getRows();
        return rows * CARD_H + (rows - 1) * CARD_GAP;
    }

    private float getCardX(int index) {
        return getContentX() + (index % COLUMNS) * (CARD_W + CARD_GAP);
    }

    private float getCardY(int index) {
        return getBodyTop() + SCROLL_PADDING_TOP + (index / COLUMNS) * (CARD_H + CARD_GAP) + scrollOffset;
    }

    private float getCustomSectionY() {
        return getBodyTop() + SCROLL_PADDING_TOP + getGridRowsHeight() + CUSTOM_SECTION_GAP + scrollOffset;
    }

    private float getElementRowY(int index) {
        return getCustomSectionY() + SECTION_LABEL_H + index * (ELEM_ROW_H + ELEM_ROW_GAP);
    }

    private float getPickerX() {
        return getContentX();
    }

    private float getExpandedPickerY() {
        if (customElement < 0) return 0f;
        return getElementRowY(customElement) + ELEM_ROW_H + ELEM_ROW_GAP + PICKER_TOP_GAP;
    }

    private float getPickerHeight() {
        return SB_H + HUE_GAP + SLIDER_H + SLIDER_GAP + SLIDER_H;
    }

    private float getCustomSectionHeight() {
        float height = SECTION_LABEL_H + CUSTOM_ELEMENTS.length * (ELEM_ROW_H + ELEM_ROW_GAP);
        if (customElement >= 0) {
            height += PICKER_TOP_GAP + getPickerHeight() + PICKER_BOTTOM_GAP;
        }
        return height;
    }

    private int[] getCustomPalette() {
        return new int[]{customColors[0], customColors[3], customColors[4], customColors[1]};
    }

    private Color copyAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    private boolean isInside(float mouseX, float mouseY, float x, float y, float w, float h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 1) {
            return;
        }

        boolean enabled = manager.getOpenProgress() > 0.999f;

        float gridW = COLUMNS * CARD_W + (COLUMNS - 1) * CARD_GAP;
        float contentH = SCROLL_PADDING_TOP + getGridRowsHeight() + SCROLL_PADDING_BOTTOM;
        float scissorW = gridW + 4f;

        if (selectedTheme == CUSTOM_INDEX) {
            contentH += CUSTOM_SECTION_GAP + getCustomSectionHeight();
            scissorW = CONTENT_W + 4f;
        }

        float viewportH = getViewportBottom() - getBodyTop();

        maxScroll = Math.max(0f, contentH - viewportH);
        targetScrollOffset = Math.clamp(targetScrollOffset, -maxScroll, 0f);
        scrollOffset = AnimationMath.lerp(scrollOffset, targetScrollOffset, 0.25f);
        if (Math.abs(scrollOffset - targetScrollOffset) < 0.1f) scrollOffset = targetScrollOffset;

        ScissorStack.enable(getContentX() - 2f, getBodyTop() - 2f, scissorW, viewportH + 4f);

        renderGrid(context, projection, mouseX, mouseY, enabled);

        if (selectedTheme == CUSTOM_INDEX) {
            renderCustomSection(context, projection, mouseX, mouseY, enabled);
        }

        ScissorStack.disable();
    }

    private void renderGrid(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, boolean enabled) {
        int cards = THEME_NAMES.length + 1;

        for (int i = 0; i < cards; i++) {
            float cardY = getCardY(i);
            if (cardY + CARD_H < getBodyTop() || cardY > getViewportBottom()) continue;

            float cardX = getCardX(i);
            boolean hovered = enabled && isInside(mouseX, mouseY, cardX, cardY, CARD_W, CARD_H);
            float hoverTarget = hovered ? 1f : 0f;
            float selectTarget = (i == selectedTheme) ? 1f : 0f;

            hoverAnim[i] = AnimationMath.lerp(hoverAnim[i], hoverTarget, 0.2f);
            if (Math.abs(hoverAnim[i] - hoverTarget) < 0.01f) hoverAnim[i] = hoverTarget;
            selectAnim[i] = AnimationMath.lerp(selectAnim[i], selectTarget, 0.2f);
            if (Math.abs(selectAnim[i] - selectTarget) < 0.01f) selectAnim[i] = selectTarget;

            float sel = selectAnim[i];
            float hov = hoverAnim[i] * (1f - sel);

            renderCard(context, projection, i, cardX, cardY, sel, hov);
        }
    }

    private void renderCard(GuiGraphics context, Matrix4f projection, int index, float cardX, float cardY, float sel, float hov) {
        boolean custom = index == CUSTOM_INDEX;
        int[] palette = custom ? getCustomPalette() : THEME_PALETTES[index];
        int accent = palette[1];
        String name = custom ? "Custom" : THEME_NAMES[index];

        int bg = ColorUtil.lerpColor(CsGuiStyle.COL_DESIGN_BG, CsGuiStyle.COL_SIDEBAR_ACTIVE_BG, sel);
        bg = ColorUtil.lerpColor(bg, CsGuiStyle.COL_SIDEBAR_HOVER, hov * 0.85f);
        int outline = ColorUtil.lerpColor(CsGuiStyle.COL_DESIGN_OUTLINE, accent, sel);

        GuiRenderer.drawRoundedRect(projection, cardX, cardY, CARD_W, CARD_H, 6f, al(bg), false);
        GuiRenderer.drawOutline(projection, cardX, cardY, CARD_W, CARD_H, 6f, 1.0f + 0.6f * sel, al(outline), false);

        float innerX = cardX + 5f;
        float innerY = cardY + 5f;
        float innerW = CARD_W - 10f;
        float previewH = CARD_H - 23f;

        renderPreview(projection, innerX, innerY, innerW, previewH, palette);

        int nameColor = ColorUtil.lerpColor(CsGuiStyle.COL_DESIGN_LABEL, accent, sel);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, name, cardX + 5f, cardY + CARD_H - 12f, 6f, al(nameColor), false);
    }

    private void renderPreview(Matrix4f projection, float x, float y, float w, float h, int[] palette) {
        int panel = palette[0];
        int accent = palette[1];
        int text = palette[2];
        int bar = palette[3];
        int dim = ColorUtil.withAlpha(text, 0x55);

        float sx = w / 104f;
        float sy = h / 51f;
        float r = 4f * Math.min(sx, sy);
        float r2 = 2f * sy;

        GuiRenderer.drawRoundedRect(projection, x, y, w, h, r, al(panel | 0xFF000000), false);

        float sbW = w * 0.34f;
        GuiRenderer.drawRoundedRect(projection, x, y, sbW, h, r, al(bar), false);
        GuiRenderer.drawRoundedRect(projection, x + 3f * sx, y + 5f * sy, sbW - 6f * sx, 4f * sy, r2, al(accent), false);
        GuiRenderer.drawRoundedRect(projection, x + 3f * sx, y + 12f * sy, sbW - 11f * sx, 4f * sy, r2, al(dim), false);
        GuiRenderer.drawRoundedRect(projection, x + 3f * sx, y + 19f * sy, sbW - 8f * sx, 4f * sy, r2, al(dim), false);

        float cx = x + sbW + 4f * sx;
        float cw = w - sbW - 8f * sx;
        GuiRenderer.drawRoundedRect(projection, cx, y + 5f * sy, cw, 8f * sy, r2, al(bar), false);
        GuiRenderer.drawRoundedRect(projection, cx, y + 17f * sy, cw, 8f * sy, r2, al(bar), false);
        GuiRenderer.drawRoundedRect(projection, cx, y + 5f * sy, cw * 0.55f, 4f * sy, r2, 0f, r2, r2, false, al(accent));
        GuiRenderer.drawRoundedRect(projection, cx + cw - 12f * sx, y + 18.5f * sy, 10f * sx, 5f * sy, 2.5f * sy, al(accent), false);
    }

    private void renderCustomSection(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, boolean enabled) {
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, "Custom", getContentX(), getCustomSectionY() + 2f, 5.5f, al(CsGuiStyle.COL_DESIGN_LABEL), false);

        for (int i = 0; i < CUSTOM_ELEMENTS.length; i++) {
            float rowX = getContentX();
            float rowY = getElementRowY(i);
            boolean selected = i == customElement;
            boolean hover = enabled && isInside(mouseX, mouseY, rowX, rowY, CONTENT_W, ELEM_ROW_H);

            int bg = ColorUtil.lerpColor(CsGuiStyle.COL_DESIGN_BG, CsGuiStyle.COL_SIDEBAR_ACTIVE_BG, selected ? 1f : (hover ? 0.5f : 0f));
            int outline = selected ? ColorUtil.lerpColor(CsGuiStyle.COL_DESIGN_OUTLINE, customColors[i], 0.7f) : CsGuiStyle.COL_DESIGN_OUTLINE;

            GuiRenderer.drawRoundedRect(projection, rowX, rowY, CONTENT_W, ELEM_ROW_H, 4f, al(bg), false);
            GuiRenderer.drawOutline(projection, rowX, rowY, CONTENT_W, ELEM_ROW_H, 4f, 1.0f, al(outline), false);

            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, CUSTOM_ELEMENTS[i], rowX + 6f, rowY + 6f, 5.5f, al(CsGuiStyle.COL_DESIGN_LABEL), false);

            GuiRenderer.drawRoundedRect(projection, rowX + CONTENT_W - 20f, rowY + 4f, 10f, 10f, 3f, al(customColors[i]), false);
            GuiRenderer.drawOutline(projection, rowX + CONTENT_W - 20f, rowY + 4f, 10f, 10f, 3f, 1f, al(0x40FFFFFF), false);
        }

        if (customElement >= 0) {
            renderPicker(context, projection, mouseX, mouseY);
        }
    }

    private void renderPicker(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY) {
        Color c = new Color(customColors[customElement], true);
        float[] hsb = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);

        float pX = getPickerX();
        float pY = getExpandedPickerY();
        float pW = CONTENT_W;
        float pH = SB_H;

        int hueColor = Color.getHSBColor(hsb[0], 1f, 1f).getRGB();
        GuiRenderer.drawRoundedRect(projection, pX, pY, pW, pH, 4f, ColorUtil.applyAlpha(hueColor, manager.getOpenProgress()), false);
        GuiRenderer.drawRoundedRect(projection, pX, pY, pW, pH, 4f, 4f, 4f, 4f, false,
                ColorUtil.applyAlpha(0xFFFFFFFF, manager.getOpenProgress()), ColorUtil.applyAlpha(0x00FFFFFF, manager.getOpenProgress()), ColorUtil.applyAlpha(0x00FFFFFF, manager.getOpenProgress()), ColorUtil.applyAlpha(0xFFFFFFFF, manager.getOpenProgress()));
        GuiRenderer.drawRoundedRect(projection, pX, pY, pW, pH, 4f, 4f, 4f, 4f, false,
                ColorUtil.applyAlpha(0xFF000000, manager.getOpenProgress()), ColorUtil.applyAlpha(0xFF000000, manager.getOpenProgress()), ColorUtil.applyAlpha(0x00000000, manager.getOpenProgress()), ColorUtil.applyAlpha(0x00000000, manager.getOpenProgress()));
        GuiRenderer.drawOutline(projection, pX, pY, pW, pH, 4f, 1f, ColorUtil.applyAlpha(0x30FFFFFF, manager.getOpenProgress()), false);

        float sbX = pX + (hsb[1] * pW);
        float sbY = pY + ((1f - hsb[2]) * pH);
        GuiRenderer.drawOutline(projection, sbX - 2, sbY - 2, 4, 4, 2, 1.5f, ColorUtil.applyAlpha(0xFFFFFFFF, manager.getOpenProgress()), false);
        GuiRenderer.drawOutline(projection, sbX - 3, sbY - 3, 6, 6, 3, 1.0f, ColorUtil.applyAlpha(0x80000000, manager.getOpenProgress()), false);

        float hueY = pY + pH + HUE_GAP;
        float segW = pW / 6f;
        for (int i = 0; i < 6; i++) {
            int c1 = Color.HSBtoRGB(i / 6f, 1f, 1f);
            int c2 = Color.HSBtoRGB((i + 1f) / 6f, 1f, 1f);
            GuiRenderer.drawRoundedRect(projection, pX + i * segW, hueY, segW + 0.5f, SLIDER_H, 0f, 0f, 0f, 0f, false,
                    ColorUtil.applyAlpha(c1, manager.getOpenProgress()), ColorUtil.applyAlpha(c2, manager.getOpenProgress()), ColorUtil.applyAlpha(c2, manager.getOpenProgress()), ColorUtil.applyAlpha(c1, manager.getOpenProgress()));
        }
        GuiRenderer.drawOutline(projection, pX, hueY, pW, SLIDER_H, 3f, 1f, ColorUtil.applyAlpha(0x30FFFFFF, manager.getOpenProgress()), false);
        float hX = pX + (hsb[0] * pW);
        GuiRenderer.drawRoundedRect(projection, hX - 1.5f, hueY - 1, 3, SLIDER_H + 2, 1, ColorUtil.applyAlpha(0xFFFFFFFF, manager.getOpenProgress()), false);

        float alphaY = hueY + SLIDER_H + SLIDER_GAP;
        for (float cx = 0; cx < pW; cx += 4f) {
            for (float cy = 0; cy < SLIDER_H; cy += 4f) {
                int col = (((int) (cx / 4f) + (int) (cy / 4f)) % 2 == 0) ? 0xFFFFFFFF : 0xFFB0B0B0;
                GuiRenderer.drawRoundedRect(projection, pX + cx, alphaY + cy, Math.min(4f, pW - cx), Math.min(4f, SLIDER_H - cy), 0, ColorUtil.applyAlpha(col, manager.getOpenProgress()), false);
            }
        }
        int colorNoAlpha = customColors[customElement] & 0x00FFFFFF;
        GuiRenderer.drawRoundedRect(projection, pX, alphaY, pW, SLIDER_H, 0f, 0f, 0f, 0f, false,
                ColorUtil.applyAlpha(colorNoAlpha, manager.getOpenProgress()), ColorUtil.applyAlpha(customColors[customElement], manager.getOpenProgress()), ColorUtil.applyAlpha(customColors[customElement], manager.getOpenProgress()), ColorUtil.applyAlpha(colorNoAlpha, manager.getOpenProgress()));
        GuiRenderer.drawOutline(projection, pX, alphaY, pW, SLIDER_H, 3f, 1f, ColorUtil.applyAlpha(0x30FFFFFF, manager.getOpenProgress()), false);
        float aX = pX + ((c.getAlpha() / 255f) * pW);
        GuiRenderer.drawRoundedRect(projection, aX - 1.5f, alphaY - 1, 3, SLIDER_H + 2, 1, ColorUtil.applyAlpha(0xFFFFFFFF, manager.getOpenProgress()), false);

        String hex = String.format("#%08X", customColors[customElement]);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, hex, pX + pW - 42f, alphaY + SLIDER_H + 3f, 5.5f, al(CsGuiStyle.COL_DESIGN_VALUE), false);

        updateDrag(mouseX, mouseY, hsb, pX, pY, pW, pH);
    }

    private void updateDrag(float mouseX, float mouseY, float[] hsb, float pX, float pY, float pW, float pH) {
        Color c = new Color(customColors[customElement], true);

        if (draggingSB) {
            float sat = (float) Math.clamp((mouseX - pX) / pW, 0, 1);
            float bri = 1f - (float) Math.clamp((mouseY - pY) / pH, 0, 1);
            customColors[customElement] = copyAlpha(Color.getHSBColor(hsb[0], sat, bri), c.getAlpha()).getRGB();
        } else if (draggingHue) {
            float hue = (float) Math.clamp((mouseX - pX) / pW, 0, 1);
            customColors[customElement] = copyAlpha(Color.getHSBColor(hue, hsb[1], hsb[2]), c.getAlpha()).getRGB();
        } else if (draggingAlpha || draggingSBAlpha) {
            int nextAlpha = (int) ((float) Math.clamp((mouseX - pX) / pW, 0, 1) * 255);
            customColors[customElement] = ColorUtil.withAlpha(customColors[customElement], nextAlpha);
        }
    }

    @Override
    public void mouseClicked(float mouseX, float mouseY, int button) {
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 1 || button != 0) {
            return;
        }

        int cards = THEME_NAMES.length + 1;
        for (int i = 0; i < cards; i++) {
            float cardY = getCardY(i);
            if (cardY + CARD_H < getBodyTop() || cardY > getViewportBottom()) continue;
            if (isInside(mouseX, mouseY, getCardX(i), cardY, CARD_W, CARD_H)) {
                selectedTheme = i;
                return;
            }
        }

        if (selectedTheme != CUSTOM_INDEX) {
            return;
        }

        for (int i = 0; i < CUSTOM_ELEMENTS.length; i++) {
            if (isInside(mouseX, mouseY, getContentX(), getElementRowY(i), CONTENT_W, ELEM_ROW_H)) {
                customElement = (customElement == i) ? -1 : i;
                return;
            }
        }

        if (customElement < 0) {
            return;
        }

        float pX = getPickerX();
        float pY = getExpandedPickerY();
        if (mouseX >= pX && mouseX <= pX + CONTENT_W) {
            float hueY = pY + SB_H + HUE_GAP;
            float alphaY = hueY + SLIDER_H + SLIDER_GAP;
            if (mouseY >= pY && mouseY <= pY + SB_H) draggingSB = true;
            else if (mouseY >= hueY && mouseY <= hueY + SLIDER_H) draggingHue = true;
            else if (mouseY >= alphaY && mouseY <= alphaY + SLIDER_H) draggingSBAlpha = true;
        }
    }

    @Override
    public void mouseReleased(float mouseX, float mouseY, int button) {
        draggingSB = false;
        draggingHue = false;
        draggingAlpha = false;
        draggingSBAlpha = false;
    }

    @Override
    public void mouseScrolled(float mouseX, float mouseY, double amount) {
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 1) {
            return;
        }

        if (mouseX < getContentX() - 2f || mouseX > getContentX() + COLUMNS * CARD_W + (COLUMNS - 1) * CARD_GAP) {
            return;
        }
        if (mouseY < getBodyTop() || mouseY > getViewportBottom()) {
            return;
        }

        targetScrollOffset += (float) (amount * 12.0);
        targetScrollOffset = Math.clamp(targetScrollOffset, -maxScroll, 0f);
    }
}
