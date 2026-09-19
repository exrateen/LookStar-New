package dev.lookstar.client.event.payload.render.item;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.item.ItemStack;

 
public class HeldItemTickEvent extends LookStarEvent {
    ItemStack mainHand;
    ItemStack offHand;

    public HeldItemTickEvent(final ItemStack mainHand, final ItemStack offHand) {
        this.mainHand = mainHand;
        this.offHand = offHand;
    }

    public ItemStack getMainHand() {
        return this.mainHand;
    }

    public void setMainHand(final ItemStack mainHand) {
        this.mainHand = mainHand;
    }

    public ItemStack getOffHand() {
        return this.offHand;
    }

    public void setOffHand(final ItemStack offHand) {
        this.offHand = offHand;
    }
}
