package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.event.payload.sounds.SoundPlayEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.Map;

@ModuleMetadata(
        name = "SoundController",
        description = "Регулирует громкость выбранных игровых звуков и убирает спам звуков",
        category = ModuleCategory.UTILITIES
)
public class SoundControllerModule extends ClientModule {

    // Все настройки из обеих версий
    public final NumberSetting fireworkVolume = new NumberSetting("Фейерверк", 0.0, 100.0, 100.0);
    public final NumberSetting fireVolume = new NumberSetting("Огонь", 0.0, 100.0, 100.0);
    public final NumberSetting expThrowVolume = new NumberSetting("Бросок опыта", 0.0, 100.0, 100.0);
    public final NumberSetting expBreakVolume = new NumberSetting("Разбивание опыта", 0.0, 100.0, 100.0);
    public final NumberSetting expPickupVolume = new NumberSetting("Подбор опыта", 0.0, 100.0, 100.0);    public final NumberSetting tridentVolume = new NumberSetting("Трезубец", 0.0, 100.0, 100.0);
    public final NumberSetting fishingBobberVolume = new NumberSetting("Удочка", 0.0, 100.0, 100.0);
    public final NumberSetting goatHornVolume = new NumberSetting("Рог", 0.0, 100.0, 100.0);
    public final NumberSetting hitVolume = new NumberSetting("Звук удара", 0.0, 100.0, 100.0);
    public final NumberSetting critVolume = new NumberSetting("Звук крита", 0.0, 100.0, 100.0);
    public final NumberSetting splashVolume = new NumberSetting("Сплеш", 0.0, 100.0, 100.0);
    public final NumberSetting funtimeCritVolume = new NumberSetting("Крит FunTime", 0.0, 100.0, 100.0);
    public final NumberSetting witherVolume = new NumberSetting("Звук иссушения", 0.0, 100.0, 100.0);
    public final NumberSetting wardenVolume = new NumberSetting("Варден", 0.0, 100.0, 100.0);

    private static final long DUPLICATE_WINDOW_MS = 60L;
    private static final long CACHE_LIFETIME_MS = 1500L;
    private static final Map<String, Long> recentSounds = new HashMap<>();

    // Карта для быстрого O(1) поиска точных совпадений
    private final Map<String, NumberSetting> exactSoundBindings = new HashMap<>();

    public SoundControllerModule() {
        this.addSettings(
                fireworkVolume, fireVolume, expThrowVolume,expBreakVolume,expPickupVolume, tridentVolume,
                fishingBobberVolume, goatHornVolume, hitVolume, critVolume,
                splashVolume, funtimeCritVolume, witherVolume, wardenVolume
        );

        // 1. Точные ванильные маппинги
        exactSoundBindings.put("minecraft:entity.firework_rocket.launch", fireworkVolume);
        exactSoundBindings.put("minecraft:entity.firework_rocket.blast", fireworkVolume);
        exactSoundBindings.put("minecraft:entity.firework_rocket.large_blast", fireworkVolume);

        exactSoundBindings.put("minecraft:entity.experience_bottle.throw", expThrowVolume);
        exactSoundBindings.put("minecraft:entity.splash_potion.break", expBreakVolume);
        exactSoundBindings.put("minecraft:entity.experience_orb.pickup", expPickupVolume);

        exactSoundBindings.put("minecraft:item.trident.return", tridentVolume);
        exactSoundBindings.put("minecraft:item.trident.hit_ground", tridentVolume);
        exactSoundBindings.put("minecraft:item.trident.hit", tridentVolume);
        exactSoundBindings.put("minecraft:item.trident.throw", tridentVolume);
        exactSoundBindings.put("minecraft:item.trident.riptide_1", tridentVolume);
        exactSoundBindings.put("minecraft:item.trident.riptide_2", tridentVolume);
        exactSoundBindings.put("minecraft:item.trident.riptide_3", tridentVolume);
        exactSoundBindings.put("minecraft:block.beacon.deactivate", tridentVolume);

        exactSoundBindings.put("minecraft:entity.fishing_bobber.throw", fishingBobberVolume);
        exactSoundBindings.put("minecraft:entity.fishing_bobber.retrieve", fishingBobberVolume);
        exactSoundBindings.put("minecraft:entity.fishing_bobber.splash", fishingBobberVolume);

        exactSoundBindings.put("minecraft:entity.player.attack.sweep", hitVolume);
        exactSoundBindings.put("minecraft:entity.player.attack.strong", hitVolume);
        exactSoundBindings.put("minecraft:entity.player.attack.weak", hitVolume);

        exactSoundBindings.put("minecraft:entity.generic.splash", splashVolume);
        exactSoundBindings.put("minecraft:entity.player.splash", splashVolume);

        exactSoundBindings.put("minecraft:entity.player.attack.crit", critVolume);
        exactSoundBindings.put("minecraft:entity.player.levelup", funtimeCritVolume);

// Добавленные звуки Вардена
        exactSoundBindings.put("minecraft:entity.warden.agitated", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.ambient", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.angry", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.attack_impact", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.death", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.dig", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.emerge", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.heartbeat", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.hurt", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.listening", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.listening_angry", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.nearby_close", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.nearby_closer", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.nearby_closest", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.roar", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.sniff", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.sonic_boom", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.sonic_charge", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.step", wardenVolume);
        exactSoundBindings.put("minecraft:entity.warden.tendril_clicks", wardenVolume);
    }

