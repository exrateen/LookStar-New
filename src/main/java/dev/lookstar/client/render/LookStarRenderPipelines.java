package dev.lookstar.client.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import java.util.function.Function;

import static net.minecraft.client.renderer.RenderPipelines.MATRICES_PROJECTION_SNIPPET;

public class LookStarRenderPipelines {

    public static final RenderPipeline ROMB_ESP_DEPTH_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(MATRICES_PROJECTION_SNIPPET)
                    .withLocation("pipeline/romb_depth")
                    .withVertexShader("core/position_tex_color")
                    .withFragmentShader("core/position_tex_color")
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.LIGHTNING)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                    .build()
    );

    public static final RenderPipeline ROMB_ESP_NO_DEPTH_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(MATRICES_PROJECTION_SNIPPET)
                    .withLocation("pipeline/romb_no_depth")
                    .withVertexShader("core/position_tex_color")
                    .withFragmentShader("core/position_tex_color")
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.LIGHTNING)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                    .build()
    );

    public static final Function<Identifier, RenderType> ROMB_ESP_DEPTH =
            Util.memoize(texture -> {
                RenderSetup setup = RenderSetup.builder(ROMB_ESP_DEPTH_PIPELINE)
                        .withTexture("Sampler0", texture)
                        .sortOnUpload()
                        .bufferSize(1536)
                        .createRenderSetup();
                return RenderType.create("romb_depth", setup);
            });

    public static final Function<Identifier, RenderType> ROMB_ESP_NO_DEPTH =
            Util.memoize(texture -> {
                RenderSetup setup = RenderSetup.builder(ROMB_ESP_NO_DEPTH_PIPELINE)
                        .withTexture("Sampler0", texture)
                        .sortOnUpload()
                        .bufferSize(1536)
                        .createRenderSetup();
                return RenderType.create("romb_no_depth", setup);
            });

    public static final RenderPipeline GHOSTS_ESP_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(MATRICES_PROJECTION_SNIPPET)
                    .withLocation("pipeline/wtex")
                    .withVertexShader("core/position_tex_color")
                    .withFragmentShader("core/position_tex_color")
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.LIGHTNING)
                    .withDepthTestFunction(DepthTestFunction.LESS_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                    .build()
    );

    public static final Function<Identifier, RenderType> GHOSTS_ESP =
            Util.memoize(texture -> {
                RenderSetup setup = RenderSetup.builder(GHOSTS_ESP_PIPELINE)
                        .withTexture("Sampler0", texture)
                        .sortOnUpload()
                        .bufferSize(1536)
                        .createRenderSetup();
                return RenderType.create("wtex", setup);
            });

    public static final RenderPipeline GHOSTS_ESP_SMOKE_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(MATRICES_PROJECTION_SNIPPET)
                    .withLocation("pipeline/wtex_smoke")
                    .withVertexShader("core/position_tex_color")
                    .withFragmentShader("core/position_tex_color")
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.LESS_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                    .build()
    );

    public static final Function<Identifier, RenderType> GHOSTS_ESP_SMOKE =
            Util.memoize(texture -> {
                RenderSetup setup = RenderSetup.builder(GHOSTS_ESP_SMOKE_PIPELINE)
                        .withTexture("Sampler0", texture)
                        .sortOnUpload()
                        .bufferSize(1536)
                        .createRenderSetup();
                return RenderType.create("wtex_smoke", setup);
            });

    public static final RenderPipeline CHAIN_ESP_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(MATRICES_PROJECTION_SNIPPET)
                    .withLocation("pipeline/wtex")
                    .withVertexShader("core/position_tex_color")
                    .withFragmentShader("core/position_tex_color")
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.LIGHTNING)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                    .build()
    );

    public static final Function<Identifier, RenderType> CHAIN_ESP =
            Util.memoize(texture -> {
                RenderSetup setup = RenderSetup.builder(CHAIN_ESP_PIPELINE)
                        .withTexture("Sampler0", texture)
                        .sortOnUpload()
                        .bufferSize(1536)
                        .createRenderSetup();
                return RenderType.create("wtex", setup);
            });

    public static final RenderPipeline CRYSTAL_FILLED_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(MATRICES_PROJECTION_SNIPPET)
                    .withLocation("pipeline/crystal_filled")
                    .withVertexShader("core/position_color")
                    .withFragmentShader("core/position_color")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .build()
    );

    public static final RenderType CRYSTAL_FILLED = RenderType.create(
            "crystal_filled",
            RenderSetup.builder(CRYSTAL_FILLED_PIPELINE)
                    .sortOnUpload()
                    .bufferSize(8192)
                    .createRenderSetup()
    );

    public static final RenderPipeline CRYSTAL_GLOW_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(MATRICES_PROJECTION_SNIPPET)
                    .withLocation("pipeline/crystal_glow")
                    .withVertexShader("core/position_color")
                    .withFragmentShader("core/position_color")
                    .withBlend(BlendFunction.LIGHTNING)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .build()
    );

    public static final RenderType CRYSTAL_GLOW = RenderType.create(
            "crystal_glow",
            RenderSetup.builder(CRYSTAL_GLOW_PIPELINE)
                    .sortOnUpload()
                    .bufferSize(4096)
                    .createRenderSetup()
    );

    public static final RenderPipeline BLOOM_ESP_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(MATRICES_PROJECTION_SNIPPET)
                    .withLocation("pipeline/bloom_esp")
                    .withVertexShader("core/position_tex_color")
                    .withFragmentShader("core/position_tex_color")
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.LIGHTNING)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                    .build()
    );

    public static final Function<Identifier, RenderType> BLOOM_ESP =
            Util.memoize(texture -> {
                RenderSetup setup = RenderSetup.builder(BLOOM_ESP_PIPELINE)
                        .withTexture("Sampler0", texture)
                        .sortOnUpload()
                        .bufferSize(2048)
                        .createRenderSetup();
                return RenderType.create("bloom_esp", setup);
            });

    public static final RenderPipeline CHINA_HAT_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(MATRICES_PROJECTION_SNIPPET)
                    .withLocation("pipeline/china_hat")
                    .withVertexShader("core/position_color")
                    .withFragmentShader("core/position_color")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(true)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLE_FAN)
                    .build()
    );

    public static final RenderType CHINA_HAT = RenderType.create(
            "china_hat",
            RenderSetup.builder(CHINA_HAT_PIPELINE)
                    .sortOnUpload()
                    .bufferSize(8192)
                    .createRenderSetup()
    );

    public static final RenderPipeline CHINA_HAT_OUTLINE_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(MATRICES_PROJECTION_SNIPPET)
                    .withLocation("pipeline/china_hat_outline")
                    .withVertexShader("core/position_color")
                    .withFragmentShader("core/position_color")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(true)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.DEBUG_LINE_STRIP)
                    .build()
    );

    public static final RenderType CHINA_HAT_OUTLINE = RenderType.create(
            "china_hat_outline",
            RenderSetup.builder(CHINA_HAT_OUTLINE_PIPELINE)
                    .sortOnUpload()
                    .bufferSize(4096)
                    .createRenderSetup()
    );

    public static final RenderPipeline WORLD_PARTICLES_COLOR_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "world_particles_color"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .withCull(false)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.LIGHTNING)
                    .build()
    );

    public static final RenderType WORLD_PARTICLES_QUADS = RenderType.create(
            "world_particles_cube",
            RenderSetup.builder(WORLD_PARTICLES_COLOR_PIPELINE)
                    .sortOnUpload()
                    .bufferSize(2048)
                    .createRenderSetup()
    );

    public static final RenderPipeline WORLD_PARTICLES_COLOR_NO_DEPTH_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "world_particles_color_no_depth"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .withCull(false)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.LIGHTNING)
                    .build()
    );

    public static final RenderType WORLD_PARTICLES_QUADS_NO_DEPTH = RenderType.create(
            "world_particles_cube_no_depth",
            RenderSetup.builder(WORLD_PARTICLES_COLOR_NO_DEPTH_PIPELINE)
                    .sortOnUpload()
                    .bufferSize(2048)
                    .createRenderSetup()
    );

    public static final RenderPipeline WORLD_PARTICLES_LINES_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "world_particles_lines"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.DEBUG_LINES)
                    .withCull(false)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.LIGHTNING)
                    .build()
    );

    public static final RenderType WORLD_PARTICLES_LINES = RenderType.create(
            "world_particles_lines",
            RenderSetup.builder(WORLD_PARTICLES_LINES_PIPELINE)
                    .sortOnUpload()
                    .bufferSize(2048)
                    .createRenderSetup()
    );

    public static final RenderPipeline WORLD_PARTICLES_LINES_NO_DEPTH_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "world_particles_lines_no_depth"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.DEBUG_LINES)
                    .withCull(false)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.LIGHTNING)
                    .build()
    );

    public static final RenderType WORLD_PARTICLES_LINES_NO_DEPTH = RenderType.create(
            "world_particles_lines_no_depth",
            RenderSetup.builder(WORLD_PARTICLES_LINES_NO_DEPTH_PIPELINE)
                    .sortOnUpload()
                    .bufferSize(2048)
                    .createRenderSetup()
    );

    public static final RenderPipeline WORLD_PARTICLES_GLOW_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "world_particles_glow"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                    .withCull(false)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.LIGHTNING)
                    .withSampler("Sampler0")
                    .build()
    );

    public static final Function<Identifier, RenderType> WORLD_PARTICLES_GLOW =
            Util.memoize(texture -> {
                RenderSetup setup = RenderSetup.builder(WORLD_PARTICLES_GLOW_PIPELINE)
                        .withTexture("Sampler0", texture)
                        .sortOnUpload()
                        .bufferSize(2048)
                        .createRenderSetup();
                return RenderType.create("world_particles_glow", setup);
            });

    public static final RenderPipeline GUI_ARROW_BLEND_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(MATRICES_PROJECTION_SNIPPET)
                    .withLocation("pipeline/gui_arrow_blend")
                    .withVertexShader("core/position_tex_color")
                    .withFragmentShader("core/position_tex_color")
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.LIGHTNING)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                    .build()
    );

    public static final Function<Identifier, RenderType> GUI_ARROW_BLEND =
            Util.memoize(texture -> {
                RenderSetup setup = RenderSetup.builder(GUI_ARROW_BLEND_PIPELINE)
                        .withTexture("Sampler0", texture)
                        .sortOnUpload()
                        .bufferSize(256)
                        .createRenderSetup();
                return RenderType.create("gui_arrow_blend", setup);
            });

    public static final RenderPipeline ROMB_ESP_ALWAYS_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(MATRICES_PROJECTION_SNIPPET)
                    .withLocation("pipeline/romb_always")
                    .withVertexShader("core/position_tex_color")
                    .withFragmentShader("core/position_tex_color")
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.LIGHTNING)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST) // Игнорируем блоки
                    .withDepthWrite(false)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                    .build()
    );

    public static final Function<Identifier, RenderType> ROMB_ESP_ALWAYS =
            Util.memoize(texture -> {
                RenderSetup setup = RenderSetup.builder(ROMB_ESP_ALWAYS_PIPELINE)
                        .withTexture("Sampler0", texture)
                        .sortOnUpload()
                        .bufferSize(1536)
                        .createRenderSetup();
                return RenderType.create("romb_always", setup);
            });

    public static final RenderPipeline CUBE_FILLED_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(MATRICES_PROJECTION_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "pipeline/esp_cube_filled"))
                    .withVertexShader("core/position_color")
                    .withFragmentShader("core/position_color")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .build()
    );

    public static final RenderType CUBE_FILLED = RenderType.create(
            "esp_cube_filled",
            RenderSetup.builder(CUBE_FILLED_PIPELINE)
                    .sortOnUpload()
                    .bufferSize(8192)
                    .createRenderSetup()
    );

    public static final RenderPipeline PARTICLE_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(MATRICES_PROJECTION_SNIPPET)
                    .withLocation("pipeline/wtex")
                    .withVertexShader("core/position_tex_color")
                    .withFragmentShader("core/position_tex_color")
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.LIGHTNING)
                    .withDepthWrite(false)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                    .build()
    );

    public static final Function<Identifier, RenderType> PARTICLES =
            Util.memoize(texture -> {
                RenderSetup setup = RenderSetup.builder(PARTICLE_PIPELINE)
                        .withTexture("Sampler0", texture)
                        .sortOnUpload()
                        .bufferSize(1536)
                        .createRenderSetup();

                return RenderType.create("wparticles", setup);
            });
    private static final RenderPipeline FILL_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(MATRICES_PROJECTION_SNIPPET)
                    .withLocation("pipeline/backsword_fill")
                    .withVertexShader("core/position_color")
                    .withFragmentShader("core/position_color")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .build()
    );
    public static final RenderType FILL_TYPE = RenderType.create("backsword_fill", RenderSetup.builder(FILL_PIPELINE).sortOnUpload().bufferSize(8192).createRenderSetup());

    private static final RenderPipeline GLOW_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(MATRICES_PROJECTION_SNIPPET)
                    .withLocation("pipeline/backsword_glow")
                    .withVertexShader("core/position_color")
                    .withFragmentShader("core/position_color")
                    .withBlend(BlendFunction.LIGHTNING)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                    .build()
    );
    public static final RenderType GLOW_TYPE = RenderType.create("backsword_glow", RenderSetup.builder(GLOW_PIPELINE).sortOnUpload().bufferSize(8192).createRenderSetup());

    private static final RenderPipeline TRANSLUCENT_ENTITY_HIGHLIGHT_PIPELINE = RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withCull(true)
            .withLocation("translucent_entity_highlight")
            .build();
    private static final RenderPipeline WIREFRAME_PIPELINE = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
            .withCull(false)
            .withLocation("wireframe_outline")
            .build();
    public static RenderType TRANSLUCENT_ENTITY_HIGHLIGHT = RenderType.create(
            "translucent_entity_highlight",
            RenderSetup.builder(TRANSLUCENT_ENTITY_HIGHLIGHT_PIPELINE)
                    .sortOnUpload()
                    .bufferSize(256)
                    .createRenderSetup()
    );
    public static RenderType WIREFRAME = RenderType.create(
            "wireframe_outline",
            RenderSetup.builder(WIREFRAME_PIPELINE)
                    .sortOnUpload()
                    .bufferSize(256)
                    .createRenderSetup()
    );

    private static final int WINGS_BUFFER_SIZE = 262144;

    public static final RenderPipeline WINGS_TRIANGLES_ADDITIVE_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "pipeline/world/wings_triangles_additive"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES)
                    .withCull(false)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.LIGHTNING)
                    .build());

    public static final RenderPipeline WINGS_TRIANGLES_TRANSLUCENT_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "pipeline/world/wings_triangles_translucent"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES)
                    .withCull(false)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .build());

    public static final RenderPipeline WINGS_LINES_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "pipeline/world/wings_lines"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.DEBUG_LINES)
                    .withCull(false)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.LIGHTNING)
                    .build());

    public static final RenderType WING_GLOW_LAYER = RenderType.create(
            "lookstar:wings_glow",
            RenderSetup.builder(WINGS_TRIANGLES_ADDITIVE_PIPELINE)
                    .bufferSize(WINGS_BUFFER_SIZE)
                    .createRenderSetup());

    public static final RenderType WING_FILL_LAYER = RenderType.create(
            "lookstar:wings_fill",
            RenderSetup.builder(WINGS_TRIANGLES_TRANSLUCENT_PIPELINE)
                    .bufferSize(WINGS_BUFFER_SIZE)
                    .createRenderSetup());

    public static final RenderType WING_LINES_LAYER = RenderType.create(
            "lookstar:wings_lines",
            RenderSetup.builder(WINGS_LINES_PIPELINE)
                    .bufferSize(WINGS_BUFFER_SIZE)
                    .createRenderSetup());

    private static final int LINEGLYPHS_BUFFER_SIZE = 262144;

    public static final RenderPipeline LINEGLYPHS_STRIP_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "pipeline/world/lineglyphs_strip"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.DEBUG_LINE_STRIP)
                    .withCull(false)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.LIGHTNING)
                    .build());

    public static final RenderPipeline LINEGLYPHS_LINES_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "pipeline/world/lineglyphs_lines"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.DEBUG_LINES)
                    .withCull(false)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.LIGHTNING)
                    .build());

    public static final RenderType LINEGLYPHS_STRIP_LAYER = RenderType.create(
            "lookstar:lineglyphs_strip",
            RenderSetup.builder(LINEGLYPHS_STRIP_PIPELINE)
                    .bufferSize(LINEGLYPHS_BUFFER_SIZE)
                    .createRenderSetup());

