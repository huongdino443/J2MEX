package org.recompile.freej2me.lite;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Inspects and safely copies a game's saved RMS and private FileConnection data. */
final class GameDataTransfer {
    private static final byte[] EMPTY_RECORD_MARKER = {'R', 'M', 'S', 'E'};
    private static final String RMS_DIRECTORY = "rms";
    private static final String PRIVATE_FILES_DIRECTORY = "jsr75-files";
    private static final String STAGING_DIRECTORY = ".j2mex-data-sync-staging";
    private static final String BACKUP_DIRECTORY = ".j2mex-data-sync-backup";

    static final class Summary {
        final int rmsStores;
        final int privateFiles;
        final long bytes;
        final boolean uncertain;

        Summary(int rmsStores, int privateFiles, long bytes, boolean uncertain) {
            this.rmsStores = rmsStores;
            this.privateFiles = privateFiles;
            this.bytes = bytes;
            this.uncertain = uncertain;
        }

        static Summary empty() {
            return new Summary(0, 0, 0, false);
        }

        static Summary unknown() {
            return new Summary(0, 0, 0, true);
        }

        boolean hasData() {
            return uncertain || rmsStores > 0 || privateFiles > 0;
        }
    }

    private static final class MutableSummary {
        int rmsStores;
        int privateFiles;
        long bytes;
        boolean uncertain;

        Summary freeze() {
            return new Summary(rmsStores, privateFiles, bytes, uncertain);
        }
    }

    private GameDataTransfer() { }

    static Summary inspect(File gamesRoot, File jar) throws IOException {
        File gameDirectory = validateGameDirectory(gamesRoot, jar);
        File dataDirectory = new File(gameDirectory, "data");
        if (!dataDirectory.exists()) return Summary.empty();
        requireSafeDirectory(dataDirectory);
        return inspectDataDirectory(dataDirectory);
    }

    static synchronized void copy(File gamesRoot, File sourceJar, File targetJar,
            String sourceSuiteName, String targetSuiteName) throws IOException {
        File sourceDirectory = validateGameDirectory(gamesRoot, sourceJar);
        File targetDirectory = validateGameDirectory(gamesRoot, targetJar);
        if (sourceDirectory.equals(targetDirectory))
            throw new IOException("Hãy chọn một game nguồn khác.");

        File sourceData = new File(sourceDirectory, "data");
        if (!sourceData.isDirectory())
            throw new IOException("Game nguồn chưa có dữ liệu để đồng bộ.");
        requireSafeTree(sourceData);
        Summary sourceSummary = inspectDataDirectory(sourceData);
        if (!sourceSummary.hasData())
            throw new IOException("Game nguồn chưa có dữ liệu để đồng bộ.");

        File targetData = new File(targetDirectory, "data");
        File staging = new File(targetDirectory, STAGING_DIRECTORY);
        File backup = new File(targetDirectory, BACKUP_DIRECTORY);
        recoverInterruptedCopy(targetData, staging, backup);
        if (targetData.exists() && !targetData.isDirectory())
            throw new IOException("Thư mục dữ liệu game đích không hợp lệ.");
        if (targetData.exists()) requireSafeTree(targetData);
        Summary targetSummary = targetData.isDirectory()
                ? inspectDataDirectory(targetData) : Summary.empty();
        if (targetSummary.hasData())
            throw new IOException("Game đích đã có dữ liệu lưu.");

        deleteTree(staging);
        ensureDirectory(staging);
        boolean committed = false;
        try {
            copyNonSaveFiles(targetData, staging);
            copyRmsData(new File(sourceData, RMS_DIRECTORY),
                    new File(staging, RMS_DIRECTORY),
                    sanitizeSuiteName(sourceSuiteName),
                    sanitizeSuiteName(targetSuiteName));
            copyTreeIfPresent(new File(sourceData, PRIVATE_FILES_DIRECTORY),
                    new File(staging, PRIVATE_FILES_DIRECTORY));

            Summary copied = inspectDataDirectory(staging);
            if (!copied.hasData())
                throw new IOException("Không tìm thấy dữ liệu hợp lệ để sao chép.");

            boolean hadTargetData = targetData.exists();
            if (hadTargetData) moveDirectory(targetData, backup);
            try {
                moveDirectory(staging, targetData);
                committed = true;
            } catch (IOException commitFailure) {
                if (hadTargetData && backup.exists()) {
                    try {
                        moveDirectory(backup, targetData);
                    } catch (IOException restoreFailure) {
                        commitFailure.addSuppressed(restoreFailure);
                    }
                }
                throw commitFailure;
            }
            if (backup.exists()) {
                try {
                    deleteTree(backup);
                } catch (IOException ignored) {
                    // A completed copy remains valid; the backup is cleaned on the next run.
                }
            }
        } finally {
            if (staging.exists()) deleteTree(staging);
            if (!committed && !targetData.exists() && backup.exists())
                moveDirectory(backup, targetData);
        }
    }

