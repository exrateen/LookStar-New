package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.event.payload.player.PlayerAttackEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;

@ModuleMetadata(name = "ShiftTap", description = "Автоматически приседает на короткое время после удара", category = ModuleCategory.PVP)
public class ShiftTapModule extends ClientModule {

    private final NumberSetting shiftDuration = new NumberSetting("Задержка (ms)", 10.0, 50.0, 500.0);
    private final BooleanSetting onlyCrits = new BooleanSetting("Только криты", false);

    private long shiftTime = -1;

    public ShiftTapModule() {
        this.restriction = new ModuleVisibilityRule("space-times", "funtime", "Unknown", "singleplayer", "skytime", "funsky", "raidcube", "gulpvp");
        addSettings(shiftDuration, onlyCrits);
    }

    @SubscribeEvent
    public void onAttack(PlayerAttackEvent event) {
        if (mc.player == null || event.getStage() != PlayerAttackEvent.Stage.PRE) return;

        if (onlyCrits.isEnabled()) {
            boolean isCrit = mc.player.fallDistance > 0.0F
                    && !mc.player.onGround()
                    && !mc.player.onClimbable()
                    && !mc.player.isUnderWater();

            if (!isCrit) return;
        }

        setShift(true);
        shiftTime = System.currentTimeMillis() + (long) shiftDuration.getCurrent();
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent event) {
        if (shiftTime != -1 && System.currentTimeMillis() > shiftTime) {
            setShift(false);
            shiftTime = -1;
        }
    }

    private void setShift(boolean pressed) {
        mc.options.keyShift.setDown(pressed);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        setShift(false);
        shiftTime = -1;
    }
}
