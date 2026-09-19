package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.world.WorldRenderQueue;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.awt.*;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@ModuleMetadata(name = "KillEffect", description = "Эффект при убийстве сущности", category = ModuleCategory.VISUAL)
public class KillEffectModule extends ClientModule {

    public final ModeSetting mode = new ModeSetting("Режим", "Православный", "Православный", "Падающая лава", "Молния");
    public final NumberSetting speed = new NumberSetting("Скорость Y", 0, 0, 10);
    public final NumberSetting volume = new NumberSetting("Громкость", 0, 100, 100);
    public final BooleanSetting playSound = new BooleanSetting("Играть звук", true);
    public final ColorSetting color = new ColorSetting("Цвет", new Color(255, 255, 0, 150));
    public final BooleanSetting mobs = new BooleanSetting("Мобы", false);

    private final Map<Vec3, Long> renderPositions = new ConcurrentHashMap<>();
    private final Map<Vec3, Long> lightingPositions = new ConcurrentHashMap<>();
    private final Map<Integer, Long> triggeredEntities = new ConcurrentHashMap<>();

    public KillEffectModule() {
        addSettings(mode, speed, volume, playSound, color, mobs);
    }

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent e) {
        if (e.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) return;
        if (mc.level == null) return;

        switch (mode.getCurrentMode()) {
            case "Православный" -> renderPositions.forEach((pos, time) -> {
                if (System.currentTimeMillis() - time > 3000) {
                    renderPositions.remove(pos);
                } else {
                    double s = calculateSpeed();
                    int col = color.getColor().getRGB();
                    WorldRenderQueue.drawLine(pos.add(0, s, 0), pos.add(0, 3 + s, 0), col, 1.0F, true);
                    WorldRenderQueue.drawLine(pos.add(1, 2.3 + s, 0), pos.add(-1, 2.3 + s, 0), col, 1.0F, true);
                    WorldRenderQueue.drawLine(pos.add(0.5, 1.2 + s, 0), pos.add(-0.5, 0.8 + s, 0), col, 1.0F, true);
                }
            });
            case "Падающая лава" -> renderPositions.forEach((pos, time) -> {
                for (int i = 0; i < 20; i++) {
                    for (int j = 0; j < 10; j++) {
                        for (int k = 0; k < 10; k++) {
                            mc.level.addParticle(ParticleTypes.FALLING_LAVA, pos.x + j * 0.1, pos.y + i * 0.1, pos.z + k * 0.1, 0, 0, 0);
                        }
                    }
                }
                renderPositions.remove(pos);
            });
            case "Молния" -> renderPositions.forEach((pos, time) -> {
                LightningBolt lightningBolt = new LightningBolt(EntityType.LIGHTNING_BOLT, mc.level);
                lightningBolt.setPos(pos.x, pos.y, pos.z);
                mc.level.addEntity(lightningBolt);
                renderPositions.remove(pos);
                lightingPositions.put(pos, System.currentTimeMillis());
            });
        }
    }

    @SubscribeEvent
    public void onUpdate(ClientTickEvent e) {
        if (mc.level == null) return;

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof Player) && !mobs.isEnabled()) continue;
            if (!(entity instanceof LivingEntity liv)) continue;

            if (entity == mc.player) continue;
            if (entity.isAlive() || liv.getHealth() != 0) continue;

            if (triggeredEntities.containsKey(entity.getId())) continue;
            triggeredEntities.put(entity.getId(), System.currentTimeMillis());

            Vec3 deathPos = entity.position();

            boolean alreadyExists = false;
            for (Vec3 pos : renderPositions.keySet()) {
                if (pos.distanceToSqr(deathPos) < 1.0) {
                    alreadyExists = true;
                    break;
                }
            }
            if (alreadyExists) continue;

            for (Vec3 pos : lightingPositions.keySet()) {
                if (pos.distanceToSqr(deathPos) < 1.0) {
                    alreadyExists = true;
                    break;
                }
            }
            if (alreadyExists) continue;

            if (playSound.isEnabled() && mode.getCurrentMode().equals("Православный"))
                playOrthodoxSound(entity);

            renderPositions.put(deathPos, System.currentTimeMillis());
        }

        if (!lightingPositions.isEmpty()) {
            lightingPositions.forEach((pos, time) -> {
                if (System.currentTimeMillis() - time > 5000) {
                    lightingPositions.remove(pos);
                }
            });
        }

        triggeredEntities.entrySet().removeIf(entry -> System.currentTimeMillis() - entry.getValue() > 5000);
    }

    private void playOrthodoxSound(Entity entity) {
        try {
            Identifier soundId = Identifier.fromNamespaceAndPath("lookstar", "orthodox");
            SoundEvent soundEvent = SoundEvent.createVariableRangeEvent(soundId);
            float vol = volume.getValue() / 100f;
            SoundManager soundManager = mc.getSoundManager();
            SimpleSoundInstance sound = SimpleSoundInstance.forLocalAmbience(soundEvent, 1.0f, vol);
            soundManager.play(sound);
        } catch (Exception ignored) {
        }
    }

    private double calculateSpeed() {
        return (double) speed.getValue() / 100;
    }
}
