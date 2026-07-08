package dev.lookstar.client.module.impl.pvp;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.input.MouseButtonEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.render.GuiRenderer;
import dev.lookstar.client.render.WorldRenderQueue;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.service.TrapCooldownTracker;
import net.minecraft.client.Camera;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.awt.*;


@ModuleMetadata(name = "TrapCooldowns", description = "Отслеживает перезарядку трапок и показывает оставшееся время", category = ModuleCategory.PVP)
public class TrapCooldownsModule extends ClientModule {

    public ModeSetting displayMode = new ModeSetting("Display Mode", "ActionBar", "ActionBar", "Trap Center");

    public BooleanSetting ftNormal = new BooleanSetting("FT: Normal", true);
    public BooleanSetting ftDragon = new BooleanSetting("FT: Dragon", true);
    public BooleanSetting ftExplosive = new BooleanSetting("FT: Explosive", true);
    public BooleanSetting hwTrap = new BooleanSetting("HW: Trap", true);

    public ColorSetting barColor = new ColorSetting("Bar Color", new Color(85, 255, 85, 255));

    public TrapCooldownsModule() {
        addSettings(displayMode, ftNormal, ftDragon, ftExplosive, hwTrap, barColor);
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent event) {
        TrapCooldownTracker.getInstance().clientTick(this);
    }

    @SubscribeEvent
    public void onMouse(MouseButtonEvent event) {
        if (this.isState() && event.getButton() == 1 && event.isPressed() && mc.screen == null) {
            TrapCooldownTracker.getInstance().handleRightClick();
        }
    }

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent event) {
        if (event.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) return;
        if (!this.isState() || !displayMode.is("Trap Center")) return;

        TrapCooldownTracker tracker = TrapCooldownTracker.getInstance();
        if (!tracker.hasActiveCountdown()) return;

        TrapCooldownTracker.TrapType type = tracker.getActiveTrapType();
        if (type == null) return;

        boolean isAllowed = switch (type) {
            case NORMAL -> ftNormal.isEnabled();
            case DRAGON -> ftDragon.isEnabled();
            case EXPLOSIVE -> ftExplosive.isEnabled();
            case HOLYWORLD -> hwTrap.isEnabled();
        };
        if (!isAllowed) return;

        BlockPos centerPos = tracker.getActiveTrapCenter();
        if (centerPos == null || mc.player == null) return;

        Vec3 centerVec = Vec3.atCenterOf(centerPos).add(0, 0.5, 0);
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 camPos = camera.position();
        double dist = mc.player.getPosition(event.getPartialTicks()).distanceTo(centerVec);

        PoseStack matrices = event.getStack();
        matrices.pushPose();

        double x = centerVec.x - camPos.x;
        double y = centerVec.y - camPos.y;
        double z = centerVec.z - camPos.z;

        if (dist > 100.0) {
            double multiplier = 100.0 / dist;
            x *= multiplier;
            y *= multiplier;
            z *= multiplier;
        }

        matrices.translate((float) x, (float) y, (float) z);
        matrices.mulPose(Axis.YP.rotationDegrees(-camera.yRot()));
        matrices.mulPose(Axis.XP.rotationDegrees(camera.xRot()));

        float scale = (float) Mth.clamp(dist * 0.01f, 0.02f, 0.25f);
        matrices.scale(-scale, -scale, scale);

        Matrix4f modelMatrix = new Matrix4f(matrices.last().pose());
        Matrix4f combined = new Matrix4f(WorldRenderQueue.lastProjMat)
                .mul(WorldRenderQueue.lastModMat)
                .mul(modelMatrix);

        String text = tracker.getActiveCountdownText();
        float fontSize = 7f;
        float width = MsdfTextRenderer.width(text, fontSize);
        float h = MsdfTextRenderer.height(fontSize);
        float padding = 1.5f;

        int bgColor = new Color(0, 0, 0, 180).getRGB();
        GuiRenderer.drawRoundedRect(combined, -width / 2f - padding, -padding, width + padding * 2f, h + padding * 2f, 2f, false, bgColor);

        int textColor = barColor.getColor().getRGB();
        MsdfTextRenderer.text(combined, text, -width / 2f, 0f, fontSize, textColor);

        matrices.popPose();
    }

    @Override
    public void onDisable() {
        TrapCooldownTracker.getInstance().reset();
        super.onDisable();
    }
}
