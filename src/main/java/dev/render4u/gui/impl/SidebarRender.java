package dev.render4u.gui.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.render4u.Constants;
import dev.render4u.gui.ClickGuiScreen;
import dev.render4u.gui.GuiStyle;
import dev.render4u.module.Category;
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

import java.util.List;

public class SidebarRender {
    private record Section(String langKey, Category... categories) {
    }

    private static final float SECTION_START_Y = 54.0f;
    private static final float HEADER_TO_TAB = 12.0f;
    private static final float TAB_STEP = 30.0f;
    private static final float SECTION_GAP = 20.0f;
    private static final int SECTION_LABEL_COLOR = ColorUtil.rgb(91, 100, 118);
    private static final int ICON_INACTIVE_COLOR = ColorUtil.rgb(107, 114, 128);

    private static final List<Section> SECTIONS = List.of(
            new Section("main", Category.COMBAT, Category.MOVEMENT),
            new Section("general", Category.RENDER, Category.PLAYER),
            new Section("other", Category.MISC, Category.THEMES)
    );

    private final ClickGuiScreen gui;

    public SidebarRender(ClickGuiScreen gui) {
        this.gui = gui;
    }

    public void render(GuiGraphicsExtractor g, float winX, float winY, float sidebarW, float winH, float profY,
                       float k, float winAlpha, float mx, float my, float dt, Minecraft minecraft) {
        if (winAlpha <= 0.005f) return;

        int accentPrimary = Theme.current.flowFirst();
        int accentSecondary = Theme.current.flowSecond();
        Draw.rect(g, winX + sidebarW, winY + 12.0f * k, 1.0f, winH - 24.0f * k, 0.5f, ColorMath.multiplyAlpha(GuiStyle.BORDER_SUBTLE, winAlpha));
        float logoX = winX + 16.0f * k;
        float logoY = winY + 16.0f * k;
        float logoSize = 27.0f * k;
        Text.of(MsdfFonts.LOGO, GuiStyle.GLYPH_LOGO, logoX, logoY, logoSize)
                .horizontalGradient(ColorMath.multiplyAlpha(accentPrimary, winAlpha), ColorMath.multiplyAlpha(accentSecondary, winAlpha))
                .render(g);
        Draw.text(g, MsdfFonts.SF_BOLD, Constants.getName(), logoX + logoSize + 3.0f * k, winY + 18.0f * k, 12.0f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, winAlpha));
        Draw.text(g, MsdfFonts.SF_MEDIUM, "v" + Constants.getVersion(), logoX + logoSize + 3.0f * k, winY + 30.0f * k, 8.0f * k, ColorMath.multiplyAlpha(GuiStyle.TEXT_DIM, winAlpha));

        float tabX = winX + 10.0f * k;
        float tabW = sidebarW - 20.0f * k;
        float tabH = 26.0f * k;

