package dev.render4u.render.font.msdf;

import net.minecraft.client.gui.GuiPipeline;
import dev.render4u.render.display.Pipelines;

public final class TextPipeline {
    public static final GuiPipeline INSTANCE = Pipelines.TEXT;

    private TextPipeline() {
    }

    public static void init() {
    }
}
