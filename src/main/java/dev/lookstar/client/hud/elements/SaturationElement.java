package dev.lookstar.client.hud.elements;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.event.payload.render.RenderAirEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

@ModuleMetadata(name = "Saturation", description = "Показывает насышение.", category = ModuleCategory.HUD)
public class SaturationElement extends ClientModule {

    private static final Identifier FOOD_EMPTY = Identifier.withDefaultNamespace("hud/food_empty");
    private static final Identifier FOOD_HALF = Identifier.withDefaultNamespace("hud/food_half");
    private static final Identifier FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full");

    @SubscribeEvent
    public void onRender2D(HudRenderEvent event) {
        if (mc.player == null || mc.options.hideGui || mc.player.isCreative()) {
            return;
        }

        GuiGraphics g = event.getContext();
        int right = g.guiWidth() / 2 + 91;
        int y = g.guiHeight() - 50;

        float saturation = mc.player.getFoodData().getSaturationLevel();

        for (int i = 0; i < 10; i++) {
            float value = saturation - (i * 2);
            if (value <= 0) continue;

            int x = right - i * 8 - 9;
            g.blitSprite(RenderPipelines.GUI_TEXTURED, FOOD_EMPTY, x, y, 9, 9);
            g.blitSprite(RenderPipelines.GUI_TEXTURED, value >= 2 ? FOOD_FULL : FOOD_HALF, x, y, 9, 9);
        }
    }

    @SubscribeEvent
    public void onRenderAir(RenderAirEvent event) {
        if (!isState() || mc.player == null || mc.options.hideGui || mc.player.isCreative()) {
            return;
        }

        event.setY(event.getY() - 10);
    }
}
