package dev.lookstar.client.module.impl.visual.worldlyrics;

import dev.lookstar.client.util.color.ColorUtil;

/**
 * Раскраска строки текста песни по словам.
 * <p>
 * Даёт цвет для каждого слова строки, чтобы слова в воздухе переливались
 * градиентом от первой буквы к последней.
 */
public final class LyricPalette {

    private LyricPalette() {
    }

    /**
     * Способ раскраски слов строки.
     */
    public enum Mode {
        Один,
        Градиент,
        Радуга,
        Обложка;

        public static Mode parse(String value) {
            for (Mode mode : values()) {
                if (mode.name().equals(value)) {
                    return mode;
                }
            }

            return Градиент;
        }
    }

    /**
     * Подбирает цвет для каждого слова строки.
     *
     * @param count      количество слов
     * @param mode       режим раскраски
     * @param start      первый цвет градиента
     * @param end        последний цвет градиента
     * @param mediaColor цвет обложки трека, используется в режиме «Обложка»
     * @param seed       смещение для «Радуги», чтобы соседние строки не совпадали
     * @return массив цвета по одному на слово
     */
    public static int[] colors(int count, Mode mode, int start, int end, int mediaColor, int seed) {
        int[] colors = new int[Math.max(count, 1)];

        if (count <= 0) {
            return colors;
        }

        if (mode == Mode.Один) {
            java.util.Arrays.fill(colors, start);
            return colors;
        }

        if (mode == Mode.Радуга) {
            for (int i = 0; i < count; i++) {
                colors[i] = ColorUtil.rainbow(1, seed + i, 0.75f, 1f, 1f);
            }

            return colors;
        }

        if (mode == Mode.Обложка) {
            float hue = hue(mediaColor);

            for (int i = 0; i < count; i++) {
                float t = count > 1 ? i / (float) (count - 1) : 0f;
                colors[i] = ColorUtil.hsvToRgb((hue + t * 0.5f) % 1f, 0.85f, 1f);
            }

            return colors;
        }

        for (int i = 0; i < count; i++) {
            float t = count > 1 ? i / (float) (count - 1) : 0f;
            colors[i] = ColorUtil.lerpColor(start, end, t);
        }

        return colors;
    }

    private static float hue(int color) {
        float r = ColorUtil.redf(color) / 255f;
        float g = ColorUtil.greenf(color) / 255f;
        float b = ColorUtil.bluef(color) / 255f;

        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;

        if (delta <= 0.0001f) {
            return 0f;
        }

        float hue;

        if (max == r) {
            hue = ((g - b) / delta + 6f) % 6f;
        } else if (max == g) {
            hue = (b - r) / delta + 2f;
        } else {
            hue = (r - g) / delta + 4f;
        }

        return hue / 6f;
    }
}