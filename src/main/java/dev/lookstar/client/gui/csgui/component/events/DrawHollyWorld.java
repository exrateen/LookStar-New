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
import dev.lookstar.client.util.lang.TranslationManager;
import dev.lookstar.client.util.server.hollyworld.HollyWorldApi;
import dev.lookstar.client.util.server.hollyworld.HollyWorldConnect;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public class DrawHollyWorld {

    private final CsGuiManager manager;

    private static final float LIST_Y_HOLLY = -1f;

    private float scrollOffset = 0f;
    private float targetScrollOffset = 0f;
    private float maxScroll = 0f;

    private final List<float[]> joinButtons = new ArrayList<>();
    private String[][] lastData;

    public DrawHollyWorld(CsGuiManager manager) {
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
        return getY() + LIST_Y_HOLLY + EventStyle.CONTENT_OFFSET_Y;
    }

    private float getListWidth() {
        return getWidth() - 17f;
    }

    private float getListHeight() {
        return getHeight() - EventStyle.LIST_BOTTOM_PADDING + 1;
    }

    public void render(GuiGraphics context, Matrix4f projection) {
        HollyWorldApi.poll();

        float progress = manager.getOpenProgress();
        int textColor = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_VALUE, progress);

        float listX = getListX();
        float listY = getListY();
        float listWidth = getListWidth();
        float listHeight = getListHeight();

        joinButtons.clear();

        String[][] data = HollyWorldApi.rows();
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
        String server = row[0];
        String name = row[1];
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

    public void mouseClicked(float mouseX, float mouseY, int button) {
        if (button != 0) return;

        for (float[] buttonData : joinButtons) {
            float buttonX = buttonData[0];
            float buttonY = buttonData[1];
            float buttonWidth = buttonData[2];
            float buttonHeight = buttonData[3];
            int index = (int) buttonData[4];

            if (!isInside(mouseX, mouseY, buttonX, buttonY, buttonWidth, buttonHeight)) {
                continue;
            }

            if (lastData == null || index < 0 || index >= lastData.length) {
                return;
            }

            String[] row = lastData[index];
            HollyWorldConnect.join(row[3]);
            return;
        }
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
