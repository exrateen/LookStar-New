package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.player.PlayerAttackEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.impl.visual.particles.ParticleManager;
import dev.lookstar.client.module.impl.visual.particles.ParticleSpawner;
import dev.lookstar.client.module.setting.impl.*;
import net.minecraft.client.renderer.MultiBufferSource;

import java.awt.*;
import java.util.Arrays;

@ModuleMetadata(name = "Particles", description = "Создает 3D-частицы, реагирующие на действия в бою", category = ModuleCategory.VISUAL)
public class ParticlesModule extends ClientModule {

    public MultiBooleanSetting particleTypes = new MultiBooleanSetting("Типы частиц", Arrays.asList("Звезда", "Куб"),
            "Звезда", "3D Кубы", "Корона", "Куб", "Доллар", "Сердце", "Молния", "Линия",
            "Ромб", "Снежинка", "Звезда 2", "Звезда 3", "Альт Звезда", "Треугольник",
            "Герб", "Куб 2", "Мёртвый", "Свечение", "Флэр", "Свет", "Магия", "Магия 2",
            "Спарк", "Спарк 2", "Символ", "След 1", "След 2", "Твист 1", "Твист 2",
            "Снег сумка", "Снег взрыв", "Снег лом"
    ).setExclusive("Рандом");

    public ModeSetting glowMode = new ModeSetting("Свечение", "Bloom Sample", "Bloom", "Bloom Sample", "Оба");

    public NumberSetting glowRadius = new NumberSetting("Радиус свечения", 0.0, 7.5, 20.0);
    public NumberSetting glowIntensity = new NumberSetting("Яркость свечения", 0.0, 1.0, 5.0);

    public BooleanSetting physics = new BooleanSetting("Физика", true);
    public BooleanSetting onHit = new BooleanSetting("При ударе", true);
    public BooleanSetting onWalk = new BooleanSetting("При ходьбе", false);
    public BooleanSetting onJump = new BooleanSetting("При прыжке", true); // Новая настройка
    public BooleanSetting onProjectiles = new BooleanSetting("Снаряды", false);
    public BooleanSetting trails = new BooleanSetting("След за спиной", false);
    public BooleanSetting onlyF5 = new BooleanSetting("Только в F5", true);

    public NumberSetting trailAmount = new NumberSetting("Кол-во частиц (след)", 1, 5, 10);
    public NumberSetting jumpAmount = new NumberSetting("Кол-во при прыжке", 1, 15, 40); // Новая настройка
    public NumberSetting amount = new NumberSetting("Количество", 1, 20, 40);
    public NumberSetting walkAmount = new NumberSetting("Кол-во при ходьбе", 1, 15, 30);
    public NumberSetting spread = new NumberSetting("Разброс", 0.1, 1.0, 3.0);
    public NumberSetting speed = new NumberSetting("Скорость", 0.1, 1.0, 3.0);
    public NumberSetting lifeTime = new NumberSetting("Время жизни", 0.5, 2.5, 10.0);
    public NumberSetting size = new NumberSetting("Размер", 0.1, 0.6, 1.5);

    public BooleanSetting randomColor = new BooleanSetting("Рандомный цвет", false);
    public ColorSetting color = new ColorSetting("Цвет", new Color(255, 255, 255));

    private final ParticleManager manager;
    private final ParticleSpawner spawner;

    public ParticlesModule() {
        addSettings(particleTypes, physics,
                glowMode, glowRadius, glowIntensity,
                onHit, onWalk, onJump, onProjectiles, trails,
                amount, walkAmount, jumpAmount, spread, speed, lifeTime, size,
                randomColor, color, trailAmount, onlyF5
        );

        this.manager = new ParticleManager();
        this.spawner = new ParticleSpawner(this, manager);
    }

    @Override
    public void onDisable() {
        manager.clear();
        super.onDisable();
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent e) {
        if (mc.player == null || mc.level == null) return;

        if (onWalk.isEnabled()) spawner.handleWalk(mc.player);
        if (onJump.isEnabled()) spawner.handleJump(mc.player); // Вызов прыжка
        if (onProjectiles.isEnabled()) spawner.handleProjectiles(mc.level, mc.player);
//        if (onProjectiles.isEnabled()) spawner.handleProjectiles(mc.level);
        if (trails.isEnabled()) spawner.handleTrails(mc.player, mc);

        manager.tickUpdate();
    }

