package dev.render4u.module.impl.render;

import dev.render4u.Constants;
import dev.render4u.core.event.EventTarget;
import dev.render4u.core.event.impl.EventDisplay;
import dev.render4u.gui.GuiStyle;
import dev.render4u.module.Category;
import dev.render4u.module.Module;
import dev.render4u.module.setting.BooleanSetting;
import dev.render4u.module.setting.ColorSetting;
import dev.render4u.module.setting.ModeSetting;
import dev.render4u.module.setting.OrderSetting;
import dev.render4u.render.display.Draw;
import dev.render4u.render.display.element.DrawRect;
import dev.render4u.render.drag.DragManager;
import dev.render4u.render.font.msdf.MsdfFonts;
import dev.render4u.render.font.msdf.Text;
import dev.render4u.theme.Theme;
import dev.render4u.util.Lang;
import dev.render4u.util.animation.AnimUtil;
import dev.render4u.util.color.ColorMath;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.List;

public final class HUDModule extends Module {
    public static final String ACCENT_THEME = "Тема";
    public static final String ACCENT_CUSTOM = "Кастомный";
    public static final String ITEM_PLAYER = "player";
    public static final String ITEM_SERVER = "server";
    public static final String ITEM_PING = "ping";
    public static final String ITEM_FPS = "fps";
    private static final String WATERMARK_DRAG_ID = "hud_watermark";
    private static final int WM_BORDER_IDLE = ColorUtil.rgba(40, 46, 61, 46);
    private static final int WM_SHADOW_IDLE = ColorUtil.rgba(0, 0, 0, 68);
    private static final int WM_BG = ColorUtil.rgba(13, 15, 21, 200);

    public final BooleanSetting watermark = new BooleanSetting("Инфо-бар", true, "Показывать верхний инфо-бар");
    public final ModeSetting accentMode = new ModeSetting("Цвет акцента", ACCENT_THEME, List.of(ACCENT_THEME, ACCENT_CUSTOM), "Выбор цвета акцента: цвет темы или кастомный")
            .withModeTranslation(ACCENT_THEME, "mode.theme")
            .withModeTranslation(ACCENT_CUSTOM, "mode.custom");
    public final ColorSetting customAccent = new ColorSetting("Кастомный цвет", Theme.DEFAULT_THEME.getFirstColor(), false, "Собственный цвет акцента", () -> accentMode.is(ACCENT_CUSTOM));
    public final BooleanSetting showFps = new BooleanSetting("FPS", true, "Показывать счетчик кадров");
    public final BooleanSetting showPing = new BooleanSetting("Пинг", true, "Показывать пинг до сервера");
    public final BooleanSetting showServer = new BooleanSetting("Сервер", true, "Показывать адрес сервера");
    public final OrderSetting watermarkOrder = new OrderSetting(
            "Порядок инфо-бара",
            List.of(ITEM_PLAYER, ITEM_SERVER, ITEM_PING, ITEM_FPS),
            "Перетащите блоки для смены порядка",
            watermark::isEnabled
    )
            .withItemTranslation(ITEM_PLAYER, "module.hud.order.player")
            .withItemTranslation(ITEM_SERVER, "module.hud.order.server")
            .withItemTranslation(ITEM_PING, "module.hud.order.ping")
            .withItemTranslation(ITEM_FPS, "module.hud.order.fps")
            .withItemActive(ITEM_SERVER, showServer::isEnabled)
            .withItemActive(ITEM_PING, showPing::isEnabled)
            .withItemActive(ITEM_FPS, showFps::isEnabled);

    private float wmHoverAnim = 0.0f;
    private float wmShowAnim = 0.0f;
    private float wmWidthAnim = 0.0f;
    private long lastAnimTime = 0;
    private final AnimUtil.RollingCounter fpsCounter = AnimUtil.counter(0.24f);
    private final AnimUtil.RollingCounter pingCounter = AnimUtil.counter(0.24f);

    public HUDModule() {
        super("HUD", "Отображает интерфейс клиента на экране", Category.RENDER);
        setTranslationKey("module.hud");
        watermark.setTranslationKey("module.hud.watermark");
        watermarkOrder.setTranslationKey("module.hud.watermark_order");
        accentMode.setTranslationKey("module.hud.accent_mode");
        customAccent.setTranslationKey("module.hud.custom_accent");
        showFps.setTranslationKey("module.hud.fps");
        showPing.setTranslationKey("module.hud.ping");
        showServer.setTranslationKey("module.hud.server");
        addSettings(watermark, watermarkOrder, accentMode, customAccent, showFps, showPing, showServer);
        setEnabled(true);
    }

