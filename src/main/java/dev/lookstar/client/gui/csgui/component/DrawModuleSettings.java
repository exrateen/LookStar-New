package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.gui.clickgui.components.SettingControl;
import dev.lookstar.client.gui.clickgui.components.impl.BooleanSettingControl;
import dev.lookstar.client.gui.clickgui.components.impl.ColorSettingControl;
import dev.lookstar.client.gui.clickgui.components.impl.KeyBindSettingControl;
import dev.lookstar.client.gui.clickgui.components.impl.ModeSettingControl;
import dev.lookstar.client.gui.clickgui.components.impl.MultiBooleanSettingControl;
import dev.lookstar.client.gui.clickgui.components.impl.NumberSettingControl;
import dev.lookstar.client.gui.clickgui.components.impl.StringSettingControl;
import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.setting.ModuleSetting;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.KeyBindSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.MultiBooleanSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.module.setting.impl.StringSetting;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.scissor.ScissorStack;
import dev.lookstar.client.util.animation.AnimationMath;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Панель настроек модуля в правой части csgui.
 * Открывается ПКМ по карточке модуля и выезжает из-за правого края окна.
 * Автор exrateen
 */
public class DrawModuleSettings implements RenderGui {

    private static final float HEADER_H = 34f;
    private static final float PAD_X = 6f;
    private static final float ROW_GAP = 3f;
    private static final float CLOSE_SIZE = 13f;
    private static final float SCROLL_STEP = 14f;
    private static final float NAME_SIZE = 8.5f;

    private final CsGuiManager manager;
    private final Map<ClientModule, List<SettingControl>> settingControls = new HashMap<>();

    private ClientModule lastModule;
    private float closeHoverAnim;
    private float scrollOffset;
    private float targetScrollOffset;
    private float maxScroll;

    public DrawModuleSettings(CsGuiManager manager) {
        this.manager = manager;
    }

    private List<SettingControl> controls(ClientModule module) {
        return settingControls.computeIfAbsent(module, m -> {
            List<SettingControl> list = new ArrayList<>();
            for (ModuleSetting setting : m.getSettings()) {
                SettingControl control = switch (setting) {
                    case BooleanSetting s -> new BooleanSettingControl(s);
                    case NumberSetting s -> new NumberSettingControl(s);
                    case ModeSetting s -> new ModeSettingControl(s);
                    case MultiBooleanSetting s -> new MultiBooleanSettingControl(s);
                    case KeyBindSetting s -> new KeyBindSettingControl(s);
                    case StringSetting s -> new StringSettingControl(s);
                    case ColorSetting s -> new ColorSettingControl(s);
                    default -> null;
                };
                if (control != null) list.add(control);
            }
            return list;
        });
    }

    private float panelWidth() {
        return CsGuiLayout.w - CsGuiLayout.SETTINGS_SPLIT;
    }

    /** Позиция панели с учётом анимации: при progress = 0 панель полностью за правым краем окна. */
    private float panelX(float progress) {
        return CsGuiLayout.x + CsGuiLayout.SETTINGS_SPLIT + (1f - progress) * panelWidth();
    }

    private float listTop() {
        return CsGuiLayout.y + HEADER_H;
    }

    private float listBottom() {
        return CsGuiLayout.y + CsGuiLayout.h - 4f;
    }

    private boolean insidePanel(float progress, float mouseX, float mouseY) {
        float x = panelX(progress);
        return mouseX >= x && mouseX <= x + panelWidth()
                && mouseY >= CsGuiLayout.y && mouseY <= CsGuiLayout.y + CsGuiLayout.h;
    }

