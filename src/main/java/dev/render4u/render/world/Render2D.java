package dev.render4u.render.world;

import dev.render4u.render.display.element.DrawElement;
import dev.render4u.render.display.element.DrawRect;
import dev.render4u.render.display.shape.Line;
import dev.render4u.render.display.shape.RoundedRect;
import dev.render4u.render.font.msdf.MsdfFont;
import dev.render4u.render.font.msdf.MsdfFonts;
import dev.render4u.render.font.msdf.Text;
import dev.render4u.render.font.ttf.TTFFont;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

public final class Render2D {
    private static final float NAMETAG_PAD_X = 6.0F;
    private static final float NAMETAG_PAD_Y = 3.0F;
    private static final float NAMETAG_RADIUS = 4.0F;
    private static final float NAMETAG_DEFAULT_SIZE = 10.0F;

    private static final Vector2f SCRATCH_A = new Vector2f();
    private static final Vector2f SCRATCH_B = new Vector2f();

    private Render2D() {
    }

    public static void drawLine(GuiGraphicsExtractor graphics, float x1, float y1, float x2, float y2, int color, float thickness) {
        Line.of(x1, y1, x2, y2)
                .thickness(thickness)
                .color(color)
                .render(graphics);
    }

    public static void draw2DLine(GuiGraphicsExtractor graphics, double pos3D_X, double pos3D_Y, double pos3D_Z, float screen2D_X, float screen2D_Y, int color, float thickness) {
        if (!Render3D.project(graphics, pos3D_X, pos3D_Y, pos3D_Z, SCRATCH_A)) {
            return;
        }
        drawLine(graphics, screen2D_X, screen2D_Y, SCRATCH_A.x, SCRATCH_A.y, color, thickness);
    }

    public static void draw2DLine(GuiGraphicsExtractor graphics, float pos3D_X, float pos3D_Y, float pos3D_Z, float screen2D_X, float screen2D_Y, int color, float thickness) {
        draw2DLine(graphics, (double) pos3D_X, (double) pos3D_Y, (double) pos3D_Z, screen2D_X, screen2D_Y, color, thickness);
    }

    public static void draw2DElement(GuiGraphicsExtractor graphics, double pos3D_X, double pos3D_Y, double pos3D_Z, DrawElement element, float scale2D_X, float scale2D_Y) {
        if (element == null || !Render3D.project(graphics, pos3D_X, pos3D_Y, pos3D_Z, SCRATCH_A)) {
            return;
        }

        graphics.pose().pushMatrix();
        graphics.pose().translate(SCRATCH_A.x, SCRATCH_A.y);
        if (scale2D_X != 1.0F || scale2D_Y != 1.0F) {
            graphics.pose().scale(scale2D_X, scale2D_Y);
        }
        if (element instanceof DrawRect rect) {
            rect.render(graphics, -rect.width * 0.5F, -rect.height * 0.5F);
        } else {
            element.render(graphics, 0.0F, 0.0F);
        }
        graphics.pose().popMatrix();
    }

    public static void draw2DElement(GuiGraphicsExtractor graphics, float pos3D_X, float pos3D_Y, float pos3D_Z, DrawElement element, float scale2D_X, float scale2D_Y) {
        draw2DElement(graphics, (double) pos3D_X, (double) pos3D_Y, (double) pos3D_Z, element, scale2D_X, scale2D_Y);
    }

    public static void draw2DElement(GuiGraphicsExtractor graphics, double pos3D_X, double pos3D_Y, double pos3D_Z, DrawElement element) {
        draw2DElement(graphics, pos3D_X, pos3D_Y, pos3D_Z, element, 1.0F, 1.0F);
    }

    public static void drawBox2D(GuiGraphicsExtractor graphics, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int color, float thickness) {
        Render3D.ScreenBox screen = Render3D.projectBox(graphics, minX, minY, minZ, maxX, maxY, maxZ);
        if (screen == null) {
            return;
        }

        drawLine(graphics, screen.minX(), screen.minY(), screen.maxX(), screen.minY(), color, thickness);
        drawLine(graphics, screen.maxX(), screen.minY(), screen.maxX(), screen.maxY(), color, thickness);
        drawLine(graphics, screen.maxX(), screen.maxY(), screen.minX(), screen.maxY(), color, thickness);
        drawLine(graphics, screen.minX(), screen.maxY(), screen.minX(), screen.minY(), color, thickness);
    }

    public static void drawBox2D(GuiGraphicsExtractor graphics, AABB box, int color, float thickness) {
        drawBox2D(graphics, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, color, thickness);
    }

