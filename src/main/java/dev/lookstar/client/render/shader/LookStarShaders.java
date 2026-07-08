package dev.lookstar.client.render.shader;

import com.mojang.blaze3d.shaders.ShaderType;
import dev.lookstar.client.LookStarClient;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public final class LookStarShaders {
    public static final ShaderProgram ARC_FILL = program("ui/arc/arc_fill");
    public static final ShaderProgram ARC_OUTLINE = program("ui/arc/arc_outline");
    public static final ShaderProgram BLUR_DOWNSAMPLE = program("post/blur/blur_downsample");
    public static final ShaderProgram BLUR_ROUNDED = program("post/blur/rounded_blur");
    public static final ShaderProgram BLOCK_OUTLINE = program("world/block_outline/block_outline");
    public static final ShaderProgram LIQUID_GLASS = program("ui/liquid_glass/liquid_glass");
    public static final ShaderProgram MAIN_MENU_BACKGROUND = program("ui/main_menu_background/main_menu_background");
    public static final ShaderProgram MSDF_TEXT = program("ui/msdf_text/msdf_text");
    public static final ShaderProgram MSDF_GLOW = program("ui/msdf_text/msdf_glow");
    public static final ShaderProgram ROUNDED_OUTLINE = program("ui/rounded_outline/rounded_outline");
    public static final ShaderProgram ROUNDED_RECT = program("ui/rounded_rect/rounded_rect");
    public static final ShaderProgram TEXTURED_QUAD = program("ui/textured_quad/textured_quad");

    private static final List<ShaderRef> SOURCES = sources(
            ARC_FILL,
            ARC_OUTLINE,
            BLUR_DOWNSAMPLE,
            BLUR_ROUNDED,
            BLOCK_OUTLINE,
            LIQUID_GLASS,
            MAIN_MENU_BACKGROUND,
            MSDF_TEXT,
            MSDF_GLOW,
            ROUNDED_OUTLINE,
            ROUNDED_RECT,
            TEXTURED_QUAD
    );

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
