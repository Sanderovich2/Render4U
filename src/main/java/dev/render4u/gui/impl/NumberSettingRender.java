package dev.render4u.gui.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.render4u.config.ConfigManager;
import dev.render4u.gui.ClickGuiScreen;
import dev.render4u.gui.GuiStyle;
import dev.render4u.module.setting.NumberSetting;
import dev.render4u.module.setting.Setting;
import dev.render4u.render.display.Draw;
import dev.render4u.render.display.element.DrawRect;
import dev.render4u.render.font.msdf.MsdfFonts;
import dev.render4u.render.font.msdf.Text;
import dev.render4u.theme.Theme;
import dev.render4u.util.KeyUtil;
import dev.render4u.util.color.ColorMath;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

public class NumberSettingRender extends SettingRender {
    private static final int MAX_INPUT_LENGTH = 24;
    private NumberSetting dragging = null;
    private NumberSetting editingSetting = null;
    private String inputBuffer = "";

    public NumberSettingRender(ClickGuiScreen gui) {
        super(gui);
    }

    public boolean isEditing() {
        return editingSetting != null;
    }

    public void clearEditing() {
        if (editingSetting != null) {
            applyInput();
            editingSetting = null;
            gui.setTextInputActive(false);
        }
    }

    private void applyInput() {
        if (editingSetting == null) return;
        try {
            double parsed = Double.parseDouble(inputBuffer.replace(',', '.').trim());
            editingSetting.set(parsed);
            ConfigManager.save();
        } catch (Exception ignored) {
        }
    }

    @Override
    public float height(Setting<?> s, float k) {
        return 32.0f * k;
    }

