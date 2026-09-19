package dev.lookstar.client.render.pipeline;

import com.mojang.blaze3d.buffers.GpuBuffer;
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
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public final class MenuBackgroundPipeline {
    private static final int UNIFORM_SIZE = 160;
    private static final long START_TIME = System.nanoTime();

    private static RenderPipeline pipeline;
    private static GpuBuffer uniformBuffer;
    private static ByteBuffer uniformData;

    private MenuBackgroundPipeline() {
    }

    public static void init() {
        if (pipeline != null) return;

        pipeline = RenderPipeline.builder()
                .withLocation(LookStarShaders.id("menu_background"))
                .withVertexShader(LookStarShaders.MENU_BACKGROUND.vertex())
                .withFragmentShader(LookStarShaders.MENU_BACKGROUND.fragment())
                .withVertexFormat(VertexFormat.builder().build(), VertexFormat.Mode.TRIANGLES)
                .withUniform("Uniforms", UniformType.UNIFORM_BUFFER)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withDepthWrite(false)
                .withCull(false)
                .build();

        uniformBuffer = RenderSystem.getDevice().createBuffer(
                () -> "MenuBackground Uniforms",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                UNIFORM_SIZE
        );
        uniformData = MemoryUtil.memAlloc(UNIFORM_SIZE);
    }

    public static void draw(Matrix4f matrix, float width, float height, float speed, int accentColor, float alpha) {
        draw(matrix, width, height, speed, accentColor, alpha,
                0xFF121239, 0xFF1D1D4D);
    }

    public static void draw(Matrix4f matrix, float width, float height, float speed, int accentColor, float alpha,
                            int color1, int color2) {
        if (pipeline == null) init();
        if (pipeline == null || uniformBuffer == null || uniformData == null) return;

        Minecraft minecraft = Minecraft.getInstance();
        float framebufferWidth = minecraft.getWindow().getWidth();
        float framebufferHeight = minecraft.getWindow().getHeight();
        float time = (System.nanoTime() - START_TIME) / 1_000_000_000.0f;

        float ar = ((accentColor >> 16) & 0xFF) / 255.0f;
        float ag = ((accentColor >> 8) & 0xFF) / 255.0f;
        float ab = (accentColor & 0xFF) / 255.0f;
        float aa = ((accentColor >> 24) & 0xFF) / 255.0f;

        float c1r = ((color1 >> 16) & 0xFF) / 255.0f;
        float c1g = ((color1 >> 8) & 0xFF) / 255.0f;
        float c1b = (color1 & 0xFF) / 255.0f;
        float c1a = ((color1 >> 24) & 0xFF) / 255.0f;

        float c2r = ((color2 >> 16) & 0xFF) / 255.0f;
        float c2g = ((color2 >> 8) & 0xFF) / 255.0f;
        float c2b = (color2 & 0xFF) / 255.0f;
        float c2a = ((color2 >> 24) & 0xFF) / 255.0f;

        ByteBuffer buffer = uniformData;
        buffer.clear();
        matrix.get(buffer);
        buffer.position(64);
        buffer.putFloat(0.0f).putFloat(0.0f).putFloat(width).putFloat(height);
        buffer.putFloat(framebufferWidth).putFloat(framebufferHeight).putFloat(time).putFloat(speed);
        buffer.putFloat(ar).putFloat(ag).putFloat(ab).putFloat(aa);
        buffer.putFloat(c1r).putFloat(c1g).putFloat(c1b).putFloat(c1a);
        buffer.putFloat(c2r).putFloat(c2g).putFloat(c2b).putFloat(c2a);
        buffer.putFloat(alpha).putFloat(0.0f).putFloat(0.0f).putFloat(0.0f);
        buffer.flip();

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(uniformBuffer.slice(), buffer);

        RenderTarget framebuffer = minecraft.getMainRenderTarget();
        GpuTextureView colorTexture = framebuffer.getColorTextureView();
        if (colorTexture == null) return;

        try (RenderPass pass = encoder.createRenderPass(
                () -> "MenuBackground",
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
