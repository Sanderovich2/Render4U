package dev.render4u.gui.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.render4u.config.ConfigManager;
import dev.render4u.gui.ClickGuiScreen;
import dev.render4u.gui.GuiStyle;
import dev.render4u.module.setting.Setting;
import dev.render4u.module.setting.StringSetting;
import dev.render4u.render.display.Draw;
import dev.render4u.render.display.element.DrawRect;
import dev.render4u.render.font.msdf.MsdfFonts;
import dev.render4u.theme.Theme;
import dev.render4u.util.KeyUtil;
import dev.render4u.util.color.ColorMath;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

public class StringSettingRender extends SettingRender {
    private StringSetting focusedSetting = null;

    public StringSettingRender(ClickGuiScreen gui) {
        super(gui);
    }

    public boolean isFocused() {
        return focusedSetting != null;
    }

    public void clearFocus() {
        if (focusedSetting != null) {
            focusedSetting = null;
            gui.setTextInputActive(false);
            ConfigManager.save();
        }
    }

    @Override
    public float height(Setting<?> s, float k) {
        return 38.0f * k;
    }

    @Override
    public void render(GuiGraphicsExtractor g, Setting<?> s, float x, float y, float w, float k, float a, float mx, float my, float dt) {
        StringSetting ss = (StringSetting) s;
        boolean focused = (focusedSetting == ss);

        float labelH = 14.0f * k;
        float boxH = 18.0f * k;
        float boxY = y + labelH + 2.0f * k;

        int accent = Theme.current.flowFirst();
        int accentSecond = Theme.current.flowSecond();

        Draw.text(g, MsdfFonts.SF_MEDIUM, ss.getDisplayName(), x, y, 10.0f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(226, 232, 240), a));

        boolean hovered = GuiStyle.isHovered(x, boxY, w, boxH, mx, my);
        float hov = gui.animValue("str_hov_" + ss.getName(), (hovered || focused) ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);

        int bgCol = ColorMath.lerp(ColorUtil.rgb(20, 23, 36), ColorUtil.rgb(26, 31, 48), hov);
        int idleBorder = ColorUtil.rgba(255, 255, 255, 48);
        int borderLeft = focused ? accent : ColorMath.lerp(idleBorder, ColorMath.multiplyAlpha(accent, 0.6f), hov);
        int borderRight = focused ? accentSecond : ColorMath.lerp(idleBorder, ColorMath.multiplyAlpha(accentSecond, 0.6f), hov);

        DrawRect.create()
                .bounds(x, boxY, w, boxH)
                .rounding(4.0f * k)
                .bg(bgCol)
                .outlineGradientH(1.0f * k, borderLeft, borderRight)
                .alpha(a)
                .render(g);

        String val = ss.get();
        float textY = boxY + 4.0f * k;
        float textPadX = 6.0f * k;
        float maxTextW = w - textPadX * 2.0f - 8.0f * k;

        if (val == null || val.isEmpty()) {
            if (focused) {
                float pulse = GuiStyle.cursorPulseAlpha();
                Draw.text(g, MsdfFonts.SF_MEDIUM, "|", x + textPadX, textY, 9.0f * k, ColorMath.multiplyAlpha(accent, pulse * a));
            } else {
                String ph = ss.getPlaceholder().isEmpty() ? "..." : ss.getPlaceholder();
                Draw.text(g, MsdfFonts.SF_MEDIUM, ph, x + textPadX, textY, 9.0f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(100, 116, 139), a));
            }
        } else {
            String renderText = val;
            while (!renderText.isEmpty() && MsdfFonts.SF_MEDIUM.width(renderText, 9.0f * k) > maxTextW) {
                renderText = renderText.substring(1);
            }
            Draw.text(g, MsdfFonts.SF_MEDIUM, renderText, x + textPadX, textY, 9.0f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, a));

            if (focused) {
                float pulse = GuiStyle.cursorPulseAlpha();
                float curX = x + textPadX + MsdfFonts.SF_MEDIUM.width(renderText, 9.0f * k) + 1.0f * k;
                Draw.text(g, MsdfFonts.SF_MEDIUM, "|", curX, textY, 9.0f * k, ColorMath.multiplyAlpha(accent, pulse * a));
            }
        }
    }

    @Override
    public boolean click(Setting<?> s, float mx, float my, float x, float y, float w, float k, int button) {
        StringSetting ss = (StringSetting) s;
        float labelH = 14.0f * k;
        float boxH = 18.0f * k;
        float boxY = y + labelH + 2.0f * k;

        if (mx >= x && mx <= x + w && my >= boxY && my <= boxY + boxH) {
            focusedSetting = ss;
            gui.setTextInputActive(true);
            return true;
        } else if (focusedSetting == ss) {
            clearFocus();
        }
        return false;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (focusedSetting == null) return false;
        String ch = event.codepointAsString();
        if (ch != null && !ch.isEmpty()) {
            String cur = focusedSetting.get();
            if (cur == null) cur = "";
            if (cur.length() < focusedSetting.getMaxLength()) {
                focusedSetting.set(cur + ch);
                ConfigManager.save();
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (focusedSetting == null) return false;
        int key = event.key();

        if (key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_RETURN || event.keycode() == InputConstants.KEYCODE_RETURN) {
            clearFocus();
            return true;
        }

        if (key == InputConstants.KEY_BACKSPACE || event.keycode() == InputConstants.KEYCODE_BACKSPACE) {
            String cur = focusedSetting.get();
            if (cur != null && !cur.isEmpty()) {
                focusedSetting.set(cur.substring(0, cur.length() - 1));
                ConfigManager.save();
            }
            return true;
        }

        if (event.hasControlDown() && key == InputConstants.KEY_V) {
            String clip = KeyUtil.getClipboard();
            if (!clip.isEmpty()) {
                String cur = focusedSetting.get();
                if (cur == null) cur = "";
                String combined = cur + clip;
                if (combined.length() > focusedSetting.getMaxLength()) {
                    combined = combined.substring(0, focusedSetting.getMaxLength());
                }
                focusedSetting.set(combined);
                ConfigManager.save();
            }
            return true;
        }

        if (event.hasControlDown() && key == InputConstants.KEY_C) {
            String cur = focusedSetting.get();
            if (cur != null && !cur.isEmpty()) {
                KeyUtil.setClipboard(cur);
            }
            return true;
        }

        return false;
    }
}
