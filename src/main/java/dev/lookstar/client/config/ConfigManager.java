package dev.lookstar.client.config;

import com.google.gson.*;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.module.setting.ModuleSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class ConfigManager {

    private static final Minecraft mc = Minecraft.getInstance();

    private final File configDir = new File(mc.gameDirectory, "LookStar/configs");
    private final File tempDir = new File(mc.gameDirectory, "LookStar/temp");
    private final File lastConfigPointer = new File(mc.gameDirectory, "LookStar/last_config.txt");

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    private String currentConfigName = "default";
    private boolean loading;

    public ConfigManager() {
        ensureDirectory(configDir);
        ensureDirectory(tempDir);
        cleanTempFolder();
        currentConfigName = loadLastConfigName();
    }

    private void ensureDirectory(File directory) {
        if (!directory.exists() && !directory.mkdirs()) {
            LookStarClient.LOGGER.error("Не удалось создать директорию: {}", directory.getAbsolutePath());
        }
    }

    public void saveConfig(String name) {
        JsonObject json = new JsonObject();

        for (ClientModule m : LookStarClient.getInstance().getModuleRegistry().getModules()) {
            JsonObject moduleJson = new JsonObject();

            moduleJson.addProperty("state", m.isState());

            if (m instanceof HudElement hud) {
                moduleJson.addProperty("x", hud.getDrag().getX());
                moduleJson.addProperty("y", hud.getDrag().getY());
            }

            JsonObject settingsJson = new JsonObject();

            for (ModuleSetting s : m.getSettings()) {
                try {
                    JsonElement element = s.save();
                    if (element != null && !element.isJsonNull()) {
                        settingsJson.add(s.getName(), element);
                    }
                } catch (Exception e) {
                    LookStarClient.LOGGER.error("Failed saving setting {}", s.getName(), e);
                }
            }

            moduleJson.add("settings", settingsJson);
            json.add(m.getName(), moduleJson);
        }

        File configFile = new File(configDir, name + ".json");
        File tempFile = new File(tempDir, name + ".json.tmp");

        try {
            Files.writeString(tempFile.toPath(), gson.toJson(json), StandardCharsets.UTF_8);
            Files.move(tempFile.toPath(), configFile.toPath(), StandardCopyOption.REPLACE_EXISTING);

            currentConfigName = name;
            saveLastConfigName(name);

        } catch (Exception e) {
            LookStarClient.LOGGER.error("Failed to save config {}", name, e);
        }
    }

    public void loadConfig(String name) {
        File file = new File(configDir, name + ".json");

        if (!file.exists()) {
            saveConfig(name);
            return;
        }

        loading = true;

        try {
            String content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            JsonObject json = JsonParser.parseString(content).getAsJsonObject();

            for (ClientModule m : LookStarClient.getInstance().getModuleRegistry().getModules()) {

                if (!json.has(m.getName())) continue;

                JsonObject moduleJson = json.getAsJsonObject(m.getName());

                if (moduleJson.has("settings") && moduleJson.get("settings").isJsonObject()) {
                    JsonObject settingsJson = moduleJson.getAsJsonObject("settings");

                    for (ModuleSetting s : m.getSettings()) {
                        if (!settingsJson.has(s.getName())) continue;

                        try {
                            JsonElement element = settingsJson.get(s.getName());
                            s.load(element);

                        } catch (Exception e) {
                            LookStarClient.LOGGER.error(
                                    "Failed loading setting {} in module {}",
                                    s.getName(), m.getName(), e
                            );
                        }
                    }
                }

                if (m instanceof HudElement hud) {
                    if (moduleJson.has("x")) hud.getDrag().setX(moduleJson.get("x").getAsFloat());
                    if (moduleJson.has("y")) hud.getDrag().setY(moduleJson.get("y").getAsFloat());
                }

                if (moduleJson.has("state")) {
                    m.setStateSilently(moduleJson.get("state").getAsBoolean());
                }
            }

            currentConfigName = name;
            saveLastConfigName(name);

        } catch (Exception e) {
            LookStarClient.LOGGER.error("Failed to load config {}", name, e);
        }

        loading = false;
    }

    private void saveLastConfigName(String name) {
        try {
            Files.writeString(lastConfigPointer.toPath(), name, StandardCharsets.UTF_8);
        } catch (IOException e) {
            LookStarClient.LOGGER.error("Не удалось сохранить имя текущего конфига", e);
        }
    }

    private String loadLastConfigName() {
        try {
            if (!lastConfigPointer.exists()) return "default";

            String config = Files.readString(lastConfigPointer.toPath(), StandardCharsets.UTF_8).trim();

            if (new File(configDir, config + ".json").exists()) {
                return config;
            }
        } catch (Exception ignored) {}

        return "default";
    }

    public void saveCurrentConfig() {
        saveConfig(currentConfigName);
    }

    private void cleanTempFolder() {
        File[] files = tempDir.listFiles();
        if (files == null) return;

        for (File file : files) {
            try {
                Files.deleteIfExists(file.toPath());
            } catch (Exception ignored) {}
        }
    }

    public List<String> getAvailableConfigs() {
        File[] files = configDir.listFiles((dir, name) -> name.endsWith(".json"));

        if (files == null) return new ArrayList<>();

        return Arrays.stream(files)
                .map(f -> f.getName().replace(".json", ""))
                .collect(Collectors.toList());
    }

    public void openConfigFolder() {
        Util.getPlatform().openFile(configDir);
    }

    public String getCurrentConfigName() {
        return currentConfigName;
    }

    public boolean isLoading() {
        return loading;
    }
}

