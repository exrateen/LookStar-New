package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.inventory.Slot;

 
public class HandledScreenEvent extends LookStarEvent {
    private final Slot slot;

    public HandledScreenEvent(Slot slot) {
        this.slot = slot;
    }

    public Slot getSlot() {
        return this.slot;
    }
}
