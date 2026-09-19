package dev.lookstar.client.gui.clickgui.panel;

import dev.lookstar.client.gui.clickgui.ClickGuiStyle;
import dev.lookstar.client.gui.clickgui.components.SettingControl;
import dev.lookstar.client.gui.clickgui.components.impl.*;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.setting.ModuleSetting;
import dev.lookstar.client.module.setting.impl.*;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.*;

public class ModuleToggleButton {
    private static final Minecraft mc = Minecraft.getInstance();

    private static final float NAME_FONT_SIZE = 8.5F;
    private static final float MIN_NAME_FONT_SIZE = 5.8F;
    private static final float SETTINGS_SLIDE_OFFSET = 8.0F;
    private static final float VISIBLE_THRESHOLD = 0.01F;
    private final ClientModule module;
    private final String searchName;
    private final Animation expandAnim = new Animation(260, Easing.FIGMA_EASE_IN_OUT);
    private final Animation toggleAnim = new Animation(150, Easing.CUBIC_OUT);
    private final Animation searchAnim = new Animation(250, Easing.CUBIC_OUT);
    private final List<SettingControl> settingComponents = new ArrayList<>();
    public float x;
    public float y;
    public float width;
    private float searchAlpha = 1.0F;
    private boolean initialized = false;

    public ModuleToggleButton(ClientModule module) {
        this.module = module;
        this.searchName = module.getName().toLowerCase(java.util.Locale.ROOT);
        for (ModuleSetting s : module.getSettings()) {
            SettingControl component = switch (s) {
                case BooleanSetting bs -> new BooleanSettingControl(bs);
                case NumberSetting ns -> new NumberSettingControl(ns);
                case ModeSetting ms -> new ModeSettingControl(ms);
                case MultiBooleanSetting mbs -> new MultiBooleanSettingControl(mbs);
                case KeyBindSetting bns -> new KeyBindSettingControl(bns);
                case StringSetting ss -> new StringSettingControl(ss);
                case ColorSetting cs -> new ColorSettingControl(cs);
                default -> null;
            };
            if (component != null) settingComponents.add(component);
        }
        searchAnim.setReversed(true);
    }

    public void draw(GuiGraphics context, Matrix4f matrix, int mouseX, int mouseY, float animationScale, float animationOriginX, float animationOriginY, int parentScissorX, int parentScissorY, int parentScissorWidth, int parentScissorHeight, boolean matchesFilter) {
        if (matchesFilter) {
            if (!searchAnim.isReversed()) searchAnim.reverse();
        } else {
            if (searchAnim.isReversed()) searchAnim.start();
        }

        this.searchAlpha = 1.0F - (float) searchAnim.getOutput();

        if (!initialized) {
            if (module.isState()) {
                toggleAnim.setReversed(false);
                toggleAnim.setStartTime(System.currentTimeMillis() - 1000);
            }

            if (module.isExtended()) {
                expandAnim.setReversed(false);
                expandAnim.setStartTime(System.currentTimeMillis() - 1000);
            }

            initialized = true;
        }

        if (module.isExtended() == expandAnim.isReversed()) {
            if (module.isExtended()) {
                expandAnim.start();
            } else {
                expandAnim.reverse();
            }
        }

        boolean enabled = module.isState();

        if (enabled == toggleAnim.isReversed()) {
            if (enabled) {
                toggleAnim.start();
            } else {
                toggleAnim.reverse();
            }
        }

        if (searchAlpha <= VISIBLE_THRESHOLD) return;

        float animValue = (float) expandAnim.getOutput();
        float settingsHeight = getSettingsHeight();

        int t = applyAlpha(enabled ? GRAD_ON_TOP : GRAD_OFF_TOP, searchAlpha);
        int b = applyAlpha(enabled ? GRAD_ON_BOT : GRAD_OFF_BOT, searchAlpha);
        int outlineColor = applyAlpha(COLOR_RECT_OUTLINE, searchAlpha);
        int textColor = applyAlpha(TEXT_COLOR, searchAlpha);
        int textDimColor = applyAlpha(TEXT_DIM, searchAlpha);
        int settingsBgColor = applyAlpha(SETTING_BG, searchAlpha);

        if (animValue > VISIBLE_THRESHOLD && !settingComponents.isEmpty()) {
            float settingsH = settingsHeight * animValue;

            GuiRenderer.drawRoundedRect(matrix, x, y, width, MODULE_H, 8, 8, 0, 0, false, t, b);
            GuiRenderer.drawRoundedRect(matrix, x, y + MODULE_H, width, settingsH, 0, 0, 8, 8, false, settingsBgColor);
            GuiRenderer.drawOutline(matrix, x, y, width, MODULE_H + settingsH, 8, 1.0F, outlineColor, false);

            drawClippedSettings(context, matrix, mouseX, mouseY, animValue, settingsH, settingsHeight, animationScale, animationOriginX, animationOriginY, parentScissorX, parentScissorY, parentScissorWidth, parentScissorHeight);
        } else {
            GuiRenderer.drawRoundedRect(matrix, x, y, width, MODULE_H, 8, false, t, b);
            GuiRenderer.drawOutline(matrix, x, y, width, MODULE_H, 8, 1.0F, outlineColor, false);
        }

        if (!settingComponents.isEmpty()) {
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, "...", x + 6, y + 1, 12.0F, textColor, false);
        }

