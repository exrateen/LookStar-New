package dev.lookstar.client.event.payload.item;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.item.Item;

 
public final class ItemMaxStackSizeEvent extends LookStarEvent {
    private final Item item;
    private int maxStackSize;

    public ItemMaxStackSizeEvent(Item item) {
        this.item = item;
    }

    public Item getItem() {
        return this.item;
    }

    public int getMaxStackSize() {
        return this.maxStackSize;
    }

    public void setMaxStackSize(int maxStackSize) {
        this.maxStackSize = maxStackSize;
        cancel();
    }
}
