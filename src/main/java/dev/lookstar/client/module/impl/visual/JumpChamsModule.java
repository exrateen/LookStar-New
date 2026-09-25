package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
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
import dev.lookstar.client.render.LookStarRenderPipelines;
import dev.lookstar.client.render.chams.ChamsBodyPart;
import dev.lookstar.client.render.chams.ChamsCapturedPlayer;
import dev.lookstar.client.render.chams.ChamsRenderer;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.awt.*;
import java.util.Collections;
import java.util.Set;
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

        positions.forEach(player -> player.tickAge(positions, lifeTimeSetting.getValue()));

        extractor.extract(event.getMatrices(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(true), positions);
    }

    private static class CapturedPlayer extends ChamsCapturedPlayer {

        public float animPos;

        public CapturedPlayer(final ClientLevel world, final Player original) {
            super(world, original, "Captured Jump");

            this.xo = original.xo;
            this.yo = original.yo;
            this.zo = original.zo;

            this.yRotO = original.yRotO;
            this.xRotO = original.xRotO;

            this.walkAnimation.setSpeed(original.walkAnimation.speed());
            this.animPos = original.walkAnimation.position();

            this.state.attackTime = original.attackAnim;
            this.state.isDiscrete = original.isShiftKeyDown();
            this.state.fallFlyingTimeInTicks = original.getFallFlyingTicks();

            this.yBodyRotO = original.yBodyRotO;
            this.yHeadRotO = original.yHeadRotO;

            this.attackAnim = original.attackAnim;
            this.swingTime = original.swingTime;

            this.setShiftKeyDown(original.isShiftKeyDown());
            this.setPose(original.getPose());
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

        public void updateConfigRenderState(final CapturedPlayer player, final float delta) {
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

            final float speed = (float) disperseSpeedState / 10.0f;

            final float progress = time * speed * 0.12f;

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

    private static class ChamExtractor extends ChamsRenderer<CapturedPlayer> {

        private final ChamConfigState state = new ChamConfigState();

        @Override
        protected void prepare(final CapturedPlayer player, final float delta) {
            state.updateConfigRenderState(player, delta);
        }

        @Override
        protected boolean renderFill(final CapturedPlayer player) {
            return state.renderFillModel;
        }

        @Override
        protected boolean renderWireframe(final CapturedPlayer player) {
            return state.renderWireframe;
        }

        @Override
        protected void renderPlayerModel(final PoseStack matrices, final CapturedPlayer player, final MultiBufferSource.BufferSource immediate, final float delta) {
            setupAndPush(matrices, player);

            final PlayerModel model = player.model;

            setupRenderState(model);
            applyFlyingTransforms(player, matrices);

            final VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.TRANSLUCENT_ENTITY_HIGHLIGHT);

            final int color = ColorUtil.withAlpha(state.filledColorState, (int) (ColorUtil.alpha(state.filledColorState) * state.alpha));

            if (!state.disperseState) {
                model.renderToBuffer(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);

            } else {

                for (final ChamsBodyPart part : ChamsBodyPart.values()) {

                    Vec3 pos = getPartDisplacement(player, part);

                    matrices.pushPose();

                    matrices.translate(pos.x(), pos.y(), pos.z());

                    renderModelPart(model, part, matrices, buffer, color);

                    matrices.popPose();
                }
            }

            matrices.popPose();
        }

        @Override
        protected void renderWireframe(final PoseStack matrices, final CapturedPlayer player, final MultiBufferSource.BufferSource immediate, final float delta) {
            setupAndPush(matrices, player);

            final PlayerModel model = player.model;

            setupRenderState(model);
            applyFlyingTransforms(player, matrices);

            final VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.WIREFRAME);

            final int color = ColorUtil.withAlpha(state.wireframeColorState, (int) (ColorUtil.alpha(state.wireframeColorState) * state.alpha));

            for (final ChamsBodyPart part : ChamsBodyPart.values()) {

                final Vec3 disp = getPartDisplacement(player, part);

                matrices.pushPose();

                matrices.translate(disp.x(), disp.y(), disp.z());

                renderWireframePart(model, part, matrices, buffer, color, state.wireframeThicknessState);

                matrices.popPose();
            }

            matrices.popPose();
        }

        private Vec3 getPartDisplacement(final CapturedPlayer player, final ChamsBodyPart part) {
            if (!state.disperseState) {
                return Vec3.ZERO;
            }

            final long seed = player.getUUID().getMostSignificantBits() ^ player.getUUID().getLeastSignificantBits() ^ part.ordinal();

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

        private void setupAndPush(final PoseStack stack, final CapturedPlayer player) {
            stack.pushPose();

            var cameraObj = Minecraft.getInstance()
                    .getEntityRenderDispatcher()
                    .camera;

            if (cameraObj == null) {
                return;
            }

            final Vec3 camera = cameraObj.position();

            stack.translate(player.getX() - camera.x, player.getY() - camera.y, player.getZ() - camera.z);

            stack.mulPose(Axis.YP.rotationDegrees(180 - player.yBodyRot));

            stack.scale(-1.0F, -1.0F, 1.0F);


            float scale = 1.0f;

            ClientModule module = LookStarClient.getInstance().getModuleRegistry().getModule(ScaleF5Module.class);

            if (module instanceof ScaleF5Module scaleModule && scaleModule.isState()) {

                scale = scaleModule.getVisualScale();
            }

            stack.scale((1.6f / 2f) * scale, (1.8f / 2f) * scale, (1.6f / 2f) * scale);

            stack.translate(0.0F, -1.5F, 0.0F);
        }

        private void applyFlyingTransforms(final CapturedPlayer player, final PoseStack stack) {
            if (!player.state.isAutoSpinAttack) {
                stack.mulPose(Axis.XP.rotationDegrees(player.glidingProcess * (90.0F - player.statePitch)));
            }

            if (player.state.shouldApplyFlyingYRot) {
                stack.mulPose(Axis.YP.rotation(player.flyingRotation));
            }
        }
    }
}
