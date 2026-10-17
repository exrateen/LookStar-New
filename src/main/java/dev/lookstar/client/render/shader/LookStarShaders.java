package dev.lookstar.client.render.shader;

import com.mojang.blaze3d.shaders.ShaderType;
import dev.lookstar.client.LookStarClient;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public final class LookStarShaders {
    public static final ShaderProgram ARC_FILL = program("ui/arc/arc_fill");
    public static final ShaderProgram ARC_OUTLINE = program("ui/arc/arc_outline");
    public static final ShaderProgram BLUR = program("ui/blur/blur");
    public static final ShaderProgram BLUR_DOWNSAMPLE = program("post/blur/blur_downsample");
    public static final ShaderProgram BLUR_ROUNDED = program("post/blur/rounded_blur");
    public static final ShaderProgram BLOCK_OUTLINE = program("world/block_outline/block_outline");
    public static final ShaderProgram CLICKGUI_DOTS = program("ui/clickgui_dots/clickgui_dots");
    public static final ShaderProgram HALFTONE_DOTS = program("ui/halftone_dots/halftone_dots");
    public static final ShaderProgram KAWASE_DOWN = program("post/kawase/kawase_down");
    public static final ShaderProgram KAWASE_UP = program("post/kawase/kawase_up");
    public static final ShaderProgram LIQUID_GLASS = program("ui/liquid_glass/liquid_glass");
    public static final ShaderProgram GRAYSCALE = program("ui/grayscale/grayscale");
    public static final ShaderProgram MAIN_MENU_BACKGROUND = program("ui/main_menu_background/main_menu_background");
    public static final ShaderProgram MENU_BACKGROUND = program("ui/menu_background/menu_background");
    public static final ShaderProgram MENU_RAYS = program("ui/menu_rays/menu_rays");
    public static final ShaderProgram RAY_BACKGROUND = program("ui/ray_background/ray_background");
    public static final ShaderProgram MSDF_TEXT = program("ui/msdf_text/msdf_text");
    public static final ShaderProgram LYRICS_TEXT = program("ui/msdf_text/lyrics_text");
    public static final Identifier GLOW_FULLSCREEN = id("ui/msdf_text/glow_fullscreen_vertex");
    public static final Identifier GLOW_BLUR = id("ui/msdf_text/glow_blur_fragment");
    public static final Identifier GLOW_COMPOSITE = id("ui/msdf_text/glow_composite_fragment");
    public static final ShaderProgram ROUNDED_OUTLINE = program("ui/rounded_outline/rounded_outline");
    public static final ShaderProgram ROUNDED_RECT = program("ui/rounded_rect/rounded_rect");
    public static final ShaderProgram SCANLINES = program("ui/scanlines/scanlines");
    public static final ShaderProgram SCANWORLD_COMPOSITE = program("world/scanworld/scanworld_composite");
    public static final ShaderProgram TEXTURE = program("ui/texture/texture");
    public static final ShaderProgram TEXTURED_QUAD = program("ui/textured_quad/textured_quad");

    private static final List<ShaderRef> SOURCES = collect();

    private LookStarShaders() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(LookStarClient.MOD_ID, path);
    }

    public static List<ShaderRef> sources() {
        return SOURCES;
    }

    private static ShaderProgram program(String path) {
        return new ShaderProgram(id(path + "_vertex"), id(path + "_fragment"));
    }

    private static ShaderRef shader(String path, ShaderType type) {
        return new ShaderRef(id(path), type);
    }

    private static List<ShaderRef> collect() {
        List<ShaderRef> refs = new ArrayList<>(sources(
                ARC_FILL,
                ARC_OUTLINE,
                BLUR,
                BLUR_DOWNSAMPLE,
                BLUR_ROUNDED,
                BLOCK_OUTLINE,
                CLICKGUI_DOTS,
                GRAYSCALE,
                HALFTONE_DOTS,
                KAWASE_DOWN,
                KAWASE_UP,
                LIQUID_GLASS,
                MAIN_MENU_BACKGROUND,
                MENU_BACKGROUND,
                MENU_RAYS,
                RAY_BACKGROUND,
                MSDF_TEXT,
                LYRICS_TEXT,
                ROUNDED_OUTLINE,
                ROUNDED_RECT,
                SCANLINES,
                TEXTURE,
                SCANWORLD_COMPOSITE,
                TEXTURED_QUAD
        ));

        refs.add(shader("ui/msdf_text/glow_fullscreen_vertex", ShaderType.VERTEX));
        refs.add(shader("ui/msdf_text/glow_blur_fragment", ShaderType.FRAGMENT));
        refs.add(shader("ui/msdf_text/glow_composite_fragment", ShaderType.FRAGMENT));

        refs.add(shader("post/fogblur/fogblur", ShaderType.VERTEX));
        refs.add(shader("post/fogblur/kawase", ShaderType.VERTEX));
        refs.add(shader("post/fogblur/down", ShaderType.FRAGMENT));
        refs.add(shader("post/fogblur/up", ShaderType.FRAGMENT));
        refs.add(shader("post/fogblur/composite", ShaderType.FRAGMENT));

        refs.add(shader("effects/hands_flame/fullscreen", ShaderType.VERTEX));
        refs.add(shader("effects/hands_flame/trail", ShaderType.FRAGMENT));
        refs.add(shader("effects/hands_flame/composite", ShaderType.FRAGMENT));

        for (String name : new String[]{
                "glow", "smoke", "stripes", "snow", "solid", "chroma", "glass", "network", "blend", "balatro"
        }) {
            String path = "world/hand_glow/handglow_" + name;
            refs.add(shader(path, ShaderType.VERTEX));
            refs.add(shader(path, ShaderType.FRAGMENT));
        }

        for (String name : new String[]{
                "water", "caustic", "nebula", "end", "cobweb", "aurora", "aurora2", "nebulasky",
                "solarflare", "galaxy", "starfall", "customsky", "overcast", "purple", "aqua", "gradient"
        }) {
            String path = "world/sky/skyshader_" + name;
            refs.add(shader(path, ShaderType.VERTEX));
            refs.add(shader(path, ShaderType.FRAGMENT));
        }

        return List.copyOf(refs);
    }

    private static List<ShaderRef> sources(ShaderProgram... programs) {
        List<ShaderRef> refs = new ArrayList<>(programs.length * 2);
        for (ShaderProgram program : programs) {
            refs.add(new ShaderRef(program.vertex(), ShaderType.VERTEX));
            refs.add(new ShaderRef(program.fragment(), ShaderType.FRAGMENT));
        }
        return List.copyOf(refs);
    }

    public record ShaderProgram(Identifier vertex, Identifier fragment) {
    }

    public record ShaderRef(Identifier id, ShaderType type) {
    }
}
