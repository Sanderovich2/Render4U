package dev.render4u.gui.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.render4u.config.ConfigManager;
import dev.render4u.gui.ClickGuiScreen;
import dev.render4u.gui.GuiStyle;
import dev.render4u.module.Module;
import dev.render4u.module.setting.*;
import dev.render4u.render.display.Draw;
import dev.render4u.render.display.element.DrawRect;
import dev.render4u.render.font.msdf.MsdfFonts;
import dev.render4u.theme.Theme;
import dev.render4u.util.KeyUtil;
import dev.render4u.util.Lang;
import dev.render4u.util.color.ColorMath;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

public class ModuleCardRender {
    private static final int BIND_BG_IDLE = ColorUtil.rgba(36, 43, 59, 34);
    private static final int BIND_BG_HOVER = ColorUtil.rgba(46, 55, 77, 51);
    private static final int BIND_BORDER_IDLE = ColorUtil.rgba(55, 65, 81, 51);
    private static final int BIND_BORDER_HOVER = ColorUtil.rgba(75, 85, 99, 119);

    public static float cardHeight(float k) {
        return (ClickGuiScreen.compact ? 44.0f : 68.0f) * k;
    }

    private final ClickGuiScreen gui;

    public ModuleCardRender(ClickGuiScreen gui) {
        this.gui = gui;
    }

