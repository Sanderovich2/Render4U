package dev.render4u.command.impl;

import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.render4u.command.Command;
import dev.render4u.command.CommandManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;

public final class HelpCommand extends Command {
    private static final int CMD_COLOR = 0x93C5FD;

    public HelpCommand() {
        super("help", "Show all commands and usage", "help [command]", "h", "?");
    }

    @Override
    public void execute(String[] args) {
        if (args.length > 0) {
            Command target = CommandManager.find(args[0]);
            if (target == null) {
                replyError("Command not found: " + args[0]);
                return;
            }
            String aliases = target.getAliases().isEmpty() ? "" : " (aliases: " + String.join(", ", target.getAliases()) + ")";
            reply(CommandManager.PREFIX + target.getUsage() + " - " + target.getDescription() + aliases);
            return;
        }

        reply("Commands (" + CommandManager.getCommands().size() + "):");
        for (Command command : CommandManager.getCommands()) {
            String insert = CommandManager.PREFIX + command.getName() + " ";
            MutableComponent badge = Component.literal(CommandManager.PREFIX + command.getUsage())
                    .withStyle(style -> style
                            .withColor(CMD_COLOR)
                            .withClickEvent(new ClickEvent.SuggestCommand(insert))
                            .withHoverEvent(new HoverEvent.ShowText(Component.literal("Click to insert " + CommandManager.PREFIX + command.getName()))));
            MutableComponent line = badge.append(Component.literal(" - " + command.getDescription()).withStyle(ChatFormatting.GRAY));
            reply(line);
        }
    }

    @Override
    public void suggest(String[] args, int argIndex, SuggestionsBuilder builder) {
        if (argIndex == 0) {
            List<String> names = new ArrayList<>();
            for (Command command : CommandManager.getCommands()) {
                names.add(command.getName());
            }
            CommandManager.suggestMatching(builder, names);
        }
    }
}
