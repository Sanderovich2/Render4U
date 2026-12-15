package dev.render4u.command.impl;

import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.render4u.command.Command;
import dev.render4u.command.CommandManager;
import dev.render4u.config.ConfigManager;
import dev.render4u.module.Module;
import dev.render4u.module.ModuleManager;
import dev.render4u.util.KeyUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;

public final class BindCommand extends Command {
    private static final int CLEAR_BTN_COLOR = 0xF87171;
    private static final int KEY_TAG_COLOR = 0x93C5FD;
    private static final int DIM_KEY_COLOR = 0x64748B;
    private static final List<String> SUBCOMMANDS = List.of("list", "clear");
    private static final List<String> COMMON_KEYS = List.of(
            "NONE", "CLEAR", "RSHIFT", "LSHIFT", "RCTRL", "LCTRL", "SPACE", "TAB",
            "R", "F", "V", "G", "C", "X", "Z", "B", "M", "K", "J", "H"
    );

    public BindCommand() {
        super("bind", "Bind or clear module keys (.bind clear)", "bind <module> <key / clear>", "b");
    }

    @Override
    public void execute(String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("list")) {
            listBinds();
            return;
        }
        if (args[0].equalsIgnoreCase("clear")) {
            if (args.length >= 2) {
                Module target = ModuleManager.getByName(args[1]);
                if (target == null) {
                    replyError("Module not found: " + args[1]);
                    return;
                }
                target.setKey(0);
                ConfigManager.markDirty();
                reply(target.getName() + " bind cleared");
                return;
            }
            int cleared = 0;
            for (Module module : ModuleManager.getModules()) {
                if (module.getKey() != 0) {
                    module.setKey(0);
                    cleared++;
                }
            }
            if (cleared > 0) {
                ConfigManager.markDirty();
            }
            reply("Cleared " + cleared + " bind(s)");
            return;
        }
        if (args.length < 2) {
            replyUsage();
            return;
        }
        Module module = ModuleManager.getByName(args[0]);
        if (module == null) {
            replyError("Module not found: " + args[0]);
            return;
        }
        int keyCode = KeyUtil.parseKey(args[1]);
        if (keyCode < 0) {
            replyError("Unknown key: " + args[1]);
            return;
        }
        module.setKey(keyCode);
        ConfigManager.markDirty();
        reply(module.getName() + " bind -> " + KeyUtil.getKeyName(keyCode));
    }

    private void listBinds() {
        int count = 0;
        for (Module module : ModuleManager.getModules()) {
            if (module.getKey() != 0) {
                count++;
            }
        }
        MutableComponent header = Component.literal("Binds (" + count + " active) ").withStyle(ChatFormatting.GRAY);
        if (count > 0) {
            header.append(Component.literal("[Clear All]")
                    .withStyle(style -> style
                            .withColor(CLEAR_BTN_COLOR)
                            .withClickEvent(new ClickEvent.RunCommand(CommandManager.PREFIX + "bind clear"))
                            .withHoverEvent(new HoverEvent.ShowText(Component.literal("Clear all module binds")))));
        }
        reply(header);

        for (Module module : ModuleManager.getModules()) {
            int key = module.getKey();
            String keyName = KeyUtil.getKeyName(key);
            MutableComponent line = Component.literal("  " + module.getName() + ": ")
                    .withStyle(key != 0 ? ChatFormatting.WHITE : ChatFormatting.GRAY)
                    .append(Component.literal(keyName).withColor(key != 0 ? KEY_TAG_COLOR : DIM_KEY_COLOR));
            if (key != 0) {
                line.append(Component.literal(" [Clear]")
                        .withStyle(style -> style
                                .withColor(CLEAR_BTN_COLOR)
                                .withClickEvent(new ClickEvent.RunCommand(CommandManager.PREFIX + "bind clear " + module.getName()))
                                .withHoverEvent(new HoverEvent.ShowText(Component.literal("Clear bind for " + module.getName())))));
            }
            reply(line);
        }
    }

    @Override
    public void suggest(String[] args, int argIndex, SuggestionsBuilder builder) {
        if (argIndex == 0) {
            List<String> options = new ArrayList<>(SUBCOMMANDS);
            for (Module module : ModuleManager.getModules()) {
                options.add(module.getName());
            }
            CommandManager.suggestMatching(builder, options);
        } else if (argIndex == 1) {
            if (args[0].equalsIgnoreCase("clear")) {
                List<String> bound = new ArrayList<>();
                for (Module module : ModuleManager.getModules()) {
                    if (module.getKey() != 0) {
                        bound.add(module.getName());
                    }
                }
                CommandManager.suggestMatching(builder, bound);
            } else {
                CommandManager.suggestMatching(builder, COMMON_KEYS);
            }
        }
    }
}
