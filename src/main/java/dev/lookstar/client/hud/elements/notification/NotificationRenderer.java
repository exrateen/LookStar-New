package dev.lookstar.client.hud.elements.notification;

import dev.lookstar.client.hud.HudColors;
import dev.lookstar.client.hud.notifications.Notification;
import dev.lookstar.client.hud.notifications.NotificationType;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;

import java.awt.*;

public class NotificationRenderer {
    private static final float HEIGHT = 22f;
    private static final int COLOR_PREVIEW_BORDER = new Color(37, 37, 37, 255).getRGB();

    public static void render(GuiGraphics ctx, Notification n, float x, float y, float anim, float dynamicWidth) {
        float currentWidth = dynamicWidth * (0.8f + 0.2f * anim);
        float renderX = x + (dynamicWidth - currentWidth) / 2f;

        int alpha = (int) (255 * anim);
        int bg = ColorUtil.reAlphaInt(HudColors.BG, (int)(240 * anim));
        int border = ColorUtil.reAlphaInt(HudColors.BORDER, alpha);
        int sepColor = ColorUtil.reAlphaInt(HudColors.SEP, alpha);

        int iconColor = ColorUtil.reAlphaInt(n.getType().getColor(), alpha);

        GuiRenderer.drawRoundedRect(ctx, renderX, y, currentWidth, HEIGHT, 7, bg, false);
        GuiRenderer.drawOutline(ctx, renderX, y, currentWidth, HEIGHT, 7, 0.6f, border, false);

        if (anim > 0.5f) {
            MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, n.getType().getIcon(), renderX + 7, y + 4f, 13f, iconColor, false);
            GuiRenderer.drawRoundedRect(ctx, renderX + 26, y + 5, 1, HEIGHT - 10, 0, sepColor, false);

            String prefix = n.getPrefix();
            float prefixWidth = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, prefix, 7f);
            MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, prefix, renderX + 33, y + 6.5f, 7f, 0xFFFFFFFF, false);
            MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, n.getStatus(), renderX + 33 + prefixWidth, y + 6.5f, 7f, ColorUtil.reAlphaInt(n.getType().getColor(), alpha), false);
        }
    }

    public static void renderPreview(GuiGraphics ctx, float x, float y, float anim, float width, int iconIndex) {
        int alpha = (int) (255 * anim);

        int bg = ColorUtil.reAlphaInt(HudColors.BG, (int)(240 * anim));
        int border = ColorUtil.reAlphaInt(COLOR_PREVIEW_BORDER, alpha);
        int sepColor = ColorUtil.reAlphaInt(HudColors.SEP, alpha);

        GuiRenderer.drawRoundedRect(ctx, x, y, width, HEIGHT, 7, bg, false);
        GuiRenderer.drawOutline(ctx, x, y, width, HEIGHT, 7, 0.0f, border, false);

        NotificationType type = previewType(iconIndex);
        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, type.getIcon(), x + 7, y + 4.5f, 13f, ColorUtil.reAlphaInt(type.getColor(), alpha), false);
        GuiRenderer.drawRoundedRect(ctx, x + 26, y + 5, 1, HEIGHT - 10, 0, sepColor, false);
        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, "Notifications", x + 33, y + 6.5f, 7f, 0xFFFFFFFF, false);
    }

    private static NotificationType previewType(int index) {
        return switch (index) {
            case 0 -> NotificationType.ENABLE;
            case 1 -> NotificationType.DISABLE;
            case 2 -> NotificationType.WARNING;
            case 3 -> NotificationType.ERROR;
            default -> NotificationType.INFO;
        };
    }
}
