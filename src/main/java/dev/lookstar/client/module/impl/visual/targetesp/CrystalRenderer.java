package dev.lookstar.client.module.impl.visual.targetesp;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lookstar.client.render.LookStarRenderPipelines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class CrystalRenderer implements TargetESPRenderer {
    private static final Minecraft mc = Minecraft.getInstance();
    private static final Identifier BLOOM_TEXTURE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/bloom/bloom_soft.png");
    private static final int NUM_SIDES = 4;
    private static final int ORBIT_COUNT = 17;

    private final List<Crystal> crystals = new ArrayList<>();
    private final Supplier<Float> speedSupplier;
    private float rotationAngle = 0;

    public CrystalRenderer(Supplier<Float> speedSupplier) {
        this.speedSupplier = speedSupplier;
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource provider, LivingEntity target,
                       float alpha, float hurtProgress, int c1, int c2, int c3) {
        if (target == null || mc.player == null) return;
        if (crystals.isEmpty()) {
            createCrystals();
        }

        float deltaTime = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        rotationAngle += speedSupplier.get() * deltaTime * 0.2F;

        if (hurtProgress > 0) {
            c1 = lerpRed(c1, hurtProgress);
        }

        EntityDimensions dims = target.getDimensions(Pose.STANDING);
        float targetHeight = dims.height();
        float targetWidth = dims.width();
        float smoothAlpha = smoothStepEaseInOut(alpha);

        VertexConsumer filledConsumer = provider.getBuffer(LookStarRenderPipelines.CRYSTAL_FILLED);
        VertexConsumer glowConsumer = provider.getBuffer(LookStarRenderPipelines.BLOOM_ESP.apply(BLOOM_TEXTURE));

        stack.pushPose();

        for (int i = 0; i < crystals.size(); i++) {
            Crystal crystal = crystals.get(i);

            double cs = rotationAngle * 3.0F * 0.5F;
            float angle = (float) ((i * 2) * Math.PI / crystals.size());
            float radius = (targetWidth / 0.6F) * (0.4F + 0.4F * smoothAlpha);
            float heightBase = targetHeight * 0.5F;
            float height = heightBase + (float) Math.sin(angle * 3.0F) * (targetHeight * 0.45F);

            float cos = (float) Math.cos(-cs);
            float sin = (float) Math.sin(-cs);
            float baseX = (float) (Math.cos(angle) * radius);
            float baseZ = (float) (Math.sin(angle) * radius);
            float finalX = baseX * cos - baseZ * sin;
            float finalZ = baseX * sin + baseZ * cos;

            float pulse = 1.0F + (float) Math.sin(rotationAngle * 2.0F) * 0.1F;
            float scale = crystal.size * alpha * pulse;

            stack.pushPose();
            stack.translate(finalX, height, finalZ);

            float angleToPlayer = (float) Math.atan2(finalX, finalZ);
            stack.mulPose(Axis.YP.rotationDegrees(angleToPlayer * 180.0F / (float) Math.PI));

            float distanceFromCenter = (float) Math.sqrt(finalX * finalX + finalZ * finalZ);
            float pitchAngle = (float) Math.atan2(height, distanceFromCenter) * 180.0F / (float) Math.PI;
            float heightThreshold = targetHeight * 0.5F;
            if (height > heightThreshold) {
                stack.mulPose(Axis.XP.rotationDegrees(-pitchAngle - 45.0F));
            } else {
                stack.mulPose(Axis.XP.rotationDegrees(-pitchAngle));
            }

            stack.scale(scale, scale, scale);
            drawCrystal(stack, filledConsumer, c1, alpha);

            stack.popPose();

            drawGlow(stack, glowConsumer, finalX, height, finalZ, scale * 1.5F, c1, alpha);
        }

        stack.popPose();
    }

    private void createCrystals() {
        crystals.clear();
        crystals.add(new Crystal(0.35F));
        crystals.add(new Crystal(0.35F));
        for (int i = 0; i < ORBIT_COUNT; i++) {
            crystals.add(new Crystal(0.35F));
        }
    }

    private void drawCrystal(PoseStack stack, VertexConsumer consumer, int color, float anim) {
        float s = 0.35F;
        float hPyramid = s * 1.2F;
        float baseRadius = s * 0.8F;

        Vector3f[] topVerts = new Vector3f[NUM_SIDES];
        Vector3f[] bottomVerts = new Vector3f[NUM_SIDES];
        for (int i = 0; i < NUM_SIDES; i++) {
            float angle = (float) (Math.PI * 2 * i / NUM_SIDES);
            float x = (float) (baseRadius * Math.cos(angle));
            float z = (float) (baseRadius * Math.sin(angle));
            topVerts[i] = new Vector3f(x, 0, z);
            bottomVerts[i] = new Vector3f(x, 0, z);
        }

        Vector3f vTop = new Vector3f(0, hPyramid, 0);
        Vector3f vBottom = new Vector3f(0, -hPyramid, 0);
        Matrix4f m = stack.last().pose();
        int alpha = (int) (anim * 255);

        for (int i = 0; i < NUM_SIDES; i++) {
            float gradientFactor = (float) i / NUM_SIDES;
            int topColor = getFaceColor(color, gradientFactor, 0);
            drawTriangle(m, consumer, vTop, topVerts[i], topVerts[(i + 1) % NUM_SIDES], withAlpha(topColor, alpha));
            int bottomColor = getFaceColor(color, gradientFactor, 1);
            drawTriangle(m, consumer, vBottom, bottomVerts[(i + 1) % NUM_SIDES], bottomVerts[i], withAlpha(bottomColor, alpha));
        }

        for (int i = 0; i < NUM_SIDES; i++) {
            float gradientFactor = (float) i / NUM_SIDES;
            int sideColor = getFaceColor(color, gradientFactor, 2);
            Vector3f v1 = topVerts[i];
            Vector3f v2 = topVerts[(i + 1) % NUM_SIDES];
            Vector3f v3 = bottomVerts[i];
            Vector3f v4 = bottomVerts[(i + 1) % NUM_SIDES];
            drawTriangle(m, consumer, v1, v2, v3, withAlpha(sideColor, alpha));
            drawTriangle(m, consumer, v2, v4, v3, withAlpha(sideColor, alpha));
        }
    }

    private void drawGlow(PoseStack stack, VertexConsumer consumer, float x, float y, float z, float size, int color, float anim) {
        int glowColor = withAlpha(color, (int) (anim * 60));
        stack.pushPose();
        stack.translate(x, y, z);

        Matrix4f m = stack.last().pose();
        consumer.addVertex(m, -size / 2, -size / 2, 0).setUv(0, 0).setColor(glowColor);
        consumer.addVertex(m, -size / 2, size / 2, 0).setUv(0, 1).setColor(glowColor);
        consumer.addVertex(m, size / 2, size / 2, 0).setUv(1, 1).setColor(glowColor);
        consumer.addVertex(m, size / 2, -size / 2, 0).setUv(1, 0).setColor(glowColor);

        stack.mulPose(Axis.YP.rotationDegrees(90.0F));
        m = stack.last().pose();
        consumer.addVertex(m, -size / 2, -size / 2, 0).setUv(0, 0).setColor(glowColor);
        consumer.addVertex(m, -size / 2, size / 2, 0).setUv(0, 1).setColor(glowColor);
        consumer.addVertex(m, size / 2, size / 2, 0).setUv(1, 1).setColor(glowColor);
        consumer.addVertex(m, size / 2, -size / 2, 0).setUv(1, 0).setColor(glowColor);

        stack.mulPose(Axis.XP.rotationDegrees(90.0F));
        m = stack.last().pose();
        consumer.addVertex(m, -size / 2, -size / 2, 0).setUv(0, 0).setColor(glowColor);
        consumer.addVertex(m, -size / 2, size / 2, 0).setUv(0, 1).setColor(glowColor);
        consumer.addVertex(m, size / 2, size / 2, 0).setUv(1, 1).setColor(glowColor);
        consumer.addVertex(m, size / 2, -size / 2, 0).setUv(1, 0).setColor(glowColor);

        stack.popPose();
    }

    private int getFaceColor(int baseColor, float gradientFactor, int faceType) {
        int r = (baseColor >> 16) & 255;
        int g = (baseColor >> 8) & 255;
        int b = baseColor & 255;

        float brightness;
        if (faceType == 0) {
            brightness = 1.25F + gradientFactor * 0.3F;
        } else if (faceType == 1) {
            brightness = 0.65F + gradientFactor * 0.2F;
        } else {
            brightness = 0.9F + 0.25F * (float) Math.sin(gradientFactor * Math.PI * 2.0);
        }
        brightness *= 0.75F + 0.25F * (float) Math.sin(gradientFactor * Math.PI * 2.0);

        r = Math.max(0, Math.min(255, (int) (r * brightness)));
        g = Math.max(0, Math.min(255, (int) (g * brightness)));
        b = Math.max(0, Math.min(255, (int) (b * brightness)));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private void drawTriangle(Matrix4f m, VertexConsumer consumer, Vector3f v1, Vector3f v2, Vector3f v3, int color) {
        consumer.addVertex(m, v1.x, v1.y, v1.z).setColor(color);
        consumer.addVertex(m, v2.x, v2.y, v2.z).setColor(color);
        consumer.addVertex(m, v3.x, v3.y, v3.z).setColor(color);
        consumer.addVertex(m, v3.x, v3.y, v3.z).setColor(color);
    }

    private float smoothStepEaseInOut(float t) {
        return t < 0.5F ? 4.0F * t * t * t : 1.0F - (float) Math.pow(-2.0F * t + 2.0F, 3.0) / 2.0F;
    }

    private static int lerpRed(int color, float t) {
        int a = (int) Mth.lerp(t, (color >> 24) & 255, 255);
        int r = (int) Mth.lerp(t, (color >> 16) & 255, 255);
        int g = (int) Mth.lerp(t, (color >> 8) & 255, 0);
        int b = (int) Mth.lerp(t, color & 255, 0);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (Mth.clamp(alpha, 0, 255) << 24);
    }

    private record Crystal(float size) {
    }
}
