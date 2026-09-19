package dev.lookstar.client.module.impl.visual.targetesp;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lookstar.client.render.LookStarRenderPipelines;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.Random;
import java.util.function.Supplier;

public class CubeRenderer implements TargetESPRenderer {
    private static final Minecraft mc = Minecraft.getInstance();
    private static final Identifier GLOW_TEXTURE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/bloom/bloom_soft.png");

    private final Supplier<Float> sizeSupplier;
    private final Supplier<Float> spinSpeedSupplier;
    private final Supplier<Float> thicknessSupplier;
    private final Supplier<Boolean> hitColorSupplier;
    private final Supplier<Boolean> glowSupplier;

    private final Queue<CubeFragment> cubeFragments = new ArrayDeque<>();
    private final Random cubeRandom = new Random();

    private LivingEntity cubeTrackedTarget;
    private boolean cubeShattered;
    private int cubePrevHurtTime;
    private float cubeRotationY;
    private float cubeRotationX;
    private float cubeTargetY;
    private float cubeTargetX;
    private float cubeHitFlash;
    private long cubeLastUpdate = System.currentTimeMillis();
    private long cubeFragmentTime = 0L;
    private Vec3 cubeLastCenter;
    private float cubeLastHalf;
    private double cubeLastFeetY;
    private Matrix4f cubeMatrix = null;
    private int cubeColor = 0xFFFFFF;

    public CubeRenderer(Supplier<Float> sizeSupplier, Supplier<Float> spinSpeedSupplier,
                        Supplier<Float> thicknessSupplier, Supplier<Boolean> hitColorSupplier,
                        Supplier<Boolean> glowSupplier) {
        this.sizeSupplier = sizeSupplier;
        this.spinSpeedSupplier = spinSpeedSupplier;
        this.thicknessSupplier = thicknessSupplier;
        this.hitColorSupplier = hitColorSupplier;
        this.glowSupplier = glowSupplier;
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource provider, LivingEntity target,
                       float alpha, float hurtProgress, int c1, int c2, int c3) {
        if (alpha <= 0.001F || target == null || mc.player == null) return;
        if (!canSeeThroughGlass(target)) return;

        if (cubeTrackedTarget != target) {
            cubePrevHurtTime = target.hurtTime;
            cubeTrackedTarget = target;
            cubeShattered = false;
        }

        int hurt = target.hurtTime;
        if (hurt > cubePrevHurtTime) {
            int quartersY = 1 + cubeRandom.nextInt(3);
            int quartersX = cubeRandom.nextInt(2);
            float directionY = cubeRandom.nextBoolean() ? 1.0F : -1.0F;
            float directionX = cubeRandom.nextBoolean() ? 1.0F : -1.0F;
            cubeTargetY += directionY * 90.0F * quartersY;
            cubeTargetX += directionX * 90.0F * quartersX;
            cubeHitFlash = 1.0F;
        }
        cubePrevHurtTime = hurt;

        float appear = sineInOut(Mth.clamp(alpha, 0.0F, 1.0F));
        if (appear <= 0.001F) return;

        float entityWidth = target.getBbWidth();
        float entityHeight = target.getBbHeight();
        float half = (entityWidth * 0.5F + 0.08F) * sizeSupplier.get() * (0.55F + 0.45F * appear);
        Vec3 feetPos = target.position();
        Vec3 center = feetPos.add(0.0D, entityHeight * 0.5D, 0.0D);
        cubeLastCenter = center;
        cubeLastHalf = half;
        cubeLastFeetY = feetPos.y;

        long now = System.currentTimeMillis();
        float deltaTime = Mth.clamp((now - cubeLastUpdate) / 1000.0F, 0.0F, 0.1F);
        cubeLastUpdate = now;
        float ease = 1.0F - (float) Math.exp(-(6.0F + spinSpeedSupplier.get() * 3.0F) * deltaTime);
        cubeRotationY += (cubeTargetY - cubeRotationY) * ease;
        cubeRotationX += (cubeTargetX - cubeRotationX) * ease;
        if (Math.abs(cubeTargetY - cubeRotationY) < 0.05F) {
            cubeRotationY = cubeTargetY;
        }
        if (Math.abs(cubeTargetX - cubeRotationX) < 0.05F) {
            cubeRotationX = cubeTargetX;
        }
        cubeHitFlash = Math.max(0.0F, cubeHitFlash - deltaTime * 2.2F);

        int baseColor = c1;
        cubeColor = c1;
        int color = baseColor;
        if (hitColorSupplier.get() && cubeHitFlash > 0.0F) {
            color = blendCubeColor(baseColor, ColorUtil.getColor(255, 25, 25, 255), cubeHitFlash);
        }
        color = EspUtil.withAlpha(color, (int) (190 * appear));

        Quaternionf rotation = new Quaternionf()
                .rotateY((float) Math.toRadians(cubeRotationY))
                .rotateX((float) Math.toRadians(cubeRotationX));

        Vec3 camPos = mc.gameRenderer.getMainCamera().position();
        float coreHalf = getCubeDistanceScale(camPos, center.x, center.y, center.z)
                * thicknessSupplier.get() * 0.5F;

        stack.pushPose();
        stack.translate(0, entityHeight * 0.5F, 0);
        cubeMatrix = stack.last().pose();

        VertexConsumer consumer = provider.getBuffer(LookStarRenderPipelines.CUBE_FILLED);
        for (float[] arm : buildCubeArms(half)) {
            drawCubeEdgeBar(consumer, rotation, arm, coreHalf, color);
        }
        for (int sideX = -1; sideX <= 1; sideX += 2) {
            for (int sideY = -1; sideY <= 1; sideY += 2) {
                for (int sideZ = -1; sideZ <= 1; sideZ += 2) {
                    drawCornerCube(consumer, rotation, sideX * half, sideY * half, sideZ * half, coreHalf, color);
                }
            }
        }

        if (glowSupplier.get()) {
            renderGlow(stack, provider.getBuffer(LookStarRenderPipelines.ROMB_ESP_ALWAYS.apply(GLOW_TEXTURE)),
                    rotation, half, coreHalf, baseColor, appear);
        }

        stack.popPose();
    }

