package com.github.fontbooster.mixin;

import com.github.fontbooster.FontConfig;
import com.github.fontbooster.ttf.IrisWorldText;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.GizmoFeatureRenderer;
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;

import java.util.List;

@Mixin({TextFeatureRenderer.class, GizmoFeatureRenderer.class})
public abstract class WorldTextMixin {
    @WrapMethod(method = "buildGroup")
    private void fontbooster$worldText(FeatureFrameContext context, List<?> submits, Operation<Void> original) {
        if (FontConfig.current().ttfMsdf() && IrisWorldText.shadersActive()) {
            ScopedValue.where(IrisWorldText.VANILLA_TTF, true).run(() -> original.call(context, submits));
        } else {
            original.call(context, submits);
        }
    }
}
