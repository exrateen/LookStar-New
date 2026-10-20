package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.TextTransformEvent;
import org.jspecify.annotations.NonNull;

public final class LiteralContentsHooks {

    private LiteralContentsHooks() {
    }

    @NonNull
    public static String visit(String text, TextTransformEvent.Context context) {
        if (!LookStarClient.isInitialized()) {
            return text;
        }

        TextTransformEvent event = new TextTransformEvent(text, context);
        LookStarClient.getInstance().getEventBus().post(event);
        return event.getText();
    }
}
