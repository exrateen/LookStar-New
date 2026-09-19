package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.event.payload.render.RenderCrosshairEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.CameraType;
import net.minecraft.world.phys.EntityHitResult;

import java.awt.Color;

@ModuleMetadata(name = "CrossHair", description = "Custom CrossHair", category = ModuleCategory.VISUAL)
public class CrossHairModule extends ClientModule {

    public final NumberSetting gap = new NumberSetting("Зазор", 0, 2, 8);
    public final NumberSetting length = new NumberSetting("Длина", 2, 4, 10);
    public final NumberSetting thickness = new NumberSetting("Толщина", 1, 1.5, 5);
    public final NumberSetting dynamicAmount = new NumberSetting("Динамика", 1, 7, 12);
    public final BooleanSetting dynamicGap = new BooleanSetting("Динамический зазор", true);
    public final BooleanSetting showOutline = new BooleanSetting("Обводка", true);
    public final BooleanSetting showDot = new BooleanSetting("Точка", true);
    public final BooleanSetting hoverColor = new BooleanSetting("Цвет при наведении", true);
    public final ColorSetting color = new ColorSetting("Цвет", new Color(255, 255, 255, 255));
    public final ColorSetting targetColor = new ColorSetting("Цвет цели", new Color(255, 76, 76, 255));

    public CrossHairModule() {
        addSettings(gap, length, thickness, dynamicGap, dynamicAmount, showOutline, showDot, hoverColor, color, targetColor);
        targetColor.setVisible(hoverColor::isEnabled);
    }

    @SubscribeEvent
    private void onRenderCrosshair(RenderCrosshairEvent event) {
        if (mc.player == null || mc.level == null || mc.options.hideGui  || mc.options.getCameraType() != CameraType.FIRST_PERSON) {
            return;
        }
        event.cancel();
    }

    @SubscribeEvent
    public void onRender(HudRenderEvent event) {
        if (!isState() || mc.player == null || mc.level == null) return;
        if (mc.options.getCameraType() != CameraType.FIRST_PERSON) return;

        GuiGraphics g = event.getContext();
        float centerX = event.getWidth() / 2.0f;
        float centerY = event.getHeight() / 2.0f;
        float cooldown = 1.0f - mc.player.getAttackStrengthScale(event.getTickDelta());

        drawCrosshair(g, centerX, centerY, Math.max(0.0f, cooldown));
    }

    private void drawCrosshair(GuiGraphics g, float centerX, float centerY, float cooldown) {
        float thicknessValue = thickness.getValue();
        float lengthValue = length.getValue();
        float actualGap = gap.getValue();
        if (dynamicGap.isEnabled()) {
            actualGap += dynamicAmount.getValue() * cooldown;
        }

        int crosshairColor = getCrosshairColor();
        if (showOutline.isEnabled()) {
            float outline = 1.0f;
            drawBars(g, centerX, centerY, actualGap - outline / 2.0f, lengthValue + outline,
                    thicknessValue + outline, 0xBE000000);
        }

        drawBars(g, centerX, centerY, actualGap, lengthValue, thicknessValue, crosshairColor);

        if (showDot.isEnabled()) {
            float dotSize = Math.max(1.0f, thicknessValue);
            if (showOutline.isEnabled()) {
                g.fill((int) (centerX - dotSize / 2.0f - 0.5f), (int) (centerY - dotSize / 2.0f - 0.5f),
                        (int) (centerX + dotSize / 2.0f + 0.5f), (int) (centerY + dotSize / 2.0f + 0.5f),
                        0xBE000000);
            }
            g.fill((int) (centerX - dotSize / 2.0f), (int) (centerY - dotSize / 2.0f),
                    (int) (centerX + dotSize / 2.0f), (int) (centerY + dotSize / 2.0f),
                    crosshairColor);
        }
    }

    private void drawBars(GuiGraphics g, float centerX, float centerY, float gapValue,
                          float lengthValue, float thicknessValue, int drawColor) {
        float halfThickness = thicknessValue / 2.0f;

        g.fill((int) (centerX + gapValue), (int) (centerY - halfThickness),
                (int) (centerX + gapValue + lengthValue), (int) (centerY + halfThickness),
                drawColor);
        g.fill((int) (centerX - gapValue - lengthValue), (int) (centerY - halfThickness),
                (int) (centerX - gapValue), (int) (centerY + halfThickness),
                drawColor);
        g.fill((int) (centerX - halfThickness), (int) (centerY - gapValue - lengthValue),
                (int) (centerX + halfThickness), (int) (centerY - gapValue),
                drawColor);
        g.fill((int) (centerX - halfThickness), (int) (centerY + gapValue),
                (int) (centerX + halfThickness), (int) (centerY + gapValue + lengthValue),
                drawColor);
    }

    private int getCrosshairColor() {
        if (hoverColor.isEnabled() && mc.hitResult instanceof EntityHitResult) {
            return targetColor.getColor().getRGB();
        }
        return color.getColor().getRGB();
    }
}