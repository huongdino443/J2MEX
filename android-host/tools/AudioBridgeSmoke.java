import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.net.URL;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.microedition.media.Manager;
import javax.microedition.media.Player;
import javax.microedition.media.PlayerListener;
import javax.microedition.media.control.MIDIControl;
import javax.microedition.media.control.ToneControl;
import javax.microedition.media.control.VolumeControl;
import javax.microedition.media.control.VideoControl;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Graphics;
import org.recompile.mobile.AudioBridge;
import org.recompile.mobile.MIDletLoader;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.MobilePlatform;
import org.recompile.freej2me.protocol.AudioCachePaths;

/** Exercises MMAPI-to-Android audio transport and asynchronous state transitions without device audio. */
public final class AudioBridgeSmoke {
    private static int checks;
    private static final List<Record> messages = new CopyOnWriteArrayList<>();
    private static final List<String> events = new CopyOnWriteArrayList<>();

    public static void main(String[] args) throws Exception {
        new MIDletLoader(new URL[0]);
        require("true".equalsIgnoreCase(System.getProperty("supports.mixing")),
                "advertise Android MMAPI mixing capability to MIDlets");

        File root = new File("build/audio-bridge-smoke").getCanonicalFile();
        delete(root);
        require(root.mkdirs(), "create isolated audio cache");
        File candidate = new File(root, "canonical-path-test.mid");
        try (FileOutputStream output = new FileOutputStream(candidate)) { output.write(1); }
        File alias = new File(root.getParentFile(), root.getName() + "-alias");
        Files.createSymbolicLink(alias.toPath(), root.toPath());
        require(AudioCachePaths.isPrivateFile(alias, candidate),
                "accept canonical cache path when app and engine use different symlink aliases");
        File outside = new File(root.getParentFile(), "outside-audio-smoke");
        require(outside.mkdir(), "create outside-path test directory");
        File outsideFile = new File(outside, "outside.mid");
        try (FileOutputStream output = new FileOutputStream(outsideFile)) { output.write(1); }
        require(!AudioCachePaths.isPrivateFile(root, outsideFile), "reject files outside the private audio cache");
        Files.delete(alias.toPath());
        delete(outside);
        AudioBridge.configure(root, (action, id, text, extra, value, number, flags) ->
                messages.add(new Record(action, id, text, extra, value, number, flags)));
        require(java.util.Arrays.asList(Manager.getSupportedProtocols("audio/mpeg"))
                        .contains("file"),
                "advertise local file playback to MIDlets");
        require(java.util.Arrays.asList(Manager.getSupportedContentTypes("file"))
                        .contains("video/mp4"),
                "advertise Android MP4 video playback to MIDlets");

        byte[] wav = wave();
        Player player = Manager.createPlayer(new ByteArrayInputStream(wav), "audio/x-wav");
        require(player.getControl("VolumeControl") instanceof VolumeControl, "volume control available");
        require(player.getControl("MIDIControl") instanceof MIDIControl, "MIDI control available");
        require(player.getControl("ToneControl") instanceof ToneControl, "ToneControl available");
        VolumeControl volume = (VolumeControl)player.getControl("VolumeControl");
        volume.setLevel(37);
        volume.setMute(true);
        MIDIControl midi = (MIDIControl)player.getControl("MIDIControl");
        midi.shortMidiEvent(0x90, 60, 100);
        int programEventStart = messages.size();
        midi.setProgram(2, 257, 8);
        require(messages.size() == programEventStart + 3,
                "setProgram forwards bank select and program change");
        Record programChange = lastAction(AudioBridge.MIDI_EVENT);
        require(programChange.number == 0xc2 && (programChange.flags & 0xffff) == 8,
                "setProgram sends the requested MIDI channel and preset");
        ToneControl tone = (ToneControl)player.getControl("ToneControl");
        tone.setSequence(new byte[]{-2, 1, -3, 30, -4, 64, -8, 85, 60, 64, -1, 32, 62, 64});
        player.addPlayerListener((source, event, data) -> events.add(event));
        player.realize();
        int id = lastAction(AudioBridge.CREATE_STREAM).id;
        dispatchAfter(AudioBridge.PREPARED, id, 2500000L, 50L);
        player.prefetch();
        require(player.getDuration() == 2500000L,
                "prefetch waits until the Android decoder is prepared");
        require(player.getState() == Player.PREFETCHED,
                "prefetch returns in the ready state");
        player.setLoopCount(2);
        player.start();
        require(player.getState() == Player.STARTED,
                "start updates Player state immediately like JL-Mod");
        Record create = lastAction(AudioBridge.CREATE_STREAM);
        require(new File(create.extra).isFile(), "audio stream staged for Android decoder");
        require(java.util.Arrays.equals(wav, read(new File(create.extra))), "audio bytes preserved");
        require(lastAction(AudioBridge.TONE_SEQUENCE) != null, "ToneControl sequence forwarded");
        require(lastAction(AudioBridge.MIDI_EVENT) != null, "MIDI note event forwarded");
        require(lastAction(AudioBridge.TONE) == null, "playTone is separately addressable");
        AudioBridge.playTone(72, 120, 80);
        require(lastAction(AudioBridge.TONE) != null, "playTone forwarded");
        require(lastAction(AudioBridge.LOOP).number == 2, "loop count forwarded");
        require(lastAction(AudioBridge.VOLUME).number == 37 && lastAction(AudioBridge.VOLUME).flags == 1,
                "volume level and mute forwarded");

        Player videoPlayer = Manager.createPlayer(
                "file:///freej2me/MediaPlayerPlus/Videos/sample.mp4");
        VideoControl video = (VideoControl)videoPlayer.getControl("VideoControl");
        require(video != null, "MP4 locator exposes VideoControl");
        Mobile.setPlatform(new MobilePlatform(240, 320));
        video.initDisplayMode(VideoControl.USE_DIRECT_VIDEO, new Canvas() {
            @Override public int getWidth() { return 240; }
            @Override public int getHeight() { return 320; }
            @Override protected void paint(Graphics graphics) { }
        });
        video.setDisplayLocation(2, 2);
        video.setDisplaySize(236, 246);
        video.setVisible(true);
        Record videoState = lastAction(AudioBridge.VIDEO_CONTROL);
        require(videoState != null && "direct".equals(videoState.text),
                "direct video display state reaches Android host");
        require(videoState.extra.endsWith("240,320,false,true"),
                "video control forwards canvas dimensions and visibility");
        int videoId = lastAction(AudioBridge.CREATE_LOCATOR).id;
        AudioBridge.dispatchEvent(AudioBridge.VIDEO_SIZE, videoId,
                (640L << 32) | 360L, "");
        long videoSizeDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(1);
        while (video.getSourceWidth() != 640 && System.nanoTime() < videoSizeDeadline)
            Thread.sleep(5L);
        require(video.getSourceWidth() == 640 && video.getSourceHeight() == 360,
                "Android video dimensions reach VideoControl");
        videoPlayer.close();
        require("none".equals(lastAction(AudioBridge.VIDEO_CONTROL).text),
                "closing a video player removes its Android surface");

        AudioBridge.dispatchEvent(AudioBridge.STARTED, id, 0L, "");
        awaitState(player, Player.STARTED, "started callback completes");
        require(player.getState() == Player.STARTED, "prepared player enters started state");
        require(player.getDuration() == 2500000L, "duration event reaches MIDP player");
        player.setMediaTime(400000L);
        AudioBridge.dispatchEvent(AudioBridge.SEEK_COMPLETE, id, 400000L, "");
        require(player.getMediaTime() >= 400000L, "seek position reaches MIDP player");
        int seeksBeforePause = countAction(AudioBridge.SEEK, id);
        player.stop();
        require(player.getState() == Player.PREFETCHED,
                "pause updates Player state immediately like JL-Mod");
        require(lastAction(AudioBridge.STOP).id == id, "pause command reaches Android audio host");
        require(player.getMediaTime() >= 400000L, "stop preserves the current media position");
        AudioBridge.dispatchEvent(AudioBridge.STOPPED, id, 450000L, "");
        awaitEvent(PlayerListener.STOPPED, "stop callback completes");
        awaitState(player, Player.PREFETCHED, "stopped callback completes");
        awaitMediaTime(player, 450000L, "host acknowledgement corrects the paused position");
        require(player.getState() == Player.PREFETCHED, "stop returns to prefetched state");
        require(player.getMediaTime() == 450000L, "stop event records the paused position");
        player.start();
        require(player.getState() == Player.STARTED,
                "resume changes Player state before the Android acknowledgement");
        require(lastAction(AudioBridge.START).id == id, "resume starts the same MMAPI Player");
        require(countAction(AudioBridge.SEEK, id) == seeksBeforePause,
                "resume does not rewind or issue a zero-position seek");
        AudioBridge.dispatchEvent(AudioBridge.STARTED, id, 450000L, "");
        awaitState(player, Player.STARTED, "resume callback completes");
        require(player.getMediaTime() >= 450000L, "resume continues from the paused position");
        AudioBridge.dispatchEvent(AudioBridge.COMPLETED, id, 2500000L, "");
        awaitEvent(PlayerListener.END_OF_MEDIA, "completion callback completes");
        require(events.contains(PlayerListener.STARTED) && events.contains(PlayerListener.STOPPED)
                && events.contains(PlayerListener.END_OF_MEDIA), "asynchronous player events delivered");

        player.deallocate();
        require(player.getState() == Player.UNREALIZED, "deallocate returns remote player to unrealized state");
        require(lastAction(AudioBridge.RELEASE).id == id, "deallocate releases Android decoder");
        require(new File(create.extra).isFile(), "deallocate retains source needed to realize again");
        player.realize();
        dispatchAfter(AudioBridge.PREPARED, id, 2500000L, 50L);
        player.prefetch();
        player.start();
        Record recreated = lastAction(AudioBridge.CREATE_STREAM);
        require(recreated.id == id && recreated.extra.equals(create.extra),
                "reuse recreates the same player from its cached source");
        require(lastAction(AudioBridge.START).id == id, "reused player starts after decoder recreation");
        AudioBridge.dispatchEvent(AudioBridge.PREPARED, id, 2500000L, "");
        AudioBridge.dispatchEvent(AudioBridge.STARTED, id, 0L, "");
        awaitState(player, Player.STARTED, "recreated player start callback completes");
        require(player.getState() == Player.STARTED, "recreated player returns to started state");

        int priorStopCount = countAction(AudioBridge.STOP, id);
        Player concurrentPlayer = Manager.createPlayer(new ByteArrayInputStream(wav), "audio/x-wav");
        concurrentPlayer.realize();
        long scanPrefetchStarted = System.nanoTime();
        concurrentPlayer.prefetch();
        require(System.nanoTime() - scanPrefetchStarted < 1000000000L,
                "listener-less metadata scans do not wait for preparation");
        concurrentPlayer.start();
        int concurrentId = lastAction(AudioBridge.CREATE_STREAM).id;
        require(concurrentId != id, "concurrent MMAPI Players receive separate host IDs");
        require(lastAction(AudioBridge.START).id == concurrentId,
                "second MMAPI Player starts independently");
        require(countAction(AudioBridge.STOP, id) == priorStopCount,
                "starting a sound effect does not stop the background Player");
        concurrentPlayer.close();

        player.close();
        require(lastAction(AudioBridge.RELEASE) != null, "close releases Android decoder");

        Player locatorPlayer = Manager.createPlayer("https://audio.invalid/smoke-track.mp3");
        require(locatorPlayer.getControl("VolumeControl") instanceof VolumeControl,
                "locator players expose VolumeControl");
        VolumeControl locatorVolume = (VolumeControl)locatorPlayer.getControl("VolumeControl");
        locatorVolume.setLevel(42);
        require(lastAction(AudioBridge.VOLUME).number == 42,
                "locator VolumeControl forwards its level to Android");
        locatorPlayer.start();
        require(lastAction(AudioBridge.START).id == lastAction(AudioBridge.CREATE_LOCATOR).id,
                "locator player start reaches its Android decoder");
        locatorPlayer.close();

        CountDownLatch closeDelivered = new CountDownLatch(1);
        AtomicReference<String> closeThread = new AtomicReference<>();
        Player closeCallbackPlayer = Manager.createPlayer("https://audio.invalid/close-callback.mp3");
        closeCallbackPlayer.addPlayerListener((source, event, data) -> {
            if (PlayerListener.CLOSED.equals(event)) {
                closeThread.set(Thread.currentThread().getName());
                closeDelivered.countDown();
            }
        });
        closeCallbackPlayer.close();
        require(closeDelivered.await(1L, TimeUnit.SECONDS),
                "registered listeners receive CLOSED when a Player closes");
        require(closeThread.get().startsWith("J2MEX-Player-"),
                "CLOSED callback is asynchronous on the Player callback queue");

        Player snapshotPlayer = Manager.createPlayer("https://audio.invalid/listener-snapshot.mp3");
        CountDownLatch snapshotStarted = new CountDownLatch(1);
        CountDownLatch releaseSnapshotStarted = new CountDownLatch(1);
        CountDownLatch snapshotStopped = new CountDownLatch(1);
        CountDownLatch snapshotClosed = new CountDownLatch(1);
        AtomicInteger snapshotStartedCount = new AtomicInteger();
        PlayerListener snapshotListener = (source, event, data) -> {
            if (PlayerListener.STARTED.equals(event)) {
                if (snapshotStartedCount.incrementAndGet() == 1) {
                    snapshotStarted.countDown();
                    try { releaseSnapshotStarted.await(1L, TimeUnit.SECONDS); }
                    catch (InterruptedException error) { Thread.currentThread().interrupt(); }
                }
            } else if (PlayerListener.STOPPED.equals(event)) {
                snapshotStopped.countDown();
            } else if (PlayerListener.CLOSED.equals(event)) {
                snapshotClosed.countDown();
            }
        };
        snapshotPlayer.addPlayerListener(snapshotListener);
        snapshotPlayer.addPlayerListener(snapshotListener);
        snapshotPlayer.realize();
        int snapshotId = lastAction(AudioBridge.CREATE_LOCATOR).id;
        dispatchAfter(AudioBridge.PREPARED, snapshotId, 1000000L, 50L);
        snapshotPlayer.prefetch();
        snapshotPlayer.start();
        require(snapshotStarted.await(1L, TimeUnit.SECONDS),
                "first STARTED event begins the listener snapshot test");
        snapshotPlayer.stop();
        snapshotPlayer.removePlayerListener(snapshotListener);
        releaseSnapshotStarted.countDown();
        require(snapshotStopped.await(1L, TimeUnit.SECONDS),
                "queued STOPPED event keeps the listener snapshot captured when posted");
        require(snapshotStartedCount.get() == 1,
                "adding the same PlayerListener twice does not duplicate callbacks");
        snapshotPlayer.close();
        require(snapshotClosed.getCount() == 1L,
                "removing a listener before close prevents a CLOSED callback");

        Player inputDispatchPlayer = Manager.createPlayer("https://audio.invalid/input-dispatch.mp3");
        inputDispatchPlayer.addPlayerListener((source, event, data) -> events.add(event));
        inputDispatchPlayer.realize();
        int inputDispatchId = lastAction(AudioBridge.CREATE_LOCATOR).id;
        CountDownLatch inputPrefetchEntered = new CountDownLatch(1);
        CountDownLatch inputPrefetchReturned = new CountDownLatch(1);
        AudioBridge.dispatchCallback(() -> {
            inputPrefetchEntered.countDown();
            inputDispatchPlayer.prefetch();
            inputPrefetchReturned.countDown();
            inputDispatchPlayer.start();
        });
        require(inputPrefetchEntered.await(1L, TimeUnit.SECONDS),
                "MIDlet input callbacks run on the serialized callback queue");
        require(!inputPrefetchReturned.await(50L, TimeUnit.MILLISECONDS),
                "prefetch waits without blocking the socket input pump");
        AudioBridge.dispatchEvent(AudioBridge.PREPARED, inputDispatchId, 1000000L, "");
        require(inputPrefetchReturned.await(1L, TimeUnit.SECONDS),
                "input callback resumes when preparation arrives");
        require(inputDispatchPlayer.getDuration() == 1000000L,
                "input-dispatched prefetch receives asynchronous preparation");
        inputDispatchPlayer.close();

        Player completionPlayer = Manager.createPlayer("https://audio.invalid/end-of-media.mp3");
        completionPlayer.addPlayerListener((source, event, data) -> events.add(event));
        completionPlayer.realize();
        int completionId = lastAction(AudioBridge.CREATE_LOCATOR).id;
        dispatchAfter(AudioBridge.PREPARED, completionId, 5000000L, 50L);
        completionPlayer.prefetch();
        completionPlayer.start();

        Player automaticNextPlayer = Manager.createPlayer("https://audio.invalid/automatic-next.mp3");
        CountDownLatch automaticNextStarted = new CountDownLatch(1);
        automaticNextPlayer.addPlayerListener((source, event, data) -> {
            events.add(event);
            if (PlayerListener.STARTED.equals(event)) automaticNextStarted.countDown();
        });
        automaticNextPlayer.realize();
        int automaticNextId = lastAction(AudioBridge.CREATE_LOCATOR).id;
        final long[] autoNextPrefetchDuration = {Long.MAX_VALUE};
        CountDownLatch autoNextEntered = new CountDownLatch(1);
        CountDownLatch autoNextPrefetchReturned = new CountDownLatch(1);
        CountDownLatch autoNextFinished = new CountDownLatch(1);
        CountDownLatch releaseCompletionCallback = new CountDownLatch(1);
        completionPlayer.addPlayerListener((source, event, data) -> {
            if (PlayerListener.END_OF_MEDIA.equals(event)) {
                autoNextEntered.countDown();
                long startedAt = System.nanoTime();
                automaticNextPlayer.prefetch();
                autoNextPrefetchDuration[0] = System.nanoTime() - startedAt;
                autoNextPrefetchReturned.countDown();
                automaticNextPlayer.start();
                autoNextFinished.countDown();
                try { releaseCompletionCallback.await(1L, TimeUnit.SECONDS); }
                catch (InterruptedException error) { Thread.currentThread().interrupt(); }
            }
        });
        AudioBridge.dispatchEvent(AudioBridge.COMPLETED, completionId, 5000000L, "");
        require(autoNextEntered.await(1L, TimeUnit.SECONDS),
                "completion callback runs on the serialized callback queue");
        require(!autoNextPrefetchReturned.await(50L, TimeUnit.MILLISECONDS),
                "automatic next waits for preparation without blocking the input pump");
        AudioBridge.dispatchEvent(AudioBridge.PREPARED, automaticNextId, 4000000L, "");
        require(autoNextFinished.await(1L, TimeUnit.SECONDS),
                "automatic next resumes when preparation arrives");
        require(automaticNextPlayer.getState() == Player.STARTED,
                "automatic next exposes STARTED state immediately");
        require(automaticNextStarted.await(1L, TimeUnit.SECONDS),
                "next Player callback is not blocked by the previous Player's completion callback");
        Thread.sleep(30L);
        require(automaticNextPlayer.getMediaTime() > 0L,
                "next track seek position begins advancing while the old callback is active");
        releaseCompletionCallback.countDown();
        require(autoNextPrefetchDuration[0] < 1000000000L,
                "automatic next preparation completes within the bounded wait");
        require(lastAction(AudioBridge.START).id == automaticNextId,
                "automatic next queues playback while preparation continues");
        require(automaticNextPlayer.getDuration() == 4000000L,
                "automatic next accepts the prepared event after its callback returns");
        completionPlayer.close();
        automaticNextPlayer.close();

        Player previousFilePlayer = Manager.createPlayer("file:///Storage/Music/previous.mp3");
        List<String> previousFileEvents = new CopyOnWriteArrayList<>();
        PlayerListener previousFileListener =
                (source, event, data) -> previousFileEvents.add(event);
        previousFilePlayer.addPlayerListener(previousFileListener);
        previousFilePlayer.realize();
        int previousFileId = lastAction(AudioBridge.CREATE_LOCATOR).id;
        dispatchAfter(AudioBridge.PREPARED, previousFileId, 3000000L, 50L);
        previousFilePlayer.prefetch();
        previousFilePlayer.start();
        AudioBridge.dispatchEvent(AudioBridge.STARTED, previousFileId, 0L, "");
        awaitState(previousFilePlayer, Player.STARTED, "shared-storage track starts");
        awaitEvent(previousFileEvents, PlayerListener.STARTED, "shared-storage start callback completes");

        Player currentFilePlayer = Manager.createPlayer("file:///Storage/Music/current.mp3");
        List<String> currentFileEvents = new CopyOnWriteArrayList<>();
        final long[] currentStartedAt = {Long.MAX_VALUE};
        currentFilePlayer.addPlayerListener((source, event, data) -> {
            if (PlayerListener.STARTED.equals(event) && data instanceof Long)
                currentStartedAt[0] = ((Long)data).longValue();
            currentFileEvents.add(event);
        });
        currentFilePlayer.realize();
        int currentFileId = lastAction(AudioBridge.CREATE_LOCATOR).id;
        dispatchAfter(AudioBridge.PREPARED, currentFileId, 4000000L, 50L);
        currentFilePlayer.prefetch();
        currentFilePlayer.start();
        AudioBridge.dispatchEvent(AudioBridge.STARTED, currentFileId, 0L, "");
        awaitState(currentFilePlayer, Player.STARTED, "new shared-storage track becomes current");
        awaitEvent(currentFileEvents, PlayerListener.STARTED, "new track callback completes");
        AudioBridge.dispatchEvent(AudioBridge.STOPPED, previousFileId, 120000L, "superseded");
        AudioBridge.dispatchEvent(AudioBridge.COMPLETED, previousFileId, 3000000L, "");
        awaitState(previousFilePlayer, Player.PREFETCHED,
                "replaced Player still reconciles its internal stopped state");
        require(!previousFileEvents.contains(PlayerListener.STOPPED)
                        && !previousFileEvents.contains(PlayerListener.END_OF_MEDIA),
                "late events from the replaced track do not reset current playback controls");
        require(currentFilePlayer.getState() == Player.STARTED
                        && currentFileEvents.contains(PlayerListener.STARTED),
                "current shared-storage track retains its active controls");
        require(currentStartedAt[0] < 250000L,
                "new shared-storage track resets its STARTED position instead of reusing the old seek");
        currentFilePlayer.stop();
        awaitEvent(currentFileEvents, PlayerListener.STOPPED, "current track pause callback completes");
        require(currentFileEvents.contains(PlayerListener.STOPPED),
                "user pause remains visible for the current shared-storage track");
        previousFilePlayer.removePlayerListener(previousFileListener);
        previousFilePlayer.close();
        require(!previousFileEvents.contains(PlayerListener.CLOSED),
                "closing a replaced track after listener removal cannot reset the new track's screen");
        currentFilePlayer.close();

        delete(root);
        System.out.println("AudioBridgeSmoke: " + checks
                + " checks passed; staged stream, Android command transport, MMAPI controls and async events");
    }

