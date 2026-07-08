package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.PlayerAttackEvent;
import dev.lookstar.client.event.payload.sounds.SoundPlayEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

@SuppressWarnings("unused")
@ModuleMetadata(name = "HitSound", description = "Проигрывает выбранный звук при ударе", category = ModuleCategory.PVP)
public class HitSoundModule extends ClientModule {

    private final ModeSetting sound = new ModeSetting("Звук", "None", "Crits", "Crunch", "Bell", "Bubble", "Pop", "Bonk", "Crits2", "Uwu", "Moan","VineBoom","Huh","Bwomp","Belt","Gazonk");
    private final NumberSetting volume = new NumberSetting("Громкость", 1.0, 100.0, 100.0);
    private final NumberSetting pitch = new NumberSetting("Питч (Тон)", 0.5, 1.0, 2.0);
    private final BooleanSetting critOnly = new BooleanSetting("Только криты", false);
    private final BooleanSetting cancelVanilla = new BooleanSetting("Выкл звук ванилы", true);

    private final Map<String, String> labelToFile = new HashMap<>();
    private final Random random = new Random();

    public HitSoundModule() {
        labelToFile.put("Crits", "hit3");
        labelToFile.put("Crunch", "hit2");
        labelToFile.put("Bell", "bell");
        labelToFile.put("Bubble", "bubble");
        labelToFile.put("Pop", "pop");
        labelToFile.put("Bonk", "bonk");
        labelToFile.put("Crits2", "hit1");
        labelToFile.put("VineBoom", "vineboom");
        labelToFile.put("Huh", "huh");
        labelToFile.put("Bwomp", "bwomp");
        labelToFile.put("Belt", "belt");
        labelToFile.put("Gazonk", "gazonk");

        addSettings(sound, volume, pitch, critOnly, cancelVanilla);
    }

    @SubscribeEvent
    public void onAttack(PlayerAttackEvent event) {
        if (event.getStage() != PlayerAttackEvent.Stage.PRE) return;
        if (mc.player == null || mc.level == null || event.getTarget() == null) return;

        if (event.getTarget() instanceof LivingEntity) {
            String selected = sound.getCurrentMode();
            if (selected.equalsIgnoreCase("None")) return;

            if (critOnly.isEnabled() && !isCritical(mc.player)) return;

            String fileName;
            if (selected.equalsIgnoreCase("Moan")) {
                fileName = "moan" + (random.nextInt(4) + 1);
            } else {
                fileName = labelToFile.getOrDefault(selected, selected.toLowerCase());
            }

            Identifier location = Identifier.fromNamespaceAndPath("lookstar", "hit_sounds/" + fileName);
            SoundEvent soundEvent = SoundEvent.createVariableRangeEvent(location);

            float minecraftVolume = (float) (volume.getValue() / 100.0);

            mc.level.playSound(
                    mc.player,
                    mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    soundEvent,
                    SoundSource.PLAYERS,
                    minecraftVolume,
                    pitch.getValue()
            );
        }
    }

    @SubscribeEvent
    public void onSoundPlay(SoundPlayEvent event) {
        if (!cancelVanilla.isEnabled()) return;
        if (mc.player == null) return;

        String path = event.getSound().getIdentifier().getPath();

        if (path.contains("entity.player.attack")) {
            double distanceSq = mc.player.distanceToSqr(
                    event.getSound().getX(),
                    event.getSound().getY(),
                    event.getSound().getZ()
            );

            if (distanceSq < 1.0) {
                if (critOnly.isEnabled()) {
                    if (path.contains("crit")) {
                        event.cancel();
                    }
                } else {
                    event.cancel();
                }
            }
        }
    }

    private boolean isCritical(Player p) {
        return p.fallDistance > 0.0F && !p.onGround() && !p.onClimbable() && !p.isInWater()
                && !p.hasEffect(MobEffects.BLINDNESS) && !p.isPassenger();
    }
}