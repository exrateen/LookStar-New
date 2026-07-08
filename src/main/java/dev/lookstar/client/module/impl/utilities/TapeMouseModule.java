package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.client.KeyMapping;

import java.util.concurrent.ThreadLocalRandom;

@ModuleMetadata(name = "TapeMouse", description = "Proper vanilla click simulation", category = ModuleCategory.UTILITIES)
public class TapeMouseModule extends ClientModule {

    public final NumberSetting delay = new NumberSetting("Delay", 0.0, 1.0, 20.0);

    private int tick;
    private int next;

    public TapeMouseModule() {
        addSettings(delay);
    }

    @Override
    public void onEnable() {
        tick = 0;
        reset();
        super.onEnable();
    }

    @Override
    public void onDisable() {
        tick = 0;

        mc.options.keyAttack.setDown(false);

        int safetyCounter = 0;
        while (mc.options.keyAttack.consumeClick() && safetyCounter < 100) {
            safetyCounter++;
        }

        super.onDisable();
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent event) {
        if (mc.player == null || mc.level == null || mc.screen != null || mc.gameMode == null) return;

        if (++tick < next) return;

        tick = 0;
        reset();

        KeyMapping.click(mc.options.keyAttack.getDefaultKey());
    }

    private void reset() {
        int base = (int) delay.getCurrent();

        int min = Math.max(1, (int) (base * 0.8));
        int max = Math.max(min + 1, (int) (base * 1.2));

        next = ThreadLocalRandom.current().nextInt(min, max + 1);
    }
}