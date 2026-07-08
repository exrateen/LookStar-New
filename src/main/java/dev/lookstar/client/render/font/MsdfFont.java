package dev.lookstar.client.render.font;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import dev.lookstar.client.LookStarClient;
import net.minecraft.resources.Identifier;

import java.io.FileNotFoundException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class MsdfFont {
    private final String name;
    private final Map<Integer, MsdfGlyph> glyphs = new HashMap<>();
    private GpuTexture texture;
    private GpuTextureView textureView;
    private float lineHeight;
    private float ascender;
    private float descender;
    private float pxRange;
    private int atlasWidth;
    private int atlasHeight;
    private float emSize;
    private boolean loaded = false;

    public MsdfFont(String name) {
        this.name = name;
    }

    public void load(Identifier atlasId, Identifier jsonId) {
        if (loaded) return;
        try {
            loadAtlas(atlasId);
            loadMetrics(jsonId);
            loaded = true;
        } catch (Exception e) {
            LookStarClient.LOGGER.error("Failed to load MSDF font '{}'", name, e);
        }
    }

    private void loadAtlas(Identifier id) throws Exception {
        try (
                InputStream is = openFontResource(id);
                NativeImage image = NativeImage.read(is)) {
            atlasWidth = image.getWidth();
            atlasHeight = image.getHeight();
            texture = RenderSystem.getDevice().createTexture(() -> "msdf:" + name, GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST, TextureFormat.RGBA8, atlasWidth, atlasHeight, 1, 1);
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, image);
            textureView = RenderSystem.getDevice().createTextureView(texture);
        }
    }

    private void loadMetrics(Identifier id) throws Exception {
        try (InputStream is = openFontResource(id)) {
            String json = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonObject atlas = root.getAsJsonObject("atlas");
            pxRange = atlas.get("distanceRange").getAsFloat();
            boolean yOriginBottom = atlas.has("yOrigin") && "bottom".equals(atlas.get("yOrigin").getAsString());
            JsonObject metrics = root.getAsJsonObject("metrics");
            emSize = metrics.get("emSize").getAsFloat();
            lineHeight = metrics.get("lineHeight").getAsFloat();
            ascender = metrics.get("ascender").getAsFloat();
            descender = metrics.get("descender").getAsFloat();
            for (JsonElement el : root.getAsJsonArray("glyphs")) {
                JsonObject g = el.getAsJsonObject();
                int unicode = g.get("unicode").getAsInt();
                float advance = g.has("advance") ? g.get("advance").getAsFloat() : 0;
                float pw = 0;
                float ph = 0;
                float u0 = 0;
                float v0 = 0;
                float u1 = 0;
                float v1 = 0;
                float bx = 0;
                float by = 0;
                if (g.has("atlasBounds")) {
                    JsonObject ab = g.getAsJsonObject("atlasBounds");
                    float left = ab.get("left").getAsFloat();
                    float bottom = ab.get("bottom").getAsFloat();
                    float right = ab.get("right").getAsFloat();
                    float top = ab.get("top").getAsFloat();
                    u0 = left / atlasWidth;
                    u1 = right / atlasWidth;
                    if (yOriginBottom) {
                        v0 = 1.0F - top / atlasHeight;
                        v1 = 1.0F - bottom / atlasHeight;
                    } else {
                        v0 = top / atlasHeight;
                        v1 = bottom / atlasHeight;
                    }
                }
                if (g.has("planeBounds")) {
                    JsonObject pb = g.getAsJsonObject("planeBounds");
                    float left = pb.get("left").getAsFloat();
                    float bottom = pb.get("bottom").getAsFloat();
                    float right = pb.get("right").getAsFloat();
                    float top = pb.get("top").getAsFloat();
                    bx = left;
                    by = top;
                    pw = right - left;
                    ph = top - bottom;
                }
                glyphs.put(unicode, new MsdfGlyph(unicode, advance, 0, 0, pw, ph, u0, v0, u1, v1, bx, by));
            }
            LookStarClient.LOGGER.info("Loaded MSDF font '{}' with {} glyphs", name, glyphs.size());
        }
    }

    private InputStream openFontResource(Identifier id) throws FileNotFoundException {
        String path = "assets/" + id.getNamespace() + "/fonts/" + id.getPath();
        InputStream stream = MsdfFont.class.getClassLoader().getResourceAsStream(path);
        if (stream == null) {
            throw new FileNotFoundException(path);
        }
        return stream;
    }

    public MsdfGlyph getGlyph(int codepoint) {
        return glyphs.get(codepoint);
    }

    public float getStringWidth(String text, float size) {
        float scale = size / emSize;
        float width = 0;
        for (int i = 0; i < text.length(); i++) {
            MsdfGlyph glyph = glyphs.get((int) text.charAt(i));
            if (glyph != null) width += glyph.advance() * scale;
        }
        return width;
    }

    public void shutdown() {
        if (textureView != null) {
            textureView.close();
            textureView = null;
        }
        if (texture != null) {
            texture.close();
            texture = null;
        }
        glyphs.clear();
        loaded = false;
    }

    public String getName() {
        return this.name;
    }

    public GpuTextureView getTextureView() {
        return this.textureView;
    }

    public float getLineHeight() {
        return this.lineHeight;
    }

    public float getAscender() {
        return this.ascender;
    }

    public float getDescender() {
        return this.descender;
    }

    public float getPxRange() {
        return this.pxRange;
    }

    public float getEmSize() {
        return this.emSize;
    }

    public boolean isLoaded() {
        return !this.loaded;
    }
}
