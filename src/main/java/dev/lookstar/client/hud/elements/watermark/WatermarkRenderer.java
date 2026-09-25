package dev.lookstar.client.hud.elements.watermark;

import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import net.minecraft.client.gui.GuiGraphics;

public class WatermarkRenderer {
    private static final float FONT_HEIGHT = 7f;
    private static final float ROW_HEIGHT = 22f;

    private static final float PADDING_LEFT_RIGHT = 10f;
    private static final float MAIN_ICON_TO_LINE = 8f;
    private static final float LINE_TO_FIRST_ITEM = 8f;

    private static final float FIXED_ICON_WIDTH = 10f;
    private static final float ICON_TO_TEXT_GAP = 5f;
    private static final float TEXT_TO_DOT_GAP = 9f;
    private static final float DOT_TO_NEXT_ICON_GAP = 9f;

    private static final float DOT_SIZE = 3.0f;
    private static final float DOT_THICKNESS = 1.5f;

    private static final float MIN_BOX_WIDTH = 40f;

    public void render(GuiGraphics ctx, WatermarkRow row, float x, float y, float alpha, float boxWidth, float progress) {
        WatermarkColors palette = new WatermarkColors(alpha * progress);

        float drawnWidth = Math.max(boxWidth, MIN_BOX_WIDTH);
        GuiRenderer.drawRoundedRect(ctx, x, y, drawnWidth, ROW_HEIGHT, 7, palette.getBg(), false);
        GuiRenderer.drawOutline(ctx, x, y, drawnWidth, ROW_HEIGHT, 7, 0.6f, palette.getBorder(), false);

        float curX = x + PADDING_LEFT_RIGHT;

        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, row.getMainIcon(), curX - 2, y + 4f, 13f, palette.getIcon(), false);
        curX += FIXED_ICON_WIDTH + MAIN_ICON_TO_LINE;

        GuiRenderer.drawRoundedRect(ctx, curX, y + 1f, 1f, 20f, 0, palette.getLine(), false);
        curX += 1f + LINE_TO_FIRST_ITEM;

        var items = row.getItems();
        for (int i = 0; i < items.size(); i++) {
            WatermarkItem item = items.get(i);
            WatermarkColors itemPalette = new WatermarkColors(alpha * progress * item.getFade());
            float textW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, item.getText(), FONT_HEIGHT);

            float itemEnd = curX + FIXED_ICON_WIDTH + ICON_TO_TEXT_GAP + textW;
            if (itemEnd > x + drawnWidth) break;

            MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, item.getIconCode(), curX, y + 4f, 13f, itemPalette.getIcon(), false);
            curX += FIXED_ICON_WIDTH + ICON_TO_TEXT_GAP;

            if (RollingTextRenderer.draw(ctx, item.getText(), item.getLastText(), item.getLastAnimStart(), curX, y + 7f, FONT_HEIGHT, 4.0F, itemPalette.getText())) {
                item.onRollComplete();
            }
            curX += textW;

            if (i < items.size() - 1) {
                curX += TEXT_TO_DOT_GAP;

                float dotY = y + (ROW_HEIGHT / 2f) - (DOT_SIZE / 2f) + 2;
                GuiRenderer.drawArc(ctx, curX, dotY, DOT_SIZE, DOT_THICKNESS, 360f, 0f, itemPalette.getMuted(), false);

                curX += DOT_SIZE + DOT_TO_NEXT_ICON_GAP;
            }
        }
    }

    public float measure(WatermarkRow row) {
        float contentWidth = PADDING_LEFT_RIGHT;
        contentWidth += FIXED_ICON_WIDTH + MAIN_ICON_TO_LINE;
        contentWidth += 1f + LINE_TO_FIRST_ITEM;

        var items = row.getItems();
        for (int i = 0; i < items.size(); i++) {
            WatermarkItem item = items.get(i);
            float textW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, item.getText(), FONT_HEIGHT);
            contentWidth += FIXED_ICON_WIDTH + ICON_TO_TEXT_GAP + textW;

            if (i < items.size() - 1) {
                contentWidth += TEXT_TO_DOT_GAP + DOT_SIZE + DOT_TO_NEXT_ICON_GAP;
            }
        }
        contentWidth += PADDING_LEFT_RIGHT;
        return contentWidth;
    }
}