package dev.render4u.mixin;

import dev.render4u.command.CommandManager;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method = "sendChat(Ljava/lang/String;)V", at = @At("HEAD"), cancellable = true)
    private void render4u$onSendChat(String message, CallbackInfo ci) {
        if (CommandManager.dispatch(message)) {
            ci.cancel();
        }
    }

    @Inject(method = "sendCommand(Ljava/lang/String;)V", at = @At("HEAD"), cancellable = true)
    private void render4u$onSendCommand(String command, CallbackInfo ci) {
        if (CommandManager.dispatch(command)) {
            ci.cancel();
        }
    }

    @Inject(method = "sendUnattendedCommand(Ljava/lang/String;Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"), cancellable = true)
    private void render4u$onSendUnattendedCommand(String command, Screen screen, CallbackInfo ci) {
        if (CommandManager.dispatch(command)) {
            ci.cancel();
        }
    }
}
