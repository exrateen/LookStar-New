package dev.lookstar.client.hud.elements.common;

import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
import dev.lookstar.client.hud.HudColors;
import dev.lookstar.client.render.gui.GuiItemRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

public class TimedItemRowRenderer {
    private static final float ROW_HEIGHT = 14f;

    public void drawItemRow(GuiGraphics ctx, Item item, String name, String text, String lastText, long lastAnim, boolean isLow, int alpha, float x, float y, float elementWidth) {
        if (alpha < 5) return;

        GuiItemRenderer.drawItemNoDecorations(
                ctx,
                item.getDefaultInstance(),
                x + 7,
                y - 2,
                0.65f,
                alpha / 255f
        );

        drawBody(ctx, name, text, lastText, lastAnim, isLow, alpha, x, y, elementWidth);
    }

    public void drawTextureRow(GuiGraphics ctx, Identifier icon, String name, String text, String lastText, long lastAnim, boolean isLow, int alpha, float x, float y, float elementWidth) {
        if (alpha < 5) return;

        GuiRenderer.drawTexture(ctx, x + 6, y - 2, 10, icon, ColorUtil.reAlphaInt(HudColors.TEXT, alpha), 2, false);

        drawBody(ctx, name, text, lastText, lastAnim, isLow, alpha, x, y, elementWidth);
    }

    private void drawBody(GuiGraphics ctx, String name, String text, String lastText, long lastAnim, boolean isLow, int alpha, float x, float y, float elementWidth) {
        GuiRenderer.drawRoundedRect(ctx, x + 20, y - 1, 1f, 8f, 0, ColorUtil.reAlphaInt(HudColors.LINE, alpha), false);

        float timerW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, text, 6);
        float timerX = x + elementWidth - timerW - 14;

        int timeOutline = isLow ? ColorUtil.reAlphaInt(HudColors.LOW, alpha) : ColorUtil.reAlphaInt(HudColors.BORDER, alpha);

        GuiRenderer.drawRoundedRect(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, ColorUtil.reAlphaInt(HudColors.TIME_BG, alpha), false);
        GuiRenderer.drawOutline(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, 0.5f, timeOutline, false);

        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, name, x + 25, y - 1, 6, ColorUtil.reAlphaInt(HudColors.TEXT, alpha), false);

        int timeTextColor = isLow ? ColorUtil.reAlphaInt(HudColors.LOW, alpha) : ColorUtil.reAlphaInt(HudColors.TEXT, alpha);
        RollingTextRenderer.draw(ctx, text, lastText, lastAnim, timerX, y - 1f, 6, 2.0F, timeTextColor);
    }

    public float getRowHeight(float anim) {
        return anim * ROW_HEIGHT;
    }

    public static float measureRow(String name, String timer) {
        float nameW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, name, 6);
        float timerW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, timer, 6);
        return 25f + nameW + 15f + timerW + 14f;
    }
}
