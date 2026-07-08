//package dev.lookstar.client.module.impl.hud;
//
//import com.google.gson.*;
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.game.ClientTickEvent;
//import dev.lookstar.client.event.payload.render.HudRenderEvent;
//import dev.lookstar.client.hud.core.HudElement;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.render.GuiRenderer;
//import dev.lookstar.client.render.font.MsdfTextRenderer;
//import dev.lookstar.client.util.animation.Animation;
//import dev.lookstar.client.util.animation.Easing;
//import net.minecraft.client.gui.GuiGraphics;
//
//import java.io.BufferedReader;
//import java.io.InputStreamReader;
//import java.net.HttpURLConnection;
//import java.net.URL;
//import java.util.*;
//import java.util.concurrent.ExecutorService;
//import java.util.concurrent.Executors;
//
//@ModuleMetadata(name = "FunTime Events", description = "HUD ивенты анархий", category = ModuleCategory.HUD)
//public class FunTimeEventsModule extends HudElement {
//
//    private final String token = "82e3fce25fb3d243dd2b86446f0ef097";
//
//    private final List<LookStarEvent> events = new ArrayList<>();
//    private final Map<String, Animation> anims = new HashMap<>();
//    private final ExecutorService pool = Executors.newSingleThreadExecutor();
//
//    private long lastFetch = 0;
//    private boolean fetching = false;
//
//    private static final long UPDATE_MS = 30000;
//    private static final String[] SERVERS = buildServers();
//
//    public FunTimeEventsModule() {
//        super(100, 100, 340, 200);
//    }
//
//    private static String[] buildServers() {
//        List<String> list = new ArrayList<>();
//        for (int i = 101; i <= 114; i++) list.add("anarchy" + i);
//        for (int i = 201; i <= 236; i++) list.add("anarchy" + i);
//        for (int i = 301; i <= 323; i++) list.add("anarchy" + i);
//        for (int i = 501; i <= 514; i++) list.add("anarchy" + i);
//        for (int i = 901; i <= 904; i++) list.add("anarchy" + i);
//        return list.toArray(new String[0]);
//    }
//
//    // ---------------- EVENT ----------------
//
//    private static class LookStarEvent {
//        String server;
//        String id;
//        String phase;
//        String loot;
//
//        int baseTime;      // значение с API
//        long syncTime;     // когда получили
//
//        LookStarEvent(String server, String id, String phase, String loot, int baseTime) {
//            this.server = server;
//            this.id = id;
//            this.phase = phase;
//            this.loot = loot;
//            this.baseTime = baseTime;
//            this.syncTime = System.currentTimeMillis();
//        }
//
//        int getTimeLeft() {
//            if (baseTime < 0) return -1;
//
//            long passed = (System.currentTimeMillis() - syncTime) / 1000;
//            return Math.max(0, baseTime - (int) passed);
//        }
//    }
//
//    // ---------------- SAFE ----------------
//
//    private String str(JsonObject o, String k) {
//        if (o == null || !o.has(k) || o.get(k).isJsonNull()) return "";
//        return o.get(k).getAsString();
//    }
//
//    private int i(JsonObject o, String k) {
//        if (o == null || !o.has(k) || o.get(k).isJsonNull()) return -1;
//        try { return o.get(k).getAsInt(); } catch (Exception e) { return -1; }
//    }
//
//    // ---------------- FETCH ----------------
//
//    @SubscribeEvent
//    public void onTick(ClientTickEvent e) {
//        if (mc.player == null) return;
//
//        if (System.currentTimeMillis() - lastFetch > UPDATE_MS && !fetching) {
//            fetch();
//        }
//    }
//
//    private void fetch() {
//        fetching = true;
//
//        pool.submit(() -> {
//            try {
//                List<LookStarEvent> newEvents = new ArrayList<>();
//
//                for (String server : SERVERS) {
//                    try {
//                        String urlStr =
//                                "https://api.funtime.su/method/events-info?event-type=all&server-type=" + server;
//
//                        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
//                        conn.setRequestMethod("GET");
//                        conn.setRequestProperty("Authorization-Token", token);
//                        conn.setConnectTimeout(4000);
//                        conn.setReadTimeout(4000);
//
//                        if (conn.getResponseCode() != 200) continue;
//
//                        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
//                        StringBuilder sb = new StringBuilder();
//                        String line;
//                        while ((line = br.readLine()) != null) sb.append(line);
//                        br.close();
//
//                        JsonObject root = JsonParser.parseString(sb.toString()).getAsJsonObject();
//                        JsonArray response = root.getAsJsonArray("response");
//                        if (response == null) continue;
//
//                        for (JsonElement el : response) {
//                            JsonObject obj = el.getAsJsonObject();
//
//                            String srv = str(obj, "server");
//                            JsonArray arr = obj.getAsJsonArray("events");
//                            if (arr == null) continue;
//
//                            for (JsonElement e1 : arr) {
//                                JsonObject ev = e1.getAsJsonObject();
//
//                                String id = str(ev, "id");
//                                String phase = str(ev, "phase");
//                                String loot = str(ev, "loot");
//                                int time = i(ev, "time-seconds-left");
//
//                                if ("CLOSED".equalsIgnoreCase(phase)) continue;
//
//                                newEvents.add(new LookStarEvent(srv, id, phase, loot, time));
//                            }
//                        }
//
//                    } catch (Exception ignored) {}
//                }
//
//                synchronized (events) {
//                    events.clear();
//                    events.addAll(newEvents);
//                }
//
//                lastFetch = System.currentTimeMillis();
//
//            } finally {
//                fetching = false;
//            }
//        });
//    }
//
//    // ---------------- RENDER ----------------
//
//    @SubscribeEvent
//    public void onRender(HudRenderEvent e) {
//        if (mc.player == null) return;
//
//        GuiGraphics g = e.getContext();
//        updateDrag(g);
//
//        float x = drag.getX();
//        float y = drag.getY();
//
//        int width = 340;
//        int headerH = 22;
//
//        int bg = 0xAA101010;
//        int text = 0xFFFFFFFF;
//
//        int rows = (int) Math.ceil(events.size() / 2f);
//
//        GuiRenderer.drawRoundedRect(g, x, y, width, headerH + rows * 14, 6, bg, false);
//
//        MsdfTextRenderer.text(g, MsdfTextRenderer.BOLD, "FunTime Events", x + 8, y + 7, 7, text, false);
//
//        for (int i = 0; i < events.size(); i++) {
//
//            LookStarEvent ev = events.get(i);
//
//            Animation anim = anims.computeIfAbsent(ev.server + ev.id,
//                    k -> new Animation(200, Easing.CUBIC_IN_OUT));
//            anim.start();
//
//            float itemX = x + 6 + (i % 2) * (width / 2f);
//            float itemY = y + headerH + (i / 2) * 14;
//
//            int t = ev.getTimeLeft();
//
//            String status;
//            if ("STARTING".equalsIgnoreCase(ev.phase)) {
//                status = "старт через " + (t >= 0 ? t + "с" : "скоро");
//            } else if ("RUNNING".equalsIgnoreCase(ev.phase)) {
//                status = " идёт | " + (t >= 0 ? t + "с" : "скоро");
//            } else {
//                status = ev.phase;
//            }
//
//            String loot = ev.loot.isEmpty() ? "" : " | лут: " + ev.loot;
//
//            String line =
//                    ev.server.replace("anarchy", "an") +
//                            " > " + ev.id +
//                            " [ " + status + " ]" +
//                            loot;
//
//            MsdfTextRenderer.text(g, MsdfTextRenderer.REGULAR, line, itemX, itemY, 6, text, false);
//        }
//
//        drag.setWidth(width);
//        drag.setHeight(headerH + rows * 14);
//    }
//}