    public int getAccentColor() {
        if (accentMode.is(ACCENT_CUSTOM)) {
            return customAccent.get();
        }
        return Theme.current.flowFirst();
    }

    public int getSecondAccentColor() {
        if (accentMode.is(ACCENT_CUSTOM)) {
            return customAccent.get();
        }
        return Theme.current.flowSecond();
    }

    @EventTarget
    public void onDisplay(EventDisplay event) {
        if (mc == null || mc.level == null || mc.player == null) {
            return;
        }

        if (mc.gui != null && mc.gui.hud != null && mc.gui.hud.isHidden()) {
            return;
        }

        long now = System.currentTimeMillis();
        float dt = AnimUtil.deltaSeconds(lastAnimTime, now);
        lastAnimTime = now;

        float showTarget = watermark.isEnabled() ? 1.0f : 0.0f;
        wmShowAnim = AnimUtil.approach(wmShowAnim, showTarget, dt, 14.0f, 0.002f);
        if (wmShowAnim <= 0.01f && !watermark.isEnabled()) {
            wmShowAnim = 0.0f;
            return;
        }

        GuiGraphicsExtractor g = event.graphics();
        int accent = getAccentColor();
        int accentSecond = getSecondAccentColor();

        renderWatermark(g, accent, accentSecond, dt);
    }

    private void renderWatermark(GuiGraphicsExtractor g, int accent, int accentSecond, float dt) {
        String clientName = Constants.getName();
        String userName = mc.getUser() != null ? mc.getUser().getName() : Lang.tr("hud.defaultPlayer");
        String serverIp = mc.getCurrentServer() != null ? mc.getCurrentServer().ip : Lang.tr("hud.singleplayer");

        int ping = 0;
        if (mc.player != null && mc.getConnection() != null) {
            PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            if (info != null) {
                ping = Math.max(0, info.getLatency());
            }
        }
        int fps = Math.max(0, mc.getFps());
        pingCounter.update(ping, dt);
        fpsCounter.update(fps, dt);
        String pingUnit = Lang.tr("hud.msUnit");
        String fpsUnit = Lang.tr("hud.fpsUnit");

        float textSize = 9.5f;
        float logoSize = 14.0f;
        float logoSpacing = 3.0f;
        float pad = 6.0f;
        float divW = 1.0f;
        float divSpacing = 8.0f;
        float pillH = 22.0f;
        float sepW = divSpacing * 2.0f + divW;

        float titleW = MsdfFonts.SF_BOLD.width(clientName, textSize);
        float logoW = MsdfFonts.LOGO.width(GuiStyle.GLYPH_LOGO, logoSize);

        List<String> order = watermarkOrder.get();
        float totalW = pad + logoW + logoSpacing + titleW;
        for (String item : order) {
            float itemW = watermarkItemWidth(item, userName, serverIp, pingUnit, fpsUnit, textSize);
            if (itemW > 0.0f) {
                totalW += sepW + itemW;
            }
        }
        totalW += pad;

        if (wmWidthAnim <= 1.0f) {
            wmWidthAnim = totalW;
        } else {
            wmWidthAnim = AnimUtil.approach(wmWidthAnim, totalW, dt, 16.0f, 0.05f);
        }
        float drawW = Math.max(20.0f, wmWidthAnim);
        float alpha = AnimUtil.clamp01(wmShowAnim);
        float slideY = (1.0f - alpha) * -6.0f;

        float pillX = 10.0f + DragManager.INSTANCE.offsetX(WATERMARK_DRAG_ID);
        float pillY = 10.0f + DragManager.INSTANCE.offsetY(WATERMARK_DRAG_ID) + slideY;

        boolean hovered = DragManager.INSTANCE.isHovered(WATERMARK_DRAG_ID);
        float target = hovered ? 1.0f : 0.0f;
        wmHoverAnim = AnimUtil.approach(wmHoverAnim, target, dt, 14.0f);

        int outlineLeft = ColorMath.lerp(WM_BORDER_IDLE, ColorMath.multiplyAlpha(accent, 0.90f), wmHoverAnim);
        int outlineRight = ColorMath.lerp(WM_BORDER_IDLE, ColorMath.multiplyAlpha(accentSecond, 0.90f), wmHoverAnim);
        int shadowCol = ColorMath.lerp(WM_SHADOW_IDLE, ColorMath.multiplyAlpha(Theme.current.flowMid(), 0.35f), wmHoverAnim);

        DrawRect.create()
                .bounds(pillX, pillY, drawW, pillH)
                .rounding(6.0f)
                .bg(WM_BG)
                .blur(2)
                .glass(true)
                .shadow(10.0f + wmHoverAnim * 4.0f, 0.0f, 0.0f, shadowCol)
                .outlineGradientH(1.0f, outlineLeft, outlineRight)
                .alpha(alpha)
                .draggable(WATERMARK_DRAG_ID)
                .render(g);

        boolean clip = drawW < totalW - 0.5f;
        if (clip) {
            g.enableScissor((int) Math.floor(pillX), (int) Math.floor(pillY), (int) Math.ceil(pillX + drawW), (int) Math.ceil(pillY + pillH));
        }
        float curX = pillX + pad;

        Text.of(MsdfFonts.LOGO, GuiStyle.GLYPH_LOGO, curX, pillY + 5.0f, logoSize)
                .horizontalGradient(ColorMath.multiplyAlpha(accent, alpha), ColorMath.multiplyAlpha(accentSecond, alpha))
                .render(g);
        curX += logoW + logoSpacing;

        Text.of(MsdfFonts.SF_BOLD, clientName, curX, pillY + 5.5f, textSize)
                .horizontalGradient(ColorMath.multiplyAlpha(accent, alpha), ColorMath.multiplyAlpha(accentSecond, alpha))
                .render(g);
        curX += titleW + divSpacing;

        int infoColor = ColorMath.multiplyAlpha(GuiStyle.TEXT_PRIMARY, alpha);
        for (String item : order) {
            if (!isWatermarkItemEnabled(item)) continue;

            curX = drawDivider(g, curX, pillY, pillH, divW, divSpacing, alpha);
            if (ITEM_PLAYER.equals(item)) {
                Draw.text(g, MsdfFonts.SF_MEDIUM, userName, curX, pillY + 5.5f, textSize, infoColor);
                curX += MsdfFonts.SF_MEDIUM.width(userName, textSize) + divSpacing;
            } else if (ITEM_SERVER.equals(item)) {
                Draw.text(g, MsdfFonts.SF_MEDIUM, serverIp, curX, pillY + 5.5f, textSize, infoColor);
                curX += MsdfFonts.SF_MEDIUM.width(serverIp, textSize) + divSpacing;
            } else if (ITEM_PING.equals(item)) {
                curX += pingCounter.renderWithSuffix(g, MsdfFonts.SF_MEDIUM, pingUnit, curX, pillY + 5.5f, textSize, infoColor) + divSpacing;
            } else if (ITEM_FPS.equals(item)) {
                curX += fpsCounter.renderWithSuffix(g, MsdfFonts.SF_MEDIUM, fpsUnit, curX, pillY + 5.5f, textSize, infoColor) + divSpacing;
            }
        }
        if (clip) {
            g.disableScissor();
        }
    }

