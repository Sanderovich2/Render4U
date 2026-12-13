package dev.render4u.gui;

import dev.render4u.render.display.Draw;
import dev.render4u.render.display.element.DrawRect;
import dev.render4u.render.font.msdf.MsdfFont;
import dev.render4u.util.animation.AnimUtil;
import dev.render4u.util.color.ColorMath;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class GuiStyle {
    public static final String GLYPH_LOGO = "A";
    public static final String GLYPH_SEARCH = "s";
    public static final String GLYPH_BRUSH = "E";

    public static final float MODAL_WIDTH = 240.0f;
    public static final float MODAL_ROUNDING = 10.0f;
    public static final float CARD_ROUNDING = 8.0f;
    public static final float CONTROL_ROUNDING = 5.0f;
    public static final float CHIP_ROUNDING = 4.5f;
    public static final float SCROLL_STEP = 26.0f;

    public static final float ANIM_SPEED_UI = 14.0f;
    public static final float ANIM_SPEED_FAST = 16.0f;
    public static final float ANIM_SPEED_PANEL = 18.0f;

    private static final String ELLIPSIS = "...";

    private GuiStyle() {
    }

    public static String truncate(MsdfFont font, String text, float size, float maxWidth) {
        if (text == null || text.isEmpty() || maxWidth <= 0.0f) {
            return "";
        }
        if (font.width(text, size) <= maxWidth) {
            return text;
        }
        String candidate = text;
        while (!candidate.isEmpty() && font.width(candidate + ELLIPSIS, size) > maxWidth) {
            candidate = candidate.substring(0, candidate.length() - 1);
        }
        return candidate + ELLIPSIS;
    }

    public static float cursorPulseAlpha() {
        return AnimUtil.pulse(160.0f);
    }

    public static boolean isHovered(float x, float y, float w, float h, float mx, float my) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    public static void drawCloseCross(GuiGraphicsExtractor g, float cx, float cy, float halfSize, float thickness, int color) {
        Draw.line(g, cx - halfSize, cy - halfSize, cx + halfSize, cy + halfSize, thickness, color);
        Draw.line(g, cx + halfSize, cy - halfSize, cx - halfSize, cy + halfSize, thickness, color);
    }

    public static void drawModalBackdrop(GuiGraphicsExtractor g, float w, float h, float alpha) {
        Draw.rect(g, 0, 0, w, h, 0, ColorMath.multiplyAlpha(ColorUtil.rgba(0, 0, 0, 96), alpha));
    }

    public static void drawModalShell(GuiGraphicsExtractor g, float x, float y, float w, float h, float k, float alpha) {
        DrawRect.create()
                .bounds(x, y, w, h)
                .rounding(14.0f * k)
                .bg(ColorUtil.rgb(17, 20, 32))
                .shadow(28.0f * k, 0.0f, 8.0f * k, ColorUtil.rgba(0, 0, 0, 221))
                .outline(1.0f, ColorUtil.rgba(255, 255, 255, 34))
                .alpha(alpha)
                .render(g);
    }
}
