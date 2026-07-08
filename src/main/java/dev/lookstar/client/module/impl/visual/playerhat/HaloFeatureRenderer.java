package dev.lookstar.client.module.impl.visual.playerhat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lookstar.client.module.impl.visual.NimbModule;
import dev.lookstar.client.render.LookStarRenderPipelines;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

public class HaloFeatureRenderer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Minecraft mc = Minecraft.getInstance();

    private static final float PI2 = (float) (Math.PI * 2);
    private static final int CIRCLE_SEGMENTS = 64;

    public HaloFeatureRenderer(RenderLayerParent<AvatarRenderState, PlayerModel> context) {
        super(context);
    }

    @Override
    public void submit(@NotNull PoseStack poseStack, @NotNull SubmitNodeCollector queue, int light, @NotNull AvatarRenderState state, float limbAngle, float limbDistance) {

        NimbModule halo = NimbModule.getInstance();
        if (halo == null || !halo.isState()) return;

        if (mc.player == null || state.id != mc.player.getId()) return;
        if (halo.onlyF5.isEnabled() && mc.options.getCameraType().isFirstPerson()) return;

        poseStack.pushPose();

        this.getParentModel().head.translateAndRotate(poseStack);

        poseStack.mulPose(Axis.XP.rotationDegrees(0.0f));

        poseStack.mulPose(Axis.XP.rotationDegrees(180f));

        float yOffset = halo.height.getValue();
        if (!mc.player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            yOffset += 0.14f;
        }

        poseStack.translate(0, yOffset, 0);

        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        renderVoxelHalo(poseStack, bufferSource, halo);

        poseStack.popPose();
    }

    private void renderVoxelHalo(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource, NimbModule halo) {

        Matrix4f matrix = poseStack.last().pose();

        float baseRadius = halo.radius.getValue();
        float ringWidth = halo.thickness.getValue();
        float animSpeed = halo.speedanim.getValue();

        float innerRadius = baseRadius - (ringWidth / 2f);
        float outerRadius = baseRadius + (ringWidth / 2f);

        float thickness = ringWidth * 0.6f;
        float halfThickness = thickness / 2f;


        for (int i = 0; i < CIRCLE_SEGMENTS; i++) {

            float angle1 = i * PI2 / CIRCLE_SEGMENTS;
            float angle2 = (i + 1) * PI2 / CIRCLE_SEGMENTS;

            float sin1 = -Mth.sin(angle1);
            float cos1 = Mth.cos(angle1);
            float sin2 = -Mth.sin(angle2);
            float cos2 = Mth.cos(angle2);

            float x1In = sin1 * innerRadius;
            float z1In = cos1 * innerRadius;
            float x1Out = sin1 * outerRadius;
            float z1Out = cos1 * outerRadius;

            float x2In = sin2 * innerRadius;
            float z2In = cos2 * innerRadius;
            float x2Out = sin2 * outerRadius;
            float z2Out = cos2 * outerRadius;

            float yBot = -halfThickness;

            int c1 = getGradientColor(i, halo, animSpeed);
            int c2 = getGradientColor(i + 1, halo, animSpeed);
            int outlineColor = (c1 & 0x00FFFFFF) | (255 << 24);

            VertexConsumer buffer = bufferSource.getBuffer(LookStarRenderPipelines.CHINA_HAT);

            // TOP
            buffer.addVertex(matrix, x1In, halfThickness, z1In).setColor(c1);
            buffer.addVertex(matrix, x1Out, halfThickness, z1Out).setColor(c1);
            buffer.addVertex(matrix, x2Out, halfThickness, z2Out).setColor(c2);
            buffer.addVertex(matrix, x2In, halfThickness, z2In).setColor(c2);

            // BOTTOM
            buffer.addVertex(matrix, x1In, yBot, z1In).setColor(c1);
            buffer.addVertex(matrix, x1Out, yBot, z1Out).setColor(c1);
            buffer.addVertex(matrix, x2Out, yBot, z2Out).setColor(c2);
            buffer.addVertex(matrix, x2In, yBot, z2In).setColor(c2);

            // OUTER
            buffer.addVertex(matrix, x1Out, halfThickness, z1Out).setColor(c1);
            buffer.addVertex(matrix, x1Out, yBot, z1Out).setColor(c1);
            buffer.addVertex(matrix, x2Out, yBot, z2Out).setColor(c2);
            buffer.addVertex(matrix, x2Out, halfThickness, z2Out).setColor(c2);

            // INNER
            buffer.addVertex(matrix, x1In, halfThickness, z1In).setColor(c1);
            buffer.addVertex(matrix, x1In, yBot, z1In).setColor(c1);
            buffer.addVertex(matrix, x2In, yBot, z2In).setColor(c2);
            buffer.addVertex(matrix, x2In, halfThickness, z2In).setColor(c2);

            // OUTLINE
            VertexConsumer outline = bufferSource.getBuffer(LookStarRenderPipelines.CHINA_HAT_OUTLINE);

            outline.addVertex(matrix, x1In, halfThickness, z1In).setColor(outlineColor);
            outline.addVertex(matrix, x1Out, halfThickness, z1Out).setColor(outlineColor);
            outline.addVertex(matrix, x2Out, halfThickness, z2Out).setColor(outlineColor);
            outline.addVertex(matrix, x2In, halfThickness, z2In).setColor(outlineColor);

            outline.addVertex(matrix, x1Out, halfThickness, z1Out).setColor(outlineColor);
            outline.addVertex(matrix, x1Out, yBot, z1Out).setColor(outlineColor);
        }
    }

    private int getGradientColor(int index, NimbModule halo, float animSpeed) {

        float time = (System.currentTimeMillis() % 100000L) / 1000f;

        float progress = ((index / (float) CIRCLE_SEGMENTS) + time * animSpeed) % 1.0f;

        int c1 = halo.color1.getColor().getRGB();
        int c2 = halo.color2.getColor().getRGB();

        if (progress < 0.5f) {
            return ColorUtil.interpolateColor(c1, c2, progress * 2f);
        } else {
            return ColorUtil.interpolateColor(c2, c1, (progress - 0.5f) * 2f);
        }
    }
}