    private static Summary inspectDataDirectory(File dataDirectory) throws IOException {
        MutableSummary summary = new MutableSummary();
        File rms = new File(dataDirectory, RMS_DIRECTORY);
        if (rms.exists()) {
            requireSafeDirectory(rms);
            File[] suites = rms.listFiles();
            if (suites == null) throw new IOException("Không thể đọc dữ liệu RMS.");
            for (File suite : suites) {
                if (isSymbolicLink(suite))
                    throw new IOException("Thư mục RMS không hợp lệ.");
                if (!suite.isDirectory()) {
                    summary.uncertain = true;
                    continue;
                }
                File[] stores = suite.listFiles();
                if (stores == null) throw new IOException("Không thể đọc dữ liệu RMS.");
                Set<String> liveStoreNames = new HashSet<>();
                Map<String, Long> blobBytesByStore = new HashMap<>();
                for (File store : stores) {
                    if (isSymbolicLink(store))
                        throw new IOException("Tệp RMS không hợp lệ.");
                    if (store.isDirectory()) {
                        if (store.getName().endsWith(".rmsx")) {
                            String storeName = store.getName().substring(
                                    0, store.getName().length() - ".rmsx".length());
                            blobBytesByStore.put(storeName, treeBytes(store));
                        } else {
                            summary.uncertain = true;
                        }
                        continue;
                    }
                    if (!store.isFile()) continue;
                    try {
                        if (hasLiveRecord(store)) {
                            summary.rmsStores++;
                            summary.bytes += store.length();
                            liveStoreNames.add(store.getName());
                        }
                    } catch (IOException malformedStore) {
                        // Treat unreadable stores as data so they can never be overwritten.
                        summary.uncertain = true;
                        summary.rmsStores++;
                        summary.bytes += store.length();
                    }
                }
                for (Map.Entry<String, Long> blob : blobBytesByStore.entrySet()) {
                    summary.bytes += blob.getValue();
                    if (blob.getValue() > 0 && !liveStoreNames.contains(blob.getKey()))
                        summary.uncertain = true;
                }
            }
        }

        File privateFiles = new File(dataDirectory, PRIVATE_FILES_DIRECTORY);
        if (privateFiles.exists()) {
            requireSafeDirectory(privateFiles);
            scanPrivateFiles(privateFiles, summary);
        }
        return summary.freeze();
    }

