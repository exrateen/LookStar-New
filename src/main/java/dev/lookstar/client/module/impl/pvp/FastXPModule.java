package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.service.CombatStateService;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.item.Items;

import java.util.concurrent.ThreadLocalRandom;

@ModuleMetadata(name = "FastXP", description = "Ускоряет бросание опыта, когда это безопасно", category = ModuleCategory.PVP)
public class FastXPModule extends ClientModule {

    public final NumberSetting delay = new NumberSetting("Задержка", 0.0, 0.0, 20.0);

    private int tick;
    private int next;

    public FastXPModule() {
        this.restriction = new ModuleVisibilityRule("funtime", "singleplayer", "Unknown", "thunderhack", "space-times", "skytime", "funsky", "gulpvp");
        addSettings(delay);
    }

    @Override
    public void onEnable() {
        tick = 0;
        resetDelay();
        super.onEnable();
    }

    @Override
    public void onDisable() {
        tick = 0;

        mc.options.keyUse.setDown(false);

        int safetyCounter = 0;
        while (mc.options.keyUse.consumeClick() && safetyCounter < 100) {
            safetyCounter++;
        }

        // ЖЕСТКО НЕОБХОДИМО: вызываем super, чтобы ClientModule вызвал unsubscribe у EventBus
        super.onDisable();
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent event) {
        // Проверка №1: Если модуль выключен, мгновенно прекращаем выполнение кода
        if (!this.isState()) {
            return;
        }

        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;

        if (mc.player == null || mc.level == null || mc.screen != null || mc.gameMode == null) {
            tick = 0;
            return;
        }

        if (CombatStateService.INSTANCE.isInPvp()) {
            tick = 0;
            return;
        }

        if (!mc.options.keyUse.isDown()) {
            tick = 0;
            return;
        }

        boolean inMain = mc.player.getMainHandItem().is(Items.EXPERIENCE_BOTTLE);
        boolean inOff = mc.player.getOffhandItem().is(Items.EXPERIENCE_BOTTLE);

        if (!inMain && !inOff) {
            tick = 0;
            return;
        }

        if (delay.getValue() == 0.0) {
            KeyMapping.click(mc.options.keyUse.getDefaultKey());
            KeyMapping.click(mc.options.keyUse.getDefaultKey());
            tick = 0;
            return;
        }

        if (++tick < next) return;

        tick = 0;
        resetDelay();

        KeyMapping.click(mc.options.keyUse.getDefaultKey());
    }

    private void resetDelay() {
        int base = (int) delay.getValue();
        if (base <= 0) return;

        int min = Math.max(1, (int) (base * 0.8));
        int max = Math.max(min + 1, (int) (base * 1.2));

        next = ThreadLocalRandom.current().nextInt(min, max + 1);
    }
}

//package dev.lookstar.client.module.impl.pvp;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
//import dev.lookstar.client.module.setting.impl.NumberSetting;
//import dev.lookstar.client.service.CombatStateService;
//import net.minecraft.client.KeyMapping;
//import net.minecraft.world.item.Items;
//
//import java.util.concurrent.ThreadLocalRandom;
//
//@ModuleMetadata(name = "FastXP", description = "Ускоряет бросание опыта, когда это безопасно", category = ModuleCategory.PVP)
//public class FastXPModule extends ClientModule {
//
//    public final NumberSetting delay = new NumberSetting("Задержка", 0.0, 0.0, 20.0);
//
//    private int tick;
//    private int next;
//
//    public FastXPModule() {
//        this.restriction = new ModuleVisibilityRule("funtime", "singleplayer", "Unknown", "thunderhack", "space-times", "skytime", "funsky", "gulpvp");
//        addSettings(delay);
//    }
//
//    @Override
//    public void onEnable() {
//        tick = 0;
//        resetDelay();
//        super.onEnable();
//    }
//
//    @Override
//    public void onDisable() {
//        tick = 0;
//
//        mc.options.keyUse.setDown(false);
//
//        int safetyCounter = 0;
//        while (mc.options.keyUse.consumeClick() && safetyCounter < 100) {
//            safetyCounter++;
//        }
//    }
//
//    @SubscribeEvent
//    public void onUpdate(LocalPlayerTickEvent event) {
//        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;
//
//        if (mc.player == null || mc.level == null || mc.screen != null || mc.gameMode == null) {
//            tick = 0;
//            return;
//        }
//
//        if (CombatStateService.INSTANCE.isInPvp()) {
//            tick = 0;
//            return;
//        }
//
//        if (!mc.options.keyUse.isDown()) {
//            tick = 0;
//            return;
//        }
//
//        boolean inMain = mc.player.getMainHandItem().is(Items.EXPERIENCE_BOTTLE);
//        boolean inOff = mc.player.getOffhandItem().is(Items.EXPERIENCE_BOTTLE);
//
//        if (!inMain && !inOff) {
//            tick = 0;
//            return;
//        }
//
//        if (delay.getValue() == 0.0) {
//            KeyMapping.click(mc.options.keyUse.getDefaultKey());
//            KeyMapping.click(mc.options.keyUse.getDefaultKey());
//            tick = 0;
//            return;
//        }
//
//        if (++tick < next) return;
//
//        tick = 0;
//        resetDelay();
//
//        KeyMapping.click(mc.options.keyUse.getDefaultKey());
//    }
//
//    private void resetDelay() {
//        int base = (int) delay.getValue();
//        if (base <= 0) return;
//
//        int min = Math.max(1, (int) (base * 0.8));
//        int max = Math.max(min + 1, (int) (base * 1.2));
//
//        next = ThreadLocalRandom.current().nextInt(min, max + 1);
//    }
//}