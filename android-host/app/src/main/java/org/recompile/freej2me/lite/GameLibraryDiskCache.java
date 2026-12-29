package org.recompile.freej2me.lite;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.AtomicFile;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Private cache for game metadata and icon thumbnails read from JAR files. */
final class GameLibraryDiskCache {
    private static final String TAG = "J2MEX-LibraryCache";
    private static final int VERSION = 1;

    private final File indexFile;
    private final File iconDirectory;
    private final Map<String, Entry> entries = new HashMap<>();

    private GameLibraryDiskCache(Context context, boolean readIndex) {
        indexFile = new File(context.getFilesDir(), "game-library-cache.json");
        iconDirectory = new File(context.getCacheDir(), "game-library-icons");
        if (readIndex) loadIndex();
    }

    static GameLibraryDiskCache open(Context context) {
        return new GameLibraryDiskCache(context.getApplicationContext(), true);
    }

    static void persist(Context context, List<GameLibrary.Game> games) throws IOException {
        new GameLibraryDiskCache(context.getApplicationContext(), false).save(games);
    }

    GameLibrary.Game read(File jar, String sourceName) {
        long modified = jar.lastModified();
        long length = jar.length();
        String key = identity(jar.getAbsolutePath(), modified, length, sourceName);
        Entry entry = entries.get(key);
        if (entry == null) return null;

        Bitmap icon = null;
        if (!entry.iconFile.isEmpty()) {
            File cachedIcon = new File(iconDirectory, entry.iconFile);
            if (!cachedIcon.isFile()) return null;
            icon = BitmapFactory.decodeFile(cachedIcon.getAbsolutePath());
            if (icon == null) {
                cachedIcon.delete();
                return null;
            }
        }
        return new GameLibrary.Game(jar, entry.title, sourceName, icon,
                null, entry.vendor, entry.version);
    }

    private void save(List<GameLibrary.Game> games) throws IOException {
        if (!iconDirectory.isDirectory() && !iconDirectory.mkdirs()) {
            throw new IOException("Không thể tạo bộ nhớ đệm biểu tượng game.");
        }

        JSONArray records = new JSONArray();
        Set<String> retainedIcons = new HashSet<>();
        for (GameLibrary.Game game : games) {
            if (!game.cacheable || !game.jar.isFile()) continue;
            long modified = game.jar.lastModified();
            long length = game.jar.length();
            String path = game.jar.getAbsolutePath();
            String key = identity(path, modified, length, game.sourceName);
            String iconFile = "";
            if (game.icon != null) {
                iconFile = digest(key) + ".png";
                writeIconIfMissing(game.icon, new File(iconDirectory, iconFile));
                retainedIcons.add(iconFile);
            }
            JSONObject record = new JSONObject();
            try {
                record.put("path", path);
                record.put("modified", modified);
                record.put("length", length);
                record.put("source", game.sourceName);
                record.put("title", game.metadataTitle);
                record.put("vendor", game.vendor);
                record.put("version", game.version);
                record.put("icon", iconFile);
                records.put(record);
            } catch (org.json.JSONException error) {
                throw new IOException("Không thể lưu bộ nhớ đệm thư viện game.", error);
            }
        }

        JSONObject root = new JSONObject();
        try {
            root.put("version", VERSION);
            root.put("games", records);
        } catch (org.json.JSONException error) {
            throw new IOException("Không thể lưu bộ nhớ đệm thư viện game.", error);
        }

        AtomicFile atomicFile = new AtomicFile(indexFile);
        FileOutputStream output = null;
        try {
            output = atomicFile.startWrite();
            output.write(root.toString().getBytes(StandardCharsets.UTF_8));
            atomicFile.finishWrite(output);
            output = null;
        } catch (IOException error) {
            if (output != null) atomicFile.failWrite(output);
            throw error;
        }
        pruneIcons(retainedIcons);
    }

    private void loadIndex() {
        if (!indexFile.isFile()) return;
        try (InputStream input = new AtomicFile(indexFile).openRead();
                ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = input.read(buffer)) >= 0) {
                if (count > 0) output.write(buffer, 0, count);
            }
            JSONObject root = new JSONObject(
                    new String(output.toByteArray(), StandardCharsets.UTF_8));
            if (root.optInt("version", 0) != VERSION) return;
            JSONArray games = root.optJSONArray("games");
            if (games == null) return;
            for (int i = 0; i < games.length(); i++) {
                JSONObject record = games.optJSONObject(i);
                if (record == null) continue;
                String path = record.optString("path", "");
                String source = record.optString("source", "");
                String title = record.optString("title", "");
                if (path.isEmpty() || source.isEmpty() || title.isEmpty()) continue;
                long modified = record.optLong("modified", -1);
                long length = record.optLong("length", -1);
                String key = identity(path, modified, length, source);
                entries.put(key, new Entry(title,
                        record.optString("vendor", ""),
                        record.optString("version", ""),
                        record.optString("icon", "")));
            }
        } catch (Exception error) {
            entries.clear();
            Log.w(TAG, "Ignoring an unreadable game-library cache.", error);
        }
    }

    private void writeIconIfMissing(Bitmap icon, File target) throws IOException {
        if (target.isFile()) return;
        File temporary = File.createTempFile("icon-", ".tmp", iconDirectory);
        boolean written = false;
        try (FileOutputStream output = new FileOutputStream(temporary)) {
            written = icon.compress(Bitmap.CompressFormat.PNG, 100, output);
            output.flush();
        } finally {
            if (!written) temporary.delete();
        }
        if (!written) throw new IOException("Không thể lưu biểu tượng game.");
        if (!temporary.renameTo(target)) {
            temporary.delete();
            if (!target.isFile())
                throw new IOException("Không thể hoàn tất bộ nhớ đệm biểu tượng game.");
        }
    }

    private void pruneIcons(Set<String> retainedIcons) {
        File[] files = iconDirectory.listFiles();
        if (files == null) return;
        for (File file : files) {
            if (file.isFile() && file.getName().endsWith(".png")
                    && !retainedIcons.contains(file.getName())) {
                file.delete();
            }
        }
    }

    private static String identity(String path, long modified, long length,
            String sourceName) {
        return path + '\n' + modified + '\n' + length + '\n' + sourceName;
    }

    private static String digest(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(bytes.length * 2);
            for (byte item : bytes) {
                result.append(Character.forDigit((item >>> 4) & 0xF, 16));
                result.append(Character.forDigit(item & 0xF, 16));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 is unavailable.", error);
        }
    }

    private static final class Entry {
        final String title;
        final String vendor;
        final String version;
        final String iconFile;

        Entry(String title, String vendor, String version, String iconFile) {
            this.title = title;
            this.vendor = vendor;
            this.version = version;
            this.iconFile = iconFile;
        }
    }
}
