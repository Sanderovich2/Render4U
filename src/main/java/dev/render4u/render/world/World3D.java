package dev.render4u.render.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.CircleGizmo;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class World3D {

    private World3D() {
    }

    private static GizmoProperties applyDepth(GizmoProperties properties, boolean depthTest) {
        if (!depthTest && properties != null) {
            properties.setAlwaysOnTop();
        }
        return properties;
    }

    public static void filledBox(AABB box, int color, boolean depthTest) {
        applyDepth(Gizmos.cuboid(box, GizmoStyle.fill(color)), depthTest);
    }

    public static void filledBox(BlockPos pos, int color, boolean depthTest) {
        applyDepth(Gizmos.cuboid(pos, GizmoStyle.fill(color)), depthTest);
    }

    public static void filledBox(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int color, boolean depthTest) {
        filledBox(new AABB(minX, minY, minZ, maxX, maxY, maxZ), color, depthTest);
    }

    public static void outlineBox(AABB box, int color, float lineWidth, boolean depthTest) {
        applyDepth(Gizmos.cuboid(box, GizmoStyle.stroke(color, lineWidth)), depthTest);
    }

    public static void outlineBox(BlockPos pos, int color, float lineWidth, boolean depthTest) {
        applyDepth(Gizmos.cuboid(pos, GizmoStyle.stroke(color, lineWidth)), depthTest);
    }

    public static void box(AABB box, int fillColor, int strokeColor, float lineWidth, boolean depthTest) {
        applyDepth(Gizmos.cuboid(box, GizmoStyle.strokeAndFill(strokeColor, lineWidth, fillColor)), depthTest);
    }

    public static void box(BlockPos pos, int fillColor, int strokeColor, float lineWidth, boolean depthTest) {
        applyDepth(Gizmos.cuboid(pos, GizmoStyle.strokeAndFill(strokeColor, lineWidth, fillColor)), depthTest);
    }

    public static void filledCircle(Vec3 center, float radius, int color, boolean depthTest) {
        filledCircle(center, radius, CircleGizmo.Plane.XZ, color, depthTest);
    }

    public static void filledCircle(Vec3 center, float radius, CircleGizmo.Plane plane, int color, boolean depthTest) {
        applyDepth(Gizmos.circle(center, radius, plane, GizmoStyle.fill(color)), depthTest);
    }

    public static void ring(Vec3 center, float radius, int color, float lineWidth, boolean depthTest) {
        ring(center, radius, CircleGizmo.Plane.XZ, color, lineWidth, depthTest);
    }

    public static void ring(Vec3 center, float radius, CircleGizmo.Plane plane, int color, float lineWidth, boolean depthTest) {
        applyDepth(Gizmos.circle(center, radius, plane, GizmoStyle.stroke(color, lineWidth)), depthTest);
    }

    public static void circle(Vec3 center, float radius, CircleGizmo.Plane plane, int fillColor, int strokeColor, float lineWidth, boolean depthTest) {
        applyDepth(Gizmos.circle(center, radius, plane, GizmoStyle.strokeAndFill(strokeColor, lineWidth, fillColor)), depthTest);
    }

    public static void cylinderBand(Vec3 baseCenter, float radius, float height, int segments, int fillColor, boolean depthTest) {
        int segs = Math.max(8, segments);
        double step = Math.PI * 2.0 / segs;
        GizmoStyle style = GizmoStyle.fill(fillColor);
        for (int i = 0; i < segs; i++) {
            double a0 = i * step;
            double a1 = (i + 1) * step;
            double x0 = baseCenter.x + Math.cos(a0) * radius;
            double z0 = baseCenter.z + Math.sin(a0) * radius;
            double x1 = baseCenter.x + Math.cos(a1) * radius;
            double z1 = baseCenter.z + Math.sin(a1) * radius;
            Vec3 b0 = new Vec3(x0, baseCenter.y, z0);
            Vec3 b1 = new Vec3(x1, baseCenter.y, z1);
            Vec3 t1 = new Vec3(x1, baseCenter.y + height, z1);
            Vec3 t0 = new Vec3(x0, baseCenter.y + height, z0);
            applyDepth(Gizmos.rect(b0, b1, t1, t0, style), depthTest);
        }
    }

    public static void line(Vec3 start, Vec3 end, int color, float width, boolean depthTest) {
        applyDepth(Gizmos.line(start, end, color, width), depthTest);
    }

    public static void arrow(Vec3 start, Vec3 end, int color, float width, boolean depthTest) {
        applyDepth(Gizmos.arrow(start, end, color, width), depthTest);
    }

    public static void rect(Vec3 start, Vec3 end, Direction direction, int fillColor, int strokeColor, float lineWidth, boolean depthTest) {
        applyDepth(Gizmos.rect(start, end, direction, GizmoStyle.strokeAndFill(strokeColor, lineWidth, fillColor)), depthTest);
    }

    public static void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int fillColor, int strokeColor, float lineWidth, boolean depthTest) {
        applyDepth(Gizmos.rect(a, b, c, d, GizmoStyle.strokeAndFill(strokeColor, lineWidth, fillColor)), depthTest);
    }

    public static void point(Vec3 pos, int color, float size, boolean depthTest) {
        applyDepth(Gizmos.point(pos, color, size), depthTest);
    }

    public static void text(Vec3 pos, String text, int color, float scale, boolean depthTest) {
        applyDepth(Gizmos.billboardText(text, pos, TextGizmo.Style.forColor(color).withScale(scale)), depthTest);
    }
}
