package dev.lookstar.client.module.impl.visual.wave;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lookstar.client.render.world.WorldRenderQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.joml.Matrix4f;

public class VanillaWaveRenderer implements WaveRenderer {

    @Override
    public void renderBlock(WaveRenderContext context) {
        VertexConsumer buffer = Minecraft.getInstance().renderBuffers().bufferSource().getBuffer(RenderTypes.debugQuads());
        Matrix4f mat = context.matrices().last().pose();

        float r = context.color().getRed() / 255f;
        float g = context.color().getGreen() / 255f;
        float b = context.color().getBlue() / 255f;
        float a = context.alpha() * (context.fillAlpha() / 255f);

        float e = 0.005f;
        WorldRenderQueue.quad(buffer, mat, -e, 0, -e, 1 + e, 0, -e, 1 + e, 0, 1 + e, -e, 0, 1 + e, r, g, b, a);
    }

    @Override
    public void postRender() {
        Minecraft.getInstance().renderBuffers().bufferSource().endBatch(RenderTypes.debugQuads());
    }
}