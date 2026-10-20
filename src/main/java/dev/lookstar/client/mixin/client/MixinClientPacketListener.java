package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.ClientPacketListenerHooks;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class MixinClientPacketListener {

    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void onHandleLogin(ClientboundLoginPacket packet, CallbackInfo ci) {
        ClientPacketListenerHooks.loginEnd();
    }
}
