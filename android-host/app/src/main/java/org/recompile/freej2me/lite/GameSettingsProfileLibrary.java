package org.recompile.freej2me.lite;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Stores named, reusable snapshots of per-game settings. */
final class GameSettingsProfileLibrary {
    private static final String PREFERENCES = "j2mex_game_settings_profiles";
    private static final String ITEMS = "items";

    private GameSettingsProfileLibrary() { }

    static List<Profile> all(Context context) throws IOException {
        JSONArray items = readItems(context);
        List<Profile> result = new ArrayList<>();
        for (int index = 0; index < items.length(); index++) {
            JSONObject item = items.optJSONObject(index);
            if (item == null) continue;
            String id = item.optString("id", "").trim();
            String name = item.optString("name", "").trim();
            JSONObject values = item.optJSONObject("settings");
            if (id.isEmpty() || name.isEmpty() || values == null) {
                throw new IOException("Hồ sơ cấu hình bị lỗi.");
            }
            result.add(new Profile(id, name, readSettings(values)));
        }
        return result;
    }

    static Profile saveNew(Context context, String name, GameSettings settings)
            throws IOException {
        String cleanName = name == null ? "" : name.trim();
        if (cleanName.isEmpty()) throw new IllegalArgumentException("Hãy nhập tên hồ sơ.");

        JSONArray items = readItems(context);
        ensureUniqueName(items, cleanName, null);

        Profile profile = new Profile("profile:" + UUID.randomUUID(), cleanName, copy(settings));
        JSONObject item = new JSONObject();
        try {
            item.put("id", profile.id);
            item.put("name", profile.name);
            item.put("settings", writeSettings(profile.settings));
            items.put(item);
        } catch (JSONException error) {
            throw new IOException("Không thể tạo hồ sơ cấu hình.", error);
        }
        writeItems(context, items);
        return profile;
    }

    static void rename(Context context, String id, String name) throws IOException {
        String cleanName = name == null ? "" : name.trim();
        if (cleanName.isEmpty()) throw new IllegalArgumentException("Hãy nhập tên hồ sơ.");

        JSONArray items = readItems(context);
        ensureUniqueName(items, cleanName, id);
        boolean updated = false;
        for (int index = 0; index < items.length(); index++) {
            JSONObject item = items.optJSONObject(index);
            if (item == null || id == null || !id.equals(item.optString("id"))) continue;
            try {
                item.put("name", cleanName);
            } catch (JSONException error) {
                throw new IOException("Không thể đổi tên hồ sơ.", error);
            }
            updated = true;
            break;
        }
        if (!updated) throw new IOException("Không tìm thấy hồ sơ cần đổi tên.");
        writeItems(context, items);
    }

    static void delete(Context context, String id) throws IOException {
        JSONArray previous = readItems(context);
        JSONArray updated = new JSONArray();
        boolean removed = false;
        for (int index = 0; index < previous.length(); index++) {
            JSONObject item = previous.optJSONObject(index);
            if (item == null) continue;
            if (id != null && id.equals(item.optString("id"))) removed = true;
            else updated.put(item);
        }
        if (!removed) throw new IOException("Không tìm thấy hồ sơ cần xóa.");
        writeItems(context, updated);
    }

    static GameSettings copy(GameSettings source) {
        GameSettings copy = new GameSettings();
        copy.canvasWidth = source.canvasWidth;
        copy.canvasHeight = source.canvasHeight;
        copy.canvasPosition = source.canvasPosition;
        copy.orientationMode = source.orientationMode;
        copy.canvasScale = source.canvasScale;
        copy.renderResolutionMode = source.renderResolutionMode;
        copy.bitmapUpscalingMode = source.bitmapUpscalingMode;
        copy.reserveGamepadArea = source.reserveGamepadArea;
        copy.canvasStretchToFill = source.canvasStretchToFill;
        copy.canvasOutlineEnabled = source.canvasOutlineEnabled;
        copy.touchEnabled = source.touchEnabled;
        copy.gamepadEnabled = source.gamepadEnabled;
        copy.bitmapFontEnabled = source.bitmapFontEnabled;
        copy.filterMode = source.filterMode;
        copy.gamepadLayoutId = source.gamepadLayoutId;
        copy.physicalKeyMappings = source.physicalKeyMappings;
        return copy;
    }

    private static JSONArray readItems(Context context) throws IOException {
        SharedPreferences preferences = context.getSharedPreferences(
                PREFERENCES, Context.MODE_PRIVATE);
        String json = preferences.getString(ITEMS, "[]");
        try {
            return new JSONArray(json == null ? "[]" : json);
        } catch (JSONException error) {
            throw new IOException("Không thể đọc danh sách hồ sơ cấu hình.", error);
        }
    }

