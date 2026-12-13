package dev.render4u.module.setting;

import dev.render4u.util.Lang;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public class OrderSetting extends Setting<List<String>> {
    private final List<String> allowedItems;
    private final Map<String, String> itemTranslationKeys = new HashMap<>();
    private final Map<String, BooleanSupplier> itemActiveSuppliers = new HashMap<>();

    public OrderSetting(String name, List<String> defaultOrder, String description, Supplier<Boolean> visibility) {
        super(name, normalize(defaultOrder, defaultOrder), description, visibility);
        this.allowedItems = List.copyOf(normalize(defaultOrder, defaultOrder));
    }

    public OrderSetting(String name, List<String> defaultOrder, String description) {
        this(name, defaultOrder, description, () -> true);
    }

    public OrderSetting(String name, List<String> defaultOrder) {
        this(name, defaultOrder, "", () -> true);
    }

    public OrderSetting(String name, String... defaultOrder) {
        this(name, Arrays.asList(defaultOrder));
    }

    private static List<String> normalize(List<String> candidate, List<String> allowed) {
        Set<String> allowedSet = new LinkedHashSet<>(allowed);
        List<String> result = new ArrayList<>(allowed.size());
        if (candidate != null) {
            for (String item : candidate) {
                if (item != null && allowedSet.contains(item) && !result.contains(item)) {
                    result.add(item);
                }
            }
        }
        for (String item : allowed) {
            if (!result.contains(item)) {
                result.add(item);
            }
        }
        return List.copyOf(result);
    }

    @Override
    public void set(List<String> newValue) {
        if (allowedItems == null) {
            super.set(newValue);
            return;
        }
        super.set(normalize(newValue, allowedItems));
    }

    public void move(int fromIndex, int toIndex) {
        List<String> current = get();
        if (current == null || fromIndex < 0 || toIndex < 0
                || fromIndex >= current.size() || toIndex >= current.size() || fromIndex == toIndex) {
            return;
        }
        List<String> updated = new ArrayList<>(current);
        String moved = updated.remove(fromIndex);
        updated.add(toIndex, moved);
        set(updated);
    }

    public OrderSetting withItemTranslation(String item, String translationKey) {
        if (item != null && translationKey != null) {
            itemTranslationKeys.put(item, translationKey);
        }
        return this;
    }

    public OrderSetting withItemActive(String item, BooleanSupplier activeSupplier) {
        if (item != null && activeSupplier != null) {
            itemActiveSuppliers.put(item, activeSupplier);
        }
        return this;
    }

    public String getItemDisplayName(String item) {
        String key = itemTranslationKeys.get(item);
        if (key != null && Lang.has(key)) {
            return Lang.tr(key);
        }
        return item;
    }

    public boolean isItemActive(String item) {
        BooleanSupplier supplier = itemActiveSuppliers.get(item);
        return supplier == null || supplier.getAsBoolean();
    }
}
