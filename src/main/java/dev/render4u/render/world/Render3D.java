package dev.render4u.render.world;

import dev.render4u.render.display.DisplayUtil;
import dev.render4u.render.display.element.DrawElement;
import dev.render4u.render.display.element.DrawRect;
import dev.render4u.render.display.shape.Line;
import dev.render4u.render.display.shape.RoundedRect;
import dev.render4u.render.font.msdf.MsdfFont;
import dev.render4u.render.font.msdf.MsdfFonts;
import dev.render4u.render.font.msdf.Text;
import dev.render4u.render.font.ttf.TTFFont;
import dev.render4u.util.color.ColorUtil;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

public final class Render3D {

    public record ScreenBox(float minX, float minY, float maxX, float maxY) {
        public float width() {
            return maxX - minX;
        }

        public float height() {
            return maxY - minY;
        }
    }

    private static final float NEAR_W = 0.05F;
    private static final float NAMETAG_PAD_X = 6.0F;
    private static final float NAMETAG_PAD_Y = 3.0F;
    private static final float NAMETAG_RADIUS = 4.0F;
    private static final float NAMETAG_DEFAULT_SIZE = 10.0F;

    private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
    private static final Matrix3x2f INV_POSE = new Matrix3x2f();
    private static final Vector4f CLIP = new Vector4f();
    private static final Vector4f CLIP_A = new Vector4f();
    private static final Vector4f CLIP_B = new Vector4f();
    private static final Vector2f SCRATCH_A = new Vector2f();
    private static final Vector2f SCRATCH_B = new Vector2f();
    private static float targetWidth;
    private static float targetHeight;
    private static boolean hasPoseInverse;

    private static final int[][] BOX_EDGES = {
            {0, 1}, {1, 3}, {3, 2}, {2, 0},
            {4, 5}, {5, 7}, {7, 6}, {6, 4},
            {0, 4}, {1, 5}, {2, 6}, {3, 7}
    };
    private static final Vector4f[] CLIP_CORNERS = new Vector4f[8];
    private static final Vector4f[] WORLD_CORNERS = new Vector4f[8];
    static {
        for (int i = 0; i < 8; i++) {
            CLIP_CORNERS[i] = new Vector4f();
            WORLD_CORNERS[i] = new Vector4f();
        }
    }

    private static Vec3 cameraPos = Vec3.ZERO;
    private static boolean frameCacheValid;

    private Render3D() {
    }

    public static void beginFrame(Minecraft minecraft) {
        if (prepare(minecraft)) {
            frameCacheValid = true;
        }
    }

    public static void endFrame() {
        frameCacheValid = false;
    }

    public static Vec3 getCameraPos() {
        if (!frameCacheValid) {
            prepare(Minecraft.getInstance());
        }
        return cameraPos;
    }

    public static @Nullable Vector2f project(@Nullable GuiGraphicsExtractor graphics, double x, double y, double z) {
        if (!prepare(Minecraft.getInstance())) {
            return null;
        }
        Vector2f dest = new Vector2f();
        return projectInto(graphics, x, y, z, dest) ? dest : null;
    }

    public static @Nullable Vector2f project(double x, double y, double z) {
        return project((GuiGraphicsExtractor) null, x, y, z);
    }

    public static @Nullable Vector2f project(@Nullable GuiGraphicsExtractor graphics, Vec3 pos) {
        return project(graphics, pos.x, pos.y, pos.z);
    }

    public static @Nullable Vector2f project(Vec3 pos) {
        return project((GuiGraphicsExtractor) null, pos.x, pos.y, pos.z);
    }

