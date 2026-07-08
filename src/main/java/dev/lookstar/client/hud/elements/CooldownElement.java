package dev.lookstar.client.hud.elements;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.render.GuiItemRenderer;
import dev.lookstar.client.render.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.scissor.ScissorStack;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.awt.*;
import java.util.*;

@ModuleMetadata(name = "Cooldown", description = "Активные кулдауны в стиле Figma", category = ModuleCategory.HUD)
public class CooldownElement extends HudElement {

    private static final int COLOR_BG = new Color(19, 17, 31, 255).getRGB();
    private static final int COLOR_BORDER = new Color(30, 30, 30, 255).getRGB();
    private static final int COLOR_LINE = new Color(42, 37, 70, 255).getRGB();
    private static final int COLOR_ICON = new Color(132, 123, 217, 255).getRGB();
    private static final int COLOR_TEXT = -1;
    private static final int COLOR_LOW = new Color(255, 80, 80, 255).getRGB();

    private static final Item[] EXAMPLES = {Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.MACE};
    private final Map<Item, Animation> itemAnimations = new LinkedHashMap<>();
    private final Map<Item, CoolDownData> cachedData = new LinkedHashMap<>();
    private final Set<Item> activeItems = new HashSet<>();
    private final Animation moduleFade = new Animation(350, Easing.CUBIC_IN_OUT);
    private int exampleIndex = 0;
    private long lastExampleChange = 0;

    public CooldownElement() {
        super(10, 40, 120, 25);
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent event) {
        if (mc.player == null) {
            moduleFade.reverse();
            return;
        }

        ItemCooldowns manager = mc.player.getCooldowns();
        activeItems.clear();

        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++)
            processItem(mc.player.getInventory().getItem(i), manager);
        processItem(mc.player.getOffhandItem(), manager);

        if (!activeItems.isEmpty() || mc.screen instanceof ChatScreen) moduleFade.start();
        else moduleFade.reverse();

        if (activeItems.isEmpty() && mc.screen instanceof ChatScreen) {
            if (System.currentTimeMillis() - lastExampleChange >= 1500) {
                exampleIndex = (exampleIndex + 1) % EXAMPLES.length;
                lastExampleChange = System.currentTimeMillis();
            }
        }
        updateDimensions();
    }

    private void processItem(ItemStack stack, ItemCooldowns manager) {
        if (!stack.isEmpty() && manager.isOnCooldown(stack)) {

            Item item = stack.getItem();

            activeItems.add(item);

            cachedData.computeIfAbsent(item, k -> new CoolDownData())
                    .update(manager, stack.getHoverName(), stack);
        }
    }
//    private void processItem(ItemStack stack, ItemCooldowns manager) {
//        if (!stack.isEmpty() && manager.isOnCooldown(stack)) {
//            Item item = stack.getItem();
//            activeItems.add(item);
//            cachedData.computeIfAbsent(item, k -> new CoolDownData()).update(manager.getCooldownPercent(stack, 0), stack.getHoverName());
//        }
//    }

    @SubscribeEvent
    public void onRender2D(HudRenderEvent event) {
        float alpha = (float) moduleFade.getOutput();
        if (alpha <= 0.001f) return;

        GuiGraphics ctx = event.getContext();
        updateDrag(ctx);
        float x = drag.getX(), y = drag.getY(), w = drag.getWidth(), h = drag.getHeight();
        int a = (int) (255 * alpha);

        GuiRenderer.drawRoundedRect(ctx, x, y, w, h, 7, modifyAlpha(COLOR_BG, a), false);
        GuiRenderer.drawOutline(ctx, x, y, w, h, 7, 0.5f, modifyAlpha(COLOR_BORDER, a), false);

        // Заголовок рисуем БЕЗ scissor
        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, "f", x + 7, y + 6, 10, modifyAlpha(COLOR_ICON, a), false);
        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, "Cooldowns", x + 22, y + 7, 7, modifyAlpha(COLOR_TEXT, a), false);
        GuiRenderer.drawRoundedRect(ctx, x + 1, y + 20, w - 2, 1f, 0, modifyAlpha(COLOR_LINE, a), false);

        // Список рисуем С scissor
        ScissorStack.enable(x, y + 21, w, h - 21, (float) mc.getWindow().getGuiScale());
        float offset = 25;
        if (activeItems.isEmpty() && mc.screen instanceof ChatScreen) {
            drawRow(ctx, EXAMPLES[exampleIndex], "Example", new CoolDownData(), 1.0f, a, x, y + offset);
        } else {
            for (Item item : activeItems) {
                Animation animObj = itemAnimations.computeIfAbsent(item, k -> {
                    Animation a1 = new Animation(250, Easing.CUBIC_IN_OUT);
                    a1.start();
                    return a1;
                });
                float animVal = (float) animObj.getOutput();
                drawRow(ctx, item, cachedData.get(item).displayName.getString(), cachedData.get(item), animVal, a, x, y + offset);
                offset += (animVal * 14);
            }
        }
        ScissorStack.disable();
    }

    private void drawRow(GuiGraphics ctx, Item item, String name, CoolDownData data, float anim, int a, float x, float y) {
        int alpha = (int) (a * anim);
        if (alpha < 5) return;

        boolean isLow = data.seconds < 10;
        GuiItemRenderer.drawItemNoDecorations(
                ctx,
                item.getDefaultInstance(),
                x + 7,
                y - 2,
                0.65f,
                alpha / 255f
        );
        GuiRenderer.drawRoundedRect(ctx, x + 20, y - 1, 1f, 8f, 0, modifyAlpha(COLOR_LINE, alpha), false);

        float timerW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, data.text, 6);
        // ИСПРАВЛЕНО: Теперь координата X таймера рассчитывается динамически от текущей ширины окна (w), чтобы он всегда был прижат к правому краю
        float timerX = x + drag.getWidth() - timerW - 15;

        int timeColor = isLow ? COLOR_LOW : COLOR_TEXT;
        GuiRenderer.drawRoundedRect(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, modifyAlpha(0x000000, Math.min(100, alpha)), false);
        GuiRenderer.drawOutline(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, 0.5f, modifyAlpha(isLow ? COLOR_LOW : COLOR_BORDER, Math.min(255, alpha + 50)), false);

        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, name, x + 25, y - 1, 6, modifyAlpha(COLOR_TEXT, alpha), false);
        RollingTextRenderer.draw(ctx, data.text, data.lastText, data.lastAnim, timerX, y - 1f, 6, 2.0F, modifyAlpha(timeColor, alpha));
    }

    private void updateDimensions() {
        float maxW = 120f; // Минимальная базовая ширина

        if (activeItems.isEmpty() && mc.screen instanceof ChatScreen) {
            // Рассчитываем ширину для примера в чате
            float nameW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, "Example", 6);
            float timerW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, "0:05", 6);
            maxW = Math.max(maxW, 25f + nameW + 15f + timerW + 14f);
        } else {
            // ИСПРАВЛЕНО: Динамический и точный расчет ширины. Левый отступ (25) + ширина текста + зазор между текстом и таймером (15) + ширина таймера + правый отступ (14)
            for (Item item : activeItems) {
                CoolDownData data = cachedData.get(item);
                if (data != null) {
                    float nameW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, data.displayName.getString(), 6);
                    float timerW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, data.text, 6);
                    float requiredWidth = 25f + nameW + 15f + timerW + 14f;

                    if (requiredWidth > maxW) {
                        maxW = requiredWidth;
                    }
                }
            }
        }

        drag.setWidth(maxW);
        drag.setHeight(25 + (activeItems.isEmpty() && mc.screen instanceof ChatScreen ? 14 : activeItems.size() * 14));
    }

    private int modifyAlpha(int c, int a) {
        return (c & 0x00FFFFFF) | (a << 24);
    }

    //    private static class CoolDownData {
