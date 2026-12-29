package org.recompile.android;

import java.awt.image.BufferedImage;
import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.Locale;
import java.util.concurrent.locks.LockSupport;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.MobilePlatform;
import org.recompile.mobile.RuntimeTiming;
import org.recompile.mobile.AudioBridge;
import org.recompile.mobile.AndroidFontBridge;
import org.recompile.mobile.ManagedMemoryEditor;
import org.recompile.mobile.MemoryEditorGuard;
import org.recompile.mobile.NetworkProxyConfig;
import org.recompile.mobile.RenderResolution;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.NativeUi;
import org.recompile.freej2me.protocol.NativeScreen;
import org.recompile.freej2me.protocol.FramebufferProtocol;
import org.recompile.freej2me.protocol.RuntimeHostProtocol;
import org.recompile.freej2me.protocol.BluetoothProtocol;
import org.recompile.freej2me.protocol.JarManifestReader;
import org.recompile.mobile.BluetoothBridge;
import org.recompile.mobile.BitmapUpscaling;

/** Java SE side. No desktop Window, Cacio, Android classes, or JAR-to-DEX. */
public final class HeadlessMain {
    private static DataOutputStream output;
    private static volatile boolean running = true;
    private static final AtomicBoolean exitRequested = new AtomicBoolean();
    private static final AtomicLong revision = new AtomicLong();
    private static volatile Thread frameWriterThread;
    private static volatile int acknowledgedFrameSequence;
    private static volatile int displayRefreshHz;
    private static final String TOUCH_INPUT_ARGUMENT = "--j2mex-touch-input=";
    private static final String UI_LANGUAGE_ARGUMENT = "--j2mex-ui-language=";
    private static final String MIDLET_CLASS_ARGUMENT = "--j2mex-midlet-class=";
    private static final String RENDER_PROFILE_ARGUMENT = "--j2mex-render-profile=";
    private static final String MEMORY_DIAGNOSTICS_ARGUMENT =
            "--j2mex-memory-diagnostics=";
    private static final String SHARED_STORAGE_ARGUMENT = "--j2mex-shared-storage=";
    private static final String NETWORK_PROXY_CONFIG_ARGUMENT =
            "--j2mex-network-proxy-config=";
    private static final String RENDER_SCALE_ARGUMENT = "--j2mex-render-scale=";
    private static final String BITMAP_UPSCALING_ARGUMENT = "--j2mex-bitmap-upscale=";
    private static final String SHARED_FRAMEBUFFER_ARGUMENT =
            "--j2mex-shared-framebuffer=";
    private static final String SEPARATE_PHYSICAL_KEYPAD_DIRECTIONS_ARGUMENT =
            "--j2mex-separate-physical-keypad-directions=";

    private static boolean parseTouchInputEnabled(String value) {
        if ("true".equalsIgnoreCase(value)) return true;
        if ("false".equalsIgnoreCase(value)) return false;
        throw new IllegalArgumentException("Invalid touch input setting: " + value);
    }

    private static boolean parseBooleanSetting(String value, String name) {
        if ("true".equalsIgnoreCase(value)) return true;
        if ("false".equalsIgnoreCase(value)) return false;
        throw new IllegalArgumentException("Invalid " + name + " setting: " + value);
    }

    private static void writeText(DataOutputStream stream, String text) throws IOException {
        byte[] bytes = (text == null ? "" : text).getBytes("UTF-8");
        if (bytes.length > 1048576) throw new IOException("Text input exceeds 1 MiB");
        stream.writeInt(bytes.length);
        stream.write(bytes);
    }
    private static String readText(DataInputStream stream) throws IOException {
        int length = stream.readInt();
        if (length < 0 || length > 1048576) throw new IOException("Invalid text input length");
        byte[] bytes = new byte[length];
        stream.readFully(bytes);
        return new String(bytes, "UTF-8");
    }

    private static synchronized void status(int type, String text) {
        System.out.println(text);
        if (output == null) return;
        try { output.writeInt(type); output.writeUTF(text); output.flush(); }
        catch (IOException e) { running = false; }
    }

    private static void reportHotSpotMemory(String phase) {
        Runtime memory = Runtime.getRuntime();
        long committed = memory.totalMemory();
        long used = committed - memory.freeMemory();
        status(2, String.format(Locale.US,
                "[hotspot-memory] phase=%s usedKb=%d committedKb=%d maxKb=%d",
                phase, used / 1024L, committed / 1024L, memory.maxMemory() / 1024L));
    }

    private static void replyHotSpotMemory() throws IOException {
        Runtime memory = Runtime.getRuntime();
        long used = Math.max(0L, memory.totalMemory() - memory.freeMemory());
        long maximum = memory.maxMemory();
        synchronized (HeadlessMain.class) {
            if (output == null || !running) return;
            output.writeInt(RuntimeHostProtocol.HOTSPOT_MEMORY_RESPONSE);
            output.writeLong(used);
            output.writeLong(maximum);
            output.flush();
        }
    }

    private static void sendVibrationRequest(long durationMillis, int strength) {
        synchronized (HeadlessMain.class) {
            if (output == null || !running) return;
            try {
                output.writeInt(RuntimeHostProtocol.VIBRATION_REQUEST);
                output.writeLong(durationMillis);
                output.writeInt(strength);
                output.flush();
            } catch (IOException error) {
                System.err.println("Could not send game vibration request: " + error);
            }
        }
    }

