package org.recompile.freej2me.lite;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Standalone checks for save detection and the staged game-data copy. */
public final class GameDataTransferSmoke {
    public static void main(String[] args) throws Exception {
        File root = Files.createTempDirectory("j2mex-data-sync-").toFile();
        try {
            File games = new File(root, "games");
            File source = game(games, "Old Game");
            File target = game(games, "New Game");
            File sourceData = new File(source, "data");
            File targetData = new File(target, "data");

            File sourceRms = new File(sourceData, "rms/Old Suite");
            File emptyRms = new File(targetData, "rms/New Suite");
            check(sourceRms.mkdirs(), "create source RMS directory");
            check(emptyRms.mkdirs(), "create target RMS directory");
            writeRms(new File(emptyRms, "empty-store"), new byte[][]{}, new boolean[]{}, true);
            File legacyDeleted = new File(emptyRms, "legacy-deleted");
            writeRms(legacyDeleted, new byte[][]{new byte[0]}, new boolean[]{false}, false);
            writeText(new File(targetData, "config/preferences"), "keep-me");
            check(!GameDataTransfer.inspect(games, new File(target, "game.jar")).hasData(),
                    "empty stores and legacy tombstones are not saved data");

            File scoreStore = new File(sourceRms, "score");
            writeRms(scoreStore, new byte[][]{"score=42".getBytes(StandardCharsets.UTF_8)},
                    new boolean[]{false}, true);
            writeText(new File(sourceRms, "score.rmsx/large-record"), "large-record-data");
            File sourceSave = new File(sourceData, "jsr75-files/profile/save.dat");
            writeText(sourceSave, "profile-data");
            GameDataTransfer.Summary sourceSummary =
                    GameDataTransfer.inspect(games, new File(source, "game.jar"));
            check(sourceSummary.hasData(), "live RMS and private files are detected");
            check(sourceSummary.rmsStores == 1, "live RMS store count");
            check(sourceSummary.privateFiles == 1, "private file count");

            GameDataTransfer.copy(games, new File(source, "game.jar"),
                    new File(target, "game.jar"), "Old Suite", "New Suite");
            File copiedStore = new File(targetData, "rms/New Suite/score");
            check(copiedStore.isFile(), "primary suite RMS folder is remapped");
            check(new File(targetData, "rms/New Suite/score.rmsx/large-record").isFile(),
                    "large RMS record sidecar is copied");
            check(new File(sourceRms, "score").isFile(), "source data remains unchanged");
            check("profile-data".equals(readText(
                    new File(targetData, "jsr75-files/profile/save.dat"))),
                    "private files copied");
            check("keep-me".equals(readText(new File(targetData, "config/preferences"))),
                    "destination non-save files remain");
            check(GameDataTransfer.inspect(games, new File(target, "game.jar")).hasData(),
                    "copied destination is recognized as used");

            String before = readText(copiedStore);
            try {
                GameDataTransfer.copy(games, new File(source, "game.jar"),
                        new File(target, "game.jar"), "Old Suite", "New Suite");
                throw new AssertionError("copying into a used destination must fail");
            } catch (java.io.IOException expected) {
                check("Game đích đã có dữ liệu lưu.".equals(expected.getMessage()),
                        "used destination rejection message");
            }
            check(before.equals(readText(copiedStore)),
                    "failed repeat does not overwrite destination save");

            File liveEmpty = new File(root, "live-empty-rms");
            writeRms(liveEmpty, new byte[][]{new byte[0]}, new boolean[]{true}, true);
            check(GameDataTransfer.hasLiveRecord(liveEmpty),
                    "explicit live empty records count as persisted data");
            System.out.println("GameDataTransferSmoke passed");
        } finally {
            deleteTree(root);
        }
    }

    private static File game(File gamesRoot, String name) throws Exception {
        File directory = new File(gamesRoot, name);
        check(directory.mkdirs(), "create game directory");
        writeText(new File(directory, "game.jar"), "jar");
        return directory;
    }

    private static void writeRms(File file, byte[][] records, boolean[] liveEmpty,
            boolean includeOccupancyMarker) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream output = new DataOutputStream(bytes)) {
            output.writeShort(1);
            output.writeShort(records.length + 1);
            output.writeShort(records.length);
            for (byte[] record : records) {
                output.writeShort(record.length);
                output.write(record);
            }
            if (includeOccupancyMarker) {
                output.write(new byte[]{'R', 'M', 'S', 'E'});
                byte[] bitmap = new byte[(records.length + 7) / 8];
                for (int index = 0; index < liveEmpty.length; index++) {
                    if (liveEmpty[index]) bitmap[index / 8] |= 1 << (index % 8);
                }
                output.write(bitmap);
            }
        }
        File parent = file.getParentFile();
        if (parent != null) parent.mkdirs();
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(bytes.toByteArray());
        }
    }

    private static void writeText(File file, String value) throws Exception {
        File parent = file.getParentFile();
        if (parent != null) parent.mkdirs();
        Files.write(file.toPath(), value.getBytes(StandardCharsets.UTF_8));
    }

    private static String readText(File file) throws Exception {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }

    private static void deleteTree(File file) throws Exception {
        if (!file.exists()) return;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) for (File child : children) deleteTree(child);
        }
        if (!file.delete()) throw new java.io.IOException("Cannot delete test file " + file);
    }
}
