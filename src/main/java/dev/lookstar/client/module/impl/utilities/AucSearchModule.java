package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.KeyBindSetting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

@ModuleMetadata(name = "AucSearch", description = "Быстро ищет выбранный предмет на аукционе", category = ModuleCategory.UTILITIES)
public class AucSearchModule extends ClientModule {

    private final KeyBindSetting searchBind = new KeyBindSetting("Search Key", GLFW.GLFW_KEY_H);
    private long lastSearchTime = 0L;

    public AucSearchModule() {
        addSettings(searchBind);
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent event) {
        if (!this.isState()) return;
        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;

        if (mc.player == null || mc.screen != null) return;

        if (searchBind.isPressed(mc.getWindow().handle())) {
            if (System.currentTimeMillis() - lastSearchTime < 1000L) return;

            ItemStack held = mc.player.getItemInHand(InteractionHand.MAIN_HAND);
            if (!held.isEmpty()) {
                String itemName = this.resolveSearchName(held);
                if (!itemName.isEmpty()) {
                    mc.player.connection.sendCommand("ah search " + itemName);
                    lastSearchTime = System.currentTimeMillis();
                }
            }
        }
    }

    private String resolveSearchName(ItemStack stack) {
        String name = stack.getHoverName().getString();
        String baseName = this.sanitizeItemName(name);
        String potionBuffSearch = this.resolvePotionBuffSearchName(stack, baseName);
        return potionBuffSearch.isEmpty() ? baseName : potionBuffSearch;
    }

    private String resolvePotionBuffSearchName(ItemStack stack, String sanitizedItemName) {
        if (!this.isPotionBuffSpecialCase(sanitizedItemName)) return "";

        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null) return "";

        Iterable<MobEffectInstance> effects = contents.getAllEffects();
        if (!effects.iterator().hasNext()) return "";

        MobEffectInstance firstEffect = effects.iterator().next();
        String effectDisplayName = firstEffect.getEffect().value().getDisplayName().getString();
        String sanitizedEffect = this.sanitizeItemName(effectDisplayName);

        return sanitizedEffect.isEmpty() ? "" : "зелье " + this.toPotionSearchForm(sanitizedEffect);
    }

    private boolean isPotionBuffSpecialCase(String name) {
        if (name == null || name.isEmpty()) return false;
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.contains("бутылочка воды") || (lower.contains("несозд") && lower.contains("зель"));
    }

    private String toPotionSearchForm(String effectName) {
        return switch (effectName.toLowerCase(Locale.ROOT)) {
            case "сила" -> "силы";
            case "скорость" -> "скорости";
            case "регенерация" -> "регенерации";
            case "невидимость" -> "невидимости";
            case "огнестойкость" -> "огнестойкости";
            case "прыгучесть" -> "прыгучести";
            case "сопротивление" -> "сопротивления";
            case "водное дыхание" -> "водного дыхания";
            case "ночное зрение" -> "ночного зрения";
            case "везение" -> "везения";
            case "лечение", "исцеление" -> "лечения";
            default -> effectName.toLowerCase(Locale.ROOT);
        };
    }

    private String sanitizeItemName(String raw) {
        if (raw == null) return "";
        return raw.replaceAll("(?i)§.", "")
                .replaceAll("[^\\p{L}\\s0-9]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
