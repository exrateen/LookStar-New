package dev.lookstar.client.module.impl.visual.targetesp;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lookstar.client.render.LookStarRenderPipelines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;

public class ChainRenderer implements TargetESPRenderer {
    private static final Minecraft mc = Minecraft.getInstance();

    @Override
    public void render(PoseStack stack, MultiBufferSource provider, LivingEntity target, float alpha, float hurtProgress, int c1, int c2, int c3) {
        VertexConsumer consumer = provider.getBuffer(LookStarRenderPipelines.CHAIN_ESP.apply(Identifier.fromNamespaceAndPath("lookstar", "textures/effects/target_marker/chain_ring.png")));
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float animValue = (System.currentTimeMillis() % 360000) / 1000.0F * 60.0F + pt;
        float heightOffset = target.getBbHeight() / 2.0F;
        float width = target.getBbWidth() * 1.2F;
        int alphaVal = (int) (alpha * 255);
        int color1 = withAlpha(c1, alphaVal);
        int color2 = withAlpha(c2, alphaVal);
        float rotationValue = ((System.currentTimeMillis() % 720000) / 1000.0F * 40.0F) + pt;
        float chainHeight = 0.4F;
        for (int chain = 0; chain < 2; chain++) {
            stack.pushPose();
            stack.translate(0, heightOffset, 0);
            float gradusX = (float) (20 * Math.sin(Math.toRadians(animValue * 0.5F)));
            stack.mulPose(Axis.ZP.rotationDegrees(chain == 0 ? gradusX : -gradusX));
            stack.mulPose(Axis.YP.rotationDegrees(rotationValue * (chain == 0 ? 1 : -1)));
            Matrix4f matrix = stack.last().pose();
            int segments = 40;
            for (int i = 0; i < segments; i++) {
                float angle = (float) i / segments * 360.0F;
                float nextAngle = (float) (i + 1) / segments * 360.0F;
                float x = (float) Math.sin(Math.toRadians(angle)) * width;
                float z = (float) Math.cos(Math.toRadians(angle)) * width;
                float nx = (float) Math.sin(Math.toRadians(nextAngle)) * width;
                float nz = (float) Math.cos(Math.toRadians(nextAngle)) * width;
                consumer.addVertex(matrix, x, -chainHeight, z).setUv((float) i / segments * 5, 1).setColor(color1);
                consumer.addVertex(matrix, nx, -chainHeight, nz).setUv((float) (i + 1) / segments * 5, 1).setColor(color1);
                consumer.addVertex(matrix, nx, chainHeight, nz).setUv((float) (i + 1) / segments * 5, 0).setColor(color2);
                consumer.addVertex(matrix, x, chainHeight, z).setUv((float) i / segments * 5, 0).setColor(color2);
            }
            stack.popPose();
        }
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (Mth.clamp(alpha, 0, 255) << 24);
    }
}
