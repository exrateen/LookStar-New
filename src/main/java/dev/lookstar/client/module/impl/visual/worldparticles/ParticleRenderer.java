package dev.lookstar.client.module.impl.visual.worldparticles;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lookstar.client.render.LookStarRenderPipelines;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

public class ParticleRenderer {

    private static final Identifier GLOW_TEXTURE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/bloom.png");
    private static final Identifier GLOW_TEXTURE_SECONDARY = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/bloom_sample.png");

    public static RenderType getQuadsLayer() {
        return LookStarRenderPipelines.WORLD_PARTICLES_QUADS;
    }

    public static RenderType getLinesLayer() {
        return LookStarRenderPipelines.WORLD_PARTICLES_LINES;
    }

    public static RenderType getGlowLayer() {
        return LookStarRenderPipelines.WORLD_PARTICLES_GLOW.apply(GLOW_TEXTURE);
    }

    public static RenderType getGlowLayerSecondary() {
        return LookStarRenderPipelines.WORLD_PARTICLES_GLOW.apply(GLOW_TEXTURE_SECONDARY);
    }

    public static void drawCube(VertexConsumer b, Matrix4f m, int color, float s) {
        float h = s / 2.0F;
        int r = color >> 16 & 0xFF;
        int g = color >> 8 & 0xFF;
        int bl = color & 0xFF;
        int a = color >> 24 & 0xFF;

        b.addVertex(m, -h, h, -h).setColor(r, g, bl, a);
        b.addVertex(m, -h, h, h).setColor(r, g, bl, a);
        b.addVertex(m, h, h, h).setColor(r, g, bl, a);
        b.addVertex(m, h, h, -h).setColor(r, g, bl, a);

        b.addVertex(m, -h, -h, -h).setColor(r, g, bl, a);
        b.addVertex(m, h, -h, -h).setColor(r, g, bl, a);
        b.addVertex(m, h, -h, h).setColor(r, g, bl, a);
        b.addVertex(m, -h, -h, h).setColor(r, g, bl, a);

        b.addVertex(m, -h, h, h).setColor(r, g, bl, a);
        b.addVertex(m, -h, -h, h).setColor(r, g, bl, a);
        b.addVertex(m, h, -h, h).setColor(r, g, bl, a);
        b.addVertex(m, h, h, h).setColor(r, g, bl, a);

        b.addVertex(m, -h, h, -h).setColor(r, g, bl, a);
        b.addVertex(m, h, h, -h).setColor(r, g, bl, a);
        b.addVertex(m, h, -h, -h).setColor(r, g, bl, a);
        b.addVertex(m, -h, -h, -h).setColor(r, g, bl, a);

        b.addVertex(m, -h, h, -h).setColor(r, g, bl, a);
        b.addVertex(m, -h, -h, -h).setColor(r, g, bl, a);
        b.addVertex(m, -h, -h, h).setColor(r, g, bl, a);
        b.addVertex(m, -h, h, h).setColor(r, g, bl, a);

        b.addVertex(m, h, h, -h).setColor(r, g, bl, a);
        b.addVertex(m, h, h, h).setColor(r, g, bl, a);
        b.addVertex(m, h, -h, h).setColor(r, g, bl, a);
        b.addVertex(m, h, -h, -h).setColor(r, g, bl, a);
    }

    public static void drawLines(VertexConsumer b, Matrix4f m, int c, float s) {
        float h = s / 2.0F;
        int r = c >> 16 & 0xFF;
        int g = c >> 8 & 0xFF;
        int bl = c & 0xFF;
        int a = c >> 24 & 0xFF;

        line(b, m, -h, -h, -h, h, -h, -h, r, g, bl, a);
        line(b, m, h, -h, -h, h, -h, h, r, g, bl, a);
        line(b, m, h, -h, h, -h, -h, h, r, g, bl, a);
        line(b, m, -h, -h, h, -h, -h, -h, r, g, bl, a);
        line(b, m, -h, h, -h, h, h, -h, r, g, bl, a);
        line(b, m, h, h, -h, h, h, h, r, g, bl, a);
        line(b, m, h, h, h, -h, h, h, r, g, bl, a);
        line(b, m, -h, h, h, -h, h, -h, r, g, bl, a);
        line(b, m, -h, -h, -h, -h, h, -h, r, g, bl, a);
        line(b, m, h, -h, -h, h, h, -h, r, g, bl, a);
        line(b, m, h, -h, h, h, h, h, r, g, bl, a);
        line(b, m, -h, -h, h, -h, h, h, r, g, bl, a);
    }

    private static void line(VertexConsumer b, Matrix4f m, float x1, float y1, float z1, float x2, float y2, float z2, int r, int g, int bl, int a) {
        b.addVertex(m, x1, y1, z1).setColor(r, g, bl, a);
        b.addVertex(m, x2, y2, z2).setColor(r, g, bl, a);
    }

    public static void drawGlow(VertexConsumer buffer, Matrix4f matrix, int color, int alpha, float size) {
        int r = ColorUtil.red(color);
        int g = ColorUtil.green(color);
        int b = ColorUtil.blue(color);
        float half = size / 2.0f;
        buffer.addVertex(matrix, -half, -half, 0).setUv(0, 0).setColor(r, g, b, alpha);
        buffer.addVertex(matrix, -half, half, 0).setUv(0, 1).setColor(r, g, b, alpha);
        buffer.addVertex(matrix, half, half, 0).setUv(1, 1).setColor(r, g, b, alpha);
        buffer.addVertex(matrix, half, -half, 0).setUv(1, 0).setColor(r, g, b, alpha);
    }
}
