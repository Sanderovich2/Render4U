package dev.render4u;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

public final class Constants {
    private static final String MOD_ID = "render4u";
    private static final String NAME = "Render4U";
    private static final String FALLBACK_VERSION = "1.5.2";
    private static volatile String resolvedVersion;

    private Constants() {
    }

    public static String getModId() {
        return MOD_ID;
    }

    public static String getName() {
        return NAME;
    }

    public static String getVersion() {
        String cached = resolvedVersion;
        if (cached != null) {
            return cached;
        }
        String loaded = FabricLoader.getInstance()
                .getModContainer(MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse(FALLBACK_VERSION);
        resolvedVersion = loaded;
        return loaded;
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
