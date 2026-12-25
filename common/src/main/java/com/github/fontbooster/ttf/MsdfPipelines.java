package com.github.fontbooster.ttf;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

import java.util.Locale;
import java.util.Optional;

public final class MsdfPipelines {
    private static final RenderPipeline FLAT = pipeline(false, false, null);
    private static final GuiPipeline GUI = GuiPipeline.of(() -> FLAT);
    private static final RenderPipeline WORLD = pipeline(true, false, null);
    private static final RenderPipeline OFFSET = pipeline(true, true, null);
    private static final RenderPipeline[] OIT = new RenderPipeline[OitStage.values().length];

    static {
        for (OitStage stage : OitStage.values()) {
            OIT[stage.ordinal()] = pipeline(true, false, stage);
        }
    }

    private MsdfPipelines() {}

    public static GlyphRenderTypes forTexture(Identifier texture) {
        return new GlyphRenderTypes(
                RenderType.create("msdf_text", RenderSetup.builder(stage -> stage == null ? WORLD : OIT[stage.ordinal()])
                        .withTexture("Sampler0", texture).useLightmap().createRenderSetup()),
                RenderType.create("msdf_see_through", RenderSetup.nonOitBuilder(FLAT)
                        .withTexture("Sampler0", texture).createRenderSetup()),
                RenderType.create("msdf_offset", RenderSetup.builder(stage -> stage == null ? OFFSET : OIT[stage.ordinal()])
                        .withTexture("Sampler0", texture).useLightmap().sortOnUpload().createRenderSetup()),
                GUI);
    }

    private static RenderPipeline pipeline(boolean lit, boolean offset, OitStage stage) {
        String name = stage != null ? stage.name().toLowerCase(Locale.ROOT) : offset ? "offset" : lit ? "world" : "flat";
        var builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath("fontbooster", "pipelines/msdf_" + name))
                .withVertexShader(Identifier.fromNamespaceAndPath("fontbooster", "msdf_font"))
                .withFragmentShader(Identifier.fromNamespaceAndPath("fontbooster", "msdf_font"))
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withPrimitiveTopology(PrimitiveTopology.QUADS);
        if (lit) {
            builder.withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR)
                    .withBindGroupLayout(BindGroupLayouts.FOG)
                    .withBindGroupLayout(BindGroupLayouts.SAMPLER2)
                    .withShaderDefine("AFFECTED_BY_FOG_AND_LIGHT");
        } else {
            builder.withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR);
        }
        if (stage != null) {
            builder.withSnippet(switch (stage) {
                case DEPTH_BOUNDS -> RenderPipelines.OIT_DEPTH_BOUNDS_SNIPPET;
                case TRANSMITTANCE -> RenderPipelines.OIT_TRANSMITTANCE_SNIPPET;
                case ACCUMULATE -> RenderPipelines.OIT_ACCUMULATE_SNIPPET;
            });
        } else {
            builder.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));
            if (!lit) builder.withDepthStencilState(Optional.empty());
            else if (offset) builder.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true, 1, 10));
            else builder.withDepthStencilState(DepthStencilState.DEFAULT);
        }
        return builder.build();
    }
}
