package dev.lookstar.client.render.shader;

import org.joml.Matrix4f;

import dev.lookstar.client.util.color.ColorUtil;
import java.nio.ByteBuffer;

public final class ShaderUniformWriter {

    public static final int UNIFORM_SIZE = 256;

    private static final long START_TIME = System.nanoTime();

    private ShaderUniformWriter() {
    }

    public static void writeStandardUniforms(ByteBuffer buffer, Matrix4f matrix, float screenWidth, float screenHeight, float alpha, int color, int effectMode) {

        matrix.get(buffer);

        buffer.position(64);

        buffer.putFloat(screenWidth);
        buffer.putFloat(screenHeight);

        float time = (System.nanoTime() - START_TIME) / 1_000_000_000.0f;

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

        buffer.putFloat(ColorUtil.redf(color));
        buffer.putFloat(ColorUtil.greenf(color));
        buffer.putFloat(ColorUtil.bluef(color));
        buffer.putFloat(ColorUtil.alphaf(color));
    }
}