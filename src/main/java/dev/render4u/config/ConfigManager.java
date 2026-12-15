package dev.render4u.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.render4u.Constants;
import dev.render4u.Render4U;
import dev.render4u.gui.ClickGuiScreen;
import dev.render4u.module.Module;
import dev.render4u.module.ModuleManager;
import dev.render4u.module.setting.*;
import dev.render4u.theme.Theme;
import dev.render4u.util.Lang;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.Minecraft;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String FOLDER_NAME = Constants.getModId();
    private static final String CONFIG_FILE = "config.json";
    private static final String CONFIGS_FOLDER = "configs";
    private static final String CONFIG_EXT = ".json";
    private static final String DEFAULT_PRESET = "default";
    private static final long DEBOUNCE_MS = 400L;
    private static volatile boolean onboardingCompleted = false;
    private static volatile String activePreset = DEFAULT_PRESET;
    private static volatile Path cachedDir = null;
    private static volatile boolean dirty = false;
    private static volatile long dirtyAtMs = 0L;

    private ConfigManager() {
    }

    public static boolean isOnboardingCompleted() {
        return onboardingCompleted;
    }

    public static void setOnboardingCompleted(boolean completed) {
        onboardingCompleted = completed;
    }

    public static String getActivePreset() {
        return activePreset;
    }

    public static Path getDir() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.gameDirectory != null) {
                Path dir = mc.gameDirectory.toPath().toAbsolutePath().normalize().resolve(FOLDER_NAME);
                cachedDir = dir;
                return dir;
            }
        } catch (Exception ignored) {
        }
        if (cachedDir != null) {
            return cachedDir;
        }
        return Path.of(FOLDER_NAME).toAbsolutePath().normalize();
    }

    public static Path getConfigFile() {
        return getDir().resolve(CONFIG_FILE);
    }

    public static Path getConfigsDir() {
        return getDir().resolve(CONFIGS_FOLDER);
    }

    public static String sanitizePresetName(String name) {
        if (name == null) {
            return "";
        }
        String trimmed = name.trim().toLowerCase(Locale.ROOT);
        if (trimmed.endsWith(CONFIG_EXT)) {
            trimmed = trimmed.substring(0, trimmed.length() - CONFIG_EXT.length());
        }
        StringBuilder sb = new StringBuilder(trimmed.length());
        for (int i = 0; i < trimmed.length(); i++) {
            char ch = trimmed.charAt(i);
            if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9') || ch == '-' || ch == '_') {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    public static Path getPresetFile(String name) {
        String clean = sanitizePresetName(name);
        if (clean.isEmpty()) {
            throw new IllegalArgumentException("Invalid config preset name");
        }
        return getConfigsDir().resolve(clean + CONFIG_EXT);
    }

    public static List<String> listPresets() {
        Path dir = getConfigsDir();
        if (!Files.isDirectory(dir)) {
            return Collections.emptyList();
        }
        List<String> names = new ArrayList<>();
        try (Stream<Path> stream = Files.list(dir)) {
            stream.filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .filter(f -> f.endsWith(CONFIG_EXT))
                    .map(f -> f.substring(0, f.length() - CONFIG_EXT.length()))
                    .sorted()
                    .forEach(names::add);
        } catch (Exception e) {
            Render4U.LOGGER.warn("Failed to list config presets", e);
        }
        return names;
    }

    public static synchronized boolean savePreset(String name) {
        String clean = sanitizePresetName(name);
        if (clean.isEmpty()) {
            return false;
        }
        activePreset = clean;
        boolean ok = writeConfigFile(getPresetFile(clean));
        if (ok) {
            writeConfigFile(getConfigFile());
        }
        return ok;
    }

    public static synchronized boolean loadPreset(String name) {
        String clean = sanitizePresetName(name);
        if (clean.isEmpty()) {
            return false;
        }
        Path presetFile = getPresetFile(clean);
        if (!Files.exists(presetFile)) {
            return false;
        }
        if (!readConfigFile(presetFile, false)) {
            return false;
        }
        activePreset = clean;
        writeConfigFile(getConfigFile());
        return true;
    }

    public static synchronized boolean deletePreset(String name) {
        String clean = sanitizePresetName(name);
        if (clean.isEmpty()) {
            return false;
        }
        try {
            boolean deleted = Files.deleteIfExists(getPresetFile(clean));
            if (deleted && clean.equals(activePreset)) {
                activePreset = DEFAULT_PRESET;
                writeConfigFile(getConfigFile());
            }
            return deleted;
        } catch (Exception e) {
            Render4U.LOGGER.warn("Failed to delete preset {}", clean, e);
            return false;
        }
    }

    public static synchronized void load() {
        readConfigFile(getConfigFile(), true);
    }

    private static boolean readConfigFile(Path path, boolean applyGlobalMeta) {
        if (!Files.exists(path)) {
            return false;
        }

        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            JsonObject root = GSON.fromJson(json, JsonObject.class);
            if (root == null) return false;
            if (root.has("uiScale") && root.get("uiScale").isJsonPrimitive()) {
                ClickGuiScreen.uiScale = Math.max(0.50f, Math.min(1.50f, root.get("uiScale").getAsFloat()));
            }
            if (root.has("compact") && root.get("compact").isJsonPrimitive()) {
                ClickGuiScreen.compact = root.get("compact").getAsBoolean();
            }
            if (applyGlobalMeta) {
                if (root.has("onboardingCompleted") && root.get("onboardingCompleted").isJsonPrimitive()) {
                    onboardingCompleted = root.get("onboardingCompleted").getAsBoolean();
                }
                if (root.has("activePreset") && root.get("activePreset").isJsonPrimitive()) {
                    String loadedPreset = sanitizePresetName(root.get("activePreset").getAsString());
                    if (!loadedPreset.isEmpty()) {
                        activePreset = loadedPreset;
                    }
                }
                if (root.has("language") && root.get("language").isJsonPrimitive()) {
                    String langName = root.get("language").getAsString();
                    for (Lang l : Lang.values()) {
                        if (l.name().equalsIgnoreCase(langName)) {
                            Lang.current = l;
                            break;
                        }
                    }
                }
            }
            List<Theme> customThemes = new ArrayList<>();
            if (root.has("customThemes") && root.get("customThemes").isJsonArray()) {
                for (JsonElement el : root.getAsJsonArray("customThemes")) {
                    if (!el.isJsonObject()) continue;
                    JsonObject obj = el.getAsJsonObject();
                    try {
                        String id = obj.has("id") ? obj.get("id").getAsString() : "";
                        String name = obj.has("name") ? obj.get("name").getAsString() : id;
                        int firstColor = readThemeColor(obj, "firstColor", Theme.DEFAULT_THEME.getFirstColor());
                        int secondColor = readThemeColor(obj, "secondColor", firstColor);
                        customThemes.add(new Theme(id, name, null, firstColor, secondColor,
                                Theme.formatHexDescription(firstColor, secondColor), true));
                    } catch (Exception e) {
                        Render4U.LOGGER.warn("Failed to parse custom theme entry", e);
                    }
                }
            }
            Theme.setCustomThemes(customThemes);
            if (root.has("theme") && root.get("theme").isJsonPrimitive()) {
                String themeName = root.get("theme").getAsString();
                Theme.setCurrent(Theme.find(themeName));
            }
            if (root.has("dragOffsets") && root.get("dragOffsets").isJsonObject()) {
                dev.render4u.render.drag.DragManager.INSTANCE.fromJson(root.getAsJsonObject("dragOffsets"));
            } else {
                dev.render4u.render.drag.DragManager.INSTANCE.resetAll();
            }
            if (root.has("modules") && root.get("modules").isJsonObject()) {
                JsonObject modsObj = root.getAsJsonObject("modules");
                for (Module module : ModuleManager.getModules()) {
                    if (!modsObj.has(module.getName()) || !modsObj.get(module.getName()).isJsonObject()) {
                        continue;
                    }
                    JsonObject modObj = modsObj.getAsJsonObject(module.getName());

                    if (modObj.has("enabled") && modObj.get("enabled").isJsonPrimitive()) {
                        boolean enabled = modObj.get("enabled").getAsBoolean();
                        if (module.isEnabled() != enabled) {
                            module.setEnabled(enabled);
                        }
                    }

                    if (modObj.has("key") && modObj.get("key").isJsonPrimitive()) {
                        int savedKey = modObj.get("key").getAsInt();
                        module.setKey(Math.max(0, savedKey));
                    }

                    if (modObj.has("settings") && modObj.get("settings").isJsonObject()) {
                        JsonObject setObj = modObj.getAsJsonObject("settings");
                        for (Setting<?> setting : module.getSettings()) {
                            String cfgKey = setObj.has(setting.getConfigKey())
                                    ? setting.getConfigKey()
                                    : (setObj.has(setting.getName()) ? setting.getName() : null);
                            if (cfgKey == null) continue;
                            JsonElement el = setObj.get(cfgKey);
                            try {
                                if (setting instanceof BooleanSetting bs && el.isJsonPrimitive()) {
                                    bs.set(el.getAsBoolean());
                                } else if (setting instanceof NumberSetting ns && el.isJsonPrimitive()) {
                                    ns.set(el.getAsDouble());
                                } else if (setting instanceof ModeSetting ms && el.isJsonPrimitive()) {
                                    ms.set(el.getAsString());
                                } else if (setting instanceof ColorSetting cs && el.isJsonPrimitive()) {
                                    cs.set(el.getAsInt());
                                } else if (setting instanceof KeybindSetting ks && el.isJsonPrimitive()) {
                                    ks.set(el.getAsInt());
                                } else if (setting instanceof StringSetting ss && el.isJsonPrimitive()) {
                                    ss.set(el.getAsString());
                                } else if (setting instanceof MultiModeSetting mms && el.isJsonArray()) {
                                    Set<String> selected = new LinkedHashSet<>();
                                    for (JsonElement item : el.getAsJsonArray()) {
                                        if (item.isJsonPrimitive()) {
                                            selected.add(item.getAsString());
                                        }
                                    }
                                    mms.set(selected);
                                } else if (setting instanceof OrderSetting os && el.isJsonArray()) {
                                    List<String> order = new ArrayList<>();
                                    for (JsonElement item : el.getAsJsonArray()) {
                                        if (item.isJsonPrimitive()) {
                                            order.add(item.getAsString());
                                        }
                                    }
                                    os.set(order);
                                }
                            } catch (Exception e) {
                                Render4U.LOGGER.warn("Failed to load setting {} for module {}", setting.getName(), module.getName(), e);
                            }
                        }
                    }
                }
            }
            Render4U.LOGGER.info("Config loaded successfully from {}", path);
            return true;
        } catch (Exception e) {
            Render4U.LOGGER.error("Failed to load config from {}", path, e);
            return false;
        }
    }

    public static void markDirty() {
        dirty = true;
        dirtyAtMs = System.currentTimeMillis();
    }

    public static void flushIfDirty() {
        if (dirty && System.currentTimeMillis() - dirtyAtMs >= DEBOUNCE_MS) {
            save();
        }
    }

    public static synchronized void save() {
        dirty = false;
        writeConfigFile(getConfigFile());
    }

    private static boolean writeConfigFile(Path path) {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("uiScale", ClickGuiScreen.uiScale);
            root.addProperty("compact", ClickGuiScreen.compact);
            root.addProperty("onboardingCompleted", onboardingCompleted);
            root.addProperty("activePreset", activePreset);
            if (Theme.current != null) {
                root.addProperty("theme", Theme.current.getId() != null ? Theme.current.getId() : Theme.current.getRawName());
            }
            List<Theme> customThemes = Theme.getCustomThemes();
            JsonArray themesArr = new JsonArray();
            for (Theme t : customThemes) {
                JsonObject tObj = new JsonObject();
                tObj.addProperty("id", t.getId());
                tObj.addProperty("name", t.getRawName());
                tObj.addProperty("firstColor", ColorUtil.toRgbHex(t.getFirstColor()));
                tObj.addProperty("secondColor", ColorUtil.toRgbHex(t.getSecondColor()));
                themesArr.add(tObj);
            }
            root.add("customThemes", themesArr);
            if (Lang.current != null) {
                root.addProperty("language", Lang.current.name());
            }
            root.add("dragOffsets", dev.render4u.render.drag.DragManager.INSTANCE.toJson());
            JsonObject modsObj = new JsonObject();
            for (Module module : ModuleManager.getModules()) {
                JsonObject modObj = new JsonObject();
                modObj.addProperty("enabled", module.isEnabled());
                modObj.addProperty("key", module.getKey());

                JsonObject setObj = new JsonObject();
                for (Setting<?> setting : module.getSettings()) {
                    String cfgKey = setting.getConfigKey();
                    if (setting instanceof BooleanSetting bs) {
                        setObj.addProperty(cfgKey, bs.get());
                    } else if (setting instanceof NumberSetting ns) {
                        setObj.addProperty(cfgKey, ns.get());
                    } else if (setting instanceof ModeSetting ms) {
                        setObj.addProperty(cfgKey, ms.get());
                    } else if (setting instanceof ColorSetting cs) {
                        setObj.addProperty(cfgKey, cs.get());
                    } else if (setting instanceof KeybindSetting ks) {
                        setObj.addProperty(cfgKey, ks.get());
                    } else if (setting instanceof StringSetting ss) {
                        setObj.addProperty(cfgKey, ss.get());
                    } else if (setting instanceof MultiModeSetting mms) {
                        JsonArray arr = new JsonArray();
                        for (String val : mms.get()) {
                            arr.add(val);
                        }
                        setObj.add(cfgKey, arr);
                    } else if (setting instanceof OrderSetting os) {
                        JsonArray arr = new JsonArray();
                        for (String val : os.get()) {
                            arr.add(val);
                        }
                        setObj.add(cfgKey, arr);
                    }
                }
                modObj.add("settings", setObj);
                modsObj.add(module.getName(), modObj);
            }
            root.add("modules", modsObj);

            Path parentDir = path.getParent();
            if (parentDir != null && !Files.exists(parentDir)) {
                Files.createDirectories(parentDir);
            }

            Path tempPath = path.resolveSibling(path.getFileName().toString() + ".tmp");
            Files.writeString(tempPath, GSON.toJson(root), StandardCharsets.UTF_8);
            try {
                Files.move(tempPath, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (Exception atomicNotSupported) {
                Files.move(tempPath, path, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (Exception e) {
            Render4U.LOGGER.error("Failed to save config to {}", path, e);
            return false;
        }
    }

    private static int readThemeColor(JsonObject obj, String key, int fallback) {
        if (!obj.has(key) || !obj.get(key).isJsonPrimitive()) {
            return fallback;
        }
        var prim = obj.getAsJsonPrimitive(key);
        if (prim.isNumber()) {
            return ColorUtil.opaque(prim.getAsInt());
        }
        return ColorUtil.parseHex(prim.getAsString());
    }
}
