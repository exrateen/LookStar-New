package dev.lookstar.client.module.setting.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.lookstar.client.module.setting.ModuleSetting;
import dev.lookstar.client.util.key.InputBindCode;
import dev.lookstar.client.util.key.KeyNameFormatter;

import java.util.function.Supplier;

public class KeyBindSetting extends ModuleSetting {
    private int keyCode;
    private boolean toggleModule;

    public KeyBindSetting(String name, int defaultKey) {
        this(name, defaultKey, false);
    }

    public KeyBindSetting(String name, int defaultKey, boolean toggleModule) {
        super(name);
        this.keyCode = defaultKey;
        this.toggleModule = toggleModule;
    }

    public static int mouseButtonToKeyCode(int mouseButton) {
        return InputBindCode.fromMouseButton(mouseButton);
    }

    public static int keyCodeToMouseButton(int keyCode) {
        return InputBindCode.toMouseButton(keyCode);
    }

    public static boolean isMouseKeyCode(int keyCode) {
        return InputBindCode.isMouseButton(keyCode);
    }

    public String getKeyName() {
        return KeyNameFormatter.getKeyName(this.keyCode);
    }

    public boolean isPressed(long windowHandle) {
        return InputBindCode.isPressed(windowHandle, this.keyCode);
    }

    public void setMouseButton(int mouseButton) {
        this.keyCode = mouseButtonToKeyCode(mouseButton);
    }

    public int getKeyCode() {
        return this.keyCode;
    }

    public void setKeyCode(final int keyCode) {
        this.keyCode = keyCode;
    }

    public boolean isToggleModule() {
        return toggleModule;
    }

    public void setToggleModule(boolean toggleModule) {
        this.toggleModule = toggleModule;
    }

    @Override
    public JsonElement save() {
        JsonObject obj = new JsonObject();
        obj.addProperty("keyCode", keyCode);
        obj.addProperty("toggle", toggleModule);
        return obj;
    }

    @Override
    public KeyBindSetting setVisible(Supplier<Boolean> visibility) {
        setVisibilitySupplier(visibility);
        return this;
    }

    @Override
    public void load(JsonElement element) {
        if (element.isJsonObject()) {
            JsonObject obj = element.getAsJsonObject();
            this.keyCode = obj.get("keyCode").getAsInt();
            this.toggleModule = !obj.has("toggle") || obj.get("toggle").getAsBoolean();
        } else if (element.isJsonPrimitive()) {
            this.keyCode = element.getAsInt();
            this.toggleModule = false;
        }
    }
}
//package dev.lookstar.client.module.setting.impl;
//
//import com.google.gson.JsonElement;
//import com.google.gson.JsonPrimitive;
//import dev.lookstar.client.module.setting.ModuleSetting;
//import dev.lookstar.client.util.key.InputBindCode;
//import dev.lookstar.client.util.key.KeyNameFormatter;
//
//public class KeyBindSetting extends ModuleSetting {
//    private int keyCode;
//
//    public KeyBindSetting(String name, int defaultKey) {
//        super(name);
//        this.keyCode = defaultKey;
//    }
//
//    public static int mouseButtonToKeyCode(int mouseButton) {
//        return InputBindCode.fromMouseButton(mouseButton);
//    }
//
//    public static int keyCodeToMouseButton(int keyCode) {
//        return InputBindCode.toMouseButton(keyCode);
//    }
//
//    public static boolean isMouseKeyCode(int keyCode) {
//        return InputBindCode.isMouseButton(keyCode);
//    }
//
//    public String getKeyName() {
//        return KeyNameFormatter.getKeyName(this.keyCode);
//    }
//
//    public boolean isPressed(long windowHandle) {
//        return InputBindCode.isPressed(windowHandle, this.keyCode);
//    }
//
//    public void setMouseButton(int mouseButton) {
//        this.keyCode = mouseButtonToKeyCode(mouseButton);
//    }
//
//    @Override
//    public JsonElement save() {
//        return new JsonPrimitive(keyCode);
//    }
//
//    @Override
//    public void load(JsonElement element) {
//        this.keyCode = element.getAsInt();
//    }
//
//    public int getKeyCode() {
//        return this.keyCode;
//    }
//
//    public void setKeyCode(final int keyCode) {
//        this.keyCode = keyCode;
//    }
//}
