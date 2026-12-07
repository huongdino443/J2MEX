package org.recompile.freej2me.lite.audio;

/** JNI surface for the Sonivox MIDI synthesizer bundled with the Android host. */
final class SonivoxBindings {
    static {
        System.loadLibrary("freej2me_host");
    }

    private SonivoxBindings() { }

    static native long nativeCreateBank(String path);
    static native void nativeDestroyBank(long handle);
    static native long nativeCreatePlayer(long bankHandle);
    static native long nativeOpenFile(long playerHandle, String path);
    static native void nativeOpenMidiStream(long playerHandle);
    static native void nativeMidiEvent(
            long playerHandle, int status, int data1, int data2);
    static native int nativeRender(long playerHandle, short[] output);
    static native long nativePosition(long playerHandle);
    static native long nativeSeek(long playerHandle, long microseconds);
    static native void nativeSetRepeat(long playerHandle, int repeats);
    static native void nativeSetVolume(long playerHandle, int volume);
    static native boolean nativeIsFinished(long playerHandle);
    static native void nativeClosePlayer(long playerHandle);
}