    public static @Nullable ScreenBox projectBox(@Nullable GuiGraphicsExtractor graphics, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        if (!prepare(Minecraft.getInstance())) {
            return null;
        }

        boolean anyInFront = false;

        for (int i = 0; i < 8; i++) {
            double cx = (i & 1) == 0 ? minX : maxX;
            double cy = (i & 4) == 0 ? minY : maxY;
            double cz = (i & 2) == 0 ? minZ : maxZ;

            Vector4f c = CLIP_CORNERS[i];
            c.set((float) (cx - cameraPos.x), (float) (cy - cameraPos.y), (float) (cz - cameraPos.z), 1.0F);
            VIEW_PROJECTION.transform(c);
            if (c.w > NEAR_W) {
                anyInFront = true;
            }
        }

        if (!anyInFront) {
            return null;
        }

        float sMinX = Float.MAX_VALUE;
        float sMinY = Float.MAX_VALUE;
        float sMaxX = -Float.MAX_VALUE;
        float sMaxY = -Float.MAX_VALUE;
        boolean anyPoint = false;

        prepareViewport(graphics);

        for (int i = 0; i < 8; i++) {
            Vector4f c = CLIP_CORNERS[i];
            if (c.w > NEAR_W) {
                float invW = 1.0F / c.w;
                ndcToScreen(c.x * invW, c.y * invW, SCRATCH_A);
                sMinX = Math.min(sMinX, SCRATCH_A.x);
                sMinY = Math.min(sMinY, SCRATCH_A.y);
                sMaxX = Math.max(sMaxX, SCRATCH_A.x);
                sMaxY = Math.max(sMaxY, SCRATCH_A.y);
                anyPoint = true;
            }
        }

        for (int[] edge : BOX_EDGES) {
            Vector4f a = CLIP_CORNERS[edge[0]];
            Vector4f b = CLIP_CORNERS[edge[1]];

            boolean aIn = a.w > NEAR_W;
            boolean bIn = b.w > NEAR_W;

            if (aIn ^ bIn) {
                float t = (NEAR_W - a.w) / (b.w - a.w);
                float ix = a.x + t * (b.x - a.x);
                float iy = a.y + t * (b.y - a.y);
                float invW = 1.0F / NEAR_W;
                ndcToScreen(ix * invW, iy * invW, SCRATCH_A);
                sMinX = Math.min(sMinX, SCRATCH_A.x);
                sMinY = Math.min(sMinY, SCRATCH_A.y);
                sMaxX = Math.max(sMaxX, SCRATCH_A.x);
                sMaxY = Math.max(sMaxY, SCRATCH_A.y);
                anyPoint = true;
            }
        }

        return anyPoint ? new ScreenBox(sMinX, sMinY, sMaxX, sMaxY) : null;
    }

    public static @Nullable ScreenBox projectBox(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        return projectBox((GuiGraphicsExtractor) null, minX, minY, minZ, maxX, maxY, maxZ);
    }

