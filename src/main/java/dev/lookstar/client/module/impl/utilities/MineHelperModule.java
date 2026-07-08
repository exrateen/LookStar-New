package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.player.BlockDamageEvent;
import dev.lookstar.client.mixin.client.BossHealthOverlayAccessor;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ModuleMetadata(
        name = "MineHelper",
        description = "Помощник на шахте (отслеживание боссбаров и защита кирки)",
        category = ModuleCategory.UTILITIES
)
public class MineHelperModule extends ClientModule {

    private static final UUID BOSS_BAR_UUID = UUID.randomUUID();
    private static final Pattern TIME_COLON_PATTERN = Pattern.compile("(\\d{1,2}):(\\d{2})");
    private static final Pattern TIME_WORD_PATTERN = Pattern.compile("(\\d{1,2})\\s*мин\\.?\\s*(\\d{1,2})\\s*сек\\.?", Pattern.CASE_INSENSITIVE);

    public final BooleanSetting playSoundSetting = new BooleanSetting("Проигрывать звук", true);
    public final NumberSetting soundTimeSetting = new NumberSetting("Время", 1.0, 10.0, 15.0);
    public final BooleanSetting repeatSoundSetting = new BooleanSetting("Повторять", false);

    public final BooleanSetting savePickaxeSetting = new BooleanSetting("Сохранять кирку", true);
    public final NumberSetting minDurabilitySetting = new NumberSetting("Мин. прочность", 1.0, 30.0, 250.0);

    private LerpingBossEvent mineBossBar;
    private boolean soundPlayed;
    private final Minecraft mc = Minecraft.getInstance();

    public MineHelperModule() {
        this.addSettings(
                playSoundSetting, soundTimeSetting, repeatSoundSetting,
                savePickaxeSetting, minDurabilitySetting
        );
    }

    @Override
    public void onDisable() {
        this.clearBossBar();
        super.onDisable();
    }

    @SubscribeEvent
    public void onBlockDamage(BlockDamageEvent event) {
        if (!this.isState() || !this.savePickaxeSetting.isEnabled() || mc.player == null) {
            return;
        }

        ItemStack mainHandStack = mc.player.getMainHandItem();

        // Просто отменяем событие, не давая ломать блоки, если прочность на исходе
        if (this.isPickaxeLowDurability(mainHandStack)) {
            event.setCancelled(true);
        }
    }

    @SubscribeEvent
    public void onClientTick(ClientTickEvent event) {
        if (mc.player == null || mc.level == null || !this.isState()) {
            return;
        }

        String mineType = null;
        String timeString = null;

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof ArmorStand armorStand)) continue;

            Component displayName = armorStand.getCustomName();
            if (displayName == null) continue;

            String rawText = displayName.getString().trim();
            if (rawText.isEmpty()) continue;

            String lowerText = rawText.toLowerCase(Locale.ROOT);
            String foundType = parseMineType(rawText, lowerText);

            if (foundType != null) {
                mineType = foundType;
            }

            String foundTime = extractTimeString(rawText, lowerText);
            if (foundTime != null) {
                timeString = foundTime;
            }
        }

        if (mineType == null || timeString == null) {
            this.clearBossBar();
            return;
        }

        int totalSeconds = this.parseTimeToSeconds(timeString);
        if (totalSeconds <= 0) {
            this.clearBossBar();
            return;
        }

        float progress = Math.min((float) totalSeconds / 180.0f, 1.0f);

        if (this.playSoundSetting.isEnabled()) {
            float alertTime = this.soundTimeSetting.getValue();
            if ((float) totalSeconds < alertTime && !this.soundPlayed) {
                mc.player.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f, 1.0f);
                this.soundPlayed = true;
            } else if ((float) totalSeconds >= alertTime && this.soundPlayed && this.repeatSoundSetting.isEnabled()) {
                this.soundPlayed = false;
            }
        }

        this.updateBossBar(mineType, timeString, progress);
    }

    private boolean isPickaxeLowDurability(ItemStack itemStack) {
        if (itemStack == null || itemStack.isEmpty() || !itemStack.isDamageableItem()) {
            return false;
        }

        if (!itemStack.is(net.minecraft.tags.ItemTags.PICKAXES)) {
            return false;
        }

        int remaining = itemStack.getMaxDamage() - itemStack.getDamageValue();
        return remaining <= Math.round(this.minDurabilitySetting.getValue());
    }

    private String parseMineType(String text, String lowerText) {
        if (lowerText.contains("следующая") && text.contains(":")) {
            String[] split = text.split(":");
            if (split.length > 1 && !split[split.length - 1].trim().isEmpty()) {
                return split[split.length - 1].trim();
            }
        }
        if (lowerText.contains("обычная")) return "Обычная";
        if (lowerText.contains("эпическая")) return "Эпическая";
        if (lowerText.contains("легендарная")) return "Легендарная";
        if (lowerText.contains("мифическая")) return "Мифическая";
        return null;
    }

    private ChatFormatting getMineFormatting(String mineType) {
        String lower = mineType.toLowerCase(Locale.ROOT);
        if (lower.contains("обычная")) return ChatFormatting.GREEN;
        if (lower.contains("эпическая")) return ChatFormatting.BLUE;
        if (lower.contains("легендарная")) return ChatFormatting.AQUA;
        if (lower.contains("мифическая")) return ChatFormatting.LIGHT_PURPLE;
        return ChatFormatting.WHITE;
    }

    private BossEvent.BossBarColor getMineBossBarColor(String mineType) {
        String lower = mineType.toLowerCase(Locale.ROOT);
        if (lower.contains("обычная")) return BossEvent.BossBarColor.GREEN;
        if (lower.contains("эпическая")) return BossEvent.BossBarColor.BLUE;
        if (lower.contains("легендарная")) return BossEvent.BossBarColor.PURPLE;
        if (lower.contains("мифическая")) return BossEvent.BossBarColor.PINK;
        return BossEvent.BossBarColor.WHITE;
    }

    private void updateBossBar(String mineType, String timeStr, float progress) {
        if (mc.player == null) return;

        BossHealthOverlay bossOverlay = mc.gui.getBossOverlay();
        Map<UUID, LerpingBossEvent> map = ((BossHealthOverlayAccessor) bossOverlay).getEvents();

        MutableComponent titleComponent = Component.literal("")
                .append(Component.literal("Шахта через ").withStyle(getMineFormatting(mineType)))
                .append(Component.literal(mineType).withStyle(getMineFormatting(mineType)))
                .append(Component.literal(" " + timeStr).withStyle(ChatFormatting.RESET));

        BossEvent.BossBarColor color = this.getMineBossBarColor(mineType);

        if (!map.containsKey(BOSS_BAR_UUID)) {
            this.mineBossBar = new LerpingBossEvent(
                    BOSS_BAR_UUID,
                    titleComponent,
                    progress,
                    color,
                    BossEvent.BossBarOverlay.PROGRESS,
                    false, false, false
            );
            map.put(BOSS_BAR_UUID, this.mineBossBar);
            return;
        }

        this.mineBossBar = map.get(BOSS_BAR_UUID);
        if (this.mineBossBar != null) {
            this.mineBossBar.setName(titleComponent);
            this.mineBossBar.setProgress(progress);
            this.mineBossBar.setColor(color);
        }
    }

    private int parseTimeToSeconds(String timeStr) {
        try {
            Matcher colonMatcher = TIME_COLON_PATTERN.matcher(timeStr);
            if (colonMatcher.find()) {
                int min = Integer.parseInt(colonMatcher.group(1));
                int sec = Integer.parseInt(colonMatcher.group(2));
                return min * 60 + sec;
            }
            Matcher wordMatcher = TIME_WORD_PATTERN.matcher(timeStr.toLowerCase(Locale.ROOT));
            if (wordMatcher.find()) {
                int min = Integer.parseInt(wordMatcher.group(1));
                int sec = Integer.parseInt(wordMatcher.group(2));
                return min * 60 + sec;
            }
        } catch (NumberFormatException ignored) {}
        return 0;
    }

    private String extractTimeString(String text, String lowerText) {
        Matcher colonMatcher = TIME_COLON_PATTERN.matcher(text);
        if (colonMatcher.find()) {
            return colonMatcher.group(1) + ":" + colonMatcher.group(2);
        }
        if ((lowerText.contains("осталось") || lowerText.contains("обновление через")) && lowerText.contains("мин")) {
            Matcher wordMatcher = TIME_WORD_PATTERN.matcher(lowerText);
            if (wordMatcher.find()) {
                return wordMatcher.group(1) + " мин. " + wordMatcher.group(2) + " сек.";
            }
        }
        return null;
    }

    public void clearBossBar() {
        if (mc.player == null) return;
        BossHealthOverlay bossOverlay = mc.gui.getBossOverlay();
        Map<UUID, LerpingBossEvent> map = ((BossHealthOverlayAccessor) bossOverlay).getEvents();
        map.remove(BOSS_BAR_UUID);
        this.soundPlayed = false;
        this.mineBossBar = null;
    }
}

