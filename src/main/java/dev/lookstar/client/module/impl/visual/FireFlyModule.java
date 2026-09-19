package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.hud.HudColors;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.LookStarRenderPipelines;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

@ModuleMetadata(name = "FireFly", description = "Светлячки вокруг игрока", category = ModuleCategory.VISUAL)
public class FireFlyModule extends ClientModule {

    private final ModeSetting mode = new ModeSetting("Режим", "Классический", "Классический", "Mytheria");

    private final NumberSetting count = new NumberSetting("Количество", 5, 20, 120).setVisible(() -> mode.is("Классический"));
    private final ColorSetting color = new ColorSetting("Цвет", new Color(0x7365C8)).setVisible(() -> mode.is("Классический"));

    private final ModeSetting colorMode = new ModeSetting("Цвет мушек", "Европа", "Европа", "Свой", "Тема").setVisible(() -> mode.is("Mytheria"));
    private final ColorSetting pickColor = new ColorSetting("Свой цвет", new Color(255, 70, 0)).setVisible(() -> mode.is("Mytheria") && colorMode.is("Свой"));
    private final BooleanSetting darkImprint = new BooleanSetting("Тёмный след", false).setVisible(() -> mode.is("Mytheria"));
    private final BooleanSetting lighting = new BooleanSetting("Свечение", false).setVisible(() -> mode.is("Mytheria"));
    private final NumberSetting spawnDelay = new NumberSetting("Задержка спавна", 1, 3, 10).setVisible(() -> mode.is("Mytheria"));

    private static final float SPEED = 0.35f;
    private static final float SPAWN_RADIUS = 35f;
    private static final int TRAIL_LENGTH = 25;

    private static final long MAX_PART_ALIVE_TIME = 5500L;

    private static final Identifier GLOW_TEXTURE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/bloom.png");

    private final List<FireFlyEntity> flies = new ArrayList<>();
    private final List<MytheriaPart> parts = new ArrayList<>();
    private final Random random = new Random();

    public FireFlyModule() {
        addSettings(mode, count, color, colorMode, pickColor, darkImprint, lighting, spawnDelay);
    }

    @Override
    public void onDisable() {
        flies.clear();
        parts.clear();
        super.onDisable();
    }

    @SubscribeEvent
    public void onTick(LocalPlayerTickEvent event) {
        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;
        Player player = mc.player;
        Level level = mc.level;
        if (player == null || level == null) return;

        if (mode.is("Mytheria")) {
            tickMytheria(player, level);
        } else {
            tickClassic(player);
        }
    }


    private void tickClassic(Player player) {
        Vec3 playerPos = player.position();
        float maxSpeed = SPEED * 1.5f;

        flies.forEach(f -> f.update(maxSpeed, playerPos));
        flies.removeIf(f -> f.isDead(playerPos));

        int target = Math.round(count.getValue());
        while (flies.size() > target) flies.removeLast();
        while (flies.size() < target) spawnFly(playerPos);
    }

    private void spawnFly(Vec3 playerPos) {
        double dist = random.nextDouble() * (SPAWN_RADIUS - 5) + 5;
        double yaw = Math.toRadians(random.nextDouble() * 360);
        double pitch = Math.toRadians((random.nextDouble() - 0.5) * 60);

        double velX = -Math.sin(yaw) * Math.cos(pitch) * SPEED;
        double velY = Math.sin(pitch) * SPEED * 0.5;
        double velZ = Math.cos(yaw) * Math.cos(pitch) * SPEED;

        flies.add(new FireFlyEntity(
                playerPos.x - Math.sin(yaw) * dist,
                playerPos.y + (random.nextDouble() - 0.3) * 8 + 1,
                playerPos.z + Math.cos(yaw) * dist,
                velX, velY, velZ,
                TRAIL_LENGTH
        ));
    }

    @SubscribeEvent
    public void onWorldRender(WorldRenderEvent event) {
        if (event.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) return;
        Player player = mc.player;
        if (player == null || mc.level == null) return;

        if (mode.is("Mytheria")) {
            if (!parts.isEmpty()) renderMytheria(event, player);
        } else {
            if (!flies.isEmpty()) renderClassic(event);
        }
    }