    static boolean hasLiveRecord(File store) throws IOException {
        try (RandomAccessFile input = new RandomAccessFile(store, "r")) {
            if (input.length() < 6) throw new IOException("Truncated RMS header.");
            input.readUnsignedShort(); // version
            input.readUnsignedShort(); // next record ID
            int count = input.readUnsignedShort();
            boolean nonEmptyRecord = false;
            boolean[] emptySlots = new boolean[count];
            for (int index = 0; index < count; index++) {
                if (input.getFilePointer() + 2 > input.length())
                    throw new IOException("Truncated RMS record length.");
                int length = input.readUnsignedShort();
                if (length > input.length() - input.getFilePointer())
                    throw new IOException("Truncated RMS record.");
                if (length > 0) nonEmptyRecord = true;
                else emptySlots[index] = true;
                input.seek(input.getFilePointer() + length);
            }

            long remaining = input.length() - input.getFilePointer();
            if (remaining == 0) return nonEmptyRecord;
            int bitmapLength = (count + 7) / 8;
            if (remaining != EMPTY_RECORD_MARKER.length + bitmapLength)
                throw new IOException("Invalid RMS metadata.");
            for (byte marker : EMPTY_RECORD_MARKER) {
                if (input.readUnsignedByte() != (marker & 0xFF))
                    throw new IOException("Unknown RMS metadata.");
            }
            for (int index = 0; index < count; index++) {
                if (!emptySlots[index]) continue;
                input.seek(input.length() - bitmapLength + index / 8);
                int flags = input.readUnsignedByte();
                if ((flags & (1 << (index % 8))) != 0) return true;
            }
            return nonEmptyRecord;
        }
    }

    private static void scanPrivateFiles(File directory, MutableSummary summary)
            throws IOException {
        File[] entries = directory.listFiles();
        if (entries == null) throw new IOException("Không thể đọc tệp riêng của game.");
        for (File entry : entries) {
            if (isSymbolicLink(entry))
                throw new IOException("Tệp riêng của game không hợp lệ.");
            if (entry.isDirectory()) {
                scanPrivateFiles(entry, summary);
            } else if (entry.isFile()) {
                summary.privateFiles++;
                summary.bytes += entry.length();
            }
        }
    }

    private static long treeBytes(File directory) throws IOException {
        long bytes = 0;
        File[] children = directory.listFiles();
        if (children == null) throw new IOException("Không thể đọc dữ liệu game.");
        for (File child : children) {
            if (isSymbolicLink(child))
                throw new IOException("Dữ liệu game không hợp lệ.");
            bytes += child.isDirectory() ? treeBytes(child) : child.length();
        }
        return bytes;
    }

    private static void copyNonSaveFiles(File sourceData, File staging) throws IOException {
        if (!sourceData.isDirectory()) return;
        File[] entries = sourceData.listFiles();
        if (entries == null) throw new IOException("Không thể đọc dữ liệu game đích.");
        for (File entry : entries) {
            if (RMS_DIRECTORY.equals(entry.getName())
                    || PRIVATE_FILES_DIRECTORY.equals(entry.getName())) continue;
            copyTree(entry, new File(staging, entry.getName()));
        }
    }

    private static void copyRmsData(File sourceRms, File targetRms,
            String sourceSuite, String targetSuite) throws IOException {
        if (!sourceRms.exists()) return;
        requireSafeDirectory(sourceRms);
        ensureDirectory(targetRms);
        File[] entries = sourceRms.listFiles();
        if (entries == null) throw new IOException("Không thể đọc dữ liệu RMS nguồn.");
        Set<String> destinations = new HashSet<>();
        for (File entry : entries) {
            String targetName = entry.getName();
            if (entry.isDirectory() && !sourceSuite.isEmpty()
                    && !targetSuite.isEmpty() && sourceSuite.equals(entry.getName())) {
                targetName = targetSuite;
            }
            if (!destinations.add(targetName))
                throw new IOException("Không thể ánh xạ tên MIDlet cho dữ liệu RMS.");
            copyTree(entry, new File(targetRms, targetName));
        }
    }

    private static String sanitizeSuiteName(String name) {
        return name == null ? "" : name.replace(":", "");
    }

    private static void copyTreeIfPresent(File source, File target) throws IOException {
        if (source.exists()) copyTree(source, target);
    }

