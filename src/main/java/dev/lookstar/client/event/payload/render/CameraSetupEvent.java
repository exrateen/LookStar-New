package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

 
public final class CameraSetupEvent extends LookStarEvent {
    private final Level level;
    private final Entity focusedEntity;
    private final boolean thirdPerson;
    private final boolean inverseView;
    private final float tickProgress;
    private boolean rotationOverridden;
    private float yaw;
    private float pitch;

    public CameraSetupEvent(Level level, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickProgress) {
        this.level = level;
        this.focusedEntity = focusedEntity;
        this.thirdPerson = thirdPerson;
        this.inverseView = inverseView;
        this.tickProgress = tickProgress;
    }

    public void setRotation(float yaw, float pitch) {
        this.yaw = yaw;
        this.pitch = pitch;
        this.rotationOverridden = true;
    }

    public Level getLevel() {
        return this.level;
    }

    public Entity getFocusedEntity() {
        return this.focusedEntity;
    }

    public boolean isThirdPerson() {
        return this.thirdPerson;
    }

    public boolean isInverseView() {
        return this.inverseView;
    }

    public float getTickProgress() {
        return this.tickProgress;
    }

    public boolean isRotationOverridden() {
        return this.rotationOverridden;
    }

    public float getYaw() {
        return this.yaw;
    }

    public float getPitch() {
        return this.pitch;
    }
}
