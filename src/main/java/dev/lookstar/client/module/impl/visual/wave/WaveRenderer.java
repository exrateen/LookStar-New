package dev.lookstar.client.module.impl.visual.wave;

public interface WaveRenderer {
    void renderBlock(WaveRenderContext context);

    default void preRender() {
    }

    default void postRender() {
    }
}