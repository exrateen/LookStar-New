package dev.lookstar.client.hud.elements;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.impl.utilities.StreamerModeModule;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.render.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.service.ClientUserProfile;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import net.minecraft.client.gui.GuiGraphics;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

@ModuleMetadata(name = "Watermark", description = "Figma-style watermark", category = ModuleCategory.HUD)
public class WatermarkElement extends HudElement {

    private static final int DEFAULT_X      = 10;
    private static final int DEFAULT_Y      = 10;
    private static final int DEFAULT_WIDTH  = 250;
    private static final int DEFAULT_HEIGHT = 48;

    private static final int COLOR_BG       = new Color(19, 17, 31, 255).getRGB();
    private static final int COLOR_LINE     = new Color(42, 37, 70, 255).getRGB();
    private static final int COLOR_BORDER   = new Color(30, 30, 30, 255).getRGB();
    private static final int COLOR_ICON     = new Color(132, 123, 217, 255).getRGB();
    private static final int COLOR_TEXT     = new Color(255, 255, 255, 255).getRGB();
    private static final int COLOR_MUTED    = new Color(90, 90, 110, 255).getRGB();

    private final Animation moduleFade = new Animation(350, Easing.CUBIC_IN_OUT);

    // Храним состояние каждого элемента для анимации
    private final AnimatedHudItem itemUser = new AnimatedHudItem("q");
    private final AnimatedHudItem itemFps = new AnimatedHudItem("i");
    private final AnimatedHudItem itemPing = new AnimatedHudItem("s");
    private final AnimatedHudItem itemCoords = new AnimatedHudItem("t");
    private final AnimatedHudItem itemBps = new AnimatedHudItem("a");

    public WatermarkElement() {
        super(DEFAULT_X, DEFAULT_Y, DEFAULT_WIDTH, DEFAULT_HEIGHT);
        addSettings(
                new BooleanSetting("Пользователь", true),
                new BooleanSetting("FPS", true),
                new BooleanSetting("Пинг", true),
                new BooleanSetting("Координаты", true),
                new BooleanSetting("Скорость (BPS)", true)
        );
    }

    @SubscribeEvent
    public void onRender2D(HudRenderEvent event) {
        if (mc.player == null) moduleFade.reverse();
        else moduleFade.start();

        float alpha = (float) moduleFade.getOutput();
        if (alpha <= 0.01f) return;

        GuiGraphics ctx = event.getContext();
        updateDrag(ctx);

        float x = drag.getX();
        float y = drag.getY();

        int bg = modifyAlpha(COLOR_BG, (int) (240 * alpha));
        int border = modifyAlpha(COLOR_BORDER, (int) (255 * alpha));
        int line = modifyAlpha(COLOR_LINE, (int) (255 * alpha));
        int iconColor = modifyAlpha(COLOR_ICON, (int) (255 * alpha));
        int textColor = modifyAlpha(COLOR_TEXT, (int) (255 * alpha));
        int mutedColor = modifyAlpha(COLOR_MUTED, (int) (255 * alpha));

        // Обновляем значения во внутренних объектах
        boolean showUser = getBool("Пользователь");
        if (showUser) itemUser.update(ClientUserProfile.getUsername());

        boolean showFps = getBool("FPS");
        if (showFps) itemFps.update(mc.getFps() + "fps");

        boolean showPing = getBool("Пинг") && mc.getConnection() != null && mc.player != null;
        if (showPing) {
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            itemPing.update((info != null) ? info.getLatency() + "ms" : "--ms");
        }

        // В методе onRender2D вашего WatermarkElement:

        boolean showCoords = getBool("Координаты") && mc.player != null;
        if (showCoords) {
            // Получаем состояние модуля
            var streamerModule = LookStarClient.getInstance().getModuleRegistry().getModule(StreamerModeModule.class);
            boolean isStreamerModeActive = streamerModule != null && streamerModule.isState() && streamerModule.hideCoords.isEnabled();

            if (isStreamerModeActive) {
                // Используем такой же формат, как у реальных координат, но со звездочками
                itemCoords.update("****, **, ****");
            } else {
                itemCoords.update(String.format("%.0f, %.0f, %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ()));
            }
        }
//        boolean showCoords = getBool("Координаты") && mc.player != null;
//        if (showCoords) {
//            itemCoords.update(String.format("%.0f, %.0f, %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ()));
//        }

        boolean showBps = getBool("Скорость (BPS)") && mc.player != null;
        if (showBps) {
            double deltaX = mc.player.getX() - mc.player.xo;
            double deltaZ = mc.player.getZ() - mc.player.zo;
            double speed = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ) * 20;
            itemBps.update(String.format("%.2fbps", speed));
        }

        float currentY = y;

        // Строка 1
        List<AnimatedHudItem> row1Items = new ArrayList<>();
        if (showUser) row1Items.add(itemUser);
        if (showFps) row1Items.add(itemFps);
        if (showPing) row1Items.add(itemPing);

        if (!row1Items.isEmpty()) {
            drawFigmaRow(ctx, x, currentY, "h", row1Items, bg, border, line, iconColor, textColor, mutedColor);
            currentY += 24f; // Смещаем Y для следующей строки
        }

        // Строка 2
        List<AnimatedHudItem> row2Items = new ArrayList<>();
        if (showCoords) row2Items.add(itemCoords);
        if (showBps) row2Items.add(itemBps);

        if (!row2Items.isEmpty()) {
            drawFigmaRow(ctx, x, currentY, "g", row2Items, bg, border, line, iconColor, textColor, mutedColor);
        }
    }

    private void drawFigmaRow(GuiGraphics ctx, float x, float y, String mainIcon, List<AnimatedHudItem> items,
                              int bg, int border, int line, int iconColor, int textColor, int mutedColor) {

        float fontHeight = 7f;
        float rowHeight = 22f;

        float paddingLeftRight = 10f;
        float mainIconToLine   = 8f;
        float lineToFirstItem  = 8f;

        float fixedIconWidth   = 10f;
        float iconToTextGap    = 5f;
        float textToDotGap     = 9f;
        float dotToNextIconGap = 9f;

        float dotSize = 3.0f;
        float dotThickness = 1.5f;

        float contentWidth = paddingLeftRight;
        contentWidth += fixedIconWidth + mainIconToLine;
        contentWidth += 1f + lineToFirstItem;

        // ВАЖНО: Мы перешли на ROUNDBOLD для просчета ширины, т.к. RollingTextRenderer жестко использует этот шрифт
        for (int i = 0; i < items.size(); i++) {
            AnimatedHudItem item = items.get(i);
            float textW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, item.text, fontHeight);
            contentWidth += fixedIconWidth + iconToTextGap + textW;

            if (i < items.size() - 1) {
                contentWidth += textToDotGap + dotSize + dotToNextIconGap;
            }
        }
        contentWidth += paddingLeftRight;

        GuiRenderer.drawRoundedRect(ctx, x, y, contentWidth, rowHeight, 7, bg, false);
        GuiRenderer.drawOutline(ctx, x, y, contentWidth, rowHeight, 7, 0.0f, border, false);

        float curX = x + paddingLeftRight;

        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, mainIcon, curX - 2, y + 4f, 13f, iconColor, false);
        curX += fixedIconWidth + mainIconToLine;

