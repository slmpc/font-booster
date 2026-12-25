package com.github.fontbooster.ttf;

import com.mojang.blaze3d.font.GlyphBitmap;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;

/** Shares vanilla RGBA sheets and their resource reload lifecycle. */
public record MsdfBitmap(int width, int height, float left, float top, float oversample, int[] pixels)
        implements GlyphBitmap {
    @Override public int getPixelWidth() { return width; }
    @Override public int getPixelHeight() { return height; }
    @Override public float getBearingLeft() { return left; }
    @Override public float getBearingTop() { return top; }
    @Override public float getOversample() { return oversample; }
    @Override public boolean isColored() { return true; }

    @Override
    public void upload(int x, int y, GpuTexture texture) {
        try (var image = new NativeImage(NativeImage.Format.RGBA, width, height, false)) {
            for (int row = 0; row < height; row++) {
                for (int col = 0; col < width; col++) {
                    image.setPixelABGR(col, row, pixels[row * width + col]);
                }
            }
            image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture, 0, 0, x, y);
        }
    }
}