    @Override
    public void renderFragments(PoseStack stack, MultiBufferSource provider, float partialTicks) {
        Vec3 camPos = mc.gameRenderer.getMainCamera().position();

        LivingEntity trackedTarget = cubeTrackedTarget;
        if (trackedTarget != null) {
            boolean dead = trackedTarget.isRemoved() || !trackedTarget.isAlive();
            if (dead) {
                if (!cubeShattered && cubeLastCenter != null) {
                    shatterCube(cubeLastCenter, cubeLastHalf, cubeRotationY, cubeRotationX);
                    cubeShattered = true;
                }
                cubeShattered = true;
                cubeTrackedTarget = null;
                cubePrevHurtTime = 0;
                cubeLastCenter = null;
                cubeLastUpdate = System.currentTimeMillis();
            }
        }

        if (cubeFragments.isEmpty()) return;

        long now = System.currentTimeMillis();
        float dt;
        if (cubeFragmentTime == 0L) {
            cubeFragmentTime = now;
            dt = 1.0F / 20.0F;
        } else {
            dt = Mth.clamp((now - cubeFragmentTime) / 1000.0F, 0.0F, 0.1F);
            cubeFragmentTime = now;
        }
        float ticks = dt * 20.0F;

        for (CubeFragment fragment : cubeFragments) {
            fragment.previousCenter = fragment.center;
            fragment.previousOffset = new Vector3f(fragment.offset);
            fragment.center = fragment.center.add(
                    fragment.velocity.x * ticks,
                    fragment.velocity.y * ticks,
                    fragment.velocity.z * ticks);
            fragment.velocity = new Vec3(
                    fragment.velocity.x * Math.pow(0.98, ticks),
                    fragment.velocity.y - 0.028 * ticks,
                    fragment.velocity.z * Math.pow(0.98, ticks));

            if (fragment.center.y <= fragment.groundY && fragment.velocity.y < 0.0D) {
                fragment.center = new Vec3(fragment.center.x, fragment.groundY, fragment.center.z);
                fragment.velocity = new Vec3(
                        fragment.velocity.x * 0.55D,
                        -fragment.velocity.y * 0.38D,
                        fragment.velocity.z * 0.55D);
                fragment.angularSpeed *= 0.6F;
            }

            Quaternionf spin = new Quaternionf().rotateXYZ(
                    fragment.axis.x * fragment.angularSpeed * ticks,
                    fragment.axis.y * fragment.angularSpeed * ticks,
                    fragment.axis.z * fragment.angularSpeed * ticks);
            fragment.offset = spin.transform(new Vector3f(fragment.offset));
            fragment.age += ticks;
            if (fragment.age >= fragment.maxAge) {
                fragment.dead = true;
            }
        }
        cubeFragments.removeIf(f -> f.dead);

        int baseColor = cubeColor;
        Matrix4f fragmentMatrix = stack.last().pose();
        Matrix4f previousMatrix = cubeMatrix;
        cubeMatrix = fragmentMatrix;
        VertexConsumer consumer = provider.getBuffer(LookStarRenderPipelines.FILL_TYPE);
        for (CubeFragment fragment : cubeFragments) {
            float life = 1.0F - (float) fragment.age / Math.max(1, fragment.maxAge);
            float fade = life > 0.3F ? 1.0F : Math.max(0.0F, life / 0.3F);
            if (fade <= 0.0F) continue;

            double relativeX = fragment.center.x - camPos.x;
            double relativeY = fragment.center.y - camPos.y;
            double relativeZ = fragment.center.z - camPos.z;
            float coreHalf = getCubeDistanceScale(camPos, fragment.center.x, fragment.center.y, fragment.center.z)
                    * thicknessSupplier.get() * 0.5F;
            int color = EspUtil.withAlpha(baseColor, (int) (255.0F * fade));

            drawFragmentBar(consumer,
                    (float) (relativeX - fragment.offset.x), (float) (relativeY - fragment.offset.y), (float) (relativeZ - fragment.offset.z),
                    (float) (relativeX + fragment.offset.x), (float) (relativeY + fragment.offset.y), (float) (relativeZ + fragment.offset.z),
                    coreHalf, color);
        }
        cubeMatrix = previousMatrix;
    }

