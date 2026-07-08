package dev.lookstar.client.hud.elements;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import dev.lookstar.client.util.hp.HealthDisplayParser;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

import java.awt.*;

@ModuleMetadata(name = "TargetHUD", description = "Показывает HUD с информацией о текущей цели", category = ModuleCategory.HUD)
public class TargetElement extends HudElement {

    // --- Цвета (в стиле Figma/Watermark) ---
    private static final int COLOR_BG      = new Color(19, 17, 31, 255).getRGB();
    private static final int COLOR_OUTLINE = new Color(30, 30, 30, 255).getRGB();

    private static final int COLOR_TEXT = 0xFFFFFFFF;
    private static final int COLOR_HURT = 0xFFFF4444;
    private static final int COLOR_BAR_BG = 0xFF150020;
    private static final int COLOR_BAR_TOP = 0xFF4A0070;
    private static final int COLOR_BAR_BOTTOM = 0xFF8A00C2;

    private static final float HEALTH_ANIMATION_SPEED = 0.70f;
    private static final long HURT_FLASH_TIME = 1000L;
    private static final int FADE_DURATION = 150;

    private static final float ELEMENT_WIDTH = 130f;
    private static final float ELEMENT_HEIGHT = 43f;
    private static final float CORNER_RADIUS = 10f;

    private final Animation moduleFade = new Animation(FADE_DURATION, Easing.CUBIC_IN_OUT);
    private final NumberSetting displayTime = new NumberSetting("Время отображения", 1.0, 2.0, 5.0);

    private float previousHealth = -1.0f;
    private long lastHurtTime = 0L;
    private LivingEntity lastTarget;
    private long lastTargetTime;

    private float displayedHealth = 0;
    private float maxTargetHealth = 20;

    public TargetElement() {
        super(10, 80, (int) ELEMENT_WIDTH, (int) ELEMENT_HEIGHT);
        addSettings(displayTime);
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent ignored) {
        if (mc.player == null) {
            moduleFade.reverse();
            return;
        }

        LivingEntity currentTarget = findTargetFromCrosshair();

        if (currentTarget != null) {
            lastTarget = currentTarget;
            lastTargetTime = System.currentTimeMillis();
            if (moduleFade.isReversed()) moduleFade.start();

            HealthDisplayParser.ParsedHealth parsed = HealthDisplayParser.parse(currentTarget);
            float currentHealth = parsed.health();

            if (previousHealth > 0.0f && currentHealth < previousHealth) {
                lastHurtTime = System.currentTimeMillis();
            }

            previousHealth = currentHealth;
            displayedHealth = animate(displayedHealth, currentHealth);
            maxTargetHealth = parsed.maxHealth();
        } else {
            previousHealth = -1.0f;
            // ИСПРАВЛЕНО: Убрано условие 'lastTarget != mc.player', чтобы анимация затухания запускалась всегда по истечении времени
            if (System.currentTimeMillis() - lastTargetTime > (displayTime.getValue() * 1000L)) {
                moduleFade.reverse();
            }
        }
    }

