package org.recompile.freej2me.lite;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.SystemClock;
import android.util.Log;
import java.io.File;
import java.io.IOException;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import org.recompile.freej2me.protocol.JarManifestReader;

final class GameLibrary {
    private static final String TAG = "J2MEX-Library";

    static final class Game {
        final File jar;
        final String title;
        final String sourceName;
        final String metadataTitle;
        final Bitmap icon;
        final String previousJarPath;
        final String vendor;
        final String version;
        final boolean cacheable;

        Game(File jar, String title, String sourceName, Bitmap icon) {
            this(jar, title, sourceName, icon, null, null, null);
        }

        Game(File jar, String title, String sourceName, Bitmap icon, String previousJarPath) {
            this(jar, title, sourceName, icon, previousJarPath, null, null);
        }

        Game(File jar, String title, String sourceName, Bitmap icon, String previousJarPath,
                String vendor, String version) {
            this(jar, title, sourceName, icon, previousJarPath, vendor, version, true);
        }

        Game(File jar, String title, String sourceName, Bitmap icon, String previousJarPath,
                String vendor, String version, boolean cacheable) {
            this(jar, title, sourceName, icon, previousJarPath, vendor, version,
                    cacheable, title);
        }

        Game(File jar, String title, String sourceName, Bitmap icon, String previousJarPath,
                String vendor, String version, boolean cacheable, String metadataTitle) {
            this.jar = jar;
            this.title = title;
            this.sourceName = sourceName;
            this.metadataTitle = metadataTitle == null ? title : metadataTitle;
            this.icon = icon;
            this.previousJarPath = previousJarPath;
            this.vendor = vendor == null ? "" : vendor.trim();
            this.version = version == null ? "" : version.trim();
            this.cacheable = cacheable;
        }
    }

    static final class MidletDescriptor {
        final String name;
        final String icon;
        final String className;

        MidletDescriptor(String name, String icon, String className) {
            this.name = name;
            this.icon = icon;
            this.className = className;
        }
    }

    static final class GameInfo {
        final String title;
        final String vendor;
        final String version;
        final String description;
        final String infoUrl;
        final String author;
        final String copyright;
        final String profile;
        final String configuration;
        final String jarUrl;
        final String jarSize;
        final String permissions;
        final String optionalPermissions;
        final List<String> midletNames;
        final String sourceName;
        final long fileSize;

        GameInfo(String title, String vendor, String version, String description,
                String infoUrl, String author, String copyright, String profile,
                String configuration, String jarUrl, String jarSize, String permissions,
                String optionalPermissions, List<String> midletNames, String sourceName,
                long fileSize) {
            this.title = title;
            this.vendor = vendor;
            this.version = version;
            this.description = description;
            this.infoUrl = infoUrl;
            this.author = author;
            this.copyright = copyright;
            this.profile = profile;
            this.configuration = configuration;
            this.jarUrl = jarUrl;
            this.jarSize = jarSize;
            this.permissions = permissions;
            this.optionalPermissions = optionalPermissions;
            this.midletNames = midletNames;
            this.sourceName = sourceName;
            this.fileSize = fileSize;
        }
    }

    private GameLibrary() { }

