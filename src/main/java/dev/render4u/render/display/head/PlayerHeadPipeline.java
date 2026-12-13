package dev.render4u.render.display.head;

import net.minecraft.client.gui.GuiPipeline;
import dev.render4u.render.display.Pipelines;

public final class PlayerHeadPipeline {
    public static final float PADDING = 1.0F;
    public static final GuiPipeline INSTANCE = Pipelines.HEAD;

    private PlayerHeadPipeline() {
    }

    public static void init() {
    }
}
