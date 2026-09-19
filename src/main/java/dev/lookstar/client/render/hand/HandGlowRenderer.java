package dev.lookstar.client.render.hand;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.*;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.*;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import dev.lookstar.client.LookStarClient;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class HandGlowRenderer {

    private static final float GLOW_BUFFER_SCALE = 1.0f;
    private static boolean initialized = false;
    private static int fbW, fbH;

    private static TextureTarget handFbo;
    private static TextureTarget glowFbo;

    private static GpuBuffer vertexBuffer;
    private static GpuSampler sampler;
    private static GpuSampler depthSampler;

    private static RenderPipeline glowPipeline;
    private static RenderPipeline smokePipeline;
    private static RenderPipeline stripesPipeline;
    private static RenderPipeline snowPipeline;
    private static RenderPipeline solidPipeline;
    private static RenderPipeline chromaPipeline;
    private static RenderPipeline glassPipeline;
    private static RenderPipeline networkPipeline;
    private static RenderPipeline blendPipeline;
    private static RenderPipeline balatroPipeline;
    private static RenderPipeline glowCompositePipeline;

    private static GpuBuffer resolutionBuffer;
    private static GpuBuffer radiusBuffer;
    private static GpuBuffer colorBuffer;
    private static GpuBuffer color2Buffer;
    private static GpuBuffer color3Buffer;
    private static GpuBuffer intensityBuffer;
    private static GpuBuffer glowParamsBuffer;
    private static GpuBuffer glassExtraBuffer;
    private static GpuBuffer blendParamsBuffer;

    private static boolean needsPost = false;
    private static boolean uniformsDirty = true;
    private static int lastUniformW = -1;
    private static int lastUniformH = -1;
    private static float lastUniformRadius = Float.NaN;
    private static float lastUniformR = Float.NaN;
    private static float lastUniformG = Float.NaN;
    private static float lastUniformB = Float.NaN;
    private static float lastUniformIntensity = Float.NaN;

    public static void preHandCapture() {
        needsPost = false;
        if (!initialized) init();
        if (!initialized) return;

        resizeIfNeeded();

        RenderSystem.outputColorTextureOverride = handFbo.getColorTextureView();
        RenderSystem.outputDepthTextureOverride = handFbo.getDepthTextureView();

        GpuTexture colorTex = handFbo.getColorTexture();
        GpuTexture depthTex = handFbo.getDepthTexture();
        if (colorTex == null || depthTex == null) return;
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.clearColorAndDepthTextures(colorTex, 0, depthTex, 1.0);
    }

    public static void postHandCapture() {
        if (RenderSystem.outputColorTextureOverride == null
                && RenderSystem.outputDepthTextureOverride == null) {
            return;
        }
        RenderSystem.outputColorTextureOverride = null;
        RenderSystem.outputDepthTextureOverride = null;
        needsPost = true;
    }

    public static boolean needsPost() {
        return needsPost;
    }

    public static void resetOverrides() {
        RenderSystem.outputColorTextureOverride = null;
        RenderSystem.outputDepthTextureOverride = null;
    }

    public static void postHandsRender(float intensity, float radiusLogical, float param1, float param2, float r1, float g1, float b1, float r2, float g2, float b2, int mode, float extra1, float extra2)
    {
        if (!initialized || !needsPost)
            return;

        needsPost = false;

        if (intensity <= 0.01f)
            return;

        Minecraft mc = Minecraft.getInstance();

        int w = mc.getWindow().getWidth();
        int h = mc.getWindow().getHeight();

        if (w <= 0 || h <= 0)
            return;

        if (fbW != w || fbH != h)
            resize(w, h);

        float scale = fbW / (float) mc.getWindow().getScreenWidth();

        float radius = Math.max(1.0f, radiusLogical * scale * GLOW_BUFFER_SCALE);

        GpuDevice device = RenderSystem.getDevice();
        CommandEncoder encoder = device.createCommandEncoder();

        writeUniformsIfNeeded(encoder, w, h, radius, r1, g1, b1, intensity);

        writeColor2Uniform(encoder, r2, g2, b2);

        String passName;
        RenderPipeline pipeline;

        if (mode == 1)
        {
            writeSmokeParamsUniform(encoder);
            passName = "handglow_smoke";
            pipeline = smokePipeline;
        }
        else if (mode == 2)
        {
            writeStripesParamsUniform(encoder, param1, param2);
            passName = "handglow_stripes";
            pipeline = stripesPipeline;
        }
        else if (mode == 3)
        {
            writeSnowParamsUniform(encoder, param1);
            passName = "handglow_snow";
            pipeline = snowPipeline;
        }
        else if (mode == 4)
        {
            writeSolidParamsUniform(encoder);
            passName = "handglow_solid";
            pipeline = solidPipeline;
        }
        else if (mode == 5)
        {
            writeChromaParamsUniform(encoder, param1, param2);
            passName = "handglow_chroma";
            pipeline = chromaPipeline;
        }
        else if (mode == 6)
        {
            writeGlassParamsUniform(encoder, param1, param2, extra1, extra2);
            passName = "handglow_glass";
            pipeline = glassPipeline;
        }
        else if (mode == 7)
        {
            writeNetworkParamsUniform(encoder, param1);
            passName = "handglow_network";
            pipeline = networkPipeline;
        }
        else if (mode == 8)
        {
            writeBlendParamsUniform(encoder, extra1, extra2, param1, param2);
            passName = "handglow_blend";
            pipeline = blendPipeline;
        }
        else if (mode == 9)
        {
            writeBalatroParamsUniform(encoder, param1, param2);
            passName = "handglow_balatro";
            pipeline = balatroPipeline;
        }
        else
        {
            writeGlowParamsUniform(encoder, param1, param2);
            passName = "handglow_glow";
            pipeline = glowPipeline;
        }

        GpuTextureView glowColorView = glowFbo.getColorTextureView();
        if (glowColorView == null) return;
        try (RenderPass pass = encoder.createRenderPass(() -> passName, glowColorView, OptionalInt.empty()))
        {
            pass.setPipeline(pipeline);

            if (mode == 8)
            {
                pass.bindTexture("Shader1Texture", handFbo.getColorTextureView(), sampler);
                pass.bindTexture("Shader2Texture", handFbo.getColorTextureView(), sampler);
            }
            else
            {
                pass.bindTexture("u_colorTexture", handFbo.getColorTextureView(), sampler);
            }

            pass.bindTexture("u_depthTexture", handFbo.getDepthTextureView(), depthSampler);
            pass.setUniform("u_resolution", resolutionBuffer.slice());

            if (mode == 1)
            {
                pass.setUniform("u_smokeColor", colorBuffer.slice());
                pass.setUniform("u_smokeParams", glowParamsBuffer.slice());
            }
            else if (mode == 2)
            {
                pass.setUniform("u_stripesColor1", colorBuffer.slice());
                pass.setUniform("u_stripesColor2", color2Buffer.slice());
                pass.setUniform("u_stripesParams", glowParamsBuffer.slice());
            }
            else if (mode == 3)
            {
                pass.setUniform("u_snowColor", colorBuffer.slice());
                pass.setUniform("u_snowParams", glowParamsBuffer.slice());
            }
            else if (mode == 4)
            {
                pass.setUniform("u_color1", colorBuffer.slice());
                pass.setUniform("u_color2", color2Buffer.slice());
                pass.setUniform("u_params", glowParamsBuffer.slice());
            }
            else if (mode == 5)
            {
                pass.setUniform("u_chromaParams", glowParamsBuffer.slice());
            }
            else if (mode == 6)
            {
                pass.setUniform("u_glassParams", glowParamsBuffer.slice());
                pass.setUniform("u_glassExtra", glassExtraBuffer.slice());
            }
            else if (mode == 7)
            {
                pass.setUniform("u_color1", colorBuffer.slice());
                pass.setUniform("u_params", glowParamsBuffer.slice());
            }
            else if (mode == 8)
            {
                pass.setUniform("u_blendParams", blendParamsBuffer.slice());
            }
            else if (mode == 9)
            {
                pass.setUniform("u_color1", colorBuffer.slice());
                pass.setUniform("u_color2", color2Buffer.slice());
                pass.setUniform("u_color3", color3Buffer.slice());
                pass.setUniform("u_params", glowParamsBuffer.slice());
            }
            else
            {
                pass.setUniform("u_glowColor", colorBuffer.slice());
                pass.setUniform("u_radius", radiusBuffer.slice());
                pass.setUniform("u_glowParams", glowParamsBuffer.slice());
            }

            pass.setUniform("u_intensity", intensityBuffer.slice());

            pass.setVertexBuffer(0, vertexBuffer);
            pass.draw(0, 3);
        }

        compositeGlow(encoder, mc);
    }

    public static void setColor3(float r, float g, float b) {
        if (!initialized) return;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer buf = Std140Builder.onStack(stack, 16)
                    .putVec3(r, g, b)
                    .get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(color3Buffer.slice(), buf);
        }
    }

    private static void writeColor2Uniform(CommandEncoder encoder, float r, float g, float b) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer buf = Std140Builder.onStack(stack, 16)
                    .putVec3(r, g, b)
                    .get();
            encoder.writeToBuffer(color2Buffer.slice(), buf);
        }
    }

    private static void writeStripesParamsUniform(CommandEncoder encoder, float speed, float width) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            float time = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000.0f;
            ByteBuffer buf = Std140Builder.onStack(stack, 16)
                    .putVec4(time, speed, width, 0.0f)
                    .get();
            encoder.writeToBuffer(glowParamsBuffer.slice(), buf);
        }
    }

    private static void writeSnowParamsUniform(CommandEncoder encoder, float snowSpeed) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            float time = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000.0f;
            ByteBuffer buf = Std140Builder.onStack(stack, 16)
                    .putVec4(time, snowSpeed, 0.0f, 0.0f)
                    .get();
            encoder.writeToBuffer(glowParamsBuffer.slice(), buf);
        }
    }

    private static void writeSolidParamsUniform(CommandEncoder encoder) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            float time = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000.0f;
            ByteBuffer buf = Std140Builder.onStack(stack, 16)
                    .putVec4(time, 0.0f, 0.0f, 0.0f)
                    .get();
            encoder.writeToBuffer(glowParamsBuffer.slice(), buf);
        }
    }

    private static void writeChromaParamsUniform(CommandEncoder encoder, float speed, float saturation) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            float time = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000.0f;
            ByteBuffer buf = Std140Builder.onStack(stack, 16)
                    .putVec4(time, speed, saturation, 1.0f)
                    .get();
            encoder.writeToBuffer(glowParamsBuffer.slice(), buf);
        }
    }

    private static void writeGlassParamsUniform(CommandEncoder encoder, float blurSize, float refraction, float enableChromatic, float enableDistortion) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            float time = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000.0f;
            ByteBuffer buf = Std140Builder.onStack(stack, 16)
                    .putVec4(time, blurSize, 4.0f, 6.0f)
                    .get();
            encoder.writeToBuffer(glowParamsBuffer.slice(), buf);

            buf = Std140Builder.onStack(stack, 16)
                    .putVec4(refraction, 1.0f, enableChromatic, enableDistortion)
                    .get();
            encoder.writeToBuffer(glassExtraBuffer.slice(), buf);
        }
    }

    private static void writeNetworkParamsUniform(CommandEncoder encoder, float showBaseColor) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            float time = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000.0f;
            ByteBuffer buf = Std140Builder.onStack(stack, 16)
                    .putVec4(time, showBaseColor, 0.0f, 0.0f)
                    .get();
            encoder.writeToBuffer(glowParamsBuffer.slice(), buf);
        }
    }

    private static void writeBlendParamsUniform(CommandEncoder encoder, float blendMode, float blendIntensity, float shader1Strength, float shader2Strength) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer buf = Std140Builder.onStack(stack, 16)
                    .putVec4(blendMode, blendIntensity, shader1Strength, shader2Strength)
                    .get();
            encoder.writeToBuffer(blendParamsBuffer.slice(), buf);
        }
    }

    private static void writeBalatroParamsUniform(CommandEncoder encoder, float contrast, float lighting) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            float time = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000.0f;
            ByteBuffer buf = Std140Builder.onStack(stack, 16)
                    .putVec4(contrast, lighting, time, 0.0f)
                    .get();
            encoder.writeToBuffer(glowParamsBuffer.slice(), buf);
        }
    }

    private static void writeSmokeParamsUniform(CommandEncoder encoder) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            float time = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000.0f;
            ByteBuffer buf = Std140Builder.onStack(stack, 16)
                    .putVec4(time, 0.0f, 0.0f, 0.0f)
                    .get();
            encoder.writeToBuffer(glowParamsBuffer.slice(), buf);
        }
    }

    private static void compositeGlow(CommandEncoder encoder, Minecraft mc) {
        GpuTextureView targetView = mc.getMainRenderTarget().getColorTextureView();
        if (targetView == null) return;
        GpuTextureView glowView = glowFbo.getColorTextureView();
        if (glowView == null) return;
        try (RenderPass pass = encoder.createRenderPass(
                () -> "handglow_composite",
                targetView,
                OptionalInt.empty())) {
            pass.setPipeline(glowCompositePipeline);
            pass.bindTexture("InSampler", glowView, sampler);
            RenderSystem.bindDefaultUniforms(pass);
            pass.draw(0, 3);
        }
    }

    private static void writeGlowParamsUniform(CommandEncoder encoder, float fillGlow, float dispersion) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            float time = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000.0f;
            ByteBuffer buf = Std140Builder.onStack(stack, 16)
                    .putVec4(time, fillGlow, 1.0f, dispersion)
                    .get();
            encoder.writeToBuffer(glowParamsBuffer.slice(), buf);
        }
    }

    private static void writeUniformsIfNeeded(CommandEncoder encoder, int w, int h, float radius, float r, float g, float b, float intensity) {
        if (!uniformsDirty
                && lastUniformW == w
                && lastUniformH == h
                && closeEnough(lastUniformRadius, radius)
                && closeEnough(lastUniformR, r)
                && closeEnough(lastUniformG, g)
                && closeEnough(lastUniformB, b)
                && closeEnough(lastUniformIntensity, intensity)) {
            return;
        }

        writeUniforms(encoder, w, h, radius, r, g, b, intensity);
        lastUniformW = w;
        lastUniformH = h;
        lastUniformRadius = radius;
        lastUniformR = r;
        lastUniformG = g;
        lastUniformB = b;
        lastUniformIntensity = intensity;
        uniformsDirty = false;
    }

    private static boolean closeEnough(float a, float b) {
        return Math.abs(a - b) < 0.0005f;
    }

    private static void writeUniforms(CommandEncoder encoder, int w, int h, float radius, float r, float g, float b, float intensity) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer buf = Std140Builder.onStack(stack, 16)
                    .putVec2(w, h)
                    .get();
            encoder.writeToBuffer(resolutionBuffer.slice(), buf);

            buf = Std140Builder.onStack(stack, 16)
                    .putFloat(radius)
                    .get();
            encoder.writeToBuffer(radiusBuffer.slice(), buf);

            buf = Std140Builder.onStack(stack, 16)
                    .putVec3(r, g, b)
                    .get();
            encoder.writeToBuffer(colorBuffer.slice(), buf);

            buf = Std140Builder.onStack(stack, 16)
                    .putFloat(intensity)
                    .get();
            encoder.writeToBuffer(intensityBuffer.slice(), buf);
        }
    }

    private static void init() {
        if (initialized) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            int w = mc.getWindow().getWidth();
            int h = mc.getWindow().getHeight();

            GpuDevice device = RenderSystem.getDevice();

            VertexFormat format = VertexFormat.builder()
                    .add("Position", VertexFormatElement.POSITION)
                    .build();

            try (MemoryStack stack = MemoryStack.stackPush()) {
                ByteBuffer buf = stack.malloc(3 * 3 * 4);
                buf.asFloatBuffer()
                        .put(-1f).put(-1f).put(0f)
                        .put(3f).put(-1f).put(0f)
                        .put(-1f).put(3f).put(0f);
                vertexBuffer = format.uploadImmediateVertexBuffer(buf);
            }

            sampler = device.createSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, 1, OptionalDouble.empty());
            depthSampler = device.createSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.NEAREST, FilterMode.NEAREST, 1, OptionalDouble.empty());

            glowPipeline = RenderPipeline.builder()
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "handglow_glow"))
                    .withVertexShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_glow"))
                    .withFragmentShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_glow"))
                    .withVertexFormat(format, VertexFormat.Mode.TRIANGLES)
                    .withSampler("u_colorTexture")
                    .withSampler("u_depthTexture")
                    .withUniform("u_resolution", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_glowColor", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_radius", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_intensity", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_glowParams", UniformType.UNIFORM_BUFFER)
                    .withoutBlend()
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .build();

            smokePipeline = RenderPipeline.builder()
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "handglow_smoke"))
                    .withVertexShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_smoke"))
                    .withFragmentShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_smoke"))
                    .withVertexFormat(format, VertexFormat.Mode.TRIANGLES)
                    .withSampler("u_colorTexture")
                    .withSampler("u_depthTexture")
                    .withUniform("u_resolution", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_smokeColor", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_intensity", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_smokeParams", UniformType.UNIFORM_BUFFER)
                    .withoutBlend()
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .build();

            stripesPipeline = RenderPipeline.builder()
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "handglow_stripes"))
                    .withVertexShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_stripes"))
                    .withFragmentShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_stripes"))
                    .withVertexFormat(format, VertexFormat.Mode.TRIANGLES)
                    .withSampler("u_colorTexture")
                    .withSampler("u_depthTexture")
                    .withUniform("u_resolution", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_stripesColor1", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_stripesColor2", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_intensity", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_stripesParams", UniformType.UNIFORM_BUFFER)
                    .withoutBlend()
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .build();

            snowPipeline = RenderPipeline.builder()
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "handglow_snow"))
                    .withVertexShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_snow"))
                    .withFragmentShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_snow"))
                    .withVertexFormat(format, VertexFormat.Mode.TRIANGLES)
                    .withSampler("u_colorTexture")
                    .withSampler("u_depthTexture")
                    .withUniform("u_resolution", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_snowColor", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_intensity", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_snowParams", UniformType.UNIFORM_BUFFER)
                    .withoutBlend()
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .build();

            solidPipeline = RenderPipeline.builder()
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "handglow_solid"))
                    .withVertexShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_solid"))
                    .withFragmentShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_solid"))
                    .withVertexFormat(format, VertexFormat.Mode.TRIANGLES)
                    .withSampler("u_colorTexture")
                    .withSampler("u_depthTexture")
                    .withUniform("u_resolution", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_color1", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_color2", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_intensity", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_params", UniformType.UNIFORM_BUFFER)
                    .withoutBlend()
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .build();

            chromaPipeline = RenderPipeline.builder()
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "handglow_chroma"))
                    .withVertexShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_chroma"))
                    .withFragmentShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_chroma"))
                    .withVertexFormat(format, VertexFormat.Mode.TRIANGLES)
                    .withSampler("u_colorTexture")
                    .withSampler("u_depthTexture")
                    .withUniform("u_resolution", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_intensity", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_chromaParams", UniformType.UNIFORM_BUFFER)
                    .withoutBlend()
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .build();

            glassPipeline = RenderPipeline.builder()
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "handglow_glass"))
                    .withVertexShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_glass"))
                    .withFragmentShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_glass"))
                    .withVertexFormat(format, VertexFormat.Mode.TRIANGLES)
                    .withSampler("u_colorTexture")
                    .withSampler("u_depthTexture")
                    .withUniform("u_resolution", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_intensity", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_glassParams", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_glassExtra", UniformType.UNIFORM_BUFFER)
                    .withoutBlend()
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .build();

            networkPipeline = RenderPipeline.builder()
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "handglow_network"))
                    .withVertexShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_network"))
                    .withFragmentShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_network"))
                    .withVertexFormat(format, VertexFormat.Mode.TRIANGLES)
                    .withSampler("u_colorTexture")
                    .withSampler("u_depthTexture")
                    .withUniform("u_resolution", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_color1", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_intensity", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_params", UniformType.UNIFORM_BUFFER)
                    .withoutBlend()
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .build();

            blendPipeline = RenderPipeline.builder()
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "handglow_blend"))
                    .withVertexShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_blend"))
                    .withFragmentShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_blend"))
                    .withVertexFormat(format, VertexFormat.Mode.TRIANGLES)
                    .withSampler("Shader1Texture")
                    .withSampler("Shader2Texture")
                    .withSampler("u_depthTexture")
                    .withUniform("u_resolution", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_blendParams", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_intensity", UniformType.UNIFORM_BUFFER)
                    .withoutBlend()
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .build();

            balatroPipeline = RenderPipeline.builder()
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "handglow_balatro"))
                    .withVertexShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_balatro"))
                    .withFragmentShader(Identifier.fromNamespaceAndPath("lookstar", "world/hand_glow/handglow_balatro"))
                    .withVertexFormat(format, VertexFormat.Mode.TRIANGLES)
                    .withSampler("u_colorTexture")
                    .withSampler("u_depthTexture")
                    .withUniform("u_resolution", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_color1", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_color2", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_color3", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_params", UniformType.UNIFORM_BUFFER)
                    .withUniform("u_intensity", UniformType.UNIFORM_BUFFER)
                    .withoutBlend()
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .build();

            glowCompositePipeline = RenderPipeline.builder()
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "handglow_composite"))
                    .withVertexShader("core/screenquad")
                    .withFragmentShader("core/blit_screen")
                    .withSampler("InSampler")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthWrite(false)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                    .build();

            resolutionBuffer = device.createBuffer(() -> "handglow_resolution", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);
            radiusBuffer = device.createBuffer(() -> "handglow_radius", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);
            colorBuffer = device.createBuffer(() -> "handglow_color", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);
            intensityBuffer = device.createBuffer(() -> "handglow_intensity", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);
            glowParamsBuffer = device.createBuffer(() -> "handglow_glowParams", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);
            color2Buffer = device.createBuffer(() -> "handglow_color2", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);
            glassExtraBuffer = device.createBuffer(() -> "handglow_glassExtra", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);
            color3Buffer = device.createBuffer(() -> "handglow_color3", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);
            blendParamsBuffer = device.createBuffer(() -> "handglow_blendParams", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);

            if (w > 0 && h > 0) {
                resize(w, h);
            }

            initialized = true;
            LookStarClient.LOGGER.info("HandGlowRenderer initialized");
        } catch (Exception e) {
            LookStarClient.LOGGER.error("Failed to init HandGlowRenderer", e);
            shutdown();
        }
    }

    private static void resizeIfNeeded() {
        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getWidth();
        int h = mc.getWindow().getHeight();
        if (w <= 0 || h <= 0) return;
        if (fbW == w && fbH == h) return;
        resize(w, h);
    }

    private static void resize(int w,int h)
    {
        fbW=w;
        fbH=h;

        if(handFbo!=null)
            safeDeleteFramebuffer(handFbo);

        if(glowFbo!=null)
            safeDeleteFramebuffer(glowFbo);

        handFbo =
                new TextureTarget(
                        "hand_glow",
                        w,
                        h,
                        true
                );

        glowFbo =
                new TextureTarget(
                        "hand_glow_final",
                        w,
                        h,
                        false
                );


        uniformsDirty=true;
    }

    public static void shutdown()
    {
        if(!initialized)
            return;


        safeDeleteFramebuffer(handFbo);
        safeDeleteFramebuffer(glowFbo);

        if(vertexBuffer!=null)
            vertexBuffer.close();

        if(sampler!=null)
            sampler.close();

        if(depthSampler!=null)
            depthSampler.close();

        if(resolutionBuffer!=null)
            resolutionBuffer.close();

        if(radiusBuffer!=null)
            radiusBuffer.close();

        if(colorBuffer!=null)
            colorBuffer.close();

        if(color2Buffer!=null)
            color2Buffer.close();

        if(intensityBuffer!=null)
            intensityBuffer.close();

        if(glowParamsBuffer!=null)
            glowParamsBuffer.close();

        if(glassExtraBuffer!=null)
            glassExtraBuffer.close();

        if(color3Buffer!=null)
            color3Buffer.close();

        if(blendParamsBuffer!=null)
            blendParamsBuffer.close();

        initialized=false;
        needsPost=false;
        uniformsDirty=true;


        lastUniformW=-1;
        lastUniformH=-1;
    }

    private static void safeDeleteFramebuffer(TextureTarget fb)
    {
        if(fb==null)
            return;


        if(fb.getColorTexture()!=null)
            fb.getColorTexture().close();


        if(fb.getDepthTexture()!=null)
            fb.getDepthTexture().close();


        fb.destroyBuffers();
    }
}
