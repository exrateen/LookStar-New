package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.ArmorColorEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import net.minecraft.world.item.ItemStack;

import java.awt.Color;

@ModuleMetadata(name = "ArmorDurability", description = "Красит броню по прочности: зелёный = фулл, красный = почти сломан", category = ModuleCategory.VISUAL)
public class ArmorDurabilityModule extends ClientModule {

    private final ModeSetting colorMode = new ModeSetting("Режим цвета", "Градиент", "Градиент", "Ступени");

    public ArmorDurabilityModule() {
        addSettings(colorMode);
    }

    @SubscribeEvent
    public void onArmorColor(ArmorColorEvent event) {
        if (!isState()) {
            return;
        }

        event.setColor(getColor(event.getStack()));
    }

    public int getColor(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.isDamageableItem()) {
            return 0xFFFFFFFF;
        }

        int max = stack.getMaxDamage();
        if (max <= 0) {
            return 0xFFFFFFFF;
        }

        float ratio = (float) (max - stack.getDamageValue()) / max;
        ratio = Math.max(0.0F, Math.min(1.0F, ratio));

        if (colorMode.is("Ступени")) {
            return stepColor(ratio);
        }

        return gradColor(ratio);
    }

    private int gradColor(float ratio) {
        float hue = ratio * (120.0F / 360.0F);
        return 0xFF000000 | (Color.HSBtoRGB(hue, 1.0F, 1.0F) & 0x00FFFFFF);
    }

    private int stepColor(float ratio) {
        if (ratio > 0.75F) {
            return 0xFF00FF00;
        }

        if (ratio > 0.50F) {
            return 0xFFFFFF00;
        }

        if (ratio > 0.25F) {
            return 0xFFFF8000;
        }

        return 0xFFFF0000;
    }
}

//package dev.lookstar.client.module.impl.visual;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.render.ArmorColorEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.ModeSetting;
//import net.minecraft.world.item.ItemStack;
//import java.awt.Color;
//
//@ModuleMetadata(name = "ArmorDurability", description = "Красит броню по прочности: зелёный = фулл, красный = почти сломан", category = ModuleCategory.VISUAL)
//public class ArmorDurabilityModule extends ClientModule {
//
//    public ModeSetting colorMode = new ModeSetting("Режим цвета", "Градиент", "Градиент", "Ступени");
//
//    public ArmorDurabilityModule() {
//        addSettings(colorMode);
//    }
//
//    @SubscribeEvent
//    public void onArmorColor(ArmorColorEvent event) {
//        if (!isState()) return;
//        ItemStack stack = event.getItemStack();
//        if (stack == null || stack.isEmpty() || !stack.isDamageableItem()) {
//            return;
//        }
//
//        int max = stack.getMaxDamage();
//        if (max <= 0) return;
//
//        float ratio = (float) (max - stack.getDamageValue()) / max;
//        ratio = Math.max(0f, Math.min(1f, ratio));
//
//        int color;
//        if (colorMode.is("Ступени")) {
//            color = stepColor(ratio);
//        } else {
//            color = gradColor(ratio);
//        }
//
//        event.setColor(color);
//    }
//
//    private int gradColor(float ratio) {
//        float hue = ratio * (120f / 360f);
//        return 0xFF000000 | (Color.HSBtoRGB(hue, 1f, 1f) & 0x00FFFFFF);
//    }
//
//    private int stepColor(float ratio) {
//        if (ratio > 0.75f) return 0xFF00FF00;
//        if (ratio > 0.50f) return 0xFFFFFF00;
//        if (ratio > 0.25f) return 0xFFFF8000;
//        return 0xFFFF0000;
//    }
//}
