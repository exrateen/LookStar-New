package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.impl.visual.worldparticles.Particle;
import dev.lookstar.client.module.impl.visual.worldparticles.ParticleSpawner;
import dev.lookstar.client.module.setting.impl.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;

import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@ModuleMetadata(name = "AmbientParticles", description = "Добавляет декоративные частицы вокруг игрока в мире", category = ModuleCategory.VISUAL)
public class AmbientParticlesModule extends ClientModule {
    private final List<Particle> particles = new ArrayList<>();

    // Заменили ModeSetting на MultiBooleanSetting
    public MultiBooleanSetting particleTypes = new MultiBooleanSetting("Типы частиц", Arrays.asList("Звезда", "Куб"),
            "Звезда", "3D Кубы", "Корона", "Куб", "Доллар", "Сердце", "Молния", "Линия", "Ромб", "Снежинка",
            "Звезда 2", "Звезда 3", "Альт Звезда", "Треугольник", "Герб", "Куб 2", "Мёртвый", "Свечение",
            "Флэр", "Свет", "Магия", "Магия 2", "Спарк", "Спарк 2", "Символ", "След 1", "След 2",
            "Твист 1", "Твист 2", "Снег сумка", "Снег взрыв", "Снег лом", "Рандом"
    ).setExclusive("Рандом"); // <--- Дописали эту строчку

    public NumberSetting cubeCount = new NumberSetting("Количество", 10.0, 100.0, 500.0);
    public NumberSetting lifeTime = new NumberSetting("Время жизни", 2.0, 10.0, 60.0);
    public NumberSetting size = new NumberSetting("Размер", 0.1, 1.5, 1.5);
    public NumberSetting glowSize = new NumberSetting("Свечение", 0.0, 3.0, 5.0);
    public ModeSetting physicsMode = new ModeSetting("Физика", "Нет", "Нет", "Вниз", "Вверх");
    public BooleanSetting randomColor = new BooleanSetting("Рандомный цвет", false);
    public BooleanSetting whiteOnSpawn = new BooleanSetting("Белые при спавне", true);
    public BooleanSetting whiteCenter = new BooleanSetting("Белый центр", false);
    public BooleanSetting spin = new BooleanSetting("Кручение", true);
    public ColorSetting cubeColor = new ColorSetting("Цвет", new Color(-7773880));

    private long lastSpawnTime = 0;
    private Vec3 lastPlayerPos = Vec3.ZERO;
    private Vec3 playerVelocity = Vec3.ZERO;
    private double playerSpeed = 0;

    public AmbientParticlesModule() {
        // Регистрируем новую настройку вместо старой mode
        addSettings(particleTypes, cubeCount, lifeTime, size, glowSize, physicsMode, randomColor, whiteOnSpawn, whiteCenter, cubeColor,spin);
    }

    @Override
    public void onDisable() {
        particles.clear();
        lastPlayerPos = Vec3.ZERO;
        playerVelocity = Vec3.ZERO;
        playerSpeed = 0;
        super.onDisable();
    }

    // Метод для получения случайного типа частицы из включенных в настройках
    private Particle.ParticleType getRandomEnabledParticleType() {
        List<String> enabledTypes = new ArrayList<>();

        for (String option : particleTypes.getOptions()) {
            if (particleTypes.isEnabled(option)) {
                enabledTypes.add(option);
            }
        }

        // Если ни одна частица не выбрана, возвращаем дефолтную, чтобы избежать краша
        if (enabledTypes.isEmpty()) {
            return Particle.ParticleType.STAR;
        }

        // Выбираем случайный тип из списка включенных
        String selected = enabledTypes.get(ThreadLocalRandom.current().nextInt(enabledTypes.size()));
        return getParticleTypeFromString(selected);
    }

