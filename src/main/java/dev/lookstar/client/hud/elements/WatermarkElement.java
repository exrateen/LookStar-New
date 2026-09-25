package dev.lookstar.client.hud.elements;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.hud.elements.watermark.WatermarkItem;
import dev.lookstar.client.hud.elements.watermark.WatermarkRow;
import dev.lookstar.client.hud.elements.watermark.WatermarkRenderer;
import dev.lookstar.client.hud.elements.watermark.WatermarkDataProvider;
import dev.lookstar.client.hud.elements.watermark.WatermarkRowAnimator;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.impl.utilities.StreamerModeModule;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import net.minecraft.client.gui.GuiGraphics;

@ModuleMetadata(name = "Watermark", description = "Отображет текущий фпс и многое другое", category = ModuleCategory.HUD)
public class WatermarkElement extends HudElement {

    private static final int DEFAULT_X      = 10;
    private static final int DEFAULT_Y      = 10;
    private static final int DEFAULT_WIDTH  = 250;
    private static final int DEFAULT_HEIGHT = 48;
    private static final float ROW_GAP      = 24f;
    private static final float ROW_HEIGHT   = 22f;

    private final BooleanSetting showUser   = new BooleanSetting("Пользователь", true);
    private final BooleanSetting showFps    = new BooleanSetting("FPS", true);
    private final BooleanSetting showPing   = new BooleanSetting("Пинг", true);
    private final BooleanSetting showCoords = new BooleanSetting("Координаты", true);
    private final BooleanSetting showBps    = new BooleanSetting("Скорость (BPS)", true);

    private final WatermarkItem itemUser = new WatermarkItem("q");
    private final WatermarkItem itemFps = new WatermarkItem("i");
    private final WatermarkItem itemPing = new WatermarkItem("s");
    private final WatermarkItem itemCoords = new WatermarkItem("t");
    private final WatermarkItem itemBps = new WatermarkItem("a");

    private final WatermarkRow row1 = new WatermarkRow("h");
    private final WatermarkRow row2 = new WatermarkRow("g");

    private final WatermarkRenderer rowRenderer = new WatermarkRenderer();

    private final WatermarkRowAnimator rowAnim1 = new WatermarkRowAnimator();
    private final WatermarkRowAnimator rowAnim2 = new WatermarkRowAnimator();

    private final WatermarkDataProvider valueProvider = new WatermarkDataProvider(() -> LookStarClient.getInstance().getModuleRegistry().getModule(StreamerModeModule.class));

    public WatermarkElement() {
        super(DEFAULT_X, DEFAULT_Y, DEFAULT_WIDTH, DEFAULT_HEIGHT);
        addSettings(showUser, showFps, showPing, showCoords, showBps);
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
        if (!fadingOut) {
            if (mc.player == null) fade.reverse();
            else fade.start();
        }

        float alpha = getFadeAlpha();
        if (alpha <= 0.01f) return;

        GuiGraphics ctx = event.getContext();
        updateDrag(ctx);

        float x = drag.getX();
        float y = drag.getY();

        row1.clear();
        row2.clear();

        String ping = valueProvider.getPing();
        String coords = valueProvider.getCoords();
        String bps = valueProvider.getBps();

        // fade включения/выключения пунктов (FPS, пинг и т.п.)
        itemUser.setShown(showUser.isEnabled());
        itemFps.setShown(showFps.isEnabled());
        itemPing.setShown(showPing.isEnabled() && ping != null);
        itemCoords.setShown(showCoords.isEnabled() && coords != null);
        itemBps.setShown(showBps.isEnabled() && bps != null);

        if (showUser.isEnabled()) {
            itemUser.update(valueProvider.getUserName());
            row1.add(itemUser);
        }
        if (showFps.isEnabled()) {
            itemFps.update(valueProvider.getFps());
            row1.add(itemFps);
        }
        if (showPing.isEnabled()) {
            if (ping != null) {
                itemPing.update(ping);
                row1.add(itemPing);
            }
        }

        if (showCoords.isEnabled()) {
            if (coords != null) {
                itemCoords.update(coords);
                row2.add(itemCoords);
            }
        }
        if (showBps.isEnabled()) {
            if (bps != null) {
                itemBps.update(bps);
                row2.add(itemBps);
            }
        }

        // Появление/схлопывание рядов и плавная ширина при переключении настроек
        rowAnim1.update(!row1.isEmpty());
        rowAnim2.update(!row2.isEmpty());

        float p1 = rowAnim1.getProgress();
        float p2 = rowAnim2.getProgress();

        if (p1 <= 0.01f && p2 <= 0.01f) {
            drag.setWidth(DEFAULT_WIDTH);
            drag.setHeight(DEFAULT_HEIGHT);
            return;
        }

        float w1 = row1.isEmpty() ? 0f : rowRenderer.measure(row1);
        float w2 = row2.isEmpty() ? 0f : rowRenderer.measure(row2);

        float box1 = rowAnim1.getWidth(w1);
        float box2 = rowAnim2.getWidth(w2);

        if (p1 > 0.01f) {
            rowRenderer.render(ctx, row1, x, y, alpha, box1, p1);
        }

        // вторая строка плавно поднимается, пока первая схлопывается
        float row2Y = y + ROW_GAP * p1;
        if (p2 > 0.01f) {
            rowRenderer.render(ctx, row2, x, row2Y, alpha, box2, p2);
        }

        // бокс для перетаскивания повторяет живые границы контента
        float contentW = Math.max(0f, Math.max(box1 * p1, box2 * p2));
        float contentH = Math.max(0f, row2Y + ROW_HEIGHT * p2 - y);
        drag.setWidth(Math.max(40f, contentW));
        drag.setHeight(Math.max(22f, contentH));
    }
}