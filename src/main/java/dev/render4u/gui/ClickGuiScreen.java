package dev.render4u.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.render4u.Constants;
import dev.render4u.config.ConfigManager;
import dev.render4u.gui.impl.ModuleCardRender;
import dev.render4u.gui.impl.ProfilePopupRender;
import dev.render4u.gui.impl.SettingsPanelRender;
import dev.render4u.gui.impl.SidebarRender;
import dev.render4u.gui.impl.ThemeEditorRender;
import dev.render4u.module.Category;
import dev.render4u.module.Module;
import dev.render4u.module.ModuleManager;
import dev.render4u.module.impl.render.ClickGuiModule;
import dev.render4u.render.display.Draw;
import dev.render4u.render.display.batch.DisplayBatcher;
import dev.render4u.render.display.element.DrawRect;
import dev.render4u.render.font.msdf.MsdfFonts;
import dev.render4u.render.font.msdf.Text;
import dev.render4u.theme.Theme;
import dev.render4u.util.KeyUtil;
import dev.render4u.util.Lang;
import dev.render4u.util.animation.AnimUtil;
import dev.render4u.util.color.ColorMath;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.*;

public final class ClickGuiScreen extends Screen {
    public static final float BASE_W = 640.0f;
    public static final float BASE_H = 420.0f;

    public record Layout(float k, float winW, float winH, float winX, float winY, float sidebarW, float profY,
                         float mainX, float mainW, float contentY, float colW, float col1X, float col2X) {
        public static Layout compute(float screenW, float screenH, float k, float easeY) {
            float winW = BASE_W * k;
            float winH = BASE_H * k;
            float winX = (screenW - winW) / 2.0f;
            float winY = (screenH - winH) / 2.0f + easeY;
            float sidebarW = 140.0f * k;
            float profY = winY + winH - 42.0f * k;
            float mainX = winX + sidebarW + 1.0f;
            float mainW = winW - sidebarW - 1.0f;
            float contentY = winY + 46.0f * k;
            float padX = 16.0f * k;
            float colGap = 12.0f * k;
            float contentW = mainW - padX * 2.0f;
            float colW = (contentW - colGap) / 2.0f;
            float col1X = mainX + padX;
            float col2X = col1X + colW + colGap;
            return new Layout(k, winW, winH, winX, winY, sidebarW, profY, mainX, mainW, contentY, colW, col1X, col2X);
        }
    }

    public static float uiScale = 0.85f;
    public static boolean compact = false;
    private boolean profilePopupOpen = false;
    private boolean closing = false;
    private float openProgress = 0.0f;

    public static Category selectedCategory = Category.RENDER;
    private Module bindingModule = null;
    private final long openedAt = System.currentTimeMillis();
    private long categorySwitchTime = System.currentTimeMillis();
    private long lastFrameTime = 0;
    private String searchQuery = "";
    private boolean searchFocused = false;
    private float scrollOffset = 0.0f;
    private float targetScroll = 0.0f;
    private final SidebarRender sidebarRender;
    private final ModuleCardRender moduleCardRender;
    private final SettingsPanelRender settingsPanelRender;
    private final ProfilePopupRender profilePopupRender;
    private final ThemeEditorRender themeEditorRender;

    private final Map<String, Float> anims = new HashMap<>();
    private String animScope = "";

