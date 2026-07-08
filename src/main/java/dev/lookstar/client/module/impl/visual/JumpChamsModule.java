package dev.lookstar.client.module.impl.visual;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.impl.client.ScaleF5Module;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.awt.*;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@ModuleMetadata(name = "JumpChams", description = "Оставляет фантом игрока при прыжке", category = ModuleCategory.VISUAL)
public class JumpChamsModule extends ClientModule {

    public static final BooleanSetting filledModelEnabled = new BooleanSetting("Заливка", true);
    public static final ColorSetting filledColor = new ColorSetting("Цвет Заливки", new Color(0, 150, 255, 100));
    public static final BooleanSetting wireframeEnabled = new BooleanSetting("Сетка", true);
    public static final ColorSetting wireframeColor = new ColorSetting("Цвет Сетки", new Color(255, 255, 255, 255));
    public static final NumberSetting wireframeThickness = new NumberSetting("Толщина сетки", 1.0, 1.0, 5.0);
    public static final NumberSetting lifeTimeSetting = new NumberSetting("Время жизни", 10, 35, 200);
    public static final BooleanSetting fadeOut = new BooleanSetting("Затухание", true);
    public static final BooleanSetting disperse = new BooleanSetting("Разлет частей", false);
    public static final NumberSetting disperseSpeed = new NumberSetting("Скорость разлета", 1.0, 1.0, 10.0);
    public static final NumberSetting disperseMaxDistance = new NumberSetting("Дистанция разлета", 0.5, 0.5, 10.0);
    public static final BooleanSetting onlyThirdPerson = new BooleanSetting("Только F5", false);

    private final Set<CapturedPlayer> positions = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final ChamExtractor extractor = new ChamExtractor();
    private boolean wasOnGround = true;

    public JumpChamsModule() {
        addSettings(filledModelEnabled, filledColor, wireframeEnabled, wireframeColor, onlyThirdPerson, wireframeThickness, lifeTimeSetting, fadeOut, disperse, disperseSpeed, disperseMaxDistance);
    }

