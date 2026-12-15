package dev.render4u.mixin;

import com.mojang.brigadier.suggestion.Suggestions;
import dev.render4u.command.CommandManager;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@Mixin(CommandSuggestions.class)
public abstract class CommandSuggestionsMixin {
    @Shadow
    @Final
    private EditBox input;

    @Shadow
    @Final
    private List<FormattedCharSequence> commandUsage;

    @Shadow
    private SuggestionBox.Result currentParse;

    @Shadow
    private CompletableFuture<Suggestions> pendingSuggestions;

    @Shadow
    private CommandSuggestions.SuggestionsList suggestions;

    @Shadow
    private boolean currentParseIsCommand;

    @Shadow
    private boolean currentParseIsMessage;

    @Shadow
    private boolean allowSuggestions;

    @Shadow
    private boolean keepSuggestions;

    @Shadow
    public abstract void showSuggestions(boolean narrateFirstSuggestion);

    @Inject(method = "updateCommandInfo", at = @At("HEAD"), cancellable = true)
    private void render4u$updateDotCommandInfo(CallbackInfo ci) {
        if (input == null) {
            return;
        }
        String value = input.getValue();
        if (!CommandManager.isSuggestionInput(value)) {
            return;
        }
        commandUsage.clear();
        currentParse = null;
        currentParseIsCommand = false;
        currentParseIsMessage = false;
        if (!keepSuggestions) {
            input.setSuggestion(null);
            suggestions = null;
        }
        Suggestions result = CommandManager.suggest(value, input.getCursorPosition());
        pendingSuggestions = CompletableFuture.completedFuture(result);
        if (allowSuggestions) {
            showSuggestions(false);
        }
        ci.cancel();
    }
}
