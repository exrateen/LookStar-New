package dev.lookstar.client.module.impl.visual.wave;

import dev.lookstar.client.render.blockoutline.BlockOutlineRenderer;
import dev.lookstar.client.render.pipeline.BlockOutlineEffectPipeline;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class ShaderWaveRenderer implements WaveRenderer {

    private static final BlockOutlineEffectPipeline WAVE_PLASMA = new BlockOutlineEffectPipeline("wave_plasma", 0);
    private static final BlockOutlineEffectPipeline WAVE_NEBULA = new BlockOutlineEffectPipeline("wave_nebula", 1);
    private static final BlockOutlineEffectPipeline WAVE_STARFIELD = new BlockOutlineEffectPipeline("wave_starfield", 2);
    private static final BlockOutlineEffectPipeline WAVE_COBWEB = new BlockOutlineEffectPipeline("wave_cobweb", 3);
    private static final BlockOutlineEffectPipeline WAVE_SOLID = new BlockOutlineEffectPipeline("wave_solid", 4);

    @Override
    public void renderBlock(WaveRenderContext context) {
        Matrix4f matrix = context.combinedMatrix();

        if (matrix == null) {
            return;
        }

        BlockOutlineEffectPipeline pipeline = switch (context.shaderType()) {
            case "Nebula" -> WAVE_NEBULA;
            case "Starfield" -> WAVE_STARFIELD;
            case "Cobweb" -> WAVE_COBWEB;
            case "Solid" -> WAVE_SOLID;
            default -> WAVE_PLASMA;
        };

        float alpha = context.alpha() * (context.fillAlpha() / 255f);

        Vec3 renderPos = Vec3.atLowerCornerOf(context.blockPos()).add(0.0, context.surfaceYOffset(), 0.0);

        BlockOutlineRenderer.renderTopSurface(pipeline, renderPos, matrix, context.cameraPos(), context.color().getRGB(), alpha * 1.5f);
    }
}


//package dev.lookstar.client.module.impl.visual.wave;
//
//import dev.lookstar.client.render.blockoutline.BlockOutlineRenderer;
//import dev.lookstar.client.render.world.WorldRenderQueue;
//import dev.lookstar.client.render.pipeline.BlockOutlineEffectPipeline;
//import net.minecraft.world.phys.Vec3;
//import org.joml.Matrix4f;
//
//public class ShaderWaveRenderer implements WaveRenderer {
//    private static final BlockOutlineEffectPipeline WAVE_PLASMA = new BlockOutlineEffectPipeline("wave_plasma", 0);
//    private static final BlockOutlineEffectPipeline WAVE_NEBULA = new BlockOutlineEffectPipeline("wave_nebula", 1);
//    private static final BlockOutlineEffectPipeline WAVE_STARFIELD = new BlockOutlineEffectPipeline("wave_starfield", 2);
//    private static final BlockOutlineEffectPipeline WAVE_COBWEB = new BlockOutlineEffectPipeline("wave_cobweb", 3);
//    private static final BlockOutlineEffectPipeline WAVE_SOLID = new BlockOutlineEffectPipeline("wave_solid", 4);
//
//    @Override
//    public void renderBlock(WaveRenderContext context) {
//        Matrix4f matrix = new Matrix4f(WorldRenderQueue.lastProjMat);
//        matrix.mul(WorldRenderQueue.lastWorldSpaceMatrix);
//
//        var pipeline = switch (context.shaderType()) {
//            case "Nebula" -> WAVE_NEBULA;
//            case "Starfield" -> WAVE_STARFIELD;
//            case "Cobweb" -> WAVE_COBWEB;
//            case "Solid" -> WAVE_SOLID;
//            default -> WAVE_PLASMA;
//        };
//
//        float a = context.alpha() * (context.fillAlpha() / 255f);
//
//        Vec3 renderPos = Vec3.atLowerCornerOf(context.blockPos()).add(0.0, context.surfaceYOffset(), 0.0);
//
//        BlockOutlineRenderer.renderTopSurface(pipeline, renderPos, matrix, context.cameraPos(), context.color().getRGB(), a * 1.5f);
//    }
//}