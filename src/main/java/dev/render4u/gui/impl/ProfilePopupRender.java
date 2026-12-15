package dev.render4u.gui.impl;

import dev.render4u.config.ConfigManager;
import dev.render4u.gui.ClickGuiScreen;
import dev.render4u.gui.GuiStyle;
import dev.render4u.render.display.Draw;
import dev.render4u.render.display.element.DrawRect;
import dev.render4u.render.font.msdf.MsdfFonts;
import dev.render4u.render.font.msdf.Text;
import dev.render4u.theme.Theme;
import dev.render4u.util.Lang;
import dev.render4u.util.color.ColorMath;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ProfilePopupRender {
    private static final int VIEW_BTN_BORDER = ColorUtil.rgba(58, 68, 92, 46);
    private static final int VIEW_BTN_BORDER_HOVER = ColorUtil.rgba(75, 85, 99, 85);
    private static final int VIEW_BTN_BG_HOVER = ColorUtil.rgba(255, 255, 255, 42);

    private final ClickGuiScreen gui;
    private boolean sliderDragging = false;
    private float dragStartMx;
    private float dragStartScale;
    private float dragSliderW;

    public ProfilePopupRender(ClickGuiScreen gui) {
        this.gui = gui;
    }

    public boolean isSliderDragging() {
        return sliderDragging;
    }

    public boolean isHovering(float winX, float profY, float k, float mx, float my) {
        float pw = 246.0f * k;
        float ph = 182.0f * k;
        float px = winX + 12.0f * k;
        float py = profY - ph - 10.0f * k;
        return mx >= px && mx <= px + pw && my >= py && my <= py + ph;
    }

    public void render(GuiGraphicsExtractor g, float winX, float winY, float sidebarW, float winH, float profY,
                       float k, float a, float mx, float my, float dt, Minecraft minecraft) {
        if (a <= 0.01f) return;

        float easeP = ClickGuiScreen.easeOutCubic(a);
        float springP = ClickGuiScreen.easeOutBack(a);
        float scaleP = 0.92f + 0.08f * springP;
        float pw = 246.0f * k * scaleP;
        float ph = 182.0f * k * scaleP;
        float px = winX + 12.0f * k;
        float slide = (1.0f - easeP) * 10.0f * k;
        float py = profY - ph - 10.0f * k + slide;
        float pad = 14.0f * k;

        int accentPrimary = Theme.current.flowFirst();
        int accentSecondary = Theme.current.flowSecond();
        DrawRect.create()
                .bounds(px, py, pw, ph)
                .rounding(GuiStyle.MODAL_ROUNDING * k)
                .bg(GuiStyle.BG_MODAL)
                .shadow(24.0f * k, 0.0f, 6.0f * k, GuiStyle.SHADOW_POPUP)
                .outline(1.0f, GuiStyle.BORDER_MODAL)
                .alpha(a)
                .render(g);
        float avSize = 24.0f * k;
        Draw.headSelf(g, px + pad, py + 9.0f * k, avSize, 5.0f * k, a);

        String userName = (minecraft.getUser() != null && minecraft.getUser().getName() != null)
                ? minecraft.getUser().getName() : Lang.tr("hud.defaultPlayer");
        Draw.text(g, MsdfFonts.SF_MEDIUM, userName, px + pad + avSize + 10.0f * k, py + 10.5f * k, 10.5f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, a));
        Draw.text(g, MsdfFonts.SF_MEDIUM, Lang.tr("client"), px + pad + avSize + 10.0f * k, py + 22.0f * k, 8.5f * k, ColorMath.multiplyAlpha(GuiStyle.TEXT_ICON_DIM, a));
        float ccx = px + pw - pad - 6.0f * k;
        float ccy = py + 20.0f * k;
        float closeHit = 16.0f * k;
        boolean closeHov = (mx >= ccx - closeHit / 2.0f && mx <= ccx + closeHit / 2.0f
                && my >= ccy - closeHit / 2.0f && my <= ccy + closeHit / 2.0f);
        float chv = gui.animValue("pop_close_hov", closeHov ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
        int closeCol = ColorMath.lerp(GuiStyle.TEXT_ICON_DIM, ColorUtil.WHITE, chv);
        GuiStyle.drawCloseCross(g, ccx, ccy, 3.2f * k, 1.3f * k, ColorMath.multiplyAlpha(closeCol, a));
        Draw.rect(g, px + pad, py + 38.0f * k, pw - pad * 2.0f, 1.0f, 0.5f, ColorMath.multiplyAlpha(GuiStyle.BORDER_SUBTLE, a));
        float rowW = pw - pad * 2.0f;
        float ry0 = py + 48.0f * k;
        boolean hov0 = (mx >= px + pad && mx <= px + pad + rowW && my >= ry0 - 4.0f * k && my <= ry0 + 22.0f * k);
        float aHov0 = gui.animValue("pop_row0_hov", hov0 ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
        if (aHov0 > 0.01f) {
            Draw.rect(g, px + pad, ry0 - 4.0f * k, rowW, 26.0f * k, GuiStyle.CONTROL_ROUNDING * k, ColorMath.multiplyAlpha(GuiStyle.BG_ROW_HOVER, aHov0 * a));
        }
        Draw.text(g, MsdfFonts.SF_MEDIUM, Lang.tr("theme"), px + pad + 6.0f * k, ry0 + 2.0f * k, 10.0f * k, ColorMath.multiplyAlpha(GuiStyle.TEXT_SUBTLE, a));
        String themeName = Theme.current.getName();
        float tw = MsdfFonts.SF_MEDIUM.width(themeName, 10.0f * k);
        Text.of(MsdfFonts.SF_MEDIUM, themeName, px + pw - pad - 6.0f * k - tw, ry0 + 2.0f * k, 10.0f * k)
                .horizontalGradient(
                        ColorMath.multiplyAlpha(ColorMath.lerp(GuiStyle.TEXT_PRIMARY, accentPrimary, aHov0), a),
                        ColorMath.multiplyAlpha(ColorMath.lerp(GuiStyle.TEXT_PRIMARY, accentSecondary, aHov0), a)
                )
                .render(g);
        float ry1 = py + 74.0f * k;
        boolean hov1 = (mx >= px + pad && mx <= px + pad + rowW && my >= ry1 - 4.0f * k && my <= ry1 + 22.0f * k);
        float aHov1 = gui.animValue("pop_row1_hov", hov1 ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
        if (aHov1 > 0.01f) {
            Draw.rect(g, px + pad, ry1 - 4.0f * k, rowW, 26.0f * k, GuiStyle.CONTROL_ROUNDING * k, ColorMath.multiplyAlpha(GuiStyle.BG_ROW_HOVER, aHov1 * a));
        }
        Draw.text(g, MsdfFonts.SF_MEDIUM, Lang.tr("language"), px + pad + 6.0f * k, ry1 + 2.0f * k, 10.0f * k, ColorMath.multiplyAlpha(GuiStyle.TEXT_SUBTLE, a));
        String langName = Lang.current.getDisplayName();
        float lw = MsdfFonts.SF_MEDIUM.width(langName, 10.0f * k);
        Draw.text(g, MsdfFonts.SF_MEDIUM, langName, px + pw - pad - 6.0f * k - lw, ry1 + 2.0f * k, 10.0f * k, ColorMath.multiplyAlpha(ColorMath.lerp(GuiStyle.TEXT_PRIMARY, accentPrimary, aHov1), a));
        float slY = py + 118.0f * k;
        float slX = px + pad + 6.0f * k;
        float slW = pw - pad * 2.0f - 12.0f * k;

        Draw.text(g, MsdfFonts.SF_MEDIUM, Lang.tr("guiScale"), slX, slY - 14.0f * k, 9.5f * k, ColorMath.multiplyAlpha(GuiStyle.TEXT_SUBTLE, a));
        String pctStr = Math.round(ClickGuiScreen.uiScale * 100.0f) + "%";
        float pctW = MsdfFonts.SF_MEDIUM.width(pctStr, 9.5f * k);
        Draw.text(g, MsdfFonts.SF_MEDIUM, pctStr, slX + slW - pctW, slY - 14.0f * k, 9.5f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, a));

        Draw.rect(g, slX, slY, slW, 3.5f * k, 1.75f * k, ColorMath.multiplyAlpha(GuiStyle.BG_TRACK, a));
        float t = (ClickGuiScreen.uiScale - 0.5f) / 1.0f;
        t = Math.max(0.0f, Math.min(1.0f, t));
        if (t > 0.005f) {
            Draw.gradH(g, slX, slY, slW * t, 3.5f * k, 1.75f * k, ColorMath.multiplyAlpha(accentPrimary, a), ColorMath.multiplyAlpha(accentSecondary, a));
        }
        float knobX = slX + slW * t;
        float knobY = slY + 1.75f * k;
        float slDragAnim = gui.animValue("pop_sl_drag", sliderDragging ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
        if (slDragAnim > 0.01f) {
            Draw.circle(g, knobX, knobY, (7.0f + 2.0f * slDragAnim) * k, ColorMath.multiplyAlpha(accentPrimary, 0.22f * slDragAnim * a));
        }
        float knobR = (4.2f + 1.0f * slDragAnim) * k;
        Draw.circle(g, knobX, knobY, knobR, ColorMath.multiplyAlpha(ColorUtil.WHITE, a));
        Draw.circleRing(g, knobX, knobY, knobR, 1.0f * k, ColorMath.multiplyAlpha(ColorMath.lerp(accentPrimary, accentSecondary, t), a));
        float vy = py + 144.0f * k;
        Draw.text(g, MsdfFonts.SF_MEDIUM, Lang.tr("guiView"), slX, vy + 4.5f * k, 9.5f * k, ColorMath.multiplyAlpha(GuiStyle.TEXT_SUBTLE, a));

        float btnW = 66.0f * k;
        float btnH = 22.0f * k;
        float btnFullX = px + pw - pad - btnW * 2.0f - 6.0f * k;
        float btnCompX = px + pw - pad - btnW;
        renderViewModeButton(g, btnFullX, vy, btnW, btnH, k, a, "pop_btn_full_hov", !ClickGuiScreen.compact,
                Lang.tr("viewFull"), accentPrimary, accentSecondary, mx, my, dt);
        renderViewModeButton(g, btnCompX, vy, btnW, btnH, k, a, "pop_btn_comp_hov", ClickGuiScreen.compact,
                Lang.tr("viewCompact"), accentPrimary, accentSecondary, mx, my, dt);
    }

    private void renderViewModeButton(GuiGraphicsExtractor g, float x, float y, float w, float h, float k, float a,
                                      String animKey, boolean active, String label, int accentPrimary, int accentSecondary,
                                      float mx, float my, float dt) {
        boolean hovered = GuiStyle.isHovered(x, y, w, h, mx, my);
        float hov = gui.animValue(animKey, hovered ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
        int bgLeft = active ? ColorMath.multiplyAlpha(accentPrimary, 0.28f) : ColorMath.lerp(GuiStyle.BORDER_SUBTLE, VIEW_BTN_BG_HOVER, hov);
        int bgRight = active ? ColorMath.multiplyAlpha(accentSecondary, 0.28f) : bgLeft;
        int bdLeft = active ? accentPrimary : ColorMath.lerp(VIEW_BTN_BORDER, VIEW_BTN_BORDER_HOVER, hov);
        int bdRight = active ? accentSecondary : bdLeft;
        Draw.gradH(g, x, y, w, h, GuiStyle.CONTROL_ROUNDING * k, ColorMath.multiplyAlpha(bgLeft, a), ColorMath.multiplyAlpha(bgRight, a));
        Draw.borderH(g, x, y, w, h, GuiStyle.CONTROL_ROUNDING * k, 1.0f, ColorMath.multiplyAlpha(bdLeft, a), ColorMath.multiplyAlpha(bdRight, a));
        float textW = MsdfFonts.SF_MEDIUM.width(label, 8.5f * k);
        Draw.text(g, MsdfFonts.SF_MEDIUM, label, x + (w - textW) / 2.0f, y + 5.0f * k, 9.0f * k,
                ColorMath.multiplyAlpha(active ? ColorUtil.WHITE : GuiStyle.TEXT_SECONDARY, a));
    }

    public boolean handleClick(float winX, float winY, float sidebarW, float winH, float profY,
                             float k, float mx, float my, int button) {
        float pw = 246.0f * k;
        float ph = 182.0f * k;
        float px = winX + 12.0f * k;
        float py = profY - ph - 10.0f * k;
        float pad = 14.0f * k;
        if (mx < px || mx > px + pw || my < py || my > py + ph) {
            gui.setProfilePopupOpen(false);
            return true;
        }
        float ccx = px + pw - pad - 6.0f * k;
        float ccy = py + 20.0f * k;
        float closeHit = 16.0f * k;
        if (mx >= ccx - closeHit / 2.0f && mx <= ccx + closeHit / 2.0f
                && my >= ccy - closeHit / 2.0f && my <= ccy + closeHit / 2.0f) {
            gui.setProfilePopupOpen(false);
            return true;
        }
        float rowW = pw - pad * 2.0f;
        float ry0 = py + 48.0f * k;
        if (mx >= px + pad && mx <= px + pad + rowW && my >= ry0 - 4.0f * k && my <= ry0 + 22.0f * k) {
            int idx = Theme.ALL.indexOf(Theme.current);
            Theme next = Theme.ALL.get((idx + 1) % Theme.ALL.size());
            Theme.current = next;
            ConfigManager.save();
            return true;
        }
        float ry1 = py + 74.0f * k;
        if (mx >= px + pad && mx <= px + pad + rowW && my >= ry1 - 4.0f * k && my <= ry1 + 22.0f * k) {
            Lang next = (Lang.current == Lang.RU ? Lang.EN : Lang.RU);
            Lang.setLanguage(next);
            ConfigManager.save();
            return true;
        }
        float slY = py + 118.0f * k;
        float slX = px + pad + 6.0f * k;
        float slW = pw - pad * 2.0f - 12.0f * k;
        if (mx >= slX - 6.0f * k && mx <= slX + slW + 6.0f * k && my >= slY - 10.0f * k && my <= slY + 12.0f * k) {
            float t = Math.max(0.0f, Math.min(1.0f, (mx - slX) / slW));
            dragStartScale = Math.round((0.50f + t * 1.00f) * 100.0f) / 100.0f;
            ClickGuiScreen.uiScale = dragStartScale;
            dragStartMx = mx;
            dragSliderW = slW;
            sliderDragging = true;
            return true;
        }
        float vy = py + 144.0f * k;
        float btnW = 66.0f * k;
        float btnH = 22.0f * k;
        float btnFullX = px + pw - pad - btnW * 2.0f - 6.0f * k;
        float btnCompX = px + pw - pad - btnW;

        if (my >= vy && my <= vy + btnH) {
            if (mx >= btnFullX && mx <= btnFullX + btnW) {
                ClickGuiScreen.compact = false;
                ConfigManager.save();
                return true;
            }
            if (mx >= btnCompX && mx <= btnCompX + btnW) {
                ClickGuiScreen.compact = true;
                ConfigManager.save();
                return true;
            }
        }
        return true;
    }

    public void mouseDragged(float mx, float my) {
        if (sliderDragging && dragSliderW > 0.0f) {
            float delta = (mx - dragStartMx) / dragSliderW;
            float newScale = dragStartScale + delta * 1.00f;
            newScale = Math.max(0.50f, Math.min(1.50f, newScale));
            ClickGuiScreen.uiScale = Math.round(newScale * 100.0f) / 100.0f;
        }
    }

    public void mouseReleased() {
        if (sliderDragging) {
            sliderDragging = false;
            ConfigManager.save();
        }
    }
}
