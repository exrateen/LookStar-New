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

    public void addFriend(String name) {
        if (name == null || name.isBlank()) return;

        name = normalize(name);

        String self = getSelfName();

        if (self != null && self.equals(name)) return;

        friends.add(name);
        save();
    }

    public boolean removeFriend(String name) {
        if (name == null || name.isBlank()) return false;

        name = normalize(name);
        return friends.remove(name);
    }

    public boolean isFriend(String name) {
        return name != null && friends.contains(name.toLowerCase().trim());
    }

    public Set<String> getFriends() {
        return friends;
    }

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