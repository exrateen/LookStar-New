package dev.lookstar.client.module.impl.visual.particles;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

public class ParticleSpawner {

    private final ParticleSettings settings;
    private final ParticleManager manager;
    private float walkParticleAccumulator = 0;
    private boolean wasOnGround = false;

    public ParticleSpawner(ParticleSettings settings, ParticleManager manager) {
        this.settings = settings;
        this.manager = manager;
    }

    public void handleWalk(LocalPlayer player, float amountPerSecond) {
        Vec3 movement = player.getDeltaMovement();
        if (movement.horizontalDistanceSqr() < 0.001 || player.isShiftKeyDown()) {
            walkParticleAccumulator = 0;
            return;
        }

        walkParticleAccumulator += (amountPerSecond / 20f);
        int toSpawn = (int) walkParticleAccumulator;
        walkParticleAccumulator -= toSpawn;

        float speedMult = settings.speed().getValue();
        float spreadVal = settings.spread().getValue() * 0.05f;

        for (int i = 0; i < toSpawn; i++) {
            Vec3 pos = player.position().add((Math.random() - 0.5) * 0.4, Math.random() * 1.5, (Math.random() - 0.5) * 0.4);
            Vec3 vel = new Vec3((Math.random() - 0.5) * spreadVal * speedMult, 0.05, (Math.random() - 0.5) * spreadVal * speedMult);
            spawnParticle(pos, vel, settings.size().getValue() * 0.6f, settings.lifeTime().getValue() * 0.5f);
        }
    }

    public void handleJump(LocalPlayer player, int count) {
        boolean onGround = player.onGround();

        if (wasOnGround && !onGround && player.getDeltaMovement().y > 0) {
            float spreadVal = settings.spread().getValue() * 0.2f;
            float speedMult = settings.speed().getValue();

            for (int i = 0; i < count; i++) {
                double x = player.getX() + (Math.random() - 0.5) * player.getBbWidth();
                double y = player.getY() + (Math.random() * 0.2);
                double z = player.getZ() + (Math.random() - 0.5) * player.getBbWidth();

                Vec3 pos = new Vec3(x, y, z);

                Vec3 vel = new Vec3(
                        (Math.random() - 0.5) * spreadVal * speedMult,
                        (Math.random() * 0.15) * speedMult,
                        (Math.random() - 0.5) * spreadVal * speedMult
                );

                spawnParticle(pos, vel, settings.size().getValue() * 0.8f, settings.lifeTime().getValue() * 0.7f);
            }
        }

        wasOnGround = onGround;
    }

    public void handleProjectiles(ClientLevel level, LocalPlayer player) {
        for (Entity entity : level.entitiesForRendering()) {

            if (entity instanceof Projectile projectile && projectile.getDeltaMovement().lengthSqr() > 0.01) {

                if (projectile.getOwner() == player) {
                    int particlesPerTick = 3;

                    for (int i = 0; i < particlesPerTick; i++) {
                        Vec3 pos = projectile.position().add(
                                (Math.random() - 0.5) * 0.4,
                                (Math.random() - 0.5) * 0.4,
                                (Math.random() - 0.5) * 0.4
                        );

                        Vec3 vel = new Vec3(
                                (Math.random() - 0.5) * 0.1,
                                (Math.random() - 0.5) * 0.1,
                                (Math.random() - 0.5) * 0.1
                        );

                        spawnParticle(pos, vel, settings.size().getValue() * 0.5f, settings.lifeTime().getValue() * 0.4f);
                    }
                }
            }
        }
    }

    public void handleAttack(Entity target, int count) {
        float spreadVal = settings.spread().getValue() * 0.15f;
        float speedMult = settings.speed().getValue();

        for (int i = 0; i < count; i++) {
            Vec3 pos = new Vec3(target.getX(), target.getY() + (Math.random() * target.getBbHeight()), target.getZ());
            Vec3 vel = new Vec3((Math.random() - 0.5) * spreadVal * speedMult, (Math.random() - 0.5) * spreadVal * speedMult, (Math.random() - 0.5) * spreadVal * speedMult);
            spawnParticle(pos, vel, settings.size().getValue(), settings.lifeTime().getValue());
        }
    }

    public void handleTrails(LocalPlayer player, Minecraft mc, int count, boolean onlyF5) {
        if (onlyF5 && mc.options.getCameraType().isFirstPerson()) return;
        if (player.getDeltaMovement().horizontalDistanceSqr() < 0.001) return;

        Vec3 view = player.getViewVector(1.0F);
        float height = player.getBbHeight();

        for (int i = 0; i < count; i++) {
            double randomY = Math.random() * height;
            double randomX = (Math.random() - 0.5) * 0.5;
            double randomZ = (Math.random() - 0.5) * 0.5;

            Vec3 spawnPos = player.position().add(randomX, randomY, randomZ).subtract(view.scale(0.3));

            Vec3 vel = new Vec3(
                    (Math.random() - 0.5) * 0.05,
                    (Math.random() - 0.5) * 0.05,
                    (Math.random() - 0.5) * 0.05
            );

            spawnParticle(spawnPos, vel, settings.size().getValue() * 0.5f, settings.lifeTime().getValue() * 0.4f);
        }
    }

    private void spawnParticle(Vec3 pos, Vec3 vel, float size, float life) {
        int particleColor = ParticleFactory.getParticleColor(settings.randomColor().isEnabled(), settings.color().getColor().getRGB());
        Particle3D p = new Particle3D(pos, vel, particleColor, size, life);

        p.setMode(ParticleFactory.getParticleMode(settings.particleTypes()));
        p.setPhysicsEnabled(settings.physics().isEnabled());

        Particle3D.GlowMode gMode = switch (settings.glowMode().getCurrentMode()) {
            case "Bloom" -> Particle3D.GlowMode.BLOOM;
            case "Bloom Sample" -> Particle3D.GlowMode.BLOOM_SAMPLE;
            default -> Particle3D.GlowMode.BOTH;
        };
        p.setGlowMode(gMode);
        p.setGlowIntensity(settings.glowIntensity().getValue());

        manager.addParticle(p);
    }
}
