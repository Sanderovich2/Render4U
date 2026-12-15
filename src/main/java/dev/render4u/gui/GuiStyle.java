package dev.render4u.gui;

import dev.render4u.render.display.Draw;
import dev.render4u.render.display.element.DrawRect;
import dev.render4u.render.font.msdf.MsdfFont;
import dev.render4u.util.animation.AnimUtil;
import dev.render4u.util.color.ColorMath;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.LinkedHashMap;
import java.util.Map;

public final class GuiStyle {
    public static final String GLYPH_LOGO = "A";
    public static final String GLYPH_SEARCH = "s";
    public static final String GLYPH_BRUSH = "E";

    public static final float MODAL_WIDTH = 240.0f;
    public static final float MODAL_PAD_X = 14.0f;
    public static final float MODAL_INNER_W = MODAL_WIDTH - MODAL_PAD_X * 2.0f;
    public static final float MODAL_ROUNDING = 10.0f;
    public static final float CARD_ROUNDING = 8.0f;
    public static final float CONTROL_ROUNDING = 5.0f;
    public static final float CHIP_ROUNDING = 4.5f;
    public static final float SCROLL_STEP = 26.0f;

    public static final float ANIM_SPEED_UI = 14.0f;
    public static final float ANIM_SPEED_FAST = 16.0f;
    public static final float ANIM_SPEED_PANEL = 18.0f;

