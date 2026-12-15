package dev.render4u.gui.impl;

import dev.render4u.config.ConfigManager;
import dev.render4u.gui.ClickGuiScreen;
import dev.render4u.gui.GuiStyle;
import dev.render4u.module.setting.MultiModeSetting;
import dev.render4u.module.setting.Setting;
import dev.render4u.render.display.Draw;
import dev.render4u.render.display.element.DrawRect;
import dev.render4u.render.font.msdf.MsdfFonts;
import dev.render4u.render.font.msdf.Text;
import dev.render4u.theme.Theme;
import dev.render4u.util.color.ColorMath;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class MultiModeSettingRender extends SettingRender {
    public MultiModeSettingRender(ClickGuiScreen gui) {
        super(gui);
    }

    @Override
    public float height(Setting<?> s, float k) {
        MultiModeSetting mms = (MultiModeSetting) s;
        float labelH = 14.0f * k;
        float chipH = 18.0f * k;
        float gap = 5.0f * k;
        float innerW = GuiStyle.MODAL_INNER_W * k;
        float curX = 0;
        int rows = 1;

        for (String mode : mms.getModes()) {
            float tw = MsdfFonts.SF_SEMIBOLD.width(mode, 8.5f * k);
            float chipW = tw + 14.0f * k;
            if (curX + chipW > innerW && curX > 0) {
                curX = 0;
                rows++;
            }
            curX += chipW + gap;
        }

        return labelH + 4.0f * k + rows * chipH + (rows - 1) * gap + 8.0f * k;
    }

    @Override
    public void render(GuiGraphicsExtractor g, Setting<?> s, float x, float y, float w, float k, float a, float mx, float my, float dt) {
        MultiModeSetting mms = (MultiModeSetting) s;
        float labelH = 14.0f * k;
        float chipH = 18.0f * k;
        float gap = 5.0f * k;
        Draw.text(g, MsdfFonts.SF_MEDIUM, mms.getDisplayName(), x, y, 10.0f * k, ColorMath.multiplyAlpha(GuiStyle.TEXT_PRIMARY, a));

        float curX = x;
        float curY = y + labelH + 4.0f * k;

        int accent = Theme.current.flowFirst();
        int accentSecond = Theme.current.flowSecond();
        for (String mode : mms.getModes()) {
            boolean isSel = mms.isSelected(mode);
            float tw = MsdfFonts.SF_SEMIBOLD.width(mode, 8.5f * k);
            float chipW = tw + 14.0f * k;

            if (curX + chipW > x + w && curX > x) {
                curX = x;
                curY += chipH + gap;
            }

            boolean hovered = GuiStyle.isHovered(curX, curY, chipW, chipH, mx, my);
            float hov = gui.animSettingValue("mms_hov_" + mms.getConfigKey() + "_" + mode, hovered ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
            float sel = gui.animSettingValue("mms_sel_" + mms.getConfigKey() + "_" + mode, isSel ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);

            int baseBg = ColorMath.lerp(GuiStyle.BG_CONTROL, GuiStyle.BG_CONTROL_HOVER, hov);
            int chipLeft = ColorMath.lerp(baseBg, accent, sel);
            int chipRight = ColorMath.lerp(baseBg, accentSecond, sel);
            int borderLeft = ColorMath.lerp(GuiStyle.hoverOutlineColor(GuiStyle.BORDER_SUBTLE, accent, hov), accent, sel);
            int borderRight = ColorMath.lerp(GuiStyle.hoverOutlineColor(GuiStyle.BORDER_SUBTLE, accentSecond, hov), accentSecond, sel);
            int textCol = ColorMath.lerp(
                    ColorMath.lerp(GuiStyle.TEXT_CHIP_IDLE, ColorUtil.WHITE, hov),
                    GuiStyle.TEXT_DARK_ACCENT,
                    sel
            );

            float drawY = curY - (hov * 0.7f + sel * 0.6f) * k;
            DrawRect.create()
                    .bounds(curX, drawY, chipW, chipH)
                    .rounding(GuiStyle.CONTROL_ROUNDING * k)
                    .bgGradientH(chipLeft, chipRight)
                    .outlineGradientH(1.0f, borderLeft, borderRight)
                    .alpha(a)
                    .render(g);
            Text.of(isSel ? MsdfFonts.SF_SEMIBOLD : MsdfFonts.SF_MEDIUM, mode, 0.0f, 0.0f, 8.5f * k)
                    .centered(curX + chipW * 0.5f, drawY + chipH * 0.5f)
                    .color(ColorMath.multiplyAlpha(textCol, a))
                    .render(g);

            curX += chipW + gap;
        }
    }

    @Override
    public boolean click(Setting<?> s, float mx, float my, float x, float y, float w, float k, int button) {
        MultiModeSetting mms = (MultiModeSetting) s;
        float labelH = 14.0f * k;
        float chipH = 18.0f * k;
        float gap = 5.0f * k;

        float curX = x;
        float curY = y + labelH + 4.0f * k;

        for (String mode : mms.getModes()) {
            float tw = MsdfFonts.SF_SEMIBOLD.width(mode, 8.5f * k);
            float chipW = tw + 14.0f * k;

            if (curX + chipW > x + w && curX > x) {
                curX = x;
                curY += chipH + gap;
            }

            if (mx >= curX && mx <= curX + chipW && my >= curY && my <= curY + chipH) {
                mms.toggle(mode);
                ConfigManager.save();
                return true;
            }

            curX += chipW + gap;
        }
        return false;
    }
}
