package dev.render4u.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.render4u.Constants;
import dev.render4u.config.ConfigManager;
import dev.render4u.render.display.Draw;
import dev.render4u.render.display.batch.DisplayBatcher;
import dev.render4u.render.display.element.DrawRect;
import dev.render4u.render.font.msdf.MsdfFont;
import dev.render4u.render.font.msdf.MsdfFonts;
import dev.render4u.render.font.msdf.Text;
import dev.render4u.theme.Theme;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OnboardingScreen extends Screen {
    private static final float BASE_W = 580.0f;
    private static final float BASE_H = 382.0f;
    private static final int DOC_PAGES = 4;

    private static final String[] CODE_SLIDE_2 = {
            "public class MyMod extends Module {",
            "  BooleanSetting active = new BooleanSetting(\"Active\", true);",
            "  public MyMod() {",
            "    super(\"MyMod\", \"Desc\", Category.RENDER);",
            "    addSettings(active);",
            "  }",
            "  @EventTarget public void onHud(EventDisplay e) { ... }",
            "}"
    };

    private static final String[] CODE_SLIDE_3 = {
            "DrawRect.create()",
            "  .bounds(x, y, w, h).rounding(8)",
            "  .bg(ColorUtil.rgba(13, 15, 21, 200))",
            "  .blur(2).glass(true)",
            "  .outlineGradientH(1, flowFirst, flowSecond)",
            "  .render(e.graphics());",
            "Text.of(MsdfFonts.SF_MEDIUM, \"HUD\", x, y, 10)",
            "  .render(e.graphics());"
    };

    private static final String[] CODE_SLIDE_4 = {
            "@EventTarget",
            "public void onWorld(EventRender3D e) {",
            "  Vec3 pos = Render3D.project(x, y, z);",
            "  Render3D.drawBox3D(",
            "    e.graphics(), box, Theme.current.flowFirst(), 1.5f",
            "  );",
            "  Render3D.drawDistanceTag(e.graphics(), \"Target\", x, y, z, bg);",
            "}"
    };

    private static boolean openedThisSession = false;

    private final @Nullable Screen parent;
    private final Map<String, Float> anims = new HashMap<>();
    private final long[] pageEnteredAt = new long[DOC_PAGES + 1];

    private int stage = 0;
    private float stageAnim = 0.0f;
    private float openProgress = 0.0f;
    private boolean closing = false;
    private long lastFrameTime = 0;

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

            String skipLbl = Lang.tr("onboarding.skip");
            float skipBtnW = MsdfFonts.SF_MEDIUM.width(skipLbl, 9.5f * k) + 24.0f * k;
            if (GuiStyle.isHovered(winX + pad, footerY, skipBtnW, btnH, mx, my)) {
                finishOnboarding();
                return true;
            }

            String nextLbl = Lang.tr("onboarding.continue");
            float nextBtnW = Math.max(96.0f * k, MsdfFonts.SF_SEMIBOLD.width(nextLbl, 9.5f * k) + 28.0f * k);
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
                    .bg(ColorUtil.rgba(13, 15, 23, 240))
                    .blur(2)
                    .glass(true)
                    .shadow(28.0f * k, 0.0f, 8.0f * k, ColorUtil.rgba(0, 0, 0, 185))
                    .outlineGradientH(1.0f, ColorMath.multiplyAlpha(accent, 0.45f), ColorMath.multiplyAlpha(accentSecond, 0.45f))
                    .alpha(easeOpen)
                    .render(graphics);

            renderHeader(graphics, winX, winY, winW, pad, k, easeOpen, mx, my, dt, accent, accentSecond);

            float sepY = winY + 50.0f * k;
            float sepW = winW - pad * 2.0f;
            Draw.rect(graphics, winX + pad, sepY, sepW, 1.0f, 0.5f,
                    ColorMath.multiplyAlpha(ColorUtil.rgba(255, 255, 255, 24), easeOpen));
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

            graphics.enableScissor((int) winX, (int) contentY, (int) (winX + winW), (int) (contentY + contentH));
            for (int p = 0; p <= DOC_PAGES; p++) {
                float dist = p - stageAnim;
                if (Math.abs(dist) >= 0.99f) continue;
                float pageAlpha = easeOpen * (1.0f - Math.abs(dist));
                float pageOffsetX = dist * winW * 0.22f;
                float pageAge = (now - pageEnteredAt[p]) / 1000.0f;
                if (p == 0) {
                    renderLanguagePage(graphics, winX + pageOffsetX, winY, winW, winH, k, pageAlpha, pageAge, mx, my, dt, now, accent, accentSecond);
                } else {
                    renderDocPage(graphics, p, contentX + pageOffsetX, contentY, contentW, contentH, k, pageAlpha, pageAge, now, accent, accentSecond);
                }
            }
            graphics.disableScissor();

            renderFooter(graphics, winX, winY, winW, winH, pad, footerY, btnH, k, easeOpen, mx, my, dt, accent, accentSecond);
        } finally {
            DisplayBatcher.end();
        }
    }

    private void renderBackdropMotion(GuiGraphicsExtractor g, float winX, float winY, float winW, float winH,
                                      float mx, float my, float k, float a, long now, int accent, int accentSecond) {
        float w = (float) this.width;
        float h = (float) this.height;
        int topBg = ColorMath.lerp(ColorUtil.rgb(9, 12, 22), accent, 0.08f);
        int botBg = ColorMath.lerp(ColorUtil.rgb(6, 8, 14), accentSecond, 0.08f);
        Draw.gradV(g, 0, 0, w, h, 0, ColorMath.multiplyAlpha(topBg, a), ColorMath.multiplyAlpha(botBg, a));

        float parX = (mx - w * 0.5f) * 0.03f;
        float parY = (my - h * 0.5f) * 0.03f;
        double t = now / 2200.0;

        float g1x = winX + winW * 0.14f + (float) Math.sin(t) * 44.0f * k - parX * 1.4f;
        float g1y = winY + winH * 0.22f + (float) Math.cos(t * 0.85) * 28.0f * k - parY * 1.4f;
        float g2x = winX + winW * 0.86f + (float) Math.cos(t * 0.9) * 44.0f * k - parX * 1.1f;
        float g2y = winY + winH * 0.78f + (float) Math.sin(t * 0.75) * 28.0f * k - parY * 1.1f;
        float g3x = w * 0.50f + (float) Math.sin(t * 0.55) * 70.0f * k + parX * 0.8f;
        float g3y = h * 0.50f + (float) Math.cos(t * 0.65) * 42.0f * k + parY * 0.8f;
        Draw.circle(g, g1x, g1y, 175.0f * k, ColorMath.multiplyAlpha(accent, 0.10f * a));
        Draw.circle(g, g2x, g2y, 190.0f * k, ColorMath.multiplyAlpha(accentSecond, 0.10f * a));
        Draw.circle(g, g3x, g3y, 210.0f * k, ColorMath.multiplyAlpha(Theme.current.flowMid(), 0.06f * a));

        float gridStep = Math.max(26.0f, 36.0f * k);
        float offsetX = (parX * 0.45f) % gridStep;
        float offsetY = (parY * 0.45f) % gridStep;
        for (float gx = -gridStep + offsetX; gx < w + gridStep; gx += gridStep) {
            for (float gy = -gridStep + offsetY; gy < h + gridStep; gy += gridStep) {
                float wave = 0.5f + 0.5f * (float) Math.sin(gx * 0.011 - t * 1.35 + gy * 0.009);
                float dx = gx - mx;
                float dy = gy - my;
                float mouseBoost = Math.max(0.0f, 1.0f - (float) Math.hypot(dx, dy) / (150.0f * k));
                float dotAlpha = (0.045f + 0.085f * wave + 0.14f * mouseBoost) * a;
                int dotCol = ColorMath.lerp(accent, accentSecond, Math.clamp(gx / Math.max(1.0f, w), 0.0f, 1.0f));
                Draw.circle(g, gx, gy, (0.95f + 0.6f * mouseBoost) * k, ColorMath.multiplyAlpha(dotCol, dotAlpha));
            }
        }

        int nodeCount = 16;
        float[] nx = new float[nodeCount];
        float[] ny = new float[nodeCount];
        int[] nCol = new int[nodeCount];
        for (int i = 0; i < nodeCount; i++) {
            double seedA = i * 1.31 + 0.4;
            double seedB = i * 2.17 + 0.9;
            float baseX = w * (0.07f + 0.86f * ((i * 0.618f) % 1.0f));
            float baseY = h * (0.09f + 0.82f * (((i + 5) * 0.382f) % 1.0f));
            nx[i] = baseX + (float) Math.sin(t * (0.55 + (i % 4) * 0.12) + seedA) * 34.0f * k - parX * 1.6f;
            ny[i] = baseY + (float) Math.cos(t * (0.48 + (i % 3) * 0.14) + seedB) * 26.0f * k - parY * 1.6f;
            nCol[i] = ColorMath.lerp(accent, accentSecond, (i % 5) / 4.0f);
        }

        float linkDist = 120.0f * k;
        for (int i = 0; i < nodeCount; i++) {
            for (int j = i + 1; j < nodeCount; j++) {
                float dist = (float) Math.hypot(nx[i] - nx[j], ny[i] - ny[j]);
                if (dist < linkDist) {
                    float strength = 1.0f - dist / linkDist;
                    Draw.lineGrad(g, nx[i], ny[i], nx[j], ny[j], 0.8f * k,
                            ColorMath.multiplyAlpha(nCol[i], 0.18f * strength * a),
                            ColorMath.multiplyAlpha(nCol[j], 0.18f * strength * a));
                }
            }
            float mDist = (float) Math.hypot(nx[i] - mx, ny[i] - my);
            if (mDist < linkDist) {
                float strength = 1.0f - mDist / linkDist;
                Draw.lineGrad(g, nx[i], ny[i], mx, my, 0.85f * k,
                        ColorMath.multiplyAlpha(nCol[i], 0.24f * strength * a),
                        ColorMath.multiplyAlpha(accent, 0.24f * strength * a));
            }
            Draw.circle(g, nx[i], ny[i], (1.7f + (i % 3) * 0.55f) * k, ColorMath.multiplyAlpha(nCol[i], 0.35f * a));
        }

        float vigH = h * 0.22f;
        Draw.gradV(g, 0, 0, w, vigH, 0,
                ColorMath.multiplyAlpha(ColorUtil.rgba(4, 6, 11, 130), a), ColorUtil.TRANSPARENT);
        Draw.gradV(g, 0, h - vigH, w, vigH, 0,
                ColorUtil.TRANSPARENT, ColorMath.multiplyAlpha(ColorUtil.rgba(4, 6, 11, 130), a));
    }

    private float[] skipButtonBounds(float winX, float winY, float winW, float pad, float k) {
        String label = stage == 0 ? "Skip / Пропустить" : Lang.tr("onboarding.skip");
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
                ColorMath.multiplyAlpha(ColorUtil.rgb(100, 116, 139), a));

        float[] sb = skipButtonBounds(winX, winY, winW, pad, k);
        boolean hov = GuiStyle.isHovered(sb[0], sb[1], sb[2], sb[3], mx, my);
        float shv = animValue("onb_skip_top", hov ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
        DrawRect.create()
                .bounds(sb[0], sb[1], sb[2], sb[3])
                .rounding(5.0f * k)
                .bg(ColorMath.lerp(ColorUtil.rgba(255, 255, 255, 14), ColorUtil.rgba(255, 255, 255, 28), shv))
                .outline(0.8f, ColorMath.lerp(ColorUtil.rgba(255, 255, 255, 24), ColorUtil.rgba(255, 255, 255, 55), shv))
                .alpha(a)
                .render(g);
        String label = stage == 0 ? "Skip / Пропустить" : Lang.tr("onboarding.skip");
        int textCol = ColorMath.lerp(ColorUtil.rgb(148, 163, 184), ColorUtil.WHITE, shv);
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
                ColorMath.multiplyAlpha(ColorUtil.rgb(148, 163, 184), a * apSub));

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
        int bg = ColorMath.lerp(ColorUtil.rgba(18, 22, 36, 190), ColorUtil.rgba(26, 33, 52, 215), Math.max(hov, sel * 0.7f));
        float mix = Math.max(sel, hov * 0.65f);
        int borderLeft = ColorMath.lerp(ColorUtil.rgba(45, 56, 77, 45), accent, mix);
        int borderRight = ColorMath.lerp(ColorUtil.rgba(45, 56, 77, 45), accentSecond, mix);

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
                ColorMath.multiplyAlpha(ColorUtil.rgb(148, 163, 184), a));
    }

    private void drawRuFlag(GuiGraphicsExtractor g, float x, float y, float w, float h, float k, float a) {
        float stripeH = h / 3.0f;
        Draw.rect(g, x, y, w, h, 3.0f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(0, 57, 166), a));
        Draw.rect(g, x, y, w, stripeH + 1.0f, 3.0f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(248, 250, 252), a));
        Draw.rect(g, x, y + stripeH - 0.5f, w, stripeH + 1.0f, 0.0f, ColorMath.multiplyAlpha(ColorUtil.rgb(0, 57, 166), a));
        Draw.rect(g, x, y + stripeH * 2.0f - 0.5f, w, stripeH + 0.5f, 3.0f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(213, 43, 30), a));
        Draw.rect(g, x, y + stripeH * 2.0f, w, stripeH * 0.45f, 0.0f, ColorMath.multiplyAlpha(ColorUtil.rgb(213, 43, 30), a));
        Draw.border(g, x, y, w, h, 3.0f * k, 1.0f, ColorMath.multiplyAlpha(ColorUtil.rgba(255, 255, 255, 70), a));
    }

    private void drawUsFlag(GuiGraphicsExtractor g, float x, float y, float w, float h, float k, float a) {
        int red = ColorMath.multiplyAlpha(ColorUtil.rgb(185, 34, 52), a);
        int white = ColorMath.multiplyAlpha(ColorUtil.rgb(248, 250, 252), a);
        int blue = ColorMath.multiplyAlpha(ColorUtil.rgb(46, 59, 114), a);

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
        Draw.border(g, x, y, w, h, 3.0f * k, 1.0f, ColorMath.multiplyAlpha(ColorUtil.rgba(255, 255, 255, 70), a));
    }

    private void renderDocPage(GuiGraphicsExtractor g, int page, float x, float y, float w, float h,
                               float k, float a, float pageAge, long now, int accent, int accentSecond) {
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
                ColorMath.multiplyAlpha(ColorUtil.rgb(148, 163, 184), a * apHead));

        float bodyY = y + 40.0f * k;
        float bodyH = h - 42.0f * k;
        if (page == 1) {
            renderOverviewGrid(g, x, bodyY, w, bodyH, k, a, pageAge, now, accent, accentSecond);
        } else {
            String[] lines = {
                    Lang.tr("onboarding.doc" + page + ".p1"),
                    Lang.tr("onboarding.doc" + page + ".p2"),
                    Lang.tr("onboarding.doc" + page + ".p3")
            };
            String[] code = page == 2 ? CODE_SLIDE_2 : (page == 3 ? CODE_SLIDE_3 : CODE_SLIDE_4);
            float splitGap = 12.0f * k;
            float leftW = w * 0.59f;
            float rightX = x + leftW + splitGap;
            float rightW = w - leftW - splitGap;
            renderApiDocSlide(g, lines, code, x, bodyY, leftW, bodyH, k, a, pageAge, now, accent, accentSecond);
            renderStageShowcase(g, page, rightX, bodyY, rightW, bodyH, k, a * appearBlock(pageAge, 2), now, accent, accentSecond);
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
                    .bg(ColorUtil.rgba(18, 22, 36, 184))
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
                        ColorMath.multiplyAlpha(ColorUtil.rgb(203, 213, 225), ba));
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
                int trackL = ColorMath.lerp(ColorUtil.rgb(20, 24, 36), accent, phase);
                int trackR = ColorMath.lerp(ColorUtil.rgb(20, 24, 36), accentSecond, phase);
                Draw.gradH(g, sx, topY, sw, sh, sh * 0.5f, ColorMath.multiplyAlpha(trackL, a), ColorMath.multiplyAlpha(trackR, a));
                float knob = 8.0f * k;
                float kx = sx + 2.0f * k + (sw - knob - 4.0f * k) * phase;
                Draw.circle(g, kx + knob * 0.5f, topY + sh * 0.5f, knob * 0.5f, ColorMath.multiplyAlpha(ColorUtil.WHITE, a));
            }
            case 2 -> {
                float pw = 34.0f * k;
                float ph = 12.0f * k;
                Draw.flowH(g, rightX - pw, topY, pw, ph, 3.5f * k, ColorMath.multiplyAlpha(accent, a), ColorMath.multiplyAlpha(accentSecond, a));
                Draw.border(g, rightX - pw, topY, pw, ph, 3.5f * k, 0.8f, ColorMath.multiplyAlpha(ColorUtil.rgba(255, 255, 255, 70), a));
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
                        ColorMath.multiplyAlpha(ColorUtil.rgb(45, 42, 59), a));
            }
            default -> {
                float slW = 34.0f * k;
                float sx = rightX - slW;
                float sy = topY + 4.5f * k;
                Draw.rect(g, sx, sy, slW, 3.0f * k, 1.5f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(34, 34, 46), a));
                Draw.gradH(g, sx, sy, slW * phase, 3.0f * k, 1.5f * k, ColorMath.multiplyAlpha(accent, a), ColorMath.multiplyAlpha(accentSecond, a));
                Draw.circle(g, sx + slW * phase, sy + 1.5f * k, 3.2f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, a));
            }
        }
    }

    private void renderApiDocSlide(GuiGraphicsExtractor g, String[] paragraphs, String[] codeLines,
                                   float x, float y, float w, float h, float k, float a,
                                   float pageAge, long now, int accent, int accentSecond) {
        float curY = y;
        for (int i = 0; i < paragraphs.length; i++) {
            float ap = appearBlock(pageAge, i + 1);
            float pa = a * ap;
            float shiftY = (1.0f - ap) * 8.0f * k;
            Draw.circle(g, x + 3.0f * k, curY + shiftY + 4.5f * k, 2.0f * k, ColorMath.multiplyAlpha(accent, pa));
            List<String> wrapped = wrapLines(MsdfFonts.SF_MEDIUM, paragraphs[i], 8.2f * k, w - 12.0f * k);
            for (String line : wrapped) {
                Draw.text(g, MsdfFonts.SF_MEDIUM, line, x + 10.0f * k, curY + shiftY, 8.2f * k,
                        ColorMath.multiplyAlpha(ColorUtil.rgb(214, 221, 232), pa));
                curY += 10.6f * k;
            }
            curY += 4.5f * k;
        }

        float apCode = appearBlock(pageAge, 3);
        float codeY = Math.max(curY + 4.0f * k, y + h - (codeLines.length * 10.5f + 16.0f) * k) + (1.0f - apCode) * 8.0f * k;
        float codeH = Math.min(y + h - codeY, (codeLines.length * 10.5f + 14.0f) * k);
        if (codeH < 30.0f * k) return;

        float ca = a * apCode;
        DrawRect.create()
                .bounds(x, codeY, w, codeH)
                .rounding(7.0f * k)
                .bg(ColorUtil.rgba(10, 12, 20, 225))
                .outline(0.8f, ColorUtil.rgba(255, 255, 255, 24))
                .alpha(ca)
                .render(g);
        Draw.gradV(g, x, codeY + 4.0f * k, 2.0f * k, codeH - 8.0f * k, 1.0f * k,
                ColorMath.multiplyAlpha(accent, ca), ColorMath.multiplyAlpha(accentSecond, ca));

        int activeLine = (int) ((now / 700L) % codeLines.length);
        float lineY = codeY + 7.0f * k;
        for (int i = 0; i < codeLines.length; i++) {
            float lineAppear = Math.clamp((pageAge - 0.18f - i * 0.055f) / 0.22f, 0.0f, 1.0f);
            if (i == activeLine && lineAppear > 0.8f) {
                Draw.gradH(g, x + 4.0f * k, lineY - 1.0f * k, w - 8.0f * k, 10.0f * k, 2.5f * k,
                        ColorMath.multiplyAlpha(accent, 0.14f * ca), ColorMath.multiplyAlpha(accentSecond, 0.04f * ca));
            }
            String trimmed = GuiStyle.truncate(MsdfFonts.ROBOTO, codeLines[i], 7.5f * k, w - 18.0f * k);
            int lineCol = i == activeLine ? ColorUtil.WHITE : ColorUtil.rgb(186, 200, 222);
            Draw.text(g, MsdfFonts.ROBOTO, trimmed, x + 9.0f * k, lineY, 7.5f * k,
                    ColorMath.multiplyAlpha(lineCol, ca * lineAppear));
            lineY += 10.5f * k;
        }
    }

    private void renderStageShowcase(GuiGraphicsExtractor g, int page, float x, float y, float w, float h,
                                     float k, float a, long now, int accent, int accentSecond) {
        if (a <= 0.01f) return;
        DrawRect.create()
                .bounds(x, y, w, h)
                .rounding(9.0f * k)
                .bg(ColorUtil.rgba(16, 19, 31, 210))
                .outlineGradientH(0.9f, ColorMath.multiplyAlpha(accent, 0.35f), ColorMath.multiplyAlpha(accentSecond, 0.35f))
                .alpha(a)
                .render(g);

        switch (page) {
            case 2 -> renderModuleDemo(g, x, y, w, h, k, a, now, accent, accentSecond);
            case 3 -> render2DDemo(g, x, y, w, h, k, a, now, accent, accentSecond);
            case 4 -> render3DDemo(g, x, y, w, h, k, a, now, accent, accentSecond);
            default -> {
            }
        }
    }

    private void renderModuleDemo(GuiGraphicsExtractor g, float x, float y, float w, float h,
                                  float k, float a, long now, int accent, int accentSecond) {
        float cycle = (now % 3200L) / 3200.0f;
        float toggle = (float) (0.5 - 0.5 * Math.cos(Math.min(1.0f, cycle < 0.5f ? cycle * 2.4f : Math.max(0.0f, 1.0f - (cycle - 0.5f) * 2.4f)) * Math.PI));

        float pad = 14.0f * k;
        float cardH = 62.0f * k;
        float cardY = y + (h - cardH - 52.0f * k) * 0.5f;
        float cardW = w - pad * 2.0f;
        float cardX = x + pad;

        DrawRect.create()
                .bounds(cardX, cardY, cardW, cardH)
                .rounding(8.0f * k)
                .bg(ColorMath.lerp(ColorUtil.rgba(22, 27, 42, 220), ColorUtil.rgba(28, 35, 56, 235), toggle))
                .outlineGradientH(1.0f,
                        ColorMath.lerp(ColorUtil.rgba(45, 56, 77, 80), accent, toggle),
                        ColorMath.lerp(ColorUtil.rgba(45, 56, 77, 80), accentSecond, toggle))
                .shadow(10.0f * k, 0.0f, 0.0f, ColorMath.multiplyAlpha(Theme.current.flowMid(), 0.25f * toggle))
                .alpha(a)
                .render(g);

        Draw.text(g, MsdfFonts.SF_SEMIBOLD, "MyMod", cardX + 10.0f * k, cardY + 10.0f * k, 10.0f * k, ColorMath.multiplyAlpha(ColorUtil.WHITE, a));
        Draw.text(g, MsdfFonts.SF_MEDIUM, "Category.RENDER", cardX + 10.0f * k, cardY + 26.0f * k, 7.8f * k, ColorMath.multiplyAlpha(ColorUtil.rgb(117, 130, 152), a));

        float sw = 26.0f * k;
        float sh = 14.0f * k;
        float sx = cardX + cardW - 10.0f * k - sw;
        float sy = cardY + 9.0f * k;
        Draw.gradH(g, sx, sy, sw, sh, sh * 0.5f,
                ColorMath.multiplyAlpha(ColorMath.lerp(ColorUtil.rgb(12, 15, 22), accent, toggle), a),
                ColorMath.multiplyAlpha(ColorMath.lerp(ColorUtil.rgb(12, 15, 22), accentSecond, toggle), a));
        float knob = 10.0f * k;
        Draw.circle(g, sx + 2.0f * k + (sw - knob - 4.0f * k) * toggle + knob * 0.5f, sy + sh * 0.5f, knob * 0.5f,
                ColorMath.multiplyAlpha(ColorUtil.WHITE, a));

        String stateLbl = "Active: " + (toggle > 0.5f ? Lang.tr("on") : Lang.tr("off"));
        Draw.rect(g, cardX + 10.0f * k, cardY + 41.0f * k, MsdfFonts.SF_MEDIUM.width(stateLbl, 7.5f * k) + 10.0f * k, 13.0f * k, 4.0f * k,
                ColorMath.multiplyAlpha(ColorUtil.rgba(255, 255, 255, 22), a));
        Draw.text(g, MsdfFonts.SF_MEDIUM, stateLbl, cardX + 15.0f * k, cardY + 44.0f * k, 7.5f * k,
                ColorMath.multiplyAlpha(toggle > 0.5f ? accent : ColorUtil.rgb(148, 163, 184), a));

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
                .bg(ColorUtil.rgba(20, 24, 36, 220))
                .outline(0.8f, ColorMath.lerp(ColorUtil.rgba(255, 255, 255, 28), accent, toggle))
                .alpha(a)
                .render(g);
        String busText = "@EventTarget EventDisplay";
        float bw = MsdfFonts.SF_MEDIUM.width(busText, 8.0f * k);
        Draw.text(g, MsdfFonts.SF_MEDIUM, busText, cardX + (cardW - bw) * 0.5f, busY + 7.5f * k, 8.0f * k,
                ColorMath.multiplyAlpha(ColorMath.lerp(ColorUtil.rgb(148, 163, 184), ColorUtil.WHITE, toggle), a));
    }

    private void render2DDemo(GuiGraphicsExtractor g, float x, float y, float w, float h,
                              float k, float a, long now, int accent, int accentSecond) {
        double wave = now / 900.0;
        float morph = (float) (0.5 - 0.5 * Math.cos(wave));
        float pad = 16.0f * k;
        float demoW = w - pad * 2.0f;
        float demoH = (68.0f + 16.0f * morph) * k;
        float dx = x + pad;
        float dy = y + (h - demoH) * 0.5f - 8.0f * k;
        float rad = (4.0f + 12.0f * morph) * k;

        DrawRect.create()
                .bounds(dx, dy, demoW, demoH)
                .rounding(rad)
                .bgGradientH(ColorMath.multiplyAlpha(accent, 0.16f + 0.14f * morph), ColorMath.multiplyAlpha(accentSecond, 0.16f + 0.14f * morph))
                .blur(2)
                .glass(true)
                .shadow(14.0f * k, 0.0f, 3.0f * k, ColorMath.multiplyAlpha(Theme.current.flowMid(), 0.28f))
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
                ColorMath.multiplyAlpha(ColorUtil.rgb(203, 213, 225), a));

        float barW = demoW - 20.0f * k;
        Draw.flowH(g, dx + 10.0f * k, y + h - 22.0f * k, barW, 8.0f * k, 4.0f * k,
                ColorMath.multiplyAlpha(accent, a), ColorMath.multiplyAlpha(accentSecond, a));
    }

    private void render3DDemo(GuiGraphicsExtractor g, float x, float y, float w, float h,
                              float k, float a, long now, int accent, int accentSecond) {
        float cx = x + w * 0.5f;
        float cy = y + h * 0.54f;
        float size = Math.min(w, h) * 0.24f;
        double yaw = now / 1100.0;
        double pitch = 0.48 + Math.sin(now / 1500.0) * 0.18;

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
        Draw.rect(g, tagX, tagY, tagW, tagH, 4.0f * k, ColorMath.multiplyAlpha(ColorUtil.rgba(10, 12, 20, 210), a));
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
        String leftLabel = stage == 0 ? Lang.tr("onboarding.skip") : "< " + Lang.tr("onboarding.back");
        float leftW = stage == 0
                ? MsdfFonts.SF_MEDIUM.width(leftLabel, 9.5f * k) + 24.0f * k
                : Math.max(82.0f * k, MsdfFonts.SF_MEDIUM.width(leftLabel, 9.5f * k) + 22.0f * k);
        boolean leftHov = GuiStyle.isHovered(winX + pad, footerY, leftW, btnH, mx, my);
        float lhv = animValue("onb_foot_l", leftHov ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);

        DrawRect.create()
                .bounds(winX + pad, footerY, leftW, btnH)
                .rounding(6.0f * k)
                .bg(ColorMath.lerp(ColorUtil.rgb(34, 38, 54), ColorUtil.rgb(46, 52, 72), lhv))
                .outline(0.8f, ColorMath.lerp(ColorUtil.rgba(255, 255, 255, 24), ColorUtil.rgba(255, 255, 255, 56), lhv))
                .alpha(a)
                .render(g);
        float lw = MsdfFonts.SF_MEDIUM.width(leftLabel, 9.5f * k);
        Draw.text(g, MsdfFonts.SF_MEDIUM, leftLabel, winX + pad + (leftW - lw) * 0.5f, footerY + 7.5f * k, 9.5f * k,
                ColorMath.multiplyAlpha(ColorMath.lerp(ColorUtil.rgb(203, 213, 225), ColorUtil.WHITE, lhv), a));

        if (stage > 0) {
            float dotsTotalW = (DOC_PAGES - 1) * 14.0f * k + 18.0f * k;
            float dotX = winX + (winW - dotsTotalW) * 0.5f;
            float dotY = footerY + (btnH - 6.0f * k) * 0.5f;
            for (int p = 1; p <= DOC_PAGES; p++) {
                float pAnim = animValue("onb_dot_" + p, p == stage ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
                float dotW = (6.0f + 12.0f * pAnim) * k;
                int cLeft = ColorMath.lerp(ColorUtil.rgba(255, 255, 255, 42), accent, pAnim);
                int cRight = ColorMath.lerp(ColorUtil.rgba(255, 255, 255, 42), accentSecond, pAnim);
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
                ColorMath.multiplyAlpha(ColorUtil.rgb(27, 19, 51), a));
    }
}
