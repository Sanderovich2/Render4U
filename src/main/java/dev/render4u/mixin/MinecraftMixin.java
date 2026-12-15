package dev.render4u.mixin;

import dev.render4u.Constants;
import dev.render4u.Render4U;
import dev.render4u.config.ConfigManager;
import dev.render4u.core.event.impl.EventTick;
import dev.render4u.gui.OnboardingScreen;
import dev.render4u.render.display.Textures;
import dev.render4u.render.display.image.Image;
import dev.render4u.render.font.ttf.TTFFontManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void render4u$onTick(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (!ConfigManager.isOnboardingCompleted()
                && !OnboardingScreen.isOpenedThisSession()
                && mc.gui != null
                && mc.gui.screen() instanceof TitleScreen titleScreen) {
            mc.gui.setScreen(new OnboardingScreen(titleScreen));
        }
        ConfigManager.flushIfDirty();
        if (Render4U.getEventBus() != null) {
            Render4U.getEventBus().post(new EventTick());
        }
    }

    @Inject(method = "createTitle", at = @At("HEAD"), cancellable = true)
    private void render4u$createTitle(CallbackInfoReturnable<String> cir) {
        cir.setReturnValue(Constants.getName() + " | " + Constants.getVersion());
    }

    @Inject(method = "stop", at = @At("HEAD"))
    private void render4u$onStop(CallbackInfo ci) {
        ConfigManager.save();
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void render4u$onClose(CallbackInfo ci) {
        ConfigManager.save();
        TTFFontManager.close();
        Image.clearCustom();
        Textures.clear();
    }
}
