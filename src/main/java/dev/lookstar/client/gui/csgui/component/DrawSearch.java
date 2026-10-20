package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.CsTextField;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.scissor.ScissorStack;
import dev.lookstar.client.util.animation.AnimationMath;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.function.Supplier;

public class DrawSearch implements RenderGui {

    private final CsGuiManager manager;
    private final CsTextField field = new CsTextField(MAX_TEXT_LENGTH, c -> c >= 32);

    private float cursorAlpha = 1f;
    private float scrollOffset = 0f;
    private float targetScrollOffset = 0f;
    private float placeholderAlpha = 1f;
    private long lastAnimStart;
    private String lastRenderedQuery = "";

    private static final Supplier<String> PLACEHOLDER = () -> TranslationManager.translate("lookstar.search.placeholder");
    private static final float TEXT_X = 31f;
    private static final float TEXT_Y = 10f;
    private static final float TEXT_SIZE = 7.5f;
    private static final float TEXT_H = 11f;
    private static final float MAX_TEXT_WIDTH = 75f;
    private static final float ROLL_OFFSET = 5f;
    private static final int MAX_TEXT_LENGTH = 30;

    private static final float BOX_W = 224f / 2f;
    private static final float BOX_H = 60f / 2f;

    public DrawSearch(CsGuiManager manager) {
        this.manager = manager;
    }

    private int al(int color) {
        return CsGuiStyle.withAlpha(color, manager.getOpenProgress());
    }

    private float boxX() {
        return CsGuiLayout.x + (CsGuiLayout.w - BOX_W) / 2f;
    }

    private float boxY() {
        return CsGuiLayout.y + 310f;
    }

    private void syncQuery(String previous) {
        lastRenderedQuery = previous;
        lastAnimStart = System.currentTimeMillis();
        CsGuiManager.setSearchQuery(field.text());
    }

    private void adoptExternalQuery() {
        String query = CsGuiManager.getSearchQuery();
        if (field.focused() || query.equals(field.text())) return;

        field.setText(query);
        lastRenderedQuery = query;
        lastAnimStart = 0L;
        scrollOffset = 0f;
        targetScrollOffset = 0f;
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        adoptExternalQuery();

        float x = boxX();
        float y = boxY();
        float r = CsGuiLayout.radius;

        GuiRenderer.drawRoundedRect(projection, x, y, BOX_W, BOX_H, r - 2, al(CsGuiStyle.COL_DESIGN_BG), false);
        GuiRenderer.drawOutline(projection, x, y, BOX_W, BOX_H, r - 2, 1.0f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);

        MsdfTextRenderer.text(context, MsdfTextRenderer.HUDICONS, "S", x + 8f, y + 8f, 13, al(CsGuiStyle.COL_DESIGN_LABEL), false);

        String query = field.text();
        boolean focused = field.focused();
        float textBaseX = x + TEXT_X;
        float textBaseY = y + TEXT_Y;

        if (query.isEmpty() && !focused) {
            placeholderAlpha = AnimationMath.lerp(placeholderAlpha, 1f, 0.1f);
            int color = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_LOGO_TEXT, placeholderAlpha * manager.getOpenProgress());
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, PLACEHOLDER.get(), textBaseX, textBaseY, TEXT_SIZE, color, false);
            return;
        }

        placeholderAlpha = AnimationMath.lerp(placeholderAlpha, 0f, 0.15f);
        if (placeholderAlpha > 0.01f) {
            int phColor = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_LOGO_TEXT, placeholderAlpha * manager.getOpenProgress());
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, PLACEHOLDER.get(), textBaseX, textBaseY, TEXT_SIZE, phColor, false);
        }

        float textWidth = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, query, TEXT_SIZE);
        float cursorOffset = field.cursorX(0f, TEXT_SIZE) - 1f;

        targetScrollOffset = textWidth > MAX_TEXT_WIDTH ? Math.min(0f, MAX_TEXT_WIDTH - cursorOffset) : 0f;
        scrollOffset = AnimationMath.lerp(scrollOffset, targetScrollOffset, 0.2f);
        if (Math.abs(scrollOffset - targetScrollOffset) < 0.1f) scrollOffset = targetScrollOffset;

        ScissorStack.enable(textBaseX - 2f, textBaseY - 5f, MAX_TEXT_WIDTH + 6f, 16f);

        field.drawSelection(projection, textBaseX + scrollOffset, textBaseY - 1f, TEXT_SIZE, TEXT_H,
                CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_LOGO_ICON, 0.35f * manager.getOpenProgress()));

        RollingTextRenderer.draw(context, query, lastRenderedQuery, lastAnimStart,
                textBaseX + scrollOffset, textBaseY, TEXT_SIZE, ROLL_OFFSET, al(CsGuiStyle.COL_DESIGN_VALUE));

        ScissorStack.disable();

        if (!focused) return;

        float blink = (float) Math.sin(System.currentTimeMillis() / 200.0) * 0.5f + 0.5f;
        cursorAlpha = AnimationMath.lerp(cursorAlpha, blink, 0.3f);

        if (cursorAlpha <= 0.05f) return;

        int cursorColor = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_VALUE, cursorAlpha * manager.getOpenProgress());
        GuiRenderer.drawRoundedRect(projection, field.cursorX(textBaseX + scrollOffset, TEXT_SIZE), textBaseY - 1f, 1f, TEXT_H, 0, cursorColor, false);
    }

    @Override
    public void mouseClicked(float mouseX, float mouseY, int button) {
        float x = boxX();
        float y = boxY();

        boolean inside = mouseX >= x && mouseX <= x + BOX_W && mouseY >= y && mouseY <= y + BOX_H;
        field.focus(inside);

        if (inside) field.mousePressed(mouseX, x + TEXT_X, TEXT_SIZE);
    }

    @Override
    public void mouseReleased(float mouseX, float mouseY, int button) {
        field.mouseReleased();
    }

    @Override
    public void mouseDragged(float mouseX, float mouseY, int button) {
        if (button != 0) return;

        field.mouseDragged(mouseX, boxX() + TEXT_X, TEXT_SIZE);
    }

    @Override
    public void onClose() {
        field.focus(false);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        String before = field.text();

        if (field.keyPressed(keyCode, modifiers)) {
            if (!field.text().equals(before)) syncQuery(before);
            return true;
        }

        if (!field.focused()) return false;

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            field.focus(false);
            return true;
        }

        return false;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        String before = field.text();

        if (!field.charTyped(codePoint)) return false;

        if (!field.text().equals(before)) syncQuery(before);
        return true;
    }
}