    public static @Nullable ScreenBox projectBox(@Nullable GuiGraphicsExtractor graphics, AABB box) {
        return projectBox(graphics, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
    }

    public static @Nullable ScreenBox projectBox(AABB box) {
        return projectBox((GuiGraphicsExtractor) null, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
    }

    public static void drawLine(GuiGraphicsExtractor graphics, float x1, float y1, float x2, float y2, int color, float thickness) {
        Line.of(x1, y1, x2, y2)
                .thickness(thickness)
                .color(color)
                .render(graphics);
    }

    public static void draw2DLine(GuiGraphicsExtractor graphics, double pos3D_X, double pos3D_Y, double pos3D_Z, float screen2D_X, float screen2D_Y, int color, float thickness) {
        if (!prepare(Minecraft.getInstance())) {
            return;
        }
        if (!projectInto(graphics, pos3D_X, pos3D_Y, pos3D_Z, SCRATCH_A)) {
            return;
        }
        drawLine(graphics, screen2D_X, screen2D_Y, SCRATCH_A.x, SCRATCH_A.y, color, thickness);
    }

    public static void draw2DLine(GuiGraphicsExtractor graphics, float pos3D_X, float pos3D_Y, float pos3D_Z, float screen2D_X, float screen2D_Y, int color, float thickness) {
        draw2DLine(graphics, (double) pos3D_X, (double) pos3D_Y, (double) pos3D_Z, screen2D_X, screen2D_Y, color, thickness);
    }

    public static void draw3DLine(GuiGraphicsExtractor graphics, double x1, double y1, double z1, double x2, double y2, double z2, int color, float thickness) {
        if (!prepare(Minecraft.getInstance())) {
            return;
        }
        CLIP_A.set((float) (x1 - cameraPos.x), (float) (y1 - cameraPos.y), (float) (z1 - cameraPos.z), 1.0F);
        CLIP_B.set((float) (x2 - cameraPos.x), (float) (y2 - cameraPos.y), (float) (z2 - cameraPos.z), 1.0F);
        VIEW_PROJECTION.transform(CLIP_A);
        VIEW_PROJECTION.transform(CLIP_B);
        prepareViewport(graphics);
        drawClippedSegment(graphics, CLIP_A, CLIP_B, color, thickness);
    }

    public static void draw3DLine(GuiGraphicsExtractor graphics, float x1, float y1, float z1, float x2, float y2, float z2, int color, float thickness) {
        draw3DLine(graphics, (double) x1, (double) y1, (double) z1, (double) x2, (double) y2, (double) z2, color, thickness);
    }

    public static void draw2DElement(GuiGraphicsExtractor graphics, double pos3D_X, double pos3D_Y, double pos3D_Z, DrawElement element, float scale2D_X, float scale2D_Y) {
        if (element == null || !prepare(Minecraft.getInstance())) {
            return;
        }
        if (!projectInto(graphics, pos3D_X, pos3D_Y, pos3D_Z, SCRATCH_A)) {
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

    public static void draw3DBox(GuiGraphicsExtractor graphics, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int color, float thickness) {
        if (!prepare(Minecraft.getInstance())) {
            return;
        }
        for (int i = 0; i < 8; i++) {
            double cx = (i & 1) == 0 ? minX : maxX;
            double cy = (i & 4) == 0 ? minY : maxY;
            double cz = (i & 2) == 0 ? minZ : maxZ;
            Vector4f c = CLIP_CORNERS[i];
            c.set((float) (cx - cameraPos.x), (float) (cy - cameraPos.y), (float) (cz - cameraPos.z), 1.0F);
            VIEW_PROJECTION.transform(c);
        }
        draw3DBoxEdges(graphics, color, thickness);
    }

    public static void draw3DBox(GuiGraphicsExtractor graphics, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, int color, float thickness) {
        draw3DBox(graphics, (double) minX, (double) minY, (double) minZ, (double) maxX, (double) maxY, (double) maxZ, color, thickness);
    }

    public static void draw3DBoxBySize(GuiGraphicsExtractor graphics, double x, double y, double z, double sizeX, double sizeY, double sizeZ, int color, float thickness) {
        draw3DBox(graphics, x, y, z, x + sizeX, y + sizeY, z + sizeZ, color, thickness);
    }

    public static void draw3DBox(GuiGraphicsExtractor graphics, Matrix4f transform, int color, float thickness) {
        if (!prepare(Minecraft.getInstance())) {
            return;
        }
        for (int i = 0; i < 8; i++) {
            float x = (i & 1) == 0 ? -0.5F : 0.5F;
            float y = (i & 4) == 0 ? -0.5F : 0.5F;
            float z = (i & 2) == 0 ? -0.5F : 0.5F;
            Vector4f v = WORLD_CORNERS[i];
            v.set(x, y, z, 1.0F);
            transform.transform(v);
            Vector4f c = CLIP_CORNERS[i];
            c.set((float) (v.x - cameraPos.x), (float) (v.y - cameraPos.y), (float) (v.z - cameraPos.z), 1.0F);
            VIEW_PROJECTION.transform(c);
        }
        draw3DBoxEdges(graphics, color, thickness);
    }

    private static void draw3DBoxEdges(GuiGraphicsExtractor graphics, int color, float thickness) {
        prepareViewport(graphics);
        for (int[] edge : BOX_EDGES) {
            drawClippedSegment(graphics, CLIP_CORNERS[edge[0]], CLIP_CORNERS[edge[1]], color, thickness);
        }
    }

    private static void drawClippedSegment(GuiGraphicsExtractor graphics, Vector4f a, Vector4f b, int color, float thickness) {
        if (a.w <= NEAR_W && b.w <= NEAR_W) {
            return;
        }
        float ax = a.x;
        float ay = a.y;
        float aw = a.w;
        float bx = b.x;
        float by = b.y;
        float bw = b.w;
        if (aw <= NEAR_W) {
            float t = (NEAR_W - aw) / (bw - aw);
            ax = ax + t * (bx - ax);
            ay = ay + t * (by - ay);
            aw = NEAR_W;
        } else if (bw <= NEAR_W) {
            float t = (NEAR_W - bw) / (aw - bw);
            bx = bx + t * (ax - bx);
            by = by + t * (ay - by);
            bw = NEAR_W;
        }
        float invAw = 1.0F / aw;
        float invBw = 1.0F / bw;
        ndcToScreen(ax * invAw, ay * invAw, SCRATCH_A);
        ndcToScreen(bx * invBw, by * invBw, SCRATCH_B);
        drawLine(graphics, SCRATCH_A.x, SCRATCH_A.y, SCRATCH_B.x, SCRATCH_B.y, color, thickness);
    }

    public static void drawBox2D(GuiGraphicsExtractor graphics, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int color, float thickness) {
        ScreenBox screen = projectBox(graphics, minX, minY, minZ, maxX, maxY, maxZ);
        if (screen == null) {
            return;
        }

        drawLine(graphics, screen.minX, screen.minY, screen.maxX, screen.minY, color, thickness);
        drawLine(graphics, screen.maxX, screen.minY, screen.maxX, screen.maxY, color, thickness);
        drawLine(graphics, screen.maxX, screen.maxY, screen.minX, screen.maxY, color, thickness);
        drawLine(graphics, screen.minX, screen.maxY, screen.minX, screen.minY, color, thickness);
    }

    public static void drawCornerBox2D(GuiGraphicsExtractor graphics, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int color, float thickness, float cornerLength) {
        ScreenBox screen = projectBox(graphics, minX, minY, minZ, maxX, maxY, maxZ);
        if (screen == null) {
            return;
        }

        float x1 = screen.minX;
        float y1 = screen.minY;
        float x2 = screen.maxX;
        float y2 = screen.maxY;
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

    public static void drawTracer(GuiGraphicsExtractor graphics, double targetX, double targetY, double targetZ, int color, float thickness) {
        viewportCenter(graphics, SCRATCH_B);
        draw2DLine(graphics, targetX, targetY, targetZ, SCRATCH_B.x, SCRATCH_B.y, color, thickness);
    }

    public static void drawTracer(GuiGraphicsExtractor graphics, Vec3 target, int color, float thickness) {
        drawTracer(graphics, target.x, target.y, target.z, color, thickness);
    }

    public static void drawTracer(GuiGraphicsExtractor graphics, double targetX, double targetY, double targetZ, float originScreenX, float originScreenY, int color, float thickness) {
        draw2DLine(graphics, targetX, targetY, targetZ, originScreenX, originScreenY, color, thickness);
    }

    public static void drawBox2D(GuiGraphicsExtractor graphics, AABB box, int color, float thickness) {
        drawBox2D(graphics, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, color, thickness);
    }

    public static void drawCornerBox2D(GuiGraphicsExtractor graphics, AABB box, int color, float thickness, float cornerLength) {
        drawCornerBox2D(graphics, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, color, thickness, cornerLength);
    }

    public static void drawBox3D(GuiGraphicsExtractor graphics, AABB box, int color, float thickness) {
        draw3DBox(graphics, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, color, thickness);
    }

    public static void drawNametag(GuiGraphicsExtractor graphics, TTFFont font, String text, double x, double y, double z, float size, int textColor, int bgColor) {
        if (font == null) {
            drawNametag(graphics, MsdfFonts.defaultFont(), text, x, y, z, size, textColor, bgColor);
            return;
        }
        if (!prepare(Minecraft.getInstance()) || !projectInto(graphics, x, y, z, SCRATCH_A)) {
            return;
        }

        renderNametagBackground(graphics, font.getStringWidth(text, size), font.getFontHeight(size), bgColor);
        font.drawString(graphics, text, SCRATCH_B.x + NAMETAG_PAD_X, SCRATCH_B.y + NAMETAG_PAD_Y, size, textColor);
    }

    public static void drawNametag(GuiGraphicsExtractor graphics, MsdfFont font, String text, double x, double y, double z, float size, int textColor, int bgColor) {
        if (!prepare(Minecraft.getInstance()) || !projectInto(graphics, x, y, z, SCRATCH_A)) {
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
        Vec3 cam = getCameraPos();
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

    private static boolean prepare(Minecraft minecraft) {
        if (frameCacheValid) {
            return true;
        }
        if (minecraft == null || minecraft.gameRenderer == null) {
            return false;
        }
        Camera camera = minecraft.gameRenderer.mainCamera();
        if (camera == null) {
            return false;
        }
        Matrix4f result = camera.getViewRotationProjectionMatrix(VIEW_PROJECTION);
        if (result != VIEW_PROJECTION) {
            VIEW_PROJECTION.set(result);
        }
        cameraPos = camera.position();
        return true;
    }

    private static void prepareViewport(@Nullable GuiGraphicsExtractor graphics) {
        if (graphics != null) {
            int guiW = graphics.guiWidth();
            int guiH = graphics.guiHeight();
            if (guiW > 0 && guiH > 0) {
                targetWidth = (float) guiW;
                targetHeight = (float) guiH;
                Matrix3x2fStack pose = graphics.pose();
                if (Math.abs(pose.determinant()) > 1e-6F) {
                    pose.invert(INV_POSE);
                    hasPoseInverse = true;
                } else {
                    hasPoseInverse = false;
                }
                return;
            }
        }
        targetWidth = DisplayUtil.width();
        targetHeight = DisplayUtil.height();
        hasPoseInverse = false;
    }

    private static void viewportCenter(@Nullable GuiGraphicsExtractor graphics, Vector2f dest) {
        prepareViewport(graphics);
        float cx = targetWidth * 0.5F;
        float cy = targetHeight * 0.5F;
        if (hasPoseInverse) {
            INV_POSE.transformPosition(cx, cy, dest);
        } else {
            dest.set(cx, cy);
        }
    }

    private static void ndcToScreen(float ndcX, float ndcY, Vector2f dest) {
        float sx = (ndcX * 0.5F + 0.5F) * targetWidth;
        float sy = (1.0F - (ndcY * 0.5F + 0.5F)) * targetHeight;
        if (hasPoseInverse) {
            INV_POSE.transformPosition(sx, sy, dest);
        } else {
            dest.set(sx, sy);
        }
    }

    private static boolean projectInto(@Nullable GuiGraphicsExtractor graphics, double x, double y, double z, Vector2f dest) {
        CLIP.set((float) (x - cameraPos.x), (float) (y - cameraPos.y), (float) (z - cameraPos.z), 1.0F);
        VIEW_PROJECTION.transform(CLIP);

        float w = CLIP.w;
        if (w <= 0.0F) {
            return false;
        }
        float invW = 1.0F / w;
        float ndcZ = CLIP.z * invW;
        if (ndcZ < -1.0F || ndcZ > 1.0F) {
            return false;
        }

        prepareViewport(graphics);
        ndcToScreen(CLIP.x * invW, CLIP.y * invW, dest);
        return true;
    }
}
