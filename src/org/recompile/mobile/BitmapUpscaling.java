package org.recompile.mobile;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.lang.ref.WeakReference;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Optional source-image reconstruction for high-resolution game rendering.
 * Game-visible image data is never replaced; only draw-time copies are cached.
 */
public final class BitmapUpscaling {
    public static final int NEAREST = 0;
    public static final int BILINEAR = 1;
    public static final int MMPX = 2;
    public static final int XBR_LV3 = 3;

    private static final long MAX_OUTPUT_PIXELS = 1_048_576L;
    private static final long MIN_CACHE_BYTES = 4L * 1024L * 1024L;
    private static final long MAX_CACHE_BYTES = 16L * 1024L * 1024L;
    private static final long CACHE_BUDGET_BYTES = Math.max(MIN_CACHE_BYTES,
            Math.min(MAX_CACHE_BYTES, Runtime.getRuntime().maxMemory() / 16L));

    private static final Object CACHE_LOCK = new Object();
    private static final LinkedHashMap<RegionKey, BufferedImage> CACHE =
            new LinkedHashMap<RegionKey, BufferedImage>(32, 0.75f, true);
    private static final WeakHashMap<BufferedImage, Boolean> OPAQUE_SOURCES =
            new WeakHashMap<BufferedImage, Boolean>();

    private static volatile int mode = NEAREST;
    private static volatile int effectiveScale = 1;
    private static long cacheBytes;
    private static long failedOutputPixelLimit = Long.MAX_VALUE;

    private BitmapUpscaling() { }

    /** Configure the per-game choice before the MIDlet starts. */
    public static void configure(int selectedMode, int renderScale) {
        if (selectedMode < NEAREST || selectedMode > XBR_LV3) {
            throw new IllegalArgumentException("Invalid bitmap upscaling mode: " + selectedMode);
        }
        int boundedScale = Math.max(1, Math.min(4, renderScale));
        synchronized (CACHE_LOCK) {
            if (mode != selectedMode || effectiveScale != boundedScale) {
                CACHE.clear();
                OPAQUE_SOURCES.clear();
                cacheBytes = 0;
            }
            mode = selectedMode;
            effectiveScale = boundedScale;
        }
    }

    public static int getMode() {
        return mode;
    }

    public static int getEffectiveScale() {
        return effectiveScale;
    }

