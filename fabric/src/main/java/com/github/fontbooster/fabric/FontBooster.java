package com.github.fontbooster.fabric;

import com.github.fontbooster.FontConfig;
import com.mojang.logging.LogUtils;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.Properties;

public final class FontBooster implements ClientModInitializer {
    private static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void onInitializeClient() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("fontbooster.properties");
        ResourceLoader loader = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        Identifier id = Identifier.fromNamespaceAndPath("fontbooster", "config");
        ResourceManagerReloadListener listener = manager -> FontConfig.apply(readConfig(path));
        loader.registerReloadListener(id, listener);
        loader.addListenerOrdering(id, ResourceReloaderKeys.Client.FONTS);
    }

    static FontConfig readConfig(Path path) {
        FontConfig defaults = FontConfig.DEFAULT;
        Properties values = new Properties();
        try {
            if (Files.notExists(path)) {
                Files.createDirectories(path.getParent());
                Files.writeString(path, """
                        # Bitmap font filtering. Reload with F3+T.
                        enabled=%s
                        method=%s
                        # Use MSDF for TTF fonts. World text uses vanilla TTF while Iris shaders are active.
                        ttfMsdf=%s
                        # Show boxes while MSDF glyphs are pending. Set false to leave blank space.
                        showPendingGlyphs=%s
                        # Global MSDF uploads per frame. 0 uploads all ready glyphs.
                        maxGlyphUploadsPerFrame=%d
                        """.formatted(defaults.enabled(), defaults.method(), defaults.ttfMsdf(),
                        defaults.showPendingGlyphs(), defaults.maxGlyphUploadsPerFrame()), StandardOpenOption.CREATE_NEW);
                return defaults;
            }
            try (var reader = Files.newBufferedReader(path)) {
                values.load(reader);
            }
        } catch (IOException | IllegalArgumentException e) {
            LOGGER.warn("Could not load {}, keeping current font settings", path, e);
            return FontConfig.current();
        }

        boolean enabled = readBoolean(values, "enabled", defaults.enabled(), path);
        boolean ttfMsdf = readBoolean(values, "ttfMsdf", defaults.ttfMsdf(), path);
        boolean showPending = readBoolean(values, "showPendingGlyphs", defaults.showPendingGlyphs(), path);
        int limit = defaults.maxGlyphUploadsPerFrame();
        String rawLimit = values.getProperty("maxGlyphUploadsPerFrame");
        if (rawLimit != null) {
            try {
                int parsed = Integer.parseInt(rawLimit.strip());
                if (parsed < 0) throw new NumberFormatException();
                limit = parsed;
            } catch (NumberFormatException e) {
                LOGGER.warn("Invalid maxGlyphUploadsPerFrame '{}' in {}, using {}", rawLimit, path, limit);
            }
        }
        String method = values.getProperty("method", defaults.method().name()).strip();
        FontConfig.Method selected = defaults.method();
        try {
            selected = FontConfig.Method.valueOf(method.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            LOGGER.warn("Unknown rendering method '{}' in {}, using {}", method, path, defaults.method());
        }
        return new FontConfig(enabled, selected, ttfMsdf, showPending, limit);
    }

    private static boolean readBoolean(Properties values, String key, boolean fallback, Path path) {
        String value = values.getProperty(key, Boolean.toString(fallback)).strip();
        if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")) {
            return Boolean.parseBoolean(value);
        }
        LOGGER.warn("Invalid {} value '{}' in {}, using {}", key, value, path, fallback);
        return fallback;
    }
}
