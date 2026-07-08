package dev.lookstar.client.module.impl.visual.particles;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import java.util.ArrayList;
import java.util.List;

public class ParticleManager {

    private final List<Particle3D> particlesList = new ArrayList<>();

    public void addParticle(Particle3D particle) {
        particlesList.add(particle);
    }

    public void clear() {
        particlesList.clear();
    }

    public void tickUpdate() {
        particlesList.removeIf(p -> {
            p.update();
            return p.isDead();
        });
    }

    public boolean isEmpty() {
        return particlesList.isEmpty();
    }

    public void renderAll(PoseStack stack, MultiBufferSource.BufferSource immediate, float radius, float partialTicks) {
        if (particlesList.isEmpty()) return;

        for (Particle3D p : particlesList) {
            p.render(stack, immediate, radius, partialTicks);
        }

        immediate.endBatch();
    }
}