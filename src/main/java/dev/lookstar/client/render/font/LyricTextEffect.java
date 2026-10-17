package dev.lookstar.client.render.font;

import dev.lookstar.client.util.color.ColorUtil;

/**
 * Настройки «рендера шрифтов» — расширенного отрисовки текста поверх обычного MSDF.
 * <p>
 * Шейдер раскрывает строку слева направо по шуму ({@code progress}), затем растворяет её
 * шумом ({@code fade}), красит уже «спетую» часть строки акцентным цветом ({@code sung}),
 * добавляет бегущий блик ({@code shimmer}), светящую кромку на фронте эффекта и мягкое
 * свечение вокруг глифов ({@code glowIntensity}).
 * <p>
 * Значения по умолчанию дают ровно обычный MSDF-текст, поэтому эффекты включаются по одному.
 */
public final class LyricTextEffect {

    /**
     * Флаг «эффекты вообще включены». Если выключен, {@link MsdfTextRenderPipeline}
     * рисует строку обычным MSDF-шейдером, а этот класс не трогается.
     */
    public boolean enabled;
    /** Раскрытие строки слева направо, 0..1. */
    public float progress = 1.0f;
    /** Растворение шумом, 0..1. */
    public float fade;
    /** Доля «спетой» части строки, 0..1. */
    public float sung;
    /** Сила подмешивания акцента градиентом по строке, 0..1. */
    public float tint;
    /** Акцентный цвет: кромка фронта, заливка спетого, блик. */
    public int accent = 0xFFFFFFFF;
    /** Сила свечения вокруг глифов. */
    public float glowIntensity;
    /** Цвет свечения. */
    public int glowColor = 0xFFFFFFFF;
    /** Радиус/экспонента свечения, меньше — шире. */
    public float glowRadius = 1.0f;
    /** Сила бегущего блика. */
    public float shimmer;
    /** Масштаб шума раскрытия/растворения; 0 — дефолт шейдера. */
    public float noiseFrequency;
    /** Мягкость края глифа в пикселях экрана. */
    public float softness = 1.0f;
    /** Сдвиг SDF, утолщает или истончает глиф. */
    public float thickness;
    /** Делитель локальных координат для шума, обычно размер шрифта. */
    public float scale = 1.0f;
    /** Время в секундах для блика/градиента/растворения. */
    public float time;
    /** Левая граница строки в тех же координатах, что и x при отрисовке. */
    public float textPosX;
    /** Полная ширина строки — по ней считается позиция «вдоль строки». */
    public float maxWidth = 1.0f;
    /**
     * Опорная Y для шума — чтобы соседние строки не полосавили друг на друге.
     * Обычно это Y строки в тех же координатах, в которых рисуется текст.
     */
    public float yOrigin;

    public LyricTextEffect() {
    }

    /** Копия настроек, чтобы менять их под конкретную строку. */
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

    /** Прямоугольная левая граница строки. */
    /**
     * Левая граница и ширина строки. Их считает пайплайн автоматически перед
     * отрисовкой, вручную задавать нужно только если строка рисуется не одним вызовом.
     */
    public LyricTextEffect bounds(float posX, float width) {
        this.textPosX = posX;
        this.maxWidth = Math.max(width, 1.0E-3f);
        return this;
    }

    /** Раскрытие строки. */
    public LyricTextEffect reveal(float value) {
        this.progress = clamp01(value);
        return this;
    }

    /** Растворение строки. */
    public LyricTextEffect exit(float value) {
        this.fade = clamp01(value);
        return this;
    }

    /** Доля спетой части строки. */
    public LyricTextEffect sung(float value) {
        this.sung = clamp01(value);
        return this;
    }

    /** Мягкость края глифа. */
    public LyricTextEffect softness(float value) {
        this.softness = Math.max(value, 0.0f);
        return this;
    }

    /** Сдвиг SDF. */
    public LyricTextEffect thickness(float value) {
        this.thickness = value;
        return this;
    }

    /** Сила свечения. */
    public LyricTextEffect glow(float intensity, int color) {
        this.glowIntensity = Math.max(intensity, 0.0f);
        this.glowColor = color;
        return this;
    }

    /** Бегущий блик и его сила. */
    public LyricTextEffect shimmer(float gain) {
        this.shimmer = Math.max(gain, 0.0f);
        return this;
    }

    /** Градиент акцента вдоль строки. */
    public LyricTextEffect tint(float value, int color) {
        this.tint = clamp01(value);
        this.accent = color;
        return this;
    }

    private static float clamp01(float value) {
        return Math.clamp(value, 0.0f, 1.0f);
    }

    /** RGBA акцента как float-компоненты для uniform-буфера. */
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