//        String text = "0:05", lastText = "0:05";
//        long lastAnim = System.currentTimeMillis();
//        Component displayName = Component.literal("");
//        int seconds = 0;
//
//        void update(float progress, Component name) {
//            this.displayName = name;
//            int newSecs = (int)(progress * 10);
//            String newTime = String.format("0:%02d", newSecs);
//            if (!newTime.equals(text)) {
//                this.lastText = this.text;
//                this.text = newTime;
//                this.lastAnim = System.currentTimeMillis();
//            }
//            this.seconds = newSecs;
//        }
    private static class CoolDownData {

        String text = "0:05";
        String lastText = "0:05";

        long lastAnim = System.currentTimeMillis();

        Component displayName = Component.literal("");

        int seconds = 0;


        void update(ItemCooldowns cooldowns, Component name, ItemStack stack) {

            this.displayName = name;

            try {

                var group = cooldowns.getCooldownGroup(stack);

                var entries = cooldowns.cooldowns;

                var cooldown = entries.get(group);

                if (!(cooldown instanceof ItemCooldowns.CooldownInstance instance)) {
                    return;
                }


                float delta = mc.getDeltaTracker().getGameTimeDeltaTicks();

                float currentTicks = cooldowns.tickCount + delta;

                float remainingTicks = instance.endTime - currentTicks;


                if (remainingTicks <= 0) {
                    seconds = 0;
                    text = "0:00";
                    return;
                }


                float remainingSeconds = remainingTicks / 20.0f;

                int totalSeconds = (int) Math.ceil(remainingSeconds);


                int minutes = totalSeconds / 60;

                int secs = totalSeconds % 60;


                String newText = String.format("%d:%02d", minutes, secs);


                if (!newText.equals(text)) {

                    lastText = text;

                    text = newText;

                    lastAnim = System.currentTimeMillis();
                }


                seconds = totalSeconds;


            } catch (Exception ignored) {

            }
        }
    }
}

