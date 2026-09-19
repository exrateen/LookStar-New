package dev.lookstar.client.module.impl.visual.targetesp;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lookstar.client.render.LookStarRenderPipelines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class GhostRenderer implements TargetESPRenderer {
    private static final Minecraft mc = Minecraft.getInstance();

    @Override
    public void render(PoseStack stack, MultiBufferSource provider, LivingEntity target,
                       float alpha, float hurtProgress, int c1, int c2, int c3) {
        VertexConsumer consumer = provider.getBuffer(LookStarRenderPipelines.GHOSTS_ESP.apply(
                Identifier.fromNamespaceAndPath("lookstar", "textures/effects/target_marker/ghost_particle.png")));
        stack.pushPose();
        stack.translate(0, target.getBbHeight() * 0.5F, 0);
        particle(stack, consumer, (sin, cos) -> new Vec3(sin, cos, -cos), alpha, c1, c2);
        particle(stack, consumer, (sin, cos) -> new Vec3(-sin, sin, -cos), alpha, c2, c3);
        particle(stack, consumer, (sin, cos) -> new Vec3(-sin, -sin, cos), alpha, c3, c1);
        stack.popPose();
    }

    private void particle(PoseStack stack, VertexConsumer consumer, Transformation transformation, float alpha, int colorA, int colorB) {
        long elapsed = System.currentTimeMillis();
        for (int i = 0; i < 40 * alpha; i++) {
            stack.pushPose();
            double angle = 0.15 * ((elapsed * 0.5) - (i * 11)) / 30.0;
            Vec3 trans = transformation.make(Math.sin(angle) * 0.7, Math.cos(angle) * 0.7);
            stack.translate(trans.x, trans.y, trans.z);
            stack.mulPose(mc.gameRenderer.getMainCamera().rotation());
            stack.scale(0.25F, 0.25F, 0.25F);
            int finalColor = withAlpha(lerpColor(colorA, colorB, i / 40.0F), (int) ((255 - i * 15) * alpha));
            Matrix4f m = stack.last().pose();
            consumer.addVertex(m, -1, -1, 0).setUv(0, 0).setColor(finalColor);
            consumer.addVertex(m, -1, 1, 0).setUv(0, 1).setColor(finalColor);
            consumer.addVertex(m, 1, 1, 0).setUv(1, 1).setColor(finalColor);
            consumer.addVertex(m, 1, -1, 0).setUv(1, 0).setColor(finalColor);
            stack.popPose();
        }
    }

    private static int lerpColor(int c1, int c2, float t) {
        int a = (int) Mth.lerp(t, (c1 >> 24) & 255, (c2 >> 24) & 255);
        int r = (int) Mth.lerp(t, (c1 >> 16) & 255, (c2 >> 16) & 255);
        int g = (int) Mth.lerp(t, (c1 >> 8) & 255, (c2 >> 8) & 255);
        int b = (int) Mth.lerp(t, c1 & 255, c2 & 255);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (Mth.clamp(alpha, 0, 255) << 24);
    }

    @FunctionalInterface
    private interface Transformation {
        Vec3 make(double sin, double cos);
    }
}
