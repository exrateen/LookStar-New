package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.ClientPacketListenerHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {

    @Shadow
    private ClientLevel level;

    @Inject(method = "sendChat", at = @At("HEAD"), cancellable = true)
    private void lookstar$onSendChat(String message, CallbackInfo ci) {
        ClientPacketListenerHooks.sendChat(message, ci);
    }

    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void lookstar$onSendCommand(String command, CallbackInfo ci) {
        ClientPacketListenerHooks.sendCommand(command, ci);
    }

    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void lookstar$trackTotemPop(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        ClientPacketListenerHooks.entityEventEnd(this.level, packet);
    }

    @Inject(method = "handleTakeItemEntity", at = @At("HEAD"))
    private void lookstar$onTakeItemEntity(ClientboundTakeItemEntityPacket packet, CallbackInfo ci) {
        ClientPacketListenerHooks.takeItemEntityStart(this.level, Minecraft.getInstance().player, packet);
    }
}
