package dev.lookstar.client.gui.clickgui.components;

import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

public abstract class ClickGuiComponent {
    public float x, y, width, height;

    public abstract void draw(GuiGraphics context, Matrix4f matrix, int mouseX, int mouseY);

    public abstract void mouseClicked(double mouseX, double mouseY, int button);

    protected boolean isHovered(double mouseX, double mouseY) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }
}