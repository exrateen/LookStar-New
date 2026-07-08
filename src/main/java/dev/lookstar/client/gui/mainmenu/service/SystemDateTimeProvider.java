package dev.lookstar.client.gui.mainmenu.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class SystemDateTimeProvider {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("ru"));

    public String getTime() {
        return LocalDateTime.now().format(TIME);
    }

    public String getDate() {
        String raw = LocalDateTime.now().format(DATE);
        return raw.substring(0, 1).toUpperCase() + raw.substring(1);
    }
}