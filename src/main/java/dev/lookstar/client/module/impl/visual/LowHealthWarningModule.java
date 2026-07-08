package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Matrix3x2fStack;

@ModuleMetadata(
        name = "LowHealthWarning",
        description = "Shows warning above crosshair on low hp",
        category = ModuleCategory.VISUAL
)
public class LowHealthWarningModule extends ClientModule {

    private static final Identifier HEART_BG =
            Identifier.withDefaultNamespace("textures/gui/sprites/hud/heart/container.png");

    private static final Identifier HEART_HALF =
            Identifier.withDefaultNamespace("textures/gui/sprites/hud/heart/half.png");


    public final NumberSetting healthThreshold =
            new NumberSetting("Health", 1, 10, 20);

    public final NumberSetting size =
            new NumberSetting("Size", 8, 18, 40);


    private float alpha;

    public LowHealthWarningModule() {
        addSettings(healthThreshold, size);
    }

    @SubscribeEvent
    public void onRender2D(HudRenderEvent event) {

        if (mc.player == null || mc.options.hideGui) return;

        GuiGraphics context = event.getContext();

        float hp = mc.player.getHealth();
        boolean shouldShow = hp <= healthThreshold.getValue();

        if (shouldShow) alpha += 0.08f;
        else alpha -= 0.08f;

        alpha = Math.max(0f, Math.min(1f, alpha));

        if (alpha <= 0.01f) return;

        float centerX = context.guiWidth() / 2f;
        float centerY = context.guiHeight() / 2f - 28f;

        int iconSize = (int) size.getValue();

        float pulse = shouldShow
                ? 1.0f + (float) Math.sin(System.currentTimeMillis() / 120.0) * 0.12f
                : 1.0f;

        Matrix3x2fStack matrices = context.pose();
        matrices.pushMatrix();

        matrices.translate(centerX, centerY);
        matrices.scale(pulse, pulse);

        int alphaInt = (int) (alpha * 255);
        int color = ARGB.color(alphaInt, 255, 255, 255);

        context.blit(
                RenderPipelines.GUI_TEXTURED,
                HEART_BG,
                -iconSize / 2, -iconSize / 2,
                0, 0,
                iconSize, iconSize,
                iconSize, iconSize,
                color
        );

        context.blit(
                RenderPipelines.GUI_TEXTURED,
                HEART_HALF,
                -iconSize / 2, -iconSize / 2,
                0, 0,
                iconSize, iconSize,
                iconSize, iconSize,
                color
        );

        matrices.popMatrix();
    }
}