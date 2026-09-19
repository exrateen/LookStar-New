package dev.lookstar.client.event.payload.render.item;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

 
public class HeldItemRenderEvent extends LookStarEvent {
    AbstractClientPlayer player;
    ItemStack stack;
    InteractionHand hand;

    public HeldItemRenderEvent(final AbstractClientPlayer player, final ItemStack stack, final InteractionHand hand) {
        this.player = player;
        this.stack = stack;
        this.hand = hand;
    }

    public AbstractClientPlayer getPlayer() {
        return this.player;
    }

    public void setPlayer(final AbstractClientPlayer player) {
        this.player = player;
    }

    public ItemStack getStack() {
        return this.stack;
    }

    public void setStack(final ItemStack stack) {
        this.stack = stack;
    }

    public InteractionHand getHand() {
        return this.hand;
    }

    public void setHand(final InteractionHand hand) {
        this.hand = hand;
    }
}
