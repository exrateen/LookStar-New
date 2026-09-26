package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.friend.FriendManager;
import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.CsTextField;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.scissor.ScissorStack;
import dev.lookstar.client.util.animation.AnimationMath;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.awt.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DrawFriends implements RenderGui {

    private static final float CONTENT_W = 365f;
    private static final float BODY_TOP_GAP = 8f;
    private static final float VIEWPORT_H = 284f;

    private static final float FIELD_H = 18f;
    private static final float FIELD_W = 228f;
    private static final float BTN_GAP = 4f;
    private static final float ADD_BTN_W = 58f;

    private static final float LIST_TOP_GAP = 8f;
    private static final float ROW_H = 22f;
    private static final float ROW_GAP = 3f;
    private static final float ROW_PAD = 6f;
    private static final float DELETE_W = 42f;
    private static final float DELETE_H = 14f;
    private static final float DOT_SIZE = 4f;

    private static final float TEXT_SIZE = 6f;
    private static final float SMALL_TEXT_SIZE = 5f;
    private static final float TEXT_H = 10f;
    private static final float TEXT_Y = 8f;

    private static final float SCROLL_STEP = 12f;
    private static final int MAX_NAME_LENGTH = 16;
    private static final long DELETE_CONFIRM_MS = 3000L;
    private static final long STATUS_MS = 2500L;
    private static final long ONLINE_REFRESH_MS = 500L;

    private static final String FIELD_PLACEHOLDER = "Player name";
    private static final String EMPTY_LABEL = "No friends yet";
    private static final String ILLEGAL_NAME_CHARS = "/\\:*?\"<>|";

    private static final int COL_ONLINE = new Color(34, 197, 94).getRGB();
    private static final int COL_WARN = new Color(239, 68, 68).getRGB();

    private final CsGuiManager manager;
    private final List<String> names = new ArrayList<>();
    private final List<String> onlineNames = new ArrayList<>();
    private final Set<String> online = new HashSet<>();
    private final CsTextField field = new CsTextField(MAX_NAME_LENGTH, c -> ILLEGAL_NAME_CHARS.indexOf(c) < 0);

    private boolean wasVisible;

    private String status = "";
    private int statusColor = CsGuiStyle.COL_DESIGN_LABEL;
    private long statusUntil;

    private String pendingDelete;
    private long pendingDeleteAt;

    private long onlineCheckedAt;
    private float scrollOffset;
    private float targetScrollOffset;
    private float maxScroll;

    public DrawFriends(CsGuiManager manager) {
        this.manager = manager;
        field.setSuggestions(() -> onlineNames);
    }

    private FriendManager friends() {
        return LookStarClient.getInstance().getFriendManager();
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

    private float getContentX() {
        return getX() + 12f;
    }

    private float getBodyTop() {
        return getY() - 30f + BODY_TOP_GAP;
    }

    private float getFieldY() {
        return getBodyTop();
    }

    private float getAddX() {
        return getContentX() + FIELD_W + BTN_GAP;
    }

    private float getInfoX() {
        return getAddX() + ADD_BTN_W + BTN_GAP;
    }

    private float getInfoW() {
        return CONTENT_W - (getInfoX() - getContentX());
    }

    private float getListTop() {
        return getBodyTop() + FIELD_H + LIST_TOP_GAP;
    }

    private float getListBottom() {
        return getBodyTop() + VIEWPORT_H;
    }

    private float getListH() {
        return getListBottom() - getListTop();
    }

    private float getRowY(int index) {
        return getListTop() + index * (ROW_H + ROW_GAP) + scrollOffset;
    }

    private float getDeleteX() {
        return getContentX() + CONTENT_W - ROW_PAD - DELETE_W;
    }

    private float getDeleteY(float rowY) {
        return rowY + (ROW_H - DELETE_H) / 2f;
    }

    private boolean isInside(float mouseX, float mouseY, float x, float y, float w, float h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    private static float radius(float w, float h) {
        return Math.min(w, h) / 6f;
    }

    private char iconOf(String name) {
        return name.isEmpty() ? '?' : Character.toUpperCase(name.charAt(0));
    }

    private String selfName() {
        return mc.getUser().getName().toLowerCase();
    }

    private void setStatus(String text, int color) {
        status = text;
        statusColor = color;
        statusUntil = System.currentTimeMillis() + STATUS_MS;
    }

    private boolean statusVisible() {
        return System.currentTimeMillis() < statusUntil;
    }

    private void refreshNames() {
        names.clear();
        names.addAll(friends().getFriends());
        names.sort(String.CASE_INSENSITIVE_ORDER);
    }

    private void refreshOnline() {
        online.clear();
        onlineNames.clear();

        if (mc.player == null || mc.getConnection() == null) return;

        mc.getConnection().getOnlinePlayers().forEach(info -> {
            String name = info.getProfile().name();
            if (name == null || name.isBlank()) return;
            onlineNames.add(name);
            online.add(name.toLowerCase());
        });
    }

    private boolean isOnline(String name) {
        return online.contains(name.toLowerCase());
    }

    private void updateScroll() {
        float contentH = (names.size() * (ROW_H + ROW_GAP)) - ROW_GAP;
        maxScroll = Math.max(0f, contentH - getListH());

        targetScrollOffset = Math.clamp(targetScrollOffset, -maxScroll, 0f);
        scrollOffset = AnimationMath.lerp(scrollOffset, targetScrollOffset, 0.25f);
        if (Math.abs(scrollOffset - targetScrollOffset) < 0.1f) scrollOffset = targetScrollOffset;
    }

    private void addTyped() {
        String name = field.text().trim();
        if (name.isEmpty()) return;

        if (name.equalsIgnoreCase(selfName())) {
            setStatus("you cannot add yourself", COL_WARN);
            return;
        }

        if (friends().isFriend(name)) {
            setStatus(name + " is already a friend", COL_WARN);
            return;
        }

        friends().addFriend(name);
        field.clear();
        field.focus(false);
        refreshNames();
        setStatus("added " + name, CsGuiStyle.COL_DESIGN_LOGO_ICON);
    }

    private void requestDelete(String name) {
        long now = System.currentTimeMillis();

        if (name.equals(pendingDelete) && now - pendingDeleteAt < DELETE_CONFIRM_MS) {
            friends().removeFriend(name);
            pendingDelete = null;
            refreshNames();
            return;
        }

        pendingDelete = name;
        pendingDeleteAt = now;
    }

    private boolean isDeleteArmed(String name) {
        return name.equals(pendingDelete) && System.currentTimeMillis() - pendingDeleteAt < DELETE_CONFIRM_MS;
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 3) {
            if (wasVisible) field.focus(false);
            wasVisible = false;
            return;
        }

        if (!wasVisible) {
            refreshNames();
            refreshOnline();
            onlineCheckedAt = System.currentTimeMillis();
            wasVisible = true;
        }

        long now = System.currentTimeMillis();
        if (now - onlineCheckedAt >= ONLINE_REFRESH_MS) {
            refreshOnline();
            onlineCheckedAt = now;
        }

        boolean enabled = manager.getOpenProgress() > 0.999f;

        updateScroll();

        renderField(context, projection, enabled, mouseX, mouseY);
        renderAddButton(context, projection, enabled, mouseX, mouseY);
        renderInfo(context, projection);

        if (names.isEmpty()) {
            float labelW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, EMPTY_LABEL, TEXT_SIZE);
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, EMPTY_LABEL,
                    getContentX() + (CONTENT_W / 2f) - (labelW / 2f), getListTop() + 4f, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_LABEL), false);
        }

        ScissorStack.enable(getContentX() - 2f, getListTop() - 2f, CONTENT_W + 4f, getListH() + 4f);

        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            float rowY = getRowY(i);

            if (rowY + ROW_H < getListTop() - 2f || rowY > getListBottom() + 2f) continue;

            boolean hover = enabled && isInside(mouseX, mouseY, getContentX(), rowY, CONTENT_W, ROW_H);

            renderRow(context, projection, rowY, name, hover);
        }

        ScissorStack.disable();
    }

    private void renderField(GuiGraphics context, Matrix4f projection, boolean enabled, float mouseX, float mouseY) {
        float x = getContentX();
        float y = getFieldY();
        float textX = x + ROW_PAD;
        float textY = y + 6f;

        boolean focused = field.focused();
        boolean hover = enabled && isInside(mouseX, mouseY, x, y, FIELD_W, FIELD_H);
        int bg = focused || hover ? CsGuiStyle.COL_SIDEBAR_HOVER : CsGuiStyle.COL_DESIGN_BG;
        int outline = focused ? CsGuiStyle.COL_DESIGN_LOGO_ICON : CsGuiStyle.COL_DESIGN_OUTLINE;

        GuiRenderer.drawRoundedRect(projection, x, y, FIELD_W, FIELD_H, radius(FIELD_W, FIELD_H), al(bg), false);
        GuiRenderer.drawOutline(projection, x, y, FIELD_W, FIELD_H, radius(FIELD_W, FIELD_H), 1f, al(outline), false);

        if (statusVisible()) {
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, status, textX, textY, TEXT_SIZE, al(statusColor), false);
            return;
        }

        if (field.isEmpty() && !focused) {
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, FIELD_PLACEHOLDER, textX, textY, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_LABEL), false);
            return;
        }

        field.drawSelection(projection, textX, y + 4f, TEXT_SIZE, TEXT_H,
                CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_LOGO_ICON, 0.3f * manager.getOpenProgress()));

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, field.text(), textX, textY, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_VALUE), false);

        if (!focused) return;

        String suffix = field.suggestionSuffix();
        if (!suffix.isEmpty()) {
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, suffix, field.cursorX(textX, TEXT_SIZE) - 1f, textY, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_LABEL), false);
        }

        float blink = (float) Math.sin(System.currentTimeMillis() / 200.0) * 0.5f + 0.5f;
        GuiRenderer.drawRoundedRect(projection, field.cursorX(textX, TEXT_SIZE), y + 4f, 1f, TEXT_H, 0,
                CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_VALUE, blink * manager.getOpenProgress()), false);
    }

    private void renderAddButton(GuiGraphics context, Matrix4f projection, boolean enabled, float mouseX, float mouseY) {
        float x = getAddX();
        float y = getFieldY();

        boolean hover = enabled && isInside(mouseX, mouseY, x, y, ADD_BTN_W, FIELD_H);
        int bg = hover ? CsGuiStyle.COL_SIDEBAR_HOVER : CsGuiStyle.COL_DESIGN_BG;
        int color = hover ? CsGuiStyle.COL_DESIGN_VALUE : CsGuiStyle.COL_DESIGN_LABEL;

        GuiRenderer.drawRoundedRect(projection, x, y, ADD_BTN_W, FIELD_H, radius(ADD_BTN_W, FIELD_H), al(bg), false);
        GuiRenderer.drawOutline(projection, x, y, ADD_BTN_W, FIELD_H, radius(ADD_BTN_W, FIELD_H), 1f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);

        float textW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, "add", TEXT_SIZE);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, "add", x + (ADD_BTN_W / 2f) - (textW / 2f), y + 6f, TEXT_SIZE, al(color), false);
    }

    private void renderInfo(GuiGraphics context, Matrix4f projection) {
        float x = getInfoX();
        float y = getFieldY();
        float w = getInfoW();

        GuiRenderer.drawRoundedRect(projection, x, y, w, FIELD_H, radius(w, FIELD_H), al(CsGuiStyle.COL_DESIGN_BG), false);
        GuiRenderer.drawOutline(projection, x, y, w, FIELD_H, radius(w, FIELD_H), 1f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);

        int onlineCount = 0;
        for (String name : names) {
            if (isOnline(name)) onlineCount++;
        }

        String label = onlineCount + " / " + names.size();
        float textW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, label, TEXT_SIZE);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, label, x + (w / 2f) - (textW / 2f), y + 6f, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_LABEL), false);
    }

    private void renderRow(GuiGraphics context, Matrix4f projection, float rowY, String name, boolean hover) {
        float x = getContentX();

        int bg = ColorUtil.lerpColor(CsGuiStyle.COL_DESIGN_BG, CsGuiStyle.COL_SIDEBAR_HOVER, hover ? 0.5f : 0f);

        GuiRenderer.drawRoundedRect(projection, x, rowY, CONTENT_W, ROW_H, radius(CONTENT_W, ROW_H), al(bg), false);
        GuiRenderer.drawOutline(projection, x, rowY, CONTENT_W, ROW_H, radius(CONTENT_W, ROW_H), 1f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, String.valueOf(iconOf(name)), x + ROW_PAD, rowY + TEXT_Y, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_LABEL), false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, name, x + ROW_PAD + 12f, rowY + TEXT_Y, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_VALUE), false);

        if (isOnline(name)) {
            float dotX = getDeleteX() - ROW_PAD - DOT_SIZE;
            float dotY = rowY + (ROW_H - DOT_SIZE) / 2f;
            GuiRenderer.drawRoundedRect(projection, dotX, dotY, DOT_SIZE, DOT_SIZE, DOT_SIZE / 2f, al(COL_ONLINE), false);
        }

        float deleteX = getDeleteX();
        float deleteY = getDeleteY(rowY);
        boolean armed = isDeleteArmed(name);

        String label = armed ? "sure?" : "delete";
        float textW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, label, SMALL_TEXT_SIZE);

        GuiRenderer.drawRoundedRect(projection, deleteX, deleteY, DELETE_W, DELETE_H, radius(DELETE_W, DELETE_H), al(CsGuiStyle.COL_DESIGN_BG), false);
        GuiRenderer.drawOutline(projection, deleteX, deleteY, DELETE_W, DELETE_H, radius(DELETE_W, DELETE_H), 1f, al(armed ? CsGuiStyle.COL_DESIGN_LOGO_ICON : CsGuiStyle.COL_DESIGN_OUTLINE), false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, label, deleteX + (DELETE_W / 2f) - (textW / 2f), deleteY + 5f, SMALL_TEXT_SIZE, al(armed ? CsGuiStyle.COL_DESIGN_LOGO_ICON : CsGuiStyle.COL_DESIGN_LABEL), false);
    }

    @Override
    public void mouseClicked(float mouseX, float mouseY, int button) {
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 3 || button != 0) {
            return;
        }

        boolean insideField = isInside(mouseX, mouseY, getContentX(), getFieldY(), FIELD_W, FIELD_H);

        if (insideField && !field.focused()) statusUntil = 0;
        field.focus(insideField);

        if (insideField) {
            field.mousePressed(mouseX, getContentX() + ROW_PAD, TEXT_SIZE);
            return;
        }

        if (isInside(mouseX, mouseY, getAddX(), getFieldY(), ADD_BTN_W, FIELD_H)) {
            addTyped();
            return;
        }

        if (mouseY < getListTop() || mouseY > getListBottom()) return;

        for (int i = 0; i < names.size(); i++) {
            float rowY = getRowY(i);

            if (mouseY < rowY || mouseY > rowY + ROW_H) continue;

            if (isInside(mouseX, mouseY, getDeleteX(), getDeleteY(rowY), DELETE_W, DELETE_H)) {
                requestDelete(names.get(i));
            }
            return;
        }
    }

    @Override
    public void mouseScrolled(float mouseX, float mouseY, double amount) {
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 3) {
            return;
        }

        if (mouseX < getContentX() - 2f || mouseX > getContentX() + CONTENT_W + 2f) return;
        if (mouseY < getListTop() - 2f || mouseY > getListBottom() + 2f) return;

        updateScroll();
        targetScrollOffset = Math.clamp(targetScrollOffset + (float) (amount * SCROLL_STEP), -maxScroll, 0f);
    }

    @Override
    public void mouseReleased(float mouseX, float mouseY, int button) {
        field.mouseReleased();
    }

    @Override
    public void mouseDragged(float mouseX, float mouseY, int button) {
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 3 || button != 0) return;

        field.mouseDragged(mouseX, getContentX() + ROW_PAD, TEXT_SIZE);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (field.keyPressed(keyCode, modifiers)) {
            statusUntil = 0;
            return true;
        }

        if (!field.focused()) return false;

        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            addTyped();
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            field.focus(false);
            return true;
        }

        return false;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (!field.charTyped(codePoint)) return false;

        statusUntil = 0;
        return true;
    }
}
