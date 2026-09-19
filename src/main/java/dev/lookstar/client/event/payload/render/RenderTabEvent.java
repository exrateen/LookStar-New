package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import org.joml.Matrix3x2fStack;

 
public class RenderTabEvent extends LookStarEvent {
    private final Matrix3x2fStack pose;
    private final Stage stage;


    public RenderTabEvent(final Matrix3x2fStack pose, final Stage stage) {
        this.pose = pose;
        this.stage = stage;
    }

    public Matrix3x2fStack getPose() {
        return this.pose;
    }

    public Stage getStage() {
        return this.stage;
    }

    public enum Stage {
        BEFORE, AFTER
    }
}
