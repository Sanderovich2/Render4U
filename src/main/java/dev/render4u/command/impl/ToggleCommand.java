package dev.render4u.command.impl;

import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.render4u.command.Command;
import dev.render4u.command.CommandManager;
import dev.render4u.config.ConfigManager;
import dev.render4u.module.Module;
import dev.render4u.module.ModuleManager;

import java.util.ArrayList;
import java.util.List;

public final class ToggleCommand extends Command {
    public ToggleCommand() {
        super("toggle", "Toggle a module on or off", "toggle <module>", "t");
    }

    @Override
    public void execute(String[] args) {
        if (args.length < 1) {
            replyUsage();
            return;
        }
        Module module = ModuleManager.getByName(args[0]);
        if (module == null) {
            replyError("Module not found: " + args[0]);
            return;
        }
        module.toggle();
        ConfigManager.markDirty();
        reply(module.getName() + " -> " + (module.isEnabled() ? "ON" : "OFF"));
    }

    @Override
    public void suggest(String[] args, int argIndex, SuggestionsBuilder builder) {
        if (argIndex == 0) {
            List<String> names = new ArrayList<>();
            for (Module module : ModuleManager.getModules()) {
                names.add(module.getName());
            }
            CommandManager.suggestMatching(builder, names);
        }
    }
}
