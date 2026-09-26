package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.config.ConfigManager;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Автор exrateen
 * Дата создания: 12.09.2026, в 3:52
 */
public class DrawConfig implements RenderGui {

    private static final float CONTENT_W = 365f;
    private static final float BODY_TOP_GAP = 8f;
    private static final float VIEWPORT_H = 284f;

    private static final float FIELD_H = 18f;
    private static final float FIELD_W = 228f;
    private static final float BTN_GAP = 4f;
    private static final float SAVE_BTN_W = 58f;

    private static final float LIST_TOP_GAP = 8f;
    private static final float ROW_H = 22f;
    private static final float ROW_GAP = 3f;
    private static final float ROW_PAD = 6f;
    private static final float DELETE_W = 42f;
    private static final float DELETE_H = 14f;

    private static final float TEXT_SIZE = 6f;
    private static final float SMALL_TEXT_SIZE = 5f;
    private static final float TEXT_H = 10f;
    private static final float TEXT_Y = 8f;
    private static final float SMALL_TEXT_Y = 9f;

    private static final float SCROLL_STEP = 12f;
    private static final int MAX_NAME_LENGTH = 32;
    private static final long DELETE_CONFIRM_MS = 3000L;

    private static final String FIELD_PLACEHOLDER = "Config name";
    private static final String EMPTY_LABEL = "No configs saved";
    private static final String ILLEGAL_NAME_CHARS = "/\\:*?\"<>|";

    private final CsGuiManager manager;
    private final List<String> names = new ArrayList<>();
    private final CsTextField field = new CsTextField(MAX_NAME_LENGTH, c -> ILLEGAL_NAME_CHARS.indexOf(c) < 0);

    private boolean wasVisible;

    private String pendingDelete;
    private long pendingDeleteAt;

    private float scrollOffset;
    private float targetScrollOffset;
    private float maxScroll;

    public DrawConfig(CsGuiManager manager) {
        this.manager = manager;
    }

    private ConfigManager configs() {
        return LookStarClient.getInstance().getConfigManager();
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

    private float getSaveX() {
        return getContentX() + FIELD_W + BTN_GAP;
    }

    private float getOpenX() {
        return getSaveX() + SAVE_BTN_W + BTN_GAP;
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

    private void refreshNames() {
        names.clear();
        names.addAll(configs().getAvailableConfigs());
        names.sort(String.CASE_INSENSITIVE_ORDER);
    }

    private void updateScroll() {
        float contentH = (names.size() * (ROW_H + ROW_GAP)) - ROW_GAP;
        maxScroll = Math.max(0f, contentH - getListH());

        targetScrollOffset = Math.clamp(targetScrollOffset, -maxScroll, 0f);
        scrollOffset = AnimationMath.lerp(scrollOffset, targetScrollOffset, 0.25f);
        if (Math.abs(scrollOffset - targetScrollOffset) < 0.1f) scrollOffset = targetScrollOffset;
    }

    private void saveTyped() {
        String name = field.text().trim();
        if (name.isEmpty()) return;

        configs().saveConfig(name);
        field.clear();
        field.focus(false);
        refreshNames();
    }

    private void load(String name) {
        if (name.equals(configs().getCurrentConfigName())) return;
        configs().loadConfig(name);
    }

    private void requestDelete(String name) {
        long now = System.currentTimeMillis();

        if (name.equals(pendingDelete) && now - pendingDeleteAt < DELETE_CONFIRM_MS) {
            configs().deleteConfig(name);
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
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 2) {
            if (wasVisible) field.focus(false);
            wasVisible = false;
            return;
        }

        if (!wasVisible) {
            refreshNames();
            wasVisible = true;
        }

        boolean enabled = manager.getOpenProgress() > 0.999f;

        updateScroll();

        renderField(context, projection, enabled, mouseX, mouseY);
        renderButton(context, projection, getSaveX(), SAVE_BTN_W, "save", enabled
                && isInside(mouseX, mouseY, getSaveX(), getFieldY(), SAVE_BTN_W, FIELD_H));
        renderButton(context, projection, getOpenX(), CONTENT_W - (getOpenX() - getContentX()), "folder", enabled
                && isInside(mouseX, mouseY, getOpenX(), getFieldY(), CONTENT_W - (getOpenX() - getContentX()), FIELD_H));

        if (names.isEmpty()) {
            float labelX = getContentX() + (CONTENT_W / 2f) - (MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, EMPTY_LABEL, TEXT_SIZE) / 2f);
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, EMPTY_LABEL, labelX, getListTop() + 4f, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_LABEL), false);
        }

