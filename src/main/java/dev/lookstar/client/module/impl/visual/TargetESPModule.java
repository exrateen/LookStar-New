package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.PlayerAttackEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.impl.visual.targetesp.*;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.world.WorldRenderQueue;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.awt.*;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

@ModuleMetadata(name = "TargetESP", description = "Отрисовывает маркер вокруг текущей цели", category = ModuleCategory.VISUAL)
public class TargetESPModule extends ClientModule {
    private static TargetESPModule instance;

    private final Animation espAnim = new Animation(300, Easing.BACK_OUT);
    private final ModeSetting mode = new ModeSetting("Режим", "Crystals", "Rhomb", "Ghost", "Chain", "Circle", "Crystals", "Bo", "Capture", "Jeka", "Marker", "triangle", "skull", "Capture2", "Capture3", "Marker2", "Кольцо", "Бублик", "Кубики", "Куб");
    private final NumberSetting displayTime = new NumberSetting("Время отображения (сек)", 1.0, 1.0, 5.0);
    private final NumberSetting crystalRotationSpeed = new NumberSetting("Скорость кристаллов", 0.0, 0.2, 1.0).setVisible(() -> mode.is("Crystals"));
    private final NumberSetting textureScale = new NumberSetting("Размер текстуры", 0.1, 0.5, 0.5).setVisible(() -> Arrays.asList("Rhomb", "Bo", "Capture", "Jeka", "Marker", "triangle", "skull", "Capture2", "Capture3", "Marker2").contains(mode.getCurrentMode()));
    private final NumberSetting ringSpeed = new NumberSetting("Скорость кольца", 600.0, 1800.0, 4000.0).setVisible(() -> mode.is("Кольцо"));
    private final NumberSetting donutSpeed = new NumberSetting("Скорость бублика", 600.0, 1400.0, 4000.0).setVisible(() -> mode.is("Бублик"));
    private final NumberSetting donutSize = new NumberSetting("Размер бублика", 0.1, 1.0, 3.0).setVisible(() -> mode.is("Бублик"));
    private final NumberSetting cubeSize = new NumberSetting("Размер куба", 0.6, 1.15, 2.5).setVisible(() -> mode.is("Куб"));
    private final NumberSetting cubeSpinSpeed = new NumberSetting("Скорость вращения куба", 0.2, 1.2, 4.0).setVisible(() -> mode.is("Куб"));
    private final NumberSetting cubeThickness = new NumberSetting("Толщина куба", 0.6, 2.2, 5.0).setVisible(() -> mode.is("Куб"));
    private final BooleanSetting cubeHitColor = new BooleanSetting("Цвет куба при ударе", true).setVisible(() -> mode.is("Куб"));
    private final BooleanSetting cubeGlow = new BooleanSetting("Свечение куба", true).setVisible(() -> mode.is("Куб"));
    private final ColorSetting color1 = new ColorSetting("Цвет 1", new Color(255, 101, 57));
    private final ColorSetting color2 = new ColorSetting("Цвет 2", new Color(255, 50, 150)).setVisible(() -> !mode.is("Crystals"));
    private final ColorSetting color3 = new ColorSetting("Цвет 3", new Color(255, 50, 200)).setVisible(() -> mode.is("Ghost"));
    private final Map<String, TargetESPRenderer> renderers = new LinkedHashMap<>();
    private LivingEntity lastTarget = null;
    private float hurtProgress = 0;
    private long lastTimeTarget = 0L;

    public TargetESPModule() {
        instance = this;
        addSettings(mode, textureScale, color1, color2, color3, displayTime, crystalRotationSpeed, ringSpeed, donutSpeed, donutSize, cubeSize, cubeSpinSpeed, cubeThickness, cubeHitColor, cubeGlow);
    }

    private TargetESPRenderer getRenderer(String modeName) {
        return renderers.computeIfAbsent(modeName, this::createRenderer);
    }

    private TargetESPRenderer createRenderer(String modeName) {
        return switch (modeName) {
            case "Ghost" -> new GhostRenderer();
            case "Chain" -> new ChainRenderer();
            case "Circle" -> new CircleRenderer();
            case "Crystals" -> new CrystalRenderer(crystalRotationSpeed::getValue);
            case "Rhomb" -> new TextureRenderer("textures/effects/target_marker/rhombus_marker.png", textureScale::getValue);
            case "Bo" -> new TextureRenderer("textures/effects/target_marker/bo_marker.png", textureScale::getValue);
            case "Capture" -> new TextureRenderer("textures/effects/target_marker/capture_marker.png", textureScale::getValue);
            case "Jeka" -> new TextureRenderer("textures/effects/target_marker/jeka_marker.png", textureScale::getValue);
            case "Marker" -> new TextureRenderer("textures/effects/target_marker/target_marker.png", textureScale::getValue);
            case "triangle" -> new TextureRenderer("textures/effects/target_marker/capture3.png", textureScale::getValue);
            case "skull" -> new TextureRenderer("textures/effects/target_marker/death.png", textureScale::getValue);
            case "Capture2" -> new TextureRenderer("textures/effects/target_marker/targetn.png", textureScale::getValue);
            case "Capture3" -> new TextureRenderer("textures/effects/target_marker/targetn2.png", textureScale::getValue);
            case "Marker2" -> new TextureRenderer("textures/effects/target_marker/marker.png", textureScale::getValue);
            case "Кольцо" -> new RingsRenderer(ringSpeed::getValue);
            case "Бублик" -> new DonutRenderer(donutSpeed::getValue, donutSize::getValue);
            case "Кубики" -> new CubesRenderer();
            case "Куб" -> new CubeRenderer(cubeSize::getValue, cubeSpinSpeed::getValue, cubeThickness::getValue, cubeHitColor::isEnabled, cubeGlow::isEnabled);
            default -> null;
        };
    }