    @Override
    public void onEnable() {
        recentSounds.clear();
        super.onEnable();
    }

    @Override
    public void onDisable() {
        recentSounds.clear();
        super.onDisable();
    }

    @SubscribeEvent
    public void onSoundPlay(SoundPlayEvent event) {
        if (!this.isState()) return;

        SoundInstance sound = event.getSound();
        if (sound == null) return;

        // Получаем множитель громкости (от 0.0 до 1.0)
        Float multiplier = getVolumeMultiplier(sound.getIdentifier());

        if (multiplier != null) {
            if (multiplier <= 0.0f) {
                event.cancel();
                return;
            }

            float currentVolume = 1.0f;
            try {
                if (sound.getSound() != null) {
                    currentVolume = sound.getVolume();
                }
            } catch (NullPointerException ignored) {
                // Защита от сырых звуков в Майнкрафте
            }

            float finalVolume = currentVolume * multiplier;

            if (finalVolume <= 0.001f) {
                event.cancel();
                return; // Если отменили, дальше проверять на антиспам не нужно
            } else {
                event.setVolume(finalVolume);
            }
        }

        // Антиспам дубликатов звуков
        if (!event.isCancelled() && shouldCancelSound(sound)) {
            event.cancel();
        }
    }

    private Float getVolumeMultiplier(Identifier identifier) {
        if (identifier == null) return null;

        String soundKey = identifier.toString().toLowerCase();
        String path = identifier.getPath().toLowerCase();

        // Сначала ищем быстрое точное совпадение в Мапе
        NumberSetting exactSetting = exactSoundBindings.get(soundKey);
        if (exactSetting != null) {
            return exactSetting.getValue() / 100.0f;
        }

        // Если точного совпадения нет, ищем по вхождениям (для динамических/модовых/серверных звуков)
        if (path.contains("firework_rocket")) return fireworkVolume.getValue() / 100.0f;
        if (path.startsWith("block.fire") || path.contains(".fire")) return fireVolume.getValue() / 100.0f;
        if (path.contains("experience_bottle.throw")) return expThrowVolume.getValue() / 100.0f;
        if (path.contains("splash_potion.break")) return expBreakVolume.getValue() / 100.0f;
        if (path.contains("experience_orb")) return expPickupVolume.getValue() / 100.0f;
        if (path.contains("trident")) return tridentVolume.getValue() / 100.0f;
        if (path.contains("fishing_bobber")) return fishingBobberVolume.getValue() / 100.0f;
        if (path.contains("goat_horn") || path.contains("horn")) return goatHornVolume.getValue() / 100.0f;
        if (path.contains("warden")) return wardenVolume.getValue() / 100.0f;

        // Кастомные проверки для FunTime / Специфики Иссушителя
        if (path.contains("entity.wither") || path.contains("wither_skeleton")) {
            return witherVolume.getValue() / 100.0f;
        }
        if (path.contains("wither")) {
            // Если в пути есть "wither", но это не ванильный энтити (например, кастомный крит сервера)
            return funtimeCritVolume.getValue() / 100.0f;
        }

        return null;
    }

