package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;

 
public class MobEffectBlockSkyEvent extends LookStarEvent {
    private final Camera camera;
    private final Entity entity;

    public MobEffectBlockSkyEvent(Camera camera, Entity entity) {
        this.camera = camera;
        this.entity = entity;
    }

    public Camera getCamera() {
        return this.camera;
    }

    public Entity getEntity() {
        return this.entity;
    }
}
