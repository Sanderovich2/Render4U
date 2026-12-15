package dev.render4u.render.display;

import dev.render4u.Render4U;
import dev.render4u.core.event.EventBus;
import dev.render4u.core.event.impl.EventDisplay;
import dev.render4u.core.event.impl.EventRender3D;
import dev.render4u.render.display.batch.DisplayBatcher;
import dev.render4u.render.world.Render3D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.GameRenderState;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;

public final class DisplayUtil {
    public static final float SCALE = 2.0F;

    private static final Vector2f SCISSOR_A = new Vector2f();
    private static final Vector2f SCISSOR_B = new Vector2f();
    private static double lastFrameMs;

    private DisplayUtil() {
    }

    public static float width() {
        return Minecraft.getInstance().getWindow().getWidth() / SCALE;
    }

    public static float height() {
        return Minecraft.getInstance().getWindow().getHeight() / SCALE;
    }

    public static double lastFrameMs() {
        return lastFrameMs;
    }

    public static void render(Minecraft minecraft, GameRenderState state) {
        renderWorldOverlay(minecraft, state);
        renderHud(minecraft, state);
    }

    public static void renderWorldOverlay(Minecraft minecraft, GameRenderState state) {
        EventBus bus = Render4U.getEventBus();
        if (bus == null || !bus.hasListeners(EventRender3D.class)) {
            Render3D.clearPendingWorldLines();
            return;
        }
        GuiGraphicsExtractor graphics = beginScaledPass(minecraft, state);
        try {
            Render3D.beginFrame(minecraft);
            float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            bus.post(EventRender3D.get(graphics, Render3D.getCameraPos(), partialTick));
        } finally {
            Render3D.endFrame();
            endScaledPass(graphics, true);
        }
    }

    public static void renderHud(Minecraft minecraft, GameRenderState state) {
        dev.render4u.render.drag.DragManager.INSTANCE.beginFrame(dev.render4u.render.drag.DragManager.Context.HUD);
        long start = System.nanoTime();
        GuiGraphicsExtractor graphics = beginScaledPass(minecraft, state);
        try {
            EventBus bus = Render4U.getEventBus();
            if (bus != null && bus.hasListeners(EventDisplay.class)) {
                bus.post(EventDisplay.get(graphics));
            }
        } finally {
            endScaledPass(graphics, false);
            lastFrameMs = (System.nanoTime() - start) / 1.0E6;
        }
    }

    private static GuiGraphicsExtractor beginScaledPass(Minecraft minecraft, GameRenderState state) {
        GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(minecraft, state.guiRenderState, 0, 0);
        graphics.pose().pushMatrix();
        graphics.pose().scale(SCALE / (float) minecraft.getWindow().getGuiScale());
        DisplayBatcher.begin(graphics);
        return graphics;
    }

    private static void endScaledPass(GuiGraphicsExtractor graphics, boolean advanceStratum) {
        DisplayBatcher.end();
        if (advanceStratum) {
            graphics.nextStratum();
        }
        graphics.pose().popMatrix();
    }

    public static void flush() {
        DisplayBatcher.flush();
    }

    public static void nextStratum(GuiGraphicsExtractor graphics) {
        DisplayBatcher.flush();
        graphics.nextStratum();
    }

    public static void enableScissor(GuiGraphicsExtractor graphics, float x, float y, float width, float height) {
        if (graphics == null) {
            return;
        }
        if (width <= 0.0F || height <= 0.0F) {
            graphics.enableScissor(0, 0, 0, 0);
            return;
        }
        Matrix3x2fStack pose = graphics.pose();
        pose.transformPosition(x, y, SCISSOR_A);
        pose.transformPosition(x + width, y + height, SCISSOR_B);
        int x1 = (int) Math.floor(Math.min(SCISSOR_A.x, SCISSOR_B.x));
        int y1 = (int) Math.floor(Math.min(SCISSOR_A.y, SCISSOR_B.y));
        int x2 = (int) Math.ceil(Math.max(SCISSOR_A.x, SCISSOR_B.x));
        int y2 = (int) Math.ceil(Math.max(SCISSOR_A.y, SCISSOR_B.y));
        pose.pushMatrix();
        pose.identity();
        graphics.enableScissor(x1, y1, x2, y2);
        pose.popMatrix();
    }

    public static void disableScissor(GuiGraphicsExtractor graphics) {
        if (graphics != null) {
            graphics.disableScissor();
        }
    }

    public static void withScissor(GuiGraphicsExtractor graphics, float x, float y, float width, float height, Runnable drawAction) {
        if (drawAction == null) {
            return;
        }
        enableScissor(graphics, x, y, width, height);
        try {
            drawAction.run();
        } finally {
            disableScissor(graphics);
        }
    }
}
