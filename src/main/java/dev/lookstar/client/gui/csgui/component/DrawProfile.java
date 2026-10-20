package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.scissor.ScissorStack;
import dev.lookstar.client.service.ClientUserProfile;
import dev.lookstar.client.service.DiscordAvatarService;
import dev.lookstar.client.util.activity.ActivityTracker;
import dev.lookstar.client.util.activity.PlaytimeFormatter;
import dev.lookstar.client.util.animation.AnimationMath;
import dev.lookstar.client.util.color.ColorUtil;
import dev.lookstar.client.util.lang.TranslationManager;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Matrix4f;

import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

/**
 * Страница профиля (кнопка "H" в секции пользователя).
 * Данные активности берутся из {@link ActivityTracker}: дата первого запуска,
 * запуски и наигранное время за день/всё время, граф активности в стиле GitHub.
 * Плюс смена языка, информация о клиенте и changelog.
 * Автор exrateen
 */
public class DrawProfile implements RenderGui {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final ZoneId ZONE = ZoneId.systemDefault();

    // Геометрия страницы
    private static final float CONTENT_X_OFFSET = 132f;
    private static final float CONTENT_W = 355f;
    private static final float TITLE_Y = 11f;
    private static final float VIEWPORT_TOP = 30f;
    private static final float VIEWPORT_BOTTOM = 288f;
    private static final float SCROLL_STEP = 20f;

    private static final float CARD_PAD = 10f;
    private static final float CARD_GAP = 8f;
    private static final float CARD_RADIUS = 5f;

    // Высоты секций
    private static final float HEADER_H = 54f;
    private static final float STATS_H = 76f;
    private static final float ACTIVITY_H = 118f;
    private static final float LANGUAGE_H = 44f;
    private static final float CLIENT_H = 64f;
    private static final float CHANGELOG_H = 72f;

    private static final String[] CHANGELOG_KEYS = {
            "lookstar.changelog.entry.1",
            "lookstar.changelog.entry.2",
            "lookstar.changelog.entry.3",
            "lookstar.changelog.entry.4"
    };

    // Граф активности в стиле GitHub: колонки — недели, строки — дни недели
    private static final int GRID_WEEKS = 33;
    private static final float CELL = 8f;
    private static final float CELL_GAP = 1.5f;
    private static final float STRIDE = CELL + CELL_GAP;
    private static final float DAY_LABEL_W = 18f;

    // Строки с подписями дней (Пн / Ср / Пт) — как на GitHub
    private static final int[] LABELED_ROWS = {0, 2, 4};
    private static final String[] LABELED_KEYS = {
            "lookstar.profile.activity.mon",
            "lookstar.profile.activity.wed",
            "lookstar.profile.activity.fri"
    };

    // Рампа уровней — от пустого дня к акценту темы
    private static final int[] LEVEL_COLORS = {
            new Color(33, 31, 34).getRGB(),
            new Color(44, 41, 70).getRGB(),
            new Color(64, 60, 108).getRGB(),
            new Color(94, 88, 158).getRGB(),
            new Color(132, 123, 217).getRGB()
    };

    private static final String[] STATS_KEYS = {
            "lookstar.profile.launches.today",
            "lookstar.profile.launches.total",
            "lookstar.profile.playtime.today",
            "lookstar.profile.playtime.total"
    };

    private final CsGuiManager manager;

    private final float[] pillAlphas = new float[TranslationManager.Lang.values().length];
    private final float[][] pillBounds = new float[TranslationManager.Lang.values().length][4];

    private float scrollOffset;
    private float targetScrollOffset;
    private float maxScroll;

    public DrawProfile(CsGuiManager manager) {
        this.manager = manager;
    }

    private int al(int color) {
        return CsGuiStyle.withAlpha(color, manager.getOpenProgress());
    }

    private boolean isProfileOpen() {
        return manager.isExtraSelected() && manager.getSelectedExtraIndex() == 6;
    }

    private float contentX() {
        return CsGuiLayout.x + CONTENT_X_OFFSET;
    }

    private float viewportTop() {
        return CsGuiLayout.y + VIEWPORT_TOP;
    }

    private float viewportBottom() {
        return CsGuiLayout.y + VIEWPORT_BOTTOM;
    }

    private float contentHeight() {
        return HEADER_H + STATS_H + ACTIVITY_H + LANGUAGE_H + CLIENT_H + CHANGELOG_H + CARD_GAP * 5f;
    }