    private void renderClassic(WorldRenderEvent event) {
        PoseStack stack = event.getStack();
        MultiBufferSource.BufferSource immediate = mc.renderBuffers().bufferSource();
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        float tickDelta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        int baseColor = color.getColor().getRGB();

        float cameraYaw = mc.gameRenderer.getMainCamera().yRot();
        float cameraPitch = mc.gameRenderer.getMainCamera().xRot();

        RenderType glowLayer = LookStarRenderPipelines.WORLD_PARTICLES_GLOW.apply(GLOW_TEXTURE);
        VertexConsumer buf = immediate.getBuffer(glowLayer);

        for (FireFlyEntity fly : flies) {
            float lifeAlpha = fly.lifeAlpha();

            int maxSegments = Math.min(fly.trail.size(), 10);
            if (lifeAlpha <= 0.01f || maxSegments < 2) continue;

            Vec3 headPos = new Vec3(fly.interpX(tickDelta), fly.interpY(tickDelta), fly.interpZ(tickDelta));

            List<Vec3> pts = new ArrayList<>();
            pts.add(headPos);
            pts.add(new Vec3(fly.prevX, fly.prevY, fly.prevZ));
            for (int i = 1; i < maxSegments; i++) {
                TrailPoint tp = fly.trail.get(i);
                pts.add(new Vec3(tp.x, tp.y, tp.z));
            }

            for (int i = 0; i < pts.size() - 1; i++) {
                Vec3 curr = pts.get(i);
                Vec3 next = pts.get(i + 1);

                float t1 = (float) i / (pts.size() - 1);
                float t2 = (float) (i + 1) / (pts.size() - 1);

                float w1 = 0.05f * (1f - t1);
                float w2 = 0.05f * (1f - t2);

                float a1 = (i == 0) ? 0 : (float) Math.pow(1f - t1, 2) * lifeAlpha;
                float a2 = (float) Math.pow(1f - t2, 2) * lifeAlpha;

                Vec3 dir = next.subtract(curr);
                if (dir.lengthSqr() < 0.0001) continue;
                dir = dir.normalize();

                Vec3 camDir = curr.subtract(cam).normalize();
                Vec3 side = dir.cross(camDir).normalize();

                int col1 = ColorUtil.replAlpha(baseColor, (int) (a1 * 255));
                int col2 = ColorUtil.replAlpha(baseColor, (int) (a2 * 255));

                float rx1 = (float) (curr.x - cam.x);
                float ry1 = (float) (curr.y - cam.y);
                float rz1 = (float) (curr.z - cam.z);
                float rx2 = (float) (next.x - cam.x);
                float ry2 = (float) (next.y - cam.y);
                float rz2 = (float) (next.z - cam.z);

                buf.addVertex(stack.last().pose(), rx1 + (float) side.x * w1, ry1 + (float) side.y * w1, rz1 + (float) side.z * w1).setUv(0.5f, 0f).setColor(col1);
                buf.addVertex(stack.last().pose(), rx1 - (float) side.x * w1, ry1 - (float) side.y * w1, rz1 - (float) side.z * w1).setUv(0.5f, 1f).setColor(col1);
                buf.addVertex(stack.last().pose(), rx2 - (float) side.x * w2, ry2 - (float) side.y * w2, rz2 - (float) side.z * w2).setUv(0.5f, 1f).setColor(col2);
                buf.addVertex(stack.last().pose(), rx2 + (float) side.x * w2, ry2 + (float) side.y * w2, rz2 + (float) side.z * w2).setUv(0.5f, 0f).setColor(col2);
            }
        }

        immediate.endBatch(glowLayer);
        buf = immediate.getBuffer(glowLayer);

        for (FireFlyEntity fly : flies) {
            float lifeAlpha = fly.lifeAlpha();
            if (lifeAlpha <= 0.01f) continue;

            float p = fly.pulseAlpha() * lifeAlpha;

            float relX = (float) (fly.interpX(tickDelta) - cam.x);
            float relY = (float) (fly.interpY(tickDelta) - cam.y);
            float relZ = (float) (fly.interpZ(tickDelta) - cam.z);

            stack.pushPose();
            stack.translate(relX, relY, relZ);
            stack.mulPose(Axis.YP.rotationDegrees(-cameraYaw));
            stack.mulPose(Axis.XP.rotationDegrees(cameraPitch));
            stack.translate(0, 0, 0.02f);
            Matrix4f mat = stack.last().pose();

            emitQuad(buf, mat, 1.7f, ColorUtil.replAlpha(baseColor, (int) (p * 0.15f * 255)));
            emitQuad(buf, mat, 0.95f, ColorUtil.replAlpha(baseColor, (int) (p * 0.40f * 255)));
            emitQuad(buf, mat, 0.40f, ColorUtil.replAlpha(baseColor, (int) (p * 0.85f * 255)));
            emitQuad(buf, mat, 0.15f, ColorUtil.replAlpha(0xFFFFFF, (int) (p * 255)));

            stack.popPose();
        }

        immediate.endBatch();
    }

    private static void emitQuad(VertexConsumer buf, Matrix4f mat, float size, int argb) {
        float h = size * 0.5f;
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF, a = (argb >>> 24);
        buf.addVertex(mat, -h, -h, 0).setUv(0, 1).setColor(r, g, b, a);
        buf.addVertex(mat, h, -h, 0).setUv(1, 1).setColor(r, g, b, a);
        buf.addVertex(mat, h, h, 0).setUv(1, 0).setColor(r, g, b, a);
        buf.addVertex(mat, -h, h, 0).setUv(0, 0).setColor(r, g, b, a);
    }


    private void tickMytheria(Player player, Level level) {
        if (player.tickCount == 1) {
            parts.forEach(MytheriaPart::setToRemove);
        }

        parts.forEach(part -> part.updatePart(level));
        parts.removeIf(MytheriaPart::isToRemove);

        if (player.tickCount % ((int) spawnDelay.getValue() + 1) == 0) {
            int color = getPartColor();
            parts.add(new MytheriaPart(generateVecForPart(10.0, 4.0, player, level), MAX_PART_ALIVE_TIME, color));
            parts.add(new MytheriaPart(generateVecForPart(6.0, 5.0, player, level), MAX_PART_ALIVE_TIME, color));
        }
    }

    private int getPartColor() {
        if (colorMode.is("Европа")) {
            return Color.getHSBColor((float) Math.random(), 1.0F, 1.0F).getRGB();
        }
        if (colorMode.is("Тема")) {
            return HudColors.ICON;
        }
        return pickColor.getColor().getRGB();
    }

    private Vec3 generateVecForPart(double rangeXZ, double rangeY, Player player, Level level) {
        Vec3 pos = randomAround(rangeXZ, rangeY, player);
        for (int i = 0; i < 30; i++) {
            double dx = pos.x - player.getX();
            double dz = pos.z - player.getZ();
            if (posBlock(pos.x, pos.y, pos.z, level) || Math.sqrt(dx * dx + dz * dz) < rangeXZ / 3.0) {
                pos = randomAround(rangeXZ, rangeY, player);
            }
        }
        return pos;
    }

    private Vec3 randomAround(double rangeXZ, double rangeY, Player player) {
        return player.position().add(
                getRandom(-rangeXZ, rangeXZ),
                getRandom(-rangeY / 3.0, rangeY),
                getRandom(-rangeXZ, rangeXZ)
        );
    }

    private boolean posBlock(double x, double y, double z, Level level) {
        var state = level.getBlockState(BlockPos.containing(x, y, z));
        return !state.isAir() && state.getFluidState().isEmpty() && !state.canBeReplaced();
    }

    private static float getRandom(double min, double max) {
        return (float) ThreadLocalRandom.current().nextDouble(min, Math.max(max, min + 1.0E-6));
    }

