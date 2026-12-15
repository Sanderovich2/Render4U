package dev.render4u.mixin.render;

import dev.render4u.Render4U;
import dev.render4u.core.event.EventBus;
import dev.render4u.core.event.impl.EventWorld3D;
import dev.render4u.render.world.Render3D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Shadow
    public abstract Gizmos.TemporaryCollection collectPerFrameRenderThreadGizmos();

    @Inject(method = "submitFeatures", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;finalizeGizmoCollection()V"))
    private void render4u$emitWorld3D(LevelRenderState levelRenderState, SubmitNodeCollector collector, boolean renderOutline, CallbackInfo ci) {
        EventBus bus = Render4U.getEventBus();
        boolean hasWorldListeners = bus != null && bus.hasListeners(EventWorld3D.class);
        boolean hasPendingLines = Render3D.hasPendingWorldLines();
        if (!hasWorldListeners && !hasPendingLines) {
            return;
        }
        try (Gizmos.TemporaryCollection ignored = collectPerFrameRenderThreadGizmos()) {
            Render3D.flushWorldLines();
            if (hasWorldListeners) {
                Minecraft mc = Minecraft.getInstance();
                float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
                Vec3 cameraPos = levelRenderState.cameraRenderState != null && levelRenderState.cameraRenderState.pos != null
                        ? levelRenderState.cameraRenderState.pos
                        : Vec3.ZERO;
                Render3D.setWorldEmitActive(true);
                try {
                    bus.post(EventWorld3D.get(cameraPos, partialTick));
                } finally {
                    Render3D.setWorldEmitActive(false);
                }
            }
        }
    }
}
