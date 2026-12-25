package com.github.fontbooster.mixin;

import com.github.fontbooster.ttf.MsdfGlyph;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import com.mojang.blaze3d.font.UnbakedGlyph;
import net.minecraft.client.gui.font.glyphs.EmptyGlyph;
import org.lwjgl.util.freetype.FT_Face;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TrueTypeGlyphProvider.class)
public abstract class TrueTypeGlyphProviderMixin implements MsdfGlyph.Source {
    @Shadow @Final private float oversample;
    @Shadow private FT_Face face;

    @Override
    public FT_Face fontbooster$face() {
        return face;
    }

    // The provider caches unbaked metrics across option changes. Choose the renderer at bake time.
    @ModifyReturnValue(method = "loadGlyph", at = @At("RETURN"))
    private UnbakedGlyph fontbooster$ttf(UnbakedGlyph glyph, int codepoint, FT_Face face, int index) {
        return glyph instanceof EmptyGlyph ? glyph : new MsdfGlyph(glyph, this, index, oversample);
    }
}
