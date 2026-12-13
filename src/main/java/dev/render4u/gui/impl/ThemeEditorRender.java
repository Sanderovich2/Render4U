package dev.render4u.gui.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.render4u.config.ConfigManager;
import dev.render4u.gui.ClickGuiScreen;
import dev.render4u.gui.GuiStyle;
import dev.render4u.render.display.Draw;
import dev.render4u.render.display.element.DrawRect;
import dev.render4u.render.font.msdf.MsdfFonts;
import dev.render4u.theme.Theme;
import dev.render4u.util.KeyUtil;
import dev.render4u.util.Lang;
import dev.render4u.util.color.ColorMath;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

import java.awt.Color;

public class ThemeEditorRender {
    private static final int MAX_NAME_LENGTH = 24;
    private static final float PANEL_WIDTH = GuiStyle.MODAL_WIDTH;
    private static final float PANEL_HEIGHT = 258.0f;
    private static final float PAD_X = 14.0f;
    private static final float NAME_HEIGHT = 18.0f;
    private static final float SELECTOR_ROW_HEIGHT = 26.0f;
    private static final float SV_HEIGHT = 55.0f;
    private static final float HUE_HEIGHT = 9.0f;
    private static final float BUTTON_HEIGHT = 20.0f;
    private static final float CLOSE_HIT_SIZE = 18.0f;
    private static final float ANIM_SPEED = GuiStyle.ANIM_SPEED_FAST;
    private static final float MODAL_OPEN_SPEED = GuiStyle.ANIM_SPEED_PANEL;

    private final ClickGuiScreen gui;

    private boolean open = false;
    private Theme editingTheme = null;
    private String nameInput = "";
    private boolean nameFocused = false;
    private boolean nameSelectedAll = false;
    private int activeTab = 0;
    private final float[][] hsb = new float[2][3];
    private final int[] colors = new int[]{Theme.DEFAULT_THEME.getFirstColor(), Theme.DEFAULT_THEME.getSecondColor()};
    private String activePart = "";

    private float panelX, panelY, panelW, panelH;
    private float closeX, closeY, closeSize;
    private float nameX, nameY, nameW, nameH;
    private float selRowX, selRowY, selRowW, selRowH;
    private float chip0X, chip1X, chipY, chip0W, chip1W, chipH;
    private float prevX, prevY, prevW, prevH;
    private float svX, svY, svW, svH;
    private float hueX, hueY, hueW, hueH;
    private float leftBtnX, rightBtnX, btnY, btnW, btnH;

    public ThemeEditorRender(ClickGuiScreen gui) {
        this.gui = gui;
    }

    public boolean isOpen() {
        return open;
    }

    public boolean isTextFocused() {
        return open && nameFocused;
    }

    public void openNew() {
        this.editingTheme = null;
        this.nameInput = Lang.tr("themeNamePlaceholder");
        this.nameSelectedAll = true;
        this.activeTab = 0;
        this.activePart = "";
        setColor(0, Theme.current.getFirstColor());
        setColor(1, Theme.current.getSecondColor());
        this.open = true;
        setNameFocused(true);
    }

    public void openEdit(Theme theme) {
        if (theme == null || !theme.isCustom()) {
            openNew();
            return;
        }
        this.editingTheme = theme;
        this.nameInput = theme.getRawName();
        this.nameSelectedAll = false;
        this.activeTab = 0;
        this.activePart = "";
        setColor(0, theme.getFirstColor());
        setColor(1, theme.getSecondColor());
        this.open = true;
        setNameFocused(false);
    }

    public void close() {
        this.open = false;
        setNameFocused(false);
        this.nameSelectedAll = false;
        this.activePart = "";
        this.editingTheme = null;
    }

    private void setNameFocused(boolean focused) {
        this.nameFocused = focused;
        if (!focused) {
            this.nameSelectedAll = false;
        }
        gui.setTextInputActive(focused);
    }

    private void setColor(int index, int argb) {
        int opaque = ColorUtil.opaque(argb);
        colors[index] = opaque;
        Color.RGBtoHSB((opaque >> 16) & 0xFF, (opaque >> 8) & 0xFF, opaque & 0xFF, hsb[index]);
    }

    private void syncColorFromHsb(int index) {
        colors[index] = ColorUtil.hsb(hsb[index][0], hsb[index][1], hsb[index][2]);
    }

