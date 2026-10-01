package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.input.MouseButtonEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.service.TrapCooldownTracker;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.Font;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.awt.*;
import java.util.List;


@ModuleMetadata(name = "TrapCooldowns", description = "Отслеживает перезарядку трапок и показывает оставшееся время", category = ModuleCategory.PVP)
public class TrapCooldownsModule extends ClientModule {

    public static final double TRAP_X = 0.0D;
    public static final double TRAP_Y = 0.0D;
    public static final double TRAP_Z = 0.0D;

    public static final double PLAST_NORMAL_X = 0.0D;
    public static final double PLAST_NORMAL_Y = 1.0D;
    public static final double PLAST_NORMAL_Z = 2.0D;

    public static final double PLAST_LONG_X = 0.0D;
    public static final double PLAST_LONG_Y = -2.0D;
    public static final double PLAST_LONG_Z = 0.0D;

    public static final double PLAST_LONG_UP_X = 0.0D;
    public static final double PLAST_LONG_UP_Y = 3.0D;
    public static final double PLAST_LONG_UP_Z = 0.0D;

    public static final float ABOVE_ACTION_BAR_OFFSET_Y = 11.0F;


    public ModeSetting displayMode = new ModeSetting("Display Mode", "ActionBar", "ActionBar", "Trap Center");

    public BooleanSetting ftNormal = new BooleanSetting("FT: Normal", true);
    public BooleanSetting ftDragon = new BooleanSetting("FT: Dragon", true);
    public BooleanSetting ftExplosive = new BooleanSetting("FT: Explosive", true);
    public BooleanSetting hwTrap = new BooleanSetting("HW: Trap", true);
    public BooleanSetting plast = new BooleanSetting("Plast", true);

    public ColorSetting barColor = new ColorSetting("Bar Color", new Color(85, 255, 85, 255));

    private String lastActionBarKey = "";

    public TrapCooldownsModule() {
        addSettings(displayMode, ftNormal, ftDragon, ftExplosive, hwTrap, plast, barColor);
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent event) {
        TrapCooldownTracker.getInstance().clientTick(this);
        tickActionBar();
    }

    @SubscribeEvent
    public void onMouse(MouseButtonEvent event) {
        if (this.isState() && event.getButton() == 1 && event.isPressed() && mc.screen == null) {
            TrapCooldownTracker.getInstance().handleRightClick();
        }
    }

    private void tickActionBar() {
        if (!this.isState() || !displayMode.is("ActionBar") || mc.player == null) {
            lastActionBarKey = "";
            return;
        }

        List<TrapCooldownTracker.TimerEntry> timers = displayedTimers();
        if (timers.isEmpty()) {
            lastActionBarKey = "";
            return;
        }

        TrapCooldownTracker.TimerEntry entry = timers.getFirst();
        String key = entry.type() + ":" + entry.remSeconds();

        if (key.equals(lastActionBarKey)) return;
        lastActionBarKey = key;

        Component component = TrapCooldownTracker.buildActionBar(entry, barColor.getColor());
        mc.player.displayClientMessage(component, true);
    }

    @SubscribeEvent
    public void onRenderAboveActionBar(HudRenderEvent event) {
        if (!this.isState() || !displayMode.is("ActionBar")) return;
        if (mc.player == null || mc.level == null) return;

        List<TrapCooldownTracker.TimerEntry> timers = displayedTimers();
        if (timers.size() < 2) return;

        int screenWidth = event.getWidth();
        int screenHeight = event.getHeight();

        Font font = mc.font;
        int lineHeight = font.lineHeight - 2;

        for (int i = 1; i < timers.size(); i++) {
            TrapCooldownTracker.TimerEntry entry = timers.get(i);
            String text = entry.text() + " " + TrapCooldownTracker.buildBar(entry);

            float width = font.width(text);
            int x = (int) ((screenWidth - width) / 2.0F);
            int y = screenHeight - 68 - (int) ABOVE_ACTION_BAR_OFFSET_Y - i * lineHeight;

            event.getContext().drawString(font, text, x, y, barColor.getColorARGB(), true);
        }
    }
    
