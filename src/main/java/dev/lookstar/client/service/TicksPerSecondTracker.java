package dev.lookstar.client.service;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.network.ConnectionPacketEvent;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.util.Mth;

public class TicksPerSecondTracker {
    private static final TicksPerSecondTracker INSTANCE = new TicksPerSecondTracker();
    private float tps = 20.0f;
    private long lastTimestamp;

    private TicksPerSecondTracker() {
        LookStarClient.getInstance().getEventBus().subscribe(this);
    }

    public static TicksPerSecondTracker getInstance() {
        return INSTANCE;
    }

    @SubscribeEvent
    public void onPacket(ConnectionPacketEvent e) {
        if (e.getType() == ConnectionPacketEvent.Type.RECEIVE && e.getPacket() instanceof ClientboundSetTimePacket) {
            if (lastTimestamp != 0) {
                long delay = System.currentTimeMillis() - lastTimestamp;

                float rawTps = 20000.0f / (float) delay;
                tps = Mth.clamp(rawTps, 0.0f, 20.0f);
            }
            lastTimestamp = System.currentTimeMillis();
        }
    }

    public float getTps() {
        return (float) (Math.round(tps * 10.0) / 10.0);
    }
}