    private static Record lastAction(int action) {
        for (int index = messages.size() - 1; index >= 0; index--)
            if (messages.get(index).action == action) return messages.get(index);
        return null;
    }
    private static int countAction(int action, int id) {
        int count = 0;
        for (Record record : messages)
            if (record.action == action && record.id == id) count++;
        return count;
    }
    private static void awaitState(Player player, int expected, String description) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(1L);
        while (player.getState() != expected && System.nanoTime() < deadline)
            Thread.sleep(5L);
        require(player.getState() == expected, description);
    }
    private static void awaitMediaTime(Player player, long expected, String description) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(1L);
        while (player.getMediaTime() != expected && System.nanoTime() < deadline)
            Thread.sleep(5L);
        require(player.getMediaTime() == expected, description);
    }
    private static void awaitEvent(String expected, String description) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(1L);
        while (!events.contains(expected) && System.nanoTime() < deadline)
            Thread.sleep(5L);
        require(events.contains(expected), description);
    }
    private static void awaitEvent(List<String> source, String expected, String description)
            throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(1L);
        while (!source.contains(expected) && System.nanoTime() < deadline)
            Thread.sleep(5L);
        require(source.contains(expected), description);
    }
    private static void dispatchAfter(int event, int id, long value, long delayMillis) {
        Thread dispatcher = new Thread(() -> {
            try { Thread.sleep(delayMillis); }
            catch (InterruptedException error) { Thread.currentThread().interrupt(); return; }
            AudioBridge.dispatchEvent(event, id, value, "");
        }, "audio-smoke-event");
        dispatcher.setDaemon(true);
        dispatcher.start();
    }
    private static byte[] read(File file) throws Exception {
        try (java.io.FileInputStream input = new java.io.FileInputStream(file);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[256]; int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            return output.toByteArray();
        }
    }
    private static byte[] wave() throws Exception {
        int samples = 800;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeBytes("RIFF"); little(out, 36 + samples * 2); out.writeBytes("WAVE");
        out.writeBytes("fmt "); little(out, 16); littleShort(out, 1); littleShort(out, 1);
        little(out, 8000); little(out, 16000); littleShort(out, 2); littleShort(out, 16);
        out.writeBytes("data"); little(out, samples * 2);
        for (int i = 0; i < samples; i++) littleShort(out, (int)(Math.sin(i * 0.15) * 5000));
        return bytes.toByteArray();
    }
    private static void little(DataOutputStream out, int value) throws Exception {
        out.writeByte(value); out.writeByte(value >>> 8); out.writeByte(value >>> 16); out.writeByte(value >>> 24);
    }
    private static void littleShort(DataOutputStream out, int value) throws Exception {
        out.writeByte(value); out.writeByte(value >>> 8);
    }
    private static void delete(File file) {
        if (!file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) for (File child : children) delete(child);
        file.delete();
    }
    private static void require(boolean valid, String description) {
        if (!valid) throw new AssertionError(description);
        checks++;
    }
    private static final class Record {
        final int action, id, number, flags;
        final String text, extra;
        final long value;
        Record(int action, int id, String text, String extra, long value, int number, int flags) {
            this.action = action; this.id = id; this.text = text; this.extra = extra;
            this.value = value; this.number = number; this.flags = flags;
        }
    }
}
