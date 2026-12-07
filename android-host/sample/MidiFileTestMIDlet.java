import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Form;
import javax.microedition.lcdui.StringItem;
import javax.microedition.media.Manager;
import javax.microedition.media.Player;
import javax.microedition.media.PlayerListener;
import javax.microedition.midlet.MIDlet;

/** Exercises normal MIDI-file playback instead of manually scheduling MIDIControl events. */
public final class MidiFileTestMIDlet extends MIDlet
        implements CommandListener, PlayerListener {
    private Display display;
    private Form form;
    private StringItem status;
    private Player player;
    private volatile boolean destroyed;
    private volatile boolean loading;

    private final Command playCommand = new Command("Play", Command.OK, 1);
    private final Command pauseCommand = new Command("Pause", Command.STOP, 2);
    private final Command exitCommand = new Command("Exit", Command.EXIT, 3);

    protected void startApp() {
        display = Display.getDisplay(this);
        if (form == null) {
            form = new Form("MIDI Soundbank Test");
            form.append(new StringItem(null,
                    "This test opens title.mid as audio/midi and uses the normal "
                    + "Player controls with J2MEX's selected MIDI soundbank."));
            status = new StringItem("Status: ", "Loading bundled MIDI...");
            form.append(status);
            form.addCommand(playCommand);
            form.addCommand(pauseCommand);
            form.addCommand(exitCommand);
            form.setCommandListener(this);
        }
        display.setCurrent(form);
        loadIfNeeded();
    }

    protected void pauseApp() { }

    protected void destroyApp(boolean unconditional) {
        destroyed = true;
        Player current = player;
        player = null;
        if (current != null) {
            current.removePlayerListener(this);
            current.close();
        }
    }

    public void commandAction(Command command, javax.microedition.lcdui.Displayable screen) {
        if (command == exitCommand) {
            destroyApp(true);
            notifyDestroyed();
        } else if (command == playCommand) {
            Player current = player;
            if (current == null) {
                setStatus(loading ? "Still loading..." : "MIDI is not ready.");
                return;
            }
            try {
                current.start();
                setStatus("Playing MIDI file...");
            } catch (IllegalStateException error) {
                setStatus("Could not start playback: " + error.getClass().getName());
            }
        } else if (command == pauseCommand) {
            Player current = player;
            if (current == null) return;
            try {
                current.stop();
                setStatus("Paused at " + formatTime(current.getMediaTime() / 1000L));
            } catch (IllegalStateException error) {
                setStatus("Could not pause: " + error.getClass().getName());
            }
        }
    }

    public void playerUpdate(Player source, String event, Object eventData) {
        if (source != player || destroyed) return;
        if (PlayerListener.END_OF_MEDIA.equals(event)) {
            setStatus("Finished. Press Play to restart.");
        } else if (PlayerListener.ERROR.equals(event)) {
            setStatus("Playback error: " + String.valueOf(eventData));
        } else if (PlayerListener.STARTED.equals(event)) {
            setStatus("Playing MIDI file...");
        } else if (PlayerListener.STOPPED.equals(event)) {
            setStatus("Paused at " + formatTime(source.getMediaTime() / 1000L));
        }
    }

    private void loadIfNeeded() {
        if (loading || player != null) return;
        loading = true;
        setStatus("Preparing MIDI file...");
        Thread loader = new Thread(() -> {
            Player prepared = null;
            try {
                java.io.InputStream input = getClass().getResourceAsStream("/title.mid");
                if (input == null) throw new java.io.IOException("title.mid is missing");
                try {
                    prepared = Manager.createPlayer(input, "audio/midi");
                } finally {
                    input.close();
                }
                prepared.addPlayerListener(this);
                prepared.realize();
                prepared.prefetch();
                final Player ready = prepared;
                prepared = null;
                player = ready;
                long duration = ready.getDuration();
                setStatus("Ready: " + (duration < 0
                        ? "duration unknown" : formatTime(duration / 1000L))
                        + ". Press Play.");
            } catch (Exception error) {
                setStatus("Load failed: " + error.getClass().getName()
                        + (error.getMessage() == null ? "" : " - " + error.getMessage()));
            } finally {
                if (prepared != null) prepared.close();
                loading = false;
            }
        }, "MidiSoundbankTestLoader");
        loader.start();
    }

    private void setStatus(final String message) {
        final Display activeDisplay = display;
        if (activeDisplay == null || status == null || destroyed) return;
        activeDisplay.callSerially(() -> {
            if (!destroyed && status != null) status.setText(message);
        });
    }

    private static String formatTime(long millis) {
        long totalSeconds = Math.max(0L, millis) / 1000L;
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;
        return (minutes < 10 ? "0" : "") + minutes + ":"
                + (seconds < 10 ? "0" : "") + seconds;
    }
}
