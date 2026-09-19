package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

 
public class AttackEvent extends LookStarEvent {
    private final Entity target;
    private final boolean pre;
    private final Vec3 hitPos;

    public AttackEvent(Entity target, boolean pre, Vec3 hitPos) {
        this.target = target;
        this.pre = pre;
        this.hitPos = hitPos;
    }

    public Entity getTarget() {
        return target;
    }

    public boolean isPre() {
        return pre;
    }

    public Vec3 getHitPos() {
        return hitPos;
    }
}