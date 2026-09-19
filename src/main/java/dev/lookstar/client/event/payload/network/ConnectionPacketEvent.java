package dev.lookstar.client.event.payload.network;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.network.protocol.Packet;

 
public class ConnectionPacketEvent extends LookStarEvent {
    private final Packet<?> packet;
    private final Type type;


    public ConnectionPacketEvent(final Packet<?> packet, final Type type) {
        this.packet = packet;
        this.type = type;
    }

    public Packet<?> getPacket() {
        return this.packet;
    }

    public Type getType() {
        return this.type;
    }

    public enum Type {
        SEND, RECEIVE
    }
}
