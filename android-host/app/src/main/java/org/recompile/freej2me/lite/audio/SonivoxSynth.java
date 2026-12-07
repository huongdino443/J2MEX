package org.recompile.freej2me.lite.audio;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Process;
import android.util.Log;
import java.io.File;
import java.util.Arrays;
import java.util.HashMap;

/** Renders MIDI files and MIDIControl streams with the native Sonivox EAS engine. */
final class SonivoxSynth {
    interface Listener {
        void onCompleted(int playerId, long positionMicros);
        void onFailure(int playerId, String message);
        void onPcmStatus(int playerId, boolean nonzero, long renderedBlocks, int peak);
    }

    private static final String TAG = "FreeJ2MESonivox";
    private static final int SAMPLE_RATE = 44100;
    private static final int FRAMES_PER_BLOCK = 256;
    private static final int SAMPLES_PER_BLOCK = FRAMES_PER_BLOCK * 2;
    private static final int SILENCE_BLOCK_LIMIT = 48;

    private final String soundBankPath;
    private final Listener listener;
    private final HashMap<Integer, Player> players = new HashMap<>();
    private final HashMap<Integer, Integer> pendingVolumes = new HashMap<>();
    private long bankHandle;
    private AudioTrack track;
    private Thread worker;
    private boolean outputEnabled = true;
    private boolean closed;

    SonivoxSynth(String soundBankPath, Listener listener) {
        this.soundBankPath = soundBankPath;
        this.listener = listener;
    }

    synchronized long openMidiFile(int playerId, File file) {
        if (file == null || !file.isFile() || !file.canRead())
            throw new IllegalArgumentException("MIDI file is not readable");
        releasePlayer(playerId);
        Player player = createPlayer(playerId);
        try {
            player.durationMicros = SonivoxBindings.nativeOpenFile(
                    player.handle, file.getAbsolutePath());
            player.fileBacked = true;
            player.prepared = true;
            return player.durationMicros;
        } catch (RuntimeException error) {
            removePlayer(playerId, player);
            throw error;
        }
    }

    synchronized boolean isReady(int playerId) {
        Player player = players.get(playerId);
        return player != null && player.prepared;
    }

    synchronized void start(int playerId) {
        Player player = players.get(playerId);
        if (player == null || !player.prepared)
            throw new IllegalStateException("Sonivox MIDI player is not prepared");
        if (player.completed && player.fileBacked) {
            player.positionMicros = SonivoxBindings.nativeSeek(player.handle, 0L);
            player.completed = false;
        }
        player.playing = true;
        ensureOutput();
    }

    synchronized void pause(int playerId) {
        Player player = players.get(playerId);
        if (player == null) return;
        if (player.fileBacked) {
            player.positionMicros = SonivoxBindings.nativePosition(player.handle);
        }
        player.playing = false;
    }

    synchronized long seek(int playerId, long positionMicros) {
        Player player = players.get(playerId);
        if (player == null || !player.fileBacked) return 0L;
        player.positionMicros = SonivoxBindings.nativeSeek(
                player.handle, Math.max(0L, positionMicros));
        player.completed = false;
        return player.positionMicros;
    }

    synchronized long position(int playerId) {
        Player player = players.get(playerId);
        if (player == null || !player.fileBacked) return 0L;
        player.positionMicros = SonivoxBindings.nativePosition(player.handle);
        return player.positionMicros;
    }

    synchronized void setRepeat(int playerId, int loopCount) {
        Player player = players.get(playerId);
        if (player == null || !player.fileBacked) return;
        int repeats = loopCount < 0 ? -1 : Math.max(0, loopCount - 1);
        SonivoxBindings.nativeSetRepeat(player.handle, repeats);
    }

    synchronized void setVolume(int playerId, int volume) {
        int clamped = Math.max(0, Math.min(100, volume));
        pendingVolumes.put(playerId, clamped);
        Player player = players.get(playerId);
        if (player != null) SonivoxBindings.nativeSetVolume(player.handle, clamped);
    }

    synchronized void setChannelVolume(int playerId, int channel, int volume) {
        midiEvent(playerId, 0xb0 | (channel & 15), 7, Math.max(0, Math.min(127, volume)));
    }

