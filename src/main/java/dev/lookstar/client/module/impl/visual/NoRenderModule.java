package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.game.RainLevelEvent;
import dev.lookstar.client.event.payload.network.ConnectionPacketEvent;
import dev.lookstar.client.event.payload.render.BossBarEvent;
import dev.lookstar.client.event.payload.render.EntityGlowEvent;
import dev.lookstar.client.event.payload.render.HurtCameraEvent;
import dev.lookstar.client.event.payload.render.ParticleAddEvent;
import dev.lookstar.client.event.payload.render.ScreenOverlayEvent;
import dev.lookstar.client.hud.notifications.NotificationType;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;

import java.util.ArrayList;
import java.util.List;

@ModuleMetadata(name = "NoRender", description = "Убирает различные визуальные элементы", category = ModuleCategory.VISUAL)
public class NoRenderModule extends ClientModule {

    public final BooleanSetting fireOverlay = new BooleanSetting("Огонь", false);
    public final BooleanSetting waterOverlay = new BooleanSetting("Вода", false);
    public final BooleanSetting vignette = new BooleanSetting("Виньетка", true);
    public final BooleanSetting portal = new BooleanSetting("Портал", true);
    public final BooleanSetting hurtCam = new BooleanSetting("Эффект удара", true);
    public final BooleanSetting nausea = new BooleanSetting("Тошнота", false);
    public final BooleanSetting fog = new BooleanSetting("Туман", false);
    public final BooleanSetting items = new BooleanSetting("Предметы", false);
    public final BooleanSetting xp = new BooleanSetting("Опыт", false);
    public final BooleanSetting arrows = new BooleanSetting("Стрелы", false);
    public final BooleanSetting eggs = new BooleanSetting("Яйца", false);
    public final BooleanSetting potions = new BooleanSetting("Зелья", false);
    public final BooleanSetting explosions = new BooleanSetting("Взрывы", false);
    public final BooleanSetting armorStands = new BooleanSetting("Стойки для брони", false);
    public final BooleanSetting weather = new BooleanSetting("Погода", false);
    public final BooleanSetting fireEntity = new BooleanSetting("Огонь на сущностях", true);
    public final BooleanSetting breakParticles = new BooleanSetting("Частицы разрушения", true);
    public final BooleanSetting antiTitle = new BooleanSetting("Анти-тайтл", false);
    public final BooleanSetting bossbar = new BooleanSetting("Боссбар", false);
    public final BooleanSetting signText = new BooleanSetting("Текст на табличках", false);
    public final BooleanSetting noWeather = new BooleanSetting("Без погоды", false);
    public final BooleanSetting auto = new BooleanSetting("Автоочистка", false);
    public final BooleanSetting spawnerEntity = new BooleanSetting("Сущности спавнера", false);
    public final BooleanSetting hotbarItemName = new BooleanSetting("Название предмета в хотбаре", false);
    public final BooleanSetting playerGlow = new BooleanSetting("Свечение игроков", false);

    private int potionCounter, xpCounter, arrowCounter, itemsCounter;

    public NoRenderModule() {
        addSettings(fireOverlay, waterOverlay, vignette, portal, hurtCam, nausea, fog, items, xp, arrows, eggs, potions, explosions, armorStands, weather, fireEntity, breakParticles, antiTitle, bossbar, signText, noWeather, auto, spawnerEntity, hotbarItemName, playerGlow);
    }

    @SubscribeEvent
    public void onScreenOverlay(ScreenOverlayEvent event) {
        if (!isState()) return;
        if (fireOverlay.isEnabled() || waterOverlay.isEnabled()) {
            event.cancel();
        }
    }

    @SubscribeEvent
    public void onHurtCamera(HurtCameraEvent event) {
        if (!isState()) return;
        if (hurtCam.isEnabled()) {
            event.cancel();
        }
    }

    @SubscribeEvent
    public void onBossBar(BossBarEvent event) {
        if (!isState()) return;
        if (bossbar.isEnabled()) {
            event.cancel();
        }
    }

    @SubscribeEvent
    public void onParticleAdd(ParticleAddEvent event) {
        if (!isState()) return;
        if (breakParticles.isEnabled() && event.isType("BlockDustParticle")) {
            event.cancel();
        }
        if (explosions.isEnabled() && event.isType("Explosion")) {
            event.cancel();
        }
    }

