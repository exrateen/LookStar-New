package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.gui.clickgui.components.RollingTextRenderer;
import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.scissor.ScissorStack;
import dev.lookstar.client.util.animation.AnimationMath;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

public class DrawSearch implements RenderGui {

    private final CsGuiManager manager;
    private boolean focused;
    private float cursorAlpha = 1f;
    private float scrollOffset = 0f;
    private float targetScrollOffset = 0f;
    private float placeholderAlpha = 1f;
    private long lastAnimStart;
    private String lastRenderedQuery = "";

    private static final String PLACEHOLDER = "Search modules";
    private static final float TEXT_X = 31f;
    private static final float TEXT_Y = 10f;
    private static final float TEXT_SIZE = 7.5f;
    private static final float MAX_TEXT_WIDTH = 75f;
    private static final float ROLL_OFFSET = 5f;

    public DrawSearch(CsGuiManager manager) {
        this.manager = manager;
    }

    private int al(int color) {
        return CsGuiStyle.withAlpha(color, manager.getOpenProgress());
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        float w = 224f / 2f;
        float h = 60f / 2f;
        float x = CsGuiLayout.x + (CsGuiLayout.w - w) / 2f;
        float y = CsGuiLayout.y + 310f;
        float r = CsGuiLayout.radius;

        GuiRenderer.drawRoundedRect(projection, x, y, w, h, r - 2, al(CsGuiStyle.COL_DESIGN_BG), false);
        GuiRenderer.drawOutline(projection, x, y, w, h, r - 2, 1.0f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);

        MsdfTextRenderer.text(context, MsdfTextRenderer.HUDICONS, "S", x + 8f, y + 8f, 13, al(CsGuiStyle.COL_DESIGN_LABEL), false);

        String query = CsGuiManager.getSearchQuery();
        float textBaseX = x + TEXT_X;
        float textBaseY = y + TEXT_Y;

        if (query.isEmpty() && !focused) {
            placeholderAlpha = AnimationMath.lerp(placeholderAlpha, 1f, 0.1f);
            int color = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_LOGO_TEXT, placeholderAlpha * manager.getOpenProgress());
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, PLACEHOLDER, textBaseX, textBaseY, TEXT_SIZE, color, false);
        } else {
            placeholderAlpha = AnimationMath.lerp(placeholderAlpha, 0f, 0.15f);
            if (placeholderAlpha > 0.01f) {
                int phColor = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_LOGO_TEXT, placeholderAlpha * manager.getOpenProgress());
                MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, PLACEHOLDER, textBaseX, textBaseY, TEXT_SIZE, phColor, false);
            }

            float textWidth = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, query, TEXT_SIZE);

            if (textWidth > MAX_TEXT_WIDTH) {
                targetScrollOffset = -(textWidth - MAX_TEXT_WIDTH);
            } else {
                targetScrollOffset = 0f;
            }
            scrollOffset = AnimationMath.lerp(scrollOffset, targetScrollOffset, 0.2f);
            if (Math.abs(scrollOffset - targetScrollOffset) < 0.1f) scrollOffset = targetScrollOffset;

            ScissorStack.enable(textBaseX - 2f, textBaseY - 5f, MAX_TEXT_WIDTH + 6f, 16f);

            int textColor = al(CsGuiStyle.COL_DESIGN_VALUE);
            RollingTextRenderer.draw(context, query, lastRenderedQuery, lastAnimStart,
                    textBaseX + scrollOffset, textBaseY, TEXT_SIZE, ROLL_OFFSET, textColor);

            ScissorStack.disable();

            if (focused) {
                float blink = (float) Math.sin(System.currentTimeMillis() / 200.0) * 0.5f + 0.5f;
                cursorAlpha = AnimationMath.lerp(cursorAlpha, blink, 0.3f);

                if (cursorAlpha > 0.05f) {
                    float cursorX = textBaseX + scrollOffset + textWidth + 1f;
                    int cursorColor = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_VALUE, cursorAlpha * manager.getOpenProgress());
                    GuiRenderer.drawRoundedRect(projection, cursorX, textBaseY - 1f, 1f, 11f, 0, cursorColor, false);
                }
            }
        }
    }

    @Override
    public void mouseClicked(float mouseX, float mouseY, int button) {
        float w = 224f / 2f;
        float h = 60f / 2f;
        float x = CsGuiLayout.x + (CsGuiLayout.w - w) / 2f;
        float y = CsGuiLayout.y + 310f;

        boolean wasFocused = focused;
        focused = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        if (focused && !wasFocused) {
            scrollOffset = 0f;
            targetScrollOffset = 0f;
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!focused) return false;

        if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            String q = CsGuiManager.getSearchQuery();
            if (!q.isEmpty()) {
                lastRenderedQuery = q;
                lastAnimStart = System.currentTimeMillis();
                CsGuiManager.setSearchQuery(q.substring(0, q.length() - 1));
            }
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            focused = false;
            return true;
        }

        return false;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (!focused) return false;
        if (codePoint < 32) return false;

        String q = CsGuiManager.getSearchQuery();
        if (q.length() >= 30) return false;

        lastRenderedQuery = q;
        lastAnimStart = System.currentTimeMillis();
        CsGuiManager.setSearchQuery(q + codePoint);
        return true;
    }
}