    public static final int BG_WINDOW = ColorUtil.rgb(14, 17, 26);
    public static final int BG_MODAL = ColorUtil.rgb(17, 20, 32);
    public static final int BG_CARD = ColorUtil.rgb(21, 26, 40);
    public static final int BG_CARD_HOVER = ColorUtil.rgb(28, 35, 54);
    public static final int BG_INPUT = ColorUtil.rgb(20, 23, 36);
    public static final int BG_INPUT_HOVER = ColorUtil.rgb(26, 31, 48);
    public static final int BG_CONTROL = ColorUtil.rgb(45, 42, 59);
    public static final int BG_CONTROL_HOVER = ColorUtil.rgb(61, 56, 79);
    public static final int BG_SURFACE = ColorUtil.rgba(20, 24, 36, 64);
    public static final int BG_SURFACE_HOVER = ColorUtil.rgba(31, 36, 54, 102);
    public static final int BG_PANEL_GLASS = ColorUtil.rgba(13, 15, 23, 240);
    public static final int BG_OVERLAY = ColorUtil.rgba(10, 12, 20, 225);
    public static final int BG_ELEVATED = ColorUtil.rgba(18, 22, 36, 190);
    public static final int BG_ELEVATED_HOVER = ColorUtil.rgba(26, 33, 52, 215);
    public static final int BG_CHIP = ColorUtil.rgba(255, 255, 255, 14);
    public static final int BG_CHIP_HOVER = ColorUtil.rgba(255, 255, 255, 28);
    public static final int BG_BUTTON = ColorUtil.rgb(34, 38, 54);
    public static final int BG_BUTTON_HOVER = ColorUtil.rgb(46, 52, 72);
    public static final int BG_TRACK = ColorUtil.rgb(42, 46, 61);
    public static final int BG_TRACK_EMPTY = ColorUtil.rgb(34, 34, 46);
    public static final int BG_ALPHA_CHECKER = ColorUtil.rgb(30, 30, 40);
    public static final int BG_EDIT_INPUT = ColorUtil.rgb(30, 34, 53);
    public static final int BG_BTN_IDLE = ColorUtil.rgb(36, 43, 59);
    public static final int BG_BTN_HOVER = ColorUtil.rgb(53, 61, 80);
    public static final int BG_ROW_HOVER = ColorUtil.rgba(255, 255, 255, 20);
    public static final int BG_TOGGLE_OFF = ColorUtil.rgb(12, 15, 22);
    public static final int BG_CHIP_TILE = ColorUtil.rgba(255, 255, 255, 16);
    public static final int BG_CHIP_ACTIVE = ColorUtil.rgba(255, 255, 255, 30);
    public static final int BG_ADD_TILE = ColorUtil.rgba(255, 255, 255, 18);
    public static final int TEXT_PRIMARY = ColorUtil.rgb(226, 232, 240);
    public static final int TEXT_SECONDARY = ColorUtil.rgb(203, 213, 225);
    public static final int TEXT_BRIGHT = ColorUtil.rgb(214, 221, 232);
    public static final int TEXT_CHIP_IDLE = ColorUtil.rgb(209, 213, 219);
    public static final int TEXT_MUTED = ColorUtil.rgb(148, 163, 184);
    public static final int TEXT_SUBTLE = ColorUtil.rgb(156, 163, 175);
    public static final int TEXT_KNOB_IDLE = ColorUtil.rgb(150, 156, 168);
    public static final int TEXT_CLOSE_IDLE = ColorUtil.rgb(136, 146, 176);
    public static final int TEXT_SUB_DESC = ColorUtil.rgb(117, 130, 152);
    public static final int TEXT_ICON_DIM = ColorUtil.rgb(114, 115, 121);
    public static final int TEXT_CRUMB_INACTIVE = ColorUtil.rgb(107, 114, 128);
    public static final int TEXT_DIM = ColorUtil.rgb(100, 116, 139);
    public static final int TEXT_SECTION = ColorUtil.rgb(91, 100, 118);
    public static final int TEXT_CRUMB_DIV = ColorUtil.rgb(75, 85, 99);
    public static final int TEXT_DARK_ACCENT = ColorUtil.rgb(27, 19, 51);
    public static final int BORDER_SUBTLE = ColorUtil.rgba(255, 255, 255, 24);
    public static final int BORDER_WINDOW = ColorUtil.rgba(255, 255, 255, 32);
    public static final int BORDER_MODAL = ColorUtil.rgba(255, 255, 255, 34);
    public static final int BORDER_ADD_BADGE = ColorUtil.rgba(255, 255, 255, 42);
    public static final int BORDER_CONTROL = ColorUtil.rgba(255, 255, 255, 51);
    public static final int BORDER_INPUT_HOVER = ColorUtil.rgba(255, 255, 255, 53);
    public static final int BORDER_HOVER = ColorUtil.rgba(255, 255, 255, 56);
    public static final int BORDER_PICKER = ColorUtil.rgba(255, 255, 255, 68);
    public static final int BORDER_BRIGHT = ColorUtil.rgba(255, 255, 255, 70);
    public static final int BORDER_HOVER_BRIGHT = ColorUtil.rgba(255, 255, 255, 102);
    public static final int BORDER_CARD = ColorUtil.rgba(45, 56, 77, 34);
    public static final int BORDER_SEARCH_IDLE = ColorUtil.rgba(46, 56, 77, 34);
    public static final int DANGER_BG = ColorUtil.rgba(239, 68, 68, 51);
    public static final int DANGER_BG_HOVER = ColorUtil.rgba(239, 68, 68, 79);
    public static final int DANGER_TEXT = ColorUtil.rgb(248, 113, 113);
    public static final int DANGER_TEXT_SOFT = ColorUtil.rgb(252, 165, 165);
    public static final int SHADOW_CARD = ColorUtil.rgba(0, 0, 0, 64);
    public static final int SHADOW_CARD_HOVER = ColorUtil.rgba(0, 0, 0, 80);
    public static final int SHADOW_SCRIM = ColorUtil.rgba(0, 0, 0, 96);
    public static final int SHADOW_WINDOW_SCRIM = ColorUtil.rgba(0, 0, 0, 140);
    public static final int SHADOW_TOOLTIP = ColorUtil.rgba(0, 0, 0, 153);
    public static final int SHADOW_WINDOW = ColorUtil.rgba(0, 0, 0, 165);
    public static final int SHADOW_DARK = ColorUtil.rgba(0, 0, 0, 185);
    public static final int SHADOW_POPUP = ColorUtil.rgba(0, 0, 0, 221);