    private static void copyTree(File source, File target) throws IOException {
        if (isSymbolicLink(source))
            throw new IOException("Dữ liệu game không hợp lệ.");
        if (source.isDirectory()) {
            ensureDirectory(target);
            File[] children = source.listFiles();
            if (children == null) throw new IOException("Không thể đọc dữ liệu game.");
            for (File child : children)
                copyTree(child, new File(target, child.getName()));
        } else if (source.isFile()) {
            ensureDirectory(target.getParentFile());
            copyFile(source, target);
            if (source.length() != target.length())
                throw new IOException("Không thể xác minh tệp dữ liệu đã sao chép.");
        } else {
            throw new IOException("Đường dẫn dữ liệu game không hợp lệ.");
        }
    }

    private static File validateGameDirectory(File gamesRoot, File jar) throws IOException {
        if (gamesRoot == null || jar == null || isSymbolicLink(jar)
                || !"game.jar".equals(jar.getName()) || !jar.isFile())
            throw new IOException("Không tìm thấy game hợp lệ.");
        File root = gamesRoot.getCanonicalFile();
        File directory = jar.getAbsoluteFile().getParentFile();
        if (directory == null || isSymbolicLink(directory))
            throw new IOException("Thư mục game không hợp lệ.");
        File canonicalDirectory = directory.getCanonicalFile();
        if (!root.equals(canonicalDirectory.getParentFile())
                || !jar.getCanonicalFile().equals(new File(canonicalDirectory, "game.jar")))
            throw new IOException("Thư mục game không hợp lệ.");
        return canonicalDirectory;
    }

    private static void requireSafeDirectory(File directory) throws IOException {
        if (isSymbolicLink(directory) || !directory.isDirectory())
            throw new IOException("Thư mục dữ liệu game không hợp lệ.");
    }

    private static void requireSafeTree(File directory) throws IOException {
        if (isSymbolicLink(directory))
            throw new IOException("Dữ liệu game không hợp lệ.");
        if (!directory.isDirectory()) return;
        File[] children = directory.listFiles();
        if (children == null) throw new IOException("Không thể đọc dữ liệu game.");
        for (File child : children) requireSafeTree(child);
    }

    private static void ensureDirectory(File directory) throws IOException {
        if (directory == null) throw new IOException("Thiếu thư mục dữ liệu.");
        if (!directory.isDirectory() && !directory.mkdirs())
            throw new IOException("Không thể tạo thư mục dữ liệu.");
    }

    private static void moveDirectory(File source, File target) throws IOException {
        if (target.exists() || !source.renameTo(target))
            throw new IOException("Không thể thay thế dữ liệu game.");
    }

    private static void recoverInterruptedCopy(File data, File staging, File backup)
            throws IOException {
        if (!data.exists() && backup.exists()) moveDirectory(backup, data);
        if (data.exists() && backup.exists()) deleteTree(backup);
        if (staging.exists()) deleteTree(staging);
    }

    private static void deleteTree(File file) throws IOException {
        if (!file.exists()) return;
        if (isSymbolicLink(file) || !file.isDirectory()) {
            if (!file.delete()) throw new IOException("Không thể dọn dữ liệu tạm.");
            return;
        }
        File[] children = file.listFiles();
        if (children == null) throw new IOException("Không thể đọc dữ liệu tạm.");
        for (File child : children) deleteTree(child);
        if (!file.delete()) throw new IOException("Không thể dọn dữ liệu tạm.");
    }

    private static void copyFile(File source, File target) throws IOException {
        ensureDirectory(target.getParentFile());
        try (FileInputStream input = new FileInputStream(source);
             FileOutputStream output = new FileOutputStream(target)) {
            byte[] buffer = new byte[32 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            output.getFD().sync();
        }
    }

    private static boolean isSymbolicLink(File file) throws IOException {
        return !file.getAbsoluteFile().equals(file.getCanonicalFile());
    }
}
