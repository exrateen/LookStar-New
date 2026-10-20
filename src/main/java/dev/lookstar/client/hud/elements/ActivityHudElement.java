package dev.lookstar.client.hud.elements;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.hud.HudColors;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.util.activity.ActivityTracker;
import dev.lookstar.client.util.activity.DailyActivityLog;
import dev.lookstar.client.util.activity.PlaytimeFormatter;
import dev.lookstar.client.util.color.ColorUtil;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Отладочный HUD поверх {@link ActivityTracker}: показывает, что именно
 * трекер записывает на диск — счётчик запусков, плейтайм, состояние текущей
 * сессии. Нужен, чтобы убедиться, что данные вообще пишутся и считаются
 * правильно.
 */
@ModuleMetadata(name = "ActivityHUD", description = "Отладка: запуски, плейтайм, сессия", category = ModuleCategory.HUD)
public class ActivityHudElement extends HudElement {

    private static final float PAD = 8f;
    private static final float RADIUS = 6f;
    private static final float HEADER_SIZE = 7f;
    private static final float KEY_SIZE = 6.5f;
    private static final float VALUE_SIZE = 7f;
    private static final float ROW_GAP = 5.5f;
    private static final float KEY_VALUE_GAP = 10f;
    private static final float HEADER_GAP = 5f;
    private static final float MIN_WIDTH = 130f;
    private static final float DOT_SIZE = 3f;

    private static final int SESSION_ON = 0xFF5BE07A;
    private static final int SESSION_OFF = 0xFF6A6A80;

    private final BooleanSetting showTodayLaunches = new BooleanSetting("Запуски: сегодня", true);
    private final BooleanSetting showTotalLaunches = new BooleanSetting("Запуски: всего", true);
    private final BooleanSetting showTodayPlaytime = new BooleanSetting("Плейтайм: сегодня", true);
    private final BooleanSetting showTotalPlaytime = new BooleanSetting("Плейтайм: всего", true);
    private final BooleanSetting showSession = new BooleanSetting("Текущая сессия", true);
    private final BooleanSetting showDays = new BooleanSetting("Дней в логе", true);

    private final NumberSetting textScale = new NumberSetting("Масштаб", 50, 100, 300);

    private final List<Row> rows = new ArrayList<>();

    public ActivityHudElement() {
        super(10f, 60f, 170f, 80f);
        addSettings(showTodayLaunches, showTotalLaunches, showTodayPlaytime, showTotalPlaytime, showSession, showDays, textScale);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        startFadeIn();
    }

    @Override
    public void onDisable() {
        startFadeOut();
    }