//package dev.lookstar.client.hud.elements;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.game.ClientTickEvent;
//import dev.lookstar.client.event.payload.render.HudRenderEvent;
//import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
//import dev.lookstar.client.hud.core.HudElement;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.render.GuiItemRenderer;
//import dev.lookstar.client.render.GuiRenderer;
//import dev.lookstar.client.render.font.MsdfTextRenderer;
//import dev.lookstar.client.render.scissor.ScissorStack;
//import dev.lookstar.client.util.animation.Animation;
//import dev.lookstar.client.util.animation.Easing;
//import net.minecraft.client.gui.GuiGraphics;
//import net.minecraft.client.gui.screens.ChatScreen;
//import net.minecraft.network.chat.Component;
//import net.minecraft.world.item.Item;
//import net.minecraft.world.item.ItemCooldowns;
//import net.minecraft.world.item.ItemStack;
//import net.minecraft.world.item.Items;
//
//import java.awt.*;
//import java.util.*;
//
//@ModuleMetadata(name = "Cooldown", description = "Активные кулдауны в стиле Figma", category = ModuleCategory.HUD)
//public class CooldownElement extends HudElement {
//
//    private static final int COLOR_BG     = new Color(19, 17, 31, 255).getRGB();
//    private static final int COLOR_BORDER = new Color(30, 30, 30, 255).getRGB();
//    private static final int COLOR_LINE   = new Color(42, 37, 70, 255).getRGB();
//    private static final int COLOR_ICON   = new Color(132, 123, 217, 255).getRGB();
//    private static final int COLOR_TEXT   = -1;
//    private static final int COLOR_LOW    = new Color(255, 80, 80, 255).getRGB();
//
//    private static final Item[] EXAMPLES = {Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.MACE};
//    private final Map<Item, Animation> itemAnimations = new LinkedHashMap<>();
//    private final Map<Item, CoolDownData> cachedData = new LinkedHashMap<>();
//    private final Set<Item> activeItems = new HashSet<>();
//    private final Animation moduleFade = new Animation(350, Easing.CUBIC_IN_OUT);
//    private int exampleIndex = 0;
//    private long lastExampleChange = 0;
//
//    public CooldownElement() { super(10, 40, 120, 25); }
//
//    @SubscribeEvent
//    public void onTick(ClientTickEvent event) {
//        if (mc.player == null) { moduleFade.reverse(); return; }
//
//        ItemCooldowns manager = mc.player.getCooldowns();
//        activeItems.clear();
//
//        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) processItem(mc.player.getInventory().getItem(i), manager);
//        processItem(mc.player.getOffhandItem(), manager);
//
//        if (!activeItems.isEmpty() || mc.screen instanceof ChatScreen) moduleFade.start(); else moduleFade.reverse();
//
//        if (activeItems.isEmpty() && mc.screen instanceof ChatScreen) {
//            if (System.currentTimeMillis() - lastExampleChange >= 1500) {
//                exampleIndex = (exampleIndex + 1) % EXAMPLES.length;
//                lastExampleChange = System.currentTimeMillis();
//            }
//        }
//        updateDimensions();
//    }
//
//    private void processItem(ItemStack stack, ItemCooldowns manager) {
//        if (!stack.isEmpty() && manager.isOnCooldown(stack)) {
//            Item item = stack.getItem();
//            activeItems.add(item);
//            cachedData.computeIfAbsent(item, k -> new CoolDownData()).update(manager.getCooldownPercent(stack, 0), stack.getHoverName());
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
//        float x = drag.getX(), y = drag.getY(), w = drag.getWidth(), h = drag.getHeight();
//        int a = (int) (255 * alpha);
//
//        GuiRenderer.drawRoundedRect(ctx, x, y, w, h, 7, modifyAlpha(COLOR_BG, a), false);
//        GuiRenderer.drawOutline(ctx, x, y, w, h, 7, 0.5f, modifyAlpha(COLOR_BORDER, a), false);
//
//        // Заголовок рисуем БЕЗ scissor
//        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, "f", x + 7, y + 6, 10, modifyAlpha(COLOR_ICON, a), false);
//        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, "Cooldowns", x + 22, y + 7, 7, modifyAlpha(COLOR_TEXT, a), false);
//        GuiRenderer.drawRoundedRect(ctx, x + 1, y + 20, w - 2, 1f, 0, modifyAlpha(COLOR_LINE, a), false);
//
//        // Список рисуем С scissor
//        ScissorStack.enable(x, y + 21, w, h - 21, (float) mc.getWindow().getGuiScale());
//        float offset = 25;
//        if (activeItems.isEmpty() && mc.screen instanceof ChatScreen) {
//            drawRow(ctx, EXAMPLES[exampleIndex], "Example", new CoolDownData(), 1.0f, a, x, y + offset);
//        } else {
//            for (Item item : activeItems) {
//                Animation animObj = itemAnimations.computeIfAbsent(item, k -> {
//                    Animation a1 = new Animation(250, Easing.CUBIC_IN_OUT);
//                    a1.start();
//                    return a1;
//                });
//                float animVal = (float) animObj.getOutput();
//                drawRow(ctx, item, cachedData.get(item).displayName.getString(), cachedData.get(item), animVal, a, x, y + offset);
//                offset += (animVal * 14);
//            }
//        }
//        ScissorStack.disable();
//    }
//
//    private void drawRow(GuiGraphics ctx, Item item, String name, CoolDownData data, float anim, int a, float x, float y) {
//        int alpha = (int) (a * anim);
//        if (alpha < 5) return;
//
//        boolean isLow = data.seconds < 10;
//        GuiItemRenderer.drawItem(item.getDefaultInstance(), x + 8, y - 2, 0.55f, alpha / 255f);
//        GuiRenderer.drawRoundedRect(ctx, x + 20, y - 1, 1f, 8f, 0, modifyAlpha(COLOR_LINE, alpha), false);
//
//        float timerW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, data.text, 6);
//        // ИСПРАВЛЕНО: Теперь координата X таймера рассчитывается динамически от текущей ширины окна (w), чтобы он всегда был прижат к правому краю
//        float timerX = x + drag.getWidth() - timerW - 14;
//
//        int timeColor = isLow ? COLOR_LOW : COLOR_TEXT;
//        GuiRenderer.drawRoundedRect(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, modifyAlpha(0x000000, Math.min(100, alpha)), false);
//        GuiRenderer.drawOutline(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, 0.5f, modifyAlpha(isLow ? COLOR_LOW : COLOR_BORDER, Math.min(255, alpha + 50)), false);
//
//        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, name, x + 25, y - 1, 6, modifyAlpha(COLOR_TEXT, alpha), false);
//        RollingTextRenderer.draw(ctx, data.text, data.lastText, data.lastAnim, timerX, y - 1f, 6, 2.0F, modifyAlpha(timeColor, alpha));
//    }
//
//    private void updateDimensions() {
//        float maxW = 120f; // Минимальная базовая ширина
//
//        if (activeItems.isEmpty() && mc.screen instanceof ChatScreen) {
//            // Рассчитываем ширину для примера в чате
//            float nameW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, "Example", 6);
//            float timerW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, "0:05", 6);
//            maxW = Math.max(maxW, 25f + nameW + 15f + timerW + 14f);
//        } else {
//            // ИСПРАВЛЕНО: Динамический и точный расчет ширины. Левый отступ (25) + ширина текста + зазор между текстом и таймером (15) + ширина таймера + правый отступ (14)
//            for (Item item : activeItems) {
//                CoolDownData data = cachedData.get(item);
//                if (data != null) {
//                    float nameW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, data.displayName.getString(), 6);
//                    float timerW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, data.text, 6);
//                    float requiredWidth = 25f + nameW + 15f + timerW + 14f;
//
//                    if (requiredWidth > maxW) {
//                        maxW = requiredWidth;
//                    }
//                }
//            }
//        }
//
//        drag.setWidth(maxW);
//        drag.setHeight(25 + (activeItems.isEmpty() && mc.screen instanceof ChatScreen ? 14 : activeItems.size() * 14));
//    }
//
//    private int modifyAlpha(int c, int a) { return (c & 0x00FFFFFF) | (a << 24); }
//
//    private static class CoolDownData {
//        String text = "0:05", lastText = "0:05";
//        long lastAnim = System.currentTimeMillis();
//        Component displayName = Component.literal("");
//        int seconds = 0;
//
//        void update(float progress, Component name) {
//            this.displayName = name;
//            int newSecs = (int)(progress * 10);
//            String newTime = String.format("0:%02d", newSecs);
//            if (!newTime.equals(text)) {
//                this.lastText = this.text;
//                this.text = newTime;
//                this.lastAnim = System.currentTimeMillis();
//            }
//            this.seconds = newSecs;
//        }
//    }
//}
//
////package dev.lookstar.client.hud.elements;
////
////import dev.lookstar.client.event.SubscribeEvent;
////import dev.lookstar.client.event.payload.game.ClientTickEvent;
////import dev.lookstar.client.event.payload.render.HudRenderEvent;
////import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
////import dev.lookstar.client.hud.core.HudElement;
////import dev.lookstar.client.module.api.ModuleCategory;
////import dev.lookstar.client.module.api.ModuleMetadata;
////import dev.lookstar.client.render.GuiItemRenderer;
////import dev.lookstar.client.render.GuiRenderer;
////import dev.lookstar.client.render.font.MsdfTextRenderer;
////import dev.lookstar.client.render.scissor.ScissorStack;
////import dev.lookstar.client.util.animation.Animation;
////import dev.lookstar.client.util.animation.Easing;
////import net.minecraft.client.gui.GuiGraphics;
////import net.minecraft.client.gui.screens.ChatScreen;
////import net.minecraft.network.chat.Component;
////import net.minecraft.world.item.Item;
////import net.minecraft.world.item.ItemCooldowns;
////import net.minecraft.world.item.ItemStack;
////import net.minecraft.world.item.Items;
////
////import java.awt.*;
////import java.util.*;
////
////@ModuleMetadata(name = "Cooldown", description = "Активные кулдауны в стиле Figma", category = ModuleCategory.HUD)
////public class CooldownElement extends HudElement {
////
////    private static final int COLOR_BG     = new Color(19, 17, 31, 255).getRGB();
////    private static final int COLOR_BORDER = new Color(30, 30, 30, 255).getRGB();
////    private static final int COLOR_LINE   = new Color(42, 37, 70, 255).getRGB();
////    private static final int COLOR_ICON   = new Color(132, 123, 217, 255).getRGB();
////    private static final int COLOR_TEXT   = -1;
////    private static final int COLOR_LOW    = new Color(255, 80, 80, 255).getRGB();
////
////    private static final Item[] EXAMPLES = {Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.MACE};
////    private final Map<Item, Animation> itemAnimations = new LinkedHashMap<>();
////    private final Map<Item, CoolDownData> cachedData = new LinkedHashMap<>();
////    private final Set<Item> activeItems = new HashSet<>();
////    private final Animation moduleFade = new Animation(350, Easing.CUBIC_IN_OUT);
////    private int exampleIndex = 0;
////    private long lastExampleChange = 0;
////
////    public CooldownElement() { super(10, 40, 120, 25); }
////
////    @SubscribeEvent
////    public void onTick(ClientTickEvent event) {
////        if (mc.player == null) { moduleFade.reverse(); return; }
////
////        ItemCooldowns manager = mc.player.getCooldowns();
////        activeItems.clear();
////
////        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) processItem(mc.player.getInventory().getItem(i), manager);
////        processItem(mc.player.getOffhandItem(), manager);
////
////        if (!activeItems.isEmpty() || mc.screen instanceof ChatScreen) moduleFade.start(); else moduleFade.reverse();
////
////        if (activeItems.isEmpty() && mc.screen instanceof ChatScreen) {
////            if (System.currentTimeMillis() - lastExampleChange >= 1500) {
////                exampleIndex = (exampleIndex + 1) % EXAMPLES.length;
////                lastExampleChange = System.currentTimeMillis();
////            }
////        }
////        updateDimensions();
////    }
////
////    private void processItem(ItemStack stack, ItemCooldowns manager) {
////        if (!stack.isEmpty() && manager.isOnCooldown(stack)) {
////            Item item = stack.getItem();
////            activeItems.add(item);
////            cachedData.computeIfAbsent(item, k -> new CoolDownData()).update(manager.getCooldownPercent(stack, 0), stack.getHoverName());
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
////        float x = drag.getX(), y = drag.getY(), w = drag.getWidth(), h = drag.getHeight();
////        int a = (int) (255 * alpha);
////
////        GuiRenderer.drawRoundedRect(ctx, x, y, w, h, 7, modifyAlpha(COLOR_BG, a), false);
////        GuiRenderer.drawOutline(ctx, x, y, w, h, 7, 0.5f, modifyAlpha(COLOR_BORDER, a), false);
////
////        // Заголовок рисуем БЕЗ scissor
////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, "f", x + 7, y + 6, 10, modifyAlpha(COLOR_ICON, a), false);
////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, "Cooldowns", x + 22, y + 7, 7, modifyAlpha(COLOR_TEXT, a), false);
////        GuiRenderer.drawRoundedRect(ctx, x + 1, y + 20, w - 2, 1f, 0, modifyAlpha(COLOR_LINE, a), false);
////
////        // Список рисуем С scissor
////        ScissorStack.enable(x, y + 21, w, h - 21, (float) mc.getWindow().getGuiScale());
////        float offset = 25;
////        if (activeItems.isEmpty() && mc.screen instanceof ChatScreen) {
////            drawRow(ctx, EXAMPLES[exampleIndex], "Example", new CoolDownData(), 1.0f, a, x, y + offset);
////        } else {
////            for (Item item : activeItems) {
////                Animation animObj = itemAnimations.computeIfAbsent(item, k -> {
////                    Animation a1 = new Animation(250, Easing.CUBIC_IN_OUT);
////                    a1.start();
////                    return a1;
////                });
////                float animVal = (float) animObj.getOutput();
////                drawRow(ctx, item, cachedData.get(item).displayName.getString(), cachedData.get(item), animVal, a, x, y + offset);
////                offset += (animVal * 14);
////            }
////        }
////        ScissorStack.disable();
////    }
////
////    private void drawRow(GuiGraphics ctx, Item item, String name, CoolDownData data, float anim, int a, float x, float y) {
////        int alpha = (int) (a * anim);
////        if (alpha < 5) return;
////
////        boolean isLow = data.seconds < 10;
////        GuiItemRenderer.drawItem(item.getDefaultInstance(), x + 8, y - 2, 0.55f, alpha / 255f);
////        GuiRenderer.drawRoundedRect(ctx, x + 20, y - 1, 1f, 8f, 0, modifyAlpha(COLOR_LINE, alpha), false);
////
////        float timerW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, data.text, 6);
////        float timerX = x + drag.getWidth() - timerW - 14;
////
////        int timeColor = isLow ? COLOR_LOW : COLOR_TEXT;
////        GuiRenderer.drawRoundedRect(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, modifyAlpha(0x000000, Math.min(100, alpha)), false);
////        GuiRenderer.drawOutline(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, 0.5f, modifyAlpha(isLow ? COLOR_LOW : COLOR_BORDER, Math.min(255, alpha + 50)), false);
////
////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, name, x + 25, y - 1, 6, modifyAlpha(COLOR_TEXT, alpha), false);
////        RollingTextRenderer.draw(ctx, data.text, data.lastText, data.lastAnim, timerX, y - 1f, 6, 2.0F, modifyAlpha(timeColor, alpha));
////    }
////
////    private void updateDimensions() {
////        float maxW = 120;
////        for (Item item : activeItems) {
////            CoolDownData data = cachedData.get(item);
////            if (data != null) maxW = Math.max(maxW, MsdfTextRenderer.width(MsdfTextRenderer.BOLD, data.displayName.getString(), 6) + 50);
////        }
////        drag.setWidth(maxW);
////        drag.setHeight(25 + (activeItems.isEmpty() && mc.screen instanceof ChatScreen ? 14 : activeItems.size() * 14));
////    }
////
////    private int modifyAlpha(int c, int a) { return (c & 0x00FFFFFF) | (a << 24); }
////
////    private static class CoolDownData {
////        String text = "0:05", lastText = "0:05";
////        long lastAnim = System.currentTimeMillis();
////        Component displayName = Component.literal("");
////        int seconds = 0;
////
////        void update(float progress, Component name) {
////            this.displayName = name;
////            int newSecs = (int)(progress * 10);
////            String newTime = String.format("0:%02d", newSecs);
////            if (!newTime.equals(text)) {
////                this.lastText = this.text;
////                this.text = newTime;
////                this.lastAnim = System.currentTimeMillis();
////            }
////            this.seconds = newSecs;
////        }
////    }
////}
////
////
//////package dev.lookstar.client.hud.elements;
//////
//////import dev.lookstar.client.event.SubscribeEvent;
//////import dev.lookstar.client.event.payload.game.ClientTickEvent;
//////import dev.lookstar.client.event.payload.render.HudRenderEvent;
//////import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
//////import dev.lookstar.client.hud.core.HudElement;
//////import dev.lookstar.client.module.api.ModuleCategory;
//////import dev.lookstar.client.module.api.ModuleMetadata;
//////import dev.lookstar.client.render.GuiItemRenderer;
//////import dev.lookstar.client.render.GuiRenderer;
//////import dev.lookstar.client.render.font.MsdfTextRenderer;
//////import dev.lookstar.client.render.scissor.ScissorStack;
//////import dev.lookstar.client.util.animation.Animation;
//////import dev.lookstar.client.util.animation.Easing;
//////import net.minecraft.client.gui.GuiGraphics;
//////import net.minecraft.client.gui.screens.ChatScreen;
//////import net.minecraft.network.chat.Component;
//////import net.minecraft.world.item.Item;
//////import net.minecraft.world.item.ItemCooldowns;
//////import net.minecraft.world.item.ItemStack;
//////import net.minecraft.world.item.Items;
//////
//////import java.awt.*;
//////import java.util.*;
//////
//////@ModuleMetadata(name = "Cooldown", description = "Активные кулдауны в стиле Figma", category = ModuleCategory.HUD)
//////public class CooldownElement extends HudElement {
//////
//////    private static final int COLOR_BG     = new Color(19, 17, 31, 255).getRGB();
//////    private static final int COLOR_BORDER = new Color(30, 30, 30, 255).getRGB();
//////    private static final int COLOR_LINE   = new Color(42, 37, 70, 255).getRGB();
//////    private static final int COLOR_ICON   = new Color(132, 123, 217, 255).getRGB();
//////    private static final int COLOR_TEXT   = -1; // 0xFFFFFFFF
//////    private static final int COLOR_LOW    = new Color(255, 80, 80, 255).getRGB();
//////
//////    private static final Item[] EXAMPLES = {Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.MACE};
//////    private final Map<Item, Animation> itemAnimations = new LinkedHashMap<>();
//////    private final Map<Item, CoolDownData> cachedData = new LinkedHashMap<>();
//////    private final Set<Item> activeItems = new HashSet<>();
//////    private final Animation moduleFade = new Animation(350, Easing.CUBIC_IN_OUT);
//////    private int exampleIndex = 0;
//////    private long lastExampleChange = 0;
//////
//////    public CooldownElement() { super(10, 40, 120, 25); }
//////
//////    @SubscribeEvent
//////    public void onTick(ClientTickEvent event) {
//////        if (mc.player == null) { moduleFade.reverse(); return; }
//////
//////        ItemCooldowns manager = mc.player.getCooldowns();
//////        activeItems.clear();
//////
//////        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) processItem(mc.player.getInventory().getItem(i), manager);
//////        processItem(mc.player.getOffhandItem(), manager);
//////
//////        if (!activeItems.isEmpty() || mc.screen instanceof ChatScreen) moduleFade.start(); else moduleFade.reverse();
//////
//////        if (activeItems.isEmpty() && mc.screen instanceof ChatScreen) {
//////            if (System.currentTimeMillis() - lastExampleChange >= 1500) {
//////                exampleIndex = (exampleIndex + 1) % EXAMPLES.length;
//////                lastExampleChange = System.currentTimeMillis();
//////            }
//////        }
//////        updateDimensions();
//////    }
//////
//////    private void processItem(ItemStack stack, ItemCooldowns manager) {
//////        if (!stack.isEmpty() && manager.isOnCooldown(stack)) {
//////            Item item = stack.getItem();
//////            activeItems.add(item);
//////            cachedData.computeIfAbsent(item, k -> new CoolDownData()).update(manager.getCooldownPercent(item.getDefaultInstance(), 0), stack.getHoverName());
//////        }
//////    }
//////
//////    @SubscribeEvent
//////    public void onRender2D(HudRenderEvent event) {
//////        float alpha = (float) moduleFade.getOutput();
//////        if (alpha <= 0.001f) return;
//////
//////        GuiGraphics ctx = event.getContext();
//////        updateDrag(ctx);
//////        float x = drag.getX(), y = drag.getY(), w = drag.getWidth(), h = drag.getHeight();
//////        int a = (int) (255 * alpha);
//////
//////        // 1. Отрисовка подложки
//////        GuiRenderer.drawRoundedRect(ctx, x, y, w, h, 7, modifyAlpha(COLOR_BG, a), false);
//////        GuiRenderer.drawOutline(ctx, x, y, w, h, 7, 0.5f, modifyAlpha(COLOR_BORDER, a), false);
//////
//////        // --- РЕНДЕРИМ ОГЛАВЛЕНИЕ ВНЕ SCISSOR ---
//////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, "f", x + 7, y + 6, 10, modifyAlpha(COLOR_ICON, a), false);
//////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, "Cooldowns", x + 22, y + 7, 7, modifyAlpha(COLOR_TEXT, a), false);
//////        GuiRenderer.drawRoundedRect(ctx, x + 1, y + 20, w - 2, 1f, 0, modifyAlpha(COLOR_LINE, a), false);
//////
//////        // 2. Включаем обрезку ТОЛЬКО для списка предметов
//////        ScissorStack.enable(x, y + 21, w, h - 21, (float) mc.getWindow().getGuiScale());
//////
//////        float offset = 25;
//////        if (activeItems.isEmpty() && mc.screen instanceof ChatScreen) {
//////            drawRow(ctx, EXAMPLES[exampleIndex], "Example", new CoolDownData(), 1.0f, a, x, y + offset);
//////        } else {
//////            for (Item item : activeItems) {
//////                Animation animObj = itemAnimations.computeIfAbsent(item, k -> {
//////                    Animation a1 = new Animation(250, Easing.CUBIC_IN_OUT);
//////                    a1.start();
//////                    return a1;
//////                });
//////                float animVal = (float) animObj.getOutput();
//////                drawRow(ctx, item, cachedData.get(item).displayName.getString(), cachedData.get(item), animVal, a, x, y + offset);
//////                offset += (animVal * 14);
//////            }
//////        }
//////        ScissorStack.disable();
//////    }
//////
//////    private void drawRow(GuiGraphics ctx, Item item, String name, CoolDownData data, float anim, int a, float x, float y) {
//////        int alpha = (int) (a * anim);
//////        if (alpha < 5) return; // Не рендерим, если почти прозрачно
//////
//////        boolean isLow = data.seconds < 10;
//////
//////        // Рисуем иконку
//////        GuiItemRenderer.drawItem(item.getDefaultInstance(), x + 8, y - 2, 0.55f, alpha / 255f);
//////
//////        // Линия-разделитель
//////        GuiRenderer.drawRoundedRect(ctx, x + 20, y - 1, 1f, 8f, 0, modifyAlpha(COLOR_LINE, alpha), false);
//////
//////        float timerW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, data.getTimeString(), 6);
//////        float timerX = x + drag.getWidth() - timerW - 14;
//////
//////        // Фиксируем цвет обводки, чтобы он был четким
//////        int timeColor = isLow ? COLOR_LOW : COLOR_TEXT;
//////        int outlineAlpha = Math.min(255, alpha + 50); // Делаем обводку чуть ярче, чем текст
//////
//////        // Фон таймера
//////        GuiRenderer.drawRoundedRect(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, modifyAlpha(0x000000, Math.min(100, alpha)), false);
//////
//////        // Четкая обводка (используем modifyAlpha с фиксированной или усиленной прозрачностью)
//////        GuiRenderer.drawOutline(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, 0.5f, modifyAlpha(timeColor, outlineAlpha), false);
//////
//////        // Текст
//////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, name, x + 25, y - 1, 6, modifyAlpha(COLOR_TEXT, alpha), false);
//////        RollingTextRenderer.draw(ctx, data.getTimeString(), data.lastTime, data.lastAnim, timerX, y - 1f, 6, 2.0F, modifyAlpha(timeColor, alpha));
//////    }
//////
//////    private void updateDimensions() {
//////        float maxW = 120;
//////        for (Item item : activeItems) {
//////            CoolDownData data = cachedData.get(item);
//////            if (data != null) maxW = Math.max(maxW, MsdfTextRenderer.width(MsdfTextRenderer.BOLD, data.displayName.getString(), 6) + 50);
//////        }
//////        drag.setWidth(maxW);
//////        drag.setHeight(25 + (activeItems.isEmpty() && mc.screen instanceof ChatScreen ? 14 : activeItems.size() * 14));
//////    }
//////
//////    private int modifyAlpha(int c, int a) { return (c & 0x00FFFFFF) | (a << 24); }
//////
//////    private static class CoolDownData {
//////        int seconds = 0;
//////        String lastTime = "0:00";
//////        long lastAnim = System.currentTimeMillis();
//////        Component displayName = Component.literal("");
//////
//////        void update(float progress, Component name) {
//////            this.displayName = name;
//////            int newSecs = (int)(progress * 10);
//////            String newTime = String.format("0:%02d", newSecs);
//////            if (!newTime.equals(lastTime)) {
//////                this.lastTime = newTime;
//////                this.lastAnim = System.currentTimeMillis();
//////            }
//////            this.seconds = newSecs;
//////        }
//////        String getTimeString() { return String.format("0:%02d", seconds); }
//////    }
//////}
//////
////////package dev.lookstar.client.hud.elements;
////////
////////import dev.lookstar.client.event.SubscribeEvent;
////////import dev.lookstar.client.event.payload.game.ClientTickEvent;
////////import dev.lookstar.client.event.payload.render.HudRenderEvent;
////////import dev.lookstar.client.gui.clickgui.ClickGuiStyle;
////////import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
////////import dev.lookstar.client.hud.core.HudElement;
////////import dev.lookstar.client.module.api.ModuleCategory;
////////import dev.lookstar.client.module.api.ModuleMetadata;
////////import dev.lookstar.client.render.GuiItemRenderer;
////////import dev.lookstar.client.render.GuiRenderer;
////////import dev.lookstar.client.render.font.MsdfTextRenderer;
////////import dev.lookstar.client.render.scissor.ScissorStack;
////////import dev.lookstar.client.util.animation.Animation;
////////import dev.lookstar.client.util.animation.Easing;
////////import net.minecraft.client.gui.GuiGraphics;
////////import net.minecraft.client.gui.screens.ChatScreen;
////////import net.minecraft.network.chat.Component;
////////import net.minecraft.world.item.Item;
////////import net.minecraft.world.item.ItemCooldowns;
////////import net.minecraft.world.item.ItemStack;
////////import net.minecraft.world.item.Items;
////////
////////import java.awt.*;
////////import java.util.*;
////////import java.util.List;
////////
////////@ModuleMetadata(name = "Cooldown", description = "Активные кулдауны в стиле Figma", category = ModuleCategory.HUD)
////////public class CooldownElement extends HudElement {
////////
////////    // Цветовые константы
////////    private static final int COLOR_BG     = new Color(19, 17, 31, 255).getRGB();
////////    private static final int COLOR_BORDER = new Color(30, 30, 30, 255).getRGB();
////////    private static final int COLOR_LINE   = new Color(42, 37, 70, 255).getRGB();
////////    private static final int COLOR_ICON   = new Color(132, 123, 217, 255).getRGB();
////////    private static final int COLOR_TEXT   = 0xFFFFFFFF;
////////    private static final int COLOR_LOW    = new Color(255, 80, 80, 255).getRGB();
////////
////////    private static final Item[] EXAMPLES = {Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.MACE};
////////    private final Map<Item, Animation> itemAnimations = new LinkedHashMap<>();
////////    private final Map<Item, CoolDownData> cachedData = new LinkedHashMap<>();
////////    private final Set<Item> activeItems = new HashSet<>();
////////    private final Animation moduleFade = new Animation(350, Easing.CUBIC_IN_OUT);
////////    private int exampleIndex = 0;
////////    private long lastExampleChange = 0;
////////
////////    public CooldownElement() { super(10, 40, 120, 25); }
////////
////////    @SubscribeEvent
////////    public void onTick(ClientTickEvent event) {
////////        if (mc.player == null) { moduleFade.reverse(); return; }
////////
////////        ItemCooldowns manager = mc.player.getCooldowns();
////////        activeItems.clear();
////////
////////        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) processItem(mc.player.getInventory().getItem(i), manager);
////////        processItem(mc.player.getOffhandItem(), manager);
////////
////////        if (!activeItems.isEmpty() || mc.screen instanceof ChatScreen) moduleFade.start(); else moduleFade.reverse();
////////
////////        if (activeItems.isEmpty() && mc.screen instanceof ChatScreen) {
////////            if (System.currentTimeMillis() - lastExampleChange >= 1500) {
////////                exampleIndex = (exampleIndex + 1) % EXAMPLES.length;
////////                lastExampleChange = System.currentTimeMillis();
////////            }
////////        }
////////        updateDimensions();
////////    }
////////
////////    private void processItem(ItemStack stack, ItemCooldowns manager) {
////////        if (!stack.isEmpty() && manager.isOnCooldown(stack)) {
////////            Item item = stack.getItem();
////////            activeItems.add(item);
////////
////////            float progress = manager.getCooldownPercent(item.getDefaultInstance(), 0);
////////            CoolDownData data = cachedData.computeIfAbsent(item, k -> new CoolDownData());
////////
////////            data.update(progress, stack.getHoverName());
////////        }
////////    }
////////
////////    @SubscribeEvent
////////    public void onRender2D(HudRenderEvent event) {
////////        float alpha = (float) moduleFade.getOutput();
////////        if (alpha <= 0.001f) return;
////////
////////        GuiGraphics ctx = event.getContext();
////////        updateDrag(ctx);
////////        float x = drag.getX(), y = drag.getY();
////////        float w = drag.getWidth(), h = drag.getHeight();
////////        int a = (int) (255 * alpha);
////////
////////        // 1. Отрисовка фона
////////        GuiRenderer.drawRoundedRect(ctx, x, y, w, h, 7, modifyAlpha(COLOR_BG, a), false);
////////        GuiRenderer.drawOutline(ctx, x, y, w, h, 7, 0.5f, modifyAlpha(COLOR_BORDER, a), false);
////////
////////        // 2. Включаем обрезку, чтобы элементы не вылезали за RoundedRect
////////        ScissorStack.enable(x, y, w, h, (float) mc.getWindow().getGuiScale());
////////
////////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, "f", x + 9, y + 6, 10, modifyAlpha(COLOR_ICON, a), false);
////////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, "Cooldowns", x + 22, y + 7, 7, modifyAlpha(COLOR_TEXT, a), false);
////////        GuiRenderer.drawRoundedRect(ctx, x + 1, y + 20, w - 2, 1f, 0, modifyAlpha(COLOR_LINE, a), false);
////////
////////        float offset = 25;
////////        if (activeItems.isEmpty() && mc.screen instanceof ChatScreen) {
////////            drawRow(ctx, EXAMPLES[exampleIndex], "Example", "0:05", 1.0f, a, x, y + offset);
////////        } else {
////////            for (Item item : activeItems) {
////////                Animation animObj = itemAnimations.computeIfAbsent(item, k -> {
////////                    Animation a1 = new Animation(250, Easing.CUBIC_IN_OUT);
////////                    a1.start();
////////                    return a1;
////////                });
////////                float animVal = (float) animObj.getOutput();
////////                CoolDownData data = cachedData.get(item);
////////                drawRow(ctx, item, data.displayName.getString(), data.getTimeString(), animVal, a, x, y + offset);
////////                offset += (animVal * 14);
////////            }
////////        }
////////
////////        ScissorStack.disable(); // Обязательно выключаем
////////    }
////////
////////    private void drawRow(GuiGraphics ctx, Item item, String name, String time, float anim, int a, float x, float y) {
////////        int alpha = (int) (a * anim);
////////        boolean isLow = time.equals("0:00") || time.startsWith("0:0"); // Условная логика для красного цвета
////////
////////        GuiItemRenderer.drawItem(item.getDefaultInstance(), x + 8, y - 2, 0.55f, a);
////////        GuiRenderer.drawRoundedRect(ctx, x + 20, y - 1, 1f, 8f, 0, modifyAlpha(COLOR_LINE, a), false);
////////
////////        float timerW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, time, 6);
////////        float timerX = x + drag.getWidth() - timerW - 14;
////////        int timeColor = isLow ? modifyAlpha(COLOR_LOW, a) : modifyAlpha(COLOR_TEXT, a);
////////
////////        GuiRenderer.drawRoundedRect(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, modifyAlpha(0x000000, 100), false);
////////        GuiRenderer.drawOutline(ctx, timerX - 3, y - 2, timerW + 6, 10, 3, 0.5f, timeColor, false);
////////
////////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, name, x + 25, y - 1, 6, modifyAlpha(COLOR_TEXT, a), false);
////////        RollingTextRenderer.draw(ctx, time, time, 0, timerX, y - 1f, 6, 2.0F, timeColor);
////////    }
////////
////////    private void updateDimensions() {
////////        float maxW = 120; // Минимальная ширина
////////        // Вычисляем ширину на основе самого длинного имени
////////        for (Item item : activeItems) {
////////            CoolDownData data = cachedData.get(item);
////////            if (data != null) {
////////                float nameW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, data.displayName.getString(), 6);
////////                maxW = Math.max(maxW, nameW + 50); // Отступы + иконка + время
////////            }
////////        }
////////        drag.setWidth(maxW);
////////        drag.setHeight(25 + (activeItems.isEmpty() && mc.screen instanceof ChatScreen ? 14 : activeItems.size() * 14));
////////    }    private int modifyAlpha(int c, int a) { return (c & 0x00FFFFFF) | (a << 24); }
////////
////////    private static class CoolDownData {
////////        int seconds = 0;
////////        Component displayName = Component.literal("");
////////        void update(float progress, Component name) {
////////            this.displayName = name;
////////            this.seconds = (int)(progress * 10);
////////        }
////////        String getTimeString() { return String.format("0:%02d", seconds); }
////////    }
////////}
////////
//////////package dev.lookstar.client.hud.elements;
//////////
//////////import dev.lookstar.client.event.SubscribeEvent;
//////////import dev.lookstar.client.event.payload.game.ClientTickEvent;
//////////import dev.lookstar.client.event.payload.render.HudRenderEvent;
//////////import dev.lookstar.client.gui.clickgui.ClickGuiStyle;
//////////import dev.lookstar.client.hud.core.HudElement;
//////////import dev.lookstar.client.module.api.ModuleCategory;
//////////import dev.lookstar.client.module.api.ModuleMetadata;
//////////import dev.lookstar.client.render.GuiItemRenderer;
//////////import dev.lookstar.client.render.GuiRenderer;
//////////import dev.lookstar.client.render.font.MsdfTextRenderer;
//////////import dev.lookstar.client.render.scissor.ScissorStack;
//////////import dev.lookstar.client.util.animation.Animation;
//////////import dev.lookstar.client.util.animation.Easing;
//////////import net.minecraft.client.gui.GuiGraphics;
//////////import net.minecraft.client.gui.screens.ChatScreen;
//////////import net.minecraft.network.chat.Component;
//////////import net.minecraft.world.item.Item;
//////////import net.minecraft.world.item.ItemCooldowns;
//////////import net.minecraft.world.item.ItemStack;
//////////import net.minecraft.world.item.Items;
//////////
//////////import java.util.*;
//////////
//////////@ModuleMetadata(name = "Cooldown", description = "Показывает активные кулдауны предметов отдельным HUD-списком", category = ModuleCategory.HUD)
//////////public class CooldownElement extends HudElement {
//////////
//////////    private static final Item[] EXAMPLES = {Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.MACE};
//////////    private final Map<Item, Animation> itemAnimations = new LinkedHashMap<>();
//////////    private final Map<Item, CoolDownData> cachedData = new LinkedHashMap<>();
//////////    private final Set<Item> activeItems = new HashSet<>();
//////////    private final Animation moduleFade = new Animation(300, Easing.CUBIC_IN_OUT);
//////////    private int exampleIndex = 0;
//////////    private long lastExampleChange = 0;
//////////
//////////    public CooldownElement() {
//////////        super(10, 40, 100, 23);
//////////    }
//////////
//////////    @SubscribeEvent
//////////    public void onTick(ClientTickEvent event) {
//////////        if (mc.player == null) {
//////////            moduleFade.reverse();
//////////            return;
//////////        }
//////////
//////////        ItemCooldowns manager = mc.player.getCooldowns();
//////////        activeItems.clear();
//////////
//////////
//////////        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
//////////            processItem(mc.player.getInventory().getItem(i), manager);
//////////        }
//////////        processItem(mc.player.getOffhandItem(), manager);
//////////
//////////
//////////        for (Item item : activeItems) {
//////////            if (!itemAnimations.containsKey(item)) {
//////////                Animation anim = new Animation(250, Easing.CUBIC_IN_OUT);
//////////                anim.start();
//////////                itemAnimations.put(item, anim);
//////////            }
//////////        }
//////////
//////////        if (!activeItems.isEmpty() || mc.screen instanceof ChatScreen) {
//////////            moduleFade.start();
//////////        } else {
//////////            moduleFade.reverse();
//////////        }
//////////
//////////        if (activeItems.isEmpty() && mc.screen instanceof ChatScreen) {
//////////            if (System.currentTimeMillis() - lastExampleChange >= 1500) {
//////////                exampleIndex = (exampleIndex + 1) % EXAMPLES.length;
//////////                lastExampleChange = System.currentTimeMillis();
//////////            }
//////////        }
//////////
//////////        updateDimensions();
//////////    }
//////////
//////////    private void processItem(ItemStack stack, ItemCooldowns manager) {
//////////        if (!stack.isEmpty() && manager.isOnCooldown(stack)) {
//////////            Item item = stack.getItem();
//////////            activeItems.add(item);
//////////
//////////            float progress = manager.getCooldownPercent(item.getDefaultInstance(), 0);
//////////            CoolDownData data = cachedData.computeIfAbsent(item, k -> new CoolDownData());
//////////
//////////            data.update(progress, stack.getHoverName());
//////////        }
//////////    }
//////////
//////////    @SubscribeEvent
//////////    public void onRender2D(HudRenderEvent event) {
//////////        float alpha = (float) moduleFade.getOutput();
//////////        if (alpha <= 0.001f) return;
//////////
//////////        GuiGraphics context = event.getContext();
//////////        updateDrag(context);
//////////
//////////        float x = drag.getX();
//////////        float y = drag.getY();
//////////        float w = drag.getWidth();
//////////        float h = drag.getHeight();
//////////        int a = (int) (255 * alpha);
//////////
//////////        int[] grad = {
//////////                modifyAlpha(ClickGuiStyle.HUD_GRAD_TOP, a),
//////////                modifyAlpha(ClickGuiStyle.HUD_GRAD_BOT, a),
//////////                modifyAlpha(ClickGuiStyle.HUD_GRAD_TOP, a),
//////////                modifyAlpha(ClickGuiStyle.HUD_GRAD_BOT, a)
//////////        };
//////////        int outline = modifyAlpha(ClickGuiStyle.COLOR_OUTLINE, a);
//////////        int textColor = modifyAlpha(ClickGuiStyle.TEXT_COLOR, a);
//////////        int textDim = modifyAlpha(ClickGuiStyle.TEXT_DIM, a);
//////////
//////////        GuiRenderer.drawRoundedRect(context, x, y, w, h, 5, false, grad);
//////////        GuiRenderer.drawOutline(context, x, y, w, h, 5, 0.5f, outline, false);
//////////
//////////        ScissorStack.enable(x, y, w, h, 2);
//////////
//////////        MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, getName(), x + 8, y + 7, 7, textColor, false);
//////////        MsdfTextRenderer.text(context, MsdfTextRenderer.HUDICONS, "W", x + w - 16, y + 7, 8, textDim, false);
//////////
//////////        float offset = 23;
//////////
//////////        if (activeItems.isEmpty() && mc.screen instanceof ChatScreen) {
//////////            drawRow(context, EXAMPLES[exampleIndex], "Example", "0:05", 1.0f, a, x, y + offset, w, textColor);
//////////        } else {
//////////            List<Item> toRemove = new ArrayList<>();
//////////            for (Map.Entry<Item, Animation> entry : itemAnimations.entrySet()) {
//////////                Item item = entry.getKey();
//////////                Animation anim = entry.getValue();
//////////
//////////                if (!activeItems.contains(item)) anim.reverse();
//////////
//////////                float animVal = (float) anim.getOutput();
//////////                if (animVal <= 0 && anim.isReversed()) {
//////////                    toRemove.add(item);
//////////                    continue;
//////////                }
//////////
//////////                CoolDownData data = cachedData.get(item);
//////////                String time = data != null ? data.getTimeString() : "0:00";
//////////
//////////                String name = data != null ? data.displayName.getString() : item.getDescriptionId();
//////////
//////////                drawRow(context, item, name, time, animVal, a, x, y + offset, w, textColor);
//////////                offset += (animVal * 12);
//////////            }
//////////            toRemove.forEach(itemAnimations::remove);
//////////        }
//////////
//////////        ScissorStack.disable();
//////////    }
//////////
//////////    private void drawRow(GuiGraphics context, Item item, String name, String time, float anim, int parentAlpha, float x, float y, float w, int textColor) {
//////////        if (anim <= 0.01f) return;
//////////
//////////        int alpha = (int) (parentAlpha * anim);
//////////        float timerW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, time, 6);
//////////        float timerX = x + w - timerW - 12;
//////////
//////////        int accent = modifyAlpha(ClickGuiStyle.HUD_COLOR_1, (int) (60 * (alpha / 255f)));
//////////        GuiRenderer.drawRoundedRect(context, timerX, y - 2, timerW + 5, 10, 3, accent, false);
//////////
//////////        GuiItemRenderer.drawItem(item.getDefaultInstance(), x + 8, y - 2, 0.55f, anim);
//////////
//////////        MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, name, x + 21, y - 1, 6, modifyAlpha(textColor, alpha), false);
//////////        MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, time, timerX + 2.5f, y - 0.5f, 6, modifyAlpha(textColor, alpha), false);
//////////    }
//////////
//////////    private void updateDimensions() {
//////////        float maxW = 95;
//////////        float totalH = 23;
//////////
//////////        if (activeItems.isEmpty() && mc.screen instanceof ChatScreen) {
//////////            totalH += 12;
//////////        } else {
//////////            for (Map.Entry<Item, Animation> entry : itemAnimations.entrySet()) {
//////////                float animVal = (float) entry.getValue().getOutput();
//////////                if (animVal <= 0) continue;
//////////
//////////                CoolDownData data = cachedData.get(entry.getKey());
//////////                String name = data != null ? data.displayName.getString() : "";
//////////
//////////                float nameW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, name, 6);
//////////                maxW = Math.max(maxW, nameW + 60);
//////////                totalH += (animVal * 12);
//////////            }
//////////        }
//////////
//////////        drag.setWidth(maxW);
//////////        drag.setHeight(totalH);
//////////    }
//////////
//////////    private int modifyAlpha(int color, int alpha) {
//////////        return (color & 0x00FFFFFF) | (alpha << 24);
//////////    }
//////////
//////////    private static class CoolDownData {
//////////        int seconds = 0;
//////////        long nextTick = 0;
//////////        float lastProgress = 1.1f;
//////////        Component displayName = Component.empty();
//////////
//////////        void update(float progress, Component name) {
//////////            this.displayName = name;
//////////
//////////            if (progress > 0 && progress < lastProgress) {
//////////                if (seconds <= 0 || progress > 0.95f) {
//////////                    seconds = (int) Math.ceil(progress / (lastProgress - progress) * 0.05f);
//////////                    if (seconds > 1000) seconds = 0;
//////////                }
//////////            }
//////////
//////////            if (System.currentTimeMillis() >= nextTick) {
//////////                if (seconds > 0) seconds--;
//////////                nextTick = System.currentTimeMillis() + 1000;
//////////            }
//////////            lastProgress = progress;
//////////        }
//////////
//////////        String getTimeString() {
//////////            return String.format("%d:%02d", seconds / 60, seconds % 60);
//////////        }
//////////    }
//////////}