    public ClickGuiScreen() {
        super(Component.literal(Constants.getName() + " ClickGUI"));
        this.sidebarRender = new SidebarRender(this);
        this.moduleCardRender = new ModuleCardRender(this);
        this.settingsPanelRender = new SettingsPanelRender(this);
        this.profilePopupRender = new ProfilePopupRender(this);
        this.themeEditorRender = new ThemeEditorRender(this);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean isInGameUi() {
        return true;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
    }

    public boolean isBinding() {
        return bindingModule != null || settingsPanelRender.isBinding();
    }

    public Module getBindingModule() {
        return bindingModule;
    }

    public void setBindingModule(Module module) {
        this.bindingModule = module;
    }

    public SettingsPanelRender getSettingsPanel() {
        return settingsPanelRender;
    }

    public Category getSelectedCategory() {
        return selectedCategory;
    }

    public void setSelectedCategory(Category category) {
        selectedCategory = category;
        this.categorySwitchTime = System.currentTimeMillis();
    }

    public String getSearchQuery() {
        return searchQuery;
    }

    public void setSearchQuery(String searchQuery) {
        this.searchQuery = searchQuery;
    }

    public boolean isProfilePopupOpen() {
        return profilePopupOpen;
    }

    public void setProfilePopupOpen(boolean profilePopupOpen) {
        this.profilePopupOpen = profilePopupOpen;
    }

    public void resetScroll() {
        this.scrollOffset = 0.0f;
        this.targetScroll = 0.0f;
    }

    public void setTextInputActive(boolean active) {
        try {
            if (minecraft != null && minecraft.textInputManager() != null) {
                if (active) {
                    minecraft.textInputManager().startTextInput(this);
                } else {
                    minecraft.textInputManager().stopTextInput(this);
                }
            }
        } catch (Exception ignored) {
        }
    }

    public void setSearchFocused(boolean focused) {
        if (this.searchFocused == focused) return;
        this.searchFocused = focused;
        setTextInputActive(focused);
    }

    @Override
    public void onClose() {
        if (!closing && openProgress > 0.05f) {
            closing = true;
            setSearchFocused(false);
            bindingModule = null;
            profilePopupOpen = false;
            profilePopupRender.mouseReleased();
            settingsPanelRender.close();
            themeEditorRender.close();
            ConfigManager.save();
            return;
        }
        ClickGuiModule mod = ModuleManager.getModule(ClickGuiModule.class);
        if (mod != null && mod.isEnabled()) {
            mod.setEnabled(false);
        }
        ConfigManager.save();
        super.onClose();
    }

    @Override
    public void removed() {
        setSearchFocused(false);
        themeEditorRender.close();
        ConfigManager.save();
        super.removed();
    }

    public float getScale() {
        float gw = (float) this.width;
        float gh = (float) this.height;
        float fit = Math.min((gw - 20.0f) / BASE_W, (gh - 20.0f) / BASE_H);
        float base = Math.min(1.0f, fit);
        return Math.max(0.35f, base * uiScale);
    }

    public void setAnimScope(String scope) {
        this.animScope = scope != null ? scope : "";
    }

    public boolean hasAnim(String key) {
        return anims.containsKey(key);
    }

    public float getAnim(String key, float defaultValue) {
        return anims.getOrDefault(key, defaultValue);
    }

    public void setAnim(String key, float value) {
        anims.put(key, value);
    }

    public String scopedKey(String key) {
        return animScope.isEmpty() ? key : animScope + ":" + key;
    }

    public float animSettingValue(String key, float target, float dt, float speed) {
        return AnimUtil.track(anims, scopedKey(key), target, dt, speed);
    }

    public float getSettingAnim(String key, float defaultValue) {
        return anims.getOrDefault(scopedKey(key), defaultValue);
    }

    public boolean hasSettingAnim(String key) {
        return anims.containsKey(scopedKey(key));
    }

    public void setSettingAnim(String key, float value) {
        anims.put(scopedKey(key), value);
    }

    public float animValue(String key, float target, float dt, float speed) {
        return AnimUtil.track(anims, key, target, dt, speed);
    }

    public float animValue(String key, float target, float dt) {
        return AnimUtil.track(anims, key, target, dt, AnimUtil.DEFAULT_SPEED);
    }

    public static float easeOutCubic(float x) {
        return AnimUtil.easeOutCubic(x);
    }

    public static float easeOutBack(float x) {
        return AnimUtil.easeOutBack(x);
    }

    public static float appear(float t, int index) {
        return AnimUtil.stagger(t, index, 0.022f, 0.24f);
    }

    public List<Module> getVisibleModules() {
        if (!searchQuery.trim().isEmpty()) {
            String q = searchQuery.toLowerCase(Locale.ROOT).trim();
            return ModuleManager.getModules().stream()
                    .filter(m -> m.getName().toLowerCase(Locale.ROOT).contains(q)
                            || m.getDisplayName().toLowerCase(Locale.ROOT).contains(q)
                            || m.getDisplayDescription().toLowerCase(Locale.ROOT).contains(q))
                    .toList();
        }
        return ModuleManager.getByCategory(selectedCategory);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (closing) return false;
        float k = getScale();
        if (themeEditorRender.isOpen()) {
            return true;
        }
        if (settingsPanelRender.isOpen()) {
            settingsPanelRender.mouseScrolled(mouseX, mouseY, scrollY, k, (float) this.width, (float) this.height);
            return true;
        }
        targetScroll -= (float) scrollY * 26.0f;
        float contentH;
        float totalH;
        if (selectedCategory == Category.THEMES && searchQuery.isEmpty()) {
            contentH = (BASE_H - 56.0f) * k;
            int rows = (Theme.ALL.size() + 2) / 2;
            totalH = rows * (46.0f * k + 10.0f * k);
        } else {
            contentH = (BASE_H - 56.0f) * k;
            int rows = (getVisibleModules().size() + 1) / 2;
            totalH = rows * (ModuleCardRender.cardHeight(k) + 10.0f * k);
        }
        float maxScroll = Math.max(0.0f, totalH - contentH);
        targetScroll = Math.max(0.0f, Math.min(maxScroll, targetScroll));
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (closing) return false;
        if (themeEditorRender.isOpen()) {
            return themeEditorRender.charTyped(event);
        }
        if (settingsPanelRender.isOpen() && settingsPanelRender.charTyped(event)) {
            return true;
        }
        if (searchFocused) {
            String ch = event.codepointAsString();
            if (ch != null && !ch.isEmpty()) {
                searchQuery += ch;
                categorySwitchTime = System.currentTimeMillis();
                resetScroll();
                return true;
            }
        }
        return super.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (closing) return false;
        if (bindingModule != null) {
            int key = event.key() != 0 ? event.key() : event.keycode();
            if (key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_DELETE || key == InputConstants.KEY_BACKSPACE) {
                bindingModule.setKey(InputConstants.UNKNOWN.getValue());
            } else {
                bindingModule.setKey(key);
            }
            bindingModule = null;
            ConfigManager.save();
            return true;
        }
        if (settingsPanelRender.isBinding()) {
            int key = event.key() != 0 ? event.key() : event.keycode();
            settingsPanelRender.onKey(key);
            return true;
        }
        if (themeEditorRender.isOpen()) {
            if (themeEditorRender.keyPressed(event)) {
                return true;
            }
            return true;
        }
        if (settingsPanelRender.isOpen() && settingsPanelRender.keyPressed(event)) {
            return true;
        }
        if (event.hasControlDown() && event.key() == InputConstants.KEY_F) {
            setSearchFocused(true);
            return true;
        }
        if (searchFocused) {
            if (event.key() == InputConstants.KEY_BACKSPACE) {
                if (!searchQuery.isEmpty()) {
                    searchQuery = GuiStyle.backspace(searchQuery);
                    categorySwitchTime = System.currentTimeMillis();
                    resetScroll();
                }
                return true;
            }
            if (event.key() == InputConstants.KEY_ESCAPE || event.key() == InputConstants.KEY_RETURN) {
                setSearchFocused(false);
                return true;
            }
            if (event.key() == InputConstants.KEY_DELETE) {
                searchQuery = "";
                categorySwitchTime = System.currentTimeMillis();
                resetScroll();
                return true;
            }
            if (event.key() == InputConstants.KEY_SPACE) {
                searchQuery += " ";
                categorySwitchTime = System.currentTimeMillis();
                resetScroll();
                return true;
            }
        }
        if (System.currentTimeMillis() - openedAt < 120) {
            return false;
        }
        if (event.key() == InputConstants.KEY_ESCAPE) {
            if (settingsPanelRender.isOpen()) {
                settingsPanelRender.close();
                return true;
            }
            if (profilePopupOpen) {
                profilePopupOpen = false;
                return true;
            }
            if (!searchQuery.isEmpty()) {
                searchQuery = "";
                return true;
            }
            onClose();
            return true;
        }
        ClickGuiModule clickGui = ModuleManager.getModule(ClickGuiModule.class);
        if (clickGui != null && KeyUtil.isKeyMatch(clickGui.getKey(), event.key(), event.keycode())) {
            onClose();
            return true;
        }

        return super.keyPressed(event);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        profilePopupRender.mouseReleased();
        settingsPanelRender.mouseReleased();
        themeEditorRender.mouseReleased();
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (closing) return false;
        float mx = (float) event.x();
        float my = (float) event.y();
        int button = event.button();

        boolean isLeft = (button == InputConstants.MOUSE_BUTTON_LEFT || button == 0);

        float k = getScale();
        Layout l = Layout.compute((float) this.width, (float) this.height, k, 0.0f);

        if (bindingModule != null) {
            bindingModule = null;
            return true;
        }
        if (settingsPanelRender.isBinding()) {
            settingsPanelRender.clearBinding();
            return true;
        }
        if (themeEditorRender.isOpen() && themeEditorRender.mouseClicked(mx, my, button, k, (float) this.width, (float) this.height)) {
            return true;
        }
        if (settingsPanelRender.isOpen() && settingsPanelRender.mouseClicked(mx, my, button, k, (float) this.width, (float) this.height)) {
            return true;
        }
        if (profilePopupOpen && profilePopupRender.handleClick(l.winX, l.winY, l.sidebarW, l.winH, l.profY, k, mx, my, button)) {
            return true;
        }
        if (sidebarRender.handleClick(l.winX, l.winY, l.sidebarW, l.profY, k, mx, my, button)) {
            return true;
        }

        float searchW = 145.0f * k;
        float searchH = 22.0f * k;
        float searchX = l.winX + l.winW - searchW - 16.0f * k;
        float searchY = l.winY + 8.5f * k;

        boolean searchHovered = (mx >= searchX && mx <= searchX + searchW && my >= searchY && my <= searchY + searchH);
        if (searchHovered) {
            if (isLeft) {
                setSearchFocused(true);
                return true;
            }
        } else {
            setSearchFocused(false);
        }

        if (selectedCategory == Category.THEMES && searchQuery.isEmpty()) {
            if (handleThemeClick(l, mx, my, button, isLeft)) {
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        List<Module> modules = getVisibleModules();
        float cardH = ModuleCardRender.cardHeight(k);
        for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            boolean isCol1 = (i % 2 == 0);
            int row = i / 2;
            float cx = isCol1 ? l.col1X : l.col2X;
            float cy = l.contentY + row * (cardH + 10.0f * k) - scrollOffset;

            if (cy + cardH < l.contentY || cy > l.winY + l.winH - 10.0f * k) continue;

            if (moduleCardRender.handleClick(module, cx, cy, l.colW, k, mx, my, button)) {
                return true;
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    private boolean handleThemeClick(Layout l, float mx, float my, int button, boolean isLeft) {
        float themeCardH = 46.0f * l.k;
        float clipTop = l.contentY - 4.0f * l.k;
        float clipBottom = l.winY + l.winH - 10.0f * l.k;
        if (my < clipTop || my > clipBottom) {
            return false;
        }
        List<Theme> themes = Theme.ALL;
        for (int i = 0; i < themes.size(); i++) {
            Theme theme = themes.get(i);
            boolean isCol1 = (i % 2 == 0);
            int row = i / 2;
            float cx = isCol1 ? l.col1X : l.col2X;
            float cy = l.contentY + row * (themeCardH + 10.0f * l.k) - scrollOffset;

            if (cy + themeCardH < l.contentY || cy > l.winY + l.winH - 10.0f * l.k) continue;

            if (mx >= cx && mx <= cx + l.colW && my >= cy && my <= cy + themeCardH) {
                if (theme.isCustom()) {
                    float prevW = 44.0f * l.k;
                    float prevX = cx + l.colW - 14.0f * l.k - prevW;
                    float btnSize = 14.0f * l.k;
                    float delX = prevX - 6.0f * l.k - btnSize;
                    float editX = delX - 4.0f * l.k - btnSize;
                    float btnY = cy + (themeCardH - btnSize) / 2.0f;

                    if (isLeft && mx >= delX && mx <= delX + btnSize && my >= btnY && my <= btnY + btnSize) {
                        Theme.removeCustom(theme);
                        ConfigManager.save();
                        return true;
                    }
                    if ((isLeft && mx >= editX && mx <= editX + btnSize && my >= btnY && my <= btnY + btnSize)
                            || button == InputConstants.MOUSE_BUTTON_RIGHT || button == 1) {
                        themeEditorRender.openEdit(theme);
                        return true;
                    }
                }
                if (isLeft) {
                    Theme.current = theme;
                    ConfigManager.save();
                    return true;
                }
            }
        }

        int addIdx = themes.size();
        boolean isCol1 = (addIdx % 2 == 0);
        int row = addIdx / 2;
        float cx = isCol1 ? l.col1X : l.col2X;
        float cy = l.contentY + row * (themeCardH + 10.0f * l.k) - scrollOffset;
        if (cy + themeCardH >= l.contentY && cy <= l.winY + l.winH - 10.0f * l.k
                && mx >= cx && mx <= cx + l.colW && my >= cy && my <= cy + themeCardH && isLeft) {
            themeEditorRender.openNew();
            return true;
        }
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        float mx = (float) graphics.mouseX();
        float my = (float) graphics.mouseY();

        long now = System.currentTimeMillis();
        float dt = AnimUtil.deltaSeconds(lastFrameTime, now);
        lastFrameTime = now;

        float targetOpen = closing ? 0.0f : 1.0f;
        openProgress = AnimUtil.approach(openProgress, targetOpen, dt, 15.0f, 0.002f);

        if (closing && openProgress <= 0.01f) {
            closing = false;
            ClickGuiModule mod = ModuleManager.getModule(ClickGuiModule.class);
            if (mod != null && mod.isEnabled()) {
                mod.setEnabled(false);
            }
            super.onClose();
            return;
        }

        float easeOpen = easeOutCubic(openProgress);
        float springOpen = easeOutBack(openProgress);
        float winAlpha = easeOpen;

        if (winAlpha <= 0.005f) {
            return;
        }

        scrollOffset = AnimUtil.approach(scrollOffset, targetScroll, dt, 16.0f, 0.05f);

        int accentPrimary = Theme.current.flowFirst();
        int accentSecondary = Theme.current.flowSecond();

        if (profilePopupOpen && profilePopupRender.isSliderDragging()) {
            profilePopupRender.mouseDragged(mx, my);
        }

        float k = getScale() * (0.93f + 0.07f * springOpen);
        float easeY = (1.0f - easeOpen) * 16.0f * k;
        Layout l = Layout.compute((float) this.width, (float) this.height, k, easeY);

        if (settingsPanelRender.isOpen()) {
            settingsPanelRender.mouseDragged(mx, my, k, (float) this.width, (float) this.height);
        }
        if (themeEditorRender.isOpen()) {
            themeEditorRender.mouseDragged(mx, my, k, (float) this.width, (float) this.height);
        }

        boolean modalOpen = settingsPanelRender.isOpen() || themeEditorRender.isOpen();
        boolean popupHovered = profilePopupOpen && profilePopupRender.isHovering(l.winX, l.profY, k, mx, my);
        float passMx = (modalOpen || popupHovered) ? -9999.0f : mx;
        float passMy = (modalOpen || popupHovered) ? -9999.0f : my;

        DisplayBatcher.begin(graphics);
        try {
            Draw.rect(graphics, 0, 0, this.width, this.height, 0, ColorMath.multiplyAlpha(ColorUtil.rgba(0, 0, 0, 140), winAlpha));
            DrawRect.create()
                    .bounds(l.winX, l.winY, l.winW, l.winH)
                    .rounding(14.0f * k)
                    .bg(GuiStyle.BG_WINDOW)
                    .shadow(26.0f * k, 0.0f, 6.0f * k, ColorUtil.rgba(0, 0, 0, 165))
                    .outline(1.0f, ColorUtil.rgba(255, 255, 255, 32))
                    .alpha(winAlpha)
                    .render(graphics);

            sidebarRender.render(graphics, l.winX, l.winY, l.sidebarW, l.winH, l.profY, k, winAlpha, passMx, passMy, dt, minecraft);

            float crumbProg = easeOutCubic(Math.clamp((now - categorySwitchTime) / 220.0f, 0.0f, 1.0f));
            float crumbSlide = (1.0f - crumbProg) * 7.0f * k;
            float crumbAlpha = winAlpha * (0.35f + 0.65f * crumbProg);

            if (searchQuery.isEmpty()) {
                Draw.text(graphics, MsdfFonts.SF_MEDIUM, Constants.getName(), l.mainX + 18.0f * k, l.winY + 12.5f * k, 10.0f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(107, 114, 128), winAlpha));
                Draw.text(graphics, MsdfFonts.SF_MEDIUM, "/", l.mainX + 68.0f * k, l.winY + 12.5f * k, 10.0f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(75, 85, 99), winAlpha));
                Text.of(MsdfFonts.ICONS, selectedCategory.getIcon(), l.mainX + 80.0f * k + crumbSlide, l.winY + 12.0f * k, 11.5f * k)
                        .horizontalGradient(ColorMath.multiplyAlpha(accentPrimary, crumbAlpha), ColorMath.multiplyAlpha(accentSecondary, crumbAlpha))
                        .render(graphics);
                Draw.text(graphics, MsdfFonts.SF_MEDIUM, selectedCategory.getDisplayName(), l.mainX + 96.0f * k + crumbSlide, l.winY + 12.5f * k, 10.5f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, crumbAlpha));
            } else {
                Draw.text(graphics, MsdfFonts.SF_MEDIUM, Lang.tr("searchTitle"), l.mainX + 18.0f * k, l.winY + 12.5f * k, 10.0f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(107, 114, 128), winAlpha));
                Text.of(MsdfFonts.SF_MEDIUM, "\"" + searchQuery + "\"", l.mainX + 60.0f * k, l.winY + 12.5f * k, 10.0f * k)
                        .horizontalGradient(ColorMath.multiplyAlpha(accentPrimary, winAlpha), ColorMath.multiplyAlpha(accentSecondary, winAlpha))
                        .render(graphics);
                int countHits = getVisibleModules().size();
                Draw.text(graphics, MsdfFonts.SF_MEDIUM, "(" + countHits + ")", l.mainX + 65.0f * k + MsdfFonts.SF_MEDIUM.width("\"" + searchQuery + "\"", 10.0f * k), l.winY + 12.5f * k, 9.5f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(100, 116, 139), winAlpha));
            }

            float searchW = 145.0f * k;
            float searchH = 22.0f * k;
            float searchX = l.winX + l.winW - searchW - 16.0f * k;
            float searchY = l.winY + 8.5f * k;

            boolean searchHovered = GuiStyle.isHovered(searchX, searchY, searchW, searchH, passMx, passMy);
            float searchHov = animValue("search_hov", (searchHovered || searchFocused) ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_UI);

            int searchBg = ColorMath.lerp(GuiStyle.BG_INPUT, GuiStyle.BG_INPUT_HOVER, searchHov);
            float searchFactor = searchFocused ? 1.0f : searchHov;
            int searchBorderLeft = ColorMath.lerp(ColorUtil.rgba(46, 56, 77, 34), ColorMath.multiplyAlpha(accentPrimary, 0.65f), searchFactor);
            int searchBorderRight = ColorMath.lerp(ColorUtil.rgba(46, 56, 77, 34), ColorMath.multiplyAlpha(accentSecondary, 0.65f), searchFactor);

            DrawRect.create()
                    .bounds(searchX, searchY, searchW, searchH)
                    .rounding(GuiStyle.CONTROL_ROUNDING * k)
                    .bg(searchBg)
                    .outlineGradientH(0.8f, searchBorderLeft, searchBorderRight)
                    .alpha(winAlpha)
                    .render(graphics);

            Draw.text(graphics, MsdfFonts.ICONS, GuiStyle.GLYPH_SEARCH, searchX + 8.0f * k, searchY + 5.5f * k, 10.0f * k, ColorMath.multiplyAlpha(searchFocused ? accentPrimary : ColorUtil.rgb(100, 116, 139), winAlpha));

            if (searchQuery.isEmpty()) {
                if (searchFocused) {
                    float pulse = GuiStyle.cursorPulseAlpha();
                    Draw.text(graphics, MsdfFonts.SF_MEDIUM, "|", searchX + 24.0f * k, searchY + 5.5f * k, 9.5f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(148, 163, 184), pulse * winAlpha));
                } else {
                    Draw.text(graphics, MsdfFonts.SF_MEDIUM, Lang.tr("search"), searchX + 24.0f * k, searchY + 5.5f * k, 9.5f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(91, 100, 118), winAlpha));
                }
            } else {
                String renderQuery = GuiStyle.truncateStart(MsdfFonts.SF_MEDIUM, searchQuery, 9.5f * k, searchW - 32.0f * k);
                Draw.text(graphics, MsdfFonts.SF_MEDIUM, renderQuery, searchX + 24.0f * k, searchY + 5.5f * k, 9.5f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, winAlpha));
                if (searchFocused) {
                    float pulse = GuiStyle.cursorPulseAlpha();
                    float curX = searchX + 24.0f * k + MsdfFonts.SF_MEDIUM.width(renderQuery, 9.5f * k) + 1.0f * k;
                    Draw.text(graphics, MsdfFonts.SF_MEDIUM, "|", curX, searchY + 5.5f * k, 9.5f * k, ColorMath.multiplyAlpha(accentPrimary, pulse * winAlpha));
                }
            }

            Draw.rect(graphics, l.mainX + 16.0f * k, l.winY + 38.0f * k, l.mainW - 32.0f * k, 1.0f, 0.5f, ColorMath.multiplyAlpha(ColorUtil.rgba(255, 255, 255, 24), winAlpha));

            float categoryAge = (now - categorySwitchTime) / 1000.0f;
            float clipTop = l.contentY - 4.0f * k;
            float clipBottom = l.winY + l.winH - 10.0f * k;
            graphics.enableScissor((int) l.mainX, (int) clipTop, (int) (l.winX + l.winW - 8.0f * k), (int) clipBottom);

            if (selectedCategory == Category.THEMES && searchQuery.isEmpty()) {
                renderThemes(graphics, l, categoryAge, winAlpha, dt, passMx, passMy, clipTop, clipBottom);
            } else {
                List<Module> modules = getVisibleModules();

                if (modules.isEmpty()) {
                    String emptyMsg = searchQuery.isEmpty()
                            ? Lang.tr("emptyCategory")
                            : Lang.tr("emptySearch", searchQuery);
                    float textSize = 10.0f * k;
                    float textW = MsdfFonts.SF_MEDIUM.width(emptyMsg, textSize);
                    float textX = l.mainX + (l.mainW - textW) / 2.0f;
                    float textY = (clipTop + clipBottom) / 2.0f - textSize / 2.0f;
                    Draw.text(graphics, MsdfFonts.SF_MEDIUM, emptyMsg, textX, textY, textSize, ColorMath.multiplyAlpha(ColorUtil.rgb(100, 116, 139), winAlpha));
                } else {
                    float cardH = ModuleCardRender.cardHeight(k);
                    float cullMargin = 20.0f * k;
                    for (int i = 0; i < modules.size(); i++) {
                        Module module = modules.get(i);
                        float ap = appear(categoryAge, i);
                        float cardAlpha = ap * winAlpha;
                        if (cardAlpha <= 0.001f) continue;

                        boolean isCol1 = (i % 2 == 0);
                        int row = i / 2;
                        float cx = isCol1 ? l.col1X : l.col2X;
                        float baseCy = l.contentY + row * (cardH + 10.0f * k) - scrollOffset;
                        if (baseCy + cardH + cullMargin < clipTop || baseCy - cullMargin > clipBottom) {
                            continue;
                        }
                        moduleCardRender.render(graphics, module, i, cx, baseCy, l.colW, k, cardAlpha, clipTop, clipBottom, passMx, passMy, dt, now, openedAt);
                    }
                }
            }

            graphics.disableScissor();

            float popAnim = animValue("prof_pop_anim", profilePopupOpen ? 1.0f : 0.0f, dt, 18.0f) * winAlpha;
            if (popAnim > 0.01f) {
                profilePopupRender.render(graphics, l.winX, l.winY, l.sidebarW, l.winH, l.profY, k, popAnim, modalOpen ? -9999.0f : mx, modalOpen ? -9999.0f : my, dt, minecraft);
            }
            settingsPanelRender.render(graphics, k, (float) this.width, (float) this.height, winAlpha, mx, my, dt);
            themeEditorRender.render(graphics, k, (float) this.width, (float) this.height, winAlpha, mx, my, dt);

        } finally {
            DisplayBatcher.end();
        }
    }

    private void renderThemes(GuiGraphicsExtractor graphics, Layout l, float categoryAge, float winAlpha, float dt,
                              float passMx, float passMy, float clipTop, float clipBottom) {
        float themeCardH = 46.0f * l.k;
        float cullMargin = 20.0f * l.k;
        List<Theme> themes = Theme.ALL;

        for (int i = 0; i < themes.size(); i++) {
            Theme theme = themes.get(i);
            float ap = appear(categoryAge, i);
            float cardAlpha = ap * winAlpha;
            if (cardAlpha <= 0.001f) continue;

            boolean isCol1 = (i % 2 == 0);
            int row = i / 2;
            float cx = isCol1 ? l.col1X : l.col2X;
            float baseCy = l.contentY + row * (themeCardH + 10.0f * l.k) - scrollOffset;
            if (baseCy + themeCardH + cullMargin < clipTop || baseCy - cullMargin > clipBottom) {
                continue;
            }

            float slideOffset = (1.0f - ap) * 12.0f * l.k;
            float cy = baseCy + slideOffset;

            float prevW = 44.0f * l.k;
            float prevH = 16.0f * l.k;
            float prevX = cx + l.colW - 14.0f * l.k - prevW;
            float btnSize = 14.0f * l.k;
            float delX = prevX - 6.0f * l.k - btnSize;
            float editX = delX - 4.0f * l.k - btnSize;
            float hitBtnY = baseCy + (themeCardH - btnSize) / 2.0f;

            boolean inCard = (passMx >= cx && passMx <= cx + l.colW && passMy >= baseCy && passMy <= baseCy + themeCardH && passMy >= clipTop && passMy <= clipBottom);
            boolean editHov = inCard && theme.isCustom() && (passMx >= editX && passMx <= editX + btnSize && passMy >= hitBtnY && passMy <= hitBtnY + btnSize);
            boolean delHov = inCard && theme.isCustom() && (passMx >= delX && passMx <= delX + btnSize && passMy >= hitBtnY && passMy <= hitBtnY + btnSize);
            boolean buttonHov = editHov || delHov;
            boolean hovered = inCard && !buttonHov;

            float hov = animValue("thov_" + theme.getId(), hovered ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
            float btnAnyHov = animValue("th_btnhov_" + theme.getId(), buttonHov ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
            float cardLift = hov * 2.0f * l.k;
            float drawCy = cy - cardLift;

            boolean isCurrent = (Theme.current == theme);
            float activeVis = isCurrent ? (1.0f - btnAnyHov) : 0.0f;
            int flowFirst = theme.flowFirst();
            int flowSecond = theme.flowSecond();

            int cardBg = ColorMath.lerp(GuiStyle.BG_CARD, GuiStyle.BG_CARD_HOVER, hov);
            int borderTargetLeft = activeVis > 0.01f
                    ? ColorMath.lerp(ColorMath.multiplyAlpha(flowFirst, 0.55f), flowFirst, activeVis)
                    : ColorMath.multiplyAlpha(flowFirst, 0.55f);
            int borderTargetRight = activeVis > 0.01f
                    ? ColorMath.lerp(ColorMath.multiplyAlpha(flowSecond, 0.55f), flowSecond, activeVis)
                    : ColorMath.multiplyAlpha(flowSecond, 0.55f);
            float borderMix = Math.max(activeVis, hov);
            int cardBorderLeft = ColorMath.lerp(GuiStyle.BORDER_CARD, borderTargetLeft, borderMix);
            int cardBorderRight = ColorMath.lerp(GuiStyle.BORDER_CARD, borderTargetRight, borderMix);

            DrawRect themeCard = DrawRect.create()
                    .bounds(cx, drawCy, l.colW, themeCardH)
                    .rounding(GuiStyle.CARD_ROUNDING * l.k)
                    .bg(cardBg)
                    .outlineGradientH(isCurrent ? 1.2f : 1.0f, cardBorderLeft, cardBorderRight)
                    .alpha(cardAlpha);

            if (hov > 0.01f || activeVis > 0.01f) {
                int shadowCol = activeVis > 0.01f
                        ? ColorMath.multiplyAlpha(theme.flowMid(), 0.35f * activeVis)
                        : ColorMath.multiplyAlpha(ColorUtil.rgba(0, 0, 0, 64), hov);
                themeCard.shadow(10.0f * l.k, 0.0f, 0.0f, shadowCol);
            }
            themeCard.render(graphics);

            float prevY = drawCy + (themeCardH - prevH) / 2.0f;

            float maxTextX = prevX - 8.0f * l.k;
            if (theme.isCustom()) {
                float btnY = drawCy + (themeCardH - btnSize) / 2.0f;
                maxTextX = editX - 6.0f * l.k;

                float eHov = animValue("th_edit_" + theme.getId(), editHov ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
                if (eHov > 0.01f) {
                    Draw.rect(graphics, editX, btnY, btnSize, btnSize, 3.5f * l.k, ColorMath.multiplyAlpha(ColorUtil.rgba(255, 255, 255, 30), eHov * cardAlpha));
                }
                int editCol = ColorMath.lerp(ColorUtil.rgb(100, 116, 139), flowFirst, eHov);
                Draw.text(graphics, MsdfFonts.ICONS, GuiStyle.GLYPH_BRUSH, editX + 2.5f * l.k, btnY + 2.0f * l.k, 9.5f * l.k, ColorMath.multiplyAlpha(editCol, cardAlpha));

                float dHov = animValue("th_del_" + theme.getId(), delHov ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
                if (dHov > 0.01f) {
                    Draw.rect(graphics, delX, btnY, btnSize, btnSize, 3.5f * l.k, ColorMath.multiplyAlpha(ColorUtil.rgba(239, 68, 68, 51), dHov * cardAlpha));
                }
                int delCol = ColorMath.lerp(ColorUtil.rgb(100, 116, 139), ColorUtil.rgb(248, 113, 113), dHov);
                GuiStyle.drawCloseCross(graphics, delX + btnSize / 2.0f, btnY + btnSize / 2.0f, 2.6f * l.k, 1.2f * l.k, ColorMath.multiplyAlpha(delCol, cardAlpha));
            }

            float maxNameW = Math.max(20.0f * l.k, maxTextX - (cx + 12.0f * l.k));
            String themeName = GuiStyle.truncate(MsdfFonts.SF_MEDIUM, theme.getName(), 10.5f * l.k, maxNameW);

            int col1 = ColorMath.multiplyAlpha(flowFirst, cardAlpha);
            int col2 = ColorMath.multiplyAlpha(flowSecond, cardAlpha);
            if (isCurrent) {
                Text.of(MsdfFonts.SF_MEDIUM, themeName, cx + 12.0f * l.k, drawCy + 10.0f * l.k, 10.5f * l.k)
                        .horizontalGradient(col1, col2)
                        .render(graphics);
            } else {
                int titleCol = ColorMath.lerp(ColorUtil.rgb(226, 232, 240), ColorUtil.WHITE, hov);
                Draw.text(graphics, MsdfFonts.SF_MEDIUM, themeName, cx + 12.0f * l.k, drawCy + 10.0f * l.k, 10.5f * l.k, ColorMath.multiplyAlpha(titleCol, cardAlpha));
            }
            Draw.text(graphics, MsdfFonts.SF_MEDIUM, theme.getHexDescription(), cx + 12.0f * l.k, drawCy + 26.5f * l.k, 8.0f * l.k, ColorMath.multiplyAlpha(ColorUtil.rgb(117, 130, 152), cardAlpha));

            Draw.flowH(graphics, prevX, prevY, prevW, prevH, 4.0f * l.k,
                    ColorMath.multiplyAlpha(theme.getFirstColor(), cardAlpha),
                    ColorMath.multiplyAlpha(theme.getSecondColor(), cardAlpha));
            Draw.border(graphics, prevX, prevY, prevW, prevH, 4.0f * l.k, 0.8f, ColorMath.multiplyAlpha(ColorUtil.rgba(255, 255, 255, 68), cardAlpha));
        }

        int addIdx = themes.size();
        float ap = appear(categoryAge, addIdx);
        float cardAlpha = ap * winAlpha;
        if (cardAlpha > 0.001f) {
            boolean isCol1 = (addIdx % 2 == 0);
            int row = addIdx / 2;
            float cx = isCol1 ? l.col1X : l.col2X;
            float baseCy = l.contentY + row * (themeCardH + 10.0f * l.k) - scrollOffset;
            float drawCy = baseCy + (1.0f - ap) * 12.0f * l.k;
            boolean hovered = (passMx >= cx && passMx <= cx + l.colW && passMy >= baseCy && passMy <= baseCy + themeCardH && passMy >= clipTop && passMy <= clipBottom);
            float hov = animValue("thov_create_new", hovered ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
            drawCy -= hov * 2.0f * l.k;

            int accentPrimary = Theme.current.flowFirst();
            int accentSecondary = Theme.current.flowSecond();
            int cardBg = ColorMath.lerp(GuiStyle.BG_CARD, GuiStyle.BG_CARD_HOVER, hov);
            int borderLeft = ColorMath.lerp(GuiStyle.BORDER_CARD, ColorMath.multiplyAlpha(accentPrimary, 0.55f), hov);
            int borderRight = ColorMath.lerp(GuiStyle.BORDER_CARD, ColorMath.multiplyAlpha(accentSecondary, 0.55f), hov);

            DrawRect createCard = DrawRect.create()
                    .bounds(cx, drawCy, l.colW, themeCardH)
                    .rounding(GuiStyle.CARD_ROUNDING * l.k)
                    .bg(cardBg)
                    .outlineGradientH(1.0f, borderLeft, borderRight)
                    .alpha(cardAlpha);
            if (hov > 0.01f) {
                createCard.shadow(10.0f * l.k, 0.0f, 0.0f, ColorMath.multiplyAlpha(ColorUtil.rgba(0, 0, 0, 64), hov));
            }
            createCard.render(graphics);

            int titleCol = ColorMath.lerp(ColorUtil.rgb(226, 232, 240), ColorUtil.WHITE, hov);
            Draw.text(graphics, MsdfFonts.SF_MEDIUM, Lang.tr("createTheme"), cx + 12.0f * l.k, drawCy + 10.0f * l.k, 10.5f * l.k, ColorMath.multiplyAlpha(titleCol, cardAlpha));
            Draw.text(graphics, MsdfFonts.SF_MEDIUM, Lang.tr("createThemeDesc"), cx + 12.0f * l.k, drawCy + 26.5f * l.k, 8.0f * l.k, ColorMath.multiplyAlpha(ColorUtil.rgb(117, 130, 152), cardAlpha));

            float prevW = 44.0f * l.k;
            float prevH = 16.0f * l.k;
            float prevX = cx + l.colW - 14.0f * l.k - prevW;
            float prevY = drawCy + (themeCardH - prevH) / 2.0f;
            DrawRect.create()
                    .bounds(prevX, prevY, prevW, prevH)
                    .rounding(4.0f * l.k)
                    .bgGradientH(
                            ColorMath.lerp(ColorUtil.rgba(255, 255, 255, 18), ColorMath.multiplyAlpha(accentPrimary, 0.24f), hov),
                            ColorMath.lerp(ColorUtil.rgba(255, 255, 255, 18), ColorMath.multiplyAlpha(accentSecondary, 0.24f), hov)
                    )
                    .outlineGradientH(
                            0.8f,
                            ColorMath.lerp(ColorUtil.rgba(255, 255, 255, 42), accentPrimary, hov),
                            ColorMath.lerp(ColorUtil.rgba(255, 255, 255, 42), accentSecondary, hov)
                    )
                    .alpha(cardAlpha)
                    .render(graphics);

            float plusCx = prevX + prevW * 0.5f;
            float plusCy = prevY + prevH * 0.5f;
            float halfLen = 3.8f * l.k;
            float halfThick = 0.65f * l.k;
            int plusLeft = ColorMath.multiplyAlpha(ColorMath.lerp(ColorUtil.rgb(148, 163, 184), accentPrimary, hov), cardAlpha);
            int plusRight = ColorMath.multiplyAlpha(ColorMath.lerp(ColorUtil.rgb(148, 163, 184), accentSecondary, hov), cardAlpha);
            int plusMid = ColorMath.lerp(plusLeft, plusRight, 0.5f);
            Draw.gradH(graphics, plusCx - halfLen, plusCy - halfThick, halfLen * 2.0f, halfThick * 2.0f, halfThick, plusLeft, plusRight);
            Draw.rect(graphics, plusCx - halfThick, plusCy - halfLen, halfThick * 2.0f, halfLen * 2.0f, halfThick, plusMid);
        }
    }
}
