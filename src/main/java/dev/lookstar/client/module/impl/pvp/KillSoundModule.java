package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.event.payload.player.PlayerAttackEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.UUID;

@ModuleMetadata(name = "KillSound", description = "Проигрывает звук при убийстве сущности", category = ModuleCategory.PVP)
public class KillSoundModule extends ClientModule {

    public final ModeSetting targetMode = new ModeSetting("Цель", "Игроки", "Игроки", "Мобы", "Все");
    public final NumberSetting volume = new NumberSetting("Громкость", 0.0, 50.0, 200.0);
    public final NumberSetting pitch = new NumberSetting("Тон", 0.1, 1.0, 2.0);
    public final ModeSetting soundSelect = new ModeSetting("Звук", "spiritvvm", "spiritvvm", "fears", "awp");

    private final Set<UUID> lastAttackedEntities = new HashSet<>();

    public KillSoundModule() {
        addSettings(targetMode, volume, pitch, soundSelect);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        lastAttackedEntities.clear();
    }

    @Override
    public void onDisable() {
        lastAttackedEntities.clear();
        super.onDisable();
    }

    @SubscribeEvent
    public void onAttack(PlayerAttackEvent event) {
        if (event.getStage() != PlayerAttackEvent.Stage.POST) return;
        if (mc.player == null || mc.level == null) return;

        if (event.getTarget() instanceof LivingEntity target) {
            lastAttackedEntities.add(target.getUUID());
        }
    }

    @SubscribeEvent
    public void onTick(LocalPlayerTickEvent event) {
        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;
        if (mc.player == null || mc.level == null || lastAttackedEntities.isEmpty()) return;

        Iterator<UUID> iterator = lastAttackedEntities.iterator();
        while (iterator.hasNext()) {
            UUID uuid = iterator.next();
            Entity entity = mc.level.getPlayerByUUID(uuid);

            if (entity == null) {
                for (Entity e : mc.level.entitiesForRendering()) {
                    if (e.getUUID().equals(uuid)) {
                        entity = e;
                        break;
                    }
                }
            }

            if (entity instanceof LivingEntity livingEntity) {
                if (livingEntity.isDeadOrDying() || livingEntity.getHealth() <= 0f) {
                    processDeath(livingEntity);
                    iterator.remove();
                }
            }
        }
    }

    private void processDeath(LivingEntity entity) {
        boolean isPlayer = entity instanceof Player;
        boolean isMob = !isPlayer;
        String mode = targetMode.getCurrentMode();

        if (mode.equals("Игроки") && !isPlayer) return;
        if (mode.equals("Мобы") && !isMob) return;

        playKillSound();
    }

    private void playKillSound() {
        if (mc.player == null || mc.level == null) return;

        try {
            String path = "death_player.kill";
            if (soundSelect.getCurrentMode().equals("spiritvvm")) {
                path = "death_player.kill";
            } else if (soundSelect.getCurrentMode().equals("fears")) {
                path = "death_player.fears";
            } else if (soundSelect.getCurrentMode().equals("awp")) {
                path = "death_player.awp";
            }

            Identifier soundId = Identifier.fromNamespaceAndPath("lookstar", path);
            SoundEvent soundEvent = SoundEvent.createVariableRangeEvent(soundId);

            float volumeVal = (float) (volume.getValue() / 100.0);
            float pitchVal = pitch.getValue();

            SoundManager soundManager = mc.getSoundManager();

            SimpleSoundInstance sound = SimpleSoundInstance.forLocalAmbience(soundEvent, pitchVal, volumeVal);

            soundManager.play(sound);

        } catch (Exception e) {
            LookStarClient.LOGGER.warn("Ошибка воспроизведения звука убийства: {}", e.getMessage());
        }
    }
}