    @SubscribeEvent
    public void onRender3D(WorldRenderEvent event) {
        if (event.getStage() != WorldRenderEvent.Stage.BEFORE_HAND)
            return;

        if (!this.isState() || !displayMode.is("Trap Center"))
            return;

        if (mc.player == null || mc.level == null)
            return;

        List<TrapCooldownTracker.TimerEntry> timers = displayedTimers();
        if (timers.isEmpty())
            return;

        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 camPos = camera.position();

        Matrix4f worldMatrix = event.getPositionMatrix();
        Matrix4f projectionMatrix = event.getProjectionMatrix();

        if (worldMatrix == null || projectionMatrix == null)
            return;

        float screenWidth = GuiRenderer.getFixedScaledWidth();
        float screenHeight = GuiRenderer.getFixedScaledHeight();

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

        for (TrapCooldownTracker.TimerEntry entry : timers) {
            BlockPos center = entry.center();
            if (center == null) continue;

            Vec3 offset = resolveOffset(entry);
            Vec3 target = Vec3.atCenterOf(center).add(offset);

            Vector4f pos = new Vector4f((float) (target.x - camPos.x), (float) (target.y - camPos.y), (float) (target.z - camPos.z), 1.0f);

            pos.mul(worldMatrix);

            float distance = Math.abs(pos.z);

            pos.mul(projectionMatrix);

            if (pos.w <= 0.001f) continue;

            float ndcX = pos.x / pos.w;
            float ndcY = pos.y / pos.w;

            if (!Float.isFinite(ndcX) || !Float.isFinite(ndcY)) continue;

            float screenX = (ndcX * 0.5f + 0.5f) * screenWidth;
            float screenY = (1.0f - (ndcY * 0.5f + 0.5f)) * screenHeight;

            String text = String.format(java.util.Locale.ROOT, "%dс", entry.remSeconds());

            float distanceScale = baseDistance / Math.max(distance, 0.1f);
            float scale = Mth.clamp(distanceScale * zoomFactor, minScale, maxScale);

            float fontSize = baseFontSize * scale;
            float padding = 1.5f * scale;
            float radius = 2.0f * scale;

            float width = MsdfTextRenderer.width(text, fontSize);
            float height = MsdfTextRenderer.height(fontSize);

            Matrix4f guiProjection = GuiRenderer.createProjection();

            int bgColor = new Color(0, 0, 0, 180).getRGB();

            GuiRenderer.drawRoundedRect(guiProjection, screenX - width / 2.0f - padding, screenY - padding, width + padding * 2.0f, height + padding * 2.0f, radius, false, bgColor);
            MsdfTextRenderer.text(guiProjection, text, screenX - width / 2.0f, screenY, fontSize, barColor.getColor().getRGB());
        }
    }

    private static Vec3 resolveOffset(TrapCooldownTracker.TimerEntry entry) {
        double lx;
        double ly;
        double lz;

        Direction facing = entry.facing() == null ? Direction.SOUTH : entry.facing();
        boolean lookingUp = facing == Direction.UP;

        switch (entry.type().kind) {
            case PLAST_NORMAL -> {
                lx = PLAST_NORMAL_X;
                ly = PLAST_NORMAL_Y;
                lz = PLAST_NORMAL_Z;
            }
            case PLAST_LONG -> {
                lx = lookingUp ? PLAST_LONG_UP_X : PLAST_LONG_X;
                ly = lookingUp ? PLAST_LONG_UP_Y : PLAST_LONG_Y;
                lz = lookingUp ? PLAST_LONG_UP_Z : PLAST_LONG_Z;
            }
            case TRAP -> {
                lx = TRAP_X;
                ly = TRAP_Y;
                lz = TRAP_Z;
            }
            default -> {
                lx = 0.0D;
                ly = 0.0D;
                lz = 0.0D;
            }
        }

        if (facing.getAxis() == Direction.Axis.Y && mc.player != null) {
            Direction horizontal = Direction.getApproximateNearest(mc.player.getLookAngle());
            if (horizontal.getAxis() != Direction.Axis.Y) {
                facing = horizontal;
            } else {
                facing = Direction.SOUTH;
            }
        }

        double fx = facing.getStepX();
        double fz = facing.getStepZ();
        double rx = -fz;

        return new Vec3(rx * lx + fx * lz, ly, fx * lx + fz * lz);
    }


    private List<TrapCooldownTracker.TimerEntry> displayedTimers() {
        return TrapCooldownTracker.getInstance().getActiveTimers().stream()
                .filter(this::isAllowed)
                .toList();
    }

    private boolean isAllowed(TrapCooldownTracker.TimerEntry entry) {
        return switch (entry.type()) {
            case NORMAL -> ftNormal.isEnabled();
            case DRAGON -> ftDragon.isEnabled();
            case EXPLOSIVE -> ftExplosive.isEnabled();
            case HOLYWORLD -> hwTrap.isEnabled();
            case PLAST_NORMAL, PLAST_LONG -> plast.isEnabled();
        };
    }

    @Override
    public void onDisable() {
        lastActionBarKey = "";
        TrapCooldownTracker.getInstance().reset();
        super.onDisable();
    }
}