    private void renderMytheria(WorldRenderEvent event, Player player) {
        float pTicks = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Vec3 cameraPos = mc.gameRenderer.getMainCamera().position();
        Quaternionf cameraRotation = mc.gameRenderer.getMainCamera().rotation();
        Vector3f right = cameraRotation.transform(new Vector3f(1, 0, 0));
        Vector3f up = cameraRotation.transform(new Vector3f(0, 1, 0));
        Vector3f forward = cameraRotation.transform(new Vector3f(0, 0, -1));

        PoseStack stack = event.getStack();
        Matrix4f matrix = stack.last().pose();
        MultiBufferSource.BufferSource immediate = mc.renderBuffers().bufferSource();

        RenderType quads = LookStarRenderPipelines.WORLD_PARTICLES_QUADS;
        RenderType glowLayer = LookStarRenderPipelines.WORLD_PARTICLES_GLOW.apply(GLOW_TEXTURE);

        VertexConsumer trailConsumer = immediate.getBuffer(quads);
        for (MytheriaPart part : parts) {
            if (isBehindCamera(part, cameraPos, forward)) continue;
            drawTrail(trailConsumer, matrix, part, cameraPos, player);
        }
        immediate.endBatch(quads);

        if (lighting.isEnabled()) {
            VertexConsumer glowConsumer = immediate.getBuffer(glowLayer);
            for (MytheriaPart part : parts) {
                if (isBehindCamera(part, cameraPos, forward)) continue;
                drawSparkGlow(glowConsumer, matrix, part, cameraPos, right, up, pTicks, player);
            }
            immediate.endBatch(glowLayer);
        }

        VertexConsumer sparkConsumer = immediate.getBuffer(quads);
        for (MytheriaPart part : parts) {
            if (isBehindCamera(part, cameraPos, forward)) continue;
            drawSparks(sparkConsumer, matrix, part, cameraPos, right, up, pTicks, player);
        }
        immediate.endBatch(quads);

        VertexConsumer flyConsumer = immediate.getBuffer(glowLayer);
        for (MytheriaPart part : parts) {
            if (isBehindCamera(part, cameraPos, forward)) continue;
            drawBody(flyConsumer, matrix, part, cameraPos, right, up, pTicks, false);
        }
        immediate.endBatch(glowLayer);

        if (lighting.isEnabled()) {
            VertexConsumer bloomConsumer = immediate.getBuffer(glowLayer);
            for (MytheriaPart part : parts) {
                if (isBehindCamera(part, cameraPos, forward)) continue;
                drawBody(bloomConsumer, matrix, part, cameraPos, right, up, pTicks, true);
            }
            immediate.endBatch(glowLayer);
        }
    }

    private boolean isBehindCamera(MytheriaPart part, Vec3 cameraPos, Vector3f forward) {
        float px = (float) (part.pos.x - cameraPos.x);
        float py = (float) (part.pos.y - cameraPos.y);
        float pz = (float) (part.pos.z - cameraPos.z);
        return px * forward.x + py * forward.y + pz * forward.z < -2.0f;
    }

    private void drawSparkGlow(VertexConsumer consumer, Matrix4f matrix, MytheriaPart part,
                               Vec3 cameraPos, Vector3f right, Vector3f up, float pTicks, Player player) {
        if (part.sparkParts.isEmpty()) return;

        double dist = player.distanceToSqr(part.pos.x, part.pos.y + 1.6, part.pos.z);
        float size = 0.035f + 0.02f * Mth.clamp(
                1.0f - ((float) Math.sqrt(dist) - 3.0f) / 10.0f, 0.0f, 1.0f);

        for (SparkPart spark : part.sparkParts) {
            float life = (float) spark.timePC();
            int color = setAlphaF(part.color, alphaOf(part.color) * (1.0f - life) * 0.3f);

            Vec3 pos = new Vec3(spark.getRenderPosX(pTicks), spark.getRenderPosY(pTicks), spark.getRenderPosZ(pTicks));
            quad(consumer, matrix, pos, cameraPos, right, up, size * (1.4f - life), color);
        }
    }

    private void drawBody(VertexConsumer consumer, Matrix4f matrix, MytheriaPart part,
                          Vec3 cameraPos, Vector3f right, Vector3f up, float pTicks, boolean bloomPass) {
        float alphaPC = part.getAlphaPC();
        if (alphaPC <= 0.004f) return;

        int color = setAlphaF(part.color, alphaOf(part.color) * alphaPC);
        float brightness = brightnessOf(color);
        int bodyColor = lerpToWhiteKeepAlpha(color, alphaOf(color) / 255f * brightness * 0.3f);

        Vec3 pos = part.getRenderPosVec(pTicks);
        float half = 0.04f * alphaPC;

        if (bloomPass) {
            bodyColor = setAlphaF(bodyColor, alphaOf(bodyColor) * 0.3f);
            half *= 5.0f;
        }

        quad(consumer, matrix, pos, cameraPos, right, up, half, bodyColor);
    }

    private void drawTrail(VertexConsumer consumer, Matrix4f matrix, MytheriaPart part, Vec3 cameraPos, Player player) {
        if (part.trailParts.size() < 2) return;

        int baseColor = setAlphaF(part.color, alphaOf(part.color) * part.getAlphaPC());
        if (darkImprint.isEnabled()) {
            baseColor = darken(baseColor);
        }

        double distToPart = player.distanceToSqr(part.pos.x, part.pos.y + 1.6, part.pos.z);
        float widthFactor = Mth.clamp(1.0f - ((float) Math.sqrt(distToPart) - 3.0f) / 20.0f, 0.0f, 1.0f);
        float halfWidth = 0.012f * widthFactor + 1.0E-4f;

        int pointsCount = part.trailParts.size();
        for (int i = 0; i < pointsCount - 1; i++) {
            TrailPart a = part.trailParts.get(i);
            TrailPart b = part.trailParts.get(i + 1);

            float sizePC = (float) i / pointsCount;
            float sizePC2 = (float) (i + 1) / pointsCount;
            int c1 = trailColor(baseColor, part.getAlphaPC(), sizePC);
            int c2 = trailColor(baseColor, part.getAlphaPC(), sizePC2);

            emitRibbonSegment(consumer, matrix, a, b, cameraPos, halfWidth, c1, c2);
        }
    }

