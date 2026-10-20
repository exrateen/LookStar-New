package dev.lookstar.client.render.font;

import dev.lookstar.client.util.color.ColorUtil;

public final class LyricTextEffect {

    public boolean enabled;
    public float progress = 1.0f;
    public float fade;
    public float sung;
    public float tint;
    public int accent = 0xFFFFFFFF;
    public float glowIntensity;
    public int glowColor = 0xFFFFFFFF;
    public float glowRadius = 1.0f;
    public float shimmer;
    public float noiseFrequency;
    public float softness = 1.0f;
    public float thickness;
    public float scale = 1.0f;
    public float time;
    public float textPosX;
    public float maxWidth = 1.0f;
    public float yOrigin;

    public LyricTextEffect() {
    }

    public LyricTextEffect copy() {
        LyricTextEffect effect = new LyricTextEffect();
        effect.enabled = this.enabled;
        effect.progress = this.progress;
        effect.fade = this.fade;
        effect.sung = this.sung;
        effect.tint = this.tint;
        effect.accent = this.accent;
        effect.glowIntensity = this.glowIntensity;
        effect.glowColor = this.glowColor;
        effect.glowRadius = this.glowRadius;
        effect.shimmer = this.shimmer;
        effect.noiseFrequency = this.noiseFrequency;
        effect.softness = this.softness;
        effect.thickness = this.thickness;
        effect.scale = this.scale;
        effect.time = this.time;
        effect.textPosX = this.textPosX;
        effect.maxWidth = this.maxWidth;
        effect.yOrigin = this.yOrigin;
        return effect;
    }

    public LyricTextEffect bounds(float posX, float width) {
        this.textPosX = posX;
        this.maxWidth = Math.max(width, 1.0E-3f);
        return this;
    }

    public LyricTextEffect reveal(float value) {
        this.progress = clamp01(value);
        return this;
    }

    public LyricTextEffect exit(float value) {
        this.fade = clamp01(value);
        return this;
    }

    public LyricTextEffect sung(float value) {
        this.sung = clamp01(value);
        return this;
    }

    public LyricTextEffect softness(float value) {
        this.softness = Math.max(value, 0.0f);
        return this;
    }

    public LyricTextEffect thickness(float value) {
        this.thickness = value;
        return this;
    }

    public LyricTextEffect glow(float intensity, int color) {
        this.glowIntensity = Math.max(intensity, 0.0f);
        this.glowColor = color;
        return this;
    }

    public LyricTextEffect shimmer(float gain) {
        this.shimmer = Math.max(gain, 0.0f);
        return this;
    }

    public LyricTextEffect tint(float value, int color) {
        this.tint = clamp01(value);
        this.accent = color;
        return this;
    }

    private static float clamp01(float value) {
        return Math.clamp(value, 0.0f, 1.0f);
    }

    public float accentR() {
        return ColorUtil.redf(accent);
    }

    public float accentG() {
        return ColorUtil.greenf(accent);
    }

    public float accentB() {
        return ColorUtil.bluef(accent);
    }

    public float accentA() {
        return ColorUtil.alphaf(accent);
    }

    public float glowR() {
        return ColorUtil.redf(glowColor);
    }

    public float glowG() {
        return ColorUtil.greenf(glowColor);
    }

    public float glowB() {
        return ColorUtil.bluef(glowColor);
    }

    public float glowA() {
        return ColorUtil.alphaf(glowColor);
    }
}