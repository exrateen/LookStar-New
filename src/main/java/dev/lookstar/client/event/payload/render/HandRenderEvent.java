package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import org.joml.Matrix4f;

public class HandRenderEvent extends LookStarEvent {

    private final float tickDelta;
    private final Matrix4f viewMatrix;
    private final Stage stage;

    public HandRenderEvent(float tickDelta, Matrix4f viewMatrix, Stage stage) {
        this.tickDelta = tickDelta;
        this.viewMatrix = new Matrix4f(viewMatrix);
        this.stage = stage;
    }

    public float getTickDelta() {
        return tickDelta;
    }

    public Matrix4f getViewMatrix() {
        return new Matrix4f(viewMatrix);
    }

    public Stage getStage() {
        return stage;
    }

    public enum Stage {
        PRE,
        POST
    }
}