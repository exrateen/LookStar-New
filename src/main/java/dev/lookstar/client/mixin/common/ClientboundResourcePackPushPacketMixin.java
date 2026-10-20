package dev.lookstar.client.mixin.common;

import dev.lookstar.client.hooks.ResourcePackHooks;
import net.minecraft.network.protocol.common.ClientCommonPacketListener;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(ClientboundResourcePackPushPacket.class)
public abstract class ClientboundResourcePackPushPacketMixin {

    @Shadow
    public abstract UUID id();

    @Inject(method = "handle(Lnet/minecraft/network/protocol/common/ClientCommonPacketListener;)V", at = @At("HEAD"), cancellable = true)
    private void apply(ClientCommonPacketListener listener, CallbackInfo ci) {
        ResourcePackHooks.handleStart(this.id(), ci);
    }
}
