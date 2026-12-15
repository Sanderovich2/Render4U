package dev.render4u.command;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.render4u.Constants;
import dev.render4u.command.impl.BindCommand;
import dev.render4u.command.impl.ConfigCommand;
import dev.render4u.command.impl.HelpCommand;
import dev.render4u.command.impl.MemoryCommand;
import dev.render4u.command.impl.ToggleCommand;
import dev.render4u.theme.Theme;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

public final class CommandManager {
    public static final String PREFIX = ".";
    private static final int ERROR_COLOR = 0xF87171;
    private static final int DEFAULT_PREFIX_COLOR = 0xA855F7;
    private static final int RGB_MASK = 0x00FFFFFF;

    private static final List<Command> COMMANDS = new CopyOnWriteArrayList<>();
    private static final Map<String, Command> LOOKUP = new LinkedHashMap<>();

    private CommandManager() {
    }

    public static void init() {
        COMMANDS.clear();
        LOOKUP.clear();

        register(new HelpCommand());
        register(new ToggleCommand());
        register(new BindCommand());
        register(new ConfigCommand());
        register(new MemoryCommand());
    }

    public static synchronized void register(Command command) {
        if (command == null) {
            return;
        }
        COMMANDS.add(command);
        LOOKUP.put(command.getName().toLowerCase(Locale.ROOT), command);
        for (String alias : command.getAliases()) {
            if (alias != null && !alias.isEmpty()) {
                LOOKUP.put(alias.toLowerCase(Locale.ROOT), command);
            }
        }
    }

    public static List<Command> getCommands() {
        return Collections.unmodifiableList(COMMANDS);
    }

    public static @org.jspecify.annotations.Nullable Command find(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        return LOOKUP.get(name.toLowerCase(Locale.ROOT));
    }

    public static boolean isSuggestionInput(String rawInput) {
        if (rawInput == null || !rawInput.startsWith(PREFIX)) {
            return false;
        }
        return rawInput.length() == PREFIX.length() || Character.isLetterOrDigit(rawInput.charAt(PREFIX.length()));
    }

    public static Suggestions suggest(String rawInput, int cursor) {
        if (rawInput == null) {
            return Suggestions.empty().join();
        }
        int end = Math.clamp(cursor, 0, rawInput.length());
        String slice = rawInput.substring(0, end);
        if (!isSuggestionInput(slice)) {
            return Suggestions.empty().join();
        }

        String afterDot = slice.substring(PREFIX.length());
        int spaceIdx = firstWhitespace(afterDot);
        if (spaceIdx < 0) {
            SuggestionsBuilder builder = new SuggestionsBuilder(slice, PREFIX.length());
            String typed = afterDot.toLowerCase(Locale.ROOT);
            for (Command command : COMMANDS) {
                String cmdName = command.getName();
                if (cmdName.toLowerCase(Locale.ROOT).startsWith(typed)) {
                    builder.suggest(cmdName, Component.literal(command.getDescription()));
                }
            }
            return builder.build();
        }

        String cmdKey = afterDot.substring(0, spaceIdx);
        Command command = find(cmdKey);
        if (command == null) {
            return Suggestions.empty().join();
        }

        int pos = spaceIdx;
        while (pos < afterDot.length() && Character.isWhitespace(afterDot.charAt(pos))) {
            pos++;
        }
        String argsSlice = afterDot.substring(pos);
        List<String> tokens = splitArgsForSuggestion(argsSlice);
        String currentToken = tokens.get(tokens.size() - 1);
        int tokenStart = end - currentToken.length();
        SuggestionsBuilder builder = new SuggestionsBuilder(slice, tokenStart);
        command.suggest(tokens.toArray(new String[0]), tokens.size() - 1, builder);
        return builder.build();
    }

    public static void suggestMatching(SuggestionsBuilder builder, Iterable<String> candidates) {
        String typed = builder.getRemainingLowerCase();
        for (String candidate : candidates) {
            if (candidate != null && candidate.toLowerCase(Locale.ROOT).startsWith(typed)) {
                builder.suggest(candidate);
            }
        }
    }

    private static List<String> splitArgsForSuggestion(String argsSlice) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < argsSlice.length(); i++) {
            char ch = argsSlice.charAt(i);
            if (Character.isWhitespace(ch)) {
                if (!cur.isEmpty()) {
                    out.add(cur.toString());
                    cur.setLength(0);
                }
            } else {
                cur.append(ch);
            }
        }
        out.add(cur.toString());
        return out;
    }

    private static int firstWhitespace(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (Character.isWhitespace(text.charAt(i))) {
                return i;
            }
        }
        return -1;
    }

    public static boolean dispatch(String rawMessage) {
        if (rawMessage == null) {
            return false;
        }
        String trimmed = rawMessage.trim();
        if (!trimmed.startsWith(PREFIX) || trimmed.length() < 2 || !Character.isLetterOrDigit(trimmed.charAt(1))) {
            return false;
        }
        String body = trimmed.substring(PREFIX.length()).trim();
        String[] parts = body.split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) {
            return false;
        }
        String key = parts[0].toLowerCase(Locale.ROOT);
        Command command = LOOKUP.get(key);
        if (command == null) {
            sendMessage("Unknown command: " + PREFIX + key + " (try " + PREFIX + "help)", true);
            return true;
        }
        String[] args = parts.length > 1 ? Arrays.copyOfRange(parts, 1, parts.length) : new String[0];
        command.execute(args);
        return true;
    }

    public static void sendMessage(String text, boolean error) {
        MutableComponent body = error
                ? Component.literal(text).withColor(ERROR_COLOR)
                : Component.literal(text).withStyle(ChatFormatting.GRAY);
        sendComponent(body);
    }

    public static void sendComponent(Component body) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gui == null || mc.gui.chatListener() == null || body == null) {
            return;
        }
        int prefixRgb = Theme.current != null ? (Theme.current.flowFirst() & RGB_MASK) : DEFAULT_PREFIX_COLOR;
        MutableComponent prefix = Component.literal("[" + Constants.getName() + "] ").withColor(prefixRgb);
        mc.gui.chatListener().handleSystemMessage(prefix.append(body), false);
    }
}