public static final RenderType LINEGLYPHS_LINES_LAYER = RenderType.create(
            "lookstar:lineglyphs_lines",
            RenderSetup.builder(LINEGLYPHS_LINES_PIPELINE)
                    .bufferSize(LINEGLYPHS_BUFFER_SIZE)
                    .createRenderSetup());

    public static final RenderPipeline SKYSHADER_WATER_PIPELINE = skyShaderPipeline("skyshader_water");
    public static final RenderPipeline SKYSHADER_CAUSTIC_PIPELINE = skyShaderPipeline("skyshader_caustic");
    public static final RenderPipeline SKYSHADER_NEBULA_PIPELINE = skyShaderPipeline("skyshader_nebula");
    public static final RenderPipeline SKYSHADER_END_PIPELINE = skyShaderPipeline("skyshader_end");
    public static final RenderPipeline SKYSHADER_COBWEB_PIPELINE = skyShaderPipeline("skyshader_cobweb");
    public static final RenderPipeline SKYSHADER_AURORA_PIPELINE = skyShaderPipeline("skyshader_aurora");
    public static final RenderPipeline SKYSHADER_AURORA2_PIPELINE = skyShaderPipeline("skyshader_aurora2");
    public static final RenderPipeline SKYSHADER_NEBULASKY_PIPELINE = skyShaderPipeline("skyshader_nebulasky");
    public static final RenderPipeline SKYSHADER_SOLARFLARE_PIPELINE = skyShaderPipeline("skyshader_solarflare");
    public static final RenderPipeline SKYSHADER_GALAXY_PIPELINE = skyShaderPipeline("skyshader_galaxy");
    public static final RenderPipeline SKYSHADER_STARFALL_PIPELINE = skyShaderPipeline("skyshader_starfall");
    public static final RenderPipeline SKYSHADER_CUSTOMSKY_PIPELINE = skyShaderPipeline("skyshader_customsky");
    public static final RenderPipeline SKYSHADER_OVERCAST_PIPELINE = skyShaderPipeline("skyshader_overcast");
    public static final RenderPipeline SKYSHADER_PURPLE_PIPELINE = skyShaderPipeline("skyshader_purple");
    public static final RenderPipeline SKYSHADER_AQUA_PIPELINE = skyShaderPipeline("skyshader_aqua");
    public static final RenderPipeline SKYSHADER_GRADIENT_PIPELINE = skyShaderPipeline("skyshader_gradient");

    private static RenderPipeline skyShaderPipeline(String shaderName) {
        return RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("lookstar", "sky/" + shaderName))
                .withVertexShader(Identifier.fromNamespaceAndPath("lookstar", "world/sky/" + shaderName))
                .withFragmentShader(Identifier.fromNamespaceAndPath("lookstar", "world/sky/" + shaderName))
                .withVertexFormat(DefaultVertexFormat.POSITION, VertexFormat.Mode.TRIANGLES)
                .withBlend(BlendFunction.TRANSLUCENT)
                .withDepthWrite(false)
                .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                .withCull(false)
                .withUniform("uTime", UniformType.UNIFORM_BUFFER)
                .withUniform("uResolution", UniformType.UNIFORM_BUFFER)
                .withUniform("uColor", UniformType.UNIFORM_BUFFER)
                .withUniform("uParams", UniformType.UNIFORM_BUFFER)
                .withUniform("uCamera", UniformType.UNIFORM_BUFFER)
                .build();
    }
}
