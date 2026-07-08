package dev.lookstar.client.hud.elements;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.event.payload.render.RenderEffectsEvent;
import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.render.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

import java.awt.*;
import java.util.*;
import java.util.List;

@ModuleMetadata(name = "Potions", description = "Активные эффекты в стиле Figma", category = ModuleCategory.HUD)
public class PotionsElement extends HudElement {

    private static final int COLOR_BG      = new Color(19, 17, 31, 255).getRGB();
    private static final int COLOR_BORDER  = new Color(30, 30, 30, 255).getRGB();
    private static final int COLOR_LINE    = new Color(42, 37, 70, 255).getRGB();
    private static final int COLOR_ICON    = new Color(132, 123, 217, 255).getRGB();
    private static final int COLOR_TIME_BG = new Color(19, 17, 31, 255).getRGB();
    private static final int COLOR_TEXT    = 0xFFFFFFFF;
    private static final int COLOR_LOW_TIME = new Color(255, 80, 80, 255).getRGB();

    private final Map<String, Animation> effectAnimations = new LinkedHashMap<>();
    private final Map<String, MobEffectInstance> cachedEffects = new LinkedHashMap<>();
    private final Map<String, AnimatedEffectItem> animatedItems = new HashMap<>();
    private final Set<String> activeEffectIds = new HashSet<>();

    private final Animation moduleFade = new Animation(350, Easing.CUBIC_IN_OUT);
    private long lastChange = 0;
    private String currentFakeIcon = "speed";

    public PotionsElement() { super(300, 100, 120, 23); }

    @SubscribeEvent
    public void onRenderEffects(RenderEffectsEvent event) { if (isState()) event.setCancelled(true); }

    @SubscribeEvent
    public void onTick(ClientTickEvent event) {
        if (mc.player == null) { moduleFade.reverse(); return; }

        activeEffectIds.clear();
        boolean isChat = mc.screen instanceof ChatScreen;

        if (isChat && mc.player.getActiveEffects().isEmpty()) {
            activeEffectIds.add("fake");
            if (System.currentTimeMillis() - lastChange > 1000) {
                List<String> icons = List.of("speed", "strength", "regeneration", "fire_resistance");
                currentFakeIcon = icons.get(new Random().nextInt(icons.size()));
                lastChange = System.currentTimeMillis();
            }
            initItem("fake", "00:05");
        } else {
            for (MobEffectInstance effect : mc.player.getActiveEffects()) {
                String id = getEffectId(effect) + "_" + effect.getAmplifier();
                activeEffectIds.add(id);
                cachedEffects.put(id, effect);
                initItem(id, formatDuration(effect.getDuration()));
                animatedItems.get(id).update(formatDuration(effect.getDuration()));
            }
        }

        if (!activeEffectIds.isEmpty() || isChat) moduleFade.start(); else moduleFade.reverse();
        updateDimensions();
    }

    private void initItem(String id, String time) {
        if (!effectAnimations.containsKey(id)) {
            Animation anim = new Animation(250, Easing.CUBIC_IN_OUT);
            anim.start();
            effectAnimations.put(id, anim);
            animatedItems.put(id, new AnimatedEffectItem(time));
        }
    }

