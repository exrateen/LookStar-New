package dev.lookstar.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.render.LookStarRenderPipelines;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.Tuple;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class WorldRenderQueue {
    private static final int CIRCLE_SEGMENTS = 90;
    private static final float[] CIRCLE_COS = new float[CIRCLE_SEGMENTS + 1];
    private static final float[] CIRCLE_SIN = new float[CIRCLE_SEGMENTS + 1];
    private static final float[] CIRCLE_GRADIENT = new float[CIRCLE_SEGMENTS + 1];

    static {
        for (int i = 0; i <= CIRCLE_SEGMENTS; i++) {
            double angle = i * Math.PI * 2.0 / CIRCLE_SEGMENTS;
            CIRCLE_COS[i] = (float) Math.cos(angle);
            CIRCLE_SIN[i] = (float) Math.sin(angle);
            float t = (float) i / CIRCLE_SEGMENTS;
            CIRCLE_GRADIENT[i] = (float) (0.5 - 0.5 * Math.cos(t * Math.PI * 2));
        }
    }

    private static final LineBatch LINE_DEPTH = new LineBatch();
    private static final LineBatch LINE = new LineBatch();
    private static final QuadBatch QUAD_DEPTH = new QuadBatch();
    private static final QuadBatch QUAD = new QuadBatch();
    private static final GradientBatch GRADIENT_QUAD = new GradientBatch();
    private static final GradientBatch GRADIENT_QUAD_DEPTH = new GradientBatch();
    public static final Matrix4f lastProjMat = new Matrix4f();
    public static final Matrix4f lastModMat = new Matrix4f();
    public static final Matrix4f lastWorldSpaceMatrix = new Matrix4f();
    private static final Minecraft mc = Minecraft.getInstance();
    private static final Vector3f LINE_NORMAL = new Vector3f();
    private static final Map<VoxelShape, Tuple<List<AABB>, float[]>> SHAPE_OUTLINES = new HashMap<>();
    private static final Map<VoxelShape, List<AABB>> SHAPE_BOXES = new HashMap<>();
    public static PoseStack.Pose lastWorldSpaceEntry = new PoseStack().last();
    public static float lastTickDelta = 1.0F;
    public static Vec3 lastCameraPos = Vec3.ZERO;
    public static Quaternionf lastCameraRotation = new Quaternionf();
    private static float espValue = 1.0F;
    private static float espSpeed = 1.0F;
    private static float prevEspValue;
    private static float circleStep;
    private static boolean flipSpeed;
    private static double smoothY = 0;
    private static double smoothY2 = 0;

    private WorldRenderQueue() {
        throw new java.lang.UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static void updateTargetEsp(float deltaTime) {
        prevEspValue = espValue;
        espValue += espSpeed * deltaTime;
        if (espSpeed > 25) flipSpeed = true;
        if (espSpeed < -25) flipSpeed = false;
        espSpeed = flipSpeed ? espSpeed - 0.5F * deltaTime : espSpeed + 0.5F * deltaTime;
        circleStep += 0.06F * deltaTime;
    }

    public static void updateTargetEsp() {
        updateTargetEsp(1.0F);
    }

    public static void quad(VertexConsumer vc, Matrix4f mat, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4, float r, float g, float b, float a) {
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setNormal(0.0F, 1.0F, 0.0F);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a).setNormal(0.0F, 1.0F, 0.0F);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a).setNormal(0.0F, 1.0F, 0.0F);
        vc.addVertex(mat, x4, y4, z4).setColor(r, g, b, a).setNormal(0.0F, 1.0F, 0.0F);
    }

    public static void texturedQuad(Matrix4f matrix, VertexConsumer buffer, float size, int color) {
        texturedQuad(matrix, buffer, size, color, 0.0F);
    }

    public static void texturedQuad(Matrix4f matrix, VertexConsumer buffer, float size, int color, float offset) {
        float h = size / 2.0F;
        buffer.addVertex(matrix, -h, -h, offset).setUv(0, 0).setColor(color);
        buffer.addVertex(matrix, h, -h, offset).setUv(1, 0).setColor(color);
        buffer.addVertex(matrix, h, h, offset).setUv(1, 1).setColor(color);
        buffer.addVertex(matrix, -h, h, offset).setUv(0, 1).setColor(color);
    }

    private static double easeInOutSine(double t) {
        return -(Math.cos(Math.PI * t) - 1) / 2;
    }

    public static void onWorldRender(WorldRenderEvent e) {
        if (mc.level == null || mc.player == null) return;
        if (!hasPendingGeometry()) return;
        PoseStack matrices = e.getStack();
        MultiBufferSource.BufferSource immediate = mc.renderBuffers().bufferSource();
        Vec3 cameraPos = lastCameraPos;
        renderGradientQuads(matrices, immediate, cameraPos);
        renderQuads(matrices, immediate, cameraPos);
        renderLines(matrices, immediate, cameraPos);
        immediate.endBatch();
    }

    private static boolean hasPendingGeometry() {
        return !LINE.isEmpty() || !LINE_DEPTH.isEmpty() || !QUAD.isEmpty() || !QUAD_DEPTH.isEmpty() || !GRADIENT_QUAD.isEmpty() || !GRADIENT_QUAD_DEPTH.isEmpty();
    }

    private static void renderLines(PoseStack matrices, MultiBufferSource.BufferSource immediate, Vec3 cameraPos) {
        if (LINE.isEmpty() && LINE_DEPTH.isEmpty()) return;
        if (!LINE.isEmpty()) {
            VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_LINES_NO_DEPTH);
            drawLineVertices(matrices, buffer, LINE, cameraPos);
        }
        if (!LINE_DEPTH.isEmpty()) {
            VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_LINES);
            drawLineVertices(matrices, buffer, LINE_DEPTH, cameraPos);
        }
        LINE.clear();
        LINE_DEPTH.clear();
    }

    private static void drawLineVertices(PoseStack matrices, VertexConsumer buffer, LineBatch batch, Vec3 cameraPos) {
        float camX = (float) cameraPos.x;
        float camY = (float) cameraPos.y;
        float camZ = (float) cameraPos.z;
        for (int i = 0; i < batch.count; i++) {
            int c = i * 6;
            float x1 = batch.coords[c] - camX;
            float y1 = batch.coords[c + 1] - camY;
            float z1 = batch.coords[c + 2] - camZ;
            float x2 = batch.coords[c + 3] - camX;
            float y2 = batch.coords[c + 4] - camY;
            float z2 = batch.coords[c + 5] - camZ;
            float nx = x1 - x2;
            float ny = y1 - y2;
            float nz = z1 - z2;
            float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
            if (length < 1.0E-4F) {
                LINE_NORMAL.set(0.0F, 1.0F, 0.0F);
            } else {
                LINE_NORMAL.set(nx / length, ny / length, nz / length);
            }
            PoseStack.Pose entry = batch.entries[i] != null ? batch.entries[i] : matrices.last();
            buffer.addVertex(entry, x1, y1, z1).setColor(batch.colorStart[i]).setNormal(entry, LINE_NORMAL).setLineWidth(batch.widths[i]);
            buffer.addVertex(entry, x2, y2, z2).setColor(batch.colorEnd[i]).setNormal(entry, LINE_NORMAL).setLineWidth(batch.widths[i]);
        }
    }

    private static void renderQuads(PoseStack matrices, MultiBufferSource.BufferSource immediate, Vec3 cameraPos) {
        if (QUAD.isEmpty() && QUAD_DEPTH.isEmpty()) return;
        if (!QUAD.isEmpty()) {
            VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_QUADS_NO_DEPTH);
            drawQuadVertices(matrices, buffer, QUAD, cameraPos);
        }
        if (!QUAD_DEPTH.isEmpty()) {
            VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_QUADS);
            drawQuadVertices(matrices, buffer, QUAD_DEPTH, cameraPos);
        }
        QUAD.clear();
        QUAD_DEPTH.clear();
    }

    private static void drawQuadVertices(PoseStack matrices, VertexConsumer buffer, QuadBatch batch, Vec3 cameraPos) {
        float camX = (float) cameraPos.x;
        float camY = (float) cameraPos.y;
        float camZ = (float) cameraPos.z;
        for (int i = 0; i < batch.count; i++) {
            int c = i * 12;
            PoseStack.Pose entry = batch.entries[i] != null ? batch.entries[i] : matrices.last();
            buffer.addVertex(entry, batch.coords[c] - camX, batch.coords[c + 1] - camY, batch.coords[c + 2] - camZ).setColor(batch.colors[i]);
            buffer.addVertex(entry, batch.coords[c + 3] - camX, batch.coords[c + 4] - camY, batch.coords[c + 5] - camZ).setColor(batch.colors[i]);
            buffer.addVertex(entry, batch.coords[c + 6] - camX, batch.coords[c + 7] - camY, batch.coords[c + 8] - camZ).setColor(batch.colors[i]);
            buffer.addVertex(entry, batch.coords[c + 9] - camX, batch.coords[c + 10] - camY, batch.coords[c + 11] - camZ).setColor(batch.colors[i]);
        }
    }

    private static void renderGradientQuads(PoseStack matrices, MultiBufferSource.BufferSource immediate, Vec3 cameraPos) {
        if (GRADIENT_QUAD.isEmpty() && GRADIENT_QUAD_DEPTH.isEmpty()) return;
        if (!GRADIENT_QUAD.isEmpty()) {
            VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_QUADS_NO_DEPTH);
            drawGradientQuadVertices(matrices, buffer, GRADIENT_QUAD, cameraPos);
        }
        if (!GRADIENT_QUAD_DEPTH.isEmpty()) {
            VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_QUADS);
            drawGradientQuadVertices(matrices, buffer, GRADIENT_QUAD_DEPTH, cameraPos);
        }
        GRADIENT_QUAD.clear();
        GRADIENT_QUAD_DEPTH.clear();
    }

    private static void drawGradientQuadVertices(PoseStack matrices, VertexConsumer buffer, GradientBatch batch, Vec3 cameraPos) {
        float camX = (float) cameraPos.x;
        float camY = (float) cameraPos.y;
        float camZ = (float) cameraPos.z;
        PoseStack.Pose entry = matrices.last();
        for (int i = 0; i < batch.count; i++) {
            int c = i * 12;
            int k = i * 4;
            buffer.addVertex(entry, batch.coords[c] - camX, batch.coords[c + 1] - camY, batch.coords[c + 2] - camZ).setColor(batch.colors[k]);
            buffer.addVertex(entry, batch.coords[c + 3] - camX, batch.coords[c + 4] - camY, batch.coords[c + 5] - camZ).setColor(batch.colors[k + 1]);
            buffer.addVertex(entry, batch.coords[c + 6] - camX, batch.coords[c + 7] - camY, batch.coords[c + 8] - camZ).setColor(batch.colors[k + 2]);
            buffer.addVertex(entry, batch.coords[c + 9] - camX, batch.coords[c + 10] - camY, batch.coords[c + 11] - camZ).setColor(batch.colors[k + 3]);
        }
    }

    public static void drawCircle(PoseStack matrix, LivingEntity lastTarget, float anim, float red, int baseColor1, int baseColor2) {
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float rt = mc.getDeltaTracker().getRealtimeDeltaTicks();
        Vec3 targetPos = lastTarget.getPosition(pt);
        float hitEffect = Math.min(red * 2.0F, 1.0F);
        float distanceMultiplier = 1.0F + (float) Math.sin(hitEffect * Math.PI) * 0.18F;
        float entityWidth = lastTarget.getBbWidth() * distanceMultiplier;
        float entityHeight = lastTarget.getBbHeight();
        circleStep += 0.07F * rt;
        double targetY = smoothSinAnimation(circleStep) * entityHeight;
        double targetY2 = smoothSinAnimation(circleStep - 0.35) * entityHeight;
        smoothY = lerp(smoothY, targetY, 1.0F - (float) Math.exp(-0.15F * rt));
        smoothY2 = lerp(smoothY2, targetY2, 1.0F - (float) Math.exp(-0.12F * rt));
        int color1 = ColorUtil.multRed(baseColor1, 1 + red * 125);
        int color2 = ColorUtil.multRed(baseColor2, 1 + red * 125);
        double px = targetPos.x;
        double py = targetPos.y;
        double pz = targetPos.z;
        for (int i = 0; i < CIRCLE_SEGMENTS; i++) {
            float gradientT = CIRCLE_GRADIENT[i];
            float gradientTNext = CIRCLE_GRADIENT[i + 1];
            int currentColor = ColorUtil.lerpColor(color1, color2, gradientT);
            int nextColor = ColorUtil.lerpColor(color1, color2, gradientTNext);
            int brightColor = ColorUtil.multAlpha(currentColor, 0.8F * anim);
            int brightColorNext = ColorUtil.multAlpha(nextColor, 0.8F * anim);
            int fadeColor = currentColor & 0x00FFFFFF;
            int fadeColorNext = nextColor & 0x00FFFFFF;
            double x1 = CIRCLE_COS[i] * entityWidth;
            double z1 = CIRCLE_SIN[i] * entityWidth;
            double x2 = CIRCLE_COS[i + 1] * entityWidth;
            double z2 = CIRCLE_SIN[i + 1] * entityWidth;
            drawGradientQuad(px + x1, py + smoothY, pz + z1, px + x2, py + smoothY, pz + z2, px + x2, py + smoothY2, pz + z2, px + x1, py + smoothY2, pz + z1, brightColor, brightColorNext, fadeColorNext, fadeColor, true);
            drawGradientQuad(px + x1, py + smoothY2, pz + z1, px + x2, py + smoothY2, pz + z2, px + x2, py + smoothY, pz + z2, px + x1, py + smoothY, pz + z1, fadeColor, fadeColorNext, brightColorNext, brightColor, true);
            int circleColor = ColorUtil.multAlpha(currentColor, anim);
            int circleColorNext = ColorUtil.multAlpha(nextColor, anim);
            drawLineGradient(px + x1, py + smoothY, pz + z1, px + x2, py + smoothY, pz + z2, circleColor, circleColorNext, 3.0F, true);
        }
    }

    public static void drawRadiusCircle(Vec3 center, float radius, int color) {
        if (mc.player == null) return;
        double baseY = center.y;
        int fillColor = ColorUtil.multAlpha(color, 0.25F);
        int radiusInt = (int) Math.ceil(radius) + 1;
        double radiusSq = (double) radius * radius;
        for (int dx = -radiusInt; dx <= radiusInt; dx++) {
            for (int dz = -radiusInt; dz <= radiusInt; dz++) {
                boolean hasCornerInside = false;
                boolean hasCornerOutside = false;
                for (double ox = -0.5; ox <= 0.5; ox += 1.0) {
                    for (double oz = -0.5; oz <= 0.5; oz += 1.0) {
                        double cx = dx + ox;
                        double cz = dz + oz;
                        if (cx * cx + cz * cz <= radiusSq) {
                            hasCornerInside = true;
                        } else {
                            hasCornerOutside = true;
                        }
                    }
                }
                if (hasCornerInside && hasCornerOutside) {
                    double x = center.x + dx;
                    double z = center.z + dz;
                    drawBoxWithCross(x - 0.5, baseY, z - 0.5, x + 0.5, baseY + 1, z + 0.5, color, fillColor, 2.0F);
                }
            }
        }
    }

    private static double smoothSinAnimation(double step) {
        return Math.sin(step) * 0.5 + 0.5;
    }

    public static void drawBoxWithCross(AABB box, int lineColor, int fillColor, float lineWidth) {
        double x1 = box.minX;
        double y1 = box.minY;
        double z1 = box.minZ;
        double x2 = box.maxX;
        double y2 = box.maxY;
        double z2 = box.maxZ;
        emitBoxFaces(null, x1, y1, z1, x2, y2, z2, fillColor, false, false);
        emitBoxEdges(null, x1, y1, z1, x2, y2, z2, lineColor, lineWidth, false);
        emitBoxCrosses(null, x1, y1, z1, x2, y2, z2, lineColor, lineWidth, false);
    }

    private static void drawBoxWithCross(double x1, double y1, double z1, double x2, double y2, double z2, int lineColor, int fillColor, float lineWidth) {
        emitBoxFaces(null, x1, y1, z1, x2, y2, z2, fillColor, false, false);
        emitBoxEdges(null, x1, y1, z1, x2, y2, z2, lineColor, lineWidth, false);
        emitBoxCrosses(null, x1, y1, z1, x2, y2, z2, lineColor, lineWidth, false);
    }

    public static void drawBoxWithCrossFull(AABB box, int lineColor, int fillColor, float lineWidth) {
        double x1 = box.minX;
        double y1 = box.minY;
        double z1 = box.minZ;
        double x2 = box.maxX;
        double y2 = box.maxY;
        double z2 = box.maxZ;
        emitBoxFaces(null, x1, y1, z1, x2, y2, z2, fillColor, false, false);
        emitBoxFaces(null, x1, y1, z1, x2, y2, z2, fillColor, false, true);
        emitBoxEdges(null, x1, y1, z1, x2, y2, z2, lineColor, lineWidth, false);
        emitBoxCrosses(null, x1, y1, z1, x2, y2, z2, lineColor, lineWidth, false);
    }

    private static void emitBoxFaces(PoseStack.Pose entry, double x1, double y1, double z1, double x2, double y2, double z2, int fillColor, boolean depth, boolean reversed) {
        if (!reversed) {
            drawQuad(entry, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, fillColor, depth);
            drawQuad(entry, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, fillColor, depth);
            drawQuad(entry, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, fillColor, depth);
            drawQuad(entry, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, fillColor, depth);
            drawQuad(entry, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, fillColor, depth);
            drawQuad(entry, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1, fillColor, depth);
        } else {
            drawQuad(entry, x1, y1, z2, x2, y1, z2, x2, y1, z1, x1, y1, z1, fillColor, depth);
            drawQuad(entry, x2, y1, z1, x2, y2, z1, x1, y2, z1, x1, y1, z1, fillColor, depth);
            drawQuad(entry, x2, y1, z2, x2, y2, z2, x2, y2, z1, x2, y1, z1, fillColor, depth);
            drawQuad(entry, x1, y2, z2, x2, y2, z2, x2, y1, z2, x1, y1, z2, fillColor, depth);
            drawQuad(entry, x1, y2, z1, x1, y2, z2, x1, y1, z2, x1, y1, z1, fillColor, depth);
            drawQuad(entry, x2, y2, z1, x2, y2, z2, x1, y2, z2, x1, y2, z1, fillColor, depth);
        }
    }

    private static void emitBoxEdges(PoseStack.Pose entry, double x1, double y1, double z1, double x2, double y2, double z2, int color, float width, boolean depth) {
        drawLine(entry, x1, y1, z1, x2, y1, z1, color, width, depth);
        drawLine(entry, x2, y1, z1, x2, y1, z2, color, width, depth);
        drawLine(entry, x2, y1, z2, x1, y1, z2, color, width, depth);
        drawLine(entry, x1, y1, z2, x1, y1, z1, color, width, depth);
        drawLine(entry, x1, y1, z2, x1, y2, z2, color, width, depth);
        drawLine(entry, x1, y1, z1, x1, y2, z1, color, width, depth);
        drawLine(entry, x2, y1, z2, x2, y2, z2, color, width, depth);
        drawLine(entry, x2, y1, z1, x2, y2, z1, color, width, depth);
        drawLine(entry, x1, y2, z1, x2, y2, z1, color, width, depth);
        drawLine(entry, x2, y2, z1, x2, y2, z2, color, width, depth);
        drawLine(entry, x2, y2, z2, x1, y2, z2, color, width, depth);
        drawLine(entry, x1, y2, z2, x1, y2, z1, color, width, depth);
    }

    private static void emitBoxCrosses(PoseStack.Pose entry, double x1, double y1, double z1, double x2, double y2, double z2, int lineColor, float lineWidth, boolean depth) {
        int crossColor = ColorUtil.multAlpha(lineColor, 0.6F);
        float crossWidth = lineWidth * 0.8F;
        drawLine(entry, x1, y1, z1, x2, y1, z2, crossColor, crossWidth, depth);
        drawLine(entry, x2, y1, z1, x1, y1, z2, crossColor, crossWidth, depth);
        drawLine(entry, x1, y2, z1, x2, y2, z2, crossColor, crossWidth, depth);
        drawLine(entry, x2, y2, z1, x1, y2, z2, crossColor, crossWidth, depth);
        drawLine(entry, x1, y1, z1, x2, y2, z1, crossColor, crossWidth, depth);
        drawLine(entry, x2, y1, z1, x1, y2, z1, crossColor, crossWidth, depth);
        drawLine(entry, x1, y1, z2, x2, y2, z2, crossColor, crossWidth, depth);
        drawLine(entry, x2, y1, z2, x1, y2, z2, crossColor, crossWidth, depth);
        drawLine(entry, x1, y1, z1, x1, y2, z2, crossColor, crossWidth, depth);
        drawLine(entry, x1, y1, z2, x1, y2, z1, crossColor, crossWidth, depth);
        drawLine(entry, x2, y1, z1, x2, y2, z2, crossColor, crossWidth, depth);
        drawLine(entry, x2, y1, z2, x2, y2, z1, crossColor, crossWidth, depth);
    }

    public static void drawPlastShape(BlockPos playerPos, Vec3 smooth, int lineColor, int fillColor) {
        if (mc.player == null) return;
        float yaw = Mth.wrapDegrees(mc.player.getYRot());
        if (Math.abs(mc.player.getXRot()) > 60) {
            BlockPos blockPos = playerPos.above().relative(mc.player.getNearestViewDirection(), 3);
            Vec3 pos1 = Vec3.atLowerCornerOf(blockPos.east(3).south(3).below()).add(smooth);
            Vec3 pos2 = Vec3.atLowerCornerOf(blockPos.west(2).north(2).above()).add(smooth);
            drawBoxWithCrossFull(new AABB(pos1, pos2), lineColor, fillColor, 3);
        } else if (yaw <= -157.5F || yaw >= 157.5F) {
            BlockPos blockPos = playerPos.north(3).above();
            Vec3 pos1 = Vec3.atLowerCornerOf(blockPos.below(2).east(3)).add(smooth);
            Vec3 pos2 = Vec3.atLowerCornerOf(blockPos.above(3).west(2).south(2)).add(smooth);
            drawBoxWithCrossFull(new AABB(pos1, pos2), lineColor, fillColor, 3);
        } else if (yaw <= -112.5F) {
            drawSidePlast(playerPos.east(5).south().below(), smooth, lineColor, fillColor, -1, true);
        } else if (yaw <= -67.5F) {
            BlockPos blockPos = playerPos.east(2).above();
            Vec3 pos1 = Vec3.atLowerCornerOf(blockPos.below(2).south(3)).add(smooth);
            Vec3 pos2 = Vec3.atLowerCornerOf(blockPos.above(3).north(2).east(2)).add(smooth);
            drawBoxWithCrossFull(new AABB(pos1, pos2), lineColor, fillColor, 3);
        } else if (yaw <= -22.5F) {
            drawSidePlast(playerPos.east(5).below(), smooth, lineColor, fillColor, 1, false);
        } else if (yaw >= -22.5 && yaw <= 22.5) {
            BlockPos blockPos = playerPos.south(2).above();
            Vec3 pos1 = Vec3.atLowerCornerOf(blockPos.below(2).east(3)).add(smooth);
            Vec3 pos2 = Vec3.atLowerCornerOf(blockPos.above(3).west(2).south(2)).add(smooth);
            drawBoxWithCrossFull(new AABB(pos1, pos2), lineColor, fillColor, 3);
        } else if (yaw <= 67.5F) {
            drawSidePlast(playerPos.west(4).below(), smooth, lineColor, fillColor, 1, true);
        } else if (yaw <= 112.5F) {
            BlockPos blockPos = playerPos.west(3).above();
            Vec3 pos1 = Vec3.atLowerCornerOf(blockPos.below(2).south(3)).add(smooth);
            Vec3 pos2 = Vec3.atLowerCornerOf(blockPos.above(3).north(2).east(2)).add(smooth);
            drawBoxWithCrossFull(new AABB(pos1, pos2), lineColor, fillColor, 3);
        } else if (yaw <= 157.5F) {
            drawSidePlast(playerPos.west(4).south().below(), smooth, lineColor, fillColor, -1, false);
        }
    }

    private static void drawSidePlast(BlockPos blockPos, Vec3 smooth, int lineColor, int fillColor, int i, boolean ff) {
        Vec3 vec3d = Vec3.atLowerCornerOf(blockPos).add(smooth);
        int crossColor = ColorUtil.multAlpha(lineColor, 0.6F);
        double bx = vec3d.x;
        double by = vec3d.y;
        double bz = vec3d.z;
        float x = ff ? i : -i;
        double[] px = new double[19];
        double[] py = new double[19];
        double[] pz = new double[19];
        int idx = 0;
        double cx = bx;
        double cy = by;
        double cz = bz;
        px[idx] = cx;
        py[idx] = cy;
        pz[idx] = cz;
        idx++;
        cx += x;
        px[idx] = cx;
        py[idx] = cy;
        pz[idx] = cz;
        idx++;
        for (int f = 0; f < 4; f++) {
            cz += i;
            px[idx] = cx;
            py[idx] = cy;
            pz[idx] = cz;
            idx++;
            cx += x;
            px[idx] = cx;
            py[idx] = cy;
            pz[idx] = cz;
            idx++;
        }
        cz += i;
        px[idx] = cx;
        py[idx] = cy;
        pz[idx] = cz;
        idx++;
        cx += x * -2;
        px[idx] = cx;
        py[idx] = cy;
        pz[idx] = cz;
        idx++;
        for (int f = 0; f < 3; f++) {
            cz += i * -1;
            px[idx] = cx;
            py[idx] = cy;
            pz[idx] = cz;
            idx++;
            cx += x * -1;
            px[idx] = cx;
            py[idx] = cy;
            pz[idx] = cz;
            idx++;
        }
        cz += i * -2;
        px[idx] = cx;
        py[idx] = cy;
        pz[idx] = cz;
        idx++;
        for (int p = 0; p < idx - 1; p++) {
            double p1x = px[p];
            double p1y = py[p];
            double p1z = pz[p];
            double p2x = px[p + 1];
            double p2y = py[p + 1];
            double p2z = pz[p + 1];
            drawLine(p1x, p1y, p1z, p2x, p2y, p2z, lineColor, 2.0F, false);
            drawLine(p1x, p1y + 5, p1z, p2x, p2y + 5, p2z, lineColor, 2.0F, false);
        }
        for (int p = 0; p < idx; p++) {
            drawLine(px[p], py[p], pz[p], px[p], py[p] + 5, pz[p], lineColor, 2.0F, false);
        }
        for (int p = 0; p < idx - 1; p++) {
            double p1x = px[p];
            double p1y = py[p];
            double p1z = pz[p];
            double p2x = px[p + 1];
            double p2y = py[p + 1];
            double p2z = pz[p + 1];
            drawQuad(p1x, p1y, p1z, p2x, p2y, p2z, p2x, p2y + 5, p2z, p1x, p1y + 5, p1z, fillColor, false);
            drawQuad(p1x, p1y + 5, p1z, p2x, p2y + 5, p2z, p2x, p2y, p2z, p1x, p1y, p1z, fillColor, false);
            drawLine(p1x, p1y, p1z, p2x, p2y + 5, p2z, crossColor, 1.6F, false);
            drawLine(p2x, p2y, p2z, p1x, p1y + 5, p1z, crossColor, 1.6F, false);
        }
        cx = bx;
        cy = by;
        cz = bz;
        drawQuad(cx, cy, cz, cx + x, cy, cz, cx + x, cy, cz + i * 2, cx, cy, cz + i * 2, fillColor, false);
        drawQuad(cx, cy, cz + i * 2, cx + x, cy, cz + i * 2, cx + x, cy, cz, cx, cy, cz, fillColor, false);
        drawLine(cx, cy, cz, cx + x, cy, cz + i * 2, crossColor, 1.6F, false);
        drawLine(cx + x, cy, cz, cx, cy, cz + i * 2, crossColor, 1.6F, false);
        for (int f = 0; f < 3; f++) {
            cx += x;
            cz += i;
            drawQuad(cx, cy, cz, cx + x, cy, cz, cx + x, cy, cz + i * 2, cx, cy, cz + i * 2, fillColor, false);
            drawQuad(cx, cy, cz + i * 2, cx + x, cy, cz + i * 2, cx + x, cy, cz, cx, cy, cz, fillColor, false);
            drawLine(cx, cy, cz, cx + x, cy, cz + i * 2, crossColor, 1.6F, false);
            drawLine(cx + x, cy, cz, cx, cy, cz + i * 2, crossColor, 1.6F, false);
        }
        cx += x;
        cz += i;
        drawQuad(cx, cy, cz, cx + x, cy, cz, cx + x, cy, cz + i, cx, cy, cz + i, fillColor, false);
        drawQuad(cx, cy, cz + i, cx + x, cy, cz + i, cx + x, cy, cz, cx, cy, cz, fillColor, false);
        drawLine(cx, cy, cz, cx + x, cy, cz + i, crossColor, 1.6F, false);
        drawLine(cx + x, cy, cz, cx, cy, cz + i, crossColor, 1.6F, false);
        cx = bx;
        cy = by + 5;
        cz = bz;
        drawQuad(cx, cy, cz, cx, cy, cz + i * 2, cx + x, cy, cz + i * 2, cx + x, cy, cz, fillColor, false);
        drawQuad(cx + x, cy, cz, cx + x, cy, cz + i * 2, cx, cy, cz + i * 2, cx, cy, cz, fillColor, false);
        drawLine(cx, cy, cz, cx + x, cy, cz + i * 2, crossColor, 1.6F, false);
        drawLine(cx + x, cy, cz, cx, cy, cz + i * 2, crossColor, 1.6F, false);
        for (int f = 0; f < 3; f++) {
            cx += x;
            cz += i;
            drawQuad(cx, cy, cz, cx, cy, cz + i * 2, cx + x, cy, cz + i * 2, cx + x, cy, cz, fillColor, false);
            drawQuad(cx + x, cy, cz, cx + x, cy, cz + i * 2, cx, cy, cz + i * 2, cx, cy, cz, fillColor, false);
            drawLine(cx, cy, cz, cx + x, cy, cz + i * 2, crossColor, 1.6F, false);
            drawLine(cx + x, cy, cz, cx, cy, cz + i * 2, crossColor, 1.6F, false);
        }
        cx += x;
        cz += i;
        drawQuad(cx, cy, cz, cx, cy, cz + i, cx + x, cy, cz + i, cx + x, cy, cz, fillColor, false);
        drawQuad(cx + x, cy, cz, cx + x, cy, cz + i, cx, cy, cz + i, cx, cy, cz, fillColor, false);
        drawLine(cx, cy, cz, cx + x, cy, cz + i, crossColor, 1.6F, false);
        drawLine(cx + x, cy, cz, cx, cy, cz + i, crossColor, 1.6F, false);
    }

    private static double lerp(double start, double end, double delta) {
        return start + (end - start) * delta;
    }

    public static void drawGradientQuad(Vec3 p1, Vec3 p2, Vec3 p3, Vec3 p4, int c1, int c2, int c3, int c4, boolean depth) {
        drawGradientQuad(p1.x, p1.y, p1.z, p2.x, p2.y, p2.z, p3.x, p3.y, p3.z, p4.x, p4.y, p4.z, c1, c2, c3, c4, depth);
    }

    private static void drawGradientQuad(double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, double x4, double y4, double z4, int c1, int c2, int c3, int c4, boolean depth) {
        GradientBatch batch = depth ? GRADIENT_QUAD_DEPTH : GRADIENT_QUAD;
        batch.add(x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, c1, c2, c3, c4);
    }

    public static void drawLineGradient(Vec3 start, Vec3 end, int colorStart, int colorEnd, float width, boolean depth) {
        drawLineGradient(start.x, start.y, start.z, end.x, end.y, end.z, colorStart, colorEnd, width, depth);
    }

    private static void drawLineGradient(double x1, double y1, double z1, double x2, double y2, double z2, int colorStart, int colorEnd, float width, boolean depth) {
        LineBatch batch = depth ? LINE_DEPTH : LINE;
        batch.add(null, x1, y1, z1, x2, y2, z2, colorStart, colorEnd, width);
    }

    public static Vector3f getNormal(Vector3f start, Vector3f end) {
        Vector3f normal = new Vector3f(start).sub(end);
        float sqrt = Mth.sqrt(normal.lengthSquared());
        if (sqrt < 1.0E-4F) return new Vector3f(0, 1, 0);
        return normal.div(sqrt);
    }

    public static void drawShape(BlockPos blockPos, VoxelShape voxelShape, int color, float width) {
        drawShape(blockPos, voxelShape, color, width, true, false);
    }

    public static void drawShape(BlockPos blockPos, VoxelShape voxelShape, int color, float width, boolean fill, boolean depth) {
        double bx = blockPos.getX();
        double by = blockPos.getY();
        double bz = blockPos.getZ();
        SHAPE_BOXES.computeIfAbsent(voxelShape, VoxelShape::toAabbs).forEach(box -> drawBox(box.minX + bx, box.minY + by, box.minZ + bz, box.maxX + bx, box.maxY + by, box.maxZ + bz, color, width, true, fill, depth));
    }

    public static void drawShapeAlternative(BlockPos blockPos, VoxelShape voxelShape, int color, float width, boolean fill, boolean depth) {
        double bx = blockPos.getX();
        double by = blockPos.getY();
        double bz = blockPos.getZ();
        Tuple<List<AABB>, float[]> pair = SHAPE_OUTLINES.get(voxelShape);
        if (pair == null) {
            int[] edgeCount = {0};
            voxelShape.forAllEdges((minX, minY, minZ, maxX, maxY, maxZ) -> edgeCount[0]++);
            float[] edgeData = new float[edgeCount[0] * 6];
            int[] index = {0};
            voxelShape.forAllEdges((minX, minY, minZ, maxX, maxY, maxZ) -> {
                int i = index[0] * 6;
                edgeData[i] = (float) minX;
                edgeData[i + 1] = (float) minY;
                edgeData[i + 2] = (float) minZ;
                edgeData[i + 3] = (float) maxX;
                edgeData[i + 4] = (float) maxY;
                edgeData[i + 5] = (float) maxZ;
                index[0]++;
            });
            pair = new Tuple<>(voxelShape.toAabbs(), edgeData);
            SHAPE_OUTLINES.put(voxelShape, pair);
        }
        if (fill) {
            pair.getA().forEach(box -> drawBox(box.minX + bx, box.minY + by, box.minZ + bz, box.maxX + bx, box.maxY + by, box.maxZ + bz, color, width, false, true, depth));
        }
        float[] edgeData = pair.getB();
        for (int i = 0; i < edgeData.length; i += 6) {
            drawLine(edgeData[i] + bx, edgeData[i + 1] + by, edgeData[i + 2] + bz, edgeData[i + 3] + bx, edgeData[i + 4] + by, edgeData[i + 5] + bz, color, width, depth);
        }
    }

    public static void drawBox(AABB box, int color, float width) {
        drawBox(box, color, width, true, true, false);
    }

    public static void drawBox(AABB box, int color, float width, boolean line, boolean fill, boolean depth) {
        drawBox(null, box, color, width, line, fill, depth);
    }

    public static void drawBox(PoseStack.Pose entry, AABB box, int color, float width, boolean line, boolean fill, boolean depth) {
        drawBox(entry, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, color, width, line, fill, depth);
    }

    private static void drawBox(double x1, double y1, double z1, double x2, double y2, double z2, int color, float width, boolean line, boolean fill, boolean depth) {
        drawBox(null, x1, y1, z1, x2, y2, z2, color, width, line, fill, depth);
    }

    private static void drawBox(PoseStack.Pose entry, double x1, double y1, double z1, double x2, double y2, double z2, int color, float width, boolean line, boolean fill, boolean depth) {
        if (fill) {
            int fillColor = ColorUtil.multAlpha(color, 0.3F);
            emitBoxFaces(entry, x1, y1, z1, x2, y2, z2, fillColor, depth, false);
        }
        if (line) {
            emitBoxEdges(entry, x1, y1, z1, x2, y2, z2, color, width, depth);
        }
    }

    public static void drawLine(PoseStack.Pose entry, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int color, float width, boolean depth) {
        drawLine(entry, minX, minY, minZ, maxX, maxY, maxZ, color, color, width, depth);
    }

    private static void drawLine(double x1, double y1, double z1, double x2, double y2, double z2, int color, float width, boolean depth) {
        drawLine(null, x1, y1, z1, x2, y2, z2, color, color, width, depth);
    }

    public static void drawLine(Vec3 start, Vec3 end, int color, float width, boolean depth) {
        drawLine(null, start, end, color, color, width, depth);
    }

    public static void drawLine(PoseStack.Pose entry, Vec3 start, Vec3 end, int colorStart, int colorEnd, float width, boolean depth) {
        drawLine(entry, start.x, start.y, start.z, end.x, end.y, end.z, colorStart, colorEnd, width, depth);
    }

    private static void drawLine(PoseStack.Pose entry, double x1, double y1, double z1, double x2, double y2, double z2, int colorStart, int colorEnd, float width, boolean depth) {
        LineBatch batch = depth ? LINE_DEPTH : LINE;
        batch.add(entry, x1, y1, z1, x2, y2, z2, colorStart, colorEnd, width);
    }

    public static void drawQuad(Vec3 first, Vec3 second, Vec3 third, Vec3 fourth, int color, boolean depth) {
        drawQuad(null, first, second, third, fourth, color, depth);
    }

    private static void drawQuad(double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, double x4, double y4, double z4, int color, boolean depth) {
        drawQuad(null, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, color, depth);
    }

    public static void drawQuad(PoseStack.Pose entry, Vec3 first, Vec3 second, Vec3 third, Vec3 fourth, int color, boolean depth) {
        drawQuad(entry, first.x, first.y, first.z, second.x, second.y, second.z, third.x, third.y, third.z, fourth.x, fourth.y, fourth.z, color, depth);
    }

    private static void drawQuad(PoseStack.Pose entry, double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, double x4, double y4, double z4, int color, boolean depth) {
        QuadBatch batch = depth ? QUAD_DEPTH : QUAD;
        batch.add(entry, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, color);
    }

    public static void resetCircleSmoothing() {
        smoothY = 0;
        smoothY2 = 0;
    }

    public static void setLastWorldSpaceEntry(final PoseStack.Pose lastWorldSpaceEntry) {
        WorldRenderQueue.lastWorldSpaceEntry = lastWorldSpaceEntry;
    }

    public static void setLastTickDelta(final float lastTickDelta) {
        WorldRenderQueue.lastTickDelta = lastTickDelta;
    }

    public static void setLastCameraPos(final Vec3 lastCameraPos) {
        WorldRenderQueue.lastCameraPos = lastCameraPos;
    }

    public static void setLastCameraRotation(final Quaternionf lastCameraRotation) {
        WorldRenderQueue.lastCameraRotation = lastCameraRotation;
    }

    public static float getEspValue() {
        return WorldRenderQueue.espValue;
    }

    public static float getPrevEspValue() {
        return WorldRenderQueue.prevEspValue;
    }

    public static float getCircleStep() {
        return WorldRenderQueue.circleStep;
    }

    private static final class LineBatch {
        private PoseStack.Pose[] entries = new PoseStack.Pose[64];
        private float[] coords = new float[64 * 6];
        private float[] widths = new float[64];
        private int[] colorStart = new int[64];
        private int[] colorEnd = new int[64];
        private int count;

        private boolean isEmpty() {
            return count == 0;
        }

        private void clear() {
            count = 0;
        }

        private void add(PoseStack.Pose entry, double x1, double y1, double z1, double x2, double y2, double z2, int start, int end, float width) {
            if (count == entries.length) grow();
            int index = count++;
            int c = index * 6;
            coords[c] = (float) x1;
            coords[c + 1] = (float) y1;
            coords[c + 2] = (float) z1;
            coords[c + 3] = (float) x2;
            coords[c + 4] = (float) y2;
            coords[c + 5] = (float) z2;
            entries[index] = entry;
            widths[index] = width;
            colorStart[index] = start;
            colorEnd[index] = end;
        }

        private void grow() {
            int size = entries.length << 1;
            entries = Arrays.copyOf(entries, size);
            coords = Arrays.copyOf(coords, size * 6);
            widths = Arrays.copyOf(widths, size);
            colorStart = Arrays.copyOf(colorStart, size);
            colorEnd = Arrays.copyOf(colorEnd, size);
        }
    }

    private static final class QuadBatch {
        private PoseStack.Pose[] entries = new PoseStack.Pose[64];
        private float[] coords = new float[64 * 12];
        private int[] colors = new int[64];
        private int count;

        private boolean isEmpty() {
            return count == 0;
        }

        private void clear() {
            count = 0;
        }

        private void add(PoseStack.Pose entry, double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, double x4, double y4, double z4, int color) {
            if (count == entries.length) grow();
            int index = count++;
            int c = index * 12;
            coords[c] = (float) x1;
            coords[c + 1] = (float) y1;
            coords[c + 2] = (float) z1;
            coords[c + 3] = (float) x2;
            coords[c + 4] = (float) y2;
            coords[c + 5] = (float) z2;
            coords[c + 6] = (float) x3;
            coords[c + 7] = (float) y3;
            coords[c + 8] = (float) z3;
            coords[c + 9] = (float) x4;
            coords[c + 10] = (float) y4;
            coords[c + 11] = (float) z4;
            entries[index] = entry;
            colors[index] = color;
        }

        private void grow() {
            int size = entries.length << 1;
            entries = Arrays.copyOf(entries, size);
            coords = Arrays.copyOf(coords, size * 12);
            colors = Arrays.copyOf(colors, size);
        }
    }

    private static final class GradientBatch {
        private float[] coords = new float[64 * 12];
        private int[] colors = new int[64 * 4];
        private int count;

        private boolean isEmpty() {
            return count == 0;
        }

        private void clear() {
            count = 0;
        }

        private void add(double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, double x4, double y4, double z4, int c1, int c2, int c3, int c4) {
            if (count * 12 == coords.length) grow();
            int index = count++;
            int c = index * 12;
            coords[c] = (float) x1;
            coords[c + 1] = (float) y1;
            coords[c + 2] = (float) z1;
            coords[c + 3] = (float) x2;
            coords[c + 4] = (float) y2;
            coords[c + 5] = (float) z2;
            coords[c + 6] = (float) x3;
            coords[c + 7] = (float) y3;
            coords[c + 8] = (float) z3;
            coords[c + 9] = (float) x4;
            coords[c + 10] = (float) y4;
            coords[c + 11] = (float) z4;
            int k = index * 4;
            colors[k] = c1;
            colors[k + 1] = c2;
            colors[k + 2] = c3;
            colors[k + 3] = c4;
        }

        private void grow() {
            int size = (coords.length / 12) << 1;
            coords = Arrays.copyOf(coords, size * 12);
            colors = Arrays.copyOf(colors, size * 4);
        }
    }
}