package dev.lookstar.client.util.lang;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MarkerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Сохраняет выбранный язык клиента в LookStar/language.txt.
 * Выбор переживает перезапуск игры и общий для всех конфигов.
 */
public final class LangStorage {

    private static final Logger LOGGER = LoggerFactory.getLogger(LangStorage.class);

    private static final String FILE_NAME = "LookStar/language.txt";

    private LangStorage() {
    }

    /** Возвращает сохранённый код языка или null, если его ещё не сохраняли. */
    public static String load() {
        try {
            Path path = path();
            if (!Files.exists(path)) {
                return null;
            }

            String content = Files.readString(path, StandardCharsets.UTF_8).trim();
            return content.isEmpty() ? null : content;

        } catch (Exception e) {
            LOGGER.warn("[Lang] Не удалось прочитать сохранённый язык", e);
            return null;
        }
    }

    /** Сохраняет код выбранного языка (вызывается при каждом переключении языка). */
    public static void save(String code) {
        try {
            Path path = path();
            Files.createDirectories(path.getParent());
            Files.writeString(path, code == null ? "" : code, StandardCharsets.UTF_8);

        } catch (Exception e) {
            LOGGER.warn("[Lang] Не удалось сохранить выбранный язык", e);
        }
    }

    private static Path path() {
        return FabricLoader.getInstance().getGameDir().resolve(FILE_NAME);
    }
}