    @Override
    public void render(GuiGraphicsExtractor g, Setting<?> s, float x, float y, float w, float k, float a, float mx, float my, float dt) {
        NumberSetting ns = (NumberSetting) s;
        float labelH = 14.0f * k;
        float sliderH = 6.0f * k;
        float slX = x;
        float slY = y + labelH + 4.0f * k;

        int accent = Theme.current.flowFirst();
        int accentSecond = Theme.current.flowSecond();
        Draw.text(g, MsdfFonts.SF_MEDIUM, ns.getDisplayName(), x, y, 10.0f * k, ColorMath.multiplyAlpha(GuiStyle.TEXT_PRIMARY, a));

        boolean editing = (editingSetting == ns);
        String valStr = editing ? inputBuffer : ns.getFormattedValue();
        float valW = Math.max(16.0f * k, MsdfFonts.SF_MEDIUM.width(valStr, 9.5f * k));

        float valBoxX = x + w - valW - 4.0f * k;
        float valBoxY = y - 1.5f * k;
        float valBoxW = valW + 8.0f * k;
        float valBoxH = 13.0f * k;

        boolean valHovered = !editing && GuiStyle.isHovered(valBoxX, valBoxY, valBoxW, valBoxH, mx, my);
        float valHov = gui.animSettingValue("num_val_hov_" + ns.getConfigKey(), valHovered ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);

        if (editing) {
            DrawRect.create()
                    .bounds(valBoxX, valBoxY, valBoxW, valBoxH)
                    .rounding(3.0f * k)
                    .bg(GuiStyle.BG_EDIT_INPUT)
                    .outlineGradientH(1.0f, accent, accentSecond)
                    .alpha(a)
                    .render(g);

            float pulse = GuiStyle.cursorPulseAlpha();
            float curX = valBoxX + 4.0f * k + MsdfFonts.SF_MEDIUM.width(valStr, 9.5f * k);
            Draw.text(g, MsdfFonts.SF_MEDIUM, valStr, valBoxX + 4.0f * k, y, 9.5f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, a));
            Draw.text(g, MsdfFonts.SF_MEDIUM, "|", curX + 1.0f * k, y, 9.5f * k, ColorMath.multiplyAlpha(accent, pulse * a));
        } else {
            if (valHov > 0.01f) {
                DrawRect.create()
                        .bounds(valBoxX, valBoxY, valBoxW, valBoxH)
                        .rounding(3.0f * k)
                        .bg(ColorMath.multiplyAlpha(GuiStyle.BORDER_SUBTLE, valHov))
                        .outlineGradientH(1.0f,
                                GuiStyle.hoverOutlineColor(ColorUtil.TRANSPARENT, accent, valHov),
                                GuiStyle.hoverOutlineColor(ColorUtil.TRANSPARENT, accentSecond, valHov))
                        .alpha(a)
                        .render(g);
            }
            if (valHovered) {
                Draw.text(g, MsdfFonts.SF_MEDIUM, valStr, x + w - valW, y, 9.5f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, a));
            } else {
                Text.of(MsdfFonts.SF_MEDIUM, valStr, x + w - valW, y, 9.5f * k)
                        .horizontalGradient(ColorMath.multiplyAlpha(accent, a), ColorMath.multiplyAlpha(accentSecond, a))
                        .render(g);
            }
        }

        Draw.rect(g, slX, slY, w, sliderH, 3.0f * k, ColorMath.multiplyAlpha(GuiStyle.BG_TRACK_EMPTY, a));

        float targetT = (float) ((ns.get() - ns.getMin()) / (ns.getMax() - ns.getMin()));
        targetT = Math.max(0.0f, Math.min(1.0f, targetT));
        float t = gui.animSettingValue("slider_t_" + ns.getConfigKey(), targetT, dt, GuiStyle.ANIM_SPEED_PANEL);
        if (t > 0.005f) {
            Draw.gradH(g, slX, slY, w * t, sliderH, 3.0f * k, ColorMath.multiplyAlpha(accent, a), ColorMath.multiplyAlpha(accentSecond, a));
        }

        boolean hovered = (mx >= slX - 4.0f * k && mx <= slX + w + 4.0f * k && my >= slY - 4.0f * k && my <= slY + sliderH + 4.0f * k);
        float dragAnim = gui.animSettingValue("slider_drag_" + ns.getConfigKey(), (dragging == ns || hovered) ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
        float knobSize = (9.0f + dragAnim * 2.0f) * k;

        float knobX = slX + w * t;
        float knobY = slY + sliderH / 2.0f;
        int knobBorder = ColorMath.lerp(accent, accentSecond, t);
        if (dragAnim > 0.01f) {
            Draw.circle(g, knobX, knobY, knobSize * (0.72f + 0.16f * dragAnim), ColorMath.multiplyAlpha(knobBorder, 0.24f * dragAnim * a));
        }
        DrawRect.create()
                .bounds(knobX - knobSize / 2.0f, knobY - knobSize / 2.0f, knobSize, knobSize)
                .rounding(knobSize / 2.0f)
                .bg(ColorUtil.WHITE)
                .outline(1.0f * k, knobBorder)
                .alpha(a)
                .render(g);
    }

    @Override
    public boolean click(Setting<?> s, float mx, float my, float x, float y, float w, float k, int button) {
        NumberSetting ns = (NumberSetting) s;
        float labelH = 14.0f * k;
        float sliderH = 6.0f * k;
        float slY = y + labelH + 4.0f * k;

        String valStr = (editingSetting == ns) ? inputBuffer : ns.getFormattedValue();
        float valW = Math.max(16.0f * k, MsdfFonts.SF_MEDIUM.width(valStr, 9.5f * k));
        float valBoxX = x + w - valW - 4.0f * k;
        float valBoxY = y - 1.5f * k;
        float valBoxW = valW + 8.0f * k;
        float valBoxH = 13.0f * k;

        if (mx >= valBoxX && mx <= valBoxX + valBoxW && my >= valBoxY && my <= valBoxY + valBoxH) {
            editingSetting = ns;
            gui.setTextInputActive(true);
            double val = ns.get() != null ? ns.get() : 0.0;
            inputBuffer = ns.getPrecision() == 0 ? String.valueOf((long) val) : String.valueOf(val);
            return true;
        } else if (editingSetting == ns) {
            clearEditing();
        }

        if (mx >= x - 4.0f * k && mx <= x + w + 4.0f * k && my >= slY - 4.0f * k && my <= slY + sliderH + 6.0f * k) {
            clearEditing();
            dragging = ns;
            updateValue(ns, mx, x, w);
            return true;
        }
        return false;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (editingSetting == null) return false;
        String ch = event.codepointAsString();
        if (ch != null && !ch.isEmpty() && inputBuffer.length() < MAX_INPUT_LENGTH) {
            char c = ch.charAt(0);
            boolean isDecimal = c == '.' || c == ',';
            boolean hasDecimal = inputBuffer.indexOf('.') >= 0 || inputBuffer.indexOf(',') >= 0;
            if (Character.isDigit(c)
                    || (c == '-' && inputBuffer.isEmpty() && editingSetting.getMin() < 0.0)
                    || (isDecimal && !hasDecimal)) {
                inputBuffer += c;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (editingSetting == null) return false;
        int key = event.key();
        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
            clearEditing();
            return true;
        }
        if (key == InputConstants.KEY_ESCAPE) {
            editingSetting = null;
            gui.setTextInputActive(false);
            return true;
        }
        if (key == InputConstants.KEY_DELETE || event.keycode() == InputConstants.KEYCODE_DELETE) {
            inputBuffer = "";
            return true;
        }
        if (key == InputConstants.KEY_BACKSPACE || event.keycode() == InputConstants.KEYCODE_BACKSPACE) {
            if (!inputBuffer.isEmpty()) {
                inputBuffer = GuiStyle.backspace(inputBuffer);
            }
            return true;
        }
        if (event.hasControlDown() && key == InputConstants.KEY_V) {
            String clip = KeyUtil.getClipboard().trim();
            if (!clip.isEmpty()) {
                StringBuilder filtered = new StringBuilder();
                boolean hasDec = false;
                for (int i = 0; i < clip.length() && filtered.length() < MAX_INPUT_LENGTH; i++) {
                    char c = clip.charAt(i);
                    if (Character.isDigit(c)) {
                        filtered.append(c);
                    } else if (c == '-' && filtered.isEmpty() && editingSetting.getMin() < 0.0) {
                        filtered.append(c);
                    } else if ((c == '.' || c == ',') && !hasDec) {
                        filtered.append(c);
                        hasDec = true;
                    }
                }
                inputBuffer = filtered.toString();
            }
            return true;
        }
        return false;
    }

    @Override
    public void drag(Setting<?> s, float mx, float my, float x, float y, float w, float k) {
        if (dragging == s) {
            updateValue((NumberSetting) s, mx, x, w);
        }
    }

    @Override
    public void release(Setting<?> s) {
        if (dragging == s) {
            dragging = null;
            ConfigManager.save();
        }
    }

    private void updateValue(NumberSetting ns, float mx, float x, float w) {
        if (w <= 0) return;
        float t = Math.max(0.0f, Math.min(1.0f, (mx - x) / w));
        ns.set(ns.getMin() + t * (ns.getMax() - ns.getMin()));
    }
}
