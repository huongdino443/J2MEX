package org.recompile.freej2me.protocol;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/** Resolves JSR-75 shared-storage file locators for the Android audio host. */
public final class AudioFileLocator {
    private static final String SHARED_STORAGE_PREFIX = "file:///Storage/";
    private static final String PRIVATE_STORAGE_PREFIX = "file:///freej2me/";

    private AudioFileLocator() { }

    public static File resolveSharedStorageFile(String locator, File sharedStorageRoot)
            throws IOException {
        if (locator == null || sharedStorageRoot == null
                || !locator.regionMatches(true, 0, SHARED_STORAGE_PREFIX, 0,
                        SHARED_STORAGE_PREFIX.length())) {
            throw new IOException("Only file:///Storage audio locators are supported");
        }

        String relativePath = decodePath(locator.substring(SHARED_STORAGE_PREFIX.length()));
        if (relativePath.isEmpty() || relativePath.charAt(0) == '/'
                || relativePath.indexOf('\\') >= 0 || relativePath.indexOf('\0') >= 0) {
            throw new IOException("Invalid shared-storage audio path");
        }

        File root = sharedStorageRoot.getCanonicalFile();
        if (!root.isDirectory() || !root.canRead())
            throw new IOException("Android shared storage is not accessible");

        File file = new File(root, relativePath.replace('/', File.separatorChar))
                .getCanonicalFile();
        String rootPath = root.getPath();
        if (!file.getPath().startsWith(rootPath + File.separator))
            throw new IOException("Audio file escapes Android shared storage");
        if (!file.isFile() || !file.canRead())
            throw new IOException("Shared-storage audio file is unavailable");
        return file;
    }

    public static File resolvePrivateStorageFile(String locator, File privateStorageRoot)
            throws IOException {
        if (locator == null || privateStorageRoot == null
                || !locator.regionMatches(true, 0, PRIVATE_STORAGE_PREFIX, 0,
                        PRIVATE_STORAGE_PREFIX.length())) {
            throw new IOException("Only file:///freej2me audio locators are supported");
        }

        String relativePath = decodePath(locator.substring(PRIVATE_STORAGE_PREFIX.length()));
        if (relativePath.isEmpty() || relativePath.charAt(0) == '/'
                || relativePath.indexOf('\\') >= 0 || relativePath.indexOf('\0') >= 0) {
            throw new IOException("Invalid private-storage audio path");
        }

        File root = privateStorageRoot.getCanonicalFile();
        if (!root.isDirectory() || !root.canRead())
            throw new IOException("MIDlet private file storage is unavailable");

        File file = new File(root, relativePath.replace('/', File.separatorChar))
                .getCanonicalFile();
        String rootPath = root.getPath();
        if (!file.getPath().startsWith(rootPath + File.separator))
            throw new IOException("Audio file escapes MIDlet private storage");
        if (!file.isFile() || !file.canRead())
            throw new IOException("Private-storage audio file is unavailable");
        return file;
    }

    private static String decodePath(String encodedPath) throws IOException {
        StringBuilder decoded = new StringBuilder(encodedPath.length());
        for (int index = 0; index < encodedPath.length();) {
            if (encodedPath.charAt(index) != '%' || index + 2 >= encodedPath.length()
                    || hex(encodedPath.charAt(index + 1)) < 0
                    || hex(encodedPath.charAt(index + 2)) < 0) {
                decoded.append(encodedPath.charAt(index++));
                continue;
            }

            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            while (index + 2 < encodedPath.length() && encodedPath.charAt(index) == '%') {
                int high = hex(encodedPath.charAt(index + 1));
                int low = hex(encodedPath.charAt(index + 2));
                if (high < 0 || low < 0) break;
                bytes.write((high << 4) | low);
                index += 3;
            }
            try {
                decoded.append(StandardCharsets.UTF_8.newDecoder()
                        .onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT)
                        .decode(ByteBuffer.wrap(bytes.toByteArray())));
            } catch (CharacterCodingException error) {
                throw new IOException("Invalid UTF-8 escape in audio path", error);
            }
        }
        return decoded.toString();
    }

    private static int hex(char value) {
        if (value >= '0' && value <= '9') return value - '0';
        if (value >= 'a' && value <= 'f') return value - 'a' + 10;
        if (value >= 'A' && value <= 'F') return value - 'A' + 10;
        return -1;
    }
}
