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

        animatedGamma = (float) Math.clamp(mc.options.gamma().get(), 1.0D, gammaTarget());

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
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, Integer.MAX_VALUE, 0, false, false));
            }
        }
    }

    @SubscribeEvent
    public void onGamma(GammaEvent event) {
        if (!isState() || isGammaMode()) {
            return;
        }

        float target = gammaTarget();

        float delta = Math.clamp(mc.getDeltaTracker().getRealtimeDeltaTicks(), 0.0F, 1.0F);
        float step = Math.clamp(1.20F * delta, 0.0F, 1.0F);

        animatedGamma += (target - animatedGamma) * step;
        animatedGamma = Math.clamp(animatedGamma, 1.0F, target);

        event.setGammaValue(animatedGamma);
    }

    private float gammaTarget() {
        return Math.max(1.0F, (float) (Math.round(brightness.getValue() * 10.0) / 10.0));
    }

    private void applyCurrentMode() {
        if (mc.player == null) {
            return;
        }

        if (isEffectMode()) {
            if (!mc.player.hasEffect(MobEffects.NIGHT_VISION)) {
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, Integer.MAX_VALUE, 0, false, false));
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