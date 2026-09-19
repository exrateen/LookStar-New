package dev.lookstar.client.module.impl.visual.particles;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class ParticleManager {

    private static final Minecraft mc = Minecraft.getInstance();

    private final List<Particle3D> particlesList = new ArrayList<>();

    public void addParticle(Particle3D particle) {
        particlesList.add(particle);
    }

    public void clear() {
        particlesList.clear();
    }

    public void tickUpdate() {
        long now = System.currentTimeMillis();
        particlesList.removeIf(p -> {
            p.update(now);
            return p.isDead();
        });
    }

    public boolean isEmpty() {
        return particlesList.isEmpty();
    }

    public void renderAll(PoseStack stack, MultiBufferSource.BufferSource immediate, float radius, float partialTicks) {
        if (particlesList.isEmpty()) return;

        Vec3 cameraPos = mc.gameRenderer.getMainCamera().position();
        float cameraYaw = mc.gameRenderer.getMainCamera().yRot();
        float cameraPitch = mc.gameRenderer.getMainCamera().xRot();
        float rotationAnim = (float) (System.currentTimeMillis() % 9000L) / 9000.0F * 360.0F;

        for (Particle3D p : particlesList) {
            p.render(stack, immediate, radius, partialTicks, cameraPos, cameraYaw, cameraPitch, rotationAnim);
        }

        immediate.endBatch();
    }
}