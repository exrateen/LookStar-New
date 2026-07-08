package dev.lookstar.client.util.player;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.WorldJoinEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import net.minecraft.client.Minecraft;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Автор exrateen
 * Дата создания: 19.06.2026, в 17:52
 */
public final class LookStarPlayerTracker {
    private static final String[][] BACKENDS = new String[][]{
            {"https://dlnogqacbjwzrbgrtrtd.supabase.co", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImRsbm9ncWFjYmp3enJiZ3J0cnRkIiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODExMDc5MTYsImV4cCI6MjA5NjY4MzkxNn0._BDk_C7WPNrMS6yfvMWesaTr3_IxnvwnhNzKzis09Bc"},
            {"https://ofingkqficcmnvuzxykx.supabase.co", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im9maW5na3FmaWNjbW52dXp4eWt4Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODExMTAzMDUsImV4cCI6MjA5NjY4NjMwNX0.GXNqnzDolg_mzBVipL0QFRVAoU6d1fpwWalUlztwvqM"}
    };

    private volatile Set<String> pulseUsers = Collections.emptySet();
    private final AtomicBoolean pendingRegister = new AtomicBoolean(false);
    private final AtomicInteger activeBackend = new AtomicInteger(0);

    public LookStarPlayerTracker() {
    }

    @SubscribeEvent
    public void onWorldJoin(WorldJoinEvent event) {
        this.pendingRegister.set(true);
        this.fetchUsers();
    }

    @SubscribeEvent
    public void onTick(LocalPlayerTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (this.pendingRegister.get() && mc.player != null) {
            this.pendingRegister.set(false);
            this.registerSelf(mc.player.getGameProfile().name());
        }
    }

    public void fetchUsers() {
        Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "pulse-tracker-fetch");
            t.setDaemon(true);
            return t;
        }).execute(() -> {
            int start = this.activeBackend.get();
            for (int i = 0; i < BACKENDS.length; ++i) {
                int idx = (start + i) % BACKENDS.length;
                if (this.tryFetch(idx)) {
                    this.activeBackend.set(idx);
                    return;
                }
                LookStarClient.LOGGER.warn("Backend {} failed, trying next...", idx);
            }
            LookStarClient.LOGGER.error("All backends failed");
        });
    }

    private boolean tryFetch(int idx) {
        try {
            String url = BACKENDS[idx][0] + "/rest/v1/pulse_users?select=username";
            String key = BACKENDS[idx][1];
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("apikey", key);
            conn.setRequestProperty("Authorization", "Bearer " + key);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            int code = conn.getResponseCode();
            if (code == 200) {
                String line;
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
                br.close();
                conn.disconnect();
                Set<String> names = parseUsernames(sb.toString());
                this.pulseUsers = names;
                LookStarClient.LOGGER.info("[Pulse] Loaded {} pulse users from backend {}", names.size(), idx);
                return true;
            }
            conn.disconnect();
            return false;
        } catch (Exception e) {
            LookStarClient.LOGGER.warn("Backend {} error: {}", idx, e.getMessage());
            return false;
        }
    }

    private void registerSelf(String name) {
        LookStarClient.LOGGER.info("Registering self as: {}", name);
        Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "pulse-tracker-register");
            t.setDaemon(true);
            return t;
        }).execute(() -> {
            int start = this.activeBackend.get();
            for (int i = 0; i < BACKENDS.length; ++i) {
                int idx = (start + i) % BACKENDS.length;
                if (!this.tryRegister(idx, name)) continue;
                this.fetchUsers();
                return;
            }
        });
    }

    private boolean tryRegister(int idx, String name) {
        try {
            String url = BACKENDS[idx][0] + "/rest/v1/pulse_users";
            String key = BACKENDS[idx][1];
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("apikey", key);
            conn.setRequestProperty("Authorization", "Bearer " + key);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Prefer", "resolution=ignore-duplicates");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(15000);
            conn.setDoOutput(true);
            String body = "{\"username\":\"" + name.toLowerCase() + "\"}";
            conn.getOutputStream().write(body.getBytes());
            conn.getOutputStream().close();
            int code = conn.getResponseCode();
            conn.disconnect();
            LookStarClient.LOGGER.info("Register HTTP {} on backend {}", code, idx);
            return code == 200 || code == 201;
        } catch (Exception e) {
            LookStarClient.LOGGER.warn("Register backend {} error: {}", idx, e.getMessage());
            return false;
        }
    }

    private static Set<String> parseUsernames(String json) {
        HashSet<String> result = new HashSet<>();
        String[] parts = json.split("\"username\":");
        for (int i = 1; i < parts.length; ++i) {
            int end;
            String part = parts[i].trim();
            if (!part.startsWith("\"") || (end = part.indexOf("\"", 1)) <= 1) continue;
            result.add(part.substring(1, end).toLowerCase());
        }
        return Collections.unmodifiableSet(result);
    }

    public boolean has(String playerName) {
        if (playerName == null || playerName.isBlank()) {
            return false;
        }
        return this.pulseUsers.contains(playerName.toLowerCase());
    }
}

