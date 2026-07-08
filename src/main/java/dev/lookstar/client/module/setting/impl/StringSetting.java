package dev.lookstar.client.module.setting.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.lookstar.client.module.setting.ModuleSetting;

import java.util.function.Supplier;

public class StringSetting extends ModuleSetting {
    private String text;

    public StringSetting(String name, String defaultText) {
        super(name);
        this.text = defaultText;
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(text);
    }

    @Override
    public void load(JsonElement element) {
        this.text = element.getAsString();
    }

    public String getText() {
        return this.text;
    }

    public void setText(final String text) {
        this.text = text;
    }

    @Override
    public StringSetting setVisible(Supplier<Boolean> visibility) {
        setVisibilitySupplier(visibility);
        return this;
    }
}
