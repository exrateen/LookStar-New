package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.event.payload.player.PlayerAttackEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.KeyBindSetting;
import dev.lookstar.client.util.hand.MainHandSwitcher;

@ModuleMetadata(name = "HandSwitcher", description = "Настоящая смена рук с задержкой", category = ModuleCategory.PVP)
public class HandSwitcherModule extends ClientModule {

    public final KeyBindSetting bind = new KeyBindSetting("Switch Key", 0);
    public final BooleanSetting trollMode = new BooleanSetting("Rofl Crit Switch", false);

    private int attackDelay = 0;
    private int cooldown = 0;
    private boolean pendingSwitch = false;

    public HandSwitcherModule() {
        addSettings(bind, trollMode);
    }

    @SubscribeEvent
    public void onTick(LocalPlayerTickEvent e) {
        if (!this.isState()) return;
        if (e.getStage() != LocalPlayerTickEvent.Stage.PRE) return;


        if (mc.screen != null) return;

        if (cooldown > 0) cooldown--;

        long window = mc.getWindow().handle();
        if (bind.isPressed(window) && cooldown <= 0) {
            MainHandSwitcher.toggle();
            cooldown = 4;
        }

        if (pendingSwitch) {
            attackDelay++;
            if (attackDelay >= 5) {
                MainHandSwitcher.toggle();
                pendingSwitch = false;
                attackDelay = 0;
            }
        }
    }

    @SubscribeEvent
    public void onAttack(PlayerAttackEvent e) {
        if (mc.screen != null || !trollMode.isEnabled() || !isState()) return;

        if (mc.player != null && mc.player.fallDistance > 0.0f && !mc.player.onGround()) {
            pendingSwitch = true;
            attackDelay = 0;
        }
    }
}
