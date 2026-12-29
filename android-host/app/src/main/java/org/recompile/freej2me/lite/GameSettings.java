package org.recompile.freej2me.lite;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.AtomicFile;
import org.recompile.freej2me.protocol.FramebufferProtocol;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.Properties;

final class GameSettings {
    static final int DEFAULT_WIDTH = 240;
    static final int DEFAULT_HEIGHT = 320;
    static final int MIN_CANVAS_SIZE = 64;
    static final int MAX_CANVAS_SIZE = 2048;
    static final int ORIENTATION_SYSTEM = 0;
    static final int ORIENTATION_PORTRAIT = 1;
    static final int ORIENTATION_LANDSCAPE = 2;
    static final int FILTER_NONE = 0;
    static final int FILTER_CRT_GRID = 1;
    static final int FILTER_LCD = 2;
    static final int RENDER_RESOLUTION_AUTO = 0;
    static final int RENDER_RESOLUTION_DEFAULT = 1;
    static final int RENDER_RESOLUTION_2X = 2;
    static final int RENDER_RESOLUTION_3X = 3;
    static final int RENDER_RESOLUTION_4X = 4;
    static final int MAX_RENDER_RESOLUTION_SCALE = 4;
    static final int BITMAP_UPSCALING_NEAREST = 0;
    static final int BITMAP_UPSCALING_BILINEAR = 1;
    static final int BITMAP_UPSCALING_MMPX = 2;
    static final int BITMAP_UPSCALING_XBR_LV3 = 3;
    private static final long MAX_RENDER_FRAME_PIXELS = 2_000_000L;

    int canvasWidth = DEFAULT_WIDTH;
    int canvasHeight = DEFAULT_HEIGHT;
    int canvasPosition;
    int orientationMode = ORIENTATION_SYSTEM;
    int canvasScale = 100;
    int renderResolutionMode = RENDER_RESOLUTION_DEFAULT;
    int bitmapUpscalingMode = BITMAP_UPSCALING_NEAREST;
    boolean reserveGamepadArea = true;
    boolean canvasStretchToFill;
    boolean canvasOutlineEnabled = true;
    boolean touchEnabled = true;
    boolean gamepadEnabled = true;
    boolean bitmapFontEnabled = true;
    int filterMode = FILTER_CRT_GRID;
    String gamepadLayoutId = "builtin:0";
    String physicalKeyMappings = "";
    String networkProfileId = "direct";

    static GameSettings load(Context context, File jar) {
        if (jar == null) return new GameSettings();
        Properties preferences = readPreferences(context, jar);
        GameSettings settings = new GameSettings();
        settings.canvasWidth = boundedInt(preferences.getProperty("canvas_width"),
                DEFAULT_WIDTH, MIN_CANVAS_SIZE, MAX_CANVAS_SIZE);
        settings.canvasHeight = boundedInt(preferences.getProperty("canvas_height"),
                DEFAULT_HEIGHT, MIN_CANVAS_SIZE, MAX_CANVAS_SIZE);
        settings.canvasPosition = positionIndex(
                preferences.getProperty("canvas_position", "top"));
        settings.orientationMode = orientationIndex(
                preferences.getProperty("orientation_mode", "system"));
        settings.canvasScale = boundedInt(preferences.getProperty("canvas_scale", "100"),
                100, 50, 100);
        settings.renderResolutionMode = renderResolutionModeFromProperty(
                preferences.getProperty("render_resolution_mode"));
        settings.bitmapUpscalingMode = bitmapUpscalingModeFromProperty(
                preferences.getProperty("bitmap_upscaling_mode"));
        settings.reserveGamepadArea = booleanProperty(
                preferences, "reserve_gamepad_area", true);
        settings.canvasStretchToFill = booleanProperty(
                preferences, "canvas_stretch_to_fill", false);
        settings.canvasOutlineEnabled = booleanProperty(
                preferences, "canvas_outline_enabled", true);
        settings.touchEnabled = booleanProperty(preferences, "touch_enabled", true);
        settings.gamepadEnabled = booleanProperty(preferences, "gamepad_enabled", true);
        settings.bitmapFontEnabled = booleanProperty(preferences, "bitmap_font_enabled", true);
        settings.filterMode = filterModeFromProperty(preferences.getProperty("filter_mode"),
                booleanProperty(preferences, "crt_filter_enabled", true));
        settings.gamepadLayoutId = preferences.getProperty("gamepad_layout_id", "builtin:0");
        settings.physicalKeyMappings = preferences.getProperty("physical_key_mappings", "");
        settings.networkProfileId = preferences.getProperty("network_profile_id", "direct");
        return settings;
    }