    synchronized void midiEvent(int playerId, int status, int data1, int data2) {
        Player player = players.get(playerId);
        if (player == null) {
            player = createPlayer(playerId);
            try {
                SonivoxBindings.nativeOpenMidiStream(player.handle);
                player.prepared = true;
            } catch (RuntimeException error) {
                removePlayer(playerId, player);
                throw error;
            }
        } else if (!player.prepared) {
            SonivoxBindings.nativeOpenMidiStream(player.handle);
            player.prepared = true;
        }
        SonivoxBindings.nativeMidiEvent(player.handle, status, data1, data2);
        player.playing = true;
        ensureOutput();
    }

    synchronized void stopOwner(int playerId) {
        Player player = players.get(playerId);
        if (player == null) return;
        if (!player.fileBacked) {
            try {
                for (int channel = 0; channel < 16; channel++) {
                    SonivoxBindings.nativeMidiEvent(
                            player.handle, 0xb0 | channel, 123, 0);
                }
            } catch (RuntimeException error) {
                Log.w(TAG, "Could not stop MIDIControl voices", error);
            }
        }
        player.playing = false;
    }

    synchronized void releaseOwner(int playerId) {
        releasePlayer(playerId);
        pendingVolumes.remove(playerId);
    }

    synchronized void setOutputEnabled(boolean enabled) {
        outputEnabled = enabled;
        if (enabled && hasPlayingPlayers()) ensureOutput();
    }

    synchronized void close() {
        if (closed) return;
        closed = true;
        for (Player player : players.values()) {
            player.playing = false;
            SonivoxBindings.nativeClosePlayer(player.handle);
        }
        players.clear();
        pendingVolumes.clear();
        if (bankHandle != 0L) {
            SonivoxBindings.nativeDestroyBank(bankHandle);
            bankHandle = 0L;
        }
        AudioTrack currentTrack = track;
        track = null;
        Thread currentWorker = worker;
        worker = null;
        if (currentTrack != null) {
            try { currentTrack.pause(); } catch (RuntimeException ignored) { }
            try { currentTrack.flush(); } catch (RuntimeException ignored) { }
            try { currentTrack.release(); } catch (RuntimeException ignored) { }
        }
        if (currentWorker != null && currentWorker != Thread.currentThread())
            currentWorker.interrupt();
    }

    private Player createPlayer(int playerId) {
        if (closed) throw new IllegalStateException("Sonivox synth is closed");
        ensureBank();
        long handle = SonivoxBindings.nativeCreatePlayer(bankHandle);
        if (handle == 0L) throw new IllegalStateException("Sonivox could not create a player");
        Player player = new Player(playerId, handle);
        Integer volume = pendingVolumes.get(playerId);
        if (volume != null) SonivoxBindings.nativeSetVolume(handle, volume);
        players.put(playerId, player);
        return player;
    }

    private void ensureBank() {
        if (bankHandle != 0L) return;
        if (soundBankPath != null) {
            File bank = new File(soundBankPath);
            if (!bank.isFile() || !bank.canRead())
                throw new IllegalStateException("Selected MIDI soundbank is missing or unreadable");
        }
        bankHandle = SonivoxBindings.nativeCreateBank(soundBankPath);
        if (bankHandle == 0L) throw new IllegalStateException("Sonivox could not load the MIDI soundbank");
    }

    private void releasePlayer(int playerId) {
        Player player = players.remove(playerId);
        if (player != null) {
            player.playing = false;
            SonivoxBindings.nativeClosePlayer(player.handle);
        }
    }

    private void removePlayer(int playerId, Player player) {
        if (players.get(playerId) == player) players.remove(playerId);
        player.playing = false;
        SonivoxBindings.nativeClosePlayer(player.handle);
    }

    private boolean hasPlayingPlayers() {
        for (Player player : players.values()) if (player.playing) return true;
        return false;
    }

    private void ensureOutput() {
        if (closed || (worker != null && worker.isAlive())) return;
        int minimum = AudioTrack.getMinBufferSize(SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT);
        int bufferBytes = Math.max(SAMPLE_RATE * 4 / 3,
                minimum > 0 ? minimum * 2 : SAMPLE_RATE * 4 / 3);
        AudioTrack created = new AudioTrack(AudioManager.STREAM_MUSIC, SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT,
                bufferBytes, AudioTrack.MODE_STREAM);
        if (created.getState() != AudioTrack.STATE_INITIALIZED) {
            created.release();
            throw new IllegalStateException("Sonivox AudioTrack failed to initialize");
        }
        created.play();
        track = created;
        worker = new Thread(this::render, "FreeJ2ME-Sonivox");
        worker.setPriority(Thread.NORM_PRIORITY + 2);
        worker.start();
    }