        GuiRenderer.drawRoundedRect(ctx, curX, y + 1f, 1f, 20f, 0, line, false);
        curX += 1f + lineToFirstItem;

        for (int i = 0; i < items.size(); i++) {
            AnimatedHudItem item = items.get(i);
            float textW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, item.text, fontHeight);

            MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, item.iconCode, curX, y + 4f, 13f, iconColor, false);
            curX += fixedIconWidth + iconToTextGap;

            // Вызов анимации значений!
            if (RollingTextRenderer.draw(ctx, item.text, item.lastText, item.lastAnimStart, curX, y + 7f, fontHeight, 4.0F, textColor)) {
                item.lastText = item.text; // Когда анимация завершена, обновляем lastText
            }
            curX += textW;

            if (i < items.size() - 1) {
                curX += textToDotGap;

                float dotY = y + (rowHeight / 2f) - (dotSize / 2f) + 2;
                GuiRenderer.drawArc(ctx, curX, dotY, dotSize, dotThickness, 360f, 0f, mutedColor, false);

                curX += dotSize + dotToNextIconGap;
            }
        }
    }

    private boolean getBool(String name) {
        return getSettings().stream()
                .filter(s -> s instanceof BooleanSetting b && b.getName().equals(name))
                .map(s -> ((BooleanSetting) s).isEnabled())
                .findFirst()
                .orElse(false);
    }

    private int modifyAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    private static class AnimatedHudItem {
        String iconCode;
        String text = "";
        String lastText = "";
        long lastAnimStart;

        AnimatedHudItem(String iconCode) {
            this.iconCode = iconCode;
        }

        void update(String newText) {
            if (newText == null) return;

            // Если текст пустой (при запуске), устанавливаем его сразу, чтобы не было фантомной анимации при входе в мир
            if (this.text.isEmpty()) {
                this.text = newText;
                this.lastText = newText;
                this.lastAnimStart = System.currentTimeMillis();
                return;
            }

            // Если текст изменился, запоминаем старый и запускаем таймер
            if (!this.text.equals(newText)) {
                this.lastText = this.text;
                this.text = newText;
                this.lastAnimStart = System.currentTimeMillis();
            }
        }
    }
}