    // Логика конвертации String в Enum вынесена в отдельный метод
    private Particle.ParticleType getParticleTypeFromString(String selected) {
        return switch (selected) {
            case "3D Кубы" -> Particle.ParticleType.CUBE_3D;
            case "Корона" -> Particle.ParticleType.CROWN;
            case "Куб" -> Particle.ParticleType.CUBE_BLAST;
            case "Доллар" -> Particle.ParticleType.DOLLAR;
            case "Сердце" -> Particle.ParticleType.HEART;
            case "Молния" -> Particle.ParticleType.LIGHTNING;
            case "Линия" -> Particle.ParticleType.LINE;
            case "Ромб" -> Particle.ParticleType.RHOMBUS;
            case "Снежинка" -> Particle.ParticleType.SNOWFLAKE;
            case "Звезда 2" -> Particle.ParticleType.STAR2;
            case "Звезда 3" -> Particle.ParticleType.STAR3;
            case "Альт Звезда" -> Particle.ParticleType.STAR_ALT;
            case "Треугольник" -> Particle.ParticleType.TRIANGLE;
            case "Герб" -> Particle.ParticleType.CREST;
            case "Куб 2" -> Particle.ParticleType.CUBE;
            case "Мёртвый" -> Particle.ParticleType.DED;
            case "Свечение" -> Particle.ParticleType.GLOW;
            case "Флэр" -> Particle.ParticleType.FLARE;
            case "Свет" -> Particle.ParticleType.LIGHT;
            case "Магия" -> Particle.ParticleType.MAGIC;
            case "Магия 2" -> Particle.ParticleType.MAGIC2;
            case "Спарк" -> Particle.ParticleType.SPARK;
            case "Спарк 2" -> Particle.ParticleType.SPARK2;
            case "Символ" -> Particle.ParticleType.SYMBOL;
            case "След 1" -> Particle.ParticleType.TRACE1;
            case "След 2" -> Particle.ParticleType.TRACE2;
            case "Твист 1" -> Particle.ParticleType.TWIRL1;
            case "Твист 2" -> Particle.ParticleType.TWIRL2;
            case "Снег сумка" -> Particle.ParticleType.SNOWBAG1;
            case "Снег взрыв" -> Particle.ParticleType.SNOWBLAST1;
            case "Снег лом" -> Particle.ParticleType.SNOWBRICH1;
            case "Рандом" -> Particle.ParticleType.RANDOM;
            default -> Particle.ParticleType.STAR;
        };
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent e) {
        if (mc.player == null || mc.level == null) return;
        Vec3 currentPos = mc.player.position();

        if (lastPlayerPos != Vec3.ZERO) {
            playerVelocity = currentPos.subtract(lastPlayerPos);
            playerSpeed = playerVelocity.horizontalDistance();
        }

        lastPlayerPos = currentPos;
        double despawnDistSq = ParticleSpawner.getDespawnDistanceSquared();

        for (Particle p : particles) {
            if (!p.isFadingOut()) {
                double distSq = p.getHorizontalDistanceSquaredTo(currentPos);
                if (distSq > despawnDistSq) {
                    p.startFadeOut();
                }
            }
        }

        int actualDelay = ParticleSpawner.calculateSpawnDelay(playerSpeed);

        if (particles.size() < cubeCount.getValue() && (System.currentTimeMillis() - lastSpawnTime) >= actualDelay) {
            int maxParts = (int) cubeCount.getValue();
            int spawnCount = ParticleSpawner.calculateSpawnCount(playerSpeed, particles.size(), maxParts);
            long lifeTimeMs = (long) (lifeTime.getValue() * 1000);

            for (int i = 0; i < spawnCount && particles.size() < maxParts; i++) {
                // Используем getRandomEnabledParticleType() вместо старого getParticleType()
                Particle particle = ParticleSpawner.createParticle(
                        currentPos,
                        playerVelocity,
                        playerSpeed,
                        lifeTimeMs,
                        getRandomEnabledParticleType()
                );

                particle.setPhysicsMode(physicsMode.getCurrentMode());
                particle.setSize(size.getValue());
                particles.add(particle);
            }
            lastSpawnTime = System.currentTimeMillis();
        }
    }

