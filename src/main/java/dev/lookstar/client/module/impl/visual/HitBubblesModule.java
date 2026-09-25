package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.util.color.ColorUtil;
import dev.lookstar.client.event.payload.player.PlayerAttackEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.LookStarRenderPipelines;
import dev.lookstar.client.render.world.WorldRenderQueue;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.awt.*;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;

@ModuleMetadata(name = "HitBubbles", description = "Добавляет выбранные визуальные эффекты при попадании по цели", category = ModuleCategory.VISUAL)
public class HitBubblesModule extends ClientModule {

    public final ModeSetting textureMode = new ModeSetting("Texture", "LookStar", "LookStar", "Portal", "Bold", "Circle");
    public final NumberSetting scale = new NumberSetting("Размер", 0.3, 0.7, 1.5);
    public final NumberSetting speed = new NumberSetting("Время отображения", 300, 800, 2000);
    public final NumberSetting rotateSpeed = new NumberSetting("Скорость", 0.0, 1.5, 5.0);
    public final ColorSetting color = new ColorSetting("Цвет", new Color(255, 255, 255));
    public final BooleanSetting onlyCrits = new BooleanSetting("Только при критах", false);
    private final List<Bubble> bubbles = new CopyOnWriteArrayList<>();

    public HitBubblesModule() {
        addSettings(textureMode, scale, speed, rotateSpeed, color, onlyCrits);
    }

    @Override
    public void onDisable() {
        bubbles.clear();
        super.onDisable();
    }

    @SubscribeEvent
    public void onAttack(PlayerAttackEvent event) {
        if (mc.player == null) return;

        if (event.getStage() == PlayerAttackEvent.Stage.PRE && event.getTarget() != null) {
            boolean isCrit = mc.player.fallDistance > 0.0F && !mc.player.onGround() && !mc.player.onClimbable() && !mc.player.isInWater();

            Vec3 hitPos = event.getTarget().position().add(0, event.getTarget().getBbHeight() * 0.5f, 0);

            Vec3 playerEyes = mc.player.getEyePosition();
            Vec3 directionToPlayer = playerEyes.subtract(hitPos).normalize();
            hitPos = hitPos.add(directionToPlayer.scale(0.35));

            addBubble(hitPos, isCrit);
        }
    }

    public void addBubble(Vec3 hitPos, boolean isCrit) {
        if (onlyCrits.isEnabled() && !isCrit) return;

        Vec3 spread = new Vec3(ThreadLocalRandom.current().nextDouble(-0.15, 0.15), ThreadLocalRandom.current().nextDouble(-0.15, 0.15), ThreadLocalRandom.current().nextDouble(-0.15, 0.15));

        Camera camera = mc.gameRenderer.getMainCamera();
        bubbles.add(new Bubble(hitPos.add(spread), System.currentTimeMillis(), camera.yRot(), camera.xRot()));
    }

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent e) {
        if (e.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) return;
        if (bubbles.isEmpty() || mc.player == null) return;

        long currentTime = System.currentTimeMillis();
        float maxLife = speed.getValue();

        bubbles.removeIf(bubble -> (currentTime - bubble.startTime) > maxLife);

        PoseStack matrices = e.getStack();
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 camPos = camera.position();

        Identifier tex = getTextureLocation();
        RenderType type = LookStarRenderPipelines.ROMB_ESP_DEPTH.apply(tex);

        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        VertexConsumer buffer = bufferSource.getBuffer(type);

        for (Bubble bubble : bubbles) {
            float progress = (currentTime - bubble.startTime) / maxLife;
            float alpha = 1.0f - progress;
            float currentSize = Mth.sin(progress * (float) Math.PI) * scale.getValue();

            matrices.pushPose();

            double x = bubble.pos.x - camPos.x;
            double y = bubble.pos.y - camPos.y;
            double z = bubble.pos.z - camPos.z;
            matrices.translate(x, y, z);

            matrices.mulPose(Axis.YP.rotationDegrees(-bubble.spawnYaw));
            matrices.mulPose(Axis.XP.rotationDegrees(bubble.spawnPitch));

            float rotation = bubble.randomRotation + (progress * 360f * rotateSpeed.getValue() * bubble.rotationDir);
            matrices.mulPose(Axis.ZP.rotationDegrees(rotation));

            Matrix4f matrix = matrices.last().pose();
            int colorInt = ColorUtil.multAlpha(color.getColor().getRGB(), alpha);

            WorldRenderQueue.texturedQuad(matrix, buffer, currentSize, colorInt);

            matrices.popPose();
        }

        bufferSource.endBatch(type);
    }

    private Identifier getTextureLocation() {
        String path = switch (textureMode.getCurrentMode()) {
            case "Bold" -> "textures/effects/rings/bold_ring.png";
            case "Portal" -> "textures/effects/rings/portal_ring.png";
            case "Circle" -> "textures/effects/rings/circle_ring.png";
            default -> "textures/effects/rings/lookstar_ring.png";
        };
        return Identifier.fromNamespaceAndPath("lookstar", path);
    }

    private static class Bubble {
        final Vec3 pos;
        final long startTime;
        final float randomRotation;
        final float rotationDir;
        final float spawnYaw;
        final float spawnPitch;

        Bubble(Vec3 pos, long startTime, float spawnYaw, float spawnPitch) {
            this.pos = pos;
            this.startTime = startTime;
            this.spawnYaw = spawnYaw;
            this.spawnPitch = spawnPitch;
            this.randomRotation = ThreadLocalRandom.current().nextFloat() * 360f;
            this.rotationDir = ThreadLocalRandom.current().nextBoolean() ? 1f : -1f;
        }
    }
}