    private boolean shouldRender(LivingEntity target) {
        if (target == null || !target.isAlive()) return false;
        if (!target.isInvisible()) return true;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR && !target.getItemBySlot(slot).isEmpty())
                return true;
        }
        return false;
    }

    @SubscribeEvent
    public void onAttack(PlayerAttackEvent e) {
        if (e.getStage() == PlayerAttackEvent.Stage.PRE && e.getTarget() instanceof LivingEntity living) {
            if (shouldRender(living)) {
                lastTarget = living;
                lastTimeTarget = System.currentTimeMillis();
            }
        }
    }

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent e) {
        if (e.getStage() != WorldRenderEvent.Stage.AFTER_LEVEL) return;

        if (mc.level == null || mc.player == null) return;
        float partialTicks = e.getTickDelta();
        PoseStack stack = e.getStack();
        MultiBufferSource.BufferSource provider = mc.renderBuffers().bufferSource();
        TargetESPRenderer renderer = getRenderer(mode.getCurrentMode());
        if (renderer != null) {
            renderer.renderFragments(stack, provider, partialTicks);
        }
        long now = System.currentTimeMillis();
        long maxVisibleTime = (long) (displayTime.getValue() * 1000L);
        if (lastTarget != null && !shouldRender(lastTarget)) {
            lastTarget = null;
        }
        if (lastTarget != null && lastTarget.isAlive() && mc.player.distanceTo(lastTarget) <= 6.0 && shouldRender(lastTarget)) {
            lastTimeTarget = now;
        } else {
            LivingEntity nearbyTarget = findNearbyTarget();
            if (shouldRender(nearbyTarget)) {
                lastTarget = nearbyTarget;
                lastTimeTarget = now;
            }
        }
        boolean active = (lastTarget != null && lastTarget.isAlive() && lastTarget.deathTime <= 0 && shouldRender(lastTarget) && (now - lastTimeTarget < maxVisibleTime));
        if (!active) {
            espAnim.reverse();
            if (espAnim.getOutput() <= 0.01F) {
                lastTarget = null;
                WorldRenderQueue.resetCircleSmoothing();
                provider.endBatch();
                return;
            }
        } else {
            espAnim.start();
        }
        if (lastTarget == null) {
            provider.endBatch();
            return;
        }
        float alpha = (float) espAnim.getOutput();
        if (alpha <= 0.01F) {
            provider.endBatch();
            return;
        }
        Vec3 camPos = mc.gameRenderer.getMainCamera().position();
        Vec3 targetPos = lastTarget.getPosition(partialTicks);
        double renderX = targetPos.x - camPos.x;
        double renderY = targetPos.y - camPos.y;
        double renderZ = targetPos.z - camPos.z;
        float targetHurt = (lastTarget.hurtTime > 0) ? (lastTarget.hurtTime / 10.0F) : 0.0F;
        hurtProgress = Mth.lerp(partialTicks * 0.5F, hurtProgress, targetHurt);
        int c1 = color1.getColor().getRGB();
        int c2 = color2.getColor().getRGB();
        int c3 = color3.getColor().getRGB();
        if (renderer != null) {
            stack.pushPose();
            stack.translate(renderX, renderY, renderZ);

            renderer.render(stack, provider, lastTarget, alpha, hurtProgress, c1, c2, c3);
            provider.endBatch();
            stack.popPose();
        }
    }

    private LivingEntity findNearbyTarget() {
        if (mc.level == null || mc.player == null) return null;
        if (lastTarget != null && lastTarget.isAlive() && mc.player.distanceTo(lastTarget) <= 3.5) {
            return lastTarget;
        }
        LivingEntity closest = null;
        double closestDist = 3.5;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof LivingEntity living && entity != mc.player && living.isAlive()) {
                double dist = mc.player.distanceTo(living);
                if (dist <= 3.5 && shouldRender(living)) {
                    if (mc.player.hasLineOfSight(living)) {
                        if (dist < closestDist) {
                            closestDist = dist;
                            closest = living;
                        }
                    }
                }
            }
        }
        return closest;
    }
}