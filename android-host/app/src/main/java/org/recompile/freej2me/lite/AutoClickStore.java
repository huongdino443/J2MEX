package org.recompile.freej2me.lite;

import android.util.AtomicFile;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Per-game auto click actions, kept beside the game's settings. */
final class AutoClickStore {
    static final int MAX_ACTIONS = 20;

    static final class Data {
        final List<AutoClickEngine.Action> actions = new ArrayList<>();
        float buttonX = 1f;
        float buttonY = 0.35f;
    }

    private AutoClickStore() { }

    private static File file(File jar) {
        return new File(jar.getParentFile(), "autoclick.json");
    }

    static Data load(File jar) {
        Data data = new Data();
        if (jar == null || jar.getParentFile() == null) return data;
        File file = file(jar);
        if (!GameStorage.hasAtomicFile(file)) return data;
        try {
            JSONObject source = new JSONObject(new String(
                    new AtomicFile(file).readFully(), StandardCharsets.UTF_8));
            data.buttonX = (float) source.optDouble("buttonX", data.buttonX);
            data.buttonY = (float) source.optDouble("buttonY", data.buttonY);
            JSONArray actions = source.optJSONArray("actions");
            for (int index = 0; actions != null && index < actions.length()
                    && data.actions.size() < MAX_ACTIONS; index++) {
                JSONObject item = actions.getJSONObject(index);
                AutoClickEngine.Action action = new AutoClickEngine.Action();
                action.point = item.optBoolean("point");
                action.keyCode = item.optInt("key");
                action.x = (float) item.optDouble("x", 0);
                action.y = (float) item.optDouble("y", 0);
                action.delayMs = item.optLong("delay", 0);
                action.intervalMs = item.optLong("interval", 500);
                action.holdMs = item.optLong("hold", 80);
                data.actions.add(action.sanitize());
            }
        } catch (IOException | JSONException error) {
            Log.e("J2MEXAutoClick", "Could not read auto click actions", error);
        }
        return data;
    }

    static boolean save(File jar, Data data) {
        if (jar == null || jar.getParentFile() == null) return false;
        try {
            JSONArray actions = new JSONArray();
            for (AutoClickEngine.Action action : data.actions) {
                actions.put(new JSONObject()
                        .put("point", action.point)
                        .put("key", action.keyCode)
                        .put("x", action.x)
                        .put("y", action.y)
                        .put("delay", action.delayMs)
                        .put("interval", action.intervalMs)
                        .put("hold", action.holdMs));
            }
            JSONObject result = new JSONObject()
                    .put("buttonX", data.buttonX)
                    .put("buttonY", data.buttonY)
                    .put("actions", actions);
            GameStorage.writeAtomic(file(jar),
                    result.toString().getBytes(StandardCharsets.UTF_8));
            return true;
        } catch (IOException | JSONException | RuntimeException error) {
            Log.e("J2MEXAutoClick", "Could not save auto click actions", error);
            return false;
        }
    }
}
