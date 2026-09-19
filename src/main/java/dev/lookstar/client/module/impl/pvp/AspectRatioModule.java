package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.event.payload.render.ProjectionMatrixEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import org.joml.Matrix4f;

@ModuleMetadata(name = "AspectRatio", description = "Меняет клиентское соотношение сторон экрана", category = ModuleCategory.PVP)
public class AspectRatioModule extends ClientModule {

    public final ModeSetting mode = new ModeSetting("Preset", "Custom", "Custom", "16:9", "16:10", "4:3", "5:4", "3:2", "21:9", "1:1");

    public final NumberSetting ratio = new NumberSetting("Ratio", 0.1, 1.78, 5.0).setVisible(() -> mode.is("Custom"));

    private float animatedRatio = 1.78F;
    private boolean animatingBack;

    public AspectRatioModule() {
        addSettings(mode, ratio);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        animatedRatio = (float) mc.getWindow().getWidth() / (float) mc.getWindow().getHeight();
        animatingBack = false;
    }

    @Override
    public void onDisable() {
        animatingBack = true;
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent e) {
        String current = mode.getCurrentMode();
        if (current.equalsIgnoreCase("Custom")) return;

        double targetRatio = switch (current) {
            case "16:9" -> 1.7777777777777777;
            case "16:10" -> 1.6;
            case "4:3" -> 1.3333333333333333;
            case "5:4" -> 1.25;
            case "3:2" -> 1.5;
            case "21:9" -> 2.3333333333333335;
            case "1:1" -> 1.0;
            default -> ratio.getCurrent();
        };

        ratio.setCurrent(targetRatio);
    }

    @SubscribeEvent
    public void onProjectionMatrix(ProjectionMatrixEvent event) {
        float vanillaRatio = 1.78F;
        if (mc.getWindow().getHeight() > 0) {
            vanillaRatio = (float) mc.getWindow().getWidth() / (float) mc.getWindow().getHeight();
        }

        float target = isState() ? ratio.getValue() : vanillaRatio;

        mc.getDeltaTracker();
        float delta = mc.getDeltaTracker().getRealtimeDeltaTicks();
        animatedRatio += (target - animatedRatio) * 0.25F * delta;

        if (!isState() && Math.abs(animatedRatio - vanillaRatio) < 0.005F) {
            if (animatingBack) {
                animatingBack = false;
                try {
                    LookStarClient.getInstance().getEventBus().unsubscribe(this);
                } catch (Exception ignored) {
                }
            }
            return;
        }

        float fovRad = (float) (event.getFovDegrees() * (Math.PI / 180.0));
        event.setMatrix(new Matrix4f().setPerspective(fovRad, animatedRatio, 0.05F, event.getRenderDistance() * 4.0F));
    }
}
