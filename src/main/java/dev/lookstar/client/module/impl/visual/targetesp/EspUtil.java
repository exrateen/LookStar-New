package dev.lookstar.client.module.impl.visual.targetesp;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public final class EspUtil {
    private EspUtil() {
    }

    public static int fade(int offset, int clientColor) {
        return ColorUtil.fade(10, offset, clientColor, ColorUtil.multBright(clientColor, 0.75F));
    }

    public static int redColor(int r, int g, int b, float alpha) {
        return ColorUtil.getColor(r, g, b, (int) (255.0F * Mth.clamp(alpha, 0.0F, 1.0F)));
    }

    public static int overRed(int offset, int clientColor, float alpha, float hurt) {
        int base = ColorUtil.multAlpha(fade(offset, clientColor), Mth.clamp(alpha, 0, 1));
        int red = redColor(255, 100, 100, alpha);
        return ColorUtil.overCol(base, red, Mth.clamp(hurt, 0, 1));
    }

    public static void gradientQuad(VertexConsumer buffer, Matrix4f matrix, int color, int color2, int color3, int color4, int alpha) {
        int a = Mth.clamp(alpha, 0, 255);
        buffer.addVertex(matrix, -0.5F, -0.5F, 0).setColor(ColorUtil.replAlpha(color, a)).setUv(0, 1);
        buffer.addVertex(matrix, 0.5F, -0.5F, 0).setColor(ColorUtil.replAlpha(color2, a)).setUv(1, 1);
        buffer.addVertex(matrix, 0.5F, 0.5F, 0).setColor(ColorUtil.replAlpha(color3, a)).setUv(1, 0);
        buffer.addVertex(matrix, -0.5F, 0.5F, 0).setColor(ColorUtil.replAlpha(color4, a)).setUv(0, 0);
    }

    public static void textureQuad(VertexConsumer buffer, Matrix4f matrix, float xMin, float yMin, float xMax, float yMax, int color) {
        buffer.addVertex(matrix, xMin, yMin, 0).setColor(color).setUv(0, 1);
        buffer.addVertex(matrix, xMax, yMin, 0).setColor(color).setUv(1, 1);
        buffer.addVertex(matrix, xMax, yMax, 0).setColor(color).setUv(1, 0);
        buffer.addVertex(matrix, xMin, yMax, 0).setColor(color).setUv(0, 0);
    }

    public static void cubeFill(VertexConsumer buf, Matrix4f m, float s, int color) {
        buf.addVertex(m, -s, s, -s).setColor(color);
        buf.addVertex(m, s, s, -s).setColor(color);
        buf.addVertex(m, s, s, s).setColor(color);
        buf.addVertex(m, -s, s, s).setColor(color);

        buf.addVertex(m, -s, -s, s).setColor(color);
        buf.addVertex(m, s, -s, s).setColor(color);
        buf.addVertex(m, s, -s, -s).setColor(color);
        buf.addVertex(m, -s, -s, -s).setColor(color);

        buf.addVertex(m, s, -s, -s).setColor(color);
        buf.addVertex(m, s, -s, s).setColor(color);
        buf.addVertex(m, s, s, s).setColor(color);
        buf.addVertex(m, s, s, -s).setColor(color);

        buf.addVertex(m, -s, -s, s).setColor(color);
        buf.addVertex(m, -s, -s, -s).setColor(color);
        buf.addVertex(m, -s, s, -s).setColor(color);
        buf.addVertex(m, -s, s, s).setColor(color);

        buf.addVertex(m, -s, -s, s).setColor(color);
        buf.addVertex(m, s, -s, s).setColor(color);
        buf.addVertex(m, s, s, s).setColor(color);
        buf.addVertex(m, -s, s, s).setColor(color);

        buf.addVertex(m, s, -s, -s).setColor(color);
        buf.addVertex(m, -s, -s, -s).setColor(color);
        buf.addVertex(m, -s, s, -s).setColor(color);
        buf.addVertex(m, s, s, -s).setColor(color);
    }

    public static void cubeOutline(VertexConsumer buf, Matrix4f m, float s, int color) {
        buf.addVertex(m, -s, -s, -s).setColor(color);
        buf.addVertex(m, s, -s, -s).setColor(color);
        buf.addVertex(m, s, -s, -s).setColor(color);
        buf.addVertex(m, s, -s, s).setColor(color);
        buf.addVertex(m, s, -s, s).setColor(color);
        buf.addVertex(m, -s, -s, s).setColor(color);
        buf.addVertex(m, -s, -s, s).setColor(color);
        buf.addVertex(m, -s, -s, -s).setColor(color);

        buf.addVertex(m, -s, s, -s).setColor(color);
        buf.addVertex(m, s, s, -s).setColor(color);
        buf.addVertex(m, s, s, -s).setColor(color);
        buf.addVertex(m, s, s, s).setColor(color);
        buf.addVertex(m, s, s, s).setColor(color);
        buf.addVertex(m, -s, s, s).setColor(color);
        buf.addVertex(m, -s, s, s).setColor(color);
        buf.addVertex(m, -s, s, -s).setColor(color);

        buf.addVertex(m, -s, -s, -s).setColor(color);
        buf.addVertex(m, -s, s, -s).setColor(color);
        buf.addVertex(m, s, -s, -s).setColor(color);
        buf.addVertex(m, s, s, -s).setColor(color);
        buf.addVertex(m, s, -s, s).setColor(color);
        buf.addVertex(m, s, s, s).setColor(color);
        buf.addVertex(m, -s, -s, s).setColor(color);
        buf.addVertex(m, -s, s, s).setColor(color);
    }

    public static int withAlpha(int color, int alpha) {
        return ColorUtil.replAlpha(color, Mth.clamp(alpha, 0, 255));
    }
}