    @SubscribeEvent
    public void onPacketReceive(ConnectionPacketEvent event) {
        if (!isState()) return;
        if (event.getType() != ConnectionPacketEvent.Type.RECEIVE) return;

        String packetName = event.getPacket().getClass().getName();
        if (packetName.contains("Title") && antiTitle.isEnabled()) {
            event.cancel();
        }
    }

    @SubscribeEvent
    public void onRainLevel(RainLevelEvent event) {
        if (!isState()) return;
        if (noWeather.isEnabled()) {
            event.setRainLevel(0);
        }
    }

    @SubscribeEvent
    public void onEntityGlow(EntityGlowEvent event) {
        if (!isState()) return;
        if (playerGlow.isEnabled()) {
            event.cancel();
        }
    }

    @SubscribeEvent
    public void onClientTick(ClientTickEvent event) {
        if (mc.level == null || mc.player == null) return;

        List<Integer> toRemove = new ArrayList<>();

        for (Entity entity : mc.level.entitiesForRendering()) {
            String entityClass = entity.getClass().getName();

            if (entityClass.contains("ThrownPotion") || entityClass.contains("PotionEntity")) {
                potionCounter++;
                if (potions.isEnabled()) toRemove.add(entity.getId());
                continue;
            }
            if (entityClass.contains("ThrownExperienceBottle") || entityClass.contains("ExperienceBottle")) {
                xpCounter++;
                if (xp.isEnabled()) toRemove.add(entity.getId());
                continue;
            }
            if (entityClass.contains("Arrow")) {
                arrowCounter++;
                if (arrows.isEnabled()) toRemove.add(entity.getId());
                continue;
            }
            if (entityClass.contains("ThrownEgg") || entityClass.contains("EggProjectile")) {
                if (eggs.isEnabled()) toRemove.add(entity.getId());
                continue;
            }
            if (entity instanceof ItemEntity) {
                itemsCounter++;
                if (items.isEnabled()) toRemove.add(entity.getId());
                continue;
            }
            if (entity instanceof ArmorStand) {
                if (armorStands.isEnabled()) toRemove.add(entity.getId());
            }
        }

        if (auto.isEnabled()) {
            boolean needsCleanup = arrowCounter > 64 || itemsCounter > 16 || xpCounter > 16 || potionCounter > 8;

            if (needsCleanup) {
                if (arrowCounter > 64) {
                    LookStarClient.getInstance().getNotificationManager().post("NoRender", "Arrows limit reached! Removing...", NotificationType.INFO);
                }
                if (itemsCounter > 16) {
                    LookStarClient.getInstance().getNotificationManager().post("NoRender", "Items limit reached! Removing...", NotificationType.INFO);
                }
                if (xpCounter > 16) {
                    LookStarClient.getInstance().getNotificationManager().post("NoRender", "XP orbs limit reached! Removing...", NotificationType.INFO);
                }
                if (potionCounter > 8) {
                    LookStarClient.getInstance().getNotificationManager().post("NoRender", "Potions limit reached! Removing...", NotificationType.INFO);
                }

                for (Entity entity : mc.level.entitiesForRendering()) {
                    String cls = entity.getClass().getName();
                    if (cls.contains("Arrow") && arrowCounter > 64) toRemove.add(entity.getId());
                    else if (entity instanceof ItemEntity && itemsCounter > 16) toRemove.add(entity.getId());
                    else if ((cls.contains("ThrownExperienceBottle") || cls.contains("ExperienceBottle")) && xpCounter > 16) toRemove.add(entity.getId());
                    else if ((cls.contains("ThrownPotion") || cls.contains("PotionEntity")) && potionCounter > 8) toRemove.add(entity.getId());
                }
            }
        }

        ClientLevel level = mc.level;
        if (level == null) return;

        toRemove.forEach(id -> {
            Entity entity = level.getEntity(id);
            if (entity != null) entity.remove(Entity.RemovalReason.KILLED);
        });

        arrowCounter = 0;
        itemsCounter = 0;
        potionCounter = 0;
        xpCounter = 0;
    }
}