//package dev.lookstar.client.util.player;
//
//import dev.lookstar.client.LookStarClient;
//import net.minecraft.client.Minecraft;
//import org.apache.logging.log4j.LogManager;
//import org.apache.logging.log4j.Logger;
//import java.io.BufferedReader;
//import java.io.InputStreamReader;
//import java.net.HttpURLConnection;
//import java.net.URL;
//import java.util.Collections;
//import java.util.HashSet;
//import java.util.Set;
//import java.util.concurrent.Executors;
//import java.util.concurrent.atomic.AtomicBoolean;
//import java.util.concurrent.atomic.AtomicInteger;
//
///**
// * Автор exrateen
// * Дата создания: 19.06.2026, в 17:52
// */
//public final class LookStarPlayerTracker {
//    private static final String[][] BACKENDS = new String[][]{{"https://dlnogqacbjwzrbgrtrtd.supabase.co", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImRsbm9ncWFjYmp3enJiZ3J0cnRkIiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODExMDc5MTYsImV4cCI6MjA5NjY4MzkxNn0._BDk_C7WPNrMS6yfvMWesaTr3_IxnvwnhNzKzis09Bc"}, {"https://ofingkqficcmnvuzxykx.supabase.co", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im9maW5na3FmaWNjbW52dXp4eWt4Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODExMTAzMDUsImV4cCI6MjA5NjY4NjMwNX0.GXNqnzDolg_mzBVipL0QFRVAoU6d1fpwWalUlztwvqM"}};
//    private static final LookStarPlayerTracker INSTANCE = new LookStarPlayerTracker();
//    private volatile Set<String> pulseUsers = Collections.emptySet();
//    private final AtomicBoolean pendingRegister = new AtomicBoolean(false);
//    private final AtomicInteger activeBackend = new AtomicInteger(0);
//
//    private LookStarPlayerTracker() {
//    }
//
//    public static LookStarPlayerTracker get() {
//        return INSTANCE;
//    }
//
//    public void init() {
//        ClientLifecycleEvents.CLIENT_STARTED.register(client -> this.fetchUsers());
//        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
//            this.pendingRegister.set(true);
//            this.tryRegisterSelf(client);
//            this.fetchUsers();
//        });
//        ClientTickEvents.END_CLIENT_TICK.register(client -> {
//            if (this.pendingRegister.get() && client.field_1724 != null) {
//                this.pendingRegister.set(false);
//                this.registerSelf(client.field_1724.method_5477().getString());
//            }
//        });
//    }
//
//    private void tryRegisterSelf(Minecraft client) {
//        if (client.player == null) {
//            return;
//        }
//        this.pendingRegister.set(false);
//        this.registerSelf(client.player.getGameProfile().name());
//    }
//
//    public void fetchUsers() {
//        Executors.newSingleThreadExecutor(r -> {
//            Thread t = new Thread(r, "pulse-tracker-fetch");
//            t.setDaemon(true);
//            return t;
//        }).execute(() -> {
//            int start = this.activeBackend.get();
//            for (int i = 0; i < BACKENDS.length; ++i) {
//                int idx = (start + i) % BACKENDS.length;
//                if (this.tryFetch(idx)) {
//                    this.activeBackend.set(idx);
//                    return;
//                }
//                LookStarClient.LOGGER.warn("[Pulse] Backend {} failed, trying next...", (Object)idx);
//            }
//            LookStarClient.LOGGER.error("[Pulse] All backends failed");
//        });
//    }
//
//    private boolean tryFetch(int idx) {
//        try {
//            String url = BACKENDS[idx][0] + "/rest/v1/pulse_users?select=username";
//            String key = BACKENDS[idx][1];
//            HttpURLConnection conn = (HttpURLConnection)new URL(url).openConnection();
//            conn.setRequestMethod("GET");
//            conn.setRequestProperty("apikey", key);
//            conn.setRequestProperty("Authorization", "Bearer " + key);
//            conn.setConnectTimeout(5000);
//            conn.setReadTimeout(5000);
//            int code = conn.getResponseCode();
//            if (code == 200) {
//                String line;
//                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
//                StringBuilder sb = new StringBuilder();
//                while ((line = br.readLine()) != null) {
//                    sb.append(line);
//                }
//                br.close();
//                conn.disconnect();
//                Set<String> names = LookStarPlayerTracker.parseUsernames(sb.toString());
//                this.pulseUsers = names;
//                LookStarClient.LOGGER.info("[Pulse] Loaded {} pulse users from backend {}", (Object)names.size(), (Object)idx);
//                return true;
//            }
//            conn.disconnect();
//            return false;
//        }
//        catch (Exception e) {
//            LookStarClient.LOGGER.warn("[Pulse] Backend {} error: {}", (Object)idx, (Object)e.getMessage());
//            return false;
//        }
//    }
//
//    private void registerSelf(String name) {
//        LookStarClient.LOGGER.info("[Pulse] Registering self as: {}", (Object)name);
//        Executors.newSingleThreadExecutor(r -> {
//            Thread t = new Thread(r, "pulse-tracker-register");
//            t.setDaemon(true);
//            return t;
//        }).execute(() -> {
//            int start = this.activeBackend.get();
//            for (int i = 0; i < BACKENDS.length; ++i) {
//                int idx = (start + i) % BACKENDS.length;
//                if (!this.tryRegister(idx, name)) continue;
//                this.fetchUsers();
//                return;
//            }
//        });
//    }
//
//    private boolean tryRegister(int idx, String name) {
//        try {
//            String url = BACKENDS[idx][0] + "/rest/v1/pulse_users";
//            String key = BACKENDS[idx][1];
//            HttpURLConnection conn = (HttpURLConnection)new URL(url).openConnection();
//            conn.setRequestMethod("POST");
//            conn.setRequestProperty("apikey", key);
//            conn.setRequestProperty("Authorization", "Bearer " + key);
//            conn.setRequestProperty("Content-Type", "application/json");
//            conn.setRequestProperty("Prefer", "resolution=ignore-duplicates");
//            conn.setConnectTimeout(5000);
//            conn.setReadTimeout(5000);
//            conn.setDoOutput(true);
//            String body = "{\"username\":\"" + name.toLowerCase() + "\"}";
//            conn.getOutputStream().write(body.getBytes());
//            conn.getOutputStream().close();
//            int code = conn.getResponseCode();
//            conn.disconnect();
//            LookStarClient.LOGGER.info("[Pulse] Register HTTP {} on backend {}", (Object)code, (Object)idx);
//            return code == 200 || code == 201;
//        }
//        catch (Exception e) {
//            LookStarClient.LOGGER.warn("[Pulse] Register backend {} error: {}", (Object)idx, (Object)e.getMessage());
//            return false;
//        }
//    }
//
//    private static Set<String> parseUsernames(String json) {
//        HashSet<String> result = new HashSet<String>();
//        String[] parts = json.split("\"username\":");
//        for (int i = 1; i < parts.length; ++i) {
//            int end;
//            String part = parts[i].trim();
//            if (!part.startsWith("\"") || (end = part.indexOf("\"", 1)) <= 1) continue;
//            result.add(part.substring(1, end).toLowerCase());
//        }
//        return Collections.unmodifiableSet(result);
//    }
//
//    public boolean has(String playerName) {
//        if (playerName == null || playerName.isBlank()) {
//            return false;
//        }
//        return this.pulseUsers.contains(playerName.toLowerCase());
//    }
//}