    private void layout(float k, float screenW, float screenH, float scaleM, float slide) {
        panelW = PANEL_WIDTH * k * scaleM;
        panelH = PANEL_HEIGHT * k * scaleM;
        panelX = (screenW - panelW) / 2.0f;
        panelY = (screenH - panelH) / 2.0f + slide;

        closeSize = CLOSE_HIT_SIZE * k;
        closeX = panelX + panelW - PAD_X * k - closeSize;
        closeY = panelY + 9.0f * k;

        float padX = PAD_X * k;
        float innerW = panelW - padX * 2.0f;

        nameX = panelX + padX;
        nameW = innerW;
        nameY = panelY + 56.0f * k;
        nameH = NAME_HEIGHT * k;

        selRowX = panelX + padX;
        selRowW = innerW;
        selRowY = nameY + nameH + 10.0f * k;
        selRowH = SELECTOR_ROW_HEIGHT * k;

        chipH = 16.0f * k;
        chipY = selRowY + (selRowH - chipH) / 2.0f;
        chip0W = MsdfFonts.SF_SEMIBOLD.width(Lang.tr("themeColor1"), 8.2f * k) + 12.0f * k;
        chip1W = MsdfFonts.SF_SEMIBOLD.width(Lang.tr("themeColor2"), 8.2f * k) + 12.0f * k;
        chip0X = selRowX + 5.0f * k;
        chip1X = chip0X + chip0W + 5.0f * k;

        prevW = 36.0f * k;
        prevH = 14.0f * k;
        prevX = selRowX + selRowW - 6.0f * k - prevW;
        prevY = selRowY + (selRowH - prevH) / 2.0f;

        svX = panelX + padX;
        svW = innerW;
        svY = selRowY + selRowH + 8.0f * k;
        svH = SV_HEIGHT * k;

        hueX = svX;
        hueW = innerW;
        hueY = svY + svH + 6.0f * k;
        hueH = HUE_HEIGHT * k;

        float btnGap = 6.0f * k;
        btnW = (innerW - btnGap) / 2.0f;
        btnH = BUTTON_HEIGHT * k;
        leftBtnX = panelX + padX;
        rightBtnX = leftBtnX + btnW + btnGap;
        btnY = panelY + panelH - 12.0f * k - btnH;
    }

    public void render(GuiGraphicsExtractor g, float k, float screenW, float screenH, float winAlpha, float mx, float my, float dt) {
        float anim = gui.animValue("theme_editor_open", open ? 1.0f : 0.0f, dt, MODAL_OPEN_SPEED);
        if (anim <= 0.01f || winAlpha <= 0.005f) {
            return;
        }

        float easeA = ClickGuiScreen.easeOutCubic(anim) * winAlpha;
        float springM = ClickGuiScreen.easeOutBack(anim);
        float scaleM = 0.92f + 0.08f * springM;
        float slide = (1.0f - easeA) * PAD_X * k;
        layout(k, screenW, screenH, scaleM, slide);

        GuiStyle.drawModalBackdrop(g, screenW, screenH, easeA);
        GuiStyle.drawModalShell(g, panelX, panelY, panelW, panelH, k, easeA);

        String title = Lang.tr(editingTheme != null ? "themeEditorEdit" : "themeEditorNew");
        float titleW = MsdfFonts.SF_BOLD.width(title, 12.0f * k);
        Draw.text(g, MsdfFonts.SF_BOLD, title, panelX + (panelW - titleW) / 2.0f, panelY + 11.0f * k, 12.0f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, easeA));

        boolean closeHovered = GuiStyle.isHovered(closeX, closeY, closeSize, closeSize, mx, my);
        int closeCol = ColorMath.multiplyAlpha(closeHovered ? ColorUtil.WHITE : ColorUtil.rgb(136, 146, 176), easeA);
        GuiStyle.drawCloseCross(g, closeX + closeSize / 2.0f, closeY + closeSize / 2.0f, 3.5f * k, 1.4f * k, closeCol);

        Draw.rect(g, panelX + 12.0f * k, panelY + 34.0f * k, panelW - 24.0f * k, 1.0f, 0.5f, ColorMath.multiplyAlpha(ColorUtil.rgba(255, 255, 255, 34), easeA));

