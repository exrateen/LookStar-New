package dev.lookstar.client.module.impl.visual.wave;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.util.animation.AnimationMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;

import java.awt.*;

public class WaveEffect {
    private static final Minecraft mc = Minecraft.getInstance();
    private static final int TERRAIN_SEARCH_UP = 5;
    private static final int TERRAIN_SEARCH_DOWN = 6;
    private static final double SURFACE_OFFSET = 0.01;

    private final BlockPos center;
    private final long start;
    private final long durationMs;
    private final int maxRadius;
    private final float speedMul;

    public WaveEffect(BlockPos center, long durationMs, double radius, double speed) {
        this.center = center;
        this.start = System.currentTimeMillis();
        this.durationMs = durationMs;
        this.maxRadius = (int) Math.ceil(radius);
        this.speedMul = (float) speed;
    }

    public boolean isExpired() {
        return System.currentTimeMillis() - start > durationMs;
    }

    public void render(PoseStack matrices, Matrix4f combined, Vec3 camPos, WaveRenderer renderer, Color color1, Color color2, float fillAlpha, String shaderType) {
        if (mc.level == null) return;

        long time = System.currentTimeMillis() - start;
        float progress = time / (float) durationMs;
        float radiusNow = easeOutCubic(Math.min(1f, progress * speedMul)) * maxRadius;

        float globalAlpha = calculateGlobalAlpha(progress);
        float maxR2 = radiusNow * radiusNow;
        float minR2 = (radiusNow - 2.5f) * (radiusNow - 2.5f);

        var level = mc.level;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        int cx = center.getX();
        int cy = center.getY();
        int cz = center.getZ();
        int rendered = 0;

        for (int x = -maxRadius; x <= maxRadius && rendered < 400; x++) {
            for (int z = -maxRadius; z <= maxRadius && rendered < 400; z++) {
                double d2 = x * x + z * z;
                if (d2 > maxR2 || d2 < minR2) continue;

                Surface surface = findSurface(level, pos, cx + x, cy, cz + z);
                if (surface == null) continue;

                float dist = (float) Math.sqrt(d2);
                float alpha = 1f - Math.abs(dist - radiusNow) / 2.5f;
                if (alpha <= 0) continue;

                float waveT = dist / maxRadius;
                float pulse = (float) Math.sin((progress * Math.PI * 4) - waveT * 2);
                alpha *= (0.5f + (pulse + 1f) * 0.25f) * globalAlpha;
                if (alpha <= 0.02f) continue;

                Color c = lerp(color1, color2, waveT);

                BlockPos surfacePos = surface.pos();
                double top = surface.top() + SURFACE_OFFSET;
                double dx = surfacePos.getX() - camPos.x;
                double dy = surfacePos.getY() - camPos.y;
                double dz = surfacePos.getZ() - camPos.z;

                matrices.pushPose();
                matrices.translate(dx, dy + top, dz);

                renderer.renderBlock(new WaveRenderContext(matrices, combined, camPos, surfacePos, c, alpha, fillAlpha, shaderType, top, dx, dy, dz));

                matrices.popPose();
                rendered++;
            }
        }
    }

    private Surface findSurface(ClientLevel level, BlockPos.MutableBlockPos cursor, int x, int centerY, int z) {
        int topY = Math.min(level.getMaxY(), centerY + TERRAIN_SEARCH_UP);
        int bottomY = Math.max(level.getMinY(), centerY - TERRAIN_SEARCH_DOWN);

        for (int y = topY; y >= bottomY; y--) {
            cursor.set(x, y, z);

            BlockState state = level.getBlockState(cursor);
            if (state.isAir()) {
                continue;
            }

            VoxelShape shape = state.getShape(level, cursor);
            if (shape.isEmpty()) {
                continue;
            }

            double top = shape.max(Direction.Axis.Y);
            if (top <= 0.0) {
                continue;
            }

            BlockPos above = cursor.above();
            if (level.getBlockState(above).isRedstoneConductor(level, above)) {
                continue;
            }

            return new Surface(cursor.immutable(), top);
        }

        return null;
    }

    private float calculateGlobalAlpha(float progress) {
        float fadeIn = 0.15f;
        float fadeOut = 0.75f;
        if (progress < fadeIn) return progress / fadeIn;
        if (progress > fadeOut) return 1f - easeInCubic((progress - fadeOut) / (1f - fadeOut));
        return 1f;
    }

    private Color lerp(Color a, Color b, float t) {
        float s = (float) (Math.sin((t - 0.5f) * Math.PI) * 0.5f + 0.5f);
        return new Color((int) AnimationMath.lerp(a.getRed(), b.getRed(), s), (int) AnimationMath.lerp(a.getGreen(), b.getGreen(), s), (int) AnimationMath.lerp(a.getBlue(), b.getBlue(), s), (int) AnimationMath.lerp(a.getAlpha(), b.getAlpha(), s));
    }

    private float easeOutCubic(float x) {
        return 1f - (float) Math.pow(1f - x, 3);
    }

    private float easeInCubic(float x) {
        return x * x * x;
    }

    private record Surface(BlockPos pos, double top) {
    }
}


