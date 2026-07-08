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
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public class RoundedRectanglePipeline {

    private static final int UNIFORM_SIZE = 256;
    private static final int[] NORMALIZED_COLORS = new int[9];
    private static RenderPipeline pipeline;
    private static GpuBuffer uniformBuffer;
    private static ByteBuffer dataBuffer;

    public static void init() {
        if (pipeline != null) return;

        try {
            pipeline = RenderPipeline.builder()
                    .withLocation(LookStarShaders.id("rectangle"))
                    .withVertexShader(LookStarShaders.ROUNDED_RECT.vertex())
                    .withFragmentShader(LookStarShaders.ROUNDED_RECT.fragment())
                    .withVertexFormat(VertexFormat.builder().build(), VertexFormat.Mode.TRIANGLES)
                    .withUniform("Uniforms", UniformType.UNIFORM_BUFFER)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build();

            uniformBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "Rectangle2D Uniforms",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    UNIFORM_SIZE);
            dataBuffer = MemoryUtil.memAlloc(UNIFORM_SIZE);
        } catch (Exception ignored) {
        }
    }

    public static void draw(Matrix4f matrix, float x, float y, float width, float height,
                            float tl, float tr, float br, float bl, float z, int... colors) {
        if (pipeline == null) init();
        if (pipeline == null || uniformBuffer == null || dataBuffer == null) return;

        int[] finalColors = normalizeColors(colors);
        ByteBuffer buffer = dataBuffer;
        buffer.clear();


        matrix.get(buffer);


        buffer.position(64);
        buffer.putFloat(x).putFloat(y).putFloat(width).putFloat(height);


        buffer.putFloat(tr).putFloat(br).putFloat(tl).putFloat(bl);


        buffer.putFloat(z);
        buffer.putFloat(0);
        buffer.putFloat(0).putFloat(0);


        buffer.position(112);
        for (int color : finalColors) {
            buffer.putFloat(((color >> 16) & 0xFF) / 255.0f);
            buffer.putFloat(((color >> 8) & 0xFF) / 255.0f);
            buffer.putFloat((color & 0xFF) / 255.0f);
            buffer.putFloat(((color >> 24) & 0xFF) / 255.0f);
        }

        buffer.flip();

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(uniformBuffer.slice(), buffer);

        RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
        GpuTextureView colorTexture = framebuffer.getColorTextureView();
        GpuTextureView depthTexture = framebuffer.getDepthTextureView();
        if (colorTexture == null || depthTexture == null) return;
        try (RenderPass pass = encoder.createRenderPass(
                () -> "Rectangle2D",
                colorTexture,
                OptionalInt.empty(),
                null,
                OptionalDouble.empty())) {
            pass.setPipeline(pipeline);
            pass.setUniform("Uniforms", uniformBuffer);
            pass.draw(0, 6);
        }
    }

    private static int[] normalizeColors(int[] colors) {
        int[] res = NORMALIZED_COLORS;


        if (colors == null || colors.length == 0) {
            java.util.Arrays.fill(res, 0xFFFFFFFF);
            return res;
        }


        if (colors.length == 1) {
            java.util.Arrays.fill(res, colors[0]);
            return res;
        }


        if (colors.length < 9) {
            int tl, tr, br, bl;

            if (colors.length == 2) {
                tl = colors[0];
                br = colors[1];

                int midColor = mix(tl, br, 0.5f);
                tr = midColor;
                bl = midColor;
            } else {
                tl = colors[0];
                tr = colors[1];
                br = colors[2];
                bl = (colors.length > 3) ? colors[3] : br;
            }


            res[0] = bl;
            res[1] = mix(bl, br, 0.5f);
            res[2] = br;
            res[3] = mix(bl, tl, 0.5f);
            res[4] = mix(mix(bl, br, 0.5f), mix(tl, tr, 0.5f), 0.5f);
            res[5] = mix(br, tr, 0.5f);
            res[6] = tl;
            res[7] = mix(tl, tr, 0.5f);
            res[8] = tr;

            return res;
        }


        System.arraycopy(colors, 0, res, 0, 9);
        return res;
    }

    private static int mix(int c1, int c2, float ratio) {
        int a = (int) (((c1 >> 24) & 0xFF) * (1 - ratio) + ((c2 >> 24) & 0xFF) * ratio);
        int r = (int) (((c1 >> 16) & 0xFF) * (1 - ratio) + ((c2 >> 16) & 0xFF) * ratio);
        int g = (int) (((c1 >> 8) & 0xFF) * (1 - ratio) + ((c2 >> 8) & 0xFF) * ratio);
        int b = (int) ((c1 & 0xFF) * (1 - ratio) + (c2 & 0xFF) * ratio);
        return (a << 24) | (r << 16) | (g << 8) | b;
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
