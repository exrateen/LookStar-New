package dev.lookstar.client.render.pipeline;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.lookstar.client.render.shader.LookStarShaders;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public class LiquidGlassRenderPipeline {

    private static final int UNIFORM_SIZE = 256;
    private static RenderPipeline pipeline;
    private static GpuBuffer uniformBuffer;
    private static ByteBuffer dataBuffer;

    public static void init() {
        if (pipeline != null)
            return;

        pipeline = RenderPipeline.builder()
                .withLocation(LookStarShaders.id("liquidglass"))
                .withVertexShader(LookStarShaders.LIQUID_GLASS.vertex())
                .withFragmentShader(LookStarShaders.LIQUID_GLASS.fragment())
                .withVertexFormat(VertexFormat.builder().build(), VertexFormat.Mode.TRIANGLES)
                .withUniform("Uniforms", UniformType.UNIFORM_BUFFER)
                .withSampler("Sampler0")
                .withBlend(BlendFunction.TRANSLUCENT)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withCull(false)
                .build();

        uniformBuffer = RenderSystem.getDevice().createBuffer(
                () -> "LiquidGlass2D Uniforms",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                UNIFORM_SIZE);
        dataBuffer = MemoryUtil.memAlloc(UNIFORM_SIZE);
    }

    public static void draw(Matrix4f matrix, float x, float y, float width, float height,
                            float radiusTl, float radiusTr, float radiusBr, float radiusBl,
                            int color, float globalAlpha, float fresnelPower, int fresnelColor, float baseAlpha,
                            boolean fresnelInvert, float fresnelMix, float distortStrength, float squirt, float z) {

        if (pipeline == null)
            init();
        if (pipeline == null || uniformBuffer == null || dataBuffer == null)
            return;

        Minecraft mc = Minecraft.getInstance();
        RenderTarget fb = mc.getMainRenderTarget();
        float screenW = fb.width;
        float screenH = fb.height;

        ByteBuffer buffer = dataBuffer;
        buffer.clear();

        buffer.putFloat(matrix.m00()).putFloat(matrix.m01()).putFloat(matrix.m02()).putFloat(matrix.m03());
        buffer.putFloat(matrix.m10()).putFloat(matrix.m11()).putFloat(matrix.m12()).putFloat(matrix.m13());
        buffer.putFloat(matrix.m20()).putFloat(matrix.m21()).putFloat(matrix.m22()).putFloat(matrix.m23());
        buffer.putFloat(matrix.m30()).putFloat(matrix.m31()).putFloat(matrix.m32()).putFloat(matrix.m33());

        buffer.putFloat(x).putFloat(y).putFloat(width).putFloat(height);
        buffer.putFloat(screenW).putFloat(screenH);
        buffer.putFloat(0).putFloat(0);
        buffer.putFloat(radiusTl).putFloat(radiusTr).putFloat(radiusBr).putFloat(radiusBl);
        buffer.putFloat(0.5f);
        buffer.putFloat(squirt);
        buffer.putFloat(globalAlpha);
        buffer.putFloat(fresnelPower);

        buffer.putFloat(((fresnelColor >> 16) & 0xFF) / 255.0f);
        buffer.putFloat(((fresnelColor >> 8) & 0xFF) / 255.0f);
        buffer.putFloat((fresnelColor & 0xFF) / 255.0f);
        buffer.putFloat(((fresnelColor >> 24) & 0xFF) / 255.0f);

        buffer.putFloat(baseAlpha);
        buffer.putInt(fresnelInvert ? 1 : 0);
        buffer.putFloat(fresnelMix);
        buffer.putFloat(distortStrength);
        buffer.putFloat(z);
        buffer.putFloat(0);
        buffer.flip();

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(uniformBuffer.slice(), buffer);

        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        GpuTextureView texView = BlurRenderPipeline.getBlurTextureView();
        if (texView == null)
            texView = fb.getColorTextureView();
        GpuTextureView colorTexture = fb.getColorTextureView();
        GpuTextureView depthTexture = fb.getDepthTextureView();
        if (colorTexture == null || depthTexture == null || texView == null) return;

        try (RenderPass pass = encoder.createRenderPass(
                () -> "LiquidGlass2D",
                colorTexture,
                OptionalInt.empty(),
                depthTexture,
                OptionalDouble.of(1.0))) {
            pass.setPipeline(pipeline);
            pass.setUniform("Uniforms", uniformBuffer);
            pass.bindTexture("Sampler0", texView, sampler);
            pass.draw(0, 6);
        }
    }

    public static void shutdown() {
        if (uniformBuffer != null) {
            uniformBuffer.close();
            uniformBuffer = null;
        }
        if (dataBuffer != null) {
            MemoryUtil.memFree(dataBuffer);
            dataBuffer = null;
        }
        pipeline = null;
    }
}
