package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.game.DeathScreenInitEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DeathScreen.class)
public abstract class DeathScreenMixin {

    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private void lookstar$interceptDeath(CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) return;

        Minecraft mc = Minecraft.getInstance();
        boolean isHardcore = mc.level != null && mc.level.getLevelData().isHardcore();
        DeathScreenInitEvent event = new DeathScreenInitEvent(isHardcore);
        LookStarClient.getInstance().getEventBus().post(event);
        if (event.isCancelled()) {
            ci.cancel();
        }
    }
}
