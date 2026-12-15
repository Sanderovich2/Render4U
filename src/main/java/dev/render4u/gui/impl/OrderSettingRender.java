package dev.render4u.gui.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.render4u.config.ConfigManager;
import dev.render4u.gui.ClickGuiScreen;
import dev.render4u.gui.GuiStyle;
import dev.render4u.module.setting.OrderSetting;
import dev.render4u.module.setting.Setting;
import dev.render4u.render.display.Draw;
import dev.render4u.render.display.element.DrawRect;
import dev.render4u.render.font.msdf.MsdfFonts;
import dev.render4u.render.font.msdf.Text;
import dev.render4u.theme.Theme;
import dev.render4u.util.Lang;
import dev.render4u.util.color.ColorMath;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

public class OrderSettingRender extends SettingRender {
    private static final float CHIP_FONT_SIZE = 8.2f;
    private static final float CHIP_PAD_X = 12.0f;
    private static final float CHIP_HEIGHT = 18.0f;
    private static final float CHIP_GAP = 4.5f;
    private static final float TRAY_PAD = 4.0f;
    private static final float LABEL_HEIGHT = 14.0f;
    private static final float RESET_FONT_SIZE = 8.6f;
    private static final float RESET_PAD_X = 8.0f;
    private static final float RESET_HEIGHT = 13.0f;
    private static final float SLOT_ANIM_SPEED = 22.0f;
    private static final int TRAY_SECTION_IDLE = ColorUtil.rgb(91, 100, 118);
    private static final int CHIP_IDLE_BORDER = ColorUtil.rgba(255, 255, 255, 28);
    private static final int CHIP_TEXT_IDLE = ColorUtil.rgb(209, 213, 219);
    private static final int CHIP_DRAG_SHADOW = ColorUtil.rgba(0, 0, 0, 120);

    private OrderSetting draggingSetting = null;
    private String draggingItem = null;
    private float dragOffsetX = 0.0f;
    private float dragOffsetY = 0.0f;
    private float dragMouseX = 0.0f;
    private float dragMouseY = 0.0f;
    private boolean movedDuringDrag = false;

    public OrderSettingRender(ClickGuiScreen gui) {
        super(gui);
    }

    public void clearDrag() {
        if (draggingSetting != null && movedDuringDrag) {
            ConfigManager.save();
        }
        draggingSetting = null;
        draggingItem = null;
        movedDuringDrag = false;
    }

    private record Slot(String item, int index, float x, float y, float w, float h) {
    }

    private static final class TrayLayout {
        final float trayY;
        final float trayH;
        final List<Slot> slots;

        TrayLayout(float trayY, float trayH, List<Slot> slots) {
            this.trayY = trayY;
            this.trayH = trayH;
            this.slots = slots;
        }
    }

    private TrayLayout computeLayout(OrderSetting os, float x, float y, float w, float k) {
        float trayY = y + LABEL_HEIGHT * k + 4.0f * k;
        float pad = TRAY_PAD * k;
        float chipH = CHIP_HEIGHT * k;
        float gap = CHIP_GAP * k;
        float minX = x + pad;
        float maxX = x + w - pad;

        float curX = minX;
        float curY = trayY + pad;
        int rows = 1;

        List<String> items = os.get();
        List<Slot> slots = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            String item = items.get(i);
            String label = os.getItemDisplayName(item);
            float chipW = MsdfFonts.SF_MEDIUM.width(label, CHIP_FONT_SIZE * k) + CHIP_PAD_X * k;
            if (curX + chipW > maxX && curX > minX) {
                curX = minX;
                curY += chipH + gap;
                rows++;
            }
            slots.add(new Slot(item, i, curX, curY, chipW, chipH));
            curX += chipW + gap;
        }

