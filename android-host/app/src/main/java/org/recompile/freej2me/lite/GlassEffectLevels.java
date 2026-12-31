package org.recompile.freej2me.lite;

/** Shared appearance parameters for glass surfaces in the launcher. */
public final class GlassEffectLevels {
    public static final int LEVEL_1 = 1;
    public static final int LEVEL_2 = 2;
    public static final int LEVEL_3 = 3;
    public static final int MORE_CARDS = 4;
    public static final int GAME_SETTINGS_CARDS = 5;
    public static final int NAVIGATION = LEVEL_1;
    public static final int POPUP = LEVEL_1;
    public static final int HEADER_CONTROLS = LEVEL_1;
    public static final int FOCUSED_ROW_OVERLAY_COLOR = 0x2BFFFFFF;
    public static final int ACTIVE_NEUTRAL_OVERLAY_COLOR = FOCUSED_ROW_OVERLAY_COLOR;
    private static final float COMMON_BLUR_RADIUS = 16f;
    private static final int LEVEL_1_OVERLAY_COLOR = 0x26181818;
    private static final int CARD_LEVEL_1_OVERLAY_COLOR = 0x1DD9E2FF;
    private static final int LEVEL_2_OVERLAY_COLOR = 0x33FFFFFF;
    private static final int LEVEL_3_OVERLAY_COLOR = 0x4DFFFFFF;

    private GlassEffectLevels() { }

    public static float blurRadius(int level) {
        return COMMON_BLUR_RADIUS;
    }

    public static int overlayColor(int level) {
        switch (level) {
            case MORE_CARDS:
            case GAME_SETTINGS_CARDS:
                return CARD_LEVEL_1_OVERLAY_COLOR;
            case LEVEL_2:
                return LEVEL_2_OVERLAY_COLOR;
            case LEVEL_3:
                return LEVEL_3_OVERLAY_COLOR;
            case LEVEL_1:
            default:
                return LEVEL_1_OVERLAY_COLOR;
        }
    }
}
