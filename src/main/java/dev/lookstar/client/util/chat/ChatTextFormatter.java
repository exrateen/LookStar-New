package dev.lookstar.client.util.chat;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.awt.*;

public class ChatTextFormatter {


    public static final String COMMAND_PREFIX = ",";

    public static MutableComponent getGradient(String text, Color startColor, Color endColor) {

        MutableComponent result = Component.empty();

        int length = text.length();

        if (length == 0) {
            return result;
        }

        for (int i = 0; i < length; i++) {

            float ratio = length > 1
                    ? (float) i / (float) (length - 1)
                    : 1;

            int r = (int) (startColor.getRed() * (1 - ratio) + endColor.getRed() * ratio);
            int g = (int) (startColor.getGreen() * (1 - ratio) + endColor.getGreen() * ratio);
            int b = (int) (startColor.getBlue() * (1 - ratio) + endColor.getBlue() * ratio);

            Style style = Style.EMPTY
                    .withColor(TextColor.fromRgb(new Color(r, g, b).getRGB()))
                    .withBold(true);

            result.append(
                    Component.literal(String.valueOf(text.charAt(i)))
                            .setStyle(style)
            );
        }

        return result;
    }

    public static MutableComponent getClientPrefix() {
        return getGradient("ʟᴏᴏᴋꜱᴛᴀʀ", new Color(255, 255, 255), new Color(103, 96, 96))
                .append(Component.literal(" » ").withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    public static MutableComponent getCleanClientPrefix() {
        return getGradient("ʟᴏᴏᴋꜱᴛᴀʀ", new Color(255, 255, 255), new Color(103, 96, 96));
    }

    public static MutableComponent formatRole(String role) {

        return switch (role) {

            case "Developer" -> getGradient(
                    "Developer",
                    new Color(255, 0, 80),
                    new Color(255, 0, 128)
            );

            case "Tester" -> getGradient(
                    "Tester",
                    new Color(0, 255, 255),
                    new Color(0, 120, 255)
            );

            case "Friend" -> getGradient(
                    "Friend",
                    new Color(0, 255, 120),
                    new Color(0, 255, 200)
            );

            default -> Component.literal(role)
                    .withStyle(net.minecraft.ChatFormatting.GRAY);
        };
    }
    public static String formatNick(String name) {
        return name
                .replace("a", "ᴀ")
                .replace("b", "ʙ")
                .replace("c", "ᴄ")
                .replace("d", "ᴅ")
                .replace("e", "ᴇ")
                .replace("f", "ꜰ")
                .replace("g", "ɢ")
                .replace("h", "ʜ")
                .replace("i", "ɪ")
                .replace("j", "ᴊ")
                .replace("k", "ᴋ")
                .replace("l", "ʟ")
                .replace("m", "ᴍ")
                .replace("n", "ɴ")
                .replace("o", "ᴏ")
                .replace("p", "ᴘ")
                .replace("r", "ʀ")
                .replace("s", "ꜱ")
                .replace("t", "ᴛ")
                .replace("u", "ᴜ")
                .replace("v", "ᴠ")
                .replace("w", "ᴡ")
                .replace("x", "x")
                .replace("y", "ʏ")
                .replace("z", "ᴢ");
    }
}