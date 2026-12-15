package dev.render4u.mixin.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import dev.render4u.render.display.Pipelines;
import dev.render4u.render.display.batch.DisplayBatcher;
import dev.render4u.render.display.blur.Blur;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.TextureSetup;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.List;
import java.util.function.Supplier;

@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
    @Shadow
    @Final
    private List<?> draws;

    @Unique
    private static MethodHandle render4u$drawPipeline;
    @Unique
    private static MethodHandle render4u$drawTextureSetup;
    @Unique
    private static boolean render4u$handlesResolved;
    @Unique
    private static boolean render4u$handlesAvailable;

    @Inject(method = "render", at = @At("HEAD"))
    private void render4u$processBlur(CallbackInfo ci) {
        dev.render4u.render.drag.DragManager.INSTANCE.update();
        Blur.process();
    }

    @WrapOperation(
            method = "draw",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/render/GuiRenderer;executeDrawRange(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;II)V"
            )
    )
    private void render4u$splitBlurDraws(GuiRenderer instance, Supplier<String> label, RenderTarget target,
                                         GpuBufferSlice dynamicTransforms, int start, int end,
                                         Operation<Void> original) {
        if (!render4u$ensureDrawHandles() || start >= end) {
            original.call(instance, label, target, dynamicTransforms, start, end);
            return;
        }
        RenderPipeline blurPipeline = Pipelines.BLUR_PANEL.pipeline();
        int segStart = start;
        boolean drewNonBlur = start > 0;
        for (int i = start; i < end; i++) {
            Object draw = draws.get(i);
            try {
                RenderPipeline pipeline = (RenderPipeline) render4u$drawPipeline.invoke(draw);
                if (pipeline == blurPipeline) {
                    if (drewNonBlur) {
                        if (i > segStart) {
                            original.call(instance, label, target, dynamicTransforms, segStart, i);
                            segStart = i;
                        }
                        TextureSetup setup = (TextureSetup) render4u$drawTextureSetup.invoke(draw);
                        if (setup != null) {
                            Blur.refreshForView(setup.texure0());
                        }
                        drewNonBlur = false;
                    }
                } else {
                    drewNonBlur = true;
                }
            } catch (Throwable ignored) {
                original.call(instance, label, target, dynamicTransforms, segStart, end);
                return;
            }
        }
        if (segStart < end) {
            original.call(instance, label, target, dynamicTransforms, segStart, end);
        }
    }

    @Unique
    private static boolean render4u$ensureDrawHandles() {
        if (render4u$handlesResolved) {
            return render4u$handlesAvailable;
        }
        render4u$handlesResolved = true;
        try {
            Class<?> drawClass = Class.forName("net.minecraft.client.gui.render.GuiRenderer$Draw");
            Method pipelineMethod = drawClass.getDeclaredMethod("pipeline");
            Method setupMethod = drawClass.getDeclaredMethod("textureSetup");
            pipelineMethod.setAccessible(true);
            setupMethod.setAccessible(true);
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            render4u$drawPipeline = lookup.unreflect(pipelineMethod);
            render4u$drawTextureSetup = lookup.unreflect(setupMethod);
            render4u$handlesAvailable = true;
        } catch (Throwable t) {
            render4u$handlesAvailable = false;
        }
        return render4u$handlesAvailable;
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void render4u$postDrawRecycle(CallbackInfo ci) {
        DisplayBatcher.postDraw();
        Blur.endFrame();
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void render4u$endBlurFrame(CallbackInfo ci) {
        Blur.close();
    }
}
