package dev.lookstar.client.gui.csgui;

import dev.lookstar.client.gui.TopLayerScreen;
import dev.lookstar.client.render.gui.GuiRenderer;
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

public class CsGuiScreen extends Screen implements TopLayerScreen {
    private static final Minecraft mc = Minecraft.getInstance();

    private final CsGuiManager manager = new CsGuiManager();
    private boolean closing;

    public CsGuiScreen() {
        super(Component.literal("LookStar — CS:GO"));
    }

    @Override
    public void render(@NonNull GuiGraphics context, int mouseX, int mouseY, float delta) {
        float p = manager.getBackgroundProgress();
        int color = CsGuiStyle.withAlpha(0xFF000000, (0x80 / 255f) * p);
        context.fill(0, 0, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), color);
    }

    @Override
    public void renderTopLayer(@NonNull GuiGraphics context) {
        if (closing && manager.isCloseFinished()) {
            super.onClose();
            return;
        }

        double mouseX = mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / (double) mc.getWindow().getScreenWidth();
        double mouseY = mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / (double) mc.getWindow().getScreenHeight();
        int guiScale = currentGuiScale();
        float baseScale = GuiRenderer.FIXED_SCALE / guiScale;
        float mx = (float) (mouseX / baseScale);
        float my = (float) (mouseY / baseScale);

        GuiRenderer.withProjection(GuiRenderer.createProjection(), () -> {
            Matrix4f projection = GuiRenderer.currentProjection();
            manager.render(context, projection, mx, my, 0);
        });
    }

    @Override
    public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean bl) {
        if (closing) return true;

        int guiScale = currentGuiScale();
        float baseScale = GuiRenderer.FIXED_SCALE / guiScale;

        float mx = (float) (event.x() / baseScale);
        float my = (float) (event.y() / baseScale);

        manager.mouseClicked(mx, my, event.button());

        return true;
    }

    @Override
    public boolean mouseReleased(@NonNull MouseButtonEvent event) {
        if (closing) return true;

        int guiScale = currentGuiScale();
        float baseScale = GuiRenderer.FIXED_SCALE / guiScale;
        float mx = (float) event.x() / baseScale;
        float my = (float) event.y() / baseScale;
        manager.mouseReleased(mx, my, event.button());
        return true;
    }

    @Override
    public boolean mouseDragged(@NonNull MouseButtonEvent event, double dragX, double dragY) {
        if (closing) return true;

        int guiScale = currentGuiScale();
        float baseScale = GuiRenderer.FIXED_SCALE / guiScale;

        float mx = (float) (event.x() / baseScale);
        float my = (float) (event.y() / baseScale);

        manager.mouseDragged(mx, my, event.button());
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (closing) return true;

        int guiScale = currentGuiScale();
        float baseScale = GuiRenderer.FIXED_SCALE / guiScale;
        float mx = (float) mouseX / baseScale;
        float my = (float) mouseY / baseScale;
        manager.mouseScrolled(mx, my, verticalAmount);
        return true;
    }

    @Override
    public boolean keyPressed(@NonNull KeyEvent event) {
        if (closing) return true;

        for (RenderGui gui : manager.renderGuis) {
            if (gui.keyPressed(event.key(), 0, event.modifiers())) return true;
        }

        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
        }
        return true;
    }

    @Override
    public boolean charTyped(@NonNull CharacterEvent event) {
        if (closing) return true;
        String s = event.codepointAsString();
        if (s.isEmpty()) return true;
        char c = s.charAt(0);
        for (RenderGui gui : manager.renderGuis) {
            if (gui.charTyped(c, event.modifiers())) return true;
        }
        return true;
    }

    @Override
    public void onClose() {
        if (closing) return;
        closing = true;
        manager.onClose();
        GuiSoundPlayer.playGuiSound(false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int currentGuiScale() {
        return mc.getWindow().calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode());
    }
}