    @SubscribeEvent
    public void onRender2D(HudRenderEvent event) {
        if (handleFade()) return;
        if (mc.options.hideGui) return;
        if (!LookStarClient.isInitialized()) return;

        ActivityTracker tracker = LookStarClient.getInstance().getActivityTracker();
        if (tracker == null) return;

        float alpha = getFadeAlpha();
        if (alpha <= 0.01f) return;

        GuiGraphics ctx = event.getContext();
        updateDrag(ctx);

        rows.clear();
        buildRows(tracker);

        if (rows.isEmpty()) return;

        float scale = textScale.getValue() / 100f;
        float headerSize = HEADER_SIZE * scale;
        float keySize = KEY_SIZE * scale;
        float valueSize = VALUE_SIZE * scale;
        float rowGap = ROW_GAP * scale;

        float contentW = 0f;
        for (Row row : rows) {
            contentW = Math.max(contentW, width(row.key(), keySize) + KEY_VALUE_GAP + width(row.value(), valueSize));
        }
        float boxW = Math.max(MIN_WIDTH, contentW + PAD * 2f);
        float boxH = PAD * 2f + headerSize + HEADER_GAP + rows.size() * rowGap - (rowGap - valueSize);

        drag.setWidth(boxW);
        drag.setHeight(boxH);

        int bg = ColorUtil.reAlphaInt(HudColors.BG, (int) (240 * alpha));
        int border = ColorUtil.reAlphaInt(HudColors.BORDER, (int) (255 * alpha));
        int headerColor = ColorUtil.reAlphaInt(HudColors.MUTED, (int) (255 * alpha));
        int keyColor = ColorUtil.reAlphaInt(HudColors.MUTED, (int) (255 * alpha));
        int textColor = ColorUtil.reAlphaInt(HudColors.TEXT, (int) (255 * alpha));

        float x = drag.getX();
        float y = drag.getY();

        GuiRenderer.drawRoundedRect(ctx, x, y, boxW, boxH, RADIUS, bg, false);
        GuiRenderer.drawOutline(ctx, x, y, boxW, boxH, RADIUS, 0.6f, border, false);

        MsdfTextRenderer.text(ctx, MsdfTextRenderer.ROUNDBOLD, "ACTIVITY", x + PAD, y + PAD, headerSize, headerColor, false);

        float dotY = y + PAD + headerSize * 0.5f - DOT_SIZE * 0.5f;
        int dotColor = ColorUtil.reAlphaInt(tracker.isSessionRunning() ? SESSION_ON : SESSION_OFF, (int) (255 * alpha));
        GuiRenderer.drawRoundedRect(ctx, x + boxW - PAD - DOT_SIZE, dotY, DOT_SIZE, DOT_SIZE, DOT_SIZE * 0.5f, dotColor, false);

        float rowY = y + PAD + headerSize + HEADER_GAP;
        for (Row row : rows) {
            MsdfTextRenderer.text(ctx, MsdfTextRenderer.ROUNDBOLD, row.key(), x + PAD, rowY, keySize, keyColor, false);
            int valueColor = row.color() != null ? ColorUtil.reAlphaInt(row.color(), (int) (255 * alpha)) : textColor;

            float valueW = width(row.value(), valueSize);
            MsdfTextRenderer.text(ctx, MsdfTextRenderer.ROUNDBOLD, row.value(), x + boxW - PAD - valueW, rowY, valueSize, valueColor, false);
            rowY += rowGap;
        }
    }

    private void buildRows(ActivityTracker tracker) {
        String noData = TranslationManager.translatePresent("lookstar.hud.activity.no_data", "нет данных");

        if (showTodayLaunches.isEnabled()) {
            DailyActivityLog today = tracker.getToday();
            boolean measured = today.hasLaunchData();
            rows.add(new Row(
                    TranslationManager.translatePresent("lookstar.hud.activity.launches_today", "Запуски: сегодня"),
                    measured ? String.valueOf(today.launchCount()) : noData,
                    measured ? null : SESSION_OFF));
        }
        if (showTotalLaunches.isEnabled()) {
            String total = String.valueOf(tracker.getTotalLaunchCount());
            rows.add(new Row(
                    TranslationManager.translatePresent("lookstar.hud.activity.launches_total", "Запуски: всего"),
                    total,
                    null));
        }
        if (showTodayPlaytime.isEnabled()) {
            rows.add(new Row(
                    TranslationManager.translatePresent("lookstar.hud.activity.playtime_today", "Плейтайм: сегодня"),
                    PlaytimeFormatter.toHoursAndMinutes(tracker.getTodayPlayedMillis()),
                    null));
        }
        if (showTotalPlaytime.isEnabled()) {
            rows.add(new Row(
                    TranslationManager.translatePresent("lookstar.hud.activity.playtime_total", "Плейтайм: всего"),
                    tracker.getFormattedTotalPlaytime(),
                    null));
        }
        if (showSession.isEnabled()) {
            rows.add(tracker.isSessionRunning()
                    ? new Row(
                            TranslationManager.translatePresent("lookstar.hud.activity.session", "Сессия"),
                            PlaytimeFormatter.toHoursAndMinutes(tracker.getTodayPlayedMillis()),
                            SESSION_ON)
                    : new Row(
                            TranslationManager.translatePresent("lookstar.hud.activity.session", "Сессия"),
                            noData,
                            null));
        }
        if (showDays.isEnabled()) {
            rows.add(new Row(
                    TranslationManager.translatePresent("lookstar.hud.activity.days_in_log", "Дней в логе"),
                    String.valueOf(tracker.getTrackedDayCount()),
                    null));
        }
    }

    private static float width(String text, float size) {
        float measured = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, text, size);
        return measured > 0.01f ? measured : text.length() * size * 0.55f;
    }

    private record Row(String key, String value, Integer color) {
    }
}
