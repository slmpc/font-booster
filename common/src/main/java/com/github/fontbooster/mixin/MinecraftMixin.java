package com.github.fontbooster.mixin;

import com.github.fontbooster.ttf.MsdfGlyph;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "renderFrame", at = @At("HEAD"))
    private void fontbooster$uploadGlyphs(boolean advanceGameTime, CallbackInfo ci) {
        MsdfGlyph.uploadReadyGlyphs();
    }
}