        int c0 = colors[0];
        int c1 = colors[1];
        int flow0 = Theme.flowFirst(c0, c1);
        int flow1 = Theme.flowSecond(c0, c1);

        renderNameField(g, k, easeA, mx, my, dt, flow0, flow1);
        renderSelectorRow(g, k, easeA, mx, my, dt, c0, c1);
        renderColorPicker(g, k, easeA, c0, c1);
        renderButtons(g, k, easeA, mx, my, dt, flow0, flow1);
    }

    private void renderNameField(GuiGraphicsExtractor g, float k, float easeA, float mx, float my, float dt, int c0, int c1) {
        Draw.text(g, MsdfFonts.SF_MEDIUM, Lang.tr("themeName"), nameX, nameY - 14.0f * k, 9.5f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(226, 232, 240), easeA));
        boolean nameHov = GuiStyle.isHovered(nameX, nameY, nameW, nameH, mx, my);
        float nhv = gui.animValue("theme_name_hov", (nameHov || nameFocused) ? 1.0f : 0.0f, dt, ANIM_SPEED);
        int nameBg = ColorMath.lerp(ColorUtil.rgb(20, 23, 36), ColorUtil.rgb(26, 31, 48), nhv);
        int borderLeft = nameFocused ? c0 : ColorMath.lerp(ColorUtil.rgba(255, 255, 255, 24), ColorUtil.rgba(255, 255, 255, 53), nhv);
        int borderRight = nameFocused ? c1 : borderLeft;
        DrawRect.create()
                .bounds(nameX, nameY, nameW, nameH)
                .rounding(GuiStyle.CONTROL_ROUNDING * k)
                .bg(nameBg)
                .outlineGradientH(0.9f, borderLeft, borderRight)
                .alpha(easeA)
                .render(g);

        float textPadX = 6.0f * k;
        float textY = nameY + 4.0f * k;
        float maxTextW = nameW - textPadX * 2.0f - 6.0f * k;
        String vis = visibleName(k, maxTextW);

        if (vis.isEmpty()) {
            if (!nameFocused) {
                Draw.text(g, MsdfFonts.SF_MEDIUM, Lang.tr("themeNamePlaceholder"), nameX + textPadX, textY, 9.0f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(100, 116, 139), easeA));
            }
        } else {
            float textW = MsdfFonts.SF_MEDIUM.width(vis, 9.0f * k);
            if (nameFocused && nameSelectedAll) {
                Draw.rect(g, nameX + textPadX - 1.5f * k, nameY + 2.5f * k, textW + 3.0f * k, nameH - 5.0f * k, 3.0f * k, ColorMath.multiplyAlpha(c0, 0.28f * easeA));
            }
            Draw.text(g, MsdfFonts.SF_MEDIUM, vis, nameX + textPadX, textY, 9.0f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, easeA));
        }

        if (nameFocused) {
            float pulse = GuiStyle.cursorPulseAlpha();
            float curX = nameX + textPadX + (vis.isEmpty() ? 0.0f : MsdfFonts.SF_MEDIUM.width(vis, 9.0f * k) + 1.0f * k);
            Draw.text(g, MsdfFonts.SF_MEDIUM, "|", curX, textY, 9.0f * k, ColorMath.multiplyAlpha(c0, pulse * easeA));
        }
    }

    private String visibleName(float k, float maxTextW) {
        if (nameInput.isEmpty()) return "";
        String vis = nameInput;
        while (!vis.isEmpty() && MsdfFonts.SF_MEDIUM.width(vis, 9.0f * k) > maxTextW) {
            vis = vis.substring(1);
        }
        return vis;
    }

    private void renderSelectorRow(GuiGraphicsExtractor g, float k, float easeA, float mx, float my, float dt, int c0, int c1) {
        DrawRect.create()
                .bounds(selRowX, selRowY, selRowW, selRowH)
                .rounding(7.0f * k)
                .bg(ColorUtil.rgba(20, 24, 36, 64))
                .outline(1.0f, ColorUtil.rgba(255, 255, 255, 24))
                .alpha(easeA)
                .render(g);

        renderColorChip(g, 0, chip0X, chipY, chip0W, chipH, k, easeA, mx, my, dt);
        renderColorChip(g, 1, chip1X, chipY, chip1W, chipH, k, easeA, mx, my, dt);

        Draw.flowH(g, prevX, prevY, prevW, prevH, 4.0f * k, ColorMath.multiplyAlpha(c0, easeA), ColorMath.multiplyAlpha(c1, easeA));
        Draw.border(g, prevX, prevY, prevW, prevH, 4.0f * k, 0.8f, ColorMath.multiplyAlpha(ColorUtil.rgba(255, 255, 255, 68), easeA));
    }

    private void renderColorChip(GuiGraphicsExtractor g, int idx, float x, float y, float w, float h,
                                 float k, float easeA, float mx, float my, float dt) {
        boolean selected = (activeTab == idx);
        boolean hovered = GuiStyle.isHovered(x, y, w, h, mx, my);
        float hov = gui.animValue("theme_chip_hov_" + idx, hovered ? 1.0f : 0.0f, dt, ANIM_SPEED);
        float sel = gui.animValue("theme_chip_sel_" + idx, selected ? 1.0f : 0.0f, dt, ANIM_SPEED);

        int col = colors[idx];
        int chipBg = ColorMath.lerp(ColorMath.lerp(ColorUtil.rgb(45, 42, 59), ColorUtil.rgb(61, 56, 79), hov), col, sel);
        int textCol = ColorMath.lerp(ColorMath.lerp(ColorUtil.rgb(209, 213, 219), ColorUtil.WHITE, hov), ColorUtil.rgb(27, 19, 51), sel);

        Draw.rect(g, x, y, w, h, GuiStyle.CHIP_ROUNDING * k, ColorMath.multiplyAlpha(chipBg, easeA));
        String label = Lang.tr(idx == 0 ? "themeColor1" : "themeColor2");
        Draw.text(g, selected ? MsdfFonts.SF_SEMIBOLD : MsdfFonts.SF_MEDIUM, label, x + 6.0f * k, y + 3.5f * k, 8.2f * k, ColorMath.multiplyAlpha(textCol, easeA));
    }

    private void renderColorPicker(GuiGraphicsExtractor g, float k, float easeA, int c0, int c1) {
        float[] curHsb = hsb[activeTab];
        int activeColor = colors[activeTab];
        int pureHue = Color.HSBtoRGB(curHsb[0], 1.0f, 1.0f);
        Draw.gradH(g, svX, svY, svW, svH, 4.0f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, easeA), ColorMath.multiplyAlpha(pureHue, easeA));
        Draw.gradV(g, svX, svY, svW, svH, 4.0f * k, ColorMath.multiplyAlpha(ColorUtil.TRANSPARENT, easeA), ColorMath.multiplyAlpha(ColorUtil.BLACK, easeA));
        Draw.border(g, svX, svY, svW, svH, 4.0f * k, 0.8f, ColorMath.multiplyAlpha(ColorUtil.rgba(255, 255, 255, 51), easeA));

        float curSvX = Math.max(svX, Math.min(svX + svW, svX + curHsb[1] * svW));
        float curSvY = Math.max(svY, Math.min(svY + svH, svY + (1.0f - curHsb[2]) * svH));
        Draw.circle(g, curSvX, curSvY, 4.5f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, easeA));
        Draw.circle(g, curSvX, curSvY, 3.5f * k, ColorMath.multiplyAlpha(activeColor, easeA));

        Draw.image(g, ColorSettingRender.HUE_TEXTURE, hueX, hueY, hueW, hueH, 3.0f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, easeA));
        Draw.border(g, hueX, hueY, hueW, hueH, 3.0f * k, 0.8f, ColorMath.multiplyAlpha(ColorUtil.rgba(255, 255, 255, 51), easeA));
        float curHueX = Math.max(hueX, Math.min(hueX + hueW, hueX + curHsb[0] * hueW));
        Draw.rect(g, curHueX - 1.5f * k, hueY - 1.5f * k, 3.0f * k, hueH + 3.0f * k, 1.5f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, easeA));
        Draw.border(g, curHueX - 1.5f * k, hueY - 1.5f * k, 3.0f * k, hueH + 3.0f * k, 1.5f * k, 0.8f, ColorMath.multiplyAlpha(ColorUtil.rgba(0, 0, 0, 153), easeA));

        String gradientHex = Theme.formatHexDescription(c0, c1);
        Draw.text(g, MsdfFonts.SF_MEDIUM, gradientHex, hueX, hueY + hueH + 6.0f * k, 8.2f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(148, 163, 184), easeA));
    }

    private void renderButtons(GuiGraphicsExtractor g, float k, float easeA, float mx, float my, float dt, int c0, int c1) {
        boolean isEdit = (editingTheme != null);
        boolean leftHov = GuiStyle.isHovered(leftBtnX, btnY, btnW, btnH, mx, my);
        float lhv = gui.animValue("theme_left_btn", leftHov ? 1.0f : 0.0f, dt, ANIM_SPEED);
        int leftBg = isEdit ? ColorMath.lerp(ColorUtil.rgba(239, 68, 68, 51), ColorUtil.rgba(239, 68, 68, 79), lhv) : ColorMath.lerp(ColorUtil.rgb(45, 42, 59), ColorUtil.rgb(61, 56, 79), lhv);
        int leftTxt = isEdit ? ColorUtil.rgb(252, 165, 165) : ColorMath.lerp(ColorUtil.rgb(209, 213, 219), ColorUtil.WHITE, lhv);
        Draw.rect(g, leftBtnX, btnY, btnW, btnH, GuiStyle.CONTROL_ROUNDING * k, ColorMath.multiplyAlpha(leftBg, easeA));
        String leftLabel = Lang.tr(isEdit ? "delete" : "cancel");
        float lw = MsdfFonts.SF_MEDIUM.width(leftLabel, 9.0f * k);
        Draw.text(g, MsdfFonts.SF_MEDIUM, leftLabel, leftBtnX + (btnW - lw) / 2.0f, btnY + 5.0f * k, 9.0f * k, ColorMath.multiplyAlpha(leftTxt, easeA));

        boolean rightHov = GuiStyle.isHovered(rightBtnX, btnY, btnW, btnH, mx, my);
        float rhv = gui.animValue("theme_right_btn", rightHov ? 1.0f : 0.0f, dt, ANIM_SPEED);
        int rightLeft = ColorMath.lerp(c0, ColorUtil.WHITE, rhv * 0.14f);
        int rightRight = ColorMath.lerp(c1, ColorUtil.WHITE, rhv * 0.14f);
        Draw.gradH(g, rightBtnX, btnY, btnW, btnH, GuiStyle.CONTROL_ROUNDING * k, ColorMath.multiplyAlpha(rightLeft, easeA), ColorMath.multiplyAlpha(rightRight, easeA));
        String rightLabel = Lang.tr(isEdit ? "save" : "create");
        float rw = MsdfFonts.SF_SEMIBOLD.width(rightLabel, 9.0f * k);
        Draw.text(g, MsdfFonts.SF_SEMIBOLD, rightLabel, rightBtnX + (btnW - rw) / 2.0f, btnY + 5.0f * k, 9.0f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(27, 19, 51), easeA));
    }

    public boolean mouseClicked(float mx, float my, int button, float k, float screenW, float screenH) {
        if (!open) return false;
        layout(k, screenW, screenH, 1.0f, 0.0f);

        if (mx < panelX || mx > panelX + panelW || my < panelY || my > panelY + panelH) {
            close();
            return true;
        }
        if (mx >= closeX && mx <= closeX + closeSize && my >= closeY && my <= closeY + closeSize) {
            close();
            return true;
        }

        if (mx >= nameX && mx <= nameX + nameW && my >= nameY && my <= nameY + nameH) {
            if (!nameFocused) {
                setNameFocused(true);
            } else {
                nameSelectedAll = !nameSelectedAll;
            }
            return true;
        }
        setNameFocused(false);

        if (mx >= chip0X && mx <= chip0X + chip0W && my >= chipY && my <= chipY + chipH) {
            activeTab = 0;
            activePart = "";
            return true;
        }
        if (mx >= chip1X && mx <= chip1X + chip1W && my >= chipY && my <= chipY + chipH) {
            activeTab = 1;
            activePart = "";
            return true;
        }

        if (mx >= svX && mx <= svX + svW && my >= svY && my <= svY + svH) {
            activePart = "sv";
            applyPicker(mx, my);
            return true;
        }
        if (mx >= hueX && mx <= hueX + hueW && my >= hueY && my <= hueY + hueH) {
            activePart = "hue";
            applyPicker(mx, my);
            return true;
        }

        if (my >= btnY && my <= btnY + btnH) {
            if (mx >= leftBtnX && mx <= leftBtnX + btnW) {
                if (editingTheme != null) {
                    Theme.removeCustom(editingTheme);
                    ConfigManager.save();
                }
                close();
                return true;
            }
            if (mx >= rightBtnX && mx <= rightBtnX + btnW) {
                submit();
                return true;
            }
        }

        return true;
    }

    public void mouseDragged(float mx, float my, float k, float screenW, float screenH) {
        if (!open || activePart.isEmpty()) return;
        layout(k, screenW, screenH, 1.0f, 0.0f);
        applyPicker(mx, my);
    }

    public void mouseReleased() {
        activePart = "";
    }

    private void applyPicker(float mx, float my) {
        if (activePart.equals("sv")) {
            float sat = Math.max(0.0f, Math.min(1.0f, (mx - svX) / svW));
            float bri = Math.max(0.0f, Math.min(1.0f, 1.0f - (my - svY) / svH));
            hsb[activeTab][1] = sat;
            hsb[activeTab][2] = bri;
            syncColorFromHsb(activeTab);
        } else if (activePart.equals("hue")) {
            float hue = Math.max(0.0f, Math.min(1.0f, (mx - hueX) / hueW));
            hsb[activeTab][0] = hue;
            syncColorFromHsb(activeTab);
        }
    }

    public boolean charTyped(CharacterEvent event) {
        if (!open || !nameFocused) return false;
        String ch = event.codepointAsString();
        if (ch != null && !ch.isEmpty()) {
            if (nameSelectedAll) {
                nameInput = "";
                nameSelectedAll = false;
            }
            if (nameInput.length() < MAX_NAME_LENGTH) {
                int remaining = MAX_NAME_LENGTH - nameInput.length();
                nameInput += ch.length() > remaining ? ch.substring(0, remaining) : ch;
            }
            return true;
        }
        return false;
    }

    public boolean keyPressed(KeyEvent event) {
        if (!open) return false;
        int key = event.key() != 0 ? event.key() : event.keycode();
        int keycode = event.keycode();

        if (nameFocused) {
            if (key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_RETURN || keycode == InputConstants.KEYCODE_RETURN) {
                setNameFocused(false);
                return true;
            }
            if (key == InputConstants.KEY_BACKSPACE || keycode == InputConstants.KEYCODE_BACKSPACE
                    || key == InputConstants.KEY_DELETE || keycode == InputConstants.KEYCODE_DELETE) {
                if (nameSelectedAll) {
                    nameInput = "";
                    nameSelectedAll = false;
                } else if (!nameInput.isEmpty()) {
                    nameInput = nameInput.substring(0, nameInput.length() - 1);
                }
                return true;
            }
            if (event.hasControlDown() && (key == InputConstants.KEY_A || keycode == 'a' || keycode == 'A')) {
                nameSelectedAll = !nameInput.isEmpty();
                return true;
            }
            if (event.hasControlDown() && (key == InputConstants.KEY_V || keycode == 'v' || keycode == 'V')) {
                String clip = KeyUtil.getClipboard();
                if (!clip.isEmpty()) {
                    if (nameSelectedAll) {
                        nameInput = "";
                        nameSelectedAll = false;
                    }
                    String combined = nameInput + clip;
                    if (combined.length() > MAX_NAME_LENGTH) {
                        combined = combined.substring(0, MAX_NAME_LENGTH);
                    }
                    nameInput = combined;
                }
                return true;
            }
            if (event.hasControlDown() && (key == InputConstants.KEY_C || keycode == 'c' || keycode == 'C')) {
                KeyUtil.setClipboard(nameInput);
                return true;
            }
            return true;
        }

        if (key == InputConstants.KEY_ESCAPE) {
            close();
            return true;
        }
        if (key == InputConstants.KEY_RETURN || keycode == InputConstants.KEYCODE_RETURN) {
            submit();
            return true;
        }
        return false;
    }

    private void submit() {
        String finalName = nameInput.trim().isEmpty() ? Lang.tr("themeNamePlaceholder") : nameInput.trim();
        Theme saved = (editingTheme != null)
                ? Theme.updateCustom(editingTheme, finalName, colors[0], colors[1])
                : Theme.addCustom(finalName, colors[0], colors[1]);
        Theme.current = saved;
        ConfigManager.save();
        close();
    }
}