    public void render(GuiGraphicsExtractor g, Module module, int index, float cx, float baseCy, float colW, float k,
                       float ap, float clipTop, float clipBottom, float mx, float my, float dt, long now, long openedAt) {
        float cardH = cardHeight(k);
        float slideOffset = (1.0f - ap) * 12.0f * k;
        float cy = baseCy + slideOffset;

        float switchW = 26.0f * k;
        float switchH = 15.0f * k;
        float switchX = cx + colW - 14.0f * k - switchW;

        boolean isBinding = (gui.getBindingModule() == module);
        String bindText = isBinding ? "..." : (module.getKey() != 0 && module.getKey() != InputConstants.UNKNOWN.getValue() ? KeyUtil.getKeyName(module.getKey()) : Lang.tr("bind"));
        float tw = MsdfFonts.SF_MEDIUM.width(bindText, 7.5f * k);
        float bindW = Math.max(34.0f * k, tw + 10.0f * k);
        float bindH = 15.0f * k;
        float bindX = switchX - 8.0f * k - bindW;

        float gearSize = 14.0f * k;
        float gearX = bindX - 6.0f * k - gearSize;

        float btnHitY = baseCy + 8.0f * k;
        float gearHitY = baseCy + 8.5f * k;
        float gearPad = 2.0f * k;

        boolean inCard = (mx >= cx && mx <= cx + colW && my >= baseCy && my <= baseCy + cardH && my >= clipTop && my <= clipBottom);

        boolean switchHovered = inCard && (mx >= switchX - 2.0f * k && mx <= switchX + switchW + 2.0f * k && my >= btnHitY - 2.0f * k && my <= btnHitY + switchH + 2.0f * k);
        boolean bindHovered = inCard && (mx >= bindX && mx <= bindX + bindW && my >= btnHitY - 2.0f * k && my <= btnHitY + bindH + 2.0f * k);
        boolean gearHovered = inCard && module.hasSettings() && (mx >= gearX - gearPad && mx <= gearX + gearSize + gearPad && my >= gearHitY - gearPad && my <= gearHitY + gearSize + gearPad);

        boolean hovered = inCard && !switchHovered && !bindHovered && !gearHovered;

        float hov = gui.animValue("card_hov_" + module.getName(), hovered ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
        float cardLift = hov * 2.0f * k;
        float drawCy = cy - cardLift;

        int accentPrimary = Theme.current.flowFirst();
        int accentSecondary = Theme.current.flowSecond();
        int cardBg = ColorMath.lerp(GuiStyle.BG_CARD, GuiStyle.BG_CARD_HOVER, hov);
        int borderLeft = ColorMath.lerp(GuiStyle.BORDER_CARD, ColorMath.multiplyAlpha(accentPrimary, 0.55f), hov);
        int borderRight = ColorMath.lerp(GuiStyle.BORDER_CARD, ColorMath.multiplyAlpha(accentSecondary, 0.55f), hov);

        DrawRect card = DrawRect.create()
                .bounds(cx, drawCy, colW, cardH)
                .rounding(GuiStyle.CARD_ROUNDING * k)
                .bg(cardBg)
                .outlineGradientH(1.0f, borderLeft, borderRight)
                .alpha(ap);
        if (hov > 0.01f) {
            card.shadow((10.0f + hov * 6.0f) * k, 0.0f, 0.0f, ColorMath.multiplyAlpha(GuiStyle.SHADOW_CARD_HOVER, hov));
        }
        card.render(g);
        int titleCol = ColorMath.lerp(GuiStyle.TEXT_PRIMARY, ColorUtil.WHITE, hov);
        Draw.text(g, MsdfFonts.SF_MEDIUM, module.getDisplayName(), cx + 12.0f * k, drawCy + 9.5f * k, 10.5f * k, ColorMath.multiplyAlpha(titleCol, ap));

        float switchY = drawCy + 8.0f * k;
        float bindY = drawCy + 8.0f * k;
        float gearY = drawCy + 8.5f * k;
        if (module.hasSettings()) {
            float gHov = gui.animValue("gear_hov_" + module.getName(), gearHovered ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
            if (gHov > 0.01f) {
                Draw.rect(g, gearX - 2.0f * k, gearY - 1.0f * k, gearSize + 4.0f * k, gearSize + 2.0f * k, 4.0f * k, ColorMath.multiplyAlpha(GuiStyle.BORDER_SUBTLE, gHov * ap));
            }
            int gearCol = ColorMath.lerp(GuiStyle.TEXT_DIM, accentPrimary, gHov);
            Draw.text(g, MsdfFonts.ICONS, GuiStyle.GLYPH_BRUSH, gearX + 2.0f * k, gearY + 1.5f * k, 10.0f * k, ColorMath.multiplyAlpha(gearCol, ap));
        }
        float bHov = gui.animValue("bhov_" + module.getName(), bindHovered ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);

        if (isBinding) {
            float pulse = 0.65f + 0.35f * (float) Math.sin((now - openedAt) / 140.0);
            int pBorderLeft = ColorMath.multiplyAlpha(accentPrimary, pulse * ap);
            int pBorderRight = ColorMath.multiplyAlpha(accentSecondary, pulse * ap);
            DrawRect.create()
                    .bounds(bindX, bindY, bindW, bindH)
                    .rounding(4.0f * k)
                    .bgGradientH(ColorMath.multiplyAlpha(accentPrimary, 0.25f), ColorMath.multiplyAlpha(accentSecondary, 0.25f))
                    .outlineGradientH(1.0f, pBorderLeft, pBorderRight)
                    .alpha(ap)
                    .render(g);
        } else {
            int bBg = ColorMath.lerp(BIND_BG_IDLE, BIND_BG_HOVER, bHov);
            int bBorder = ColorMath.lerp(BIND_BORDER_IDLE, BIND_BORDER_HOVER, bHov);
            DrawRect.create()
                    .bounds(bindX, bindY, bindW, bindH)
                    .rounding(4.0f * k)
                    .bg(bBg)
                    .outline(0.8f, bBorder)
                    .alpha(ap)
                    .render(g);
        }

        int bindTextCol = isBinding ? accentPrimary : ColorMath.lerp(GuiStyle.TEXT_SUBTLE, GuiStyle.TEXT_SECONDARY, bHov);
        Draw.text(g, MsdfFonts.SF_MEDIUM, bindText, bindX + (bindW - tw) / 2.0f, bindY + 3.0f * k, 7.5f * k, ColorMath.multiplyAlpha(bindTextCol, ap));
        float tog = gui.animValue("tg_" + module.getName(), module.isEnabled() ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
        float swHov = gui.animValue("sw_hov_" + module.getName(), switchHovered ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);

        int trackLeft = ColorMath.lerp(GuiStyle.BG_TOGGLE_OFF, accentPrimary, tog);
        int trackRight = ColorMath.lerp(GuiStyle.BG_TOGGLE_OFF, accentSecondary, tog);
        int trackBorder = ColorMath.lerp(ColorMath.lerp(GuiStyle.BORDER_MODAL, GuiStyle.BORDER_HOVER_BRIGHT, swHov), ColorUtil.TRANSPARENT_WHITE, tog);

        DrawRect switchTrack = DrawRect.create()
                .bounds(switchX, switchY, switchW, switchH)
                .rounding(switchH / 2.0f)
                .bgGradientH(trackLeft, trackRight)
                .outline(1.0f, trackBorder)
                .alpha(ap);

        if (tog > 0.05f) {
            float glow = (0.45f + 0.15f * swHov) * tog;
            switchTrack.shadow(8.0f * k, 0.0f, 0.0f, ColorMath.multiplyAlpha(Theme.current.flowMid(), glow));
        }
        switchTrack.render(g);

        float knob = 11.0f * k;
        float stretch = 4.0f * tog * (1.0f - tog) * 4.5f * k;
        float knobW = knob + stretch;
        float knobX = switchX + 2.0f * k + (switchW - knobW - 4.0f * k) * tog;
        float knobY = switchY + 2.0f * k;
        int knobColor = ColorMath.lerp(GuiStyle.TEXT_KNOB_IDLE, ColorUtil.WHITE, tog);
        Draw.rect(g, knobX, knobY, knobW, knob, knob / 2.0f, ColorMath.multiplyAlpha(knobColor, ap));
        String desc = GuiStyle.truncate(MsdfFonts.SF_MEDIUM, module.getDisplayDescription(), 8.2f * k, colW - 24.0f * k);
        float descY = drawCy + (ClickGuiScreen.compact ? 27.0f : 28.0f) * k;
        Draw.text(g, MsdfFonts.SF_MEDIUM, desc, cx + 12.0f * k, descY, 8.2f * k, ColorMath.multiplyAlpha(GuiStyle.TEXT_SUB_DESC, ap));
        if (!ClickGuiScreen.compact) {
            float pillY = drawCy + 45.0f * k;
            float curPillX = cx + 12.0f * k;
            float maxPillsW = colW - 24.0f * k;

            List<Setting<?>> settings = module.getSettings();
            if (settings != null && !settings.isEmpty()) {
                int shown = 0;
                for (Setting<?> setting : settings) {
                    if (!setting.isVisible() || shown >= 3) continue;

                    String pillText;
                    int pillColor = GuiStyle.TEXT_SUBTLE;
                    if (setting instanceof BooleanSetting bs) {
                        pillText = bs.getDisplayName() + ": " + (bs.get() ? Lang.tr("on") : Lang.tr("off"));
                        pillColor = bs.get() ? accentPrimary : GuiStyle.TEXT_DIM;
                    } else if (setting instanceof ModeSetting ms) {
                        pillText = ms.getModeDisplayName(ms.get());
                        pillColor = accentPrimary;
                    } else if (setting instanceof NumberSetting ns) {
                        pillText = ns.getDisplayName() + ": " + ns.getFormattedValue();
                        pillColor = GuiStyle.TEXT_SECONDARY;
                    } else if (setting instanceof ColorSetting cs) {
                        pillText = cs.toHex();
                        pillColor = cs.get();
                    } else {
                        pillText = setting.getDisplayName();
                    }

                    float ptw = MsdfFonts.SF_MEDIUM.width(pillText, 7.5f * k);
                    float pillW = ptw + 10.0f * k;
                    if (curPillX + pillW - (cx + 12.0f * k) > maxPillsW) break;

                    Draw.rect(g, curPillX, pillY, pillW, 14.0f * k, 4.0f * k, ColorMath.multiplyAlpha(GuiStyle.BORDER_SUBTLE, ap));
                    Draw.border(g, curPillX, pillY, pillW, 14.0f * k, 4.0f * k, 0.7f, ColorMath.multiplyAlpha(GuiStyle.BORDER_MODAL, ap));
                    Draw.text(g, MsdfFonts.SF_MEDIUM, pillText, curPillX + 5.0f * k, pillY + 3.0f * k, 7.5f * k, ColorMath.multiplyAlpha(pillColor, ap));

                    curPillX += pillW + 5.0f * k;
                    shown++;
                }
            } else {
                String catText = module.getCategory().getDisplayName();
                float ctw = MsdfFonts.SF_MEDIUM.width(catText, 7.5f * k);
                float pillW = ctw + 10.0f * k;
                Draw.rect(g, curPillX, pillY, pillW, 14.0f * k, 4.0f * k, ColorMath.multiplyAlpha(GuiStyle.BG_CHIP_TILE, ap));
                Draw.text(g, MsdfFonts.SF_MEDIUM, catText, curPillX + 5.0f * k, pillY + 3.0f * k, 7.5f * k, ColorMath.multiplyAlpha(GuiStyle.TEXT_DIM, ap));
            }
        }
    }

    public boolean handleClick(Module module, float cx, float cy, float colW, float k, float mx, float my, int button) {
        float cardH = cardHeight(k);

        float switchW = 26.0f * k;
        float switchH = 15.0f * k;
        float switchX = cx + colW - 14.0f * k - switchW;
        float switchY = cy + 8.0f * k;

        boolean isBinding = (gui.getBindingModule() == module);
        String bindText = isBinding ? "..." : (module.getKey() != 0 && module.getKey() != InputConstants.UNKNOWN.getValue() ? KeyUtil.getKeyName(module.getKey()) : Lang.tr("bind"));
        float tw = MsdfFonts.SF_MEDIUM.width(bindText, 7.5f * k);
        float bindW = Math.max(34.0f * k, tw + 10.0f * k);
        float bindH = 15.0f * k;
        float bindX = switchX - 8.0f * k - bindW;
        float bindY = cy + 8.0f * k;

        float gearSize = 14.0f * k;
        float gearX = bindX - 6.0f * k - gearSize;
        float gearY = cy + 8.5f * k;
        float gearPad = 2.0f * k;
        boolean isLeft = (button == InputConstants.MOUSE_BUTTON_LEFT || button == 0);
        boolean isRight = (button == InputConstants.MOUSE_BUTTON_RIGHT || button == 1);

        if (mx >= switchX - 2.0f * k && mx <= switchX + switchW + 2.0f * k && my >= switchY - 2.0f * k && my <= switchY + switchH + 2.0f * k) {
            if (isLeft) {
                module.toggle();
                ConfigManager.save();
                return true;
            }
        }
        if (mx >= bindX - 2.0f * k && mx <= bindX + bindW + 2.0f * k && my >= bindY - 3.0f * k && my <= bindY + bindH + 3.0f * k) {
            if (isRight) {
                module.setKey(InputConstants.UNKNOWN.getValue());
                gui.setBindingModule(null);
                ConfigManager.save();
            } else if (isLeft) {
                if (gui.getBindingModule() == module) {
                    gui.setBindingModule(null);
                } else {
                    gui.setBindingModule(module);
                }
            }
            return true;
        }
        if (module.hasSettings() && mx >= gearX - gearPad && mx <= gearX + gearSize + gearPad && my >= gearY - gearPad && my <= gearY + gearSize + gearPad) {
            if (isLeft) {
                gui.getSettingsPanel().open(module);
                return true;
            }
        }
        if (mx >= cx && mx <= cx + colW && my >= cy && my <= cy + cardH) {
            if (isRight) {
                if (module.hasSettings()) {
                    gui.getSettingsPanel().open(module);
                } else {
                    module.toggle();
                    ConfigManager.save();
                }
            } else if (isLeft) {
                module.toggle();
                ConfigManager.save();
            }
            return true;
        }

        return false;
    }
}
