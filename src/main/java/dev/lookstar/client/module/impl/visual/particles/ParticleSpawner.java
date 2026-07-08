package dev.lookstar.client.module.impl.visual.particles;

import dev.lookstar.client.module.impl.visual.ParticlesModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

public class ParticleSpawner {

    private final ParticlesModule module;
    private final ParticleManager manager;
    private float walkParticleAccumulator = 0;
    private boolean wasOnGround = false;

    public ParticleSpawner(ParticlesModule module, ParticleManager manager) {
        this.module = module;
        this.manager = manager;
    }

    public void handleWalk(LocalPlayer player) {
        Vec3 movement = player.getDeltaMovement();
        if (movement.horizontalDistanceSqr() < 0.001 || player.isShiftKeyDown()) {
            walkParticleAccumulator = 0;
            return;
        }

        walkParticleAccumulator += (module.walkAmount.getValue() / 20f);
        int toSpawn = (int) walkParticleAccumulator;
        walkParticleAccumulator -= toSpawn;

        float speedMult = module.speed.getValue();
        float spreadVal = module.spread.getValue() * 0.05f;

        for (int i = 0; i < toSpawn; i++) {
            Vec3 pos = player.position().add((Math.random() - 0.5) * 0.4, Math.random() * 1.5, (Math.random() - 0.5) * 0.4);
            Vec3 vel = new Vec3((Math.random() - 0.5) * spreadVal * speedMult, 0.05, (Math.random() - 0.5) * spreadVal * speedMult);
            spawnParticle(pos, vel, module.size.getValue() * 0.6f, module.lifeTime.getValue() * 0.5f);
        }
    }

    public void handleJump(LocalPlayer player) {
        boolean onGround = player.onGround();

        // Если в прошлом тике был на земле, сейчас нет, и скорость направлена вверх -> это прыжок
        if (wasOnGround && !onGround && player.getDeltaMovement().y > 0) {
            int count = (int) module.jumpAmount.getValue();
            float spreadVal = module.spread.getValue() * 0.2f;
            float speedMult = module.speed.getValue();

            for (int i = 0; i < count; i++) {
                // Спавним на уровне ног, немного рандомизируя X и Z в пределах хитбокса
                double x = player.getX() + (Math.random() - 0.5) * player.getBbWidth();
                double y = player.getY() + (Math.random() * 0.2); // Чуть выше уровня блоков
                double z = player.getZ() + (Math.random() - 0.5) * player.getBbWidth();

                Vec3 pos = new Vec3(x, y, z);

                // Вектор скорости направлен в стороны (разлет кругом) и немного вверх
                Vec3 vel = new Vec3(
                        (Math.random() - 0.5) * spreadVal * speedMult,
                        (Math.random() * 0.15) * speedMult, // Небольшой подброс вверх
                        (Math.random() - 0.5) * spreadVal * speedMult
                );

                // Спавним частицы чуть больше и дольше живущие для эффекта
                spawnParticle(pos, vel, module.size.getValue() * 0.8f, module.lifeTime.getValue() * 0.7f);
            }
        }

        // Обновляем состояние для следующего тика
        wasOnGround = onGround;
    }

    public void handleProjectiles(ClientLevel level, LocalPlayer player) {
        for (Entity entity : level.entitiesForRendering()) {

            // Используем pattern matching (instanceof Projectile projectile), чтобы сразу получить нужный тип
            if (entity instanceof Projectile projectile && projectile.getDeltaMovement().lengthSqr() > 0.01) {

                // Самая важная строка: проверяем, что владелец снаряда — это ты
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

                        spawnParticle(pos, vel, module.size.getValue() * 0.5f, module.lifeTime.getValue() * 0.4f);
                    }
                }
            }
        }
    }
//    public void handleProjectiles(ClientLevel level) {
//        for (Entity entity : level.entitiesForRendering()) {
//            if (entity instanceof Projectile && entity.getDeltaMovement().lengthSqr() > 0.01) {
//                int particlesPerTick = 3;
//
//                for (int i = 0; i < particlesPerTick; i++) {
//                    Vec3 pos = entity.position().add(
//                            (Math.random() - 0.5) * 0.4,
//                            (Math.random() - 0.5) * 0.4,
//                            (Math.random() - 0.5) * 0.4
//                    );
//
//                    Vec3 vel = new Vec3(
//                            (Math.random() - 0.5) * 0.1,
//                            (Math.random() - 0.5) * 0.1,
//                            (Math.random() - 0.5) * 0.1
//                    );
//
//                    spawnParticle(pos, vel, module.size.getValue() * 0.5f, module.lifeTime.getValue() * 0.4f);
//                }
//            }
//        }
//    }

    public void handleAttack(Entity target) {
        int count = (int) module.amount.getValue();
        float spreadVal = module.spread.getValue() * 0.15f;
        float speedMult = module.speed.getValue();

        for (int i = 0; i < count; i++) {
            Vec3 pos = new Vec3(target.getX(), target.getY() + (Math.random() * target.getBbHeight()), target.getZ());
            Vec3 vel = new Vec3((Math.random() - 0.5) * spreadVal * speedMult, (Math.random() - 0.5) * spreadVal * speedMult, (Math.random() - 0.5) * spreadVal * speedMult);
            spawnParticle(pos, vel, module.size.getValue(), module.lifeTime.getValue());
        }
    }

    public void handleTrails(LocalPlayer player, Minecraft mc) {
        if (module.onlyF5.isEnabled() && mc.options.getCameraType().isFirstPerson()) return;
        if (player.getDeltaMovement().horizontalDistanceSqr() < 0.001) return;

        Vec3 view = player.getViewVector(1.0F);
        float height = player.getBbHeight();

        for (int i = 0; i < module.trailAmount.getValue(); i++) {
            double randomY = Math.random() * height;
            double randomX = (Math.random() - 0.5) * 0.5;
            double randomZ = (Math.random() - 0.5) * 0.5;

            Vec3 spawnPos = player.position().add(randomX, randomY, randomZ).subtract(view.scale(0.3));

            Vec3 vel = new Vec3(
                    (Math.random() - 0.5) * 0.05,
                    (Math.random() - 0.5) * 0.05,
                    (Math.random() - 0.5) * 0.05
            );

            spawnParticle(spawnPos, vel, module.size.getValue() * 0.5f, module.lifeTime.getValue() * 0.4f);
        }
    }

    private void spawnParticle(Vec3 pos, Vec3 vel, float size, float life) {
        int particleColor = ParticleFactory.getParticleColor(module.randomColor.isEnabled(), module.color.getColor().getRGB());
        Particle3D p = new Particle3D(pos, vel, particleColor, size, life);

        p.setMode(ParticleFactory.getParticleMode(module.particleTypes));
        p.setPhysicsEnabled(module.physics.isEnabled());

        Particle3D.GlowMode gMode = switch (module.glowMode.getCurrentMode()) {
            case "Bloom" -> Particle3D.GlowMode.BLOOM;
            case "Bloom Sample" -> Particle3D.GlowMode.BLOOM_SAMPLE;
            default -> Particle3D.GlowMode.BOTH;
        };
        p.setGlowMode(gMode);
        p.setGlowIntensity(module.glowIntensity.getValue());

        manager.addParticle(p);
    }
}