    private ActivityTracker tracker() {
        return LookStarClient.getInstance().getActivityTracker();
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        if (!isProfileOpen()) return;

        ActivityTracker tracker = tracker();
        int textColor = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_VALUE, manager.getOpenProgress());

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, TranslationManager.translate("lookstar.profile.title"),
                contentX(), CsGuiLayout.y + TITLE_Y, 8.5f, textColor, false);

        float contentH = contentHeight();
        float viewportH = viewportBottom() - viewportTop();
        maxScroll = Math.max(0f, contentH - viewportH);
        targetScrollOffset = Math.clamp(targetScrollOffset, -maxScroll, 0f);
        scrollOffset = AnimationMath.lerp(scrollOffset, targetScrollOffset, 0.25f);
        if (Math.abs(scrollOffset - targetScrollOffset) < 0.1f) scrollOffset = targetScrollOffset;

        ScissorStack.enable(contentX() - 2f, viewportTop(), CONTENT_W + 4f, viewportH + 2f);

        float y = viewportTop() + scrollOffset;

        drawHeader(context, projection, tracker, contentX(), y, CONTENT_W, HEADER_H);
        y += HEADER_H + CARD_GAP;

        drawStats(context, projection, contentX(), y, CONTENT_W, STATS_H);
        y += STATS_H + CARD_GAP;

        drawActivity(context, projection, mouseX, mouseY, contentX(), y, CONTENT_W, ACTIVITY_H);
        y += ACTIVITY_H + CARD_GAP;

        drawLanguage(context, projection, mouseX, mouseY, textColor, contentX(), y, CONTENT_W, LANGUAGE_H);
        y += LANGUAGE_H + CARD_GAP;

        drawClientInfo(context, projection, contentX(), y, CONTENT_W, CLIENT_H);
        y += CLIENT_H + CARD_GAP;

        drawChangelog(context, projection, contentX(), y, CONTENT_W, CHANGELOG_H);

        ScissorStack.disable();
    }

    // --- Секции ---

    private void drawCard(Matrix4f projection, float x, float y, float w, float h) {
        GuiRenderer.drawRoundedRect(projection, x, y, w, h, CARD_RADIUS, al(CsGuiStyle.MODULE_BG), false);
        GuiRenderer.drawOutline(projection, x, y, w, h, CARD_RADIUS, 1.0f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);
    }

    private void drawSectionLabel(GuiGraphics context, float x, float y, String key) {
        String title = TranslationManager.translate(key);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, title, x + CARD_PAD, y + 8f, 6.5f, al(CsGuiStyle.COL_DESIGN_LABEL), false);
    }

    private void drawKeyValue(GuiGraphics context, float x, float y, float w, String key, String value, float scale) {
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, key, x + CARD_PAD, y, scale, al(CsGuiStyle.COL_DESIGN_LABEL), false);

        float valueW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, value, scale);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, value, x + w - CARD_PAD - valueW, y, scale, al(CsGuiStyle.COL_DESIGN_VALUE), false);
    }

    private void drawHeader(GuiGraphics context, Matrix4f projection,
                            ActivityTracker tracker, float x, float y, float w, float h) {
        drawCard(projection, x, y, w, h);

        // Аватар
        float avatarSize = 22.5f;
        float avatarX = x + CARD_PAD;
        float avatarY = y + 9f;

        GuiRenderer.drawRoundedRect(projection, avatarX - 1f, avatarY - 1f, avatarSize + 2f, avatarSize + 2f, 11f, al(CsGuiStyle.COL_DESIGN_BG), false);
        GuiRenderer.drawOutline(projection, avatarX - 1f, avatarY - 1f, avatarSize + 2f, avatarSize + 2f, 11f, 1.0f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);

        drawAvatar(context, projection, tracker, avatarX, avatarY, avatarSize);

        // Имя + роль
        String discordName = LookStarClient.getInstance().getDiscordAvatarService().getDiscordUsername();
        String name = (discordName != null && !discordName.isEmpty()) ? discordName : ClientUserProfile.getUsername();
        String role = ClientUserProfile.getUserRole();

        float nameX = avatarX + avatarSize + 8f;
        float nameY = y + 10f;
        float nameSize = 9f;
        float nameW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, name, nameSize);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, name, nameX, nameY, nameSize, al(CsGuiStyle.COL_DESIGN_VALUE), false);

        float roleScale = 6.5f;
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, role, nameX + nameW + 6f, nameY + 1.5f, roleScale, al(CsGuiStyle.COL_DESIGN_LOGO_TEXT), false);

        // Дата первого запуска
        String sinceKey = tracker.getFirstSeenDayKey();
        String sinceDate = LocalDate.parse(sinceKey).format(DATE_FORMAT);
        String since = TranslationManager.format("lookstar.profile.since", sinceDate);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, since, nameX, nameY + 14f, 6f, al(CsGuiStyle.COL_DESIGN_LABEL), false);
    }

    private void drawAvatar(GuiGraphics context, Matrix4f projection, ActivityTracker tracker,
                            float x, float y, float size) {
        DiscordAvatarService avatar = LookStarClient.getInstance().getDiscordAvatarService();
        float progress = manager.getOpenProgress();

        if (avatar.isAnimated() && avatar.getGif() != null) {
            avatar.getGif().draw(x, y, size, size, progress);
        } else {
            Identifier avatarId = avatar.getAvatarIdentifier();
            if (avatarId != null) {
                int a = (int) (Math.clamp(progress, 0f, 1f) * 255) & 0xFF;
                int color = ColorUtil.withAlpha(0xFFFFFFFF, a);
                int[] colors = new int[]{color, color, color, color};

                GuiRenderer.drawRawTexture(avatarId, x, y, size, size, 0.0f, 0.0f, 1.0f, 1.0f, colors, new float[]{11f, 11f, 11f, 11f}, 1.0f);
                GuiRenderer.flushTextures();
            } else if (mc.player != null) {
                PlayerSkin skin = mc.getSkinManager().createLookup(mc.player.getGameProfile(), false).get();
                Identifier skinId = skin.body().texturePath();
                GuiRenderer.drawHead3D(context, x, y, size, skinId, 11f, al(0xFFFFFFFF), false);
            }
        }
    }

    private void drawStats(GuiGraphics context, Matrix4f projection, float x, float y, float w, float h) {
        drawCard(projection, x, y, w, h);
        drawSectionLabel(context, x, y, "lookstar.profile.stats");

        ActivityTracker tracker = tracker();

        String[] values = {
                String.valueOf(tracker.getTodayLaunchCount()),
                tracker.getFormattedTotalLaunches(),
                PlaytimeFormatter.toHoursAndMinutes(tracker.getTodayPlayedMillis()),
                PlaytimeFormatter.toHoursAndMinutes(tracker.getTotalPlayedMillis())
        };

        float rowY = y + 23f;
        for (int i = 0; i < STATS_KEYS.length; i++) {
            drawKeyValue(context, x, rowY, w, TranslationManager.translate(STATS_KEYS[i]), values[i], 7f);
            rowY += 12f;
        }
    }

    private void drawActivity(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY,
                              float x, float y, float w, float h) {
        drawCard(projection, x, y, w, h);
        drawSectionLabel(context, x, y, "lookstar.profile.activity");

        // Сетка: колонки — недели (слева старые), строки — дни недели (Пн..Вс)
        float gridW = GRID_WEEKS * STRIDE - CELL_GAP;
        float gridH = 7 * STRIDE - CELL_GAP;
        float gridX = x + CARD_PAD + DAY_LABEL_W;
        float gridY = y + 30f;

        LocalDate today = LocalDate.now(ZONE);
        LocalDate weekStart = today.plusDays(1).minusWeeks(GRID_WEEKS)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        ActivityTracker tracker = tracker();

        boolean ruLanguage = TranslationManager.getCurrentLanguage() == TranslationManager.Lang.RU_RU;
        Locale locale = ruLanguage ? Locale.forLanguageTag("ru") : Locale.ENGLISH;

        // Подписи дней слева: Пн / Ср / Пт
        for (int i = 0; i < LABELED_ROWS.length; i++) {
            float rowY = gridY + LABELED_ROWS[i] * STRIDE + 1f;
            String label = TranslationManager.translate(LABELED_KEYS[i]);
            float labelWidth = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, label, 6f);
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, label,
                    gridX - labelWidth - 4f, rowY, 6f, al(CsGuiStyle.COL_TEXT_MUTED), false);
        }

        // Подписи месяцев над колонками (там, где внутри колонки 1-е число месяца)
        String[] monthLabels = monthLabelsFor(weekStart, today, locale);

        String hoveredInfo = null;
        boolean someHovered = false;

        for (int week = 0; week < GRID_WEEKS; week++) {
            String monthLabel = monthLabels[week];
            if (monthLabel != null) {
                float monthW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, monthLabel, 5.5f);
                float labelX = gridX + week * STRIDE + (STRIDE - CELL_GAP - monthW) / 2f;
                MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, monthLabel,
                        labelX, y + 20f, 5.5f, al(CsGuiStyle.COL_TEXT_MUTED), false);
            }

            for (int day = 0; day < 7; day++) {
                LocalDate date = weekStart.plusDays(week * 7L + day);
                if (date.isAfter(today)) continue;

                float cellX = gridX + week * STRIDE;
                float cellY = gridY + day * STRIDE;

                long millis = tracker.getPlayedMillisOn(date);
                int level = levelOf(millis);

                int color = LEVEL_COLORS[level];
                GuiRenderer.drawRoundedRect(projection, cellX, cellY, CELL, CELL, 2f, al(color), false);

                boolean isToday = date.isEqual(today);
                boolean hovered = mouseX >= cellX && mouseX <= cellX + CELL && mouseY >= cellY && mouseY <= cellY + CELL;
                if (hovered) {
                    someHovered = true;
                    int launches = tracker.getLaunchCountOn(date);
                    String dateText = date.format(DATE_FORMAT);
                    String timeText = PlaytimeFormatter.toHoursAndMinutes(millis);

                    if (millis <= 0L) {
                        hoveredInfo = dateText + " · " + TranslationManager.translate("lookstar.profile.activity.day.empty");
                    } else if (launches > 0) {
                        hoveredInfo = dateText + " — " + timeText + " · " + TranslationManager.format("lookstar.profile.activity.launches.short", launches);
                    } else {
                        hoveredInfo = dateText + " — " + timeText;
                    }
                }
                if (isToday) {
                    GuiRenderer.drawOutline(projection, cellX - 1f, cellY - 1f, CELL + 2f, CELL + 2f, 2.5f, 1.0f, al(CsGuiStyle.COL_DESIGN_VALUE), false);
                }
            }
        }

        // Нижняя строка: слева информация о дне, справа легенда "Меньше ... Больше"
        float bottomY = gridY + gridH + 8f;
        if (someHovered) {
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, hoveredInfo, x + CARD_PAD, bottomY + 1f, 6.5f, al(CsGuiStyle.COL_DESIGN_VALUE), false);
        } else {
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, today.format(DATE_FORMAT) + " — " + PlaytimeFormatter.toHoursAndMinutes(tracker.getTodayPlayedMillis()),
                    x + CARD_PAD, bottomY + 1f, 6.5f, al(CsGuiStyle.COL_DESIGN_LABEL), false);
        }
        drawLegend(context, projection, x + w - CARD_PAD, bottomY);
    }

    /** Подписи месяцев: короткое название месяца в колонке, где встречается 1-е число. */
    private String[] monthLabelsFor(LocalDate weekStart, LocalDate today, Locale locale) {
        String[] labels = new String[GRID_WEEKS];

        for (int week = 0; week < GRID_WEEKS; week++) {
            for (int day = 0; day < 7; day++) {
                LocalDate date = weekStart.plusDays(week * 7L + day);
                if (date.isAfter(today)) break;
                if (date.getDayOfMonth() == 1) {
                    labels[week] = date.getMonth().getDisplayName(TextStyle.SHORT, locale);
                    break;
                }
            }
        }
        return labels;
    }

    private int levelOf(long millis) {
        long minutes = Math.max(0L, millis) / 60_000L;
        if (minutes <= 0L) return 0;
        if (minutes < 30L) return 1;
        if (minutes < 90L) return 2;
        if (minutes < 180L) return 3;
        return 4;
    }

    private void drawLegend(GuiGraphics context, Matrix4f projection, float rightX, float y) {
        String less = TranslationManager.translate("lookstar.profile.activity.less");
        String more = TranslationManager.translate("lookstar.profile.activity.more");

        float scale = 6f;
        float squareSize = CELL - 1f;
        float squareGap = 2.5f;
        float squaresW = LEVEL_COLORS.length * squareSize + (LEVEL_COLORS.length - 1) * squareGap;
        float lessW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, less, scale);
        float moreW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, more, scale);
        float total = lessW + 5f + squaresW + 5f + moreW;

        float startX = rightX - total;

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, less, startX, y, scale, al(CsGuiStyle.COL_TEXT_MUTED), false);

        float sqX = startX + lessW + 5f;
        for (int level = 0; level < LEVEL_COLORS.length; level++) {
            GuiRenderer.drawRoundedRect(projection, sqX, y + 1f, squareSize, squareSize, 1.5f, al(LEVEL_COLORS[level]), false);
            sqX += squareSize + squareGap;
        }

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, more, sqX + 2f, y, scale, al(CsGuiStyle.COL_TEXT_MUTED), false);
    }

    private void drawLanguage(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY,
                              int textColor, float x, float y, float w, float h) {
        drawCard(projection, x, y, w, h);

        TranslationManager.Lang[] langs = TranslationManager.Lang.values();
        TranslationManager.Lang current = TranslationManager.getCurrentLanguage();

        float pillH = 18f;
        float pillGap = 8f;
        float pillW = (w - CARD_PAD * 2f - pillGap * (langs.length - 1)) / langs.length;
        float pillY = y + 20f;

        for (int i = 0; i < langs.length; i++) {
            TranslationManager.Lang lang = langs[i];
            boolean active = lang == current;

            float target = active ? 1f : 0f;
            pillAlphas[i] = AnimationMath.lerp(pillAlphas[i], target, 0.2f);
            if (Math.abs(pillAlphas[i] - target) < 0.01f) pillAlphas[i] = target;

            float pillX = x + CARD_PAD + i * (pillW + pillGap);
            int bg = ColorUtil.lerpColor(CsGuiStyle.MODULE_BG, CsGuiStyle.MODULE_ACTIVE_BG, pillAlphas[i]);

            GuiRenderer.drawRoundedRect(projection, pillX, pillY, pillW, pillH, 4f, al(bg), false);
            GuiRenderer.drawOutline(projection, pillX, pillY, pillW, pillH, 4f, 1.0f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);
            if (pillAlphas[i] > 0.01f) {
                int accent = ColorUtil.withAlpha(CsGuiStyle.COL_DESIGN_LOGO_ICON, (int) (pillAlphas[i] * manager.getOpenProgress() * 255f) & 0xFF);
                GuiRenderer.drawOutline(projection, pillX, pillY, pillW, pillH, 4f, 1.0f, accent, false);
            }

            String label = lang.displayName;
            float labelW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, label, 7f);
            int labelColor = ColorUtil.lerpColor(CsGuiStyle.COL_TEXT_MUTED, textColor, pillAlphas[i]);
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, label, pillX + (pillW - labelW) / 2f, pillY + 5.5f, 7f, al(labelColor), false);

            pillBounds[i][0] = pillX;
            pillBounds[i][1] = pillY;
            pillBounds[i][2] = pillW;
            pillBounds[i][3] = pillH;
        }
    }

    private void drawClientInfo(GuiGraphics context, Matrix4f projection, float x, float y, float w, float h) {
        drawCard(projection, x, y, w, h);
        drawSectionLabel(context, x, y, "lookstar.profile.client");

        drawKeyValue(context, x, y + 23f, w, TranslationManager.translate("lookstar.profile.build"), "26.08.2026", 7f);
        drawKeyValue(context, x, y + 35f, w, TranslationManager.translate("lookstar.profile.modules"),
                String.valueOf(LookStarClient.getInstance().getModuleRegistry().getModules().size()), 7f);
        drawKeyValue(context, x, y + 47f, w, TranslationManager.translate("lookstar.profile.days"),
                String.valueOf(tracker().getTrackedDayCount()), 7f);
    }

    private void drawChangelog(GuiGraphics context, Matrix4f projection, float x, float y, float w, float h) {
        drawCard(projection, x, y, w, h);
        drawSectionLabel(context, x, y, "lookstar.profile.changelog");

        float rowY = y + 22f;
        for (String key : CHANGELOG_KEYS) {
            String entry = TranslationManager.translate(key);
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, entry, x + CARD_PAD, rowY, 6.5f, al(CsGuiStyle.COL_DESIGN_VALUE), false);
            rowY += 11f;
        }
    }

    // --- Взаимодействие ---

    @Override
    public void mouseClicked(float mouseX, float mouseY, int button) {
        if (button != 0 || !isProfileOpen()) return;
        if (mouseY < viewportTop() || mouseY > viewportBottom()) return;

        TranslationManager.Lang[] langs = TranslationManager.Lang.values();
        for (int i = 0; i < langs.length; i++) {
            float px = pillBounds[i][0];
            float py = pillBounds[i][1];
            float pw = pillBounds[i][2];
            float ph = pillBounds[i][3];

            if (mouseX >= px && mouseX <= px + pw && mouseY >= py && mouseY <= py + ph) {
                if (TranslationManager.getCurrentLanguage() != langs[i]) {
                    TranslationManager.setLanguage(langs[i]);
                }
                return;
            }
        }
    }

    @Override
    public void mouseScrolled(float mouseX, float mouseY, double amount) {
        if (!isProfileOpen()) return;
        if (mouseY < viewportTop() || mouseY > viewportBottom()) return;
        if (mouseX < contentX() - 2f || mouseX > contentX() + CONTENT_W + 2f) return;

        targetScrollOffset = Math.clamp(targetScrollOffset + (float) (amount * SCROLL_STEP), -maxScroll, 0f);
    }
}