//package dev.lookstar.client.module.impl.visual.playerhat;
//
//import com.mojang.blaze3d.vertex.PoseStack;
//import com.mojang.blaze3d.vertex.VertexConsumer;
//import com.mojang.math.Axis;
//import dev.lookstar.client.module.impl.visual.NimbModule;
//import dev.lookstar.client.render.LookStarRenderPipelines;
//import dev.lookstar.client.util.color.ColorUtil;
//import net.minecraft.client.Minecraft;
//import net.minecraft.client.model.player.PlayerModel;
//import net.minecraft.client.renderer.MultiBufferSource;
//import net.minecraft.client.renderer.SubmitNodeCollector;
//import net.minecraft.client.renderer.entity.RenderLayerParent;
//import net.minecraft.client.renderer.entity.layers.RenderLayer;
//import net.minecraft.client.renderer.entity.state.AvatarRenderState;
//import net.minecraft.util.Mth;
//import net.minecraft.world.entity.EquipmentSlot;
//import org.jetbrains.annotations.NotNull;
//import org.joml.Matrix4f;
//
//public class HaloFeatureRenderer extends RenderLayer<AvatarRenderState, PlayerModel> {
//    private static final Minecraft mc = Minecraft.getInstance();
//
//    private static final float PI2 = (float) (Math.PI * 2);
//    private static final int CIRCLE_SEGMENTS = 64;
//
//    public HaloFeatureRenderer(RenderLayerParent<AvatarRenderState, PlayerModel> context) {
//        super(context);
//    }
//
//    @Override
//    public void submit(@NotNull PoseStack poseStack, @NotNull SubmitNodeCollector queue, int light, @NotNull AvatarRenderState state, float limbAngle, float limbDistance) {
//
//        NimbModule halo = NimbModule.getInstance();
//        if (halo == null || !halo.isState()) return;
//
//        if (mc.player == null || state.id != mc.player.getId()) return;
//        if (mc.options.getCameraType().isFirstPerson()) return;
//
//        poseStack.pushPose();
//
//        // привязка к голове (как в ChinaHat)
//        this.getParentModel().head.translateAndRotate(poseStack);
//
/// / наклон СНАЧАЛА
//        poseStack.mulPose(Axis.XP.rotationDegrees(0.0f));
//
//// потом flip как в ChinaHat
//        poseStack.mulPose(Axis.XP.rotationDegrees(180f));
//
//        float yOffset = halo.height.getValue();
//        if (!mc.player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
//            yOffset += 0.14f;
//        }
//
//        poseStack.translate(0, yOffset, 0);
//
//        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
//        renderVoxelHalo(poseStack, bufferSource, halo);
//
//        poseStack.popPose();
//    }
//
//    private void renderVoxelHalo(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource, NimbModule halo) {
//
//        Matrix4f matrix = poseStack.last().pose();
//
//        float baseRadius = halo.radius.getValue();
//        float ringWidth = halo.thickness.getValue();
//        float animSpeed = halo.speedanim.getValue();
//
//        float innerRadius = baseRadius - (ringWidth / 2f);
//        float outerRadius = baseRadius + (ringWidth / 2f);
//
//        float thickness = ringWidth * 0.6f;
//        float halfThickness = thickness / 2f;
//
//
//        for (int i = 0; i < CIRCLE_SEGMENTS; i++) {
//
//            float angle1 = i * PI2 / CIRCLE_SEGMENTS;
//            float angle2 = (i + 1) * PI2 / CIRCLE_SEGMENTS;
//
//            float sin1 = -Mth.sin(angle1);
//            float cos1 = Mth.cos(angle1);
//            float sin2 = -Mth.sin(angle2);
//            float cos2 = Mth.cos(angle2);
//
//            float x1In = sin1 * innerRadius;
//            float z1In = cos1 * innerRadius;
//            float x1Out = sin1 * outerRadius;
//            float z1Out = cos1 * outerRadius;
//
//            float x2In = sin2 * innerRadius;
//            float z2In = cos2 * innerRadius;
//            float x2Out = sin2 * outerRadius;
//            float z2Out = cos2 * outerRadius;
//
//            float yTop = halfThickness;
//            float yBot = -halfThickness;
//
//            int c1 = getGradientColor(i, halo, animSpeed);
//            int c2 = getGradientColor(i + 1, halo, animSpeed);
//            int outlineColor = (c1 & 0x00FFFFFF) | (255 << 24);
//
//            VertexConsumer buffer = bufferSource.getBuffer(LookStarRenderPipelines.CHINA_HAT);
//
//            // TOP
//            buffer.addVertex(matrix, x1In, yTop, z1In).setColor(c1);
//            buffer.addVertex(matrix, x1Out, yTop, z1Out).setColor(c1);
//            buffer.addVertex(matrix, x2Out, yTop, z2Out).setColor(c2);
//            buffer.addVertex(matrix, x2In, yTop, z2In).setColor(c2);
//
//            // BOTTOM
//            buffer.addVertex(matrix, x1In, yBot, z1In).setColor(c1);
//            buffer.addVertex(matrix, x1Out, yBot, z1Out).setColor(c1);
//            buffer.addVertex(matrix, x2Out, yBot, z2Out).setColor(c2);
//            buffer.addVertex(matrix, x2In, yBot, z2In).setColor(c2);
//
//            // OUTER
//            buffer.addVertex(matrix, x1Out, yTop, z1Out).setColor(c1);
//            buffer.addVertex(matrix, x1Out, yBot, z1Out).setColor(c1);
//            buffer.addVertex(matrix, x2Out, yBot, z2Out).setColor(c2);
//            buffer.addVertex(matrix, x2Out, yTop, z2Out).setColor(c2);
//
//            // INNER
//            buffer.addVertex(matrix, x1In, yTop, z1In).setColor(c1);
//            buffer.addVertex(matrix, x1In, yBot, z1In).setColor(c1);
//            buffer.addVertex(matrix, x2In, yBot, z2In).setColor(c2);
//            buffer.addVertex(matrix, x2In, yTop, z2In).setColor(c2);
//
//            // OUTLINE
//            VertexConsumer outline = bufferSource.getBuffer(LookStarRenderPipelines.CHINA_HAT_OUTLINE);
//
//            outline.addVertex(matrix, x1In, yTop, z1In).setColor(outlineColor);
//            outline.addVertex(matrix, x1Out, yTop, z1Out).setColor(outlineColor);
//            outline.addVertex(matrix, x2Out, yTop, z2Out).setColor(outlineColor);
//            outline.addVertex(matrix, x2In, yTop, z2In).setColor(outlineColor);
//
//            outline.addVertex(matrix, x1Out, yTop, z1Out).setColor(outlineColor);
//            outline.addVertex(matrix, x1Out, yBot, z1Out).setColor(outlineColor);
//        }
//    }
//
//    private int getGradientColor(int index, NimbModule halo, float animSpeed) {
//
//        float time = (System.currentTimeMillis() % 100000L) / 1000f;
//
//        float progress = (
//                (index / (float) CIRCLE_SEGMENTS)
//                        + time * animSpeed
//        ) % 1.0f;
//
//        int c1 = halo.color1.getColor().getRGB();
//        int c2 = halo.color2.getColor().getRGB();
//
//        if (progress < 0.5f) {
//            return ColorUtil.interpolateColor(c1, c2, progress * 2f);
//        } else {
//            return ColorUtil.interpolateColor(c2, c1, (progress - 0.5f) * 2f);
//        }
//    }
//}
