package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.access.FreeLookCameraState;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.EntityTurnEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.event.payload.render.CameraSetupEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.KeyBindSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import net.minecraft.client.CameraType;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

@ModuleMetadata(name = "FreeLook", description = "Позволяет осматриваться по зажатию клавиши без поворота движения", category = ModuleCategory.PVP)
public class FreeLookModule extends ClientModule {

    public final ModeSetting perspectiveMode = new ModeSetting("Camera", "Back", "Back", "Front");
    public final KeyBindSetting freelookBind = new KeyBindSetting("Бинд", GLFW.GLFW_KEY_LEFT_ALT);
    private boolean isFreeLooking = false;
    private CameraType lastPerspective = CameraType.FIRST_PERSON;
    private boolean firstCameraSetup = true;

    public FreeLookModule() {
        addSettings(perspectiveMode, freelookBind);
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent e) {
        if (!this.isState()) return;
        if (mc.player == null) return;

        if (mc.screen != null) {
            if (isFreeLooking) {
                deactivateFreeLook();
            }
            return;
        }
        boolean isKeyDown = freelookBind.isPressed(mc.getWindow().handle());
        if (isKeyDown && !isFreeLooking) {
            activateFreeLook();
        } else if (!isKeyDown && isFreeLooking) {
            deactivateFreeLook();
        }
    }

    @SubscribeEvent
    public void onEntityTurn(EntityTurnEvent event) {
        if (!isFreeLooking || !(event.getEntity() instanceof LocalPlayer) || !(event.getEntity() instanceof FreeLookCameraState cameraState)) {
            return;
        }

        double pitchDelta = event.getYDelta() * 0.15;
        double yawDelta = event.getXDelta() * 0.15;

        cameraState.freelook$setCameraPitch(Mth.clamp(cameraState.freelook$getCameraPitch() + (float) pitchDelta, -90.0f, 90.0f));
        cameraState.freelook$setCameraYaw(cameraState.freelook$getCameraYaw() + (float) yawDelta);
        event.cancel();
    }

    @SubscribeEvent
    public void onCameraSetup(CameraSetupEvent event) {
        if (isFreeLooking && event.getFocusedEntity() instanceof LocalPlayer && event.getFocusedEntity() instanceof FreeLookCameraState cameraState) {
            if (firstCameraSetup && mc.player != null) {
                cameraState.freelook$setCameraPitch(mc.player.getXRot());
                cameraState.freelook$setCameraYaw(mc.player.getYRot());
                firstCameraSetup = false;
            }

            event.setRotation(cameraState.freelook$getCameraYaw(), cameraState.freelook$getCameraPitch());
        }

        if (!isFreeLooking && event.getFocusedEntity() instanceof LocalPlayer) {
            firstCameraSetup = true;
        }
    }

    private void activateFreeLook() {
        if (isFreeLooking) return;

        lastPerspective = mc.options.getCameraType();

        if (perspectiveMode.is("Back")) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }
        isFreeLooking = true;
    }

    private void deactivateFreeLook() {
        if (!isFreeLooking) return;

        isFreeLooking = false;
        if (lastPerspective != null) {
            mc.options.setCameraType(lastPerspective);
        }
    }

    @Override
    public void onEnable() {
        isFreeLooking = false;
        super.onEnable();
    }

    @Override
    public void onDisable() {
        deactivateFreeLook();
        super.onDisable();
    }
}
