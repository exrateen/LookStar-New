package dev.lookstar.client.module.impl.visual;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.TotemPopEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.LookStarRenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.awt.*;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@ModuleMetadata(name = "TotemPopChams", description = "Показывает фантом игрока при тотеме", category = ModuleCategory.VISUAL)
public class TotemPopChamsModule extends ClientModule {

    public static final BooleanSetting filledModelEnabled = new BooleanSetting("Заливка", true);
    public static final ColorSetting filledColor = new ColorSetting("Цвет Заливки", new Color(0, 255, 120, 120));
    public static final BooleanSetting wireframeEnabled = new BooleanSetting("Сетка", true);
    public static final ColorSetting wireframeColor = new ColorSetting("Цвет Сетки", new Color(255, 255, 255, 255));
    public static final NumberSetting wireframeThickness = new NumberSetting("Толщина сетки", 1.0, 1.0, 5.0);
    public static final NumberSetting lifeTimeSetting = new NumberSetting("Время жизни", 10, 10, 900);
    public static final BooleanSetting fadeOut = new BooleanSetting("Затухание", true);
    public static final ModeSetting animationMode = new ModeSetting("Animation Mode", "Soul", "Soul", "Ascend", "Spin", "Pray");
    public static final ModeSetting ghostMode = new ModeSetting("Ghost Mode", "Normal", "Normal", "Soul", "Shadow", "Distorted", "Giant", "Mini");
    public static final BooleanSetting soulAnimation = new BooleanSetting("Soul Animation", true);
    public static final NumberSetting soulSpeed = new NumberSetting("Soul Speed", 0.2, 0.2, 5.0);
    private final Set<CapturedPlayer> positions = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final ChamExtractor extractor = new ChamExtractor();

    public TotemPopChamsModule() {
        addSettings(filledModelEnabled, filledColor, wireframeEnabled, wireframeColor, wireframeThickness, lifeTimeSetting, fadeOut, soulAnimation, soulSpeed, animationMode, ghostMode);
    }

    @Override
    public void onDisable() {
        positions.clear();
        super.onDisable();
    }

