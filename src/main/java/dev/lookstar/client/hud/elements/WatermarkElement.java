package dev.lookstar.client.hud.elements;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.hud.elements.watermark.WatermarkItem;
import dev.lookstar.client.hud.elements.watermark.WatermarkRow;
import dev.lookstar.client.hud.elements.watermark.WatermarkRenderer;
import dev.lookstar.client.hud.elements.watermark.WatermarkDataProvider;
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

        if (showUser.isEnabled()) {
            itemUser.update(valueProvider.getUserName());
            row1.add(itemUser);
        }
        if (showFps.isEnabled()) {
            itemFps.update(valueProvider.getFps());
            row1.add(itemFps);
        }
        if (showPing.isEnabled()) {
            String ping = valueProvider.getPing();
            if (ping != null) {
                itemPing.update(ping);
                row1.add(itemPing);
            }
        }

        if (showCoords.isEnabled()) {
            String coords = valueProvider.getCoords();
            if (coords != null) {
                itemCoords.update(coords);
                row2.add(itemCoords);
            }
        }
        if (showBps.isEnabled()) {
            String bps = valueProvider.getBps();
            if (bps != null) {
                itemBps.update(bps);
                row2.add(itemBps);
            }
        }

        float currentY = y;
        if (!row1.isEmpty()) {
            rowRenderer.render(ctx, row1, x, currentY, alpha);
            currentY += ROW_GAP;
        }
        if (!row2.isEmpty()) {
            rowRenderer.render(ctx, row2, x, currentY, alpha);
        }
    }
}
