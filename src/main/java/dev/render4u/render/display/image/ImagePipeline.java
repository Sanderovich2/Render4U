package dev.render4u.render.display.image;

import net.minecraft.client.gui.GuiPipeline;
import dev.render4u.render.display.Pipelines;

public final class ImagePipeline {
    public static final float PADDING = 1.0F;
    public static final GuiPipeline INSTANCE = Pipelines.IMAGE;

    private ImagePipeline() {
    }

    public static void init() {
    }
}
