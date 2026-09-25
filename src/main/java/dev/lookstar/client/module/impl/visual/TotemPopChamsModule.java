package dev.lookstar.client.module.impl.visual;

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
import dev.lookstar.client.render.LookStarRenderPipelines;
import dev.lookstar.client.render.chams.ChamsBodyPart;
import dev.lookstar.client.render.chams.ChamsCapturedPlayer;
import dev.lookstar.client.render.chams.ChamsRenderer;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.awt.*;
import java.util.Collections;
import java.util.Set;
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

        positions.forEach(player -> player.tickAge(positions, lifeTimeSetting.getValue()));

        extractor.extract(event.getMatrices(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(true), positions);
    }

    private static class CapturedPlayer extends ChamsCapturedPlayer {

        public CapturedPlayer(final ClientLevel world, final Player original) {
            super(world, original, "TotemPop");
        }
    }

    private static class ChamExtractor extends ChamsRenderer<CapturedPlayer> {

        @Override
        protected boolean renderFill(final CapturedPlayer player) {
            return filledModelEnabled.isEnabled();
        }

        @Override
        protected boolean renderWireframe(final CapturedPlayer player) {
            return wireframeEnabled.isEnabled();
        }

        @Override
        protected void renderPlayerModel(PoseStack matrices, CapturedPlayer player, MultiBufferSource.BufferSource immediate, float delta) {
            setup(matrices, player, delta);

            VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.TRANSLUCENT_ENTITY_HIGHLIGHT);

            int color = ColorUtil.withAlpha(filledColor.getColor().getRGB(), (int) (ColorUtil.alpha(filledColor.getColor().getRGB()) * alpha(player, delta)));

            player.model.renderToBuffer(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);

            matrices.popPose();
        }

        @Override
        protected void renderWireframe(PoseStack matrices, CapturedPlayer player, MultiBufferSource.BufferSource immediate, float delta) {
            setup(matrices, player, delta);

            VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.WIREFRAME);

            int color = ColorUtil.withAlpha(wireframeColor.getColor().getRGB(), (int) (ColorUtil.alpha(wireframeColor.getColor().getRGB()) * alpha(player, delta)));

            for (ChamsBodyPart part : ChamsBodyPart.values()) {
                renderWireframePart(player.model, part, matrices, buffer, color, wireframeThickness.getValue());
            }

            matrices.popPose();
        }

        private float alpha(CapturedPlayer player, float delta) {
            if (!fadeOut.isEnabled()) {
                return 1f;
            }

            float time = player.tickCount + delta;

            return Mth.clamp(1f - (time / lifeTimeSetting.getValue()), 0f, 1f);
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
    }
}
