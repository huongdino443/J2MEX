package org.recompile.freej2me.lite;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Validates and stores shared SF2/DLS banks in /J2MEX/soundbanks. */
final class SoundFontFileStore {
    private static final long MAX_BYTES = 512L * 1024L * 1024L;

    private SoundFontFileStore() { }

    static File directory(File sharedStorageRoot) {
        return new File(new File(sharedStorageRoot, "J2MEX"), "soundbanks");
    }

    static File importBank(InputStream input, String requestedName, File directory)
            throws IOException {
        if (input == null) throw new IOException("Selected file cannot be opened");
        if (directory == null || (!directory.isDirectory() && !directory.mkdirs()))
            throw new IOException("Cannot create /J2MEX/soundbanks");
        File temporary = File.createTempFile(".bank-import-", ".tmp", directory);
        boolean stored = false;
        try (InputStream source = input) {
            MessageDigest digest = sha256();
            byte[] header = new byte[12];
            readFully(source, header);
            String extension = headerExtension(header);
            if (extension == null) throw new IOException("The selected file is not an SF2 or DLS bank");
            String name = safeName(requestedName, extension);
            if (!name.toLowerCase(Locale.ROOT).endsWith("." + extension))
                throw new IOException("The filename extension does not match the soundbank format");
            try (OutputStream output = new FileOutputStream(temporary, false)) {
                output.write(header);
                digest.update(header);
                long total = header.length;
                byte[] buffer = new byte[16 * 1024];
                int count;
                while ((count = source.read(buffer)) != -1) {
                    if (count == 0) continue;
                    total += count;
                    if (total > MAX_BYTES)
                        throw new IOException("SoundFont exceeds the 512 MiB limit");
                    output.write(buffer, 0, count);
                    digest.update(buffer, 0, count);
                }
            }

            String contentHash = hex(digest.digest());
            File sameName = new File(directory, name);
            if (sameName.isFile() && sameContent(sameName, contentHash)) {
                temporary.delete();
                stored = true;
                return sameName;
            }
            File destination = availableName(directory, name, contentHash);
            if (destination == null)
                throw new IOException("Cannot find a safe filename for the soundbank");
            if (!temporary.renameTo(destination)) {
                throw new IOException("Cannot store the selected SoundFont");
            }
            stored = true;
            return destination;
        } finally {
            if (!stored) temporary.delete();
        }
    }

    static List<File> list(File directory) {
        ArrayList<File> banks = new ArrayList<>();
        File[] files = directory == null ? null : directory.listFiles();
        if (files != null) {
            for (File file : files) if (isUsable(file)) banks.add(file);
        }
        Collections.sort(banks, Comparator.comparing(
                File::getName, String.CASE_INSENSITIVE_ORDER));
        return banks;
    }

    static boolean isUsable(File file) {
        if (file == null || !file.isFile() || !file.canRead() || file.length() < 12)
            return false;
        try (InputStream input = new FileInputStream(file)) {
            byte[] header = new byte[12];
            readFully(input, header);
            String extension = headerExtension(header);
            return extension != null
                    && file.getName().toLowerCase(Locale.ROOT).endsWith("." + extension);
        } catch (IOException error) {
            return false;
        }
    }

    static boolean isInside(File file, File directory) {
        if (file == null || directory == null) return false;
        try {
            String root = directory.getCanonicalPath() + File.separator;
            return file.getCanonicalPath().startsWith(root);
        } catch (IOException error) {
            return false;
        }
    }

    static boolean delete(File directory, File file) throws IOException {
        if (!isInside(file, directory) || !isUsable(file))
            throw new IOException("Soundbank is outside the shared soundbank folder");
        if (!file.delete()) throw new IOException("Cannot delete the selected soundbank");
        return true;
    }

    private static File availableName(File directory, String name, String contentHash) {
        File candidate = new File(directory, name);
        if (!candidate.exists()) return candidate;
        String extension = name.substring(name.lastIndexOf('.') + 1);
        String base = name.substring(0, name.length() - extension.length() - 1);
        for (int index = 2; index < 10000; index++) {
            candidate = new File(directory, base + " (" + index + ")." + extension);
            if (!candidate.exists()) return candidate;
            if (candidate.isFile() && sameContent(candidate, contentHash)) return candidate;
        }
        return null;
    }

    private static boolean sameContent(File file, String expectedHash) {
        try (InputStream input = new FileInputStream(file)) {
            MessageDigest digest = sha256();
            byte[] buffer = new byte[16 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) {
                if (count > 0) digest.update(buffer, 0, count);
            }
            return expectedHash.equals(hex(digest.digest()));
        } catch (IOException error) {
            return false;
        }
    }

    private static MessageDigest sha256() throws IOException {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException error) {
            throw new IOException("SHA-256 is unavailable", error);
        }
    }

    private static void readFully(InputStream input, byte[] bytes) throws IOException {
        int offset = 0;
        while (offset < bytes.length) {
            int count = input.read(bytes, offset, bytes.length - offset);
            if (count < 0) throw new IOException("The selected file is too short");
            if (count > 0) offset += count;
        }
    }

    private static String headerExtension(byte[] header) {
        if (!matchesAscii(header, 0, "RIFF")) return null;
        if (matchesAscii(header, 8, "sfbk")) return "sf2";
        if (matchesAscii(header, 8, "DLS ")) return "dls";
        return null;
    }

    private static String safeName(String requestedName, String extension) {
        String name = requestedName == null ? "" : requestedName.trim();
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) name = name.substring(slash + 1);
        name = name.replaceAll("[\\p{Cntrl}\\\\/:*?\"<>|]", "_").trim();
        if (name.isEmpty() || ".".equals(name) || "..".equals(name))
            name = "soundfont." + extension;
        if (!name.toLowerCase(Locale.ROOT).endsWith("." + extension)) {
            int dot = name.lastIndexOf('.');
            if (dot > 0) name = name.substring(0, dot);
            name += "." + extension;
        }
        return name;
    }

    private static boolean matchesAscii(byte[] bytes, int offset, String value) {
        if (bytes == null || offset < 0 || offset + value.length() > bytes.length) return false;
        for (int index = 0; index < value.length(); index++)
            if (bytes[offset + index] != (byte)value.charAt(index)) return false;
        return true;
    }

    private static String hex(byte[] bytes) {
        StringBuilder value = new StringBuilder(bytes.length * 2);
        for (byte current : bytes)
            value.append(String.format(Locale.ROOT, "%02x", current & 0xff));
        return value.toString();
    }
}
