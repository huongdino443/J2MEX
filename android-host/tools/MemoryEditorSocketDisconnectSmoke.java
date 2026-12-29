package javax.microedition.io;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import org.recompile.mobile.MemoryEditorGuard;

/** Verifies that opening the memory editor terminates an active external TCP transport. */
public final class MemoryEditorSocketDisconnectSmoke {
    public static void main(String[] args) throws Exception {
        InetAddress loopback = InetAddress.getByName("127.0.0.1");
        try (ServerSocket listener = new ServerSocket(0, 1, loopback);
             Socket client = new Socket(loopback, listener.getLocalPort());
             Socket peer = listener.accept()) {
            peer.setSoTimeout(3000);
            SocketConnectionImpl connection =
                    new SocketConnectionImpl(client, Connector.READ_WRITE);
            MemoryEditorGuard.resetSession();
            MemoryEditorGuard.registerConnection(
                    "socket://198.51.100.7:" + listener.getLocalPort(), connection);
            if (!MemoryEditorGuard.openEditor(true))
                throw new AssertionError("Confirmed memory editor failed to open");
            try {
                if (peer.getInputStream().read() != -1)
                    throw new AssertionError("Peer still received data after forced disconnect");
            } catch (SocketException expected) {
                // An immediate TCP reset is also a successful disconnect.
            } catch (IOException error) {
                throw new AssertionError("Unexpected error checking remote disconnect", error);
            }
        } finally {
            MemoryEditorGuard.resetSession();
        }
        System.out.println("MemoryEditorSocketDisconnectSmoke passed");
    }
}
