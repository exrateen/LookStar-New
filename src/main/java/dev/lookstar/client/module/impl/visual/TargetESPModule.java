package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.PlayerAttackEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.LookStarRenderPipelines;
import dev.lookstar.client.render.WorldRenderQueue;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@ModuleMetadata(name = "TargetESP", description = "Отрисовывает маркер вокруг текущей цели", category = ModuleCategory.VISUAL)
public class TargetESPModule extends ClientModule {
    private static TargetESPModule instance;
    private final Animation espAnim = new Animation(300, Easing.BACK_OUT);
    private final ModeSetting mode = new ModeSetting("Режим", "Rhomb", "Rhomb", "Ghost", "Chain", "Circle", "Bo", "Capture", "Jeka", "Marker","triangle","skull","Capture2","Capture3");
    private final NumberSetting displayTime = new NumberSetting("Время отображения (сек)", 1.0, 1.0, 5.0);
    private final NumberSetting crystalRotationSpeed = new NumberSetting("Скорость кристаллов", 1.0, 2.0, 2.0);
    private final NumberSetting textureScale = new NumberSetting("Размер текстуры", 0.1, 0.5, 0.5).setVisible(() -> Arrays.asList("Rhomb", "Bo", "Capture", "Jeka", "Marker", "triangle", "skull", "Capture2", "Capture3").contains(mode.getCurrentMode()));
    private final ColorSetting color1 = new ColorSetting("Цвет 1", new Color(255, 101, 57));
    private final ColorSetting color2 = new ColorSetting("Цвет 2", new Color(255, 50, 150));
    private final ColorSetting color3 = new ColorSetting("Цвет 3", new Color(150, 50, 255)).setVisible(() -> mode.is("Ghost"));
    private final List<Crystal> crystalList = new ArrayList<>();
    private LivingEntity lastTarget = null;
    private float hurtProgress = 0;
    private float rotationAngle = 0;
    private long lastTimeTarget = 0L;

    public TargetESPModule() {
        instance = this;
        addSettings(mode, textureScale, color1, color2, color3, displayTime);
    }

