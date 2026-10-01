package dev.lookstar.client.util.activity;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class JsonFileActivityStore implements ActivityStore {

    private static final Logger LOG = Logger.getLogger(JsonFileActivityStore.class.getName());
    private static final Type MAP_TYPE = new TypeToken<Map<String, DailyActivityLog>>() {
    }.getType();

    private final Path dataFile;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public JsonFileActivityStore(Path dataDirectory, String fileName) {
        this.dataFile = dataDirectory.resolve(fileName);
        ensureDirectoryExists(dataDirectory);
    }

    private void ensureDirectoryExists(Path dir) {
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Could not create activity data directory: " + dir, e);
        }
    }

    @Override
    public synchronized Map<String, DailyActivityLog> load() {
        if (!Files.exists(dataFile)) {
            return new HashMap<>();
        }
        try {
            String json = Files.readString(dataFile, StandardCharsets.UTF_8);
            if (json.isBlank()) {
                return new HashMap<>();
            }
            Map<String, DailyActivityLog> parsed = gson.fromJson(json, MAP_TYPE);
            return parsed != null ? parsed : new HashMap<>();
        } catch (IOException | RuntimeException e) {
            LOG.log(Level.SEVERE, "Could not read activity data file: " + dataFile, e);
            return new HashMap<>();
        }
    }

    @Override
    public synchronized void save(Map<String, DailyActivityLog> data) {
        Path tempFile = dataFile.resolveSibling(dataFile.getFileName() + ".tmp");
        try {
            String json = gson.toJson(data == null ? Collections.emptyMap() : data);
            Files.writeString(tempFile, json, StandardCharsets.UTF_8);
            move(tempFile);
        } catch (IOException | RuntimeException e) {
            LOG.log(Level.SEVERE, "Could not write activity data file: " + dataFile, e);
            deleteQuietly(tempFile);
        }
    }

    private void move(Path tempFile) throws IOException {
        try {
            Files.move(tempFile, dataFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tempFile, dataFile, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void deleteQuietly(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            LOG.log(Level.FINE, "Could not remove stale temp file: " + file, e);
        }
    }
}
