package dev.lookstar.client.render.pipeline;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.render.font.MsdfFont;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.shader.LookStarShaders;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public final class MsdfGlowRenderer {

    private static final int BLUR_DATA_SIZE = 32;
    private static final float SIGMA_PER_INTENSITY = 2.0f;
    private static final float COMPOSITE_STRENGTH = 1.0f;
    private static final int BLUR_RADIUS = 24;
    private static final float MIN_SIGMA_TEXELS = 1.5f;

    private static RenderPipeline maskPipeline;
    private static RenderPipeline blurPipeline;
    private static RenderPipeline compositePipeline;

    private static GpuBuffer msdfBuffer;
    private static GpuBuffer glyphBuffer;
    private static GpuBuffer blurHBuffer;
    private static GpuBuffer blurVBuffer;
    private static GpuBuffer compositeBuffer;
    private static ByteBuffer blurData;

    private static TextureTarget maskTarget;
    private static TextureTarget blurTarget;

    private static boolean initialized;

    private MsdfGlowRenderer() {
    }

    public static void init() {
        if (initialized) return;

        try {
            LookStarClient.LOGGER.info("Initializing MSDF glow bloom renderer");

            maskPipeline = RenderPipeline.builder()
                    .withLocation(LookStarShaders.id("msdf_glow_mask"))
                    .withVertexShader(LookStarShaders.MSDF_TEXT.vertex())
                    .withFragmentShader(LookStarShaders.MSDF_TEXT.fragment())
                    .withVertexFormat(VertexFormat.builder().build(), VertexFormat.Mode.TRIANGLES)
                    .withUniform("MsdfData", UniformType.UNIFORM_BUFFER)
                    .withUniform("GlyphData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build();

            blurPipeline = RenderPipeline.builder()
                    .withLocation(LookStarShaders.id("msdf_glow_blur"))
                    .withVertexShader(LookStarShaders.GLOW_FULLSCREEN)
                    .withFragmentShader(LookStarShaders.GLOW_BLUR)
                    .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                    .withUniform("BlurData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build();

            compositePipeline = RenderPipeline.builder()
                    .withLocation(LookStarShaders.id("msdf_glow_composite"))
                    .withVertexShader(LookStarShaders.GLOW_FULLSCREEN)
                    .withFragmentShader(LookStarShaders.GLOW_COMPOSITE)
                    .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                    .withUniform("BlurData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.ADDITIVE)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build();

            msdfBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "lookstar:msdf_glow_mask_data",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    MsdfTextRenderPipeline.MSDF_DATA_SIZE);

            glyphBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "lookstar:msdf_glow_mask_glyphs",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    MsdfTextRenderPipeline.GLYPH_DATA_SIZE);

            blurHBuffer = createBlurBuffer("lookstar:msdf_glow_blur_h");
            blurVBuffer = createBlurBuffer("lookstar:msdf_glow_blur_v");
            compositeBuffer = createBlurBuffer("lookstar:msdf_glow_composite");

            blurData = MemoryUtil.memAlloc(BLUR_DATA_SIZE);

            initialized = true;
            LookStarClient.LOGGER.info("MSDF glow bloom renderer initialized");
        } catch (Exception e) {
            LookStarClient.LOGGER.error("Failed to init glow renderer", e);
            releaseBuffers();
            initialized = false;
        }
    }

    private static GpuBuffer createBlurBuffer(String name) {
        return RenderSystem.getDevice().createBuffer(
                () -> name,
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                BLUR_DATA_SIZE);
    }

    private static void ensureTargets(int width, int height) {
        if (maskTarget != null && maskTarget.width == width && maskTarget.height == height) return;

        destroyTargets();
        maskTarget = new TextureTarget("lookstar:msdf_glow_mask", width, height, false);
        blurTarget = new TextureTarget("lookstar:msdf_glow_blur", width, height, false);
        LookStarClient.LOGGER.info("MSDF glow bloom targets resized to {}x{}", width, height);
    }

    private static void destroyTargets() {
        if (maskTarget != null) {
            maskTarget.destroyBuffers();
            maskTarget = null;
        }
        if (blurTarget != null) {
            blurTarget.destroyBuffers();
            blurTarget = null;
        }
    }

    public static boolean draw(Matrix4f matrix, MsdfFont font, int glyphCount,
                               int glowColor, float glowIntensity, float z) {
        if (!initialized) {
            init();
            if (!initialized) return false;
        }
        if (font.getTextureView() == null) return false;

        Minecraft mc = Minecraft.getInstance();
        var framebuffer = mc.getMainRenderTarget();
        if (framebuffer.width <= 0 || framebuffer.height <= 0) return false;

        int targetWidth = Math.max(1, framebuffer.width / 2);
        int targetHeight = Math.max(1, framebuffer.height / 2);
        ensureTargets(targetWidth, targetHeight);

        GpuTextureView maskView = maskTarget.getColorTextureView();
        GpuTextureView blurView = blurTarget.getColorTextureView();
        GpuTextureView screenView = framebuffer.getColorTextureView();
        if (maskView == null || blurView == null || screenView == null) return false;

        GpuTexture maskTexture = maskTarget.getColorTexture();

        if (maskTexture == null) return false;

        float pixelsPerGuiUnit = framebuffer.width / (float) GuiRenderer.getFixedScaledWidth();
        float sigmaFramebuffer = Math.max(glowIntensity, 0.01f) * SIGMA_PER_INTENSITY * pixelsPerGuiUnit;
        float rawSigmaTexels = sigmaFramebuffer / 2.0f;
        float sigmaTexels = Math.clamp(rawSigmaTexels, MIN_SIGMA_TEXELS, BLUR_RADIUS / 2.0f);
        float stepTexels = 1.0f;
        float stepU = stepTexels / targetWidth;
        float stepV = stepTexels / targetHeight;

        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();

        MsdfTextRenderPipeline.msdfData.clear();
        MsdfTextRenderPipeline.putMatrix(MsdfTextRenderPipeline.msdfData, matrix);
        MsdfTextRenderPipeline.putColor(MsdfTextRenderPipeline.msdfData, glowColor);
        MsdfTextRenderPipeline.msdfData.putFloat(font.getPxRange()).putFloat(0.0f).putFloat(0.0f).putFloat(0.0f);
        MsdfTextRenderPipeline.msdfData.putFloat(z).putFloat(0.0f).putFloat(0.0f).putFloat(0.0f);
        MsdfTextRenderPipeline.msdfData.flip();

        encoder.writeToBuffer(msdfBuffer.slice(), MsdfTextRenderPipeline.msdfData);
        encoder.writeToBuffer(glyphBuffer.slice(), MsdfTextRenderPipeline.glyphData);
        encoder.clearColorTexture(maskTexture, 0);

        try (RenderPass pass = encoder.createRenderPass(
                () -> "MsdfGlowMask",
                maskView,
                OptionalInt.empty(),
                null,
                OptionalDouble.empty())) {
            pass.setPipeline(maskPipeline);
            pass.setUniform("MsdfData", msdfBuffer);
            pass.setUniform("GlyphData", glyphBuffer);
            pass.bindTexture("Sampler0", font.getTextureView(), sampler);
            pass.draw(0, glyphCount * 6);
        }

        writeBlurData(encoder, blurHBuffer, stepU, 0.0f, sigmaTexels, glowColor);
        try (RenderPass pass = encoder.createRenderPass(
                () -> "MsdfGlowBlurH",
                blurView,
                OptionalInt.empty(),
                null,
                OptionalDouble.empty())) {
            pass.setPipeline(blurPipeline);
            pass.bindTexture("Sampler0", maskView, sampler);
            pass.setUniform("BlurData", blurHBuffer);
            pass.draw(0, 3);
        }

        writeBlurData(encoder, blurVBuffer, 0.0f, stepV, sigmaTexels, glowColor);
        try (RenderPass pass = encoder.createRenderPass(
                () -> "MsdfGlowBlurV",
                maskView,
                OptionalInt.empty(),
                null,
                OptionalDouble.empty())) {
            pass.setPipeline(blurPipeline);
            pass.bindTexture("Sampler0", blurView, sampler);
            pass.setUniform("BlurData", blurVBuffer);
            pass.draw(0, 3);
        }

        writeCompositeData(encoder, compositeBuffer, glowColor);
        try (RenderPass pass = encoder.createRenderPass(
                () -> "MsdfGlowComposite",
                screenView,
                OptionalInt.empty(),
                null,
                OptionalDouble.empty())) {
            pass.setPipeline(compositePipeline);
            pass.bindTexture("Sampler0", maskView, sampler);
            pass.setUniform("BlurData", compositeBuffer);
            pass.draw(0, 3);
        }

        return true;
    }

    private static void writeBlurData(CommandEncoder encoder, GpuBuffer buffer,
                                      float stepU, float stepV, float sigmaTaps, int glowColor) {
        blurData.clear();
        blurData.putFloat(stepU).putFloat(stepV).putFloat(sigmaTaps).putFloat(0.0f);
        blurData.putFloat(ColorUtil.redf(glowColor));
        blurData.putFloat(ColorUtil.greenf(glowColor));
        blurData.putFloat(ColorUtil.bluef(glowColor));
        blurData.putFloat(0.0f);
        blurData.flip();

        encoder.writeToBuffer(buffer.slice(), blurData);
    }

    private static void writeCompositeData(CommandEncoder encoder, GpuBuffer buffer, int glowColor) {
        blurData.clear();
        blurData.putFloat(0.0f).putFloat(0.0f).putFloat(0.0f).putFloat(COMPOSITE_STRENGTH);
        blurData.putFloat(ColorUtil.redf(glowColor));
        blurData.putFloat(ColorUtil.greenf(glowColor));
        blurData.putFloat(ColorUtil.bluef(glowColor));
        blurData.putFloat(ColorUtil.alphaf(glowColor));
        blurData.flip();

        encoder.writeToBuffer(buffer.slice(), blurData);
    }


    public static void shutdown() {
        destroyTargets();
        releaseBuffers();
        maskPipeline = null;
        blurPipeline = null;
        compositePipeline = null;
        initialized = false;
    }

    private static void releaseBuffers() {
        if (msdfBuffer != null) {
            msdfBuffer.close();
            msdfBuffer = null;
        }
        if (glyphBuffer != null) {
            glyphBuffer.close();
            glyphBuffer = null;
        }
        if (blurHBuffer != null) {
            blurHBuffer.close();
            blurHBuffer = null;
        }
        if (blurVBuffer != null) {
            blurVBuffer.close();
            blurVBuffer = null;
        }
        if (compositeBuffer != null) {
            compositeBuffer.close();
            compositeBuffer = null;
        }
        if (blurData != null) {
            MemoryUtil.memFree(blurData);
            blurData = null;
        }
    }
}