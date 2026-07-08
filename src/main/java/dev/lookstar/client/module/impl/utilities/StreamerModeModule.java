package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.DebugScreenEvent;
import dev.lookstar.client.event.payload.render.ScoreboardTitleEvent;
import dev.lookstar.client.event.payload.render.TextTransformEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.StringSetting;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@ModuleMetadata(name = "StreamerMode", description = "Комплексная защита данных для стримов", category = ModuleCategory.UTILITIES)
public class StreamerModeModule extends ClientModule {

    // Настройки
    public final BooleanSetting hideName = new BooleanSetting("Скрывать ник", true);
    public final StringSetting replacement = new StringSetting("Замена ника", "LookStar");
    public final BooleanSetting hidePasswords = new BooleanSetting("Защита паролей", true);
    public final BooleanSetting hideCoords = new BooleanSetting("Скрыть координаты", true);
    public final BooleanSetting replaceScoreboard = new BooleanSetting("Скрыть  анархию", true);
    public final StringSetting scoreboardTitle = new StringSetting("Название анархии", "LookStarVisuals");

    private static final Set<String> SENSITIVE_COMMANDS = Set.of("login", "l", "register", "reg", "changepassword", "changepass", "password", "pass", "passwd", "cpass");

    public StreamerModeModule() {
        addSettings(hideName, replacement, hidePasswords, hideCoords, replaceScoreboard, scoreboardTitle);
    }

    @SubscribeEvent
    public void onTextTransform(TextTransformEvent event) {
        String text = event.getText();
        if (text == null || text.isEmpty()) return;

        // 1. Защита паролей в поле ввода
        if (event.getContext() == TextTransformEvent.Context.EDIT_BOX && hidePasswords.isEnabled()) {
            processPasswordMasking(event);
            return;
        }

        // 2. Замена ника (везде, кроме поля ввода)
        if (hideName.isEnabled() && event.getContext() != TextTransformEvent.Context.EDIT_BOX) {
            String myName = mc.getUser().getName();
            event.setText(text.replace(myName, replacement.getText()));
        }
    }

    private void processPasswordMasking(TextTransformEvent event) {
        String input = event.getText();
        String trimmed = input.stripLeading();
        if (!trimmed.startsWith("/")) return;

        int firstSpace = input.indexOf(' ');
        if (firstSpace < 0) return;

        String command = input.substring(input.indexOf('/') + 1, firstSpace).toLowerCase(Locale.ROOT);
        if (!SENSITIVE_COMMANDS.contains(command)) return;

        StringBuilder builder = new StringBuilder();
        builder.append(input, 0, firstSpace + 1);
        for (int i = firstSpace + 1; i < input.length(); i++) {
            char c = input.charAt(i);
            builder.append(Character.isWhitespace(c) ? c : '*');
        }
        event.setText(builder.toString());
    }

    @SubscribeEvent
    public void onDebugScreen(DebugScreenEvent event) {
        if (!hideCoords.isEnabled()) return;
        maskList(event.getLeft());
        maskList(event.getRight());
    }

    private void maskList(List<String> list) {
        for (int i = 0; i < list.size(); i++) {
            String line = list.get(i).toUpperCase();

            // Маскировка XYZ
            if (line.startsWith("XYZ:")) {
                list.set(i, "XYZ: ****, ***, ****");
            }
            // Маскировка Block (запикиваем всё, что идет после "Block:")
            else if (line.startsWith("BLOCK:")) {
                list.set(i, "Block: *** *** ***");
            }
        }


//    private void maskList(List<String> list) {
//        for (int i = 0; i < list.size(); i++) {
//            if (list.get(i).toUpperCase().startsWith("XYZ:")) {
//                list.set(i, "XYZ: ****, ***, ****");
//            }
//
//        }
    }

    @SubscribeEvent
    public void onScoreboardTitle(ScoreboardTitleEvent event) {
        if (replaceScoreboard.isEnabled()) {
            event.setTitle(Component.literal(scoreboardTitle.getText()));
        }
    }
}

//package dev.lookstar.client.module.impl.utilities;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.render.DebugScreenEvent;
//import dev.lookstar.client.event.payload.render.ScoreboardTitleEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.BooleanSetting;
//import dev.lookstar.client.module.setting.impl.StringSetting;
//import net.minecraft.network.chat.Component;
//
//import java.util.List;
//import java.util.ListIterator;
//import java.util.regex.Pattern;
//
//@ModuleMetadata(name = "StreamerMode", description = "Скрывает чувствительную информацию для стримов", category = ModuleCategory.UTILITIES)
//public class StreamerModeModule extends ClientModule {
//
//    public final BooleanSetting hideCoords = new BooleanSetting("Скрыть координаты", true);
//    public final BooleanSetting replaceScoreboard = new BooleanSetting("Скрыть анархию", true);
//    public final StringSetting scoreboardTitle = new StringSetting("Название анархии", "LookStarVisuals");
//
//    private static final Pattern COORDS_PATTERN = Pattern.compile("XYZ:? (-?\\d+\\.\\d+ )(-?\\d+\\.\\d+ )(-?\\d+\\.\\d+)");
//
//    public StreamerModeModule() {
//        addSettings(hideCoords, replaceScoreboard, scoreboardTitle);
//    }
//
//    @SubscribeEvent
//    public void onDebugScreen(DebugScreenEvent event) {
//        if (!hideCoords.isEnabled()) return;
//
//        processList(event.getLeft());
//        processList(event.getRight());
//    }
//
//    private void processList(List<String> list) {
//        for (int i = 0; i < list.size(); i++) {
//            String line = list.get(i);
//            // В Minecraft часто встречается "XYZ: 100 64 200"
//            // Используем более гибкую проверку
//            if (line != null && line.toUpperCase().startsWith("XYZ:")) {
//                list.set(i, "XYZ: **** ** ****");
//            }
//        }
//    }
//
//    @SubscribeEvent
//    public void onScoreboardTitle(ScoreboardTitleEvent event) {
//        if (!replaceScoreboard.isEnabled()) return;
//
//        event.setTitle(Component.literal(scoreboardTitle.getText()));
//    }
//}