    @SubscribeEvent
    public void onTotemPop(TotemPopEvent event) {

        if (!isState()) {
            return;
        }

        if (mc.level == null || event.getPlayer() == null) {
            return;
        }

        positions.add(new CapturedPlayer(mc.level, event.getPlayer()));
    }

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent event) {

        if (!isState()) {
            return;
        }

        if (event.getStage() != WorldRenderEvent.Stage.AFTER_LEVEL) {
            return;
        }

        if (positions.isEmpty()) {
            return;
        }

        positions.forEach(player -> player.tickAge(positions));

        extractor.extract(event.getMatrices(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(true), positions);
    }

    private static class CapturedPlayer extends RemotePlayer {

        public int tickCount = 0;

        public PlayerModel model;
        public AvatarRenderState state;

        public float statePitch;
        public float glidingProcess;
        public float flyingRotation;

        public CapturedPlayer(final ClientLevel world, final Player original) {
            super(world, new GameProfile(UUID.randomUUID(), "TotemPop"));

            this.copyPosition(original);

            this.yBodyRot = original.yBodyRot;
            this.yHeadRot = original.yHeadRot;

            Minecraft client = Minecraft.getInstance();

            this.state = (AvatarRenderState) client.getEntityRenderDispatcher().getRenderer(this).createRenderState(this, 0F);

            this.flyingRotation = state.flyingYRot;
            this.statePitch = state.xRot;
            this.glidingProcess = state.fallFlyingScale();

            PlayerModel originalModel = (PlayerModel) ((LivingEntityRenderer<?, ?, ?>) client.getEntityRenderDispatcher().getRenderer(original)).getModel();

            this.model = new PlayerModel(client.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);

            copy(this.model.head, originalModel.head);
            copy(this.model.body, originalModel.body);
            copy(this.model.leftArm, originalModel.leftArm);
            copy(this.model.rightArm, originalModel.rightArm);
            copy(this.model.leftLeg, originalModel.leftLeg);
            copy(this.model.rightLeg, originalModel.rightLeg);
        }

        private void copy(ModelPart target, ModelPart source) {
            target.xRot = source.xRot;
            target.yRot = source.yRot;
            target.zRot = source.zRot;

            target.x = source.x;
            target.y = source.y;
            target.z = source.z;
        }

        public void tickAge(Set<CapturedPlayer> container) {
            tickCount++;

            if (tickCount >= lifeTimeSetting.getValue()) {
                remove(RemovalReason.DISCARDED);
                container.remove(this);
            }
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isCreative() {
            return false;
        }
    }

    private static class ChamExtractor {

        private static final int LIGHT = 15728880;

        private final WireframePartExtractor wireframeExtractor = new WireframePartExtractor();

        public void extract(final PoseStack matrices, final float delta, Set<CapturedPlayer> positions) {

            final MultiBufferSource.BufferSource immediate =
                    Minecraft.getInstance().renderBuffers().bufferSource();

            for (final CapturedPlayer player : positions) {

                renderPlayerModel(matrices, player, immediate, delta);
                renderWireframe(matrices, player, immediate, delta);
            }

            immediate.endBatch();
        }

        private float alpha(CapturedPlayer player, float delta) {
            if (!fadeOut.isEnabled()) {
                return 1f;
            }

            float time = player.tickCount + delta;

            return Mth.clamp(1f - (time / lifeTimeSetting.getValue()), 0f, 1f);
        }

        private int applyAlpha(int color, float alpha) {
            int a = (int) (((color >> 24) & 255) * alpha);

            return (a << 24) | (color & 0xFFFFFF);
        }

        private void renderPlayerModel(PoseStack matrices, CapturedPlayer player, MultiBufferSource.BufferSource immediate, float delta) {

            if (!filledModelEnabled.isEnabled()) {
                return;
            }

            setup(matrices, player, delta);

            VertexConsumer buffer = immediate.getBuffer(LookStarRenderTypes.TRANSLUCENT_ENTITY_HIGHLIGHT);

            int color = applyAlpha(filledColor.getColor().getRGB(), alpha(player, delta));
            player.model.renderToBuffer(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);

            matrices.popPose();
        }

        private void renderWireframe(PoseStack matrices, CapturedPlayer player, MultiBufferSource.BufferSource immediate, float delta) {

            if (!wireframeEnabled.isEnabled()) {
                return;
            }

            setup(matrices, player, delta);

            VertexConsumer buffer = immediate.getBuffer(LookStarRenderTypes.WIREFRAME);

            int color = applyAlpha(wireframeColor.getColor().getRGB(), alpha(player, delta));

            wireframeExtractor.extractModelPart(player.model.head, matrices, buffer, color, wireframeThickness.getValue());
            wireframeExtractor.extractModelPart(player.model.body, matrices, buffer, color, wireframeThickness.getValue());
            wireframeExtractor.extractModelPart(player.model.leftArm, matrices, buffer, color, wireframeThickness.getValue());
            wireframeExtractor.extractModelPart(player.model.rightArm, matrices, buffer, color, wireframeThickness.getValue());
            wireframeExtractor.extractModelPart(player.model.leftLeg, matrices, buffer, color, wireframeThickness.getValue());
            wireframeExtractor.extractModelPart(player.model.rightLeg, matrices, buffer, color, wireframeThickness.getValue());

            matrices.popPose();
        }

        private void setup(PoseStack stack, CapturedPlayer player, float delta) {

            stack.pushPose();

            var camera = Minecraft.getInstance()
                    .getEntityRenderDispatcher()
                    .camera;

            if (camera == null) {
                return;
            }

            Vec3 camPos = camera.position();

            float time =
                    (player.tickCount + delta)
                            * soulSpeed.getValue();

            float rise = 0F;
            float sway = 0F;
            float spin;

            player.model.head.xRot = 0F;
            player.model.body.xRot = 0F;

            player.model.leftArm.xRot = 0F;
            player.model.rightArm.xRot = 0F;

            player.model.leftArm.yRot = 0F;
            player.model.rightArm.yRot = 0F;

            player.model.leftArm.zRot = 0F;
            player.model.rightArm.zRot = 0F;

            player.model.leftLeg.xRot = 0F;
            player.model.rightLeg.xRot = 0F;

            player.model.leftLeg.yRot = 0F;
            player.model.rightLeg.yRot = 0F;

            /*
             * ANIMATION MODES
             */

            if (animationMode.is("Ascend")) {

                rise = time * 0.025f;

                player.model.head.xRot =
                        (float) Math.toRadians(45);
            } else if (animationMode.is("HeadDown")) {

                /*
                 * Ровный игрок
                 * Только голова вниз
                 */

                rise = time * 0.02f;

                sway =
                        Mth.sin(time * 0.08f)
                                * 0.015f;

                player.model.head.xRot =
                        (float) Math.toRadians(45);
            } else if (animationMode.is("Soul")) {

                rise = time * 0.03f;

                sway =
                        Mth.sin(time * 0.15f)
                                * 0.05f;

                player.model.head.xRot =
                        (float) Math.toRadians(45);

                player.model.leftArm.xRot =
                        (float) Math.toRadians(-120);

                player.model.rightArm.xRot =
                        (float) Math.toRadians(-120);

                player.model.leftLeg.xRot =
                        (float) Math.toRadians(15);

                player.model.rightLeg.xRot =
                        (float) Math.toRadians(15);

                stack.mulPose(
                        Axis.XP.rotationDegrees(-10f)
                );
            } else if (animationMode.is("Fallen")) {

                player.model.head.xRot =
                        (float) Math.toRadians(90);

                player.model.leftArm.zRot =
                        (float) Math.toRadians(-25);

                player.model.rightArm.zRot =
                        (float) Math.toRadians(25);

                player.model.leftLeg.xRot =
                        (float) Math.toRadians(20);

                player.model.rightLeg.xRot =
                        (float) Math.toRadians(-20);

                stack.mulPose(
                        Axis.ZP.rotationDegrees(90F)
                );

                rise =
                        Mth.sin(time * 0.08f)
                                * 0.05f;
            } else if (animationMode.is("Spin")) {

                rise = time * 0.02f;

                spin = time * 12f;

                player.model.leftArm.xRot =
                        (float) Math.toRadians(-180);

                player.model.rightArm.xRot =
                        (float) Math.toRadians(-180);

                player.model.leftLeg.xRot =
                        (float) Math.toRadians(35);

                player.model.rightLeg.xRot =
                        (float) Math.toRadians(-35);

                stack.mulPose(
                        Axis.YP.rotationDegrees(spin)
                );
            } else if (animationMode.is("Pray")) {

                rise =
                        Mth.sin(time * 0.12f)
                                * 0.08f;

                player.model.head.xRot =
                        (float) Math.toRadians(25);

                player.model.leftArm.xRot =
                        (float) Math.toRadians(-35);

                player.model.rightArm.xRot =
                        (float) Math.toRadians(-35);

                player.model.leftArm.yRot =
                        (float) Math.toRadians(-15);

                player.model.rightArm.yRot =
                        (float) Math.toRadians(15);
            }

            stack.translate(
                    player.getX() - camPos.x + sway,
                    player.getY() - camPos.y + rise,
                    player.getZ() - camPos.z
            );

            stack.mulPose(
                    Axis.YP.rotationDegrees(
                            180 - player.yBodyRot
                    )
            );

            stack.scale(-1F, -1F, 1F);

            /*
             * GHOST MODES
             */

            if (ghostMode.is("Normal")) {

                stack.scale(
                        0.8f,
                        0.9f,
                        0.8f
                );
            } else if (ghostMode.is("Soul")) {

                stack.scale(
                        0.65f,
                        1.15f,
                        0.65f
                );

            } else if (ghostMode.is("Shadow")) {

                stack.scale(
                        1.0f,
                        0.85f,
                        1.0f
                );

                stack.mulPose(
                        Axis.XP.rotationDegrees(-5f)
                );
            } else if (ghostMode.is("Distorted")) {

                float distort =
                        1F +
                                (
                                        Mth.sin(time * 0.35f)
                                                * 0.15f
                                );

                stack.scale(
                        distort,
                        1.2f,
                        0.6f
                );

                stack.mulPose(
                        Axis.ZP.rotationDegrees(
                                Mth.sin(time * 0.2f)
                                        * 8f
                        )
                );
            } else if (ghostMode.is("Giant")) {

                stack.scale(
                        1.4f,
                        1.4f,
                        1.4f
                );
            } else if (ghostMode.is("Mini")) {

                stack.scale(
                        0.45f,
                        0.45f,
                        0.45f
                );

            }

            stack.translate(0F, -1.5F, 0F);
        }

        private static class WireframePartExtractor {

            public void extractModelPart(final ModelPart part, final PoseStack matrices, final VertexConsumer buffer, final int color, final double lineWidth) {

                matrices.pushPose();

                part.translateAndRotate(matrices);

                final Matrix4f matrix = matrices.last().pose();

                for (ModelPart.Cube cuboid : part.cubes) {

                    float minX = cuboid.minX / 16F;
                    float minY = cuboid.minY / 16F;
                    float minZ = cuboid.minZ / 16F;

                    float maxX = cuboid.maxX / 16F;
                    float maxY = cuboid.maxY / 16F;
                    float maxZ = cuboid.maxZ / 16F;

                    box(buffer, matrix, (float) lineWidth, minX, minY, minZ, maxX, maxY, maxZ, color);
                }

                matrices.popPose();
            }

            private void box(VertexConsumer buffer, Matrix4f matrix, float lineWidth, float x1, float y1, float z1, float x2, float y2, float z2, int color) {

                Vector3f[] v = {
                        new Vector3f(x1, y1, z1),
                        new Vector3f(x2, y1, z1),
                        new Vector3f(x2, y2, z1),
                        new Vector3f(x1, y2, z1),

                        new Vector3f(x1, y1, z2),
                        new Vector3f(x2, y1, z2),
                        new Vector3f(x2, y2, z2),
                        new Vector3f(x1, y2, z2)
                };

                int[][] e = {
                        {0, 1}, {1, 2}, {2, 3}, {3, 0},
                        {4, 5}, {5, 6}, {6, 7}, {7, 4},
                        {0, 4}, {1, 5}, {2, 6}, {3, 7}
                };

                int a = (color >> 24) & 255;
                int r = (color >> 16) & 255;
                int g = (color >> 8) & 255;
                int b = color & 255;

                for (int[] edge : e) {

                    Vector3f from = v[edge[0]];
                    Vector3f to = v[edge[1]];

                    Vector3f normal = new Vector3f(to).sub(from).normalize();

                    buffer.addVertex(matrix, from.x, from.y, from.z)
                            .setColor(r, g, b, a)
                            .setLineWidth(lineWidth)
                            .setNormal(normal.x, normal.y, normal.z);

                    buffer.addVertex(matrix, to.x, to.y, to.z)
                            .setColor(r, g, b, a)
                            .setLineWidth(lineWidth)
                            .setNormal(normal.x, normal.y, normal.z);
                }
            }
        }
    }
}