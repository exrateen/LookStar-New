package dev.lookstar.client.gui.clickgui;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.gui.TopLayerScreen;
import dev.lookstar.client.gui.clickgui.components.ModuleTooltip;
import dev.lookstar.client.gui.clickgui.components.SearchTextField;
import dev.lookstar.client.gui.clickgui.components.SettingControl;
import dev.lookstar.client.gui.clickgui.components.impl.KeyBindSettingControl;
import dev.lookstar.client.gui.clickgui.components.impl.StringSettingControl;
import dev.lookstar.client.gui.clickgui.panel.ModuleCategoryPanel;
import dev.lookstar.client.gui.clickgui.panel.ModuleToggleButton;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import dev.lookstar.client.util.sound.GuiSoundPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;
import org.jspecify.annotations.NonNull;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.*;

public class ClickGuiScreen extends Screen implements TopLayerScreen {
    private static final float OPEN_START_SCALE = 0.58f;
    private static final Minecraft mc = Minecraft.getInstance();

    private final List<ModuleCategoryPanel> panels = new ArrayList<>();
    private final SearchTextField searchField;
    private final ModuleTooltip tooltip = new ModuleTooltip();
    private final Animation openAnimation = new Animation(260, Easing.CUBIC_OUT);
    private String currentSearch = "";
    private boolean openingStarted;
    private boolean closing;

    public ClickGuiScreen() {
        super(Component.literal("LookStar"));
        this.searchField = new SearchTextField(125f, 22f, (text) -> this.currentSearch = text);
        for (ModuleCategory cat : ModuleCategory.values()) {
            panels.add(new ModuleCategoryPanel(cat));
        }
    }

    @Override
    protected void init() {
        super.init();
        updatePositions();
        if (!openingStarted) {
            openAnimation.start();
            openingStarted = true;
        }
    }

    private void updatePositions() {
        int vw = GuiRenderer.getFixedScaledWidth();
        int vh = GuiRenderer.getFixedScaledHeight();
        float totalWidth = (PANEL_W * panels.size()) + (PANEL_GAP * (panels.size() - 1));
        float startX = (vw - totalWidth) / 2f;
        float startY = (vh / 2f) - (PANEL_H / 2f) - 20;

        for (int i = 0; i < panels.size(); i++) {
            panels.get(i).updatePositions(startX + (i * (PANEL_W + PANEL_GAP)), startY);
        }
        searchField.updatePosition((vw - 125f) / 2f, startY + HEADER_H + SPACING + PANEL_H + 10);
        tooltip.updatePosition(vw / 2f, startY - 20 - 8);
    }

