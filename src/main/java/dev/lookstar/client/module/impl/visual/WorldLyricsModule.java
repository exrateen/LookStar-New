package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.impl.visual.worldlyrics.LyricPalette;
import dev.lookstar.client.module.impl.visual.worldlyrics.LyricTimeline;
import dev.lookstar.client.module.impl.visual.worldlyrics.WorldLyricsLayout;
import dev.lookstar.client.module.impl.visual.worldlyrics.WorldLyricsWord;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.font.LyricTextEffect;
import dev.lookstar.client.render.font.MsdfFont;
import dev.lookstar.client.render.font.MsdfFontRegistry;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.color.ColorUtil;
import dev.lookstar.client.util.music.LyricsFetcher;
import dev.lookstar.client.util.music.MusicTracker;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

@ModuleMetadata(name = "WorldLyrics", description = "Показывает текст песни перед игроком в мире", category = ModuleCategory.VISUAL)
public class WorldLyricsModule extends ClientModule {

    private static final String[] FONTS = {"regular", "medium", "semibold", "bold", "biko"};
    private static final float POP_FROM = 0.75f;

    private static final float REFERENCE_DISTANCE = 7f;
    private static final float MIN_DISTANCE = 1.8f;
    private static final float WALL_MARGIN = 0.6f;
    private static final int MAX_GROUPS = 10;
    private static final int VISIBLE_CHUNKS = 2;
    private static final int MAX_CHUNK_WORDS = 2;
    private static final int MAX_CHUNK_CHARS = 12;
    private static final float CHUNK_LEAD = 0.05f;
    private static final float[][] SLOTS = {
            {0.3f, 0.34f}, {0.7f, 0.3f}, {0.4f, 0.62f}, {0.66f, 0.56f}, {0.26f, 0.5f}, {0.54f, 0.4f}
    };

    private final ModeSetting font = new ModeSetting("Шрифт", "semibold", FONTS);
    private final NumberSetting distance = new NumberSetting("Дистанция", 1.5, 7.0, 14.0);
    private final NumberSetting wordSize = new NumberSetting("Размер слов", 0.15, 0.5, 1.5);
    private final NumberSetting wordGap = new NumberSetting("Промежуток", 0.0, 0.12, 0.6);
    private final BooleanSetting roadside = new BooleanSetting("Вдоль дороги", true);
    private final NumberSetting scatter = new NumberSetting("Разброс", 0.0, 0.7, 1.0);

    private final ModeSetting paletteMode = new ModeSetting("Цвета слов", "Градиент", "Один", "Градиент", "Радуга", "Обложка");
    private final ColorSetting paletteStart = new ColorSetting("Цвет 1", new Color(120, 200, 255, 255));
    private final ColorSetting paletteEnd = new ColorSetting("Цвет 2", new Color(255, 120, 210, 255));
    private final BooleanSetting highlightWord = new BooleanSetting("Подсветка текущего слова", true);
    private final ColorSetting highlightColor = new ColorSetting("Цвет подсветки", new Color(255, 255, 255, 255));

    private final NumberSetting appear = new NumberSetting("Появление", 0.02, 0.12, 0.6);
    private final NumberSetting holdMs = new NumberSetting("Держать после строки", 0, 300, 3000);
    private final NumberSetting fadeOutMs = new NumberSetting("Затухание", 150, 700, 2500);
    private final BooleanSetting popIn = new BooleanSetting("Появление с увеличением", true);

    private final ModeSetting shaderMode = new ModeSetting("Рендер шрифтов", "Выкл", "Выкл", "Плавный", "Караоке", "Неон");
    private final NumberSetting shimmer = new NumberSetting("Блик", 0.0, 0.35, 1.5);
    private final NumberSetting glowPower = new NumberSetting("Сила свечения", 0.0, 0.55, 2.0);
    private final NumberSetting glowWidth = new NumberSetting("Радиус свечения", 0.25, 1.0, 4.0);
    private final ColorSetting accentColor = new ColorSetting("Цвет акцента", new Color(255, 210, 120, 255));
    private final ColorSetting glowColor = new ColorSetting("Цвет свечения", new Color(120, 200, 255, 255));
    private final NumberSetting dissolveMs = new NumberSetting("Растворение", 0, 500, 2000);

    private final List<Group> groups = new ArrayList<>();
    private final Matrix4f model = new Matrix4f();
    private final Matrix4f mvp = new Matrix4f();
    private final LyricTextEffect effect = new LyricTextEffect();

    private final Random random = new Random();
    private final List<Chunk> pending = new ArrayList<>();
    private String pendingLine = "";
    private boolean pendingSynced;
    private long lastRelease;
    private int lastSlot = -1;
    private int roadsideCounter;
    private Matrix4f worldView;

    private String track = "";
    private String currentKey = "";

    /** Текст, который мы видели в прошлом кадре (сырой, как отдал трекер). */
    private LyricsFetcher.Lyrics lastRawLyrics;
    /** Текст предыдущего трека, который трекер мог ещё не успеть заменить. */
    private LyricsFetcher.Lyrics staleLyrics;

    public WorldLyricsModule() {
        addSettings(font, distance, wordSize, wordGap, roadside, scatter,
                paletteMode, paletteStart, paletteEnd, highlightWord, highlightColor,
                appear, holdMs, fadeOutMs, popIn,
                shaderMode, shimmer, glowPower, glowWidth, accentColor, glowColor, dissolveMs);

        shimmer.setVisible(this::shaderOn);
        glowPower.setVisible(this::shaderOn);
        glowWidth.setVisible(this::shaderOn);
        accentColor.setVisible(this::shaderOn);
        glowColor.setVisible(this::shaderOn);
        dissolveMs.setVisible(() -> shaderMode.is("Плавный"));
    }

    private boolean shaderOn() {
        return shaderMode.is("Плавный") || shaderMode.is("Караоке") || shaderMode.is("Неон");
    }

    @Override
    public void onEnable() {
        super.onEnable();
        reset();
        lastRawLyrics = null;
        staleLyrics = null;
    }

    @Override
    public void onDisable() {
        super.onDisable();
        reset();
        lastRawLyrics = null;
        staleLyrics = null;
    }

    private void reset() {
        groups.clear();
        pending.clear();
        track = "";
        currentKey = "";
    }

    private record Chunk(List<LyricTimeline.Word> words, int[] colors, float firstAppear) {
    }

    private static final class Group {

        private final String key;
        private final List<WorldLyricsWord> words;
        private final boolean synced;
        private final float size;
        private final float halfWidth;
        private final float bobPhase;
        private final Vec3 center;
        private final Vec3 right;
        private long fadeStart = -1L;
        private long fadeMs;
        private float progress;

        private Group(String key, List<WorldLyricsWord> words, boolean synced, float size, float halfWidth,
                      Vec3 center, Vec3 right, long fadeMs, float bobPhase) {
            this.key = key;
            this.words = words;
            this.synced = synced;
            this.size = size;
            this.halfWidth = halfWidth;
            this.center = center;
            this.right = right;
            this.fadeMs = fadeMs;
            this.bobPhase = bobPhase;
        }

