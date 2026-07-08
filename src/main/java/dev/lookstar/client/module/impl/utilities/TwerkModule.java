package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec2;

@ModuleMetadata(name = "Twerk", description = "Автоматически приседает с заданной задержкой", category = ModuleCategory.UTILITIES)
public class TwerkModule extends ClientModule {

    private final NumberSetting delay = new NumberSetting("Задержка", 10.0, 60.0, 500.0);

    private long lastTime = -1;
    private boolean state = false;

    public TwerkModule() {
        addSettings(delay);
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent event) {
        if (mc.player == null) return;
        LocalPlayer player = mc.player;


        if (isMoving(player)) {
            resetState();
            return;
        }

        if (System.currentTimeMillis() - lastTime >= delay.getCurrent()) {
            state = !state;
            lastTime = System.currentTimeMillis();
        }


        mc.options.keyShift.setDown(state);
    }

    private boolean isMoving(LocalPlayer player) {
        Vec2 moveVec = player.input.getMoveVector();

        return moveVec.x != 0 || moveVec.y != 0;
    }

    private void resetState() {
        state = false;
        mc.options.keyShift.setDown(false);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        resetState();
    }
}
