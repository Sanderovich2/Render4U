package dev.render4u.render.world;

import dev.render4u.render.display.DisplayUtil;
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

import java.util.ArrayList;
import java.util.List;

public final class Render3D {

    public record ScreenBox(float minX, float minY, float maxX, float maxY) {
        public float width() {
            return maxX - minX;
        }

        public float height() {
            return maxY - minY;
        }
    }

    private static final class PendingLine {
        double x1;
        double y1;
        double z1;
        double x2;
        double y2;
        double z2;
        int color;
        float thickness;
    }

    private static final float NEAR_W = 0.05F;
    private static final float MIN_LINE_WIDTH = 0.5F;

    private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
    private static final Matrix3x2f INV_POSE = new Matrix3x2f();
    private static final Vector4f CLIP = new Vector4f();
    private static final Vector2f SCRATCH_A = new Vector2f();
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

    private static final List<PendingLine> PENDING_LINES = new ArrayList<>();
    private static int pendingLineCount;
    private static boolean worldEmitActive;

    private static Vec3 cameraPos = Vec3.ZERO;
    private static boolean frameCacheValid;

    private Render3D() {
    }

    public static void beginFrame(Minecraft minecraft) {
        pendingLineCount = 0;
        if (prepare(minecraft)) {
            frameCacheValid = true;
        }
    }

    public static void endFrame() {
        frameCacheValid = false;
    }

    public static void clearPendingWorldLines() {
        pendingLineCount = 0;
    }

    public static boolean hasPendingWorldLines() {
        return pendingLineCount > 0;
    }

    public static void setWorldEmitActive(boolean active) {
        worldEmitActive = active;
    }

    public static void flushWorldLines() {
        for (int i = 0; i < pendingLineCount; i++) {
            PendingLine line = PENDING_LINES.get(i);
            World3D.line(new Vec3(line.x1, line.y1, line.z1), new Vec3(line.x2, line.y2, line.z2), line.color, line.thickness, false);
        }
        pendingLineCount = 0;
    }

    public static Vec3 getCameraPos() {
        if (!frameCacheValid) {
            prepare(Minecraft.getInstance());
        }
        return cameraPos;
    }

    public static boolean project(@Nullable GuiGraphicsExtractor graphics, double x, double y, double z, Vector2f dest) {
        if (!prepare(Minecraft.getInstance())) {
            return false;
        }
        return projectInto(graphics, x, y, z, dest);
    }

    public static @Nullable Vector2f project(@Nullable GuiGraphicsExtractor graphics, double x, double y, double z) {
        Vector2f dest = new Vector2f();
        return project(graphics, x, y, z, dest) ? dest : null;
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

    public static void draw3DLine(GuiGraphicsExtractor graphics, double x1, double y1, double z1, double x2, double y2, double z2, int color, float thickness) {
        emitWorldLine(x1, y1, z1, x2, y2, z2, color, thickness);
    }

    public static void draw3DLine(GuiGraphicsExtractor graphics, float x1, float y1, float z1, float x2, float y2, float z2, int color, float thickness) {
        draw3DLine(graphics, (double) x1, (double) y1, (double) z1, (double) x2, (double) y2, (double) z2, color, thickness);
    }

    public static void draw3DBox(GuiGraphicsExtractor graphics, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int color, float thickness) {
        for (int[] edge : BOX_EDGES) {
            int a = edge[0];
            int b = edge[1];
            double ax = (a & 1) == 0 ? minX : maxX;
            double ay = (a & 4) == 0 ? minY : maxY;
            double az = (a & 2) == 0 ? minZ : maxZ;
            double bx = (b & 1) == 0 ? minX : maxX;
            double by = (b & 4) == 0 ? minY : maxY;
            double bz = (b & 2) == 0 ? minZ : maxZ;
            emitWorldLine(ax, ay, az, bx, by, bz, color, thickness);
        }
    }

    public static void draw3DBox(GuiGraphicsExtractor graphics, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, int color, float thickness) {
        draw3DBox(graphics, (double) minX, (double) minY, (double) minZ, (double) maxX, (double) maxY, (double) maxZ, color, thickness);
    }

    public static void draw3DBoxBySize(GuiGraphicsExtractor graphics, double x, double y, double z, double sizeX, double sizeY, double sizeZ, int color, float thickness) {
        draw3DBox(graphics, x, y, z, x + sizeX, y + sizeY, z + sizeZ, color, thickness);
    }

    public static void drawBox3D(GuiGraphicsExtractor graphics, AABB box, int color, float thickness) {
        draw3DBox(graphics, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, color, thickness);
    }

    public static void draw3DBox(GuiGraphicsExtractor graphics, Matrix4f transform, int color, float thickness) {
        for (int i = 0; i < 8; i++) {
            float x = (i & 1) == 0 ? -0.5F : 0.5F;
            float y = (i & 4) == 0 ? -0.5F : 0.5F;
            float z = (i & 2) == 0 ? -0.5F : 0.5F;
            Vector4f v = WORLD_CORNERS[i];
            v.set(x, y, z, 1.0F);
            transform.transform(v);
        }
        for (int[] edge : BOX_EDGES) {
            Vector4f a = WORLD_CORNERS[edge[0]];
            Vector4f b = WORLD_CORNERS[edge[1]];
            emitWorldLine(a.x, a.y, a.z, b.x, b.y, b.z, color, thickness);
        }
    }

    static void viewportCenter(@Nullable GuiGraphicsExtractor graphics, Vector2f dest) {
        prepareViewport(graphics);
        float cx = targetWidth * 0.5F;
        float cy = targetHeight * 0.5F;
        if (hasPoseInverse) {
            INV_POSE.transformPosition(cx, cy, dest);
        } else {
            dest.set(cx, cy);
        }
    }

    private static void emitWorldLine(double x1, double y1, double z1, double x2, double y2, double z2, int color, float thickness) {
        float width = Math.max(MIN_LINE_WIDTH, thickness);
        if (worldEmitActive) {
            World3D.line(new Vec3(x1, y1, z1), new Vec3(x2, y2, z2), color, width, false);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null) {
            return;
        }
        PendingLine entry;
        if (pendingLineCount < PENDING_LINES.size()) {
            entry = PENDING_LINES.get(pendingLineCount);
        } else {
            entry = new PendingLine();
            PENDING_LINES.add(entry);
        }
        entry.x1 = x1;
        entry.y1 = y1;
        entry.z1 = z1;
        entry.x2 = x2;
        entry.y2 = y2;
        entry.z2 = z2;
        entry.color = color;
        entry.thickness = width;
        pendingLineCount++;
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
