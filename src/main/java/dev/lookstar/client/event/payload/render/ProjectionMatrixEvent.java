package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import org.joml.Matrix4f;

 
public final class ProjectionMatrixEvent extends LookStarEvent {
    private final float fovDegrees;
    private final float renderDistance;
    private Matrix4f matrix;

    public ProjectionMatrixEvent(float fovDegrees, float renderDistance) {
        this.fovDegrees = fovDegrees;
        this.renderDistance = renderDistance;
    }

    public float getFovDegrees() {
        return this.fovDegrees;
    }

    public float getRenderDistance() {
        return this.renderDistance;
    }

    public Matrix4f getMatrix() {
        return this.matrix;
    }

    public void setMatrix(final Matrix4f matrix) {
        this.matrix = matrix;
    }
}
