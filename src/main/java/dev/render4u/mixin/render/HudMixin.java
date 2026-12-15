package dev.render4u.mixin.render;

import dev.render4u.render.display.DisplayUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class HudMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void render4u$extractWorldOverlay(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (minecraft != null && minecraft.isGameLoadFinished() && minecraft.gameRenderer != null
                && (minecraft.gui == null || !(minecraft.gui.screen() instanceof LevelLoadingScreen))) {
            DisplayUtil.renderWorldOverlay(minecraft, minecraft.gameRenderer.gameRenderState());
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void render4u$extractDisplay(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (minecraft != null && minecraft.isGameLoadFinished() && minecraft.gameRenderer != null) {
            DisplayUtil.renderHud(minecraft, minecraft.gameRenderer.gameRenderState());
        }
    }
}
