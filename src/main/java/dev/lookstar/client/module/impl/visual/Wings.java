package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.impl.client.ScaleF5Module;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.awt.*;

@ModuleMetadata(name = "Wings", description = "Полупрозрачные крылья за спиной", category = ModuleCategory.VISUAL)
@Environment(EnvType.CLIENT)
public class Wings extends ClientModule {

    public final ColorSetting color = new ColorSetting("Цвет", new Color(132,123,217));
    public static final BooleanSetting players = new BooleanSetting("На игроков", false);
    public static final BooleanSetting self = new BooleanSetting("На себя", true);
    public static final BooleanSetting friends = new BooleanSetting("На друзей", true);
    public final NumberSetting size = new NumberSetting("Размер", 0.05, 1.05, 1.35);


    private static final float DEFAULT_SPREAD = 8.0f;
    private static final int DEFAULT_ALPHA = 220;
    private static final int BUFFER_SIZE = 262144;



    private static final RenderPipeline TRIANGLES_ADDITIVE_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "pipeline/world/wings_triangles_additive"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, Mode.TRIANGLES)
                    .withCull(false)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.LIGHTNING)
                    .build());

    private static final RenderPipeline TRIANGLES_TRANSLUCENT_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "pipeline/world/wings_triangles_translucent"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, Mode.TRIANGLES)
                    .withCull(false)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .build());

    private static final RenderPipeline LINES_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "pipeline/world/wings_lines"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, Mode.DEBUG_LINES)
                    .withCull(false)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.LIGHTNING)
                    .build());

    private static final RenderType WING_GLOW_LAYER = RenderType.create(
            "lookstar:wings_glow",
            RenderSetup.builder(TRIANGLES_ADDITIVE_PIPELINE)
                    .bufferSize(BUFFER_SIZE)
                    .createRenderSetup());

    private static final RenderType WING_FILL_LAYER = RenderType.create(
            "lookstar:wings_fill",
            RenderSetup.builder(TRIANGLES_TRANSLUCENT_PIPELINE)
                    .bufferSize(BUFFER_SIZE)
                    .createRenderSetup());

    private static final RenderType WING_LINES_LAYER = RenderType.create(
            "lookstar:wings_lines",
            RenderSetup.builder(LINES_PIPELINE)
                    .bufferSize(BUFFER_SIZE)
                    .createRenderSetup());

    private static final WingPoint[] SHAPE = {
            new WingPoint(0.08f,  0.10f,  0.88f),
            new WingPoint(0.28f,  0.34f,  0.78f),
            new WingPoint(0.56f,  0.82f,  0.62f),
            new WingPoint(0.86f,  0.30f,  0.52f),
            new WingPoint(1.14f,  0.46f,  0.40f),
            new WingPoint(1.24f,  0.04f,  0.30f),
            new WingPoint(1.02f, -0.18f,  0.28f),
            new WingPoint(1.18f, -0.64f,  0.22f),
            new WingPoint(0.86f, -0.46f,  0.20f),
            new WingPoint(0.80f, -0.98f,  0.14f),
            new WingPoint(0.54f, -0.74f,  0.16f),
            new WingPoint(0.30f, -1.16f,  0.12f),
            new WingPoint(0.10f, -0.54f,  0.18f)
    };

    private float   selfBodyYaw;
    private boolean selfBodyYawInitialized;


    public Wings() {
        this.addSettings(color,players,self,size,friends);
    }

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent event) {
        if (mc.player == null || mc.level == null) return;

        PoseStack stack = event.getMatrices();
        float tickDelta = event.getTickDelta();
        Vec3 camera = mc.gameRenderer.getMainCamera().position();

        ByteBufferBuilder allocator = new ByteBufferBuilder(BUFFER_SIZE);

        try (allocator) {
            BufferSource immediate = MultiBufferSource.immediate(allocator);
            if (self.isEnabled() && !mc.options.getCameraType().isFirstPerson() && mc.player.isAlive() && !hasElytra(mc.player)) {
                try {
                    renderWings(stack, mc.player, tickDelta, camera, immediate);
                } catch (Exception ignored) {
                }
            }

            if (players.isEnabled() || friends.isEnabled()) {
                for (Entity entity : mc.level.entitiesForRendering()) {

                    if (!(entity instanceof Player player)) continue;
                    if (player == mc.player) continue;

                    if (!player.isAlive() || hasElytra(player)) continue;
                    if (player.isInvisible() && !hasAnyEquipment(player)) continue;

                    String name = player.getName().getString().toLowerCase();

                    boolean isFriend = LookStarClient.getInstance()
                            .getFriendManager()
                            .isFriend(name);

                    // ❌ если игрок НЕ друг и friends выключен → пропускаем
                    if (!isFriend && !players.isEnabled()) continue;

                    // ❌ если это друг, но выключена галочка friends → пропускаем
                    if (isFriend && !friends.isEnabled()) continue;

                    try {
                        renderWings(stack, player, tickDelta, camera, immediate);
                    } catch (Exception ignored) {}
                }
            }

            immediate.endBatch();
        }
    }

    private boolean hasAnyEquipment(Player player) {
        return !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                || !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                || !player.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
                || !player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
    }

    private boolean hasElytra(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
    }

    private void renderWings(PoseStack stack, Player player, float tickDelta, Vec3 camera, BufferSource immediate) {
        double x = player.xOld + (player.getX() - player.xOld) * tickDelta - camera.x;
        double y = player.yOld + (player.getY() - player.yOld) * tickDelta - camera.y;
        double z = player.zOld + (player.getZ() - player.zOld) * tickDelta - camera.z;

        float bodyYaw = resolveBodyYaw(player, tickDelta);
        float move = Mth.clamp((float) player.getDeltaMovement().horizontalDistance() * 5f, 0f, 1f);

        WingPose pose = resolvePose(player, tickDelta);
        if (pose == null) return;

        float flap = (float) Math.sin((player.tickCount + tickDelta) * pose.flapSpeed) * pose.flapAmplitude;
        float open = (DEFAULT_SPREAD + flap + move * pose.motionSpreadBoost) * pose.openMultiplier;

        float wingScale = size.getValue() * pose.scaleMultiplier;

        float playerScale = 1.0F;
        if (player == mc.player) {
            ScaleF5Module scaleModule =
                    LookStarClient.getInstance()
                            .getModuleRegistry()
                            .getModule(ScaleF5Module.class);

            if (scaleModule != null && scaleModule.isState()) {
                playerScale = scaleModule.getVisualScale();
            }
        }

        int baseColor = resolveBaseColor();
        int glowColor = resolveGlowColor();
        int coreColor = resolveCoreColor();

        stack.pushPose();
        stack.translate(x, y, z);
        stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180f - bodyYaw));

        if (pose.preTranslateY != 0f || pose.preTranslateZ != 0f) {
            stack.translate(0f, pose.preTranslateY, pose.preTranslateZ);
        }

        if (pose.pitchRotation != 0f) {
            stack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(pose.pitchRotation));
        }

        if (pose.rollRotation != 0f) {
            stack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(pose.rollRotation));
        }

        // Масштабируем только свои крылья вместе с ScaleF5
        if (player == mc.player && playerScale != 1.0F) {
            stack.scale(playerScale, playerScale, playerScale);
        }

        stack.translate(0f, pose.anchorY, pose.anchorZ);
        stack.scale(wingScale, wingScale, wingScale);

        renderWingSide(stack, -1f, open, baseColor, glowColor, coreColor, baseColor, pose, immediate);
        renderWingSide(stack, 1f, open, baseColor, glowColor, coreColor, baseColor, pose, immediate);

        stack.popPose();
    }
