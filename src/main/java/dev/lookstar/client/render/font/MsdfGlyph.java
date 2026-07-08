package dev.lookstar.client.render.font;

public record MsdfGlyph(int codepoint, float advance, float x, float y, float width, float height, float u0, float v0,
                        float u1, float v1, float bearingX, float bearingY) {

}
