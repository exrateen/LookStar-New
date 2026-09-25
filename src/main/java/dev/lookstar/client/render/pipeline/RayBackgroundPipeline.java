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
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.lookstar.client.render.shader.LookStarShaders;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public final class RayBackgroundPipeline {
    private static final int UNIFORM_SIZE = 160;
    private static final long START_TIME = System.nanoTime();

    private static RenderPipeline pipeline;
    private static GpuBuffer uniformBuffer;
    private static ByteBuffer uniformData;

    private RayBackgroundPipeline() {
    }

    public static void init() {
        if (pipeline != null) return;

        pipeline = RenderPipeline.builder()
                .withLocation(LookStarShaders.id("ray_background"))
                .withVertexShader(LookStarShaders.RAY_BACKGROUND.vertex())
                .withFragmentShader(LookStarShaders.RAY_BACKGROUND.fragment())
                .withVertexFormat(VertexFormat.builder().build(), VertexFormat.Mode.TRIANGLES)
                .withUniform("Uniforms", UniformType.UNIFORM_BUFFER)
                .withBlend(BlendFunction.TRANSLUCENT)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withDepthWrite(false)
                .withCull(false)
                .build();

        uniformBuffer = RenderSystem.getDevice().createBuffer(
                () -> "RayBackground Uniforms",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                UNIFORM_SIZE
        );
        uniformData = MemoryUtil.memAlloc(UNIFORM_SIZE);
    }

    public static void draw(Matrix4f matrix, float width, float height,
                            float speed, int rayColor, float colorIntensity,
                            float sourceX, float sourceY, float intensity, float alpha,
                            float rayCount, float distFalloff, float topGlowStrength,
                            float angleOffset, float scale, float thickness, float rayFill) {
        if (pipeline == null) init();
        if (pipeline == null || uniformBuffer == null || uniformData == null) return;

        Minecraft minecraft = Minecraft.getInstance();
        float framebufferWidth = minecraft.getWindow().getWidth();
        float framebufferHeight = minecraft.getWindow().getHeight();
        float time = (System.nanoTime() - START_TIME) / 1_000_000_000.0f;

        float rr = ColorUtil.redf(rayColor);
        float rg = ColorUtil.greenf(rayColor);
        float rb = ColorUtil.bluef(rayColor);

        ByteBuffer buffer = uniformData;
        buffer.clear();
        matrix.get(buffer);
        buffer.position(64);
        buffer.putFloat(0.0f).putFloat(0.0f).putFloat(width).putFloat(height);
        buffer.putFloat(framebufferWidth).putFloat(framebufferHeight).putFloat(time).putFloat(speed);
        buffer.putFloat(rr).putFloat(rg).putFloat(rb).putFloat(colorIntensity);
        buffer.putFloat(sourceX).putFloat(sourceY).putFloat(intensity).putFloat(alpha);
        buffer.putFloat(rayCount).putFloat(distFalloff).putFloat(topGlowStrength).putFloat(angleOffset);
        buffer.putFloat(scale).putFloat(thickness).putFloat(rayFill).putFloat(0.0f);
        buffer.flip();

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(uniformBuffer.slice(), buffer);

        RenderTarget framebuffer = minecraft.getMainRenderTarget();
        GpuTextureView colorTexture = framebuffer.getColorTextureView();
        if (colorTexture == null) return;

        try (RenderPass pass = encoder.createRenderPass(
                () -> "RayBackground",
                colorTexture,
                OptionalInt.empty(),
                null,
                OptionalDouble.empty()
        )) {
            pass.setPipeline(pipeline);
            pass.setUniform("Uniforms", uniformBuffer);
            pass.draw(0, 6);
        }
    }

    public static void shutdown() {
        if (uniformBuffer != null) {
            uniformBuffer.close();
            uniformBuffer = null;
        }
        if (uniformData != null) {
            MemoryUtil.memFree(uniformData);
            uniformData = null;
        }
        pipeline = null;
    }
}
