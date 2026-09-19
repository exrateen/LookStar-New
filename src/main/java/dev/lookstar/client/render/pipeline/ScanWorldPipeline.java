package dev.lookstar.client.render.pipeline;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.lookstar.client.render.shader.LookStarShaders;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

import java.awt.Color;
import java.nio.ByteBuffer;
import java.util.OptionalInt;

/**
 * Фуллскрин-пасс сканирующей волны: реконструирует мировые координаты из
 * depth-буфера и аддитивно подмешивает кольцо к цветовому аттачменту.
 * Порт ScanWorldCompositePipeline из другого клиента, GLSL в
 * assets/lookstar/shaders/world/scanworld/.
 */
public final class ScanWorldPipeline {

    private static final int UNIFORM_SIZE = 256;
    // Кольцо слотов uniform-буфера: несколько сканов за кадр нельзя рисовать через
    // один слот — GPU исполняет draw позже записи, и волны получат чужие данные
    private static final int UNIFORM_SLOTS = 16;

    private static final BlendFunction ADD_BLEND = new BlendFunction(
            SourceFactor.ONE, DestFactor.ONE,
            SourceFactor.ONE, DestFactor.ONE
    );

    private static RenderPipeline pipeline;
    private static GpuBuffer uniformBuffer;
    private static ByteBuffer uniformData;
    private static int uniformSlot;

    private ScanWorldPipeline() {
    }

    public static void init() {
        if (pipeline != null) return;

        pipeline = RenderPipeline.builder()
                .withLocation(LookStarShaders.id("scanworld_composite"))
                .withVertexShader(LookStarShaders.SCANWORLD_COMPOSITE.vertex())
                .withFragmentShader(LookStarShaders.SCANWORLD_COMPOSITE.fragment())
                .withVertexFormat(VertexFormat.builder().build(), VertexFormat.Mode.TRIANGLES)
                .withUniform("ScanData", UniformType.UNIFORM_BUFFER)
                .withSampler("DepthSampler")
                .withBlend(ADD_BLEND)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withDepthWrite(false)
                .withCull(false)
                .build();

        uniformBuffer = RenderSystem.getDevice().createBuffer(
                () -> "ScanWorld Uniforms",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                (long) UNIFORM_SIZE * UNIFORM_SLOTS
        );
        uniformData = MemoryUtil.memAlloc(UNIFORM_SIZE);
    }

    public static void render(
            GpuTextureView targetView,
            GpuTextureView depthView,
            int width,
            int height,
            Vec3 cameraPos,
            Vec3 center,
            Matrix4f invView,
            Matrix4f invProj,
            float radius,
            float bandWidth,
            float fade,
            Color outerColor,
            Color midColor,
            Color innerColor,
            Color scanlineColor
    ) {
        if (pipeline == null) init();
        if (pipeline == null || uniformBuffer == null || uniformData == null) return;

        ByteBuffer data = uniformData;
        data.clear();

        putMatrix(data, invView);
        putMatrix(data, invProj);

        data.putFloat((float) cameraPos.x);
        data.putFloat((float) cameraPos.y);
        data.putFloat((float) cameraPos.z);
        data.putFloat(0.0f);

        data.putFloat((float) center.x);
        data.putFloat((float) center.y);
        data.putFloat((float) center.z);
        data.putFloat(radius);

        putColor(data, outerColor);
        putColor(data, midColor);
        putColor(data, innerColor);
        putColor(data, scanlineColor);

        data.putFloat(width);
        data.putFloat(height);
        data.putFloat(bandWidth);
        data.putFloat((System.currentTimeMillis() % 1_000_000L) / 1000.0f);

        data.putFloat(fade);
        data.putFloat(0.0f);
        data.putFloat(0.0f);
        data.putFloat(0.0f);

        data.flip();

        GpuBufferSlice uniforms = nextUniformSlice();

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(uniforms, data);

        try (RenderPass pass = encoder.createRenderPass(
                () -> "ScanWorldPass",
                targetView,
                OptionalInt.empty()
        )) {
            pass.setPipeline(pipeline);
            pass.bindTexture("DepthSampler", depthView,
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.setUniform("ScanData", uniforms);
            pass.draw(0, 6);
        }
    }

    private static GpuBufferSlice nextUniformSlice() {
        int slot = uniformSlot++ & (UNIFORM_SLOTS - 1);
        return uniformBuffer.slice((long) slot * UNIFORM_SIZE, UNIFORM_SIZE);
    }

    private static void putColor(ByteBuffer buffer, Color color) {
        buffer.putFloat(color.getRed() / 255.0f);
        buffer.putFloat(color.getGreen() / 255.0f);
        buffer.putFloat(color.getBlue() / 255.0f);
        buffer.putFloat(color.getAlpha() / 255.0f);
    }

    private static void putMatrix(ByteBuffer buffer, Matrix4f matrix) {
        buffer.putFloat(matrix.m00()).putFloat(matrix.m01()).putFloat(matrix.m02()).putFloat(matrix.m03());
        buffer.putFloat(matrix.m10()).putFloat(matrix.m11()).putFloat(matrix.m12()).putFloat(matrix.m13());
        buffer.putFloat(matrix.m20()).putFloat(matrix.m21()).putFloat(matrix.m22()).putFloat(matrix.m23());
        buffer.putFloat(matrix.m30()).putFloat(matrix.m31()).putFloat(matrix.m32()).putFloat(matrix.m33());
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
