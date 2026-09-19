package dev.lookstar.client.event.payload.render.item;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.InteractionHand;

 
public class HeldItemSwingEvent extends LookStarEvent {
    PoseStack matrices;
    InteractionHand hand;
    float swingProgress;

    public HeldItemSwingEvent(final PoseStack matrices, final InteractionHand hand, final float swingProgress) {
        this.matrices = matrices;
        this.hand = hand;
        this.swingProgress = swingProgress;
    }

    public PoseStack getMatrices() {
        return this.matrices;
    }

    public void setMatrices(final PoseStack matrices) {
        this.matrices = matrices;
    }

    public InteractionHand getHand() {
        return this.hand;
    }

    public void setHand(final InteractionHand hand) {
        this.hand = hand;
    }

    public float getSwingProgress() {
        return this.swingProgress;
    }

    public void setSwingProgress(final float swingProgress) {
        this.swingProgress = swingProgress;
    }
}
