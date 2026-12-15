package dev.render4u.util;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

import java.util.Locale;
import java.util.Map;

public final class KeyUtil {
    private static final int SDL_SCANCODE_LSHIFT = 225;
    private static final int SDL_SCANCODE_RSHIFT = 229;
    private static final String KEY_PREFIX = "key.keyboard.";
    private static final Map<String, String> KEY_ALIASES = Map.ofEntries(
            Map.entry("right.shift", "RSHIFT"),
            Map.entry("left.shift", "LSHIFT"),
            Map.entry("right.control", "RCTRL"),
            Map.entry("left.control", "LCTRL"),
            Map.entry("right.alt", "RALT"),
            Map.entry("left.alt", "LALT"),
            Map.entry("right.win", "RWIN"),
            Map.entry("right.gui", "RWIN"),
            Map.entry("left.win", "LWIN"),
            Map.entry("left.gui", "LWIN"),
            Map.entry("caps.lock", "CAPS"),
            Map.entry("scroll.lock", "SCRLK"),
            Map.entry("num.lock", "NUMLK"),
            Map.entry("print.screen", "PRTSC"),
            Map.entry("page.up", "PGUP"),
            Map.entry("page.down", "PGDN"),
            Map.entry("space", "SPACE"),
            Map.entry("enter", "ENTER"),
            Map.entry("escape", "ESC"),
            Map.entry("backspace", "BACK"),
            Map.entry("delete", "DEL"),
            Map.entry("insert", "INS"),
            Map.entry("home", "HOME"),
            Map.entry("end", "END"),
            Map.entry("tab", "TAB"),
            Map.entry("up", "UP"),
            Map.entry("down", "DOWN"),
            Map.entry("left", "LEFT"),
            Map.entry("right", "RIGHT")
    );

    private KeyUtil() {
    }

    public static String getKeyName(int key) {
        if (key == 0 || key == InputConstants.UNKNOWN.getValue()) {
            return "NONE";
        }

        try {
            InputConstants.Key k = InputConstants.Type.KEYBOARD.getOrCreate(key);
            String name = k.getName();
            if (name != null) {
                if (name.startsWith(KEY_PREFIX)) {
                    name = name.substring(KEY_PREFIX.length());
                }
                String alias = KEY_ALIASES.get(name);
                if (alias != null) {
                    return alias;
                }
                return name.replace(".", "").toUpperCase(Locale.ROOT);
            }
        } catch (Exception ignored) {
        }

        return "K" + key;
    }

    public static int parseKey(String input) {
        if (input == null || input.isBlank()) {
            return -1;
        }
        String upper = input.trim().toUpperCase(Locale.ROOT);
        if (upper.equals("NONE") || upper.equals("CLEAR") || upper.equals("NULL") || upper.equals("0")) {
            return 0;
        }
        for (Map.Entry<String, String> entry : KEY_ALIASES.entrySet()) {
            if (entry.getValue().equalsIgnoreCase(upper)) {
                int resolved = lookupKeyboardCode(KEY_PREFIX + entry.getKey());
                if (resolved >= 0) {
                    return resolved;
                }
            }
        }
        String lower = upper.toLowerCase(Locale.ROOT);
        int direct = lookupKeyboardCode(KEY_PREFIX + lower);
        if (direct >= 0) {
            return direct;
        }
        if (lower.startsWith("kp") && lower.length() > 2) {
            return lookupKeyboardCode(KEY_PREFIX + "keypad." + lower.substring(2));
        }
        return -1;
    }

    private static int lookupKeyboardCode(String translationKey) {
        try {
            InputConstants.Key key = InputConstants.getKey(translationKey);
            if (key != null && key != InputConstants.UNKNOWN && key.getType() == InputConstants.Type.KEYBOARD) {
                return key.getValue();
            }
        } catch (Exception ignored) {
        }
        return -1;
    }

    public static boolean isKeyMatch(int targetKey, int eventKey, int eventScancode) {
        if (targetKey <= 0 || targetKey == InputConstants.UNKNOWN.getValue()) {
            return false;
        }
        if (eventKey > 0) {
            if (targetKey == eventKey) {
                return true;
            }
            return (targetKey == InputConstants.KEY_RSHIFT && eventScancode == SDL_SCANCODE_RSHIFT)
                    || (targetKey == InputConstants.KEY_LSHIFT && eventScancode == SDL_SCANCODE_LSHIFT);
        }
        if (targetKey == eventScancode) {
            return true;
        }
        return (targetKey == InputConstants.KEY_RSHIFT || targetKey == SDL_SCANCODE_RSHIFT) && eventScancode == SDL_SCANCODE_RSHIFT
                || (targetKey == InputConstants.KEY_LSHIFT || targetKey == SDL_SCANCODE_LSHIFT) && eventScancode == SDL_SCANCODE_LSHIFT;
    }

    public static String getClipboard() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.keyboardHandler != null) {
                String clip = mc.keyboardHandler.getClipboard();
                return clip != null ? clip : "";
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    public static void setClipboard(String text) {
        if (text == null || text.isEmpty()) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.keyboardHandler != null) {
                mc.keyboardHandler.setClipboard(text);
            }
        } catch (Exception ignored) {
        }
    }
}
