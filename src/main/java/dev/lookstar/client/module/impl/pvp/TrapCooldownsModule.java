package dev.lookstar.client.module.impl.pvp;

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
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.service.TrapCooldownTracker;
import net.minecraft.client.Camera;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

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
        if (event.getStage() != WorldRenderEvent.Stage.BEFORE_HAND)
            return;

        if (!this.isState() || !displayMode.is("Trap Center"))
            return;

        TrapCooldownTracker tracker = TrapCooldownTracker.getInstance();
        if (!tracker.hasActiveCountdown())
            return;

        TrapCooldownTracker.TrapType type = tracker.getActiveTrapType();
        if (type == null || mc.player == null || mc.level == null)
            return;

        boolean isAllowed = switch (type) {
            case NORMAL -> ftNormal.isEnabled();
            case DRAGON -> ftDragon.isEnabled();
            case EXPLOSIVE -> ftExplosive.isEnabled();
            case HOLYWORLD -> hwTrap.isEnabled();
        };
        if (!isAllowed)
            return;

        BlockPos centerPos = tracker.getActiveTrapCenter();
        if (centerPos == null)
            return;

        Vec3 targetPos = Vec3.atCenterOf(centerPos).add(0.0, 0.5, 0.0);

        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 camPos = camera.position();

        double x = targetPos.x - camPos.x;
        double y = targetPos.y - camPos.y;
        double z = targetPos.z - camPos.z;

        Vector4f pos = new Vector4f((float) x, (float) y, (float) z, 1.0f);

        Matrix4f worldMatrix = event.getPositionMatrix();
        Matrix4f projectionMatrix = event.getProjectionMatrix();

        if (worldMatrix == null || projectionMatrix == null)
            return;

        pos.mul(worldMatrix);

        float distance = Math.abs(pos.z);

        pos.mul(projectionMatrix);

        if (pos.w <= 0.001f)
            return;

        float ndcX = pos.x / pos.w;
        float ndcY = pos.y / pos.w;

        if (!Float.isFinite(ndcX) || !Float.isFinite(ndcY))
            return;

        float screenWidth = GuiRenderer.getFixedScaledWidth();
        float screenHeight = GuiRenderer.getFixedScaledHeight();

        float screenX = (ndcX * 0.5f + 0.5f) * screenWidth;
        float screenY = (1.0f - (ndcY * 0.5f + 0.5f)) * screenHeight;

        String text = tracker.getActiveCountdownText();

        if (text == null || text.isEmpty())
            return;

        float tickDelta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float normalFov = mc.options.fov().get().floatValue();
        float zoomedFov = mc.gameRenderer.getFov(camera, tickDelta, true);

        float normalTan = (float) Math.tan(Math.toRadians(normalFov * 0.5f));
        float zoomedTan = (float) Math.tan(Math.toRadians(zoomedFov * 0.5f));

        float zoomFactor = zoomedTan > 0.0001f ? normalTan / zoomedTan : 1.0f;

        final float baseFontSize = 7.0f;
        final float baseDistance = 4.0f;
        final float minScale = 0.7f;
        final float maxScale = Float.MAX_VALUE;

        float distanceScale = baseDistance / Math.max(distance, 0.1f);
        float scale = distanceScale * zoomFactor;
        scale = Mth.clamp(scale, minScale, maxScale);

        final float fontSize = baseFontSize * scale;
        final float padding = 1.5f * scale;
        final float radius = 2.0f * scale;

        float width = MsdfTextRenderer.width(text, fontSize);
        float height = MsdfTextRenderer.height(fontSize);

        Matrix4f guiProjection = GuiRenderer.createProjection();

        int bgColor = new Color(0, 0, 0, 180).getRGB();

        GuiRenderer.drawRoundedRect(guiProjection, screenX - width / 2.0f - padding, screenY - padding, width + padding * 2.0f, height + padding * 2.0f, radius, false, bgColor);
        MsdfTextRenderer.text(guiProjection, text, screenX - width / 2.0f, screenY, fontSize, barColor.getColor().getRGB());
    }

    @Override
    public void onDisable() {
        TrapCooldownTracker.getInstance().reset();
        super.onDisable();
    }
}
