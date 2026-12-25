package com.github.fontbooster.mixin;

import com.github.fontbooster.FontConfig;
import com.github.fontbooster.ttf.MsdfBitmap;
import com.github.fontbooster.ttf.MsdfPipelines;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.font.GlyphBitmap;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.font.FontTexture;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FontTexture.class)
public class FontTextureMixin {
    @Shadow @Final private Identifier textureId;
    @Unique
    private GlyphRenderTypes fontbooster$msdfTypes;
    @Unique
    private GlyphRenderTypes fontbooster$filteredTypes;

    // 同一张 RGBA 图集可以混排普通位图和 2 倍采样的 Unihex，只在烘焙时为后者选择 GUI 管线。
    @ModifyExpressionValue(method = "add", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/gui/font/FontTexture;renderTypes:Lnet/minecraft/client/gui/font/GlyphRenderTypes;"))
    private GlyphRenderTypes fontbooster$filterBitmap(GlyphRenderTypes types, @Local(argsOnly = true) GlyphBitmap glyph) {
        if (glyph instanceof MsdfBitmap) {
            if (fontbooster$msdfTypes == null) {
                fontbooster$msdfTypes = MsdfPipelines.forTexture(textureId);
            }
            return fontbooster$msdfTypes;
        }
        FontConfig config = FontConfig.current();
        if (!config.enabled() || types.guiPipeline() != GuiPipeline.TEXT || glyph.getOversample() <= 1.0F) {
            return types;
        }
        GuiPipeline pipeline = config.method().pipeline();
        if (fontbooster$filteredTypes == null || fontbooster$filteredTypes.guiPipeline() != pipeline) {
            fontbooster$filteredTypes = new GlyphRenderTypes(types.normal(), types.seeThrough(), types.polygonOffset(),
                    pipeline);
        }
        return fontbooster$filteredTypes;
    }
}
