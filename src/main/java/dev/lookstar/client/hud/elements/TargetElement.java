package dev.lookstar.client.hud.elements;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.hud.HudColors;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.hud.elements.target.TargetTracker;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.color.ColorUtil;
import dev.lookstar.client.util.hp.HealthDisplayParser;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;

@ModuleMetadata(name = "TargetHUD", description = "Показывает HUD с информацией о текущей цели", category = ModuleCategory.HUD)
public class TargetElement extends HudElement {

    private static final int FADE_DURATION = 150;

    private static final float ELEMENT_WIDTH = 130f;
    private static final float ELEMENT_HEIGHT = 43f;
    private static final float CORNER_RADIUS = 10f;

    private final NumberSetting displayTime = new NumberSetting("Время отображения", 1.0, 2.0, 5.0);
    private final TargetTracker tracker = new TargetTracker();

    public TargetElement() {
        super(10, 80, (int) ELEMENT_WIDTH, (int) ELEMENT_HEIGHT);
        addSettings(displayTime);
    }

    @Override
    protected int getFadeDuration() {
        return FADE_DURATION;
    }

    @Override
    public void onEnable() {
        super.onEnable();
        startFadeIn();
        tracker.reset();
    }

    @Override
    public void onDisable() {
        startFadeOut();
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent ignored) {
        if (fadingOut) return;
        if (mc.player == null) {
            fade.reverse();
            return;
        }

        boolean hasTarget = tracker.update() != null;

        if (hasTarget) {
            if (fade.isReversed()) fade.start();
        } else if (tracker.isTargetGone(displayTime.getValue())) {
            fade.reverse();
        }
    }

    @SubscribeEvent
    public void onRender2D(HudRenderEvent event) {
        if (handleFade()) return;
        if (mc.options.hideGui) return;
        float alpha = getFadeAlpha();
        if (alpha <= 0.001f || tracker.getLastTarget() == null) return;

        GuiGraphics context = event.getContext();
        updateDrag(context);

        float x = drag.getX();
        float y = drag.getY();
        int a = (int) (255 * alpha);
        LivingEntity target = tracker.getLastTarget();

        GuiRenderer.drawRoundedRect(context, x, y, drag.getWidth(), drag.getHeight(), CORNER_RADIUS, ColorUtil.reAlphaInt(HudColors.BG, (int)(240 * alpha)), false);
        GuiRenderer.drawOutline(context, x, y, drag.getWidth(), drag.getHeight(), CORNER_RADIUS, 0.6f, ColorUtil.reAlphaInt(HudColors.BORDER, a), false);

        GuiRenderer.drawHead3D(context, x + 5, y + 5, 24f, TargetTracker.getSkin(target), 4f, ColorUtil.reAlphaInt(0xFFFFFFFF, a), false);

        if (tracker.isHurtFlashing()) {
            float progress = tracker.getHurtProgress();
            GuiRenderer.drawRoundedRect(context, x + 5, y + 5, 24f, 24f, 4, ColorUtil.reAlphaInt(HudColors.HURT, (int)(120 * progress * alpha)), false);
        }

        MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, HealthDisplayParser.getCleanName(target), x + 34, y + 6f, 7, ColorUtil.reAlphaInt(HudColors.TEXT, a), false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, String.format("HP:%.0f", Math.max(0, tracker.getDisplayedHealth())), x + 34, y + 18f, 6, ColorUtil.reAlphaInt(HudColors.TEXT, a), false);

        renderHealthBar(context, x + 5, y + 32, drag.getWidth() - 10f, a);
    }

    private void renderHealthBar(GuiGraphics context, float x, float y, float width, int alpha) {
        GuiRenderer.drawRoundedRect(context, x, y, width, 6f, 3f, ColorUtil.reAlphaInt(HudColors.BAR_BG, (int)(180 * (alpha / 255f))), false);
        float healthPercent = Math.max(0.0f, Math.min(1.0f, tracker.getDisplayedHealth() / tracker.getMaxTargetHealth()));
        if (width * healthPercent > 1.0f) {
            GuiRenderer.drawRoundedRect(context, x, y, width * healthPercent, 6f, 3f, false, ColorUtil.reAlphaInt(HudColors.BAR_BOTTOM, alpha), ColorUtil.reAlphaInt(HudColors.BAR_TOP, alpha), ColorUtil.reAlphaInt(HudColors.BAR_TOP, alpha), ColorUtil.reAlphaInt(HudColors.BAR_BOTTOM, alpha));
        }
    }
}
