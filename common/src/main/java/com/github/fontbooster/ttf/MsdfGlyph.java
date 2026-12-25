package com.github.fontbooster.ttf;

import com.github.fontbooster.FontConfig;
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.UnbakedGlyph;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.network.chat.Style;
import org.jspecify.annotations.Nullable;
import org.lwjgl.util.freetype.FT_Face;
import org.slf4j.Logger;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;

public record MsdfGlyph(UnbakedGlyph original, Source source, int index, float oversample) implements UnbakedGlyph {
    public interface Source {
        FT_Face fontbooster$face();
    }

    private static final Logger LOGGER = LogUtils.getLogger();
    // Bound both queued outlines and generated bitmaps waiting for the render thread.
    private static final Semaphore CAPACITY = new Semaphore(256);
    private static final ConcurrentLinkedQueue<Upload> UPLOADS = new ConcurrentLinkedQueue<>();
    private static final ExecutorService WORKERS = Executors.newFixedThreadPool(2,
            Thread.ofPlatform().daemon().name("FontBooster MSDF ", 1).factory());

    @Override
    public GlyphInfo info() {
        return original.info();
    }

    @Override
    public BakedGlyph bake(Stitcher stitcher) {
        if (!FontConfig.current().ttfMsdf()) return original.bake(stitcher);
        return new Pending(this, stitcher);
    }

    private record Upload(Pending target, BakedGlyph atlasMarker, @Nullable MsdfBitmap bitmap) {}

    public static void uploadReadyGlyphs() {
        int limit = FontConfig.current().maxGlyphUploadsPerFrame();
        int uploaded = 0;
        while (limit == 0 || uploaded < limit) {
            Upload upload = UPLOADS.poll();
            if (upload == null) break;
            CAPACITY.release();
            Pending target = upload.target;
            // FontSet recreates its missing glyph on every atlas reset, including option changes.
            if (target.glyph.source.fontbooster$face() == null || target.stitcher.getMissing() != upload.atlasMarker) {
                continue;
            }
            if (upload.bitmap == null) {
                target.ready = upload.atlasMarker;
                continue;
            }
            target.ready = target.stitcher.stitch(target.info(), upload.bitmap);
            uploaded++;
        }
    }

    private static final class Pending implements BakedGlyph {
        private final MsdfGlyph glyph;
        private final Stitcher stitcher;
        private boolean requested;
        private BakedGlyph ready;
        private BakedGlyph vanilla;

        Pending(MsdfGlyph glyph, Stitcher stitcher) {
            this.glyph = glyph;
            this.stitcher = stitcher;
        }

        @Override
        public GlyphInfo info() {
            return glyph.info();
        }

        // Measuring text must not enqueue the entire font. Only start work for visible glyphs.
        private void request(FT_Face face) {
            if (!CAPACITY.tryAcquire()) return;
            try {
                TrueTypeOutline outline = TrueTypeOutline.copy(face, glyph.index, glyph.oversample);
                BakedGlyph atlasMarker = stitcher.getMissing();
                if (outline == null) {
                    ready = atlasMarker;
                    return;
                }
                CompletableFuture.supplyAsync(outline::generate, WORKERS).whenComplete((bitmap, error) -> {
                    if (error != null) LOGGER.warn("Could not generate MSDF for glyph {}", glyph.index, error);
                    UPLOADS.add(new Upload(this, atlasMarker, bitmap));
                });
                requested = true;
            } finally {
                if (!requested) CAPACITY.release();
            }
        }

        @Override
        public TextRenderable.@Nullable Styled createGlyph(float x, float y, int color, int shadowColor, Style style,
                                                          float boldOffset, float shadowOffset) {
            BakedGlyph current = null;
            if (RenderSystem.isOnRenderThread()) {
                FT_Face face = glyph.source.fontbooster$face();
                if (face != null) {
                    if (IrisWorldText.VANILLA_TTF.isBound()) {
                        if (vanilla == null) vanilla = glyph.original.bake(stitcher);
                        current = vanilla;
                    } else {
                        if (ready == null && !requested) request(face);
                        current = ready;
                    }
                }
            }
            if (current == null) {
                // Font still advances by info().getAdvance() for a null renderable.
                if (!FontConfig.current().showPendingGlyphs()) return null;
                current = stitcher.getMissing();
            }
            return current.createGlyph(x, y, color, shadowColor, style, boldOffset, shadowOffset);
        }
    }
}
