package dev.render4u.command.impl;

import dev.render4u.command.Command;
import dev.render4u.render.font.msdf.TextLayout;

import java.util.Locale;

public final class MemoryCommand extends Command {
    private static final double BYTES_PER_MB = 1024.0 * 1024.0;

    public MemoryCommand() {
        super("memory", "Clear caches and run garbage collection", "memory", "mem", "gc");
    }

    @Override
    public void execute(String[] args) {
        long usedBefore = usedMemoryBytes();
        TextLayout.clearCache();
        System.gc();
        long usedAfter = usedMemoryBytes();
        double beforeMb = usedBefore / BYTES_PER_MB;
        double afterMb = usedAfter / BYTES_PER_MB;
        double freedMb = Math.max(0.0, (usedBefore - usedAfter) / BYTES_PER_MB);
        reply(String.format(Locale.ROOT, "Memory cleared: %.1f MB -> %.1f MB (freed %.1f MB)", beforeMb, afterMb, freedMb));
    }

    private static long usedMemoryBytes() {
        Runtime rt = Runtime.getRuntime();
        return rt.totalMemory() - rt.freeMemory();
    }
}
