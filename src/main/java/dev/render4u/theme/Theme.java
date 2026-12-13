package dev.render4u.theme;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.render4u.Constants;
import dev.render4u.Render4U;
import dev.render4u.config.ConfigManager;
import dev.render4u.util.Lang;
import dev.render4u.util.color.ColorMath;
import dev.render4u.util.color.ColorUtil;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Theme {
    public static final int FLOW_DURATION_MS = 2600;
    private static final float TWO_PI = (float) (Math.PI * 2.0);
    private static final float HALF_PHASE = 0.5F;
    private static final Gson GSON = new Gson();
    private static final String THEMES_RESOURCE = "/assets/" + Constants.getModId() + "/themes.json";
    private static final String THEMES_FILE = "themes.json";
    private static final String CUSTOM_ID_PREFIX = "custom_";

    public static final Theme DEFAULT_THEME = new Theme("purple", "Фиолетовый", "theme.purple", ColorUtil.rgb(201, 184, 251), ColorUtil.rgb(139, 92, 246), "#C9B8FB - #8B5CF6");
    private static final List<Theme> BASE_THEMES = loadBaseThemes();
    private static final List<Theme> CUSTOM_THEMES = new ArrayList<>();
    public static List<Theme> ALL = rebuildAll();
    public static volatile Theme current = ALL.isEmpty() ? DEFAULT_THEME : ALL.get(0);

    private final String id;
    private final String name;
    private final String translationKey;
    private final int firstColor;
    private final int secondColor;
    private final String hexDescription;
    private final boolean custom;

    public Theme(String id, String name, String translationKey, int firstColor, int secondColor, String hexDescription) {
        this(id, name, translationKey, firstColor, secondColor, hexDescription, false);
    }

    public Theme(String id, String name, String translationKey, int firstColor, int secondColor, String hexDescription, boolean custom) {
        this.id = id;
        this.name = name;
        this.translationKey = translationKey;
        this.firstColor = ColorUtil.opaque(firstColor);
        this.secondColor = ColorUtil.opaque(secondColor);
        this.hexDescription = hexDescription;
        this.custom = custom;
    }

    private static List<Theme> loadBaseThemes() {
        List<Theme> list = new ArrayList<>();

        try {
            Path customPath = ConfigManager.getDir().resolve(THEMES_FILE);
            if (Files.exists(customPath)) {
                String json = Files.readString(customPath, StandardCharsets.UTF_8);
                parseThemesJson(json, list, false);
            }
        } catch (Exception e) {
            Render4U.LOGGER.warn("Failed to load custom themes.json", e);
        }

        if (list.isEmpty()) {
            try (InputStream in = Theme.class.getResourceAsStream(THEMES_RESOURCE)) {
                if (in != null) {
                    String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                    parseThemesJson(json, list, false);
                }
            } catch (Exception e) {
                Render4U.LOGGER.warn("Failed to load bundled themes.json resource", e);
            }
        }

        if (list.isEmpty()) {
            list.add(DEFAULT_THEME);
        }

        return Collections.unmodifiableList(list);
    }

    public static List<Theme> loadThemes() {
        return rebuildAll();
    }

    private static synchronized List<Theme> rebuildAll() {
        List<Theme> merged = new ArrayList<>(BASE_THEMES.size() + CUSTOM_THEMES.size());
        merged.addAll(BASE_THEMES);
        merged.addAll(CUSTOM_THEMES);
        ALL = Collections.unmodifiableList(merged);
        return ALL;
    }

    private static void parseThemesJson(String json, List<Theme> out, boolean custom) {
        JsonArray array = GSON.fromJson(json, JsonArray.class);
        if (array == null) return;

        for (JsonElement el : array) {
            if (!el.isJsonObject()) continue;
            JsonObject obj = el.getAsJsonObject();

            String id = obj.has("id") ? obj.get("id").getAsString() : "";
            String name = obj.has("name") ? obj.get("name").getAsString() : id;
            String translationKey = obj.has("translationKey") ? obj.get("translationKey").getAsString() : null;

            int firstColor = ColorUtil.WHITE;
            if (obj.has("firstColor")) {
                firstColor = ColorUtil.parseHex(obj.get("firstColor").getAsString());
            }

            int secondColor = firstColor;
            if (obj.has("secondColor")) {
                secondColor = ColorUtil.parseHex(obj.get("secondColor").getAsString());
            }

            String desc = obj.has("hexDescription")
                    ? obj.get("hexDescription").getAsString()
                    : formatHexDescription(firstColor, secondColor);

            out.add(new Theme(id, name, translationKey, firstColor, secondColor, desc, custom));
        }
    }

    public static String formatHexDescription(int firstColor, int secondColor) {
        return ColorUtil.toRgbHex(firstColor) + " - " + ColorUtil.toRgbHex(secondColor);
    }

    public static synchronized Theme addCustom(String name, int firstColor, int secondColor) {
        String cleanName = sanitizeName(name);
        String id = nextCustomId();
        Theme theme = new Theme(id, cleanName, null, firstColor, secondColor, formatHexDescription(firstColor, secondColor), true);
        CUSTOM_THEMES.add(theme);
        rebuildAll();
        return theme;
    }

    public static synchronized Theme updateCustom(Theme target, String name, int firstColor, int secondColor) {
        if (target == null || !target.isCustom()) {
            return addCustom(name, firstColor, secondColor);
        }
        String cleanName = sanitizeName(name);
        int idx = CUSTOM_THEMES.indexOf(target);
        if (idx < 0) {
            return addCustom(cleanName, firstColor, secondColor);
        }
        Theme updated = new Theme(target.id, cleanName, null, firstColor, secondColor, formatHexDescription(firstColor, secondColor), true);
        CUSTOM_THEMES.set(idx, updated);
        rebuildAll();
        if (current == target) {
            current = updated;
        }
        return updated;
    }

    public static synchronized boolean removeCustom(Theme target) {
        if (target == null || !target.isCustom()) {
            return false;
        }
        boolean removed = CUSTOM_THEMES.remove(target);
        if (removed) {
            rebuildAll();
            if (current == target) {
                current = ALL.isEmpty() ? DEFAULT_THEME : ALL.get(0);
            }
        }
        return removed;
    }

    public static synchronized List<Theme> getCustomThemes() {
        return List.copyOf(CUSTOM_THEMES);
    }

    public static synchronized void setCurrent(Theme theme) {
        if (theme != null) {
            current = theme;
        }
    }

    public static synchronized void setCustomThemes(List<Theme> themes) {
        CUSTOM_THEMES.clear();
        if (themes != null) {
            for (Theme t : themes) {
                if (t == null) continue;
                String id = (t.id != null && !t.id.isBlank() && !idExists(t.id)) ? t.id.trim() : nextCustomId();
                CUSTOM_THEMES.add(new Theme(id, sanitizeName(t.name), null, t.firstColor, t.secondColor,
                        formatHexDescription(t.firstColor, t.secondColor), true));
            }
        }
        rebuildAll();
    }

    private static boolean idExists(String candidate) {
        for (Theme t : BASE_THEMES) {
            if (candidate.equalsIgnoreCase(t.id)) {
                return true;
            }
        }
        for (Theme t : CUSTOM_THEMES) {
            if (candidate.equalsIgnoreCase(t.id)) {
                return true;
            }
        }
        return false;
    }

    private static String sanitizeName(String name) {
        if (name == null) return Lang.tr("themeNamePlaceholder");
        String trimmed = name.trim();
        return trimmed.isEmpty() ? Lang.tr("themeNamePlaceholder") : trimmed;
    }

    private static String nextCustomId() {
        int index = 1;
        while (true) {
            String candidate = CUSTOM_ID_PREFIX + index;
            if (!idExists(candidate)) {
                return candidate;
            }
            index++;
        }
    }

    public static Theme find(String nameOrId) {
        if (nameOrId == null) return current;
        String needle = nameOrId.trim();
        if (needle.isEmpty()) return current;
        for (Theme t : ALL) {
            if ((t.id != null && t.id.equalsIgnoreCase(needle))
                    || (t.name != null && t.name.equalsIgnoreCase(needle))
                    || (t.translationKey != null && t.translationKey.equalsIgnoreCase(needle))
                    || t.getName().equalsIgnoreCase(needle)) {
                return t;
            }
        }
        return current;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        if (translationKey != null && Lang.has(translationKey)) {
            return Lang.tr(translationKey);
        }
        return name;
    }

    public String getRawName() {
        return name;
    }

    public String getTranslationKey() {
        return translationKey;
    }

    public int getFirstColor() {
        return firstColor;
    }

    public int getSecondColor() {
        return secondColor;
    }

    public int flowFirst() {
        return flowFirst(firstColor, secondColor);
    }

    public int flowSecond() {
        return flowSecond(firstColor, secondColor);
    }

    public int flowMid() {
        return flowMid(firstColor, secondColor);
    }

    public static int flowFirst(int first, int second) {
        return first == second ? first : ColorMath.lerp(first, second, flowWave(flowPhase()));
    }

    public static int flowSecond(int first, int second) {
        return first == second ? first : ColorMath.lerp(first, second, flowWave(flowPhase() + HALF_PHASE));
    }

    public static int flowMid(int first, int second) {
        return first == second ? first : ColorMath.lerp(first, second, flowWave(flowPhase() + 0.25F));
    }

    private static float flowPhase() {
        return (float) (System.currentTimeMillis() % FLOW_DURATION_MS) / (float) FLOW_DURATION_MS;
    }

    private static float flowWave(float value) {
        return 0.5F - 0.5F * (float) Math.cos(value * TWO_PI);
    }

    public String getHexDescription() {
        return hexDescription;
    }

    public boolean isCustom() {
        return custom;
    }
}
