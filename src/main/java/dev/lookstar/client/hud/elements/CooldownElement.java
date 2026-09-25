package dev.lookstar.client.hud.elements;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.hud.HudColors;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.hud.elements.common.TimedItemRowRenderer;
import dev.lookstar.client.hud.elements.cooldown.CooldownData;
import dev.lookstar.client.hud.elements.cooldown.CooldownTracker;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.world.item.Item;

import java.util.List;

@ModuleMetadata(name = "Cooldown", description = "Активные кулдауны на предметы", category = ModuleCategory.HUD)
public class CooldownElement extends HudElement {

    private static final float ICON_FADE_LEAD = 0.12f;

    private final CooldownTracker tracker = new CooldownTracker();
    private final TimedItemRowRenderer rowRenderer = new TimedItemRowRenderer();

    public CooldownElement() {
        super(10, 40, 120, 25);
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
    public void onTick(ClientTickEvent event) {
        if (fadingOut) return;
        if (mc.player == null) {
            fade.reverse();
            return;
        }

        tracker.update();

        boolean exampleShown = tracker.isEmpty() && mc.screen instanceof ChatScreen;
        if (!tracker.isEmpty() || exampleShown) fade.start();
        else fade.reverse();
    }

    @SubscribeEvent
    public void onRender2D(HudRenderEvent event) {
        if (handleFade()) return;
        if (mc.options.hideGui) return;
        float alpha = getFadeAlpha();
        if (alpha <= 0.001f) return;

        GuiGraphics ctx = event.getContext();
        updateDrag(ctx);
        float x = drag.getX(), y = drag.getY();
        int a = (int) (255 * alpha);

        List<Item> visible = tracker.getVisibleItems();
        boolean exampleShown = tracker.isEmpty() && mc.screen instanceof ChatScreen && visible.isEmpty();

        float offset = 25;
        float maxW = 120f;
        if (exampleShown) {
            maxW = Math.max(maxW, TimedItemRowRenderer.measureRow("Example", "0:05"));
            offset += 14;
        } else {
            for (Item item : visible) {
                CooldownData data = tracker.getData(item);
                if (data == null) continue;
                float animVal = tracker.getAnimation(item);
                maxW = Math.max(maxW, TimedItemRowRenderer.measureRow(data.getDisplayName().getString(), data.getText()));
                offset += animVal * 14;
            }
        }

        GuiRenderer.drawRoundedRect(ctx, x, y, maxW, offset, 7, ColorUtil.reAlphaInt(HudColors.BG, a), false);
        GuiRenderer.drawOutline(ctx, x, y, maxW, offset, 7, 0.5f, ColorUtil.reAlphaInt(HudColors.BORDER, a), false);

        MsdfTextRenderer.text(ctx, MsdfTextRenderer.HUDICONSNEW, "f", x + 7, y + 6, 10, ColorUtil.reAlphaInt(HudColors.ICON, a), false);
        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, "Cooldowns", x + 22, y + 7, 7, ColorUtil.reAlphaInt(HudColors.TEXT, a), false);
        GuiRenderer.drawRoundedRect(ctx, x + 1, y + 20, maxW - 2, 1f, 0, ColorUtil.reAlphaInt(HudColors.LINE, a), false);

        float rowY = 25;
        if (exampleShown) {
            drawRow(ctx, tracker.getExampleItem(), "Example", new CooldownData(), 1.0f, a, x, y + rowY, maxW);
        } else {
            for (Item item : visible) {
                CooldownData data = tracker.getData(item);
                if (data == null) continue;
                float animVal = tracker.getAnimation(item);
                drawRow(ctx, item, data.getDisplayName().getString(), data, animVal, a, x, y + rowY, maxW);
                rowY += animVal * 14;
            }
        }

        drag.setWidth(maxW);
        drag.setHeight(offset);
    }

    private void drawRow(GuiGraphics ctx, Item item, String name, CooldownData data, float anim, int a, float x, float y, float elementWidth) {
        int rowAlpha = (int) (a * anim);
        if (rowAlpha < 5) return;


        float iconAnim = Math.clamp((anim - ICON_FADE_LEAD) / (1f - ICON_FADE_LEAD), 0f, 1f);
        int iconAlpha = (int) (a * iconAnim);

        rowRenderer.drawItemRow(ctx, item, name, data.getText(), data.getLastText(), data.getLastAnim(), data.getSeconds() < 10, iconAlpha, rowAlpha, x, y, elementWidth);
    }
}