    @SubscribeEvent
    public void onRender2D(HudRenderEvent event) {
        float alpha = (float) moduleFade.getOutput();
        if (alpha <= 0.001f) return;

        GuiGraphics ctx = event.getContext();
        updateDrag(ctx);
        float x = drag.getX(), y = drag.getY();
        int a = (int) (255 * alpha);

        GuiRenderer.drawRoundedRect(ctx, x, y, drag.getWidth(), drag.getHeight(), 7, modifyAlpha(COLOR_BG, a), false);
        GuiRenderer.drawOutline(ctx, x, y, drag.getWidth(), drag.getHeight(), 7, 0.5f, modifyAlpha(COLOR_BORDER, a), false);

        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, "r", x + 7, y + 6, 10, modifyAlpha(COLOR_ICON, a), false);
        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, "Potions", x + 22, y + 7, 7, modifyAlpha(COLOR_TEXT, a), false);
        GuiRenderer.drawRoundedRect(ctx, x + 1, y + 20, drag.getWidth() - 2, 1f, 0, modifyAlpha(COLOR_LINE, a), false);

        float offset = 25;
        for (String id : activeEffectIds) {
            float anim = (float) effectAnimations.get(id).getOutput();
            drawEffectRow(ctx, x, y + offset, id, animatedItems.get(id), a);
            offset += (anim * 14);
        }
    }

    private void drawEffectRow(GuiGraphics ctx, float x, float y, String id, AnimatedEffectItem item, int a) {
        MobEffectInstance effect = cachedEffects.get(id);
        int duration = (effect != null) ? effect.getDuration() : 100;

        // Бесконечные эффекты не считаются "заканчивающимися" (low time)
        boolean isLow = duration < 200 && duration > 0;

        Identifier icon = (effect != null) ? getEffectTexture(effect.getEffect()) : Identifier.withDefaultNamespace("textures/mob_effect/" + currentFakeIcon + ".png");

        GuiRenderer.drawTexture(ctx, x + 8, y - 2, 10, icon, modifyAlpha(COLOR_TEXT, a), 2, false);
        GuiRenderer.drawRoundedRect(ctx, x + 20, y - 1, 1f, 8f, 0, modifyAlpha(COLOR_LINE, a), false);

        float timerW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, item.text, 6);
        float timerX = x + drag.getWidth() - timerW - 14;

        int timeOutline = isLow ? modifyAlpha(COLOR_LOW_TIME, a) : modifyAlpha(COLOR_BORDER, a);

        GuiRenderer.drawRoundedRect(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, modifyAlpha(COLOR_TIME_BG, a), false);
        GuiRenderer.drawOutline(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, 0.5f, timeOutline, false);

        String name = (effect != null) ? getEffectName(effect) : "Example";
        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, name, x + 25, y - 1, 6, modifyAlpha(COLOR_TEXT, a), false);

        int timeTextColor = isLow ? modifyAlpha(COLOR_LOW_TIME, a) : modifyAlpha(COLOR_TEXT, a);
        RollingTextRenderer.draw(ctx, item.text, item.lastText, item.lastAnimStart, timerX, y - 1f, 6, 2.0F, timeTextColor);
    }

    private void updateDimensions() { drag.setWidth(120); drag.setHeight(25 + (activeEffectIds.size() * 14)); }
    private int modifyAlpha(int color, int alpha) { return (color & 0x00FFFFFF) | (alpha << 24); }
    private String getEffectId(MobEffectInstance e) { return e.getEffect().unwrapKey().map(k -> k.identifier().toString()).orElse("?"); }

    private String getEffectName(MobEffectInstance e) {
        String name = e.getEffect().value().getDisplayName().getString();
        int amplifier = e.getAmplifier();
        return amplifier > 0 ? name + " " + getRomanNumeral(amplifier + 1) : name;
    }

    private String getRomanNumeral(int n) {
        return switch (n) {
            case 1 -> "I"; case 2 -> "II"; case 3 -> "III"; case 4 -> "IV";
            case 5 -> "V"; case 6 -> "VI"; case 7 -> "VII"; case 8 -> "VIII";
            case 9 -> "IX"; case 10 -> "X"; default -> String.valueOf(n);
        };
    }

    // ИСПРАВЛЕНО: Теперь учитываются все варианты бесконечных тиков в Minecraft
    private String formatDuration(int ticks) {
        if (ticks < 0 || ticks == 32767 || ticks > 1000000) {
            return "inf";
        }
        return String.format("%d:%02d", (ticks / 20) / 60, (ticks / 20) % 60);
    }

    private Identifier getEffectTexture(Holder<MobEffect> e) { return e.unwrapKey().map(k -> Identifier.fromNamespaceAndPath(k.identifier().getNamespace(), "textures/mob_effect/" + k.identifier().getPath() + ".png")).orElse(Identifier.withDefaultNamespace("textures/mob_effect/speed.png")); }

    private static class AnimatedEffectItem {
        String text, lastText; long lastAnimStart;
        AnimatedEffectItem(String initial) { this.text = initial; this.lastText = initial; this.lastAnimStart = System.currentTimeMillis(); }
        void update(String newText) { if (!this.text.equals(newText)) { this.lastText = this.text; this.text = newText; this.lastAnimStart = System.currentTimeMillis(); } }
    }
}

