package dev.render4u.mixin.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.PipelineCache;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.render4u.render.display.Textures;
import dev.render4u.render.display.image.Images;
import dev.render4u.render.font.msdf.MsdfFonts;
import dev.render4u.render.vulkan.VulkanHelper;
import net.minecraft.client.renderer.ShaderManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShaderManager.class)
public abstract class ShaderManagerMixin {
    @Unique
    private static final Logger RENDER4U_LOGGER = LoggerFactory.getLogger("Render4U/ShaderManager");
    @Unique
    private static boolean render4u$warnedSubmitFailure;

    @WrapOperation(
        method = "apply",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/PipelineCache;clear()V")
    )
    private void render4u$submitBeforePipelineClear(PipelineCache cache, Operation<Void> original) {
        if (VulkanHelper.isVulkan()) {
            try {
                RenderSystem.getDevice().createCommandEncoder().submit();
            } catch (Throwable t) {
                if (!render4u$warnedSubmitFailure) {
                    render4u$warnedSubmitFailure = true;
                    RENDER4U_LOGGER.warn("Failed to submit command encoder before pipeline clear", t);
                }
            }
        }
        original.call(cache);
    }

    @Inject(method = "apply", at = @At("TAIL"))
    private void render4u$onResourcesApplied(CallbackInfo ci) {
        MsdfFonts.reload();
        Images.reload();
        Textures.clear();
    }
}
