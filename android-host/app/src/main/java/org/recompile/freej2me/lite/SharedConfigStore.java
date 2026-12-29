package org.recompile.freej2me.lite;

import android.content.Context;
import android.os.Environment;
import android.util.AtomicFile;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * User-created configuration kept in /J2MEX/config so it survives reinstalling J2MEX.
 * The location is fixed (like sound banks) and does not follow the game storage folder.
 */
final class SharedConfigStore {
    private static final String TAG = "J2MEXConfig";

    private SharedConfigStore() { }

    /** Returns null when nothing was stored; legacy app-private values are moved over once. */
    static String read(Context context, String fileName, String legacyPreferences,
            String legacyKey) throws IOException {
        File file = file(fileName);
        if (GameStorage.hasAtomicFile(file)) {
            try (InputStream input = new AtomicFile(file).openRead();
                 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) >= 0) output.write(buffer, 0, count);
                return new String(output.toByteArray(), StandardCharsets.UTF_8);
            }
        }
        if (legacyPreferences == null) return null;
        String legacy = context.getSharedPreferences(legacyPreferences, Context.MODE_PRIVATE)
                .getString(legacyKey, null);
        if (legacy != null) {
            try {
                write(fileName, legacy);
            } catch (IOException error) {
                Log.w(TAG, "Could not move " + fileName + " to shared storage yet", error);
            }
        }
        return legacy;
    }

    static void write(String fileName, String value) throws IOException {
        GameStorage.writeAtomic(file(fileName), value.getBytes(StandardCharsets.UTF_8));
    }

    private static File file(String fileName) {
        return new File(new File(new File(Environment.getExternalStorageDirectory(),
                "J2MEX"), "config"), fileName);
    }
}