    private static void startHotSpotMemoryReporter() {
        Thread reporter = new Thread(() -> {
            while (running) {
                try {
                    Thread.sleep(60_000L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return;
                }
                if (running) reportHotSpotMemory("periodic");
            }
        }, "HotSpotMemoryReporter");
        reporter.setDaemon(true);
        reporter.start();
    }

    private static void memoryReply(int requestId, int operation,
            ManagedMemoryEditor.Result result) {
        synchronized (HeadlessMain.class) {
            if (output == null || !running) return;
            try {
                output.writeInt(BluetoothProtocol.MEMORY_EDITOR_REPLY);
                output.writeInt(requestId);
                output.writeInt(operation);
                output.writeBoolean(result.success);
                output.writeUTF(result.message == null ? "" : result.message);
                output.writeInt(result.total);
                output.writeInt(result.pageIndex);
                output.writeInt(result.pageCount);
                int count = Math.min(ManagedMemoryEditor.MAX_VISIBLE_RESULTS,
                        result.entries.size());
                output.writeInt(count);
                for (int index = 0; index < count; index++) {
                    ManagedMemoryEditor.Entry entry = result.entries.get(index);
                    output.writeInt(entry.id);
                    output.writeUTF(entry.type);
                    output.writeUTF(entry.value);
                    output.writeUTF(entry.location);
                    output.writeUTF(entry.referenceKind);
                    output.writeUTF(entry.originalValue);
                }
                output.flush();
            } catch (IOException error) {
                running = false;
            }
        }
    }

    public static String applyDeviceLocale(String localeTag) {
        String requested = localeTag == null ? "" : localeTag.trim();
        if (requested.isEmpty()) requested = Locale.getDefault().toLanguageTag();
        Locale locale = Locale.forLanguageTag(requested);
        if (locale.getLanguage().isEmpty())
            throw new IllegalArgumentException("Invalid device locale: " + requested);
        Locale.setDefault(locale);
        String resolved = locale.toLanguageTag();
        System.setProperty("microedition.locale", resolved);
        return resolved;
    }

    public static void main(String[] args) throws Exception {
        // jar URL, width, height, localhost port, token, RMS directory, audio cache,
        // refresh Hz, locale, required Android Paint port, optional legacy font paths,
        // and optional --j2mex-touch-input=, --j2mex-ui-language=,
        // --j2mex-midlet-class=, and runtime transport/settings flags.
        int launchArgumentCount = args.length;
        boolean touchInputEnabled = true;
        boolean separatePhysicalKeypadDirections = false;
        boolean renderProfileEnabled = false;
        boolean memoryDiagnosticsEnabled = false;
        boolean sharedFramebufferEnabled = false;
        int renderScale = RenderResolution.DEFAULT_SCALE;
        int bitmapUpscalingMode = BitmapUpscaling.NEAREST;
        String uiLanguage = "en";
        String selectedMidletClass = null;
        String sharedStoragePath = "";
        if (launchArgumentCount > 10
                && args[launchArgumentCount - 1]
                        .startsWith(SEPARATE_PHYSICAL_KEYPAD_DIRECTIONS_ARGUMENT)) {
            String value = args[launchArgumentCount - 1]
                    .substring(SEPARATE_PHYSICAL_KEYPAD_DIRECTIONS_ARGUMENT.length());
            separatePhysicalKeypadDirections = parseBooleanSetting(
                    value, "physical keypad separation");
            launchArgumentCount--;
        }
        if (launchArgumentCount > 10
                && args[launchArgumentCount - 1].startsWith(SHARED_FRAMEBUFFER_ARGUMENT)) {
            String value = args[launchArgumentCount - 1]
                    .substring(SHARED_FRAMEBUFFER_ARGUMENT.length());
            if (!"true".equalsIgnoreCase(value) && !"false".equalsIgnoreCase(value))
                throw new IllegalArgumentException("Invalid shared framebuffer setting: " + value);
            sharedFramebufferEnabled = Boolean.parseBoolean(value);
            launchArgumentCount--;
        }
        if (launchArgumentCount > 10
                && args[launchArgumentCount - 1].startsWith(BITMAP_UPSCALING_ARGUMENT)) {
            bitmapUpscalingMode = Integer.parseInt(args[launchArgumentCount - 1]
                    .substring(BITMAP_UPSCALING_ARGUMENT.length()));
            if (bitmapUpscalingMode < BitmapUpscaling.NEAREST
                    || bitmapUpscalingMode > BitmapUpscaling.XBR_LV3) {
                throw new IllegalArgumentException(
                        "Invalid bitmap upscaling setting: " + bitmapUpscalingMode);
            }
            launchArgumentCount--;
        }
        if (launchArgumentCount > 10
                && args[launchArgumentCount - 1].startsWith(RENDER_SCALE_ARGUMENT)) {
            renderScale = Integer.parseInt(args[launchArgumentCount - 1]
                    .substring(RENDER_SCALE_ARGUMENT.length()));
            launchArgumentCount--;
        }
        if (launchArgumentCount > 10
                && args[launchArgumentCount - 1]
                        .startsWith(NETWORK_PROXY_CONFIG_ARGUMENT)) {
            String path = args[launchArgumentCount - 1]
                    .substring(NETWORK_PROXY_CONFIG_ARGUMENT.length()).trim();
            if (path.isEmpty())
                throw new IllegalArgumentException("Network proxy config path is empty");
            System.setProperty("j2mex.network.proxy.config", path);
            launchArgumentCount--;
        }
        if (launchArgumentCount > 10
                && args[launchArgumentCount - 1].startsWith(SHARED_STORAGE_ARGUMENT)) {
            sharedStoragePath = args[launchArgumentCount - 1]
                    .substring(SHARED_STORAGE_ARGUMENT.length()).trim();
            launchArgumentCount--;
        }
        if (launchArgumentCount > 10
                && args[launchArgumentCount - 1].startsWith(MEMORY_DIAGNOSTICS_ARGUMENT)) {
            memoryDiagnosticsEnabled = Boolean.parseBoolean(
                    args[launchArgumentCount - 1]
                            .substring(MEMORY_DIAGNOSTICS_ARGUMENT.length()));
            launchArgumentCount--;
        }
        if (launchArgumentCount > 10
                && args[launchArgumentCount - 1].startsWith(RENDER_PROFILE_ARGUMENT)) {
            renderProfileEnabled = Boolean.parseBoolean(
                    args[launchArgumentCount - 1].substring(RENDER_PROFILE_ARGUMENT.length()));
            launchArgumentCount--;
        }
        if (launchArgumentCount > 10
                && args[launchArgumentCount - 1].startsWith(MIDLET_CLASS_ARGUMENT)) {
            selectedMidletClass = args[launchArgumentCount - 1]
                    .substring(MIDLET_CLASS_ARGUMENT.length()).trim();
            if (selectedMidletClass.isEmpty())
                throw new IllegalArgumentException("Selected MIDlet class is empty");
            launchArgumentCount--;
        }
        if (launchArgumentCount > 10
                && args[launchArgumentCount - 1].startsWith(UI_LANGUAGE_ARGUMENT)) {
            uiLanguage = args[launchArgumentCount - 1]
                    .substring(UI_LANGUAGE_ARGUMENT.length());
            launchArgumentCount--;
        }
        if (launchArgumentCount > 10
                && args[launchArgumentCount - 1].startsWith(TOUCH_INPUT_ARGUMENT)) {
            String value = args[launchArgumentCount - 1]
                    .substring(TOUCH_INPUT_ARGUMENT.length());
            touchInputEnabled = parseTouchInputEnabled(value);
            launchArgumentCount--;
        }
        if (args.length < 10 || launchArgumentCount > 13)
            throw new IllegalArgumentException("Expected ten to thirteen launch arguments, "
                    + "optionally followed by runtime settings and shared storage flags");
        NetworkProxyConfig.resetForRuntime();
        System.setProperty("j2mex.ui.language", "vi".equalsIgnoreCase(uiLanguage) ? "vi" : "en");
        RenderResolution.setEffectiveScale(renderScale);
        BitmapUpscaling.configure(bitmapUpscalingMode, renderScale);
        System.setProperty("j2mex.render.profile", Boolean.toString(renderProfileEnabled));
        Canvas.setPointerInputEnabled(touchInputEnabled);
        String deviceLocale = applyDeviceLocale(args.length >= 9
                ? args[8] : Locale.getDefault().toLanguageTag());
        String textEncoding = System.getProperty("file.encoding", "ISO-8859-1");
        System.setProperty("microedition.encoding", textEncoding);
        int androidFontPort = Integer.parseInt(args[9]);
        if (androidFontPort <= 0)
            throw new IOException("Android Paint/Canvas font bridge is required");
        AndroidFontBridge.connect(androidFontPort, args[4]);
        if (!AndroidFontBridge.isConnected())
            throw new IOException("Android Paint/Canvas font bridge did not connect");
        String systemFontPath = applySystemFontPath("freej2me.android.defaultFont",
                launchArgumentCount >= 11 ? args[10] : "");
        String fallbackFontPath = applySystemFontPath("freej2me.android.defaultFallbackFont",
                launchArgumentCount >= 12 ? args[11] : "");
        String monospaceFontPath = applySystemFontPath("freej2me.android.monospaceFont",
                launchArgumentCount >= 13 ? args[12] : "");
        int width = Integer.parseInt(args[1]), height = Integer.parseInt(args[2]);
        Font.configureScreenSize(width, height);
        IntBuffer sharedFramePixelsCandidate = null;
        Socket socket = new Socket(InetAddress.getByName("127.0.0.1"), Integer.parseInt(args[3]));
        socket.setTcpNoDelay(true);
        output = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream(), 65536));
        output.writeUTF(args[4]);
        output.flush();
        if (sharedFramebufferEnabled) {
            try {
                ByteBuffer sharedFrameBuffer = FramebufferProtocol.sharedBuffer();
                if (sharedFrameBuffer != null
                        && (long)width * height * 4L <= sharedFrameBuffer.capacity())
                    sharedFramePixelsCandidate = sharedFrameBuffer
                            .order(FramebufferProtocol.PIXEL_BYTE_ORDER).asIntBuffer();
            } catch (LinkageError | RuntimeException sharedBufferError) {
                System.err.println("Shared framebuffer unavailable; using socket frames: "
                        + sharedBufferError);
            }
        }
        final IntBuffer sharedFramePixels = sharedFramePixelsCandidate;
        status(2, "[frame-transport] mode="
                + (sharedFramePixels == null ? "socket" : "shared-native"));
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            error.printStackTrace();
            status(3, thread.getName() + ": " + error);
        });
        try {
            status(2, "Android device locale=" + deviceLocale);
            status(2, "MIDlet text encoding=" + System.getProperty("microedition.encoding")
                    + "; JVM default=" + System.getProperty("file.encoding"));
            status(2, "Android font route="
                    + (AndroidFontBridge.isConnected()
                            ? "Paint/Canvas direct; MIDP screen=" + width + "x" + height
                            : "Java2D/AWT; Android system font files"));
            status(2, "AWT font drawing disabled; Android Paint/Canvas handles MIDP text; "
                    + "FACE_MONOSPACE uses Typeface.MONOSPACE");
            status(2, "Java " + System.getProperty("java.version") + " connected; initializing headless FreeJ2ME");
            status(2, "MIDlet pointer input=" + (touchInputEnabled ? "enabled" : "disabled"));
            try (JarFile jar = new JarFile(new File(new URI(args[0])))) {
                Manifest manifest = JarManifestReader.read(jar);
                String midlet = manifest == null ? null : manifest.getMainAttributes().getValue("MIDlet-1");
                if (selectedMidletClass != null)
                    midlet = findMidletDescriptor(manifest, selectedMidletClass);
                if (midlet == null || midlet.split(",").length != 3)
                    throw new IOException(selectedMidletClass == null
                            ? "MIDlet-1 missing or invalid"
                            : "Selected MIDlet is not declared in the JAR manifest");
                String[] descriptorParts = midlet.split(",", -1);
                String resolvedClass = descriptorParts[2].trim();
                String className = resolvedClass.replace('.', '/') + ".class";
                if (jar.getJarEntry(className) == null) throw new IOException("Missing class " + className);
                if (selectedMidletClass == null) System.clearProperty("j2mex.midlet.class");
                else System.setProperty("j2mex.midlet.class", resolvedClass);
                status(2, "MIDlet manifest: " + midlet);
            }
            status(2, "Game render resolution=" + renderScale + "x");
            MobilePlatform platform = new MobilePlatform(width, height);
            platform.setSeparatePhysicalKeypadDirections(
                    separatePhysicalKeypadDirections);
            platform.dataPath = args[5] + File.separator;
            platform.sharedStoragePath = sharedStoragePath;
            Mobile.setPlatform(platform);
            platform.setVibrationHandler(new MobilePlatform.VibrationHandler() {
                @Override public void vibrate(long durationMillis, int strength) {
                    sendVibrationRequest(durationMillis, strength);
                }
                @Override public void stop() {
                    sendVibrationRequest(0L, 0);
                }
            });
            platform.setExternalUrlHandler(url -> {
                synchronized (HeadlessMain.class) {
                    if (output == null || !running)
                        throw new IOException("Android host is disconnected");
                    output.writeInt(RuntimeHostProtocol.EXTERNAL_URL_REQUEST);
                    output.writeUTF(url);
                    output.flush();
                }
            });
            RuntimeTiming.reset();
            MemoryEditorGuard.resetSession();
            displayRefreshHz = args.length >= 8 ? Integer.parseInt(args[7]) : 0;
            Canvas.setFrameRateLimit(Canvas.frameRateLimitForSpeed(
                    displayRefreshHz, RuntimeTiming.getSpeedPercent()));
            platform.setMidletExitHandler(() -> {
                if (!exitRequested.compareAndSet(false, true)) return;
                status(5, "MIDlet sent Destroyed Notification");
            });
            BluetoothBridge.setTransport((id, operation, flags, number, value, extra, payload) -> {
                synchronized (HeadlessMain.class) {
                    if (output == null || !running) throw new IOException("Bluetooth host disconnected");
                    output.writeInt(BluetoothProtocol.HOST_REQUEST);
                    output.writeInt(id);
                    output.writeInt(operation);
                    output.writeInt(flags);
                    output.writeInt(number);
                    output.writeUTF(value == null ? "" : value);
                    output.writeUTF(extra == null ? "" : extra);
                    byte[] data = payload == null ? new byte[0] : payload;
                    if (data.length > 1048576) throw new IOException("Bluetooth payload exceeds 1 MiB");
                    output.writeInt(data.length);
                    output.write(data);
                    output.flush();
                }
            });
            status(2, "[bluetooth] host transport registered; bridgeLoader="
                    + BluetoothBridge.class.getClassLoader());
            AudioBridge.configure(new File(args[6]), new AudioBridge.Transport() {
                public void send(int action, int playerId, String text, String extra,
                        long value, int number, int flags) throws IOException {
                    synchronized (HeadlessMain.class) {
                        if (output == null || !running) throw new IOException("Audio host disconnected");
                        System.out.println("[audio-host] request action=" + action + " player=" + playerId
                                + " number=" + number + " flags=" + flags);
                        output.writeInt(8);
                        output.writeInt(action);
                        output.writeInt(playerId);
                        output.writeUTF(text == null ? "" : text);
                        output.writeUTF(extra == null ? "" : extra);
                        output.writeLong(value);
                        output.writeInt(number);
                        output.writeInt(flags);
                        output.flush();
                    }
                }
            });
            platform.setPainter(() -> {
                revision.incrementAndGet();
                Thread writer = frameWriterThread;
                if (writer != null) LockSupport.unpark(writer);
            });
            platform.setTextInputHandler(new MobilePlatform.TextInputHandler() {
                public void request(int requestId, String title, String value, int maxSize, int constraints) {
                    request(requestId, title, value, maxSize, constraints,
                            new String[0], new int[0], -1);
                }
                public void request(int requestId, String title, String value, int maxSize, int constraints,
                        String[] commands, int defaultCommand) {
                    int[] commandTypes = new int[commands.length];
                    java.util.Arrays.fill(commandTypes, -1);
                    request(requestId, title, value, maxSize, constraints, commands, commandTypes, defaultCommand);
                }
                public void request(int requestId, String title, String value, int maxSize, int constraints,
                        String[] commands, int[] commandTypes, int defaultCommand) {
                    synchronized (HeadlessMain.class) {
                        try {
                            output.writeInt(4);
                            output.writeInt(requestId);
                            output.writeUTF(title == null ? "" : title);
                            writeText(output, value);
                            output.writeInt(maxSize);
                            output.writeInt(constraints);
                            output.writeInt(commands.length);
                            for (String command : commands) output.writeUTF(command == null ? "" : command);
                            output.writeInt(commands.length);
                            for (int i = 0; i < commands.length; i++)
                                output.writeInt(commandTypes != null && i < commandTypes.length ? commandTypes[i] : -1);
                            output.writeInt(defaultCommand);
                            output.flush();
                        } catch (IOException error) { running = false; }
                    }
                }
                public void dismiss() {
                    synchronized (HeadlessMain.class) {
                        try { output.writeInt(6); output.flush(); }
                        catch (IOException error) { running = false; }
                    }
                }
            });
            NativeUi.setPresenter(screen -> {
                synchronized (HeadlessMain.class) {
                    try {
                        output.writeInt(7);
                        screen.write(output);
                        output.flush();
                    } catch (IOException error) {
                        running = false;
                        throw new IllegalStateException("Native LCDUI transport failed", error);
                    }
                }
            });

            Thread frames = new Thread(() -> {
                long sent = 0;
                int[] pixels = null;
                byte[] bytes = null;
                IntBuffer frameBuffer = null;
                int frameSequence = 0;
                long sampleFrames = 0, lastSentAt = 0, lastFrameStatsLogAt = 0;
                long gapTotal = 0, gapMax = 0;
                long snapshotTotal = 0, snapshotMax = 0, encodeTotal = 0, encodeMax = 0;
                long socketTotal = 0, socketMax = 0, ackTotal = 0, ackMax = 0;
                long coalescedRevisions = 0;
                try {
                    while (running) {
                        long current = revision.get();
                        if (current == sent) {
                            LockSupport.park();
                            continue;
                        }
                        long frameStartedAt = System.nanoTime();
                        if (current != sent) {
                            long snapshotStartedAt = System.nanoTime();
                            int w, h;
                            synchronized (platform) {
                                BufferedImage lcd = platform.getLCD();
                                w = platform.getFramebufferWidth();
                                h = platform.getFramebufferHeight();
                                if (w < 1 || h < 1
                                        || w > FramebufferProtocol.MAX_EDGE
                                        || h > FramebufferProtocol.MAX_EDGE)
                                    throw new IOException("Invalid framebuffer " + w + "x" + h
                                            + " (maximum " + FramebufferProtocol.MAX_EDGE
                                            + " px per edge)");
                                if (sharedFramePixels != null
                                        && (long)w * h > sharedFramePixels.capacity())
                                    throw new IOException("Framebuffer exceeds shared region: "
                                            + w + "x" + h);
                                if (sharedFramePixels == null) {
                                    if (pixels == null || pixels.length != w * h) {
                                        pixels = new int[w * h];
                                        bytes = new byte[w * h * 4];
                                        frameBuffer = ByteBuffer.wrap(bytes)
                                                .order(FramebufferProtocol.PIXEL_BYTE_ORDER)
                                                .asIntBuffer();
                                    }
                                    platform.copyFrameTo(pixels);
                                } else {
                                    sharedFramePixels.clear();
                                    platform.copyFrameTo(sharedFramePixels);
                                }
                            }
                            long snapshotFinishedAt = System.nanoTime();
                            if (sharedFramePixels == null) {
                                frameBuffer.clear();
                                frameBuffer.put(pixels);
                            }
                            long encodeFinishedAt = System.nanoTime();
                            long previousSentRevision = sent;
                            if (sharedFramePixels != null) {
                                frameSequence++;
                                if (frameSequence <= 0) frameSequence = 1;
                            }
                            synchronized (HeadlessMain.class) {
                                output.writeInt(1); output.writeInt(w); output.writeInt(h);
                                if (sharedFramePixels != null) output.writeInt(frameSequence);
                                else output.write(bytes);
                                output.flush();
                            }
                            sent = current;
                            long headerSentAt = System.nanoTime();
                            long sendFinishedAt = headerSentAt;
                            if (sharedFramePixels != null) {
                                while (running && acknowledgedFrameSequence != frameSequence)
                                    LockSupport.parkNanos(500_000L);
                                sendFinishedAt = System.nanoTime();
                                long ackWait = sendFinishedAt - headerSentAt;
                                ackTotal += ackWait;
                                ackMax = Math.max(ackMax, ackWait);
                            }
                            if (lastSentAt != 0) {
                                long gap = sendFinishedAt - lastSentAt;
                                gapTotal += gap;
                                gapMax = Math.max(gapMax, gap);
                            }
                            lastSentAt = sendFinishedAt;
                            snapshotTotal += snapshotFinishedAt - snapshotStartedAt;
                            snapshotMax = Math.max(snapshotMax, snapshotFinishedAt - snapshotStartedAt);
                            encodeTotal += encodeFinishedAt - snapshotFinishedAt;
                            encodeMax = Math.max(encodeMax, encodeFinishedAt - snapshotFinishedAt);
                            socketTotal += headerSentAt - encodeFinishedAt;
                            socketMax = Math.max(socketMax, headerSentAt - encodeFinishedAt);
                            coalescedRevisions += Math.max(0L, current - previousSentRevision - 1L);
                            sampleFrames++;
                            if (sampleFrames >= 300) {
                                long expectedFrameNs = 1_000_000_000L
                                        / (displayRefreshHz > 0 ? displayRefreshHz : 60);
                                boolean slowFramePath = gapMax > expectedFrameNs * 3
                                        || snapshotMax > 10_000_000L
                                        || encodeMax > 10_000_000L
                                        || socketMax > 20_000_000L
                                        || ackMax > 20_000_000L;
                                long now = System.nanoTime();
                                if (slowFramePath && (lastFrameStatsLogAt == 0
                                        || now - lastFrameStatsLogAt >= 15_000_000_000L)) {
                                    status(2, String.format(Locale.US,
                                            "[frame-host] slow window sent=%d gapAvg/Max=%.2f/%.2fms " +
                                            "snapshotAvg/Max=%.2f/%.2fms encodeAvg/Max=%.2f/%.2fms " +
                                            "socketAvg/Max=%.2f/%.2fms ackAvg/Max=%.2f/%.2fms " +
                                            "coalesced=%d",
                                            sampleFrames,
                                            gapTotal / ((sampleFrames - 1) * 1_000_000.0),
                                            gapMax / 1_000_000.0,
                                            snapshotTotal / (sampleFrames * 1_000_000.0),
                                            snapshotMax / 1_000_000.0,
                                            encodeTotal / (sampleFrames * 1_000_000.0),
                                            encodeMax / 1_000_000.0,
                                            socketTotal / (sampleFrames * 1_000_000.0),
                                            socketMax / 1_000_000.0,
                                            ackTotal / (sampleFrames * 1_000_000.0),
                                            ackMax / 1_000_000.0, coalescedRevisions));
                                    lastFrameStatsLogAt = now;
                                }
                                sampleFrames = gapTotal = gapMax = snapshotTotal = snapshotMax = 0;
                                encodeTotal = encodeMax = socketTotal = socketMax = 0;
                                ackTotal = ackMax = coalescedRevisions = 0;
                            }
                        }
                    }
                } catch (Throwable error) {
                    error.printStackTrace();
                    status(3, "Framebuffer: " + error);
                    running = false;
                }
            }, "FramebufferWriter");
            frameWriterThread = frames;
            frames.setDaemon(true);
            frames.start();

            System.setProperty("freej2me.startup.diagnostics", "true");
            if (!platform.loadJar(args[0])) throw new IOException("FreeJ2ME could not load MIDlet JAR");
            boolean traceBounceTales = platform.loader != null
                    && platform.loader.name != null
                    && platform.loader.name.startsWith("Bounce Tales");
            System.setProperty("freej2me.traceCaughtMidletExceptions",
                    Boolean.toString(traceBounceTales));
            if (traceBounceTales) {
                System.out.println("[BounceTalesDiag] caught-exception tracing enabled for "
                        + platform.loader.name);
                Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
                    System.out.println("[BounceTalesDiag] uncaught thread=" + thread.getName());
                    error.printStackTrace(System.out);
                });
                Runtime.getRuntime().addShutdownHook(new Thread(() ->
                        System.out.println("[BounceTalesDiag] JVM shutdown hook reached"),
                        "BounceTalesDiagnosticShutdown"));
            }
            ManagedMemoryEditor memoryEditor = new ManagedMemoryEditor(platform.loader);
            platform.loader.logNinjaSchoolStartupDiagnostics();
            if (memoryDiagnosticsEnabled) {
                reportHotSpotMemory("post-jar-load");
                startHotSpotMemoryReporter();
            }
            status(2, "JAR loaded; invoking MIDlet.startApp()");
            new Thread(platform::runJar, "MIDletStarter").start();
            DataInputStream input = new DataInputStream(socket.getInputStream());
            AtomicBoolean pointerFailureReported = new AtomicBoolean();
            while (running) {
                int command = input.readUnsignedByte();
                if (command == 9) break;
                if (command == 1 || command == 2
                        || command == RuntimeHostProtocol.PHYSICAL_KEY_PRESSED
                        || command == RuntimeHostProtocol.PHYSICAL_KEY_RELEASED) {
                    final int inputCommand = command;
                    int key = input.readInt();
                    AudioBridge.dispatchCallback(() -> {
                        if (Mobile.getDisplay() != null && Mobile.getDisplay().getCurrent() != null) {
                            boolean physicalInput = inputCommand
                                    == RuntimeHostProtocol.PHYSICAL_KEY_PRESSED
                                    || inputCommand
                                            == RuntimeHostProtocol.PHYSICAL_KEY_RELEASED;
                            boolean down = inputCommand == 1
                                    || inputCommand
                                            == RuntimeHostProtocol.PHYSICAL_KEY_PRESSED;
                            if (down) platform.keyPressed(key, physicalInput);
                            else platform.keyReleased(key, physicalInput);
                        }
                    });
                } else if (command >= 3 && command <= 5) {
                    int x = input.readInt(), y = input.readInt();
                    AudioBridge.dispatchCallback(() -> {
                    if (Mobile.getDisplay() != null && Mobile.getDisplay().getCurrent() != null) {
                        long dispatchStartedAt = System.nanoTime();
                        String action = command == 3 ? "pointer-down"
                                : command == 4 ? "pointer-drag" : "pointer-up";
                        System.out.println("[midlet-input] dispatch " + action + " x=" + x + " y=" + y);
                        try {
                            if (command == 3) platform.pointerPressed(x, y);
                            else if (command == 4) platform.pointerDragged(x, y);
                            else platform.pointerReleased(x, y);
                            System.out.println("[midlet-input] complete " + action + " x=" + x + " y=" + y
                                    + " duration-us=" + ((System.nanoTime() - dispatchStartedAt) / 1000L));
                        } catch (RuntimeException inputFailure) {
                            // A broken MIDlet pointer callback must not kill the engine event pump.
                            if (pointerFailureReported.compareAndSet(false, true)) {
                                System.err.println("MIDlet pointer callback failed; input event ignored");
                                inputFailure.printStackTrace();
                            }
                        }
                    }
                    });
                } else if (command == 6) {
                    int requestId = input.readInt();
                    platform.updateTextInput(requestId, readText(input));
                } else if (command == 12) {
                    int requestId = input.readInt();
                    String text = readText(input);
                    platform.submitTextInput(requestId, text, input.readInt());
                } else if (command == 8) {
                    platform.cancelTextInput(input.readInt());
                } else if (command == 10) {
                    if (!platform.handleBackPressed()) status(5, "Back requests exit");
                } else if (command == 11) {
                    NativeUi.apply(NativeScreen.readEvent(input));
                } else if (command == 13) {
                    AudioBridge.dispatchEvent(input.readInt(), input.readInt(), input.readLong(), input.readUTF());
                } else if (command == 14) {
                    displayRefreshHz = input.readInt();
                    Canvas.setFrameRateLimit(Canvas.frameRateLimitForSpeed(
                            displayRefreshHz, RuntimeTiming.getSpeedPercent()));
                } else if (command == FramebufferProtocol.FRAME_ACK_COMMAND) {
                    acknowledgedFrameSequence = input.readInt();
                    Thread writer = frameWriterThread;
                    if (writer != null) LockSupport.unpark(writer);
                } else if (command == RuntimeHostProtocol.SET_RENDERING_ENABLED) {
                    boolean enabled = input.readInt() != 0;
                    MobilePlatform.setRenderingEnabled(enabled);
                    NativeUi.setPresentationEnabled(enabled);
                    if (enabled) {
                        javax.microedition.lcdui.Display display = Mobile.getDisplay();
                        javax.microedition.lcdui.Displayable current =
                                display == null ? null : display.getCurrent();
                        if (current instanceof Canvas) ((Canvas) current).repaint();
                        else if (current != null) NativeUi.present(current);
                    }
                } else if (command == RuntimeHostProtocol.REQUEST_HOTSPOT_MEMORY) {
                    replyHotSpotMemory();
                } else if (command == BluetoothProtocol.SET_SPEED) {
                    int speedPercent = input.readInt();
                    RuntimeTiming.setSpeedPercent(speedPercent);
                    Canvas.setFrameRateLimit(Canvas.frameRateLimitForSpeed(
                            displayRefreshHz, speedPercent));
                } else if (command == BluetoothProtocol.MEMORY_EDITOR_COMMAND) {
                    int operation = input.readInt();
                    boolean confirmationAccepted = operation == 0 && input.readBoolean();
                    int requestId = input.readInt();
                    String query = input.readUTF();
                    int candidateId = input.readInt();
                    String newValue = input.readUTF();
                    String typeFilter = input.readUTF();
                    int pageIndex = input.readInt();
                    int selectedCount = input.readInt();
                    if (selectedCount < 0
                            || selectedCount > ManagedMemoryEditor.MAX_BATCH_EDIT_VALUES)
                        throw new IOException("Invalid memory-editor selection count");
                    int[] selectedIds = new int[selectedCount];
                    for (int index = 0; index < selectedCount; index++)
                        selectedIds[index] = input.readInt();
                    ManagedMemoryEditor.Result result;
                    if (operation == 0) {
                        if (!confirmationAccepted) {
                            result = ManagedMemoryEditor.notice(false,
                                    "Hãy xác nhận điều kiện sử dụng trình sửa bộ nhớ.");
                        } else if (MemoryEditorGuard.openEditor(confirmationAccepted)) {
                            result = ManagedMemoryEditor.notice(true, "");
                        } else {
                            result = ManagedMemoryEditor.notice(false,
                                    "Game đang bắt đầu kết nối mạng bên ngoài. Hãy thử lại sau.");
                        }
                    } else if (operation == 1 || operation == 2) {
                        result = MemoryEditorGuard.isEditorOpen()
                                ? memoryEditor.search(query, operation == 2,
                                        typeFilter, pageIndex)
                                : ManagedMemoryEditor.notice(false,
                                        "Trình sửa bộ nhớ phải được mở trước.");
                    } else if (operation == 3) {
                        result = MemoryEditorGuard.isEditorOpen()
                                ? memoryEditor.edit(candidateId, newValue)
                                : ManagedMemoryEditor.notice(false,
                                        "Trình sửa bộ nhớ phải được mở trước.");
                    } else if (operation == 5) {
                        result = MemoryEditorGuard.isEditorOpen()
                                ? memoryEditor.page(pageIndex, typeFilter)
                                : ManagedMemoryEditor.notice(false,
                                        "Trình sửa bộ nhớ phải được mở trước.");
                    } else if (operation == 6) {
                        result = MemoryEditorGuard.isEditorOpen()
                                ? memoryEditor.editAll(selectedIds, newValue)
                                : ManagedMemoryEditor.notice(false,
                                        "Trình sửa bộ nhớ phải được mở trước.");
                    } else if (operation == BluetoothProtocol.MEMORY_EDITOR_HISTORY_PAGE) {
                        result = MemoryEditorGuard.isEditorOpen()
                                ? memoryEditor.historyPage(pageIndex)
                                : ManagedMemoryEditor.notice(false,
                                        "Trình sửa bộ nhớ phải được mở trước.");
                    } else if (operation == BluetoothProtocol.MEMORY_EDITOR_HISTORY_EDIT_ALL) {
                        result = MemoryEditorGuard.isEditorOpen()
                                ? memoryEditor.editHistoryAll(selectedIds, newValue)
                                : ManagedMemoryEditor.notice(false,
                                        "Trình sửa bộ nhớ phải được mở trước.");
                    } else if (operation == 4) {
                        MemoryEditorGuard.closeEditor();
                        result = ManagedMemoryEditor.notice(true, "");
                    } else {
                        result = ManagedMemoryEditor.notice(false,
                                "Không xác định thao tác trình sửa bộ nhớ.");
                    }
                    memoryReply(requestId, operation, result);
                } else if (command == BluetoothProtocol.ENGINE_RESPONSE) {
                    int requestId = input.readInt();
                    boolean accepted = input.readBoolean();
                    int number = input.readInt();
                    String detail = input.readUTF();
                    int length = input.readInt();
                    if (length < 0 || length > 1048576) throw new IOException("Invalid Bluetooth response length");
                    byte[] data = new byte[length];
                    input.readFully(data);
                    BluetoothBridge.complete(requestId, accepted, number, detail, data);
                } else if (command == BluetoothProtocol.ENGINE_EVENT) {
                    int event = input.readInt();
                    String address = input.readUTF();
                    String name = input.readUTF();
                    int deviceClass = input.readInt();
                    int result = input.readInt();
                    BluetoothBridge.dispatchEvent(event, address, name, deviceClass, result);
                } else throw new IOException("Unknown command " + command);
            }
        } catch (Throwable error) {
            error.printStackTrace();
            status(3, "Engine: " + error);
        } finally {
            AndroidFontBridge.close();
            AudioBridge.closeAll();
            running = false;
            socket.close();
        }
        System.out.println("[engine-shutdown] Java command loop ended; requesting System.exit(0)");
        System.exit(0);
    }

    private static String findMidletDescriptor(Manifest manifest, String className) {
        if (manifest == null || manifest.getMainAttributes() == null) return null;
        for (int index = 1; index <= 255; index++) {
            String descriptor = manifest.getMainAttributes().getValue("MIDlet-" + index);
            if (descriptor == null) continue;
            String[] parts = descriptor.split(",", -1);
            if (parts.length == 3 && className.equals(parts[2].trim())) return descriptor;
        }
        return null;
    }

    private static String applySystemFontPath(String property, String rawPath)
            throws IOException {
        String path = rawPath == null ? "" : rawPath.trim();
        if (path.isEmpty()) {
            System.clearProperty(property);
            return "";
        }
        File fontFile = new File(path);
        if (!fontFile.isFile() || !fontFile.canRead())
            throw new IOException("Android system font is not readable: " + path);
        String canonicalPath = fontFile.getCanonicalPath();
        System.setProperty(property, canonicalPath);
        return canonicalPath;
    }

    private static String fontFileName(String path) {
        return path == null || path.isEmpty() ? "not provided" : new File(path).getName();
    }
}