//package dev.lookstar.client.module.impl.visual.wave;
//
//import com.mojang.blaze3d.vertex.PoseStack;
//import net.minecraft.client.Minecraft;
//import net.minecraft.client.multiplayer.ClientLevel;
//import net.minecraft.core.BlockPos;
//import net.minecraft.core.Direction;
//import net.minecraft.world.level.block.state.BlockState;
//import net.minecraft.world.phys.Vec3;
//import net.minecraft.world.phys.shapes.VoxelShape;
//import org.joml.Matrix4f;
//
//import java.awt.*;
//
//public class WaveEffect {
//    private static final Minecraft mc = Minecraft.getInstance();
//    private static final int TERRAIN_SEARCH_UP = 5;
//    private static final int TERRAIN_SEARCH_DOWN = 6;
//    private static final double SURFACE_OFFSET = 0.01;
//
//    private final BlockPos center;
//    private final long start;
//    private final long durationMs;
//    private final int maxRadius;
//    private final float speedMul;
//
//    public WaveEffect(BlockPos center, long durationMs, double radius, double speed) {
//        this.center = center;
//        this.start = System.currentTimeMillis();
//        this.durationMs = durationMs;
//        this.maxRadius = (int) Math.ceil(radius);
//        this.speedMul = (float) speed;
//    }
//
//    public boolean isExpired() {
//        return System.currentTimeMillis() - start > durationMs;
//    }
//
//    public void render(PoseStack matrices, Matrix4f combined, Vec3 camPos, WaveRenderer renderer, Color color1, Color color2, float fillAlpha, String shaderType) {
//        if (mc.level == null) return;
//
//        long time = System.currentTimeMillis() - start;
//        float progress = time / (float) durationMs;
//        float radiusNow = easeOutCubic(Math.min(1f, progress * speedMul)) * maxRadius;
//
//        float globalAlpha = calculateGlobalAlpha(progress);
//        float maxR2 = radiusNow * radiusNow;
//        float minR2 = (radiusNow - 2.5f) * (radiusNow - 2.5f);
//
//        var level = mc.level;
//        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
//
//        int cx = center.getX();
//        int cy = center.getY();
//        int cz = center.getZ();
//        int rendered = 0;
//
//        for (int x = -maxRadius; x <= maxRadius && rendered < 400; x++) {
//            for (int z = -maxRadius; z <= maxRadius && rendered < 400; z++) {
//                double d2 = x * x + z * z;
//                if (d2 > maxR2 || d2 < minR2) continue;
//
//                Surface surface = findSurface(level, pos, cx + x, cy, cz + z);
//                if (surface == null) continue;
//
//                float dist = (float) Math.sqrt(d2);
//                float alpha = 1f - Math.abs(dist - radiusNow) / 2.5f;
//                if (alpha <= 0) continue;
//
//                float waveT = dist / maxRadius;
//                float pulse = (float) Math.sin((progress * Math.PI * 4) - waveT * 2);
//                alpha *= (0.5f + (pulse + 1f) * 0.25f) * globalAlpha;
//                if (alpha <= 0.02f) continue;
//
//                Color c = lerp(color1, color2, waveT);
//
//                BlockPos surfacePos = surface.pos();
//                double top = surface.top() + SURFACE_OFFSET;
//                double dx = surfacePos.getX() - camPos.x;
//                double dy = surfacePos.getY() - camPos.y;
//                double dz = surfacePos.getZ() - camPos.z;
//
//                matrices.pushPose();
//                matrices.translate(dx, dy + top, dz);
//
//                renderer.renderBlock(new WaveRenderContext(matrices, combined, camPos, surfacePos, c, alpha, fillAlpha, shaderType, top, dx, dy, dz));
//
//                matrices.popPose();
//                rendered++;
//            }
//        }
//    }
//
//    private Surface findSurface(ClientLevel level, BlockPos.MutableBlockPos cursor, int x, int centerY, int z) {
//        int topY = Math.min(level.getMaxY(), centerY + TERRAIN_SEARCH_UP);
//        int bottomY = Math.max(level.getMinY(), centerY - TERRAIN_SEARCH_DOWN);
//
//        for (int y = topY; y >= bottomY; y--) {
//            cursor.set(x, y, z);
//
//            BlockState state = level.getBlockState(cursor);
//            if (state.isAir()) {
//                continue;
//            }
//
//            VoxelShape shape = state.getShape(level, cursor);
//            if (shape.isEmpty()) {
//                continue;
//            }
//
//            double top = shape.max(Direction.Axis.Y);
//            if (top <= 0.0) {
//                continue;
//            }
//
//            BlockPos above = cursor.above();
//            if (level.getBlockState(above).isRedstoneConductor(level, above)) {
//                continue;
//            }
//
//            return new Surface(cursor.immutable(), top);
//        }
//
//        return null;
//    }
//
//    private float calculateGlobalAlpha(float progress) {
//        float fadeIn = 0.15f;
//        float fadeOut = 0.75f;
//        if (progress < fadeIn) return progress / fadeIn;
//        if (progress > fadeOut) return 1f - easeInCubic((progress - fadeOut) / (1f - fadeOut));
//        return 1f;
//    }
//
//    private Color lerp(Color a, Color b, float t) {
//        float s = (float) (Math.sin((t - 0.5f) * Math.PI) * 0.5f + 0.5f);
//        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * s), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * s), (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * s), (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * s));
//    }
//
//    private float easeOutCubic(float x) {
//        return 1f - (float) Math.pow(1f - x, 3);
//    }
//
//    private float easeInCubic(float x) {
//        return x * x * x;
//    }
//
//    private record Surface(BlockPos pos, double top) {
//    }
//}