    @SubscribeEvent
    public void onWorldRender(WorldRenderEvent e) {
        if (e.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) return;
        if (particles.isEmpty()) return;

        MultiBufferSource.BufferSource immediate = mc.renderBuffers().bufferSource();
        PoseStack matrices = e.getStack();
        Vec3 cameraPos = mc.gameRenderer.getMainCamera().position();

        long now = System.currentTimeMillis();
        float cameraYaw = mc.gameRenderer.getMainCamera().yRot();
        float cameraPitch = mc.gameRenderer.getMainCamera().xRot();
        float rotation = (float) (now % 9000L) / 9000.0F * 360.0F;

        int baseColor = cubeColor.getColor().getRGB();
        float glow = glowSize.getValue();

        boolean useRandomColor = randomColor.isEnabled();
        boolean useWhiteOnSpawn = whiteOnSpawn.isEnabled();
        boolean useWhiteCenter = whiteCenter.isEnabled();

        Iterator<Particle> iterator = particles.iterator();
        while (iterator.hasNext()) {
            Particle p = iterator.next();

            // ДОБАВЛЕНО: Передаем состояние галочки в частицу
            p.setSpinEnabled(spin.isEnabled());

            p.update(now);
            if (p.shouldRemove()) {
                iterator.remove();
            }
        }
//        while (iterator.hasNext()) {
//            Particle p = iterator.next();
//            p.update(now);
//            if (p.shouldRemove()) {
//                iterator.remove();
//            }
//        }

        for (Particle p : particles) {
            double distSq = p.getDistanceSquaredTo(cameraPos);
            if (distSq < 150 * 150) {
                p.render(matrices, immediate, cameraPos, baseColor, rotation, cameraYaw, cameraPitch, glow, useRandomColor, useWhiteOnSpawn, useWhiteCenter);
            }
        }
        immediate.endBatch();
    }
}