    /**
     * Draw a source rectangle through the selected policy. Returns false when
     * the caller should use its existing draw path unchanged.
     */
    public static boolean draw(Graphics2D graphics, PlatformImage source,
            int sourceX, int sourceY, int sourceWidth, int sourceHeight,
            int destinationX, int destinationY, int destinationWidth, int destinationHeight,
            int targetScale, int transform) {
        int selectedMode = mode;
        if (graphics == null || source == null || targetScale <= 1
                || source.getPixelScale() != 1
                || sourceWidth <= 0 || sourceHeight <= 0
                || sourceX < 0 || sourceY < 0
                || (long) sourceX + sourceWidth > source.getWidth()
                || (long) sourceY + sourceHeight > source.getHeight()) {
            return false;
        }

        boolean fullImage = sourceX == 0 && sourceY == 0
                && sourceWidth == source.getWidth() && sourceHeight == source.getHeight()
                && transform == 0;

        if (selectedMode == BILINEAR) {
            if (fullImage) {
                drawWithInterpolation(graphics, source.getCanvas(),
                        destinationX, destinationY, destinationWidth, destinationHeight,
                        0, 0, sourceWidth, sourceHeight,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                return true;
            }
            // Mutable atlas regions can change every frame; keep the existing
            // nearest-neighbor behavior rather than caching stale pixels.
            if (source.isMutable()) return false;
            BufferedImage region = prepare(source.getCanvas(), sourceX, sourceY,
                    sourceWidth, sourceHeight, 1, BILINEAR, transform, true);
            if (region == null) return false;
            drawWithInterpolation(graphics, region, destinationX, destinationY,
                    destinationWidth, destinationHeight, 0, 0,
                    region.getWidth(), region.getHeight(),
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            return true;
        }

        if (selectedMode != MMPX && selectedMode != XBR_LV3) return false;
        if (source.isMutable() || source.isRenderingSurface()) return false;

        int factor = chooseFactor(sourceWidth, sourceHeight, targetScale);
        if (factor < 2) return false;
        BufferedImage enhanced = prepare(source.getCanvas(), sourceX, sourceY,
                sourceWidth, sourceHeight, factor, selectedMode, transform, true);
        if (enhanced == null) return false;

        Object interpolation = selectedMode == XBR_LV3 && factor != targetScale
                ? RenderingHints.VALUE_INTERPOLATION_BILINEAR
                : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR;
        drawWithInterpolation(graphics, enhanced, destinationX, destinationY,
                destinationWidth, destinationHeight, 0, 0,
                enhanced.getWidth(), enhanced.getHeight(), interpolation);
        return true;
    }

    /** Reconstruct an opaque, immutable Mascot model texture for Micro3D only. */
    public static BufferedImage enhanceMicro3DModelTexture(
            BufferedImage source, boolean modelTexture, int targetScale) {
        int selectedMode = mode;
        if (!modelTexture || source == null || targetScale <= 1
                || (selectedMode != MMPX && selectedMode != XBR_LV3)
                || !isOpaque(source)) {
            return source;
        }
        int factor = chooseFactor(source.getWidth(), source.getHeight(), targetScale);
        if (factor < 2) return source;
        BufferedImage enhanced = prepare(source, 0, 0, source.getWidth(), source.getHeight(),
                factor, selectedMode, 0, true);
        return enhanced == null ? source : enhanced;
    }

    private static int chooseFactor(int width, int height, int targetScale) {
        long allowedPixels = Math.min(MAX_OUTPUT_PIXELS, failedOutputPixelLimit - 1);
        for (int factor = Math.min(4, targetScale); factor >= 2; factor--) {
            long outputPixels = (long) width * height * factor * factor;
            if (outputPixels > 0 && outputPixels <= allowedPixels
                    && outputPixels <= Integer.MAX_VALUE) {
                return factor;
            }
        }
        return 1;
    }

    private static BufferedImage prepare(BufferedImage source, int x, int y,
            int width, int height, int factor, int selectedMode, int transform,
            boolean cacheable) {
        if (source == null || width < 1 || height < 1 || factor < 1
                || (long) x + width > source.getWidth()
                || (long) y + height > source.getHeight()) {
            return null;
        }
        if (factor > 1 && (selectedMode != MMPX && selectedMode != XBR_LV3)) return null;
        if (factor > 1 && ((long) width * height * factor * factor > MAX_OUTPUT_PIXELS
                || (long) width * height > Integer.MAX_VALUE / ((long) factor * factor))) {
            return null;
        }

        RegionKey key = cacheable
                ? new RegionKey(source, x, y, width, height, factor, selectedMode, transform)
                : null;
        if (key != null) {
            synchronized (CACHE_LOCK) {
                purgeCollectedSources();
                BufferedImage hit = CACHE.get(key);
                if (hit != null) return hit;
            }
        }

        BufferedImage output;
        try {
            BufferedImage region = copyRegion(source, x, y, width, height, transform);
            if (region == null) return null;
            if (factor == 1) {
                output = region;
            } else {
                int outputWidth = region.getWidth() * factor;
                int outputHeight = region.getHeight() * factor;
                int[] input = region.getRGB(0, 0, region.getWidth(), region.getHeight(),
                        null, 0, region.getWidth());
                output = new BufferedImage(outputWidth, outputHeight, BufferedImage.TYPE_INT_ARGB);
                if (selectedMode == MMPX) {
                    int[] reconstructed = MmpxScaler.scale(input,
                            region.getWidth(), region.getHeight(), factor);
                    output.setRGB(0, 0, outputWidth, outputHeight,
                            reconstructed, 0, outputWidth);
                } else {
                    XbrFreeScaler.scaleRows(input, region.getWidth(), region.getHeight(),
                            factor, (firstRow, pixels, rows) -> output.setRGB(
                                    0, firstRow, outputWidth, rows, pixels, 0, outputWidth));
                }
            }
        } catch (OutOfMemoryError error) {
            long outputPixels = (long) width * height * factor * factor;
            synchronized (CACHE_LOCK) {
                failedOutputPixelLimit = Math.min(failedOutputPixelLimit, outputPixels);
                CACHE.clear();
                OPAQUE_SOURCES.clear();
                cacheBytes = 0;
            }
            System.out.println("[bitmap-upscale] allocation failed at " + outputPixels
                    + " pixels; future reconstructions will use smaller images");
            return null;
        }

        if (key != null) {
            synchronized (CACHE_LOCK) {
                purgeCollectedSources();
                BufferedImage existing = CACHE.get(key);
                if (existing != null) return existing;
                long bytes = imageBytes(output);
                if (bytes <= CACHE_BUDGET_BYTES) {
                    CACHE.put(key, output);
                    cacheBytes += bytes;
                    trimCache();
                }
            }
        }
        return output;
    }

    private static BufferedImage copyRegion(BufferedImage source, int x, int y,
            int width, int height, int transform) {
        BufferedImage region = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = region.createGraphics();
        try {
            graphics.setComposite(AlphaComposite.Src);
            graphics.drawImage(source, 0, 0, width, height,
                    x, y, x + width, y + height, null);
        } finally {
            graphics.dispose();
        }
        return transform == 0 ? region : PlatformImage.transformImage(region, transform);
    }

    private static boolean isOpaque(BufferedImage image) {
        synchronized (CACHE_LOCK) {
            Boolean cached = OPAQUE_SOURCES.get(image);
            if (cached != null) return cached;
        }
        boolean opaque = true;
        int width = image.getWidth();
        int height = image.getHeight();
        int[] row = new int[width];
        for (int y = 0; y < height && opaque; y++) {
            image.getRGB(0, y, width, 1, row, 0, width);
            for (int color : row) {
                if ((color >>> 24) != 255) {
                    opaque = false;
                    break;
                }
            }
        }
        synchronized (CACHE_LOCK) {
            OPAQUE_SOURCES.put(image, opaque);
        }
        return opaque;
    }

    private static void drawWithInterpolation(Graphics2D graphics, BufferedImage image,
            int dx, int dy, int dw, int dh, int sx, int sy, int sw, int sh,
            Object interpolation) {
        RenderingHints oldHints = graphics.getRenderingHints();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, interpolation);
            graphics.drawImage(image, dx, dy, dx + dw, dy + dh,
                    sx, sy, sx + sw, sy + sh, null);
        } finally {
            graphics.setRenderingHints(oldHints);
        }
    }

