package dev.lookstar.client.event.payload.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.event.LookStarEvent;
import org.joml.Matrix4f;

public class WorldRenderEvent extends LookStarEvent {

    private final PoseStack matrices;
    private final float tickDelta;
    private final Stage stage;

    private final Matrix4f positionMatrix;
    private final Matrix4f projectionMatrix;
    private final Matrix4f normalProjectionMatrix;

    public WorldRenderEvent(final PoseStack matrices, final float tickDelta, final Stage stage) {
        this(matrices, tickDelta, stage, null, null, null);
    }

    public WorldRenderEvent(final PoseStack matrices, final float tickDelta, final Stage stage, Matrix4f positionMatrix, Matrix4f projectionMatrix) {
        this(matrices, tickDelta, stage, positionMatrix, projectionMatrix, null);
    }

    public WorldRenderEvent(final PoseStack matrices, final float tickDelta, final Stage stage, Matrix4f positionMatrix, Matrix4f projectionMatrix, Matrix4f normalProjectionMatrix) {
        this.matrices = matrices;
        this.tickDelta = tickDelta;
        this.stage = stage;

        this.positionMatrix = positionMatrix == null ? null : new Matrix4f(positionMatrix);
        this.projectionMatrix = projectionMatrix == null ? null : new Matrix4f(projectionMatrix);
        this.normalProjectionMatrix = normalProjectionMatrix == null ? null : new Matrix4f(normalProjectionMatrix);
    }

    public PoseStack getStack() {
        return matrices;
    }

    public float getPartialTicks() {
        return tickDelta;
    }

    public PoseStack getMatrices() {
        return matrices;
    }

    public float getTickDelta() {
        return tickDelta;
    }

    public Stage getStage() {
        return stage;
    }

    public Matrix4f getPositionMatrix() {
        return positionMatrix == null ? null : new Matrix4f(positionMatrix);
    }

    public Matrix4f getProjectionMatrix() {
        return projectionMatrix == null ? null : new Matrix4f(projectionMatrix);
    }

    public Matrix4f getNormalProjectionMatrix() {
        return normalProjectionMatrix == null ? null : new Matrix4f(normalProjectionMatrix);
    }

    public Matrix4f getWorldProjectionMatrix() {
        if (projectionMatrix == null) {
            return null;
        }

        Matrix4f modelView = positionMatrix == null ? matrices.last().pose() : positionMatrix;
        return new Matrix4f(projectionMatrix).mul(modelView);
    }

    public Matrix4f getNormalWorldProjectionMatrix() {
        if (normalProjectionMatrix == null) {
            return null;
        }

        Matrix4f modelView = positionMatrix == null ? matrices.last().pose() : positionMatrix;

        return new Matrix4f(normalProjectionMatrix).mul(modelView);
    }

    public enum Stage {
        BEFORE_HAND,
        AFTER_LEVEL
    }
}