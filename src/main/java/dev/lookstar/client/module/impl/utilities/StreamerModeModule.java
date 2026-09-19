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

        if (event.getContext() == TextTransformEvent.Context.EDIT_BOX && hidePasswords.isEnabled()) {
            processPasswordMasking(event);
            return;
        }

        if (hideName.isEnabled() && event.getContext() != TextTransformEvent.Context.EDIT_BOX) {
            String myName = mc.getUser().getName();
            event.setText(text.replace(myName, replacement.getText()));
        }
    }

    private void processPasswordMasking(TextTransformEvent event) {
        String input = event.getText();
        int slash = -1;
        for (int i = 0; i < input.length(); i++) {
            if (!Character.isWhitespace(input.charAt(i))) {
                slash = i;
                break;
            }
        }
        if (slash < 0 || input.charAt(slash) != '/') return;

        int firstSpace = input.indexOf(' ', slash);
        if (firstSpace < 0) return;

        String command = input.substring(slash + 1, firstSpace).toLowerCase(Locale.ROOT);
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

            if (line.startsWith("XYZ:")) {
                list.set(i, "XYZ: ****, ***, ****");
            }
            else if (line.startsWith("BLOCK:")) {
                list.set(i, "Block: *** *** ***");
            }
        }
    }

    @SubscribeEvent
    public void onScoreboardTitle(ScoreboardTitleEvent event) {
        if (replaceScoreboard.isEnabled()) {
            event.setTitle(Component.literal(scoreboardTitle.getText()));
        }
    }
}