    boolean save(Context context, File jar) {
        if (jar == null) return false;
        Properties values = readPreferences(context, jar);
        values.setProperty("canvas_width", Integer.toString(canvasWidth));
        values.setProperty("canvas_height", Integer.toString(canvasHeight));
        values.setProperty("canvas_position", positionName(canvasPosition));
        values.setProperty("orientation_mode", orientationName(orientationMode));
        values.remove("internal_resolution_scale");
        values.setProperty("canvas_scale", Integer.toString(canvasScale));
        values.setProperty("render_resolution_mode",
                renderResolutionModeName(renderResolutionMode));
        values.setProperty("bitmap_upscaling_mode",
                bitmapUpscalingModeName(bitmapUpscalingMode));
        values.setProperty("reserve_gamepad_area", Boolean.toString(reserveGamepadArea));
        values.setProperty("canvas_stretch_to_fill", Boolean.toString(canvasStretchToFill));
        values.setProperty("canvas_outline_enabled", Boolean.toString(canvasOutlineEnabled));
        values.setProperty("touch_enabled", Boolean.toString(touchEnabled));
        values.setProperty("gamepad_enabled", Boolean.toString(gamepadEnabled));
        values.setProperty("bitmap_font_enabled", Boolean.toString(bitmapFontEnabled));
        values.setProperty("filter_mode", filterModeName(filterMode));
        values.remove("crt_filter_enabled");
        values.setProperty("gamepad_layout_id", gamepadLayoutId);
        values.setProperty("network_profile_id",
                networkProfileId == null ? "direct" : networkProfileId);
        if (physicalKeyMappings == null || physicalKeyMappings.isEmpty())
            values.remove("physical_key_mappings");
        else values.setProperty("physical_key_mappings", physicalKeyMappings);
        values.remove("separate_physical_keypad_directions");
        values.remove("split_dpad_and_analog");
        values.remove("analog_stick_mappings");
        return writePreferences(jar, values);
    }

    /** False until this game's settings were saved or it was launched. */
    static boolean isConfigured(Context context, File jar) {
        Properties values = readPreferences(context, jar);
        return values.containsKey("canvas_width")
                || booleanProperty(values, "launched_once", false);
    }

    static boolean hasLaunched(Context context, File jar) {
        if (jar == null) return false;
        return booleanProperty(readPreferences(context, jar), "launched_once", false);
    }

    static boolean markLaunched(Context context, File jar) {
        if (jar == null) return false;
        Properties values = readPreferences(context, jar);
        values.setProperty("launched_once", "true");
        return writePreferences(jar, values);
    }

    private static Properties readPreferences(Context context, File jar) {
        Properties values = new Properties();
        File file = settingsFile(jar);
        if (GameStorage.hasAtomicFile(file)) {
            try (InputStream input = new AtomicFile(file).openRead()) {
                values.load(input);
                return values;
            } catch (IOException error) {
                throw new IllegalStateException("Could not read saved game settings", error);
            }
        }

        SharedPreferences legacy = preferences(context, legacyJar(context, jar));
        Map<String, ?> oldValues = legacy.getAll();
        for (Map.Entry<String, ?> entry : oldValues.entrySet()) {
            Object value = entry.getValue();
            if (value != null) values.setProperty(entry.getKey(), String.valueOf(value));
        }
        if (!values.isEmpty()) writePreferences(jar, values);
        return values;
    }

    private static File settingsFile(File jar) {
        if (jar == null || jar.getParentFile() == null)
            throw new IllegalArgumentException("A game JAR path is required");
        return new File(jar.getParentFile(), "settings.properties");
    }

    private static File legacyJar(Context context, File jar) {
        if (jar == null || jar.getParentFile() == null) return jar;
        return new File(new File(new File(context.getFilesDir(), "games"),
                jar.getParentFile().getName()), "game.jar");
    }

