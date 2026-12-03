package org.recompile.freej2me.protocol;

import java.nio.ByteOrder;
import java.nio.ByteBuffer;

/** Shared framebuffer bounds for the Android app and headless runtime bridge. */
public final class FramebufferProtocol {
    public static final int MAX_EDGE = 2000;
    public static final int MAX_BYTES = MAX_EDGE * MAX_EDGE * 4;
    /** Android-to-runtime command id; keep unique across all runtime command protocols. */
    public static final int FRAME_ACK_COMMAND = 23;
    /** Pixel words use little endian so Android can bulk-copy native ARGB int arrays. */
    public static final ByteOrder PIXEL_BYTE_ORDER = ByteOrder.LITTLE_ENDIAN;

    /** Returns the process-shared native framebuffer region registered by the Android host. */
    public static native ByteBuffer sharedBuffer();

    private FramebufferProtocol() { }
}
