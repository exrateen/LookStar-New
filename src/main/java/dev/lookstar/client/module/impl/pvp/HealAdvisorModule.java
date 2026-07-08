package dev.lookstar.client.module.impl.pvp;

import com.google.common.collect.Streams;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

import java.awt.*;

@ModuleMetadata(name = "HealAdvisor", description = "Подсказывает лучший предмет лечения в хотбаре", category = ModuleCategory.PVP)
public class HealAdvisorModule extends ClientModule {

    private static final int HIGHLIGHT_COLOR = new Color(85, 255, 85).getRGB();
    private final BooleanSetting pvpOnly = new BooleanSetting("Только в пвп", false);
    private final BooleanSetting enchantedApple = new BooleanSetting("Чарки", true);
    private final NumberSetting enchantedAppleThreshold = new NumberSetting("ХП для чарки", 1.0, 12.0, 20.0);
    private final BooleanSetting goldenApple = new BooleanSetting("Гэплы", true);
    private final NumberSetting goldenAppleThreshold = new NumberSetting("ХП для гэпла", 1.0, 14.0, 20.0);
    private final BooleanSetting healingPotion = new BooleanSetting("Хилки", true);
    private final NumberSetting healingPotionThreshold = new NumberSetting("ХП для хилки", 1.0, 10.0, 20.0);
    private final BooleanSetting goldenCarrot = new BooleanSetting("Морковь", true);
    private final NumberSetting goldenCarrotHunger = new NumberSetting("Порог голода", 0.0, 18.0, 20.0);

    public HealAdvisorModule() {
        addSettings(pvpOnly, enchantedApple, enchantedAppleThreshold, goldenApple, goldenAppleThreshold,
                healingPotion, healingPotionThreshold, goldenCarrot, goldenCarrotHunger);
    }

    @SubscribeEvent
    public void onRender2D(HudRenderEvent event) {
        Player player = mc.player;

        if (player == null || !this.isState()) return;
        if (this.pvpOnly.isEnabled() && !isPvpActive()) return;

        SuggestionType suggestion = getSuggestion(player);
        if (suggestion == null) return;

        int midX = event.getContext().guiWidth() / 2;
        int y = event.getContext().guiHeight() - 16 - 3;

        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;

            boolean matches = (suggestion == SuggestionType.HEALING_POTION) ? isHealingPotion(stack) : suggestion.matches(stack);

            if (matches && canUseNow(player, stack)) {
                int x = midX - 90 + i * 20 + 2;

                renderHighlight(event.getContext(), x, y);
            }
        }
    }

    private void renderHighlight(GuiGraphics graphics, int x, int y) {
        float alpha = getBlinkAlpha();
        int color = withAlpha(alpha);
        graphics.fill(x, y, x + 16, y + 16, color);
    }

    private SuggestionType getSuggestion(Player player) {
        double health = player.getHealth();
        double hunger = player.getFoodData().getFoodLevel();

        if (enchantedApple.isEnabled() && health <= enchantedAppleThreshold.getValue() && hasItemInHotbar(player, Items.ENCHANTED_GOLDEN_APPLE)) {
            return SuggestionType.ENCHANTED_APPLE;
        }
        if (goldenApple.isEnabled() && health <= goldenAppleThreshold.getValue() && hasItemInHotbar(player, Items.GOLDEN_APPLE)) {
            return SuggestionType.GOLDEN_APPLE;
        }
        if (healingPotion.isEnabled() && health <= healingPotionThreshold.getValue() && hasHealingPotionInHotbar(player)) {
            return SuggestionType.HEALING_POTION;
        }
        if (goldenCarrot.isEnabled() && hunger <= goldenCarrotHunger.getValue() && hasItemInHotbar(player, Items.GOLDEN_CARROT)) {
            return SuggestionType.GOLDEN_CARROT;
        }

        return null;
    }

    private boolean hasItemInHotbar(Player player, net.minecraft.world.item.Item item) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.is(item) && canUseNow(player, stack)) return true;
        }
        return false;
    }

    private boolean hasHealingPotionInHotbar(Player player) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (isHealingPotion(stack) && canUseNow(player, stack)) return true;
        }
        return false;
    }

    private boolean isHealingPotion(ItemStack stack) {
        if (!stack.is(Items.POTION) && !stack.is(Items.SPLASH_POTION) && !stack.is(Items.LINGERING_POTION))
            return false;

        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null) return false;

        return Streams.stream(contents.getAllEffects())
                .anyMatch(e -> e.getEffect().equals(MobEffects.INSTANT_HEALTH));
    }

    private boolean canUseNow(Player player, ItemStack stack) {

        return !player.getCooldowns().isOnCooldown(stack);
    }

    private float getBlinkAlpha() {
        long time = System.currentTimeMillis();
        float pulse = 0.5f + 0.5f * Mth.sin((time % 1000L) / 1000.0f * (float) Math.PI * 2.0f);
        return 0.2f + 0.4f * pulse;
    }

    private int withAlpha(float alpha) {
        int a = Math.round(255.0f * Mth.clamp(alpha, 0.0f, 1.0f));
        return (a << 24) | (HealAdvisorModule.HIGHLIGHT_COLOR & 0x00FFFFFF);
    }

    private boolean isPvpActive() {

        return true;
    }

    private enum SuggestionType {
        ENCHANTED_APPLE, GOLDEN_APPLE, HEALING_POTION, GOLDEN_CARROT;

        boolean matches(ItemStack stack) {
            return switch (this) {
                case ENCHANTED_APPLE -> stack.is(Items.ENCHANTED_GOLDEN_APPLE);
                case GOLDEN_APPLE -> stack.is(Items.GOLDEN_APPLE);
                case GOLDEN_CARROT -> stack.is(Items.GOLDEN_CARROT);
                default -> false;
            };
        }
    }
}