        float selectedRelY = -1.0f;
        float curY = SECTION_START_Y;
        for (Section section : SECTIONS) {
            Draw.text(g, MsdfFonts.SF_MEDIUM, Lang.tr(section.langKey()), winX + 22.0f * k, winY + curY * k, 8.0f * k, ColorMath.multiplyAlpha(SECTION_LABEL_COLOR, winAlpha));
            curY += HEADER_TO_TAB;
            for (Category cat : section.categories()) {
                float ty = winY + curY * k;
                boolean selected = (cat == gui.getSelectedCategory() && gui.getSearchQuery().isEmpty());
                if (selected) {
                    selectedRelY = curY;
                }
                boolean hovered = GuiStyle.isHovered(tabX, ty, tabW, tabH, mx, my);

                String selKey = "sel_" + cat.name();
                String hovKey = "hov_tab_" + cat.name();
                if (!gui.hasAnim(selKey)) {
                    gui.setAnim(selKey, selected ? 1.0f : 0.0f);
                }
                float selv = gui.animValue(selKey, selected ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
                float hov = gui.animValue(hovKey, hovered ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);

                float bgAlpha = Math.max(hov * 0.45f, selv);
                if (bgAlpha > 0.01f) {
                    int tabBgLeft = ColorMath.lerp(GuiStyle.BG_CHIP, ColorMath.multiplyAlpha(accentPrimary, 0.20f), selv);
                    int tabBgRight = ColorMath.lerp(GuiStyle.BG_CHIP, ColorMath.multiplyAlpha(accentSecondary, 0.22f), selv);
                    DrawRect tab = DrawRect.create()
                            .bounds(tabX, ty, tabW, tabH)
                            .rounding(6.0f * k)
                            .bgGradientH(tabBgLeft, tabBgRight)
                            .alpha(bgAlpha * winAlpha);
                    if (selv > 0.01f) {
                        tab.outlineGradientH(0.8f, ColorMath.multiplyAlpha(accentPrimary, 0.35f * selv), ColorMath.multiplyAlpha(accentSecondary, 0.35f * selv));
                    }
                    tab.render(g);
                }

                float shiftX = Math.max(hov * 1.4f, selv * 3.0f) * k;
                int iconLeft = ColorMath.lerp(ICON_INACTIVE_COLOR, accentPrimary, selv);
                int iconRight = ColorMath.lerp(ICON_INACTIVE_COLOR, accentSecondary, selv);
                int textCol = ColorMath.lerp(GuiStyle.TEXT_SUBTLE, ColorUtil.WHITE, Math.max(hov, selv));

                Text.of(MsdfFonts.ICONS, cat.getIcon(), tabX + 10.0f * k + shiftX, ty + 6.5f * k, 12.0f * k)
                        .horizontalGradient(ColorMath.multiplyAlpha(iconLeft, winAlpha), ColorMath.multiplyAlpha(iconRight, winAlpha))
                        .render(g);
                Draw.text(g, MsdfFonts.SF_MEDIUM, cat.getDisplayName(), tabX + 28.0f * k + shiftX, ty + 7.5f * k, 10.0f * k, ColorMath.multiplyAlpha(textCol, winAlpha));

                curY += TAB_STEP;
            }
            curY += SECTION_GAP;
        }

        if (selectedRelY >= 0.0f) {
            if (!gui.hasAnim("sidebar_ind_y")) {
                gui.setAnim("sidebar_ind_y", selectedRelY);
            }
            float animRelY = gui.animValue("sidebar_ind_y", selectedRelY, dt, 18.0f);
            float indAlpha = gui.animValue("sidebar_ind_a", 1.0f, dt, 16.0f);
            float indY = winY + (animRelY + 6.0f) * k;
            Draw.gradV(g, tabX + 3.0f * k, indY, 2.2f * k, 14.0f * k, 1.1f * k,
                    ColorMath.multiplyAlpha(accentPrimary, indAlpha * winAlpha),
                    ColorMath.multiplyAlpha(accentSecondary, indAlpha * winAlpha));
        } else {
            gui.animValue("sidebar_ind_a", 0.0f, dt, 16.0f);
        }
        Draw.rect(g, winX + 12.0f * k, profY - 6.0f * k, sidebarW - 24.0f * k, 1.0f, 0.5f, ColorMath.multiplyAlpha(GuiStyle.BORDER_SUBTLE, winAlpha));
        Draw.headSelf(g, winX + 16.0f * k, profY + 2.0f * k, 22.0f * k, 5.0f * k, winAlpha);

        String userName = (minecraft.getUser() != null && minecraft.getUser().getName() != null)
                ? minecraft.getUser().getName() : Lang.tr("hud.defaultPlayer");
        Draw.text(g, MsdfFonts.SF_MEDIUM, userName, winX + 44.0f * k, profY + 4.5f * k, 9.0f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, winAlpha));
        Draw.text(g, MsdfFonts.SF_MEDIUM, Lang.tr("user"), winX + 44.0f * k, profY + 15.5f * k, 7.5f * k, ColorMath.multiplyAlpha(GuiStyle.TEXT_DIM, winAlpha));
        float dotsX = winX + sidebarW - 20.0f * k;
        float dotsY = profY + 13.0f * k;
        float dotsHit = 18.0f * k;
        boolean dotsHovered = (mx >= dotsX - dotsHit / 2.0f && mx <= dotsX + dotsHit / 2.0f
                && my >= dotsY - dotsHit / 2.0f && my <= dotsY + dotsHit / 2.0f);
        int dotsCol = (dotsHovered || gui.isProfilePopupOpen()) ? accentPrimary : GuiStyle.TEXT_DIM;
        for (int d = 0; d < 3; d++) {
            Draw.rect(g, dotsX - 1.0f * k, dotsY - 5.0f * k + d * 5.0f * k, 2.0f * k, 2.0f * k, 1.0f * k, ColorMath.multiplyAlpha(dotsCol, winAlpha));
        }
    }

    public boolean handleClick(float winX, float winY, float sidebarW, float profY, float k, float mx, float my, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT && button != 0) return false;
        float dotsX = winX + sidebarW - 20.0f * k;
        float dotsY = profY + 13.0f * k;
        float dotsHit = 18.0f * k;
        if (mx >= dotsX - dotsHit / 2.0f && mx <= dotsX + dotsHit / 2.0f
                && my >= dotsY - dotsHit / 2.0f && my <= dotsY + dotsHit / 2.0f) {
            gui.setProfilePopupOpen(!gui.isProfilePopupOpen());
            return true;
        }

        float tabX = winX + 10.0f * k;
        float tabW = sidebarW - 20.0f * k;
        float tabH = 26.0f * k;

        float curY = SECTION_START_Y;
        for (Section section : SECTIONS) {
            curY += HEADER_TO_TAB;
            for (Category cat : section.categories()) {
                float ty = winY + curY * k;
                if (mx >= tabX && mx <= tabX + tabW && my >= ty && my <= ty + tabH) {
                    if (gui.getSelectedCategory() != cat || !gui.getSearchQuery().isEmpty()) {
                        gui.setSelectedCategory(cat);
                        gui.setSearchQuery("");
                        gui.setSearchFocused(false);
                        gui.resetScroll();
                    }
                    return true;
                }
                curY += TAB_STEP;
            }
            curY += SECTION_GAP;
        }

        return false;
    }
}