    private void renderGlow(PoseStack stack, VertexConsumer glowConsumer, Quaternionf rotation,
                            float half, float coreHalf, int baseColor, float appear) {
        Quaternionf cameraRotation = mc.gameRenderer.getMainCamera().rotation();
        int glowColor = EspUtil.withAlpha(baseColor, (int) (55 * 0.45F * appear));
        float glowSize = coreHalf * 5.0F;

        for (float[] arm : buildCubeArms(half)) {
            for (int index = 0; index <= 2; index++) {
                float progress = index * 0.5F;
                float localX = arm[0] + (arm[3] - arm[0]) * progress;
                float localY = arm[1] + (arm[4] - arm[1]) * progress;
                float localZ = arm[2] + (arm[5] - arm[2]) * progress;
                Vector3f point = rotation.transform(new Vector3f(localX, localY, localZ));
                drawGlowSprite(glowConsumer, stack, cameraRotation, point.x, point.y, point.z, glowSize, glowColor);
            }
        }
        for (int sideX = -1; sideX <= 1; sideX += 2) {
            for (int sideY = -1; sideY <= 1; sideY += 2) {
                for (int sideZ = -1; sideZ <= 1; sideZ += 2) {
                    Vector3f point = rotation.transform(new Vector3f(sideX * half, sideY * half, sideZ * half));
                    drawGlowSprite(glowConsumer, stack, cameraRotation,
                            point.x, point.y, point.z, glowSize * 1.2F, glowColor);
                }
            }
        }
    }

    private void drawGlowSprite(VertexConsumer consumer, PoseStack stack, Quaternionf cameraRotation,
                                float x, float y, float z, float size, int color) {
        stack.pushPose();
        stack.translate(x, y, z);
        stack.mulPose(cameraRotation);
        Matrix4f matrix = stack.last().pose();
        EspUtil.textureQuad(consumer, matrix, -size, -size, size, size, color);
        stack.popPose();
    }