    private void render() {
        short[] mixed = new short[SAMPLES_PER_BLOCK];
        short[] block = new short[SAMPLES_PER_BLOCK];
        AudioTrack output;
        synchronized (this) { output = track; }
        int silentBlocks = 0;
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
            while (output != null && !Thread.currentThread().isInterrupted()) {
                Arrays.fill(mixed, (short)0);
                boolean activeFile = false;
                boolean audible = false;
                synchronized (this) {
                    if (closed || track != output) break;
                    for (Player player : players.values()) {
                        if (!player.playing) continue;
                        int generated;
                        try {
                            generated = SonivoxBindings.nativeRender(player.handle, block);
                        } catch (RuntimeException error) {
                            player.playing = false;
                            if (listener != null)
                                listener.onFailure(player.id, error.getMessage());
                            continue;
                        }
                        if (generated != FRAMES_PER_BLOCK) {
                            player.playing = false;
                            if (listener != null)
                                listener.onFailure(player.id, "Sonivox returned an incomplete audio block");
                            continue;
                        }
                        activeFile |= player.fileBacked;
                        boolean checkPcmLevel = !player.audiblePcmReported;
                        int blockPeak = 0;
                        for (int index = 0; index < SAMPLES_PER_BLOCK; index++) {
                            int blockSample = block[index];
                            if (checkPcmLevel)
                                blockPeak = Math.max(blockPeak, Math.abs(blockSample));
                            int sample = mixed[index] + block[index];
                            mixed[index] = (short)Math.max(Short.MIN_VALUE,
                                    Math.min(Short.MAX_VALUE, sample));
                            audible |= blockSample != 0;
                        }
                        if (checkPcmLevel) {
                            player.renderedBlocks++;
                            if (blockPeak > 0) {
                                player.audiblePcmReported = true;
                                if (listener != null)
                                    listener.onPcmStatus(player.id, true,
                                            player.renderedBlocks, blockPeak);
                            } else if (player.renderedBlocks >= SILENCE_BLOCK_LIMIT
                                    && !player.silentPcmReported) {
                                player.silentPcmReported = true;
                                if (listener != null)
                                    listener.onPcmStatus(player.id, false,
                                            player.renderedBlocks, 0);
                            }
                        }
                        if (player.fileBacked && SonivoxBindings.nativeIsFinished(player.handle)) {
                            player.playing = false;
                            player.completed = true;
                            player.positionMicros = SonivoxBindings.nativePosition(player.handle);
                            if (listener != null)
                                listener.onCompleted(player.id, player.positionMicros);
                        } else if (player.fileBacked) {
                            player.positionMicros = SonivoxBindings.nativePosition(player.handle);
                        }
                    }
                    if (!outputEnabled) Arrays.fill(mixed, (short)0);
                }
                if (audible || activeFile) silentBlocks = 0;
                else if (++silentBlocks > SILENCE_BLOCK_LIMIT) {
                    synchronized (this) {
                        for (Player player : players.values()) {
                            if (!player.fileBacked) player.playing = false;
                        }
                    }
                    break;
                }
                int offset = 0;
                while (offset < mixed.length) {
                    int written = output.write(mixed, offset, mixed.length - offset);
                    if (written <= 0) {
                        synchronized (this) {
                            for (Player player : players.values()) player.playing = false;
                        }
                        if (listener != null) listener.onFailure(-1,
                                "Sonivox AudioTrack write failed: " + written);
                        return;
                    }
                    offset += written;
                }
            }
        } catch (RuntimeException | LinkageError error) {
            synchronized (this) {
                for (Player player : players.values()) player.playing = false;
            }
            Log.e(TAG, "Sonivox output stopped", error);
            if (listener != null) listener.onFailure(-1, error.toString());
        } finally {
            boolean restart;
            synchronized (this) {
                if (track == output) track = null;
                if (worker == Thread.currentThread()) worker = null;
                restart = !closed && hasPlayingPlayers();
            }
            try { output.stop(); } catch (RuntimeException ignored) { }
            output.release();
            if (restart) {
                synchronized (this) {
                    if (worker == null && hasPlayingPlayers()) ensureOutput();
                }
            }
        }
    }

    private static final class Player {
        final int id;
        final long handle;
        boolean prepared;
        boolean fileBacked;
        boolean playing;
        boolean completed;
        long renderedBlocks;
        boolean audiblePcmReported;
        boolean silentPcmReported;
        long durationMicros = -1L;
        long positionMicros;

        Player(int id, long handle) {
            this.id = id;
            this.handle = handle;
        }
    }
}