        float trayH = rows * chipH + (rows - 1) * gap + pad * 2.0f;
        return new TrayLayout(trayY, trayH, slots);
    }

    private float[] resetBounds(float x, float y, float w, float k) {
        String label = Lang.tr("reset");
        float btnW = MsdfFonts.SF_MEDIUM.width(label, RESET_FONT_SIZE * k) + RESET_PAD_X * k;
        float btnH = RESET_HEIGHT * k;
        float btnX = x + w - btnW;
        float btnY = y - 1.0f * k;
        return new float[]{btnX, btnY, btnW, btnH};
    }

    @Override
    public float height(Setting<?> s, float k) {
        OrderSetting os = (OrderSetting) s;
        TrayLayout layout = computeLayout(os, 0.0f, 0.0f, GuiStyle.MODAL_INNER_W * k, k);
        return LABEL_HEIGHT * k + 4.0f * k + layout.trayH + 6.0f * k;
    }

    @Override
    public void render(GuiGraphicsExtractor g, Setting<?> s, float x, float y, float w, float k, float a, float mx, float my, float dt) {
        OrderSetting os = (OrderSetting) s;
        TrayLayout layout = computeLayout(os, x, y, w, k);
        boolean isDraggingThis = (draggingSetting == os && draggingItem != null);

        int accent = Theme.current.flowFirst();
        int accentSecond = Theme.current.flowSecond();

        Draw.text(g, MsdfFonts.SF_MEDIUM, os.getDisplayName(), x, y, 10.0f * k, ColorMath.multiplyAlpha(GuiStyle.TEXT_PRIMARY, a));

        boolean modified = !os.isDefault();
        float[] rb = resetBounds(x, y, w, k);
        boolean resetHovered = modified && !isDraggingThis && GuiStyle.isHovered(rb[0], rb[1], rb[2], rb[3], mx, my);
        float resetHov = gui.animSettingValue("ord_rst_" + os.getConfigKey(), resetHovered ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
        float modAnim = gui.animSettingValue("ord_mod_" + os.getConfigKey(), modified ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);

        float bgVis = Math.max(modAnim * 0.45f, resetHov);
        if (bgVis > 0.01f) {
            int bgLeft = ColorMath.lerp(GuiStyle.BG_ROW_HOVER, ColorMath.multiplyAlpha(accent, 0.24f), resetHov);
            int bgRight = ColorMath.lerp(GuiStyle.BG_ROW_HOVER, ColorMath.multiplyAlpha(accentSecond, 0.24f), resetHov);
            Draw.gradH(g, rb[0], rb[1], rb[2], rb[3], 3.5f * k,
                    ColorMath.multiplyAlpha(bgLeft, a * bgVis), ColorMath.multiplyAlpha(bgRight, a * bgVis));
        }

        String resetLabel = Lang.tr("reset");
        float labelX = rb[0] + (RESET_PAD_X * 0.5f) * k;
        float labelY = y + 0.8f * k;
        if (modAnim > 0.05f && resetHov < 0.99f) {
            int colLeft = ColorMath.lerp(GuiStyle.TEXT_DIM, accent, modAnim);
            int colRight = ColorMath.lerp(GuiStyle.TEXT_DIM, accentSecond, modAnim);
            colLeft = ColorMath.lerp(colLeft, ColorUtil.WHITE, resetHov);
            colRight = ColorMath.lerp(colRight, ColorUtil.WHITE, resetHov);
            Text.of(MsdfFonts.SF_MEDIUM, resetLabel, labelX, labelY, RESET_FONT_SIZE * k)
                    .horizontalGradient(ColorMath.multiplyAlpha(colLeft, a), ColorMath.multiplyAlpha(colRight, a))
                    .render(g);
        } else {
            int idleCol = ColorMath.lerp(TRAY_SECTION_IDLE, ColorUtil.WHITE, resetHov);
            Draw.text(g, MsdfFonts.SF_MEDIUM, resetLabel, labelX, labelY, RESET_FONT_SIZE * k,
                    ColorMath.multiplyAlpha(idleCol, a * (0.75f + 0.25f * modAnim)));
        }

        DrawRect.create()
                .bounds(x, layout.trayY, w, layout.trayH)
                .rounding(7.0f * k)
                .bg(GuiStyle.BG_SURFACE)
                .outline(1.0f, GuiStyle.BORDER_SUBTLE)
                .alpha(a)
                .render(g);

        Slot draggedSlot = null;
        for (Slot slot : layout.slots) {
            String posKeyX = "ord_x_" + os.getConfigKey() + "_" + slot.item();
            String posKeyY = "ord_y_" + os.getConfigKey() + "_" + slot.item();
            if (!gui.hasSettingAnim(posKeyX)) {
                gui.setSettingAnim(posKeyX, slot.x() - x);
            }
            if (!gui.hasSettingAnim(posKeyY)) {
                gui.setSettingAnim(posKeyY, slot.y() - layout.trayY);
            }
            float drawX = x + gui.animSettingValue(posKeyX, slot.x() - x, dt, SLOT_ANIM_SPEED);
            float drawY = layout.trayY + gui.animSettingValue(posKeyY, slot.y() - layout.trayY, dt, SLOT_ANIM_SPEED);

            if (isDraggingThis && slot.item().equals(draggingItem)) {
                draggedSlot = slot;
                continue;
            }
            boolean chipHovered = !isDraggingThis && GuiStyle.isHovered(drawX, drawY, slot.w(), slot.h(), mx, my);
            renderChip(g, os, slot, drawX, drawY, k, a, dt, chipHovered, false, accent, accentSecond);
        }

        if (draggedSlot != null) {
            float minDragX = x + TRAY_PAD * k;
            float maxDragX = x + w - TRAY_PAD * k - draggedSlot.w();
            float minDragY = layout.trayY + TRAY_PAD * k - 1.5f * k;
            float maxDragY = layout.trayY + layout.trayH - TRAY_PAD * k - draggedSlot.h();
            float drawX = Math.max(minDragX, Math.min(maxDragX, dragMouseX - dragOffsetX));
            float drawY = Math.max(minDragY, Math.min(maxDragY, dragMouseY - dragOffsetY));
            renderChip(g, os, draggedSlot, drawX, drawY, k, a, dt, true, true, accent, accentSecond);
        }
    }

    private void renderChip(GuiGraphicsExtractor g, OrderSetting os, Slot slot, float drawX, float drawY,
                            float k, float a, float dt,
                            boolean isHovered, boolean isDragged, int accent, int accentSecond) {
        float hov = gui.animSettingValue("ord_hov_" + os.getConfigKey() + "_" + slot.item(), isHovered ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);
        float dragLift = gui.animSettingValue("ord_drag_" + os.getConfigKey() + "_" + slot.item(), isDragged ? 1.0f : 0.0f, dt, GuiStyle.ANIM_SPEED_FAST);

        float chipAlpha = a * (os.isItemActive(slot.item()) || isDragged || hov > 0.05f ? 1.0f : 0.55f);
        int bgLeft = ColorMath.lerp(GuiStyle.BG_CONTROL, GuiStyle.BG_CONTROL_HOVER, Math.max(dragLift, hov));
        int bgRight = ColorMath.lerp(bgLeft, ColorMath.multiplyAlpha(accentSecond, 0.35f), dragLift * 0.65f);
        int hoverBorderLeft = GuiStyle.hoverOutlineColor(GuiStyle.BORDER_SUBTLE, accent, hov);
        int hoverBorderRight = GuiStyle.hoverOutlineColor(GuiStyle.BORDER_SUBTLE, accentSecond, hov);
        int borderLeft = ColorMath.lerp(hoverBorderLeft, accent, dragLift);
        int borderRight = ColorMath.lerp(hoverBorderRight, accentSecond, dragLift);

        DrawRect chip = DrawRect.create()
                .bounds(drawX, drawY - dragLift * 1.5f * k, slot.w(), slot.h())
                .rounding(GuiStyle.CHIP_ROUNDING * k)
                .bgGradientH(bgLeft, bgRight)
                .outlineGradientH(1.0f, borderLeft, borderRight)
                .alpha(chipAlpha);
        if (dragLift > 0.02f) {
            chip.shadow(8.0f * k, 0.0f, 2.0f * k, ColorMath.multiplyAlpha(CHIP_DRAG_SHADOW, dragLift));
        }
        chip.render(g);

        int textCol = ColorMath.lerp(CHIP_TEXT_IDLE, ColorUtil.WHITE, Math.max(dragLift, hov));
        String label = os.getItemDisplayName(slot.item());
        Draw.text(g, isDragged ? MsdfFonts.SF_SEMIBOLD : MsdfFonts.SF_MEDIUM, label,
                drawX + (CHIP_PAD_X * 0.5f) * k, drawY - dragLift * 1.5f * k + 4.0f * k, CHIP_FONT_SIZE * k,
                ColorMath.multiplyAlpha(textCol, chipAlpha));
    }

    @Override
    public boolean click(Setting<?> s, float mx, float my, float x, float y, float w, float k, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT && button != 0) {
            return false;
        }
        OrderSetting os = (OrderSetting) s;
        float[] rb = resetBounds(x, y, w, k);
        if (GuiStyle.isHovered(rb[0], rb[1], rb[2], rb[3], mx, my)) {
            if (!os.isDefault()) {
                clearDrag();
                os.reset();
                ConfigManager.save();
            }
            return true;
        }
        TrayLayout layout = computeLayout(os, x, y, w, k);
        for (Slot slot : layout.slots) {
            if (GuiStyle.isHovered(slot.x(), slot.y(), slot.w(), slot.h(), mx, my)) {
                draggingSetting = os;
                draggingItem = slot.item();
                dragOffsetX = mx - slot.x();
                dragOffsetY = my - slot.y();
                dragMouseX = mx;
                dragMouseY = my;
                movedDuringDrag = false;
                return true;
            }
        }
        return false;
    }

    @Override
    public void drag(Setting<?> s, float mx, float my, float x, float y, float w, float k) {
        if (draggingSetting != s || draggingItem == null) {
            return;
        }
        OrderSetting os = (OrderSetting) s;
        dragMouseX = mx;
        dragMouseY = my;

        TrayLayout layout = computeLayout(os, x, y, w, k);
        int currentIndex = -1;
        Slot draggedSlot = null;
        for (Slot slot : layout.slots) {
            if (slot.item().equals(draggingItem)) {
                currentIndex = slot.index();
                draggedSlot = slot;
                break;
            }
        }
        if (currentIndex < 0 || draggedSlot == null) {
            return;
        }

        float pointerCenterX = (mx - dragOffsetX) + draggedSlot.w() * 0.5f;
        float pointerCenterY = (my - dragOffsetY) + draggedSlot.h() * 0.5f;

        int targetIndex = currentIndex;
        float bestDist = Float.MAX_VALUE;
        for (Slot slot : layout.slots) {
            float sx = slot.x() + slot.w() * 0.5f;
            float sy = slot.y() + slot.h() * 0.5f;
            float dy = Math.abs(pointerCenterY - sy);
            float dx = Math.abs(pointerCenterX - sx);
            float score = dy * 3.0f + dx;
            if (score < bestDist) {
                bestDist = score;
                targetIndex = slot.index();
            }
        }

        if (targetIndex != currentIndex) {
            Slot target = layout.slots.get(targetIndex);
            boolean pastHalf = targetIndex > currentIndex
                    ? pointerCenterX > target.x() + target.w() * 0.35f
                    : pointerCenterX < target.x() + target.w() * 0.65f;
            boolean differentRow = Math.abs(target.y() - draggedSlot.y()) > 1.0f;
            if (pastHalf || differentRow) {
                os.move(currentIndex, targetIndex);
                movedDuringDrag = true;
            }
        }
    }

    @Override
    public void release(Setting<?> s) {
        if (draggingSetting == s && draggingItem != null) {
            draggingSetting = null;
            draggingItem = null;
            if (movedDuringDrag) {
                ConfigManager.save();
            }
            movedDuringDrag = false;
        }
    }
}
