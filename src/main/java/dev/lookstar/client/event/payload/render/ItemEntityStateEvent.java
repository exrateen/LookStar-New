package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;

 
public class ItemEntityStateEvent extends LookStarEvent {
    private final ItemEntity entity;
    private final ItemEntityRenderState state;

    public ItemEntityStateEvent(ItemEntity entity, ItemEntityRenderState state) {
        this.entity = entity;
        this.state = state;
    }

    public ItemEntity getEntity() {
        return this.entity;
    }

    public ItemEntityRenderState getState() {
        return this.state;
    }
}
