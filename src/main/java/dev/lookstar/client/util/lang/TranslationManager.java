package dev.lookstar.client.util.lang;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class TranslationManager {

    public static final String DEFAULT_LANG = Lang.EN_US.code;

    public enum Lang {
        EN_US("en_us", "English"),
        RU_RU("ru_ru", "Русский");

        public final String code;
        public final String displayName;

        Lang(String code, String displayName) {
            this.code = code;
            this.displayName = displayName;
        }
    }

    private static final Logger LOGGER = LoggerFactory.getLogger(TranslationManager.class);

    private static final String RESOURCE_PATH = "/assets/lookstar/lang/";

    private static final Map<String, Map<String, String>> CACHE = new ConcurrentHashMap<>();

    private static final Map<String, String> TRANSLATION_CACHE = new ConcurrentHashMap<>();

    private static volatile Lang currentLang = Lang.EN_US;

    private TranslationManager() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static void preloadAll() {
        for (Lang lang : Lang.values()) {
            CACHE.computeIfAbsent(lang.code, TranslationManager::load);
        }
        LOGGER.info("[Lang] Загружено языков: {}", availableLanguages());
    }

    public static Lang getCurrentLanguage() {
        return currentLang;
    }

    public static String getLanguage() {
        return currentLang.code;
    }

    public static void setLanguage(Lang lang) {
        if (lang == null || lang == currentLang) {
            return;
        }

        currentLang = lang;
        TRANSLATION_CACHE.clear();
        LangStorage.save(lang.code);
    }

    public static void setLanguage(String lang) {
        Lang parsed = parseLanguage(lang);

        if (parsed == null) {
            LOGGER.warn("[Lang] Неизвестный язык '{}', доступные: {}", lang, availableLanguages());
            return;
        }

        setLanguage(parsed);
    }

    public static String translate(String key) {
        return translate(key, currentLang);
    }

    /** Перевод с гарантированным конечным пробелом (файл .lang его обрезает). */
    public static String translateSpaced(String key, String fallback) {
        return translatePresent(key, fallback).trim() + " ";
    }

    /**
     * Перевод только из текущего языка, без поиска в дефолтном.
     * Если ключа нет — возвращается fallback. Используется для текстов,
     * у которых уже есть хорошее значение "по умолчанию" (описания модулей,
     * названия настроек, значения режимов): RU-текст живёт прямо в коде,
     * а en_us.lang добавляет только английскую версию.
     */
    public static String translatePresent(String key, String fallback) {
        if (key == null) {
            return fallback;
        }

        String value = get(currentLang.code, key);
        return value != null && !value.isBlank() ? value : fallback;
    }

    /** Ключ перевода для значения режима/опции: lookstar.value.<текст латиницей>. */
    public static String valueKey(String value) {
        if (value == null) {
            return "lookstar.value.null";
        }
        return "lookstar.value." + toAsciiKey(value);
    }

    /** Ключ перевода для названия настройки: lookstar.setting.<текст латиницей>. */
    public static String settingKey(String name) {
        if (name == null) {
            return "lookstar.setting.null";
        }
        return "lookstar.setting." + toAsciiKey(name);
    }

    /**
     * Нормализация текста в ASCII-ключ: нижний регистр, кириллица -> латиница,
     * пробелы в '_'. Алгоритм должен полностью совпадать с трансформацией
     * ключей в en_us.lang / ru_ru.lang.
     */
    public static String toAsciiKey(String text) {
        String base = text.trim().toLowerCase(Locale.ROOT).replace(' ', '_');

        StringBuilder sb = new StringBuilder(base.length());
        for (int i = 0; i < base.length(); i++) {
            int index = RUSSIAN.indexOf(base.charAt(i));
            sb.append(index >= 0 ? LATIN[index] : String.valueOf(base.charAt(i)));
        }
        return sb.toString();
    }

    /** Русский алфавит в том же порядке, что и LAT IN (33 буквы). */
    private static final String RUSSIAN = "абвгдеёжзийклмнопрстуфхцчшщъыьэюя";
    private static final String[] LATIN = {
            "a", "b", "v", "g", "d", "e", "e", "zh", "z", "i", "y", "k", "l", "m",
            "n", "o", "p", "r", "s", "t", "u", "f", "h", "ts", "ch", "sh", "sh",
            "", "y", "", "e", "yu", "ya"
    };

    /** Загружает сохранённый в конфиге язык до первого перевода текстов. */
    public static void loadStoredLanguage() {
        String code = LangStorage.load();
        if (code == null) {
            return;
        }

        Lang parsed = parseLanguage(code);
        if (parsed != null && parsed != currentLang) {
            currentLang = parsed;
            TRANSLATION_CACHE.clear();
        }
    }

    public static String translate(String key, Lang lang) {
        if (key == null) {
            return "";
        }

        if (lang == null) {
            lang = currentLang;
        }

        Lang finalLang = lang;
        String cacheKey = finalLang.code + ":" + key;

        return TRANSLATION_CACHE.computeIfAbsent(cacheKey, ignored -> resolve(key, finalLang));
    }

    public static String translate(String key, String lang) {
        Lang parsed = parseLanguage(lang);
        return translate(key, parsed != null ? parsed : currentLang);
    }

    public static String format(String key, Object... args) {
        String template = translate(key);
        if (args == null || args.length == 0 || template.equals(key)) {
            return template;
        }

        try {
            return String.format(Locale.ROOT, template, args);
        } catch (Exception e) {
            LOGGER.warn("[Lang] Ошибка форматирования ключа '{}'", key, e);
            return template;
        }
    }

    public static boolean has(String key) {
        if (key == null) {
            return false;
        }

        if (get(currentLang.code, key) != null) {
            return true;
        }

        return !DEFAULT_LANG.equals(currentLang.code) && get(DEFAULT_LANG, key) != null;
    }

    public static void clearCache() {
        TRANSLATION_CACHE.clear();
    }

    public static List<String> availableLanguages() {
        return Arrays.stream(Lang.values()).map(language -> language.code).toList();
    }

    public static boolean isAvailable(String lang) {
        return parseLanguage(lang) != null;
    }

    private static String resolve(String key, Lang lang) {
        String value = get(lang.code, key);

        if (value != null) {
            return value;
        }

        if (lang != Lang.EN_US) {
            value = get(DEFAULT_LANG, key);

            if (value != null) {
                return value;
            }
        }

        return key;
    }

    private static String get(String lang, String key) {
        if (lang == null || key == null) {
            return null;
        }

        return CACHE.computeIfAbsent(lang, TranslationManager::load).get(key);
    }

    private static Map<String, String> load(String lang) {
        Map<String, String> translations = new HashMap<>();

        String path = RESOURCE_PATH + lang + ".lang";

        try (InputStream input = TranslationManager.class.getResourceAsStream(path)) {
            if (input == null) {
                LOGGER.warn("[Lang] Файл переводов не найден: {}", path);
                return translations;
            }

            String content = new String(input.readAllBytes(), StandardCharsets.UTF_8);

            String[] lines = content.split("\\r?\\n");

            for (int i = 0; i < lines.length; i++) {
                parseLine(lines[i], i + 1, path, translations);
            }

            LOGGER.debug("[Lang] Загружен {} ({} переводов)", lang, translations.size());
        } catch (Exception e) {
            LOGGER.warn("[Lang] Не удалось загрузить {}", path, e);
        }

        return translations;
    }

    private static void parseLine(String line, int lineNumber, String path, Map<String, String> translations) {
        line = line.trim();

        if (line.isEmpty() || line.startsWith("#")) {
            return;
        }

        int separator = line.indexOf('=');

        if (separator == -1) {
            LOGGER.warn("[Lang] Некорректная строка {} в {}: {}", lineNumber, path, line);
            return;
        }

        String key = line.substring(0, separator).trim();
        String value = line.substring(separator + 1).trim();

        // \n в значениях файлов — перенос строки (пробелы по краям парсер всё равно съедает)
        value = value.replace("\\n", "\n");

        if (key.isEmpty()) {
            LOGGER.warn("[Lang] Пустой ключ в строке {} в {}", lineNumber, path);
            return;
        }

        translations.put(key, value);
    }

    private static Lang parseLanguage(String lang) {
        if (lang == null || lang.isBlank()) {
            return null;
        }

        String code = lang.trim().toLowerCase(Locale.ROOT).replace('-', '_');

        for (Lang language : Lang.values()) {
            if (language.code.equals(code) || language.name().equalsIgnoreCase(code)) {
                return language;
            }
        }
        return null;
    }
}