    @Override
    public void onDisable() {
        positions.clear();
        wasOnGround = true;
        super.onDisable();
    }

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent event) {

        if (!isState()) {
            return;
        }

        if (event.getStage() != WorldRenderEvent.Stage.AFTER_LEVEL) {
            return;
        }

        /*
         * Только от F5
         */
        if (onlyThirdPerson.isEnabled() && mc.options.getCameraType().isFirstPerson()) {
            return;
        }

        if (mc.player != null && mc.level != null) {

            boolean onGround = mc.player.onGround();

            if (wasOnGround && !onGround && mc.player.getDeltaMovement().y > 0) {
                positions.add(new CapturedPlayer(mc.level, mc.player));
            }

            wasOnGround = onGround;
        }

        if (positions.isEmpty()) {
            return;
        }

        positions.forEach(player -> player.tickAge(positions));

        extractor.extract(event.getMatrices(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(true),
                positions
        );
    }

    private static class CapturedPlayer extends RemotePlayer {

        public int tickCount = 0;

        public float statePitch;
        public float glidingProcess;
        public float flyingRotation;
        public float animPos;

        public PlayerModel model;
        public AvatarRenderState state;

        public CapturedPlayer(final ClientLevel world, final Player original) {
            super(world, new GameProfile(UUID.randomUUID(), "Captured Jump"));

            this.copyPosition(original);

            this.xo = original.xo;
            this.yo = original.yo;
            this.zo = original.zo;

            this.yRotO = original.yRotO;
            this.xRotO = original.xRotO;

            this.walkAnimation.setSpeed(original.walkAnimation.speed());
            this.animPos = original.walkAnimation.position();

            Minecraft client = Minecraft.getInstance();

            this.state = (AvatarRenderState)
                    client.getEntityRenderDispatcher().getRenderer(this).createRenderState(this, 0F);

            this.state.attackTime = original.attackAnim;
            this.state.isDiscrete = original.isShiftKeyDown();
            this.state.fallFlyingTimeInTicks = original.getFallFlyingTicks();

            this.flyingRotation = state.flyingYRot;
            this.statePitch = state.xRot;
            this.glidingProcess = state.fallFlyingScale();

            PlayerModel originalModel = (PlayerModel)
                    ((LivingEntityRenderer<?, ?, ?>)
                            client.getEntityRenderDispatcher()
                                    .getRenderer(original))
                            .getModel();

            this.model = new PlayerModel(client.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);

            copyModelPartTransform(this.model.head, originalModel.head);
            copyModelPartTransform(this.model.hat, originalModel.hat);
            copyModelPartTransform(this.model.body, originalModel.body);
            copyModelPartTransform(this.model.leftArm, originalModel.leftArm);
            copyModelPartTransform(this.model.rightArm, originalModel.rightArm);
            copyModelPartTransform(this.model.leftLeg, originalModel.leftLeg);
            copyModelPartTransform(this.model.rightLeg, originalModel.rightLeg);

            this.yBodyRot = original.yBodyRot;
            this.yBodyRotO = original.yBodyRotO;

            this.yHeadRot = original.yHeadRot;
            this.yHeadRotO = original.yHeadRotO;

            this.attackAnim = original.attackAnim;
            this.swingTime = original.swingTime;

            this.setShiftKeyDown(original.isShiftKeyDown());
            this.setPose(original.getPose());
        }

        private void copyModelPartTransform(
                final ModelPart target,
                final ModelPart source
        ) {
            target.xRot = source.xRot;
            target.yRot = source.yRot;
            target.zRot = source.zRot;

            target.x = source.x;
            target.y = source.y;
            target.z = source.z;

            target.xScale = source.xScale;
            target.yScale = source.yScale;
            target.zScale = source.zScale;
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

        @Override
        public boolean isPushable() {
            return false;
        }
    }

    private static class ChamConfigState {

        public boolean renderFillModel;
        public boolean renderWireframe;

        public boolean disperseState;
        public boolean fadeOutState;

        public double disperseSpeedState;
        public double disperseMaxDistanceState;

        public double lifeTimeState;
        public double wireframeThicknessState;

        public int filledColorState;
        public int wireframeColorState;

        public float displacementAmount;
        public float alpha;

        public void updateConfigRenderState(
                final CapturedPlayer player,
                final float delta
        ) {
            renderFillModel = filledModelEnabled.isEnabled();
            renderWireframe = wireframeEnabled.isEnabled();

            disperseState = disperse.isEnabled();
            fadeOutState = fadeOut.isEnabled();

            disperseSpeedState = disperseSpeed.getValue();
            disperseMaxDistanceState = disperseMaxDistance.getValue();

            lifeTimeState = lifeTimeSetting.getValue();
            wireframeThicknessState = wireframeThickness.getValue();

            filledColorState = filledColor.getColor().getRGB();
            wireframeColorState = wireframeColor.getColor().getRGB();

            displacementAmount = displacement(player, delta);
            alpha = alpha(player, delta);
        }

        private float displacement(final CapturedPlayer player, final float delta) {
            if (!disperseState) {
                return 0f;
            }

            final float time = Math.max(0f, player.tickCount + delta);

            /*
             * Нормализованная скорость:
             * 1.0 -> медленно
             * 10.0 -> очень быстро
             */
            final float speed = (float) disperseSpeedState / 10.0f;

            /*
             * Плавное увеличение дистанции
             */
            final float progress = time * speed * 0.12f;

            /*
             * Ограничиваем максимумом
             */
            return Math.min(progress, (float) disperseMaxDistanceState);
        }

        private float alpha(final CapturedPlayer player, final float delta) {
            if (!fadeOutState) {
                return 1f;
            }

            final float s = Math.max(0, player.tickCount - 1 + delta);

            final float fadeStart =
                    (float) (lifeTimeState * 0.8f);

            final float lifeAlpha = s >= fadeStart ? (float) (1f - ((s - fadeStart) / (lifeTimeState - fadeStart))) : 1f;

            final float disperseAlpha = disperseState ? (float) (1f - (displacementAmount / disperseMaxDistanceState)) : 1f;

            return Mth.clamp(lifeAlpha * disperseAlpha, 0f, 1f);
        }
    }

    private static class ChamExtractor {

        private static final int LIGHT = 15728880;

        private final WireframePartExtractor wireframeExtractor = new WireframePartExtractor();

        private final ChamConfigState state = new ChamConfigState();

        public void extract(final PoseStack matrices, final float delta, Set<CapturedPlayer> positions) {
            final MultiBufferSource.BufferSource immediate = Minecraft.getInstance().renderBuffers().bufferSource();

            for (final CapturedPlayer player : positions) {

                state.updateConfigRenderState(player, delta);

                if (state.renderFillModel) {
                    renderPlayerModel(matrices, player, immediate);
                }

                if (state.renderWireframe) {
                    renderWireframe(matrices, player, immediate);
                }
            }

            immediate.endBatch();
        }

        private void renderPlayerModel(final PoseStack matrices, final CapturedPlayer player, final MultiBufferSource.BufferSource immediate) {
            setupAndPush(matrices, player);

            final PlayerModel model = player.model;

            setupRenderState(model);
            applyFlyingTransforms(player, matrices);

            final VertexConsumer buffer = immediate.getBuffer(LookStarRenderTypes.TRANSLUCENT_ENTITY_HIGHLIGHT);

            final int color = alphaColor(state.filledColorState, state.alpha);

            if (!state.disperseState) {
                model.renderToBuffer(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);

            } else {

                for (final BodyPart part : BodyPart.values()) {

                    Vec3 pos = getPartDisplacement(player, part);

                    matrices.pushPose();

                    matrices.translate(pos.x(), pos.y(), pos.z());

                    renderModelPart(model, part, matrices, buffer, color);

                    matrices.popPose();
                }
            }

            matrices.popPose();
        }

        private void renderWireframe(final PoseStack matrices, final CapturedPlayer player, final MultiBufferSource.BufferSource immediate) {
            setupAndPush(matrices, player);

            final PlayerModel model = player.model;

            setupRenderState(model);
            applyFlyingTransforms(player, matrices);

            final VertexConsumer buffer = immediate.getBuffer(LookStarRenderTypes.WIREFRAME);

            final int color = alphaColor(state.wireframeColorState, state.alpha);

            for (final BodyPart part : BodyPart.values()) {

                final Vec3 disp = getPartDisplacement(player, part);

                matrices.pushPose();

                matrices.translate(disp.x(), disp.y(), disp.z());

                renderWireframePart(model, part, matrices, buffer, color);

                matrices.popPose();
            }

            matrices.popPose();
        }

        private int alphaColor(final int baseColor, final float alphaMultiplier) {
            final int newAlpha = Mth.clamp((int) (((baseColor >> 24) & 0xFF) * alphaMultiplier), 0, 255);

            return (newAlpha << 24) | (baseColor & 0x00FFFFFF);
        }

        private void renderModelPart(final PlayerModel model, final BodyPart part, final PoseStack matrices, final VertexConsumer buffer, final int color) {
            switch (part) {
                case HEAD -> model.head.render(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);
                case BODY -> model.body.render(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);
                case LEFT_ARM -> model.leftArm.render(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);
                case RIGHT_ARM -> model.rightArm.render(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);
                case LEFT_LEG -> model.leftLeg.render(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);
                case RIGHT_LEG -> model.rightLeg.render(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);
            }
        }

        private void renderWireframePart(final PlayerModel model, final BodyPart part, final PoseStack matrices, final VertexConsumer buffer, final int color) {
            switch (part) {
                case HEAD ->
                        wireframeExtractor.extractModelPart(model.head, matrices, buffer, color, state.wireframeThicknessState);
                case BODY ->
                        wireframeExtractor.extractModelPart(model.body, matrices, buffer, color, state.wireframeThicknessState);
                case LEFT_ARM ->
                        wireframeExtractor.extractModelPart(model.leftArm, matrices, buffer, color, state.wireframeThicknessState);
                case RIGHT_ARM ->
                        wireframeExtractor.extractModelPart(model.rightArm, matrices, buffer, color, state.wireframeThicknessState);
                case LEFT_LEG ->
                        wireframeExtractor.extractModelPart(model.leftLeg, matrices, buffer, color, state.wireframeThicknessState);
                case RIGHT_LEG ->
                        wireframeExtractor.extractModelPart(model.rightLeg, matrices, buffer, color, state.wireframeThicknessState);
            }
        }

        private Vec3 getPartDisplacement(
                final CapturedPlayer player,
                final BodyPart part
        ) {
            if (!state.disperseState) {
                return Vec3.ZERO;
            }

            final long seed =
                    player.getUUID().getMostSignificantBits()
                            ^ player.getUUID().getLeastSignificantBits()
                            ^ part.ordinal();

            final RandomSource rand =
                    RandomSource.create(seed);

            final Vec3 base = switch (part) {
                case HEAD -> new Vec3(0, -1, 0);
                case BODY -> Vec3.ZERO;
                case LEFT_ARM -> new Vec3(1, 0, 0);
                case RIGHT_ARM -> new Vec3(-1, 0, 0);
                case LEFT_LEG -> new Vec3(0.3, 1, 0);
                case RIGHT_LEG -> new Vec3(-0.3, 1, 0);
            };

            final Vec3 noise = new Vec3((rand.nextDouble() - 0.5) * 0.5, (rand.nextDouble() - 0.5) * 0.5, (rand.nextDouble() - 0.5) * 0.5);

            return base.add(noise).normalize().scale(state.displacementAmount);
        }

        private void setupRenderState(final PlayerModel model) {
            model.leftPants.visible = false;
            model.rightPants.visible = false;

            model.leftSleeve.visible = false;
            model.rightSleeve.visible = false;

            model.jacket.visible = false;
            model.hat.visible = false;
        }


        private void setupAndPush(final PoseStack stack, final CapturedPlayer player) {
            stack.pushPose();

            var cameraObj = Minecraft.getInstance()
                    .getEntityRenderDispatcher()
                    .camera;

            if (cameraObj == null) {
                return;
            }

            final Vec3 camera = cameraObj.position();

            stack.translate(
                    player.getX() - camera.x,
                    player.getY() - camera.y,
                    player.getZ() - camera.z
            );

            stack.mulPose(Axis.YP.rotationDegrees(180 - player.yBodyRot));

            stack.scale(-1.0F, -1.0F, 1.0F);

            /*
             * ScaleF5 support
             */
            float scale = 1.0f;

            ClientModule module =
                    dev.lookstar.client.LookStarClient
                            .getInstance()
                            .getModuleRegistry()
                            .getModule(ScaleF5Module.class);

            if (module instanceof ScaleF5Module scaleModule
                    && scaleModule.isState()) {

                scale = scaleModule.getVisualScale();
            }

            stack.scale(
                    (1.6f / 2f) * scale,
                    (1.8f / 2f) * scale,
                    (1.6f / 2f) * scale
            );

            stack.translate(
                    0.0F,
                    -1.5F,
                    0.0F
            );
        }

        private void applyFlyingTransforms(final CapturedPlayer player, final PoseStack stack) {
            if (!player.state.isAutoSpinAttack) {
                stack.mulPose(Axis.XP.rotationDegrees(player.glidingProcess * (90.0F - player.statePitch)));
            }

            if (player.state.shouldApplyFlyingYRot) {
                stack.mulPose(Axis.YP.rotation(player.flyingRotation));
            }
        }

        private enum BodyPart {
            HEAD,
            BODY,
            LEFT_ARM,
            RIGHT_ARM,
            LEFT_LEG,
            RIGHT_LEG
        }
    }

    private static class WireframePartExtractor {

        public void extractModelPart(final ModelPart part, final PoseStack matrices, final VertexConsumer buffer, final int color, final double lineWidth) {
            matrices.pushPose();

            part.translateAndRotate(matrices);

            final Matrix4f matrix = matrices.last().pose();

            for (ModelPart.Cube cuboid : part.cubes) {

                final float minX = cuboid.minX / 16.0f;
                final float minY = cuboid.minY / 16.0f;
                final float minZ = cuboid.minZ / 16.0f;

                final float maxX = cuboid.maxX / 16.0f;
                final float maxY = cuboid.maxY / 16.0f;
                final float maxZ = cuboid.maxZ / 16.0f;

                boxLines(buffer, matrix, (float) lineWidth, minX, minY, minZ, maxX, maxY, maxZ, color);
            }

            matrices.popPose();
        }

        private void boxLines(final VertexConsumer buffer, final Matrix4f matrix, final float lineWidth, final float x1, final float y1, final float z1, final float x2, final float y2, final float z2, final int color) {
            final Vector3f[] vertices = {
                    new Vector3f(x1, y1, z1),
                    new Vector3f(x2, y1, z1),
                    new Vector3f(x2, y2, z1),
                    new Vector3f(x1, y2, z1),

                    new Vector3f(x1, y1, z2),
                    new Vector3f(x2, y1, z2),
                    new Vector3f(x2, y2, z2),
                    new Vector3f(x1, y2, z2)
            };

            final int[][] edges = {
                    {0, 1},
                    {1, 2},
                    {2, 3},
                    {3, 0},

                    {4, 5},
                    {5, 6},
                    {6, 7},
                    {7, 4},

                    {0, 4},
                    {1, 5},
                    {2, 6},
                    {3, 7}
            };

            final int a = (color >> 24) & 0xFF;
            final int r = (color >> 16) & 0xFF;
            final int g = (color >> 8) & 0xFF;
            final int b = color & 0xFF;

            for (final int[] edge : edges) {

                final Vector3f from = vertices[edge[0]];

                final Vector3f to = vertices[edge[1]];

                final Vector3f normal = new Vector3f(to).sub(from).normalize();
                buffer.addVertex(matrix, from.x, from.y, from.z).setColor(r, g, b, a).setLineWidth(lineWidth).setNormal(normal.x, normal.y, normal.z);

                buffer.addVertex(matrix, to.x, to.y, to.z).setColor(r, g, b, a).setLineWidth(lineWidth).setNormal(normal.x, normal.y, normal.z);
            }
        }
    }
}
