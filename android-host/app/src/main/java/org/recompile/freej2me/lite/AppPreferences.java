package org.recompile.freej2me.lite;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.util.Locale;

/** App-wide preferences; the runtime process exchanges snapshots through explicit IPC. */
final class AppPreferences {
    private static final String NAME = "app_preferences";
    private static final String FPS = "show_fps";
    private static final String DEBUG_LOGS = "debug_logs_enabled";
    private static final String STATUS_BAR = "status_bar_visible";
    private static final String KEEP_GAME_IN_BACKGROUND = "keep_game_in_background";
    private static final String VIBRATION_ENABLED = "vibration_enabled";
    private static final String FROSTED_GLASS_ENABLED = "frosted_glass_enabled";
    private static final String WALLPAPER_BLUR_ENABLED = "wallpaper_blur_enabled";
    private static final String LAUNCHER_WALLPAPER_URI = "launcher_wallpaper_uri";
    private static final String BACKGROUND_NOTIFICATION_PROMPTED =
            "background_notification_prompted";
    private static final String LANGUAGE = "language";
    private static final String MIDI_SOUNDFONT_PATH = "midi_soundfont_path";
    static final String ACTION_RUNTIME_SETTINGS_CHANGED =
            "org.recompile.freej2me.lite.RUNTIME_SETTINGS_CHANGED";
    static final String ACTION_BACKGROUND_ACTIVITY_CHANGED =
            "org.recompile.freej2me.lite.BACKGROUND_ACTIVITY_CHANGED";
    static final String ACTION_WALLPAPER_APPEARANCE_CHANGED =
            "org.recompile.freej2me.lite.WALLPAPER_APPEARANCE_CHANGED";
    static final String EXTRA_SHOW_FPS = "app_preferences.show_fps";
    static final String EXTRA_DEBUG_LOGS = "app_preferences.debug_logs";
    static final String EXTRA_STATUS_BAR = "app_preferences.status_bar";
    static final String EXTRA_KEEP_GAME_IN_BACKGROUND =
            "app_preferences.keep_game_in_background";
    static final String EXTRA_VIBRATION_ENABLED = "app_preferences.vibration_enabled";
    static final String EXTRA_FROSTED_GLASS_ENABLED = "app_preferences.frosted_glass_enabled";
    static final String EXTRA_LAUNCHER_WALLPAPER_URI =
            "app_preferences.launcher_wallpaper_uri";
    static final String ACTION_VIBRATION_SETTING_CHANGED =
            "org.recompile.freej2me.lite.VIBRATION_SETTING_CHANGED";
    static final String EXTRA_BACKGROUND_NOTIFICATION_PROMPTED =
            "app_preferences.background_notification_prompted";
    static final String EXTRA_MIDI_SOUNDFONT_PATH =
            "app_preferences.midi_soundfont_path";

    private AppPreferences() { }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    static void addRuntimeSnapshotExtras(Context context, Intent intent) {
        intent.putExtra(EXTRA_SHOW_FPS, showFps(context));
        intent.putExtra(EXTRA_DEBUG_LOGS, debugLogsEnabled(context));
        intent.putExtra(EXTRA_STATUS_BAR, statusBarVisible(context));
        intent.putExtra(EXTRA_KEEP_GAME_IN_BACKGROUND, keepGameInBackground(context));
        intent.putExtra(EXTRA_VIBRATION_ENABLED, vibrationEnabled(context));
        intent.putExtra(EXTRA_FROSTED_GLASS_ENABLED, frostedGlassEnabled(context));
        intent.putExtra(EXTRA_LAUNCHER_WALLPAPER_URI, launcherWallpaperUri(context));
        intent.putExtra(EXTRA_BACKGROUND_NOTIFICATION_PROMPTED,
                backgroundNotificationPrompted(context));
        intent.putExtra(EXTRA_MIDI_SOUNDFONT_PATH, midiSoundFontPath(context));
    }

    static void syncRuntimeSettingsToMain(Context context, boolean showFps,
            boolean debugLogs, boolean statusBar, boolean keepGameInBackground,
            boolean vibrationEnabled) {
        Intent update = new Intent(context, AppPreferencesReceiver.class);
        update.setAction(ACTION_RUNTIME_SETTINGS_CHANGED);
        update.putExtra(EXTRA_SHOW_FPS, showFps);
        update.putExtra(EXTRA_DEBUG_LOGS, debugLogs);
        update.putExtra(EXTRA_STATUS_BAR, statusBar);
        update.putExtra(EXTRA_KEEP_GAME_IN_BACKGROUND, keepGameInBackground);
        update.putExtra(EXTRA_VIBRATION_ENABLED, vibrationEnabled);
        context.sendBroadcast(update);
        broadcastVibrationSetting(context, vibrationEnabled);
    }

    static void broadcastBackgroundActivityChanged(Context context, boolean enabled) {
        Intent update = new Intent(ACTION_BACKGROUND_ACTIVITY_CHANGED)
                .setPackage(context.getPackageName())
                .putExtra(EXTRA_KEEP_GAME_IN_BACKGROUND, enabled);
        context.sendBroadcast(update);
    }

