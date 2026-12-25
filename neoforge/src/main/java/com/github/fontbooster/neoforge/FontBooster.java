package com.github.fontbooster.neoforge;

import com.github.fontbooster.FontConfig;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;

@Mod(value = "fontbooster", dist = Dist.CLIENT)
public final class FontBooster {
    private final ModConfigSpec spec;
    private final ModConfigSpec.BooleanValue enabled;
    private final ModConfigSpec.BooleanValue ttfMsdf;
    private final ModConfigSpec.BooleanValue showPendingGlyphs;
    private final ModConfigSpec.IntValue maxGlyphUploadsPerFrame;
    private final ModConfigSpec.EnumValue<FontConfig.Method> method;

    public FontBooster(IEventBus bus, ModContainer container) {
        var builder = new ModConfigSpec.Builder();
        enabled = builder.comment("Enable clearer bitmap fonts in the GUI.")
                .define("enabled", FontConfig.DEFAULT.enabled());
        method = builder.comment("Rendering method used when enabled.")
                .defineEnum("method", FontConfig.DEFAULT.method());
        ttfMsdf = builder.comment("Use MSDF for TTF fonts. World text uses vanilla TTF while Iris shaders are active.")
                .define("ttfMsdf", FontConfig.DEFAULT.ttfMsdf());
        showPendingGlyphs = builder.comment("Show placeholder boxes while waiting for MSDF glyphs.")
                .define("showPendingGlyphs", FontConfig.DEFAULT.showPendingGlyphs());
        maxGlyphUploadsPerFrame = builder.comment("MSDF uploads per frame across all fonts. 0 uploads all ready glyphs.")
                .defineInRange("maxGlyphUploadsPerFrame", FontConfig.DEFAULT.maxGlyphUploadsPerFrame(), 0, Integer.MAX_VALUE);
        spec = builder.build();
        bus.addListener(this::onLoad);
        bus.addListener(this::onReload);
        container.registerConfig(ModConfig.Type.CLIENT, spec);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    private void onLoad(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == spec) {
            FontConfig.apply(settings());
        }
    }

    private void onReload(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() != spec) {
            return;
        }
        FontConfig next = settings();
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            FontConfig previous = FontConfig.current();
            FontConfig.apply(next);
            // Pending glyphs read the display and upload options live.
            if (previous.enabled() != next.enabled() || previous.method() != next.method()
                    || previous.ttfMsdf() != next.ttfMsdf()) {
                client.updateFontOptions();
            }
        });
    }

    private FontConfig settings() {
        return new FontConfig(enabled.get(), method.get(), ttfMsdf.get(),
                showPendingGlyphs.get(), maxGlyphUploadsPerFrame.get());
    }
}
