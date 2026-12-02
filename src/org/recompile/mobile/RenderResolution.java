package org.recompile.mobile;

/** Effective density for runtime-owned game render surfaces. */
public final class RenderResolution {
    public static final int DEFAULT_SCALE = 1;
    public static final int MAX_SCALE = 4;
    public static final long MAX_FRAME_PIXELS = 2_000_000L;

    private static volatile int effectiveScale = DEFAULT_SCALE;

    private RenderResolution() { }

    public static void setEffectiveScale(int scale) {
        if (scale < 1 || scale > MAX_SCALE)
            throw new IllegalArgumentException("Invalid render scale: " + scale);
        effectiveScale = scale;
    }

    public static int getEffectiveScale() {
        return effectiveScale;
    }
}
