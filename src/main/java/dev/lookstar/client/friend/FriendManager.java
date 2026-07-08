package dev.lookstar.client.friend;

import com.google.gson.*;
import dev.lookstar.client.LookStarClient;
import net.minecraft.client.Minecraft;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;

public class FriendManager {

    private static final Minecraft mc = Minecraft.getInstance();

    private final File friendDir = new File(mc.gameDirectory, "LookStar/friends");
    private final File friendFile = new File(friendDir, "friends.json");

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    private final Set<String> friends = new HashSet<>();

    public FriendManager() {
        ensureDir();
        load();
    }

    private void ensureDir() {
        if (!friendDir.exists() && !friendDir.mkdirs()) {
            LookStarClient.LOGGER.error("Не удалось создать папку friends: {}", friendDir.getAbsolutePath());
        }
    }

    // =========================
    // SELF NAME (ANTI NAMEPROTECT FIX)
    // =========================
    private String getSelfName() {
        try {
            return mc.getUser().getName().toLowerCase();
        } catch (Exception e) {
            return null;
        }
    }

    private String normalize(String name) {
        return name == null ? null : name.toLowerCase().trim();
    }

    // =========================
    // ADD FRIEND
    // =========================
    public void addFriend(String name) {
        if (name == null || name.isBlank()) return;

        name = normalize(name);

        String self = getSelfName();

        // ❌ защита от себя (работает даже с NameProtect)
        if (self != null && self.equals(name)) return;

        friends.add(name);
        save();
    }

    // =========================
    // REMOVE FRIEND
    // =========================
    public boolean removeFriend(String name) {
        if (name == null || name.isBlank()) return false;

        name = normalize(name);
        return friends.remove(name);
    }

    // =========================
    // CHECK FRIEND
    // =========================
    public boolean isFriend(String name) {
        return name != null && friends.contains(name.toLowerCase().trim());
    }

    public Set<String> getFriends() {
        return friends;
    }

    // =========================
    // SAVE
    // =========================
    public void save() {
        try {
            JsonArray array = new JsonArray();

            for (String f : friends) {
                array.add(f);
            }

            Files.writeString(
                    friendFile.toPath(),
                    gson.toJson(array),
                    StandardCharsets.UTF_8
            );

        } catch (Exception e) {
            LookStarClient.LOGGER.error("Failed to save friends", e);
        }
    }

    // =========================
    // LOAD (SAFE)
    // =========================
    public void load() {
        try {
            if (!friendFile.exists()) return;

            String json = Files.readString(friendFile.toPath(), StandardCharsets.UTF_8);
            JsonElement element = JsonParser.parseString(json);

            if (!element.isJsonArray()) return;

            friends.clear();

            String self = getSelfName();

            for (JsonElement e : element.getAsJsonArray()) {
                String name = normalize(e.getAsString());

                // ❌ защита от self даже через файл
                if (self != null && self.equals(name)) continue;

                friends.add(name);
            }

        } catch (Exception e) {
            LookStarClient.LOGGER.error("Failed to load friends", e);
        }
    }

    public void clear() {
        friends.clear();
        save();
    }
}

//package dev.lookstar.client.friend;
//
//import com.google.gson.Gson;
//import com.google.gson.GsonBuilder;
//import com.google.gson.JsonArray;
//import com.google.gson.JsonElement;
//import com.google.gson.JsonParser;
//import dev.lookstar.client.LookStarClient;
//import net.minecraft.client.Minecraft;
//
//import java.io.File;
//import java.nio.charset.StandardCharsets;
//import java.nio.file.Files;
//import java.util.HashSet;
//import java.util.Set;
//
//public class FriendManager {
//
//    private static final Minecraft mc = Minecraft.getInstance();
//
//    private final File friendDir = new File(mc.gameDirectory, "LookStar/friends");
//    private final File friendFile = new File(friendDir, "friends.json");
//
//    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
//
//    private final Set<String> friends = new HashSet<>();
//
//    public FriendManager() {
//        ensureDir();
//        load();
//    }
//
//    private void ensureDir() {
//        if (!friendDir.exists() && !friendDir.mkdirs()) {
//            LookStarClient.LOGGER.error("Не удалось создать папку friends: {}", friendDir.getAbsolutePath());
//        }
//    }
//
//    public void addFriend(String name) {
//        if (name == null || name.isBlank()) return;
//
//        name = normalize(name);
//
//        String self = getSelfName();
//
//        if (self != null && self.equals(name)) {
//            return;
//        }
//
//        friends.add(name);
//        save();
//    }
//
//    public boolean removeFriend(String name) {
//        if (name == null || name.isBlank()) return false;
//
//        return friends.remove(name.toLowerCase());
//    }
//
//    public boolean isFriend(String name) {
//        if (name == null) return false;
//        return friends.contains(name.toLowerCase());
//    }
//
//    public Set<String> getFriends() {
//        return friends;
//    }
//
//    public void save() {
//        try {
//            JsonArray array = new JsonArray();
//            for (String f : friends) {
//                array.add(f);
//            }
//
//            Files.writeString(
//                    friendFile.toPath(),
//                    gson.toJson(array),
//                    StandardCharsets.UTF_8
//            );
//
//        } catch (Exception e) {
//            LookStarClient.LOGGER.error("Failed to save friends", e);
//        }
//    }
//
//    public void load() {
//        try {
//            if (!friendFile.exists()) return;
//
//            String json = Files.readString(friendFile.toPath(), StandardCharsets.UTF_8);
//            JsonElement element = JsonParser.parseString(json);
//
//            if (!element.isJsonArray()) return;
//
//            friends.clear();
//
//            String self = mc.player != null ? mc.player.getName().getString().toLowerCase() : null;
//
//            for (JsonElement e : element.getAsJsonArray()) {
//                String name = e.getAsString().toLowerCase();
//
//                if (name.equals(self)) continue;
//
//                friends.add(name);
//            }
//
//        } catch (Exception e) {
//            LookStarClient.LOGGER.error("Failed to load friends", e);
//        }
//    }
//
//    private String getSelfName() {
//        return mc.player != null ? mc.player.getName().getString().toLowerCase() : null;
//    }
//
//    private String normalize(String name) {
//        return name == null ? null : name.toLowerCase().trim();
//    }
//
//    public void clear() {
//        friends.clear();
//        save();
//    }
//}