    private int trailColor(int baseColor, float alphaPC, float sizePC) {
        float wave = easeInOutQuadWave(sizePC);
        int c = setAlphaF(baseColor, alphaOf(baseColor) * alphaPC * wave);
        return lerpToWhiteKeepAlpha(c, alphaOf(c) / 255f * brightnessOf(c) * 0.25f * sizePC);
    }

    private void emitRibbonSegment(VertexConsumer consumer, Matrix4f matrix, TrailPart a, TrailPart b,
                                   Vec3 cameraPos, float halfWidth, int c1, int c2) {
        float ax = (float) (a.x - cameraPos.x), ay = (float) (a.y - cameraPos.y), az = (float) (a.z - cameraPos.z);
        float bx = (float) (b.x - cameraPos.x), by = (float) (b.y - cameraPos.y), bz = (float) (b.z - cameraPos.z);

        float dx = bx - ax, dy = by - ay, dz = bz - az;
        float cx = ay * dz - az * dy;
        float cy = az * dx - ax * dz;
        float cz = ax * dy - ay * dx;
        float len = (float) Math.sqrt(cx * cx + cy * cy + cz * cz);
        if (len < 1.0E-6f) return;
        cx = cx / len * halfWidth;
        cy = cy / len * halfWidth;
        cz = cz / len * halfWidth;

        vertex(consumer, matrix, ax - cx, ay - cy, az - cz, c1);
        vertex(consumer, matrix, ax + cx, ay + cy, az + cz, c1);
        vertex(consumer, matrix, bx + cx, by + cy, bz + cz, c2);
        vertex(consumer, matrix, bx - cx, by - cy, bz - cz, c2);
    }

    private void drawSparks(VertexConsumer consumer, Matrix4f matrix, MytheriaPart part,
                            Vec3 cameraPos, Vector3f right, Vector3f up, float pTicks, Player player) {
        if (part.sparkParts.size() < 2) return;

        double distToPart = player.distanceToSqr(part.pos.x, part.pos.y + 1.6, part.pos.z);
        float pointsScale = 0.25f + 5.0f * Mth.clamp(1.0f - ((float) Math.sqrt(distToPart) - 3.0f) / 10.0f, 0.0f, 1.0f);
        float half = pointsScale * 0.0012f;

        float alphaPC = part.getAlphaPC();
        for (SparkPart spark : part.sparkParts) {
            float timePC = (float) spark.timePC();
            int c = lerpKeepNone(0xFFFFFFFF, part.color, timePC);
            c = setAlphaF(c, alphaOf(part.color) * alphaPC * (1.0f - timePC * timePC * timePC));

            Vec3 pos = new Vec3(spark.getRenderPosX(pTicks), spark.getRenderPosY(pTicks), spark.getRenderPosZ(pTicks));
            quadNoTex(consumer, matrix, pos, cameraPos, right, up, half, c);
        }
    }

    private void quadNoTex(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, Vec3 cameraPos,
                           Vector3f right, Vector3f up, float half, int color) {
        float px = (float) (pos.x - cameraPos.x);
        float py = (float) (pos.y - cameraPos.y);
        float pz = (float) (pos.z - cameraPos.z);
        float rx = right.x * half, ry = right.y * half, rz = right.z * half;
        float ux = up.x * half, uy = up.y * half, uz = up.z * half;

        vertex(consumer, matrix, px - rx - ux, py - ry - uy, pz - rz - uz, color);
        vertex(consumer, matrix, px - rx + ux, py - ry + uy, pz - rz + uz, color);
        vertex(consumer, matrix, px + rx + ux, py + ry + uy, pz + rz + uz, color);
        vertex(consumer, matrix, px + rx - ux, py + ry - uy, pz + rz - uz, color);
    }

    private void quad(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, Vec3 cameraPos,
                      Vector3f right, Vector3f up, float half, int color) {
        float px = (float) (pos.x - cameraPos.x);
        float py = (float) (pos.y - cameraPos.y);
        float pz = (float) (pos.z - cameraPos.z);
        float rx = right.x * half, ry = right.y * half, rz = right.z * half;
        float ux = up.x * half, uy = up.y * half, uz = up.z * half;

        consumer.addVertex(matrix, px - rx - ux, py - ry - uy, pz - rz - uz).setUv(0, 0).setColor(color);
        consumer.addVertex(matrix, px - rx + ux, py - ry + uy, pz - rz + uz).setUv(0, 1).setColor(color);
        consumer.addVertex(matrix, px + rx + ux, py + ry + uy, pz + rz + uz).setUv(1, 1).setColor(color);
        consumer.addVertex(matrix, px + rx - ux, py + ry - uy, pz + rz - uz).setUv(1, 0).setColor(color);
    }

    private void vertex(VertexConsumer consumer, Matrix4f matrix, float x, float y, float z, int color) {
        consumer.addVertex(matrix, x, y, z).setColor(color);
    }

    private static float alphaOf(int color) {
        return (color >>> 24) & 0xFF;
    }

    private static int setAlphaF(int color, float alpha) {
        int a = Mth.clamp(Math.round(alpha), 0, 255);
        return (color & 0x00FFFFFF) | (a << 24);
    }

