package dev.lookstar.client.gui.csgui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

public interface RenderGui {
    Minecraft mc = Minecraft.getInstance();
    default void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {}
    default void mouseClicked(float mouseX, float mouseY, int button) {}
    default void mouseReleased(float mouseX, float mouseY, int button) {}
    default void mouseDragged(float mouseX, float mouseY, int button) {}
    default void mouseScrolled(float mouseX, float mouseY, double amount) {}
    default void init(CsGuiManager manager) {}
    default void onClose() {}
    default boolean keyPressed(int keyCode, int scanCode, int modifiers) { return false; }
    default boolean charTyped(char codePoint, int modifiers) { return false; }
}
