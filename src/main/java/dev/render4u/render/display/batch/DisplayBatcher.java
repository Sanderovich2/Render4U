package dev.render4u.render.display.batch;

import dev.render4u.render.display.blur.Blur;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.jspecify.annotations.Nullable;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

public final class DisplayBatcher {
    private static final int MAX_POOL = 256;
    private static final List<BatchRenderState> POOL = new ArrayList<>();
    private static final List<BatchRenderState> LEASED = new ArrayList<>();
    private static final List<BatchRenderState> PENDING = new ArrayList<>();

    private static Matrix3x2f snapshot = new Matrix3x2f();
    private static @Nullable GuiGraphicsExtractor session;
    private static int viewportWidth;
    private static int viewportHeight;
    private static int frameBatches;
    private static int frameElements;
    private static int lastFrameBatches;
    private static int lastFrameElements;

    private DisplayBatcher() {
    }

    public static void begin(GuiGraphicsExtractor graphics) {
        flush();
        session = graphics;
        Minecraft minecraft = Minecraft.getInstance();
        viewportWidth = minecraft.getWindow().getGuiScaledWidth();
        viewportHeight = minecraft.getWindow().getGuiScaledHeight();
    }

    public static void postDraw() {
        recycle();
    }

    public static void end() {
        flush();
        lastFrameBatches = frameBatches;
        lastFrameElements = frameElements;
        frameBatches = 0;
        frameElements = 0;
        session = null;
    }

    public static boolean active() {
        return session != null;
    }

    public static int lastFrameBatches() {
        return lastFrameBatches;
    }

    public static int lastFrameElements() {
        return lastFrameElements;
    }

    public static void flush() {
        GuiGraphicsExtractor active = session;
        if (active == null || PENDING.isEmpty()) {
            return;
        }
        frameBatches += PENDING.size();
        for (int i = 0, size = PENDING.size(); i < size; i++) {
            BatchRenderState batch = PENDING.get(i);
            batch.seal();
            frameElements += batch.memberCount();
            active.guiRenderState.addGuiElement(batch);
        }
        PENDING.clear();
    }

    public static void submit(GuiGraphicsExtractor graphics, GuiElementRenderState element) {
        GuiGraphicsExtractor active = session;
        ScreenRectangle bounds = element.bounds();
        if (active == null || active.guiRenderState != graphics.guiRenderState) {
            if (bounds != null) {
                Minecraft mc = Minecraft.getInstance();
                int vw = mc != null && mc.getWindow() != null ? mc.getWindow().getGuiScaledWidth() : Integer.MAX_VALUE;
                int vh = mc != null && mc.getWindow() != null ? mc.getWindow().getGuiScaledHeight() : Integer.MAX_VALUE;
                if (isClippedOrEmpty(bounds, vw, vh)) {
                    return;
                }
                if (element instanceof Blur.RenderState blurState) {
                    blurState.requestBlur(vw, vh);
                }
            }
            graphics.guiRenderState.addGuiElement(element);
            return;
        }
        if (bounds == null) {
            flush();
            graphics.guiRenderState.addGuiElement(element);
            return;
        }
        int x0 = bounds.left();
        int y0 = bounds.top();
        int x1 = x0 + bounds.width();
        int y1 = y0 + bounds.height();
        if (x1 <= x0 || y1 <= y0) {
            return;
        }
        if (x1 <= 0 || y1 <= 0 || x0 >= viewportWidth || y0 >= viewportHeight) {
            return;
        }
        if (element instanceof Blur.RenderState blurState) {
            blurState.requestBlur(viewportWidth, viewportHeight);
        }
        GuiPipeline pipeline = element.pipeline();
        TextureSetup textureSetup = element.textureSetup();
        ScreenRectangle scissor = element.scissorArea();
        BatchRenderState target = null;
        for (int i = PENDING.size() - 1; i >= 0; i--) {
            BatchRenderState batch = PENDING.get(i);
            if (batch.accepts(pipeline, textureSetup, scissor)) {
                target = batch;
                break;
            }
            if (batch.overlaps(x0, y0, x1, y1)) {
                break;
            }
        }
        if (target == null) {
            target = acquire(pipeline, textureSetup, scissor);
            PENDING.add(target);
        }
        target.add(element, x0, y0, x1, y1);
    }

    private static boolean isClippedOrEmpty(ScreenRectangle bounds, int vw, int vh) {
        int x0 = bounds.left();
        int y0 = bounds.top();
        int x1 = x0 + bounds.width();
        int y1 = y0 + bounds.height();
        return x1 <= x0 || y1 <= y0 || x1 <= 0 || y1 <= 0 || x0 >= vw || y0 >= vh;
    }

    public static Matrix3x2f pose(GuiGraphicsExtractor graphics) {
        Matrix3x2fc current = graphics.pose();
        if (!snapshot.equals(current, 0.0F)) {
            snapshot = new Matrix3x2f(current);
        }
        return snapshot;
    }

    private static BatchRenderState acquire(GuiPipeline pipeline, TextureSetup textureSetup, @Nullable ScreenRectangle scissor) {
        BatchRenderState batch = POOL.isEmpty() ? new BatchRenderState() : POOL.removeLast();
        batch.open(pipeline, textureSetup, scissor);
        LEASED.add(batch);
        return batch;
    }

    private static void recycle() {
        for (int i = 0, size = LEASED.size(); i < size; i++) {
            BatchRenderState batch = LEASED.get(i);
            batch.reset();
            if (POOL.size() < MAX_POOL) {
                POOL.add(batch);
            }
        }
        LEASED.clear();
    }
}