    public static void drawCornerBox2D(GuiGraphicsExtractor graphics, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int color, float thickness, float cornerLength) {
        Render3D.ScreenBox screen = Render3D.projectBox(graphics, minX, minY, minZ, maxX, maxY, maxZ);
        if (screen == null) {
            return;
        }

        float x1 = screen.minX();
        float y1 = screen.minY();
        float x2 = screen.maxX();
        float y2 = screen.maxY();
        float len = Math.min(cornerLength, Math.min(screen.width() * 0.5F, screen.height() * 0.5F));

        drawLine(graphics, x1, y1, x1 + len, y1, color, thickness);
        drawLine(graphics, x1, y1, x1, y1 + len, color, thickness);

        drawLine(graphics, x2, y1, x2 - len, y1, color, thickness);
        drawLine(graphics, x2, y1, x2, y1 + len, color, thickness);

        drawLine(graphics, x1, y2, x1 + len, y2, color, thickness);
        drawLine(graphics, x1, y2, x1, y2 - len, color, thickness);

        drawLine(graphics, x2, y2, x2 - len, y2, color, thickness);
        drawLine(graphics, x2, y2, x2, y2 - len, color, thickness);
    }

    public static void drawCornerBox2D(GuiGraphicsExtractor graphics, AABB box, int color, float thickness, float cornerLength) {
        drawCornerBox2D(graphics, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, color, thickness, cornerLength);
    }

    public static void drawTracer(GuiGraphicsExtractor graphics, double targetX, double targetY, double targetZ, int color, float thickness) {
        Render3D.viewportCenter(graphics, SCRATCH_B);
        draw2DLine(graphics, targetX, targetY, targetZ, SCRATCH_B.x, SCRATCH_B.y, color, thickness);
    }

    public static void drawTracer(GuiGraphicsExtractor graphics, Vec3 target, int color, float thickness) {
        drawTracer(graphics, target.x, target.y, target.z, color, thickness);
    }

    public static void drawTracer(GuiGraphicsExtractor graphics, double targetX, double targetY, double targetZ, float originScreenX, float originScreenY, int color, float thickness) {
        draw2DLine(graphics, targetX, targetY, targetZ, originScreenX, originScreenY, color, thickness);
    }

    public static void drawNametag(GuiGraphicsExtractor graphics, TTFFont font, String text, double x, double y, double z, float size, int textColor, int bgColor) {
        if (font == null) {
            drawNametag(graphics, MsdfFonts.defaultFont(), text, x, y, z, size, textColor, bgColor);
            return;
        }
        if (!Render3D.project(graphics, x, y, z, SCRATCH_A)) {
            return;
        }

        renderNametagBackground(graphics, font.getStringWidth(text, size), font.getFontHeight(size), bgColor);
        font.drawString(graphics, text, SCRATCH_B.x + NAMETAG_PAD_X, SCRATCH_B.y + NAMETAG_PAD_Y, size, textColor);
    }

    public static void drawNametag(GuiGraphicsExtractor graphics, MsdfFont font, String text, double x, double y, double z, float size, int textColor, int bgColor) {
        if (!Render3D.project(graphics, x, y, z, SCRATCH_A)) {
            return;
        }

        MsdfFont f = font != null ? font : MsdfFonts.defaultFont();
        renderNametagBackground(graphics, f.width(text, size), f.lineHeight(size), bgColor);
        Text.of(f, text, SCRATCH_B.x + NAMETAG_PAD_X, SCRATCH_B.y + NAMETAG_PAD_Y, size).color(textColor).render(graphics);
    }

    public static void drawNametag(GuiGraphicsExtractor graphics, String text, double x, double y, double z, int textColor, int bgColor) {
        drawNametag(graphics, MsdfFonts.defaultFont(), text, x, y, z, NAMETAG_DEFAULT_SIZE, textColor, bgColor);
    }

    public static void drawDistanceTag(GuiGraphicsExtractor graphics, String label, double x, double y, double z, int color) {
        Vec3 cam = Render3D.getCameraPos();
        double dx = x - cam.x;
        double dy = y - cam.y;
        double dz = z - cam.z;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        String formatted = String.format("%s [%.1fm]", label, dist);
        drawNametag(graphics, formatted, x, y, z, ColorUtil.WHITE, color);
    }

    private static void renderNametagBackground(GuiGraphicsExtractor graphics, float textWidth, float textHeight, int bgColor) {
        float boxW = textWidth + NAMETAG_PAD_X * 2.0F;
        float boxH = textHeight + NAMETAG_PAD_Y * 2.0F;
        float boxX = SCRATCH_A.x - boxW * 0.5F;
        float boxY = SCRATCH_A.y - boxH;
        SCRATCH_B.set(boxX, boxY);

        RoundedRect.of(boxX, boxY, boxW, boxH)
                .radius(NAMETAG_RADIUS)
                .color(bgColor)
                .render(graphics);
    }
}
