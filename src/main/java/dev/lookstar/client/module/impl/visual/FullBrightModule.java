package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.event.payload.render.GammaEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

@ModuleMetadata(name = "FullBright", description = "Убирает темноту и делает мир постоянно ярким", category = ModuleCategory.VISUAL)
public class FullBrightModule extends ClientModule {

    private final ModeSetting mode = new ModeSetting("Режим", "Гамма", "Гамма", "Эффект");
    private final NumberSetting brightness = new NumberSetting("Ярость", 1.0, 10.0, 10.0);

    private float animatedGamma = 1.0F;
    private String lastMode = "";

    public FullBrightModule() {
        addSettings(mode, brightness);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        lastMode = "";

        animatedGamma = mc.options.gamma().get().floatValue();

        applyCurrentMode();
        updateRenderer();
    }

    @Override
    public void onDisable() {
        removeNightVision();

        mc.options.gamma().set(1.0D);

        super.onDisable();
        updateRenderer();
    }

    @SubscribeEvent
    public void onTick(LocalPlayerTickEvent event) {
        if (!isState() || mc.player == null) {
            return;
        }

        if (!lastMode.equals(mode.getCurrentMode())) {
            if (isGammaMode()) {
                mc.options.gamma().set(1.0D);
            }

            applyCurrentMode();
            lastMode = mode.getCurrentMode();
            updateRenderer();
        }

        if (isEffectMode()) {
            if (!mc.player.hasEffect(MobEffects.NIGHT_VISION)) {
                mc.player.addEffect(
                        new MobEffectInstance(MobEffects.NIGHT_VISION, Integer.MAX_VALUE, 0, false, false));
            }
        }
    }

    @SubscribeEvent
    public void onGamma(GammaEvent event) {
        if (!isState() || isGammaMode()) {
            return;
        }

        double rawValue = brightness.getValue();
        float target = (float) (Math.round(rawValue * 10.0) / 10.0);

        mc.getDeltaTracker();
        float delta = mc.getDeltaTracker().getRealtimeDeltaTicks();

        animatedGamma += (target - animatedGamma) * 1.20F * delta;

        if (Math.abs(animatedGamma - target) < 0.01F) {
            animatedGamma = target;
        }

        event.setGammaValue(animatedGamma);
    }

    private void applyCurrentMode() {
        if (mc.player == null) {
            return;
        }

        if (isEffectMode()) {
            if (!mc.player.hasEffect(MobEffects.NIGHT_VISION)) {
                mc.player.addEffect(
                        new MobEffectInstance(MobEffects.NIGHT_VISION, Integer.MAX_VALUE, 0, false, false));
            }
        } else {
            removeNightVision();
        }
    }

    private void removeNightVision() {
        if (mc.player == null) {
            return;
        }

        if (mc.player.hasEffect(MobEffects.NIGHT_VISION)) {
            mc.player.removeEffect(MobEffects.NIGHT_VISION);
        }
    }

    private boolean isGammaMode() {
        return !mode.is("Гамма");
    }

    private boolean isEffectMode() {
        return mode.is("Эффект");
    }

    private void updateRenderer() {
        mc.levelRenderer.allChanged();
    }
}