    private boolean shouldCancelSound(SoundInstance sound) {
        if (sound == null || sound.getSound() == null) {
            return false;
        }

        SoundSource source = sound.getSource();
        if (source == SoundSource.MUSIC || source == SoundSource.RECORDS) {
            return false;
        }

        try {
            if (sound.getVolume() <= 0.0f) {
                return false;
            }
        } catch (NullPointerException e) {
            return false;
        }

        long now = System.currentTimeMillis();
        String key = buildSoundKey(sound);

        Long lastTime = recentSounds.put(key, now);
        pruneCache(now);

        return lastTime != null && (now - lastTime) <= DUPLICATE_WINDOW_MS;
    }

    private String buildSoundKey(SoundInstance sound) {
        long x = Math.round(sound.getX() * 4.0);
        long y = Math.round(sound.getY() * 4.0);
        long z = Math.round(sound.getZ() * 4.0);
        int vol = Math.round(sound.getVolume() * 100.0f);
        int pitch = Math.round(sound.getPitch() * 100.0f);

        return sound.getIdentifier() + "|" + sound.getSource().getName() + "|" + x + "|" + y + "|" + z + "|" + vol + "|" + pitch;
    }

    private void pruneCache(long now) {
        if (recentSounds.size() < 256) return;
        recentSounds.values().removeIf(time -> (now - time) > CACHE_LIFETIME_MS);
    }
}