    private static final String ELLIPSIS = "...";
    private static final int TRUNCATE_CACHE_SIZE = 512;
    private static final Map<TruncateKey, String> TRUNCATE_CACHE = new LinkedHashMap<>(128, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<TruncateKey, String> eldest) {
            return size() > TRUNCATE_CACHE_SIZE;
        }
    };

    private record TruncateKey(MsdfFont font, String text, int sizeBits, int maxWidthCents, boolean fromStart) {
    }

    private GuiStyle() {
    }

    public static synchronized void clearTextCache() {
        TRUNCATE_CACHE.clear();
    }

    public static String truncate(MsdfFont font, String text, float size, float maxWidth) {
        if (text == null || text.isEmpty() || maxWidth <= 0.0f) {
            return "";
        }
        TruncateKey key = new TruncateKey(font, text, Float.floatToIntBits(size), Math.round(maxWidth * 100.0f), false);
        synchronized (TRUNCATE_CACHE) {
            String cached = TRUNCATE_CACHE.get(key);
            if (cached != null) {
                return cached;
            }
        }
        String computed = computeTruncateEnd(font, text, size, maxWidth);
        synchronized (TRUNCATE_CACHE) {
            TRUNCATE_CACHE.put(key, computed);
        }
        return computed;
    }

    public static String truncateStart(MsdfFont font, String text, float size, float maxWidth) {
        if (text == null || text.isEmpty() || maxWidth <= 0.0f) {
            return "";
        }
        TruncateKey key = new TruncateKey(font, text, Float.floatToIntBits(size), Math.round(maxWidth * 100.0f), true);
        synchronized (TRUNCATE_CACHE) {
            String cached = TRUNCATE_CACHE.get(key);
            if (cached != null) {
                return cached;
            }
        }
        String computed = computeTruncateStart(font, text, size, maxWidth);
        synchronized (TRUNCATE_CACHE) {
            TRUNCATE_CACHE.put(key, computed);
        }
        return computed;
    }

    private static String computeTruncateEnd(MsdfFont font, String text, float size, float maxWidth) {
        if (font.width(text, size) <= maxWidth) {
            return text;
        }
        int[] offsets = codePointOffsets(text);
        int lo = 0;
        int hi = offsets.length - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            String candidate = text.substring(0, offsets[mid]) + ELLIPSIS;
            if (font.measureWidth(candidate, size) <= maxWidth) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo == 0 ? ELLIPSIS : text.substring(0, offsets[lo]) + ELLIPSIS;
    }

    private static String computeTruncateStart(MsdfFont font, String text, float size, float maxWidth) {
        if (font.width(text, size) <= maxWidth) {
            return text;
        }
        int[] offsets = codePointOffsets(text);
        int lo = 1;
        int hi = offsets.length - 1;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (font.measureWidth(text.substring(offsets[mid]), size) <= maxWidth) {
                hi = mid;
            } else {
                lo = mid + 1;
            }
        }
        return lo >= offsets.length - 1 ? "" : text.substring(offsets[lo]);
    }

    private static int[] codePointOffsets(String text) {
        int cpCount = text.codePointCount(0, text.length());
        int[] offsets = new int[cpCount + 1];
        int charIndex = 0;
        for (int i = 0; i < cpCount; i++) {
            offsets[i] = charIndex;
            charIndex += Character.charCount(text.codePointAt(charIndex));
        }
        offsets[cpCount] = text.length();
        return offsets;
    }

    public static String backspace(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        int end = text.offsetByCodePoints(text.length(), -1);
        return text.substring(0, end);
    }

    public static float cursorPulseAlpha() {
        return AnimUtil.pulse(160.0f);
    }

    public static boolean isHovered(float x, float y, float w, float h, float mx, float my) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    public static int hoverOutlineColor(int idleColor, int accentColor, float hoverProgress) {
        return ColorMath.lerp(idleColor, ColorMath.multiplyAlpha(accentColor, 0.55f), hoverProgress);
    }

    public static void drawCloseCross(GuiGraphicsExtractor g, float cx, float cy, float halfSize, float thickness, int color) {
        Draw.line(g, cx - halfSize, cy - halfSize, cx + halfSize, cy + halfSize, thickness, color);
        Draw.line(g, cx + halfSize, cy - halfSize, cx - halfSize, cy + halfSize, thickness, color);
    }

    public static void drawModalBackdrop(GuiGraphicsExtractor g, float w, float h, float alpha) {
        Draw.rect(g, 0, 0, w, h, 0, ColorMath.multiplyAlpha(SHADOW_SCRIM, alpha));
    }

    public static void drawModalShell(GuiGraphicsExtractor g, float x, float y, float w, float h, float k, float alpha) {
        DrawRect.create()
                .bounds(x, y, w, h)
                .rounding(14.0f * k)
                .bg(BG_MODAL)
                .shadow(28.0f * k, 0.0f, 8.0f * k, SHADOW_POPUP)
                .outline(1.0f, BORDER_MODAL)
                .alpha(alpha)
                .render(g);
    }
}