        private void startFade(long at) {
            if (fadeStart < 0L) {
                fadeStart = at;
            }
        }
    }

    private static boolean usable(LyricsFetcher.Lyrics lyrics) {
        if (lyrics == null) {
            return false;
        }

        try {
            if (lyrics.synced()) {
                return lyrics.lines().length == lyrics.timesMs().length;
            }

            return lyrics.plain() != null && !lyrics.plain().isBlank();
        } catch (Exception e) {
            return false;
        }
    }

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent event) {
        if (event.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) {
            return;
        }

        if (mc.player == null || mc.level == null) {
            return;
        }

        try {
            tick(event);
        } catch (Exception e) {
            LookStarClient.LOGGER.warn("WorldLyrics: ошибка, состояние сброшено: {}", e.toString());
            reset();
        }
    }

    private void tick(WorldRenderEvent event) {
        worldView = event.getWorldProjectionMatrix();

        long now = System.currentTimeMillis();
        MusicTracker music = LookStarClient.getInstance().getMusicTracker();

        String currentTrack = music == null ? null : music.getLastTrack();
        if (currentTrack == null) {
            currentTrack = "";
        }

        LyricsFetcher.Lyrics raw = music == null ? null : music.getLyricsData();

        if (!currentTrack.equals(track)) {
            staleLyrics = lastRawLyrics;
            reset();
            track = currentTrack;
        }

        lastRawLyrics = raw;

        if (staleLyrics != null && raw != staleLyrics) {
            staleLyrics = null;
        }

        LyricsFetcher.Lyrics lyrics = raw != null && raw != staleLyrics && usable(raw) ? raw : null;

        update(music, lyrics, event.getPartialTicks(), now);

        if (mc.options.hideGui || groups.isEmpty()) {
            return;
        }

        if (mc.screen != null && !(mc.screen instanceof ChatScreen)) {
            return;
        }

        render(event);
    }

    private void update(MusicTracker music, LyricsFetcher.Lyrics lyrics, float partialTicks, long now) {
        LyricTimeline.Cursor cursor = null;

        if (music != null && lyrics != null) {
            cursor = LyricTimeline.resolve(lyrics, music.getSmoothPositionMs());
        }

        boolean valid = cursor != null && cursor.valid();
        String key = valid ? track + '#' + cursor.index() : "";

        if (key.equals(currentKey)) {
            if (valid) {
                for (Group g : groups) {
                    if (g.key.equals(currentKey)) {
                        g.progress = cursor.progress();
                    }
                }
            }
        } else {
            currentKey = key;
            long fadeAt = now + (long) holdMs.getValue();

            for (Group g : groups) {
                g.startFade(fadeAt);
            }

            pending.clear();

            if (valid) {
                queueLine(music, lyrics, cursor);
            }
        }

        releaseChunks(valid ? cursor : null, partialTicks, now);

        groups.removeIf(g -> g.fadeStart >= 0L && now - g.fadeStart > g.fadeMs);
    }

    /** Режем строку на чанки по 1-2 слова (до 12 символов), как в оригинале. */
    private void queueLine(MusicTracker music, LyricsFetcher.Lyrics lyrics, LyricTimeline.Cursor cursor) {
        List<String> lines = LyricTimeline.lines(lyrics);

        if (cursor.index() < 0 || cursor.index() >= lines.size()) {
            return;
        }

        String line = lines.get(cursor.index());

        if (line == null || line.isEmpty()) {
            return;
        }

        List<LyricTimeline.Word> words = LyricTimeline.words(line);

        if (words.isEmpty()) {
            return;
        }

        int[] colors = LyricPalette.colors(words.size(), LyricPalette.Mode.parse(paletteMode.getCurrentMode()),
                paletteStart.getColorARGB(), paletteEnd.getColorARGB(), music.getMediaColor(), cursor.index());

        if (colors.length < words.size()) {
            return;
        }

        pendingLine = line;
        pendingSynced = cursor.synced();

        int from = 0;
        int chars = 0;

        for (int i = 0; i < words.size(); i++) {
            LyricTimeline.Word w = words.get(i);
            chars += w.end() - w.start();

            boolean more = i - from + 1 < MAX_CHUNK_WORDS
                    && chars < MAX_CHUNK_CHARS
                    && i + 1 < words.size()
                    && chars + (words.get(i + 1).end() - words.get(i + 1).start()) <= MAX_CHUNK_CHARS;

            if (!more) {
                pending.add(new Chunk(new ArrayList<>(words.subList(from, i + 1)),
                        Arrays.copyOfRange(colors, from, i + 1),
                        words.get(from).start() / (float) Math.max(1, line.length())));
                from = i + 1;
                chars = 0;
            }
        }
    }

    private void releaseChunks(LyricTimeline.Cursor cursor, float partialTicks, long now) {
        while (!pending.isEmpty()) {
            Chunk c = pending.get(0);

            boolean ready = pendingSynced
                    ? cursor != null && cursor.progress() >= c.firstAppear() - CHUNK_LEAD
                    : now - lastRelease >= 700L;

            if (!ready) {
                break;
            }

            pending.remove(0);
            lastRelease = now;

            // старые фразы вытесняются: остаётся VISIBLE_CHUNKS - 1 + новая
            int kept = 0;
            for (int i = groups.size() - 1; i >= 0; i--) {
                Group g = groups.get(i);

                if (g.fadeStart < 0L && ++kept >= VISIBLE_CHUNKS) {
                    g.startFade(now);
                }
            }

            spawn(c);

            if (!pendingSynced) {
                break;
            }
        }
    }

    private void spawn(Chunk chunk) {
        if (worldView == null) {
            return;
        }

        MsdfFont msdfFont = MsdfFontRegistry.get(font.getCurrentMode());

        if (msdfFont == null) {
            return;
        }

        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        float sc = scatter.getValue();
        Vec3 dir;
        float dist;
        float twist;

        Vec3 motion = horizontalMotion();

        if (roadside.isEnabled() && motion != null) {
            // бежим: строки появляются впереди слева/справа от пути
            Vec3 fwd = motion.normalize();
            float side = roadsideCounter++ % 2 == 0 ? -1f : 1f;
            Vec3 sideVec = new Vec3(-fwd.z, 0, fwd.x).scale(side);
            double ahead = Mth.clamp(motion.length() * 20.0 * 2.4 + 4.0, 5.0, 28.0);
            double lateral = 2.6 * (1.0 + signedRandom() * 0.25);
            double lift = Mth.lerp(random.nextFloat(), -0.4, 1.1);
            Vec3 target = fwd.scale(ahead).add(sideVec.scale(lateral)).add(0, lift, 0);
            dir = target.normalize();
            dist = (float) target.length();
            twist = sc * 0.35f;
        } else {
            dir = screenDirection(nextSlot(sc));
            dist = (float) distance.getValue() * (1f + signedRandom() * 0.25f * sc);
            twist = sc;
        }

        dist = clearDistance(cam, dir, dist);

        float size = wordSize.getValue() * dist / REFERENCE_DISTANCE;
        float gap = wordGap.getValue() * dist / REFERENCE_DISTANCE;

        float yaw = (float) Math.atan2(-dir.x, -dir.z) + signedRandom() * (float) Math.toRadians(28.0) * twist;
        Vec3 right = new Vec3(Math.cos(yaw), 0, -Math.sin(yaw));

        float width = gap * (chunk.words().size() - 1);
        for (LyricTimeline.Word w : chunk.words()) {
            width += MsdfTextRenderer.width(msdfFont, pendingLine.substring(w.start(), w.end()), size);
        }
        float half = width / 2f;

        Vec3 anchor = cam.add(dir.scale(dist));
        Vec3 gaze = cam.add(mc.player.getLookAngle().scale(dist));

        // сначала тянем к прицелу, потом уменьшаем
        for (int a = 0; a < 8 && !fits(anchor.subtract(cam), right, half, size, 0.08f, 0.1f); a++) {
            if (a < 4) {
                anchor = anchor.lerp(gaze, 0.3);
            } else {
                size *= 0.82f;
                gap *= 0.82f;
                half *= 0.82f;
            }
        }

        List<WorldLyricsWord> placed = WorldLyricsLayout.build(msdfFont, pendingLine, chunk.words(), chunk.colors(),
                anchor, right, yaw, size, gap);

        if (placed.isEmpty()) {
            return;
        }

        groups.add(new Group(currentKey, placed, pendingSynced, size, half, anchor, right,
                Math.max(1L, (long) fadeOutMs.getValue()), random.nextFloat() * (float) (Math.PI * 2)));

        while (groups.size() > MAX_GROUPS) {
            groups.remove(0);
        }
    }

    private float[] nextSlot(float sc) {
        int slot;
        do {
            slot = random.nextInt(SLOTS.length);
        } while (slot == lastSlot);
        lastSlot = slot;

        float x = 0.5f + (SLOTS[slot][0] - 0.5f) * sc + signedRandom() * 0.04f;
        float y = 0.5f + (SLOTS[slot][1] - 0.5f) * sc + signedRandom() * 0.04f;
        return new float[]{x, y};
    }

    /** Точка экрана 0..1 -> мировое направление (worldView камеро-относительная). */
    private Vec3 screenDirection(float[] s) {
        Matrix4f inv = new Matrix4f(worldView).invert();
        Vector4f v = new Vector4f(s[0] * 2f - 1f, 1f - s[1] * 2f, 1f, 1f);
        inv.transform(v);
        Vec3 p = new Vec3(v.x / v.w, v.y / v.w, v.z / v.w);
        return p.lengthSqr() < 1.0E-4 ? mc.player.getLookAngle() : p.normalize();
    }

    /** Влезает ли ряд слов в экран с запасом (mx, my — доли экрана). rel — позиция относительно камеры. */
    private boolean fits(Vec3 rel, Vec3 right, float half, float height, float mx, float my) {
        float limX = 1f - 2f * mx;
        float limY = 1f - 2f * my;

        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                Vec3 p = rel.add(right.scale(sx * half)).add(0, sy * height * 0.6, 0);
                Vector4f v = new Vector4f((float) p.x, (float) p.y, (float) p.z, 1f);
                worldView.transform(v);

                if (v.w <= 0f) {
                    return false;
                }

                if (Math.abs(v.x / v.w) > limX || Math.abs(v.y / v.w) > limY) {
                    return false;
                }
            }
        }

        return true;
    }

    /** Укорачивает дистанцию, чтобы текст не оказался в стене. */
    private float clearDistance(Vec3 from, Vec3 dir, float dist) {
        Vec3 end = from.add(dir.scale(dist + WALL_MARGIN));
        BlockHitResult hit = mc.level.clip(new ClipContext(from, end,
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));

        if (hit.getType() == HitResult.Type.MISS) {
            return dist;
        }

        return (float) Math.max(MIN_DISTANCE, hit.getLocation().distanceTo(from) - WALL_MARGIN);
    }

    private Vec3 horizontalMotion() {
        Vec3 m = mc.player.getDeltaMovement();
        Vec3 h = new Vec3(m.x, 0, m.z);
        double sq = h.lengthSqr();

        if (sq >= 0.24 * 0.24) {
            return h;
        }

        if (mc.player.isSprinting() && sq >= 0.05 * 0.05) {
            return h;
        }

        return null;
    }

    private float signedRandom() {
        return random.nextFloat() * 2f - 1f;
    }

    private void render(WorldRenderEvent event) {
        if (worldView == null) {
            return;
        }

        MsdfFont msdfFont = MsdfFontRegistry.get(font.getCurrentMode());

        if (msdfFont == null || msdfFont.isLoaded()) {
            return;
        }

        Vec3 camera = mc.gameRenderer.getMainCamera().position();
        long now = System.currentTimeMillis();

        float fadeIn = Math.max(0.01f, appear.getValue());
        boolean highlight = highlightWord.isEnabled();

        for (Group group : groups) {
            float size = group.size;
            float baseline = -msdfFont.getAscender() * size / msdfFont.getEmSize();

            // ушло за экран -> быстро гасим
            if (group.fadeStart < 0L
                    && !fits(group.center.subtract(camera), group.right, group.halfWidth, size, 0.03f, 0.05f)) {
                group.fadeStart = now;
                group.fadeMs = 250L;
            }

            float alpha = 1f;

            if (group.fadeStart >= 0L) {
                alpha = 1f - Math.clamp((now - group.fadeStart) / (float) group.fadeMs, 0f, 1f);
            }

            if (alpha <= 0.01f) {
                continue;
            }

            int activeWord = -1;

            if (highlight && group.synced && group.fadeStart < 0L) {
                for (int i = 0; i < group.words.size(); i++) {
                    if (group.progress >= group.words.get(i).appearProgress()) {
                        activeWord = i;
                    }
                }
            }

            for (int i = 0; i < group.words.size(); i++) {
                WorldLyricsWord word = group.words.get(i);

                float ramp = group.synced && group.fadeStart < 0L
                        ? Math.clamp((group.progress - word.appearProgress()) / fadeIn, 0f, 1f)
                        : 1f;

                float wordAlpha = alpha * ramp;

                if (wordAlpha <= 0.01f) {
                    continue;
                }

                int color = i == activeWord
                        ? ColorUtil.lerpColor(word.color(), highlightColor.getColorARGB(), 0.85f)
                        : word.color();
                color = ColorUtil.reAlphaInt(color, Math.round(ColorUtil.alpha(color) * wordAlpha));

                float scale = popIn.isEnabled() ? POP_FROM + (1f - POP_FROM) * ramp : 1f;
                Vec3 relative = word.pos().subtract(camera)
                        .add(0, Math.sin(now / 900.0 + group.bobPhase) * 0.06, 0);

                model.identity();
                model.translate((float) relative.x, (float) relative.y, (float) relative.z);
                model.rotateY(word.spawnYaw());
                // шейдер msdf считает +Y вниз (как в гуи), а мир смотрит вверх
                model.scale(scale, -scale, scale);

                mvp.set(worldView).mul(model);

                LyricTextEffect fx = buildEffect(group, word, ramp, now, baseline, size);

                if (fx == null) {
                    MsdfTextRenderer.text(mvp, msdfFont, word.text(), -word.width() / 2f, baseline, size, color);
                } else {
                    MsdfTextRenderer.textFx(mvp, msdfFont, word.text(), -word.width() / 2f, baseline, size, color, fx);
                }
            }
        }
    }

    /**
     * @return {@code null}, если эффект выключен — тогда рисуем обычным MSDF
     */
    private LyricTextEffect buildEffect(Group group, WorldLyricsWord word, float ramp, long now, float baseline,
                                        float size) {
        String mode = shaderMode.getCurrentMode();
        boolean karaoke = mode.equals("Караоке");
        boolean smooth = mode.equals("Плавный");
        boolean neon = mode.equals("Неон");

        if (!karaoke && !smooth && !neon) {
            return null;
        }

        effect.enabled = true;
        effect.time = (System.currentTimeMillis() % 3_600_000L) / 1000.0f;
        effect.scale = size;
        effect.yOrigin = baseline;

        effect.reveal(smooth ? ramp : Math.min(1.0f, ramp * 1.15f));

        if (group.fadeStart >= 0L) {
            long dissolve = Math.max(1L, (long) dissolveMs.getValue());
            float elapsed = (now - group.fadeStart) / (float) dissolve;
            effect.exit(Math.clamp((elapsed - 1.0f) * 1.5f, 0.0f, 1.0f));
        } else {
            effect.exit(0.0f);
        }

        if (karaoke && group.synced && group.fadeStart < 0L) {
            float nextStart = 1.0f;
            for (WorldLyricsWord other : group.words) {
                if (other.appearProgress() > word.appearProgress() && other.appearProgress() < nextStart) {
                    nextStart = other.appearProgress();
                }
            }
            float span = Math.max(nextStart - word.appearProgress(), 1.0E-4f);
            effect.sung(Math.clamp((group.progress - word.appearProgress()) / span, 0.0f, 1.0f));
        } else {
            effect.sung(0.0f);
        }

        int accent = accentColor.getColorARGB();
        effect.tint(neon ? 0.55f : karaoke ? 0.25f : 0.35f, accent);
        effect.shimmer(shimmer.getValue());
        effect.glow(glowPower.getValue(), glowColor.getColorARGB());
        effect.glowRadius = Math.max(glowWidth.getValue(), 0.25f);
        effect.softness(1.0f);
        effect.thickness(0.0f);

        return effect;
    }
}

