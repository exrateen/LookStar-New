package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.post.FogBlurRenderer;

@ModuleMetadata(name = "FogBlur", description = "Размывает дальние блоки по глубине", category = ModuleCategory.VISUAL)
public class FogBlurModule extends ClientModule {

    private final NumberSetting strength = new NumberSetting("Сила", 0.0, 20.0, 50.0);
    private final NumberSetting distance = new NumberSetting("Дистанция", 10.0, 250.0, 300.0);
    private final ModeSetting quality = new ModeSetting("Качество", "Balanced", "Balanced", "Quality");

    public FogBlurModule() {
        addSettings(strength, distance, quality);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        FogBlurRenderer.restore(mc.getMainRenderTarget());
        FogBlurRenderer.clear();
    }

    @SubscribeEvent
    public void onWorldRender(WorldRenderEvent event) {
        if (!isState()) return;
        if (mc.player == null || mc.level == null) return;
        if (FogBlurRenderer.isDisabledAfterError()) return;
        if (event.getStage() != WorldRenderEvent.Stage.AFTER_LEVEL) return;

        RenderTarget target = mc.getMainRenderTarget();
        FogBlurRenderer.apply(target, strength.getValue(), distance.getValue(), 100, renderScale(), maxPasses());
    }

    private float renderScale() {
        if (quality.is("Quality")) {
            return 0.68f;
        }
        return 0.52f;
    }

    private int maxPasses() {
        if (quality.is("Quality")) {
            return 3;
        }
        return 2;
    }
}
