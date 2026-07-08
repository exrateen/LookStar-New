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
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import dev.lookstar.client.render.shader.LookStarShaders;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public class ArcRenderPipeline {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int UNIFORM_SIZE = 256;
    private static final int OUTLINE_UNIFORM_SIZE = 160;
    private static final int[] NORMALIZED_COLORS = new int[9];
    private static RenderPipeline pipeline;
    private static RenderPipeline outlinePipeline;
    private static GpuBuffer uniformBuffer;
    private static GpuBuffer outlineUniformBuffer;
    private static ByteBuffer dataBuffer;
    private static ByteBuffer outlineDataBuffer;

    public static void init() {
        if (pipeline != null) return;
        try {
            pipeline = RenderPipeline.builder()
                    .withLocation(LookStarShaders.id("arc"))
                    .withVertexShader(LookStarShaders.ARC_FILL.vertex())
                    .withFragmentShader(LookStarShaders.ARC_FILL.fragment())
                    .withVertexFormat(VertexFormat.builder().build(), VertexFormat.Mode.TRIANGLES)
                    .withUniform("Uniforms", UniformType.UNIFORM_BUFFER)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withCull(false)
                    .build();

            uniformBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "Arc2D Uniforms",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    UNIFORM_SIZE);
            dataBuffer = MemoryUtil.memAlloc(UNIFORM_SIZE);
        } catch (Exception e) {
            LOGGER.error("[Arc2D] Failed to init", e);
        }
    }

    private static void initOutline() {
        if (outlinePipeline != null) return;
        try {
            outlinePipeline = RenderPipeline.builder()
                    .withLocation(LookStarShaders.id("arc_outline"))
                    .withVertexShader(LookStarShaders.ARC_OUTLINE.vertex())
                    .withFragmentShader(LookStarShaders.ARC_OUTLINE.fragment())
                    .withVertexFormat(VertexFormat.builder().build(), VertexFormat.Mode.TRIANGLES)
                    .withUniform("Uniforms", UniformType.UNIFORM_BUFFER)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withCull(false)
                    .build();

            outlineUniformBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "ArcOutline2D Uniforms",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    OUTLINE_UNIFORM_SIZE);
            outlineDataBuffer = MemoryUtil.memAlloc(OUTLINE_UNIFORM_SIZE);
        } catch (Exception e) {
            LOGGER.error("[ArcOutline2D] Failed to init", e);
        }
    }

    public static void draw(Matrix4f matrix, float x, float y, float size, float thickness, float degree,
                            float rotation, float z, int... colors) {
        if (pipeline == null) init();
        if (pipeline == null || uniformBuffer == null || dataBuffer == null) return;

        int[] finalColors = normalizeColors(colors);
        ByteBuffer buffer = dataBuffer;
        buffer.clear();
        matrix.get(buffer);

        buffer.position(64);
        buffer.putFloat(x - size / 2f).putFloat(y - size / 2f).putFloat(size).putFloat(size);
        buffer.putFloat(size).putFloat(thickness).putFloat(degree).putFloat(rotation);
        buffer.putFloat(z).putFloat(0).putFloat(0).putFloat(0);

        buffer.position(112);
        for (int i = 0; i < 9; i++) {
            putColor(buffer, finalColors[i]);
        }
        buffer.flip();

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(uniformBuffer.slice(), buffer);

        RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
        var colorTexture = framebuffer.getColorTextureView();
        var depthTexture = framebuffer.getDepthTextureView();
        if (colorTexture == null || depthTexture == null) return;
        try (RenderPass pass = encoder.createRenderPass(
                () -> "Arc2D",
                colorTexture,
                OptionalInt.empty(),
                depthTexture,
                OptionalDouble.of(1.0))) {
            pass.setPipeline(pipeline);
            pass.setUniform("Uniforms", uniformBuffer);
            pass.draw(0, 6);
        }
    }

    public static void drawOutline(Matrix4f matrix, float x, float y, float size, float arcThickness, float degree,
                                   float rotation, float outlineThickness, int fillColor, int outlineColor, float z) {
        if (outlinePipeline == null) initOutline();
        if (outlinePipeline == null || outlineUniformBuffer == null || outlineDataBuffer == null) return;

        ByteBuffer buffer = outlineDataBuffer;
        buffer.clear();
        matrix.get(buffer);

        buffer.position(64);
        buffer.putFloat(x - size / 2f).putFloat(y - size / 2f).putFloat(size).putFloat(size);
        buffer.putFloat(size).putFloat(arcThickness).putFloat(degree).putFloat(rotation);
        buffer.putFloat(z).putFloat(outlineThickness).putFloat(0).putFloat(0);

        buffer.position(112);
        putColor(buffer, fillColor);
        putColor(buffer, outlineColor);
        buffer.flip();

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(outlineUniformBuffer.slice(), buffer);

        RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
        var colorTexture = framebuffer.getColorTextureView();
        var depthTexture = framebuffer.getDepthTextureView();
        if (colorTexture == null || depthTexture == null) return;
        try (RenderPass pass = encoder.createRenderPass(
                () -> "ArcOutline2D",
                colorTexture,
                OptionalInt.empty(),
                depthTexture,
                OptionalDouble.of(1.0))) {
            pass.setPipeline(outlinePipeline);
            pass.setUniform("Uniforms", outlineUniformBuffer);
            pass.draw(0, 6);
        }
    }

    private static int[] normalizeColors(int[] colors) {
        int[] result = NORMALIZED_COLORS;
        if (colors == null || colors.length == 0) {
            java.util.Arrays.fill(result, 0xFFFFFFFF);
            return result;
        }
        if (colors.length == 1) {
            int c = colors[0];
            java.util.Arrays.fill(result, c);
            return result;
        }
        if (colors.length >= 9)
            return colors;
        for (int i = 0; i < 9; i++) {
            result[i] = i < colors.length ? colors[i] : colors[colors.length - 1];
        }
        return result;
    }

    private static void putColor(ByteBuffer buffer, int color) {
        buffer.putFloat(((color >> 16) & 0xFF) / 255.0f);
        buffer.putFloat(((color >> 8) & 0xFF) / 255.0f);
        buffer.putFloat((color & 0xFF) / 255.0f);
        buffer.putFloat(((color >> 24) & 0xFF) / 255.0f);
    }

    public static void shutdown() {
        if (uniformBuffer != null) uniformBuffer.close();
        if (outlineUniformBuffer != null) outlineUniformBuffer.close();
        if (dataBuffer != null) MemoryUtil.memFree(dataBuffer);
        if (outlineDataBuffer != null) MemoryUtil.memFree(outlineDataBuffer);
        uniformBuffer = null;
        outlineUniformBuffer = null;
        dataBuffer = null;
        outlineDataBuffer = null;
        pipeline = null;
        outlinePipeline = null;
    }
}
