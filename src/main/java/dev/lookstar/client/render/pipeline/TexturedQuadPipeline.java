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

public class TexturedQuadPipeline {

    private static final int UNIFORM_SIZE = 256;
    private static RenderPipeline pipeline;
    private static GpuBuffer uniformBuffer;
    private static ByteBuffer dataBuffer;

    public static void init() {
        if (pipeline != null) return;

        pipeline = RenderPipeline.builder()
                .withLocation(LookStarShaders.id("texture"))
                .withVertexShader(LookStarShaders.TEXTURED_QUAD.vertex())
                .withFragmentShader(LookStarShaders.TEXTURED_QUAD.fragment())
                .withVertexFormat(VertexFormat.builder().build(), VertexFormat.Mode.TRIANGLES)
                .withUniform("Uniforms", UniformType.UNIFORM_BUFFER)
                .withSampler("Sampler0")
                .withBlend(BlendFunction.TRANSLUCENT)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withCull(false)
                .build();

        uniformBuffer = RenderSystem.getDevice().createBuffer(
                () -> "Texture2D Uniforms",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                UNIFORM_SIZE);
        dataBuffer = MemoryUtil.memAlloc(UNIFORM_SIZE);
    }

    public static void draw(Matrix4f matrix, float x, float y, float size, GpuTextureView textureView, int color, float radius, float z) {
        drawUV(matrix, x, y, size, size, textureView, color, 0, 0, 1, 1, radius, z);
    }

    public static void drawUV(Matrix4f matrix, float x, float y, float w, float h, GpuTextureView textureView, int color,
                              float u, float v, float uw, float vh, float radius, float z) {
        if (pipeline == null) init();
        if (pipeline == null || uniformBuffer == null || dataBuffer == null) return;

        float r = ((color >> 16) & 0xFF) / 255.0f;
        float g = ((color >> 8) & 0xFF) / 255.0f;
        float b = (color & 0xFF) / 255.0f;
        float a = ((color >> 24) & 0xFF) / 255.0f;

        ByteBuffer buffer = dataBuffer;
        buffer.clear();

        buffer.putFloat(matrix.m00()).putFloat(matrix.m01()).putFloat(matrix.m02()).putFloat(matrix.m03());
        buffer.putFloat(matrix.m10()).putFloat(matrix.m11()).putFloat(matrix.m12()).putFloat(matrix.m13());
        buffer.putFloat(matrix.m20()).putFloat(matrix.m21()).putFloat(matrix.m22()).putFloat(matrix.m23());
        buffer.putFloat(matrix.m30()).putFloat(matrix.m31()).putFloat(matrix.m32()).putFloat(matrix.m33());

        buffer.position(64);
        buffer.putFloat(x).putFloat(y).putFloat(w).putFloat(h);
        buffer.putFloat(r).putFloat(g).putFloat(b).putFloat(a);
        buffer.putFloat(radius).putFloat(z).putFloat(0).putFloat(0);
        buffer.putFloat(u).putFloat(v).putFloat(uw).putFloat(vh);
        buffer.flip();

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(uniformBuffer.slice(), buffer);

        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
        GpuTextureView colorTexture = framebuffer.getColorTextureView();
        GpuTextureView depthTexture = framebuffer.getDepthTextureView();
        if (colorTexture == null || depthTexture == null) return;

        try (RenderPass pass = encoder.createRenderPass(
                () -> "Texture2D_UV",
                colorTexture,
                OptionalInt.empty(),
                null,
                OptionalDouble.empty())) {
            pass.setPipeline(pipeline);
            pass.setUniform("Uniforms", uniformBuffer);
            pass.bindTexture("Sampler0", textureView, sampler);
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
