package dev.lookstar.client.event.payload.render.item;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

 
public class HeldItemTransformEvent extends LookStarEvent {
    PoseStack matrices;
    ItemStack stack;
    InteractionHand hand;
    float scale;

    public HeldItemTransformEvent(PoseStack matrices, ItemStack stack, InteractionHand hand) {
        this.matrices = matrices;
        this.stack = stack;
        this.hand = hand;
        this.scale = 1.0F;
    }

    public PoseStack getMatrices() {
        return this.matrices;
    }

    public void setMatrices(final PoseStack matrices) {
        this.matrices = matrices;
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

    public float getScale() {
        return this.scale;
    }

    public void setScale(final float scale) {
        this.scale = scale;
    }
}