        ScissorStack.enable(getContentX() - 2f, getListTop() - 2f, CONTENT_W + 4f, getListH() + 4f);

        String current = configs().getCurrentConfigName();

        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            float rowY = getRowY(i);

            if (rowY + ROW_H < getListTop() - 2f || rowY > getListBottom() + 2f) continue;

            boolean active = name.equals(current);
            boolean hover = enabled && isInside(mouseX, mouseY, getContentX(), rowY, CONTENT_W, ROW_H);

            renderRow(context, projection, rowY, name, active, hover);
        }

        ScissorStack.disable();
    }

    private void renderField(GuiGraphics context, Matrix4f projection, boolean enabled, float mouseX, float mouseY) {
        float x = getContentX();
        float y = getFieldY();
        float textX = x + 6f;
        float textY = y + 6f;

        boolean focused = field.focused();
        boolean hover = enabled && isInside(mouseX, mouseY, x, y, FIELD_W, FIELD_H);
        int bg = focused || hover ? CsGuiStyle.COL_SIDEBAR_HOVER : CsGuiStyle.COL_DESIGN_BG;
        int outline = focused ? CsGuiStyle.COL_DESIGN_LOGO_ICON : CsGuiStyle.COL_DESIGN_OUTLINE;

        GuiRenderer.drawRoundedRect(projection, x, y, FIELD_W, FIELD_H, radius(FIELD_W, FIELD_H), al(bg), false);
        GuiRenderer.drawOutline(projection, x, y, FIELD_W, FIELD_H, radius(FIELD_W, FIELD_H), 1f, al(outline), false);

        if (field.isEmpty() && !focused) {
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, FIELD_PLACEHOLDER, textX, textY, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_LABEL), false);
            return;
        }

        field.drawSelection(projection, textX, y + 4f, TEXT_SIZE, TEXT_H, selectionColor());

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, field.text(), textX, textY, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_VALUE), false);

        if (!focused) return;

        float blink = (float) Math.sin(System.currentTimeMillis() / 200.0) * 0.5f + 0.5f;
        GuiRenderer.drawRoundedRect(projection, field.cursorX(textX, TEXT_SIZE), y + 4f, 1f, TEXT_H, 0,
                CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_VALUE, blink * manager.getOpenProgress()), false);
    }

    private int selectionColor() {
        return CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_LOGO_ICON, 0.3f * manager.getOpenProgress());
    }

    private void renderButton(GuiGraphics context, Matrix4f projection, float x, float w, String label, boolean hover) {
        float y = getFieldY();

        int bg = hover ? CsGuiStyle.COL_SIDEBAR_HOVER : CsGuiStyle.COL_DESIGN_BG;
        int color = hover ? CsGuiStyle.COL_DESIGN_VALUE : CsGuiStyle.COL_DESIGN_LABEL;

        GuiRenderer.drawRoundedRect(projection, x, y, w, FIELD_H, radius(w, FIELD_H), al(bg), false);
        GuiRenderer.drawOutline(projection, x, y, w, FIELD_H, radius(w, FIELD_H), 1f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);

        float textW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, label, TEXT_SIZE);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, label, x + (w / 2f) - (textW / 2f), y + 6f, TEXT_SIZE, al(color), false);
    }

    private void renderRow(GuiGraphics context, Matrix4f projection, float rowY, String name, boolean active, boolean hover) {
        float x = getContentX();

        int bg = ColorUtil.lerpColor(CsGuiStyle.COL_DESIGN_BG, CsGuiStyle.COL_SIDEBAR_ACTIVE_BG, active ? 1f : (hover ? 0.5f : 0f));
        int outline = active ? CsGuiStyle.lerpColor(CsGuiStyle.COL_DESIGN_OUTLINE, CsGuiStyle.COL_DESIGN_LOGO_ICON, 0.7f) : CsGuiStyle.COL_DESIGN_OUTLINE;

        GuiRenderer.drawRoundedRect(projection, x, rowY, CONTENT_W, ROW_H, radius(CONTENT_W, ROW_H), al(bg), false);
        GuiRenderer.drawOutline(projection, x, rowY, CONTENT_W, ROW_H, radius(CONTENT_W, ROW_H), 1f, al(outline), false);

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, String.valueOf(iconOf(name)), x + ROW_PAD, rowY + TEXT_Y, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_LABEL), false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, name, x + ROW_PAD + 12f, rowY + TEXT_Y, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_VALUE), false);

        float deleteX = getDeleteX();
        float deleteY = getDeleteY(rowY);
        boolean armed = isDeleteArmed(name);

        String deleteLabel = armed ? "sure?" : "delete";
        float deleteTextW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, deleteLabel, SMALL_TEXT_SIZE);

        GuiRenderer.drawRoundedRect(projection, deleteX, deleteY, DELETE_W, DELETE_H, radius(DELETE_W, DELETE_H), al(CsGuiStyle.COL_DESIGN_BG), false);
        GuiRenderer.drawOutline(projection, deleteX, deleteY, DELETE_W, DELETE_H, radius(DELETE_W, DELETE_H), 1f, al(armed ? CsGuiStyle.COL_DESIGN_LOGO_ICON : CsGuiStyle.COL_DESIGN_OUTLINE), false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, deleteLabel, deleteX + (DELETE_W / 2f) - (deleteTextW / 2f), deleteY + 5f, SMALL_TEXT_SIZE, al(armed ? CsGuiStyle.COL_DESIGN_LOGO_ICON : CsGuiStyle.COL_DESIGN_LABEL), false);

        if (!active) return;

        String label = "active";
        float labelW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, label, SMALL_TEXT_SIZE);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, label, deleteX - ROW_PAD - labelW, rowY + SMALL_TEXT_Y, SMALL_TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_LOGO_ICON), false);
    }

    @Override
    public void mouseClicked(float mouseX, float mouseY, int button) {
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 2 || button != 0) {
            return;
        }

        boolean insideField = isInside(mouseX, mouseY, getContentX(), getFieldY(), FIELD_W, FIELD_H);
        field.focus(insideField);

        if (insideField) {
            field.mousePressed(mouseX, getContentX() + 6f, TEXT_SIZE);
            return;
        }

        if (isInside(mouseX, mouseY, getSaveX(), getFieldY(), SAVE_BTN_W, FIELD_H)) {
            saveTyped();
            return;
        }

        float openW = CONTENT_W - (getOpenX() - getContentX());
        if (isInside(mouseX, mouseY, getOpenX(), getFieldY(), openW, FIELD_H)) {
            configs().openConfigFolder();
            return;
        }

        if (mouseY < getListTop() || mouseY > getListBottom()) return;

        for (int i = 0; i < names.size(); i++) {
            float rowY = getRowY(i);

            if (!isInside(mouseX, mouseY, getContentX(), rowY, CONTENT_W, ROW_H)) continue;

            if (isInside(mouseX, mouseY, getDeleteX(), getDeleteY(rowY), DELETE_W, DELETE_H)) {
                requestDelete(names.get(i));
            } else {
                load(names.get(i));
            }
            return;
        }
    }

    @Override
    public void mouseScrolled(float mouseX, float mouseY, double amount) {
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 2) {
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
        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 2 || button != 0) return;

        field.mouseDragged(mouseX, getContentX() + 6f, TEXT_SIZE);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (field.keyPressed(keyCode, modifiers)) return true;
        if (!field.focused()) return false;

        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            saveTyped();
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
        return field.charTyped(codePoint);
    }
}