    static List<Game> scan(Activity activity) throws IOException {
        long scanStarted = SystemClock.elapsedRealtime();
        ArrayList<Game> games = new ArrayList<>();
        GameLibraryDiskCache cache = GameLibraryDiskCache.open(activity);
        int cacheHits = 0;
        int cacheMisses = 0;
        File root = GameStorage.gamesDirectory(activity);
        File[] directories = root.listFiles();
        if (directories == null)
            throw new IOException("Không thể đọc thư mục thư viện game.");

        for (File directory : directories) {
            File jar = new File(directory, "game.jar");
            if (!jar.isFile()) continue;
            File nameFile = new File(directory, "display-name.txt");
            String sourceName = readName(nameFile);
            if (sourceName.isEmpty()) sourceName = "MIDlet.jar";
            Game game = cache.read(jar, sourceName);
            if (game != null) {
                cacheHits++;
            } else {
                cacheMisses++;
                try {
                    game = readGame(jar, sourceName);
                } catch (IOException error) {
                    Log.w(TAG, "Could not read game metadata: " + jar.getName(), error);
                    game = new Game(jar, withoutExtension(sourceName), sourceName,
                            null, null, null, null, false);
                }
            }

            String customTitle = loadCustomTitle(directory);
            if (!customTitle.isEmpty()) game = withDisplayTitle(game, customTitle);
            File renamedDirectory = migrateHashOnlyDirectory(root, directory, game.title);
            if (renamedDirectory != directory) {
                String previousJarPath = jar.getAbsolutePath();
                jar = new File(renamedDirectory, "game.jar");
                game = new Game(jar, game.title, game.sourceName, game.icon, previousJarPath,
                        game.vendor, game.version, game.cacheable, game.metadataTitle);
            }
            games.add(game);
        }
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Scanned " + games.size() + " games in "
                    + (SystemClock.elapsedRealtime() - scanStarted)
                    + "ms; cache hits=" + cacheHits + ", misses=" + cacheMisses);
        }
        return games;
    }

    static void persistDiskCache(Context context, List<Game> games) throws IOException {
        GameLibraryDiskCache.persist(context, games);
    }

    static String directoryName(String title, String hash) {
        StringBuilder readable = new StringBuilder();
        boolean separator = false;
        String value = title == null ? "" : title.trim();
        for (int offset = 0; offset < value.length();) {
            int codePoint = value.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if (Character.isLetterOrDigit(codePoint)) {
                readable.appendCodePoint(codePoint);
                separator = false;
            } else if (!separator) {
                readable.append('_');
                separator = true;
            }
        }
        String slug = readable.toString().replaceAll("^_+|_+$", "");
        if (slug.isEmpty()) slug = "Game";
        int maxCharacters = 48;
        int count = slug.codePointCount(0, slug.length());
        if (count > maxCharacters) {
            slug = slug.substring(0, slug.offsetByCodePoints(0, maxCharacters));
        }
        return slug + "--" + hash;
    }

    private static File migrateHashOnlyDirectory(File root, File directory, String title) {
        String hash = directory.getName();
        if (!isSha256(hash)) return directory;
        File target = new File(root, directoryName(title, hash));
        if (target.exists()) {
            Log.w(TAG, "Keeping legacy game folder because its readable folder already exists: "
                    + directory.getName());
            return directory;
        }
        if (!directory.renameTo(target)) {
            Log.w(TAG, "Could not rename legacy game folder: " + directory.getName());
            return directory;
        }
        return target;
    }

    private static boolean isSha256(String value) {
        if (value == null || value.length() != 64) return false;
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (!(character >= '0' && character <= '9')
                    && !(character >= 'a' && character <= 'f')) return false;
        }
        return true;
    }

    static Game readGame(File jarFile, String sourceName) throws IOException {
        String fallback = withoutExtension(sourceName);
        try (JarFile jar = new JarFile(jarFile)) {
            Manifest manifest = JarManifestReader.read(jar);
            Attributes attributes = manifest == null ? null : manifest.getMainAttributes();
            String descriptor = attributes == null ? null : attributes.getValue("MIDlet-1");
            String title = firstNonEmpty(
                    attributes == null ? null : attributes.getValue("MIDlet-Name"),
                    descriptorTitle(descriptor),
                    fallback);
            String iconPath = attributes == null ? null : attributes.getValue("MIDlet-Icon");
            if (iconPath == null || iconPath.trim().isEmpty()) iconPath = descriptorIcon(descriptor);
            Bitmap icon = readIcon(jar, iconPath);
            return new Game(jarFile, title, sourceName, icon, null,
                    value(attributes, "MIDlet-Vendor"), value(attributes, "MIDlet-Version"));
        }
    }

    static GameInfo readInfo(File jarFile, String sourceName) throws IOException {
        try (JarFile jar = new JarFile(jarFile)) {
            Manifest manifest = JarManifestReader.read(jar);
            Attributes attributes = manifest == null ? null : manifest.getMainAttributes();
            String descriptor = attributes == null ? null : attributes.getValue("MIDlet-1");
            String title = firstNonEmpty(
                    attributes == null ? null : attributes.getValue("MIDlet-Name"),
                    descriptorTitle(descriptor),
                    withoutExtension(sourceName));
            ArrayList<String> midletNames = new ArrayList<>();
            if (attributes != null) {
                for (int index = 1; index <= 255; index++) {
                    String name = descriptorTitle(attributes.getValue("MIDlet-" + index));
                    if (name != null && !name.trim().isEmpty()) midletNames.add(name.trim());
                }
            }
            return new GameInfo(
                    title,
                    value(attributes, "MIDlet-Vendor"),
                    value(attributes, "MIDlet-Version"),
                    value(attributes, "MIDlet-Description"),
                    value(attributes, "MIDlet-Info-URL"),
                    firstOptional(value(attributes, "MIDlet-Author"),
                            value(attributes, "Implementation-Author")),
                    value(attributes, "MIDlet-Copyright"),
                    value(attributes, "MicroEdition-Profile"),
                    value(attributes, "MicroEdition-Configuration"),
                    value(attributes, "MIDlet-Jar-URL"),
                    value(attributes, "MIDlet-Jar-Size"),
                    value(attributes, "MIDlet-Permissions"),
                    value(attributes, "MIDlet-Permissions-Opt"),
                    midletNames,
                    sourceName,
                    jarFile.length());
        }
    }

    static List<MidletDescriptor> readMidlets(File jarFile) throws IOException {
        ArrayList<MidletDescriptor> midlets = new ArrayList<>();
        try (JarFile jar = new JarFile(jarFile)) {
            Manifest manifest = JarManifestReader.read(jar);
            Attributes attributes = manifest == null ? null : manifest.getMainAttributes();
            if (attributes == null) throw new IOException("Không đọc được manifest MIDlet.");
            for (int index = 1; index <= 255; index++) {
                String descriptor = attributes.getValue("MIDlet-" + index);
                if (descriptor == null || descriptor.trim().isEmpty()) continue;
                String[] parts = descriptor.split(",", -1);
                if (parts.length != 3) continue;
                String name = parts[0].trim();
                String icon = parts[1].trim();
                String className = parts[2].trim();
                if (name.isEmpty() || className.isEmpty()) continue;
                String classPath = className.replace('.', '/') + ".class";
                if (jar.getJarEntry(classPath) == null) continue;
                midlets.add(new MidletDescriptor(name, icon, className));
            }
        }
        if (midlets.isEmpty()) throw new IOException("Không tìm thấy MIDlet hợp lệ trong JAR.");
        return midlets;
    }

    static void saveDisplayName(File gameDirectory, String displayName) throws IOException {
        HostFiles.writeFile(new File(gameDirectory, "display-name.txt"),
                displayName.getBytes(StandardCharsets.UTF_8));
    }

    static void saveCustomTitle(File gameDirectory, String title) throws IOException {
        if (gameDirectory == null || title == null || title.trim().isEmpty())
            throw new IOException("Nhập tên game");
        GameStorage.writeAtomic(new File(gameDirectory, "custom-title.txt"),
                title.trim().getBytes(StandardCharsets.UTF_8));
    }

    static void restoreDefaultTitle(File gameDirectory) throws IOException {
        if (gameDirectory == null || !gameDirectory.isDirectory())
            throw new IOException("Không tìm thấy thư mục game.");
        new android.util.AtomicFile(new File(gameDirectory, "custom-title.txt")).delete();
    }

    static Game withDisplayTitle(Game game, String title) {
        return new Game(game.jar, title, game.sourceName, game.icon, game.previousJarPath,
                game.vendor, game.version, game.cacheable, game.metadataTitle);
    }

    static String loadCustomTitle(File gameDirectory) {
        return readName(new File(gameDirectory, "custom-title.txt"));
    }

    private static Bitmap readIcon(JarFile jar, String path) throws IOException {
        if (path == null || path.trim().isEmpty()) return null;
        String normalized = path.trim();
        while (normalized.startsWith("/")) normalized = normalized.substring(1);
        JarEntry entry = jar.getJarEntry(normalized);
        if (entry == null) return null;
        try (InputStream input = jar.getInputStream(entry)) {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(input, null, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

            int sampleSize = 1;
            while (Math.max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > 512) {
                sampleSize *= 2;
            }
            try (InputStream decoded = jar.getInputStream(entry)) {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inSampleSize = sampleSize;
                options.inScaled = false;
                return BitmapFactory.decodeStream(decoded, null, options);
            }
        }
    }

    private static String descriptorTitle(String descriptor) {
        if (descriptor == null) return null;
        String[] parts = descriptor.split(",", -1);
        return parts.length > 0 ? parts[0].trim() : null;
    }

    private static String descriptorIcon(String descriptor) {
        if (descriptor == null) return null;
        String[] parts = descriptor.split(",", -1);
        return parts.length > 1 ? parts[1].trim() : null;
    }

    private static String readName(File file) {
        if (!file.isFile()) return "";
        try (FileInputStream input = new FileInputStream(file)) {
            byte[] bytes = new byte[(int) Math.min(file.length(), 4096)];
            int count = input.read(bytes);
            return count <= 0 ? "" : new String(bytes, 0, count, StandardCharsets.UTF_8).trim();
        } catch (IOException error) {
            Log.w(TAG, "Could not read saved display name", error);
            return "";
        }
    }

    private static String firstNonEmpty(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) return value.trim();
        }
        return "MIDlet";
    }

    private static String value(Attributes attributes, String key) {
        return attributes == null ? null : attributes.getValue(key);
    }

    private static String firstOptional(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) return value.trim();
        }
        return null;
    }

    private static String withoutExtension(String value) {
        if (value == null || value.trim().isEmpty()) return "MIDlet";
        String name = new File(value.trim()).getName();
        if (name.toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) {
            name = name.substring(0, name.length() - 4);
        }
        return name.isEmpty() ? "MIDlet" : name;
    }
}