//    private void renderWings(PoseStack stack, Player player, float tickDelta, Vec3 camera, BufferSource immediate) {
//        double x = player.xOld + (player.getX() - player.xOld) * tickDelta - camera.x;
//        double y = player.yOld + (player.getY() - player.yOld) * tickDelta - camera.y;
//        double z = player.zOld + (player.getZ() - player.zOld) * tickDelta - camera.z;
//
//        float bodyYaw = resolveBodyYaw(player, tickDelta);
//        float move = Mth.clamp((float) player.getDeltaMovement().horizontalDistance() * 5f, 0f, 1f);
//
//        WingPose pose = resolvePose(player, tickDelta);
//        if (pose == null) return;
//
//        float flap      = (float) Math.sin((player.tickCount + tickDelta) * pose.flapSpeed) * pose.flapAmplitude;
//        float open      = (DEFAULT_SPREAD + flap + move * pose.motionSpreadBoost) * pose.openMultiplier;
//        float wingScale = size.getValue() * pose.scaleMultiplier;
//
//        int baseColor    = resolveBaseColor();
//        int glowColor    = resolveGlowColor(baseColor);
//        int coreColor    = resolveCoreColor(baseColor);
//        int outlineColor = baseColor;
//
//        stack.pushPose();
//        stack.translate(x, y, z);
//        stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180f - bodyYaw));
//
//        if (pose.preTranslateY != 0f || pose.preTranslateZ != 0f)
//            stack.translate(0f, pose.preTranslateY, pose.preTranslateZ);
//        if (pose.pitchRotation != 0f)
//            stack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(pose.pitchRotation));
//        if (pose.rollRotation != 0f)
//            stack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(pose.rollRotation));
//
//        stack.translate(0f, pose.anchorY, pose.anchorZ);
//        stack.scale(wingScale, wingScale, wingScale);
//
//        renderWingSide(stack, -1f, open, baseColor, glowColor, coreColor, outlineColor, pose, immediate);
//        renderWingSide(stack,  1f, open, baseColor, glowColor, coreColor, outlineColor, pose, immediate);
//
//        stack.popPose();
//    }

    private void renderWingSide(PoseStack stack, float side, float open,
                                int baseColor, int glowColor, int coreColor, int outlineColor,
                                WingPose pose, BufferSource immediate) {
        stack.pushPose();
        stack.translate(side * pose.sideOffset, pose.sideYOffset, pose.sideZOffset);
        stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(side * open));
        stack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(side * pose.sideRoll));
        stack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(pose.sidePitch));

        Matrix4f matrix = stack.last().pose();

        VertexConsumer glowBuf = immediate.getBuffer(WING_GLOW_LAYER);
        drawWingLayerToBuffer(glowBuf, matrix, side, 1.22f,
                setAlpha(glowColor, (int)(DEFAULT_ALPHA * 0.22f)),
                setAlpha(glowColor, 0));
        drawWingLayerToBuffer(glowBuf, matrix, side, 0.84f,
                setAlpha(coreColor, (int)(DEFAULT_ALPHA * 0.26f)),
                setAlpha(coreColor, 0));

        VertexConsumer fillBuf = immediate.getBuffer(WING_FILL_LAYER);
        drawWingLayerToBuffer(fillBuf, matrix, side, 1.0f,
                setAlpha(baseColor, DEFAULT_ALPHA),
                setAlpha(baseColor, 10));

        VertexConsumer linesBuf = immediate.getBuffer(WING_LINES_LAYER);
        drawWingOutlineToBuffer(linesBuf, matrix, side,
                setAlpha(outlineColor, (int)(DEFAULT_ALPHA * 0.62f)));
        drawWingRibsToBuffer(linesBuf, matrix, side,
                setAlpha(glowColor, (int)(DEFAULT_ALPHA * 0.20f)));

        stack.popPose();
    }

    private void drawWingLayerToBuffer(VertexConsumer buffer, Matrix4f matrix,
                                       float side, float scale, int rootColor, int edgeColor) {
        for (int i = 0; i < SHAPE.length; i++) {
            WingPoint cur  = SHAPE[i];
            WingPoint next = SHAPE[(i + 1) % SHAPE.length];
            vertex(buffer, matrix, 0f, 0f, rootColor);
            vertex(buffer, matrix, side * cur.x  * scale, cur.y  * scale,
                    applyPointAlpha(edgeColor, cur.alphaMul));
            vertex(buffer, matrix, side * next.x * scale, next.y * scale,
                    applyPointAlpha(edgeColor, next.alphaMul));
        }
    }

    private void drawWingOutlineToBuffer(VertexConsumer buffer, Matrix4f matrix,
                                         float side, int color) {
        for (int i = 0; i < SHAPE.length; i++) {
            WingPoint cur  = SHAPE[i];
            WingPoint next = SHAPE[(i + 1) % SHAPE.length];
            vertex(buffer, matrix, side * cur.x, cur.y, color);
            vertex(buffer, matrix, side * next.x, next.y, color);
        }

        WingPoint last  = SHAPE[SHAPE.length - 1];
        WingPoint first = SHAPE[0];
        vertex(buffer, matrix, side * last.x, last.y, color);
        vertex(buffer, matrix, side * first.x, first.y, color);
    }

    private void drawWingRibsToBuffer(VertexConsumer buffer, Matrix4f matrix,
                                      float side, int color) {
        int[] ribIndices = {2, 4, 7, 9, 11};
        for (int idx : ribIndices) {
            WingPoint point = SHAPE[idx];
            int rootColor = setAlpha(color, Math.max(8, (int)(alpha(color) * 0.75f)));
            int tipColor  = applyPointAlpha(color, point.alphaMul);
            vertex(buffer, matrix, 0f, 0f, rootColor);
            vertex(buffer, matrix, side * point.x * 0.96f, point.y * 0.96f, tipColor);
        }
    }

    private int applyPointAlpha(int color, float multiplier) {
        return setAlpha(color, Math.max(0, Math.min(255, (int)(alpha(color) * multiplier))));
    }

    private static int setAlpha(int color, int a) {
        return (Mth.clamp(a, 0, 255) << 24) | (color & 0x00FFFFFF);
    }

    private static int alpha(int color) { return (color >> 24) & 0xFF; }
    private static int red(int color)   { return (color >> 16) & 0xFF; }
    private static int green(int color) { return (color >>  8) & 0xFF; }
    private static int blue(int color)  { return  color        & 0xFF; }

    private void vertex(VertexConsumer buffer, Matrix4f matrix, float x, float y, int color) {
        buffer.addVertex(matrix, x, y, 0.0f)
                .setColor(red(color) / 255f, green(color) / 255f, blue(color) / 255f, alpha(color) / 255f);
    }


    private int resolveBaseColor() {
        return color.getColor().getRGB();
    }

    private int resolveGlowColor() {
        Color c = color.getColor();

        int r = Math.min(255, (int)(c.getRed() * 1.25f));
        int g = Math.min(255, (int)(c.getGreen() * 1.25f));
        int b = Math.min(255, (int)(c.getBlue() * 1.25f));

        return new Color(r, g, b, 255).getRGB();
    }

    private int resolveCoreColor() {
        Color c = color.getColor();

        int r = Math.min(255, (int)(c.getRed() * 1.5f));
        int g = Math.min(255, (int)(c.getGreen() * 1.5f));
        int b = Math.min(255, (int)(c.getBlue() * 1.5f));

        return new Color(r, g, b, 255).getRGB();
    }

    private float resolveBodyYaw(Player player, float tickDelta) {
        float target = Mth.rotLerp(tickDelta, player.yBodyRotO, player.yBodyRot);
        if (player != mc.player) return target;
        if (!selfBodyYawInitialized || player.tickCount < 2) {
            selfBodyYaw = target;
            selfBodyYawInitialized = true;
            return selfBodyYaw;
        }
        selfBodyYaw = approachDegrees(selfBodyYaw, target);
        return selfBodyYaw;
    }

    private static float approachDegrees(float current, float target) {
        float delta = Mth.wrapDegrees(target - current);
        delta = Mth.clamp(delta, -(float) 14.0, 14.0F);
        return current + delta;
    }


    private WingPose resolvePose(Player player, float tickDelta) {
        float pitch = player.getViewXRot(tickDelta);

        if (player.isFallFlying()) {

            float speed = (float) player.getDeltaMovement().length();
            float flightProgress = Mth.clamp(speed * speed * 4f, 0f, 1f);
            float pitchRotation  = flightProgress * (-90f - pitch);
            return new WingPose(0.34f, 0.46f, 0f, 0f, pitchRotation, 0f,
                    0.76f, 0.92f, 0.10f, 0.58f, 0.05f, 0.06f, -5f, -2f, 0.13f);
        }

        if (player.isInWater()) {
            return null;
        }

        if (player.isShiftKeyDown()) {
            return new WingPose(0f, 0f, 0.96f, 0.16f, 18f, 0f,
                    1f, 1f, 0.18f, 4.5f, 0.06f, 0.02f, -11f, -4f, 0.12f);
        }

        return new WingPose(0f, 0f, 1.38f, 0.16f, 0f, 0f,
                1f, 1f, 0.18f, 4.5f, 0.06f, 0.02f, -11f, -4f, 0.12f);
    }

    @Override
    public void onDisable() {
        selfBodyYawInitialized = false;
        super.onDisable();
    }

    private record WingPoint(float x, float y, float alphaMul) {
    }

    private record WingPose(float preTranslateY, float preTranslateZ, float anchorY, float anchorZ, float pitchRotation,
                            float rollRotation, float openMultiplier, float scaleMultiplier, float motionSpreadBoost,
                            float flapAmplitude, float sideOffset, float sideYOffset, float sideZOffset, float sideRoll,
                            float sidePitch, float flapSpeed) {
            WingPose(float preTranslateY, float preTranslateZ, float anchorY, float anchorZ,
                     float pitchRotation, float rollRotation, float openMultiplier, float scaleMultiplier,
                     float motionSpreadBoost, float flapAmplitude, float sideOffset, float sideZOffset,
                     float sideRoll, float sidePitch, float flapSpeed) {
                this(preTranslateY, preTranslateZ, anchorY, anchorZ, pitchRotation, rollRotation,
                        openMultiplier, scaleMultiplier, motionSpreadBoost, flapAmplitude,
                        sideOffset, 0f, sideZOffset, sideRoll, sidePitch, flapSpeed);
            }

    }
}
