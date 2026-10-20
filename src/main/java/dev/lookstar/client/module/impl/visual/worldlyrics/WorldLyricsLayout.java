package dev.lookstar.client.module.impl.visual.worldlyrics;

import dev.lookstar.client.render.font.MsdfFont;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Раскладка слов (чанка) в воздухе вдоль вектора «вправо», ряд центрируется на anchor.
 */
public final class WorldLyricsLayout {

    private WorldLyricsLayout() {
    }

    /**
     * @param line   вся строка песни (слова указывают индексы в ней)
     * @param words  слова чанка
     * @param colors цвета по одному на слово чанка
     */
    public static List<WorldLyricsWord> build(MsdfFont font, String line, List<LyricTimeline.Word> words, int[] colors,
                                              Vec3 anchor, Vec3 right, float spawnYaw, float size, float gap) {
        List<WorldLyricsWord> result = new ArrayList<>();
        int count = Math.min(words.size(), colors.length);

        if (count == 0) {
            return result;
        }

        float[] widths = new float[count];
        float total = gap * (count - 1);

        for (int i = 0; i < count; i++) {
            widths[i] = MsdfTextRenderer.width(font, word(line, words.get(i)), size);
            total += widths[i];
        }

        int lineLength = Math.max(1, line.length());
        float cursor = -total / 2f;

        for (int i = 0; i < count; i++) {
            LyricTimeline.Word w = words.get(i);
            Vec3 pos = anchor.add(right.scale(cursor + widths[i] / 2f));

            result.add(new WorldLyricsWord(word(line, w), pos, spawnYaw, widths[i], colors[i],
                    w.start() / (float) lineLength));

            cursor += widths[i] + gap;
        }

        return result;
    }

    private static String word(String line, LyricTimeline.Word word) {
        return line.substring(word.start(), word.end());
    }
}