//package dev.lookstar.client.module.impl.utilities;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.game.ClientTickEvent;
//import dev.lookstar.client.event.payload.player.BlockDamageEvent;
//import dev.lookstar.client.mixin.client.BossHealthOverlayAccessor;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.BooleanSetting;
//import dev.lookstar.client.module.setting.impl.ModeSetting;
//import dev.lookstar.client.module.setting.impl.NumberSetting;
//import net.minecraft.ChatFormatting;
//import net.minecraft.client.Minecraft;
//import net.minecraft.client.gui.components.BossHealthOverlay;
//import net.minecraft.client.gui.components.LerpingBossEvent;
//import net.minecraft.network.chat.Component;
//import net.minecraft.network.chat.MutableComponent;
//import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
//import net.minecraft.world.BossEvent;
//import net.minecraft.world.entity.Entity;
//import net.minecraft.world.entity.decoration.ArmorStand;
//import net.minecraft.world.item.ItemStack;
//
//import java.util.Locale;
//import java.util.Map;
//import java.util.UUID;
//import java.util.regex.Matcher;
//import java.util.regex.Pattern;
//
//@ModuleMetadata(
//        name = "MineHelper",
//        description = "Помощник на шахте (отслеживание боссбаров и защита кирки)",
//        category = ModuleCategory.UTILITIES
//)
//public class MineHelperModule extends ClientModule {
//
//    private static final UUID BOSS_BAR_UUID = UUID.randomUUID();
//    private static final Pattern TIME_COLON_PATTERN = Pattern.compile("(\\d{1,2}):(\\d{2})");
//    private static final Pattern TIME_WORD_PATTERN = Pattern.compile("(\\d{1,2})\\s*мин\\.?\\s*(\\d{1,2})\\s*сек\\.?", Pattern.CASE_INSENSITIVE);
//
//    public final BooleanSetting playSoundSetting = new BooleanSetting("Проигрывать звук", true);
//    public final NumberSetting soundTimeSetting = new NumberSetting("Время", 1.0, 10.0, 15.0);
//    public final BooleanSetting repeatSoundSetting = new BooleanSetting("Повторять", false);
//
//    public final BooleanSetting savePickaxeSetting = new BooleanSetting("Сохранять кирку", true);
//    public final NumberSetting minDurabilitySetting = new NumberSetting("Мин. прочность", 1.0, 30.0, 250.0);
//    public final ModeSetting lowDurabilityActionSetting = new ModeSetting("Действие при низкой прочности", "Переключить слот", "Переключить слот");
//
//    private LerpingBossEvent mineBossBar;
//    private boolean soundPlayed;
//    private final Minecraft mc = Minecraft.getInstance();
//
//    public MineHelperModule() {
//        this.addSettings(
//                playSoundSetting, soundTimeSetting, repeatSoundSetting,
//                savePickaxeSetting, minDurabilitySetting, lowDurabilityActionSetting
//        );
//    }
//
//    @Override
//    public void onDisable() {
//        this.clearBossBar();
//        super.onDisable();
//    }
//
//    @SubscribeEvent
//    public void onBlockDamage(BlockDamageEvent event) {
//        // Вызываем готовый метод проверки и обработки. Если он вернул true, значит кирка при смерти и мы её спасли
//        if (this.checkAndHandleLowPickaxe()) {
//            event.setCancelled(true);
//        }
//    }
//
//    @SubscribeEvent
//    public void onClientTick(ClientTickEvent event) {
//        if (mc.player == null || mc.level == null || !this.isState()) {
//            return;
//        }
//
//        String mineType = null;
//        String timeString = null;
//
//        for (Entity entity : mc.level.entitiesForRendering()) {
//            if (!(entity instanceof ArmorStand armorStand)) continue;
//
//            Component displayName = armorStand.getCustomName();
//            if (displayName == null) continue;
//
//            String rawText = displayName.getString().trim();
//            if (rawText.isEmpty()) continue;
//
//            String lowerText = rawText.toLowerCase(Locale.ROOT);
//            String foundType = parseMineType(rawText, lowerText);
//
//            if (foundType != null) {
//                mineType = foundType;
//            }
//
//            String foundTime = extractTimeString(rawText, lowerText);
//            if (foundTime != null) {
//                timeString = foundTime;
//            }
//        }
//
//        if (mineType == null || timeString == null) {
//            this.clearBossBar();
//            return;
//        }
//
//        int totalSeconds = this.parseTimeToSeconds(timeString);
//        if (totalSeconds <= 0) {
//            this.clearBossBar();
//            return;
//        }
//
//        float progress = Math.min((float) totalSeconds / 180.0f, 1.0f);
//
//        if (this.playSoundSetting.isEnabled()) {
//            float alertTime = this.soundTimeSetting.getValue();
//            if ((float) totalSeconds < alertTime && !this.soundPlayed) {
//                mc.player.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f, 1.0f);
//                this.soundPlayed = true;
//            } else if ((float) totalSeconds >= alertTime && this.soundPlayed && this.repeatSoundSetting.isEnabled()) {
//                this.soundPlayed = false;
//            }
//        }
//
//        this.updateBossBar(mineType, timeString, progress);
//    }
//
//    private boolean isPickaxeLowDurability(ItemStack itemStack) {
//        if (itemStack == null || itemStack.isEmpty() || !itemStack.isDamageableItem()) {
//            return false;
//        }
//
//        if (!itemStack.is(net.minecraft.tags.ItemTags.PICKAXES)) {
//            return false;
//        }
//
//        int remaining = itemStack.getMaxDamage() - itemStack.getDamageValue();
//        return remaining <= Math.round(this.minDurabilitySetting.getValue());
//    }
//
//    private String parseMineType(String text, String lowerText) {
//        if (lowerText.contains("следующая") && text.contains(":")) {
//            String[] split = text.split(":");
//            if (split.length > 1 && !split[split.length - 1].trim().isEmpty()) {
//                return split[split.length - 1].trim();
//            }
//        }
//        if (lowerText.contains("обычная")) return "Обычная";
//        if (lowerText.contains("эпическая")) return "Эпическая";
//        if (lowerText.contains("легендарная")) return "Легендарная";
//        if (lowerText.contains("мифическая")) return "Мифическая";
//        return null;
//    }
//
//    private ChatFormatting getMineFormatting(String mineType) {
//        String lower = mineType.toLowerCase(Locale.ROOT);
//        if (lower.contains("обычная")) return ChatFormatting.GREEN;
//        if (lower.contains("эпическая")) return ChatFormatting.BLUE;
//        if (lower.contains("легендарная")) return ChatFormatting.AQUA;
//        if (lower.contains("мифическая")) return ChatFormatting.LIGHT_PURPLE;
//        return ChatFormatting.WHITE;
//    }
//
//    private BossEvent.BossBarColor getMineBossBarColor(String mineType) {
//        String lower = mineType.toLowerCase(Locale.ROOT);
//        if (lower.contains("обычная")) return BossEvent.BossBarColor.GREEN;
//        if (lower.contains("эпическая")) return BossEvent.BossBarColor.BLUE;
//        if (lower.contains("легендарная")) return BossEvent.BossBarColor.PURPLE;
//        if (lower.contains("мифическая")) return BossEvent.BossBarColor.PINK;
//        return BossEvent.BossBarColor.WHITE;
//    }
//
//    private void updateBossBar(String mineType, String timeStr, float progress) {
//        if (mc.player == null) return;
//
//        BossHealthOverlay bossOverlay = mc.gui.getBossOverlay();
//        Map<UUID, LerpingBossEvent> map = ((BossHealthOverlayAccessor) bossOverlay).getEvents();
//
//        MutableComponent titleComponent = Component.literal("")
//                .append(Component.literal("Шахта через ").withStyle(getMineFormatting(mineType)))
//                .append(Component.literal(mineType).withStyle(getMineFormatting(mineType)))
//                .append(Component.literal(" " + timeStr).withStyle(ChatFormatting.RESET));
//
//        BossEvent.BossBarColor color = this.getMineBossBarColor(mineType);
//
//        if (!map.containsKey(BOSS_BAR_UUID)) {
//            this.mineBossBar = new LerpingBossEvent(
//                    BOSS_BAR_UUID,
//                    titleComponent,
//                    progress,
//                    color,
//                    BossEvent.BossBarOverlay.PROGRESS,
//                    false, false, false
//            );
//            map.put(BOSS_BAR_UUID, this.mineBossBar);
//            return;
//        }
//
//        this.mineBossBar = map.get(BOSS_BAR_UUID);
//        if (this.mineBossBar != null) {
//            this.mineBossBar.setName(titleComponent);
//            this.mineBossBar.setProgress(progress);
//            this.mineBossBar.setColor(color);
//        }
//    }
//
//    private int parseTimeToSeconds(String timeStr) {
//        try {
//            Matcher colonMatcher = TIME_COLON_PATTERN.matcher(timeStr);
//            if (colonMatcher.find()) {
//                int min = Integer.parseInt(colonMatcher.group(1));
//                int sec = Integer.parseInt(colonMatcher.group(2));
//                return min * 60 + sec;
//            }
//            Matcher wordMatcher = TIME_WORD_PATTERN.matcher(timeStr.toLowerCase(Locale.ROOT));
//            if (wordMatcher.find()) {
//                int min = Integer.parseInt(wordMatcher.group(1));
//                int sec = Integer.parseInt(wordMatcher.group(2));
//                return min * 60 + sec;
//            }
//        } catch (NumberFormatException ignored) {}
//        return 0;
//    }
//
//    private String extractTimeString(String text, String lowerText) {
//        Matcher colonMatcher = TIME_COLON_PATTERN.matcher(text);
//        if (colonMatcher.find()) {
//            return colonMatcher.group(1) + ":" + colonMatcher.group(2);
//        }
//        if ((lowerText.contains("осталось") || lowerText.contains("обновление через")) && lowerText.contains("мин")) {
//            Matcher wordMatcher = TIME_WORD_PATTERN.matcher(lowerText);
//            if (wordMatcher.find()) {
//                return wordMatcher.group(1) + " мин. " + wordMatcher.group(2) + " сек.";
//            }
//        }
//        return null;
//    }
//
//    private void switchToNextPickaxe() {
//        if (mc.player == null) return;
//
//        int currentSlot = mc.player.getInventory().getSelectedSlot();
//        int bestSlot = -1;
//        int maxDurabilityFound = Math.round(this.minDurabilitySetting.getValue());
//        int firstEmptySlot = -1;
//        int firstAnyWeaponSlot = -1;
//
//        for (int i = 0; i < 9; ++i) {
//            if (i == currentSlot) continue;
//            ItemStack stack = mc.player.getInventory().getItem(i);
//            if (stack.isEmpty()) {
//                if (firstEmptySlot == -1) firstEmptySlot = i;
//                continue;
//            }
//
//            if (stack.is(net.minecraft.tags.ItemTags.PICKAXES) && stack.isDamageableItem()) {
//                int dur = stack.getMaxDamage() - stack.getDamageValue();
//                if (dur <= maxDurabilityFound) continue;
//                maxDurabilityFound = dur;
//                bestSlot = i;
//                continue;
//            }
//            if (firstAnyWeaponSlot == -1) firstAnyWeaponSlot = i;
//        }
//
//        int targetSlot = bestSlot != -1 ? bestSlot : (firstAnyWeaponSlot != -1 ? firstAnyWeaponSlot : firstEmptySlot);
//        if (targetSlot == -1 || targetSlot == currentSlot) {
//            return;
//        }
//
//        mc.player.getInventory().setSelectedSlot(targetSlot);
//
//        if (mc.getConnection() != null) {
//            mc.getConnection().send(new ServerboundSetCarriedItemPacket(targetSlot));
//        }
//    }
//
//    public void clearBossBar() {
//        if (mc.player == null) return;
//        BossHealthOverlay bossOverlay = mc.gui.getBossOverlay();
//        Map<UUID, LerpingBossEvent> map = ((BossHealthOverlayAccessor) bossOverlay).getEvents();
//        map.remove(BOSS_BAR_UUID);
//        this.soundPlayed = false;
//        this.mineBossBar = null;
//    }
//
//    public boolean checkAndHandleLowPickaxe() {
//        if (!this.isState() || !this.savePickaxeSetting.isEnabled() || mc.player == null || mc.gameMode == null) {
//            return false;
//        }
//        ItemStack mainHandStack = mc.player.getMainHandItem();
//        if (!this.isPickaxeLowDurability(mainHandStack)) {
//            return false;
//        }
//        if (this.lowDurabilityActionSetting.is("Переключить слот")) {
//            this.switchToNextPickaxe();
//        }
//        return true;
//    }
//}
//
////package dev.lookstar.client.module.impl.utilities;
////
////import dev.lookstar.client.event.SubscribeEvent;
////import dev.lookstar.client.event.payload.game.ClientTickEvent;
////import dev.lookstar.client.event.payload.player.BlockDamageEvent;
////import dev.lookstar.client.mixin.client.BossHealthOverlayAccessor;
////import dev.lookstar.client.module.api.ClientModule;
////import dev.lookstar.client.module.api.ModuleCategory;
////import dev.lookstar.client.module.api.ModuleMetadata;
////import dev.lookstar.client.module.setting.impl.BooleanSetting;
////import dev.lookstar.client.module.setting.impl.ModeSetting;
////import dev.lookstar.client.module.setting.impl.NumberSetting;
////import net.minecraft.ChatFormatting;
////import net.minecraft.client.Minecraft;
////import net.minecraft.client.gui.components.BossHealthOverlay;
////import net.minecraft.client.gui.components.LerpingBossEvent;
////import net.minecraft.network.chat.Component;
////import net.minecraft.network.chat.MutableComponent;
////import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
////import net.minecraft.world.BossEvent;
////import net.minecraft.world.entity.Entity;
////import net.minecraft.world.entity.decoration.ArmorStand;
////import net.minecraft.world.item.ItemStack;
////
////import java.util.Locale;
////import java.util.Map;
////import java.util.UUID;
////import java.util.regex.Matcher;
////import java.util.regex.Pattern;
////
////// Импортируй твой класс подписки на события (например, из библиотеки событий твоего клиента)
////// Предположим, у тебя используется аннотация @Subscribe или метод на ивентах.
////// Ниже пример интеграции с твоим ClientTickEvent.
////
////@ModuleMetadata(
////        name = "MineHelper",
////        description = "Помощник на шахте (отслеживание боссбаров и защита кирки)",
////        category = ModuleCategory.UTILITIES
////)
////public class MineHelperModule extends ClientModule {
////
////    private static final UUID BOSS_BAR_UUID = UUID.randomUUID();
////    private static final Pattern TIME_COLON_PATTERN = Pattern.compile("(\\d{1,2}):(\\d{2})");
////    private static final Pattern TIME_WORD_PATTERN = Pattern.compile("(\\d{1,2})\\s*мин\\.?\\s*(\\d{1,2})\\s*сек\\.?", Pattern.CASE_INSENSITIVE);
////
////    public final BooleanSetting playSoundSetting = new BooleanSetting("Проигрывать звук", true);
////    public final NumberSetting soundTimeSetting = new NumberSetting("Время", 1.0, 10.0, 15.0);
////    public final BooleanSetting repeatSoundSetting = new BooleanSetting("Повторять", false);
////
////    public final BooleanSetting savePickaxeSetting = new BooleanSetting("Сохранять кирку", true);
////    public final NumberSetting minDurabilitySetting = new NumberSetting("Мин. прочность", 1.0, 30.0, 250.0);
////    public final ModeSetting lowDurabilityActionSetting = new ModeSetting("Действие при низкой прочности", "Переключить слот", "Переключить слот");
////
////    private LerpingBossEvent mineBossBar;
////    private boolean soundPlayed;
////    private final Minecraft mc = Minecraft.getInstance();
////
////    public MineHelperModule() {
////        this.addSettings(
////                playSoundSetting, soundTimeSetting, repeatSoundSetting,
////                savePickaxeSetting, minDurabilitySetting, lowDurabilityActionSetting
////        );
////    }
////
////    @Override
////    public void onDisable() {
////        this.clearBossBar();
////        super.onDisable();
////    }
////
////    @SubscribeEvent
////    public void onBlockDamage(BlockDamageEvent event) {
////        if (!this.isState() || !this.savePickaxeSetting.isEnabled() || mc.player == null) {
////            return;
////        }
////
////        ItemStack mainHandStack = mc.player.getMainHandItem();
////
////        // Если прочность кирки критическая
////        if (this.isPickaxeLowDurability(mainHandStack)) {
////            if (this.lowDurabilityActionSetting.is("Переключить слот")) {
////                this.switchToNextPickaxe();
////            }
////            event.setCancelled(true);
////        }
////    }
////
////    @SubscribeEvent
////    public void onClientTick(ClientTickEvent event) {
////        if (mc.player == null || mc.level == null || !this.isState()) {
////            return;
////        }
////
////        String mineType = null;
////        String timeString = null;
////
////        for (Entity entity : mc.level.entitiesForRendering()) {
////            if (!(entity instanceof ArmorStand armorStand)) continue;
////
////            Component displayName = armorStand.getCustomName(); // Используем getCustomName(), он может быть null, проверка уместна
////            if (displayName == null) continue;
////
////            String rawText = displayName.getString().trim();
////            if (rawText.isEmpty()) continue;
////
////            String lowerText = rawText.toLowerCase(Locale.ROOT);
////            String foundType = parseMineType(rawText, lowerText);
////
////            if (foundType != null) {
////                mineType = foundType;
////            }
////
////            String foundTime = extractTimeString(rawText, lowerText);
////            if (foundTime != null) {
////                timeString = foundTime;
////            }
////        }
////
////        if (mineType == null || timeString == null) {
////            this.clearBossBar();
////            return;
////        }
////
////        int totalSeconds = this.parseTimeToSeconds(timeString);
////        if (totalSeconds <= 0) {
////            this.clearBossBar();
////            return;
////        }
////
////        float progress = Math.min((float) totalSeconds / 180.0f, 1.0f);
////
////        if (this.playSoundSetting.isEnabled()) {
////            float alertTime = this.soundTimeSetting.getValue();
////            if ((float) totalSeconds < alertTime && !this.soundPlayed) {
////                mc.player.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f, 1.0f);
////                this.soundPlayed = true;
////            } else if ((float) totalSeconds >= alertTime && this.soundPlayed && this.repeatSoundSetting.isEnabled()) {
////                this.soundPlayed = false;
////            }
////        }
////
////        this.updateBossBar(mineType, timeString, progress);
////    }
////
////    private boolean isPickaxeLowDurability(ItemStack itemStack) {
////        if (itemStack == null || itemStack.isEmpty() || !itemStack.isDamageableItem()) {
////            return false;
////        }
////
////        if (!itemStack.is(net.minecraft.tags.ItemTags.PICKAXES)) {
////            return false;
////        }
////
////        int remaining = itemStack.getMaxDamage() - itemStack.getDamageValue();
////        return remaining <= Math.round(this.minDurabilitySetting.getValue());
////    }
////
////    private String parseMineType(String text, String lowerText) {
////        if (lowerText.contains("следующая") && text.contains(":")) {
////            String[] split = text.split(":");
////            if (split.length > 1 && !split[split.length - 1].trim().isEmpty()) {
////                return split[split.length - 1].trim();
////            }
////        }
////        if (lowerText.contains("обычная")) return "Обычная";
////        if (lowerText.contains("эпическая")) return "Эпическая";
////        if (lowerText.contains("легендарная")) return "Легендарная";
////        if (lowerText.contains("мифическая")) return "Мифическая";
////        return null;
////    }
////
////    private ChatFormatting getMineFormatting(String mineType) {
////        String lower = mineType.toLowerCase(Locale.ROOT);
////        if (lower.contains("обычная")) return ChatFormatting.GREEN;
////        if (lower.contains("эпическая")) return ChatFormatting.BLUE;
////        if (lower.contains("легендарная")) return ChatFormatting.AQUA;
////        if (lower.contains("мифическая")) return ChatFormatting.LIGHT_PURPLE;
////        return ChatFormatting.WHITE;
////    }
////
////    private BossEvent.BossBarColor getMineBossBarColor(String mineType) {
////        String lower = mineType.toLowerCase(Locale.ROOT);
////        if (lower.contains("обычная")) return BossEvent.BossBarColor.GREEN;
////        if (lower.contains("эпическая")) return BossEvent.BossBarColor.BLUE;
////        if (lower.contains("легендарная")) return BossEvent.BossBarColor.PURPLE;
////        if (lower.contains("мифическая")) return BossEvent.BossBarColor.PINK;
////        return BossEvent.BossBarColor.WHITE;
////    }
////
////    private void updateBossBar(String mineType, String timeStr, float progress) {
////        if (mc.player == null) return;
////
////        BossHealthOverlay bossOverlay = mc.gui.getBossOverlay();
////        // Убрали лишнюю проверку на null, так как оверлей всегда инициализирован в mc.gui
////
////        Map<UUID, LerpingBossEvent> map = ((BossHealthOverlayAccessor) bossOverlay).getEvents();
////
////        MutableComponent titleComponent = Component.literal("")
////                .append(Component.literal("Шахта через ").withStyle(getMineFormatting(mineType)))
////                .append(Component.literal(mineType).withStyle(getMineFormatting(mineType)))
////                .append(Component.literal(" " + timeStr).withStyle(ChatFormatting.RESET));
////
////        BossEvent.BossBarColor color = this.getMineBossBarColor(mineType);
////
////        if (!map.containsKey(BOSS_BAR_UUID)) {
////            this.mineBossBar = new LerpingBossEvent(
////                    BOSS_BAR_UUID,
////                    titleComponent,
////                    progress,
////                    color,
////                    BossEvent.BossBarOverlay.PROGRESS,
////                    false, false, false
////            );
////            map.put(BOSS_BAR_UUID, this.mineBossBar);
////            return;
////        }
////
////        this.mineBossBar = map.get(BOSS_BAR_UUID);
////        if (this.mineBossBar != null) {
////            this.mineBossBar.setName(titleComponent);
////            this.mineBossBar.setProgress(progress);
////            this.mineBossBar.setColor(color);
////        }
////    }
////
////    private int parseTimeToSeconds(String timeStr) {
////        try {
////            Matcher colonMatcher = TIME_COLON_PATTERN.matcher(timeStr);
////            if (colonMatcher.find()) {
////                int min = Integer.parseInt(colonMatcher.group(1));
////                int sec = Integer.parseInt(colonMatcher.group(2));
////                return min * 60 + sec;
////            }
////            Matcher wordMatcher = TIME_WORD_PATTERN.matcher(timeStr.toLowerCase(Locale.ROOT));
////            if (wordMatcher.find()) {
////                int min = Integer.parseInt(wordMatcher.group(1));
////                int sec = Integer.parseInt(wordMatcher.group(2));
////                return min * 60 + sec;
////            }
////        } catch (NumberFormatException ignored) {}
////        return 0;
////    }
////
////    private String extractTimeString(String text, String lowerText) {
////        Matcher colonMatcher = TIME_COLON_PATTERN.matcher(text);
////        if (colonMatcher.find()) {
////            return colonMatcher.group(1) + ":" + colonMatcher.group(2);
////        }
////        if ((lowerText.contains("осталось") || lowerText.contains("обновление через")) && lowerText.contains("мин")) {
////            Matcher wordMatcher = TIME_WORD_PATTERN.matcher(lowerText);
////            if (wordMatcher.find()) {
////                return wordMatcher.group(1) + " мин. " + wordMatcher.group(2) + " сек.";
////            }
////        }
////        return null;
////    }
////
////    private void switchToNextPickaxe() {
////        if (mc.player == null) return;
////
////        // Фикс приватного доступа: используем публичный метод getSelectedSlot()
////        int currentSlot = mc.player.getInventory().getSelectedSlot();
////        int bestSlot = -1;
////        int maxDurabilityFound = Math.round(this.minDurabilitySetting.getValue());
////        int firstEmptySlot = -1;
////        int firstAnyWeaponSlot = -1;
////
////        for (int i = 0; i < 9; ++i) {
////            if (i == currentSlot) continue;
////            ItemStack stack = mc.player.getInventory().getItem(i);
////            if (stack.isEmpty()) {
////                if (firstEmptySlot == -1) firstEmptySlot = i;
////                continue;
////            }
////
////            if (stack.is(net.minecraft.tags.ItemTags.PICKAXES) && stack.isDamageableItem()) {
////                int dur = stack.getMaxDamage() - stack.getDamageValue();
////                if (dur <= maxDurabilityFound) continue;
////                maxDurabilityFound = dur;
////                bestSlot = i;
////                continue;
////            }
////            if (firstAnyWeaponSlot == -1) firstAnyWeaponSlot = i;
////        }
////
////        int targetSlot = bestSlot != -1 ? bestSlot : (firstAnyWeaponSlot != -1 ? firstAnyWeaponSlot : firstEmptySlot);
////        if (targetSlot == -1 || targetSlot == currentSlot) {
////            return;
////        }
////
////        // Фикс приватного доступа: используем ванильный сеттер setSelectedSlot(int i)
////        mc.player.getInventory().setSelectedSlot(targetSlot);
////
////        if (mc.getConnection() != null) {
////            mc.getConnection().send(new ServerboundSetCarriedItemPacket(targetSlot));
////        }
////    }
////
////    public void clearBossBar() {
////        if (mc.player == null) return;
////        BossHealthOverlay bossOverlay = mc.gui.getBossOverlay();
////        Map<UUID, LerpingBossEvent> map = ((BossHealthOverlayAccessor) bossOverlay).getEvents();
////        map.remove(BOSS_BAR_UUID);
////        this.soundPlayed = false;
////        this.mineBossBar = null;
////    }
////
////    public boolean checkAndHandleLowPickaxe() {
////        if (!this.isState() || !this.savePickaxeSetting.isEnabled() || mc.player == null || mc.gameMode == null) {
////            return false;
////        }
////        ItemStack mainHandStack = mc.player.getMainHandItem();
////        if (!this.isPickaxeLowDurability(mainHandStack)) {
////            return false;
////        }
////        if (this.lowDurabilityActionSetting.is("Переключить слот")) {
////            this.switchToNextPickaxe();
////        }
////        return true;
////    }
////}
////
//////package dev.lookstar.client.module.impl.utilities;
//////
//////import dev.lookstar.client.mixin.client.BossHealthOverlayAccessor;
//////import dev.lookstar.client.module.api.ClientModule;
//////import dev.lookstar.client.module.api.ModuleCategory;
//////import dev.lookstar.client.module.api.ModuleMetadata;
//////import dev.lookstar.client.module.setting.impl.BooleanSetting;
//////import dev.lookstar.client.module.setting.impl.ModeSetting;
//////import dev.lookstar.client.module.setting.impl.NumberSetting;
//////import net.minecraft.ChatFormatting;
//////import net.minecraft.client.Minecraft;
//////import net.minecraft.client.gui.components.BossHealthOverlay;
//////import net.minecraft.client.gui.components.LerpingBossEvent;
//////import net.minecraft.network.chat.Component;
//////import net.minecraft.network.chat.MutableComponent;
//////import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
//////import net.minecraft.world.BossEvent;
//////import net.minecraft.world.entity.Entity;
//////import net.minecraft.world.entity.decoration.ArmorStand;
//////import net.minecraft.world.item.ItemStack;
//////
//////import java.util.Locale;
//////import java.util.Map;
//////import java.util.UUID;
//////import java.util.regex.Matcher;
//////import java.util.regex.Pattern;
//////
//////@ModuleMetadata(
//////        name = "MineHelper",
//////        description = "Помощник на шахте (отслеживание боссбаров и защита кирки)",
//////        category = ModuleCategory.UTILITIES
//////)
//////public class MineHelperModule extends ClientModule {
//////
//////    private static final UUID BOSS_BAR_UUID = UUID.randomUUID();
//////    private static final Pattern TIME_COLON_PATTERN = Pattern.compile("(\\d{1,2}):(\\d{2})");
//////    private static final Pattern TIME_WORD_PATTERN = Pattern.compile("(\\d{1,2})\\s*мин\\.?\\s*(\\d{1,2})\\s*сек\\.?", Pattern.CASE_INSENSITIVE);
//////
//////    // Конструкторы изменены строго под твои классы настроек:
//////    // NumberSetting: name, min, current, max
//////    // ModeSetting: name, defaultMode, modes
//////    public final BooleanSetting playSoundSetting = new BooleanSetting("Проигрывать звук", true);
//////    public final NumberSetting soundTimeSetting = new NumberSetting("Время", 1.0, 10.0, 15.0);
//////    public final BooleanSetting repeatSoundSetting = new BooleanSetting("Повторять", false);
//////
//////    public final BooleanSetting savePickaxeSetting = new BooleanSetting("Сохранять кирку", true);
//////    public final NumberSetting minDurabilitySetting = new NumberSetting("Мин. прочность", 1.0, 30.0, 250.0);
//////    public final ModeSetting lowDurabilityActionSetting = new ModeSetting("Действие при низкой прочности", "Переключить слот", "Переключить слот");
//////
//////    private LerpingBossEvent mineBossBar;
//////    private boolean soundPlayed;
//////    private final Minecraft mc = Minecraft.getInstance();
//////
//////    public MineHelperModule() {
//////        this.addSettings(
//////                playSoundSetting, soundTimeSetting, repeatSoundSetting,
//////                savePickaxeSetting, minDurabilitySetting, lowDurabilityActionSetting
//////        );
//////    }
//////
//////    @Override
//////    public void onDisable() {
//////        this.clearBossBar();
//////        super.onDisable();
//////    }
//////
//////    public void onRender() {
//////        if (mc.player == null || mc.level == null || !this.isState()) {
//////            return;
//////        }
//////
//////        String mineType = null;
//////        String timeString = null;
//////
//////        for (Entity entity : mc.level.entitiesForRendering()) {
//////            if (!(entity instanceof ArmorStand armorStand)) continue;
//////
//////            Component displayName = armorStand.getDisplayName();
//////            if (displayName == null) continue;
//////
//////            String rawText = displayName.getString().trim();
//////            if (rawText.isEmpty()) continue;
//////
//////            String lowerText = rawText.toLowerCase(Locale.ROOT);
//////            String foundType = parseMineType(rawText, lowerText);
//////
//////            if (foundType != null) {
//////                mineType = foundType;
//////            }
//////
//////            String foundTime = extractTimeString(rawText, lowerText);
//////            if (foundTime != null) {
//////                timeString = foundTime;
//////            }
//////        }
//////
//////        if (mineType == null || timeString == null) {
//////            this.clearBossBar();
//////            return;
//////        }
//////
//////        int totalSeconds = this.parseTimeToSeconds(timeString);
//////        if (totalSeconds <= 0) {
//////            this.clearBossBar();
//////            return;
//////        }
//////
//////        float progress = Math.min((float) totalSeconds / 180.0f, 1.0f);
//////
//////        if (this.playSoundSetting.isEnabled()) {
//////            float alertTime = this.soundTimeSetting.getValue();
//////            if ((float) totalSeconds < alertTime && !this.soundPlayed) {
//////                mc.player.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f, 1.0f);
//////                this.soundPlayed = true;
//////            } else if ((float) totalSeconds >= alertTime && this.soundPlayed && this.repeatSoundSetting.isEnabled()) {
//////                this.soundPlayed = false;
//////            }
//////        }
//////
//////        this.updateBossBar(mineType, timeString, progress);
//////    }
//////
//////    private boolean isPickaxeLowDurability(ItemStack itemStack) {
//////        if (itemStack == null || itemStack.isEmpty() || !itemStack.isDamageableItem()) {
//////            return false;
//////        }
//////
//////        if (!itemStack.is(net.minecraft.tags.ItemTags.PICKAXES)) {
//////            return false;
//////        }
//////
//////        int remaining = itemStack.getMaxDamage() - itemStack.getDamageValue();
//////        return remaining <= Math.round(this.minDurabilitySetting.getValue());
//////    }
//////
//////    private String parseMineType(String text, String lowerText) {
//////        if (lowerText.contains("следующая") && text.contains(":")) {
//////            String[] split = text.split(":");
//////            if (split.length > 1 && !split[split.length - 1].trim().isEmpty()) {
//////                return split[split.length - 1].trim();
//////            }
//////        }
//////        if (lowerText.contains("обычная")) return "Обычная";
//////        if (lowerText.contains("эпическая")) return "Эпическая";
//////        if (lowerText.contains("легендарная")) return "Легендарная";
//////        if (lowerText.contains("мифическая")) return "Мифическая";
//////        return null;
//////    }
//////
//////    private ChatFormatting getMineFormatting(String mineType) {
//////        String lower = mineType.toLowerCase(Locale.ROOT);
//////        if (lower.contains("обычная")) return ChatFormatting.GREEN;
//////        if (lower.contains("эпическая")) return ChatFormatting.BLUE;
//////        if (lower.contains("легендарная")) return ChatFormatting.AQUA;
//////        if (lower.contains("мифическая")) return ChatFormatting.LIGHT_PURPLE;
//////        return ChatFormatting.WHITE;
//////    }
//////
//////    private BossEvent.BossBarColor getMineBossBarColor(String mineType) {
//////        String lower = mineType.toLowerCase(Locale.ROOT);
//////        if (lower.contains("обычная")) return BossEvent.BossBarColor.GREEN;
//////        if (lower.contains("эпическая")) return BossEvent.BossBarColor.BLUE;
//////        if (lower.contains("легендарная")) return BossEvent.BossBarColor.PURPLE;
//////        if (lower.contains("мифическая")) return BossEvent.BossBarColor.PINK;
//////        return BossEvent.BossBarColor.WHITE;
//////    }
//////
//////    private void updateBossBar(String mineType, String timeStr, float progress) {
//////        if (mc.player == null) return;
//////
//////        BossHealthOverlay bossOverlay = mc.gui.getBossOverlay();
//////        if (bossOverlay == null) return;
//////
//////        Map<UUID, LerpingBossEvent> map = ((BossHealthOverlayAccessor) bossOverlay).getEvents();
//////
//////        MutableComponent titleComponent = Component.literal("")
//////                .append(Component.literal("Шахта через ").withStyle(getMineFormatting(mineType)))
//////                .append(Component.literal(mineType).withStyle(getMineFormatting(mineType)))
//////                .append(Component.literal(" " + timeStr).withStyle(ChatFormatting.RESET));
//////
//////        BossEvent.BossBarColor color = this.getMineBossBarColor(mineType);
//////
//////        if (!map.containsKey(BOSS_BAR_UUID)) {
//////            this.mineBossBar = new LerpingBossEvent(
//////                    BOSS_BAR_UUID,
//////                    titleComponent,
//////                    progress,
//////                    color,
//////                    BossEvent.BossBarOverlay.PROGRESS,
//////                    false, false, false
//////            );
//////            map.put(BOSS_BAR_UUID, this.mineBossBar);
//////            return;
//////        }
//////
//////        this.mineBossBar = map.get(BOSS_BAR_UUID);
//////        if (this.mineBossBar != null) {
//////            this.mineBossBar.setName(titleComponent);
//////            this.mineBossBar.setProgress(progress);
//////            this.mineBossBar.setColor(color);
//////        }
//////    }
//////
//////    private int parseTimeToSeconds(String timeStr) {
//////        try {
//////            Matcher colonMatcher = TIME_COLON_PATTERN.matcher(timeStr);
//////            if (colonMatcher.find()) {
//////                int min = Integer.parseInt(colonMatcher.group(1));
//////                int sec = Integer.parseInt(colonMatcher.group(2));
//////                return min * 60 + sec;
//////            }
//////            Matcher wordMatcher = TIME_WORD_PATTERN.matcher(timeStr.toLowerCase(Locale.ROOT));
//////            if (wordMatcher.find()) {
//////                int min = Integer.parseInt(wordMatcher.group(1));
//////                int sec = Integer.parseInt(wordMatcher.group(2));
//////                return min * 60 + sec;
//////            }
//////        } catch (NumberFormatException ignored) {}
//////        return 0;
//////    }
//////
//////    private String extractTimeString(String text, String lowerText) {
//////        Matcher colonMatcher = TIME_COLON_PATTERN.matcher(text);
//////        if (colonMatcher.find()) {
//////            return colonMatcher.group(1) + ":" + colonMatcher.group(2);
//////        }
//////        if ((lowerText.contains("осталось") || lowerText.contains("обновление через")) && lowerText.contains("мин")) {
//////            Matcher wordMatcher = TIME_WORD_PATTERN.matcher(lowerText);
//////            if (wordMatcher.find()) {
//////                return wordMatcher.group(1) + " мин. " + wordMatcher.group(2) + " сек.";
//////            }
//////        }
//////        return null;
//////    }
//////
//////    private void switchToNextPickaxe() {
//////        if (mc.player == null) return;
//////
//////        int currentSlot = mc.player.getInventory().selected;
//////        int bestSlot = -1;
//////        int maxDurabilityFound = Math.round(this.minDurabilitySetting.getValue());
//////        int firstEmptySlot = -1;
//////        int firstAnyWeaponSlot = -1;
//////
//////        for (int i = 0; i < 9; ++i) {
//////            if (i == currentSlot) continue;
//////            ItemStack stack = mc.player.getInventory().getItem(i);
//////            if (stack.isEmpty()) {
//////                if (firstEmptySlot == -1) firstEmptySlot = i;
//////                continue;
//////            }
//////
//////            if (stack.is(net.minecraft.tags.ItemTags.PICKAXES) && stack.isDamageableItem()) {
//////                int dur = stack.getMaxDamage() - stack.getDamageValue();
//////                if (dur <= maxDurabilityFound) continue;
//////                maxDurabilityFound = dur;
//////                bestSlot = i;
//////                continue;
//////            }
//////            if (firstAnyWeaponSlot == -1) firstAnyWeaponSlot = i;
//////        }
//////
//////        int targetSlot = bestSlot != -1 ? bestSlot : (firstAnyWeaponSlot != -1 ? firstAnyWeaponSlot : firstEmptySlot);
//////        if (targetSlot == -1 || targetSlot == currentSlot) {
//////            return;
//////        }
//////
//////        mc.player.getInventory().selected = targetSlot;
//////        if (mc.getConnection() != null) {
//////            mc.getConnection().send(new ServerboundSetCarriedItemPacket(targetSlot));
//////        }
//////    }
//////
//////    public void clearBossBar() {
//////        if (mc.player == null) return;
//////        BossHealthOverlay bossOverlay = mc.gui.getBossOverlay();
//////        if (bossOverlay != null) {
//////            Map<UUID, LerpingBossEvent> map = ((BossHealthOverlayAccessor) bossOverlay).getEvents();
//////            map.remove(BOSS_BAR_UUID);
//////        }
//////        this.soundPlayed = false;
//////        this.mineBossBar = null;
//////    }
//////
//////    public boolean checkAndHandleLowPickaxe() {
//////        if (!this.isState() || !this.savePickaxeSetting.isEnabled() || mc.player == null || mc.gameMode == null) {
//////            return false;
//////        }
//////        ItemStack mainHandStack = mc.player.getMainHandItem();
//////        if (!this.isPickaxeLowDurability(mainHandStack)) {
//////            return false;
//////        }
//////        if (this.lowDurabilityActionSetting.is("Переключить слот")) {
//////            this.switchToNextPickaxe();
//////        }
//////        return true;
//////    }
//////}