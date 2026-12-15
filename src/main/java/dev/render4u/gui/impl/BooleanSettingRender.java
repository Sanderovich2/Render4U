package dev.render4u.gui.impl;

import dev.render4u.config.ConfigManager;
import dev.render4u.gui.ClickGuiScreen;
import dev.render4u.gui.GuiStyle;
import dev.render4u.module.setting.BooleanSetting;
import dev.render4u.module.setting.Setting;
import dev.render4u.render.display.Draw;
import dev.render4u.render.display.element.DrawRect;
import dev.render4u.render.font.msdf.MsdfFonts;
import dev.render4u.theme.Theme;
import dev.render4u.util.color.ColorMath;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class BooleanSettingRender extends SettingRender {
    public BooleanSettingRender(ClickGuiScreen gui) {
        super(gui);
    }

    @Override
    public float height(Setting<?> s, float k) {
        return 33.0f * k;
    }

    @Override
    public void render(GuiGraphicsExtractor g, Setting<?> s, float x, float y, float w, float k, float a, float mx, float my, float dt) {
        BooleanSetting bs = (BooleanSetting) s;
        float rh = 28.0f * k;

        boolean hovered = GuiStyle.isHovered(x, y, w, rh, mx, my);
        float hv = gui.animSettingValue("bshov_" + bs.getConfigKey(), hovered ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_UI);
        float tog = gui.animSettingValue("bstog_" + bs.getConfigKey(), bs.isEnabled() ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);

        int accent = Theme.current.flowFirst();
        int accentSecond = Theme.current.flowSecond();
        int boxBg = ColorMath.lerp(GuiStyle.BG_SURFACE, GuiStyle.BG_SURFACE_HOVER, hv);
        int boxBorderLeft = GuiStyle.hoverOutlineColor(GuiStyle.BORDER_SUBTLE, accent, hv);
        int boxBorderRight = GuiStyle.hoverOutlineColor(GuiStyle.BORDER_SUBTLE, accentSecond, hv);
        DrawRect.create()
                .bounds(x, y, w, rh)
                .rounding(7.0f * k)
                .bg(boxBg)
                .outlineGradientH(1.0f, boxBorderLeft, boxBorderRight)
                .alpha(a)
                .render(g);

        float fontSize = 10.0f * k;
        int textCol = ColorMath.lerp(GuiStyle.TEXT_SECONDARY, ColorUtil.WHITE, hv);
        Draw.text(g, MsdfFonts.SF_MEDIUM, bs.getDisplayName(), x + (10.0f + 1.8f * hv) * k, y + (rh - fontSize) / 2.0f, fontSize, ColorMath.multiplyAlpha(textCol, a));

        float sw = 28.0f * k;
        float sh = 15.0f * k;
        float sx = x + w - 10.0f * k - sw;
        float sy = y + (rh - sh) / 2.0f;

        int trackLeft = ColorMath.lerp(GuiStyle.BG_TOGGLE_OFF, accent, tog);
        int trackRight = ColorMath.lerp(GuiStyle.BG_TOGGLE_OFF, accentSecond, tog);
        int trackBorder = ColorMath.lerp(GuiStyle.BORDER_MODAL, ColorUtil.TRANSPARENT_WHITE, tog);

        DrawRect.create()
                .bounds(sx, sy, sw, sh)
                .rounding(sh / 2.0f)
                .bgGradientH(trackLeft, trackRight)
                .outline(1.0f, trackBorder)
                .alpha(a)
                .render(g);

        float knob = 11.0f * k;
        float stretch = 4.0f * tog * (1.0f - tog) * 4.5f * k;
        float knobW = knob + stretch;
        float knobX = sx + 2.0f * k + (sw - knobW - 4.0f * k) * tog;
        float knobY = sy + 2.0f * k;
        int knobCol = ColorMath.lerp(GuiStyle.TEXT_KNOB_IDLE, ColorUtil.WHITE, tog);
        Draw.rect(g, knobX, knobY, knobW, knob, knob / 2.0f, ColorMath.multiplyAlpha(knobCol, a));
    }

    @Override
    public boolean click(Setting<?> s, float mx, float my, float x, float y, float w, float k, int button) {
        BooleanSetting bs = (BooleanSetting) s;
        float rh = 28.0f * k;
        if (my >= y && my <= y + rh && mx >= x && mx <= x + w) {
            bs.toggle();
            ConfigManager.save();
            return true;
        }
        return false;
    }
}
