import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import org.recompile.freej2me.protocol.AudioFileLocator;

public final class AudioFileLocatorSmoke {
    private static int checks;

    public static void main(String[] args) throws Exception {
        File temporary = Files.createTempDirectory("audio-file-locator").toFile();
        File sharedRoot = new File(temporary, "shared");
        File privateRoot = new File(temporary, "private");
        File music = new File(sharedRoot, "Ymusic");
        require(music.mkdirs(), "create shared music directory");
        File videos = new File(privateRoot, "MediaPlayerPlus/Videos");
        require(videos.mkdirs(), "create MIDlet private video directory");
        File song = new File(music, "Dan Bălan - Freedom.mp3");
        Files.write(song.toPath(), new byte[]{1, 2, 3});

        require(AudioFileLocator.resolveSharedStorageFile(
                "file:///Storage/Ymusic/Dan Bălan - Freedom.mp3", sharedRoot).equals(song),
                "resolve raw spaces and Unicode");
        require(AudioFileLocator.resolveSharedStorageFile(
                "file:///Storage/Ymusic/Dan%20B%C4%83lan%20-%20Freedom.mp3",
                sharedRoot).equals(song),
                "resolve percent-encoded spaces and UTF-8");
        File video = new File(videos, "sample video.mp4");
        Files.write(video.toPath(), new byte[]{6, 7, 8});
        require(AudioFileLocator.resolvePrivateStorageFile(
                "file:///freej2me/MediaPlayerPlus/Videos/sample%20video.mp4",
                privateRoot).equals(video),
                "resolve MediaPlayerPlus video from private storage");

        File punctuation = new File(music, "100% #1? mix.mp3");
        Files.write(punctuation.toPath(), new byte[]{4});
        require(AudioFileLocator.resolveSharedStorageFile(
                "file:///Storage/Ymusic/100% #1? mix.mp3", sharedRoot).equals(punctuation),
                "resolve raw URI punctuation in filenames");

        File outside = new File(temporary, "outside.mp3");
        Files.write(outside.toPath(), new byte[]{5});
        expectFailure("file:///Storage/../outside.mp3", sharedRoot,
                "reject paths escaping shared storage");
        File escapedSymlink = new File(music, "linked.mp3");
        Files.createSymbolicLink(escapedSymlink.toPath(), outside.toPath());
        expectFailure("file:///Storage/Ymusic/linked.mp3", sharedRoot,
                "reject symlinks escaping shared storage");
        expectFailure("file:///freej2me/private.mp3", sharedRoot,
                "reject private-root locators");
        expectFailure("file://other/Storage/song.mp3", sharedRoot,
                "reject file URI authorities");
        expectFailure("file:///Storage/Ymusic/missing.mp3", sharedRoot,
                "reject missing files");
        expectPrivateFailure("file:///freej2me/../outside.mp4", privateRoot,
                "reject paths escaping private storage");
        File privateEscape = new File(videos, "outside.mp4");
        Files.createSymbolicLink(privateEscape.toPath(), outside.toPath());
        expectPrivateFailure("file:///freej2me/MediaPlayerPlus/Videos/outside.mp4",
                privateRoot, "reject private-storage symlink escapes");

        delete(temporary);
        System.out.println("AudioFileLocatorSmoke: " + checks + " checks passed");
    }

    private static void expectFailure(String locator, File root, String message) throws Exception {
        try {
            AudioFileLocator.resolveSharedStorageFile(locator, root);
            throw new AssertionError(message);
        } catch (IOException expected) {
            checks++;
        }
    }

    private static void expectPrivateFailure(String locator, File root, String message)
            throws Exception {
        try {
            AudioFileLocator.resolvePrivateStorageFile(locator, root);
            throw new AssertionError(message);
        } catch (IOException expected) {
            checks++;
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }

    private static void delete(File file) {
        File[] children = file.listFiles();
        if (children != null)
            for (File child : children) delete(child);
        file.delete();
    }
}
