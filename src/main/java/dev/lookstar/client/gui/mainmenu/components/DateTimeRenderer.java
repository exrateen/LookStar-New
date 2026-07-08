package dev.lookstar.client.gui.mainmenu.components;

import dev.lookstar.client.gui.mainmenu.service.SystemDateTimeProvider;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import net.minecraft.client.gui.GuiGraphics;

public class DateTimeRenderer {

    private static final float TIME_OFFSET_Y = -145.0f;
    private static final float DATE_OFFSET_Y = -90.0f;
    private static final float TIME_FONT_SIZE = 50.0f;
    private static final float DATE_FONT_SIZE = 14.0f;

    private final SystemDateTimeProvider timeProvider;

    public DateTimeRenderer(SystemDateTimeProvider timeProvider) {
        this.timeProvider = timeProvider;
    }

    public void render(GuiGraphics context, float sw, float centerY) {
        String timeText = timeProvider.getTime();
        MsdfTextRenderer.text(context, MsdfTextRenderer.BOLD, timeText, sw / 2f - MsdfTextRenderer.width(MsdfTextRenderer.BOLD, timeText, TIME_FONT_SIZE) / 2f, centerY + TIME_OFFSET_Y, TIME_FONT_SIZE, 0xFFFFFFFF, false);
        String dateText = timeProvider.getDate();
        MsdfTextRenderer.text(context, MsdfTextRenderer.MEDIUM, dateText, sw / 2f - MsdfTextRenderer.width(MsdfTextRenderer.MEDIUM, dateText, DATE_FONT_SIZE) / 2f, centerY + DATE_OFFSET_Y, DATE_FONT_SIZE, 0xFF8894A8, false);
    }
}