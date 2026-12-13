package dev.render4u;

import net.minecraft.resources.Identifier;

public final class Constants {
    private static final String MOD_ID = "render4u";
    private static final String NAME = "Render4U";
    private static final String VERSION = "1.4.0";

    private Constants() {
    }

    public static String getModId() {
        return MOD_ID;
    }

    public static String getName() {
        return NAME;
    }

    public static String getVersion() {
        return VERSION;
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