    private static long imageBytes(BufferedImage image) {
        return (long) image.getWidth() * image.getHeight() * 4L;
    }

    private static void purgeCollectedSources() {
        Iterator<Map.Entry<RegionKey, BufferedImage>> iterator =
                CACHE.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<RegionKey, BufferedImage> entry = iterator.next();
            if (entry.getKey().source.get() == null) {
                cacheBytes -= imageBytes(entry.getValue());
                iterator.remove();
            }
        }
    }

    private static void trimCache() {
        Iterator<Map.Entry<RegionKey, BufferedImage>> iterator =
                CACHE.entrySet().iterator();
        while (cacheBytes > CACHE_BUDGET_BYTES && iterator.hasNext()) {
            Map.Entry<RegionKey, BufferedImage> entry = iterator.next();
            cacheBytes -= imageBytes(entry.getValue());
            iterator.remove();
        }
    }

    private static final class RegionKey {
        final WeakReference<BufferedImage> source;
        final int identity;
        final int x, y, width, height, factor, mode, transform;

        RegionKey(BufferedImage source, int x, int y, int width, int height,
                int factor, int mode, int transform) {
            this.source = new WeakReference<BufferedImage>(source);
            identity = System.identityHashCode(source);
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.factor = factor;
            this.mode = mode;
            this.transform = transform;
        }

        @Override public int hashCode() {
            int result = identity;
            result = 31 * result + x;
            result = 31 * result + y;
            result = 31 * result + width;
            result = 31 * result + height;
            result = 31 * result + factor;
            result = 31 * result + mode;
            return 31 * result + transform;
        }

        @Override public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof RegionKey)) return false;
            RegionKey key = (RegionKey) other;
            BufferedImage image = source.get();
            return image != null && image == key.source.get()
                    && identity == key.identity && x == key.x && y == key.y
                    && width == key.width && height == key.height
                    && factor == key.factor && mode == key.mode
                    && transform == key.transform;
        }
    }
}
