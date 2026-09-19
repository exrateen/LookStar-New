package dev.lookstar.client.event.payload.game;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.network.chat.Component;

/**
 * Событие попытки выхода из мира (кнопка "Отключиться" в меню паузы, кик на титульный экран и т.п.).
 * Отменяется, чтобы перехватить выход и показать экран подтверждения.
 */
public class QuitWorldEvent extends LookStarEvent {
    private final Component reason;

    public QuitWorldEvent(Component reason) {
        this.reason = reason;
    }

    public Component getReason() {
        return reason;
    }
}
