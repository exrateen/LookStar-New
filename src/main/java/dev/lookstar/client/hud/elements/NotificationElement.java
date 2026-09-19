package dev.lookstar.client.hud.elements;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.hud.notifications.Notification;
import dev.lookstar.client.hud.elements.notification.NotificationRenderer;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import dev.lookstar.client.util.draggable.Draggable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ModuleMetadata(name = "Notifications", description = "Уведомления клиента", category = ModuleCategory.HUD)
public class NotificationElement extends HudElement {

    private static final float HEIGHT = 22f;
    private static final float GAP = 5f;

    private final Animation previewAnimation = new Animation(350, Easing.CUBIC_OUT);

    private long lastIconChange = System.currentTimeMillis();
    private int iconIndex = 0;

    private final Map<Notification, Float> animatedYPositions = new HashMap<>();

    public NotificationElement() {
        super(10, 10, 115f, HEIGHT);
        drag.setCentered(true);
        // кламп по номиналу: рост стека вниз не должен сдвигать якорь к краю
        drag.setNominalBounds(115f, HEIGHT);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        previewAnimation.reset();
        previewAnimation.start();
    }

    @Override
    public void onDisable() {
        previewAnimation.reverse();
        fadingOut = true;
    }

    @SubscribeEvent
    public void onRender(HudRenderEvent event) {
        if (handleFadeOut(previewAnimation)) return;
        if (mc.options.hideGui) return;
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

        // направление роста стека: вниз по умолчанию; если снизу другой
        // HUD-элемент (TargetHUD и т.п.) или край экрана — стек растёт ВВЕРХ,
        // якорь при этом остаётся на месте и одиночное уведомление не двигается
        int count = list.size();
        float[] slots = new float[count];
        for (int i = 0; i < count; i++) {
            slots[i] = (HEIGHT + GAP) * (float) list.get(i).getAnimation().getOutput();
        }
        float[] below = new float[count];
        float acc = 0f;
        for (int i = 0; i < count; i++) {
            below[i] = acc;
            acc += slots[i];
        }
        float totalStack = acc;
        boolean growUp = blockedBelow(maxWidth, totalStack);

        float currentOffsetY = 0f;

        for (int i = 0; i < count; i++) {
            Notification n = list.get(i);
            float anim = (float) n.getAnimation().getOutput();
            float targetY = growUp ? drag.getY() - (totalStack - below[i]) : drag.getY() + below[i];
            float currentY = animatedYPositions.getOrDefault(n, targetY);
            currentY += (targetY - currentY) * 0.15f;
            animatedYPositions.put(n, currentY);

            String text = n.getPrefix() + n.getStatus();
            float textWidth = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, text, 7f);
            float width = 33f + textWidth + 10f;
            float centeredX = drag.getX() + (drag.getWidth() - width) / 2f;
            float renderY = currentY + HEIGHT * (1f - anim);

            NotificationRenderer.render(ctx, n, centeredX, renderY, anim, width);
            currentOffsetY += slots[i];
        }

        float totalHeight = list.isEmpty() ? HEIGHT : Math.max(HEIGHT, totalStack - GAP);
        drag.setHeight(totalHeight);
        animatedYPositions.keySet().removeIf(n -> !list.contains(n));

        if (list.isEmpty() && previewAnim > 0.01f) {
            drag.setWidth(115f);
            drag.setHeight(HEIGHT);
            if (System.currentTimeMillis() - lastIconChange > 800) {
                iconIndex = (iconIndex + 1) % 5;
                lastIconChange = System.currentTimeMillis();
            }
            NotificationRenderer.renderPreview(ctx, drag.getX(), drag.getY() + HEIGHT * (1f - previewAnim), previewAnim, drag.getWidth(), iconIndex);
        }
    }

    /**
     * Стек должен расти вверх, если внизу под якорем мешает другой
     * HUD-элемент или край экрана.
     */
    private boolean blockedBelow(float width, float stackHeight) {
        if (stackHeight <= HEIGHT + GAP) return false;
        float boundsH = Math.max(540f, mc.getWindow().getScreenHeight() / 2f);
        if (drag.getY() + stackHeight > boundsH) return true;

        for (ClientModule module : LookStarClient.getInstance().getModuleRegistry().getModules()) {
            if (!(module instanceof HudElement hud) || hud == this || !hud.isState()) continue;
            Draggable o = hud.getDrag();
            if (o.getWidth() <= 1f || o.getHeight() <= 1f) continue;
            float l = o.getX();
            float t = o.getY();
            float r = l + o.getWidth();
            float b = t + o.getHeight();
            float sl = drag.getX() - 2f;
            float st = drag.getY() + HEIGHT * 0.5f;
            float sr = sl + width + 4f;
            float sb = st + stackHeight;
            if (sl < r && sr > l && st < b && sb > t) return true;
        }
        return false;
    }
}