    private LivingEntity findTargetFromCrosshair() {
        if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living) {
            if (!living.isInvisible() && living.isAlive()) return living;
        }
        return (mc.screen instanceof ChatScreen) ? mc.player : null;
    }

    @SubscribeEvent
    public void onRender2D(HudRenderEvent event) {
        float alpha = (float) moduleFade.getOutput();
        if (alpha <= 0.001f || lastTarget == null) return;

        GuiGraphics context = event.getContext();
        updateDrag(context);

        float x = drag.getX();
        float y = drag.getY();
        int a = (int) (255 * alpha);

        // Отрисовка фона и обводки
        GuiRenderer.drawRoundedRect(context, x, y, drag.getWidth(), drag.getHeight(), CORNER_RADIUS, modifyAlpha(COLOR_BG, (int)(240 * alpha)), false);
        GuiRenderer.drawOutline(context, x, y, drag.getWidth(), drag.getHeight(), CORNER_RADIUS, 0.6f, modifyAlpha(COLOR_OUTLINE, a), false);

        // Голова
        GuiRenderer.drawHead3D(context, x + 5, y + 5, 24f, getTexture(lastTarget), 4f, modifyAlpha(0xFFFFFFFF, a), false);

        // Эффект урона
        long hurtElapsed = System.currentTimeMillis() - lastHurtTime;
        if (hurtElapsed < HURT_FLASH_TIME) {
            float progress = 1.0f - (hurtElapsed / (float) HURT_FLASH_TIME);
            GuiRenderer.drawRoundedRect(context, x + 5, y + 5, 24f, 24f, 4, modifyAlpha(COLOR_HURT, (int)(120 * progress * alpha)), false);
        }

        // Текст
        MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, HealthDisplayParser.getCleanName(lastTarget), x + 34, y + 6f, 7, modifyAlpha(COLOR_TEXT, a), false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, String.format("HP:%.0f", Math.max(0, displayedHealth)), x + 34, y + 18f, 6, modifyAlpha(COLOR_TEXT, a), false);

        // Полоса здоровья
        renderHealthBar(context, x + 5, y + 32, drag.getWidth() - 10f, a);
    }

    private void renderHealthBar(GuiGraphics context, float x, float y, float width, int alpha) {
        GuiRenderer.drawRoundedRect(context, x, y, width, 6f, 3f, modifyAlpha(COLOR_BAR_BG, (int)(180 * (alpha / 255f))), false);
        float healthPercent = Math.max(0.0f, Math.min(1.0f, displayedHealth / maxTargetHealth));
        if (width * healthPercent > 1.0f) {
            GuiRenderer.drawRoundedRect(context, x, y, width * healthPercent, 6f, 3f, false, modifyAlpha(COLOR_BAR_BOTTOM, alpha), modifyAlpha(COLOR_BAR_TOP, alpha), modifyAlpha(COLOR_BAR_TOP, alpha), modifyAlpha(COLOR_BAR_BOTTOM, alpha));
        }
    }

    private float animate(float current, float target) { return current + (target - current) * HEALTH_ANIMATION_SPEED; }

    private Identifier getTexture(LivingEntity entity) { return (entity instanceof Player p) ? (p instanceof AbstractClientPlayer ap ? ap.getSkin().body().texturePath() : DefaultPlayerSkin.get(p.getUUID()).body().texturePath()) : DefaultPlayerSkin.get(entity.getUUID()).body().texturePath(); }

    private int modifyAlpha(int color, int alpha) { return (color & 0x00FFFFFF) | (Math.min(255, alpha) << 24); }
}

