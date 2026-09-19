package dev.lookstar.client.module.impl.visual.particles;

import dev.lookstar.client.module.setting.impl.MultiBooleanSetting;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class ParticleFactory {

    private static final int[] RANDOM_COLORS = {
            0xFFFF0000, 0xFFFF7F00, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF,
            0xFF8B00FF, 0xFFFF00FF, 0xFFFF1493, 0xFFFFFFFF
    };

    public static int getParticleColor(boolean isRandom, int defaultColorRGB) {
        if (isRandom) {
            return RANDOM_COLORS[ThreadLocalRandom.current().nextInt(RANDOM_COLORS.length)];
        }
        return defaultColorRGB;
    }

    public static Particle3D.ParticleMode getParticleMode(MultiBooleanSetting particleTypes) {
        List<Particle3D.ParticleMode> enabledModes = new ArrayList<>();

        for (String option : particleTypes.getOptions()) {
            if (particleTypes.isEnabled(option)) {
                enabledModes.add(mapStringToMode(option));
            }
        }

        if (enabledModes.isEmpty()) {
            return Particle3D.ParticleMode.CUBES;
        }

        if (particleTypes.isEnabled("Рандом")) {
            return Particle3D.ParticleMode.RANDOM;
        }

        return enabledModes.get(ThreadLocalRandom.current().nextInt(enabledModes.size()));
    }

    private static Particle3D.ParticleMode mapStringToMode(String name) {
        return switch (name) {
            case "Корона" -> Particle3D.ParticleMode.CROWN;
            case "Куб" -> Particle3D.ParticleMode.CUBE_BLAST;
            case "Доллар" -> Particle3D.ParticleMode.DOLLAR;
            case "Сердце" -> Particle3D.ParticleMode.HEART;
            case "Молния" -> Particle3D.ParticleMode.LIGHTNING;
            case "Линия" -> Particle3D.ParticleMode.LINE;
            case "Ромб" -> Particle3D.ParticleMode.RHOMBUS;
            case "Снежинка" -> Particle3D.ParticleMode.SNOWFLAKE;
            case "Звезда" -> Particle3D.ParticleMode.STAR;
            case "Звезда 2" -> Particle3D.ParticleMode.STAR2;
            case "Звезда 3" -> Particle3D.ParticleMode.STAR3;
            case "Альт Звезда" -> Particle3D.ParticleMode.STAR_ALT;
            case "Треугольник" -> Particle3D.ParticleMode.TRIANGLE;
            case "Герб" -> Particle3D.ParticleMode.CREST;
            case "Куб 2" -> Particle3D.ParticleMode.CUBE;
            case "Мёртвый" -> Particle3D.ParticleMode.DED;
            case "Свечение" -> Particle3D.ParticleMode.GLOW;
            case "Флэр" -> Particle3D.ParticleMode.FLARE;
            case "Свет" -> Particle3D.ParticleMode.LIGHT;
            case "Магия" -> Particle3D.ParticleMode.MAGIC;
            case "Магия 2" -> Particle3D.ParticleMode.MAGIC2;
            case "Спарк" -> Particle3D.ParticleMode.SPARK;
            case "Спарк 2" -> Particle3D.ParticleMode.SPARK2;
            case "Символ" -> Particle3D.ParticleMode.SYMBOL;
            case "След 1" -> Particle3D.ParticleMode.TRACE1;
            case "След 2" -> Particle3D.ParticleMode.TRACE2;
            case "Твист 1" -> Particle3D.ParticleMode.TWIRL1;
            case "Твист 2" -> Particle3D.ParticleMode.TWIRL2;
            case "Снег сумка" -> Particle3D.ParticleMode.SNOWBAG1;
            case "Снег взрыв" -> Particle3D.ParticleMode.SNOWBLAST1;
            case "Снег лом" -> Particle3D.ParticleMode.SNOWBRICH1;
            default -> Particle3D.ParticleMode.CUBES;
        };
    }
}