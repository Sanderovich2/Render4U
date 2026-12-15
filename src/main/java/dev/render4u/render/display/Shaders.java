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

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

public final class Shaders {
    private static final Identifier FULLSCREEN_VERTEX = Identifier.withDefaultNamespace("core/screentriangle");
    private static final String PIPELINE_PREFIX = "pipeline/";
    private static final String SHADER_PREFIX = "core/";

    private static final Map<String, GuiPipeline> GUI_PIPELINES = Collections.synchronizedMap(new LinkedHashMap<>());
    private static final Map<String, RenderPipeline> FULLSCREEN_PIPELINES = Collections.synchronizedMap(new LinkedHashMap<>());
    private static volatile boolean builtinsLoaded;

    private Shaders() {
    }

    public static void init() {
        ensureBuiltins();
    }

    private static void ensureBuiltins() {
        if (!builtinsLoaded) {
            builtinsLoaded = true;
            Pipelines.init();
        }
    }

    public static GuiPipeline registerGui(String name) {
        return registerGui(name, name, false);
    }

    public static GuiPipeline registerGuiTextured(String name) {
        return registerGui(name, name, true);
    }

    public static GuiPipeline registerGui(String name, String shaderName, boolean textured) {
        return registerGui(name, () -> {
            RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                    .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                    .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                    .withColorTargetState(GuiRenderPipelineVariant.DEFAULT.colorTargetState())
                    .withPrimitiveTopology(PrimitiveTopology.QUADS);
            if (textured) {
                builder.withBindGroupLayout(BindGroupLayouts.SAMPLER0);
            }
            return buildGuiPipeline(builder, name, shaderName);
        });
    }

    public static GuiPipeline registerGui(String name, Supplier<RenderPipeline> factory) {
        Objects.requireNonNull(name, "Shader name cannot be null");
        Objects.requireNonNull(factory, "Shader factory cannot be null");
        GuiPipeline pipeline = GuiPipeline.of(factory);
        GUI_PIPELINES.put(name, pipeline);
        return pipeline;
    }

    public static RenderPipeline registerFullscreen(String name, String fragmentShader, String... defines) {
        Objects.requireNonNull(name, "Shader name cannot be null");
        Objects.requireNonNull(fragmentShader, "Fragment shader cannot be null");
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withLocation(resolve(PIPELINE_PREFIX, name))
                .withVertexShader(FULLSCREEN_VERTEX)
                .withFragmentShader(resolve(SHADER_PREFIX, fragmentShader))
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withColorTargetState(ColorTargetState.DEFAULT);
        RenderPipelines.TRACY_BLIT.getBindGroupLayouts().forEach(builder::withBindGroupLayout);
        if (defines != null) {
            for (String define : defines) {
                if (define != null && !define.isEmpty()) {
                    builder.withShaderDefine(define);
                }
            }
        }
        return registerFullscreen(name, builder.build());
    }

    public static RenderPipeline registerFullscreen(String name, RenderPipeline pipeline) {
        Objects.requireNonNull(name, "Shader name cannot be null");
        Objects.requireNonNull(pipeline, "RenderPipeline cannot be null");
        FULLSCREEN_PIPELINES.put(name, pipeline);
        return pipeline;
    }

    public static GuiPipeline gui(String name) {
        ensureBuiltins();
        GuiPipeline pipeline = GUI_PIPELINES.get(name);
        if (pipeline == null) {
            throw new IllegalArgumentException("Unknown GUI shader: " + name);
        }
        return pipeline;
    }

    public static RenderPipeline get(String name) {
        ensureBuiltins();
        RenderPipeline fullscreen = FULLSCREEN_PIPELINES.get(name);
        if (fullscreen != null) {
            return fullscreen;
        }
        GuiPipeline gui = GUI_PIPELINES.get(name);
        if (gui != null) {
            return gui.pipeline();
        }
        throw new IllegalArgumentException("Unknown shader: " + name);
    }

    public static boolean hasGui(String name) {
        ensureBuiltins();
        return GUI_PIPELINES.containsKey(name);
    }

    public static boolean has(String name) {
        ensureBuiltins();
        return FULLSCREEN_PIPELINES.containsKey(name) || GUI_PIPELINES.containsKey(name);
    }

    public static Collection<GuiPipeline> allGui() {
        ensureBuiltins();
        return Collections.unmodifiableCollection(GUI_PIPELINES.values());
    }

    public static Collection<RenderPipeline> allFullscreen() {
        ensureBuiltins();
        return Collections.unmodifiableCollection(FULLSCREEN_PIPELINES.values());
    }

    private static RenderPipeline buildGuiPipeline(RenderPipeline.Builder builder, String pipelineName, String shaderName) {
        Identifier shaderId = resolve(SHADER_PREFIX, shaderName);
        return builder
                .withLocation(resolve(PIPELINE_PREFIX, pipelineName))
                .withVertexShader(shaderId)
                .withFragmentShader(shaderId)
                .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR)
                .build();
    }

    private static Identifier resolve(String prefix, String name) {
        int colon = name.indexOf(':');
        if (colon > 0) {
            String ns = name.substring(0, colon);
            String path = name.substring(colon + 1);
            return Identifier.fromNamespaceAndPath(ns, path.startsWith(prefix) ? path : prefix + path);
        }
        return Constants.id(name.startsWith(prefix) ? name : prefix + name);
    }
}
