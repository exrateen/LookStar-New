package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.particle.Particle;

public class ParticleAddEvent extends LookStarEvent {
    private final Particle particle;
    private final String particleClass;

    public ParticleAddEvent(Particle particle) {
        this.particle = particle;
        this.particleClass = particle.getClass().getName();
    }

    public Particle getParticle() {
        return particle;
    }

    public String getParticleClass() {
        return particleClass;
    }

    public boolean isType(String className) {
        return particleClass.contains(className);
    }
}