        float toggleX = x + width - 24;
        float textX = !settingComponents.isEmpty() ? x + 20 : x + 10;

        drawFittedName(context, module.getName(), textX, y + 6, toggleX - textX - 5, enabled ? textColor : textDimColor);
        drawToggle(matrix, toggleX, y + 6, enabled);
    }

    public float getFullHeight() {
        float animValue = (float) expandAnim.getOutput();
        return MODULE_H + (!settingComponents.isEmpty() ? getSettingsHeight() * animValue : 0);
    }

    public float getLayoutHeight() {
        float animValue = (float) expandAnim.getOutput();
        return MODULE_H + (!settingComponents.isEmpty() ? getSettingsHeight() * animValue : 0);
    }

    public String getSearchName() {
        return this.searchName;
    }

    public boolean matchesFilter(String lcFilter) {
        return lcFilter.isEmpty() || searchName.contains(lcFilter);
    }

    private int applyAlpha(int color, float alpha) {
        int a = (int) (((color >> 24) & 255) * alpha);
        return (color & 16777215) | (a << 24);
    }

    private void drawToggle(Matrix4f matrix, float x, float y, boolean enabled) {
        float tw = 18;
        float th = 10;
        float animOut = (float) toggleAnim.getOutput();
        int bgColor = ClickGuiStyle.mix(ClickGuiStyle.TOGGLE_OFF, ClickGuiStyle.TOGGLE_ON, animOut);
        GuiRenderer.drawRoundedRect(matrix, x, y, tw, th, th / 2.0F, applyAlpha(bgColor, searchAlpha), false);
        float cx = x + 2 + (tw - 10) * animOut;
        GuiRenderer.drawRoundedRect(matrix, cx, y + 1.5F, 7, 7, 3.5F, applyAlpha(-1, searchAlpha), false);
    }

    public void mouseClicked(double mouseX, double mouseY, int button) {
        if (searchAlpha < 0.2F) return;
        if (mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + MODULE_H) {
            if (button == 0) {
                module.toggle();
            }
            if (button == 1 && !settingComponents.isEmpty()) {
                module.setExtended(!module.isExtended());
            }
            return;
        }
        if (module.isExtended() && expandAnim.getOutput() > 0.1f) {
            layoutSettings((float) expandAnim.getOutput());
            for (SettingControl comp : settingComponents) {
                if (!comp.setting.isVisible()) continue;
                if (comp.isHovered(mouseX, mouseY)) {
                    comp.mouseClicked(mouseX, mouseY, button);
                    break;
                }
            }
        }
    }

    public void mouseReleased(double mouseX, double mouseY, int button) {
        if (searchAlpha < 0.2F) return;
        if (!module.isExtended() || expandAnim.getOutput() <= 0.1f) return;
        layoutSettings((float) expandAnim.getOutput());
        for (SettingControl comp : settingComponents) {
            if (!comp.setting.isVisible()) continue;
            comp.mouseReleased(mouseX, mouseY, button);
        }
    }

    private void drawFittedName(GuiGraphics context, String name, float x, float y, float maxWidth, int color) {
        float width = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, name, NAME_FONT_SIZE);
        float size = width > maxWidth ? Math.max(MIN_NAME_FONT_SIZE, NAME_FONT_SIZE * (maxWidth / width)) : NAME_FONT_SIZE;
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, name, x, y + (NAME_FONT_SIZE - size) * 0.5F, size, color, false);
    }

    private float getSettingsHeight() {
        if (settingComponents.isEmpty()) return 0;
        float totalH = 4;
        for (SettingControl comp : settingComponents) {
            if (comp.setting.isVisible()) {
                totalH += comp.getHeight();
            }
        }
        return totalH > 4 ? totalH + 4 : 0;
    }

    private void layoutSettings(float expansion) {
        float startY = y + MODULE_H + 4 - ((1.0F - expansion) * SETTINGS_SLIDE_OFFSET);
        for (SettingControl comp : settingComponents) {
            if (!comp.setting.isVisible()) continue;
            comp.x = this.x;
            comp.y = startY;
            comp.width = this.width;
            startY += comp.getHeight();
        }
    }

    private void drawClippedSettings(GuiGraphics context, Matrix4f matrix, int mouseX, int mouseY, float expansion, float currentHeight, float settingsHeight, float animationScale, float animationOriginX, float animationOriginY, int parentScissorX, int parentScissorY, int parentScissorWidth, int parentScissorHeight) {
        double screenHeight = mc.getWindow().getScreenHeight();
        float factorX = (float) mc.getWindow().getScreenWidth() / GuiRenderer.getFixedScaledWidth();
        float factorY = (float) mc.getWindow().getScreenHeight() / GuiRenderer.getFixedScaledHeight();
        float scissorX = transform(x, animationOriginX, animationScale);
        float scissorY = transform(y + MODULE_H, animationOriginY, animationScale);
        float scissorW = width * animationScale;
        float actualH = settingsHeight * expansion;
        float scissorH = Math.max(0.0F, Math.max(currentHeight, actualH)) * animationScale;
        int moduleScissorX = (int) (scissorX * factorX);
        int moduleScissorY = (int) (screenHeight - ((scissorY + scissorH) * factorY));
        int moduleScissorWidth = (int) (scissorW * factorX);
        int moduleScissorHeight = (int) (scissorH * factorY);
        int intersectX = Math.max(moduleScissorX, parentScissorX);
        int intersectY = Math.max(moduleScissorY, parentScissorY);
        int intersectRight = Math.min(moduleScissorX + moduleScissorWidth, parentScissorX + parentScissorWidth);
        int intersectTop = Math.min(moduleScissorY + moduleScissorHeight, parentScissorY + parentScissorHeight);
        int intersectWidth = Math.max(0, intersectRight - intersectX);
        int intersectHeight = Math.max(0, intersectTop - intersectY);
        if (intersectWidth > 0 && intersectHeight > 0) {
            layoutSettings(expansion);
            boolean fullyInsideParent = intersectX == parentScissorX && intersectY == parentScissorY
                    && intersectWidth == parentScissorWidth && intersectHeight == parentScissorHeight;
            if (!fullyInsideParent) {
                GL11.glScissor(intersectX, intersectY, intersectWidth, intersectHeight);
            }
            try {
                for (SettingControl comp : settingComponents) {
                    if (!comp.setting.isVisible()) continue;
                    comp.draw(context, matrix, mouseX, mouseY);
                }
            } finally {
                if (!fullyInsideParent) {
                    GL11.glScissor(parentScissorX, parentScissorY, parentScissorWidth, parentScissorHeight);
                }
            }
        }
    }

    private float transform(float value, float origin, float scale) {
        return origin + (value - origin) * scale;
    }

    public ClientModule getModule() {
        return this.module;
    }

    public List<SettingControl> getSettingComponents() {
        return this.settingComponents;
    }
}
