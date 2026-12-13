package dev.render4u.mixin.render;

import dev.render4u.render.display.batch.DisplayBatcher;
import dev.render4u.render.display.blur.Blur;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void render4u$processBlur(CallbackInfo ci) {
        dev.render4u.render.drag.DragManager.INSTANCE.update();
        Blur.process();
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void render4u$postDrawRecycle(CallbackInfo ci) {
        DisplayBatcher.postDraw();
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void render4u$endBlurFrame(CallbackInfo ci) {
        Blur.endFrame();
    }
}
