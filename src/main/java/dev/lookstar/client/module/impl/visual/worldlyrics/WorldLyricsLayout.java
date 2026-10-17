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

//package dev.lookstar.client.module.impl.visual.worldlyrics;
//
//import dev.lookstar.client.render.font.MsdfFont;
//import dev.lookstar.client.render.font.MsdfTextRenderer;
//import net.minecraft.world.phys.Vec3;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * Раскладка строки песни в воздухе.
// * <p>
// * Слова выстраиваются в один ряд вдоль вектора «вправо» от игрока, ряд центрируется
// * относительно точки спавна и не двигается после создания.
// */
//public final class WorldLyricsLayout {
//
//    private WorldLyricsLayout() {
//    }
//
//    /**
//     * Расставляет слова строки по мировым координатам.
//     *
//     * @param font      шрифт, которым будет нарисован текст
//     * @param line      нормализованная строка текста песни
//     * @param anchor    центр ряда в мире
//     * @param right     горизонтальный вектор «вправо» от игрока
//     * @param spawnYaw  угол взгляда игрока в момент спавна
//     * @param size      высота слова в блоках
//     * @param gap       промежуток между словами в блоках
//     * @param colors    цвета по одному на слово
//     * @return готовые слова с мировыми позициями
//     */
//    public static List<WorldLyricsWord> build(MsdfFont font, String line, Vec3 anchor, Vec3 right, float spawnYaw, float size, float gap, int[] colors) {
//        List<WorldLyricsWord> result = new ArrayList<>();
//        List<LyricTimeline.Word> words = LyricTimeline.words(line);
//
//        if (words.isEmpty() || colors.length == 0) {
//            return result;
//        }
//
//        int count = Math.min(words.size(), colors.length);
//
//        float[] widths = new float[count];
//        float total = gap * (count - 1);
//
//        for (int i = 0; i < count; i++) {
//            String text = word(line, words.get(i));
//            widths[i] = MsdfTextRenderer.width(font, text, size);
//            total += widths[i];
//        }
//
//        int lineLength = Math.max(1, line.length());
//        float cursor = -total / 2f;
//
//        for (int i = 0; i < count; i++) {
//            LyricTimeline.Word word = words.get(i);
//            String text = word(line, word);
//            Vec3 pos = anchor.add(right.scale(cursor + widths[i] / 2f));
//            float appear = word.start() / (float) lineLength;
//
//            result.add(new WorldLyricsWord(text, pos, spawnYaw, widths[i], colors[i], appear));
//
//            cursor += widths[i] + gap;
//        }
//
//        return result;
//    }
//
//    private static String word(String line, LyricTimeline.Word word) {
//        return line.substring(word.start(), word.end());
//    }
//}