//package dev.lookstar.client.module.impl.pvp;
//
//import com.google.common.collect.Streams;
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.render.HudRenderEvent;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.BooleanSetting;
//import dev.lookstar.client.module.setting.impl.NumberSetting;
//import net.minecraft.client.gui.GuiGraphics;
//import net.minecraft.core.component.DataComponents;
//import net.minecraft.util.Mth;
//import net.minecraft.world.effect.MobEffects;
//import net.minecraft.world.entity.player.Player;
//import net.minecraft.world.item.ItemStack;
//import net.minecraft.world.item.Items;
//import net.minecraft.world.item.alchemy.PotionContents;
//
//import java.awt.*;
//
//@ModuleMetadata(name = "HealAdvisor", description = "Подсказывает лучший предмет лечения в хотбаре", category = ModuleCategory.PVP)
//public class HealAdvisorModule extends ClientModule {
//
//    private static final int HIGHLIGHT_COLOR = new Color(85, 255, 85).getRGB();
//    private final BooleanSetting pvpOnly = new BooleanSetting("Только в пвп", false);
//    private final BooleanSetting enchantedApple = new BooleanSetting("Чарки", true);
//    private final NumberSetting enchantedAppleThreshold = new NumberSetting("ХП для чарки", 1.0, 12.0, 20.0);
//    private final BooleanSetting goldenApple = new BooleanSetting("Гэплы", true);
//    private final NumberSetting goldenAppleThreshold = new NumberSetting("ХП для гэпла", 1.0, 14.0, 20.0);
//    private final BooleanSetting healingPotion = new BooleanSetting("Хилки", true);
//    private final NumberSetting healingPotionThreshold = new NumberSetting("ХП для хилки", 1.0, 10.0, 20.0);
//    private final BooleanSetting goldenCarrot =new BooleanSetting("Морковь", true);
//    private final NumberSetting goldenCarrotHunger = new NumberSetting("Порог голода", 0.0, 18.0, 20.0);
//
//    public HealAdvisorModule() {
//        addSettings(pvpOnly, enchantedApple, enchantedAppleThreshold, goldenApple, goldenAppleThreshold,
//                healingPotion, healingPotionThreshold, goldenCarrot, goldenCarrotHunger);
//    }
//
//    @SubscribeEvent
//    public void onRender2D(HudRenderEvent event) {
//        Player player = mc.player;
//
//        if (player == null || !this.isState()) return;
//        if (this.pvpOnly.isEnabled() && !isPvpActive()) return;
//
//        SuggestionType suggestion = getSuggestion(player);
//        if (suggestion == null) return;
//
//        // Берем размеры напрямую из контекста GuiGraphics (это надежнее и точнее)
//        int midX = event.getContext().guiWidth() / 2;
//        int y = event.getContext().guiHeight() - 16 - 3; // Точнейшая ванильная координата Y для слота (высота 19)
//
//        for (int i = 0; i < 9; i++) {
//            ItemStack stack = player.getInventory().getItem(i);
//            if (stack.isEmpty()) continue;
//
//            boolean matches = (suggestion == SuggestionType.HEALING_POTION) ? isHealingPotion(stack) : suggestion.matches(stack);
//
//            if (matches && canUseNow(player, stack)) {
//                int x = midX - 90 + i * 20 + 2;
//
//                renderHighlight(event.getContext(), x, y);
//            }
//        }
//    }
//
//    private void renderHighlight(GuiGraphics graphics, int x, int y) {
//        float alpha = getBlinkAlpha();
//        int color = withAlpha(HIGHLIGHT_COLOR, alpha);
//        graphics.fill(x, y, x + 16, y + 16, color);
//    }
//
//    private SuggestionType getSuggestion(Player player) {
//        double health = player.getHealth();
//        double hunger = player.getFoodData().getFoodLevel();
//
//        if (enchantedApple.isEnabled() && health <= enchantedAppleThreshold.getValue() && hasItemInHotbar(player, Items.ENCHANTED_GOLDEN_APPLE)) {
//            return SuggestionType.ENCHANTED_APPLE;
//        }
//        if (goldenApple.isEnabled() && health <= goldenAppleThreshold.getValue() && hasItemInHotbar(player, Items.GOLDEN_APPLE)) {
//            return SuggestionType.GOLDEN_APPLE;
//        }
//        if (healingPotion.isEnabled() && health <= healingPotionThreshold.getValue() && hasHealingPotionInHotbar(player)) {
//            return SuggestionType.HEALING_POTION;
//        }
//        if (goldenCarrot.isEnabled() && hunger <= goldenCarrotHunger.getValue() && hasItemInHotbar(player, Items.GOLDEN_CARROT)) {
//            return SuggestionType.GOLDEN_CARROT;
//        }
//
//        return null;
//    }
//
//    private boolean hasItemInHotbar(Player player, net.minecraft.world.item.Item item) {
//        for (int i = 0; i < 9; i++) {
//            ItemStack stack = player.getInventory().getItem(i);
//            if (!stack.isEmpty() && stack.is(item) && canUseNow(player, stack)) return true;
//        }
//        return false;
//    }
//
//    private boolean hasHealingPotionInHotbar(Player player) {
//        for (int i = 0; i < 9; i++) {
//            ItemStack stack = player.getInventory().getItem(i);
//            if (isHealingPotion(stack) && canUseNow(player, stack)) return true;
//        }
//        return false;
//    }
//
//    private boolean isHealingPotion(ItemStack stack) {
//        if (!stack.is(Items.POTION) && !stack.is(Items.SPLASH_POTION) && !stack.is(Items.LINGERING_POTION))
//            return false;
//
//        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
//        if (contents == null) return false;
//
//        return Streams.stream(contents.getAllEffects())
//                .anyMatch(e -> e.getEffect().equals(MobEffects.INSTANT_HEALTH));
//    }
//
//    private boolean canUseNow(Player player, ItemStack stack) {
//
//        return !player.getCooldowns().isOnCooldown(stack);
//    }
//
//    private float getBlinkAlpha() {
//        long time = System.currentTimeMillis();
//        float pulse = 0.5f + 0.5f * Mth.sin((time % 1000L) / 1000.0f * (float) Math.PI * 2.0f);
//        return 0.2f + 0.4f * pulse;
//    }
//
//    private int withAlpha(int color, float alpha) {
//        int a = Math.round(255.0f * Mth.clamp(alpha, 0.0f, 1.0f));
//        return (a << 24) | (color & 0x00FFFFFF);
//    }
//
//    private boolean isPvpActive() {
//
//        return true;
//    }
//
//    private enum SuggestionType {
//        ENCHANTED_APPLE, GOLDEN_APPLE, HEALING_POTION, GOLDEN_CARROT;
//
//        boolean matches(ItemStack stack) {
//            return switch (this) {
//                case ENCHANTED_APPLE -> stack.is(Items.ENCHANTED_GOLDEN_APPLE);
//                case GOLDEN_APPLE -> stack.is(Items.GOLDEN_APPLE);
//                case GOLDEN_CARROT -> stack.is(Items.GOLDEN_CARROT);
//                default -> false;
//            };
//        }
//    }
//}
