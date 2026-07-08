package dev.lookstar.client.render.shader;

import org.joml.Matrix4f;

import java.nio.ByteBuffer;

public final class ShaderUniformWriter {

    public static final int UNIFORM_SIZE = 256;
//    public static final int UNIFORM_SIZE = 128;

    private static final long START_TIME = System.nanoTime();

    private ShaderUniformWriter() {
    }

    public static void writeStandardUniforms(
            ByteBuffer buffer,
            Matrix4f matrix,
            float screenWidth,
            float screenHeight,
            float alpha,
            int color,
            int effectMode
    ) {

        matrix.get(buffer);

        buffer.position(64);

        buffer.putFloat(screenWidth);
        buffer.putFloat(screenHeight);

        float time =
                (System.nanoTime() - START_TIME)
                        / 1_000_000_000.0f;

        buffer.putFloat(time);
        buffer.putFloat(alpha);

        putColor(buffer, color);

        buffer.putFloat(effectMode);
        buffer.putFloat(0.0f);
        buffer.putFloat(0.0f);

        do {
            buffer.putFloat(0.0f);
        } while (buffer.position() < UNIFORM_SIZE);
    }

    private static void putColor(ByteBuffer buffer, int color) {

        buffer.putFloat(((color >> 16) & 0xFF) / 255.0f);
        buffer.putFloat(((color >> 8) & 0xFF) / 255.0f);
        buffer.putFloat((color & 0xFF) / 255.0f);
        buffer.putFloat(((color >> 24) & 0xFF) / 255.0f);
    }
}