    private static boolean writePreferences(File jar, Properties values) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            values.store(output, "J2MEX per-game settings");
            GameStorage.writeAtomic(settingsFile(jar), output.toByteArray());
            return true;
        } catch (IOException | RuntimeException error) {
            return false;
        }
    }

    private static boolean booleanProperty(Properties values, String key, boolean fallback) {
        String value = values.getProperty(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    static int filterModeFromProperty(String value, boolean legacyCrtEnabled) {
        if ("none".equals(value)) return FILTER_NONE;
        if ("crt_grid".equals(value)) return FILTER_CRT_GRID;
        if ("lcd".equals(value)) return FILTER_LCD;
        return legacyCrtEnabled ? FILTER_CRT_GRID : FILTER_NONE;
    }

    static String filterModeName(int mode) {
        switch (mode) {
            case FILTER_NONE: return "none";
            case FILTER_LCD: return "lcd";
            default: return "crt_grid";
        }
    }

    static int renderResolutionModeFromProperty(String value) {
        if ("auto".equals(value)) return RENDER_RESOLUTION_AUTO;
        if ("2x".equals(value)) return RENDER_RESOLUTION_2X;
        if ("3x".equals(value)) return RENDER_RESOLUTION_3X;
        if ("4x".equals(value)) return RENDER_RESOLUTION_4X;
        return RENDER_RESOLUTION_DEFAULT;
    }

    static String renderResolutionModeName(int mode) {
        switch (mode) {
            case RENDER_RESOLUTION_AUTO: return "auto";
            case RENDER_RESOLUTION_2X: return "2x";
            case RENDER_RESOLUTION_3X: return "3x";
            case RENDER_RESOLUTION_4X: return "4x";
            default: return "default";
        }
    }

    static int bitmapUpscalingModeFromProperty(String value) {
        if ("bilinear".equals(value)) return BITMAP_UPSCALING_BILINEAR;
        if ("mmpx".equals(value)) return BITMAP_UPSCALING_MMPX;
        if ("xbr_lv3".equals(value)) return BITMAP_UPSCALING_XBR_LV3;
        return BITMAP_UPSCALING_NEAREST;
    }

    static String bitmapUpscalingModeName(int mode) {
        switch (mode) {
            case BITMAP_UPSCALING_BILINEAR: return "bilinear";
            case BITMAP_UPSCALING_MMPX: return "mmpx";
            case BITMAP_UPSCALING_XBR_LV3: return "xbr_lv3";
            default: return "nearest";
        }
    }

    static int resolveRenderScale(int mode, int logicalWidth, int logicalHeight,
            int viewportWidth, int viewportHeight) {
        if (logicalWidth <= 0 || logicalHeight <= 0)
            return RENDER_RESOLUTION_DEFAULT;
        int requested;
        if (mode == RENDER_RESOLUTION_AUTO) {
            requested = viewportWidth <= 0 || viewportHeight <= 0
                    ? RENDER_RESOLUTION_DEFAULT
                    : Math.min(MAX_RENDER_RESOLUTION_SCALE,
                            Math.min(viewportWidth / logicalWidth,
                                    viewportHeight / logicalHeight));
        } else {
            requested = Math.max(RENDER_RESOLUTION_DEFAULT,
                    Math.min(MAX_RENDER_RESOLUTION_SCALE, mode));
        }
        for (int scale = requested; scale > RENDER_RESOLUTION_DEFAULT; scale--) {
            long width = (long) logicalWidth * scale;
            long height = (long) logicalHeight * scale;
            if (width <= FramebufferProtocol.MAX_EDGE
                    && height <= FramebufferProtocol.MAX_EDGE
                    && width * height <= MAX_RENDER_FRAME_PIXELS) return scale;
        }
        return RENDER_RESOLUTION_DEFAULT;
    }

    private static SharedPreferences preferences(Context context, File jar) {
        return context.getSharedPreferences("game_settings_" + keyFor(jar),
                Context.MODE_PRIVATE);
    }

    private static String keyFor(File jar) {
        String path;
        try {
            path = jar == null ? "default" : jar.getCanonicalPath();
        } catch (IOException error) {
            path = jar == null ? "default" : jar.getAbsolutePath();
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(path.getBytes(StandardCharsets.UTF_8));
            StringBuilder key = new StringBuilder(digest.length * 2);
            for (byte value : digest) {
                key.append(Character.forDigit((value >>> 4) & 0xf, 16));
                key.append(Character.forDigit(value & 0xf, 16));
            }
            return key.toString();
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 is unavailable", error);
        }
    }

    private static int boundedInt(String value, int fallback, int minimum, int maximum) {
        try {
            int parsed = Integer.parseInt(value);
            return Math.max(minimum, Math.min(maximum, parsed));
        } catch (Exception ignored) {
            return fallback;
        }
    }

    static String positionName(int position) {
        switch (position) {
            case 1: return "center";
            case 2: return "bottom";
            default: return "top";
        }
    }

    static String orientationName(int orientation) {
        switch (orientation) {
            case ORIENTATION_PORTRAIT: return "portrait";
            case ORIENTATION_LANDSCAPE: return "landscape";
            default: return "system";
        }
    }

    private static int orientationIndex(String orientation) {
        if ("portrait".equals(orientation)) return ORIENTATION_PORTRAIT;
        if ("landscape".equals(orientation)) return ORIENTATION_LANDSCAPE;
        return ORIENTATION_SYSTEM;
    }

    private static int positionIndex(String position) {
        if ("center".equals(position)) return 1;
        if ("bottom".equals(position)) return 2;
        return 0;
    }
}