    private boolean isWatermarkItemEnabled(String item) {
        return switch (item) {
            case ITEM_PLAYER -> true;
            case ITEM_SERVER -> showServer.isEnabled();
            case ITEM_PING -> showPing.isEnabled();
            case ITEM_FPS -> showFps.isEnabled();
            default -> false;
        };
    }

    private float watermarkItemWidth(String item, String userName, String serverIp, String pingUnit, String fpsUnit, float textSize) {
        return switch (item) {
            case ITEM_PLAYER -> MsdfFonts.SF_MEDIUM.width(userName, textSize);
            case ITEM_SERVER -> showServer.isEnabled() ? MsdfFonts.SF_MEDIUM.width(serverIp, textSize) : 0.0f;
            case ITEM_PING -> showPing.isEnabled()
                    ? pingCounter.width(MsdfFonts.SF_MEDIUM, textSize) + MsdfFonts.SF_MEDIUM.width(pingUnit, textSize)
                    : 0.0f;
            case ITEM_FPS -> showFps.isEnabled()
                    ? fpsCounter.width(MsdfFonts.SF_MEDIUM, textSize) + MsdfFonts.SF_MEDIUM.width(fpsUnit, textSize)
                    : 0.0f;
            default -> 0.0f;
        };
    }

    private float drawDivider(GuiGraphicsExtractor g, float curX, float pillY, float pillH, float divW, float divSpacing, float alpha) {
        Draw.rect(g, curX, pillY + 5.0f, divW, pillH - 10.0f, 0.5f, ColorMath.multiplyAlpha(GuiStyle.BORDER_MODAL, alpha));
        return curX + divW + divSpacing;
    }
}
