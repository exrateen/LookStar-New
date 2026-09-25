package dev.lookstar.client.render.pipeline;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.lookstar.client.render.shader.LookStarShaders;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public final class MenuRaysPipeline {

    private static final Vector3f MODEL_OFFSET = new Vector3f(0, 0, 0);
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
    private static final Vector4f COLOR_MODULATOR = new Vector4f(1f, 1f, 1f, 1f);
    private static final long START_TIME = System.nanoTime();
    private static final int BUFFER_SIZE = 64;

    private static final RenderPipeline PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
                    .withLocation(LookStarShaders.id("pipeline/menu_rays"))
                    .withVertexShader(LookStarShaders.MENU_RAYS.vertex())
                    .withFragmentShader(LookStarShaders.MENU_RAYS.fragment())
                    .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                    .withUniform("MenuRaysData", UniformType.UNIFORM_BUFFER)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build()
    );

    private static GpuBuffer uniformBuffer;
    private static GpuBuffer dummyVertexBuffer;
    private static ByteBuffer dataBuffer;
    private static boolean initialized;

    private MenuRaysPipeline() {
    }

    private static void ensureInitialized() {
        if (initialized) return;

        dataBuffer = MemoryUtil.memAlloc(BUFFER_SIZE);

        ByteBuffer dummyData = MemoryUtil.memAlloc(4);
        dummyData.putInt(0);
        dummyData.flip();
        dummyVertexBuffer = RenderSystem.getDevice().createBuffer(
                () -> "lookstar:menu_rays_dummy_vertex",
                GpuBuffer.USAGE_VERTEX,
                dummyData
        );
        MemoryUtil.memFree(dummyData);

        initialized = true;
    }

    public static void draw(float alpha, int colorA, int colorB, float intensity, float rays, float reach) {
        if (alpha <= 0.01f) return;

        Minecraft client = Minecraft.getInstance();
        var framebuffer = client.getMainRenderTarget();
        if (framebuffer.getColorTextureView() == null) return;

        ensureInitialized();

        int framebufferWidth = client.getWindow().getWidth();
        int framebufferHeight = client.getWindow().getHeight();

        dataBuffer.clear();

        dataBuffer.putFloat(framebufferWidth);
        dataBuffer.putFloat(framebufferHeight);
        dataBuffer.putFloat(0f);
        dataBuffer.putFloat(Math.clamp(alpha, 0f, 1f));
        dataBuffer.putFloat((System.nanoTime() - START_TIME) / 1_000_000_000f);
        dataBuffer.putFloat(intensity);
        dataBuffer.putFloat(rays);
        dataBuffer.putFloat(reach);

        putColor(colorA);
        putColor(colorB);

        dataBuffer.flip();

        uploadAndDraw(client);
    }

    private static void putColor(int color) {
        dataBuffer.putFloat(ColorUtil.redf(color));
        dataBuffer.putFloat(ColorUtil.greenf(color));
        dataBuffer.putFloat(ColorUtil.bluef(color));
        dataBuffer.putFloat(ColorUtil.alphaf(color));
    }

    private static void uploadAndDraw(Minecraft client) {
        int size = dataBuffer.remaining();
        if (uniformBuffer == null || uniformBuffer.size() < size) {
            if (uniformBuffer != null) {
                uniformBuffer.close();
            }
            uniformBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "lookstar:menu_rays_uniform",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    size
            );
        }

        var framebuffer = client.getMainRenderTarget();
        if (framebuffer.getColorTextureView() == null) return;

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);

        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms()
                .writeTransform(RenderSystem.getModelViewMatrix(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);

        try (RenderPass renderPass = encoder.createRenderPass(
                () -> "lookstar:menu_rays_pass",
                framebuffer.getColorTextureView(),
                OptionalInt.empty(),
                framebuffer.getDepthTextureView(),
                OptionalDouble.empty())) {

            renderPass.setPipeline(PIPELINE);
            renderPass.setVertexBuffer(0, dummyVertexBuffer);

            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);
            renderPass.setUniform("MenuRaysData", uniformBuffer);

            renderPass.draw(0, 6);
        }
    }

    public static void shutdown() {
        if (uniformBuffer != null) {
            uniformBuffer.close();
            uniformBuffer = null;
        }
        if (dummyVertexBuffer != null) {
            dummyVertexBuffer.close();
            dummyVertexBuffer = null;
        }
        if (dataBuffer != null) {
            MemoryUtil.memFree(dataBuffer);
            dataBuffer = null;
        }
        initialized = false;
    }
}
