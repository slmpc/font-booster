package com.github.fontbooster.ttf;

import io.github.slmpc.msdfgen.Msdf;
import io.github.slmpc.msdfgen.Shape;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.freetype.FT_BBox;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;
import org.lwjgl.util.freetype.FT_Matrix;
import org.lwjgl.util.freetype.FT_Outline;
import org.lwjgl.util.freetype.FT_Outline_ConicToFunc;
import org.lwjgl.util.freetype.FT_Outline_CubicToFunc;
import org.lwjgl.util.freetype.FT_Outline_Funcs;
import org.lwjgl.util.freetype.FT_Outline_LineToFunc;
import org.lwjgl.util.freetype.FT_Outline_MoveToFunc;
import org.lwjgl.util.freetype.FT_Vector;

import static org.lwjgl.util.freetype.FreeType.*;

/** Only this snapshot crosses the worker boundary. FreeType reuses its slot on every load. */
record TrueTypeOutline(Shape shape, int width, int height, int left, int top, float oversample, byte[] coverage) {
    private static final double EM_SIZE = 32.0;
    // Eight texels across the distance range, plus one texel for bilinear filtering.
    private static final int HALF_RANGE = 4;
    private static final int PADDING = HALF_RANGE + 1;

    static TrueTypeOutline copy(FT_Face face, int index, float oversample) {
        synchronized (face) {
            if (FT_Load_Glyph(face, index, FT_LOAD_NO_HINTING | FT_LOAD_NO_BITMAP) != 0) return null;
            var slot = face.glyph();
            if (slot == null || slot.format() != FT_GLYPH_FORMAT_OUTLINE) return null;
            FT_Outline outline = slot.outline();
            if (outline.n_points() <= 0) return null;

            // FreeType has already applied the resource pack shift in 26.6 coordinates.
            double scale = EM_SIZE / face.size().metrics().y_ppem();
            float density = (float) (oversample * scale);
            if (!(density > 0) || !Float.isFinite(density)) return null;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                FT_BBox box = FT_BBox.malloc(stack);
                FT_Outline_Get_CBox(outline, box);
                double unit = scale / 64.0;
                int left = (int) Math.floor(box.xMin() * unit) - PADDING;
                int bottom = (int) Math.floor(box.yMin() * unit) - PADDING;
                int right = (int) Math.ceil(box.xMax() * unit) + PADDING;
                int top = (int) Math.ceil(box.yMax() * unit) + PADDING;
                int width = right - left;
                int height = top - bottom;
                if (width <= 0 || width > 256 || height <= 0 || height > 256) return null;

                if (FT_Outline_Get_Orientation(outline) == FT_ORIENTATION_POSTSCRIPT) {
                    FT_Outline_Reverse(outline);
                }
                Shape shape = new Path(unit).read(outline, stack);
                if (shape == null) return null;
                byte[] coverage = referenceCoverage(slot, stack, scale, width, height, left, top);
                return new TrueTypeOutline(shape, width, height, left, top, density, coverage);
            }
        }
    }

    // Rasterize the same unhinted outline on the atlas grid before FreeType reuses its slot.
    private static byte[] referenceCoverage(FT_GlyphSlot slot, MemoryStack stack, double scale,
                                             int width, int height, int left, int top) {
        int fixedScale = (int) Math.round(scale * 65536);
        FT_Outline_Transform(slot.outline(), FT_Matrix.malloc(stack).set(fixedScale, 0, 0, fixedScale));
        if (FT_Render_Glyph(slot, FT_RENDER_MODE_NORMAL) != 0) return null;
        var bitmap = slot.bitmap();
        int x = slot.bitmap_left() - left;
        int y = top - slot.bitmap_top();
        if (bitmap.pixel_mode() != FT_PIXEL_MODE_GRAY || bitmap.pitch() < bitmap.width()
                || x < 0 || y < 0 || x + bitmap.width() > width || y + bitmap.rows() > height) return null;
        var data = bitmap.buffer(bitmap.rows() * bitmap.pitch());
        if (data == null) return null;
        byte[] result = new byte[width * height];
        for (int row = 0; row < bitmap.rows(); row++) {
            data.get(row * bitmap.pitch(), result, (y + row) * width + x, bitmap.width());
        }
        return result;
    }

    MsdfBitmap generate() {
        var transform = new Msdf.Transform(1, 1, -left, height - top, -HALF_RANGE, HALF_RANGE);
        float[] rgb = Msdf.generateOverlapping(shape, width, height, transform);
        int[] pixels = new int[width * height];
        boolean invalid = false;
        // msdfgen starts at the bottom left, NativeImage starts at the top left.
        for (int y = 0; y < height; y++) {
            int src = (height - 1 - y) * width * 3;
            for (int x = 0; x < width; x++, src += 3) {
                int i = y * width + x;
                int r = channel(rgb[src]), g = channel(rgb[src + 1]), b = channel(rgb[src + 2]);
                pixels[i] = 0xff000000 | r | g << 8 | b << 16;
                if (coverage != null && !invalid) {
                    // Ignore antialiased edges. A wrong sign by > 0.25 texel in a solid
                    // or empty cell indicates a spurious fill (e.g. MiSans U+8BA4).
                    int median = Math.max(Math.min(r, g), Math.min(Math.max(r, g), b));
                    int alpha = coverage[i] & 255;
                    invalid = (alpha == 0 && median >= 136) || (alpha == 255 && median <= 119);
                }
            }
        }
        if (invalid) rebuildDistances(pixels);
        return new MsdfBitmap(width, height, left / oversample, top / oversample, oversample, pixels);
    }

    // A bad contour can affect a whole wedge, including the padding. Rebuild the
    // glyph as a scalar signed distance field in RGB so the same shader can sample it.
    private void rebuildDistances(int[] pixels) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int i = y * width + x;
                int alpha = coverage[i] & 255;
                float distance = alpha / 255f - 0.5f;
                if (alpha == 0 || alpha == 255) {
                    float nearest = HALF_RANGE;
                    for (int row = Math.max(0, y - HALF_RANGE); row <= Math.min(height - 1, y + HALF_RANGE); row++) {
                        for (int col = Math.max(0, x - HALF_RANGE); col <= Math.min(width - 1, x + HALF_RANGE); col++) {
                            int other = coverage[row * width + col] & 255;
                            if (other == alpha) continue;
                            int dx = col - x, dy = row - y;
                            float edge = 0.5f - Math.abs(other - alpha) / 255f;
                            nearest = Math.min(nearest, (float) Math.sqrt(dx * dx + dy * dy) + edge);
                        }
                    }
                    distance = alpha == 0 ? -nearest : nearest;
                }
                int value = channel(0.5f + distance / (2 * HALF_RANGE));
                pixels[i] = 0xff000000 | value * 0x010101;
            }
        }
    }

    private static int channel(float value) {
        return Math.round(Math.clamp(value, 0f, 1f) * 255);
    }

    // Let FreeType resolve implicit on-curve points and close each contour.
    private static final class Path {
        private final Shape shape = new Shape();
        private final double unit;
        private Shape.Contour contour;
        private double x, y;

        Path(double unit) {
            this.unit = unit;
        }

        private int move(long to) {
            x = FT_Vector.nx(to) * unit;
            y = FT_Vector.ny(to) * unit;
            return 0;
        }

        Shape read(FT_Outline outline, MemoryStack stack) {
            try (var start = FT_Outline_MoveToFunc.create((to, data) -> {
                contour = shape.addContour();
                return move(to);
            }); var line = FT_Outline_LineToFunc.create((to, data) -> {
                contour.line(x, y, FT_Vector.nx(to) * unit, FT_Vector.ny(to) * unit);
                return move(to);
            }); var quadratic = FT_Outline_ConicToFunc.create((c, to, data) -> {
                contour.quadratic(x, y, FT_Vector.nx(c) * unit, FT_Vector.ny(c) * unit,
                        FT_Vector.nx(to) * unit, FT_Vector.ny(to) * unit);
                return move(to);
            }); var cubic = FT_Outline_CubicToFunc.create((a, b, to, data) -> {
                contour.cubic(x, y, FT_Vector.nx(a) * unit, FT_Vector.ny(a) * unit,
                        FT_Vector.nx(b) * unit, FT_Vector.ny(b) * unit, FT_Vector.nx(to) * unit, FT_Vector.ny(to) * unit);
                return move(to);
            })) {
                var callbacks = FT_Outline_Funcs.calloc(stack).move_to(start).line_to(line)
                        .conic_to(quadratic).cubic_to(cubic);
                return FT_Outline_Decompose(outline, callbacks, 0L) == 0 ? shape : null;
            }
        }
    }
}