//package dev.lookstar.client.module.impl.utilities;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.NumberSetting;
//import dev.lookstar.client.event.payload.sounds.SoundPlayEvent;
//import net.minecraft.resources.Identifier;
//import net.minecraft.client.resources.sounds.SoundInstance;
//import net.minecraft.sounds.SoundSource;
//
//import java.util.HashMap;
//import java.util.Map;
//
//@ModuleMetadata(name = "SoundController", description = "Регулирует громкость выбранных игровых звуков и убирает спам звуков", category = ModuleCategory.UTILITIES)
//public class SoundControllerModule extends ClientModule {
//
//    public final NumberSetting fireworkVolume = new NumberSetting("Фейерверк", 0.0, 100.0, 100.0);
//    public final NumberSetting expThrowVolume = new NumberSetting("Бросок опыта", 0.0, 100.0, 100.0);
//    public final NumberSetting expBreakVolume = new NumberSetting("Разбивание опыта", 0.0, 100.0, 100.0);
//    public final NumberSetting expPickupVolume = new NumberSetting("Подбор опыта", 0.0, 100.0, 100.0);
//    public final NumberSetting tridentVolume = new NumberSetting("Трезубец", 0.0, 100.0, 100.0);
//    public final NumberSetting fishingBobberVolume = new NumberSetting("Удочка", 0.0, 100.0, 100.0);
//    public final NumberSetting hitVolume = new NumberSetting("Звук удара", 0.0, 100.0, 100.0);
//    public final NumberSetting critVolume = new NumberSetting("Звук крита", 0.0, 100.0, 100.0);
//    public final NumberSetting splashVolume = new NumberSetting("Сплеш", 0.0, 100.0, 100.0);
//    public final NumberSetting funtimeCritVolume = new NumberSetting("Крит FunTime", 0.0, 100.0, 100.0);
//
//    private static final long DUPLICATE_WINDOW_MS = 60L;
//    private static final long CACHE_LIFETIME_MS = 1500L;
//    private static final Map<String, Long> recentSounds = new HashMap<>();
//
//    // Карта для быстрого поиска настроек по полному ID звука
//    private final Map<String, NumberSetting> soundBindings = new HashMap<>();
//
//    public SoundControllerModule() {
//        this.addSettings(
//                fireworkVolume, expThrowVolume, expBreakVolume, expPickupVolume,
//                tridentVolume, fishingBobberVolume, hitVolume, critVolume,
//                splashVolume, funtimeCritVolume
//        );
//
//        // Заполняем карту звуков точь-в-точь как в Pulse
//        soundBindings.put("minecraft:entity.firework_rocket.launch", fireworkVolume);
//
//        soundBindings.put("minecraft:entity.experience_bottle.throw", expThrowVolume);
//        soundBindings.put("minecraft:entity.splash_potion.break", expBreakVolume);
//        soundBindings.put("minecraft:entity.experience_orb.pickup", expPickupVolume);
//
//        soundBindings.put("minecraft:item.trident.return", tridentVolume);
//        soundBindings.put("minecraft:item.trident.hit_ground", tridentVolume);
//        soundBindings.put("minecraft:item.trident.hit", tridentVolume); // <- Теперь звук удара трезубца тоже регулируется
//        soundBindings.put("minecraft:item.trident.throw", tridentVolume);
//        soundBindings.put("minecraft:item.trident.riptide_1", tridentVolume);
//        soundBindings.put("minecraft:item.trident.riptide_2", tridentVolume);
//        soundBindings.put("minecraft:item.trident.riptide_3", tridentVolume);
//        soundBindings.put("minecraft:block.beacon.deactivate", tridentVolume);
//        soundBindings.put("minecraft:entity.fishing_bobber.throw", fishingBobberVolume); // <- Звук закидывания
//        soundBindings.put("minecraft:entity.fishing_bobber.retrieve", fishingBobberVolume);
//        soundBindings.put("minecraft:entity.fishing_bobber.splash", fishingBobberVolume);
//
//        soundBindings.put("minecraft:entity.player.attack.sweep", hitVolume);
//        soundBindings.put("minecraft:entity.player.attack.strong", hitVolume);
//        soundBindings.put("minecraft:entity.player.attack.weak", hitVolume);
//
//        soundBindings.put("minecraft:entity.generic.splash", splashVolume);
//        soundBindings.put("minecraft:entity.player.splash", splashVolume);
//
//        soundBindings.put("minecraft:entity.player.attack.crit", critVolume);
//        soundBindings.put("minecraft:entity.player.levelup", funtimeCritVolume);
//    }
//
//    @Override
//    public void onEnable() {
//        recentSounds.clear();
//        super.onEnable();
//    }
//
//    @Override
//    public void onDisable() {
//        recentSounds.clear();
//        super.onDisable();
//    }
//
//    @SubscribeEvent
//    public void onSoundPlay(SoundPlayEvent event) {
//        if (!this.isState()) return;
//
//        SoundInstance sound = event.getSound();
//        if (sound == null) return;
//
//        // Получаем множитель громкости на основе ID звука (от 0.0 до 1.0)
//        Float multiplier = getVolumeMultiplier(sound.getIdentifier());
//
//        if (multiplier != null) {
//            // Если ползунок в чите выставлен ровно на 0 — жестко дропаем звук через миксин
//            if (multiplier <= 0.0f) {
//                event.cancel();
//                return;
//            }
//
//            // Безопасно получаем текущую громкость звука.
//            // Если Майнкрафт еще не успел проинициализировать внутреннее поле 'sound',
//            // sound.getVolume() выбросит NPE. Ловим его, чтобы не кикало из игры.
//            float currentVolume = 1.0f;
//            try {
//                if (sound.getSound() != null) {
//                    currentVolume = sound.getVolume();
//                }
//            } catch (NullPointerException e) {
//                // Если внутри ванильного getVolume() упал NPE — звук еще «сырой»,
//                // мы не можем узнать его громкость, но можем принудительно установить ее
//            }
//
//            // Рассчитываем новую громкость
//            float finalVolume = currentVolume * multiplier;
//
//            if (finalVolume <= 0.001f) {
//                event.cancel();
//            } else {
//                // Вызываем твой рабочий сеттер, который через Аксессор меняет volume прямо в памяти Майна
//                event.setVolume(finalVolume);
//            }
//        }
//
//        // Антиспам дубликатов (сработает только для тех звуков, которые мы не заглушили ползунками)
//        if (!event.isCancelled() && shouldCancelSound(sound)) {
//            event.cancel();
//        }
//    }
//
//    private Float getVolumeMultiplier(Identifier identifier) {
//        if (identifier == null) return null;
//
//        // Получаем полную строку sound ID (например, "minecraft:entity.player.attack.crit")
//        String soundKey = identifier.toString().toLowerCase();
//
//        NumberSetting setting = soundBindings.get(soundKey);
//        if (setting != null) {
//            return setting.getValue() / 100.0f;
//        }
//
//        return null;
//    }
//
//    private boolean shouldCancelSound(SoundInstance sound) {
//        // ЖЕСТКАЯ ПРОВЕРКА: Проверяем не только сам sound, но и то, загружен ли внутренний ванильный звук.
//        // Если sound.getSound() == null, то вызов sound.getVolume() вызовет NullPointerException
//        if (sound == null || sound.getSound() == null) {
//            return false;
//        }
//
//        SoundSource source = sound.getSource();
//        if (source == SoundSource.MUSIC || source == SoundSource.RECORDS) {
//            return false;
//        }
//
//        try {
//            if (sound.getVolume() <= 0.0f) {
//                return false;
//            }
//        } catch (NullPointerException e) {
//            // На всякий случай делаем двойной сейв, если обфускация в кастомной среде подкинет сюрприз
//            return false;
//        }
//
//        long now = System.currentTimeMillis();
//        String key = buildSoundKey(sound);
//
//        Long lastTime = recentSounds.put(key, now);
//        pruneCache(now);
//
//        return lastTime != null && (now - lastTime) <= DUPLICATE_WINDOW_MS;
//    }
//
//    private String buildSoundKey(SoundInstance sound) {
//        long x = Math.round(sound.getX() * 4.0);
//        long y = Math.round(sound.getY() * 4.0);
//        long z = Math.round(sound.getZ() * 4.0);
//        int vol = Math.round(sound.getVolume() * 100.0f);
//        int pitch = Math.round(sound.getPitch() * 100.0f);
//
//        return sound.getIdentifier() + "|" + sound.getSource().getName() + "|" + x + "|" + y + "|" + z + "|" + vol + "|" + pitch;
//    }
//
//    private void pruneCache(long now) {
//        if (recentSounds.size() < 256) return;
//        recentSounds.values().removeIf(time -> (now - time) > CACHE_LIFETIME_MS);
//    }
//}
//
////package dev.lookstar.client.module.impl.utilities;
////
////import dev.lookstar.client.event.SubscribeEvent;
////import dev.lookstar.client.module.api.ClientModule;
////import dev.lookstar.client.module.api.ModuleCategory;
////import dev.lookstar.client.module.api.ModuleMetadata;
////import dev.lookstar.client.module.setting.impl.NumberSetting;
////import dev.lookstar.client.event.payload.sounds.SoundPlayEvent;
////import net.minecraft.resources.Identifier;
////import net.minecraft.world.entity.Entity;
////import net.minecraft.world.entity.LivingEntity;
////import net.minecraft.world.item.Items;
////import net.minecraft.client.resources.sounds.SoundInstance;
////import net.minecraft.sounds.SoundSource;
////
////import java.util.HashMap;
////import java.util.Map;
////
////// Аннотируем модуль метаданными в твоем стиле
////@ModuleMetadata(name = "SoundController", description = "Регулирует громкость выбранных игровых звуков и убирает спам звуков", category = ModuleCategory.UTILITIES)
////public class SoundControllerModule extends ClientModule {
////
////    // Передаем аргументы по твоему конструктору: (Имя, Мин, Текущее, Макс)
////    public final NumberSetting fireworkVolume = new NumberSetting("Фейерверк", 0.0, 100.0, 100.0);
////    public final NumberSetting fireVolume = new NumberSetting("Огонь", 0.0, 100.0, 100.0);
////    public final NumberSetting expOrbVolume = new NumberSetting("Пузырек опыта", 0.0, 100.0, 100.0);
////    public final NumberSetting tridentVolume = new NumberSetting("Трезубец", 0.0, 100.0, 100.0);
////    public final NumberSetting fishingBobberVolume = new NumberSetting("Удочка", 0.0, 100.0, 100.0);
////    public final NumberSetting goatHornVolume = new NumberSetting("Рог", 0.0, 100.0, 100.0);
////    public final NumberSetting critSoundVolume = new NumberSetting("Звук крита", 0.0, 100.0, 100.0);
////    public final NumberSetting funtimeCritVolume = new NumberSetting("Крит Funtime", 0.0, 100.0, 100.0);
////    public final NumberSetting witherVolume = new NumberSetting("Звук иссушения", 0.0, 100.0, 100.0);
////    public final NumberSetting wardenVolume = new NumberSetting("Варден", 0.0, 100.0, 100.0);
////
////    private static final long DUPLICATE_WINDOW_MS = 60L;
////    private static final long CACHE_LIFETIME_MS = 1500L;
////    private static final Map<String, Long> recentSounds = new HashMap<>();
////
////    public SoundControllerModule() {
////        // Регистрируем все настройки в твоем движке
////        this.addSettings(
////                fireworkVolume, fireVolume, expOrbVolume, tridentVolume,
////                fishingBobberVolume, goatHornVolume, critSoundVolume,
////                funtimeCritVolume, witherVolume, wardenVolume
////        );
////    }
////
////    @SubscribeEvent
////    public void onSoundPlay(SoundPlayEvent event) {
////        if (!this.isState()) return;
////
////        SoundInstance sound = event.getSound();
////
////        if (shouldCancelSound(sound)) {
////            event.cancel();
////            return;
////        }
////
////        Float multiplier = getVolumeMultiplier(sound.getIdentifier());
////        if (multiplier != null) {
////            float finalVolume = sound.getVolume() * Math.max(0.0f, multiplier);
////
////            if (finalVolume <= 0.001f) {
////                event.cancel();
////            } else {
////                event.setVolume(finalVolume);
////            }
////        }
////    }
////
////    private Float getVolumeMultiplier(Identifier identifier) {
////        if (identifier == null) return null;
////
////        String path = identifier.getPath().toLowerCase();
////
////        if (path.contains("firework_rocket")) {
////            return fireworkVolume.getValue() / 100.0f;
////        }
////        if (path.startsWith("block.fire")) {
////            return fireVolume.getValue() / 100.0f;
////        }
////
////        if (mc.level != null && path.contains("splash_potion.break")) {
////            for (Entity entity : mc.level.entitiesForRendering()) {
////                if (entity instanceof LivingEntity living && living.getMainHandItem().is(Items.EXPERIENCE_BOTTLE)) {
////                    return expOrbVolume.getValue() / 100.0f;
////                }
////            }
////        }
////
////        if (path.contains("experience_orb") || path.contains("experience_bottle")) {
////            return expOrbVolume.getValue() / 100.0f;
////        }
////        if (path.contains("trident")) {
////            return tridentVolume.getValue() / 100.0f;
////        }
////        if (path.contains("fishing_bobber")) {
////            return fishingBobberVolume.getValue() / 100.0f;
////        }
////        if (path.contains("goat_horn") || path.contains("horn")) {
////            return goatHornVolume.getValue() / 100.0f;
////        }
////        if (path.equals("entity.player.attack.crit")) {
////            return critSoundVolume.getValue() / 100.0f;
////        }
////        if (path.contains("entity.wither") || path.contains("wither_skeleton")) {
////            return witherVolume.getValue() / 100.0f;
////        }
////        if (path.contains("wither")) {
////            return funtimeCritVolume.getValue() / 100.0f;
////        }
////        if (path.contains("warden")) {
////            return wardenVolume.getValue() / 100.0f;
////        }
////
////        return null;
////    }
////
////    private boolean shouldCancelSound(SoundInstance sound) {
////        if (sound == null) {
////            return false;
////        } else {
////            sound.getIdentifier();
////        }
////
////        SoundSource source = sound.getSource();
////        if (source == SoundSource.MUSIC || source == SoundSource.RECORDS) {
////            return false;
////        }
////
////        if (sound.getVolume() <= 0.0f) {
////            return false;
////        }
////
////        long now = System.currentTimeMillis();
////        String key = buildSoundKey(sound);
////
////        Long lastTime = recentSounds.put(key, now);
////        pruneCache(now);
////
////        return lastTime != null && (now - lastTime) <= DUPLICATE_WINDOW_MS;
////    }
////
////    private String buildSoundKey(SoundInstance sound) {
////        long x = Math.round(sound.getX() * 4.0);
////        long y = Math.round(sound.getY() * 4.0);
////        long z = Math.round(sound.getZ() * 4.0);
////        int vol = Math.round(sound.getVolume() * 100.0f);
////        int pitch = Math.round(sound.getPitch() * 100.0f);
////
////        return sound.getIdentifier() + "|" + sound.getSource().getName() + "|" + x + "|" + y + "|" + z + "|" + vol + "|" + pitch;
////    }
////
////    private void pruneCache(long now) {
////        if (recentSounds.size() < 256) return;
////        recentSounds.values().removeIf(time -> (now - time) > CACHE_LIFETIME_MS);
////    }
////}