    private void drawCubeEdgeBar(VertexConsumer consumer, Quaternionf rotation,
                                 float[] arm, float thickness, int color) {
        Vector3f start = new Vector3f(arm[0], arm[1], arm[2]);
        Vector3f end = new Vector3f(arm[3], arm[4], arm[5]);
        Vector3f direction = new Vector3f(end).sub(start);

        Vector3f firstNormal;
        Vector3f secondNormal;
        if (Math.abs(direction.x) > 1.0E-5F) {
            firstNormal = new Vector3f(0.0F, thickness, 0.0F);
            secondNormal = new Vector3f(0.0F, 0.0F, thickness);
        } else if (Math.abs(direction.y) > 1.0E-5F) {
            firstNormal = new Vector3f(thickness, 0.0F, 0.0F);
            secondNormal = new Vector3f(0.0F, 0.0F, thickness);
        } else {
            firstNormal = new Vector3f(thickness, 0.0F, 0.0F);
            secondNormal = new Vector3f(0.0F, thickness, 0.0F);
        }

        Vector3f start00 = cubeLocalToRelative(rotation, new Vector3f(start).sub(firstNormal).sub(secondNormal));
        Vector3f start10 = cubeLocalToRelative(rotation, new Vector3f(start).add(firstNormal).sub(secondNormal));
        Vector3f start11 = cubeLocalToRelative(rotation, new Vector3f(start).add(firstNormal).add(secondNormal));
        Vector3f start01 = cubeLocalToRelative(rotation, new Vector3f(start).sub(firstNormal).add(secondNormal));
        Vector3f end00 = cubeLocalToRelative(rotation, new Vector3f(end).sub(firstNormal).sub(secondNormal));
        Vector3f end10 = cubeLocalToRelative(rotation, new Vector3f(end).add(firstNormal).sub(secondNormal));
        Vector3f end11 = cubeLocalToRelative(rotation, new Vector3f(end).add(firstNormal).add(secondNormal));
        Vector3f end01 = cubeLocalToRelative(rotation, new Vector3f(end).sub(firstNormal).add(secondNormal));

        emitCubeBox(consumer, start00, start10, start11, start01, end00, end10, end11, end01, color, false);
    }

    private void drawCornerCube(VertexConsumer consumer, Quaternionf rotation,
                                float centerX, float centerY, float centerZ,
                                float thickness, int color) {
        Vector3f n000 = cubeLocalToRelative(rotation, new Vector3f(centerX - thickness, centerY - thickness, centerZ - thickness));
        Vector3f n100 = cubeLocalToRelative(rotation, new Vector3f(centerX + thickness, centerY - thickness, centerZ - thickness));
        Vector3f n110 = cubeLocalToRelative(rotation, new Vector3f(centerX + thickness, centerY + thickness, centerZ - thickness));
        Vector3f n010 = cubeLocalToRelative(rotation, new Vector3f(centerX - thickness, centerY + thickness, centerZ - thickness));
        Vector3f n001 = cubeLocalToRelative(rotation, new Vector3f(centerX - thickness, centerY - thickness, centerZ + thickness));
        Vector3f n101 = cubeLocalToRelative(rotation, new Vector3f(centerX + thickness, centerY - thickness, centerZ + thickness));
        Vector3f n111 = cubeLocalToRelative(rotation, new Vector3f(centerX + thickness, centerY + thickness, centerZ + thickness));
        Vector3f n011 = cubeLocalToRelative(rotation, new Vector3f(centerX - thickness, centerY + thickness, centerZ + thickness));

        faceCubeQuad(consumer, n000, n100, n110, n010, color);
        faceCubeQuad(consumer, n001, n011, n111, n101, color);
        faceCubeQuad(consumer, n000, n001, n101, n100, color);
        faceCubeQuad(consumer, n010, n110, n111, n011, color);
        faceCubeQuad(consumer, n000, n010, n011, n001, color);
        faceCubeQuad(consumer, n100, n101, n111, n110, color);
    }

    private Vector3f cubeLocalToRelative(Quaternionf rotation, Vector3f local) {
        return rotation.transform(local);
    }

    private void emitCubeBox(VertexConsumer consumer,
                             Vector3f start00, Vector3f start10, Vector3f start11, Vector3f start01,
                             Vector3f end00, Vector3f end10, Vector3f end11, Vector3f end01,
                             int color, boolean closedEnds) {
        if (cubeMatrix == null) return;
        faceCubeQuad(consumer, start00, end00, end10, start10, color);
        faceCubeQuad(consumer, start10, end10, end11, start11, color);
        faceCubeQuad(consumer, start11, end11, end01, start01, color);
        faceCubeQuad(consumer, start01, end01, end00, start00, color);
        if (closedEnds) {
            faceCubeQuad(consumer, start00, start10, start11, start01, color);
            faceCubeQuad(consumer, end00, end01, end11, end10, color);
        }
    }

