package dev.render4u.gui.impl;

import dev.render4u.config.ConfigManager;
import dev.render4u.gui.ClickGuiScreen;
import dev.render4u.gui.GuiStyle;
import dev.render4u.module.setting.ModeSetting;
import dev.render4u.module.setting.Setting;
import dev.render4u.render.display.Draw;
import dev.render4u.render.font.msdf.MsdfFonts;
import dev.render4u.theme.Theme;
import dev.render4u.util.color.ColorMath;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ModeSettingRender extends SettingRender {
    public ModeSettingRender(ClickGuiScreen gui) {
        super(gui);
    }

    @Override
    public float height(Setting<?> s, float k) {
        ModeSetting ms = (ModeSetting) s;
        float labelH = 14.0f * k;
        float chipH = 18.0f * k;
        float gap = 5.0f * k;
        float innerW = GuiStyle.MODAL_INNER_W * k;
        float curX = 0;
        int rows = 1;

        for (String mode : ms.getModes()) {
            float tw = MsdfFonts.SF_SEMIBOLD.width(ms.getModeDisplayName(mode), 8.5f * k);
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
        ModeSetting ms = (ModeSetting) s;
        float labelH = 14.0f * k;
        float chipH = 18.0f * k;
        float gap = 5.0f * k;
        Draw.text(g, MsdfFonts.SF_MEDIUM, ms.getDisplayName(), x, y, 10.0f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(226, 232, 240), a));

        float curX = x;
        float curY = y + labelH + 4.0f * k;

        int accent = Theme.current.flowFirst();
        int accentSecond = Theme.current.flowSecond();
        for (String mode : ms.getModes()) {
            boolean isSel = ms.is(mode);
            String modeLabel = ms.getModeDisplayName(mode);
            float tw = MsdfFonts.SF_SEMIBOLD.width(modeLabel, 8.5f * k);
            float chipW = tw + 14.0f * k;

            if (curX + chipW > x + w && curX > x) {
                curX = x;
                curY += chipH + gap;
            }

            boolean hovered = GuiStyle.isHovered(curX, curY, chipW, chipH, mx, my);
            float hov = gui.animSettingValue("mode_hov_" + ms.getConfigKey() + "_" + mode, hovered ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
            float sel = gui.animSettingValue("mode_sel_" + ms.getConfigKey() + "_" + mode, isSel ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);

            int baseBg = ColorMath.lerp(GuiStyle.BG_CONTROL, GuiStyle.BG_CONTROL_HOVER, hov);
            int chipLeft = ColorMath.lerp(baseBg, accent, sel);
            int chipRight = ColorMath.lerp(baseBg, accentSecond, sel);
            int textCol = ColorMath.lerp(
                    ColorMath.lerp(ColorUtil.rgb(209, 213, 219), ColorUtil.WHITE, hov),
                    GuiStyle.TEXT_DARK_ACCENT,
                    sel
            );

            float drawY = curY - (hov * 0.7f + sel * 0.6f) * k;
            Draw.gradH(g, curX, drawY, chipW, chipH, GuiStyle.CONTROL_ROUNDING * k, ColorMath.multiplyAlpha(chipLeft, a), ColorMath.multiplyAlpha(chipRight, a));
            Draw.text(g, isSel ? MsdfFonts.SF_SEMIBOLD : MsdfFonts.SF_MEDIUM, modeLabel, curX + 7.0f * k, drawY + 4.0f * k, 8.5f * k, ColorMath.multiplyAlpha(textCol, a));

            curX += chipW + gap;
        }
    }

    @Override
    public boolean click(Setting<?> s, float mx, float my, float x, float y, float w, float k, int button) {
        ModeSetting ms = (ModeSetting) s;
        float labelH = 14.0f * k;
        float chipH = 18.0f * k;
        float gap = 5.0f * k;

        float curX = x;
        float curY = y + labelH + 4.0f * k;

        for (String mode : ms.getModes()) {
            float tw = MsdfFonts.SF_SEMIBOLD.width(ms.getModeDisplayName(mode), 8.5f * k);
            float chipW = tw + 14.0f * k;

            if (curX + chipW > x + w && curX > x) {
                curX = x;
                curY += chipH + gap;
            }

            if (GuiStyle.isHovered(curX, curY, chipW, chipH, mx, my)) {
                ms.set(mode);
                ConfigManager.save();
                return true;
            }

            curX += chipW + gap;
        }
        return false;
    }
}
