package dev.lookstar.client.render.pipeline;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.shader.LookStarShaders;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public final class ClickGuiDotsPipeline {

    private static final Vector3f MODEL_OFFSET = new Vector3f(0, 0, 0);
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
    private static final Vector4f COLOR_MODULATOR = new Vector4f(1f, 1f, 1f, 1f);
    private static final int BUFFER_SIZE = 80;

    private static final RenderPipeline PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
                    .withLocation(LookStarShaders.id("pipeline/clickgui_dots"))
                    .withVertexShader(LookStarShaders.CLICKGUI_DOTS.vertex())
                    .withFragmentShader(LookStarShaders.CLICKGUI_DOTS.fragment())
                    .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                    .withUniform("ClickGuiDotsData", UniformType.UNIFORM_BUFFER)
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

    private ClickGuiDotsPipeline() {
    }

    private static void ensureInitialized() {
        if (initialized) return;

        dataBuffer = MemoryUtil.memAlloc(BUFFER_SIZE);

        ByteBuffer dummyData = MemoryUtil.memAlloc(4);
        dummyData.putInt(0);
        dummyData.flip();
        dummyVertexBuffer = RenderSystem.getDevice().createBuffer(
                () -> "lookstar:clickgui_dots_dummy_vertex",
                GpuBuffer.USAGE_VERTEX,
                dummyData
        );
        MemoryUtil.memFree(dummyData);

        initialized = true;
    }

    public static void draw(float mouseX, float mouseY, float alpha, int primaryColor, int secondaryColor) {
        if (alpha <= 0.01f) return;

        Minecraft client = Minecraft.getInstance();
        RenderTarget framebuffer = client.getMainRenderTarget();

        ensureInitialized();

        int framebufferWidth = client.getWindow().getWidth();
        int framebufferHeight = client.getWindow().getHeight();
        float fixedScreenWidth = framebufferWidth / GuiRenderer.FIXED_SCALE;
        float fixedScreenHeight = framebufferHeight / GuiRenderer.FIXED_SCALE;

        dataBuffer.clear();
        dataBuffer.putFloat(0f);
        dataBuffer.putFloat(0f);
        dataBuffer.putFloat(fixedScreenWidth);
        dataBuffer.putFloat(fixedScreenHeight);

        dataBuffer.putFloat(fixedScreenWidth);
        dataBuffer.putFloat(fixedScreenHeight);
        dataBuffer.putFloat(GuiRenderer.FIXED_SCALE);
        dataBuffer.putFloat(alpha);

        dataBuffer.putFloat(mouseX);
        dataBuffer.putFloat(mouseY);
        dataBuffer.putFloat((float) (System.currentTimeMillis() % 100000L) / 1000f);
        dataBuffer.putFloat(0f);

        putColor(primaryColor, alpha);
        putColor(secondaryColor, alpha);
        dataBuffer.flip();

        uploadAndDraw(framebuffer);
    }

    private static void putColor(int color, float alphaMul) {
        dataBuffer.putFloat(((color >> 16) & 0xFF) / 255.0f);
        dataBuffer.putFloat(((color >> 8) & 0xFF) / 255.0f);
        dataBuffer.putFloat((color & 0xFF) / 255.0f);
        dataBuffer.putFloat(((color >> 24) & 0xFF) / 255.0f * alphaMul);
    }

    private static void uploadAndDraw(RenderTarget framebuffer) {
        if (framebuffer.getColorTextureView() == null) return;

        int size = dataBuffer.remaining();
        if (uniformBuffer == null || uniformBuffer.size() < size) {
            if (uniformBuffer != null) {
                uniformBuffer.close();
            }
            uniformBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "lookstar:clickgui_dots_uniform",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    size
            );
        }

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);

        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms()
                .writeTransform(RenderSystem.getModelViewMatrix(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);

        try (RenderPass renderPass = encoder.createRenderPass(
                () -> "lookstar:clickgui_dots_pass",
                framebuffer.getColorTextureView(),
                OptionalInt.empty(),
                framebuffer.getDepthTextureView(),
                OptionalDouble.empty())) {

            renderPass.setPipeline(PIPELINE);
            renderPass.setVertexBuffer(0, dummyVertexBuffer);

            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);
            renderPass.setUniform("ClickGuiDotsData", uniformBuffer);

            renderPass.draw(0, 6);
        }
    }

    public static void close() {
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

