# AGENTS.md

## Проект
LookStar — клиентский (client-only) Fabric-мод для Minecraft 1.21.11, Java 21, Loom 1.17.x. Официальные маппинги Mojang (`loom.officialMojangMappings()`): имена классов/методов MC — Mojang, не Yarn. Код — только `dev.lookstar.client.*`; точка входа `dev.lookstar.client.LookStarClient`, main-entrypoint нет.

## Команды
- Сборка: `gradlew build` → jar в `build/libs/`.
- Запуск в игре: `gradlew runClient` (dev-окружение в `run/`).
- Тестов нет (`src/test` отсутствует); проверка = компиляция + запуск клиента.

## Конфиги версий
- Версии MC/лоадера/лоома/Java — в `gradle/libs.versions.toml`; mod id/name/version — в `gradle.properties`.
- `src/main/resources/fabric.mod.json` — шаблон: `${...}` раскрываются в `processResources`. Версии там не хардкодить.

## Модули
- Регистрация автоматическая (ASM-скан jar при старте): класс в `dev.lookstar.client.module.impl` (HUD — `dev.lookstar.client.hud.elements`) с `@ModuleMetadata(name, description, category)`, наследник `ClientModule`, конструктор без аргументов. Ручных списков нет.
- Имя модуля уникально (case-insensitive) — дубликат валит клиент при старте.
- Модули авто-отключаются вне разрешённых серверов: `ModuleVisibilityRule` (серверные группы FunTime/HollyWorld в `util/server`).

## Миксины
- Два конфига: `lookstar.mixins.json` (общие, пакет `mixin/common`) и `lookstar.client.mixins.json` (клиентские, `mixin/client`). Новый миксин добавлять в соответствующий JSON.
- Логика миксинов живёт в hook-классах `dev.lookstar.client.hooks.*Hooks` (один класс на целевой vanilla-класс): миксин — только аннотации инъекций, `@Shadow`/`@Local`, касты и пересылка параметров; всю логику, включая одиночные посты событий, переносить в Hooks, как и применение `CallbackInfo`/`CallbackInfoReturnable` — сам `ci`/`cir` передавать в Hooks, там вызывать `ci.cancel()` и `cir.setReturnValue` (у `@WrapOperation` в Hooks передаётся `Operation`). Ветвления и if-обёртки вида `if (Hooks.foo()) ci.cancel()` в теле миксина оставлять нельзя.
- `LookStarMixinPlugin` отключает отдельные миксины при детекте Lunar/LabyMod (`MIXIN_RULES`) — миксин из этого списка не должен быть критичен для работы мода.
- Access widener: `src/main/resources/lookstar.accesswidener`.

## События
- Собственный `EventBus` + `@SubscribeEvent`; включённый модуль подписан на шину, выключенный — отписан (`setState`/`onEnable`/`onDisable`). Миксины постят события через классы `dev.lookstar.client.event.payload.*`.

## Локализация
- Формат `.lang` (не vanilla .json): `assets/lookstar/lang/en_us.lang` и `ru_ru.lang`.
- Набор ключей должен быть идентичен в обоих файлах — новый ключ добавлять сразу в оба.
- Ключи `lookstar.setting.*`, `lookstar.value.*`, `lookstar.module.<ascii-slug>.desc` — перевод по `translatePresent`: нет перевода → текст из кода.
- Кодировка — UTF-8 (в коде и ресурсах много кириллицы).

## Стиль кода (обязательно)
- Никогда не оставлять комментарии в коде.
- Где нужно, проставлять аннотации (`@NonNull`/`@Nullable` из `org.jspecify.annotations` и т.п.), чтобы в написанном коде не было жёлтых предупреждений IDE.
- Использовать API современного JDK (25), а не идиомы Java 8-эпохи: `Math.clamp` вместо ручных `min`/`max`-ограничений, switch-выражения, pattern matching, `List.of`/`Map.of`, `Optional.isEmpty`, `Stream.toList` и т.п.
- Не дублировать стандартную библиотеку: перед написанием своей утилиты (ограничение значения, join/split, копирование файла и т.д.) сперва искать готовый метод JDK, потом — утилиты проекта.

## Репо и окружение
- `run/` — runtime запуска; содержит реальные данные аккаунтов (`run/_IAS_ACCOUNTS_DO_NOT_SEND_TO_ANYONE`) — не коммитить, не читать, не пересылать.
- `Fixes` (файл без расширения в корне) — бэклог задач.
- `.github/` в .gitignore: workflow `build-media.yml` (сборка Rust-крейта `native/lookstar-media`, которого в этом репо нет) — локальный.
- `build/`, `.gradle/`, `.idea/`, `run/` раньше были закоммичены; в `git status` могут висеть их удаления — не восстанавливать.
- `libs/` — локальные jar (`flatDir`); `discord-rpc` и `media-player-info` вложены в jar мода через `include`.
- Пакет `dev.redstones.mediaplayerinfo` — вендоренная правленая библиотека, не трогать без задачи.
