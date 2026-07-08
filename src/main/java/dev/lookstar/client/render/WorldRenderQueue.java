package dev.lookstar.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class WorldRenderQueue {
    public static final List<Line> LINE_DEPTH = new ArrayList<>();
    public static final List<Line> LINE = new ArrayList<>();
    public static final List<Quad> QUAD_DEPTH = new ArrayList<>();
    public static final List<Quad> QUAD = new ArrayList<>();
    public static final List<GradientQuad> GRADIENT_QUAD = new ArrayList<>();
    public static final List<GradientQuad> GRADIENT_QUAD_DEPTH = new ArrayList<>();
    public static final Matrix4f lastProjMat = new Matrix4f();
    public static final Matrix4f lastModMat = new Matrix4f();
    public static final Matrix4f lastWorldSpaceMatrix = new Matrix4f();
    private static final Minecraft mc = Minecraft.getInstance();
    private static final Vector3f LINE_NORMAL = new Vector3f();
    private static final Map<VoxelShape, Tuple<List<AABB>, List<Line>>> SHAPE_OUTLINES = new HashMap<>();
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
            for (Line line : LINE) {
                drawLineVertex(matrices, buffer, line, cameraPos);
            }
        }
        if (!LINE_DEPTH.isEmpty()) {
            VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_LINES);
            for (Line line : LINE_DEPTH) {
                drawLineVertex(matrices, buffer, line, cameraPos);
            }
        }
        LINE.clear();
        LINE_DEPTH.clear();
    }

    private static void drawLineVertex(PoseStack matrices, VertexConsumer buffer, Line line, Vec3 cameraPos) {
        PoseStack.Pose entry = line.entry != null ? line.entry : matrices.last();
        float nx = (float) (line.start.x - line.end.x);
        float ny = (float) (line.start.y - line.end.y);
        float nz = (float) (line.start.z - line.end.z);
        float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (length < 1.0E-4F) {
            LINE_NORMAL.set(0.0F, 1.0F, 0.0F);
        } else {
            LINE_NORMAL.set(nx / length, ny / length, nz / length);
        }
        float x1 = (float) (line.start.x - cameraPos.x);
        float y1 = (float) (line.start.y - cameraPos.y);
        float z1 = (float) (line.start.z - cameraPos.z);
        float x2 = (float) (line.end.x - cameraPos.x);
        float y2 = (float) (line.end.y - cameraPos.y);
        float z2 = (float) (line.end.z - cameraPos.z);
        buffer.addVertex(entry, x1, y1, z1).setColor(line.colorStart).setNormal(entry, LINE_NORMAL).setLineWidth(line.width);
        buffer.addVertex(entry, x2, y2, z2).setColor(line.colorEnd).setNormal(entry, LINE_NORMAL).setLineWidth(line.width);
    }

    private static void renderQuads(PoseStack matrices, MultiBufferSource.BufferSource immediate, Vec3 cameraPos) {
        if (QUAD.isEmpty() && QUAD_DEPTH.isEmpty()) return;
        if (!QUAD.isEmpty()) {
            VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_QUADS_NO_DEPTH);
            for (Quad quad : QUAD) {
                drawQuadVertex(matrices, buffer, quad, cameraPos);
            }
        }
        if (!QUAD_DEPTH.isEmpty()) {
            VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_QUADS);
            for (Quad quad : QUAD_DEPTH) {
                drawQuadVertex(matrices, buffer, quad, cameraPos);
            }
        }
        QUAD.clear();
        QUAD_DEPTH.clear();
    }

    private static void drawQuadVertex(PoseStack matrices, VertexConsumer buffer, Quad quad, Vec3 cameraPos) {
        drawColoredQuad(quad.entry != null ? quad.entry : matrices.last(), buffer, cameraPos, quad.first, quad.second, quad.third, quad.fourth, quad.color, quad.color, quad.color, quad.color);
    }

    private static void renderGradientQuads(PoseStack matrices, MultiBufferSource.BufferSource immediate, Vec3 cameraPos) {
        if (GRADIENT_QUAD.isEmpty() && GRADIENT_QUAD_DEPTH.isEmpty()) return;
        if (!GRADIENT_QUAD.isEmpty()) {
            VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_QUADS_NO_DEPTH);
            for (GradientQuad quad : GRADIENT_QUAD) {
                drawGradientQuadVertex(matrices, buffer, quad, cameraPos);
            }
        }
        if (!GRADIENT_QUAD_DEPTH.isEmpty()) {
            VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_QUADS);
            for (GradientQuad quad : GRADIENT_QUAD_DEPTH) {
                drawGradientQuadVertex(matrices, buffer, quad, cameraPos);
            }
        }
        GRADIENT_QUAD.clear();
        GRADIENT_QUAD_DEPTH.clear();
    }

    private static void drawGradientQuadVertex(PoseStack matrices, VertexConsumer buffer, GradientQuad quad, Vec3 cameraPos) {
        drawColoredQuad(matrices.last(), buffer, cameraPos, quad.p1, quad.p2, quad.p3, quad.p4, quad.c1, quad.c2, quad.c3, quad.c4);
    }

    private static void drawColoredQuad(PoseStack.Pose entry, VertexConsumer buffer, Vec3 cameraPos, Vec3 p1, Vec3 p2, Vec3 p3, Vec3 p4, int c1, int c2, int c3, int c4) {
        buffer.addVertex(entry, (float) (p1.x - cameraPos.x), (float) (p1.y - cameraPos.y), (float) (p1.z - cameraPos.z)).setColor(c1);
        buffer.addVertex(entry, (float) (p2.x - cameraPos.x), (float) (p2.y - cameraPos.y), (float) (p2.z - cameraPos.z)).setColor(c2);
        buffer.addVertex(entry, (float) (p3.x - cameraPos.x), (float) (p3.y - cameraPos.y), (float) (p3.z - cameraPos.z)).setColor(c3);
        buffer.addVertex(entry, (float) (p4.x - cameraPos.x), (float) (p4.y - cameraPos.y), (float) (p4.z - cameraPos.z)).setColor(c4);
    }

    public static void drawCircle(PoseStack matrix, LivingEntity lastTarget, float anim, float red, int baseColor1, int baseColor2) {
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 targetPos = lastTarget.getPosition(pt);
        boolean canSee = mc.player != null && mc.player.hasLineOfSight(lastTarget);
        float hitEffect = Math.min(red * 2.0F, 1.0F);
        float distanceMultiplier = 1.0F + (float) Math.sin(hitEffect * Math.PI) * 0.18F;
        int size = 90;
        float entityWidth = lastTarget.getBbWidth() * distanceMultiplier;
        float entityHeight = lastTarget.getBbHeight();
        circleStep += 0.015F * pt;
        double targetY = smoothSinAnimation(circleStep) * entityHeight;
        double targetY2 = smoothSinAnimation(circleStep - 0.35) * entityHeight;
        smoothY = lerp(smoothY, targetY, 0.15F * pt);
        smoothY2 = lerp(smoothY2, targetY2, 0.12F * pt);
        int color1 = ColorUtil.multRed(baseColor1, 1 + red * 125);
        int color2 = ColorUtil.multRed(baseColor2, 1 + red * 125);
        for (int i = 0; i < size; i++) {
            double angle = i * (Math.PI * 2) / size;
            double nextAngle = (i + 1) * (Math.PI * 2) / size;
            float t = (float) i / size;
            float tNext = (float) (i + 1) / size;
            float gradientT = (float) (0.5 - 0.5 * Math.cos(t * Math.PI * 2));
            float gradientTNext = (float) (0.5 - 0.5 * Math.cos(tNext * Math.PI * 2));
            int currentColor = ColorUtil.lerpColor(color1, color2, gradientT);
            int nextColor = ColorUtil.lerpColor(color1, color2, gradientTNext);
            int brightColor = ColorUtil.multAlpha(currentColor, 0.8F * anim);
            int brightColorNext = ColorUtil.multAlpha(nextColor, 0.8F * anim);
            int fadeColor = ColorUtil.multAlpha(currentColor, 0.0F);
            int fadeColorNext = ColorUtil.multAlpha(nextColor, 0.0F);
            double x1 = Math.cos(angle) * entityWidth;
            double z1 = Math.sin(angle) * entityWidth;
            double x2 = Math.cos(nextAngle) * entityWidth;
            double z2 = Math.sin(nextAngle) * entityWidth;
            Vec3 p1 = targetPos.add(x1, smoothY, z1);
            Vec3 p2 = targetPos.add(x2, smoothY, z2);
            Vec3 p1T = targetPos.add(x1, smoothY2, z1);
            Vec3 p2T = targetPos.add(x2, smoothY2, z2);
            drawGradientQuad(p1, p2, p2T, p1T, brightColor, brightColorNext, fadeColorNext, fadeColor, true);
            drawGradientQuad(p1T, p2T, p2, p1, fadeColor, fadeColorNext, brightColorNext, brightColor, true);
            int circleColor = ColorUtil.multAlpha(currentColor, anim);
            int circleColorNext = ColorUtil.multAlpha(nextColor, anim);
            drawLineGradient(p1, p2, circleColor, circleColorNext, 3.0F, true);
        }
    }

    public static void drawRadiusCircle(Vec3 center, float radius, int color) {
        if (mc.player == null) return;
        double baseY = center.y;
        int fillColor = ColorUtil.multAlpha(color, 0.25F);
        int radiusInt = (int) Math.ceil(radius) + 1;
        for (int dx = -radiusInt; dx <= radiusInt; dx++) {
            for (int dz = -radiusInt; dz <= radiusInt; dz++) {
                boolean hasCornerInside = false;
                boolean hasCornerOutside = false;
                for (double ox = -0.5; ox <= 0.5; ox += 1.0) {
                    for (double oz = -0.5; oz <= 0.5; oz += 1.0) {
                        double cornerDist = Math.sqrt((dx + ox) * (dx + ox) + (dz + oz) * (dz + oz));
                        if (cornerDist <= radius) {
                            hasCornerInside = true;
                        } else {
                            hasCornerOutside = true;
                        }
                    }
                }
                if (hasCornerInside && hasCornerOutside) {
                    double x = center.x + dx;
                    double z = center.z + dz;
                    AABB box = new AABB(x - 0.5, baseY, z - 0.5, x + 0.5, baseY + 1, z + 0.5);
                    drawBoxWithCross(box, color, fillColor, 2.0F);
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
        drawQuad(new Vec3(x1, y1, z1), new Vec3(x2, y1, z1), new Vec3(x2, y1, z2), new Vec3(x1, y1, z2), fillColor, false);
        drawQuad(new Vec3(x1, y1, z1), new Vec3(x1, y2, z1), new Vec3(x2, y2, z1), new Vec3(x2, y1, z1), fillColor, false);
        drawQuad(new Vec3(x2, y1, z1), new Vec3(x2, y2, z1), new Vec3(x2, y2, z2), new Vec3(x2, y1, z2), fillColor, false);
        drawQuad(new Vec3(x1, y1, z2), new Vec3(x2, y1, z2), new Vec3(x2, y2, z2), new Vec3(x1, y2, z2), fillColor, false);
        drawQuad(new Vec3(x1, y1, z1), new Vec3(x1, y1, z2), new Vec3(x1, y2, z2), new Vec3(x1, y2, z1), fillColor, false);
        drawQuad(new Vec3(x1, y2, z1), new Vec3(x1, y2, z2), new Vec3(x2, y2, z2), new Vec3(x2, y2, z1), fillColor, false);
        drawLine(new Vec3(x1, y1, z1), new Vec3(x2, y1, z1), lineColor, lineWidth, false);
        drawLine(new Vec3(x2, y1, z1), new Vec3(x2, y1, z2), lineColor, lineWidth, false);
        drawLine(new Vec3(x2, y1, z2), new Vec3(x1, y1, z2), lineColor, lineWidth, false);
        drawLine(new Vec3(x1, y1, z2), new Vec3(x1, y1, z1), lineColor, lineWidth, false);
        drawLine(new Vec3(x1, y1, z2), new Vec3(x1, y2, z2), lineColor, lineWidth, false);
        drawLine(new Vec3(x1, y1, z1), new Vec3(x1, y2, z1), lineColor, lineWidth, false);
        drawLine(new Vec3(x2, y1, z2), new Vec3(x2, y2, z2), lineColor, lineWidth, false);
        drawLine(new Vec3(x2, y1, z1), new Vec3(x2, y2, z1), lineColor, lineWidth, false);
        drawLine(new Vec3(x1, y2, z1), new Vec3(x2, y2, z1), lineColor, lineWidth, false);
        drawLine(new Vec3(x2, y2, z1), new Vec3(x2, y2, z2), lineColor, lineWidth, false);
        drawLine(new Vec3(x2, y2, z2), new Vec3(x1, y2, z2), lineColor, lineWidth, false);
        drawLine(new Vec3(x1, y2, z2), new Vec3(x1, y2, z1), lineColor, lineWidth, false);
        int crossColor = ColorUtil.multAlpha(lineColor, 0.6F);
        float crossWidth = lineWidth * 0.8F;
        drawLine(new Vec3(x1, y1, z1), new Vec3(x2, y1, z2), crossColor, crossWidth, false);
        drawLine(new Vec3(x2, y1, z1), new Vec3(x1, y1, z2), crossColor, crossWidth, false);
        drawLine(new Vec3(x1, y2, z1), new Vec3(x2, y2, z2), crossColor, crossWidth, false);
        drawLine(new Vec3(x2, y2, z1), new Vec3(x1, y2, z2), crossColor, crossWidth, false);
        drawLine(new Vec3(x1, y1, z1), new Vec3(x2, y2, z1), crossColor, crossWidth, false);
        drawLine(new Vec3(x2, y1, z1), new Vec3(x1, y2, z1), crossColor, crossWidth, false);
        drawLine(new Vec3(x1, y1, z2), new Vec3(x2, y2, z2), crossColor, crossWidth, false);
        drawLine(new Vec3(x2, y1, z2), new Vec3(x1, y2, z2), crossColor, crossWidth, false);
        drawLine(new Vec3(x1, y1, z1), new Vec3(x1, y2, z2), crossColor, crossWidth, false);
        drawLine(new Vec3(x1, y1, z2), new Vec3(x1, y2, z1), crossColor, crossWidth, false);
        drawLine(new Vec3(x2, y1, z1), new Vec3(x2, y2, z2), crossColor, crossWidth, false);
        drawLine(new Vec3(x2, y1, z2), new Vec3(x2, y2, z1), crossColor, crossWidth, false);
    }

    public static void drawBoxWithCrossFull(AABB box, int lineColor, int fillColor, float lineWidth) {
        double x1 = box.minX;
        double y1 = box.minY;
        double z1 = box.minZ;
        double x2 = box.maxX;
        double y2 = box.maxY;
        double z2 = box.maxZ;
        drawQuad(new Vec3(x1, y1, z1), new Vec3(x2, y1, z1), new Vec3(x2, y1, z2), new Vec3(x1, y1, z2), fillColor, false);
        drawQuad(new Vec3(x1, y1, z1), new Vec3(x1, y2, z1), new Vec3(x2, y2, z1), new Vec3(x2, y1, z1), fillColor, false);
        drawQuad(new Vec3(x2, y1, z1), new Vec3(x2, y2, z1), new Vec3(x2, y2, z2), new Vec3(x2, y1, z2), fillColor, false);
        drawQuad(new Vec3(x1, y1, z2), new Vec3(x2, y1, z2), new Vec3(x2, y2, z2), new Vec3(x1, y2, z2), fillColor, false);
        drawQuad(new Vec3(x1, y1, z1), new Vec3(x1, y1, z2), new Vec3(x1, y2, z2), new Vec3(x1, y2, z1), fillColor, false);
        drawQuad(new Vec3(x1, y2, z1), new Vec3(x1, y2, z2), new Vec3(x2, y2, z2), new Vec3(x2, y2, z1), fillColor, false);
        drawQuad(new Vec3(x1, y1, z2), new Vec3(x2, y1, z2), new Vec3(x2, y1, z1), new Vec3(x1, y1, z1), fillColor, false);
        drawQuad(new Vec3(x2, y1, z1), new Vec3(x2, y2, z1), new Vec3(x1, y2, z1), new Vec3(x1, y1, z1), fillColor, false);
        drawQuad(new Vec3(x2, y1, z2), new Vec3(x2, y2, z2), new Vec3(x2, y2, z1), new Vec3(x2, y1, z1), fillColor, false);
        drawQuad(new Vec3(x1, y2, z2), new Vec3(x2, y2, z2), new Vec3(x2, y1, z2), new Vec3(x1, y1, z2), fillColor, false);
        drawQuad(new Vec3(x1, y2, z1), new Vec3(x1, y2, z2), new Vec3(x1, y1, z2), new Vec3(x1, y1, z1), fillColor, false);
        drawQuad(new Vec3(x2, y2, z1), new Vec3(x2, y2, z2), new Vec3(x1, y2, z2), new Vec3(x1, y2, z1), fillColor, false);
        drawLine(new Vec3(x1, y1, z1), new Vec3(x2, y1, z1), lineColor, lineWidth, false);
        drawLine(new Vec3(x2, y1, z1), new Vec3(x2, y1, z2), lineColor, lineWidth, false);
        drawLine(new Vec3(x2, y1, z2), new Vec3(x1, y1, z2), lineColor, lineWidth, false);
        drawLine(new Vec3(x1, y1, z2), new Vec3(x1, y1, z1), lineColor, lineWidth, false);
        drawLine(new Vec3(x1, y1, z2), new Vec3(x1, y2, z2), lineColor, lineWidth, false);
        drawLine(new Vec3(x1, y1, z1), new Vec3(x1, y2, z1), lineColor, lineWidth, false);
        drawLine(new Vec3(x2, y1, z2), new Vec3(x2, y2, z2), lineColor, lineWidth, false);
        drawLine(new Vec3(x2, y1, z1), new Vec3(x2, y2, z1), lineColor, lineWidth, false);
        drawLine(new Vec3(x1, y2, z1), new Vec3(x2, y2, z1), lineColor, lineWidth, false);
        drawLine(new Vec3(x2, y2, z1), new Vec3(x2, y2, z2), lineColor, lineWidth, false);
        drawLine(new Vec3(x2, y2, z2), new Vec3(x1, y2, z2), lineColor, lineWidth, false);
        drawLine(new Vec3(x1, y2, z2), new Vec3(x1, y2, z1), lineColor, lineWidth, false);
        int crossColor = ColorUtil.multAlpha(lineColor, 0.6F);
        float crossWidth = lineWidth * 0.8F;
        drawLine(new Vec3(x1, y1, z1), new Vec3(x2, y1, z2), crossColor, crossWidth, false);
        drawLine(new Vec3(x2, y1, z1), new Vec3(x1, y1, z2), crossColor, crossWidth, false);
        drawLine(new Vec3(x1, y2, z1), new Vec3(x2, y2, z2), crossColor, crossWidth, false);
        drawLine(new Vec3(x2, y2, z1), new Vec3(x1, y2, z2), crossColor, crossWidth, false);
        drawLine(new Vec3(x1, y1, z1), new Vec3(x2, y2, z1), crossColor, crossWidth, false);
        drawLine(new Vec3(x2, y1, z1), new Vec3(x1, y2, z1), crossColor, crossWidth, false);
        drawLine(new Vec3(x1, y1, z2), new Vec3(x2, y2, z2), crossColor, crossWidth, false);
        drawLine(new Vec3(x2, y1, z2), new Vec3(x1, y2, z2), crossColor, crossWidth, false);
        drawLine(new Vec3(x1, y1, z1), new Vec3(x1, y2, z2), crossColor, crossWidth, false);
        drawLine(new Vec3(x1, y1, z2), new Vec3(x1, y2, z1), crossColor, crossWidth, false);
        drawLine(new Vec3(x2, y1, z1), new Vec3(x2, y2, z2), crossColor, crossWidth, false);
        drawLine(new Vec3(x2, y1, z2), new Vec3(x2, y2, z1), crossColor, crossWidth, false);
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
        List<Vec3> horizontalPoints = new ArrayList<>();
        float x = ff ? i : -i;
        Vec3 current = vec3d;
        horizontalPoints.add(current);
        current = current.add(x, 0, 0);
        horizontalPoints.add(current);
        for (int f = 0; f < 4; f++) {
            current = current.add(0, 0, i);
            horizontalPoints.add(current);
            current = current.add(x, 0, 0);
            horizontalPoints.add(current);
        }
        current = current.add(0, 0, i);
        horizontalPoints.add(current);
        current = current.add(x * -2, 0, 0);
        horizontalPoints.add(current);
        for (int f = 0; f < 3; f++) {
            current = current.add(0, 0, i * -1);
            horizontalPoints.add(current);
            current = current.add(x * -1, 0, 0);
            horizontalPoints.add(current);
        }
        current = current.add(0, 0, i * -2);
        horizontalPoints.add(current);
        for (int p = 0; p < horizontalPoints.size() - 1; p++) {
            Vec3 p1 = horizontalPoints.get(p);
            Vec3 p2 = horizontalPoints.get(p + 1);
            drawLine(p1, p2, lineColor, 2.0F, false);
            drawLine(p1.add(0, 5, 0), p2.add(0, 5, 0), lineColor, 2.0F, false);
        }
        for (Vec3 point : horizontalPoints) {
            drawLine(point, point.add(0, 5, 0), lineColor, 2.0F, false);
        }
        for (int p = 0; p < horizontalPoints.size() - 1; p++) {
            Vec3 p1 = horizontalPoints.get(p);
            Vec3 p2 = horizontalPoints.get(p + 1);
            Vec3 p1Top = p1.add(0, 5, 0);
            Vec3 p2Top = p2.add(0, 5, 0);
            drawQuad(p1, p2, p2Top, p1Top, fillColor, false);
            drawQuad(p1Top, p2Top, p2, p1, fillColor, false);
            drawLine(p1, p2Top, crossColor, 1.6F, false);
            drawLine(p2, p1Top, crossColor, 1.6F, false);
        }
        current = vec3d;
        drawQuad(current, current.add(x, 0, 0), current.add(x, 0, i * 2), current.add(0, 0, i * 2), fillColor, false);
        drawQuad(current.add(0, 0, i * 2), current.add(x, 0, i * 2), current.add(x, 0, 0), current, fillColor, false);
        drawLine(current, current.add(x, 0, i * 2), crossColor, 1.6F, false);
        drawLine(current.add(x, 0, 0), current.add(0, 0, i * 2), crossColor, 1.6F, false);
        for (int f = 0; f < 3; f++) {
            current = current.add(x, 0, i);
            drawQuad(current, current.add(x, 0, 0), current.add(x, 0, i * 2), current.add(0, 0, i * 2), fillColor, false);
            drawQuad(current.add(0, 0, i * 2), current.add(x, 0, i * 2), current.add(x, 0, 0), current, fillColor, false);
            drawLine(current, current.add(x, 0, i * 2), crossColor, 1.6F, false);
            drawLine(current.add(x, 0, 0), current.add(0, 0, i * 2), crossColor, 1.6F, false);
        }
        current = current.add(x, 0, i);
        drawQuad(current, current.add(x, 0, 0), current.add(x, 0, i), current.add(0, 0, i), fillColor, false);
        drawQuad(current.add(0, 0, i), current.add(x, 0, i), current.add(x, 0, 0), current, fillColor, false);
        drawLine(current, current.add(x, 0, i), crossColor, 1.6F, false);
        drawLine(current.add(x, 0, 0), current.add(0, 0, i), crossColor, 1.6F, false);
        current = vec3d.add(0, 5, 0);
        drawQuad(current, current.add(0, 0, i * 2), current.add(x, 0, i * 2), current.add(x, 0, 0), fillColor, false);
        drawQuad(current.add(x, 0, 0), current.add(x, 0, i * 2), current.add(0, 0, i * 2), current, fillColor, false);
        drawLine(current, current.add(x, 0, i * 2), crossColor, 1.6F, false);
        drawLine(current.add(x, 0, 0), current.add(0, 0, i * 2), crossColor, 1.6F, false);
        for (int f = 0; f < 3; f++) {
            current = current.add(x, 0, i);
            drawQuad(current, current.add(0, 0, i * 2), current.add(x, 0, i * 2), current.add(x, 0, 0), fillColor, false);
            drawQuad(current.add(x, 0, 0), current.add(x, 0, i * 2), current.add(0, 0, i * 2), current, fillColor, false);
            drawLine(current, current.add(x, 0, i * 2), crossColor, 1.6F, false);
            drawLine(current.add(x, 0, 0), current.add(0, 0, i * 2), crossColor, 1.6F, false);
        }
        current = current.add(x, 0, i);
        drawQuad(current, current.add(0, 0, i), current.add(x, 0, i), current.add(x, 0, 0), fillColor, false);
        drawQuad(current.add(x, 0, 0), current.add(x, 0, i), current.add(0, 0, i), current, fillColor, false);
        drawLine(current, current.add(x, 0, i), crossColor, 1.6F, false);
        drawLine(current.add(x, 0, 0), current.add(0, 0, i), crossColor, 1.6F, false);
    }

    private static double lerp(double start, double end, double delta) {
        return start + (end - start) * delta;
    }

    public static void drawGradientQuad(Vec3 p1, Vec3 p2, Vec3 p3, Vec3 p4, int c1, int c2, int c3, int c4, boolean depth) {
        GradientQuad quad = new GradientQuad(p1, p2, p3, p4, c1, c2, c3, c4);
        if (depth) GRADIENT_QUAD_DEPTH.add(quad);
        else GRADIENT_QUAD.add(quad);
    }

    public static void drawLineGradient(Vec3 start, Vec3 end, int colorStart, int colorEnd, float width, boolean depth) {
        Line line = new Line(null, start, end, colorStart, colorEnd, width);
        if (depth) LINE_DEPTH.add(line);
        else LINE.add(line);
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
        SHAPE_BOXES.computeIfAbsent(voxelShape, VoxelShape::toAabbs).forEach(box -> {
            AABB offsetBox = box.move(blockPos);
            drawBox(offsetBox, color, width, true, fill, depth);
        });
    }

    public static void drawShapeAlternative(BlockPos blockPos, VoxelShape voxelShape, int color, float width, boolean fill, boolean depth) {
        Vec3 vec3d = Vec3.atLowerCornerOf(blockPos);
        Tuple<List<AABB>, List<Line>> pair = SHAPE_OUTLINES.get(voxelShape);
        if (pair == null) {
            List<Line> lines = new ArrayList<>();
            voxelShape.forAllEdges((minX, minY, minZ, maxX, maxY, maxZ) -> lines.add(new Line(null, new Vec3(minX, minY, minZ), new Vec3(maxX, maxY, maxZ), 0, 0, 0)));
            pair = new Tuple<>(voxelShape.toAabbs(), lines);
            SHAPE_OUTLINES.put(voxelShape, pair);
        }
        if (fill) {
            pair.getA().forEach(box -> drawBox(box.move(vec3d), color, width, false, true, depth));
        }
        pair.getB().forEach(line -> drawLine(line.start.add(vec3d), line.end.add(vec3d), color, width, depth));
    }

    public static void drawBox(AABB box, int color, float width) {
        drawBox(box, color, width, true, true, false);
    }

    public static void drawBox(AABB box, int color, float width, boolean line, boolean fill, boolean depth) {
        drawBox(null, box, color, width, line, fill, depth);
    }

    public static void drawBox(PoseStack.Pose entry, AABB box, int color, float width, boolean line, boolean fill, boolean depth) {
        double x1 = box.minX;
        double y1 = box.minY;
        double z1 = box.minZ;
        double x2 = box.maxX;
        double y2 = box.maxY;
        double z2 = box.maxZ;
        if (fill) {
            int fillColor = ColorUtil.multAlpha(color, 0.3F);
            drawQuad(entry, new Vec3(x1, y1, z1), new Vec3(x2, y1, z1), new Vec3(x2, y1, z2), new Vec3(x1, y1, z2), fillColor, depth);
            drawQuad(entry, new Vec3(x1, y1, z1), new Vec3(x1, y2, z1), new Vec3(x2, y2, z1), new Vec3(x2, y1, z1), fillColor, depth);
            drawQuad(entry, new Vec3(x2, y1, z1), new Vec3(x2, y2, z1), new Vec3(x2, y2, z2), new Vec3(x2, y1, z2), fillColor, depth);
            drawQuad(entry, new Vec3(x1, y1, z2), new Vec3(x2, y1, z2), new Vec3(x2, y2, z2), new Vec3(x1, y2, z2), fillColor, depth);
            drawQuad(entry, new Vec3(x1, y1, z1), new Vec3(x1, y1, z2), new Vec3(x1, y2, z2), new Vec3(x1, y2, z1), fillColor, depth);
            drawQuad(entry, new Vec3(x1, y2, z1), new Vec3(x1, y2, z2), new Vec3(x2, y2, z2), new Vec3(x2, y2, z1), fillColor, depth);
        }
        if (line) {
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
    }

    public static void drawLine(PoseStack.Pose entry, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int color, float width, boolean depth) {
        drawLine(entry, new Vec3(minX, minY, minZ), new Vec3(maxX, maxY, maxZ), color, color, width, depth);
    }

    public static void drawLine(Vec3 start, Vec3 end, int color, float width, boolean depth) {
        drawLine(null, start, end, color, color, width, depth);
    }

    public static void drawLine(PoseStack.Pose entry, Vec3 start, Vec3 end, int colorStart, int colorEnd, float width, boolean depth) {
        Line line = new Line(entry, start, end, colorStart, colorEnd, width);
        if (depth) LINE_DEPTH.add(line);
        else LINE.add(line);
    }

    public static void drawQuad(Vec3 first, Vec3 second, Vec3 third, Vec3 fourth, int color, boolean depth) {
        drawQuad(null, first, second, third, fourth, color, depth);
    }

    public static void drawQuad(PoseStack.Pose entry, Vec3 first, Vec3 second, Vec3 third, Vec3 fourth, int color, boolean depth) {
        Quad quad = new Quad(entry, first, second, third, fourth, color);
        if (depth) QUAD_DEPTH.add(quad);
        else QUAD.add(quad);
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

    public record Line(PoseStack.Pose entry, Vec3 start, Vec3 end, int colorStart, int colorEnd, float width) {
    }

    public record Quad(PoseStack.Pose entry, Vec3 first, Vec3 second, Vec3 third, Vec3 fourth, int color) {
    }

    public record GradientQuad(Vec3 p1, Vec3 p2, Vec3 p3, Vec3 p4, int c1, int c2, int c3, int c4) {
    }
}
