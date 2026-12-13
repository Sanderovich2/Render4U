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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String FOLDER_NAME = Constants.getModId();
    private static final String CONFIG_FILE = "config.json";
    private static volatile boolean onboardingCompleted = false;
    private static volatile Path cachedDir = null;

    private ConfigManager() {
    }

    public static boolean isOnboardingCompleted() {
        return onboardingCompleted;
    }

    public static void setOnboardingCompleted(boolean completed) {
        onboardingCompleted = completed;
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

    public static synchronized void load() {
        Path path = getConfigFile();
        if (!Files.exists(path)) {
            return;
        }

        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            JsonObject root = GSON.fromJson(json, JsonObject.class);
            if (root == null) return;
            if (root.has("uiScale") && root.get("uiScale").isJsonPrimitive()) {
                ClickGuiScreen.uiScale = Math.max(0.50f, Math.min(1.50f, root.get("uiScale").getAsFloat()));
            }
            if (root.has("compact") && root.get("compact").isJsonPrimitive()) {
                ClickGuiScreen.compact = root.get("compact").getAsBoolean();
            }
            if (root.has("onboardingCompleted") && root.get("onboardingCompleted").isJsonPrimitive()) {
                onboardingCompleted = root.get("onboardingCompleted").getAsBoolean();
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
                        if (savedKey != 0) {
                            module.setKey(savedKey);
                        }
                    }

                    if (modObj.has("settings") && modObj.get("settings").isJsonObject()) {
                        JsonObject setObj = modObj.getAsJsonObject("settings");
                        for (Setting<?> setting : module.getSettings()) {
                            if (!setObj.has(setting.getName())) continue;
                            JsonElement el = setObj.get(setting.getName());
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
        } catch (Exception e) {
            Render4U.LOGGER.error("Failed to load config from {}", path, e);
        }
    }

    public static synchronized void save() {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("uiScale", ClickGuiScreen.uiScale);
            root.addProperty("compact", ClickGuiScreen.compact);
            root.addProperty("onboardingCompleted", onboardingCompleted);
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
                    if (setting instanceof BooleanSetting bs) {
                        setObj.addProperty(bs.getName(), bs.get());
                    } else if (setting instanceof NumberSetting ns) {
                        setObj.addProperty(ns.getName(), ns.get());
                    } else if (setting instanceof ModeSetting ms) {
                        setObj.addProperty(ms.getName(), ms.get());
                    } else if (setting instanceof ColorSetting cs) {
                        setObj.addProperty(cs.getName(), cs.get());
                    } else if (setting instanceof KeybindSetting ks) {
                        setObj.addProperty(ks.getName(), ks.get());
                    } else if (setting instanceof StringSetting ss) {
                        setObj.addProperty(ss.getName(), ss.get());
                    } else if (setting instanceof MultiModeSetting mms) {
                        JsonArray arr = new JsonArray();
                        for (String val : mms.get()) {
                            arr.add(val);
                        }
                        setObj.add(mms.getName(), arr);
                    } else if (setting instanceof OrderSetting os) {
                        JsonArray arr = new JsonArray();
                        for (String val : os.get()) {
                            arr.add(val);
                        }
                        setObj.add(os.getName(), arr);
                    }
                }
                modObj.add("settings", setObj);
                modsObj.add(module.getName(), modObj);
            }
            root.add("modules", modsObj);

            Path dir = getDir();
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }

            Path path = getConfigFile();
            Path tempPath = dir.resolve(CONFIG_FILE + ".tmp");
            Files.writeString(tempPath, GSON.toJson(root), StandardCharsets.UTF_8);
            try {
                Files.move(tempPath, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (Exception atomicNotSupported) {
                Files.move(tempPath, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            Render4U.LOGGER.error("Failed to save config", e);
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
