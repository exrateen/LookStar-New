package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.network.ConnectionPacketEvent;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class ConnectionHooks {

    private ConnectionHooks() {
    }

    public static void receivePacketStart(@NonNull Packet<?> packet, @Nullable PacketListener listener, @NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        ConnectionPacketEvent event = new ConnectionPacketEvent(packet, ConnectionPacketEvent.Type.RECEIVE);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    public static void sendPacketStart(@NonNull Packet<?> packet, @NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        ConnectionPacketEvent event = new ConnectionPacketEvent(packet, ConnectionPacketEvent.Type.SEND);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }
}
