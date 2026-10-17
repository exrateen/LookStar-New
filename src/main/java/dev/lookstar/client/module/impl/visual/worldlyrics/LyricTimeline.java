package dev.lookstar.client.module.impl.visual.worldlyrics;

import dev.lookstar.client.util.music.LyricsFetcher;

import java.util.ArrayList;
import java.util.List;

/**
 * Разбор текста песни на строки и слова.
 * <p>
 * Нужен модулю World Lyrics, чтобы знать, какая строка сейчас звучит,
 * насколько она уже «спета» и где внутри неё находятся слова.
 */
public final class LyricTimeline {

    /**
     * Длительность строки для обычного (не синхронизированного) текста,
     * чтобы листать его в такт музыке.
     */
    private static final long PLAIN_LINE_MS = 4200L;

    /**
     * Сколько символов максимум влезает в один блок слов.
     */
    public static final int MAX_CHARS = 60;

    private LyricTimeline() {
    }

    /**
     * Позиция курсора по тексту песни.
     *
     * @param index    индекс активной строки, {@code -1} если текст ещё не начался
     * @param progress доля пройденного времени строки, {@code 0..1}
     * @param synced   true если есть тайминги из LRC
     */
    public record Cursor(int index, float progress, boolean synced) {

        public boolean valid() {
            return index >= 0;
        }
    }

    /**
     * Слово в строке: полуоткрытый диапазон индексов символов {@code [start, end)}.
     */
    public record Word(int start, int end) {

        public int length() {
            return end - start;
        }
    }

    /**
     * Находит активную строку по текущей позиции трека.
     *
     * @return курсор или {@code null}, если текста нет
     */
    public static Cursor resolve(LyricsFetcher.Lyrics lyrics, long positionMs) {
        if (lyrics == null) {
            return null;
        }

        if (!lyrics.synced()) {
            return resolvePlain(lyrics, positionMs);
        }

        long[] times = lyrics.timesMs();
        String[] lines = lyrics.lines();

        if (times == null || lines == null || times.length == 0) {
            return null;
        }

        int index = -1;

        for (int i = 0; i < times.length; i++) {
            if (times[i] <= positionMs) {
                index = i;
            } else {
                break;
            }
        }

        if (index < 0) {
            return new Cursor(-1, 0f, true);
        }

        // пустые строки в LRC — это разделители ( instrumental / повтор припева ),
        // пропускаем их и берём первую строку с текстом
        while (index < lines.length && isBlank(lines[index]) && times[index] <= positionMs) {
            index++;
        }

        if (index >= lines.length) {
            return new Cursor(-1, 0f, true);
        }

        long start = times[index];
        long end = index + 1 < times.length ? times[index + 1] : start + PLAIN_LINE_MS;
        long span = Math.max(1L, end - start);

        float progress = Math.clamp((positionMs - start) / (float) span, 0f, 1f);

        return new Cursor(index, progress, true);
    }

    private static Cursor resolvePlain(LyricsFetcher.Lyrics lyrics, long positionMs) {
        String plain = lyrics.plain();

        if (plain == null || plain.isBlank()) {
            return null;
        }

        int count = countPlainLines(plain);

        if (count == 0) {
            return null;
        }

        int index = (int) Math.min(count - 1L, Math.max(0L, positionMs) / PLAIN_LINE_MS);

        return new Cursor(index, 0f, false);
    }

    private static int countPlainLines(String plain) {
        int count = 0;

        for (String line : plain.split("\\R")) {
            if (!isBlank(line)) {
                count++;
            }
        }

        return count;
    }

    /**
     * Нормализованные строки текста.
     * <p>
     * Для синхронизированного текста индексы совпадают с {@link LyricsFetcher.Lyrics#lines()},
     * поэтому курсор из {@link #resolve} работает напрямую. Пустые строки сохраняются,
     * а для обычного текста отбрасываются, так как там курсор считает непустые строки.
     */
    public static List<String> lines(LyricsFetcher.Lyrics lyrics) {
        List<String> result = new ArrayList<>();

        if (lyrics == null) {
            return result;
        }

        if (lyrics.synced()) {
            String[] raw = lyrics.lines();

            if (raw == null) {
                return result;
            }

            for (String line : raw) {
                result.add(normalize(line));
            }

            return result;
        }

        String plain = lyrics.plain();

        if (plain == null) {
            return result;
        }

        for (String line : plain.split("\\R")) {
            String clean = normalize(line);

            if (!clean.isEmpty()) {
                result.add(clean);
            }
        }

        return result;
    }

    /**
     * Приводит строку к виду, пригодному для показа: убирает служебные теги LRC,
     * схлопывает пробелы и обрезает по {@link #MAX_CHARS}.
     */
    public static String normalize(String line) {
        if (line == null) {
            return "";
        }

        String clean = line.replaceAll("\\[[a-zA-Z#]*:?[^\\[\\]]*]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        if (clean.length() > MAX_CHARS) {
            clean = clean.substring(0, MAX_CHARS).trim();
        }

        return clean;
    }

    /**
     * Разбивает строку на слова, сохраняя исходные индексы символов.
     * Пробелы в результат не попадают, они красятся вместе со следующим словом.
     */
    public static List<Word> words(String line) {
        List<Word> words = new ArrayList<>();

        if (line == null || line.isEmpty()) {
            return words;
        }

        int i = 0;
        int length = line.length();

        while (i < length) {
            if (Character.isWhitespace(line.charAt(i))) {
                i++;
                continue;
            }

            int start = i;

            while (i < length && !Character.isWhitespace(line.charAt(i))) {
                i++;
            }

            words.add(new Word(start, i));
        }

        return words;
    }

    private static boolean isBlank(String line) {
        return line == null || line.isBlank();
    }
}