    private void resetState() {
        StringSettingControl.focusedControl = null;
        scrollOffset = 0f;
        targetScrollOffset = 0f;
        closeHoverAnim = 0f;
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        ClientModule module = manager.getSettingsModule();

        if (module == null) {
            if (lastModule != null) {
                resetState();
                lastModule = null;
            }
            return;
        }

        if (module != lastModule) {
            lastModule = module;
            resetState();
        }

        if (manager.isExtraSelected()) return;

        float p = manager.getSettingsProgress();
        if (p <= 0.001f) return;

        float panelX = panelX(p);
        float panelW = panelWidth();
        float panelY = CsGuiLayout.y;
        float panelH = CsGuiLayout.h;

        // Панель выезжает из-за правого края: обрезаем всё за границей главного окна
        ScissorStack.enable(CsGuiLayout.x, CsGuiLayout.y, CsGuiLayout.w, CsGuiLayout.h);

        int bg = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_BG, p);
        int outline = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_OUTLINE, p);

        // Рисуем панель прижатой правым краем к границе окна: скруглённые углы
        // панели всегда совпадают со скруглёнными углами окна, и они никогда
        // не обрезаются scissor'ом в квадратные
        float visibleW = panelW * p;
        float rightRadius = Math.min(CsGuiLayout.radius, visibleW * 0.5f);
        GuiRenderer.drawRoundedRect(projection, panelX, panelY, visibleW, panelH,
                0f, rightRadius, rightRadius, 0f, false, bg);
        GuiRenderer.drawOutline(projection, panelX, panelY, visibleW, panelH,
                0f, rightRadius, rightRadius, 0f, 1.0f, outline, false);

        // Заголовок
        String name = module.getName();
        float nameSize = NAME_SIZE;
        float maxNameW = panelW - CLOSE_SIZE - PAD_X * 2f - 8f;
        float nameW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, name, nameSize);
        if (nameW > maxNameW) nameSize = Math.max(5f, nameSize * (maxNameW / nameW));
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, name,
                panelX + 8f, panelY + 11f, nameSize, CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_VALUE, p), false);

        // Кнопка закрыть
        float closeX = panelX + panelW - CLOSE_SIZE - 8f;
        float closeY = panelY + 9f;
        boolean closeHover = mouseX >= closeX && mouseX <= closeX + CLOSE_SIZE
                && mouseY >= closeY && mouseY <= closeY + CLOSE_SIZE;
        float closeTarget = closeHover ? 1f : 0f;
        closeHoverAnim = AnimationMath.lerp(closeHoverAnim, closeTarget, 0.25f);
        if (Math.abs(closeHoverAnim - closeTarget) < 0.01f) closeHoverAnim = closeTarget;

        int closeBg = CsGuiStyle.lerpColor(CsGuiStyle.MODULE_ACTIVE_BG, CsGuiStyle.COL_SIDEBAR_HOVER, closeHoverAnim);
        GuiRenderer.drawRoundedRect(projection, closeX, closeY, CLOSE_SIZE, CLOSE_SIZE, 4f, CsGuiStyle.withAlpha(closeBg, p), false);
        GuiRenderer.drawOutline(projection, closeX, closeY, CLOSE_SIZE, CLOSE_SIZE, 4f, 1.0f, CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_OUTLINE, p), false);
        String closeGlyph = "X";
        float glyphW = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, closeGlyph, 6f);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, closeGlyph,
                closeX + (CLOSE_SIZE - glyphW) / 2f, closeY + 4f, 6f, CsGuiStyle.withAlpha(CsGuiStyle.COL_TEXT_MUTED, p), false);

        // Разделитель под заголовком
        GuiRenderer.drawRoundedRect(projection, panelX + 4f, panelY + HEADER_H - 1f, panelW - 8f, 1f, 0f, outline, false);

        // Список настроек
        List<SettingControl> visible = new ArrayList<>();
        float contentH = 0f;
        for (SettingControl control : controls(module)) {
            if (!control.setting.isVisible()) continue;
            visible.add(control);
            contentH += control.getHeight() + ROW_GAP;
        }
        if (!visible.isEmpty()) contentH -= ROW_GAP;

        float listH = listBottom() - listTop();
        maxScroll = Math.max(0f, contentH - listH);
        targetScrollOffset = Math.clamp(targetScrollOffset, -maxScroll, 0f);
        scrollOffset = AnimationMath.lerp(scrollOffset, targetScrollOffset, 0.25f);
        if (Math.abs(scrollOffset - targetScrollOffset) < 0.1f) scrollOffset = targetScrollOffset;

        ScissorStack.enable(panelX + 2f, listTop(), panelW - 4f, listH + 2f);

        if (visible.isEmpty()) {
            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, TranslationManager.translate("lookstar.settings.none"),
                    panelX + 8f, listTop() + 8f, 7f, CsGuiStyle.withAlpha(CsGuiStyle.COL_TEXT_MUTED, p), false);
        } else {
            int rowBg = CsGuiStyle.withAlpha(CsGuiStyle.MODULE_BG, p);
            float y = listTop() + 4f + scrollOffset;

            for (SettingControl control : visible) {
                float height = control.getHeight();
                control.x = panelX + PAD_X;
                control.y = y;
                control.width = panelW - PAD_X * 2f;

                if (y + height >= listTop() - 2f && y <= listBottom()) {
                    GuiRenderer.drawRoundedRect(projection, control.x, control.y, control.width, height, 4f, rowBg, false);
                    GuiRenderer.drawOutline(projection, control.x, control.y, control.width, height, 4f, 1.0f, outline, false);
                    control.draw(context, projection, Math.round(mouseX), Math.round(mouseY));
                }

                y += height + ROW_GAP;
            }
        }

        ScissorStack.disable();
        ScissorStack.disable();
    }

    @Override
    public void mouseClicked(float mouseX, float mouseY, int button) {
        ClientModule module = manager.getSettingsModule();
        if (module == null) return;

        float p = manager.getSettingsProgress();
        if (p < 0.99f) return;

        // Если бинд слушает клавишу — захватываем любую кнопку мыши
        for (SettingControl control : controls(module)) {
            if (control instanceof KeyBindSettingControl bind && bind.isListening()) {
                bind.captureMouseButton(button);
                return;
            }
        }

        if (!insidePanel(p, mouseX, mouseY)) return;

        float closeX = panelX(p) + panelWidth() - CLOSE_SIZE - 8f;
        float closeY = CsGuiLayout.y + 9f;
        if (mouseX >= closeX && mouseX <= closeX + CLOSE_SIZE && mouseY >= closeY && mouseY <= closeY + CLOSE_SIZE) {
            manager.closeModuleSettings();
            return;
        }

        if (mouseY < listTop() || mouseY > listBottom()) return;

        for (SettingControl control : controls(module)) {
            if (!control.setting.isVisible()) continue;
            if (control.isHovered(mouseX, mouseY)) {
                control.mouseClicked(mouseX, mouseY, button);
                return;
            }
        }
    }

    @Override
    public void mouseReleased(float mouseX, float mouseY, int button) {
        ClientModule module = manager.getSettingsModule();
        if (module == null) return;

        for (SettingControl control : controls(module)) {
            control.mouseReleased(mouseX, mouseY, button);
        }
    }

    @Override
    public void mouseScrolled(float mouseX, float mouseY, double amount) {
        ClientModule module = manager.getSettingsModule();
        if (module == null) return;

        float p = manager.getSettingsProgress();
        if (p < 0.99f || !insidePanel(p, mouseX, mouseY)) return;

        targetScrollOffset = Math.clamp(targetScrollOffset + (float) (amount * SCROLL_STEP), -maxScroll, 0f);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        ClientModule module = manager.getSettingsModule();
        if (module == null) return false;

        for (SettingControl control : controls(module)) {
            if (control instanceof KeyBindSettingControl bind && bind.isListening()) {
                return bind.onKey(keyCode);
            }
        }

        if (StringSettingControl.focusedControl != null) {
            StringSettingControl.focusedControl.onKey(keyCode);
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            manager.closeModuleSettings();
            return true;
        }

        return false;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        ClientModule module = manager.getSettingsModule();
        if (module == null) return false;

        if (StringSettingControl.focusedControl != null) {
            StringSettingControl.focusedControl.onChar(codePoint);
            return true;
        }

        return false;
    }

    @Override
    public void onClose() {
        resetState();
    }
}