    @Override
    public void render(@NonNull GuiGraphics context, int mouseX, int mouseY, float delta) {
        float progress = getOpenProgress();

        if (progress > 0) {
            int alpha = (int) (150 * progress);
            int color = (alpha << 24);
            context.fill(0, 0, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), color);
        }
    }

    public void renderTopLayer(@NonNull GuiGraphics context) {
        if (closing && openAnimation.isFinished()) {
            super.onClose();
            return;
        }

        double mouseX = mc.mouseHandler.xpos() * (double) mc.getWindow().getGuiScaledWidth()
                / mc.getWindow().getScreenWidth();
        double mouseY = mc.mouseHandler.ypos() * (double) mc.getWindow().getGuiScaledHeight()
                / mc.getWindow().getScreenHeight();
        int guiScale = mc.getWindow().calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode());
        float baseScale = GuiRenderer.FIXED_SCALE / guiScale;
        float openScale = getOpenScale();
        float originX = getAnimationOriginX();
        float originY = getAnimationOriginY();

        float mx = untransform((float) (mouseX / baseScale), originX, openScale);
        float my = untransform((float) (mouseY / baseScale), originY, openScale);

        Matrix4f projection = createOpeningProjection(openScale, originX, originY);
        GuiRenderer.withProjection(projection, () -> {
            for (ModuleCategoryPanel panel : panels) {
                panel.draw(context, projection, panel.getX(), panel.getY(), (int) mx, (int) my, currentSearch,
                        openScale, originX, originY);
            }
            searchField.draw(context, projection);

            ClientModule hovered = null;
            for (ModuleCategoryPanel panel : panels) {
                hovered = panel.getHoveredModule(mx, my, currentSearch);
                if (hovered != null) break;
            }

            tooltip.updateHover(hovered);
            tooltip.draw(context, projection);

//            RayBackgroundPipeline.draw(GuiRenderer.currentProjection(), GuiRenderer.getFixedScaledWidth(), GuiRenderer.getFixedScaledHeight(),
//                    1.0f, 0xFFB078FF, 0.8f,
//                    0.5f, 1.2f, 2.0f, 0.4f,
//                    20.0f, 1.2f, 0.4f, 0.0f, 1.0f, 0.5f, 0.1f);

        });
    }

    @Override
    public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean bl) {
        if (closing) return true;

        if (captureListeningBindMouseButton(event.button())) {
            return true;
        }

        double mx = toGuiX(event.x());
        double my = toGuiY(event.y());

        searchField.mouseClicked(mx, my, event.button());
        for (ModuleCategoryPanel panel : panels) {
            panel.mouseClicked(mx, my, event.button(), currentSearch);
        }
        return true;
    }

    private boolean captureListeningBindMouseButton(int button) {
        for (ModuleCategoryPanel panel : panels) {
            for (ModuleToggleButton mb : panel.getButtons()) {
                if (!mb.getModule().isExtended()) {
                    continue;
                }

                for (SettingControl comp : mb.getSettingComponents()) {
                    if (comp instanceof KeyBindSettingControl bind && bind.isListening()) {
                        return bind.captureMouseButton(button);
                    }
                }
            }
        }

        return false;
    }

    @Override
    public boolean mouseReleased(@NonNull MouseButtonEvent event) {
        if (closing) return true;

        double mouseX = toGuiX(event.x());
        double mouseY = toGuiY(event.y());
        for (ModuleCategoryPanel panel : panels) {
            panel.mouseReleased(mouseX, mouseY, event.button());
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (closing) return true;

        double mx = toGuiX(mouseX);
        double my = toGuiY(mouseY);
        for (ModuleCategoryPanel panel : panels) {
            panel.onMouseScroll(mx, my, verticalAmount);
        }
        return true;
    }

    @Override
    public boolean keyPressed(@NonNull KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        if (closing) return true;
        if (searchField.keyPressed(event)) return true;

        if (StringSettingControl.focusedControl != null) {
            StringSettingControl.focusedControl.onKey(event.key());
            if (StringSettingControl.focusedControl == null) return true;
        }

        for (ModuleCategoryPanel panel : panels) {
            for (ModuleToggleButton mb : panel.getButtons()) {
                if (!mb.getModule().isExtended()) continue;
                for (SettingControl comp : mb.getSettingComponents()) {
                    if (comp instanceof KeyBindSettingControl bind) {
                        bind.onKey(event.key());
                        return true;
                    }
                }
            }
        }
        return true;
    }

    @Override
    public boolean charTyped(@NonNull CharacterEvent event) {
        if (closing) return true;
        if (searchField.charTyped(event)) return true;
        if (StringSettingControl.focusedControl != null) {
            String s = event.codepointAsString();
            if (!s.isEmpty()) StringSettingControl.focusedControl.onChar(s.charAt(0));
            return true;
        }
        return true;
    }


    @Override
    public void onClose() {
        if (closing) return;
        closing = true;
        openAnimation.reverse();

        GuiSoundPlayer.playGuiSound(false);

        // сохраняем все изменения настроек, сделанные в гуи (слайдеры,
        // переключатели, режимы, текст, бинды) — иначе после перезапуска
        // некоторые настройки возвращаются к старым значениям
        if (LookStarClient.isInitialized()) {
            LookStarClient.getInstance().getConfigManager().saveCurrentConfig();
        }
    }

    private float getScaleFactor() {
        int guiScale = mc.getWindow().calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode());
        return GuiRenderer.FIXED_SCALE / guiScale;
    }

    private float getOpenProgress() {
        return (float) Math.max(0.0, Math.min(1.0, openAnimation.getOutput()));
    }

    private float getOpenScale() {
        return OPEN_START_SCALE + (1.0f - OPEN_START_SCALE) * getOpenProgress();
    }

    private Matrix4f createOpeningProjection(float scale, float originX, float originY) {
        return GuiRenderer.createProjection()
                .translate(originX, originY, 0.0f)
                .scale(scale, scale, 1.0f)
                .translate(-originX, -originY, 0.0f);
    }

    private double toGuiX(double mouseX) {
        return untransform((float) (mouseX / getScaleFactor()), getAnimationOriginX(), getOpenScale());
    }

    private double toGuiY(double mouseY) {
        return untransform((float) (mouseY / getScaleFactor()), getAnimationOriginY(), getOpenScale());
    }

    private float untransform(float value, float origin, float scale) {
        return origin + (value - origin) / scale;
    }

    private float getAnimationOriginX() {
        return GuiRenderer.getFixedScaledWidth() / 2.0f;
    }

    private float getAnimationOriginY() {
        return GuiRenderer.getFixedScaledHeight() / 2.0f;
    }

    @Override
    public void renderBackground(@NonNull GuiGraphics context, int i, int j, float f) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}


