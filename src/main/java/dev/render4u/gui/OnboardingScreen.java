package dev.render4u.gui;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.blaze3d.platform.InputConstants;
import dev.render4u.Constants;
import dev.render4u.Render4U;
import dev.render4u.config.ConfigManager;
import dev.render4u.render.display.DisplayUtil;
import dev.render4u.render.display.Draw;
import dev.render4u.render.display.batch.DisplayBatcher;
import dev.render4u.render.display.element.DrawRect;
import dev.render4u.render.font.msdf.MsdfFont;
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
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class OnboardingScreen extends Screen {
    private static final float BASE_W = 580.0f;
    private static final float BASE_H = 382.0f;
    private static final int DOC_PAGES = 4;
    private static final long COPY_FEEDBACK_MS = 1500L;
    private static final int BACKDROP_BOTTOM = ColorUtil.rgb(6, 8, 14);
    private static final int BACKDROP_VIGNETTE = ColorUtil.rgba(4, 6, 11, 96);
    private static final int SYNTAX_STRING = ColorUtil.rgb(134, 239, 172);
    private static final int SYNTAX_ANNOTATION = ColorUtil.rgb(251, 191, 36);
    private static final int CODE_TEXT_DIM = ColorUtil.rgb(198, 210, 230);
    private static final int CARD_BORDER_DIM = ColorUtil.rgba(45, 56, 77, 45);
    private static final int DEMO_CARD_IDLE = ColorUtil.rgba(22, 27, 42, 220);
    private static final int DEMO_CARD_ACTIVE = ColorUtil.rgba(28, 35, 56, 235);
    private static final int DEMO_BORDER_IDLE = ColorUtil.rgba(45, 56, 77, 80);
    private static final int DOT_INACTIVE = ColorUtil.rgba(255, 255, 255, 42);
    private static final int MINI_SLIDER_TRACK = ColorUtil.rgb(34, 34, 46);
    private static final int FLAG_WHITE = ColorUtil.rgb(248, 250, 252);
    private static final int FLAG_RU_BLUE = ColorUtil.rgb(0, 57, 166);
    private static final int FLAG_RU_RED = ColorUtil.rgb(213, 43, 30);
    private static final int FLAG_US_RED = ColorUtil.rgb(185, 34, 52);
    private static final int FLAG_US_BLUE = ColorUtil.rgb(46, 59, 114);
    private static final Set<String> CODE_KEYWORDS = Set.of("public", "class", "extends", "new", "super", "void", "true", "false", "return");
    private static final Set<String> CODE_TYPES = Set.of("Module", "BooleanSetting", "Category", "EventDisplay", "EventRender3D", "DrawRect", "ColorUtil", "Text", "MsdfFonts", "Render2D", "Render3D", "Vector2f", "Theme");
    private static final String DOCS_RESOURCE = "/assets/" + Constants.getModId() + "/onboarding_docs.json";
    private static final Map<String, String[]> CODE_SLIDES = loadCodeSlides();

    private static Map<String, String[]> loadCodeSlides() {
        try (InputStream in = OnboardingScreen.class.getResourceAsStream(DOCS_RESOURCE)) {
            if (in != null) {
                Type type = new TypeToken<Map<String, String[]>>() {}.getType();
                Map<String, String[]> loaded = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), type);
                if (loaded != null) {
                    return Collections.unmodifiableMap(loaded);
                }
            }
        } catch (Exception e) {
            Render4U.LOGGER.warn("Failed to load onboarding_docs.json", e);
        }
        return Collections.emptyMap();
    }

    private static boolean openedThisSession = false;

    private final @Nullable Screen parent;
    private final Map<String, Float> anims = new HashMap<>();
    private final long[] pageEnteredAt = new long[DOC_PAGES + 1];

    private int stage = 0;
    private float stageAnim = 0.0f;
    private float openProgress = 0.0f;
    private boolean closing = false;
    private long lastFrameTime = 0;
    private long copiedAt = 0;
    private int copiedStage = -1;
    private @Nullable Boolean demoModuleActive = null;
    private int demoBlurStyle = 0;

    public OnboardingScreen(@Nullable Screen parent) {
        super(Component.literal(Constants.getName()));
        this.parent = parent;
        openedThisSession = true;
        long now = System.currentTimeMillis();
        for (int i = 0; i < pageEnteredAt.length; i++) {
            pageEnteredAt[i] = now;
        }
    }

    public static boolean isOpenedThisSession() {
        return openedThisSession;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
    }

    private float getScale() {
        float fit = Math.min(((float) this.width - 28.0f) / BASE_W, ((float) this.height - 28.0f) / BASE_H);
        return Math.max(0.45f, Math.min(1.05f, fit));
    }

    private void goToStage(int target) {
        int clamped = Math.max(0, Math.min(DOC_PAGES, target));
        if (clamped != stage) {
            stage = clamped;
            pageEnteredAt[stage] = System.currentTimeMillis();
        }
    }

    private float animValue(String key, float target, float dt, float speed) {
        return AnimUtil.track(anims, key, target, dt, speed);
    }

    private float appearBlock(float pageAge, int index) {
        return AnimUtil.stagger(pageAge, index, 0.065f, 0.30f);
    }

    private void finishOnboarding() {
        if (closing) return;
        ConfigManager.setOnboardingCompleted(true);
        ConfigManager.save();
        closing = true;
    }

    private void returnToParent() {
        if (minecraft == null) return;
        if (minecraft.gui != null) {
            minecraft.gui.setScreen(parent);
        } else {
            minecraft.setScreenAndShow(parent);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (closing) return false;
        int key = event.key();
        if (key == InputConstants.KEY_ESCAPE) {
            finishOnboarding();
            return true;
        }
        if (key == InputConstants.KEY_RIGHT || key == InputConstants.KEY_RETURN || key == InputConstants.KEY_SPACE) {
            if (stage < DOC_PAGES) {
                goToStage(stage + 1);
            } else {
                finishOnboarding();
            }
            return true;
        }
        if ((key == InputConstants.KEY_LEFT || key == InputConstants.KEY_BACKSPACE) && stage > 0) {
            goToStage(stage - 1);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (closing) return false;
        int button = event.button();
        if (button != InputConstants.MOUSE_BUTTON_LEFT && button != 0) {
            return super.mouseClicked(event, doubleClick);
        }

        float mx = (float) event.x();
        float my = (float) event.y();
        float k = getScale();
        float winW = BASE_W * k;
        float winH = BASE_H * k;
        float winX = ((float) this.width - winW) * 0.5f;
        float winY = ((float) this.height - winH) * 0.5f;
        float pad = 22.0f * k;

        float[] skipRect = skipButtonBounds(winX, winY, winW, pad, k);
        if (GuiStyle.isHovered(skipRect[0], skipRect[1], skipRect[2], skipRect[3], mx, my)) {
            finishOnboarding();
            return true;
        }

        float btnH = 26.0f * k;
        float footerY = winY + winH - pad - btnH;

        if (stage == 0) {
            float[] ruCard = langCardBounds(winX, winY, winW, winH, k, true);
            float[] enCard = langCardBounds(winX, winY, winW, winH, k, false);
            if (GuiStyle.isHovered(ruCard[0], ruCard[1], ruCard[2], ruCard[3], mx, my)) {
                Lang.setLanguage(Lang.RU);
                ConfigManager.save();
                if (doubleClick) {
                    goToStage(1);
                }
                return true;
            }
            if (GuiStyle.isHovered(enCard[0], enCard[1], enCard[2], enCard[3], mx, my)) {
                Lang.setLanguage(Lang.EN);
                ConfigManager.save();
                if (doubleClick) {
                    goToStage(1);
                }
                return true;
            }

            String nextLbl = Lang.tr("onboarding.continue");
            float nextBtnW = Math.max(102.0f * k, MsdfFonts.SF_SEMIBOLD.width(nextLbl, 9.5f * k) + 28.0f * k);
            if (GuiStyle.isHovered(winX + winW - pad - nextBtnW, footerY, nextBtnW, btnH, mx, my)) {
                goToStage(1);
                return true;
            }
        } else {
            String backLbl = "< " + Lang.tr("onboarding.back");
            float backBtnW = Math.max(82.0f * k, MsdfFonts.SF_MEDIUM.width(backLbl, 9.5f * k) + 22.0f * k);
            if (GuiStyle.isHovered(winX + pad, footerY, backBtnW, btnH, mx, my)) {
                goToStage(stage - 1);
                return true;
            }

            String nextLbl = Lang.tr(stage < DOC_PAGES ? "onboarding.next" : "onboarding.finish") + (stage < DOC_PAGES ? " >" : "");
            float nextBtnW = Math.max(102.0f * k, MsdfFonts.SF_SEMIBOLD.width(nextLbl, 9.5f * k) + 28.0f * k);
            if (GuiStyle.isHovered(winX + winW - pad - nextBtnW, footerY, nextBtnW, btnH, mx, my)) {
                if (stage < DOC_PAGES) {
                    goToStage(stage + 1);
                } else {
                    finishOnboarding();
                }
                return true;
            }

            float dotsTotalW = (DOC_PAGES - 1) * 14.0f * k + 18.0f * k;
            float dotCurX = winX + (winW - dotsTotalW) * 0.5f;
            for (int p = 1; p <= DOC_PAGES; p++) {
                float dotW = (p == stage ? 18.0f : 6.0f) * k;
                if (GuiStyle.isHovered(dotCurX - 4.0f * k, footerY, dotW + 8.0f * k, btnH, mx, my)) {
                    goToStage(p);
                    return true;
                }
                dotCurX += dotW + 8.0f * k;
            }

            if (stage >= 2) {
                float contentX = winX + pad;
                float contentY = winY + 62.0f * k;
                float contentW = winW - pad * 2.0f;
                float contentH = footerY - contentY - 12.0f * k;
                float bodyY = contentY + 40.0f * k;
                float bodyH = contentH - 42.0f * k;
                float splitGap = 12.0f * k;
                float leftW = contentW * 0.59f;
                float rightX = contentX + leftW + splitGap;
                float rightW = contentW - leftW - splitGap;

                String[] codeLines = CODE_SLIDES.getOrDefault(Integer.toString(stage), new String[0]);
                float[] codeBox = docCodeBounds(docParagraphs(stage), codeLines, contentX, bodyY, leftW, bodyH, k);
                if (codeBox != null) {
                    boolean isCopied = copiedStage == stage && System.currentTimeMillis() - copiedAt < COPY_FEEDBACK_MS;
                    float[] copyBtn = copyButtonBounds(codeBox, isCopied, k);
                    if (GuiStyle.isHovered(copyBtn[0], copyBtn[1], copyBtn[2], copyBtn[3], mx, my)) {
                        KeyUtil.setClipboard(String.join("\n", codeLines));
                        copiedAt = System.currentTimeMillis();
                        copiedStage = stage;
                        return true;
                    }
                }

                if (GuiStyle.isHovered(rightX, bodyY, rightW, bodyH, mx, my)) {
                    if (stage == 2) {
                        boolean cur = demoModuleActive != null ? demoModuleActive : (System.currentTimeMillis() % 3200L) < 1600L;
                        demoModuleActive = !cur;
                        return true;
                    }
                    if (stage == 3) {
                        demoBlurStyle = (demoBlurStyle + 1) % 3;
                        return true;
                    }
                }
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        long now = System.currentTimeMillis();
        float dt = AnimUtil.deltaSeconds(lastFrameTime, now);
        lastFrameTime = now;

        float targetOpen = closing ? 0.0f : 1.0f;
        openProgress = AnimUtil.approach(openProgress, targetOpen, dt, 14.0f, 0.002f);
        if (closing && openProgress <= 0.01f) {
            returnToParent();
            return;
        }

        stageAnim = AnimUtil.approach(stageAnim, stage, dt, 11.0f, 0.002f);

        float easeOpen = AnimUtil.easeOutCubic(openProgress);
        if (easeOpen <= 0.005f) return;

        float mx = (float) graphics.mouseX();
        float my = (float) graphics.mouseY();
        float k = getScale() * (0.94f + 0.06f * easeOpen);
        float winW = BASE_W * k;
        float winH = BASE_H * k;
        float winX = ((float) this.width - winW) * 0.5f;
        float winY = ((float) this.height - winH) * 0.5f + (1.0f - easeOpen) * 14.0f * k;
        float pad = 22.0f * k;

        int accent = Theme.current.flowFirst();
        int accentSecond = Theme.current.flowSecond();

        DisplayBatcher.begin(graphics);
        try {
            renderBackdropMotion(graphics, winX, winY, winW, winH, mx, my, k, easeOpen, now, accent, accentSecond);

            DrawRect.create()
                    .bounds(winX, winY, winW, winH)
                    .rounding(14.0f * k)
                    .bg(GuiStyle.BG_PANEL_GLASS)
                    .blur(2)
                    .glass(true)
                    .shadow(28.0f * k, 0.0f, 8.0f * k, GuiStyle.SHADOW_DARK)
                    .outlineGradientH(1.0f, ColorMath.multiplyAlpha(accent, 0.45f), ColorMath.multiplyAlpha(accentSecond, 0.45f))
                    .alpha(easeOpen)
                    .render(graphics);

            renderHeader(graphics, winX, winY, winW, pad, k, easeOpen, mx, my, dt, accent, accentSecond);

            float sepY = winY + 50.0f * k;
            float sepW = winW - pad * 2.0f;
            Draw.rect(graphics, winX + pad, sepY, sepW, 1.0f, 0.5f,
                    ColorMath.multiplyAlpha(GuiStyle.BORDER_SUBTLE, easeOpen));
            float progRatio = Math.clamp(stageAnim / (float) DOC_PAGES, 0.0f, 1.0f);
            if (progRatio > 0.005f) {
                Draw.gradH(graphics, winX + pad, sepY - 0.25f, sepW * progRatio, 1.5f, 0.75f,
                        ColorMath.multiplyAlpha(accent, 0.9f * easeOpen),
                        ColorMath.multiplyAlpha(accentSecond, 0.9f * easeOpen));
            }

            float contentX = winX + pad;
            float contentY = winY + 62.0f * k;
            float contentW = winW - pad * 2.0f;
            float btnH = 26.0f * k;
            float footerY = winY + winH - pad - btnH;
            float contentH = footerY - contentY - 12.0f * k;

            DisplayUtil.enableScissor(graphics, winX, contentY, winW, contentH);
            for (int p = 0; p <= DOC_PAGES; p++) {
                float dist = p - stageAnim;
                if (Math.abs(dist) >= 0.99f) continue;
                float pageAlpha = easeOpen * (1.0f - Math.abs(dist));
                float pageOffsetX = dist * winW * 0.22f;
                float pageAge = (now - pageEnteredAt[p]) / 1000.0f;
                if (p == 0) {
                    renderLanguagePage(graphics, winX + pageOffsetX, winY, winW, winH, k, pageAlpha, pageAge, mx, my, dt, now, accent, accentSecond);
                } else {
                    renderDocPage(graphics, p, contentX + pageOffsetX, contentY, contentW, contentH, k, pageAlpha, pageAge, mx, my, dt, now, accent, accentSecond);
                }
            }
            DisplayUtil.disableScissor(graphics);

            renderFooter(graphics, winX, winY, winW, winH, pad, footerY, btnH, k, easeOpen, mx, my, dt, accent, accentSecond);
        } finally {
            DisplayBatcher.end();
        }
    }

    private static float wrapDeg(float deg) {
        float m = deg % 360.0f;
        return m < 0.0f ? m + 360.0f : m;
    }

    private void renderBackdropMotion(GuiGraphicsExtractor g, float winX, float winY, float winW, float winH,
                                      float mx, float my, float k, float a, long now, int accent, int accentSecond) {
        float w = (float) this.width;
        float h = (float) this.height;
        int topBg = ColorMath.lerp(GuiStyle.BG_WINDOW, accent, 0.08f);
        int botBg = ColorMath.lerp(BACKDROP_BOTTOM, accentSecond, 0.08f);
        Draw.gradV(g, 0, 0, w, h, 0, ColorMath.multiplyAlpha(topBg, a), ColorMath.multiplyAlpha(botBg, a));

        float parX = (mx - w * 0.5f) * 0.025f;
        float parY = (my - h * 0.5f) * 0.025f;
        double t = now / 2600.0;

        float orbSize = 210.0f * k;
        float orbBlur = Math.min(62.0f, 58.0f * k);
        float g1x = winX + winW * 0.14f + (float) Math.sin(t) * 32.0f * k - parX - orbSize * 0.5f;
        float g1y = winY + winH * 0.22f + (float) Math.cos(t * 0.85) * 20.0f * k - parY - orbSize * 0.5f;
        float g2x = winX + winW * 0.86f + (float) Math.cos(t * 0.9) * 32.0f * k + parX - orbSize * 0.5f;
        float g2y = winY + winH * 0.78f + (float) Math.sin(t * 0.75) * 20.0f * k + parY - orbSize * 0.5f;
        float g3x = w * 0.50f + (float) Math.sin(t * 0.55) * 44.0f * k - parX * 0.5f - orbSize * 0.5f;
        float g3y = h * 0.50f + (float) Math.cos(t * 0.65) * 26.0f * k - parY * 0.5f - orbSize * 0.5f;

        Draw.glow(g, g1x, g1y, orbSize, orbSize, orbSize * 0.5f, orbBlur, 0.0f,
                ColorMath.multiplyAlpha(accent, 0.18f * a));
        Draw.glow(g, g2x, g2y, orbSize, orbSize, orbSize * 0.5f, orbBlur, 0.0f,
                ColorMath.multiplyAlpha(accentSecond, 0.18f * a));
        Draw.glow(g, g3x, g3y, orbSize, orbSize, orbSize * 0.5f, orbBlur, 0.0f,
                ColorMath.multiplyAlpha(Theme.current.flowMid(), 0.10f * a));

        float gridStep = Math.max(34.0f, 46.0f * k);
        float offsetX = (parX * 0.45f) % gridStep;
        float offsetY = (parY * 0.45f) % gridStep;
        float mouseReach = 140.0f * k;
        for (float gx = -gridStep + offsetX; gx < w + gridStep; gx += gridStep) {
            for (float gy = -gridStep + offsetY; gy < h + gridStep; gy += gridStep) {
                float wave = 0.5f + 0.5f * (float) Math.sin(gx * 0.010 - t * 1.15 + gy * 0.008);
                float dist = (float) Math.hypot(gx - mx, gy - my);
                float mouseBoost = Math.max(0.0f, 1.0f - dist / mouseReach);
                float dotAlpha = (0.032f + 0.055f * wave + 0.105f * mouseBoost) * a;
                int dotCol = ColorMath.lerp(accent, accentSecond, Math.clamp(gx / Math.max(1.0f, w), 0.0f, 1.0f));
                Draw.circle(g, gx, gy, (0.9f + 0.45f * mouseBoost) * k, ColorMath.multiplyAlpha(dotCol, dotAlpha));
            }
        }

        float cx = winX + winW * 0.5f - parX * 0.35f;
        float cy = winY + winH * 0.5f - parY * 0.35f;
        float phaseDeg = stageAnim * 24.0f;
        drawOrbitalPair(g, cx, cy, 250.0f * k, 1.25f * k, (float) (t * 22.0) + phaseDeg,
                92.0f, 68.0f, accent, accentSecond, 0.14f * a, 0.28f * a, 2.2f * k);
        drawOrbitalPair(g, cx, cy, 305.0f * k, 1.0f * k, (float) (-t * 15.0) - phaseDeg * 0.7f + 40.0f,
                76.0f, 58.0f, accentSecond, accent, 0.10f * a, 0.24f * a, 1.9f * k);

        float vigH = h * 0.18f;
        int vigColor = ColorMath.multiplyAlpha(BACKDROP_VIGNETTE, a);
        Draw.gradV(g, 0, 0, w, vigH, 0, vigColor, ColorUtil.TRANSPARENT);
        Draw.gradV(g, 0, h - vigH, w, vigH, 0, ColorUtil.TRANSPARENT, vigColor);
    }

    private static void drawOrbitalPair(GuiGraphicsExtractor g, float cx, float cy, float radius, float thickness,
                                        float baseDeg, float spanMain, float spanOpp,
                                        int colMain, int colOpp, float arcAlpha, float dotAlpha, float dotRadius) {
        float aStart = wrapDeg(baseDeg);
        float aEnd = wrapDeg(aStart + spanMain);
        float oppStart = wrapDeg(aStart + 180.0f);
        float oppEnd = wrapDeg(oppStart + spanOpp);
        Draw.circleArc(g, cx, cy, radius, thickness, aStart, aEnd, ColorMath.multiplyAlpha(colMain, arcAlpha));
        Draw.circleArc(g, cx, cy, radius, thickness, oppStart, oppEnd, ColorMath.multiplyAlpha(colOpp, arcAlpha * 0.85f));
        double tipRad = Math.toRadians(aEnd);
        float midR = radius - thickness * 0.5f;
        Draw.circle(g, cx + (float) Math.cos(tipRad) * midR, cy + (float) Math.sin(tipRad) * midR,
                dotRadius, ColorMath.multiplyAlpha(colMain, dotAlpha));
    }

    private float[] skipButtonBounds(float winX, float winY, float winW, float pad, float k) {
        String label = Lang.tr(stage == 0 ? "onboarding.skipDual" : "onboarding.skip");
        float w = MsdfFonts.SF_MEDIUM.width(label, 8.8f * k) + 16.0f * k;
        float h = 20.0f * k;
        return new float[]{winX + winW - pad - w, winY + 16.0f * k, w, h};
    }

    private void renderHeader(GuiGraphicsExtractor g, float winX, float winY, float winW, float pad,
                              float k, float a, float mx, float my, float dt, int accent, int accentSecond) {
        float logoX = winX + pad;
        float logoY = winY + 14.0f * k;
        float logoSize = 24.0f * k;
        Text.of(MsdfFonts.LOGO, GuiStyle.GLYPH_LOGO, logoX, logoY, logoSize)
                .horizontalGradient(ColorMath.multiplyAlpha(accent, a), ColorMath.multiplyAlpha(accentSecond, a))
                .render(g);
        Draw.text(g, MsdfFonts.SF_BOLD, Constants.getName(), logoX + logoSize + 4.0f * k, winY + 16.0f * k, 11.5f * k,
                ColorMath.multiplyAlpha(ColorUtil.WHITE, a));
        Draw.text(g, MsdfFonts.SF_MEDIUM, "v" + Constants.getVersion(), logoX + logoSize + 4.0f * k, winY + 28.0f * k, 8.0f * k,
                ColorMath.multiplyAlpha(GuiStyle.TEXT_DIM, a));

        float[] sb = skipButtonBounds(winX, winY, winW, pad, k);
        boolean hov = GuiStyle.isHovered(sb[0], sb[1], sb[2], sb[3], mx, my);
        float shv = animValue("onb_skip_top", hov ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
        DrawRect.create()
                .bounds(sb[0], sb[1], sb[2], sb[3])
                .rounding(5.0f * k)
                .bg(ColorMath.lerp(GuiStyle.BG_CHIP, GuiStyle.BG_CHIP_HOVER, shv))
                .outline(0.8f, ColorMath.lerp(GuiStyle.BORDER_SUBTLE, GuiStyle.BORDER_HOVER, shv))
                .alpha(a)
                .render(g);
        String label = Lang.tr(stage == 0 ? "onboarding.skipDual" : "onboarding.skip");
        int textCol = ColorMath.lerp(GuiStyle.TEXT_MUTED, ColorUtil.WHITE, shv);
        Draw.text(g, MsdfFonts.SF_MEDIUM, label, sb[0] + 8.0f * k, sb[1] + 5.0f * k, 8.8f * k, ColorMath.multiplyAlpha(textCol, a));
    }

    private float[] langCardBounds(float winX, float winY, float winW, float winH, float k, boolean ru) {
        float cardW = 228.0f * k;
        float cardH = 136.0f * k;
        float gap = 18.0f * k;
        float startX = winX + (winW - (cardW * 2.0f + gap)) * 0.5f;
        float cardY = winY + 138.0f * k;
        float cardX = ru ? startX : startX + cardW + gap;
        return new float[]{cardX, cardY, cardW, cardH};
    }

    private void renderLanguagePage(GuiGraphicsExtractor g, float winX, float winY, float winW, float winH,
                                    float k, float a, float pageAge, float mx, float my, float dt, long now,
                                    int accent, int accentSecond) {
        float apTitle = appearBlock(pageAge, 0);
        float apSub = appearBlock(pageAge, 1);
        float apCards = appearBlock(pageAge, 2);

        String title = Lang.tr("onboarding.langTitle");
        float tw = MsdfFonts.SF_SEMIBOLD.width(title, 15.0f * k);
        Draw.text(g, MsdfFonts.SF_SEMIBOLD, title, winX + (winW - tw) * 0.5f, winY + (88.0f - 10.0f * apTitle) * k, 15.0f * k,
                ColorMath.multiplyAlpha(ColorUtil.WHITE, a * apTitle));

        String sub = Lang.tr("onboarding.langSubtitle");
        float sw = MsdfFonts.SF_MEDIUM.width(sub, 9.2f * k);
        Draw.text(g, MsdfFonts.SF_MEDIUM, sub, winX + (winW - sw) * 0.5f, winY + (110.0f - 8.0f * apSub) * k, 9.2f * k,
                ColorMath.multiplyAlpha(GuiStyle.TEXT_MUTED, a * apSub));

        float[] ruB = langCardBounds(winX, winY, winW, winH, k, true);
        float[] enB = langCardBounds(winX, winY, winW, winH, k, false);
        ruB[1] += (1.0f - apCards) * 12.0f * k;
        enB[1] += (1.0f - apCards) * 12.0f * k;
        renderLangCard(g, true, ruB, k, a * apCards, mx, my, dt, now, accent, accentSecond);
        renderLangCard(g, false, enB, k, a * apCards, mx, my, dt, now, accent, accentSecond);
    }

    private void renderLangCard(GuiGraphicsExtractor g, boolean ru, float[] b, float k, float a,
                                float mx, float my, float dt, long now, int accent, int accentSecond) {
        boolean selected = (ru && Lang.current == Lang.RU) || (!ru && Lang.current == Lang.EN);
        boolean hovered = stage == 0 && GuiStyle.isHovered(b[0], b[1], b[2], b[3], mx, my);
        float hov = animValue("onb_lc_h_" + (ru ? "ru" : "en"), hovered ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
        float sel = animValue("onb_lc_s_" + (ru ? "ru" : "en"), selected ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);

        float bob = selected ? (float) Math.sin(now / 700.0) * 1.4f * k : 0.0f;
        float drawY = b[1] - hov * 2.5f * k + bob;
        int bg = ColorMath.lerp(GuiStyle.BG_ELEVATED, GuiStyle.BG_ELEVATED_HOVER, Math.max(hov, sel * 0.7f));
        float mix = Math.max(sel, hov * 0.65f);
        int borderLeft = ColorMath.lerp(CARD_BORDER_DIM, accent, mix);
        int borderRight = ColorMath.lerp(CARD_BORDER_DIM, accentSecond, mix);

        DrawRect card = DrawRect.create()
                .bounds(b[0], drawY, b[2], b[3])
                .rounding(10.0f * k)
                .bg(bg)
                .outlineGradientH(selected ? 1.2f : 1.0f, borderLeft, borderRight)
                .alpha(a);
        if (sel > 0.05f) {
            card.shadow(14.0f * k, 0.0f, 2.0f * k, ColorMath.multiplyAlpha(Theme.current.flowMid(), 0.30f * sel));
        }
        card.render(g);

        float flagW = 54.0f * k;
        float flagH = 34.0f * k;
        float flagX = b[0] + (b[2] - flagW) * 0.5f;
        float flagY = drawY + 22.0f * k;
        if (ru) {
            drawRuFlag(g, flagX, flagY, flagW, flagH, k, a);
        } else {
            drawUsFlag(g, flagX, flagY, flagW, flagH, k, a);
        }

        String name = Lang.tr(ru ? "onboarding.langRuTitle" : "onboarding.langEnTitle");
        String desc = Lang.tr(ru ? "onboarding.langRuDesc" : "onboarding.langEnDesc");
        float nw = MsdfFonts.SF_SEMIBOLD.width(name, 12.0f * k);
        float dw = MsdfFonts.SF_MEDIUM.width(desc, 8.2f * k);
        if (selected) {
            Text.of(MsdfFonts.SF_SEMIBOLD, name, b[0] + (b[2] - nw) * 0.5f, drawY + 69.0f * k, 12.0f * k)
                    .horizontalGradient(ColorMath.multiplyAlpha(accent, a), ColorMath.multiplyAlpha(accentSecond, a))
                    .render(g);
        } else {
            Draw.text(g, MsdfFonts.SF_SEMIBOLD, name, b[0] + (b[2] - nw) * 0.5f, drawY + 69.0f * k, 12.0f * k,
                    ColorMath.multiplyAlpha(ColorUtil.WHITE, a));
        }
        Draw.text(g, MsdfFonts.SF_MEDIUM, desc, b[0] + (b[2] - dw) * 0.5f, drawY + 89.0f * k, 8.2f * k,
                ColorMath.multiplyAlpha(GuiStyle.TEXT_MUTED, a));
    }

    private void drawRuFlag(GuiGraphicsExtractor g, float x, float y, float w, float h, float k, float a) {
        float stripeH = h / 3.0f;
        Draw.rect(g, x, y, w, h, 3.0f * k, ColorMath.multiplyAlpha(FLAG_RU_BLUE, a));
        Draw.rect(g, x, y, w, stripeH + 1.0f, 3.0f * k, ColorMath.multiplyAlpha(FLAG_WHITE, a));
        Draw.rect(g, x, y + stripeH - 0.5f, w, stripeH + 1.0f, 0.0f, ColorMath.multiplyAlpha(FLAG_RU_BLUE, a));
        Draw.rect(g, x, y + stripeH * 2.0f - 0.5f, w, stripeH + 0.5f, 3.0f * k, ColorMath.multiplyAlpha(FLAG_RU_RED, a));
        Draw.rect(g, x, y + stripeH * 2.0f, w, stripeH * 0.45f, 0.0f, ColorMath.multiplyAlpha(FLAG_RU_RED, a));
        Draw.border(g, x, y, w, h, 3.0f * k, 1.0f, ColorMath.multiplyAlpha(GuiStyle.BORDER_BRIGHT, a));
    }

    private void drawUsFlag(GuiGraphicsExtractor g, float x, float y, float w, float h, float k, float a) {
        int red = ColorMath.multiplyAlpha(FLAG_US_RED, a);
        int white = ColorMath.multiplyAlpha(FLAG_WHITE, a);
        int blue = ColorMath.multiplyAlpha(FLAG_US_BLUE, a);

        Draw.rect(g, x, y, w, h, 3.0f * k, red);
        int stripes = 7;
        float sh = h / stripes;
        for (int i = 0; i < stripes; i++) {
            if (i % 2 == 1) {
                Draw.rect(g, x, y + i * sh, w, sh, 0.0f, white);
            }
        }
        float cantonW = w * 0.44f;
        float cantonH = sh * 4.0f;
        Draw.rect(g, x, y, cantonW, cantonH, 2.0f * k, blue);
        Draw.rect(g, x + cantonW * 0.4f, y, cantonW * 0.6f, cantonH, 0.0f, blue);
        Draw.rect(g, x, y + cantonH * 0.4f, cantonW, cantonH * 0.6f, 0.0f, blue);

        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 4; c++) {
                float sx = x + cantonW * (0.20f + c * 0.20f);
                float sy = y + cantonH * (0.24f + r * 0.26f);
                Draw.circle(g, sx, sy, 0.95f * k, white);
            }
        }
        Draw.border(g, x, y, w, h, 3.0f * k, 1.0f, ColorMath.multiplyAlpha(GuiStyle.BORDER_BRIGHT, a));
    }

    private String[] docParagraphs(int page) {
        return new String[]{
                Lang.tr("onboarding.doc" + page + ".p1"),
                Lang.tr("onboarding.doc" + page + ".p2"),
                Lang.tr("onboarding.doc" + page + ".p3")
        };
    }

    private float @Nullable [] docCodeBounds(String[] paragraphs, String[] codeLines, float x, float y, float w, float h, float k) {
        float curY = y;
        for (String paragraph : paragraphs) {
            List<String> wrapped = wrapLines(MsdfFonts.SF_MEDIUM, paragraph, 8.2f * k, w - 12.0f * k);
            curY += wrapped.size() * 10.6f * k + 4.5f * k;
        }
        float codeY = Math.max(curY + 4.0f * k, y + h - (codeLines.length * 10.5f + 16.0f) * k);
        float codeH = Math.min(y + h - codeY, (codeLines.length * 10.5f + 14.0f) * k);
        if (codeH < 30.0f * k) return null;
        return new float[]{x, codeY, w, codeH};
    }

    private static float[] copyButtonBounds(float[] codeBox, boolean copied, float k) {
        String lbl = Lang.tr(copied ? "onboarding.copied" : "onboarding.copy");
        float bw = MsdfFonts.SF_MEDIUM.width(lbl, 7.2f * k) + 12.0f * k;
        float bh = 14.0f * k;
        return new float[]{codeBox[0] + codeBox[2] - bw - 5.0f * k, codeBox[1] + 5.0f * k, bw, bh};
    }

    private void renderDocPage(GuiGraphicsExtractor g, int page, float x, float y, float w, float h,
                               float k, float a, float pageAge, float mx, float my, float dt, long now,
                               int accent, int accentSecond) {
        float apHead = appearBlock(pageAge, 0);
        String stepStr = "0" + page + " / 0" + DOC_PAGES;
        float badgeW = MsdfFonts.SF_SEMIBOLD.width(stepStr, 8.2f * k) + 12.0f * k;
        float headY = y + (1.0f - apHead) * 6.0f * k;
        Draw.gradH(g, x, headY, badgeW, 15.0f * k, 4.0f * k,
                ColorMath.multiplyAlpha(accent, 0.22f * a * apHead),
                ColorMath.multiplyAlpha(accentSecond, 0.22f * a * apHead));
        Draw.borderH(g, x, headY, badgeW, 15.0f * k, 4.0f * k, 0.8f,
                ColorMath.multiplyAlpha(accent, 0.65f * a * apHead),
                ColorMath.multiplyAlpha(accentSecond, 0.65f * a * apHead));
        Text.of(MsdfFonts.SF_SEMIBOLD, stepStr, x + 6.0f * k, headY + 3.5f * k, 8.2f * k)
                .horizontalGradient(ColorMath.multiplyAlpha(accent, a * apHead), ColorMath.multiplyAlpha(accentSecond, a * apHead))
                .render(g);

        String title = Lang.tr("onboarding.doc" + page + ".title");
        String subtitle = Lang.tr("onboarding.doc" + page + ".subtitle");
        Draw.text(g, MsdfFonts.SF_SEMIBOLD, title, x + badgeW + 10.0f * k, headY + 0.5f * k, 13.5f * k,
                ColorMath.multiplyAlpha(ColorUtil.WHITE, a * apHead));
        Draw.text(g, MsdfFonts.SF_MEDIUM, subtitle, x, headY + 22.0f * k, 8.8f * k,
                ColorMath.multiplyAlpha(GuiStyle.TEXT_MUTED, a * apHead));

        float bodyY = y + 40.0f * k;
        float bodyH = h - 42.0f * k;
        if (page == 1) {
            renderOverviewGrid(g, x, bodyY, w, bodyH, k, a, pageAge, now, accent, accentSecond);
        } else {
            String[] lines = docParagraphs(page);
            String[] code = CODE_SLIDES.getOrDefault(Integer.toString(page), new String[0]);
            float splitGap = 12.0f * k;
            float leftW = w * 0.59f;
            float rightX = x + leftW + splitGap;
            float rightW = w - leftW - splitGap;
            renderApiDocSlide(g, page, lines, code, x, bodyY, leftW, bodyH, k, a, pageAge, mx, my, dt, now, accent, accentSecond);
            renderStageShowcase(g, page, rightX, bodyY, rightW, bodyH, k, a * appearBlock(pageAge, 2), mx, my, dt, now, accent, accentSecond);
        }
    }

    private void renderOverviewGrid(GuiGraphicsExtractor g, float x, float y, float w, float h,
                                    float k, float a, float pageAge, long now, int accent, int accentSecond) {
        float gap = 10.0f * k;
        float boxW = (w - gap) * 0.5f;
        float boxH = (h - gap) * 0.5f;
        for (int i = 0; i < 4; i++) {
            float ap = appearBlock(pageAge, i + 1);
            if (ap <= 0.01f) continue;
            float bx = x + (i % 2) * (boxW + gap);
            float by = y + (i / 2) * (boxH + gap) + (1.0f - ap) * 10.0f * k;
            float ba = a * ap;

            DrawRect.create()
                    .bounds(bx, by, boxW, boxH)
                    .rounding(8.0f * k)
                    .bg(GuiStyle.BG_ELEVATED)
                    .outlineGradientH(0.8f, ColorMath.multiplyAlpha(accent, 0.30f), ColorMath.multiplyAlpha(accentSecond, 0.30f))
                    .alpha(ba)
                    .render(g);

            int idx = i + 1;
            String bTitle = Lang.tr("onboarding.doc1.b" + idx + ".title");
            String bBody = Lang.tr("onboarding.doc1.b" + idx + ".body");
            Text.of(MsdfFonts.SF_SEMIBOLD, bTitle, bx + 12.0f * k, by + 10.0f * k, 10.0f * k)
                    .horizontalGradient(ColorMath.multiplyAlpha(accent, ba), ColorMath.multiplyAlpha(accentSecond, ba))
                    .render(g);

            renderMiniOverviewWidget(g, idx, bx + boxW - 10.0f * k, by + 9.0f * k, k, ba, now, accent, accentSecond);

            float textY = by + 27.0f * k;
            for (String wrapped : wrapLines(MsdfFonts.SF_MEDIUM, bBody, 8.2f * k, boxW - 24.0f * k)) {
                Draw.text(g, MsdfFonts.SF_MEDIUM, wrapped, bx + 12.0f * k, textY, 8.2f * k,
                        ColorMath.multiplyAlpha(GuiStyle.TEXT_SECONDARY, ba));
                textY += 10.8f * k;
            }
        }
    }

    private void renderMiniOverviewWidget(GuiGraphicsExtractor g, int idx, float rightX, float topY,
                                          float k, float a, long now, int accent, int accentSecond) {
        float phase = (float) (0.5 - 0.5 * Math.cos((now % 2400L) / 2400.0 * Math.PI * 2.0));
        switch (idx) {
            case 1 -> {
                float sw = 24.0f * k;
                float sh = 12.0f * k;
                float sx = rightX - sw;
                int trackL = ColorMath.lerp(GuiStyle.BG_SURFACE, accent, phase);
                int trackR = ColorMath.lerp(GuiStyle.BG_SURFACE, accentSecond, phase);
                Draw.gradH(g, sx, topY, sw, sh, sh * 0.5f, ColorMath.multiplyAlpha(trackL, a), ColorMath.multiplyAlpha(trackR, a));
                float knob = 8.0f * k;
                float kx = sx + 2.0f * k + (sw - knob - 4.0f * k) * phase;
                Draw.circle(g, kx + knob * 0.5f, topY + sh * 0.5f, knob * 0.5f, ColorMath.multiplyAlpha(ColorUtil.WHITE, a));
            }
            case 2 -> {
                float pw = 34.0f * k;
                float ph = 12.0f * k;
                Draw.flowH(g, rightX - pw, topY, pw, ph, 3.5f * k, ColorMath.multiplyAlpha(accent, a), ColorMath.multiplyAlpha(accentSecond, a));
                Draw.border(g, rightX - pw, topY, pw, ph, 3.5f * k, 0.8f, ColorMath.multiplyAlpha(GuiStyle.BORDER_BRIGHT, a));
            }
            case 3 -> {
                float chipW = 14.0f * k;
                float chipH = 11.0f * k;
                float gap = 3.0f * k;
                float baseX = rightX - (chipW * 2.0f + gap);
                float shift = phase * (chipW + gap);
                Draw.gradH(g, baseX + shift, topY, chipW, chipH, 3.0f * k,
                        ColorMath.multiplyAlpha(accent, 0.75f * a), ColorMath.multiplyAlpha(accentSecond, 0.75f * a));
                Draw.rect(g, baseX + (chipW + gap) - shift, topY, chipW, chipH, 3.0f * k,
                        ColorMath.multiplyAlpha(GuiStyle.BG_CONTROL, a));
            }
            default -> {
                float slW = 34.0f * k;
                float sx = rightX - slW;
                float sy = topY + 4.5f * k;
                Draw.rect(g, sx, sy, slW, 3.0f * k, 1.5f * k, ColorMath.multiplyAlpha(MINI_SLIDER_TRACK, a));
                Draw.gradH(g, sx, sy, slW * phase, 3.0f * k, 1.5f * k, ColorMath.multiplyAlpha(accent, a), ColorMath.multiplyAlpha(accentSecond, a));
                Draw.circle(g, sx + slW * phase, sy + 1.5f * k, 3.2f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, a));
            }
        }
    }

    private void renderApiDocSlide(GuiGraphicsExtractor g, int page, String[] paragraphs, String[] codeLines,
                                   float x, float y, float w, float h, float k, float a,
                                   float pageAge, float mx, float my, float dt, long now, int accent, int accentSecond) {
        float curY = y;
        for (int i = 0; i < paragraphs.length; i++) {
            float ap = appearBlock(pageAge, i + 1);
            float pa = a * ap;
            float shiftY = (1.0f - ap) * 8.0f * k;
            Draw.circle(g, x + 3.0f * k, curY + shiftY + 4.5f * k, 2.0f * k, ColorMath.multiplyAlpha(accent, pa));
            List<String> wrapped = wrapLines(MsdfFonts.SF_MEDIUM, paragraphs[i], 8.2f * k, w - 12.0f * k);
            for (String line : wrapped) {
                Draw.text(g, MsdfFonts.SF_MEDIUM, line, x + 10.0f * k, curY + shiftY, 8.2f * k,
                        ColorMath.multiplyAlpha(GuiStyle.TEXT_BRIGHT, pa));
                curY += 10.6f * k;
            }
            curY += 4.5f * k;
        }

        float[] codeBox = docCodeBounds(paragraphs, codeLines, x, y, w, h, k);
        if (codeBox == null) return;

        float apCode = appearBlock(pageAge, 3);
        float drawY = codeBox[1] + (1.0f - apCode) * 8.0f * k;
        float codeH = codeBox[3];
        float ca = a * apCode;

        DrawRect.create()
                .bounds(x, drawY, w, codeH)
                .rounding(7.0f * k)
                .bg(GuiStyle.BG_OVERLAY)
                .outline(0.8f, GuiStyle.BORDER_SUBTLE)
                .alpha(ca)
                .render(g);
        Draw.gradV(g, x, drawY + 4.0f * k, 2.0f * k, codeH - 8.0f * k, 1.0f * k,
                ColorMath.multiplyAlpha(accent, ca), ColorMath.multiplyAlpha(accentSecond, ca));

        boolean isCopied = copiedStage == page && now - copiedAt < COPY_FEEDBACK_MS;
        float[] copyBtn = copyButtonBounds(new float[]{x, drawY, w, codeH}, isCopied, k);
        boolean copyHov = GuiStyle.isHovered(copyBtn[0], copyBtn[1], copyBtn[2], copyBtn[3], mx, my);
        float chv = animValue("onb_copy_" + page, (copyHov || isCopied) ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);

        DrawRect.create()
                .bounds(copyBtn[0], copyBtn[1], copyBtn[2], copyBtn[3])
                .rounding(3.5f * k)
                .bg(isCopied ? ColorMath.multiplyAlpha(accent, 0.24f) : ColorMath.lerp(GuiStyle.BG_CHIP, GuiStyle.BORDER_SUBTLE, chv))
                .outline(0.75f, isCopied ? ColorMath.multiplyAlpha(accent, 0.7f) : ColorMath.lerp(GuiStyle.BORDER_SUBTLE, GuiStyle.BORDER_HOVER, chv))
                .alpha(ca)
                .render(g);
        String copyLbl = Lang.tr(isCopied ? "onboarding.copied" : "onboarding.copy");
        int copyTextCol = isCopied ? ColorUtil.WHITE : ColorMath.lerp(GuiStyle.TEXT_MUTED, ColorUtil.WHITE, chv);
        Draw.text(g, MsdfFonts.SF_MEDIUM, copyLbl, copyBtn[0] + 6.0f * k, copyBtn[1] + 3.2f * k, 7.2f * k,
                ColorMath.multiplyAlpha(copyTextCol, ca));

        int activeLine = codeLines.length > 0 ? (int) ((now / 700L) % codeLines.length) : -1;
        float lineY = drawY + 7.0f * k;
        float fontSize = 7.4f * k;
        float textX = x + 19.0f * k;
        for (int i = 0; i < codeLines.length; i++) {
            float lineAppear = Math.clamp((pageAge - 0.18f - i * 0.055f) / 0.22f, 0.0f, 1.0f);
            float lineAlpha = ca * lineAppear;
            if (i == activeLine && lineAppear > 0.8f) {
                Draw.gradH(g, x + 4.0f * k, lineY - 1.0f * k, w - 8.0f * k, 10.0f * k, 2.5f * k,
                        ColorMath.multiplyAlpha(accent, 0.14f * ca), ColorMath.multiplyAlpha(accentSecond, 0.04f * ca));
            }
            String numStr = Integer.toString(i + 1);
            Draw.text(g, MsdfFonts.ROBOTO, numStr, x + 7.5f * k, lineY, fontSize,
                    ColorMath.multiplyAlpha(i == activeLine ? accent : GuiStyle.TEXT_DIM, lineAlpha));
            float maxCodeW = (i == 0 ? w - copyBtn[2] - 28.0f * k : w - 25.0f * k);
            int baseCol = i == activeLine ? ColorUtil.WHITE : CODE_TEXT_DIM;
            renderHighlightedLine(g, codeLines[i], textX, lineY, fontSize, maxCodeW, lineAlpha, baseCol, accent, accentSecond);
            lineY += 10.5f * k;
        }
    }

    private void renderHighlightedLine(GuiGraphicsExtractor g, String line, float x, float y, float size,
                                       float maxW, float alpha, int baseCol, int accent, int accentSecond) {
        if (alpha <= 0.01f || line.isEmpty() || maxW <= 4.0f) return;
        MsdfFont font = MsdfFonts.ROBOTO;
        float curX = x;
        float limitX = x + maxW;
        int len = line.length();
        int idx = 0;
        while (idx < len) {
            char c = line.charAt(idx);
            int end = idx + 1;
            int tokCol = baseCol;
            boolean skipDraw = false;
            if (Character.isWhitespace(c)) {
                while (end < len && Character.isWhitespace(line.charAt(end))) {
                    end++;
                }
                skipDraw = true;
            } else if (c == '"') {
                while (end < len) {
                    char ch = line.charAt(end);
                    end++;
                    if (ch == '"' && line.charAt(end - 2) != '\\') {
                        break;
                    }
                }
                tokCol = SYNTAX_STRING;
            } else if (c == '@' && end < len && Character.isJavaIdentifierStart(line.charAt(end))) {
                end++;
                while (end < len && Character.isJavaIdentifierPart(line.charAt(end))) {
                    end++;
                }
                tokCol = SYNTAX_ANNOTATION;
            } else if (Character.isJavaIdentifierStart(c)) {
                while (end < len && Character.isJavaIdentifierPart(line.charAt(end))) {
                    end++;
                }
                String ident = line.substring(idx, end);
                if (CODE_KEYWORDS.contains(ident)) {
                    tokCol = accent;
                } else if (CODE_TYPES.contains(ident)) {
                    tokCol = accentSecond;
                }
            }

            String token = line.substring(idx, end);
            float tw = font.width(token, size);
            if (curX + tw > limitX) {
                if (!skipDraw) {
                    String fit = GuiStyle.truncate(font, token, size, limitX - curX);
                    if (!fit.isEmpty()) {
                        Draw.text(g, font, fit, curX, y, size, ColorMath.multiplyAlpha(tokCol, alpha));
                    }
                }
                break;
            }
            if (!skipDraw) {
                Draw.text(g, font, token, curX, y, size, ColorMath.multiplyAlpha(tokCol, alpha));
            }
            curX += tw;
            idx = end;
        }
    }

    private void renderStageShowcase(GuiGraphicsExtractor g, int page, float x, float y, float w, float h,
                                     float k, float a, float mx, float my, float dt, long now, int accent, int accentSecond) {
        if (a <= 0.01f) return;
        boolean hov = GuiStyle.isHovered(x, y, w, h, mx, my);
        float shv = animValue("onb_showcase_" + page, hov ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
        float borderAlpha = 0.35f + 0.25f * shv;
        DrawRect.create()
                .bounds(x, y, w, h)
                .rounding(9.0f * k)
                .bg(GuiStyle.BG_MODAL)
                .outlineGradientH(0.9f, ColorMath.multiplyAlpha(accent, borderAlpha), ColorMath.multiplyAlpha(accentSecond, borderAlpha))
                .alpha(a)
                .render(g);

        switch (page) {
            case 2 -> renderModuleDemo(g, x, y, w, h, k, a, dt, now, accent, accentSecond);
            case 3 -> render2DDemo(g, x, y, w, h, k, a, hov, dt, now, accent, accentSecond);
            case 4 -> render3DDemo(g, x, y, w, h, k, a, mx, my, hov, dt, now, accent, accentSecond);
            default -> {
            }
        }
    }

    private void renderModuleDemo(GuiGraphicsExtractor g, float x, float y, float w, float h,
                                  float k, float a, float dt, long now, int accent, int accentSecond) {
        float toggle;
        if (demoModuleActive != null) {
            toggle = animValue("onb_demo_mod", demoModuleActive ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
        } else {
            float cycle = (now % 3200L) / 3200.0f;
            toggle = (float) (0.5 - 0.5 * Math.cos(Math.min(1.0f, cycle < 0.5f ? cycle * 2.4f : Math.max(0.0f, 1.0f - (cycle - 0.5f) * 2.4f)) * Math.PI));
        }

        float pad = 14.0f * k;
        float cardH = 62.0f * k;
        float cardY = y + (h - cardH - 52.0f * k) * 0.5f;
        float cardW = w - pad * 2.0f;
        float cardX = x + pad;

        DrawRect.create()
                .bounds(cardX, cardY, cardW, cardH)
                .rounding(8.0f * k)
                .bg(ColorMath.lerp(DEMO_CARD_IDLE, DEMO_CARD_ACTIVE, toggle))
                .outlineGradientH(1.0f,
                        ColorMath.lerp(DEMO_BORDER_IDLE, accent, toggle),
                        ColorMath.lerp(DEMO_BORDER_IDLE, accentSecond, toggle))
                .shadow(10.0f * k, 0.0f, 0.0f, ColorMath.multiplyAlpha(Theme.current.flowMid(), 0.25f * toggle))
                .alpha(a)
                .render(g);

        Draw.text(g, MsdfFonts.SF_SEMIBOLD, "MyMod", cardX + 10.0f * k, cardY + 10.0f * k, 10.0f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, a));
        Draw.text(g, MsdfFonts.SF_MEDIUM, "Category.RENDER", cardX + 10.0f * k, cardY + 26.0f * k, 7.8f * k, ColorMath.multiplyAlpha(GuiStyle.TEXT_DIM, a));

        float sw = 26.0f * k;
        float sh = 14.0f * k;
        float sx = cardX + cardW - 10.0f * k - sw;
        float sy = cardY + 9.0f * k;
        Draw.gradH(g, sx, sy, sw, sh, sh * 0.5f,
                ColorMath.multiplyAlpha(ColorMath.lerp(GuiStyle.BG_TOGGLE_OFF, accent, toggle), a),
                ColorMath.multiplyAlpha(ColorMath.lerp(GuiStyle.BG_TOGGLE_OFF, accentSecond, toggle), a));
        float knob = 10.0f * k;
        Draw.circle(g, sx + 2.0f * k + (sw - knob - 4.0f * k) * toggle + knob * 0.5f, sy + sh * 0.5f, knob * 0.5f,
                ColorMath.multiplyAlpha(ColorUtil.WHITE, a));

        String stateLbl = "Active: " + (toggle > 0.5f ? Lang.tr("on") : Lang.tr("off"));
        Draw.rect(g, cardX + 10.0f * k, cardY + 41.0f * k, MsdfFonts.SF_MEDIUM.width(stateLbl, 7.5f * k) + 10.0f * k, 13.0f * k, 4.0f * k,
                ColorMath.multiplyAlpha(GuiStyle.BORDER_SUBTLE, a));
        Draw.text(g, MsdfFonts.SF_MEDIUM, stateLbl, cardX + 15.0f * k, cardY + 44.0f * k, 7.5f * k,
                ColorMath.multiplyAlpha(toggle > 0.5f ? accent : GuiStyle.TEXT_MUTED, a));

        float busY = cardY + cardH + 22.0f * k;
        Draw.lineGrad(g, cardX + cardW * 0.5f, cardY + cardH + 2.0f * k, cardX + cardW * 0.5f, busY - 2.0f * k, 1.5f * k,
                ColorMath.multiplyAlpha(accent, toggle * a), ColorMath.multiplyAlpha(accentSecond, toggle * a));
        float packetY = cardY + cardH + 2.0f * k + ((now % 900L) / 900.0f) * 18.0f * k;
        if (toggle > 0.3f) {
            Draw.circle(g, cardX + cardW * 0.5f, packetY, 2.4f * k, ColorMath.multiplyAlpha(accent, a * toggle));
        }

        DrawRect.create()
                .bounds(cardX, busY, cardW, 24.0f * k)
                .rounding(6.0f * k)
                .bg(GuiStyle.BG_CARD)
                .outline(0.8f, ColorMath.lerp(GuiStyle.BG_CHIP_HOVER, accent, toggle))
                .alpha(a)
                .render(g);
        String busText = "@EventTarget EventDisplay";
        float bw = MsdfFonts.SF_MEDIUM.width(busText, 8.0f * k);
        Draw.text(g, MsdfFonts.SF_MEDIUM, busText, cardX + (cardW - bw) * 0.5f, busY + 7.5f * k, 8.0f * k,
                ColorMath.multiplyAlpha(ColorMath.lerp(GuiStyle.TEXT_MUTED, ColorUtil.WHITE, toggle), a));
    }

    private void render2DDemo(GuiGraphicsExtractor g, float x, float y, float w, float h,
                              float k, float a, boolean hov, float dt, long now, int accent, int accentSecond) {
        float morph = (float) (0.5 - 0.5 * Math.cos(now / 900.0));
        float targetH = switch (demoBlurStyle) {
            case 1 -> 64.0f;
            case 2 -> 84.0f;
            default -> 68.0f + 16.0f * morph;
        };
        float targetRad = switch (demoBlurStyle) {
            case 1 -> 32.0f;
            case 2 -> 4.0f;
            default -> 4.0f + 12.0f * morph;
        };
        float smoothH = demoBlurStyle == 0 ? targetH : animValue("onb_demo_2dh", targetH, dt, GuiStyle.ANIM_SPEED_FAST);
        float smoothRad = demoBlurStyle == 0 ? targetRad : animValue("onb_demo_2dr", targetRad, dt, GuiStyle.ANIM_SPEED_FAST);

        float pad = 16.0f * k;
        float demoW = w - pad * 2.0f;
        float demoH = smoothH * k;
        float dx = x + pad;
        float dy = y + (h - demoH) * 0.5f - 8.0f * k;
        float rad = smoothRad * k;
        float glowBoost = hov ? 0.08f : 0.0f;

        DrawRect.create()
                .bounds(dx, dy, demoW, demoH)
                .rounding(rad)
                .bgGradientH(ColorMath.multiplyAlpha(accent, 0.16f + 0.14f * morph + glowBoost),
                        ColorMath.multiplyAlpha(accentSecond, 0.16f + 0.14f * morph + glowBoost))
                .blur(2)
                .glass(true)
                .shadow((14.0f + (hov ? 4.0f : 0.0f)) * k, 0.0f, 3.0f * k, ColorMath.multiplyAlpha(Theme.current.flowMid(), 0.28f + glowBoost))
                .outlineGradientH(1.2f, accent, accentSecond)
                .alpha(a)
                .render(g);

        String title = "DrawRect + Blur";
        float tw = MsdfFonts.SF_SEMIBOLD.width(title, 10.0f * k);
        Text.of(MsdfFonts.SF_SEMIBOLD, title, dx + (demoW - tw) * 0.5f, dy + demoH * 0.34f, 10.0f * k)
                .horizontalGradient(ColorMath.multiplyAlpha(accent, a), ColorMath.multiplyAlpha(accentSecond, a))
                .render(g);

        String radStr = "radius " + Math.round(rad / k) + "px";
        float rw = MsdfFonts.SF_MEDIUM.width(radStr, 8.0f * k);
        Draw.text(g, MsdfFonts.SF_MEDIUM, radStr, dx + (demoW - rw) * 0.5f, dy + demoH * 0.60f, 8.0f * k,
                ColorMath.multiplyAlpha(GuiStyle.TEXT_SECONDARY, a));

        float barW = demoW - 20.0f * k;
        Draw.flowH(g, dx + 10.0f * k, y + h - 22.0f * k, barW, 8.0f * k, 4.0f * k,
                ColorMath.multiplyAlpha(accent, a), ColorMath.multiplyAlpha(accentSecond, a));
    }

    private void render3DDemo(GuiGraphicsExtractor g, float x, float y, float w, float h,
                              float k, float a, float mx, float my, boolean hov, float dt, long now, int accent, int accentSecond) {
        float cx = x + w * 0.5f;
        float cy = y + h * 0.54f;
        float size = Math.min(w, h) * 0.24f;
        float hoverMix = animValue("onb_demo_3dhov", hov ? 1.0f : 0.0f, dt, 10.0f);
        float targetOffsetYaw = hov ? Math.clamp((mx - cx) / (w * 0.5f), -1.0f, 1.0f) * 1.4f : 0.0f;
        float targetOffsetPitch = hov ? Math.clamp((my - cy) / (h * 0.5f), -1.0f, 1.0f) * 0.65f : 0.0f;
        float offsetYaw = animValue("onb_demo_3dyaw", targetOffsetYaw, dt, 10.0f);
        float offsetPitch = animValue("onb_demo_3dpitch", targetOffsetPitch, dt, 10.0f);

        double yaw = (now / 1100.0) * (1.0 - hoverMix * 0.75) + offsetYaw;
        double pitch = 0.48 + Math.sin(now / 1500.0) * 0.18 * (1.0 - hoverMix) + offsetPitch;

        double cyaw = Math.cos(yaw);
        double syaw = Math.sin(yaw);
        double cpitch = Math.cos(pitch);
        double spitch = Math.sin(pitch);

        float[] sx = new float[8];
        float[] sy = new float[8];
        float topY = Float.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            double vx = (i & 1) == 0 ? -1.0 : 1.0;
            double vy = (i & 2) == 0 ? -1.0 : 1.0;
            double vz = (i & 4) == 0 ? -1.0 : 1.0;

            double rx = vx * cyaw - vz * syaw;
            double rz = vx * syaw + vz * cyaw;
            double ry = vy * cpitch - rz * spitch;
            double rz2 = vy * spitch + rz * cpitch;

            double persp = 3.2 / (3.2 - rz2 * 0.55);
            sx[i] = cx + (float) (rx * size * persp);
            sy[i] = cy + (float) (ry * size * persp);
            if (sy[i] < topY) topY = sy[i];
        }

        int[][] edges = {
                {0, 1}, {1, 3}, {3, 2}, {2, 0},
                {4, 5}, {5, 7}, {7, 6}, {6, 4},
                {0, 4}, {1, 5}, {2, 6}, {3, 7}
        };
        int c1 = ColorMath.multiplyAlpha(accent, a);
        int c2 = ColorMath.multiplyAlpha(accentSecond, a);
        for (int[] e : edges) {
            Draw.lineGrad(g, sx[e[0]], sy[e[0]], sx[e[1]], sy[e[1]], 1.4f * k, c1, c2);
        }

        String tag = String.format("Target [%.1fm]", 4.2 + Math.sin(yaw) * 0.6);
        float tw = MsdfFonts.SF_MEDIUM.width(tag, 7.8f * k);
        float tagW = tw + 12.0f * k;
        float tagH = 14.0f * k;
        float tagX = cx - tagW * 0.5f;
        float tagY = topY - 22.0f * k;
        Draw.rect(g, tagX, tagY, tagW, tagH, 4.0f * k, ColorMath.multiplyAlpha(GuiStyle.BG_OVERLAY, a));
        Draw.borderH(g, tagX, tagY, tagW, tagH, 4.0f * k, 0.8f, ColorMath.multiplyAlpha(accent, 0.7f * a), ColorMath.multiplyAlpha(accentSecond, 0.7f * a));
        Draw.text(g, MsdfFonts.SF_MEDIUM, tag, tagX + 6.0f * k, tagY + 3.0f * k, 7.8f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, a));
    }

    private List<String> wrapLines(MsdfFont font, String text, float size, float maxWidth) {
        List<String> out = new ArrayList<>();
        if (text == null || text.isEmpty()) return out;
        String[] words = text.split(" ");
        StringBuilder cur = new StringBuilder();
        for (String word : words) {
            String candidate = cur.isEmpty() ? word : cur + " " + word;
            if (!cur.isEmpty() && font.width(candidate, size) > maxWidth) {
                out.add(cur.toString());
                cur.setLength(0);
                cur.append(word);
            } else {
                cur.setLength(0);
                cur.append(candidate);
            }
        }
        if (!cur.isEmpty()) {
            out.add(cur.toString());
        }
        return out;
    }

    private void renderFooter(GuiGraphicsExtractor g, float winX, float winY, float winW, float winH,
                              float pad, float footerY, float btnH, float k, float a,
                              float mx, float my, float dt, int accent, int accentSecond) {
        if (stage > 0) {
            String leftLabel = "< " + Lang.tr("onboarding.back");
            float leftW = Math.max(82.0f * k, MsdfFonts.SF_MEDIUM.width(leftLabel, 9.5f * k) + 22.0f * k);
            boolean leftHov = GuiStyle.isHovered(winX + pad, footerY, leftW, btnH, mx, my);
            float lhv = animValue("onb_foot_l", leftHov ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);

            DrawRect.create()
                    .bounds(winX + pad, footerY, leftW, btnH)
                    .rounding(6.0f * k)
                    .bg(ColorMath.lerp(GuiStyle.BG_BUTTON, GuiStyle.BG_BUTTON_HOVER, lhv))
                    .outline(0.8f, ColorMath.lerp(GuiStyle.BORDER_SUBTLE, GuiStyle.BORDER_HOVER, lhv))
                    .alpha(a)
                    .render(g);
            float lw = MsdfFonts.SF_MEDIUM.width(leftLabel, 9.5f * k);
            Draw.text(g, MsdfFonts.SF_MEDIUM, leftLabel, winX + pad + (leftW - lw) * 0.5f, footerY + 7.5f * k, 9.5f * k,
                    ColorMath.multiplyAlpha(ColorMath.lerp(GuiStyle.TEXT_SECONDARY, ColorUtil.WHITE, lhv), a));

            float dotsTotalW = (DOC_PAGES - 1) * 14.0f * k + 18.0f * k;
            float dotX = winX + (winW - dotsTotalW) * 0.5f;
            float dotY = footerY + (btnH - 6.0f * k) * 0.5f;
            for (int p = 1; p <= DOC_PAGES; p++) {
                float pAnim = animValue("onb_dot_" + p, p == stage ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
                float dotW = (6.0f + 12.0f * pAnim) * k;
                int cLeft = ColorMath.lerp(DOT_INACTIVE, accent, pAnim);
                int cRight = ColorMath.lerp(DOT_INACTIVE, accentSecond, pAnim);
                Draw.gradH(g, dotX, dotY, dotW, 6.0f * k, 3.0f * k,
                        ColorMath.multiplyAlpha(cLeft, a), ColorMath.multiplyAlpha(cRight, a));
                dotX += dotW + 8.0f * k;
            }
        }

        String rightKey = stage == 0 ? "onboarding.continue" : (stage < DOC_PAGES ? "onboarding.next" : "onboarding.finish");
        String rightLabel = Lang.tr(rightKey) + (stage > 0 && stage < DOC_PAGES ? " >" : "");
        float rightW = Math.max(102.0f * k, MsdfFonts.SF_SEMIBOLD.width(rightLabel, 9.5f * k) + 28.0f * k);
        float rightX = winX + winW - pad - rightW;
        boolean rightHov = GuiStyle.isHovered(rightX, footerY, rightW, btnH, mx, my);
        float rhv = animValue("onb_foot_r", rightHov ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);

        int rLeft = ColorMath.lerp(accent, ColorUtil.WHITE, rhv * 0.14f);
        int rRight = ColorMath.lerp(accentSecond, ColorUtil.WHITE, rhv * 0.14f);
        DrawRect.create()
                .bounds(rightX, footerY, rightW, btnH)
                .rounding(6.0f * k)
                .bgGradientH(rLeft, rRight)
                .shadow(10.0f * k, 0.0f, 2.0f * k, ColorMath.multiplyAlpha(Theme.current.flowMid(), 0.25f + 0.15f * rhv))
                .alpha(a)
                .render(g);
        float rw = MsdfFonts.SF_SEMIBOLD.width(rightLabel, 9.5f * k);
        Draw.text(g, MsdfFonts.SF_SEMIBOLD, rightLabel, rightX + (rightW - rw) * 0.5f, footerY + 7.5f * k, 9.5f * k,
                ColorMath.multiplyAlpha(GuiStyle.TEXT_DARK_ACCENT, a));
    }
}
