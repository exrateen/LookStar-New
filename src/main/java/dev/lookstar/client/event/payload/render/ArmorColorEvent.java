package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.item.ItemStack;

 
public class ArmorColorEvent extends LookStarEvent {

    private final ItemStack stack;
    private int color;

    public ArmorColorEvent(ItemStack stack, int color) {
        this.stack = stack;
        this.color = color;
    }

    public ItemStack getStack() {
        return stack;
    }

    public int getColor() {
        return color;
    }

    public void setColor(int color) {
        this.color = color;
    }
}
