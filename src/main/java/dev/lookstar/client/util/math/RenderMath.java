package dev.lookstar.client.util.math;

import net.minecraft.util.ARGB;
import org.joml.Matrix3x2fStack;

public final class RenderMath {
    public static final double PI2 = Math.PI * 2;
    private static final int TRIG_TABLE_SIZE = 1 << 16;
    private static final double[] TRIG_TABLE = new double[TRIG_TABLE_SIZE];
    private static float contextAlpha = 1.0F;

    static {
        for (int i = 0; i < TRIG_TABLE_SIZE; i++) {
            TRIG_TABLE[i] = Math.sin((double) i * PI2 / TRIG_TABLE_SIZE);
        }
    }

    private RenderMath() {
        throw new java.lang.UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static double sin(double radians) {
        int index = (int) (radians * (TRIG_TABLE_SIZE / PI2)) & (TRIG_TABLE_SIZE - 1);
        return TRIG_TABLE[index];
    }

    public static double cos(double radians) {
        int index = (int) (radians * (TRIG_TABLE_SIZE / PI2) + TRIG_TABLE_SIZE / 4.0) & (TRIG_TABLE_SIZE - 1);
        return TRIG_TABLE[index];
    }

    public static float clamp(float num, float min, float max) {
        return num < min ? min : Math.min(num, max);
    }

    public static void scale(Matrix3x2fStack stack, float x, float y, float scaleX, float scaleY, Runnable data) {
        float sumScale = scaleX * scaleY;
        if (sumScale != 1 && sumScale > 0) {
            float prevAlpha = contextAlpha;
            contextAlpha *= sumScale;
            stack.pushMatrix();
            stack.translate(x, y);
            stack.scale(scaleX, scaleY);
            stack.translate(-x, -y);
            data.run();
            stack.popMatrix();
            contextAlpha = prevAlpha;
        } else {
            data.run();
        }
    }

    public static int getRed(int hex) {
        return ARGB.red(hex);
    }

    public static int getGreen(int hex) {
        return ARGB.green(hex);
    }

    public static int getBlue(int hex) {
        return ARGB.blue(hex);
    }

    public static float interpolate(float prev, float to, float value) {
        return prev + (to - prev) * value;
    }

    public static float getContextAlpha() {
        return RenderMath.contextAlpha;
    }
}
