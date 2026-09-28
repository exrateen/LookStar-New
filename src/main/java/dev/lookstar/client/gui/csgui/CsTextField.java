package dev.lookstar.client.gui.csgui;

import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.IntPredicate;
import java.util.function.Supplier;

public class CsTextField {

    private static final int ACCEL = GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER;

    private final int maxLength;
    private final IntPredicate filter;

    private Supplier<List<String>> suggestions;

    private String text = "";
    private int cursor;
    private int anchor = -1;
    private boolean focused;
    private boolean dragging;

    public CsTextField(int maxLength, IntPredicate filter) {
        this.maxLength = maxLength;
        this.filter = filter;
    }

    public void setSuggestions(Supplier<List<String>> suggestions) {
        this.suggestions = suggestions;
    }

    public String text() {
        return text;
    }

    public boolean isEmpty() {
        return text.isEmpty();
    }

    public boolean focused() {
        return focused;
    }

    public void focus(boolean focused) {
        if (this.focused == focused) return;
        this.focused = focused;
        if (focused) return;
        dragging = false;
        anchor = -1;
    }

    public void setText(String value) {
        text = value;
        cursor = value.length();
        anchor = -1;
    }

    public void clear() {
        text = "";
        cursor = 0;
        anchor = -1;
    }

    public boolean hasSelection() {
        return anchor >= 0 && anchor != cursor;
    }

    public String selectedText() {
        return hasSelection() ? text.substring(selectionStart(), selectionEnd()) : "";
    }

    public String suggestionSuffix() {
        String candidate = suggestion();
        return candidate == null ? "" : candidate.substring(text.length());
    }

    public float cursorX(float textX, float size) {
        return textX + MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, text.substring(0, cursor), size) + 1f;
    }

    public boolean keyPressed(int keyCode, int modifiers) {
        if (!focused) return false;

        if ((modifiers & ACCEL) != 0) {
            return switch (keyCode) {
                case GLFW.GLFW_KEY_A -> selectAll();
                case GLFW.GLFW_KEY_C -> copy();
                case GLFW.GLFW_KEY_V -> paste();
                default -> false;
            };
        }

        boolean extend = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0;

        return switch (keyCode) {
            case GLFW.GLFW_KEY_LEFT -> moveCursor(cursor - 1, extend);
            case GLFW.GLFW_KEY_RIGHT -> moveCursor(cursor + 1, extend);
            case GLFW.GLFW_KEY_HOME -> moveCursor(0, extend);
            case GLFW.GLFW_KEY_END -> moveCursor(text.length(), extend);
            case GLFW.GLFW_KEY_BACKSPACE -> deleteBefore();
            case GLFW.GLFW_KEY_DELETE -> deleteAfter();
            case GLFW.GLFW_KEY_TAB -> applySuggestion();
            default -> false;
        };
    }

    public boolean charTyped(char codePoint) {
        if (!focused) return false;
        if (codePoint < 32) return false;
        if (!filter.test(codePoint)) return true;

        insert(String.valueOf(codePoint));
        return true;
    }

    public void mousePressed(float mouseX, float textX, float size) {
        if (!focused) return;

        dragging = true;
        anchor = -1;
        cursor = indexAt(mouseX, textX, size);
    }

    public void mouseDragged(float mouseX, float textX, float size) {
        if (!focused || !dragging) return;

        if (anchor < 0) anchor = cursor;
        cursor = indexAt(mouseX, textX, size);
    }

    public void mouseReleased() {
        dragging = false;
    }

    private int selectionStart() {
        int start = anchor < 0 ? cursor : Math.min(anchor, cursor);
        return Math.clamp(start, 0, text.length());
    }

    private int selectionEnd() {
        int end = anchor < 0 ? cursor : Math.max(anchor, cursor);
        return Math.clamp(end, 0, text.length());
    }

    public void drawSelection(Matrix4f projection, float textX, float textY, float size, float h, int color) {
        if (!hasSelection()) return;

        int start = selectionStart();
        int end = selectionEnd();
        if (start >= end) return;

        float startX = textX + MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, text.substring(0, start), size);
        float endX = textX + MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, text.substring(0, end), size);

        GuiRenderer.drawRoundedRect(projection, startX, textY, Math.max(endX - startX, 1f), h, 1f, color, false);
    }
    private int indexAt(float mouseX, float textX, float size) {
        if (mouseX <= textX) return 0;

        float offset = mouseX - textX;
        for (int i = 1; i <= text.length(); i++) {
            if (offset < MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, text.substring(0, i), size)) return i - 1;
        }

        return text.length();
    }

    private String suggestion() {
        if (suggestions == null || text.isEmpty() || cursor != text.length()) return null;

        for (String candidate : suggestions.get()) {
            if (candidate == null || candidate.length() <= text.length()) continue;
            if (candidate.regionMatches(true, 0, text, 0, text.length())) return candidate;
        }

        return null;
    }

    private boolean applySuggestion() {
        String candidate = suggestion();
        if (candidate == null) return false;

        setText(candidate);
        return true;
    }

    private boolean selectAll() {
        if (text.isEmpty()) return true;

        anchor = 0;
        cursor = text.length();
        return true;
    }

    private boolean copy() {
        String selected = selectedText();
        if (!selected.isEmpty()) Minecraft.getInstance().keyboardHandler.setClipboard(selected);
        return true;
    }

    private boolean paste() {
        String clipboard = Minecraft.getInstance().keyboardHandler.getClipboard();
        if (clipboard == null || clipboard.isEmpty()) return true;

        insert(clipboard);
        return true;
    }

    private boolean moveCursor(int index, boolean extend) {
        if (!extend) {
            anchor = -1;
        } else if (anchor < 0) {
            anchor = cursor;
        }

        cursor = Math.clamp(index, 0, text.length());
        return true;
    }

    private boolean deleteBefore() {
        if (hasSelection()) {
            removeSelection();
            return true;
        }

        if (cursor == 0) return true;

        text = text.substring(0, cursor - 1) + text.substring(cursor);
        cursor--;
        return true;
    }

    private boolean deleteAfter() {
        if (hasSelection()) {
            removeSelection();
            return true;
        }

        if (cursor == text.length()) return true;

        text = text.substring(0, cursor) + text.substring(cursor + 1);
        return true;
    }

    private void removeSelection() {
        if (!hasSelection()) return;

        int start = selectionStart();
        int end = selectionEnd();

        text = text.substring(0, start) + text.substring(end);
        cursor = start;
        anchor = -1;
    }

    private void insert(String raw) {
        removeSelection();

        String clean = sanitize(raw, maxLength - text.length(), filter);
        if (clean.isEmpty()) return;

        text = text.substring(0, cursor) + clean + text.substring(cursor);
        cursor += clean.length();
    }

    static String sanitize(String raw, int room, IntPredicate filter) {
        StringBuilder builder = new StringBuilder();

        for (int i = 0; i < raw.length() && builder.length() < room; i++) {
            char c = raw.charAt(i);

            if (c == '\n' || c == '\r' || c == '\t') {
                if (builder.length() == 0 || builder.charAt(builder.length() - 1) == ' ') continue;
                c = ' ';
            }

            if (c < 32 || !filter.test(c)) continue;
            builder.append(c);
        }

        return builder.toString();
    }
}
