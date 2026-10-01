package dev.redstones.mediaplayerinfo.impl.win;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class WindowsNativeLoader {

    private static final Logger LOG = LoggerFactory.getLogger("LookStar/MediaPlayerInfo");
    private static final String RESOURCE = "/mediaplayerinfo/natives/win/MediaPlayerInfo.dll";
    private static final long RETRY_MS = 60_000L;

    private static volatile boolean loaded = false;
    private static long lastAttempt = 0L;
    private static boolean failureLogged = false;

    private WindowsNativeLoader() {}

    static synchronized boolean tryLoad() {
        if (loaded) return true;
        long now = System.currentTimeMillis();
        if (lastAttempt != 0L && now - lastAttempt < RETRY_MS) return false;
        lastAttempt = now;

        byte[] dll = readResource();
        if (dll == null) {
            if (!failureLogged) {
                failureLogged = true;
                LOG.warn("Ресурс {} не найден в jar — музыкальный трекер недоступен", RESOURCE);
            }
            return false;
        }
        List<String> errors = new ArrayList<>();
        for (Path dir : candidateDirs()) {
            try {
                Files.createDirectories(dir);
                Path file = dir.resolve("MediaPlayerInfo.dll");
                writeIfDifferent(file, dll);
                System.load(file.toAbsolutePath().toString());
                loaded = true;
                if (failureLogged) {
                    LOG.info("MediaPlayerInfo.dll всё же загрузилась ({}) — музыкальный трекер работает", file);
                }
                return true;
            } catch (Throwable t) {
                errors.add(dir + ": " + t);
            }
        }
        if (!failureLogged) {
            failureLogged = true;
            LOG.warn("Не удалось загрузить MediaPlayerInfo.dll (музыка не будет показываться; "
                    + "обычно это антивирус или отсутствие VC++ Runtime). Попытки: {}", errors);
        }
        return false;
    }

    private static byte[] readResource() {
        try (InputStream in = WindowsNativeLoader.class.getResourceAsStream(RESOURCE)) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }

    private static void writeIfDifferent(Path file, byte[] dll) throws IOException {
        try {
            if (Files.exists(file) && Arrays.equals(Files.readAllBytes(file), dll)) return;
            Files.write(file, dll);
        } catch (IOException e) {
            if (!Files.exists(file)) throw e;
        }
    }

    private static List<Path> candidateDirs() {
        List<Path> dirs = new ArrayList<>();
        String localAppData = System.getenv("LOCALAPPDATA");
        if (localAppData != null && !localAppData.isBlank()) {
            dirs.add(Path.of(localAppData, "LookStar", "natives"));
        }
        String home = System.getProperty("user.home");
        if (home != null && !home.isBlank()) {
            dirs.add(Path.of(home, ".lookstar", "natives"));
        }
        try {
            dirs.add(Files.createTempDirectory("mediaplayerinfo-"));
        } catch (IOException ignored) {
        }
        return dirs;
    }
}
