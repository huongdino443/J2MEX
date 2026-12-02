package org.recompile.freej2me.lite;

import java.nio.ByteBuffer;

final class NativeHost {
    static { System.loadLibrary("freej2me_host"); }
    static native ByteBuffer createSharedFramebuffer(int capacity);
    static native void releaseSharedFramebuffer();
    static native int launch(String home, String work, String cache, String classpath,
                             String log, String[] arguments);
}