//package dev.lookstar.client.hud.elements;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.render.HudRenderEvent;
//import dev.lookstar.client.hud.core.HudElement;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.BooleanSetting;
//import dev.lookstar.client.render.GuiRenderer;
//import dev.lookstar.client.render.font.MsdfTextRenderer;
//import dev.lookstar.client.service.ClientUserProfile;
//import dev.lookstar.client.util.animation.Animation;
//import dev.lookstar.client.util.animation.Easing;
//import net.minecraft.client.gui.GuiGraphics;
//
//import java.awt.*;
//import java.util.ArrayList;
//import java.util.List;
//
//@ModuleMetadata(name = "Watermark", description = "Figma-style watermark", category = ModuleCategory.HUD)
//public class WatermarkElement extends HudElement {
//
//    private static final int DEFAULT_X      = 10;
//    private static final int DEFAULT_Y      = 10;
//    private static final int DEFAULT_WIDTH  = 250;
//    private static final int DEFAULT_HEIGHT = 48;
//
//    private static final int COLOR_BG       = new Color(19, 17, 31, 255).getRGB();
//    private static final int COLOR_LINE     = new Color(42, 37, 70, 255).getRGB();
//    private static final int COLOR_BORDER   = new Color(30, 30, 30, 255).getRGB();
//    private static final int COLOR_ICON     = new Color(132, 123, 217, 255).getRGB();
//    private static final int COLOR_TEXT     = new Color(255, 255, 255, 255).getRGB();
//    private static final int COLOR_MUTED    = new Color(90, 90, 110, 255).getRGB();
//
//    private final Animation moduleFade = new Animation(350, Easing.CUBIC_IN_OUT);
//
//    public WatermarkElement() {
//        super(DEFAULT_X, DEFAULT_Y, DEFAULT_WIDTH, DEFAULT_HEIGHT);
//        addSettings(
//                new BooleanSetting("Пользователь", true),
//                new BooleanSetting("FPS", true),
//                new BooleanSetting("Пинг", true),
//                new BooleanSetting("Координаты", true), // Новая настройка
//                new BooleanSetting("Скорость (BPS)", true)
//        );
//    }
//
//    @SubscribeEvent
//    public void onRender2D(HudRenderEvent event) {
//        if (mc.player == null) moduleFade.reverse();
//        else moduleFade.start();
//
//        float alpha = (float) moduleFade.getOutput();
//        if (alpha <= 0.01f) return;
//
//        GuiGraphics ctx = event.getContext();
//        updateDrag(ctx);
//
//        float x = drag.getX();
//        float y = drag.getY();
//
//        int bg = modifyAlpha(COLOR_BG, (int) (240 * alpha));
//        int border = modifyAlpha(COLOR_BORDER, (int) (255 * alpha));
//        int line = modifyAlpha(COLOR_LINE, (int) (255 * alpha));
//        int iconColor = modifyAlpha(COLOR_ICON, (int) (255 * alpha));
//        int textColor = modifyAlpha(COLOR_TEXT, (int) (255 * alpha));
//        int mutedColor = modifyAlpha(COLOR_MUTED, (int) (255 * alpha));
//
//        String user = getBool("Пользователь") ? ClientUserProfile.getUsername() : null;
//        String fps = getBool("FPS") ? mc.getFps() + "fps" : null;
//        String ping = null;
//        if (getBool("Пинг") && mc.getConnection() != null && mc.player != null) {
//            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
//            ping = (info != null) ? info.getLatency() + "ms" : "--ms";
//        }
//
//        String coords = null;
//        if (getBool("Координаты") && mc.player != null) {
//            coords = String.format("%.0f, %.0f, %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
//        }
//
//        String bps = null;
//        if (getBool("Скорость (BPS)") && mc.player != null) {
//            double deltaX = mc.player.getX() - mc.player.xo;
//            double deltaZ = mc.player.getZ() - mc.player.zo;
//            double speed = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ) * 20;
//            bps = String.format("%.2fbps", speed);
//        }
//
//        float currentY = y;
//
//        // Строка 1
//        List<HudItem> row1Items = new ArrayList<>();
//        if (user != null) row1Items.add(new HudItem("q", user));
//        if (fps != null)  row1Items.add(new HudItem("i", fps));
//        if (ping != null) row1Items.add(new HudItem("s", ping));
//
//        // Рендерим только если есть элементы
//        if (!row1Items.isEmpty()) {
//            drawFigmaRow(ctx, x, currentY, "h", row1Items, bg, border, line, iconColor, textColor, mutedColor);
//            currentY += 24f; // Смещаем Y для следующей строки
//        }
//
//        // Строка 2
//        List<HudItem> row2Items = new ArrayList<>();
//        if (coords != null) row2Items.add(new HudItem("t", coords));
//        if (bps != null)    row2Items.add(new HudItem("a", bps));
//
//        // Рендерим только если есть элементы
//        if (!row2Items.isEmpty()) {
//            drawFigmaRow(ctx, x, currentY, "g", row2Items, bg, border, line, iconColor, textColor, mutedColor);
//        }
//    }
//
//    private void drawFigmaRow(GuiGraphics ctx, float x, float y, String mainIcon, List<HudItem> items,
//                              int bg, int border, int line, int iconColor, int textColor, int mutedColor) {
//
//        float fontHeight = 7f;
//        float rowHeight = 22f;
//
//        float paddingLeftRight = 10f;
//        float mainIconToLine   = 8f;
//        float lineToFirstItem  = 8f;
//
//        float fixedIconWidth   = 10f;
//        float iconToTextGap    = 5f;
//        float textToDotGap     = 9f;
//        float dotToNextIconGap = 9f;
//
//        float dotSize = 3.0f;
//        float dotThickness = 1.5f;
//
//        // 1. Расчет ширины плашки
//        float contentWidth = paddingLeftRight;
//        contentWidth += fixedIconWidth + mainIconToLine;
//        contentWidth += 1f + lineToFirstItem;
//
//        for (int i = 0; i < items.size(); i++) {
//            HudItem item = items.get(i);
//            float textW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, item.text, fontHeight);
//            contentWidth += fixedIconWidth + iconToTextGap + textW;
//
//            if (i < items.size() - 1) {
//                contentWidth += textToDotGap + dotSize + dotToNextIconGap;
//            }
//        }
//        contentWidth += paddingLeftRight;
//
//        // 2. Фон и обводка
//        GuiRenderer.drawRoundedRect(ctx, x, y, contentWidth, rowHeight, 7, bg, false);
//        GuiRenderer.drawOutline(ctx, x, y, contentWidth, rowHeight, 7, 0.0f, border, false);
//
//        // 3. Вывод элементов
//        float curX = x + paddingLeftRight;
//
//        // Главное левое лого
//        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, mainIcon, curX - 2, y + 4f, 13f, iconColor, false);
//        curX += fixedIconWidth + mainIconToLine;
//
//        // Разделительная линия
//        GuiRenderer.drawRoundedRect(ctx, curX, y + 1f, 1f, 20f, 0, line, false);
//        curX += 1f + lineToFirstItem;
//
//        // Подэлементы
//        for (int i = 0; i < items.size(); i++) {
//            HudItem item = items.get(i);
//            float textW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, item.text, fontHeight);
//
//            // Иконка подэлемента
//            MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, item.iconCode, curX, y + 4f, 13f, iconColor, false);
//            curX += fixedIconWidth + iconToTextGap;
//
//            // Текст подэлемента
//            MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, item.text, curX, y + 7f, fontHeight, textColor, false);
//            curX += textW;
//
//            // Точка разделитель (Shader Arc)
//            if (i < items.size() - 1) {
//                curX += textToDotGap;
//
//                float dotY = y + (rowHeight / 2f) - (dotSize / 2f) + 2;
//                GuiRenderer.drawArc(ctx, curX, dotY, dotSize, dotThickness, 360f, 0f, mutedColor, false);
//
//                curX += dotSize + dotToNextIconGap;
//            }
//        }
//    }
//
//    private boolean getBool(String name) {
//        return getSettings().stream()
//                .filter(s -> s instanceof BooleanSetting b && b.getName().equals(name))
//                .map(s -> ((BooleanSetting) s).isEnabled())
//                .findFirst()
//                .orElse(false);
//    }
//
//    private int modifyAlpha(int color, int alpha) {
//        return (color & 0x00FFFFFF) | (alpha << 24);
//    }
//
//    private record HudItem(String iconCode, String text) {
//    }
//}
//
////package dev.lookstar.client.hud.elements;
////
////import dev.lookstar.client.event.SubscribeEvent;
////import dev.lookstar.client.event.payload.render.HudRenderEvent;
////import dev.lookstar.client.hud.core.HudElement;
////import dev.lookstar.client.module.api.ModuleCategory;
////import dev.lookstar.client.module.api.ModuleMetadata;
////import dev.lookstar.client.module.setting.impl.BooleanSetting;
////import dev.lookstar.client.module.setting.impl.KeyBindSetting;
////import dev.lookstar.client.render.GuiRenderer;
////import dev.lookstar.client.render.font.MsdfTextRenderer;
////import dev.lookstar.client.service.ClientUserProfile;
////import dev.lookstar.client.util.animation.Animation;
////import dev.lookstar.client.util.animation.Easing;
////import net.minecraft.client.gui.GuiGraphics;
////
////import java.awt.*;
////import java.time.LocalTime;
////import java.time.format.DateTimeFormatter;
////
////@ModuleMetadata(name = "Watermark", description = "Figma-style watermark", category = ModuleCategory.HUD)
////public class WatermarkElement extends HudElement {
////
////    private final Animation moduleFade = new Animation(350, Easing.CUBIC_IN_OUT);
////    public final KeyBindSetting bind = new KeyBindSetting("Switch Key", 0, true);
////
////    public WatermarkElement() {
////        super(10, 10, 250, 48);
////        addSettings(
////                new BooleanSetting("Пользователь", true),
////                new BooleanSetting("FPS", true),
////                new BooleanSetting("Пинг", true),
////                new BooleanSetting("Время", true),
////                new BooleanSetting("TPS", true),
////                bind
////        );
////    }
////
////    @SubscribeEvent
////    public void onRender2D(HudRenderEvent event) {
////        if (mc.player == null) moduleFade.reverse();
////        else moduleFade.start();
////
////        float alpha = (float) moduleFade.getOutput();
////        if (alpha <= 0.01f) return;
////
////        GuiGraphics ctx = event.getContext();
////        updateDrag(ctx);
////
////        float x = drag.getX();
////        float y = drag.getY();
////
////        boolean userB = getBool("Пользователь");
////        boolean fpsB = getBool("FPS");
////        boolean pingB = getBool("Пинг");
////        boolean timeB = getBool("Время");
////
////        String user = userB ? ClientUserProfile.getUsername() : null;
////        String fps = fpsB ? mc.getFps() + "fps" : null;
////        String time = timeB ? LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) : null;
////
////        String coords = mc.player != null
////                ? String.format("%.0f, %.0f, %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ())
////                : "";
////
////        String ping = null;
////
////        if (pingB && mc.getConnection() != null && mc.player != null) {
////            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
////
////            if (info != null) {
////                ping = info.getLatency() + "ms";
////            } else {
////                ping = "--ms";
////            }
////        }
////
////        String server = (mc.getConnection() != null && mc.getConnection().getServerData() != null)
////                ? mc.getConnection().getServerData().ip
////                : "Singleplayer";
////
////        int iconCol = new Color(132, 123, 217, (int) (255 * alpha)).getRGB();
////
////        // ===================== ROW 1 =====================
////        float curX = x;
////
////        drawStyledBlock(ctx, curX, y, "A", "LookStar", iconCol, alpha);
////        curX += getWidth("LookStar") + 6; // УВЕЛИЧИЛ ОТСТУП ОТ ЛОГО
////
////        float infoW = drawInfoRow(ctx, curX, y, alpha, user, fps, time);
////        curX += infoW;
////
////        // ===================== ROW 2 (КАК ТЫ ХОТЕЛ) =====================
////        curX = x;
////
////        drawStyledBlock(ctx, curX, y + 24, "B", server, white(alpha), alpha);
////        curX += getWidth(server) + 6;
////
////        drawStyledBlock(ctx, curX, y + 24, "C", coords, white(alpha), alpha);
////        curX += getWidth(coords) + 6;
////
////        if (pingB) {
////            drawStyledBlock(ctx, curX, y + 24, "D", ping, white(alpha), alpha);
////        }
////    }
////
////    // ===================== BLOCK =====================
////    private void drawStyledBlock(GuiGraphics ctx, float x, float y,
////                                 String icon, String text,
////                                 int textColor, float alpha) {
////
////        float padding = 8f;
////        float iconSpace = 16f;
////
////        float textWidth = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, text, 7f);
////        float totalW = iconSpace + textWidth + padding + 6f;
////
////        int a = (int) (255 * alpha);
////        int bg = new Color(0, 0, 0, (int) (195 * alpha)).getRGB();
////        int border = new Color(30, 30, 30, a).getRGB();
////        int iconCol = new Color(132, 123, 217, a).getRGB();
////
////        GuiRenderer.drawRoundedRect(ctx, x, y, totalW, 22f, 4, bg, false);
////        GuiRenderer.drawOutline(ctx, x, y, totalW, 22f, 4, 0.0f, border, false);
////
////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONS, icon, x + 5, y + 7, 7f, iconCol, false);
////
////        // separator
////        GuiRenderer.drawRoundedRect(ctx, x + 18, y + 5, 1, 12, 0, border, false);
////
////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, text, x + 24, y + 7, 7f, textColor, false);
////    }
////
////    // ===================== INFO ROW + SEPARATORS =====================
////    private float drawInfoRow(GuiGraphics ctx, float x, float y,
////                              float alpha, String user, String fps, String time) {
////
////        float padding = 8f;
////        float iconSpace = 16f;
////
////        float userW = user != null ? iconSpace + MsdfTextRenderer.width(MsdfTextRenderer.BOLD, user, 7f) : 0;
////        float fpsW = fps != null ? iconSpace + MsdfTextRenderer.width(MsdfTextRenderer.BOLD, fps, 7f) : 0;
////        float timeW = time != null ? iconSpace + MsdfTextRenderer.width(MsdfTextRenderer.BOLD, time, 7f) : 0;
////
////        float totalW = userW + fpsW + timeW + (padding * 4);
////
////        int a = (int) (255 * alpha);
////        int bg = new Color(0, 0, 0, (int) (195 * alpha)).getRGB();
////        int border = new Color(30, 30, 30, a).getRGB();
////        int iconCol = new Color(132, 123, 217, a).getRGB();
////
////        GuiRenderer.drawRoundedRect(ctx, x, y, totalW, 22f, 5, bg, false);
////        GuiRenderer.drawOutline(ctx, x, y, totalW, 22f, 5, 0.5f, border, false);
////
////        float cur = x + padding;
////
////        // USER
////        if (user != null) {
////            MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONS, "E", cur, y + 7, 8f, iconCol, false);
////            MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, user, cur + iconSpace - 3, y + 6, 7f,
////                    0xFFFFFFFF | (a << 24), false);
////            cur += userW + padding;
////
////            GuiRenderer.drawRoundedRect(ctx, cur - 4, y + 5, 1, 12, 0, border, false);
////        }
////
////        // FPS
////        if (fps != null) {
////            MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONS, "F", cur, y + 6, 9f, iconCol, false);
////            MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, fps, cur + iconSpace, y + 6, 7f,
////                    0xFFFFFFFF | (a << 24), false);
////            cur += fpsW + padding;
////
////            GuiRenderer.drawRoundedRect(ctx, cur - 4, y + 5, 1, 12, 0, border, false);
////        }
////
////        // TIME
////        if (time != null) {
////            MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONS, "G", cur, y + 6, 9f, iconCol, false);
////            MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, time, cur + iconSpace, y + 6, 7f,
////                    0xFFFFFFFF | (a << 24), false);
////        }
////
////        return totalW;
////    }
////
////    private float getWidth(String text) {
////        return 16f + MsdfTextRenderer.width(MsdfTextRenderer.BOLD, text, 7f) + 14f;
////    }
////
////    private int white(float alpha) {
////        return 0xFFFFFFFF | ((int) (255 * alpha) << 24);
////    }
////
////    private boolean getBool(String name) {
////        return getSettings().stream()
////                .filter(s -> s instanceof BooleanSetting b && b.getName().equals(name))
////                .map(s -> ((BooleanSetting) s).isEnabled())
////                .findFirst()
////                .orElse(false);
////    }
////}
////
//////package dev.lookstar.client.hud.elements;
//////
//////import dev.lookstar.client.event.SubscribeEvent;
//////import dev.lookstar.client.event.payload.render.HudRenderEvent;
//////import dev.lookstar.client.hud.core.HudElement;
//////import dev.lookstar.client.module.api.ModuleCategory;
//////import dev.lookstar.client.module.api.ModuleMetadata;
//////import dev.lookstar.client.module.setting.impl.BooleanSetting;
//////import dev.lookstar.client.render.GuiRenderer;
//////import dev.lookstar.client.render.font.MsdfTextRenderer;
//////import dev.lookstar.client.service.ClientUserProfile;
//////import dev.lookstar.client.service.TicksPerSecondTracker;
//////import dev.lookstar.client.util.animation.Animation;
//////import dev.lookstar.client.util.animation.Easing;
//////import net.minecraft.client.gui.GuiGraphics;
//////
//////import java.awt.*;
//////import java.time.LocalTime;
//////import java.time.format.DateTimeFormatter;
//////import java.util.Objects;
//////
//////@ModuleMetadata(name = "Watermark", description = "Figma-style watermark", category = ModuleCategory.HUD)
//////public class WatermarkHUD extends HudElement {
//////
//////    private final Animation moduleFade = new Animation(350, Easing.CUBIC_IN_OUT);
//////    private final BooleanSetting showUser = new BooleanSetting("Пользователь", true);
//////    private final BooleanSetting showFps = new BooleanSetting("FPS", true);
//////    private final BooleanSetting showPing = new BooleanSetting("Пинг", true);
//////    private final BooleanSetting showTime = new BooleanSetting("Время", true);
//////    private final BooleanSetting showTps = new BooleanSetting("TPS", true);
//////
//////    public WatermarkHUD() {
//////        super(10, 10, 250, 48); // Высота 48 (22 + 4 отступ + 22)
//////        addSettings(showUser, showFps, showPing, showTime, showTps);
//////    }
//////
//////    @SubscribeEvent
//////    public void onRender2D(HudRenderEvent event) {
//////        if (mc.player == null) { moduleFade.reverse(); } else { moduleFade.start(); }
//////        float alpha = (float) moduleFade.getOutput();
//////        if (alpha <= 0.01f) return;
//////
//////        GuiGraphics ctx = event.getContext();
//////        updateDrag(ctx);
//////
//////        float x = drag.getX();
//////        float y = drag.getY();
//////
//////        String user = ClientUserProfile.getUsername();
//////        String fps = mc.getFps() + "fps";
//////        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
//////        String coords = String.format("%.0f, %.0f, %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
//////        String tps = String.format("%.1f", TicksPerSecondTracker.getInstance().getTps()) + "tps";
//////        String ping = mc.getConnection() != null ? Objects.requireNonNull(mc.getConnection().getPlayerInfo(mc.player.getUUID())).getLatency() + "ms" : "0ms";
//////
//////        // Ряд 1
//////        float curX = x;
//////        int iconCol = new Color(132, 123, 217, (int)(255 * alpha)).getRGB(); // Цвет иконок
//////
//////// LookStar теперь будет цветом иконки
//////        curX += drawStyledBlock(ctx, curX, y, "A", "LookStar", iconCol, alpha);
//////        curX += 3;
//////        curX += drawInfoRow(ctx, curX, y, alpha, user, fps, time);
//////
//////// Ряд 2 (остальные блоки оставляем белыми)
//////        curX = x;
//////        curX += drawStyledBlock(ctx, curX, y + 26, "B", "play2.funtime.su", 0xFFFFFFFF | ((int)(255 * alpha) << 24), alpha);
//////        curX += 3;
//////        curX += drawStyledBlock(ctx, curX, y + 26, "C", tps, 0xFFFFFFFF | ((int)(255 * alpha) << 24), alpha);
//////        curX += 3;
//////        curX += drawStyledBlock(ctx, curX, y + 26, "D", ping, 0xFFFFFFFF | ((int)(255 * alpha) << 24), alpha);
//////    }
//////
//////    private float drawStyledBlock(GuiGraphics ctx, float x, float y, String icon, String text, int textColor, float alpha) {
//////        float padding = 8f;
//////        float iconSpace = 16f;
//////
//////        float textWidth = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, text, 7f);
//////        float totalW = iconSpace + textWidth + padding + 6f;
//////
//////        int a = (int)(255 * alpha);
//////        int bg = new Color(0, 0, 0, (int)(170 * alpha)).getRGB();
//////        int border = new Color(30, 30, 30, a).getRGB();
//////        int iconCol = new Color(132, 123, 217, a).getRGB();
//////
//////        GuiRenderer.drawRoundedRect(ctx, x, y, totalW, 22f, 4, bg, false);
//////        GuiRenderer.drawOutline(ctx, x, y, totalW, 22f, 4, 0.0f, border, false);
//////
//////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONS, icon, x + 5, y + 7, 7f, iconCol, false);
//////        GuiRenderer.drawRoundedRect(ctx, x + 18, y + 5, 1, 12, 0, border, false);
//////
//////        // Используем переданный цвет текста
//////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, text, x + 24, y + 7, 7f, textColor, false);
//////
//////        return totalW;
//////    }
//////
//////    private float drawInfoRow(GuiGraphics ctx, float x, float y, float alpha, String user, String fps, String time) {
//////        float padding = 8f; // Внутренний отступ текста от краев
//////        float iconSpace = 16f; // Место под иконку
//////
//////        // Вычисляем ширину каждого сегмента динамически
//////        float userW = iconSpace + MsdfTextRenderer.width(MsdfTextRenderer.BOLD, user, 7f);
//////        float fpsW = iconSpace + MsdfTextRenderer.width(MsdfTextRenderer.BOLD, fps, 7f);
//////        float timeW = iconSpace + MsdfTextRenderer.width(MsdfTextRenderer.BOLD, time, 7f);
//////
//////        // Общая ширина = сумма ширин + отступы между ними
//////        float totalW = userW + fpsW + timeW + (padding * 4);
//////
//////        int a = (int)(255 * alpha);
//////        int bg = new Color(0, 0, 0, (int)(170 * alpha)).getRGB();
//////        int border = new Color(30, 30, 30, a).getRGB();
//////        int iconCol = new Color(132, 123, 217, a).getRGB();
//////
//////        GuiRenderer.drawRoundedRect(ctx, x, y, totalW, 22f, 5, bg, false);
//////        GuiRenderer.drawOutline(ctx, x, y, totalW, 22f, 5, 0.5f, border, false);
//////
//////        float cur = x + padding;
//////
//////        // User
//////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONS, "E", cur, y + 7, 8f, iconCol, false);
//////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, user, cur + iconSpace - 3, y + 6, 7f, 0xFFFFFFFF | (a << 24), false);
//////        cur += userW + padding;
//////        GuiRenderer.drawRoundedRect(ctx, cur - (padding/2f), y + 5, 1, 12, 0, border, false);
//////
//////        // FPS
//////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONS, "F", cur, y + 6, 9f, iconCol, false);
//////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, fps, cur + iconSpace, y + 6, 7f, 0xFFFFFFFF | (a << 24), false);
//////        cur += fpsW + padding;
//////        GuiRenderer.drawRoundedRect(ctx, cur - (padding/2f), y + 5, 1, 12, 0, border, false);
//////
//////        // Time
//////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONS, "G", cur, y + 6, 9f, iconCol, false);
//////        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, time, cur + iconSpace, y + 6, 7f, 0xFFFFFFFF | (a << 24), false);
//////
//////        return totalW;
//////    }
//////    }
////////package dev.lookstar.client.hud.elements;
////////
////////import dev.lookstar.client.event.SubscribeEvent;
////////import dev.lookstar.client.event.payload.render.HudRenderEvent;
////////import dev.lookstar.client.gui.clickgui.ClickGuiStyle;
////////import dev.lookstar.client.hud.core.HudElement;
////////import dev.lookstar.client.module.api.ModuleCategory;
////////import dev.lookstar.client.module.api.ModuleMetadata;
////////import dev.lookstar.client.module.setting.impl.BooleanSetting;
////////import dev.lookstar.client.render.GuiRenderer;
////////import dev.lookstar.client.render.font.MsdfTextRenderer;
////////import dev.lookstar.client.service.ClientUserProfile;
////////import dev.lookstar.client.service.TicksPerSecondTracker;
////////import dev.lookstar.client.util.animation.Animation;
////////import dev.lookstar.client.util.animation.Easing;
////////import net.minecraft.client.gui.GuiGraphics;
////////import net.minecraft.client.multiplayer.PlayerInfo;
////////
////////import java.time.LocalTime;
////////import java.time.format.DateTimeFormatter;
////////
////////@ModuleMetadata(name = "Watermark", description = "Показывает информацию о клиенте, FPS и состоянии игры", category = ModuleCategory.HUD)
////////public class WatermarkHUD extends HudElement {
////////
////////    private final Animation moduleFade = new Animation(350, Easing.CUBIC_IN_OUT);
////////
////////    private final BooleanSetting showLogo = new BooleanSetting("Логотип", true);
////////    private final BooleanSetting showUser = new BooleanSetting("Пользователь", true);
////////    private final BooleanSetting showFps = new BooleanSetting("FPS", true);
////////    private final BooleanSetting showPing = new BooleanSetting("Пинг", true);
////////    private final BooleanSetting showTime = new BooleanSetting("Время", true);
////////    private final BooleanSetting showTps = new BooleanSetting("TPS", true);
////////
////////    private String lastFps = "", oldFps = "";
////////    private long fpsAnimStart;
////////    private String lastTime = "", oldTime = "";
////////    private long timeAnimStart;
////////    private String lastTps = "", oldTps = "";
////////    private long tpsAnimStart;
////////    private String lastPing = "", oldPing = "";
////////    private long pingAnimStart;
////////
////////    public WatermarkHUD() {
////////        super(5, 5, 200, 20);
////////        addSettings(showLogo, showUser, showFps, showPing, showTime, showTps);
////////    }
////////
////////    @SubscribeEvent
////////    public void onRender2D(HudRenderEvent event) {
////////        if (mc.player == null) {
////////            moduleFade.reverse();
////////            return;
////////        } else {
////////            moduleFade.start();
////////        }
////////
////////        float alpha = (float) moduleFade.getOutput();
////////        if (alpha <= 0.001f) return;
////////
////////        GuiGraphics context = event.getContext();
////////        updateDrag(context);
////////
////////        String username = ClientUserProfile.getUsername();
////////        String fps = String.valueOf(mc.getFps());
////////        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
////////        String tps = String.format("%.1f", TicksPerSecondTracker.getInstance().getTps());
////////
////////        PlayerInfo playerInfo = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
////////        String ping = playerInfo != null ? String.valueOf(playerInfo.getLatency()) : "0";
////////
////////        updateAnimations(fps, time, tps, ping);
////////
////////        float fontSize = 8.8f;
////////        float iconSize = 8.8f;
////////
////////
////////        float contentW = 0;
////////        float sidePadding = 8f;
////////        float spacing = 12f;
////////        boolean isFirst = true;
////////
////////        if (showUser.isEnabled()) {
////////            contentW += MsdfTextRenderer.width(MsdfTextRenderer.HUDICONS, "R", iconSize) + 4 + MsdfTextRenderer.width(MsdfTextRenderer.BOLD, username, fontSize);
////////            isFirst = false;
////////        }
////////        if (showFps.isEnabled()) {
////////            if (!isFirst) contentW += spacing;
////////            contentW += MsdfTextRenderer.width(MsdfTextRenderer.HUDICONS, "O", iconSize) + 4 + MsdfTextRenderer.width(MsdfTextRenderer.BOLD, fps, fontSize) + 4 + MsdfTextRenderer.width(MsdfTextRenderer.BOLD, "fps", fontSize);
////////            isFirst = false;
////////        }
////////        if (showPing.isEnabled()) {
////////            if (!isFirst) contentW += spacing;
////////            contentW += MsdfTextRenderer.width(MsdfTextRenderer.HUDICONS, "N", iconSize) + 4 + MsdfTextRenderer.width(MsdfTextRenderer.BOLD, ping, fontSize) + 4 + MsdfTextRenderer.width(MsdfTextRenderer.BOLD, "ms", fontSize);
////////            isFirst = false;
////////        }
////////        if (showTime.isEnabled()) {
////////            if (!isFirst) contentW += spacing;
////////            contentW += MsdfTextRenderer.width(MsdfTextRenderer.HUDICONS, "W", iconSize) + 4 + MsdfTextRenderer.width(MsdfTextRenderer.BOLD, time, fontSize);
////////            isFirst = false;
////////        }
////////        if (showTps.isEnabled()) {
////////            if (!isFirst) contentW += spacing;
////////            contentW += MsdfTextRenderer.width(MsdfTextRenderer.HUDICONS, "P", iconSize) + 4 + MsdfTextRenderer.width(MsdfTextRenderer.BOLD, tps, fontSize) + 4 + MsdfTextRenderer.width(MsdfTextRenderer.BOLD, "tps", fontSize);
////////        }
////////
////////        float plateW = contentW + (sidePadding * 2);
////////        drag.setWidth(showLogo.isEnabled() ? 25 + plateW : plateW);
////////        drag.setHeight(20);
////////
////////        float x = drag.getX();
////////        float y = drag.getY();
////////        int a = (int) (255 * alpha);
////////
////////        int[] activeGrad = {modifyAlpha(ClickGuiStyle.HUD_GRAD_TOP, a), modifyAlpha(ClickGuiStyle.HUD_GRAD_BOT, a), modifyAlpha(ClickGuiStyle.HUD_GRAD_TOP, a), modifyAlpha(ClickGuiStyle.HUD_GRAD_BOT, a)};
////////        int outlineColor = modifyAlpha(ClickGuiStyle.COLOR_OUTLINE, a);
////////        int mainTxt = modifyAlpha(ClickGuiStyle.TEXT_COLOR, a);
////////        int dimTxt = modifyAlpha(ClickGuiStyle.TEXT_DIM, a);
////////        int accentColor = modifyAlpha(ClickGuiStyle.TEXT_COLOR, a);
////////
////////        float curX = x;
////////
////////
////////        if (showLogo.isEnabled()) {
////////            GuiRenderer.drawRoundedRect(context, x, y, 20, 20, 6f, false, activeGrad);
////////            GuiRenderer.drawOutline(context, x, y, 20, 20, 6f, 0.5f, outlineColor, false);
////////            String logoIcon = "X";
////////            float logoW = MsdfTextRenderer.width(MsdfTextRenderer.HUDICONS, logoIcon, iconSize);
////////            MsdfTextRenderer.text(context, MsdfTextRenderer.HUDICONS, logoIcon, x + 10 - (logoW / 2f), y + 10 - (MsdfTextRenderer.height(MsdfTextRenderer.HUDICONS, iconSize) / 2f), iconSize, modifyAlpha(-1, a), false);
////////            curX += 25;
////////        }
////////
////////
////////        GuiRenderer.drawRoundedRect(context, curX, y, plateW, 20, 6f, false, activeGrad);
////////        GuiRenderer.drawOutline(context, curX, y, plateW, 20, 6f, 0.5f, outlineColor, false);
////////
////////        float drawX = curX + sidePadding;
////////        float drawY = y + 10 - (MsdfTextRenderer.height(MsdfTextRenderer.BOLD, fontSize) / 2f);
////////        boolean needsSep = false;
////////
////////        if (showUser.isEnabled()) {
////////            MsdfTextRenderer.text(context, MsdfTextRenderer.HUDICONS, "R", drawX, drawY + 1, iconSize, accentColor, false);
////////            drawX += MsdfTextRenderer.width(MsdfTextRenderer.HUDICONS, "R", iconSize) + 4;
////////            MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, username, drawX, drawY, fontSize, mainTxt, false);
////////            drawX += MsdfTextRenderer.width(MsdfTextRenderer.BOLD, username, fontSize);
////////            needsSep = true;
////////        }
////////
////////        if (showFps.isEnabled()) {
////////            if (needsSep) drawX = drawSeparator(context, drawX, drawY, fontSize, dimTxt);
////////            MsdfTextRenderer.text(context, MsdfTextRenderer.HUDICONS, "O", drawX, drawY + 1, iconSize, accentColor, false);
////////            drawX += MsdfTextRenderer.width(MsdfTextRenderer.HUDICONS, "O", iconSize) + 4;
////////            drawAnimated(context, fps, oldFps, drawX, drawY, fontSize, getProg(fpsAnimStart), mainTxt);
////////            drawX += MsdfTextRenderer.width(MsdfTextRenderer.BOLD, fps, fontSize) + 4;
////////            MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, "fps", drawX, drawY, fontSize, dimTxt, false);
////////            drawX += MsdfTextRenderer.width(MsdfTextRenderer.BOLD, "fps", fontSize);
////////            needsSep = true;
////////        }
////////
////////        if (showPing.isEnabled()) {
////////            if (needsSep) drawX = drawSeparator(context, drawX, drawY, fontSize, dimTxt);
////////            MsdfTextRenderer.text(context, MsdfTextRenderer.HUDICONS, "N", drawX, drawY + 1, iconSize, accentColor, false);
////////            drawX += MsdfTextRenderer.width(MsdfTextRenderer.HUDICONS, "N", iconSize) + 4;
////////            drawAnimated(context, ping, oldPing, drawX, drawY, fontSize, getProg(pingAnimStart), mainTxt);
////////            drawX += MsdfTextRenderer.width(MsdfTextRenderer.BOLD, ping, fontSize) + 4;
////////            MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, "ms", drawX, drawY, fontSize, dimTxt, false);
////////            drawX += MsdfTextRenderer.width(MsdfTextRenderer.BOLD, "ms", fontSize);
////////            needsSep = true;
////////        }
////////
////////        if (showTime.isEnabled()) {
////////            if (needsSep) drawX = drawSeparator(context, drawX, drawY, fontSize, dimTxt);
////////            MsdfTextRenderer.text(context, MsdfTextRenderer.HUDICONS, "W", drawX, drawY + 1, iconSize, accentColor, false);
////////            drawX += MsdfTextRenderer.width(MsdfTextRenderer.HUDICONS, "W", iconSize) + 4;
////////            drawAnimated(context, time, oldTime, drawX, drawY, fontSize, getProg(timeAnimStart), mainTxt);
////////            drawX += MsdfTextRenderer.width(MsdfTextRenderer.BOLD, time, fontSize);
////////            needsSep = true;
////////        }
////////
////////        if (showTps.isEnabled()) {
////////            if (needsSep) drawX = drawSeparator(context, drawX, drawY, fontSize, dimTxt);
////////            MsdfTextRenderer.text(context, MsdfTextRenderer.HUDICONS, "P", drawX, drawY + 1, iconSize, accentColor, false);
////////            drawX += MsdfTextRenderer.width(MsdfTextRenderer.HUDICONS, "P", iconSize) + 4;
////////            drawAnimated(context, tps, oldTps, drawX, drawY, fontSize, getProg(tpsAnimStart), mainTxt);
////////            drawX += MsdfTextRenderer.width(MsdfTextRenderer.BOLD, tps, fontSize) + 4;
////////            MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, "tps", drawX, drawY, fontSize, dimTxt, false);
////////        }
////////    }
////////
////////    private float drawSeparator(GuiGraphics context, float x, float y, float size, int color) {
////////        float sepW = 12f;
////////        MsdfTextRenderer.text(context, MsdfTextRenderer.REGULAR, ">", x + (sepW / 2f) - (MsdfTextRenderer.width(MsdfTextRenderer.REGULAR, ">", size) / 2f), y - 1, size, color, false);
////////        return x + sepW;
////////    }
////////
////////    private void updateAnimations(String fps, String time, String tps, String ping) {
////////        long now = System.currentTimeMillis();
////////        if (!fps.equals(lastFps)) {
////////            oldFps = lastFps;
////////            lastFps = fps;
////////            fpsAnimStart = now;
////////        }
////////        if (!time.equals(lastTime)) {
////////            oldTime = lastTime;
////////            lastTime = time;
////////            timeAnimStart = now;
////////        }
////////        if (!tps.equals(lastTps)) {
////////            oldTps = lastTps;
////////            lastTps = tps;
////////            tpsAnimStart = now;
////////        }
////////        if (!ping.equals(lastPing)) {
////////            oldPing = lastPing;
////////            lastPing = ping;
////////            pingAnimStart = now;
////////        }
////////    }
////////
////////    private float getProg(long start) {
////////        return Math.min(1f, (System.currentTimeMillis() - start) / 200f);
////////    }
////////
////////    private void drawAnimated(GuiGraphics ctx, String next, String old, float x, float y, float size, float prog, int color) {
////////        if (old.isEmpty() || prog >= 1f) {
////////            MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, next, x, y, size, color, false);
////////            return;
////////        }
////////        float offset = 6.0f;
////////        float curX = x;
////////        int max = Math.max(next.length(), old.length());
////////        String nPadded = padLeft(next, max);
////////        String oPadded = padLeft(old, max);
////////        float eased = (float) (1.0 - Math.pow(1.0 - prog, 3));
////////        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
////////        int baseAlpha = (color >> 24) & 0xFF;
////////
////////        for (int i = 0; i < max; i++) {
////////            char cN = nPadded.charAt(i);
////////            char cO = oPadded.charAt(i);
////////            String sN = String.valueOf(cN);
////////            float charW = MsdfTextRenderer.width(MsdfTextRenderer.BOLD, sN, size);
////////            if (cN == cO) {
////////                if (cN != ' ') MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, sN, curX, y, size, color, false);
////////            } else {
////////                if (cO != ' ') {
////////                    int a = (int) (((1f - eased) * baseAlpha));
////////                    if (a > 5)
////////                        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, String.valueOf(cO), curX, y + (eased * offset), size, (a << 24) | (r << 16) | (g << 8) | b, false);
////////                }
////////                if (cN != ' ') {
////////                    int a = (int) ((eased * baseAlpha));
////////                    if (a > 5)
////////                        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, sN, curX, y - ((1f - eased) * offset), size, (a << 24) | (r << 16) | (g << 8) | b, false);
////////                }
////////            }
////////            if (cN != ' ') curX += charW;
////////        }
////////    }
////////
////////    private String padLeft(String s, int n) {
////////        if (s.length() >= n) return s;
////////        return " ".repeat(n - s.length()) + s;
////////    }
////////
////////    private int modifyAlpha(int color, int alpha) {
////////        return (color & 0x00FFFFFF) | (alpha << 24);
////////    }
////////}
