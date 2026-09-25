package dev.lookstar.client.hud.elements;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.event.payload.render.RenderEffectsEvent;
import dev.lookstar.client.hud.HudColors;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.hud.elements.common.TimedItemRowRenderer;
import dev.lookstar.client.hud.elements.potions.AnimatedEffectItem;
import dev.lookstar.client.hud.elements.potions.PotionEffectTracker;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.service.PotionEffectService.PotionEffectInfo;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;

@ModuleMetadata(name = "Potions", description = "Активные эффекты зелий", category = ModuleCategory.HUD)
public class PotionsElement extends HudElement {

    private final PotionEffectTracker tracker = new PotionEffectTracker();
    private final TimedItemRowRenderer rowRenderer = new TimedItemRowRenderer();

    public PotionsElement() { super(300, 100, 120, 23); }

    @Override
    public void onEnable() {
        super.onEnable();
        startFadeIn();
    }

    @Override
    public void onDisable() {
        startFadeOut();
    }

    @SubscribeEvent
    public void onRenderEffects(RenderEffectsEvent event) { if (isState()) event.setCancelled(true); }

    @SubscribeEvent
    public void onTick(ClientTickEvent event) {
        if (fadingOut) return;
        if (mc.player == null) { fade.reverse(); return; }

        tracker.update();

        if (tracker.hasContent() || tracker.isChatOpen()) fade.start(); else fade.reverse();
    }

    @SubscribeEvent
    public void onRender2D(HudRenderEvent event) {
        if (handleFade()) return;
        if (mc.options.hideGui) return;
        float alpha = getFadeAlpha();
        if (alpha <= 0.001f) return;

        GuiGraphics ctx = event.getContext();
        updateDrag(ctx);
        float x = drag.getX(), y = drag.getY();
        int a = (int) (255 * alpha);

        float offset = 25;
        float maxW = 120f;
        boolean firstDonatMeasure = true;
        for (String id : tracker.getVisibleIds()) {
            float anim = tracker.getAnimation(id);
            if (anim <= 0.01f) continue;

            boolean isDonat = id.startsWith("donat_");
            if (isDonat && firstDonatMeasure) {
                offset += 6 * anim;
                firstDonatMeasure = false;
            }

            AnimatedEffectItem item = isDonat ? tracker.getDonatItem(id) : tracker.getAnimatedItem(id);
            if (item == null) continue;
            String name = resolveName(id, isDonat);
            if (name == null) continue;

            maxW = Math.max(maxW, TimedItemRowRenderer.measureRow(name, item.getText()));
            offset += anim * 14;
        }

        GuiRenderer.drawRoundedRect(ctx, x, y, maxW, offset, 7, ColorUtil.reAlphaInt(HudColors.BG, a), false);
        GuiRenderer.drawOutline(ctx, x, y, maxW, offset, 7, 0.5f, ColorUtil.reAlphaInt(HudColors.BORDER, a), false);

        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, "r", x + 7, y + 6, 10, ColorUtil.reAlphaInt(HudColors.ICON, a), false);
        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, "Potions", x + 22, y + 7, 7, ColorUtil.reAlphaInt(HudColors.TEXT, a), false);
        GuiRenderer.drawRoundedRect(ctx, x + 1, y + 20, maxW - 2, 1f, 0, ColorUtil.reAlphaInt(HudColors.LINE, a), false);

        float rowY = 25;
        boolean firstDonat = true;
        for (String id : tracker.getVisibleIds()) {
            float anim = tracker.getAnimation(id);
            if (anim <= 0.01f) continue;

            boolean isDonat = id.startsWith("donat_");
            if (isDonat && firstDonat) {
                GuiRenderer.drawRoundedRect(ctx, x + 1, y + rowY - 2, maxW - 2, 1f, 0, ColorUtil.reAlphaInt(HudColors.LINE, a), false);
                rowY += 6 * anim;
                firstDonat = false;
            }

            AnimatedEffectItem item = isDonat ? tracker.getDonatItem(id) : tracker.getAnimatedItem(id);
            if (item == null) continue;
            String name = resolveName(id, isDonat);
            if (name == null) continue;

            int rowAlpha = (int) (a * anim);
            if (isDonat) {
                drawDonatRow(ctx, x, y + rowY, id, item, rowAlpha, maxW);
            } else {
                drawEffectRow(ctx, x, y + rowY, id, item, rowAlpha, maxW);
            }
            rowY += anim * 14;
        }

        drag.setWidth(maxW);
        drag.setHeight(offset);
    }

    private String resolveName(String id, boolean isDonat) {
        if (isDonat) {
            PotionEffectInfo info = tracker.getDonatInfo(id.substring("donat_".length()));
            return info != null ? info.getName() : null;
        }
        MobEffectInstance effect = tracker.getCachedEffect(id);
        return effect != null ? PotionEffectTracker.getEffectName(effect) : "Example";
    }

    private void drawEffectRow(GuiGraphics ctx, float x, float y, String id, AnimatedEffectItem item, int alpha, float elementWidth) {
        if (alpha < 5) return;

        MobEffectInstance effect = tracker.getCachedEffect(id);
        int duration = (effect != null) ? effect.getDuration() : 100;
        boolean isLow = duration < 200 && duration > 0;

        Identifier icon = (effect != null) ? PotionEffectTracker.getEffectTexture(effect.getEffect()) : Identifier.withDefaultNamespace("textures/mob_effect/" + tracker.getCurrentFakeIcon() + ".png");

        String name = (effect != null) ? PotionEffectTracker.getEffectName(effect) : "Example";

        rowRenderer.drawTextureRow(ctx, icon, name, item.getText(), item.getLastText(), item.getLastAnimStart(), isLow, alpha, x, y, elementWidth);
    }

    private void drawDonatRow(GuiGraphics ctx, float x, float y, String id, AnimatedEffectItem item, int alpha, float elementWidth) {
        if (alpha < 5) return;

        PotionEffectInfo info = tracker.getDonatInfo(id.substring("donat_".length()));
        if (info == null) return;

        int remainingTicks = info.getRemainingTicks();
        boolean isLow = remainingTicks < 200 && remainingTicks > 0;

        rowRenderer.drawTextureRow(ctx, PotionEffectTracker.getEffectTexture(info.getEffect()), info.getName(), item.getText(), item.getLastText(), item.getLastAnimStart(), isLow, alpha, x, y, elementWidth);
    }
}