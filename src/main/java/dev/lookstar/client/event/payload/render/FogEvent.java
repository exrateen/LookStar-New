package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.SpatialAttributeInterpolator;
import net.minecraft.world.phys.Vec3;

 
public class FogEvent extends LookStarEvent {
    private final EnvironmentAttribute<?> attribute;
    private final Vec3 pos;
    private final SpatialAttributeInterpolator interpolator;
    private Object value;

    public FogEvent(EnvironmentAttribute<?> attribute, Vec3 pos, SpatialAttributeInterpolator interpolator) {
        this.attribute = attribute;
        this.pos = pos;
        this.interpolator = interpolator;
    }

    public EnvironmentAttribute<?> getAttribute() {
        return this.attribute;
    }

    public Vec3 getPos() {
        return this.pos;
    }

    public SpatialAttributeInterpolator getInterpolator() {
        return this.interpolator;
    }

    public Object getValue() {
        return this.value;
    }

    public void setValue(final Object value) {
        this.value = value;
    }
}