    private void faceCubeQuad(VertexConsumer consumer,
                              Vector3f first, Vector3f second, Vector3f third, Vector3f fourth,
                              int color) {
        consumer.addVertex(cubeMatrix, first.x, first.y, first.z).setColor(color);
        consumer.addVertex(cubeMatrix, second.x, second.y, second.z).setColor(color);
        consumer.addVertex(cubeMatrix, third.x, third.y, third.z).setColor(color);
        consumer.addVertex(cubeMatrix, fourth.x, fourth.y, fourth.z).setColor(color);
    }

    private void shatterCube(Vec3 center, float half, float rotationY, float rotationX) {
        Quaternionf rotation = new Quaternionf()
                .rotateY((float) Math.toRadians(rotationY))
                .rotateX((float) Math.toRadians(rotationX));
        double groundY = cubeLastFeetY + 0.05D;

        for (float[] arm : buildCubeArms(half)) {
            Vector3f start = rotation.transform(new Vector3f(arm[0], arm[1], arm[2]));
            Vector3f end = rotation.transform(new Vector3f(arm[3], arm[4], arm[5]));
            Vec3 worldStart = center.add(start.x, start.y, start.z);
            Vec3 worldEnd = center.add(end.x, end.y, end.z);
            Vec3 fragmentCenter = worldStart.add(worldEnd).scale(0.5D);
            Vector3f offset = new Vector3f(
                    (float) (worldEnd.x - fragmentCenter.x),
                    (float) (worldEnd.y - fragmentCenter.y),
                    (float) (worldEnd.z - fragmentCenter.z)
            );

            Vec3 outward = fragmentCenter.subtract(center);
            if (outward.lengthSqr() < 1.0E-6D) {
                outward = new Vec3(cubeRandom.nextDouble() - 0.5D, 0.0D, cubeRandom.nextDouble() - 0.5D);
            }
            outward = outward.normalize();
            double speed = 0.12D + cubeRandom.nextDouble() * 0.14D;
            Vec3 velocity = outward.scale(speed).add(
                    (cubeRandom.nextDouble() - 0.5D) * 0.06D,
                    0.08D + cubeRandom.nextDouble() * 0.16D,
                    (cubeRandom.nextDouble() - 0.5D) * 0.06D
            );

            Vector3f axis = new Vector3f(
                    cubeRandom.nextFloat() - 0.5F,
                    cubeRandom.nextFloat() - 0.5F,
                    cubeRandom.nextFloat() - 0.5F
            );
            if (axis.lengthSquared() < 1.0E-6F) {
                axis.set(0.0F, 1.0F, 0.0F);
            }
            axis.normalize();
            float angularSpeed = 0.12F + cubeRandom.nextFloat() * 0.28F;
            int maxAge = 50 + cubeRandom.nextInt(30);
            cubeFragments.add(new CubeFragment(fragmentCenter, offset, velocity, axis, angularSpeed, groundY, maxAge));
        }
    }

    private void drawFragmentBar(VertexConsumer consumer, float startX, float startY, float startZ,
                                 float endX, float endY, float endZ, float thickness, int color) {
        Vector3f start = new Vector3f(startX, startY, startZ);
        Vector3f end = new Vector3f(endX, endY, endZ);
        Vector3f direction = new Vector3f(end).sub(start);
        if (direction.lengthSquared() < 1.0E-10F) {
            return;
        }
        direction.normalize();
        Vector3f reference = Math.abs(direction.y) < 0.99F
                ? new Vector3f(0.0F, 1.0F, 0.0F)
                : new Vector3f(1.0F, 0.0F, 0.0F);
        Vector3f firstNormal = new Vector3f();
        direction.cross(reference, firstNormal).normalize().mul(thickness);
        Vector3f secondNormal = new Vector3f();
        direction.cross(firstNormal, secondNormal).normalize().mul(thickness);

        Vector3f start00 = new Vector3f(start).sub(firstNormal).sub(secondNormal);
        Vector3f start10 = new Vector3f(start).add(firstNormal).sub(secondNormal);
        Vector3f start11 = new Vector3f(start).add(firstNormal).add(secondNormal);
        Vector3f start01 = new Vector3f(start).sub(firstNormal).add(secondNormal);
        Vector3f end00 = new Vector3f(end).sub(firstNormal).sub(secondNormal);
        Vector3f end10 = new Vector3f(end).add(firstNormal).sub(secondNormal);
        Vector3f end11 = new Vector3f(end).add(firstNormal).add(secondNormal);
        Vector3f end01 = new Vector3f(end).sub(firstNormal).add(secondNormal);
        emitCubeBox(consumer, start00, start10, start11, start01, end00, end10, end11, end01, color, true);
    }

