package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.ClientLevelDataHooks;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.ClientLevelData.class)
public class ClientLevelDataMixin {

    @Inject(method = "setDayTime", at = @At("HEAD"), cancellable = true)
    private void onSetDayTime(long time, CallbackInfo ci) {
        ClientLevelDataHooks.setDayTimeStart(time, ci);
    }
}
