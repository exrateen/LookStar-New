package dev.lookstar.client.util.hp;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;

public class HealthDisplayParser {

    @SuppressWarnings("resource")
    public static ParsedHealth parse(LivingEntity entity) {

        if (entity == null) {
            return new ParsedHealth(20f, 20f, false);
        }

        try {
            if (entity instanceof Player player) {

                Scoreboard scoreboard = player.level().getScoreboard();

                Objective objective = scoreboard.getObjective("TAB-BelowName");

                if (objective == null) {
                    objective = scoreboard.getObjective("health");
                }

                if (objective == null) {
                    objective = scoreboard.getObjective("hp");
                }

                if (objective != null) {

                    ScoreAccess access = scoreboard.getOrCreatePlayerScore(player, objective);
                    int score = access.get();

                    if (score > 0) {

                        float maxHealth = Math.max(entity.getMaxHealth(), score);

                        float parsedHealth = score;

                        if (score > maxHealth) {
                            parsedHealth = score / 2f;
                        }

                        parsedHealth = Math.clamp(parsedHealth, 0f, maxHealth);
                        return new ParsedHealth(parsedHealth, maxHealth, true);
                    }
                }
            }

        } catch (Exception ignored) {
        }

        float health = entity.getHealth();
        float maxHealth = entity.getMaxHealth();

        health = Math.round(health * 2f) / 2f;

        return new ParsedHealth(health, maxHealth, false);
    }

    public static String getCleanName(LivingEntity entity) {

        if (entity == null) {
            return "";
        }

        return entity.getName().getString().replaceAll("§.", "").trim();
    }

    public record ParsedHealth(float health, float maxHealth, boolean foundInName) {
    }
}