    public static TargetESPModule getInstance() {
        return TargetESPModule.instance;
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
                return;
            }
        } else {
            espAnim.start();
        }
        if (lastTarget == null) {
            return;
        }
        float alpha = (float) espAnim.getOutput();
        if (alpha <= 0.01F) return;
        float partialTicks = e.getTickDelta();
        Vec3 camPos = mc.gameRenderer.getMainCamera().position();
        Vec3 targetPos = lastTarget.getPosition(partialTicks);
        double renderX = targetPos.x - camPos.x;
        double renderY = targetPos.y - camPos.y;
        double renderZ = targetPos.z - camPos.z;
        float targetHurt = (lastTarget.hurtTime > 0) ? (lastTarget.hurtTime / 10.0F) : 0.0F;
        hurtProgress = Mth.lerp(partialTicks * 0.5F, hurtProgress, targetHurt);
        PoseStack stack = e.getStack();
        MultiBufferSource.BufferSource provider = mc.renderBuffers().bufferSource();
        int c1 = color1.getColor().getRGB();
        int c2 = color2.getColor().getRGB();
        int c3 = color3.getColor().getRGB();
        if (mode.is("Circle")) {
            renderCircle(stack, lastTarget, alpha, c1, c2);
            return;
        }
        stack.pushPose();
        stack.translate(renderX, renderY, renderZ);
        String currentMode = mode.getCurrentMode();
        switch (currentMode) {
            case "Chain" -> renderChain(stack, provider, lastTarget, alpha, c1, c2);
            case "Crystals" -> {
                if (crystalList.isEmpty()) {
                    createCrystals();
                }
                renderCrystals(stack, provider, alpha, partialTicks, c1);
            }
            case "Ghost" -> renderGhost(stack, provider, lastTarget, alpha, c1, c2, c3);
            case "Rhomb" -> renderSimpleTexture(stack, provider, lastTarget, alpha, c1, c2, "textures/effects/target_marker/rhombus_marker.png");
            case "Bo" -> renderSimpleTexture(stack, provider, lastTarget, alpha, c1, c2, "textures/effects/target_marker/bo_marker.png");
            case "Capture" -> renderSimpleTexture(stack, provider, lastTarget, alpha, c1, c2, "textures/effects/target_marker/capture_marker.png");
            case "Jeka" -> renderSimpleTexture(stack, provider, lastTarget, alpha, c1, c2, "textures/effects/target_marker/jeka_marker.png");
            case "Marker" -> renderSimpleTexture(stack, provider, lastTarget, alpha, c1, c2, "textures/effects/target_marker/target_marker.png");
            case "triangle" -> renderSimpleTexture(stack, provider, lastTarget, alpha, c1, c2, "textures/effects/target_marker/capture3.png");
            case "skull" -> renderSimpleTexture(stack, provider, lastTarget, alpha, c1, c2, "textures/effects/target_marker/ded.png");
            case "Capture2" -> renderSimpleTexture(stack, provider, lastTarget, alpha, c1, c2, "textures/effects/target_marker/targetn.png");
            case "Capture3" -> renderSimpleTexture(stack, provider, lastTarget, alpha, c1, c2, "textures/effects/target_marker/targetn2.png");
        }
        provider.endBatch();
        stack.popPose();
    }

    private void renderCircle(PoseStack stack, LivingEntity target, float alpha, int c1, int c2) {
        if (hurtProgress > 0) {
            c1 = lerpColor(c1, -65536, hurtProgress);
            c2 = lerpColor(c2, -65536, hurtProgress);
        }
        WorldRenderQueue.drawCircle(stack, target, alpha, hurtProgress, c1, c2);
    }

    private void renderCrystals(PoseStack stack, MultiBufferSource provider, float alpha, float deltaTime, int color) {
        rotationAngle += crystalRotationSpeed.getValue() * deltaTime * 2.0F;
        int renderColor = hurtProgress > 0 ? lerpColor(color, -65536, hurtProgress) : color;
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(rotationAngle));
        for (Crystal crystal : crystalList) {
            crystal.render(stack, provider, alpha, renderColor);
        }
        stack.popPose();
    }

    private void createCrystals() {
        crystalList.clear();
        crystalList.add(new Crystal(new Vec3(0, 0.85, 0.8), new Vec3(-49, 0, 40)));
        crystalList.add(new Crystal(new Vec3(0.2, 0.85, -0.675), new Vec3(35, 0, -30)));
        crystalList.add(new Crystal(new Vec3(0.6, 1.35, 0.6), new Vec3(-30, 0, 35)));
        crystalList.add(new Crystal(new Vec3(-0.74, 1.05, 0.4), new Vec3(-25, 0, -30)));
        crystalList.add(new Crystal(new Vec3(0.74, 0.95, -0.4), new Vec3(0, 0, 0)));
    }

    private void renderChain(PoseStack stack, MultiBufferSource provider, LivingEntity target, float alpha, int baseColor1, int baseColor2) {
        VertexConsumer consumer = provider.getBuffer(LookStarRenderPipelines.CHAIN_ESP.apply(Identifier.fromNamespaceAndPath("lookstar", "textures/effects/target_marker/chain_ring.png")));
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float animValue = (System.currentTimeMillis() % 360000) / 1000.0F * 60.0F + pt;
        float heightOffset = target.getBbHeight() / 2.0F;
        float width = target.getBbWidth() * 1.2F;
        int alphaVal = (int) (alpha * 255);
        int c1 = withAlpha(baseColor1, alphaVal);
        int c2 = withAlpha(baseColor2, alphaVal);
        float rotationValue = ((System.currentTimeMillis() % 720000) / 1000.0F * 40.0F) + pt;
        float chainHeight = 0.4F;
        for (int chain = 0; chain < 2; chain++) {
            stack.pushPose();
            stack.translate(0, heightOffset, 0);
            float gradusX = (float) (20 * Math.sin(Math.toRadians(animValue * 0.5F)));
            stack.mulPose(Axis.ZP.rotationDegrees(chain == 0 ? gradusX : -gradusX));
            stack.mulPose(Axis.YP.rotationDegrees(rotationValue * (chain == 0 ? 1 : -1)));
            Matrix4f matrix = stack.last().pose();
            int segments = 40;
            for (int i = 0; i < segments; i++) {
                float angle = (float) i / segments * 360.0F;
                float nextAngle = (float) (i + 1) / segments * 360.0F;
                float x = (float) Math.sin(Math.toRadians(angle)) * width;
                float z = (float) Math.cos(Math.toRadians(angle)) * width;
                float nx = (float) Math.sin(Math.toRadians(nextAngle)) * width;
                float nz = (float) Math.cos(Math.toRadians(nextAngle)) * width;
                consumer.addVertex(matrix, x, -chainHeight, z).setUv((float) i / segments * 5, 1).setColor(c1);
                consumer.addVertex(matrix, nx, -chainHeight, nz).setUv((float) (i + 1) / segments * 5, 1).setColor(c1);
                consumer.addVertex(matrix, nx, chainHeight, nz).setUv((float) (i + 1) / segments * 5, 0).setColor(c2);
                consumer.addVertex(matrix, x, chainHeight, z).setUv((float) i / segments * 5, 0).setColor(c2);
            }
            stack.popPose();
        }
    }

    private void renderSimpleTexture(PoseStack stack, MultiBufferSource provider, LivingEntity target, float alpha, int baseColor1, int baseColor2, String texturePath) {
        if (mc.player == null) return;
        if (!canSeeThroughGlass(target)) return;

        Identifier texture = Identifier.fromNamespaceAndPath("lookstar", texturePath);
        RenderType type = LookStarRenderPipelines.ROMB_ESP_ALWAYS.apply(texture);
        VertexConsumer consumer = provider.getBuffer(type);
        stack.pushPose();
        stack.translate(0, target.getBbHeight() / 2.0F, 0);
        stack.mulPose(mc.gameRenderer.getMainCamera().rotation());

        float timeRotation = (System.currentTimeMillis() % 6283) / 1000.0F;
        stack.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(timeRotation) * 360));

        float s = textureScale.getValue();
        stack.scale(s, s, 1.0F);
        int c1 = withAlpha(baseColor1, (int) (255 * alpha));
        int c2 = withAlpha(baseColor2, (int) (255 * alpha));
        Matrix4f m = stack.last().pose();
        consumer.addVertex(m, -1, -1, 0).setUv(0, 1).setColor(c2);
        consumer.addVertex(m, -1, 1, 0).setUv(0, 0).setColor(c1);
        consumer.addVertex(m, 1, 1, 0).setUv(1, 0).setColor(c2);
        consumer.addVertex(m, 1, -1, 0).setUv(1, 1).setColor(c1);

        stack.popPose();
    }

    private boolean canSeeThroughGlass(LivingEntity target) {
        if (mc.level == null || mc.player == null) return false;

        var result = mc.level.clip(new ClipContext(
                mc.player.getEyePosition(),
                target.getEyePosition(),
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                mc.player
        ));

        if (result.getType() == HitResult.Type.BLOCK) {
            var state = mc.level.getBlockState(result.getBlockPos());
            return state.getBlock() instanceof TransparentBlock;
        }

        return result.getType() != HitResult.Type.BLOCK;
    }

    private void renderGhost(PoseStack stack, MultiBufferSource consumers, LivingEntity target, float alpha, int c1, int c2, int c3) {
        VertexConsumer consumer = consumers.getBuffer(LookStarRenderPipelines.GHOSTS_ESP.apply(Identifier.fromNamespaceAndPath("lookstar", "textures/effects/target_marker/ghost_particle.png")));
        stack.pushPose();
        stack.translate(0, target.getBbHeight() * 0.5F, 0);
        particle(stack, consumer, (sin, cos) -> new Vec3(sin, cos, -cos), alpha, c1, c2);
        particle(stack, consumer, (sin, cos) -> new Vec3(-sin, sin, -cos), alpha, c2, c3);
        particle(stack, consumer, (sin, cos) -> new Vec3(-sin, -sin, cos), alpha, c3, c1);
        stack.popPose();
    }

    private void particle(PoseStack stack, VertexConsumer consumer, Transformation transformation, float alpha, int colorA, int colorB) {
        long elapsed = System.currentTimeMillis();
        for (int i = 0; i < 40 * alpha; i++) {
            stack.pushPose();
            double angle = 0.15 * ((elapsed * 0.5) - (i * 11)) / 30.0;
            Vec3 trans = transformation.make(Math.sin(angle) * 0.7, Math.cos(angle) * 0.7);
            stack.translate(trans.x, trans.y, trans.z);
            stack.mulPose(mc.gameRenderer.getMainCamera().rotation());
//            stack.mulPose(Axis.ZP.rotationDegrees((elapsed * 0.1f) - (i * 10f)));
            stack.scale(0.25F, 0.25F, 0.25F);
            int finalColor = withAlpha(lerpColor(colorA, colorB, i / 40.0F), (int) ((255 - i * 15) * alpha));
            Matrix4f m = stack.last().pose();
            consumer.addVertex(m, -1, -1, 0).setUv(0, 0).setColor(finalColor);
            consumer.addVertex(m, -1, 1, 0).setUv(0, 1).setColor(finalColor);
            consumer.addVertex(m, 1, 1, 0).setUv(1, 1).setColor(finalColor);
            consumer.addVertex(m, 1, -1, 0).setUv(1, 0).setColor(finalColor);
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

    private int lerpColor(int c1, int c2, float t) {
        int a = (int) Mth.lerp(t, (c1 >> 24) & 255, (c2 >> 24) & 255);
        int r = (int) Mth.lerp(t, (c1 >> 16) & 255, (c2 >> 16) & 255);
        int g = (int) Mth.lerp(t, (c1 >> 8) & 255, (c2 >> 8) & 255);
        int b = (int) Mth.lerp(t, c1 & 255, c2 & 255);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private int withAlpha(int color, int alpha) {
        return (color & 16777215) | (Mth.clamp(alpha, 0, 255) << 24);
    }


    @FunctionalInterface
    private interface Transformation {
        Vec3 make(double sin, double cos);
    }

    private class Crystal {
        private final Vec3 pos;
        private final Vec3 rotAxis;
        private final float selfRotationSpeed;

        public Crystal(Vec3 pos, Vec3 rotAxis) {
            this.pos = pos;
            this.rotAxis = rotAxis;
            this.selfRotationSpeed = 0.5F + (float) (Math.random() * 1.5F);
        }

        public void render(PoseStack stack, MultiBufferSource provider, float alpha, int color) {
            stack.pushPose();
            stack.translate(pos.x, pos.y, pos.z);
            float time = (System.currentTimeMillis() % 31416) / 1000.0F;
            float pulse = 1.0F + (float) Math.sin(time * 2.0F) * 0.1F;
            stack.scale(pulse, pulse, pulse);
            float selfRot = (System.currentTimeMillis() % 36000) / 100.0F * selfRotationSpeed;
            stack.mulPose(Axis.XP.rotationDegrees((float) rotAxis.x));
            stack.mulPose(Axis.YP.rotationDegrees((float) rotAxis.y + selfRot));
            stack.mulPose(Axis.ZP.rotationDegrees((float) rotAxis.z));
            drawOctahedron(stack, provider.getBuffer(LookStarRenderPipelines.CRYSTAL_FILLED), withAlpha(color, (int) (alpha * 180)));
            stack.pushPose();
            stack.scale(1.2F, 1.2F, 1.2F);
            drawOctahedron(stack, provider.getBuffer(LookStarRenderPipelines.CRYSTAL_GLOW), withAlpha(color, (int) (alpha * 50)));
            stack.popPose();
            stack.popPose();
        }

        private void drawOctahedron(PoseStack stack, VertexConsumer consumer, int color) {
            Matrix4f m = stack.last().pose();
            float s = 0.06F;
            float h = 0.12F;
            Vector3f top = new Vector3f(0, h, 0);
            Vector3f bottom = new Vector3f(0, -h, 0);
            Vector3f v1 = new Vector3f(s, 0, s);
            Vector3f v2 = new Vector3f(-s, 0, s);
            Vector3f v3 = new Vector3f(-s, 0, -s);
            Vector3f v4 = new Vector3f(s, 0, -s);
            face(m, consumer, top, v1, v2, color);
            face(m, consumer, top, v2, v3, color);
            face(m, consumer, top, v3, v4, color);
            face(m, consumer, top, v4, v1, color);
            face(m, consumer, bottom, v2, v1, color);
            face(m, consumer, bottom, v3, v2, color);
            face(m, consumer, bottom, v4, v3, color);
            face(m, consumer, bottom, v1, v4, color);
        }

        private void face(Matrix4f m, VertexConsumer c, Vector3f v1, Vector3f v2, Vector3f v3, int color) {
            c.addVertex(m, v1.x, v1.y, v1.z).setColor(color);
            c.addVertex(m, v2.x, v2.y, v2.z).setColor(color);
            c.addVertex(m, v3.x, v3.y, v3.z).setColor(color);
            c.addVertex(m, v3.x, v3.y, v3.z).setColor(color);
        }
    }
}


//package dev.lookstar.client.module.impl.visual;
//
//import com.mojang.blaze3d.vertex.PoseStack;
//import com.mojang.blaze3d.vertex.VertexConsumer;
//import com.mojang.math.Axis;
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.player.PlayerAttackEvent;
//import dev.lookstar.client.event.payload.render.WorldRenderEvent;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.ColorSetting;
//import dev.lookstar.client.module.setting.impl.ModeSetting;
//import dev.lookstar.client.module.setting.impl.NumberSetting;
//import dev.lookstar.client.render.LookStarRenderPipelines;
//import dev.lookstar.client.render.WorldRenderQueue;
//import dev.lookstar.client.util.animation.Animation;
//import dev.lookstar.client.util.animation.Easing;
//import net.minecraft.client.renderer.MultiBufferSource;
//import net.minecraft.client.renderer.rendertype.RenderType;
//import net.minecraft.resources.Identifier;
//import net.minecraft.util.Mth;
//import net.minecraft.world.entity.Entity;
//import net.minecraft.world.entity.EquipmentSlot;
//import net.minecraft.world.entity.LivingEntity;
//import net.minecraft.world.level.ClipContext;
//import net.minecraft.world.level.block.StainedGlassBlock;
//import net.minecraft.world.level.block.TransparentBlock;
//import net.minecraft.world.phys.HitResult;
//import net.minecraft.world.phys.Vec3;
//import org.joml.Matrix4f;
//import org.joml.Vector3f;
//import java.awt.*;
//import java.util.ArrayList;
//import java.util.List;
//
//@ModuleMetadata(name = "TargetESP", description = "Отрисовывает маркер вокруг текущей цели", category = ModuleCategory.VISUAL)
//public class TargetESPModule extends ClientModule {
//    private static TargetESPModule instance;
//    private final Animation espAnim = new Animation(300, Easing.BACK_OUT);
//    private final ModeSetting mode = new ModeSetting("Режим", "Rhomb", "Rhomb", "Ghost", "Chain", "Circle", "Bo", "Capture", "Jeka", "Marker");
//    private final NumberSetting displayTime = new NumberSetting("Время отображения (сек)", 1.0, 1.0, 5.0);
//    private final NumberSetting crystalRotationSpeed = new NumberSetting("Скорость кристаллов", 1.0, 2.0, 2.0);
//    private final NumberSetting textureScale = new NumberSetting("Размер текстуры", 0.1, 0.5, 0.5);
//    private final ColorSetting color1 = new ColorSetting("Цвет 1", new Color(255, 101, 57));
//    private final ColorSetting color2 = new ColorSetting("Цвет 2", new Color(255, 50, 150));
//    private final ColorSetting color3 = new ColorSetting("Цвет 3", new Color(150, 50, 255));
//    private final List<Crystal> crystalList = new ArrayList<>();
//    private LivingEntity lastTarget = null;
//    private float hurtProgress = 0;
//    private float rotationAngle = 0;
//    private long lastTimeTarget = 0L;
//
//    public TargetESPModule() {
//        instance = this;
//        addSettings(mode, textureScale, crystalRotationSpeed, color1, color2, color3, displayTime);
//    }
//
//    private boolean shouldRender(LivingEntity target) {
//        if (target == null || !target.isAlive()) return false;
//        if (!target.isInvisible()) return true;
//        for (EquipmentSlot slot : EquipmentSlot.values()) {
//            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR && !target.getItemBySlot(slot).isEmpty()) return true;
//        }
//        return false;
//    }
//
//    @SubscribeEvent
//    public void onAttack(PlayerAttackEvent e) {
//        if (e.getStage() == PlayerAttackEvent.Stage.PRE && e.getTarget() instanceof LivingEntity living) {
//            if (shouldRender(living)) {
//                lastTarget = living;
//                lastTimeTarget = System.currentTimeMillis();
//            }
//        }
//    }
//
//    @SubscribeEvent
//    public void onRender3D(WorldRenderEvent e) {
//        if (e.getStage() != WorldRenderEvent.Stage.AFTER_LEVEL) return;
//        if (mc.level == null || mc.player == null) return;
//        long now = System.currentTimeMillis();
//        long maxVisibleTime = (long) (displayTime.getValue() * 1000L);
//        if (lastTarget != null && !shouldRender(lastTarget)) {
//            lastTarget = null;
//        }
//        if (lastTarget != null && lastTarget.isAlive() && mc.player.distanceTo(lastTarget) <= 6.0 && shouldRender(lastTarget)) {
//            lastTimeTarget = now;
//        } else {
//            LivingEntity nearbyTarget = findNearbyTarget(3.5);
//            if (shouldRender(nearbyTarget)) {
//                lastTarget = nearbyTarget;
//                lastTimeTarget = now;
//            }
//        }
//        boolean active = (lastTarget != null && lastTarget.isAlive() && lastTarget.deathTime <= 0 && shouldRender(lastTarget) && (now - lastTimeTarget < maxVisibleTime));
//        if (!active) {
//            espAnim.reverse();
//            if (espAnim.getOutput() <= 0.01F) {
//                lastTarget = null;
//                WorldRenderQueue.resetCircleSmoothing();
//                return;
//            }
//        } else {
//            espAnim.start();
//        }
//        // фикс краша NPE
//        if (lastTarget == null) {
//            return;
//        }
//        float alpha = (float) espAnim.getOutput();
//        if (alpha <= 0.01F) return;
//        float partialTicks = e.getTickDelta();
//        Vec3 camPos = mc.gameRenderer.getMainCamera().position();
//        Vec3 targetPos = lastTarget.getPosition(partialTicks);
//        double renderX = targetPos.x - camPos.x;
//        double renderY = targetPos.y - camPos.y;
//        double renderZ = targetPos.z - camPos.z;
//        float targetHurt = (lastTarget.hurtTime > 0) ? (lastTarget.hurtTime / 10.0F) : 0.0F;
//        hurtProgress = Mth.lerp(partialTicks * 0.5F, hurtProgress, targetHurt);
//        PoseStack stack = e.getStack();
//        MultiBufferSource.BufferSource provider = mc.renderBuffers().bufferSource();
//        int c1 = color1.getColor().getRGB();
//        int c2 = color2.getColor().getRGB();
//        int c3 = color3.getColor().getRGB();
//        if (mode.is("Circle")) {
//            renderCircle(stack, lastTarget, alpha, c1, c2);
//            return;
//        }
//        stack.pushPose();
//        stack.translate(renderX, renderY, renderZ);
//        String currentMode = mode.getCurrentMode();
//        switch (currentMode) {
//            case "Chain" -> renderChain(stack, provider, lastTarget, alpha, c1, c2);
/// /            case "Crystals" -> {
/// /                if (crystalList.isEmpty()) {
/// /                    createCrystals();
/// /                }
/// /
/// /                renderCrystals(stack, provider, alpha, partialTicks, c1);
/// /            }
//            case "Ghost" -> renderGhost(stack, provider, lastTarget, alpha, c1, c2, c3);
//            case "Rhomb" -> renderSimpleTexture(stack, provider, lastTarget, alpha, c1, c2, "textures/effects/target_marker/rhombus_marker.png", true);
//            case "Bo" -> renderSimpleTexture(stack, provider, lastTarget, alpha, c1, c2, "textures/effects/target_marker/bo_marker.png", true);
//            case "Capture" -> renderSimpleTexture(stack, provider, lastTarget, alpha, c1, c2, "textures/effects/target_marker/capture_marker.png", true);
//            case "Jeka" -> renderSimpleTexture(stack, provider, lastTarget, alpha, c1, c2, "textures/effects/target_marker/jeka_marker.png", true);
//            case "Marker" -> renderSimpleTexture(stack, provider, lastTarget, alpha, c1, c2, "textures/effects/target_marker/target_marker.png", true);
//        }
//        provider.endBatch();
//        stack.popPose();
//    }
//
//    private void renderCircle(PoseStack stack, LivingEntity target, float alpha, int c1, int c2) {
//        if (hurtProgress > 0) {
//            c1 = lerpColor(c1, -65536, hurtProgress);
//            c2 = lerpColor(c2, -65536, hurtProgress);
//        }
//        WorldRenderQueue.drawCircle(stack, target, alpha, hurtProgress, c1, c2);
//    }
//
//    private void renderCrystals(PoseStack stack, MultiBufferSource provider, float alpha, float deltaTime, int color) {
//        rotationAngle += crystalRotationSpeed.getValue() * deltaTime * 2.0F;
//        int renderColor = hurtProgress > 0 ? lerpColor(color, -65536, hurtProgress) : color;
//        stack.pushPose();
//        stack.mulPose(Axis.YP.rotationDegrees(rotationAngle));
//        for (Crystal crystal : crystalList) {
//            crystal.render(stack, provider, alpha, renderColor);
//        }
//        stack.popPose();
//    }
//
//    private void createCrystals() {
//        crystalList.clear();
//        crystalList.add(new Crystal(new Vec3(0, 0.85, 0.8), new Vec3(-49, 0, 40)));
//        crystalList.add(new Crystal(new Vec3(0.2, 0.85, -0.675), new Vec3(35, 0, -30)));
//        crystalList.add(new Crystal(new Vec3(0.6, 1.35, 0.6), new Vec3(-30, 0, 35)));
//        crystalList.add(new Crystal(new Vec3(-0.74, 1.05, 0.4), new Vec3(-25, 0, -30)));
//        crystalList.add(new Crystal(new Vec3(0.74, 0.95, -0.4), new Vec3(0, 0, 0)));
//    }
//
//    private void renderChain(PoseStack stack, MultiBufferSource provider, LivingEntity target, float alpha, int baseColor1, int baseColor2) {
//        VertexConsumer consumer = provider.getBuffer(LookStarRenderPipelines.CHAIN_ESP.apply(Identifier.fromNamespaceAndPath("lookstar", "textures/effects/target_marker/chain_ring.png")));
//        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
//        float animValue = (System.currentTimeMillis() % 360000) / 1000.0F * 60.0F + pt;
//        float heightOffset = target.getBbHeight() / 2.0F;
//        float width = target.getBbWidth() * 1.2F;
//        int alphaVal = (int) (alpha * 255);
//        int c1 = withAlpha(baseColor1, alphaVal);
//        int c2 = withAlpha(baseColor2, alphaVal);
//        float rotationValue = ((System.currentTimeMillis() % 720000) / 1000.0F * 40.0F) + pt;
//        float chainHeight = 0.4F;
//        for (int chain = 0; chain < 2; chain++) {
//            stack.pushPose();
//            stack.translate(0, heightOffset, 0);
//            float gradusX = (float) (20 * Math.sin(Math.toRadians(animValue * 0.5F)));
//            stack.mulPose(Axis.ZP.rotationDegrees(chain == 0 ? gradusX : -gradusX));
//            stack.mulPose(Axis.YP.rotationDegrees(rotationValue * (chain == 0 ? 1 : -1)));
//            Matrix4f matrix = stack.last().pose();
//            int segments = 40;
//            for (int i = 0; i < segments; i++) {
//                float angle = (float) i / segments * 360.0F;
//                float nextAngle = (float) (i + 1) / segments * 360.0F;
//                float x = (float) Math.sin(Math.toRadians(angle)) * width;
//                float z = (float) Math.cos(Math.toRadians(angle)) * width;
//                float nx = (float) Math.sin(Math.toRadians(nextAngle)) * width;
//                float nz = (float) Math.cos(Math.toRadians(nextAngle)) * width;
//                consumer.addVertex(matrix, x, -chainHeight, z).setUv((float) i / segments * 5, 1).setColor(c1);
//                consumer.addVertex(matrix, nx, -chainHeight, nz).setUv((float) (i + 1) / segments * 5, 1).setColor(c1);
//                consumer.addVertex(matrix, nx, chainHeight, nz).setUv((float) (i + 1) / segments * 5, 0).setColor(c2);
//                consumer.addVertex(matrix, x, chainHeight, z).setUv((float) i / segments * 5, 0).setColor(c2);
//            }
//            stack.popPose();
//        }
//    }
//
//    private void renderSimpleTexture(PoseStack stack, MultiBufferSource provider, LivingEntity target, float alpha, int baseColor1, int baseColor2, String texturePath, boolean animated) {
//        if (mc.player == null) return;
//        if (!canSeeThroughGlass(target)) return;
//
//        Identifier texture = Identifier.fromNamespaceAndPath("lookstar", texturePath);
//        RenderType type = LookStarRenderPipelines.ROMB_ESP_ALWAYS.apply(texture);
//        VertexConsumer consumer = provider.getBuffer(type);
//        stack.pushPose();
//        stack.translate(0, target.getBbHeight() / 2.0F, 0);
//        stack.mulPose(mc.gameRenderer.getMainCamera().rotation());
//
//        if (animated) {
//            float timeRotation = (System.currentTimeMillis() % 6283) / 1000.0F;
//            stack.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(timeRotation) * 360));
//        }
//
//        float s = textureScale.getValue();
//        stack.scale(s, s, 1.0F);
//        int c1 = withAlpha(baseColor1, (int) (255 * alpha));
//        int c2 = withAlpha(baseColor2, (int) (255 * alpha));
//        Matrix4f m = stack.last().pose();
//        consumer.addVertex(m, -1, -1, 0).setUv(0, 1).setColor(c2);
//        consumer.addVertex(m, -1, 1, 0).setUv(0, 0).setColor(c1);
//        consumer.addVertex(m, 1, 1, 0).setUv(1, 0).setColor(c2);
//        consumer.addVertex(m, 1, -1, 0).setUv(1, 1).setColor(c1);
//
//        stack.popPose();
//    }
//
//    private boolean canSeeThroughGlass(LivingEntity target) {
//        if (mc.level == null || mc.player == null) return false;
//
//        var result = mc.level.clip(new ClipContext(
//                mc.player.getEyePosition(),
//                target.getEyePosition(),
//                ClipContext.Block.COLLIDER,
//                ClipContext.Fluid.NONE,
//                mc.player
//        ));
//
//        if (result.getType() == HitResult.Type.BLOCK) {
//            var state = mc.level.getBlockState(result.getBlockPos());
//            return state.getBlock() instanceof TransparentBlock;
//        }
//
//        return result.getType() != HitResult.Type.BLOCK;
//    }
//
//    private void renderGhost(PoseStack stack, MultiBufferSource consumers, LivingEntity target, float alpha, int c1, int c2, int c3) {
//        VertexConsumer consumer = consumers.getBuffer(LookStarRenderPipelines.GHOSTS_ESP.apply(Identifier.fromNamespaceAndPath("lookstar", "textures/effects/target_marker/ghost_particle.png")));
//        stack.pushPose();
//        stack.translate(0, target.getBbHeight() * 0.5F, 0);
//        particle(stack, consumer, (sin, cos) -> new Vec3(sin, cos, -cos), alpha, c1, c2);
//        particle(stack, consumer, (sin, cos) -> new Vec3(-sin, sin, -cos), alpha, c2, c3);
//        particle(stack, consumer, (sin, cos) -> new Vec3(-sin, -sin, cos), alpha, c3, c1);
//        stack.popPose();
//    }
//
//    private void particle(PoseStack stack, VertexConsumer consumer, Transformation transformation, float alpha, int colorA, int colorB) {
//        long elapsed = System.currentTimeMillis();
//        for (int i = 0; i < 40 * alpha; i++) {
//            stack.pushPose();
//            double angle = 0.15 * ((elapsed * 0.5) - (i * 11)) / 30.0;
//            Vec3 trans = transformation.make(Math.sin(angle) * 0.7, Math.cos(angle) * 0.7);
//            stack.translate(trans.x, trans.y, trans.z);
//            float yaw = mc.gameRenderer.getMainCamera().yRot();
//            stack.mulPose(mc.gameRenderer.getMainCamera().rotation());
////            stack.mulPose(Axis.ZP.rotationDegrees((elapsed * 0.1f) - (i * 10f)));
//            stack.scale(0.25F, 0.25F, 0.25F);
//            int finalColor = withAlpha(lerpColor(colorA, colorB, i / 40.0F), (int) ((255 - i * 15) * alpha));
//            Matrix4f m = stack.last().pose();
//            consumer.addVertex(m, -1, -1, 0).setUv(0, 0).setColor(finalColor);
//            consumer.addVertex(m, -1, 1, 0).setUv(0, 1).setColor(finalColor);
//            consumer.addVertex(m, 1, 1, 0).setUv(1, 1).setColor(finalColor);
//            consumer.addVertex(m, 1, -1, 0).setUv(1, 0).setColor(finalColor);
//            stack.popPose();
//        }
//    }
//
//    private LivingEntity findNearbyTarget(double range) {
//        if (mc.level == null || mc.player == null) return null;
//        if (lastTarget != null && lastTarget.isAlive() && mc.player.distanceTo(lastTarget) <= range) {
//            return lastTarget;
//        }
//        LivingEntity closest = null;
//        double closestDist = range;
//        for (Entity entity : mc.level.entitiesForRendering()) {
//            if (entity instanceof LivingEntity living && entity != mc.player && living.isAlive()) {
//                double dist = mc.player.distanceTo(living);
//                if (dist <= range && shouldRender(living)) {
//                    if (mc.player.hasLineOfSight(living)) {
//                        if (dist < closestDist) {
//                            closestDist = dist;
//                            closest = living;
//                        }
//                    }
//                }
//            }
//        }
//        return closest;
//    }
//
//    private int lerpColor(int c1, int c2, float t) {
//        int a = (int) Mth.lerp(t, (c1 >> 24) & 255, (c2 >> 24) & 255);
//        int r = (int) Mth.lerp(t, (c1 >> 16) & 255, (c2 >> 16) & 255);
//        int g = (int) Mth.lerp(t, (c1 >> 8) & 255, (c2 >> 8) & 255);
//        int b = (int) Mth.lerp(t, c1 & 255, c2 & 255);
//        return (a << 24) | (r << 16) | (g << 8) | b;
//    }
//
//    private int withAlpha(int color, int alpha) {
//        return (color & 16777215) | (Mth.clamp(alpha, 0, 255) << 24);
//    }
//
//
//    @FunctionalInterface
//    private interface Transformation {
//        Vec3 make(double sin, double cos);
//    }
//
//
//    private class Crystal {
//        private final Vec3 pos;
//        private final Vec3 rotAxis;
//        private final float selfRotationSpeed;
//
//        public Crystal(Vec3 pos, Vec3 rotAxis) {
//            this.pos = pos;
//            this.rotAxis = rotAxis;
//            this.selfRotationSpeed = 0.5F + (float) (Math.random() * 1.5F);
//        }
//
//        public void render(PoseStack stack, MultiBufferSource provider, float alpha, int color) {
//            stack.pushPose();
//            stack.translate(pos.x, pos.y, pos.z);
//            float time = (System.currentTimeMillis() % 31416) / 1000.0F;
//            float pulse = 1.0F + (float) Math.sin(time * 2.0F) * 0.1F;
//            stack.scale(pulse, pulse, pulse);
//            float selfRot = (System.currentTimeMillis() % 36000) / 100.0F * selfRotationSpeed;
//            stack.mulPose(Axis.XP.rotationDegrees((float) rotAxis.x));
//            stack.mulPose(Axis.YP.rotationDegrees((float) rotAxis.y + selfRot));
//            stack.mulPose(Axis.ZP.rotationDegrees((float) rotAxis.z));
//            drawOctahedron(stack, provider.getBuffer(LookStarRenderPipelines.CRYSTAL_FILLED), withAlpha(color, (int) (alpha * 180)));
//            stack.pushPose();
//            stack.scale(1.2F, 1.2F, 1.2F);
//            drawOctahedron(stack, provider.getBuffer(LookStarRenderPipelines.CRYSTAL_GLOW), withAlpha(color, (int) (alpha * 50)));
//            stack.popPose();
//            stack.popPose();
//        }
//
//        private void drawOctahedron(PoseStack stack, VertexConsumer consumer, int color) {
//            Matrix4f m = stack.last().pose();
//            float s = 0.06F;
//            float h = 0.12F;
//            Vector3f top = new Vector3f(0, h, 0);
//            Vector3f bottom = new Vector3f(0, -h, 0);
//            Vector3f v1 = new Vector3f(s, 0, s);
//            Vector3f v2 = new Vector3f(-s, 0, s);
//            Vector3f v3 = new Vector3f(-s, 0, -s);
//            Vector3f v4 = new Vector3f(s, 0, -s);
//            face(m, consumer, top, v1, v2, color);
//            face(m, consumer, top, v2, v3, color);
//            face(m, consumer, top, v3, v4, color);
//            face(m, consumer, top, v4, v1, color);
//            face(m, consumer, bottom, v2, v1, color);
//            face(m, consumer, bottom, v3, v2, color);
//            face(m, consumer, bottom, v4, v3, color);
//            face(m, consumer, bottom, v1, v4, color);
//        }
//
//        private void face(Matrix4f m, VertexConsumer c, Vector3f v1, Vector3f v2, Vector3f v3, int color) {
//            c.addVertex(m, v1.x, v1.y, v1.z).setColor(color);
//            c.addVertex(m, v2.x, v2.y, v2.z).setColor(color);
//            c.addVertex(m, v3.x, v3.y, v3.z).setColor(color);
//            c.addVertex(m, v3.x, v3.y, v3.z).setColor(color);
//        }
//    }
//
//    public static TargetESPModule getInstance() {
//        return TargetESPModule.instance;
//    }
//}
