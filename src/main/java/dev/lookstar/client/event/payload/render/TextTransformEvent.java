package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;

 
public final class TextTransformEvent extends LookStarEvent {
    private final Context context;
    private final String originalText;
    private String text;

    public TextTransformEvent(String text, Context context) {
        this.originalText = text;
        this.text = text;
        this.context = context;
    }

    public Context getContext() {
        return this.context;
    }

    public String getOriginalText() {
        return this.originalText;
    }

    public String getText() {
        return this.text;
    }

    public void setText(final String text) {
        this.text = text;
    }

    public enum Context {
        FORMATTED_TEXT, STYLED_TEXT, EDIT_BOX
    }
}
