package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.game.DeathScreenInitEvent;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class DeathScreenHooks {

    private DeathScreenHooks() {
    }

    public static void initStart(@NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        boolean isHardcore = mc.level != null && mc.level.getLevelData().isHardcore();

        DeathScreenInitEvent event = new DeathScreenInitEvent(isHardcore);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }
}