    @SubscribeEvent
    public void onAttack(PlayerAttackEvent e) {
        if (!onHit.isEnabled() || e.getTarget() == null) return;
        spawner.handleAttack(e.getTarget());
    }

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent e) {
        if (e.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) return;

        PoseStack stack = e.getStack();
        MultiBufferSource.BufferSource immediate = mc.renderBuffers().bufferSource();

        manager.renderAll(stack, immediate, glowRadius.getValue(), e.getPartialTicks());
    }
}

//package dev.lookstar.client.module.impl.visual;
//
//import com.mojang.blaze3d.vertex.PoseStack;
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.game.ClientTickEvent;
//import dev.lookstar.client.event.payload.player.PlayerAttackEvent;
//import dev.lookstar.client.event.payload.render.WorldRenderEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.impl.visual.particles.Particle3D;
//import dev.lookstar.client.module.setting.impl.*;
//import net.minecraft.client.multiplayer.ClientLevel;
//import net.minecraft.client.player.LocalPlayer;
//import net.minecraft.client.renderer.MultiBufferSource;
//import net.minecraft.world.entity.Entity;
//import net.minecraft.world.entity.projectile.Projectile;
//import net.minecraft.world.phys.Vec3;
//
//import java.awt.*;
//import java.util.ArrayList;
//import java.util.Arrays;
//import java.util.List;
//import java.util.concurrent.ThreadLocalRandom;
//
//@ModuleMetadata(name = "Particles", description = "Создает 3D-частицы, реагирующие на действия в бою", category = ModuleCategory.VISUAL)
//public class ParticlesModule extends ClientModule {
//
//    private static final int[] RANDOM_COLORS = {
//            0xFFFF0000, 0xFFFF7F00, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF,
//            0xFF8B00FF, 0xFFFF00FF, 0xFFFF1493, 0xFFFFFFFF
//    };
//    private final List<Particle3D> particlesList = new ArrayList<>();
//    public MultiBooleanSetting particleTypes = new MultiBooleanSetting("Типы частиц", Arrays.asList("Звезда", "Куб"),
//            "Звезда", "3D Кубы", "Корона", "Куб", "Доллар", "Сердце", "Молния", "Линия",
//            "Ромб", "Снежинка", "Звезда 2", "Звезда 3", "Альт Звезда", "Треугольник",
//            "Герб", "Куб 2", "Мёртвый", "Свечение", "Флэр", "Свет", "Магия", "Магия 2",
//            "Спарк", "Спарк 2", "Символ", "След 1", "След 2", "Твист 1", "Твист 2",
//            "Снег сумка", "Снег взрыв", "Снег лом"
//    ).setExclusive("Рандом");
//
////    public ModeSetting mode = new ModeSetting("Режим",
////            "Звезда",
////            "3D Кубы",
////            "Корона",
////            "Куб",
////            "Доллар",
////            "Сердце",
////            "Молния",
////            "Линия",
////            "Ромб",
////            "Снежинка",
////            "Звезда 2",
////            "Звезда 3",
////            "Альт Звезда",
////            "Треугольник",
////            "Герб",
////            "Куб 2",
////            "Мёртвый",
////            "Свечение",
////            "Флэр",
////            "Свет",
////            "Магия",
////            "Магия 2",
////            "Спарк",
////            "Спарк 2",
////            "Символ",
////            "След 1",
////            "След 2",
////            "Твист 1",
////            "Твист 2",
////            "Снег сумка",
////            "Снег взрыв",
////            "Снег лом",
////            "Рандом"
////    );
////    public ModeSetting mode = new ModeSetting("Режим", "Звезда",
////            "Кубы", "Корона", "Куб", "Доллар", "Сердце", "Молния", "Линия", "Ромб", "Снежинка", "Звезда", "Звезда 2", "Треугольник", "Рандом");
//    public ModeSetting glowMode = new ModeSetting("Свечение", "Bloom Sample", "Bloom", "Bloom Sample", "Оба");
//
//    public NumberSetting glowRadius = new NumberSetting("Радиус свечения", 0.0, 7.5, 20.0);
//    public NumberSetting glowIntensity = new NumberSetting("Яркость свечения", 0.0, 1.0, 5.0);
//
//    public BooleanSetting physics = new BooleanSetting("Физика", true);
//    public BooleanSetting onHit = new BooleanSetting("При ударе", true);
//    public BooleanSetting onWalk = new BooleanSetting("При ходьбе", false);
//    public BooleanSetting onProjectiles = new BooleanSetting("Снаряды", false);
//    // Настройка количества частиц в следе
//    public NumberSetting trailAmount = new NumberSetting("Кол-во частиц (след)", 1, 5, 10);
//    // Настройка: спавнить только в F5 или всегда (когда включен след)
//    public BooleanSetting onlyF5 = new BooleanSetting("Только в F5", true);
//    public BooleanSetting trails = new BooleanSetting("След за спиной", false);
//    public NumberSetting amount = new NumberSetting("Количество", 1, 20, 40);
//    public NumberSetting walkAmount = new NumberSetting("Кол-во при ходьбе", 1, 15, 30);
//    public NumberSetting spread = new NumberSetting("Разброс", 0.1, 1.0, 3.0);
//    public NumberSetting speed = new NumberSetting("Скорость", 0.1, 1.0, 3.0);
//    public NumberSetting lifeTime = new NumberSetting("Время жизни", 0.5, 2.5, 10.0);
//    public NumberSetting size = new NumberSetting("Размер", 0.1, 0.6, 1.5);
//    public BooleanSetting randomColor = new BooleanSetting("Рандомный цвет", false);
//    public ColorSetting color = new ColorSetting("Цвет", new Color(255, 255, 255));
//    private float walkParticleAccumulator = 0;
//
//    public ParticlesModule() {
//        addSettings(particleTypes,physics,
//                glowMode, glowRadius, glowIntensity,
//                onHit, onWalk, onProjectiles, trails,
//                amount, walkAmount, spread, speed, lifeTime, size,
//                randomColor, color,trailAmount,onlyF5
//        );
//    }
//
//    @Override
//    public void onDisable() {
//        particlesList.clear();
//        super.onDisable();
//    }
//
//    private int getParticleColor() {
//        if (randomColor.isEnabled()) {
//            return RANDOM_COLORS[ThreadLocalRandom.current().nextInt(RANDOM_COLORS.length)];
//        }
//        return color.getColor().getRGB();
//    }
//
//    private Particle3D.ParticleMode getParticleMode() {
//        // 1. Собираем список всех включенных пользователем режимов
//        List<Particle3D.ParticleMode> enabledModes = new ArrayList<>();
//
//        // Проходим по опциям MultiBooleanSetting
//        for (String option : particleTypes.getOptions()) {
//            if (particleTypes.isEnabled(option)) {
//                enabledModes.add(mapStringToMode(option));
//            }
//        }
//
//        // 2. Если ничего не выбрано, возвращаем дефолт (например, CUBES)
//        if (enabledModes.isEmpty()) {
//            return Particle3D.ParticleMode.CUBES;
//        }
//
//        // 3. Если выбрано "Рандом", можно оставить логику случайного выбора из всех доступных
//        if (particleTypes.isEnabled("Рандом")) {
//            return Particle3D.ParticleMode.RANDOM;
//        }
//
//        // 4. Возвращаем случайный режим из тех, что включил пользователь
//        return enabledModes.get(ThreadLocalRandom.current().nextInt(enabledModes.size()));
//    }
//
//    // Вспомогательный метод для маппинга строки в Enum
//    private Particle3D.ParticleMode mapStringToMode(String name) {
//        return switch (name) {
//            case "Корона" -> Particle3D.ParticleMode.CROWN;
//            case "Куб" -> Particle3D.ParticleMode.CUBE_BLAST;
//            case "Доллар" -> Particle3D.ParticleMode.DOLLAR;
//            case "Сердце" -> Particle3D.ParticleMode.HEART;
//            case "Молния" -> Particle3D.ParticleMode.LIGHTNING;
//            case "Линия" -> Particle3D.ParticleMode.LINE;
//            case "Ромб" -> Particle3D.ParticleMode.RHOMBUS;
//            case "Снежинка" -> Particle3D.ParticleMode.SNOWFLAKE;
//            case "Звезда" -> Particle3D.ParticleMode.STAR;
//            case "Звезда 2" -> Particle3D.ParticleMode.STAR2;
//            case "Звезда 3" -> Particle3D.ParticleMode.STAR3;
//            case "Альт Звезда" -> Particle3D.ParticleMode.STAR_ALT;
//            case "Треугольник" -> Particle3D.ParticleMode.TRIANGLE;
//            case "Герб" -> Particle3D.ParticleMode.CREST;
//            case "Куб 2" -> Particle3D.ParticleMode.CUBE;
//            case "Мёртвый" -> Particle3D.ParticleMode.DED;
//            case "Свечение" -> Particle3D.ParticleMode.GLOW;
//            case "Флэр" -> Particle3D.ParticleMode.FLARE;
//            case "Свет" -> Particle3D.ParticleMode.LIGHT;
//            case "Магия" -> Particle3D.ParticleMode.MAGIC;
//            case "Магия 2" -> Particle3D.ParticleMode.MAGIC2;
//            case "Спарк" -> Particle3D.ParticleMode.SPARK;
//            case "Спарк 2" -> Particle3D.ParticleMode.SPARK2;
//            case "Символ" -> Particle3D.ParticleMode.SYMBOL;
//            case "След 1" -> Particle3D.ParticleMode.TRACE1;
//            case "След 2" -> Particle3D.ParticleMode.TRACE2;
//            case "Твист 1" -> Particle3D.ParticleMode.TWIRL1;
//            case "Твист 2" -> Particle3D.ParticleMode.TWIRL2;
//            case "Снег сумка" -> Particle3D.ParticleMode.SNOWBAG1;
//            case "Снег взрыв" -> Particle3D.ParticleMode.SNOWBLAST1;
//            case "Снег лом" -> Particle3D.ParticleMode.SNOWBRICH1;
//            default -> Particle3D.ParticleMode.CUBES;
//        };
//    }
////    private Particle3D.ParticleMode getParticleMode() {
////        return switch (mode.getCurrentMode()) {
////            case "Кубы" -> Particle3D.ParticleMode.CUBES;
////            case "Корона" -> Particle3D.ParticleMode.CROWN;
////            case "Куб" -> Particle3D.ParticleMode.CUBE_BLAST;
////            case "Доллар" -> Particle3D.ParticleMode.DOLLAR;
////            case "Сердце" -> Particle3D.ParticleMode.HEART;
////            case "Молния" -> Particle3D.ParticleMode.LIGHTNING;
////            case "Линия" -> Particle3D.ParticleMode.LINE;
////            case "Ромб" -> Particle3D.ParticleMode.RHOMBUS;
////            case "Снежинка" -> Particle3D.ParticleMode.SNOWFLAKE;
////            case "Звезда" -> Particle3D.ParticleMode.STAR;
////            case "Звезда 2" -> Particle3D.ParticleMode.STAR_ALT;
////            case "Треугольник" -> Particle3D.ParticleMode.TRIANGLE;
////
////            case "Звезда 3" -> Particle3D.ParticleMode.STAR3;
////            case "Альт Звезда" -> Particle3D.ParticleMode.STAR_ALT;
////            case "Герб" -> Particle3D.ParticleMode.CREST;
////            case "Куб 2" -> Particle3D.ParticleMode.CUBE;
////            case "Мёртвый" -> Particle3D.ParticleMode.DED;
////
////            case "Свечение" -> Particle3D.ParticleMode.GLOW;
////            case "Флэр" -> Particle3D.ParticleMode.FLARE;
////            case "Свет" -> Particle3D.ParticleMode.LIGHT;
////
////            case "Магия" -> Particle3D.ParticleMode.MAGIC;
////            case "Магия 2" -> Particle3D.ParticleMode.MAGIC2;
////
////            case "Спарк" ->   Particle3D.ParticleMode.SPARK;
////            case "Спарк 2" -> Particle3D.ParticleMode.SPARK2;
////
////            case "Символ" -> Particle3D.ParticleMode.SYMBOL;
////
////            case "След 1" -> Particle3D.ParticleMode.TRACE1;
////            case "След 2" -> Particle3D.ParticleMode.TRACE2;
////
////            case "Твист 1" -> Particle3D.ParticleMode.TWIRL1;
////            case "Твист 2" -> Particle3D.ParticleMode.TWIRL2;
////
////            case "Снег сумка" -> Particle3D.ParticleMode.SNOWBAG1;
////            case "Снег взрыв" -> Particle3D.ParticleMode.SNOWBLAST1;
////            case "Снег лом" -> Particle3D.ParticleMode.SNOWBRICH1;
////            default -> Particle3D.ParticleMode.RANDOM;
////        };
////    }
//
//    @SubscribeEvent
//    public void onTick(ClientTickEvent e) {
//        if (mc.player == null || mc.level == null) return;
//        LocalPlayer player = mc.player;
//        ClientLevel level = mc.level;
//
//        if (onWalk.isEnabled()) handleWalk(player);
//        if (onProjectiles.isEnabled()) handleProjectiles(level);
//        if (trails.isEnabled()) handleTrails(player);
//
//        particlesList.removeIf(p -> {
//            p.update();
//            return p.isDead();
//        });
//    }
//
//    private void handleWalk(LocalPlayer player) {
//        Vec3 movement = player.getDeltaMovement();
//        if (movement.horizontalDistanceSqr() < 0.001 || player.isShiftKeyDown()) {
//            walkParticleAccumulator = 0;
//            return;
//        }
//
//        walkParticleAccumulator += (walkAmount.getValue() / 20f);
//        int toSpawn = (int) walkParticleAccumulator;
//        walkParticleAccumulator -= toSpawn;
//
//        float speedMult = speed.getValue();
//        float spreadVal = spread.getValue() * 0.05f;
//
//        for (int i = 0; i < toSpawn; i++) {
//            Vec3 pos = player.position().add((Math.random() - 0.5) * 0.4, Math.random() * 1.5, (Math.random() - 0.5) * 0.4);
//            Vec3 vel = new Vec3((Math.random() - 0.5) * spreadVal * speedMult, 0.05, (Math.random() - 0.5) * spreadVal * speedMult);
//            spawnParticle(pos, vel, size.getValue() * 0.6f, lifeTime.getValue() * 0.5f);
//        }
//    }
//
//    private void handleProjectiles(ClientLevel level) {
//        for (Entity entity : level.entitiesForRendering()) {
//            // Увеличиваем порог скорости, чтобы частицы были только у летящих снарядов
//            if (entity instanceof Projectile && entity.getDeltaMovement().lengthSqr() > 0.01) {
//
//                // Увеличиваем вероятность спавна (например, с 0.6 до 1.0, чтобы спавнились каждый тик)
//                // или оставляем шанс, но спавним группу частиц
//                int particlesPerTick = 3; // Количество частиц за один раз (делает хвост гуще)
//
//                for (int i = 0; i < particlesPerTick; i++) {
//                    // Добавляем небольшой рандом к позиции (объем хвоста)
//                    Vec3 pos = entity.position().add(
//                            (Math.random() - 0.5) * 0.4,
//                            (Math.random() - 0.5) * 0.4,
//                            (Math.random() - 0.5) * 0.4
//                    );
//
//                    // Добавляем "разброс" (вектор скорости), чтобы они разлетались в стороны
//                    Vec3 vel = new Vec3(
//                            (Math.random() - 0.5) * 0.1,
//                            (Math.random() - 0.5) * 0.1,
//                            (Math.random() - 0.5) * 0.1
//                    );
//
//                    // Немного увеличиваем размер и время жизни для "пышности"
//                    spawnParticle(pos, vel, size.getValue() * 0.5f, lifeTime.getValue() * 0.4f);
//                }
//            }
//        }
//    }
////    private void handleProjectiles(ClientLevel level) {
////        for (Entity entity : level.entitiesForRendering()) {
////            if (entity instanceof Projectile && entity.getDeltaMovement().lengthSqr() > 0.01) {
////                if (Math.random() > 0.4) continue;
////                Vec3 pos = entity.position().add((Math.random() - 0.5) * 0.3, (Math.random() - 0.5) * 0.3, (Math.random() - 0.5) * 0.3);
////                spawnParticle(pos, Vec3.ZERO, size.getValue() * 0.4f, lifeTime.getValue() * 0.3f);
////            }
////        }
////    }
//
//    @SubscribeEvent
//    public void onAttack(PlayerAttackEvent e) {
//        if (!onHit.isEnabled() || e.getTarget() == null) return;
//
//        Entity target = e.getTarget();
//        int count = (int) amount.getValue();
//        float spreadVal = spread.getValue() * 0.15f;
//        float speedMult = speed.getValue();
//
//        for (int i = 0; i < count; i++) {
//            Vec3 pos = new Vec3(target.getX(), target.getY() + (Math.random() * target.getBbHeight()), target.getZ());
//            Vec3 vel = new Vec3((Math.random() - 0.5) * spreadVal * speedMult, (Math.random() - 0.5) * spreadVal * speedMult, (Math.random() - 0.5) * spreadVal * speedMult);
//            spawnParticle(pos, vel, size.getValue(), lifeTime.getValue());
//        }
//    }
//
//    private void handleTrails(LocalPlayer player) {
//        if (!trails.isEnabled()) return;
//
//        // Проверка режима F5 (если настройка включена)
//        if (onlyF5.isEnabled() && mc.options.getCameraType().isFirstPerson()) return;
//
//        // Спавним только при движении
//        if (player.getDeltaMovement().horizontalDistanceSqr() < 0.001) return;
//
//        Vec3 view = player.getViewVector(1.0F);
//        float height = player.getBbHeight();
//
//        // Цикл по количеству из настройки
//        for (int i = 0; i < (int) trailAmount.getValue(); i++) {
//            // Более рандомная позиция: используем весь объем хитбокса
//            double randomY = Math.random() * height;
//            double randomX = (Math.random() - 0.5) * 0.5;
//            double randomZ = (Math.random() - 0.5) * 0.5;
//
//            Vec3 spawnPos = player.position().add(randomX, randomY, randomZ).subtract(view.scale(0.3));
//
//            // Рандомная скорость (разлет частиц)
//            Vec3 vel = new Vec3(
//                    (Math.random() - 0.5) * 0.05,
//                    (Math.random() - 0.5) * 0.05,
//                    (Math.random() - 0.5) * 0.05
//            );
//
//            spawnParticle(spawnPos, vel, size.getValue() * 0.5f, lifeTime.getValue() * 0.4f);
//        }
//    }
//
//    private void spawnParticle(Vec3 pos, Vec3 vel, float size, float life) {
//        Particle3D p = new Particle3D(pos, vel, getParticleColor(), size, life);
//        p.setMode(getParticleMode());
//        p.setPhysicsEnabled(physics.isEnabled());
//
//        Particle3D.GlowMode gMode = switch (glowMode.getCurrentMode()) {
//            case "Bloom" -> Particle3D.GlowMode.BLOOM;
//            case "Bloom Sample" -> Particle3D.GlowMode.BLOOM_SAMPLE;
//            default -> Particle3D.GlowMode.BOTH;
//        };
//        p.setGlowMode(gMode);
//
//
//        p.setGlowIntensity(glowIntensity.getValue());
//
//        particlesList.add(p);
//    }
//
//    @SubscribeEvent
//    public void onRender3D(WorldRenderEvent e) {
//        if (e.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) return;
//        if (particlesList.isEmpty()) return;
//
//        PoseStack stack = e.getStack();
//        MultiBufferSource.BufferSource immediate = mc.renderBuffers().bufferSource();
//
//        float radius = glowRadius.getValue();
//
//        for (Particle3D p : particlesList) {
//            p.render(stack, immediate, radius, e.getPartialTicks());
//        }
//
//        immediate.endBatch();
//    }
//}
