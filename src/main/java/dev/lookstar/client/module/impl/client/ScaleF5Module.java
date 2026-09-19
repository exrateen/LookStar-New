package dev.lookstar.client.module.impl.client;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.LivingEntitySubmitEvent;
import dev.lookstar.client.event.payload.render.LivingRenderStateEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

@ModuleMetadata(name = "ScaleF5", description = "Меняет визуальный масштаб вашего персонажа на клиенте", category = ModuleCategory.CLIENT)
public class ScaleF5Module extends ClientModule {
    public NumberSetting scaleSetting = new NumberSetting("Размер", 0.1, 0.5, 5.0);
    private float visualScale = 1.0F;

    public ScaleF5Module() {
        addSettings(scaleSetting);
    }

    @SubscribeEvent
    public void onLivingRenderState(LivingRenderStateEvent event) {
        if (event.getEntity() != Minecraft.getInstance().player) {
            return;
        }
        float target = scaleSetting.getValue();
        float smoothSpeed = 0.1F;
        if (Math.abs(visualScale - target) > 0.001F) {
            visualScale += (target - visualScale) * smoothSpeed;
        } else {
            visualScale = target;
        }
        if (visualScale != 1.0F) {
            event.getState().shadowRadius = 0.6F * visualScale;
            if (!(Minecraft.getInstance().screen instanceof AbstractContainerScreen)) {
                event.getState().scale = visualScale;
            }
        }
    }

    @SubscribeEvent
    public void onLivingEntitySubmit(LivingEntitySubmitEvent event) {
        if (event.getEntity() != Minecraft.getInstance().player) {
            return;
        }
        if (mc.screen instanceof AbstractContainerScreen && visualScale != 1.0F) {
            event.getState().scale = visualScale;
        }
    }

    public float getVisualScale() {
        return this.visualScale;
    }
}
