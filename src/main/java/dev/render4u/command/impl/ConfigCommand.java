package dev.render4u.command.impl;

import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.render4u.command.Command;
import dev.render4u.command.CommandManager;
import dev.render4u.config.ConfigManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;
import java.util.Locale;

public final class ConfigCommand extends Command {
    private static final List<String> SUBCOMMANDS = List.of("list", "save", "load", "delete");
    private static final int LOAD_BTN_COLOR = 0x34D399;
    private static final int ACTIVE_TAG_COLOR = 0xFBBF24;

    public ConfigCommand() {
        super("config", "Manage config presets", "config <list / save / load / delete> [name]", "cfg");
    }

    @Override
    public void execute(String[] args) {
        if (args.length < 1) {
            listPresets();
            return;
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "list" -> listPresets();
            case "save" -> {
                if (args.length < 2) {
                    replyUsage();
                    return;
                }
                if (ConfigManager.savePreset(args[1])) {
                    reply("Saved config: " + ConfigManager.getActivePreset());
                } else {
                    replyError("Invalid preset name: " + args[1]);
                }
            }
            case "load" -> {
                if (args.length < 2) {
                    replyUsage();
                    return;
                }
                if (ConfigManager.loadPreset(args[1])) {
                    reply("Loaded config: " + ConfigManager.getActivePreset());
                } else {
                    replyError("Config not found: " + args[1]);
                }
            }
            case "delete", "del", "remove" -> {
                if (args.length < 2) {
                    replyUsage();
                    return;
                }
                if (ConfigManager.deletePreset(args[1])) {
                    reply("Deleted config: " + ConfigManager.sanitizePresetName(args[1]));
                } else {
                    replyError("Config not found: " + args[1]);
                }
            }
            default -> replyUsage();
        }
    }

    private void listPresets() {
        List<String> presets = ConfigManager.listPresets();
        String active = ConfigManager.getActivePreset();
        if (presets.isEmpty()) {
            MutableComponent msg = Component.literal("No saved presets (active: " + active + "). ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal("[Save]")
                            .withStyle(style -> style
                                    .withColor(LOAD_BTN_COLOR)
                                    .withClickEvent(new ClickEvent.SuggestCommand(CommandManager.PREFIX + "cfg save "))
                                    .withHoverEvent(new HoverEvent.ShowText(Component.literal("Click to insert .cfg save")))));
            reply(msg);
            return;
        }

        reply("Configs (" + presets.size() + "):");
        for (String name : presets) {
            boolean isActive = name.equalsIgnoreCase(active);
            MutableComponent line = Component.literal("  " + name)
                    .withStyle(isActive ? ChatFormatting.WHITE : ChatFormatting.GRAY);
            if (isActive) {
                line.append(Component.literal(" (active)").withColor(ACTIVE_TAG_COLOR));
            }
            MutableComponent loadBtn = Component.literal(" [Load]")
                    .withStyle(style -> style
                            .withColor(LOAD_BTN_COLOR)
                            .withClickEvent(new ClickEvent.RunCommand(CommandManager.PREFIX + "config load " + name))
                            .withHoverEvent(new HoverEvent.ShowText(Component.literal("Load preset: " + name))));
            reply(line.append(loadBtn));
        }
    }

    @Override
    public void suggest(String[] args, int argIndex, SuggestionsBuilder builder) {
        if (argIndex == 0) {
            CommandManager.suggestMatching(builder, SUBCOMMANDS);
        } else if (argIndex == 1 && args.length >= 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("load") || sub.equals("delete") || sub.equals("del") || sub.equals("remove")) {
                CommandManager.suggestMatching(builder, ConfigManager.listPresets());
            } else if (sub.equals("save")) {
                CommandManager.suggestMatching(builder, List.of(ConfigManager.getActivePreset()));
            }
        }
    }
}
