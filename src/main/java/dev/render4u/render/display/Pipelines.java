package dev.render4u.render.display;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.render4u.Constants;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.GuiRenderPipelineVariant;
import net.minecraft.resources.Identifier;

import java.util.Objects;

public final class Pipelines {
    public static final GuiPipeline ROUNDED_RECT = gui("rounded_rect");
    public static final GuiPipeline OUTLINE = gui("outline");
    public static final GuiPipeline SHADOW = gui("shadow");
    public static final GuiPipeline LINE = gui("line");
    public static final GuiPipeline CIRCLE = gui("circle");
    public static final GuiPipeline IMAGE = guiTextured("image");
    public static final GuiPipeline HEAD = guiTextured("head");
    public static final GuiPipeline TEXT = guiTextured("text");
    public static final GuiPipeline FONT = guiTextured("font");
    public static final GuiPipeline BLUR_PANEL = guiTextured("blur_panel");
    public static final RenderPipeline BLUR_DOWNSAMPLE = fullscreen("blur_downsample", "blur_down", false, false);
    public static final RenderPipeline BLUR_UPSAMPLE = fullscreen("blur_upsample", "blur_up", false, false);
    public static final RenderPipeline BLUR_GAUSSIAN_HORIZONTAL = fullscreen("blur_gaussian_h", "blur_separable", false, false);
    public static final RenderPipeline BLUR_GAUSSIAN_VERTICAL = fullscreen("blur_gaussian_v", "blur_separable", true, false);
    public static final RenderPipeline BLUR_BOX_HORIZONTAL = fullscreen("blur_box_h", "blur_separable", false, true);
    public static final RenderPipeline BLUR_BOX_VERTICAL = fullscreen("blur_box_v", "blur_separable", true, true);

    private Pipelines() {
    }

    public static void init() {
        Objects.requireNonNull(ROUNDED_RECT.pipeline());
    }

    private static GuiPipeline gui(String name) {
        return GuiPipeline.of(() -> register(RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withColorTargetState(GuiRenderPipelineVariant.DEFAULT.colorTargetState())
                .withPrimitiveTopology(PrimitiveTopology.QUADS), name));
    }

    private static GuiPipeline guiTextured(String name) {
        return GuiPipeline.of(() -> register(RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withColorTargetState(GuiRenderPipelineVariant.DEFAULT.colorTargetState())
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0), name));
    }

    private static RenderPipeline register(RenderPipeline.Builder builder, String name) {
        return builder
                .withLocation(id("pipeline/" + name))
                .withVertexShader(id("core/" + name))
                .withFragmentShader(id("core/" + name))
                .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR)
                .build();
    }

    private static RenderPipeline fullscreen(String name, String fragment, boolean vertical, boolean box) {
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withLocation(id("pipeline/" + name))
                .withVertexShader(Identifier.withDefaultNamespace("core/screentriangle"))
                .withFragmentShader(id("core/" + fragment))
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withColorTargetState(ColorTargetState.DEFAULT);
        RenderPipelines.TRACY_BLIT.getBindGroupLayouts().forEach(builder::withBindGroupLayout);
        if (vertical) {
            builder.withShaderDefine("BLUR_VERTICAL");
        }
        if (box) {
            builder.withShaderDefine("KERNEL_BOX");
        }
        return builder.build();
    }

    private static Identifier id(String path) {
        return Constants.id(path);
    }
}
