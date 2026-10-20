package dev.lookstar.client.gui.csgui.component.events;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.scissor.ScissorStack;
import dev.lookstar.client.render.texture.gif.GifTexture;
import dev.lookstar.client.render.texture.gif.GifTextureStorage;
import dev.lookstar.client.util.animation.AnimationMath;
import dev.lookstar.client.util.color.ColorUtil;
import dev.lookstar.client.util.lang.TranslationManager;
import dev.lookstar.client.util.server.funtime.FunTimeApi;
import dev.lookstar.client.util.server.funtime.FunTimeConnect;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class DrawFunTime {

    private final CsGuiManager manager;

    private static int eventTab = 0;

    private final float[] tabAlphas = new float[EVENT_TAB_KEYS.length];

    private float scrollOffset = 0f;
    private float targetScrollOffset = 0f;
    private float maxScroll = 0f;

    private static final String[] EVENT_TAB_KEYS = {
            "lookstar.ft.tab.current",
            "lookstar.ft.tab.upcoming",
            "lookstar.ft.tab.mines"
    };

    private static final int EVENT_ACTIVE_COLOR = new Color(28, 26, 27, 255).getRGB();
    private static final int EVENT_INACTIVE_COLOR = new Color(24, 22, 23, 255).getRGB();

    private static final float EVENT_X = 12f;
    private static final float EVENT_Y = -1f;
    private static final float EVENT_TAB_WIDTH = 119f;
    private static final float EVENT_TAB_HEIGHT = 20f;
    private static final float EVENT_TAB_GAP = 4f;
    private static final float EVENT_RADIUS = 3f;
    private static final float EVENT_TEXT_X = 45f;
    private static final float EVENT_TEXT_Y = 6.0f;
    private static final float EVENT_TEXT_SIZE = 6f;

    private static final float LIST_Y = 24f;

    private final List<float[]> joinButtons = new ArrayList<>();
    private String[][] lastData;

    public DrawFunTime(CsGuiManager manager) {
        this.manager = manager;
    }

    private int al(int color) {
        return CsGuiStyle.withAlpha(color, manager.getOpenProgress());
    }

    private float getX() {
        return CsGuiLayout.x + 120f;
    }

    private float getY() {
        return CsGuiLayout.y + 38.5f;
    }

    private float getWidth() {
        return CsGuiLayout.w - 125f;
    }

    private float getHeight() {
        return 445f / 2f;
    }

    private float getListX() {
        return getX() + EventStyle.LIST_X + EventStyle.CONTENT_OFFSET_X;
    }

    private float getListY() {
        return getY() + LIST_Y + EventStyle.CONTENT_OFFSET_Y;
    }

    private float getListWidth() {
        return getWidth() - 17f;
    }

    private float getListHeight() {
        return getHeight() - LIST_Y - EventStyle.LIST_BOTTOM_PADDING;
    }

    public void renderTabs(GuiGraphics context, Matrix4f projection, int textColor) {
        float x = getX();
        float y = getY();
        float currentX = x + EVENT_X;
        float currentY = y + EVENT_Y;

        for (int i = 0; i < EVENT_TAB_KEYS.length; i++) {
            float target = (i == eventTab) ? 1f : 0f;
            tabAlphas[i] = AnimationMath.lerp(tabAlphas[i], target, 0.2f);
            if (Math.abs(tabAlphas[i] - target) < 0.01f) tabAlphas[i] = target;

            int bg = ColorUtil.lerpColor(EVENT_INACTIVE_COLOR, EVENT_ACTIVE_COLOR, tabAlphas[i]);
            GuiRenderer.drawRoundedRect(projection, currentX, currentY, EVENT_TAB_WIDTH, EVENT_TAB_HEIGHT, EVENT_RADIUS, al(bg), false);
            GuiRenderer.drawOutline(projection, currentX, currentY, EVENT_TAB_WIDTH, EVENT_TAB_HEIGHT, EVENT_RADIUS, 1.0F,CsGuiStyle.COL_DESIGN_OUTLINE, false);

            int alpha = (int) (120 + tabAlphas[i] * 135) & 0xFF;
            int color = CsGuiStyle.withAlpha(textColor, alpha);

            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, TranslationManager.translate(EVENT_TAB_KEYS[i]), currentX + EVENT_TEXT_X, currentY + EVENT_TEXT_Y, EVENT_TEXT_SIZE, color, false);

            currentX += EVENT_TAB_WIDTH + EVENT_TAB_GAP;
        }
    }
    public void render(GuiGraphics context, Matrix4f projection) {
        FunTimeApi.poll();

        float progress = manager.getOpenProgress();
        int textColor = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_VALUE, progress);

        renderTabs(context, projection, textColor);

        float listX = getListX();
        float listY = getListY();
        float listWidth = getListWidth();
        float listHeight = getListHeight();

        joinButtons.clear();

        String[][] data = filterFinished(FunTimeApi.rows(eventTab));

        if (data != null && data.length > 1) {
            Arrays.sort(data, Comparator.comparingInt(row -> {
                String server = row.length > 0 ? row[0] : "";
                return server.contains("Анархия") ? 0 : 1;
            }));
        }

        lastData = data;

        int count = data == null ? 0 : data.length;
        float contentHeight = count == 0 ? 0f : count * EventStyle.ROW_HEIGHT + (count - 1) * EventStyle.ROW_GAP;

        maxScroll = Math.max(0f, contentHeight - listHeight);
        targetScrollOffset = Math.clamp(targetScrollOffset, -maxScroll, 0f);
        scrollOffset = AnimationMath.lerp(scrollOffset, targetScrollOffset, 0.25f);
        if (Math.abs(scrollOffset - targetScrollOffset) < 0.1f) {
            scrollOffset = targetScrollOffset;
        }

        if (data == null || data.length == 0) {
            GifTexture eventsGif = LookStarClient.getInstance().getGifStorageService().getGif(GifTextureStorage.EVENTS_GIF);
            if (eventsGif != null && eventsGif.isLoaded()) {
                float gifW = 100f;
                float gifH = 100f;
                float gifX = listX + (listWidth - gifW) / 2f;
                float gifY = listY + 60f;

                eventsGif.draw(gifX, gifY, gifW, gifH, progress);
            }

            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, TranslationManager.translate("lookstar.events.empty.title"), listX + 115f, listY + 160f, 8f, CsGuiStyle.withAlpha(textColor, 100), false);
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, TranslationManager.translate("lookstar.events.empty.sub"), listX + 122f, listY + 170f, 7f, CsGuiStyle.withAlpha(textColor, 100), false);
            return;
        }

        ScissorStack.enable(listX, listY, listWidth, listHeight);

        float currentY = listY + scrollOffset;

        for (int i = 0; i < data.length; i++) {
            String[] row = data[i];
            if (currentY + EventStyle.ROW_HEIGHT >= listY && currentY <= listY + listHeight) {
                renderEventRow(context, projection, row, i, listX, currentY, listWidth, textColor);
            }
            currentY += EventStyle.ROW_HEIGHT + EventStyle.ROW_GAP;
        }

        ScissorStack.disable();
    }

    private void renderEventRow(GuiGraphics context, Matrix4f projection, String[] row, int index, float listX, float currentY, float listWidth, int textColor) {
        String server = row.length > 0 ? row[0] : "";
        String name = row.length > 1 ? row[1] : "";
        String time = liveTime(row);

        GuiRenderer.drawRoundedRect(projection, listX, currentY, listWidth, EventStyle.ROW_HEIGHT, EventStyle.ROW_RADIUS, al(EventStyle.ROW_COLOR), false);
        GuiRenderer.drawOutline(projection, listX, currentY, listWidth, EventStyle.ROW_HEIGHT, EventStyle.ROW_RADIUS, 1.0F,al(CsGuiStyle.COL_DESIGN_OUTLINE), false);

        if (server.isEmpty()) {
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, name, listX + EventStyle.SERVER_X, currentY + EventStyle.SERVER_Y, EventStyle.SERVER_SIZE, textColor, false);
        } else {
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, server, listX + EventStyle.SERVER_X, currentY + EventStyle.SERVER_Y, EventStyle.SERVER_SIZE, CsGuiStyle.withAlpha(textColor, 120), false);
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, name, listX + EventStyle.NAME_X, currentY + EventStyle.NAME_Y, EventStyle.NAME_SIZE, textColor, false);
        }

        float buttonX = listX + listWidth - EventStyle.JOIN_WIDTH - EventStyle.JOIN_RIGHT;
        float buttonY = currentY + EventStyle.JOIN_Y;

        GuiRenderer.drawRoundedRect(projection, buttonX, buttonY, EventStyle.JOIN_WIDTH, EventStyle.JOIN_HEIGHT, EventStyle.JOIN_RADIUS, al(EventStyle.JOIN_COLOR), false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, TranslationManager.translate("lookstar.ft.join"), buttonX + EventStyle.JOIN_TEXT_X, buttonY + EventStyle.JOIN_TEXT_Y, EventStyle.JOIN_TEXT_SIZE, textColor, false);

        joinButtons.add(new float[]{buttonX, buttonY, EventStyle.JOIN_WIDTH, EventStyle.JOIN_HEIGHT, index});

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, time, buttonX - EventStyle.TIME_OFFSET_X, currentY + EventStyle.TIME_Y, EventStyle.TIME_SIZE, CsGuiStyle.withAlpha(textColor, 180), false);
    }

    public boolean mouseClicked(float mouseX, float mouseY, int button) {
        if (button != 0) return false;

        float x = getX();
        float y = getY();

        float eventX = x + EVENT_X;
        float eventY = y + EVENT_Y;

        for (int i = 0; i < EVENT_TAB_KEYS.length; i++) {
            if (isInside(mouseX, mouseY, eventX, eventY, EVENT_TAB_WIDTH, EVENT_TAB_HEIGHT)) {
                if (eventTab != i) {
                    eventTab = i;
                    scrollOffset = 0f;
                    targetScrollOffset = 0f;
                    maxScroll = 0f;
                }
                return true;
            }
            eventX += EVENT_TAB_WIDTH + EVENT_TAB_GAP;
        }

        for (float[] buttonData : joinButtons) {
            float buttonX = buttonData[0];
            float buttonY = buttonData[1];
            float buttonWidth = buttonData[2];
            float buttonHeight = buttonData[3];
            int index = (int) buttonData[4];

            if (!isInside(mouseX, mouseY, buttonX, buttonY, buttonWidth, buttonHeight)) continue;
            if (lastData == null || index < 0 || index >= lastData.length) return true;

            String[] row = lastData[index];
            if (row.length > 3) {
                FunTimeConnect.join(row[3]);
            }
            return true;
        }

        return false;
    }

    public void mouseScrolled(float mouseX, float mouseY, double amount) {
        float listX = getListX();
        float listY = getListY();
        float listWidth = getListWidth();
        float listHeight = getListHeight();

        if (!isInside(mouseX, mouseY, listX, listY, listWidth, listHeight)) return;

        if (maxScroll <= 0f) {
            targetScrollOffset = 0f;
            return;
        }

        targetScrollOffset += (float) (amount * EventStyle.SCROLL_SPEED);
        targetScrollOffset = Math.clamp(targetScrollOffset, -maxScroll, 0f);
    }

    private boolean isInside(float mouseX, float mouseY, float x, float y, float width, float height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    private static String[][] filterFinished(String[][] data) {
        if (data == null) return null;
        List<String[]> result = new ArrayList<>(data.length);
        long now = System.currentTimeMillis();
        for (String[] row : data) {
            String anchor = row.length > 4 ? row[4] : null;
            if (anchor != null && anchor.length() >= 2 && anchor.charAt(0) == 'C') {
                try {
                    long timestamp = Long.parseLong(anchor.substring(2));
                    if (timestamp - now <= 0L) continue;
                } catch (NumberFormatException ignored) {}
            }
            result.add(row);
        }
        return result.toArray(new String[0][]);
    }

    private static String liveTime(String[] event) {
        String anchor = event.length > 4 ? event[4] : null;
        if (anchor == null || anchor.length() < 2) return event[2];
        try {
            char mode = anchor.charAt(0);
            long epoch = Long.parseLong(anchor.substring(2));
            long deltaMs = mode == 'C' ? epoch - System.currentTimeMillis() : System.currentTimeMillis() - epoch;
            long seconds = Math.max(0L, deltaMs / 1000L);
            long minutes = seconds / 60L;
            long secondsLeft = seconds % 60L;
            return minutes + ":" + (secondsLeft < 10 ? "0" + secondsLeft : secondsLeft);
        } catch (Exception ignored) {
            return event[2];
        }
    }
}