//package dev.lookstar.client.module.impl.visual;
//
//import dev.lookstar.client.LookStarClient;
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.render.WorldRenderEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.impl.visual.worldlyrics.LyricPalette;
//import dev.lookstar.client.module.impl.visual.worldlyrics.LyricTimeline;
//import dev.lookstar.client.module.impl.visual.worldlyrics.WorldLyricsLayout;
//import dev.lookstar.client.module.impl.visual.worldlyrics.WorldLyricsWord;
//import dev.lookstar.client.module.setting.impl.BooleanSetting;
//import dev.lookstar.client.module.setting.impl.ColorSetting;
//import dev.lookstar.client.module.setting.impl.ModeSetting;
//import dev.lookstar.client.module.setting.impl.NumberSetting;
//import dev.lookstar.client.render.font.LyricTextEffect;
//import dev.lookstar.client.render.font.MsdfFont;
//import dev.lookstar.client.render.font.MsdfFontRegistry;
//import dev.lookstar.client.render.font.MsdfTextRenderer;
//import dev.lookstar.client.util.color.ColorUtil;
//import dev.lookstar.client.util.music.LyricsFetcher;
//import dev.lookstar.client.util.music.MusicTracker;
//import net.minecraft.client.gui.screens.ChatScreen;
//import net.minecraft.world.entity.player.Player;
//import net.minecraft.world.phys.Vec3;
//import org.joml.Matrix4f;
//
//import java.awt.*;
//import java.util.ArrayList;
//import java.util.List;
//
//@ModuleMetadata(name = "WorldLyrics", description = "Показывает текст песни перед игроком в мире", category = ModuleCategory.VISUAL)
//public class WorldLyricsModule extends ClientModule {
//
//    private static final String[] FONTS = {"regular", "medium", "semibold", "bold", "biko"};
//    private static final float POP_FROM = 0.75f;
//
//    private final ModeSetting font = new ModeSetting("Шрифт", "semibold", FONTS);
//    private final NumberSetting distance = new NumberSetting("Дистанция", 1.5, 5.0, 12.0);
//    private final NumberSetting height = new NumberSetting("Высота", -3.0, 0.6, 4.0);
//    private final NumberSetting wordSize = new NumberSetting("Размер слов", 0.15, 0.5, 1.5);
//    private final NumberSetting wordGap = new NumberSetting("Промежуток", 0.0, 0.12, 0.6);
//
//    private final ModeSetting paletteMode = new ModeSetting("Цвета слов", "Градиент", "Один", "Градиент", "Радуга", "Обложка");
//    private final ColorSetting paletteStart = new ColorSetting("Цвет 1", new Color(120, 200, 255, 255));
//    private final ColorSetting paletteEnd = new ColorSetting("Цвет 2", new Color(255, 120, 210, 255));
//    private final BooleanSetting highlightWord = new BooleanSetting("Подсветка текущего слова", true);
//    private final ColorSetting highlightColor = new ColorSetting("Цвет подсветки", new Color(255, 255, 255, 255));
//
//    private final NumberSetting appear = new NumberSetting("Появление", 0.02, 0.12, 0.6);
//    private final NumberSetting holdMs = new NumberSetting("Держать после строки", 0, 300, 3000);
//    private final NumberSetting fadeOutMs = new NumberSetting("Затухание", 150, 700, 2500);
//    private final BooleanSetting popIn = new BooleanSetting("Появление с увеличением", true);
//
//    private final ModeSetting shaderMode = new ModeSetting("Рендер шрифтов", "Выкл", "Выкл", "Плавный", "Караоке", "Неон");
//    private final NumberSetting shimmer = new NumberSetting("Блик", 0.0, 0.35, 1.5);
//    private final NumberSetting glowPower = new NumberSetting("Сила свечения", 0.0, 0.55, 2.0);
//    private final NumberSetting glowWidth = new NumberSetting("Радиус свечения", 0.25, 1.0, 4.0);
//    private final ColorSetting accentColor = new ColorSetting("Цвет акцента", new Color(255, 210, 120, 255));
//    private final ColorSetting glowColor = new ColorSetting("Цвет свечения", new Color(120, 200, 255, 255));
//    private final NumberSetting dissolveMs = new NumberSetting("Растворение", 0, 500, 2000);
//
//    private final List<Group> groups = new ArrayList<>();
//    private final Matrix4f model = new Matrix4f();
//    private final Matrix4f mvp = new Matrix4f();
//    private final LyricTextEffect effect = new LyricTextEffect();
//
//    private String track = "";
//    private String currentKey = "";
//
//    /** Текст, который мы видели в прошлом кадре (сырой, как отдал трекер). */
//    private LyricsFetcher.Lyrics lastRawLyrics;
//    /** Текст предыдущего трека, который трекер мог ещё не успеть заменить. */
//    private LyricsFetcher.Lyrics staleLyrics;
//
//    public WorldLyricsModule() {
//        addSettings(font, distance, height, wordSize, wordGap,
//                paletteMode, paletteStart, paletteEnd, highlightWord, highlightColor,
//                appear, holdMs, fadeOutMs, popIn,
//                shaderMode, shimmer, glowPower, glowWidth, accentColor, glowColor, dissolveMs);
//
//        boolean shaderOn = shaderMode.is("Плавный") || shaderMode.is("Караоке") || shaderMode.is("Неон");
//        shimmer.setVisible(() -> shaderOn);
//        glowPower.setVisible(() -> shaderOn);
//        glowWidth.setVisible(() -> shaderOn);
//        accentColor.setVisible(() -> shaderOn);
//        glowColor.setVisible(() -> shaderOn);
//        dissolveMs.setVisible(() -> shaderOn && shaderMode.is("Плавный"));
//    }
//
//    @Override
//    public void onEnable() {
//        super.onEnable();
//        reset();
//        lastRawLyrics = null;
//        staleLyrics = null;
//    }
//
//    @Override
//    public void onDisable() {
//        super.onDisable();
//        reset();
//        lastRawLyrics = null;
//        staleLyrics = null;
//    }
//
//    private void reset() {
//        groups.clear();
//        track = "";
//        currentKey = "";
//    }
//
//    private static final class Group {
//
//        private final String key;
//        private final List<WorldLyricsWord> words;
//        private final boolean synced;
//        private long fadeStart = -1L;
//        private float progress;
//
//        private Group(String key, List<WorldLyricsWord> words, boolean synced) {
//            this.key = key;
//            this.words = words;
//            this.synced = synced;
//        }
//
//        private void startFade(long at) {
//            if (fadeStart < 0L) {
//                fadeStart = at;
//            }
//        }
//    }
//
//    /**
//     * Текст пригоден, только если в нём реально есть строки.
//     * Трек без текста / с пустым текстом считаем отсутствием текста.
//     */
//    private static boolean usable(LyricsFetcher.Lyrics lyrics) {
//        if (lyrics == null) {
//            return false;
//        }
//
//        try {
//            if (lyrics.synced()) {
//                return lyrics.lines().length == lyrics.timesMs().length;
//            }
//
//            return lyrics.plain() != null && !lyrics.plain().isBlank();
//        } catch (Exception e) {
//            return false;
//        }
//    }
//
//    @SubscribeEvent
//    public void onRender3D(WorldRenderEvent event) {
//        if (event.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) {
//            return;
//        }
//
//        if (mc.player == null || mc.level == null) {
//            return;
//        }
//
//        try {
//            tick(event);
//        } catch (Exception e) {
//            // одна ошибка (например, на треке без текста) не должна убивать рендер навсегда
//            LookStarClient.LOGGER.warn("WorldLyrics: ошибка, состояние сброшено: {}", e.toString());
//            reset();
//        }
//    }
//
//    private void tick(WorldRenderEvent event) {
//        long now = System.currentTimeMillis();
//        MusicTracker music = LookStarClient.getInstance().getMusicTracker();
//
//        String currentTrack = music == null ? null : music.getLastTrack();
//        if (currentTrack == null) {
//            currentTrack = "";
//        }
//
//        LyricsFetcher.Lyrics raw = music == null ? null : music.getLyricsData();
//
//        if (!currentTrack.equals(track)) {
//            // трекер мог не успеть обнулить текст предыдущего трека — запоминаем его
//            staleLyrics = lastRawLyrics;
//            reset();
//            track = currentTrack;
//        }
//
//        lastRawLyrics = raw;
//
//        // как только трекер отдал другой объект (или null), старый текст больше не мешает
//        if (staleLyrics != null && raw != staleLyrics) {
//            staleLyrics = null;
//        }
//
//        LyricsFetcher.Lyrics lyrics = raw != null && raw != staleLyrics && usable(raw) ? raw : null;
//
//        update(music, lyrics, event.getPartialTicks(), now);
//
//        if (mc.options.hideGui || groups.isEmpty()) {
//            return;
//        }
//
//        if (mc.screen != null && !(mc.screen instanceof ChatScreen)) {
//            return;
//        }
//
//        render(event);
//    }
//
//    private void update(MusicTracker music, LyricsFetcher.Lyrics lyrics, float partialTicks, long now) {
//        LyricTimeline.Cursor cursor = null;
//
//        if (music != null && lyrics != null) {
//            cursor = LyricTimeline.resolve(lyrics, music.getSmoothPositionMs());
//        }
//
//        boolean valid = cursor != null && cursor.valid();
//        String key = valid ? track + '#' + cursor.index() : "";
//
//        if (key.equals(currentKey)) {
//            if (valid) {
//                for (Group group : groups) {
//                    if (group.key.equals(currentKey)) {
//                        group.progress = cursor.progress();
//                    }
//                }
//            }
//        } else {
//            currentKey = key;
//            long fadeAt = now + (long) holdMs.getValue();
//
//            for (Group group : groups) {
//                group.startFade(fadeAt);
//            }
//
//            if (valid) {
//                Group group = create(music, lyrics, cursor, partialTicks);
//
//                if (group != null) {
//                    groups.add(group);
//                }
//            }
//        }
//
//        long fadeOut = Math.max(1L, (long) fadeOutMs.getValue());
//        groups.removeIf(group -> group.fadeStart >= 0L && now - group.fadeStart > fadeOut);
//    }
//
//    private Group create(MusicTracker music, LyricsFetcher.Lyrics lyrics, LyricTimeline.Cursor cursor, float partialTicks) {
//        Player player = mc.player;
//        List<String> lines = LyricTimeline.lines(lyrics);
//
//        if (lines == null || cursor.index() < 0 || cursor.index() >= lines.size()) {
//            return null;
//        }
//
//        String line = lines.get(cursor.index());
//
//        if (line == null || line.isEmpty()) {
//            return null;
//        }
//
//        MsdfFont msdfFont = MsdfFontRegistry.get(font.getCurrentMode());
//
//        if (msdfFont == null) {
//            return null;
//        }
//
//        Vec3 look = player.getLookAngle();
//        Vec3 forward = new Vec3(look.x, 0, look.z);
//
//        if (forward.lengthSqr() < 1.0E-6f) {
//            return null;
//        }
//
//        forward = forward.normalize();
//        Vec3 right = forward.cross(new Vec3(0, 1, 0)).normalize();
//
//        Vec3 anchor = player.getEyePosition(partialTicks)
//                .add(forward.scale(distance.getValue()))
//                .add(0, height.getValue(), 0);
//
//        // нормаль плоскости текста разворачиваем НА игрока, а не по его взгляду,
//        // иначе строка читается задом наперёд
//        float spawnYaw = (float) Math.atan2(-forward.x, -forward.z);
//        float size = wordSize.getValue();
//        int mediaColor = music.getMediaColor();
//
//        List<LyricTimeline.Word> words = LyricTimeline.words(line);
//        int[] colors = LyricPalette.colors(words.size(), LyricPalette.Mode.parse(paletteMode.getCurrentMode()),
//                paletteStart.getColorARGB(), paletteEnd.getColorARGB(), mediaColor, cursor.index());
//
//        List<WorldLyricsWord> placed = WorldLyricsLayout.build(
//                msdfFont, line, anchor, right, spawnYaw, size, wordGap.getValue(), colors);
//
//        return placed.isEmpty() ? null : new Group(currentKey, placed, cursor.synced());
//    }
//
//    private void render(WorldRenderEvent event) {
//        Matrix4f worldView = event.getWorldProjectionMatrix();
//
//        if (worldView == null) {
//            return;
//        }
//
//        MsdfFont msdfFont = MsdfFontRegistry.get(font.getCurrentMode());
//
//        if (msdfFont == null || msdfFont.isLoaded()) {
//            return;
//        }
//
//        Vec3 camera = mc.gameRenderer.getMainCamera().position();
//        long now = System.currentTimeMillis();
//        float size = wordSize.getValue();
//
//        float baseline = -msdfFont.getAscender() * size / msdfFont.getEmSize();
//        float fadeIn = Math.max(0.01f, appear.getValue());
//        long fadeOut = Math.max(1L, (long) fadeOutMs.getValue());
//
//        boolean highlight = highlightWord.isEnabled();
//
//        for (Group group : groups) {
//            float alpha = 1f;
//
//            if (group.fadeStart >= 0L) {
//                alpha = 1f - Math.clamp((now - group.fadeStart) / (float) fadeOut, 0f, 1f);
//            }
//
//            if (alpha <= 0.01f) {
//                continue;
//            }
//
//            int activeWord = -1;
//
//            if (highlight && group.synced && group.fadeStart < 0L) {
//                for (int i = 0; i < group.words.size(); i++) {
//                    if (group.progress >= group.words.get(i).appearProgress()) {
//                        activeWord = i;
//                    }
//                }
//            }
//
//            for (int i = 0; i < group.words.size(); i++) {
//                WorldLyricsWord word = group.words.get(i);
//
//                float ramp = group.synced && group.fadeStart < 0L
//                        ? Math.clamp((group.progress - word.appearProgress()) / fadeIn, 0f, 1f)
//                        : 1f;
//
//                float wordAlpha = alpha * ramp;
//
//                if (wordAlpha <= 0.01f) {
//                    continue;
//                }
//
//                int color = i == activeWord
//                        ? ColorUtil.lerpColor(word.color(), highlightColor.getColorARGB(), 0.85f)
//                        : word.color();
//                color = ColorUtil.reAlphaInt(color, Math.round(ColorUtil.alpha(color) * wordAlpha));
//
//                float scale = popIn.isEnabled() ? POP_FROM + (1f - POP_FROM) * ramp : 1f;
//                Vec3 relative = word.pos().subtract(camera);
//
//                model.identity();
//                model.translate((float) relative.x, (float) relative.y, (float) relative.z);
//                model.rotateY(word.spawnYaw());
//                // шейдер msdf считает +Y вниз (как в гуи), а мир смотрит вверх
//                model.scale(scale, -scale, scale);
//
//                mvp.set(worldView).mul(model);
//
//                LyricTextEffect fx = buildEffect(group, word, ramp, now, baseline, size);
//
//                if (fx == null) {
//                    MsdfTextRenderer.text(mvp, msdfFont, word.text(), -word.width() / 2f, baseline, size, color);
//                } else {
//                    MsdfTextRenderer.textFx(mvp, msdfFont, word.text(), -word.width() / 2f, baseline, size, color, fx);
//                }
//            }
//        }
//    }
//
//    /**
//     * Собирает настройки рендера шрифтов для одного слова.
//     *
//     * @return {@code null}, если эффект выключен — тогда рисуем обычным MSDF
//     */
//    private LyricTextEffect buildEffect(Group group, WorldLyricsWord word, float ramp, long now, float baseline,
//                                        float size) {
//        String mode = shaderMode.getCurrentMode();
//        boolean karaoke = mode.equals("Караоке");
//        boolean smooth = mode.equals("Плавный");
//        boolean neon = mode.equals("Неон");
//
//        if (!karaoke && !smooth && !neon) {
//            return null;
//        }
//
//        effect.enabled = true;
//        effect.time = (System.currentTimeMillis() % 3_600_000L) / 1000.0f;
//        effect.scale = size;
//        effect.yOrigin = baseline;
//
//        // раскрытие шумом вместо ровной альфы
//        effect.reveal(smooth ? ramp : Math.min(1.0f, ramp * 1.15f));
//
//        // растворение шумом при уходе строки
//        if (group.fadeStart >= 0L) {
//            long dissolve = Math.max(1L, (long) dissolveMs.getValue());
//            float elapsed = (now - group.fadeStart) / (float) dissolve;
//            // сначала текст горит ровно, потом начинает распадаться на шум
//            effect.exit(Math.clamp((elapsed - 1.0f) * 1.5f, 0.0f, 1.0f));
//        } else {
//            effect.exit(0.0f);
//        }
//
//        // «спетая» часть строки заливается акцентом
//        if (karaoke && group.synced && group.fadeStart < 0L) {
//            float nextStart = 1.0f;
//            for (WorldLyricsWord other : group.words) {
//                if (other.appearProgress() > word.appearProgress() && other.appearProgress() < nextStart) {
//                    nextStart = other.appearProgress();
//                }
//            }
//            float span = Math.max(nextStart - word.appearProgress(), 1.0E-4f);
//            effect.sung(Math.clamp((group.progress - word.appearProgress()) / span, 0.0f, 1.0f));
//        } else {
//            effect.sung(0.0f);
//        }
//
//        int accent = accentColor.getColorARGB();
//        effect.tint(neon ? 0.55f : karaoke ? 0.25f : 0.35f, accent);
//        effect.shimmer(shimmer.getValue());
//        effect.glow(glowPower.getValue(), glowColor.getColorARGB());
//        effect.glowRadius = Math.max(glowWidth.getValue(), 0.25f);
//        effect.softness(1.0f);
//        effect.thickness(0.0f);
//
//        return effect;
//    }
//}
//
//
//
////package dev.lookstar.client.module.impl.visual;
////
////import dev.lookstar.client.LookStarClient;
////import dev.lookstar.client.event.SubscribeEvent;
////import dev.lookstar.client.event.payload.render.WorldRenderEvent;
////import dev.lookstar.client.module.api.ClientModule;
////import dev.lookstar.client.module.api.ModuleCategory;
////import dev.lookstar.client.module.api.ModuleMetadata;
////import dev.lookstar.client.module.impl.visual.worldlyrics.LyricPalette;
////import dev.lookstar.client.module.impl.visual.worldlyrics.LyricTimeline;
////import dev.lookstar.client.module.impl.visual.worldlyrics.WorldLyricsLayout;
////import dev.lookstar.client.module.impl.visual.worldlyrics.WorldLyricsWord;
////import dev.lookstar.client.module.setting.impl.BooleanSetting;
////import dev.lookstar.client.module.setting.impl.ColorSetting;
////import dev.lookstar.client.module.setting.impl.ModeSetting;
////import dev.lookstar.client.module.setting.impl.NumberSetting;
////import dev.lookstar.client.render.font.MsdfFont;
////import dev.lookstar.client.render.font.MsdfFontRegistry;
////import dev.lookstar.client.render.font.MsdfTextRenderer;
////import dev.lookstar.client.util.color.ColorUtil;
////import dev.lookstar.client.util.music.LyricsFetcher;
////import dev.lookstar.client.util.music.MusicTracker;
////import net.minecraft.client.gui.screens.ChatScreen;
////import net.minecraft.world.entity.player.Player;
////import net.minecraft.world.phys.Vec3;
////import org.joml.Matrix4f;
////
////import java.awt.*;
////import java.util.ArrayList;
////import java.util.List;
////
/////**
//// * Текст песни, висящий в воздухе перед игроком.
//// * <p>
//// * Каждая строка один раз выкладывается в воздух словами: они получают реальные
//// * мировые координаты перед игроком, в ту сторону, куда он смотрит, и больше
//// * никуда не двигаются — как будто висят в воздухе блоки. Слова проявляются по
//// * мере того, как их произносят, а когда строка доиграна, вся группа гаснет и
//// * исчезает. Цвет задаётся градиентом от первого слова к последнему.
//// */
////@ModuleMetadata(name = "WorldLyrics", description = "Показывает текст песни перед игроком в мире", category = ModuleCategory.VISUAL)
////public class WorldLyricsModule extends ClientModule {
////
////    private static final String[] FONTS = {"regular", "medium", "semibold", "bold", "biko"};
////
////    /**
////     * Насколько слово вырастает при появлении.
////     */
////    private static final float POP_FROM = 0.75f;
////
////    private final ModeSetting font = new ModeSetting("Шрифт", "semibold", FONTS);
////    private final NumberSetting distance = new NumberSetting("Дистанция", 1.5, 5.0, 12.0);
////    private final NumberSetting height = new NumberSetting("Высота", -3.0, 0.6, 4.0);
////    private final NumberSetting wordSize = new NumberSetting("Размер слов", 0.15, 0.5, 1.5);
////    private final NumberSetting wordGap = new NumberSetting("Промежуток", 0.0, 0.12, 0.6);
////
////    private final ModeSetting paletteMode = new ModeSetting("Цвета слов", "Градиент", "Один", "Градиент", "Радуга", "Обложка");
////    private final ColorSetting paletteStart = new ColorSetting("Цвет 1", new Color(120, 200, 255, 255));
////    private final ColorSetting paletteEnd = new ColorSetting("Цвет 2", new Color(255, 120, 210, 255));
////    private final BooleanSetting highlightWord = new BooleanSetting("Подсветка текущего слова", true);
////    private final ColorSetting highlightColor = new ColorSetting("Цвет подсветки", new Color(255, 255, 255, 255));
////
////    private final NumberSetting appear = new NumberSetting("Появление", 0.02, 0.12, 0.6);
////    private final NumberSetting holdMs = new NumberSetting("Держать после строки", 0, 300, 3000);
////    private final NumberSetting fadeOutMs = new NumberSetting("Затухание", 150, 700, 2500);
////    private final BooleanSetting popIn = new BooleanSetting("Появление с увеличением", true);
////
////    private final List<Group> groups = new ArrayList<>();
////    private final Matrix4f model = new Matrix4f();
////    private final Matrix4f mvp = new Matrix4f();
////
////    private String track = "";
////    private String currentKey = "";
////
////    public WorldLyricsModule() {
////        addSettings(font, distance, height, wordSize, wordGap,
////                paletteMode, paletteStart, paletteEnd, highlightWord, highlightColor,
////                appear, holdMs, fadeOutMs, popIn);
////    }
////
////    @Override
////    public void onEnable() {
////        super.onEnable();
////        reset();
////    }
////
////    @Override
////    public void onDisable() {
////        super.onDisable();
////        reset();
////    }
////
////    private void reset() {
////        groups.clear();
////        track = "";
////        currentKey = "";
////    }
////
////    /**
////     * Слова одной строки песни, уже разложенные по миру.
////     */
////    private static final class Group {
////
////        private final String key;
////        private final List<WorldLyricsWord> words;
////        private final boolean synced;
////
////        /**
////         * Момент, с которого слова гаснут, {@code -1} пока строка играет.
////         */
////        private long fadeStart = -1L;
////        private float progress;
////
////        private Group(String key, List<WorldLyricsWord> words, boolean synced) {
////            this.key = key;
////            this.words = words;
////            this.synced = synced;
////        }
////
////        private void startFade(long at) {
////            if (fadeStart < 0L) {
////                fadeStart = at;
////            }
////        }
////    }
////
////    @SubscribeEvent
////    public void onRender3D(WorldRenderEvent event) {
////        if (event.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) {
////            return;
////        }
////
////        if (mc.player == null || mc.level == null) {
////            return;
////        }
////
////        long now = System.currentTimeMillis();
////        MusicTracker music = LookStarClient.getInstance().getMusicTracker();
////        LyricsFetcher.Lyrics lyrics = music == null ? null : music.getLyricsData();
////        String currentTrack = music == null ? "" : music.getLastTrack();
////
////        if (!currentTrack.equals(track)) {
////            reset();
////            track = currentTrack;
////        }
////
////        update(music, lyrics, event.getPartialTicks(), now);
////
////        if (mc.options.hideGui || groups.isEmpty()) {
////            return;
////        }
////
////        if (mc.screen != null && !(mc.screen instanceof ChatScreen)) {
////            return;
////        }
////
////        render(event);
////    }
////
////    /**
////     * Следит за сменой строк: новая строка порождает новую группу слов в воздухе,
////     * старая уходит в затухание, а доигравшие группы удаляются.
////     */
////    private void update(MusicTracker music, LyricsFetcher.Lyrics lyrics, float partialTicks, long now) {
////        LyricTimeline.Cursor cursor = null;
////
////        if (music != null && lyrics != null) {
////            cursor = LyricTimeline.resolve(lyrics, music.getSmoothPositionMs());
////        }
////
////        boolean valid = cursor != null && cursor.valid();
////        String key = valid ? track + '#' + cursor.index() : "";
////
////        if (key.equals(currentKey)) {
////            for (Group group : groups) {
////                if (group.key.equals(currentKey)) {
////                    group.progress = cursor.progress();
////                }
////            }
////        } else {
////            currentKey = key;
////            long fadeAt = now + (long) holdMs.getValue();
////
////            for (Group group : groups) {
////                group.startFade(fadeAt);
////            }
////
////            if (valid) {
////                Group group = create(music, lyrics, cursor, partialTicks);
////
////                if (group != null) {
////                    groups.add(group);
////                }
////            }
////        }
////
////        long fadeOut = Math.max(1L, (long) fadeOutMs.getValue());
////        groups.removeIf(group -> group.fadeStart >= 0L && now - group.fadeStart > fadeOut);
////    }
////
////    /**
////     * Раскладывает активную строку в воздухе перед игроком.
////     */
////    private Group create(MusicTracker music, LyricsFetcher.Lyrics lyrics, LyricTimeline.Cursor cursor, float partialTicks) {
////        Player player = mc.player;
////        List<String> lines = LyricTimeline.lines(lyrics);
////
////        if (cursor.index() >= lines.size()) {
////            return null;
////        }
////
////        String line = lines.get(cursor.index());
////
////        if (line.isEmpty()) {
////            return null;
////        }
////
////        MsdfFont msdfFont = MsdfFontRegistry.get(font.getCurrentMode());
////
////        if (msdfFont == null) {
////            return null;
////        }
////
////        Vec3 look = player.getLookAngle();
////        Vec3 forward = new Vec3(look.x, 0, look.z);
////
////        if (forward.lengthSqr() < 1.0E-6f) {
////            return null;
////        }
////
////        forward = forward.normalize();
////        Vec3 right = forward.cross(new Vec3(0, 1, 0)).normalize();
////
////        Vec3 anchor = player.getEyePosition(partialTicks)
////                .add(forward.scale(distance.getValue()))
////                .add(0, height.getValue(), 0);
////
////        // нормаль плоскости текста разворачиваем НА игрока, а не по его взгляду,
////// иначе строка читается задом наперёд
////        float spawnYaw = (float) Math.atan2(-forward.x, -forward.z);
////        float size = wordSize.getValue();
////        int mediaColor = music.getMediaColor();
////
////        List<LyricTimeline.Word> words = LyricTimeline.words(line);
////        int[] colors = LyricPalette.colors(words.size(), LyricPalette.Mode.parse(paletteMode.getCurrentMode()),
////                paletteStart.getColorARGB(), paletteEnd.getColorARGB(), mediaColor, cursor.index());
////
////        List<WorldLyricsWord> placed = WorldLyricsLayout.build(
////                msdfFont, line, anchor, right, spawnYaw, size, wordGap.getValue(), colors);
////
////        return placed.isEmpty() ? null : new Group(currentKey, placed, cursor.synced());
////    }
////
////    private void render(WorldRenderEvent event) {
////        // getWorldProjectionMatrix() уже возвращает projection * positionMatrix,
////        // второй раз вид применять нельзя — текст уедет за пределы экрана
////        Matrix4f worldView = event.getWorldProjectionMatrix();
////
////        if (worldView == null) {
////            return;
////        }
////
////        MsdfFont msdfFont = MsdfFontRegistry.get(font.getCurrentMode());
////
////        if (msdfFont == null || msdfFont.isLoaded()) {
////            return;
////        }
////
////        Vec3 camera = mc.gameRenderer.getMainCamera().position();
////        long now = System.currentTimeMillis();
////        float size = wordSize.getValue();
////
////        // сдвиг вниз, чтобы базовая линия шрифта попала ровно в точку слова
////        float baseline = -msdfFont.getAscender() * size / msdfFont.getEmSize();
////        float fadeIn = Math.max(0.01f, appear.getValue());
////        long fadeOut = Math.max(1L, (long) fadeOutMs.getValue());
////
////        boolean highlight = highlightWord.isEnabled();
////
////        for (Group group : groups) {
////            float alpha = 1f;
////
////            if (group.fadeStart >= 0L) {
////                alpha = 1f - Math.clamp((now - group.fadeStart) / (float) fadeOut, 0f, 1f);
////            }
////
////            if (alpha <= 0.01f) {
////                continue;
////            }
////
////            int activeWord = -1;
////
////            if (highlight && group.synced && group.fadeStart < 0L) {
////                for (int i = 0; i < group.words.size(); i++) {
////                    if (group.progress >= group.words.get(i).appearProgress()) {
////                        activeWord = i;
////                    }
////                }
////            }
////
////            for (int i = 0; i < group.words.size(); i++) {
////                WorldLyricsWord word = group.words.get(i);
////
////                // слово проявляется, когда до него дошла караоке-разметка строки
////                float ramp = group.synced && group.fadeStart < 0L
////                        ? Math.clamp((group.progress - word.appearProgress()) / fadeIn, 0f, 1f)
////                        : 1f;
////
////                float wordAlpha = alpha * ramp;
////
////                if (wordAlpha <= 0.01f) {
////                    continue;
////                }
////
////                int color = i == activeWord
////                        ? ColorUtil.lerpColor(word.color(), highlightColor.getColorARGB(), 0.85f)
////                        : word.color();
////                color = ColorUtil.reAlphaInt(color, Math.round(ColorUtil.alpha(color) * wordAlpha));
////
////                float scale = popIn.isEnabled() ? POP_FROM + (1f - POP_FROM) * ramp : 1f;
////                Vec3 relative = word.pos().subtract(camera);
////
////                model.identity();
////                model.translate((float) relative.x, (float) relative.y, (float) relative.z);
////                // слово не доворачивается к игроку: разворот фиксируется
////                // в момент спавна и дальше текст стоит как блок
////                model.rotateY(word.spawnYaw());
////                // шейдер msdf считает +Y вниз (как в гуи), а мир смотрит вверх,
////                // поэтому по Y инвертируем — иначе текст выходит перевёрнутым
////                model.scale(scale, -scale, scale);
////
////                mvp.set(worldView).mul(model);
////
////                MsdfTextRenderer.text(mvp, msdfFont, word.text(), -word.width() / 2f, baseline, size, color);
////            }
////        }
////    }
////}
