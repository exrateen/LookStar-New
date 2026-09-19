package dev.lookstar.client.event.payload.network;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.item.ItemStack;

 
public class ItemPickupEvent extends LookStarEvent {
    private final ItemStack stack;

    public ItemPickupEvent(final ItemStack stack) {
        this.stack = stack;
    }

    public ItemStack getStack() {
        return this.stack;
    }
}
