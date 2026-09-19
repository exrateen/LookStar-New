package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.player.PlayerAttackEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.impl.visual.particles.ParticleManager;
import dev.lookstar.client.module.impl.visual.particles.ParticleSettings;
import dev.lookstar.client.module.impl.visual.particles.ParticleSpawner;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.MultiBooleanSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;

import java.awt.*;
import java.util.Arrays;

@ModuleMetadata(name = "HitParticles", description = "Создает 3D-частицы при ударе по цели", category = ModuleCategory.VISUAL)
public class HitParticlesModule extends ClientModule {

    public final MultiBooleanSetting particleTypes = new MultiBooleanSetting("Типы частиц", Arrays.asList("Звезда", "Куб"), "Звезда", "3D Кубы", "Корона", "Куб", "Доллар", "Сердце", "Молния", "Линия", "Ромб", "Снежинка", "Звезда 2", "Звезда 3", "Альт Звезда", "Треугольник", "Герб", "Куб 2", "Мёртвый", "Свечение", "Флэр", "Свет", "Магия", "Магия 2", "Спарк", "Спарк 2", "Символ", "След 1", "След 2", "Твист 1", "Твист 2", "Снег сумка", "Снег взрыв", "Снег лом").setExclusive("Рандом");
    public final ModeSetting glowMode = new ModeSetting("Свечение", "Bloom Sample", "Bloom", "Bloom Sample", "Оба");
    public final NumberSetting glowRadius = new NumberSetting("Радиус свечения", 0.0, 7.5, 20.0);
    public final NumberSetting glowIntensity = new NumberSetting("Яркость свечения", 0.0, 1.0, 5.0);
    public final BooleanSetting physics = new BooleanSetting("Физика", true);
    public final NumberSetting amount = new NumberSetting("Количество", 1, 20, 40);
    public final NumberSetting spread = new NumberSetting("Разброс", 0.1, 1.0, 3.0);
    public final NumberSetting speed = new NumberSetting("Скорость", 0.1, 1.0, 3.0);
    public final NumberSetting lifeTime = new NumberSetting("Время жизни", 0.5, 2.5, 10.0);
    public final NumberSetting size = new NumberSetting("Размер", 0.1, 0.6, 1.5);
    public final BooleanSetting randomColor = new BooleanSetting("Рандомный цвет", false);
    public final ColorSetting color = new ColorSetting("Цвет", new Color(255, 255, 255));

    private final ParticleManager manager = new ParticleManager();
    private final ParticleSpawner spawner;

    public HitParticlesModule() {
        addSettings(particleTypes, physics, glowMode, glowRadius, glowIntensity, amount, spread, speed, lifeTime, size, randomColor, color);
        this.spawner = new ParticleSpawner(new ParticleSettings(particleTypes, physics, glowMode, glowIntensity, spread, speed, lifeTime, size, randomColor, color), manager);
    }

    @Override
    public void onDisable() {
        manager.clear();
        super.onDisable();
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent e) {
        if (mc.player == null || mc.level == null) return;
        manager.tickUpdate();
    }

    @SubscribeEvent
    public void onAttack(PlayerAttackEvent e) {
        if (e.getTarget() == null) return;
        spawner.handleAttack(e.getTarget(), (int) amount.getValue());
    }

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent e) {
        if (e.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) return;
        manager.renderAll(e.getStack(), mc.renderBuffers().bufferSource(), glowRadius.getValue(), e.getPartialTicks());
    }
}
