package dev.render4u.module;

import dev.render4u.util.Lang;

public enum Category {
    COMBAT("category.combat", "C"),
    MOVEMENT("category.movement", "B"),
    RENDER("category.render", "4"),
    PLAYER("category.player", "K"),
    MISC("category.misc", "v"),
    THEMES("category.themes", "E");

    private final String translationKey;
    private final String icon;

    Category(String translationKey, String icon) {
        this.translationKey = translationKey;
        this.icon = icon;
    }

    public String getTranslationKey() {
        return translationKey;
    }

    public String getIcon() {
        return icon;
    }

    public String getDisplayName() {
        return Lang.tr(translationKey);
    }
}