//package dev.lookstar.client.module.impl.visual;
//
//import com.mojang.blaze3d.vertex.PoseStack;
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.game.ClientTickEvent;
//import dev.lookstar.client.event.payload.render.WorldRenderEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.impl.visual.worldparticles.Particle;
//import dev.lookstar.client.module.impl.visual.worldparticles.ParticleSpawner;
//import dev.lookstar.client.module.setting.impl.BooleanSetting;
//import dev.lookstar.client.module.setting.impl.ColorSetting;
//import dev.lookstar.client.module.setting.impl.ModeSetting;
//import dev.lookstar.client.module.setting.impl.NumberSetting;
//import net.minecraft.client.renderer.MultiBufferSource;
//import net.minecraft.world.phys.Vec3;
//
//import java.awt.*;
//import java.util.ArrayList;
//import java.util.Iterator;
//import java.util.List;
//
//@ModuleMetadata(name = "AmbientParticles", description = "Добавляет декоративные частицы вокруг игрока в мире", category = ModuleCategory.VISUAL)
//public class AmbientParticlesModule extends ClientModule {
//    private final List<Particle> particles = new ArrayList<>();
////    public ModeSetting mode = new ModeSetting("Режим", "Звезда", "3D Кубы", "Корона", "Куб", "Доллар", "Сердце", "Молния", "Линия", "Ромб", "Снежинка", "Звезда", "Звезда 2", "Треугольник", "Свечение", "Рандом");
//public ModeSetting mode = new ModeSetting("Режим",
//        "Звезда",
//        "3D Кубы",
//        "Корона",
//        "Куб",
//        "Доллар",
//        "Сердце",
//        "Молния",
//        "Линия",
//        "Ромб",
//        "Снежинка",
//        "Звезда 2",
//        "Звезда 3",
//        "Альт Звезда",
//        "Треугольник",
//        "Герб",
//        "Куб 2",
//        "Мёртвый",
//        "Свечение",
//        "Флэр",
//        "Свет",
//        "Магия",
//        "Магия 2",
//        "Спарк",
//        "Спарк 2",
//        "Символ",
//        "След 1",
//        "След 2",
//        "Твист 1",
//        "Твист 2",
//        "Снег сумка",
//        "Снег взрыв",
//        "Снег лом",
//        "Рандом"
//);
//
//    public NumberSetting cubeCount = new NumberSetting("Количество", 10.0, 100.0, 500.0);
//    public NumberSetting lifeTime = new NumberSetting("Время жизни", 2.0, 10.0, 60.0);
//    public NumberSetting size = new NumberSetting("Размер", 0.1, 1.5, 1.5);
//    public NumberSetting glowSize = new NumberSetting("Свечение", 0.0, 3.0, 5.0);
//    public BooleanSetting physics = new BooleanSetting("Физика", false);
//    public BooleanSetting randomColor = new BooleanSetting("Рандомный цвет", false);
//    public BooleanSetting whiteOnSpawn = new BooleanSetting("Белые при спавне", true);
//    public BooleanSetting whiteCenter = new BooleanSetting("Белый центр", false);
//    public ColorSetting cubeColor = new ColorSetting("Цвет", new Color(-7773880));
//    private long lastSpawnTime = 0;
//    private Vec3 lastPlayerPos = Vec3.ZERO;
//    private Vec3 playerVelocity = Vec3.ZERO;
//    private double playerSpeed = 0;
//
//    public AmbientParticlesModule() {
//        addSettings(mode, cubeCount, lifeTime, size, glowSize, physics, randomColor, whiteOnSpawn, whiteCenter, cubeColor);
//    }
//
//    @Override
//    public void onDisable() {
//        particles.clear();
//        lastPlayerPos = Vec3.ZERO;
//        playerVelocity = Vec3.ZERO;
//        playerSpeed = 0;
//        super.onDisable();
//    }
//
//    private Particle.ParticleType getParticleType() {
//        String selected = mode.getCurrentMode();
//
//        return switch (selected) {
//            case "3D Кубы" -> Particle.ParticleType.CUBE_3D;
//
//            case "Корона" -> Particle.ParticleType.CROWN;
//            case "Куб" -> Particle.ParticleType.CUBE_BLAST;
//            case "Доллар" -> Particle.ParticleType.DOLLAR;
//            case "Сердце" -> Particle.ParticleType.HEART;
//            case "Молния" -> Particle.ParticleType.LIGHTNING;
//            case "Линия" -> Particle.ParticleType.LINE;
//            case "Ромб" -> Particle.ParticleType.RHOMBUS;
//            case "Снежинка" -> Particle.ParticleType.SNOWFLAKE;
//
//            case "Звезда 2" -> Particle.ParticleType.STAR2;
//            case "Звезда 3" -> Particle.ParticleType.STAR3;
//            case "Альт Звезда" -> Particle.ParticleType.STAR_ALT;
//
//            case "Треугольник" -> Particle.ParticleType.TRIANGLE;
//            case "Герб" -> Particle.ParticleType.CREST;
//            case "Куб 2" -> Particle.ParticleType.CUBE;
//            case "Мёртвый" -> Particle.ParticleType.DED;
//
//            case "Свечение" -> Particle.ParticleType.GLOW;
//            case "Флэр" -> Particle.ParticleType.FLARE;
//            case "Свет" -> Particle.ParticleType.LIGHT;
//
//            case "Магия" -> Particle.ParticleType.MAGIC;
//            case "Магия 2" -> Particle.ParticleType.MAGIC2;
//
//            case "Спарк" -> Particle.ParticleType.SPARK;
//            case "Спарк 2" -> Particle.ParticleType.SPARK2;
//
//            case "Символ" -> Particle.ParticleType.SYMBOL;
//
//            case "След 1" -> Particle.ParticleType.TRACE1;
//            case "След 2" -> Particle.ParticleType.TRACE2;
//
//            case "Твист 1" -> Particle.ParticleType.TWIRL1;
//            case "Твист 2" -> Particle.ParticleType.TWIRL2;
//
//            case "Снег сумка" -> Particle.ParticleType.SNOWBAG1;
//            case "Снег взрыв" -> Particle.ParticleType.SNOWBLAST1;
//            case "Снег лом" -> Particle.ParticleType.SNOWBRICH1;
//
//            case "Рандом" -> Particle.ParticleType.RANDOM;
//
//            default -> Particle.ParticleType.STAR;
//        };
//    }
////    private Particle.ParticleType getParticleType() {
////        String selected = mode.getCurrentMode();
////        return switch (selected) {
////            case "3D Кубы" -> Particle.ParticleType.CUBE_3D;
////            case "Корона" -> Particle.ParticleType.CROWN;
////            case "Куб" -> Particle.ParticleType.CUBE_BLAST;
////            case "Доллар" -> Particle.ParticleType.DOLLAR;
////            case "Сердце" -> Particle.ParticleType.HEART;
////            case "Молния" -> Particle.ParticleType.LIGHTNING;
////            case "Линия" -> Particle.ParticleType.LINE;
////            case "Ромб" -> Particle.ParticleType.RHOMBUS;
////            case "Снежинка" -> Particle.ParticleType.SNOWFLAKE;
////            case "Звезда 2" -> Particle.ParticleType.STAR_ALT;
////            case "Треугольник" -> Particle.ParticleType.TRIANGLE;
////            case "Свечение" -> Particle.ParticleType.GLOW;
////            case "Рандом" -> Particle.ParticleType.RANDOM;
////            default -> Particle.ParticleType.STAR;
////        };
////    }
//
//    @SubscribeEvent
//    public void onTick(ClientTickEvent e) {
//        if (mc.player == null || mc.level == null) return;
//        Vec3 currentPos = mc.player.position();
//        if (lastPlayerPos != Vec3.ZERO) {
//            playerVelocity = currentPos.subtract(lastPlayerPos);
//            playerSpeed = playerVelocity.horizontalDistance();
//        }
//        lastPlayerPos = currentPos;
//        double despawnDistSq = ParticleSpawner.getDespawnDistanceSquared();
//        for (Particle p : particles) {
//            if (!p.isFadingOut()) {
//                double distSq = p.getHorizontalDistanceSquaredTo(currentPos);
//                if (distSq > despawnDistSq) {
//                    p.startFadeOut();
//                }
//            }
//        }
//        int actualDelay = ParticleSpawner.calculateSpawnDelay(playerSpeed);
//        if (particles.size() < cubeCount.getValue() && (System.currentTimeMillis() - lastSpawnTime) >= actualDelay) {
//            int maxParts = (int) cubeCount.getValue();
//            int spawnCount = ParticleSpawner.calculateSpawnCount(playerSpeed, particles.size(), maxParts);
//            long lifeTimeMs = (long) (lifeTime.getValue() * 1000);
//            for (int i = 0; i < spawnCount && particles.size() < maxParts; i++) {
//                Particle particle = ParticleSpawner.createParticle(currentPos, playerVelocity, playerSpeed, lifeTimeMs, getParticleType());
//                particle.setPhysics(physics.isEnabled());
//                particle.setSize(size.getValue());
//                particles.add(particle);
//            }
//            lastSpawnTime = System.currentTimeMillis();
//        }
//    }
//
//    @SubscribeEvent
//    public void onWorldRender(WorldRenderEvent e) {
//        if (e.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) return;
//        if (particles.isEmpty()) return;
//        MultiBufferSource.BufferSource immediate = mc.renderBuffers().bufferSource();
//        PoseStack matrices = e.getStack();
//        Vec3 cameraPos = mc.gameRenderer.getMainCamera().position();
//        long now = System.currentTimeMillis();
//        float cameraYaw = mc.gameRenderer.getMainCamera().yRot();
//        float cameraPitch = mc.gameRenderer.getMainCamera().xRot();
//        float rotation = (float) (now % 9000L) / 9000.0F * 360.0F;
//        int baseColor = cubeColor.getColor().getRGB();
//        float glow = glowSize.getValue();
//        boolean useRandomColor = randomColor.isEnabled();
//        boolean useWhiteOnSpawn = whiteOnSpawn.isEnabled();
//        boolean useWhiteCenter = whiteCenter.isEnabled();
//        Iterator<Particle> iterator = particles.iterator();
//        while (iterator.hasNext()) {
//            Particle p = iterator.next();
//            p.update(now);
//            if (p.shouldRemove()) {
//                iterator.remove();
//            }
//        }
//        for (Particle p : particles) {
//            double distSq = p.getDistanceSquaredTo(cameraPos);
//            if (distSq < 150 * 150) {
//                p.render(matrices, immediate, cameraPos, baseColor, rotation, cameraYaw, cameraPitch, glow, useRandomColor, useWhiteOnSpawn, useWhiteCenter);
//            }
//        }
//        immediate.endBatch();
//    }
//}
