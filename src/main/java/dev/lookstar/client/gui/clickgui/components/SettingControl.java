package dev.lookstar.client.gui.clickgui.components;

import dev.lookstar.client.module.setting.ModuleSetting;
import net.minecraft.client.gui.GuiGraphics;

public abstract class SettingControl {
    public final ModuleSetting setting;
    public float x, y, width;

    public SettingControl(ModuleSetting setting) {
        this.setting = setting;
    }

    public abstract float getHeight();

    public abstract void draw(GuiGraphics context, org.joml.Matrix4f matrix, int mouseX, int mouseY);

    public abstract void mouseClicked(double mouseX, double mouseY, int button);

    public void mouseReleased(double mouseX, double mouseY, int button) {
    }

    public boolean isHovered(double mouseX, double mouseY) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + getHeight();
    }
}
