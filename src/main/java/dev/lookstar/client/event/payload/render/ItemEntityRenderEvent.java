package dev.lookstar.client.event.payload.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;

 
public class ItemEntityRenderEvent extends LookStarEvent {
    private final ItemEntityRenderState state;
    private final PoseStack poseStack;

    public ItemEntityRenderEvent(ItemEntityRenderState state, PoseStack poseStack) {
        this.state = state;
        this.poseStack = poseStack;
    }

    public ItemEntityRenderState getState() {
        return this.state;
    }

    public PoseStack getPoseStack() {
        return this.poseStack;
    }
}
