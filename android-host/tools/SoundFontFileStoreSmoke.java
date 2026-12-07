package org.recompile.freej2me.lite;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

public final class SoundFontFileStoreSmoke {
    public static void main(String[] args) throws Exception {
        File directory = Files.createTempDirectory("j2mex-sf2-store").toFile();
        try {
            byte[] valid = new byte[]{
                    'R', 'I', 'F', 'F', 4, 0, 0, 0, 's', 'f', 'b', 'k',
                    't', 'e', 's', 't'
            };
            File first = SoundFontFileStore.importBank(
                    new ByteArrayInputStream(valid), "GeneralUser.sf2", directory);
            require(first.isFile(), "valid RIFF/SF2 file is stored");
            require("GeneralUser.sf2".equals(first.getName()),
                    "the original bank filename is preserved");
            require(first.length() == valid.length, "stored bytes match the input");

            File duplicate = SoundFontFileStore.importBank(
                    new ByteArrayInputStream(valid), "GeneralUser.sf2", directory);
            require(first.equals(duplicate), "re-importing identical content is deduplicated");

            byte[] collision = valid.clone();
            collision[15] = '2';
            File renamed = SoundFontFileStore.importBank(
                    new ByteArrayInputStream(collision), "GeneralUser.sf2", directory);
            require("GeneralUser (2).sf2".equals(renamed.getName()),
                    "different banks with the same name do not overwrite");
            require(SoundFontFileStore.isUsable(first), "stored SF2 bank validates");
            byte[] dls = new byte[]{
                    'R', 'I', 'F', 'F', 4, 0, 0, 0, 'D', 'L', 'S', ' ',
                    't', 'e', 's', 't'
            };
            File dlsBank = SoundFontFileStore.importBank(
                    new ByteArrayInputStream(dls), "JJazzLab.dls", directory);
            require(dlsBank.isFile() && SoundFontFileStore.isUsable(dlsBank),
                    "DLS bank is stored and validated");

            boolean rejected = false;
            try {
                SoundFontFileStore.importBank(
                        new ByteArrayInputStream(new byte[16]), "bad.sf2", directory);
            } catch (IOException expected) {
                rejected = true;
            }
            require(rejected, "non-SF2 data is rejected");
            require(SoundFontFileStore.list(directory).size() == 3,
                    "rejected import leaves no partial file behind");
            SoundFontFileStore.delete(directory, renamed);
            require(!renamed.exists(), "a stored bank can be deleted");
            require(!SoundFontFileStore.isInside(
                    new File(directory.getParentFile(), "outside.sf2"), directory),
                    "files outside the soundbank folder are rejected");
            System.out.println("SoundFontFileStoreSmoke: 9 checks passed");
        } finally {
            File[] files = directory.listFiles();
            if (files != null) for (File file : files) file.delete();
            directory.delete();
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
