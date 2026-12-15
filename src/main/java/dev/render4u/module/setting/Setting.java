package dev.render4u.module.setting;

import dev.render4u.util.Lang;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

public abstract class Setting<T> {
    private final String name;
    private final String description;
    private String translationKey;
    private T value;
    private final T defaultValue;
    private final Supplier<Boolean> visibility;
    private final List<Consumer<T>> listeners = new ArrayList<>();

    public Setting(String name, T defaultValue, String description, Supplier<Boolean> visibility) {
        this.name = name;
        this.value = defaultValue;
        this.defaultValue = defaultValue;
        this.description = description != null ? description : "";
        this.visibility = visibility != null ? visibility : () -> true;
    }

    public Setting(String name, T defaultValue, String description) {
        this(name, defaultValue, description, () -> true);
    }

    public Setting(String name, T defaultValue) {
        this(name, defaultValue, "", () -> true);
    }

    public String getName() {
        return name;
    }

    public String getConfigKey() {
        return translationKey != null && !translationKey.isBlank() ? translationKey : name;
    }

    public String getDescription() {
        return description;
    }

    public Setting<T> setTranslationKey(String translationKey) {
        this.translationKey = translationKey;
        return this;
    }

    public String getDisplayName() {
        if (translationKey != null && Lang.has(translationKey)) {
            return Lang.tr(translationKey);
        }
        return name;
    }

    public String getDisplayDescription() {
        if (translationKey != null) {
            String key = translationKey + ".desc";
            if (Lang.has(key)) {
                return Lang.tr(key);
            }
        }
        return description;
    }

    public T get() {
        return value;
    }

    public T getDefaultValue() {
        return defaultValue;
    }

    public boolean isVisible() {
        return visibility == null || visibility.get();
    }

    public void set(T newValue) {
        if (newValue != null && !newValue.equals(this.value)) {
            this.value = newValue;
            for (Consumer<T> listener : listeners) {
                listener.accept(newValue);
            }
        }
    }

    public boolean isDefault() {
        return Objects.equals(value, defaultValue);
    }

    public void reset() {
        set(defaultValue);
    }

    public Setting<T> addListener(Consumer<T> listener) {
        if (listener != null) {
            listeners.add(listener);
        }
        return this;
    }
}
