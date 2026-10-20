package dev.lookstar.client.util.server.funtime;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.util.lang.TranslationManager;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Автор exrateen
 * Дата создания: 28.08.2026, в 0:30
 */
public final class FunTimeApi {

    private static final String TOKEN = "a771704.178c2e44154104e92bb8b8ea2e356754";
    private static final String BASE  = "https://api.funtime.su/method/";
    private static final long REFRESH_MS = 60_000L;
    private static final int SERVER_BATCH = 30;

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());

    private static volatile String[][] upcoming = new String[0][];
    private static volatile String[][] current  = new String[0][];
    private static volatile String[][] mines    = new String[0][];

    private static volatile long lastFetch = 0L;
    private static volatile boolean fetching = false;

    private static final long STARTED_HOLD_MS = 5L * 60_000L;
    private static final Map<String, Long> startedAt = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<String, String[]> startedRows = new java.util.concurrent.ConcurrentHashMap<>();

    private FunTimeApi() {}

    public static void invalidate() {
        lastFetch = 0L;
    }

    public static void poll() {
        trackStarted();
        long now = System.currentTimeMillis();
        if (fetching || now - lastFetch < REFRESH_MS) return;
        fetching = true;
        lastFetch = now;
        CompletableFuture.runAsync(FunTimeApi::fetchAll);
    }

    public static String[][] rows(int tab) {
        String[][] r = switch (tab) {
            case 1 -> upcoming;
            case 2 -> mines;
            default -> currentWithStarted();
        };
        return (r != null && r.length > 0) ? r : null;
    }

    private static void trackStarted() {
        long now = System.currentTimeMillis();
        String[][] up = upcoming;
        if (up != null) {
            for (String[] r : up) {
                String anchor = r.length > 4 ? r[4] : null;
                if (anchor == null || anchor.isEmpty() || anchor.charAt(0) != 'C') continue;
                if (anchorSeconds(r) > 0L) continue;
                if (startedAt.putIfAbsent(rowKey(r), now) == null) {
                    startedRows.put(rowKey(r), r);
                }
            }
        }
        startedAt.entrySet().removeIf(e -> {
            if (now - e.getValue() > STARTED_HOLD_MS) {
                startedRows.remove(e.getKey());
                return true;
            }
            return false;
        });
    }

    private static String[][] currentWithStarted() {
        String[][] cur = current;
        if (startedRows.isEmpty()) return cur;
        List<String[]> out = new ArrayList<>();
        Set<String> have = new LinkedHashSet<>();
        if (cur != null) {
            for (String[] r : cur) {
                out.add(r);
                have.add(rowKey(r));
            }
        }
        for (String[] r : startedRows.values()) {
            if (!have.add(rowKey(r))) continue;
            out.add(new String[]{r[0], r[1], TranslationManager.translatePresent("lookstar.ft.phase.looting", "Лутается"),
                    r.length > 3 ? r[3] : null, null});
        }
        return filterSort(out);
    }

    private static String rowKey(String[] r) {
        return (r.length > 3 ? r[3] : "") + " " + (r.length > 1 ? r[1] : "");
    }

    public static String[] liveServerEvent(int an) {
        return findServer(current, an);
    }

    public static String[] nextServerEvent(int an) {
        return findServer(upcoming, an);
    }

    private static String[] findServer(String[][] arr, int an) {
        if (arr == null || an < 0) return null;
        String[] best = null;
        long bestSec = Long.MAX_VALUE;
        for (String[] r : arr) {
            if (anarchyNum(r) != an) continue;
            if (r.length < 2 || "Игрок".equals(r[1])) continue;
            long sec = anchorSeconds(r);
            if (sec <= 0) continue;
            if (sec < bestSec) { bestSec = sec; best = r; }
        }
        return best;
    }

    public static long anchorSeconds(String[] row) {
        String anchor = row != null && row.length > 4 ? row[4] : null;
        if (anchor == null || anchor.length() < 2) return 0L;
        try {
            long epoch = Long.parseLong(anchor.substring(2));
            long d = anchor.charAt(0) == 'C' ? epoch - System.currentTimeMillis()
                    : System.currentTimeMillis() - epoch;
            return Math.max(0L, d / 1000L);
        } catch (RuntimeException e) {
            return 0L;
        }
    }

    private static void fetchAll() {
        try {
            JsonElement mn = get(BASE + "mines-info?server-types=all");
            if (mn != null) parseMines(mn);

            JsonElement srvEl = get(BASE + "servers-info");
            Set<String> servers = new LinkedHashSet<>();
            if (srvEl != null && srvEl.isJsonObject() && srvEl.getAsJsonObject().has("response")) {
                for (JsonElement e : srvEl.getAsJsonObject().getAsJsonArray("response")) servers.add(e.getAsString());
            }
            if (!servers.isEmpty()) parseEvents(new ArrayList<>(servers));
        } catch (Throwable t) {
            LookStarClient.LOGGER.warn("FunTime fetch failed: {}", t.toString());
        } finally {
            fetching = false;
        }
    }

    @SuppressWarnings("UastIncorrectHttpHeaderInspection")
    private static JsonElement get(String url) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(12))
                    .header("Authorization-Token", TOKEN)
                    .header("User-Agent", "LookStar/2.0")
                    .GET().build();
            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            String body = resp.body();
            JsonElement root = JsonParser.parseString(body);
            if (root.isJsonObject()) {
                JsonObject o = root.getAsJsonObject();
                if (o.has("error-message") || o.has("errorMessage")
                        || (o.has("success") && !o.get("success").getAsBoolean())) {
                    LookStarClient.LOGGER.warn("FunTime {} error: {}", url, abbreviate(body));
                    return null;
                }
            }
            return root;
        } catch (Throwable t) {
            LookStarClient.LOGGER.warn("FunTime request error ({}): {}", url, t.toString());
            return null;
        }
    }

    private static void parseEvents(List<String> servers) {
        Map<String, String[]> upMap = new LinkedHashMap<>();
        Map<String, Long> upSec = new HashMap<>();
        Set<String> curSeen = new LinkedHashSet<>();
        List<String[]> cur = new ArrayList<>();

        for (int i = 0; i < servers.size(); i += SERVER_BATCH) {
            String csv = String.join(",", servers.subList(i, Math.min(servers.size(), i + SERVER_BATCH)));
            JsonElement el = get(BASE + "events-info?event-type=all&server-type=" + enc(csv));
            if (el == null || !el.isJsonObject() || !el.getAsJsonObject().has("response")) continue;
            for (JsonElement se : el.getAsJsonObject().getAsJsonArray("response")) {
                if (!se.isJsonObject()) continue;
                JsonObject so = se.getAsJsonObject();
                String sid = str(so, "server");
                String server = serverRu(sid);
                if (!so.has("events") || !so.get("events").isJsonArray()) continue;
                for (JsonElement ee : so.getAsJsonArray("events")) {
                    if (!ee.isJsonObject()) continue;
                    JsonObject e = ee.getAsJsonObject();
                    if (isExcluded(e)) continue;
                    long left = lng(e, "time-seconds-left");
                    boolean live = left <= 0 || isLive(str(e, "phase"));
                    String name = eventName(e);
                    String label = server;
                    if (str(e, "id") == null) {
                        name = server;
                        label = "";
                    }
                    String key = sid + " " + name;
                    if (live) {
                        if (curSeen.add(key)) {
                            if (left > 0) {
                                long target = System.currentTimeMillis() + left * 1000L;
                                cur.add(new String[]{label, name, fmtCountdown(left), sid, "C:" + target});
                            } else {
                                cur.add(new String[]{label, name, phaseName(str(e, "phase")), sid, null});
                            }
                        }
                    } else {
                        Long prev = upSec.get(key);
                        if (prev == null || left < prev) {
                            upSec.put(key, left);
                            long target = System.currentTimeMillis() + left * 1000L;
                            upMap.put(key, new String[]{label, name,
                                    HHMM.format(Instant.now().plusSeconds(left)), sid, "C:" + target});
                        }
                    }
                }
            }
        }
        upcoming = filterSortByTime(new ArrayList<>(upMap.values()));
        current  = filterSort(cur);
    }

    private static String[][] filterSort(List<String[]> rows) {
        List<String[]> out = dropSmallAnarchies(rows);
        out.sort((a, b) -> {
            int na = anarchyNum(a), nb = anarchyNum(b);
            if (na < 0) na = Integer.MAX_VALUE;
            if (nb < 0) nb = Integer.MAX_VALUE;
            return Integer.compare(na, nb);
        });
        return out.toArray(new String[0][]);
    }

    private static String[][] filterSortByTime(List<String[]> rows) {
        List<String[]> out = dropSmallAnarchies(rows);
        out.sort(Comparator.comparingLong(FunTimeApi::anchorSeconds));
        return out.toArray(new String[0][]);
    }

    private static List<String[]> dropSmallAnarchies(List<String[]> rows) {
        List<String[]> out = new ArrayList<>(rows);
        out.removeIf(r -> { int n = anarchyNum(r); return n >= 0 && n < 100; });
        return out;
    }

    private static int anarchyNum(String[] row) {
        String sid = row != null && row.length > 3 ? row[3] : null;
        if (sid == null) return -1;
        StringBuilder d = new StringBuilder();
        for (int i = 0; i < sid.length(); i++) {
            char c = sid.charAt(i);
            if (Character.isDigit(c)) d.append(c);
        }
        if (d.isEmpty()) return -1;
        try { return Integer.parseInt(d.toString()); } catch (NumberFormatException e) { return -1; }
    }

    private static boolean isExcluded(JsonObject e) {
        if ("user".equalsIgnoreCase(str(e, "event-type"))) return true;
        String id = str(e, "id");
        return "airdrop".equalsIgnoreCase(id) || "myst_beacon".equalsIgnoreCase(id);
    }

    private static String phaseName(String phase) {
        if (phase == null) return translatePhase("Неизвестно", "lookstar.ft.phase.unknown");
        return switch (phase.toUpperCase()) {
            case "LOOTING" -> translatePhase("Лутается", "lookstar.ft.phase.looting");
            case "RUNNING" -> translatePhase("Идёт", "lookstar.ft.phase.running");
            case "OPENED" -> translatePhase("Открыт", "lookstar.ft.phase.opened");
            default -> translatePhase("Неизвестно", "lookstar.ft.phase.unknown");
        };
    }

    private static String translatePhase(String ruFallback, String key) {
        return TranslationManager.translatePresent(key, ruFallback);
    }

    private static boolean isLive(String phase) {
        if (phase == null) return false;
        return phase.equalsIgnoreCase("LOOTING") || phase.equalsIgnoreCase("RUNNING") || phase.equalsIgnoreCase("OPENED");
    }

    private static String eventName(JsonObject e) {
        String id = str(e, "id");
        String eventName = switch (id == null ? "" : id) {
            case "airdrop"     -> TranslationManager.translatePresent("lookstar.ft.event.airdrop", "Аирдроп");
            case "meteor_rain" -> TranslationManager.translatePresent("lookstar.ft.event.meteor_rain", "Метеоритный дождь");
            case "myst_beacon" -> TranslationManager.translatePresent("lookstar.ft.event.myst_beacon", "Мистический маяк");
            case "beacon"      -> TranslationManager.translatePresent("lookstar.ft.event.beacon", "Маяк");
            case "vulkan"      -> TranslationManager.translatePresent("lookstar.ft.event.vulkan", "Вулкан");
            case "geyser"      -> TranslationManager.translatePresent("lookstar.ft.event.geyser", "Гейзер");
            case "deathchest"  -> TranslationManager.translatePresent("lookstar.ft.event.deathchest", "Сундук смерти");
            case "hellm"       -> TranslationManager.translatePresent("lookstar.ft.event.hellm", "Адская шахта");
            // «Игрок» оставлен без перевода: литерал участвует в сравнении (findServer).
            default -> "user".equalsIgnoreCase(str(e, "event-type")) ? "Игрок"
                    : TranslationManager.translatePresent("lookstar.ft.event.default", "Событие");
        };
        String loot = str(e, "loot");
        if (loot != null && !loot.isBlank() && !loot.equalsIgnoreCase("null")) eventName += " - " + loot;
        return eventName;
    }

    private static void parseMines(JsonElement el) {
        if (el == null || !el.isJsonObject() || !el.getAsJsonObject().has("servers")) return;
        JsonObject servers = el.getAsJsonObject().getAsJsonObject("servers");
        Map<String, String[]> map = new LinkedHashMap<>();
        Map<String, Long> sec = new HashMap<>();
        for (var entry : servers.entrySet()) {
            if (!entry.getValue().isJsonArray()) continue;
            for (JsonElement me : entry.getValue().getAsJsonArray()) {
                if (!me.isJsonObject()) continue;
                JsonObject m = me.getAsJsonObject();
                String server = str(m, "server-ru-name");
                if (server == null) server = serverRu(entry.getKey());
                long left = lng(m, "reset-seconds-left");
                String mineName = str(m, "mine-name");
                String key = entry.getKey() + " " + (mineName == null ? "" : mineName);
                Long prev = sec.get(key);
                if (prev == null || left < prev) {
                    sec.put(key, left);
                    long target = System.currentTimeMillis() + left * 1000L;
                    map.put(key, new String[]{server, formatMineName(str(m, "mine-rarity"), str(m, "next-mine-rarity")),
                            fmtCountdown(left), entry.getKey(), "C:" + target});
                }
            }
        }
        mines = filterSort(new ArrayList<>(map.values()));
    }

    private static String formatMineName(String rarity, String nextRarity) {
        String r = switch (rarity == null ? "" : rarity.toLowerCase()) {
            case "mythical"  -> TranslationManager.translatePresent("lookstar.ft.mine.mythical", "Мифическая");
            case "legendary" -> TranslationManager.translatePresent("lookstar.ft.mine.legendary", "Легендарная");
            default -> TranslationManager.translatePresent("lookstar.ft.mine.common", "Обычная");
        };
        String nr = switch (nextRarity == null ? "" : nextRarity.toLowerCase()) {
            case "mythical"  -> TranslationManager.translatePresent("lookstar.ft.mine.mythical", "Мифическая");
            case "legendary" -> TranslationManager.translatePresent("lookstar.ft.mine.legendary", "Легендарная");
            default -> "";
        };
        if (nr.isEmpty()) return TranslationManager.format("lookstar.ft.mine.name", r);
        return TranslationManager.format("lookstar.ft.mine.name_next", r, nr);
    }

    private static String serverRu(String id) {
        if (id == null) return "FunTime";
        if (id.startsWith("anarchy")) {
            return "Анархия-" + id.substring("anarchy".length());
        }
        return id;
    }

    private static String fmtCountdown(long seconds) {
        if (seconds < 0) seconds = 0;
        long m = seconds / 60, s = seconds % 60;
        return m + ":" + (s < 10 ? "0" + s : Long.toString(s));
    }

    private static String str(JsonObject o, String k) {
        if (o.has(k) && o.get(k).isJsonPrimitive()) {
            String v = o.get(k).getAsString();
            return (v == null || v.isBlank()) ? null : v;
        }
        return null;
    }

    private static long lng(JsonObject o, String k) {
        try { return (o.has(k) && o.get(k).isJsonPrimitive()) ? o.get(k).getAsLong() : 0L; }
        catch (RuntimeException e) { return 0L; }
    }

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    private static String abbreviate(String s) {
        if (s == null) return "null";
        s = s.replaceAll("\\s+", " ").trim();
        return s.length() > 500 ? s.substring(0, 500) + "…" : s;
    }
}