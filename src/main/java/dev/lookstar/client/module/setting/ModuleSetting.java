package dev.lookstar.client.module.setting;

import com.google.gson.JsonElement;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.util.lang.TranslationManager;

import java.util.function.Supplier;

public abstract class ModuleSetting {
    private String name;
    private String translationKey;
    private Supplier<Boolean> visibility = () -> true;

    public ModuleSetting(String name) {
        this.name = name;
    }

    /**
     * Явный ключ перевода названия (например lookstar.setting.slot_5).
     * Если не задан — ключ выводится из имени настройки.
     */
    public ModuleSetting withTranslationKey(String key) {
        this.translationKey = key != null && !key.isBlank() ? key : null;
        return this;
    }

    public abstract ModuleSetting setVisible(Supplier<Boolean> visibility);

    protected void setVisibilitySupplier(Supplier<Boolean> visibility) {
        this.visibility = visibility;
    }

    public boolean isVisible() {
        return visibility.get();
    }

    protected void triggerSave() {
        if (LookStarClient.getInstance().getConfigManager() != null) {
            LookStarClient.getInstance().getConfigManager().saveCurrentConfig();
        }
    }

    public abstract JsonElement save();
    public abstract void load(JsonElement element);

    public String getName() { return this.name; }
    public void setName(final String name) { this.name = name; }

    /**
     * Отображаемое название настройки — с переводом (ключ lookstar.setting.<текст>).
     * getName() остаётся независимым от языка: он же ключ сохранения в конфиге.
     */
    public String getDisplayName() {
        String key = translationKey != null ? translationKey : TranslationManager.settingKey(this.name);
        return TranslationManager.translatePresent(key, this.name);
    }
}