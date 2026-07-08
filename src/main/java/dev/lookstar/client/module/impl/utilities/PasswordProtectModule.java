//package dev.lookstar.client.module.impl.utilities;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.render.TextTransformEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//
//import java.util.Locale;
//import java.util.Set;
//
//@ModuleMetadata(name = "PasswordProtect", description = "Скрывает пароли в поле ввода команд чата", category = ModuleCategory.UTILITIES)
//public class PasswordProtectModule extends ClientModule {
//
//    private static final Set<String> SENSITIVE_COMMANDS = Set.of("login", "l", "register", "reg", "changepassword", "changepass", "password", "pass", "passwd", "cpass");
//
//    private static int findMaskStartIndex(String input) {
//        String trimmed = input.stripLeading();
//        if (!trimmed.startsWith("/")) return -1;
//
//        int firstSpace = -1;
//        for (int i = input.indexOf('/') + 1; i < input.length(); i++) {
//            if (Character.isWhitespace(input.charAt(i))) {
//                firstSpace = i;
//                break;
//            }
//        }
//
//        if (firstSpace < 0) return -1;
//
//        String command = input.substring(input.indexOf('/') + 1, firstSpace).toLowerCase(Locale.ROOT);
//        if (!SENSITIVE_COMMANDS.contains(command)) return -1;
//
//        int maskStart = firstSpace;
//        while (maskStart < input.length() && Character.isWhitespace(input.charAt(maskStart))) {
//            maskStart++;
//        }
//
//        return maskStart < input.length() ? maskStart : -1;
//    }
//
//    @SubscribeEvent
//    public void onTextTransform(TextTransformEvent event) {
//        if (event.getContext() != TextTransformEvent.Context.EDIT_BOX) {
//            return;
//        }
//
//        String input = event.getText();
//        if (input == null || input.isEmpty()) {
//            return;
//        }
//
//        int maskStart = findMaskStartIndex(input);
//        if (maskStart < 0) return;
//
//        StringBuilder builder = new StringBuilder();
//        builder.append(input, 0, maskStart);
//
//        for (int i = maskStart; i < input.length(); i++) {
//            char c = input.charAt(i);
//            builder.append(Character.isWhitespace(c) ? c : '*');
//        }
//
//        event.setText(builder.toString());
//    }
//}