    static boolean persistRuntimeSnapshot(Context context, Intent update) {
        return preferences(context).edit()
                .putBoolean(FPS, update.getBooleanExtra(EXTRA_SHOW_FPS, false))
                .putBoolean(DEBUG_LOGS, update.getBooleanExtra(EXTRA_DEBUG_LOGS, false))
                .putBoolean(STATUS_BAR,
                        update.getBooleanExtra(EXTRA_STATUS_BAR, statusBarVisible(context)))
                .putBoolean(KEEP_GAME_IN_BACKGROUND,
                        update.getBooleanExtra(EXTRA_KEEP_GAME_IN_BACKGROUND,
                                keepGameInBackground(context)))
                .putBoolean(VIBRATION_ENABLED,
                        update.getBooleanExtra(EXTRA_VIBRATION_ENABLED,
                                vibrationEnabled(context)))
                .commit();
    }

    static boolean showFps(Context context) {
        return preferences(context).getBoolean(FPS, false);
    }

    static void setShowFps(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(FPS, enabled).apply();
    }

    static boolean debugLogsEnabled(Context context) {
        return preferences(context).getBoolean(DEBUG_LOGS, false);
    }

    static void setDebugLogsEnabled(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(DEBUG_LOGS, enabled).apply();
    }

    static boolean statusBarVisible(Context context) {
        return preferences(context).getBoolean(STATUS_BAR, true);
    }

    static void setStatusBarVisible(Context context, boolean visible) {
        preferences(context).edit().putBoolean(STATUS_BAR, visible).apply();
    }

    static boolean keepGameInBackground(Context context) {
        return preferences(context).getBoolean(KEEP_GAME_IN_BACKGROUND, true);
    }

    static void setKeepGameInBackground(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(KEEP_GAME_IN_BACKGROUND, enabled).apply();
    }

    static boolean vibrationEnabled(Context context) {
        return preferences(context).getBoolean(VIBRATION_ENABLED, true);
    }

    static void setVibrationEnabled(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(VIBRATION_ENABLED, enabled).apply();
        broadcastVibrationSetting(context, enabled);
    }

    static boolean frostedGlassEnabled(Context context) {
        return preferences(context).getBoolean(FROSTED_GLASS_ENABLED, false);
    }

    static void setFrostedGlassEnabled(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(FROSTED_GLASS_ENABLED, enabled).apply();
        broadcastWallpaperAppearanceChanged(context);
    }

    static boolean wallpaperBlurEnabled(Context context) {
        return preferences(context).getBoolean(WALLPAPER_BLUR_ENABLED, true);
    }

    static void setWallpaperBlurEnabled(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(WALLPAPER_BLUR_ENABLED, enabled).apply();
        broadcastWallpaperAppearanceChanged(context);
    }

    static String launcherWallpaperUri(Context context) {
        return preferences(context).getString(LAUNCHER_WALLPAPER_URI, null);
    }

    static void setLauncherWallpaperUri(Context context, String uri) {
        SharedPreferences.Editor editor = preferences(context).edit();
        if (uri == null || uri.isEmpty()) {
            editor.remove(LAUNCHER_WALLPAPER_URI);
        } else {
            editor.putString(LAUNCHER_WALLPAPER_URI, uri);
        }
        editor.apply();
        broadcastWallpaperAppearanceChanged(context);
    }

    private static void broadcastWallpaperAppearanceChanged(Context context) {
        Intent update = new Intent(ACTION_WALLPAPER_APPEARANCE_CHANGED)
                .setPackage(context.getPackageName());
        context.sendBroadcast(update);
    }

    private static void broadcastVibrationSetting(Context context, boolean enabled) {
        Intent update = new Intent(ACTION_VIBRATION_SETTING_CHANGED)
                .setPackage(context.getPackageName())
                .putExtra(EXTRA_VIBRATION_ENABLED, enabled);
        context.sendBroadcast(update);
    }

    static boolean backgroundNotificationPrompted(Context context) {
        return preferences(context).getBoolean(BACKGROUND_NOTIFICATION_PROMPTED, false);
    }

    static void markBackgroundNotificationPrompted(Context context) {
        preferences(context).edit().putBoolean(BACKGROUND_NOTIFICATION_PROMPTED, true).commit();
    }

    static String automaticLanguage(Context context) {
        String selected = preferences(context).getString(LANGUAGE, "system");
        if ("vi".equals(selected)) return "Tiếng Việt";
        if ("en".equals(selected)) return "English";
        android.content.res.Configuration configuration =
                context.getResources().getConfiguration();
        Locale locale = Build.VERSION.SDK_INT >= 24
                ? configuration.getLocales().get(0) : configuration.locale;
        if (locale == null) locale = Locale.getDefault();
        return "vi".equalsIgnoreCase(locale.getLanguage()) ? "Tiếng Việt" : "English";
    }

    static int languageChoice(Context context) {
        String selected = preferences(context).getString(LANGUAGE, "system");
        if ("vi".equals(selected)) return 1;
        if ("en".equals(selected)) return 2;
        return 0;
    }

    static void setLanguageChoice(Context context, int choice) {
        String selected = choice == 1 ? "vi" : choice == 2 ? "en" : "system";
        preferences(context).edit().putString(LANGUAGE, selected).apply();
    }

    static String midiSoundFontPath(Context context) {
        return preferences(context).getString(MIDI_SOUNDFONT_PATH, null);
    }

    static void setMidiSoundFontPath(Context context, String path) {
        SharedPreferences.Editor editor = preferences(context).edit();
        if (path == null || path.isEmpty()) editor.remove(MIDI_SOUNDFONT_PATH);
        else editor.putString(MIDI_SOUNDFONT_PATH, path);
        editor.apply();
    }
}
