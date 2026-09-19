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
        drag.setHeight(tracker.getRequiredHeight());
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

        GuiRenderer.drawRoundedRect(ctx, x, y, drag.getWidth(), drag.getHeight(), 7, ColorUtil.reAlphaInt(HudColors.BG, a), false);
        GuiRenderer.drawOutline(ctx, x, y, drag.getWidth(), drag.getHeight(), 7, 0.5f, ColorUtil.reAlphaInt(HudColors.BORDER, a), false);

        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, "r", x + 7, y + 6, 10, ColorUtil.reAlphaInt(HudColors.ICON, a), false);
        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, "Potions", x + 22, y + 7, 7, ColorUtil.reAlphaInt(HudColors.TEXT, a), false);
        GuiRenderer.drawRoundedRect(ctx, x + 1, y + 20, drag.getWidth() - 2, 1f, 0, ColorUtil.reAlphaInt(HudColors.LINE, a), false);

        float offset = 25;
        for (String id : tracker.getActiveEffectIds()) {
            AnimatedEffectItem item = tracker.getAnimatedItem(id);
            if (item == null) continue;
            float anim = tracker.getAnimation(id);
            drawEffectRow(ctx, x, y + offset, id, item, a, drag.getWidth());
            offset += rowRenderer.getRowHeight(anim);
        }

        if (!tracker.getDonatIds().isEmpty()) {
            GuiRenderer.drawRoundedRect(ctx, x + 1, y + offset - 3, drag.getWidth() - 2, 1f, 0, ColorUtil.reAlphaInt(HudColors.LINE, a), false);
            offset += 4;
            for (String id : tracker.getDonatIds()) {
                AnimatedEffectItem item = tracker.getDonatItem(id);
                if (item == null) continue;
                float anim = tracker.getAnimation(id);
                drawDonatRow(ctx, x, y + offset, id, item, a, drag.getWidth());
                offset += rowRenderer.getRowHeight(anim);
            }
        }
    }

    private void drawEffectRow(GuiGraphics ctx, float x, float y, String id, AnimatedEffectItem item, int alpha, float elementWidth) {
        MobEffectInstance effect = tracker.getCachedEffect(id);
        int duration = (effect != null) ? effect.getDuration() : 100;
        boolean isLow = duration < 200 && duration > 0;

        Identifier icon = (effect != null)
                ? PotionEffectTracker.getEffectTexture(effect.getEffect())
                : Identifier.withDefaultNamespace("textures/mob_effect/" + tracker.getCurrentFakeIcon() + ".png");

        String name = (effect != null) ? PotionEffectTracker.getEffectName(effect) : "Example";

        rowRenderer.drawTextureRow(ctx, icon, name, item.getText(), item.getLastText(), item.getLastAnimStart(), isLow, alpha, x, y, elementWidth);
    }

    private void drawDonatRow(GuiGraphics ctx, float x, float y, String id, AnimatedEffectItem item, int alpha, float elementWidth) {
        PotionEffectInfo info = tracker.getDonatInfo(id.substring("donat_".length()));
        if (info == null) return;

        int remainingTicks = info.getRemainingTicks();
        boolean isLow = remainingTicks < 200 && remainingTicks > 0;

        rowRenderer.drawTextureRow(ctx, PotionEffectTracker.getEffectTexture(info.getEffect()), info.getName(),
                item.getText(), item.getLastText(), item.getLastAnimStart(), isLow, alpha, x, y, elementWidth);
    }
}
