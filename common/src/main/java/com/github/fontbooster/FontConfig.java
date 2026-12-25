package com.github.fontbooster;

import net.minecraft.client.gui.GuiPipeline;

public record FontConfig(boolean enabled, Method method, boolean ttfMsdf,
                         boolean showPendingGlyphs, int maxGlyphUploadsPerFrame) {
    public enum Method {
        SHADER;

        public GuiPipeline pipeline() {
            return switch (this) {
                case SHADER -> BitmapFontPipeline.GUI;
            };
        }
    }

    public static final FontConfig DEFAULT = new FontConfig(true, Method.SHADER, false, true, 0);
    private static volatile FontConfig current = DEFAULT;

    public static FontConfig current() {
        return current;
    }

    public static void apply(FontConfig config) {
        current = config;
    }
}