//package dev.lookstar.client.config;
//
//import com.google.gson.*;
//import dev.lookstar.client.LookStarClient;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.hud.core.HudElement;
//import dev.lookstar.client.module.setting.ModuleSetting;
//import net.minecraft.client.Minecraft;
//import net.minecraft.util.Util;
//
//import java.io.File;
//import java.io.IOException;
//import java.nio.charset.StandardCharsets;
//import java.nio.file.Files;
//import java.nio.file.StandardCopyOption;
//import java.util.ArrayList;
//import java.util.Arrays;
//import java.util.List;
//import java.util.stream.Collectors;
//
//public class ConfigManager {
//    private static final Minecraft mc = Minecraft.getInstance();
//
//    private final File configDir = new File(mc.gameDirectory, "LookStar/configs");
//    private final File tempDir = new File(mc.gameDirectory, "LookStar/temp");
//    private final File lastConfigPointer = new File(mc.gameDirectory, "LookStar/last_config.txt");
//    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
//    private String currentConfigName = "default";
//    private boolean loading;
//
//    public ConfigManager() {
//        ensureDirectory(configDir);
//        ensureDirectory(tempDir);
//        cleanTempFolder();
//        currentConfigName = loadLastConfigName();
//    }
//
//    private void ensureDirectory(File directory) {
//        if (!directory.exists()) {
//            if (!directory.mkdirs()) {
//                LookStarClient.LOGGER.error("Не удалось создать директорию: {}", directory.getAbsolutePath());
//            }
//        }
//    }
//
//    public void saveConfig(String name) {
//        JsonObject json = new JsonObject();
//        for (ClientModule m : LookStarClient.getInstance().getModuleRegistry().getModules()) {
//            JsonObject moduleJson = new JsonObject();
//            moduleJson.addProperty("state", m.isState());
//            if (m instanceof HudElement hud) {
//                moduleJson.addProperty("x", hud.getDrag().getX());
//                moduleJson.addProperty("y", hud.getDrag().getY());
//            }
//            JsonObject settingsJson = new JsonObject();
//            for (ModuleSetting s : m.getSettings()) {
//                JsonElement element = s.save();
//                if (element != null) {
//                    settingsJson.add(s.getName(), element);
//                }
//            }
//            moduleJson.add("settings", settingsJson);
//            json.add(m.getName(), moduleJson);
//        }
//        File configFile = new File(configDir, name + ".json");
//        File tempFile = new File(tempDir, name + ".json.tmp");
//        try {
//            Files.writeString(tempFile.toPath(), gson.toJson(json), StandardCharsets.UTF_8);
//            Files.move(tempFile.toPath(), configFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
//            currentConfigName = name;
//            saveLastConfigName(name);
//        } catch (Exception e) {
//            LookStarClient.LOGGER.error("Failed to save config {}", name, e);
//        }
//    }
//
//    public void loadConfig(String name) {
//        File file = new File(configDir, name + ".json");
//        if (!file.exists()) {
//            saveConfig(name);
//            return;
//        }
//        loading = true;
//        try {
//            String content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
//            JsonObject json = JsonParser.parseString(content).getAsJsonObject();
//            for (ClientModule m : LookStarClient.getInstance().getModuleRegistry().getModules()) {
//                if (!json.has(m.getName())) {
//                    continue;
//                }
//                JsonObject moduleJson = json.getAsJsonObject(m.getName());
//                if (moduleJson.has("settings")) {
//                    JsonObject settingsJson = moduleJson.getAsJsonObject("settings");
//                    for (ModuleSetting s : m.getSettings()) {
//                        if (settingsJson.has(s.getName())) {
//                            s.load(settingsJson.get(s.getName()));
//                        }
//                    }
//                }
//                if (m instanceof HudElement hud) {
//                    if (moduleJson.has("x")) {
//                        hud.getDrag().setX(moduleJson.get("x").getAsFloat());
//                    }
//                    if (moduleJson.has("y")) {
//                        hud.getDrag().setY(moduleJson.get("y").getAsFloat());
//                    }
//                }
//                if (moduleJson.has("state")) {
//                    m.setStateSilently(moduleJson.get("state").getAsBoolean());
//                }
//            }
//            currentConfigName = name;
//            saveLastConfigName(name);
//        } catch (Exception e) {
//            LookStarClient.LOGGER.error("Failed to load config {}", name, e);
//        }
//        loading = false;
//    }
//
//
//    private void saveLastConfigName(String name) {
//        try {
//            Files.writeString(lastConfigPointer.toPath(), name, StandardCharsets.UTF_8);
//        } catch (IOException e) {
//            LookStarClient.LOGGER.error("Не удалось сохранить имя текущего конфига", e);
//        }
//    }
//
//    private String loadLastConfigName() {
//        try {
//            if (!lastConfigPointer.exists()) {
//                return "default";
//            }
//            String config = Files.readString(lastConfigPointer.toPath(), StandardCharsets.UTF_8).trim();
//            if (new File(configDir, config + ".json").exists()) {
//                return config;
//            }
//        } catch (Exception ignored) {
//        }
//        return "default";
//    }
//
//    public void saveCurrentConfig() {
//        saveConfig(currentConfigName);
//    }
//
//    private void cleanTempFolder() {
//        File[] files = tempDir.listFiles();
//        if (files == null) {
//            return;
//        }
//        for (File file : files) {
//            try {
//                Files.deleteIfExists(file.toPath());
//            } catch (Exception ignored) {
//            }
//        }
//    }
//
//    public List<String> getAvailableConfigs() {
//        File[] files = configDir.listFiles((dir, name) -> name.endsWith(".json"));
//        if (files == null) {
//            return new ArrayList<>();
//        }
//        return Arrays.stream(files).map(f -> f.getName().replace(".json", "")).collect(Collectors.toList());
//    }
//
//    public void openConfigFolder() {
//        Util.getPlatform().openFile(configDir);
//    }
//
//    public String getCurrentConfigName() {
//        return this.currentConfigName;
//    }
//
//    public boolean isLoading() {
//        return this.loading;
//    }
//}
