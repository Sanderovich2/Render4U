package dev.render4u.render.display.element;

import dev.render4u.render.display.blur.Blur;
import dev.render4u.render.display.shape.RoundedRect;
import dev.render4u.render.display.shape.Shadow;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class DrawRect implements DrawElement {
    public float x = 0.0F;
    public float y = 0.0F;
    public float width = 0.0F;
    public float height = 0.0F;

    public int bg = 0;
    public int bgTopLeft = 0;
    public int bgTopRight = 0;
    public int bgBottomRight = 0;
    public int bgBottomLeft = 0;
    public boolean hasBg = false;

    public int blur = 0;
    public int blurTint = 0;
    public boolean glass = true;
    public String dragId;

    public DrawOutline outline;
    public DrawRounding rounding;
    public DrawShadow shadow;

    public float alpha = 1.0F;

    public DrawRect() {
    }

    public DrawRect(float width, float height) {
        size(width, height);
    }

    public static DrawRect create() {
        return new DrawRect();
    }

    public static DrawRect of(float width, float height) {
        return new DrawRect(width, height);
    }

    public static DrawRect of(float x, float y, float width, float height) {
        return new DrawRect(width, height).position(x, y);
    }

    public DrawRect size(float width, float height) {
        this.width = width;
        this.height = height;
        return this;
    }

    public DrawRect position(float x, float y) {
        this.x = x;
        this.y = y;
        return this;
    }

    public DrawRect bounds(float x, float y, float width, float height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        return this;
    }

    public DrawRect bg(int color) {
        this.bg = color;
        this.bgTopLeft = color;
        this.bgTopRight = color;
        this.bgBottomRight = color;
        this.bgBottomLeft = color;
        this.hasBg = color != 0;
        return this;
    }

    public DrawRect bgGradientH(int left, int right) {
        this.bgTopLeft = left;
        this.bgBottomLeft = left;
        this.bgTopRight = right;
        this.bgBottomRight = right;
        this.hasBg = true;
        return this;
    }

    public DrawRect bgGradientV(int top, int bottom) {
        this.bgTopLeft = top;
        this.bgTopRight = top;
        this.bgBottomLeft = bottom;
        this.bgBottomRight = bottom;
        this.hasBg = true;
        return this;
    }

    public DrawRect bgCorners(int topLeft, int topRight, int bottomRight, int bottomLeft) {
        this.bgTopLeft = topLeft;
        this.bgTopRight = topRight;
        this.bgBottomRight = bottomRight;
        this.bgBottomLeft = bottomLeft;
        this.hasBg = true;
        return this;
    }

    public DrawRect blur(int strength) {
        this.blur = strength;
        return this;
    }

    public DrawRect blur(int strength, int tint) {
        this.blur = strength;
        this.blurTint = tint;
        return this;
    }

    public DrawRect draggable(String dragId) {
        this.dragId = dragId;
        return this;
    }

    public DrawRect glass(boolean glass) {
        this.glass = glass;
        return this;
    }

    public DrawRect outline(DrawOutline outline) {
        this.outline = outline;
        return this;
    }

    public DrawRect outline(float thickness, int color) {
        this.outline = new DrawOutline(thickness, color);
        return this;
    }

    public DrawRect outlineGradientH(float thickness, int left, int right) {
        this.outline = new DrawOutline(thickness, left).horizontalGradient(left, right);
        return this;
    }

    public DrawRect outline(float up, float down, float left, float right, int color) {
        this.outline = new DrawOutline().sides(up, down, left, right).color(color);
        return this;
    }

    public DrawRect rounding(DrawRounding rounding) {
        this.rounding = rounding;
        return this;
    }

    public DrawRect rounding(float radius) {
        this.rounding = new DrawRounding(radius);
        return this;
    }

    public DrawRect rounding(float leftUp, float rightUp, float rightDown, float leftDown) {
        this.rounding = new DrawRounding(leftUp, rightUp, rightDown, leftDown);
        return this;
    }

    public DrawRect shadow(DrawShadow shadow) {
        this.shadow = shadow;
        return this;
    }

    public DrawRect shadow(float blur, float offsetX, float offsetY, int color) {
        this.shadow = new DrawShadow(blur, offsetX, offsetY, color);
        return this;
    }

    public DrawRect alpha(float alpha) {
        this.alpha = Math.clamp(alpha, 0.0F, 1.0F);
        return this;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, float posX, float posY) {
        render(graphics, posX, posY, this.width, this.height);
    }

    public void render(GuiGraphicsExtractor graphics) {
        render(graphics, this.x, this.y, this.width, this.height);
    }

    public void render(GuiGraphicsExtractor graphics, float posX, float posY, float overrideWidth, float overrideHeight) {
        if (dragId != null) {
            dev.render4u.render.drag.DragManager.INSTANCE.register(dragId, posX, posY, overrideWidth, overrideHeight, 0.0f, true);
        }
        this.x = posX;
        this.y = posY;
        if (overrideWidth <= 0.0F || overrideHeight <= 0.0F || alpha <= 0.0F) {
            return;
        }

        float rTL = rounding != null ? rounding.LeftUp : 0.0F;
        float rTR = rounding != null ? rounding.RightUp : 0.0F;
        float rBR = rounding != null ? rounding.RightDown : 0.0F;
        float rBL = rounding != null ? rounding.LeftDown : 0.0F;

        boolean hasOutline = outline != null && outline.isEnabled();
        if (blur > 0 || hasOutline) {
            float maxPacked = 31.5F;
            rTL = Math.min(rTL, maxPacked);
            rTR = Math.min(rTR, maxPacked);
            rBR = Math.min(rBR, maxPacked);
            rBL = Math.min(rBL, maxPacked);
        }

        if (shadow != null && shadow.enabled) {
            shadow.render(graphics, posX, posY, overrideWidth, overrideHeight, rounding, alpha);
        }

        boolean shouldRenderBg = hasBg || bg != 0;
        int tl = shouldRenderBg ? (bgTopLeft != 0 ? bgTopLeft : bg) : 0;
        int tr = shouldRenderBg ? (bgTopRight != 0 ? bgTopRight : bg) : 0;
        int br = shouldRenderBg ? (bgBottomRight != 0 ? bgBottomRight : bg) : 0;
        int bl = shouldRenderBg ? (bgBottomLeft != 0 ? bgBottomLeft : bg) : 0;

        if (blur > 0) {
            Blur b = Blur.of(posX, posY, overrideWidth, overrideHeight)
                    .radius(rTL, rTR, rBR, rBL)
                    .strength(blur)
                    .glass(glass)
                    .alpha(alpha);
            if (shouldRenderBg) {
                if (blurTint != 0) {
                    b.corners(blendOver(blurTint, tl), blendOver(blurTint, tr), blendOver(blurTint, br), blendOver(blurTint, bl));
                } else {
                    b.corners(tl, tr, br, bl);
                }
                shouldRenderBg = false;
            } else if (blurTint != 0) {
                b.tint(blurTint);
            }
            b.render(graphics);
        }

        if (shouldRenderBg) {
            RoundedRect.of(posX, posY, overrideWidth, overrideHeight)
                    .radius(rTL, rTR, rBR, rBL)
                    .corners(tl, tr, br, bl)
                    .alpha(alpha)
                    .render(graphics);
        }

        if (hasOutline) {
            outline.render(graphics, posX, posY, overrideWidth, overrideHeight, rounding, alpha);
        }
    }

    private static int blendOver(int dst, int src) {
        float sa = ((src >>> 24) & 0xFF) / 255.0F;
        float da = ((dst >>> 24) & 0xFF) / 255.0F;
        float outA = sa + da * (1.0F - sa);
        if (outA <= 0.0F) {
            return 0;
        }
        float wDst = da * (1.0F - sa);
        int r = Math.clamp(Math.round((((dst >>> 16) & 0xFF) * wDst + ((src >>> 16) & 0xFF) * sa) / outA), 0, 255);
        int g = Math.clamp(Math.round((((dst >>> 8) & 0xFF) * wDst + ((src >>> 8) & 0xFF) * sa) / outA), 0, 255);
        int b = Math.clamp(Math.round(((dst & 0xFF) * wDst + (src & 0xFF) * sa) / outA), 0, 255);
        int a = Math.clamp(Math.round(outA * 255.0F), 0, 255);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public void drawShadow(GuiGraphicsExtractor graphics, float blur, float offsetX, float offsetY) {
        drawShadow(graphics, this.x, this.y, blur, offsetX, offsetY, ColorUtil.rgba(0, 0, 0, 128));
    }

    public void drawShadow(GuiGraphicsExtractor graphics, float blur, float offsetX, float offsetY, int color) {
        drawShadow(graphics, this.x, this.y, blur, offsetX, offsetY, color);
    }

    public void drawShadow(GuiGraphicsExtractor graphics, float posX, float posY, float blur, float offsetX, float offsetY) {
        drawShadow(graphics, posX, posY, blur, offsetX, offsetY, ColorUtil.rgba(0, 0, 0, 128));
    }

    public void drawShadow(GuiGraphicsExtractor graphics, float posX, float posY, float blur, float offsetX, float offsetY, int color) {
        if (width <= 0.0F || height <= 0.0F || alpha <= 0.0F) {
            return;
        }

        float rTL = rounding != null ? rounding.LeftUp : 0.0F;
        float rTR = rounding != null ? rounding.RightUp : 0.0F;
        float rBR = rounding != null ? rounding.RightDown : 0.0F;
        float rBL = rounding != null ? rounding.LeftDown : 0.0F;

        Shadow.of(posX, posY, width, height)
                .radius(rTL, rTR, rBR, rBL)
                .offset(offsetX, offsetY)
                .blur(blur)
                .color(color)
                .alpha(alpha)
                .render(graphics);
    }
}