    private static float brightnessOf(int color) {
        float[] hsb = Color.RGBtoHSB((color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF, null);
        return hsb[2];
    }

    private static int darken(int color) {
        float factor = 0.3f;
        int r = (int) (((color >> 16) & 0xFF) * factor);
        int g = (int) (((color >> 8) & 0xFF) * factor);
        int b = (int) ((color & 0xFF) * factor);
        return (color & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    private static int lerpKeepNone(int from, int to, float t) {
        t = Mth.clamp(t, 0.0f, 1.0f);
        int r = (int) Mth.lerp(t, (from >> 16) & 0xFF, (to >> 16) & 0xFF);
        int g = (int) Mth.lerp(t, (from >> 8) & 0xFF, (to >> 8) & 0xFF);
        int b = (int) Mth.lerp(t, from & 0xFF, to & 0xFF);
        int a = (int) Mth.lerp(t, (from >>> 24) & 0xFF, (to >>> 24) & 0xFF);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int lerpToWhiteKeepAlpha(int color, float t) {
        int a = (color >>> 24) & 0xFF;
        int mixed = lerpKeepNone(color, 0xFFFFFFFF, Mth.clamp(t, 0.0f, 1.0f));
        return (mixed & 0x00FFFFFF) | (a << 24);
    }

    private static float easeInOutQuadWave(float t) {
        float v = 2.0f * t - 1.0f;
        return 1.0f - v * v;
    }

    private static class MytheriaPart {
        final List<TrailPart> trailParts = new ArrayList<>();
        final List<SparkPart> sparkParts = new ArrayList<>();
        Vec3 prevPos;
        Vec3 pos;
        float alphaAnim = 0.0f;
        float alphaTarget = 1.0f;
        int msChangeSideRate = getMsChangeSideRate();
        final int color;
        float moveYawSet = getRandom(0.0, 360.0);
        float speed = getRandom(0.08, 0.175);
        float yMotion = getRandom(-0.075, 0.1);
        float moveYaw;
        final float maxAlive;
        final long startTime;
        long rateTimer;
        boolean toRemove;

        MytheriaPart(Vec3 pos, float maxAlive, int color) {
            this.moveYaw = this.moveYawSet;
            this.startTime = System.currentTimeMillis();
            this.rateTimer = this.startTime;
            this.color = color;
            this.pos = pos;
            this.prevPos = pos;
            this.maxAlive = maxAlive;
        }

        float getTimePC() {
            return Mth.clamp((System.currentTimeMillis() - this.startTime) / this.maxAlive, 0.0f, 1.0f);
        }

        float getAlphaPC() {
            return this.alphaAnim;
        }

        Vec3 getRenderPosVec(float pTicks) {
            return this.pos.add(
                    -(this.prevPos.x - this.pos.x) * pTicks,
                    -(this.prevPos.y - this.pos.y) * pTicks,
                    -(this.prevPos.z - this.pos.z) * pTicks
            );
        }

        void updatePart(Level level) {
            this.alphaAnim += Mth.clamp(this.alphaTarget - this.alphaAnim, -0.02f, 0.02f) * 2.0f;
            this.alphaAnim = Mth.clamp(this.alphaAnim, 0.0f, 1.0f);

            if (System.currentTimeMillis() - this.rateTimer >= this.msChangeSideRate) {
                this.msChangeSideRate = getMsChangeSideRate();
                this.rateTimer = System.currentTimeMillis();
                this.moveYawSet = getRandom(0.0, 360.0);
            }

            this.moveYaw = Mth.lerp(0.065f, this.moveYaw, this.moveYawSet);
            this.speed /= 1.005f;
            float motionX = -Mth.sin((float) Math.toRadians(this.moveYaw)) * this.speed;
            float motionZ = Mth.cos((float) Math.toRadians(this.moveYaw)) * this.speed;
            this.prevPos = this.pos;

            float scaleBox = 0.1f;
            boolean colliding = !level.noCollision(new AABB(
                    this.pos.x - scaleBox / 2.0f, this.pos.y, this.pos.z - scaleBox / 2.0f,
                    this.pos.x + scaleBox / 2.0f, this.pos.y + scaleBox, this.pos.z + scaleBox / 2.0f
            ));
            float delente = colliding ? 0.3f : 1.0f;

            this.yMotion /= 1.02f;
            this.pos = this.pos.add(motionX / delente, this.yMotion / delente, motionZ / delente);

            if (getTimePC() >= 1.0f) {
                this.alphaTarget = 0.0f;
                if (getAlphaPC() < 0.004f) {
                    setToRemove();
                }
            }

            this.trailParts.add(new TrailPart(this, 500));
            this.trailParts.removeIf(TrailPart::toRemove);

            for (int i = 0; i < 2; i++) {
                this.sparkParts.add(new SparkPart(this, 600));
            }
            this.sparkParts.forEach(SparkPart::motionSparkProcess);
            this.sparkParts.removeIf(SparkPart::toRemove);
        }

        void setToRemove() {
            this.toRemove = true;
        }

        boolean isToRemove() {
            return this.toRemove;
        }

        int getMsChangeSideRate() {
            return (int) getRandom(300.5, 900.5);
        }
    }

    private static class TrailPart {
        final double x, y, z;
        final long startTime = System.currentTimeMillis();
        final int maxTime;

        TrailPart(MytheriaPart part, int maxTime) {
            this.maxTime = maxTime;
            this.x = part.pos.x;
            this.y = part.pos.y;
            this.z = part.pos.z;
        }

        boolean toRemove() {
            return System.currentTimeMillis() - this.startTime >= this.maxTime;
        }
    }

    private static class SparkPart {
        double posX, posY, posZ;
        double prevPosX, prevPosY, prevPosZ;
        double speed = Math.random() / 50.0;
        final float radianYaw = (float) Math.random() * 360.0f;
        final float radianPitch = -45.0f + (float) Math.random() * 90.0f;
        final long startTime = System.currentTimeMillis();
        final int maxTime;

        SparkPart(MytheriaPart part, int maxTime) {
            this.maxTime = maxTime;
            this.posX = part.pos.x;
            this.posY = part.pos.y;
            this.posZ = part.pos.z;
            this.prevPosX = this.posX;
            this.prevPosY = this.posY;
            this.prevPosZ = this.posZ;
        }

        double timePC() {
            return Mth.clamp((System.currentTimeMillis() - this.startTime) / (float) this.maxTime, 0.0f, 1.0f);
        }

        boolean toRemove() {
            return this.timePC() >= 1.0;
        }

        void motionSparkProcess() {
            float radYaw = (float) Math.toRadians(this.radianYaw);
            this.prevPosX = this.posX;
            this.prevPosY = this.posY;
            this.prevPosZ = this.posZ;
            this.posX += Mth.sin(radYaw) * this.speed;
            this.posY += Mth.cos((float) Math.toRadians(this.radianPitch - 90.0f)) * this.speed;
            this.posZ += Mth.cos(radYaw) * this.speed;
            this.speed /= 1.2;
        }

        double getRenderPosX(float pTicks) {
            return this.prevPosX + (this.posX - this.prevPosX) * pTicks;
        }

        double getRenderPosY(float pTicks) {
            return this.prevPosY + (this.posY - this.prevPosY) * pTicks;
        }

        double getRenderPosZ(float pTicks) {
            return this.prevPosZ + (this.posZ - this.prevPosZ) * pTicks;
        }
    }

    // ---------- сущность классического режима ----------

    private static class TrailPoint {
        double x, y, z;
        TrailPoint(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static class FireFlyEntity {
        double x, y, z, prevX, prevY, prevZ;
        double velX, velY, velZ;
        double targetVelX, targetVelY, targetVelZ;
        final long spawnTime = System.currentTimeMillis();
        long lastDirectionChange = System.currentTimeMillis();
        final List<TrailPoint> trail = new ArrayList<>();
        final int maxTrailLength;
        final Random rng = new Random();

        FireFlyEntity(double x, double y, double z,
                      double velX, double velY, double velZ,
                      int maxTrailLength) {
            this.x = this.prevX = x;
            this.y = this.prevY = y;
            this.z = this.prevZ = z;
            this.velX = this.targetVelX = velX;
            this.velY = this.targetVelY = velY;
            this.velZ = this.targetVelZ = velZ;
            this.maxTrailLength = maxTrailLength;
        }

        void update(float maxSpeed, Vec3 playerPos) {
            prevX = x;
            prevY = y;
            prevZ = z;

            if (System.currentTimeMillis() - lastDirectionChange > 2000 + rng.nextInt(2000)) {
                double angle = Math.toRadians(rng.nextDouble() * 360);
                double pitch = Math.toRadians((rng.nextDouble() - 0.5) * 40);
                targetVelX = -Math.sin(angle) * Math.cos(pitch) * FireFlyModule.SPEED;
                targetVelY = Math.sin(pitch) * FireFlyModule.SPEED * 0.3;
                targetVelZ = Math.cos(angle) * Math.cos(pitch) * FireFlyModule.SPEED;
                lastDirectionChange = System.currentTimeMillis();
            }

            double dx = playerPos.x - x, dy = playerPos.y + 1.0 - y, dz = playerPos.z - z;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist > SPAWN_RADIUS) {
                targetVelX += (dx / dist) * FireFlyModule.SPEED * 0.15;
                targetVelY += (dy / dist) * FireFlyModule.SPEED * 0.15;
                targetVelZ += (dz / dist) * FireFlyModule.SPEED * 0.15;
            }

            double lerpF = 0.02;
            velX += (targetVelX - velX) * lerpF;
            velY += (targetVelY - velY) * lerpF;
            velZ += (targetVelZ - velZ) * lerpF;

            double wobble = 0.03;
            velX += (rng.nextDouble() - 0.5) * wobble;
            velY += (rng.nextDouble() - 0.5) * wobble;
            velZ += (rng.nextDouble() - 0.5) * wobble;

            velX = Mth.clamp(velX, -maxSpeed, maxSpeed);
            velY = Mth.clamp(velY, -maxSpeed, maxSpeed);
            velZ = Mth.clamp(velZ, -maxSpeed, maxSpeed);

            x += velX;
            y += velY;
            z += velZ;

            trail.addFirst(new TrailPoint(x, y, z));
            while (trail.size() > maxTrailLength) trail.removeLast();
        }

        boolean isDead(Vec3 playerPos) {
            double dx = x - playerPos.x, dy = y - playerPos.y, dz = z - playerPos.z;
            return dx * dx + dy * dy + dz * dz > 80 * 80;
        }

        double interpX(float td) {
            return Mth.lerp(td, prevX, x);
        }

        double interpY(float td) {
            return Mth.lerp(td, prevY, y);
        }

        double interpZ(float td) {
            return Mth.lerp(td, prevZ, z);
        }

        float pulseAlpha() {
            double pulse = 0.8 + 0.2 * Math.sin((System.currentTimeMillis() - spawnTime) / 200.0);
            return (float) pulse;
        }

        float lifeAlpha() {
            long age = System.currentTimeMillis() - spawnTime;
            return age < 1000 ? age / 1000f : 1f;
        }
    }
}


//package dev.lookstar.client.module.impl.visual;
//
//import com.mojang.blaze3d.vertex.PoseStack;
//import com.mojang.blaze3d.vertex.VertexConsumer;
//import com.mojang.math.Axis;
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
//import dev.lookstar.client.event.payload.render.WorldRenderEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.ColorSetting;
//import dev.lookstar.client.module.setting.impl.NumberSetting;
//import dev.lookstar.client.render.LookStarRenderPipelines;
//import dev.lookstar.client.util.color.ColorUtil;
//import net.minecraft.client.renderer.MultiBufferSource;
//import net.minecraft.client.renderer.rendertype.RenderType;
//import net.minecraft.resources.Identifier;
//import net.minecraft.util.Mth;
//import net.minecraft.world.phys.Vec3;
//import org.joml.Matrix4f;
//
//import java.awt.Color;
//import java.util.ArrayList;
//import java.util.List;
//import java.util.Random;
//
//@ModuleMetadata(name = "FireFly", description = "Светлячки вокруг игрока", category = ModuleCategory.VISUAL)
//public class FireFlyModule extends ClientModule {
//
//    private final NumberSetting count = new NumberSetting("Количество", 5, 20, 120);
//    private final ColorSetting color = new ColorSetting("Цвет", new Color(0x7365C8));
//
//    private static final float SPEED = 0.35f;
//    private static final float SPAWN_RADIUS = 35f;
//    private static final int TRAIL_LENGTH = 25;
//
//    private static final Identifier GLOW_TEXTURE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/bloom.png");
//
//    private final List<FireFlyEntity> flies = new ArrayList<>();
//    private final Random random = new Random();
//
//    public FireFlyModule() {
//        addSettings(count, color);
//    }
//
//    @Override
//    public void onDisable() {
//        flies.clear();
//        super.onDisable();
//    }
//
//    @SubscribeEvent
//    public void onTick(LocalPlayerTickEvent event) {
//        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;
//        if (mc.player == null || mc.level == null) return;
//
//        Vec3 playerPos = mc.player.position();
//        float maxSpeed = SPEED * 1.5f;
//
//        flies.forEach(f -> f.update(maxSpeed, playerPos));
//        flies.removeIf(f -> f.isDead(playerPos));
//
//        int target = Math.round(count.getValue());
//        while (flies.size() > target) flies.remove(flies.size() - 1);
//        while (flies.size() < target) spawnFly(playerPos);
//    }
//
//    private void spawnFly(Vec3 playerPos) {
//        double dist = random.nextDouble() * (SPAWN_RADIUS - 5) + 5;
//        double yaw = Math.toRadians(random.nextDouble() * 360);
//        double pitch = Math.toRadians((random.nextDouble() - 0.5) * 60);
//
//        double velX = -Math.sin(yaw) * Math.cos(pitch) * SPEED;
//        double velY = Math.sin(pitch) * SPEED * 0.5;
//        double velZ = Math.cos(yaw) * Math.cos(pitch) * SPEED;
//
//        flies.add(new FireFlyEntity(
//                playerPos.x - Math.sin(yaw) * dist,
//                playerPos.y + (random.nextDouble() - 0.3) * 8 + 1,
//                playerPos.z + Math.cos(yaw) * dist,
//                velX, velY, velZ,
//                TRAIL_LENGTH
//        ));
//    }
//
//    @SubscribeEvent
//    public void onWorldRender(WorldRenderEvent event) {
//        if (event.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) return;
//        if (mc.player == null || mc.level == null || flies.isEmpty()) return;
//
//        PoseStack stack = event.getStack();
//        MultiBufferSource.BufferSource immediate = mc.renderBuffers().bufferSource();
//        Vec3 cam = mc.gameRenderer.getMainCamera().position();
//        float tickDelta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
//        int baseColor = color.getColor().getRGB();
//
//        float cameraYaw = mc.gameRenderer.getMainCamera().yRot();
//        float cameraPitch = mc.gameRenderer.getMainCamera().xRot();
//
//        RenderType glowLayer = LookStarRenderPipelines.WORLD_PARTICLES_GLOW.apply(GLOW_TEXTURE);
//        VertexConsumer buf = immediate.getBuffer(glowLayer);
//
//        for (FireFlyEntity fly : flies) {
//            float lifeAlpha = fly.lifeAlpha();
//
//            int maxSegments = Math.min(fly.trail.size(), 10);
//            if (lifeAlpha <= 0.01f || maxSegments < 2) continue;
//
//            Vec3 headPos = new Vec3(fly.interpX(tickDelta), fly.interpY(tickDelta), fly.interpZ(tickDelta));
//
//            List<Vec3> pts = new ArrayList<>();
//            pts.add(headPos);
//            pts.add(new Vec3(fly.prevX, fly.prevY, fly.prevZ));
//            for (int i = 1; i < maxSegments; i++) {
//                TrailPoint tp = fly.trail.get(i);
//                pts.add(new Vec3(tp.x, tp.y, tp.z));
//            }
//
//            for (int i = 0; i < pts.size() - 1; i++) {
//                Vec3 curr = pts.get(i);
//                Vec3 next = pts.get(i + 1);
//
//                float t1 = (float) i / (pts.size() - 1);
//                float t2 = (float) (i + 1) / (pts.size() - 1);
//
//                float w1 = 0.05f * (1f - t1);
//                float w2 = 0.05f * (1f - t2);
//
//                float a1 = (i == 0) ? 0 : (float) Math.pow(1f - t1, 2) * lifeAlpha;
//                float a2 = (float) Math.pow(1f - t2, 2) * lifeAlpha;
//
//                Vec3 dir = next.subtract(curr);
//                if (dir.lengthSqr() < 0.0001) continue;
//                dir = dir.normalize();
//
//                Vec3 camDir = curr.subtract(cam).normalize();
//                Vec3 side = dir.cross(camDir).normalize();
//
//                int col1 = ColorUtil.replAlpha(baseColor, (int) (a1 * 255));
//                int col2 = ColorUtil.replAlpha(baseColor, (int) (a2 * 255));
//
//                float rx1 = (float) (curr.x - cam.x);
//                float ry1 = (float) (curr.y - cam.y);
//                float rz1 = (float) (curr.z - cam.z);
//                float rx2 = (float) (next.x - cam.x);
//                float ry2 = (float) (next.y - cam.y);
//                float rz2 = (float) (next.z - cam.z);
//
//                buf.addVertex(stack.last().pose(), rx1 + (float) side.x * w1, ry1 + (float) side.y * w1, rz1 + (float) side.z * w1).setUv(0.5f, 0f).setColor(col1);
//                buf.addVertex(stack.last().pose(), rx1 - (float) side.x * w1, ry1 - (float) side.y * w1, rz1 - (float) side.z * w1).setUv(0.5f, 1f).setColor(col1);
//                buf.addVertex(stack.last().pose(), rx2 - (float) side.x * w2, ry2 - (float) side.y * w2, rz2 - (float) side.z * w2).setUv(0.5f, 1f).setColor(col2);
//                buf.addVertex(stack.last().pose(), rx2 + (float) side.x * w2, ry2 + (float) side.y * w2, rz2 + (float) side.z * w2).setUv(0.5f, 0f).setColor(col2);
//            }
//        }
//
//        immediate.endBatch(glowLayer);
//        buf = immediate.getBuffer(glowLayer);
//
//        for (FireFlyEntity fly : flies) {
//            float lifeAlpha = fly.lifeAlpha();
//            if (lifeAlpha <= 0.01f) continue;
//
//            float p = fly.pulseAlpha() * lifeAlpha;
//
//            float relX = (float) (fly.interpX(tickDelta) - cam.x);
//            float relY = (float) (fly.interpY(tickDelta) - cam.y);
//            float relZ = (float) (fly.interpZ(tickDelta) - cam.z);
//
//            stack.pushPose();
//            stack.translate(relX, relY, relZ);
//            stack.mulPose(Axis.YP.rotationDegrees(-cameraYaw));
//            stack.mulPose(Axis.XP.rotationDegrees(cameraPitch));
//            stack.translate(0, 0, 0.02f);
//            Matrix4f mat = stack.last().pose();
//
//            emitQuad(buf, mat, 1.7f, ColorUtil.replAlpha(baseColor, (int) (p * 0.15f * 255)));
//            emitQuad(buf, mat, 0.95f, ColorUtil.replAlpha(baseColor, (int) (p * 0.40f * 255)));
//            emitQuad(buf, mat, 0.40f, ColorUtil.replAlpha(baseColor, (int) (p * 0.85f * 255)));
//            emitQuad(buf, mat, 0.15f, ColorUtil.replAlpha(0xFFFFFF, (int) (p * 255)));
//
//            stack.popPose();
//        }
//
//        immediate.endBatch();
//    }
//
//    private static void emitQuad(VertexConsumer buf, Matrix4f mat, float size, int argb) {
//        float h = size * 0.5f;
//        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF, a = (argb >>> 24);
//        buf.addVertex(mat, -h, -h, 0).setUv(0, 1).setColor(r, g, b, a);
//        buf.addVertex(mat, h, -h, 0).setUv(1, 1).setColor(r, g, b, a);
//        buf.addVertex(mat, h, h, 0).setUv(1, 0).setColor(r, g, b, a);
//        buf.addVertex(mat, -h, h, 0).setUv(0, 0).setColor(r, g, b, a);
//    }
//
//    private static class TrailPoint {
//        double x, y, z;
//        TrailPoint(double x, double y, double z) {
//            this.x = x;
//            this.y = y;
//            this.z = z;
//        }
//    }
//
//    private static class FireFlyEntity {
//        double x, y, z, prevX, prevY, prevZ;
//        double velX, velY, velZ;
//        double targetVelX, targetVelY, targetVelZ;
//        final long spawnTime = System.currentTimeMillis();
//        long lastDirectionChange = System.currentTimeMillis();
//        final List<TrailPoint> trail = new ArrayList<>();
//        final int maxTrailLength;
//        final Random rng = new Random();
//
//        FireFlyEntity(double x, double y, double z,
//                      double velX, double velY, double velZ,
//                      int maxTrailLength) {
//            this.x = this.prevX = x;
//            this.y = this.prevY = y;
//            this.z = this.prevZ = z;
//            this.velX = this.targetVelX = velX;
//            this.velY = this.targetVelY = velY;
//            this.velZ = this.targetVelZ = velZ;
//            this.maxTrailLength = maxTrailLength;
//        }
//
//        void update(float maxSpeed, Vec3 playerPos) {
//            prevX = x;
//            prevY = y;
//            prevZ = z;
//
//            if (System.currentTimeMillis() - lastDirectionChange > 2000 + rng.nextInt(2000)) {
//                double angle = Math.toRadians(rng.nextDouble() * 360);
//                double pitch = Math.toRadians((rng.nextDouble() - 0.5) * 40);
//                targetVelX = -Math.sin(angle) * Math.cos(pitch) * FireFlyModule.SPEED;
//                targetVelY = Math.sin(pitch) * FireFlyModule.SPEED * 0.3;
//                targetVelZ = Math.cos(angle) * Math.cos(pitch) * FireFlyModule.SPEED;
//                lastDirectionChange = System.currentTimeMillis();
//            }
//
//            double dx = playerPos.x - x, dy = playerPos.y + 1.0 - y, dz = playerPos.z - z;
//            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
//            if (dist > SPAWN_RADIUS) {
//                targetVelX += (dx / dist) * FireFlyModule.SPEED * 0.15;
//                targetVelY += (dy / dist) * FireFlyModule.SPEED * 0.15;
//                targetVelZ += (dz / dist) * FireFlyModule.SPEED * 0.15;
//            }
//
//            double lerpF = 0.02;
//            velX += (targetVelX - velX) * lerpF;
//            velY += (targetVelY - velY) * lerpF;
//            velZ += (targetVelZ - velZ) * lerpF;
//
//            double wobble = 0.03;
//            velX += (rng.nextDouble() - 0.5) * wobble;
//            velY += (rng.nextDouble() - 0.5) * wobble;
//            velZ += (rng.nextDouble() - 0.5) * wobble;
//
//            velX = Mth.clamp(velX, -maxSpeed, maxSpeed);
//            velY = Mth.clamp(velY, -maxSpeed, maxSpeed);
//            velZ = Mth.clamp(velZ, -maxSpeed, maxSpeed);
//
//            x += velX;
//            y += velY;
//            z += velZ;
//
//            trail.add(0, new TrailPoint(x, y, z));
//            while (trail.size() > maxTrailLength) trail.remove(trail.size() - 1);
//        }
//
//        boolean isDead(Vec3 playerPos) {
//            double dx = x - playerPos.x, dy = y - playerPos.y, dz = z - playerPos.z;
//            return dx * dx + dy * dy + dz * dz > 80 * 80;
//        }
//
//        double interpX(float td) {
//            return Mth.lerp(td, prevX, x);
//        }
//
//        double interpY(float td) {
//            return Mth.lerp(td, prevY, y);
//        }
//
//        double interpZ(float td) {
//            return Mth.lerp(td, prevZ, z);
//        }
//
//        float pulseAlpha() {
//            double pulse = 0.8 + 0.2 * Math.sin((System.currentTimeMillis() - spawnTime) / 200.0);
//            return (float) pulse;
//        }
//
//        float lifeAlpha() {
//            long age = System.currentTimeMillis() - spawnTime;
//            return age < 1000 ? age / 1000f : 1f;
//        }
//    }
//}
