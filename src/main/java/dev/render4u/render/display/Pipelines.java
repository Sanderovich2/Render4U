package dev.render4u.render.display;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiPipeline;

import java.util.Objects;

public final class Pipelines {
    public static final GuiPipeline ROUNDED_RECT = Shaders.registerGui("rounded_rect");
    public static final GuiPipeline OUTLINE = Shaders.registerGui("outline");
    public static final GuiPipeline SHADOW = Shaders.registerGui("shadow");
    public static final GuiPipeline LINE = Shaders.registerGui("line");
    public static final GuiPipeline CIRCLE = Shaders.registerGui("circle");
    public static final GuiPipeline IMAGE = Shaders.registerGuiTextured("image");
    public static final GuiPipeline HEAD = Shaders.registerGuiTextured("head");
    public static final GuiPipeline TEXT = Shaders.registerGuiTextured("text");
    public static final GuiPipeline FONT = Shaders.registerGuiTextured("font");
    public static final GuiPipeline BLUR_PANEL = Shaders.registerGuiTextured("blur_panel");
    public static final RenderPipeline BLUR_DOWNSAMPLE = Shaders.registerFullscreen("blur_downsample", "blur_down");
    public static final RenderPipeline BLUR_UPSAMPLE = Shaders.registerFullscreen("blur_upsample", "blur_up");
    public static final RenderPipeline BLUR_GAUSSIAN_HORIZONTAL = Shaders.registerFullscreen("blur_gaussian_h", "blur_separable");
    public static final RenderPipeline BLUR_GAUSSIAN_VERTICAL = Shaders.registerFullscreen("blur_gaussian_v", "blur_separable", "BLUR_VERTICAL");
    public static final RenderPipeline BLUR_BOX_HORIZONTAL = Shaders.registerFullscreen("blur_box_h", "blur_separable", "KERNEL_BOX");
    public static final RenderPipeline BLUR_BOX_VERTICAL = Shaders.registerFullscreen("blur_box_v", "blur_separable", "BLUR_VERTICAL", "KERNEL_BOX");

    private Pipelines() {
    }

    public static void init() {
        Objects.requireNonNull(ROUNDED_RECT.pipeline());
    }
}
