package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.TextTransformEvent;
import org.jspecify.annotations.NonNull;

public final class EditBoxHooks {

    private EditBoxHooks() {
    }

    @NonNull
    public static String renderWidget(@NonNull String text) {
        if (!LookStarClient.isInitialized()) {
            return text;
        }

        TextTransformEvent event = new TextTransformEvent(text, TextTransformEvent.Context.EDIT_BOX);
        LookStarClient.getInstance().getEventBus().post(event);
        return event.getText();
    }
}
