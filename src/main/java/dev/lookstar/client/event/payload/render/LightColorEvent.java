package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.util.ARGB;
import org.joml.Vector3f;

 
public final class LightColorEvent extends LookStarEvent {
    private final int skyColorRgb;
    private Vector3f color;

    public LightColorEvent(int skyColorRgb) {
        this.skyColorRgb = skyColorRgb;
        this.color = ARGB.vector3fFromRGB24(skyColorRgb);
    }

    public int getSkyColorRgb() {
        return this.skyColorRgb;
    }

    public Vector3f getColor() {
        return this.color;
    }

    public void setColor(final Vector3f color) {
        this.color = color;
    }
}