//package dev.lookstar.client.hud.elements;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.game.ClientTickEvent;
//import dev.lookstar.client.event.payload.render.HudRenderEvent;
//import dev.lookstar.client.event.payload.render.RenderEffectsEvent;
//import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
//import dev.lookstar.client.hud.core.HudElement;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.render.GuiRenderer;
//import dev.lookstar.client.render.font.MsdfTextRenderer;
//import dev.lookstar.client.util.animation.Animation;
//import dev.lookstar.client.util.animation.Easing;
//import net.minecraft.client.gui.GuiGraphics;
//import net.minecraft.client.gui.screens.ChatScreen;
//import net.minecraft.core.Holder;
//import net.minecraft.resources.Identifier;
//import net.minecraft.world.effect.MobEffect;
//import net.minecraft.world.effect.MobEffectInstance;
//
//import java.awt.*;
//import java.util.*;
//import java.util.List;
//
//@ModuleMetadata(name = "Potions", description = "Активные эффекты в стиле Figma", category = ModuleCategory.HUD)
//public class PotionsElement extends HudElement {
//
//    private static final int COLOR_BG      = new Color(19, 17, 31, 255).getRGB();
//    private static final int COLOR_BORDER  = new Color(30, 30, 30, 255).getRGB();
//    private static final int COLOR_LINE    = new Color(42, 37, 70, 255).getRGB();
//    private static final int COLOR_ICON    = new Color(132, 123, 217, 255).getRGB();
//    private static final int COLOR_TIME_BG = new Color(19, 17, 31, 255).getRGB();
//    private static final int COLOR_TEXT    = 0xFFFFFFFF;
//    private static final int COLOR_LOW_TIME = new Color(255, 80, 80, 255).getRGB();
//
//    private final Map<String, Animation> effectAnimations = new LinkedHashMap<>();
//    private final Map<String, MobEffectInstance> cachedEffects = new LinkedHashMap<>();
//    private final Map<String, AnimatedEffectItem> animatedItems = new HashMap<>();
//    private final Set<String> activeEffectIds = new HashSet<>();
//
//    private final Animation moduleFade = new Animation(350, Easing.CUBIC_IN_OUT);
//    private long lastChange = 0;
//    private String currentFakeIcon = "speed";
//
//    public PotionsElement() { super(300, 100, 120, 23); }
//
//    @SubscribeEvent
//    public void onRenderEffects(RenderEffectsEvent event) { if (isState()) event.setCancelled(true); }
//
//    @SubscribeEvent
//    public void onTick(ClientTickEvent event) {
//        if (mc.player == null) { moduleFade.reverse(); return; }
//
//        activeEffectIds.clear();
//        boolean isChat = mc.screen instanceof ChatScreen;
//
//        if (isChat && mc.player.getActiveEffects().isEmpty()) {
//            activeEffectIds.add("fake");
//            if (System.currentTimeMillis() - lastChange > 1000) {
//                List<String> icons = List.of("speed", "strength", "regeneration", "fire_resistance");
//                currentFakeIcon = icons.get(new Random().nextInt(icons.size()));
//                lastChange = System.currentTimeMillis();
//            }
//            initItem("fake", "00:05");
//        } else {
//            for (MobEffectInstance effect : mc.player.getActiveEffects()) {
//                // ВАЖНО: Включаем уровень в ID, чтобы при изменении уровня эффект перерисовывался
//                String id = getEffectId(effect) + "_" + effect.getAmplifier();
//                activeEffectIds.add(id);
//                cachedEffects.put(id, effect);
//                initItem(id, formatDuration(effect.getDuration()));
//                animatedItems.get(id).update(formatDuration(effect.getDuration()));
//            }
//        }
//
//        if (!activeEffectIds.isEmpty() || isChat) moduleFade.start(); else moduleFade.reverse();
//        updateDimensions();
//    }
//
//    private void initItem(String id, String time) {
//        if (!effectAnimations.containsKey(id)) {
//            Animation anim = new Animation(250, Easing.CUBIC_IN_OUT);
//            anim.start();
//            effectAnimations.put(id, anim);
//            animatedItems.put(id, new AnimatedEffectItem(time));
//        }
//    }
//
//    @SubscribeEvent
//    public void onRender2D(HudRenderEvent event) {
//        float alpha = (float) moduleFade.getOutput();
//        if (alpha <= 0.001f) return;
//
//        GuiGraphics ctx = event.getContext();
//        updateDrag(ctx);
//        float x = drag.getX(), y = drag.getY();
//        int a = (int) (255 * alpha);
//
//        GuiRenderer.drawRoundedRect(ctx, x, y, drag.getWidth(), drag.getHeight(), 7, modifyAlpha(COLOR_BG, a), false);
//        GuiRenderer.drawOutline(ctx, x, y, drag.getWidth(), drag.getHeight(), 7, 0.5f, modifyAlpha(COLOR_BORDER, a), false);
//
//        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, "r", x + 7, y + 6, 10, modifyAlpha(COLOR_ICON, a), false);
//        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, "Potions", x + 22, y + 7, 7, modifyAlpha(COLOR_TEXT, a), false);
//        GuiRenderer.drawRoundedRect(ctx, x + 1, y + 20, drag.getWidth() - 2, 1f, 0, modifyAlpha(COLOR_LINE, a), false);
//
//        float offset = 25;
//        for (String id : activeEffectIds) {
//            float anim = (float) effectAnimations.get(id).getOutput();
//            drawEffectRow(ctx, x, y + offset, id, animatedItems.get(id), a);
//            offset += (anim * 14);
//        }
//    }
//
//    private void drawEffectRow(GuiGraphics ctx, float x, float y, String id, AnimatedEffectItem item, int a) {
//        MobEffectInstance effect = cachedEffects.get(id);
//        int duration = (effect != null) ? effect.getDuration() : 100;
//        boolean isLow = duration < 200;
//
//        Identifier icon = (effect != null) ? getEffectTexture(effect.getEffect()) : Identifier.withDefaultNamespace("textures/mob_effect/" + currentFakeIcon + ".png");
//
//        GuiRenderer.drawTexture(ctx, x + 8, y - 2, 10, icon, modifyAlpha(COLOR_TEXT, a), 2, false);
//        GuiRenderer.drawRoundedRect(ctx, x + 20, y - 1, 1f, 8f, 0, modifyAlpha(COLOR_LINE, a), false);
//
//        float timerW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, item.text, 6);
//        float timerX = x + drag.getWidth() - timerW - 14;
//
//        int timeOutline = isLow ? modifyAlpha(COLOR_LOW_TIME, a) : modifyAlpha(COLOR_BORDER, a);
//
//        GuiRenderer.drawRoundedRect(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, modifyAlpha(COLOR_TIME_BG, a), false);
//        GuiRenderer.drawOutline(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, 0.5f, timeOutline, false);
//
//        // Используем getEffectName для корректного отображения уровня
//        String name = (effect != null) ? getEffectName(effect) : "Example";
//        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, name, x + 25, y - 1, 6, modifyAlpha(COLOR_TEXT, a), false);
//
//        int timeTextColor = isLow ? modifyAlpha(COLOR_LOW_TIME, a) : modifyAlpha(COLOR_TEXT, a);
//        RollingTextRenderer.draw(ctx, item.text, item.lastText, item.lastAnimStart, timerX, y - 1f, 6, 2.0F, timeTextColor);
//    }
//
//    private void updateDimensions() { drag.setWidth(120); drag.setHeight(25 + (activeEffectIds.size() * 14)); }
//    private int modifyAlpha(int color, int alpha) { return (color & 0x00FFFFFF) | (alpha << 24); }
//    private String getEffectId(MobEffectInstance e) { return e.getEffect().unwrapKey().map(k -> k.identifier().toString()).orElse("?"); }
//
//    private String getEffectName(MobEffectInstance e) {
//        String name = e.getEffect().value().getDisplayName().getString();
//        int amplifier = e.getAmplifier();
//        return amplifier > 0 ? name + " " + getRomanNumeral(amplifier + 1) : name;
//    }
//
//    private String getRomanNumeral(int n) {
//        return switch (n) {
//            case 1 -> "I"; case 2 -> "II"; case 3 -> "III"; case 4 -> "IV";
//            case 5 -> "V"; case 6 -> "VI"; case 7 -> "VII"; case 8 -> "VIII";
//            case 9 -> "IX"; case 10 -> "X"; default -> String.valueOf(n);
//        };
//    }
//
//    private String formatDuration(int ticks) { return ticks < 0 ? "inf" : String.format("%d:%02d", (ticks/20)/60, (ticks/20)%60); }
//    private Identifier getEffectTexture(Holder<MobEffect> e) { return e.unwrapKey().map(k -> Identifier.fromNamespaceAndPath(k.identifier().getNamespace(), "textures/mob_effect/" + k.identifier().getPath() + ".png")).orElse(Identifier.withDefaultNamespace("textures/mob_effect/speed.png")); }
//
//    private static class AnimatedEffectItem {
//        String text, lastText; long lastAnimStart;
//        AnimatedEffectItem(String initial) { this.text = initial; this.lastText = initial; this.lastAnimStart = System.currentTimeMillis(); }
//        void update(String newText) { if (!this.text.equals(newText)) { this.lastText = this.text; this.text = newText; this.lastAnimStart = System.currentTimeMillis(); } }
//    }
//}
//
////package dev.lookstar.client.hud.elements;
////
////import dev.lookstar.client.event.SubscribeEvent;
////import dev.lookstar.client.event.payload.game.ClientTickEvent;
////import dev.lookstar.client.event.payload.render.HudRenderEvent;
////import dev.lookstar.client.event.payload.render.RenderEffectsEvent;
////import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
////import dev.lookstar.client.hud.core.HudElement;
////import dev.lookstar.client.module.api.ModuleCategory;
////import dev.lookstar.client.module.api.ModuleMetadata;
////import dev.lookstar.client.render.GuiRenderer;
////import dev.lookstar.client.render.font.MsdfTextRenderer;
////import dev.lookstar.client.render.scissor.ScissorStack;
////import dev.lookstar.client.util.animation.Animation;
////import dev.lookstar.client.util.animation.Easing;
////import net.minecraft.client.gui.GuiGraphics;
////import net.minecraft.client.gui.screens.ChatScreen;
////import net.minecraft.core.Holder;
////import net.minecraft.resources.Identifier;
////import net.minecraft.world.effect.MobEffect;
////import net.minecraft.world.effect.MobEffectInstance;
////
////import java.awt.*;
////import java.util.*;
////import java.util.List;
////
////@ModuleMetadata(name = "Potions", description = "Активные эффекты в стиле Figma", category = ModuleCategory.HUD)
////public class PotionsElement extends HudElement {
////
////    private static final int COLOR_BG     = new Color(19, 17, 31, 255).getRGB();
////    private static final int COLOR_BORDER = new Color(30, 30, 30, 255).getRGB();
////    private static final int COLOR_LINE   = new Color(42, 37, 70, 255).getRGB();
////
////    private final Map<String, Animation> effectAnimations = new LinkedHashMap<>();
////    private final Map<String, MobEffectInstance> cachedEffects = new LinkedHashMap<>();
////    private final Map<String, AnimatedEffectItem> animatedItems = new HashMap<>();
////
////    private final Set<String> activeEffectIds = new HashSet<>();
////    private final Animation moduleFade = new Animation(350, Easing.CUBIC_IN_OUT);
////
////    public PotionsElement() {
////        super(300, 100, 120, 23);
////    }
////
////    @SubscribeEvent
////    public void onRenderEffects(RenderEffectsEvent event) { if (isState()) event.setCancelled(true); }
////
////    @SubscribeEvent
////    public void onTick(ClientTickEvent event) {
////        if (mc.player == null) {
////            moduleFade.reverse();
////            return;
////        }
////
////        activeEffectIds.clear();
////        boolean isChat = mc.screen instanceof ChatScreen;
////
////        // Добавляем реальные эффекты
////        for (MobEffectInstance effect : mc.player.getActiveEffects()) {
////            String id = getEffectId(effect);
////            activeEffectIds.add(id);
////            cachedEffects.put(id, effect);
////            initItem(id, formatDuration(effect.getDuration()));
////            animatedItems.get(id).update(formatDuration(effect.getDuration()));
////        }
////
////        // Если чат открыт и эффектов нет — добавляем "фейк"
////        if (isChat && activeEffectIds.isEmpty()) {
////            String fakeId = "fake_effect";
////            activeEffectIds.add(fakeId);
////            initItem(fakeId, "00:05");
////        }
////
////        if (!activeEffectIds.isEmpty() || isChat) moduleFade.start();
////        else moduleFade.reverse();
////
////        updateDimensions();
////    }
////
////    private void initItem(String id, String time) {
////        if (!effectAnimations.containsKey(id)) {
////            Animation anim = new Animation(250, Easing.CUBIC_IN_OUT);
////            anim.start();
////            effectAnimations.put(id, anim);
////            animatedItems.put(id, new AnimatedEffectItem(time));
////        }
////    }
////
////    @SubscribeEvent
////    public void onRender2D(HudRenderEvent event) {
////        float alpha = (float) moduleFade.getOutput();
////        if (alpha <= 0.001f) return;
////
////        GuiGraphics ctx = event.getContext();
////        updateDrag(ctx);
////
////        float x = drag.getX();
////        float y = drag.getY();
////        int a = (int) (255 * alpha);
////
////        GuiRenderer.drawRoundedRect(ctx, x, y, drag.getWidth(), drag.getHeight(), 7, modifyAlpha(COLOR_BG, (int)(240 * alpha)), false);
////        GuiRenderer.drawOutline(ctx, x, y, drag.getWidth(), drag.getHeight(), 7, 0.5f, modifyAlpha(COLOR_BORDER, a), false);
////
////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, "r", x + 9, y + 6, 10, modifyAlpha(0xFFFFFF, a), false);
////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, "Potions", x + 22, y + 7, 7, modifyAlpha(0xFFFFFF, a), false);
////        GuiRenderer.drawRoundedRect(ctx, x + 8, y + 20, drag.getWidth() - 16, 1f, 0, modifyAlpha(COLOR_LINE, a), false);
////
////        float moduleOffset = 25;
////        for (String id : activeEffectIds) {
////            Animation anim = effectAnimations.get(id);
////            if (anim == null) continue;
////
////            float animVal = (float) anim.getOutput();
////            drawEffectRow(ctx, x, y + moduleOffset, id, animatedItems.get(id), animVal, a);
////            moduleOffset += (animVal * 14);
////        }
////    }
////
////    private void drawEffectRow(GuiGraphics ctx, float x, float y, String id, AnimatedEffectItem item, float anim, int a) {
////        MobEffectInstance effect = cachedEffects.get(id);
////        int duration = (effect != null) ? effect.getDuration() : 100;
////        boolean isLow = duration < 200;
////
////        float timerW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, item.text, 6);
////        float timerX = x + drag.getWidth() - timerW - 14;
////        int timeColor = isLow ? new Color(255, 80, 80, a).getRGB() : modifyAlpha(0xFFFFFF, a);
////
////        // 1. Иконка
////        Identifier icon = (effect != null) ? getEffectTexture(effect.getEffect()) : Identifier.withDefaultNamespace("textures/mob_effect/speed.png");
////        GuiRenderer.drawTexture(ctx, x + 8, y - 2, 10, icon, modifyAlpha(0xFFFFFF, a), 2, false);
////
////        // 2. Разделительная линия после иконки (добавлено)
////        GuiRenderer.drawRoundedRect(ctx, x + 20, y - 1, 1f, 8f, 0, modifyAlpha(COLOR_LINE, a), false);
////
////        // 3. Фон времени и текст
////        GuiRenderer.drawRoundedRect(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, modifyAlpha(0x000000, 100), false);
////        GuiRenderer.drawOutline(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, 0.5f, timeColor, false);
////
////        // 4. Название эффекта (сдвинуто чуть правее из-за линии)
////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, (effect != null ? getEffectName(effect) : "Speed"), x + 25, y - 1, 6, modifyAlpha(0xFFFFFF, a), false);
////        RollingTextRenderer.draw(ctx, item.text, item.lastText, item.lastAnimStart, timerX, y - 1f, 6, 2.0F, timeColor);
////    }
////
////    private void updateDimensions() {
////        drag.setWidth(120);
////        drag.setHeight(25 + (activeEffectIds.size() * 14));
////    }
////
////    private int modifyAlpha(int color, int alpha) { return (color & 0x00FFFFFF) | (alpha << 24); }
////    private String getEffectId(MobEffectInstance e) { return e.getEffect().unwrapKey().map(k -> k.identifier().toString()).orElse("?"); }
////    private String getEffectName(MobEffectInstance e) { return e.getEffect().value().getDisplayName().getString(); }
////    private String formatDuration(int ticks) { return ticks < 0 ? "∞" : String.format("%d:%02d", (ticks/20)/60, (ticks/20)%60); }
////    private Identifier getEffectTexture(Holder<MobEffect> e) { return e.unwrapKey().map(k -> Identifier.fromNamespaceAndPath(k.identifier().getNamespace(), "textures/mob_effect/" + k.identifier().getPath() + ".png")).orElse(Identifier.withDefaultNamespace("textures/mob_effect/speed.png")); }
////
////    private static class AnimatedEffectItem {
////        String text, lastText;
////        long lastAnimStart;
////        AnimatedEffectItem(String initial) { this.text = initial; this.lastText = initial; this.lastAnimStart = System.currentTimeMillis(); }
////        void update(String newText) {
////            if (!this.text.equals(newText)) { this.lastText = this.text; this.text = newText; this.lastAnimStart = System.currentTimeMillis(); }
////        }
////    }
////}
////
//////package dev.lookstar.client.hud.elements;
//////
//////import dev.lookstar.client.event.SubscribeEvent;
//////import dev.lookstar.client.event.payload.game.ClientTickEvent;
//////import dev.lookstar.client.event.payload.render.HudRenderEvent;
//////import dev.lookstar.client.event.payload.render.RenderEffectsEvent;
//////import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
//////import dev.lookstar.client.hud.core.HudElement;
//////import dev.lookstar.client.module.api.ModuleCategory;
//////import dev.lookstar.client.module.api.ModuleMetadata;
//////import dev.lookstar.client.render.GuiRenderer;
//////import dev.lookstar.client.render.font.MsdfTextRenderer;
//////import dev.lookstar.client.render.scissor.ScissorStack;
//////import dev.lookstar.client.util.animation.Animation;
//////import dev.lookstar.client.util.animation.Easing;
//////import net.minecraft.client.gui.GuiGraphics;
//////import net.minecraft.core.Holder;
//////import net.minecraft.resources.Identifier;
//////import net.minecraft.resources.ResourceKey;
//////import net.minecraft.world.effect.MobEffect;
//////import net.minecraft.world.effect.MobEffectInstance;
//////
//////import java.awt.*;
//////import java.util.*;
//////import java.util.List;
//////
//////@ModuleMetadata(name = "Potions", description = "Активные эффекты в стиле Figma", category = ModuleCategory.HUD)
//////public class PotionsElement extends HudElement {
//////
//////    private static final int COLOR_BG     = new Color(19, 17, 31, 255).getRGB();
//////    private static final int COLOR_BORDER = new Color(30, 30, 30, 255).getRGB();
//////
//////    private final Map<String, Animation> effectAnimations = new LinkedHashMap<>();
//////    private final Map<String, MobEffectInstance> cachedEffects = new LinkedHashMap<>();
//////    private final Map<String, AnimatedEffectItem> animatedItems = new HashMap<>();
//////
//////    private final Set<String> activeEffectIds = new HashSet<>();
//////    private final Animation moduleFade = new Animation(350, Easing.CUBIC_IN_OUT);
//////
//////    public PotionsElement() {
//////        super(300, 100, 120, 23);
//////    }
//////
//////    @SubscribeEvent
//////    public void onRenderEffects(RenderEffectsEvent event) {
//////        if (isState()) event.setCancelled(true);
//////    }
//////
//////    @SubscribeEvent
//////    public void onTick(ClientTickEvent event) {
//////        if (mc.player == null) {
//////            moduleFade.reverse();
//////            return;
//////        }
//////
//////        activeEffectIds.clear();
//////        for (MobEffectInstance effect : mc.player.getActiveEffects()) {
//////            String id = getEffectId(effect);
//////            activeEffectIds.add(id);
//////            cachedEffects.put(id, effect);
//////
//////            if (!effectAnimations.containsKey(id)) {
//////                Animation anim = new Animation(250, Easing.CUBIC_IN_OUT);
//////                anim.start();
//////                effectAnimations.put(id, anim);
//////                animatedItems.put(id, new AnimatedEffectItem(formatDuration(effect.getDuration())));
//////            }
//////
//////            // Обновляем текст в нашей обертке
//////            animatedItems.get(id).update(formatDuration(effect.getDuration()));
//////        }
//////
//////        if (!activeEffectIds.isEmpty()) moduleFade.start();
//////        else moduleFade.reverse();
//////
//////        updateDimensions();
//////    }
//////
//////    @SubscribeEvent
//////    public void onRender2D(HudRenderEvent event) {
//////        float alpha = (float) moduleFade.getOutput();
//////        if (alpha <= 0.001f) return;
//////
//////        GuiGraphics context = event.getContext();
//////        updateDrag(context);
//////
//////        float x = drag.getX();
//////        float y = drag.getY();
//////        int a = (int) (255 * alpha);
//////
//////        GuiRenderer.drawRoundedRect(context, x, y, drag.getWidth(), drag.getHeight(), 7, modifyAlpha(COLOR_BG, (int)(240 * alpha)), false);
//////        GuiRenderer.drawOutline(context, x, y, drag.getWidth(), drag.getHeight(), 7, 0.5f, modifyAlpha(COLOR_BORDER, a), false);
//////
//////        MsdfTextRenderer.text(context, MsdfTextRenderer.HUDICONSNEW, "r", x + 9, y + 6, 10, modifyAlpha(0xFFFFFF, a), false);
//////        MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, "Potions", x + 22, y + 7, 7, modifyAlpha(0xFFFFFF, a), false);
//////
//////        float moduleOffset = 23;
//////        List<String> toRemove = new ArrayList<>();
//////
//////        for (Map.Entry<String, Animation> entry : effectAnimations.entrySet()) {
//////            String id = entry.getKey();
//////            Animation anim = entry.getValue();
//////
//////            if (!activeEffectIds.contains(id)) anim.reverse();
//////
//////            float animVal = (float) anim.getOutput();
//////            if (animVal <= 0 && anim.isReversed()) {
//////                toRemove.add(id);
//////                continue;
//////            }
//////
//////            MobEffectInstance effect = cachedEffects.get(id);
//////            if (effect != null) {
//////                drawEffectRow(context, x, y + moduleOffset, effect, animatedItems.get(id), animVal, a);
//////                moduleOffset += (animVal * 12);
//////            }
//////        }
//////        toRemove.forEach(id -> {
//////            effectAnimations.remove(id);
//////            animatedItems.remove(id);
//////        });
//////    }
//////
//////    private void drawEffectRow(GuiGraphics ctx, float x, float y, MobEffectInstance effect, AnimatedEffectItem item, float anim, int a) {
//////        float timerW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, item.text, 6);
//////        float timerX = x + drag.getWidth() - timerW - 12;
//////
//////        GuiRenderer.drawTexture(ctx, x + 8, y - 2, 10, getEffectTexture(effect.getEffect()), modifyAlpha(0xFFFFFF, a), 2, false);
//////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, getEffectName(effect), x + 25, y - 1, 6, modifyAlpha(0xFFFFFF, a), false);
//////
//////        // Анимация времени как в Watermark
//////        if (RollingTextRenderer.draw(ctx, item.text, item.lastText, item.lastAnimStart, timerX, y - 1f, 6, 2.0F, modifyAlpha(0xFFFFFF, a))) {
//////            item.lastText = item.text;
//////        }
//////    }
//////
//////    private void updateDimensions() {
//////        float maxW = 90;
//////        float totalH = 23;
//////        for (String id : activeEffectIds) {
//////            float animVal = (float) effectAnimations.get(id).getOutput();
//////            maxW = Math.max(maxW, MsdfTextRenderer.width(MsdfTextRenderer.BOLD, getEffectName(cachedEffects.get(id)), 6) + 70);
//////            totalH += (animVal * 12);
//////        }
//////        drag.setWidth(maxW);
//////        drag.setHeight(totalH);
//////    }
//////
//////    private int modifyAlpha(int color, int alpha) { return (color & 0x00FFFFFF) | (alpha << 24); }
//////
//////    private String getEffectId(MobEffectInstance e) { return e.getEffect().unwrapKey().map(k -> k.identifier().toString()).orElse("?"); }
//////    private String getEffectName(MobEffectInstance e) { return e.getEffect().value().getDisplayName().getString(); }
//////    private String formatDuration(int ticks) { return ticks < 0 ? "∞" : String.format("%d:%02d", (ticks/20)/60, (ticks/20)%60); }
//////    private Identifier getEffectTexture(Holder<MobEffect> e) { return e.unwrapKey().map(k -> Identifier.fromNamespaceAndPath(k.identifier().getNamespace(), "textures/mob_effect/" + k.identifier().getPath() + ".png")).orElse(Identifier.withDefaultNamespace("textures/mob_effect/speed.png")); }
//////
//////    // Класс-обертка для анимации текста
//////    private static class AnimatedEffectItem {
//////        String text, lastText;
//////        long lastAnimStart;
//////
//////        AnimatedEffectItem(String initial) {
//////            this.text = initial;
//////            this.lastText = initial;
//////            this.lastAnimStart = System.currentTimeMillis();
//////        }
//////
//////        void update(String newText) {
//////            if (!this.text.equals(newText)) {
//////                this.lastText = this.text;
//////                this.text = newText;
//////                this.lastAnimStart = System.currentTimeMillis();
//////            }
//////        }
//////    }
//////}