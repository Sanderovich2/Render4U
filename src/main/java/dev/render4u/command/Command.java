package dev.render4u.command;

import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;

public abstract class Command {
    private final String name;
    private final String description;
    private final String usage;
    private final List<String> aliases;

    protected Command(String name, String description, String usage, String... aliases) {
        this.name = name;
        this.description = description;
        this.usage = usage;
        this.aliases = aliases == null ? List.of() : Arrays.asList(aliases);
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getUsage() {
        return usage;
    }

    public List<String> getAliases() {
        return aliases;
    }

    public abstract void execute(String[] args);

    public void suggest(String[] args, int argIndex, SuggestionsBuilder builder) {
    }

    protected void reply(String message) {
        CommandManager.sendMessage(message, false);
    }

    protected void reply(Component message) {
        CommandManager.sendComponent(message);
    }

    protected void replyError(String message) {
        CommandManager.sendMessage(message, true);
    }

    protected void replyUsage() {
        replyError("Usage: " + CommandManager.PREFIX + usage);
    }
}
