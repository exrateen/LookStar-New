package dev.lookstar.client.gui.clickgui.components;

import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.joml.Matrix4f;

import java.util.function.Consumer;

import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.*;

public class SearchTextField {
    private final Consumer<String> onType;
    private final float w;
    private final float h;
    private float x;
    private float y;
    private String text = "";
    private String lastText = "";
    private long lastAnimStart;
    private boolean focused = false;

    public SearchTextField(float w, float h, Consumer<String> onType) {
        this.w = w;
        this.h = h;
        this.onType = onType;
    }

    public void updatePosition(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public void draw(GuiGraphics context, Matrix4f matrix) {
        GuiRenderer.drawRoundedRect(matrix, x, y, w, h, 6, COLOR_BG_PANEL, false);
        GuiRenderer.drawOutline(matrix, x, y, w, h, 6, 1.0F, focused ? TEXT_COLOR : COLOR_OUTLINE, false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.HUDICONS, "S", x + 6, y + 6, 10.0F, TEXT_DIM, false);
        float textX = x + 22;
        float textY = y + 7;
        float fontSize = 8.0F;
        if (text.isEmpty() && !focused) {
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, TranslationManager.translate("lookstar.search.placeholder"), textX, textY, fontSize, TEXT_DIM, false);
        } else {
            int color = focused ? TEXT_COLOR : TEXT_DIM;
            if (RollingTextRenderer.draw(context, text, lastText, lastAnimStart, textX, textY, fontSize, 5.0F, color)) {
                lastText = text;
            }
        }
        if (focused && (System.currentTimeMillis() % 1000 < 500)) {
            float cursorX = textX + MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, text, fontSize) + 1;
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, "_", cursorX, textY, fontSize, TEXT_COLOR, false);
        }
    }

    public void mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            focused = mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    public boolean keyPressed(KeyEvent event) {
        if (!focused) return false;
        if (event.key() == 259) {
            if (!text.isEmpty()) {
                lastText = text;
                text = text.substring(0, text.length() - 1);
                lastAnimStart = System.currentTimeMillis();
                onType.accept(text);
            }
            return true;
        }
        if (event.key() == 256 || event.key() == 257) {
            focused = false;
            return true;
        }
        return false;
    }

    public boolean charTyped(CharacterEvent event) {
        if (focused && text.length() < 24 && event.isAllowedChatCharacter()) {
            lastText = text;
            text += event.codepointAsString();
            lastAnimStart = System.currentTimeMillis();
            onType.accept(text);
            return true;
        }
        return false;
    }

    public String getText() {
        return this.text;
    }

    public boolean isFocused() {
        return this.focused;
    }

    public float getY() { return y; }
    public float getHeight() { return h; }
}
