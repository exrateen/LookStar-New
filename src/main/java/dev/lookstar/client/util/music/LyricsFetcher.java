package dev.lookstar.client.util.music;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.lookstar.client.LookStarClient;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Автор exrateen
 * Дата создания: 30.09.2026, в 17:45
 */
public class LyricsFetcher {
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(4))
            .build();

    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36";
    private static final String LRCLIB_USER_AGENT = "LookStar/2.0 (Minecraft client, lyrics display)";
    private static final long DURATION_TOLERANCE_SECONDS = 7L;
    private static final Pattern LRC_TIME = Pattern.compile("\\[(\\d+):(\\d{1,2})(?:[.:](\\d{1,3}))?\\]");

    private static final long TOTAL_BUDGET_MS = 15_000L;
    private static final long REQUEST_TIMEOUT_S = 5L;
    private static final long HOST_COOLDOWN_MS = 15_000L;

    private static final String GENIUS_TOKEN = "batnaM4ixvdL448SIofj6I6aqLsRZ2RuLowRA8tXoWYUAse55DoAX7Xf7MT0vjy5";

    private static final Map<String, Optional<Lyrics>> CACHE = new ConcurrentHashMap<>();
    private static volatile long lrclibDeadUntil = 0L;

    public record Lyrics(String plain, long[] timesMs, String[] lines) {
        public boolean synced() {
            return this.timesMs != null && this.lines != null && this.timesMs.length > 0;
        }
    }

    private record TimedLine(long timeMs, String text) {
    }

    private static boolean lrclibDown() {
        return System.currentTimeMillis() < lrclibDeadUntil;
    }

    private static void markLrclibDown() {
        lrclibDeadUntil = System.currentTimeMillis() + HOST_COOLDOWN_MS;
    }

    private static boolean alive(long deadline) {
        return !Thread.currentThread().isInterrupted() && System.currentTimeMillis() < deadline;
    }

    public static Lyrics fetch(String rawArtist, String rawTitle, long durationSeconds) {
        String artist = rawArtist == null ? "" : rawArtist.trim();
        String title = rawTitle == null ? "" : rawTitle.trim();
        if (title.isEmpty()) {
            return null;
        }
        if (artist.isEmpty()) {
            String[] split = title.split("\\s+[-—–]\\s+", 2);
            if (split.length == 2 && !split[0].isBlank() && !split[1].isBlank()) {
                artist = split[0].trim();
                title = split[1].trim();
            }
        }

        String cacheKey = (artist + "\u0000" + title + "\u0000" + durationSeconds).toLowerCase();
        Optional<Lyrics> cached = CACHE.get(cacheKey);
        if (cached != null) {
            return cached.orElse(null);
        }

        long deadline = System.currentTimeMillis() + TOTAL_BUDGET_MS;
        String cleanArtist = artist.isEmpty() ? "" : normalizeArtist(artist);
        String cleanTitle = normalizeTitle(title);

        Lyrics lyrics = null;

        if (!artist.isEmpty()) {
            lyrics = fetchFromLrclibGet(artist, title, durationSeconds);
            if (lyrics == null && alive(deadline)
                    && (!artist.equals(cleanArtist) || !title.equals(cleanTitle))) {
                lyrics = fetchFromLrclibGet(cleanArtist, cleanTitle, durationSeconds);
            }
        }
        if (lyrics == null && alive(deadline)) {
            lyrics = fetchFromLrclibSearch(cleanArtist, cleanTitle, durationSeconds);
        }
        if ((lyrics == null || !lyrics.synced()) && alive(deadline)) {
            Lyrics netease = fetchFromNetease(cleanArtist, cleanTitle, durationSeconds);
            if (netease != null && (lyrics == null || netease.synced())) {
                lyrics = netease;
            }
        }
        if (lyrics == null && alive(deadline)) {
            String genius = fetchFromGenius(cleanArtist, cleanTitle);
            if (genius != null) {
                lyrics = new Lyrics(genius, null, null);
            }
        }

        // кэшируем только успех, чтобы после сетевой ошибки можно было повторить
        if (lyrics != null) {
            CACHE.put(cacheKey, Optional.of(lyrics));
        }
        return lyrics;
    }

    static String normalizeArtist(String artist) {
        String result = artist.split("[,;]|\\s+(?i:feat\\.?|ft\\.?)\\s+")[0].trim();
        return result.isBlank() ? artist.trim() : result;
    }

    static String normalizeTitle(String title) {
        String result = title
                .replaceAll("(?i)\\s*[(\\[][^)\\]]*(feat\\.?|ft\\.?|remaster|remix|version|edit|live|prod\\.?|bonus)[^)\\]]*[)\\]]", " ")
                .replaceAll("(?i)\\s+(feat\\.?|ft\\.?)\\s+.*$", " ")
                .replaceAll("(?i)\\s*-\\s*(remaster(ed)?|single version|radio edit|bonus track|live|remix)\\b.*$", " ")
                .replaceAll("\\s{2,}", " ")
                .trim();
        return result.isBlank() ? title.trim() : result;
    }

    // =========================================================
    // LRCLIB
    // =========================================================

    private static String lrclibRequest(String url, String tag) {
        if (lrclibDown()) {
            return null;
        }
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", LRCLIB_USER_AGENT)
                    .timeout(Duration.ofSeconds(REQUEST_TIMEOUT_S))
                    .GET()
                    .build();
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return null; // 404 = трека нет, хост живой
            }
            return response.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            markLrclibDown();
            LookStarClient.LOGGER.warn("lrclib недоступен ({}): {}", tag, e.toString());
            return null;
        }
    }

    private static Lyrics fetchFromLrclibGet(String artist, String title, long durationSeconds) {
        StringBuilder url = new StringBuilder("https://lrclib.net/api/get?artist_name=")
                .append(URLEncoder.encode(artist, StandardCharsets.UTF_8))
                .append("&track_name=")
                .append(URLEncoder.encode(title, StandardCharsets.UTF_8));
        if (durationSeconds > 0L) {
            url.append("&duration=").append(durationSeconds);
        }
        String body = lrclibRequest(url.toString(), "get");
        if (body == null) {
            return null;
        }
        try {
            return extractLrclibLyrics(JsonParser.parseString(body).getAsJsonObject());
        } catch (Exception e) {
            return null;
        }
    }

    private static Lyrics fetchFromLrclibSearch(String artist, String title, long durationSeconds) {
        String url = artist.isBlank()
                ? "https://lrclib.net/api/search?q=" + URLEncoder.encode(title, StandardCharsets.UTF_8)
                : "https://lrclib.net/api/search?artist_name="
                + URLEncoder.encode(artist, StandardCharsets.UTF_8)
                + "&track_name=" + URLEncoder.encode(title, StandardCharsets.UTF_8);
        String body = lrclibRequest(url, "search");
        if (body == null) {
            return null;
        }
        try {
            JsonArray results = JsonParser.parseString(body).getAsJsonArray();
            Lyrics fallback = null;
            for (JsonElement element : results) {
                if (!element.isJsonObject()) continue;
                JsonObject result = element.getAsJsonObject();
                Lyrics lyrics = extractLrclibLyrics(result);
                if (lyrics == null) continue;
                if (durationSeconds <= 0L) {
                    return lyrics;
                }
                long resultDuration = result.has("duration") && !result.get("duration").isJsonNull()
                        ? Math.round(result.get("duration").getAsDouble())
                        : -1L;
                if (resultDuration > 0L
                        && Math.abs(resultDuration - durationSeconds) <= DURATION_TOLERANCE_SECONDS) {
                    return lyrics;
                }
                if (fallback == null) {
                    fallback = lyrics;
                }
            }
            return fallback;
        } catch (Exception e) {
            return null;
        }
    }

    private static Lyrics extractLrclibLyrics(JsonObject json) {
        if (json.has("instrumental") && !json.get("instrumental").isJsonNull() && json.get("instrumental").getAsBoolean()) {
            return null;
        }
        String plain = null;
        if (json.has("plainLyrics") && !json.get("plainLyrics").isJsonNull()) {
            plain = json.get("plainLyrics").getAsString().trim();
        }
        if (json.has("syncedLyrics") && !json.get("syncedLyrics").isJsonNull()) {
            String synced = json.get("syncedLyrics").getAsString();
            if (!synced.isBlank()) {
                Lyrics parsed = parseSynced(synced, plain);
                if (parsed != null) {
                    return parsed;
                }
            }
        }
        return plain == null || plain.isEmpty() ? null : new Lyrics(plain, null, null);
    }

    // =========================================================
    // NETEASE
    // =========================================================

    private static Lyrics fetchFromNetease(String artist, String title, long durationSeconds) {
        try {
            String body = "s=" + URLEncoder.encode((artist + " " + title).trim(), StandardCharsets.UTF_8)
                    + "&type=1&limit=10&offset=0";
            HttpRequest search = HttpRequest.newBuilder()
                    .uri(URI.create("https://music.163.com/api/cloudsearch/pc"))
                    .header("User-Agent", USER_AGENT)
                    .header("Referer", "https://music.163.com/")
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .timeout(Duration.ofSeconds(REQUEST_TIMEOUT_S))
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = HTTP_CLIENT.send(search, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return null;
            }
            JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
            JsonObject result = root.has("result") && root.get("result").isJsonObject()
                    ? root.getAsJsonObject("result") : null;
            if (result == null || !result.has("songs") || !result.get("songs").isJsonArray()) {
                return null;
            }
            String titleLc = title.toLowerCase();
            long bestId = -1L;
            long bestDiff = Long.MAX_VALUE;
            long fallbackId = -1L;
            for (JsonElement element : result.getAsJsonArray("songs")) {
                if (!element.isJsonObject()) continue;
                JsonObject song = element.getAsJsonObject();
                if (!song.has("id")) continue;
                long id = song.get("id").getAsLong();
                String name = song.has("name") && !song.get("name").isJsonNull()
                        ? song.get("name").getAsString().toLowerCase() : "";
                if (fallbackId < 0L && !name.isEmpty()
                        && (name.contains(titleLc) || titleLc.contains(name))) {
                    fallbackId = id;
                }
                if (durationSeconds > 0L && song.has("dt") && !song.get("dt").isJsonNull()) {
                    long diff = Math.abs(song.get("dt").getAsLong() / 1000L - durationSeconds);
                    if (diff <= DURATION_TOLERANCE_SECONDS && diff < bestDiff) {
                        bestDiff = diff;
                        bestId = id;
                    }
                }
            }
            long id = bestId >= 0L ? bestId : fallbackId;
            if (id < 0L) {
                return null;
            }
            HttpRequest lyricReq = HttpRequest.newBuilder()
                    .uri(URI.create("https://music.163.com/api/song/lyric?id=" + id + "&lv=-1&kv=-1&tv=-1"))
                    .header("User-Agent", USER_AGENT)
                    .header("Referer", "https://music.163.com/")
                    .timeout(Duration.ofSeconds(REQUEST_TIMEOUT_S))
                    .GET()
                    .build();
            HttpResponse<String> lyricResp = HTTP_CLIENT.send(lyricReq, HttpResponse.BodyHandlers.ofString());
            if (lyricResp.statusCode() != 200) {
                return null;
            }
            JsonObject lyricRoot = JsonParser.parseString(lyricResp.body()).getAsJsonObject();
            JsonObject lrcObj = lyricRoot.has("lrc") && lyricRoot.get("lrc").isJsonObject()
                    ? lyricRoot.getAsJsonObject("lrc") : null;
            if (lrcObj == null || !lrcObj.has("lyric") || lrcObj.get("lyric").isJsonNull()) {
                return null;
            }
            String lrc = lrcObj.get("lyric").getAsString();
            if (lrc.isBlank()) {
                return null;
            }
            lrc = lrc.replaceAll("(?m)^.*(?:作词|作曲).*$", "");
            return parseSynced(lrc, null);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            LookStarClient.LOGGER.warn("NetEase недоступен: {}", e.toString());
            return null;
        }
    }

    // =========================================================
    // LRC PARSER
    // =========================================================

    static Lyrics parseSynced(String lrc, String plain) {
        ArrayList<TimedLine> entries = new ArrayList<>();
        for (String raw : lrc.split("\\r?\\n")) {
            Matcher matcher = LRC_TIME.matcher(raw);
            ArrayList<Long> lineTimes = new ArrayList<>();
            int textStart = 0;
            while (matcher.find()) {
                if (matcher.start() != textStart) break;
                textStart = matcher.end();
                long minutes = Long.parseLong(matcher.group(1));
                long seconds = Long.parseLong(matcher.group(2));
                long millis = 0L;
                String frac = matcher.group(3);
                if (frac != null) {
                    millis = Long.parseLong(frac);
                    if (frac.length() == 1) {
                        millis *= 100L;
                    } else if (frac.length() == 2) {
                        millis *= 10L;
                    }
                }
                lineTimes.add(minutes * 60000L + seconds * 1000L + millis);
            }
            if (lineTimes.isEmpty()) continue;
            String text = raw.substring(textStart).trim();
            for (long time : lineTimes) {
                entries.add(new TimedLine(time, text));
            }
        }
        if (entries.isEmpty()) {
            return null;
        }
        entries.sort(Comparator.comparingLong(TimedLine::timeMs));
        long[] times = new long[entries.size()];
        String[] lines = new String[entries.size()];
        for (int i = 0; i < entries.size(); ++i) {
            times[i] = entries.get(i).timeMs();
            lines[i] = entries.get(i).text();
        }
        if (plain == null || plain.isBlank()) {
            plain = String.join("\n", lines).trim();
        }
        return new Lyrics(plain, times, lines);
    }

    // =========================================================
    // GENIUS
    // =========================================================

    public static String fetchFromGenius(String artist, String title) {
        try {
            SongInfo info = searchSong(artist, title);
            if (info == null) {
                return null;
            }
            String lyrics = fetchLyricsFromApi(info.id);
            if (lyrics == null && info.url != null) {
                lyrics = fetchLyricsFromPage(info.url);
            }
            return stripGeniusHeader(lyrics);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            LookStarClient.LOGGER.warn("Genius недоступен: {}", e.toString());
        }
        return null;
    }

    private static String stripGeniusHeader(String lyrics) {
        if (lyrics == null) {
            return null;
        }
        String[] parts = lyrics.split("butors\\n\\n", 2);
        String clean = (parts.length > 1 ? parts[1] : lyrics).trim();
        return clean.isEmpty() ? null : clean;
    }

    private static SongInfo searchSong(String artist, String title) throws IOException, InterruptedException {
        String query = URLEncoder.encode((artist + " " + title).trim(), StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.genius.com/search?q=" + query))
                .header("Authorization", "Bearer " + GENIUS_TOKEN)
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(REQUEST_TIMEOUT_S))
                .GET()
                .build();
        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            return null;
        }
        JsonObject jsonResponse = JsonParser.parseString(response.body()).getAsJsonObject();
        JsonObject meta = jsonResponse.getAsJsonObject("meta");
        if (meta != null && meta.has("status") && meta.get("status").getAsInt() != 200) {
            return null;
        }
        JsonObject responseObj = jsonResponse.getAsJsonObject("response");
        if (responseObj != null && responseObj.has("hits")) {
            for (JsonElement hit : responseObj.getAsJsonArray("hits")) {
                JsonObject result = hit.getAsJsonObject().getAsJsonObject("result");
                if (result == null || !result.has("url") || !result.has("id")) continue;
                return new SongInfo(result.get("url").getAsString(), result.get("id").getAsInt());
            }
        }
        return null;
    }

    private static String fetchLyricsFromApi(int id) throws IOException, InterruptedException {
        JsonObject lyricsObj;
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.genius.com/songs/" + id + "?text_format=plain"))
                .header("Authorization", "Bearer " + GENIUS_TOKEN)
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(REQUEST_TIMEOUT_S))
                .GET()
                .build();
        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            return null;
        }
        JsonObject jsonResponse = JsonParser.parseString(response.body()).getAsJsonObject();
        JsonObject song = Optional.ofNullable(jsonResponse.getAsJsonObject("response"))
                .map(obj -> obj.getAsJsonObject("song")).orElse(null);
        if (song != null && song.has("lyrics") && (lyricsObj = song.getAsJsonObject("lyrics")).has("plain")) {
            return lyricsObj.get("plain").getAsString();
        }
        if (song != null && song.has("lyrics_body")) {
            return song.get("lyrics_body").getAsString();
        }
        return null;
    }

    private static String fetchLyricsFromPage(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("User-Agent", USER_AGENT)
                .header("Accept-Language", "en-US,en;q=0.9")
                .timeout(Duration.ofSeconds(REQUEST_TIMEOUT_S))
                .GET()
                .build();
        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        Pattern pattern = Pattern.compile("(<div[^>]*class=\"[^\"]*Lyrics__Container[^\"]*\"[^>]*>.*?</div>)", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(response.body());
        StringBuilder lyrics = new StringBuilder();
        while (matcher.find()) {
            String snippet = matcher.group(1).replaceAll("<br\\s*/?>", "\n").replaceAll("<.*?>", "").replace("&quot;", "\"").trim();
            if (snippet.isEmpty()) continue;
            lyrics.append(snippet).append("\n\n");
        }
        return lyrics.isEmpty() ? null : lyrics.toString().trim();
    }

    record SongInfo(String url, int id) {
    }
}