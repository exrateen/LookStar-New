package dev.lookstar.client.hud.elements;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.hud.notifications.Notification;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.render.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;

import java.awt.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ModuleMetadata(
        name = "Notifications",
        description = "Figma-style notifications",
        category = ModuleCategory.HUD
)
public class NotificationElement extends HudElement {

    private static final float HEIGHT = 22f;
    private static final float GAP = 5f;

    // Цвета в стиле Watermark
    private static final int COLOR_BG      = new Color(19, 17, 31, 255).getRGB();
    private static final int COLOR_BORDER  = new Color(30, 30, 30, 255).getRGB();
    private static final int COLOR_PREVIEW_BORDER = new Color(37, 37, 37, 255).getRGB();
    private static final int COLOR_SEP     = new Color(60, 60, 70, 255).getRGB();

    private final Animation previewAnimation = new Animation(350, Easing.CUBIC_OUT);

    private long lastIconChange = System.currentTimeMillis();
    private int iconIndex = 0;

    private final Map<Notification, Float> animatedYPositions = new HashMap<>();

    public NotificationElement() {
        super(10, 10, 115f, HEIGHT);
        drag.setCentered(true);
    }

    @SubscribeEvent
    public void onRender(HudRenderEvent event) {
        var manager = LookStarClient.getInstance().getNotificationManager();
        List<Notification> list = manager.getNotifications();
        GuiGraphics ctx = event.getContext();

        updateDrag(ctx);
        boolean inChat = mc.screen instanceof ChatScreen;

        if (inChat) previewAnimation.start();
        else previewAnimation.reverse();

        for (Notification n : list) {
            if (n.expired() && !n.getAnimation().isReversed()) {
                n.getAnimation().reverse();
            }
        }

        list.removeIf(n -> n.expired() && n.getAnimation().isReversed() && n.getAnimation().getOutput() <= 0.01f);

        float previewAnim = (float) previewAnimation.getOutput();
        if (list.isEmpty() && previewAnim <= 0.01f && !inChat) return;

        float maxWidth = 115f;
        for (Notification n : list) {
            String text = n.getPrefix() + n.getStatus();
            float textWidth = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, text, 7f);
            float width = 33f + textWidth + 10f;
            if (width > maxWidth) maxWidth = width;
        }

        drag.setWidth(maxWidth);
        float currentOffsetY = 0f;

        for (Notification n : list) {
            float anim = (float) n.getAnimation().getOutput();
            float targetY = drag.getY() + currentOffsetY;
            float currentY = animatedYPositions.getOrDefault(n, targetY);
            currentY += (targetY - currentY) * 0.15f;
            animatedYPositions.put(n, currentY);

            String text = n.getPrefix() + n.getStatus();
            float textWidth = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, text, 7f);
            float width = 33f + textWidth + 10f;
            float centeredX = drag.getX() + (drag.getWidth() - width) / 2f;
            float renderY = currentY + HEIGHT * (1f - anim);

            render(ctx, n, centeredX, renderY, anim, width);
            currentOffsetY += (HEIGHT + GAP) * anim;
        }

        float totalHeight = list.isEmpty() ? HEIGHT : Math.max(HEIGHT, currentOffsetY - GAP);
        drag.setHeight(totalHeight);
        animatedYPositions.keySet().removeIf(n -> !list.contains(n));

        if (list.isEmpty() && previewAnim > 0.01f) {
            drag.setWidth(115f);
            drag.setHeight(HEIGHT);
            renderPreview(ctx, drag.getX(), drag.getY() + HEIGHT * (1f - previewAnim), previewAnim);
        }
    }

    private void render(GuiGraphics ctx, Notification n, float x, float y, float anim, float dynamicWidth) {
        float currentWidth = dynamicWidth * (0.8f + 0.2f * anim);
        float renderX = x + (dynamicWidth - currentWidth) / 2f;

        int alpha = (int) (255 * anim);
        int bg = modifyAlpha(COLOR_BG, (int)(240 * anim));
        int border = modifyAlpha(COLOR_BORDER, alpha);
        int sepColor = modifyAlpha(COLOR_SEP, alpha);

        int iconColor = getColor(n);
        int finalIconColor = modifyAlpha(iconColor, alpha);

        GuiRenderer.drawRoundedRect(ctx, renderX, y, currentWidth, HEIGHT, 7, bg, false);
        GuiRenderer.drawOutline(ctx, renderX, y, currentWidth, HEIGHT, 7, 0.6f, border, false);

        if (anim > 0.5f) {
            MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, getIcon(n), renderX + 7, y + 4f, 13f, finalIconColor, false);
            GuiRenderer.drawRoundedRect(ctx, renderX + 26, y + 5, 1, HEIGHT - 10, 0, sepColor, false);

            String prefix = n.getPrefix();
            float prefixWidth = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, prefix, 7f);
            MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, prefix, renderX + 33, y + 6.5f, 7f, 0xFFFFFFFF, false);
            MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, n.getStatus(), renderX + 33 + prefixWidth, y + 6.5f, 7f, modifyAlpha(getColor(n), alpha), false);
        }
    }

    private void renderPreview(GuiGraphics ctx, float x, float y, float anim) {
        float width = drag.getWidth();
        int alpha = (int) (255 * anim);

        int bg = modifyAlpha(COLOR_BG, (int)(240 * anim));
        int border = modifyAlpha(COLOR_PREVIEW_BORDER, alpha);
        int sepColor = modifyAlpha(COLOR_SEP, alpha);

        if (System.currentTimeMillis() - lastIconChange > 800) {
            iconIndex = (iconIndex + 1) % 5;
            lastIconChange = System.currentTimeMillis();
        }

        GuiRenderer.drawRoundedRect(ctx, x, y, width, HEIGHT, 7, bg, false);
        GuiRenderer.drawOutline(ctx, x, y, width, HEIGHT, 7, 0.0f, border, false);

        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, getIconByIndex(iconIndex), x + 7, y + 4.5f, 13f, modifyAlpha(getColorByIndex(iconIndex), alpha), false);
        GuiRenderer.drawRoundedRect(ctx, x + 26, y + 5, 1, HEIGHT - 10, 0, sepColor, false);
        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, "Notifications", x + 33, y + 6.5f, 7f, 0xFFFFFFFF, false);
    }

    private int modifyAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    // Методы getIcon, getIconByIndex, getColor, getColorByIndex оставлены без изменений
    private String getIcon(Notification n) { return switch (n.getType()) { case ENABLE -> "o"; case DISABLE -> "u"; case WARNING -> "e"; case ERROR -> "d"; default -> "y"; }; }
    private String getIconByIndex(int index) { return switch (index) { case 0 -> "o"; case 1 -> "u"; case 2 -> "e"; case 3 -> "d"; default -> "y"; }; }
    private int getColor(Notification n) { return switch (n.getType()) { case ENABLE -> 0x55FF55; case DISABLE -> 0xFF5555; case WARNING -> 0xFFAA00; case ERROR -> 0xFF4444; default -> 0xFFFFFF; }; }
    private int getColorByIndex(int index) { return switch (index) { case 0 -> 0x55FF55; case 1 -> 0xFF5555; case 2 -> 0xFFAA00; case 3 -> 0xFF4444; default -> 0xFFFFFF; }; }
}