//package dev.lookstar.client.gui.csgui.component;
//
//import dev.lookstar.client.LookStarClient;
//import dev.lookstar.client.config.ConfigManager;
//import dev.lookstar.client.gui.csgui.CsGuiLayout;
//import dev.lookstar.client.gui.csgui.CsGuiManager;
//import dev.lookstar.client.gui.csgui.CsGuiStyle;
//import dev.lookstar.client.gui.csgui.CsTextField;
//import dev.lookstar.client.gui.csgui.RenderGui;
//import dev.lookstar.client.render.font.MsdfTextRenderer;
//import dev.lookstar.client.render.gui.GuiRenderer;
//import dev.lookstar.client.render.scissor.ScissorStack;
//import dev.lookstar.client.util.animation.AnimationMath;
//import dev.lookstar.client.util.color.ColorUtil;
//import net.minecraft.client.gui.GuiGraphics;
//import org.joml.Matrix4f;
//import org.lwjgl.glfw.GLFW;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * Автор exrateen
// * Дата создания: 12.09.2026, в 3:52
// */
//public class DrawConfig implements RenderGui {
//
//    private static final float CONTENT_W = 365f;
//    private static final float BODY_TOP_GAP = 8f;
//    private static final float VIEWPORT_H = 284f;
//
//    private static final float FIELD_H = 18f;
//    private static final float FIELD_W = 228f;
//    private static final float BTN_GAP = 4f;
//    private static final float SAVE_BTN_W = 58f;
//
//    private static final float LIST_TOP_GAP = 8f;
//    private static final float ROW_H = 22f;
//    private static final float ROW_GAP = 3f;
//    private static final float ROW_PAD = 6f;
//    private static final float DELETE_W = 42f;
//    private static final float DELETE_H = 14f;
//
//    private static final float TEXT_SIZE = 6f;
//    private static final float SMALL_TEXT_SIZE = 5f;
//    private static final float TEXT_H = 10f;
//    private static final float TEXT_Y = 8f;
//    private static final float SMALL_TEXT_Y = 9f;
//
//    private static final float SCROLL_STEP = 12f;
//    private static final int MAX_NAME_LENGTH = 32;
//    private static final long DELETE_CONFIRM_MS = 3000L;
//
//    private static final String FIELD_PLACEHOLDER = "Config name";
//    private static final String EMPTY_LABEL = "No configs saved";
//    private static final String ILLEGAL_NAME_CHARS = "/\\:*?\"<>|";
//
//    private final CsGuiManager manager;
//    private final List<String> names = new ArrayList<>();
//    private final CsTextField field = new CsTextField(MAX_NAME_LENGTH, c -> ILLEGAL_NAME_CHARS.indexOf(c) < 0);
//
//    private boolean wasVisible;
//
//    private String pendingDelete;
//    private long pendingDeleteAt;
//
//    private float scrollOffset;
//    private float targetScrollOffset;
//    private float maxScroll;
//
//    public DrawConfig(CsGuiManager manager) {
//        this.manager = manager;
//    }
//
//    private ConfigManager configs() {
//        return LookStarClient.getInstance().getConfigManager();
//    }
//
//    private int al(int color) {
//        return CsGuiStyle.withAlpha(color, manager.getOpenProgress());
//    }
//
//    private float getX() {
//        return CsGuiLayout.x + 120f;
//    }
//
//    private float getY() {
//        return CsGuiLayout.y + 38.5f;
//    }
//
//    private float getContentX() {
//        return getX() + 12f;
//    }
//
//    private float getBodyTop() {
//        return getY() - 30f + BODY_TOP_GAP;
//    }
//
//    private float getFieldY() {
//        return getBodyTop();
//    }
//
//    private float getSaveX() {
//        return getContentX() + FIELD_W + BTN_GAP;
//    }
//
//    private float getOpenX() {
//        return getSaveX() + SAVE_BTN_W + BTN_GAP;
//    }
//
//    private float getListTop() {
//        return getBodyTop() + FIELD_H + LIST_TOP_GAP;
//    }
//
//    private float getListBottom() {
//        return getBodyTop() + VIEWPORT_H;
//    }
//
//    private float getListH() {
//        return getListBottom() - getListTop();
//    }
//
//    private float getRowY(int index) {
//        return getListTop() + index * (ROW_H + ROW_GAP) + scrollOffset;
//    }
//
//    private float getDeleteX() {
//        return getContentX() + CONTENT_W - ROW_PAD - DELETE_W;
//    }
//
//    private float getDeleteY(float rowY) {
//        return rowY + (ROW_H - DELETE_H) / 2f;
//    }
//
//    private boolean isInside(float mouseX, float mouseY, float x, float y, float w, float h) {
//        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
//    }
//
//    private static float radius(float w, float h) {
//        return Math.min(w, h) / 6f;
//    }
//
//    private char iconOf(String name) {
//        return name.isEmpty() ? '?' : Character.toUpperCase(name.charAt(0));
//    }
//
//    private void refreshNames() {
//        names.clear();
//        names.addAll(configs().getAvailableConfigs());
//        names.sort(String.CASE_INSENSITIVE_ORDER);
//    }
//
//    private void updateScroll() {
//        float contentH = (names.size() * (ROW_H + ROW_GAP)) - ROW_GAP;
//        maxScroll = Math.max(0f, contentH - getListH());
//
//        targetScrollOffset = Math.clamp(targetScrollOffset, -maxScroll, 0f);
//        scrollOffset = AnimationMath.lerp(scrollOffset, targetScrollOffset, 0.25f);
//        if (Math.abs(scrollOffset - targetScrollOffset) < 0.1f) scrollOffset = targetScrollOffset;
//    }
//
//    private void saveTyped() {
//        String name = field.text().trim();
//        if (name.isEmpty()) return;
//
//        configs().saveConfig(name);
//        field.clear();
//        field.focus(false);
//        refreshNames();
//    }
//
//    private void load(String name) {
//        if (name.equals(configs().getCurrentConfigName())) return;
//        configs().loadConfig(name);
//    }
//
//    private void requestDelete(String name) {
//        long now = System.currentTimeMillis();
//
//        if (name.equals(pendingDelete) && now - pendingDeleteAt < DELETE_CONFIRM_MS) {
//            configs().deleteConfig(name);
//            pendingDelete = null;
//            refreshNames();
//            return;
//        }
//
//        pendingDelete = name;
//        pendingDeleteAt = now;
//    }
//
//    private boolean isDeleteArmed(String name) {
//        return name.equals(pendingDelete) && System.currentTimeMillis() - pendingDeleteAt < DELETE_CONFIRM_MS;
//    }
//
//    @Override
//    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
//        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 2) {
//            wasVisible = false;
//            return;
//        }
//
//        if (!wasVisible) {
//            refreshNames();
//            wasVisible = true;
//        }
//
//        boolean enabled = manager.getOpenProgress() > 0.999f;
//
//        updateScroll();
//
//        renderField(context, projection, enabled, mouseX, mouseY);
//        renderButton(context, projection, getSaveX(), SAVE_BTN_W, "save", enabled
//                && isInside(mouseX, mouseY, getSaveX(), getFieldY(), SAVE_BTN_W, FIELD_H));
//        renderButton(context, projection, getOpenX(), CONTENT_W - (getOpenX() - getContentX()), "folder", enabled
//                && isInside(mouseX, mouseY, getOpenX(), getFieldY(), CONTENT_W - (getOpenX() - getContentX()), FIELD_H));
//
//        if (names.isEmpty()) {
//            float labelX = getContentX() + (CONTENT_W / 2f) - (MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, EMPTY_LABEL, TEXT_SIZE) / 2f);
//            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, EMPTY_LABEL, labelX, getListTop() + 4f, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_LABEL), false);
//        }
//
//        ScissorStack.enable(getContentX() - 2f, getListTop() - 2f, CONTENT_W + 4f, getListH() + 4f);
//
//        String current = configs().getCurrentConfigName();
//
//        for (int i = 0; i < names.size(); i++) {
//            String name = names.get(i);
//            float rowY = getRowY(i);
//
//            if (rowY + ROW_H < getListTop() - 2f || rowY > getListBottom() + 2f) continue;
//
//            boolean active = name.equals(current);
//            boolean hover = enabled && isInside(mouseX, mouseY, getContentX(), rowY, CONTENT_W, ROW_H);
//
//            renderRow(context, projection, rowY, name, active, hover);
//        }
//
//        ScissorStack.disable();
//    }
//
//    private void renderField(GuiGraphics context, Matrix4f projection, boolean enabled, float mouseX, float mouseY) {
//        float x = getContentX();
//        float y = getFieldY();
//        float textX = x + 6f;
//        float textY = y + 6f;
//
//        boolean focused = field.focused();
//        boolean hover = enabled && isInside(mouseX, mouseY, x, y, FIELD_W, FIELD_H);
//        int bg = focused || hover ? CsGuiStyle.COL_SIDEBAR_HOVER : CsGuiStyle.COL_DESIGN_BG;
//        int outline = focused ? CsGuiStyle.COL_DESIGN_LOGO_ICON : CsGuiStyle.COL_DESIGN_OUTLINE;
//
//        GuiRenderer.drawRoundedRect(projection, x, y, FIELD_W, FIELD_H, radius(FIELD_W, FIELD_H), al(bg), false);
//        GuiRenderer.drawOutline(projection, x, y, FIELD_W, FIELD_H, radius(FIELD_W, FIELD_H), 1f, al(outline), false);
//
//        if (field.isEmpty() && !focused) {
//            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, FIELD_PLACEHOLDER, textX, textY, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_LABEL), false);
//            return;
//        }
//
//        field.drawSelection(projection, textX, y + 4f, TEXT_SIZE, TEXT_H, selectionColor());
//
//        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, field.text(), textX, textY, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_VALUE), false);
//
//        if (!focused) return;
//
//        float blink = (float) Math.sin(System.currentTimeMillis() / 200.0) * 0.5f + 0.5f;
//        GuiRenderer.drawRoundedRect(projection, field.cursorX(textX, TEXT_SIZE), y + 4f, 1f, TEXT_H, 0,
//                CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_VALUE, blink * manager.getOpenProgress()), false);
//    }
//
//    private int selectionColor() {
//        return CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_LOGO_ICON, 0.3f * manager.getOpenProgress());
//    }
//
//    private void renderButton(GuiGraphics context, Matrix4f projection, float x, float w, String label, boolean hover) {
//        float y = getFieldY();
//
//        int bg = hover ? CsGuiStyle.COL_SIDEBAR_HOVER : CsGuiStyle.COL_DESIGN_BG;
//        int color = hover ? CsGuiStyle.COL_DESIGN_VALUE : CsGuiStyle.COL_DESIGN_LABEL;
//
//        GuiRenderer.drawRoundedRect(projection, x, y, w, FIELD_H, radius(w, FIELD_H), al(bg), false);
//        GuiRenderer.drawOutline(projection, x, y, w, FIELD_H, radius(w, FIELD_H), 1f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);
//
//        float textW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, label, TEXT_SIZE);
//        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, label, x + (w / 2f) - (textW / 2f), y + 6f, TEXT_SIZE, al(color), false);
//    }
//
//    private void renderRow(GuiGraphics context, Matrix4f projection, float rowY, String name, boolean active, boolean hover) {
//        float x = getContentX();
//
//        int bg = ColorUtil.lerpColor(CsGuiStyle.COL_DESIGN_BG, CsGuiStyle.COL_SIDEBAR_ACTIVE_BG, active ? 1f : (hover ? 0.5f : 0f));
//        int outline = active ? CsGuiStyle.lerpColor(CsGuiStyle.COL_DESIGN_OUTLINE, CsGuiStyle.COL_DESIGN_LOGO_ICON, 0.7f) : CsGuiStyle.COL_DESIGN_OUTLINE;
//
//        GuiRenderer.drawRoundedRect(projection, x, rowY, CONTENT_W, ROW_H, radius(CONTENT_W, ROW_H), al(bg), false);
//        GuiRenderer.drawOutline(projection, x, rowY, CONTENT_W, ROW_H, radius(CONTENT_W, ROW_H), 1f, al(outline), false);
//
//        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, String.valueOf(iconOf(name)), x + ROW_PAD, rowY + TEXT_Y, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_LABEL), false);
//        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, name, x + ROW_PAD + 12f, rowY + TEXT_Y, TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_VALUE), false);
//
//        float deleteX = getDeleteX();
//        float deleteY = getDeleteY(rowY);
//        boolean armed = isDeleteArmed(name);
//
//        String deleteLabel = armed ? "sure?" : "delete";
//        float deleteTextW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, deleteLabel, SMALL_TEXT_SIZE);
//
//        GuiRenderer.drawRoundedRect(projection, deleteX, deleteY, DELETE_W, DELETE_H, radius(DELETE_W, DELETE_H), al(CsGuiStyle.COL_DESIGN_BG), false);
//        GuiRenderer.drawOutline(projection, deleteX, deleteY, DELETE_W, DELETE_H, radius(DELETE_W, DELETE_H), 1f, al(armed ? CsGuiStyle.COL_DESIGN_LOGO_ICON : CsGuiStyle.COL_DESIGN_OUTLINE), false);
//        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, deleteLabel, deleteX + (DELETE_W / 2f) - (deleteTextW / 2f), deleteY + 5f, SMALL_TEXT_SIZE, al(armed ? CsGuiStyle.COL_DESIGN_LOGO_ICON : CsGuiStyle.COL_DESIGN_LABEL), false);
//
//        if (!active) return;
//
//        String label = "active";
//        float labelW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, label, SMALL_TEXT_SIZE);
//        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, label, deleteX - ROW_PAD - labelW, rowY + SMALL_TEXT_Y, SMALL_TEXT_SIZE, al(CsGuiStyle.COL_DESIGN_LOGO_ICON), false);
//    }
//
//    @Override
//    public void mouseClicked(float mouseX, float mouseY, int button) {
//        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 2 || button != 0) {
//            return;
//        }
//
//        boolean insideField = isInside(mouseX, mouseY, getContentX(), getFieldY(), FIELD_W, FIELD_H);
//        field.focus(insideField);
//
//        if (insideField) {
//            field.mousePressed(mouseX, getContentX() + 6f, TEXT_SIZE);
//            return;
//        }
//
//        if (isInside(mouseX, mouseY, getSaveX(), getFieldY(), SAVE_BTN_W, FIELD_H)) {
//            saveTyped();
//            return;
//        }
//
//        float openW = CONTENT_W - (getOpenX() - getContentX());
//        if (isInside(mouseX, mouseY, getOpenX(), getFieldY(), openW, FIELD_H)) {
//            configs().openConfigFolder();
//            return;
//        }
//
//        if (mouseY < getListTop() || mouseY > getListBottom()) return;
//
//        for (int i = 0; i < names.size(); i++) {
//            float rowY = getRowY(i);
//
//            if (mouseY < rowY || mouseY > rowY + ROW_H) continue;
//
//            if (isInside(mouseX, mouseY, getDeleteX(), getDeleteY(rowY), DELETE_W, DELETE_H)) {
//                requestDelete(names.get(i));
//            } else {
//                load(names.get(i));
//            }
//            return;
//        }
//    }
//
//    @Override
//    public void mouseScrolled(float mouseX, float mouseY, double amount) {
//        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 2) {
//            return;
//        }
//
//        if (mouseX < getContentX() - 2f || mouseX > getContentX() + CONTENT_W + 2f) return;
//        if (mouseY < getListTop() - 2f || mouseY > getListBottom() + 2f) return;
//
//        updateScroll();
//        targetScrollOffset = Math.clamp(targetScrollOffset + (float) (amount * SCROLL_STEP), -maxScroll, 0f);
//    }
//
//    @Override
//    public void mouseReleased(float mouseX, float mouseY, int button) {
//        field.mouseReleased();
//    }
//
//    @Override
//    public void mouseDragged(float mouseX, float mouseY, int button) {
//        if (!manager.isExtraSelected() || manager.getSelectedExtraIndex() != 2 || button != 0) return;
//
//        field.mouseDragged(mouseX, getContentX() + 6f, TEXT_SIZE);
//    }
//
//    @Override
//    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//        if (field.keyPressed(keyCode, modifiers)) return true;
//        if (!field.focused()) return false;
//
//        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
//            saveTyped();
//            return true;
//        }
//
//        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
//            field.focus(false);
//            return true;
//        }
//
//        return false;
//    }
//
//    @Override
//    public boolean charTyped(char codePoint, int modifiers) {
//        return field.charTyped(codePoint);
//    }
//}