    private float getCubeDistanceScale(Vec3 cameraPos, double worldX, double worldY, double worldZ) {
        double deltaX = worldX - cameraPos.x;
        double deltaY = worldY - cameraPos.y;
        double deltaZ = worldZ - cameraPos.z;
        double distance = Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
        return (float) Math.max(0.1D, distance * 0.007D);
    }

    private boolean canSeeThroughGlass(LivingEntity target) {
        if (mc.level == null || mc.player == null) return false;
        var result = mc.level.clip(new ClipContext(
                mc.player.getEyePosition(),
                target.getEyePosition(),
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                mc.player
        ));
        if (result.getType() == HitResult.Type.BLOCK) {
            var state = mc.level.getBlockState(result.getBlockPos());
            return state.getBlock() instanceof TransparentBlock;
        }
        return result.getType() != HitResult.Type.BLOCK;
    }

    private int blendCubeColor(int first, int second, float factor) {
        float clampedFactor = Mth.clamp(factor, 0.0F, 1.0F);
        int firstRed = (first >> 16) & 0xFF;
        int firstGreen = (first >> 8) & 0xFF;
        int firstBlue = first & 0xFF;
        int firstAlpha = (first >> 24) & 0xFF;
        int secondRed = (second >> 16) & 0xFF;
        int secondGreen = (second >> 8) & 0xFF;
        int secondBlue = second & 0xFF;
        int secondAlpha = (second >> 24) & 0xFF;
        int red = (int) (firstRed + (secondRed - firstRed) * clampedFactor);
        int green = (int) (firstGreen + (secondGreen - firstGreen) * clampedFactor);
        int blue = (int) (firstBlue + (secondBlue - firstBlue) * clampedFactor);
        int alpha = (int) (firstAlpha + (secondAlpha - firstAlpha) * clampedFactor);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    private float sineInOut(float t) {
        return 0.5F - 0.5F * (float) Math.cos(Math.PI * t);
    }

    private static float[][] buildCubeArms(float half) {
        float armLength = half * 0.46F;
        float inner = half - armLength;
        float[][] arms = new float[24][];
        int index = 0;
        for (int sideX = -1; sideX <= 1; sideX += 2) {
            for (int sideY = -1; sideY <= 1; sideY += 2) {
                for (int sideZ = -1; sideZ <= 1; sideZ += 2) {
                    float cornerX = sideX * half;
                    float cornerY = sideY * half;
                    float cornerZ = sideZ * half;
                    arms[index++] = new float[]{cornerX, cornerY, cornerZ, sideX * inner, cornerY, cornerZ};
                    arms[index++] = new float[]{cornerX, cornerY, cornerZ, cornerX, sideY * inner, cornerZ};
                    arms[index++] = new float[]{cornerX, cornerY, cornerZ, cornerX, cornerY, sideZ * inner};
                }
            }
        }
        return arms;
    }

    private static final class CubeFragment {
        Vec3 previousCenter;
        Vec3 center;
        Vector3f previousOffset;
        Vector3f offset;
        Vec3 velocity;
        Vector3f axis;
        float angularSpeed;
        double groundY;
        int maxAge;
        float age;
        boolean dead;

        CubeFragment(Vec3 center, Vector3f offset, Vec3 velocity, Vector3f axis,
                     float angularSpeed, double groundY, int maxAge) {
            this.previousCenter = center;
            this.center = center;
            this.previousOffset = new Vector3f(offset);
            this.offset = offset;
            this.velocity = velocity;
            this.axis = axis;
            this.angularSpeed = angularSpeed;
            this.groundY = groundY;
            this.maxAge = maxAge;
        }
    }
}