    private static void ensureUniqueName(JSONArray items, String name, String ignoredId) {
        for (int index = 0; index < items.length(); index++) {
            JSONObject item = items.optJSONObject(index);
            if (item == null) continue;
            if (ignoredId != null && ignoredId.equals(item.optString("id"))) continue;
            if (name.equalsIgnoreCase(item.optString("name", "").trim())) {
                throw new IllegalArgumentException("Tên hồ sơ đã được sử dụng.");
            }
        }
    }

    private static void writeItems(Context context, JSONArray items) throws IOException {
        boolean saved = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .edit().putString(ITEMS, items.toString()).commit();
        if (!saved) throw new IOException("Không thể lưu danh sách hồ sơ cấu hình.");
    }

    private static JSONObject writeSettings(GameSettings settings) throws JSONException {
        JSONObject values = new JSONObject();
        values.put("canvas_width", settings.canvasWidth);
        values.put("canvas_height", settings.canvasHeight);
        values.put("canvas_position", settings.canvasPosition);
        values.put("orientation_mode", settings.orientationMode);
        values.put("canvas_scale", settings.canvasScale);
        values.put("render_resolution_mode", settings.renderResolutionMode);
        values.put("bitmap_upscaling_mode", settings.bitmapUpscalingMode);
        values.put("reserve_gamepad_area", settings.reserveGamepadArea);
        values.put("canvas_stretch_to_fill", settings.canvasStretchToFill);
        values.put("canvas_outline_enabled", settings.canvasOutlineEnabled);
        values.put("touch_enabled", settings.touchEnabled);
        values.put("gamepad_enabled", settings.gamepadEnabled);
        values.put("bitmap_font_enabled", settings.bitmapFontEnabled);
        values.put("filter_mode", settings.filterMode);
        values.put("gamepad_layout_id", settings.gamepadLayoutId);
        values.put("physical_key_mappings", settings.physicalKeyMappings);
        return values;
    }

    private static GameSettings readSettings(JSONObject values) {
        GameSettings settings = new GameSettings();
        settings.canvasWidth = clamp(values.optInt("canvas_width", settings.canvasWidth),
                GameSettings.MIN_CANVAS_SIZE, GameSettings.MAX_CANVAS_SIZE);
        settings.canvasHeight = clamp(values.optInt("canvas_height", settings.canvasHeight),
                GameSettings.MIN_CANVAS_SIZE, GameSettings.MAX_CANVAS_SIZE);
        settings.canvasPosition = clamp(values.optInt("canvas_position",
                settings.canvasPosition), 0, 2);
        settings.orientationMode = clamp(values.optInt("orientation_mode",
                settings.orientationMode), GameSettings.ORIENTATION_SYSTEM,
                GameSettings.ORIENTATION_LANDSCAPE);
        settings.canvasScale = clamp(values.optInt("canvas_scale", settings.canvasScale),
                50, 100);
        settings.renderResolutionMode = clamp(values.optInt("render_resolution_mode",
                settings.renderResolutionMode), GameSettings.RENDER_RESOLUTION_AUTO,
                GameSettings.RENDER_RESOLUTION_4X);
        settings.bitmapUpscalingMode = clamp(values.optInt("bitmap_upscaling_mode",
                settings.bitmapUpscalingMode), GameSettings.BITMAP_UPSCALING_NEAREST,
                GameSettings.BITMAP_UPSCALING_XBR_LV3);
        settings.reserveGamepadArea = values.optBoolean("reserve_gamepad_area",
                settings.reserveGamepadArea);
        settings.canvasStretchToFill = values.optBoolean("canvas_stretch_to_fill",
                settings.canvasStretchToFill);
        settings.canvasOutlineEnabled = values.optBoolean("canvas_outline_enabled",
                settings.canvasOutlineEnabled);
        settings.touchEnabled = values.optBoolean("touch_enabled", settings.touchEnabled);
        settings.gamepadEnabled = values.optBoolean("gamepad_enabled",
                settings.gamepadEnabled);
        settings.bitmapFontEnabled = values.optBoolean("bitmap_font_enabled",
                settings.bitmapFontEnabled);
        settings.filterMode = clamp(values.optInt("filter_mode", settings.filterMode),
                GameSettings.FILTER_NONE, GameSettings.FILTER_LCD);
        settings.gamepadLayoutId = values.optString(
                "gamepad_layout_id", settings.gamepadLayoutId);
        settings.physicalKeyMappings = values.optString(
                "physical_key_mappings", settings.physicalKeyMappings);
        return settings;
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    static final class Profile {
        final String id;
        final String name;
        final GameSettings settings;

        Profile(String id, String name, GameSettings settings) {
            this.id = id;
            this.name = name;
            this.settings = settings;
        }
    }
}
