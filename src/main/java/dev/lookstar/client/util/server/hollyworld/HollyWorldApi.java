package dev.lookstar.client.util.server.hollyworld;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.util.lang.TranslationManager;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Автор exrateen
 * Дата создания: 28.08.2026
 */
public final class HollyWorldApi {

    private static final String BASE = "https://api.holyworld.me/v1/";
    private static final long REFRESH_MS = 40_000L;

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    private static volatile String[][] current = new String[0][];
    private static volatile long lastFetch = 0L;
    private static volatile boolean fetching = false;

    private static final Map<String, String> serverNames = new HashMap<>();

    private HollyWorldApi() {}

    public static void poll() {
        long now = System.currentTimeMillis();
        if (fetching || now - lastFetch < REFRESH_MS) return;
        fetching = true;
        lastFetch = now;
        CompletableFuture.runAsync(HollyWorldApi::fetchAll);
    }

    public static String[][] rows() {
        return (current != null && current.length > 0) ? current : null;
    }

    private static void fetchAll() {
        try {
            JsonElement srvEl = get(BASE + "servers");
            if (srvEl != null && srvEl.isJsonObject()) {
                serverNames.clear();
                JsonObject obj = srvEl.getAsJsonObject();
                for (var entry : obj.entrySet()) {
                    if (entry.getValue().isJsonPrimitive()) {
                        serverNames.put(entry.getKey(), entry.getValue().getAsString());
                    }
                }
            }

            JsonElement evEl = get(BASE + "events");
            if (evEl != null && evEl.isJsonObject()) {
                parseEvents(evEl.getAsJsonObject());
            }
        } catch (Throwable t) {
            LookStarClient.LOGGER.warn("HolyWorld fetch failed: {}", t.toString());
        } finally {
            fetching = false;
        }
    }

    private static JsonElement get(String url) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(12))
                    .header("User-Agent", "LookStar/2.0")
                    .GET().build();
            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            String body = resp.body();
            return JsonParser.parseString(body);
        } catch (Throwable t) {
            LookStarClient.LOGGER.warn("HolyWorld request error ({}): {}", url, t.toString());
            return null;
        }
    }

    private static void parseEvents(JsonObject root) {
        List<String[]> rows = new ArrayList<>();

        for (var entry : root.entrySet()) {
            String sid = entry.getKey();
            String serverRu = serverNames.getOrDefault(sid, sid);

            if (!entry.getValue().isJsonArray()) continue;

            for (JsonElement el : entry.getValue().getAsJsonArray()) {
                if (!el.isJsonObject()) continue;
                JsonObject ev = el.getAsJsonObject();

                String eventName = TranslationManager.translatePresent("lookstar.hw.event.default", "Событие");
                if (ev.has("metadata") && ev.get("metadata").isJsonObject()) {
                    JsonObject meta = ev.getAsJsonObject("metadata");
                    if (meta.has("displayName") && meta.get("displayName").isJsonPrimitive()) {
                        eventName = meta.get("displayName").getAsString();
                    }
                } else if (ev.has("id") && ev.get("id").isJsonPrimitive()) {
                    eventName = ev.get("id").getAsString();
                }

                String instanceId = ev.has("instanceId") ? ev.get("instanceId").getAsString() : null;
                rows.add(new String[]{serverRu, eventName,
                        TranslationManager.translatePresent("lookstar.hw.phase.running", "Идёт"), sid, instanceId});
            }
        }

        rows.sort((a, b) -> {
            int na = anarchyNum(a[3]), nb = anarchyNum(b[3]);
            if (na < 0) na = Integer.MAX_VALUE;
            if (nb < 0) nb = Integer.MAX_VALUE;
            return Integer.compare(na, nb);
        });

        current = rows.toArray(new String[0][]);
    }

    private static int anarchyNum(String sid) {
        if (sid == null) return -1;
        StringBuilder d = new StringBuilder();
        for (int i = 0; i < sid.length(); i++) {
            char c = sid.charAt(i);
            if (Character.isDigit(c)) d.append(c);
        }
        if (d.isEmpty()) return -1;
        try {
            return Integer.parseInt(d.toString());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}