//package dev.lookstar.client.hud.elements;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.game.ClientTickEvent;
//import dev.lookstar.client.event.payload.render.HudRenderEvent;
//import dev.lookstar.client.hud.core.HudElement;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.NumberSetting;
//import dev.lookstar.client.render.GuiRenderer;
//import dev.lookstar.client.render.font.MsdfTextRenderer;
//import dev.lookstar.client.util.animation.Animation;
//import dev.lookstar.client.util.animation.Easing;
//import dev.lookstar.client.util.hp.HealthDisplayParser;
//import net.minecraft.client.gui.GuiGraphics;
//import net.minecraft.client.gui.screens.ChatScreen;
//import net.minecraft.client.player.AbstractClientPlayer;
//import net.minecraft.client.resources.DefaultPlayerSkin;
//import net.minecraft.resources.Identifier;
//import net.minecraft.world.entity.LivingEntity;
//import net.minecraft.world.entity.player.Player;
//import net.minecraft.world.phys.EntityHitResult;
//
//import java.awt.*;
//
//@ModuleMetadata(name = "TargetHUD", description = "Показывает HUD с информацией о текущей цели", category = ModuleCategory.HUD)
//public class TargetElement extends HudElement {
//
//    // --- Цвета (в стиле Figma/Watermark) ---
//    private static final int COLOR_BG      = new Color(19, 17, 31, 255).getRGB();
//    private static final int COLOR_OUTLINE = new Color(30, 30, 30, 255).getRGB();
//
//    private static final int COLOR_TEXT = 0xFFFFFFFF;
//    private static final int COLOR_HURT = 0xFFFF4444;
//    private static final int COLOR_BAR_BG = 0xFF150020;
//    private static final int COLOR_BAR_TOP = 0xFF4A0070;
//    private static final int COLOR_BAR_BOTTOM = 0xFF8A00C2;
//
//    private static final float HEALTH_ANIMATION_SPEED = 0.70f;
//    private static final long HURT_FLASH_TIME = 1000L;
//    private static final int FADE_DURATION = 150;
//
//    private static final float ELEMENT_WIDTH = 130f;
//    private static final float ELEMENT_HEIGHT = 43f;
//    private static final float CORNER_RADIUS = 10f;
//
//    private final Animation moduleFade = new Animation(FADE_DURATION, Easing.CUBIC_IN_OUT);
//    private final NumberSetting displayTime = new NumberSetting("Время отображения", 1.0, 2.0, 5.0);
//
//    private float previousHealth = -1.0f;
//    private long lastHurtTime = 0L;
//    private LivingEntity lastTarget;
//    private long lastTargetTime;
//
//    private float displayedHealth = 0;
//    private float maxTargetHealth = 20;
//
//    public TargetElement() {
//        super(10, 80, (int) ELEMENT_WIDTH, (int) ELEMENT_HEIGHT);
//        addSettings(displayTime);
//    }
//
//    @SubscribeEvent
//    public void onTick(ClientTickEvent ignored) {
//        if (mc.player == null) {
//            moduleFade.reverse();
//            return;
//        }
//
//        LivingEntity currentTarget = findTargetFromCrosshair();
//
//        if (currentTarget != null) {
//            lastTarget = currentTarget;
//            lastTargetTime = System.currentTimeMillis();
//            if (moduleFade.isReversed()) moduleFade.start();
//
//            HealthDisplayParser.ParsedHealth parsed = HealthDisplayParser.parse(currentTarget);
//            float currentHealth = parsed.health();
//
//            if (previousHealth > 0.0f && currentHealth < previousHealth) {
//                lastHurtTime = System.currentTimeMillis();
//            }
//
//            previousHealth = currentHealth;
//            displayedHealth = animate(displayedHealth, currentHealth);
//            maxTargetHealth = parsed.maxHealth();
//        } else {
//            previousHealth = -1.0f;
//            if (lastTarget != mc.player && System.currentTimeMillis() - lastTargetTime > (displayTime.getValue() * 1000L)) {
//                moduleFade.reverse();
//            }
//        }
//    }
//
//    private LivingEntity findTargetFromCrosshair() {
//        if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living) {
//            if (!living.isInvisible() && living.isAlive()) return living;
//        }
//        return (mc.screen instanceof ChatScreen) ? mc.player : null;
//    }
//
//    @SubscribeEvent
//    public void onRender2D(HudRenderEvent event) {
//        float alpha = (float) moduleFade.getOutput();
//        if (alpha <= 0.001f || lastTarget == null) return;
//
//        GuiGraphics context = event.getContext();
//        updateDrag(context);
//
//        float x = drag.getX();
//        float y = drag.getY();
//        int a = (int) (255 * alpha);
//
//        // Отрисовка фона и обводки
//        GuiRenderer.drawRoundedRect(context, x, y, drag.getWidth(), drag.getHeight(), CORNER_RADIUS, modifyAlpha(COLOR_BG, (int)(240 * alpha)), false);
//        GuiRenderer.drawOutline(context, x, y, drag.getWidth(), drag.getHeight(), CORNER_RADIUS, 0.6f, modifyAlpha(COLOR_OUTLINE, a), false);
//
//        // Голова
//        GuiRenderer.drawHead3D(context, x + 5, y + 5, 24f, getTexture(lastTarget), 4f, modifyAlpha(0xFFFFFFFF, a), false);
//
//        // Эффект урона
//        long hurtElapsed = System.currentTimeMillis() - lastHurtTime;
//        if (hurtElapsed < HURT_FLASH_TIME) {
//            float progress = 1.0f - (hurtElapsed / (float) HURT_FLASH_TIME);
//            GuiRenderer.drawRoundedRect(context, x + 5, y + 5, 24f, 24f, 4, modifyAlpha(COLOR_HURT, (int)(120 * progress * alpha)), false);
//        }
//
//        // Текст
//        MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, HealthDisplayParser.getCleanName(lastTarget), x + 34, y + 6f, 7, modifyAlpha(COLOR_TEXT, a), false);
//        MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, String.format("HP:%.0f", Math.max(0, displayedHealth)), x + 34, y + 18f, 6, modifyAlpha(COLOR_TEXT, a), false);
//
//        // Полоса здоровья
//        renderHealthBar(context, x + 5, y + 32, drag.getWidth() - 10f, a);
//    }
//
//    private void renderHealthBar(GuiGraphics context, float x, float y, float width, int alpha) {
//        GuiRenderer.drawRoundedRect(context, x, y, width, 6f, 3f, modifyAlpha(COLOR_BAR_BG, (int)(180 * (alpha / 255f))), false);
//        float healthPercent = Math.max(0.0f, Math.min(1.0f, displayedHealth / maxTargetHealth));
//        if (width * healthPercent > 1.0f) {
//            GuiRenderer.drawRoundedRect(context, x, y, width * healthPercent, 6f, 3f, false, modifyAlpha(COLOR_BAR_BOTTOM, alpha), modifyAlpha(COLOR_BAR_TOP, alpha), modifyAlpha(COLOR_BAR_TOP, alpha), modifyAlpha(COLOR_BAR_BOTTOM, alpha));
//        }
//    }
//
//    private float animate(float current, float target) { return current + (target - current) * HEALTH_ANIMATION_SPEED; }
//
//    private Identifier getTexture(LivingEntity entity) { return (entity instanceof Player p) ? (p instanceof AbstractClientPlayer ap ? ap.getSkin().body().texturePath() : DefaultPlayerSkin.get(p.getUUID()).body().texturePath()) : DefaultPlayerSkin.get(entity.getUUID()).body().texturePath(); }
//
//    private int modifyAlpha(int color, int alpha) { return (color & 0x00FFFFFF) | (Math.min(255, alpha) << 24); }
//}
//
////package dev.lookstar.client.hud.elements;
////
////import dev.lookstar.client.event.SubscribeEvent;
////import dev.lookstar.client.event.payload.game.ClientTickEvent;
////import dev.lookstar.client.event.payload.render.HudRenderEvent;
////import dev.lookstar.client.gui.clickgui.ClickGuiStyle;
////import dev.lookstar.client.hud.core.HudElement;
////import dev.lookstar.client.module.api.ModuleCategory;
////import dev.lookstar.client.module.api.ModuleMetadata;
////import dev.lookstar.client.module.setting.impl.NumberSetting;
////import dev.lookstar.client.render.GuiRenderer;
////import dev.lookstar.client.render.font.MsdfTextRenderer;
////import dev.lookstar.client.util.animation.Animation;
////import dev.lookstar.client.util.animation.Easing;
////import dev.lookstar.client.util.hp.HealthDisplayParser;
////import net.minecraft.client.gui.GuiGraphics;
////import net.minecraft.client.gui.screens.ChatScreen;
////import net.minecraft.client.player.AbstractClientPlayer;
////import net.minecraft.client.resources.DefaultPlayerSkin;
////import net.minecraft.resources.Identifier;
////import net.minecraft.world.entity.LivingEntity;
////import net.minecraft.world.entity.player.Player;
////import net.minecraft.world.phys.EntityHitResult;
////
////import java.awt.*;
////
////@ModuleMetadata(name = "TargetHUD", description = "Показывает HUD с информацией о текущей цели", category = ModuleCategory.HUD)
////public class TargetElement extends HudElement {
////
////    // --- Константы анимации и логики ---
////    private static final float HEALTH_ANIMATION_SPEED = 0.70f;
////    private static final long HURT_FLASH_TIME = 1000L;
////    private static final int FADE_DURATION = 150;
////
////    // --- Геометрия и размеры ---
////    private static final float ELEMENT_WIDTH = 130f;
////    private static final float ELEMENT_HEIGHT = 43f;
////    private static final float CORNER_RADIUS = 10f;
////
////    private static final float HEAD_SIZE = 24f;
////    private static final float HEAD_OFFSET = 5f;
////    private static final float OUTLINE_THICKNESS = 0.5f;
////
////    private static final float TEXT_X_OFFSET = 34f;
////    private static final float TEXT_NAME_Y_OFFSET = 6f;
////    private static final float TEXT_HP_Y_OFFSET = 18f;
////
////    private static final float BAR_HEIGHT = 6f;
////    private static final float BAR_RADIUS = 3f;
////    private static final float BAR_Y_OFFSET = 32f;
////    private static final int BAR_BG_ALPHA = 180;
////
////    // --- Цвета ---
////    private static final int COLOR_BG       = new Color(19, 17, 31, 255).getRGB();
////    private static final int COLOR_OUTLINE = 0xFF202020;
////    private static final int COLOR_TEXT = 0xFFFFFFFF;
////    private static final int COLOR_HURT = 0xFF0000;
////    private static final int COLOR_BAR_BG = 0xFF150020;
////    private static final int COLOR_BAR_TOP = 0xFF4A0070;
////    private static final int COLOR_BAR_BOTTOM = 0xFF8A00C2;
////
////    private final Animation moduleFade = new Animation(FADE_DURATION, Easing.CUBIC_IN_OUT);
////    private final NumberSetting displayTime = new NumberSetting("Время отображения", 1.0, 2.0, 5.0);
////
////    private float previousHealth = -1.0f;
////    private long lastHurtTime = 0L;
////    private LivingEntity lastTarget;
////    private long lastTargetTime;
////
////    private float displayedHealth = 0;
////    private float maxTargetHealth = 20;
////
////    public TargetElement() {
////        super(10, 80, (int) ELEMENT_WIDTH, (int) ELEMENT_HEIGHT);
////        addSettings(displayTime);
////    }
////
////    @SubscribeEvent
////    public void onTick(ClientTickEvent ignored) {
////        if (mc.player == null) {
////            moduleFade.reverse();
////            return;
////        }
////
////        LivingEntity currentTarget = findTargetFromCrosshair();
////
////        if (currentTarget != null) {
////            lastTarget = currentTarget;
////            lastTargetTime = System.currentTimeMillis();
////
////            if (moduleFade.isReversed()) {
////                moduleFade.start();
////            }
////
////            HealthDisplayParser.ParsedHealth parsed = HealthDisplayParser.parse(currentTarget);
////            float currentHealth = parsed.health();
////
////            if (previousHealth > 0.0f && currentHealth < previousHealth) {
////                lastHurtTime = System.currentTimeMillis();
////            }
////
////            previousHealth = currentHealth;
////            displayedHealth = animate(displayedHealth, currentHealth);
////            maxTargetHealth = parsed.maxHealth();
////
////        } else {
////            previousHealth = -1.0f;
////
////            if (lastTarget == mc.player) {
////                moduleFade.reverse();
////                return;
////            }
////
////            long passedTime = System.currentTimeMillis() - lastTargetTime;
////
////            if (passedTime > (displayTime.getValue() * 1000L)) {
////                moduleFade.reverse();
////            }
////        }
////    }
////
////    private LivingEntity findTargetFromCrosshair() {
////        if (mc.hitResult instanceof EntityHitResult hit &&
////                hit.getEntity() instanceof LivingEntity living) {
////
////            if (!living.isInvisible() && living.isAlive()) {
////                return living;
////            }
////        }
////
////        if (mc.screen instanceof ChatScreen) {
////            return mc.player;
////        }
////
////        return null;
////    }
////
////    @SubscribeEvent
////    public void onRender2D(HudRenderEvent event) {
////        float alpha = (float) moduleFade.getOutput();
////        if (alpha <= 0.001f || lastTarget == null) return;
////
////        GuiGraphics context = event.getContext();
////        updateDrag(context);
////
////        float x = drag.getX();
////        float y = drag.getY();
////        int a = (int) (255 * alpha);
////        int av = (int) (240 * alpha);
////
////        // Отрисовка фона
////        GuiRenderer.drawRoundedRect(context, x, y, drag.getWidth(), drag.getHeight(), CORNER_RADIUS, withAlpha(COLOR_BG, av), false);
////        GuiRenderer.drawOutline(context, x, y, drag.getWidth(), drag.getHeight(), CORNER_RADIUS, OUTLINE_THICKNESS, withAlpha(COLOR_OUTLINE, a), false);
////
////        // Голова
////        GuiRenderer.drawHead3D(context, x + HEAD_OFFSET, y + HEAD_OFFSET, HEAD_SIZE, getTexture(lastTarget), 4f, 0xFFFFFFFF, false);
////
////        // Эффект урона
////        long hurtElapsed = System.currentTimeMillis() - lastHurtTime;
////        if (hurtElapsed < HURT_FLASH_TIME) {
////            float progress = 1.0f - (hurtElapsed / (float) HURT_FLASH_TIME);
////            int overlayAlpha = (int) (120 * progress * alpha);
////            int overlayColor = (overlayAlpha << 24) | COLOR_HURT;
////            GuiRenderer.drawRoundedRect(context, x + HEAD_OFFSET, y + HEAD_OFFSET, HEAD_SIZE, HEAD_SIZE, 4, overlayColor, false);
////        }
////
////        // Текст
////        String cleanName = HealthDisplayParser.getCleanName(lastTarget);
////        MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, cleanName, x + TEXT_X_OFFSET, y + TEXT_NAME_Y_OFFSET, 7, withAlpha(COLOR_TEXT, a), false);
////
////        String healthInfo = String.format("HP:%.0f", Math.max(0, displayedHealth));
////        MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, healthInfo, x + TEXT_X_OFFSET, y + TEXT_HP_Y_OFFSET, 6, withAlpha(COLOR_TEXT, a), false);
////
////        // Полоса здоровья
////        renderHealthBar(context, x + HEAD_OFFSET, y + BAR_Y_OFFSET, drag.getWidth() - (HEAD_OFFSET * 2), a);
////    }
////
////    private void renderHealthBar(GuiGraphics context, float x, float y, float width, int alpha) {
////        int barBackground = withAlpha(COLOR_BAR_BG, (int) (BAR_BG_ALPHA * (alpha / 255f)));
////        GuiRenderer.drawRoundedRect(context, x, y, width, BAR_HEIGHT, BAR_RADIUS, barBackground, false);
////
////        float healthPercent = Math.max(0.0f, Math.min(1.0f, displayedHealth / maxTargetHealth));
////        float currentBarWidth = width * healthPercent;
////
////        if (currentBarWidth <= 1.0f) return;
////
////        int topColor = withAlpha(COLOR_BAR_TOP, alpha);
////        int bottomColor = withAlpha(COLOR_BAR_BOTTOM, alpha);
////
////        GuiRenderer.drawRoundedRect(context, x, y, currentBarWidth, BAR_HEIGHT, BAR_RADIUS, false, bottomColor, topColor, topColor, bottomColor);
////    }
////
////    private float animate(float current, float target) {
////        return current + (target - current) * HEALTH_ANIMATION_SPEED;
////    }
////
////    private Identifier getTexture(LivingEntity entity) {
////        if (entity instanceof Player player) return getPlayerTexture(player);
////        return DefaultPlayerSkin.get(entity.getUUID()).body().texturePath();
////    }
////
////    private Identifier getPlayerTexture(Player player) {
////        if (player instanceof AbstractClientPlayer clientPlayer) {
////            return clientPlayer.getSkin().body().texturePath();
////        }
////        return DefaultPlayerSkin.get(player.getUUID()).body().texturePath();
////    }
////
////    private int withAlpha(int color, int alpha) {
////        return (color & 0x00FFFFFF) | (alpha << 24);
////    }
////}