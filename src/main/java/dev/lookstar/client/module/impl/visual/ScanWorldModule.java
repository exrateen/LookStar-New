package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.WorldJoinEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.event.payload.player.PlayerAttackEvent;
import dev.lookstar.client.event.payload.player.TotemPopEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.hud.HudColors;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.world.ScanWorldRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;

/**
 * Сканирующая волна по миру: кольцо, расходящееся от игрока / тотема / убитой цели.
 * Порт ScanWorld из другого клиента; композит рисуется реконструкцией мировых
 * координат из depth-буфера (ScanWorldRenderer + ScanWorldPipeline).
 */
@ModuleMetadata(name = "ScanWorld", description = "Сканирующая волна по миру", category = ModuleCategory.VISUAL)
public class ScanWorldModule extends ClientModule {

    private final ModeSetting typeColor = new ModeSetting("Режим цвета", "Тема", "Тема", "Свой");
    private final ColorSetting tintColor = new ColorSetting("Цвет", new Color(0x50DCFF)).setVisible(() -> typeColor.is("Свой"));

    private final BooleanSetting periodic = new BooleanSetting("Периодически", true);
    private final NumberSetting interval = new NumberSetting("Интервал", 1, 3, 15).setVisible(periodic::isEnabled);
    private final BooleanSetting onTotem = new BooleanSetting("При тотеме", true);
    private final BooleanSetting onKill = new BooleanSetting("При убийстве", true);

    private final NumberSetting duration = new NumberSetting("Длительность", 0.5, 2.5, 8);
    private final NumberSetting width = new NumberSetting("Ширина", 1, 10, 32);
    private final NumberSetting maxRadius = new NumberSetting("Радиус", 10, 80, 256);

    /** Смерть засчитывается как килл, если цель атакована не раньше чем за это окно. */
    private static final long KILL_WINDOW_MS = 6500L;

    private final ScanWorldRenderer renderer = new ScanWorldRenderer();

    private long lastTriggerTime;
    private LivingEntity lastTarget;
    private long lastAttackTime;

    public ScanWorldModule() {
        addSettings(typeColor, tintColor, periodic, interval, onTotem, onKill, duration, width, maxRadius);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        lastTarget = null;
        if (mc.player != null) {
            lastTriggerTime = System.currentTimeMillis();
            renderer.startScan(mc.player.position());
        }
    }

    @Override
    public void onDisable() {
        renderer.stopScan();
        super.onDisable();
    }

    @SubscribeEvent
    public void onWorldJoin(WorldJoinEvent event) {
        lastTarget = null;
        renderer.stopScan();
    }

    @SubscribeEvent
    public void onTick(LocalPlayerTickEvent event) {
        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;
        if (mc.player == null || mc.level == null) return;

        // килл: атакованная цель умерла в пределах окна после атаки
        if (lastTarget != null) {
            boolean dead = lastTarget.isDeadOrDying() || lastTarget.isRemoved();
            if (dead) {
                if (System.currentTimeMillis() - lastAttackTime <= KILL_WINDOW_MS && onKill.isEnabled()) {
                    renderer.startScan(lastTarget.position());
                }
                lastTarget = null;
            } else if (System.currentTimeMillis() - lastAttackTime > KILL_WINDOW_MS) {
                lastTarget = null;
            }
        }

        if (!periodic.isEnabled()) return;

        long now = System.currentTimeMillis();
        long intervalMs = (long) (interval.getValue() * 1000.0f);
        if (now - lastTriggerTime >= intervalMs) {
            renderer.startScan(mc.player.position());
            lastTriggerTime = now;
        }
    }

    @SubscribeEvent
    public void onAttack(PlayerAttackEvent event) {
        if (event.getStage() != PlayerAttackEvent.Stage.PRE) return;
        if (!(event.getTarget() instanceof LivingEntity living) || living == mc.player) return;
        lastTarget = living;
        lastAttackTime = System.currentTimeMillis();
    }

    @SubscribeEvent
    public void onTotemPop(TotemPopEvent event) {
        if (!onTotem.isEnabled()) return;
        if (event.getPlayer() == null) return;
        Vec3 pos = event.getPlayer().position();
        renderer.startScan(pos);
    }

    @SubscribeEvent
    public void onWorldRender(WorldRenderEvent event) {
        if (event.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) return;
        if (mc.player == null || mc.level == null) return;
        if (event.getPositionMatrix() == null || event.getProjectionMatrix() == null) return;

        int col = getColor();

        int r = (col >> 16) & 0xFF;
        int g = (col >> 8) & 0xFF;
        int b = col & 0xFF;

        renderer.render(event.getPositionMatrix(), event.getProjectionMatrix(),
                duration.getValue(),
                width.getValue(),
                maxRadius.getValue(),
                0.25f,
                new Color(r, g, b, 90),
                new Color(r, g, b, 90),
                new Color(r, g, b, 180),
                new Color(r, g, b, 90)
        );
    }

    private float getZoomCompensation(float normalFov, float zoomedFov) {
        float normalHalfFov = (float) Math.toRadians(normalFov * 0.5f);
        float zoomedHalfFov = (float) Math.toRadians(zoomedFov * 0.5f);

        float normalTan = (float) Math.tan(normalHalfFov);
        float zoomedTan = (float) Math.tan(zoomedHalfFov);

        if (normalTan <= 0.0001f) {
            return 1.0f;
        }

        return zoomedTan / normalTan;
    }
//    @SubscribeEvent
//    public void onWorldRender(WorldRenderEvent event) {
//        if (event.getStage() != WorldRenderEvent.Stage.AFTER_LEVEL) return;
//        if (mc.player == null || mc.level == null) return;
//        if (event.getPositionMatrix() == null || event.getProjectionMatrix() == null) return;
//
//        int col = getColor();
//        int r = (col >> 16) & 0xFF;
//        int g = (col >> 8) & 0xFF;
//        int b = col & 0xFF;
//
//        renderer.render(
//                event.getPositionMatrix(),
//                event.getProjectionMatrix(),
//                duration.getValue(),
//                width.getValue(),
//                maxRadius.getValue(),
//                0.25f,
//                new Color(r, g, b, 90),
//                new Color(r, g, b, 90),
//                new Color(r, g, b, 180),
//                new Color(r, g, b, 90)
//        );
//    }

    private int getColor() {
        if (typeColor.is("Тема")) {
            return HudColors.ICON;
        }
        return tintColor.getColor().getRGB();
    }
}
