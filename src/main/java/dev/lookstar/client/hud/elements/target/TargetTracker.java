package dev.lookstar.client.hud.elements.target;

import dev.lookstar.client.util.hp.HealthDisplayParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public class TargetTracker {
    private static final float HEALTH_ANIMATION_SPEED = 0.70f;
    private static final long HURT_FLASH_TIME = 1000L;

    private final Minecraft mc = Minecraft.getInstance();

    private float previousHealth = -1.0f;
    private long lastHurtTime = 0L;
    private LivingEntity lastTarget;
    private long lastTargetTime;

    private float displayedHealth = 0;
    private float maxTargetHealth = 20;

    public LivingEntity update() {
        LivingEntity currentTarget = findTargetFromCrosshair();

        if (currentTarget != null) {
            lastTarget = currentTarget;
            lastTargetTime = System.currentTimeMillis();

            HealthDisplayParser.ParsedHealth parsed = HealthDisplayParser.parse(currentTarget);
            float currentHealth = parsed.health();

            if (previousHealth > 0.0f && currentHealth < previousHealth) {
                lastHurtTime = System.currentTimeMillis();
            }

            previousHealth = currentHealth;
            displayedHealth = animate(displayedHealth, currentHealth);
            maxTargetHealth = parsed.maxHealth();
        } else {
            previousHealth = -1.0f;
        }
        return currentTarget;
    }

    public boolean isTargetGone(double timeoutSeconds) {
        return System.currentTimeMillis() - lastTargetTime > (timeoutSeconds * 1000L);
    }

    public boolean isHurtFlashing() {
        return System.currentTimeMillis() - lastHurtTime < HURT_FLASH_TIME;
    }

    public float getHurtProgress() {
        return 1.0f - (System.currentTimeMillis() - lastHurtTime) / (float) HURT_FLASH_TIME;
    }

    public LivingEntity getLastTarget() {
        return lastTarget;
    }

    public float getDisplayedHealth() {
        return displayedHealth;
    }

    public float getMaxTargetHealth() {
        return maxTargetHealth;
    }

    public void reset() {
        lastTarget = null;
        previousHealth = -1.0f;
    }

    private LivingEntity findTargetFromCrosshair() {
        if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living) {
            if (!living.isInvisible() && living.isAlive()) return living;
        }
        return (mc.screen instanceof ChatScreen) ? mc.player : null;
    }

    private float animate(float current, float target) {
        return current + (target - current) * HEALTH_ANIMATION_SPEED;
    }

    public static Identifier getSkin(LivingEntity entity) {
        if (entity instanceof Player p) {
            return p instanceof AbstractClientPlayer ap
                    ? ap.getSkin().body().texturePath()
                    : DefaultPlayerSkin.get(p.getUUID()).body().texturePath();
        }
        return DefaultPlayerSkin.get(entity.getUUID()).body().texturePath();
    }
}
