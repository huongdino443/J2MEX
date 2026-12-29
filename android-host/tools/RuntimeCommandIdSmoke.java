import org.recompile.freej2me.protocol.BluetoothProtocol;
import org.recompile.freej2me.protocol.FramebufferProtocol;
import org.recompile.freej2me.protocol.RuntimeHostProtocol;

/** Guards the shared Android-to-runtime command byte against cross-protocol collisions. */
public final class RuntimeCommandIdSmoke {
    private static final int[] COMMAND_IDS = {
            1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14,
            BluetoothProtocol.SET_SPEED,
            BluetoothProtocol.MEMORY_EDITOR_COMMAND,
            BluetoothProtocol.ENGINE_RESPONSE,
            BluetoothProtocol.ENGINE_EVENT,
            RuntimeHostProtocol.SET_RENDERING_ENABLED,
            RuntimeHostProtocol.REQUEST_HOTSPOT_MEMORY,
            FramebufferProtocol.FRAME_ACK_COMMAND,
            RuntimeHostProtocol.PHYSICAL_KEY_PRESSED,
            RuntimeHostProtocol.PHYSICAL_KEY_RELEASED
    };

    private static final String[] COMMAND_NAMES = {
            "key-down", "key-up", "pointer-down", "pointer-drag", "pointer-up",
            "text-update", "reserved-7", "text-cancel", "stop", "back",
            "native-ui", "text-submit", "audio-event", "refresh-rate",
            "set-speed", "memory-editor", "bluetooth-response", "bluetooth-event",
            "set-rendering", "request-hotspot-memory", "frame-ack",
            "physical-key-down", "physical-key-up"
    };

    public static void main(String[] args) {
        if (COMMAND_IDS.length != COMMAND_NAMES.length)
            throw new AssertionError("Command names and IDs differ in length");
        for (int i = 0; i < COMMAND_IDS.length; i++) {
            int id = COMMAND_IDS[i];
            if (id < 0 || id > 255)
                throw new AssertionError(COMMAND_NAMES[i] + " is not a command byte: " + id);
            for (int previous = 0; previous < i; previous++) {
                if (id == COMMAND_IDS[previous])
                    throw new AssertionError(COMMAND_NAMES[i] + " collides with "
                            + COMMAND_NAMES[previous] + " at command " + id);
            }
        }
        System.out.println("RuntimeCommandIdSmoke passed; all command bytes are unique");
    }
}
