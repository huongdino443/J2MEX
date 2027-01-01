package org.recompile.freej2me.lite;

import android.app.*;
import android.bluetooth.*;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.StateListDrawable;
import android.hardware.display.DisplayManager;
import android.view.InputDevice;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.method.LinkMovementMethod;
import android.text.util.Linkify;
import android.util.SparseIntArray;
import android.view.*;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.recompile.freej2me.protocol.NativeScreen;
import org.recompile.freej2me.protocol.FramebufferProtocol;
import org.recompile.freej2me.protocol.BluetoothProtocol;
import org.recompile.freej2me.protocol.AudioProtocol;
import org.recompile.freej2me.protocol.RuntimeHostProtocol;
import eightbitlab.com.blurview.BlurView;
import eightbitlab.com.blurview.BlurTarget;
import org.recompile.freej2me.lite.nativeui.NativeLcdUiView;
import org.recompile.freej2me.lite.nativeui.NativeTextFieldStyle;
import org.recompile.freej2me.lite.nativeui.NativeTextInputView;
import org.recompile.freej2me.lite.nativeui.NativeOverlays;
import org.recompile.freej2me.lite.audio.AndroidAudioController;

public class RuntimeActivity extends LocalizedActivity {
    private static final int REQUEST_BACKGROUND_NOTIFICATIONS = 79;
    private static final int REQUEST_BACKGROUND_SETTINGS_NOTIFICATIONS = 80;
    static final String EXTRA_LAUNCH_REQUEST_UPTIME =
            "org.recompile.freej2me.lite.LAUNCH_REQUEST_UPTIME";

    private static final int UI_BACKGROUND = Color.rgb(14, 24, 38);
    private static final int UI_SURFACE = Color.rgb(25, 36, 52);
    private static final int COLOR_NEUMORPHIC_FACE = 0xFF172235;
    private static final int COLOR_NEUMORPHIC_SELECTED = 0xFF24344B;
    private static final int COLOR_NEUMORPHIC_LIGHT = 0xFF263144;
    private static final int COLOR_NEUMORPHIC_DARK = 0xFF070C13;
    private static final int UI_TEXT = Color.rgb(232, 239, 247);
    private static final int UI_MUTED = 0x80FFFFFF;
    private static final int UI_CONTROL_MUTED = Color.rgb(157, 170, 187);
    private static final int UI_DESCRIPTION = 0x80FFFFFF;
    private static final int UI_ACCENT = Color.rgb(185, 195, 255);
    private static final int UI_FOCUS_ACCENT = 0xFF8797EF;
    private static final int EDGE_PANEL_COLOR = AppPopupStyle.SURFACE;
    private static final int EDGE_PANEL_STROKE_COLOR = AppPopupStyle.OUTLINE;
    private static final float RUNTIME_POPUP_DIM_AMOUNT = 0.50f;
    private static final int MEMORY_MODE_TABS_RADIUS_DP = 8;
    private static final int MEMORY_MODE_TABS_GLASS_RADIUS_DP = 12;
    private static final int MEMORY_MODE_TABS_INSET_DP = 3;
    private static final int MEMORY_GLASS_STATIC_FILL = 0x1FFFFFFF;
    private static final int COLOR_MEMORY_ROW_SELECTED = 0xFF1F2A3D;
    private static final int DIALOG_ROW_COLOR = UI_SURFACE;
    private static final int DIALOG_ROW_STROKE_COLOR = 0x33455770;
    private static final int REQUEST_BT_PERMISSIONS = 7101;
    private static final int REQUEST_BT_ENABLE = 7102;
    private static final int REQUEST_BT_DISCOVERABLE = 7103;
    private static final int DEFAULT_DISCOVERABLE_SECONDS = 300;
    private static final int FONT_METRICS_MAGIC = 0x4A324D46;
    private static final int FONT_METRICS_VERSION = 1;
    private static final int FONT_METRICS_FAMILIES = 3;
    private static final int FONT_METRICS_STYLES = 4;
    private static final int FONT_METRICS_CHARACTERS = 65536;
    private static final int FONT_METRICS_CHUNK_SIZE = 1024;
    private static final int MAX_CONTROLLER_INPUT_TRACE_EVENTS = 256;
    private static final long ANALOG_DPAD_DUPLICATE_GRACE_MS = 300L;
    private static final int[] EMULATION_SPEED_PRESETS = {
            25, 50, 75, 100, 125, 150, 200, 300, 400, 600, 800, 1000,
            1200, 1500, BluetoothProtocol.MAX_EMULATION_SPEED_PERCENT
    };
    private static final String FONT_MATCH_PROBE =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789 .,:;!?+-_()[]{}";

    private static final class TypefaceFontMatch {
        final String path;
        final double score;
        TypefaceFontMatch(String path, double score) {
            this.path = path;
            this.score = score;
        }
    }

    private static final class BluetoothRequest {
        final int id, operation, flags, number;
        final String value, extra;
        final byte[] data;
        BluetoothRequest(int id, int operation, int flags, int number,
                String value, String extra, byte[] data) {
            this.id = id;
            this.operation = operation;
            this.flags = flags;
            this.number = number;
            this.value = value == null ? "" : value;
            this.extra = extra == null ? "" : extra;
            this.data = data == null ? new byte[0] : data;
        }
    }
    private static final class BluetoothResult {
        final boolean accepted;
        final int number;
        final String detail;
        final byte[] data;
        BluetoothResult(boolean accepted, int number, String detail, byte[] data) {
            this.accepted = accepted;
            this.number = number;
            this.detail = detail == null ? "" : detail;
            this.data = data == null ? new byte[0] : data;
        }
    }
    private static final class MemoryEditorEntry {
        final int id;
        final String type, value, location, referenceKind, originalValue;
        MemoryEditorEntry(int id, String type, String value, String location,
                String referenceKind, String originalValue) {
            this.id = id;
            this.type = type == null ? "" : type;
            this.value = value == null ? "" : value;
            this.location = location == null ? "" : location;
            this.referenceKind = referenceKind == null ? "" : referenceKind;
            this.originalValue = originalValue == null ? "" : originalValue;
        }
    }
    private static final class MemoryEditorReply {
        final int requestId, operation, total, pageIndex, pageCount;
        final boolean success;
        final String message;
        final ArrayList<MemoryEditorEntry> entries;
        MemoryEditorReply(int requestId, int operation, boolean success, String message,
                int total, int pageIndex, int pageCount,
                ArrayList<MemoryEditorEntry> entries) {
            this.requestId = requestId;
            this.operation = operation;
            this.success = success;
            this.message = message == null ? "" : message;
            this.total = total;
            this.pageIndex = pageIndex;
            this.pageCount = pageCount;
            this.entries = entries;
        }
    }
    private static final class MemoryEditorSessionSnapshot {
        final String queryText;
        final String selectedFilter;
        final int currentPage, currentPageCount, initialSearchTotal, historyTotal, scrollY;
        final boolean historyMode, hasSearchBaseline, hasRefinedSearch;
        final LinkedHashSet<Integer> selectedCandidateIds;
        final LinkedHashMap<Integer, String> candidateValues;

        MemoryEditorSessionSnapshot(String queryText, String selectedFilter,
                int currentPage, int currentPageCount, int initialSearchTotal, int historyTotal,
                int scrollY, boolean historyMode, boolean hasSearchBaseline,
                boolean hasRefinedSearch, Set<Integer> selectedCandidateIds,
                Map<Integer, String> candidateValues) {
            this.queryText = queryText == null ? "" : queryText;
            this.selectedFilter = selectedFilter == null ? "All" : selectedFilter;
            this.currentPage = currentPage;
            this.currentPageCount = currentPageCount;
            this.initialSearchTotal = initialSearchTotal;
            this.historyTotal = historyTotal;
            this.scrollY = Math.max(0, scrollY);
            this.historyMode = historyMode;
            this.hasSearchBaseline = hasSearchBaseline;
            this.hasRefinedSearch = hasRefinedSearch;
            this.selectedCandidateIds = new LinkedHashSet<>(selectedCandidateIds);
            this.candidateValues = new LinkedHashMap<>(candidateValues);
        }
    }
    private interface MemoryEditorCallback {
        void onReply(MemoryEditorReply reply);
    }
    private static final class ResponsiveDialog {
        final RuntimePopup popup;
        final Dialog dialog;
        final Runnable resize;
        ResponsiveDialog(RuntimePopup popup, Runnable resize) {
            this.popup = popup;
            this.dialog = null;
            this.resize = resize;
        }
        ResponsiveDialog(Dialog dialog, Runnable resize) {
            this.popup = null;
            this.dialog = dialog;
            this.resize = resize;
        }
        boolean isShowing() {
            return popup != null ? popup.isShowingOrPending()
                    : dialog != null && dialog.isShowing();
        }
    }

    private BlurTarget root;
    private BlurTarget gameplayBlurTarget;
    private BlurView nativeGlassBlurView;
    private View runtimeGlassBackdrop;
    private LauncherWallpaperView gameplayBackdropView;
    private RuntimeSystemBarBackdropDrawable runtimeSystemBarBackdrop;
    private final ExecutorService gameplayBackdropWorker =
            Executors.newSingleThreadExecutor();
    private String gameplayBackdropUri;
    private FramePresentation screen;
    private View screenView;
    private FrameView runtimeGlassFrameSource;
    private CanvasDecorationView runtimeGlassDecorationSource;
    private volatile long lastRuntimeGlassFrameAt;
    private volatile boolean runtimeGlassVisible;
    private volatile boolean runtimeGlassFrameInvalidationNeeded;
    private volatile boolean runtimeCommandPopupPriming;
    private int pendingCommandPopupGeneration;
    private final Object latestFramebufferLock = new Object();
    private int[] latestFramebufferPixels;
    private int latestFramebufferWidth;
    private int latestFramebufferHeight;
    private FrameLayout gamePane;
    private FrameLayout controlsLayer;
    private CanvasDecorationView canvasDecoration;
    private EdgeSwipeMenu edgeMenu;
    private int pendingViewportOrientation = Configuration.ORIENTATION_UNDEFINED;
    private EditText keyboardInput;
    private FpsOverlayView fpsOverlay;
    private GamepadControlView gamepadControls;
    private AndroidVibrationController vibrationController;
    private GameSettings gameSettings;
    private SparseIntArray physicalKeyMappings;
    private RuntimePopup runtimeSettingsDialog;
    private LinearLayout runtimeSettingsPanel;
    private FrameLayout runtimeSettingsViewport;
    private ScrollView runtimeSettingsScroll;
    private TextView runtimeUpdateDescription;
    private TextView runtimeUpdateAction;
    private AppUpdateManager.Release runtimeAvailableUpdate;
    private boolean checkingForUpdate;
    private boolean gamepadVisibleForSession;
    private volatile int activeRuntimePopupCount;
    private View leftSoftKeyAnchor;
    private NativeLcdUiView nativeScreen;
    private NativeOverlays overlays;
    private volatile boolean nativeVisible;
    // Keep input overlays hidden while the JVM starts and until the MIDlet's first screen is ready.
    private volatile boolean initialDisplayReady;
    private boolean awaitingInitialCanvasFrame;
    private int initialCanvasFrameBaseline;
    private volatile ServerSocket server;
    private volatile ServerSocket fontServer;
    private volatile Socket socket;
    private volatile DataOutputStream commands;
    private volatile Thread frameReaderThread;
    private volatile ByteBuffer sharedFramebuffer;
    private volatile NativeTextInputView textInputPanel;
    private boolean nativeTextFieldFocused;
    private AndroidAudioController audio;
    private VideoOutputController videoOutput;
    private int textInputRequestId = -1;
    private final ExecutorService sender = Executors.newSingleThreadExecutor();
    private final Object heldKeyLock = new Object();
    private final Set<Integer> heldKeys = new HashSet<>();
    private final Set<Integer> heldPhysicalKeys = new HashSet<>();
    private final Set<Integer> heldVirtualKeys = new HashSet<>();
    private final Map<Integer, Integer> heldKeyPressCommands = new HashMap<>();
    private final Map<Long, Integer> physicalInputEvents = new HashMap<>();
    private final Map<Integer, Integer> physicalInputCounts = new HashMap<>();
    private final Map<Integer, Set<Integer>> controllerAxisInputs = new HashMap<>();
    private final Map<Integer, Map<Integer, Long>> controllerAxisReleaseTimes =
            new HashMap<>();
    private final Set<Long> suppressedControllerKeyEvents = new HashSet<>();
    private final Object controllerInputTraceLock = new Object();
    private final ArrayDeque<String> controllerInputTrace = new ArrayDeque<>();
    private final Set<Integer> controllerTraceDevicesLogged = new HashSet<>();
    private final ExecutorService controllerInputLogWriter =
            Executors.newSingleThreadExecutor(task -> {
                Thread thread = new Thread(task, "ControllerInputLogWriter");
                thread.setDaemon(true);
                return thread;
            });
    private volatile Future<?> lastControllerInputTraceWrite;
    private final ConcurrentMap<Integer, MemoryEditorCallback> memoryEditorReplies =
            new ConcurrentHashMap<>();
    private final AtomicInteger nextMemoryEditorRequest = new AtomicInteger();
    private final ArrayList<ResponsiveDialog> responsiveDialogs = new ArrayList<>();
    private final ArrayList<RuntimeGlassSurface> runtimeGlassSurfaces = new ArrayList<>();
    private final IdentityHashMap<Object, Float> runtimePopupSystemBarDimRequests =
            new IdentityHashMap<>();
    private final IdentityHashMap<Dialog, View.OnAttachStateChangeListener>
            runtimeDialogSystemBarListeners = new IdentityHashMap<>();
    private final IdentityHashMap<Dialog, ViewTreeObserver.OnGlobalLayoutListener>
            runtimeDialogImeListeners = new IdentityHashMap<>();
    private int undimmedStatusBarColor;
    private int undimmedNavigationBarColor;
    private int gameplayStatusBarColor = UI_BACKGROUND;
    private int gameplayNavigationBarColor = UI_BACKGROUND;
    private final ArrayList<BlurView> externalRuntimeGlassBlurViews = new ArrayList<>();
    private final ArrayList<BlurView> nonOccludingRuntimeGlassBlurViews = new ArrayList<>();
    private final IdentityHashMap<BlurView, Integer> externalRuntimeGlassBlurRadii = new IdentityHashMap<>();
    private final ArrayDeque<BluetoothRequest> bluetoothQueue = new ArrayDeque<>();
    private final Handler backgroundServiceHandler = new Handler(Looper.getMainLooper());
    private boolean sessionOverviewOpening;
    private boolean sessionOverviewLaunched;
    private Runnable sessionOverviewTimeout;
    private final Runnable memoryDiagnosticsRunnable = new Runnable() {
        @Override public void run() {
            if (isFinishing() || isDestroyed() || !debugLogsEnabled || !sessionLogStarted) return;
            appendRuntimeMemorySnapshot("periodic");
            backgroundServiceHandler.postDelayed(this, 60_000L);
        }
    };
    private final ExecutorService bluetoothWorkers = Executors.newCachedThreadPool();
    private final ConcurrentMap<Integer, BluetoothServerSocket> bluetoothServers = new ConcurrentHashMap<>();
    private final ConcurrentMap<Integer, BluetoothSocket> bluetoothSockets = new ConcurrentHashMap<>();
    private final AtomicInteger nextBluetoothHandle = new AtomicInteger();
    private BluetoothRequest activeBluetoothRequest;
    private long discoverabilityGrantedUntil;
    private boolean discoverabilityDeclinedForSession;
    private boolean keyboardRequested;
    private BroadcastReceiver bluetoothDiscoveryReceiver;
    private BroadcastReceiver bluetoothUuidReceiver;
    private volatile boolean stopping;
    private volatile int emulationSpeedPercent = 100;
    private volatile String selectedMidletClass;
    private volatile String selectedMidletName;
    private boolean runtimeLaunchStarted;
    private volatile boolean runtimeHostExited;
    private MemoryEditorDialog memoryEditorDialog;
    private MemoryEditorSessionSnapshot memoryEditorSessionSnapshot;
    private volatile boolean activityResumed;
    private boolean frostedGlassActive;
    private boolean memoryEditorDisclaimerAccepted;
    private boolean keepGameInBackground;
    private boolean backgroundTransitionPending;
    private Runnable pendingBackgroundServiceStop;
    private String sessionId;
    private String sessionTitle;
    private int sessionSlot;
    private volatile long launchRequestUptimeMs;
    private long runtimeActivityCreatedUptimeMs;
    private volatile long nativeHostStartedUptimeMs;
    private boolean startupFrameTimingLogged;
    private volatile boolean sessionVisible = true;
    private volatile boolean screenInteractive = true;
    private boolean screenStateReceiverRegistered;
    private boolean audioOwnerReceiverRegistered;
    private boolean heapQueryReceiverRegistered;
    private boolean backgroundActivityReceiverRegistered;
    private boolean vibrationSettingsReceiverRegistered;
    private volatile boolean backgroundAudioOwner;
    private volatile boolean vibrationEnabled;
    private final BroadcastReceiver runtimeScreenStateReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                screenInteractive = false;
                updateRendererVisibility();
                updateAudioOutput();
            } else if (Intent.ACTION_SCREEN_ON.equals(intent.getAction())) {
                screenInteractive = true;
                updateRendererVisibility();
                updateAudioOutput();
            }
        }
    };
    private final BroadcastReceiver audioOwnerReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent == null
                    || !RuntimeSessionStore.ACTION_AUDIO_OWNER_CHANGED.equals(intent.getAction()))
                return;
            String ownerId = intent.getStringExtra(RuntimeSessionStore.EXTRA_AUDIO_OWNER_ID);
            backgroundAudioOwner = sessionId != null && sessionId.equals(ownerId);
            updateAudioOutput();
        }
    };
    private final BroadcastReceiver heapQueryReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent == null
                    || !RuntimeSessionStore.ACTION_HOTSPOT_MEMORY_QUERY.equals(intent.getAction())
                    || stopping || sessionId == null
                    || !sessionId.equals(intent.getStringExtra(
                            RuntimeSessionStore.EXTRA_SESSION_ID))) return;
            send(RuntimeHostProtocol.REQUEST_HOTSPOT_MEMORY);
        }
    };
    private final BroadcastReceiver backgroundActivityReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent == null || !AppPreferences.ACTION_BACKGROUND_ACTIVITY_CHANGED
                    .equals(intent.getAction())) return;
            keepGameInBackground = intent.getBooleanExtra(
                    AppPreferences.EXTRA_KEEP_GAME_IN_BACKGROUND, false);
            BackgroundGameService.updateBackgroundActivitySettingInProcess(
                    context, keepGameInBackground);
            updateAudioOutput();
            if (keepGameInBackground) {
                if (runtimeLaunchStarted) startBackgroundServiceIfEnabled();
            } else {
                if (!activityResumed) stopAutoClick();
                backgroundTransitionPending = false;
                cancelPendingBackgroundServiceStop();
            }
        }
    };
    private final BroadcastReceiver vibrationSettingsReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent == null || !AppPreferences.ACTION_VIBRATION_SETTING_CHANGED
                    .equals(intent.getAction())) return;
            applyVibrationSetting(intent.getBooleanExtra(
                    AppPreferences.EXTRA_VIBRATION_ENABLED,
                    AppPreferences.vibrationEnabled(RuntimeActivity.this)));
        }
    };
    private int frameCount;
    private int fpsIntervalFrames;
    private long fpsIntervalStart;
    private boolean fpsEnabled;
    private volatile boolean debugLogsEnabled;
    private volatile boolean sessionLogStarted;
    private final Object audioDiagnosticLock = new Object();
    private final ArrayList<String> pendingAudioDiagnostics = new ArrayList<>();
    private Thread.UncaughtExceptionHandler previousUncaughtExceptionHandler;
    private Thread.UncaughtExceptionHandler diagnosticUncaughtExceptionHandler;
    private boolean statusBarVisible;
    private boolean navigationBarHiddenByRuntime;
    private volatile int displayRefreshHz;
    private int statusBarInsetTop;
    private int visibleStatusBarInsetTop;
    private int popupStableStatusBarInsetTop;
    private int cutoutSafeInsetLeft;
    private int cutoutSafeInsetTop;
    private int cutoutSafeInsetRight;
    private int cutoutSafeInsetBottom;
    private boolean cameraSafeAreaEnabled;
    private int navigationBarInsetLeft;
    private int navigationBarInsetRight;
    private int navigationBarInsetBottom;
    private int navigationBarPopupInsetBottom;
    private int legacyImeBottomInset;
    private ViewTreeObserver.OnGlobalLayoutListener legacyImeLayoutListener;
    private DisplayManager displayManager;
    private boolean displayListenerRegistered;
    private boolean wallpaperAppearanceReceiverRegistered;
    private final BroadcastReceiver wallpaperAppearanceReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (!frostedGlassActive || !AppPreferences.frostedGlassEnabled(
                    RuntimeActivity.this)) {
                loadGameplayBackdrop(null);
                return;
            }
            loadGameplayBackdrop(AppPreferences.launcherWallpaperUri(RuntimeActivity.this));
        }
    };
    private final DisplayManager.DisplayListener displayListener = new DisplayManager.DisplayListener() {
        @Override public void onDisplayAdded(int displayId) { }
        @Override public void onDisplayRemoved(int displayId) { }
        @Override public void onDisplayChanged(int displayId) {
            if (displayId == getWindowManager().getDefaultDisplay().getDisplayId())
                updateDisplayRefreshRate();
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        runtimeActivityCreatedUptimeMs = SystemClock.elapsedRealtime();
        launchRequestUptimeMs = getIntent().getLongExtra(
                EXTRA_LAUNCH_REQUEST_UPTIME, 0L);
        frostedGlassActive = getIntent().getBooleanExtra(
                AppPreferences.EXTRA_FROSTED_GLASS_ENABLED, false);
        gameplayBackdropUri = getIntent().getStringExtra(
                AppPreferences.EXTRA_LAUNCHER_WALLPAPER_URI);
        sessionSlot = getIntent().getIntExtra(RuntimeSessionStore.EXTRA_SESSION_SLOT,
                defaultSessionSlot());
        sessionId = getIntent().getStringExtra(RuntimeSessionStore.EXTRA_SESSION_ID);
        sessionTitle = getIntent().getStringExtra("title");
        if (sessionSlot != defaultSessionSlot()) {
            android.util.Log.e("J2MEX", "Runtime session was routed to the wrong process slot");
            finish();
            return;
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                        | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        getWindow().setStatusBarColor(UI_BACKGROUND);
        getWindow().setNavigationBarColor(UI_BACKGROUND);
        getWindow().setBackgroundDrawable(new ColorDrawable(UI_BACKGROUND));
        getWindow().getDecorView().setBackgroundColor(UI_BACKGROUND);
        getWindow().getDecorView().setSystemUiVisibility(1280);
        if (Build.VERSION.SDK_INT >= 29) {
            getWindow().setStatusBarContrastEnforced(false);
            getWindow().setNavigationBarContrastEnforced(false);
        }
        String jarPath = getIntent().getStringExtra("jar");
        gameSettings = GameSettings.load(this, jarPath == null ? null : new File(jarPath));
        configureDisplayCutoutWindow();
        if (sessionId == null || sessionId.isEmpty()) {
            try {
                RuntimeSessionStore.Session reserved = RuntimeSessionStore.reserve(
                        this, jarPath, sessionTitle);
                if (reserved == null || reserved.slot != sessionSlot) {
                    Toast.makeText(this, AppLocalization.text(this,
                            "Không thể tạo phiên game mới."), Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                sessionId = reserved.id;
                sessionTitle = reserved.title;
            } catch (IOException error) {
                Toast.makeText(this, AppLocalization.text(this,
                        "Không thể lưu phiên game."), Toast.LENGTH_LONG).show();
                finish();
                return;
            }
        }
        RuntimeSessionStore.Session registered = RuntimeSessionStore.find(this, sessionId);
        if (registered == null || registered.slot != sessionSlot) {
            Toast.makeText(this, AppLocalization.text(this,
                    "Phiên game không còn hoạt động."), Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        if (registered.processId > 0) {
            if (registered.processId != android.os.Process.myPid()) {
                RuntimeSessionStore.remove(this, sessionId);
                BackgroundGameService.stop(this, sessionSlot);
                Toast.makeText(this, AppLocalization.text(this,
                        "Phiên game đã dừng; J2MEX không tự khởi động lại game."),
                        Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, AppLocalization.text(this,
                        "Game này đã chạy trong phiên khác."), Toast.LENGTH_SHORT).show();
            }
            finish();
            return;
        }
        physicalKeyMappings = PhysicalKeyMapping.decode(gameSettings.physicalKeyMappings);
        gamepadVisibleForSession = gameSettings.gamepadEnabled;
        fpsEnabled = getIntent().getBooleanExtra(
                AppPreferences.EXTRA_SHOW_FPS, AppPreferences.showFps(this));
        debugLogsEnabled = getIntent().getBooleanExtra(
                AppPreferences.EXTRA_DEBUG_LOGS, AppPreferences.debugLogsEnabled(this));
        installDiagnosticCrashHandler();
        statusBarVisible = getIntent().getBooleanExtra(
                AppPreferences.EXTRA_STATUS_BAR, AppPreferences.statusBarVisible(this));
        keepGameInBackground = getIntent().getBooleanExtra(
                AppPreferences.EXTRA_KEEP_GAME_IN_BACKGROUND,
                AppPreferences.keepGameInBackground(this));
        vibrationEnabled = getIntent().getBooleanExtra(
                AppPreferences.EXTRA_VIBRATION_ENABLED,
                AppPreferences.vibrationEnabled(this));
        vibrationController = new AndroidVibrationController(this);
        vibrationController.setEnabled(vibrationEnabled);
        registerAudioOwnerReceiver();
        registerHeapQueryReceiver();
        registerBackgroundActivityReceiver();
        registerVibrationSettingsReceiver();
        registerWallpaperAppearanceReceiver();
        applyRequestedOrientation();
        applyStatusBarPreference();
        gameSettings.gamepadLayoutId = GamepadTemplateLibrary.resolveId(
                this, gameSettings.gamepadLayoutId);
        root = new BlurTarget(this);
        root.setBackgroundColor(UI_BACKGROUND);
        gameplayBlurTarget = new BlurTarget(this);
        gameplayBlurTarget.setBackgroundColor(Color.TRANSPARENT);
        root.addView(gameplayBlurTarget, new FrameLayout.LayoutParams(-1, -1));
        if (frostedGlassActive) {
            runtimeGlassBackdrop = new View(this);
            runtimeGlassBackdrop.setBackgroundColor(UI_BACKGROUND);
            gameplayBlurTarget.addView(runtimeGlassBackdrop,
                    new FrameLayout.LayoutParams(-1, -1));
        }
        gameplayBackdropView = new LauncherWallpaperView(this);
        gameplayBlurTarget.addView(gameplayBackdropView,
                new FrameLayout.LayoutParams(-1, -1));
        gamePane = new FrameLayout(this);
        gamePane.setBackgroundColor(Color.TRANSPARENT);
        gamePane.setVisibility(View.INVISIBLE);
        root.addView(gamePane, new FrameLayout.LayoutParams(-1, -1));
        controlsLayer = new FrameLayout(this);
        controlsLayer.setClipChildren(false);
        controlsLayer.setClipToPadding(false);
        root.addView(controlsLayer, new FrameLayout.LayoutParams(-1, -1));
        nativeGlassBlurView = new BlurView(this);
        nativeGlassBlurView.setBackgroundColor(Color.TRANSPARENT);
        nativeGlassBlurView.setClickable(false);
        nativeGlassBlurView.setFocusable(false);
        nativeGlassBlurView.setImportantForAccessibility(
                View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        nativeGlassBlurView.setupWith(gameplayBlurTarget)
                .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                .setBlurRadius(GlassEffectLevels.blurRadius(GlassEffectLevels.LEVEL_1))
                .setOverlayColor(GlassEffectLevels.overlayColor(GlassEffectLevels.LEVEL_1))
                .setBlurAutoUpdate(false);
        nativeGlassBlurView.setVisibility(View.GONE);
        root.addView(nativeGlassBlurView, new FrameLayout.LayoutParams(-1, -1));
        displayManager = (DisplayManager) getSystemService(DISPLAY_SERVICE);
        displayRefreshHz = readDisplayRefreshRate();
        if (gameSettings.filterMode != GameSettings.FILTER_NONE) {
            screen = new ShaderFrameView(this, this::userPointer,
                    displayRefreshHz, gameSettings.canvasWidth, gameSettings.canvasHeight,
                    gameSettings.filterMode);
        } else {
            screen = new FrameView(this, this::userPointer,
                    displayRefreshHz, gameSettings.bitmapFontEnabled);
        }
        screenView = (View)screen;
        screen.setPointerLogicalSize(gameSettings.canvasWidth, gameSettings.canvasHeight);
        screen.setPointerInputEnabled(gameSettings.touchEnabled);
        gamePane.addView(screenView, new FrameLayout.LayoutParams(-1, -1,
                Gravity.TOP | Gravity.LEFT));
        canvasDecoration = new CanvasDecorationView(this);
        canvasDecoration.setWallpaperBackdrop(gameplayBackdropView);
        canvasDecoration.setOutlineEnabled(gameSettings.canvasOutlineEnabled);
        gamePane.addView(canvasDecoration, new FrameLayout.LayoutParams(-1, -1,
                Gravity.TOP | Gravity.LEFT));
        gamepadControls = new GamepadControlView(this,
                GamepadTemplateLibrary.get(this, gameSettings.gamepadLayoutId),
                this::key);
        gamepadControls.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> {
            if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
                view.post(this::updateCanvasLayout);
            }
        });
        controlsLayer.addView(gamepadControls, new FrameLayout.LayoutParams(-1, -1,
                Gravity.TOP | Gravity.LEFT));
        if (frostedGlassActive) {
            runtimeGlassFrameSource = new FrameView(this, (action, x, y) -> { },
                    displayRefreshHz, gameSettings.bitmapFontEnabled);
            runtimeGlassFrameSource.setPointerInputEnabled(false);
            gameplayBlurTarget.addView(runtimeGlassFrameSource,
                    new FrameLayout.LayoutParams(-1, -1, Gravity.TOP | Gravity.LEFT));
            runtimeGlassDecorationSource = new CanvasDecorationView(this);
            runtimeGlassDecorationSource.setWallpaperBackdrop(gameplayBackdropView);
            runtimeGlassDecorationSource.setOutlineEnabled(gameSettings.canvasOutlineEnabled);
            gameplayBlurTarget.addView(runtimeGlassDecorationSource,
                    new FrameLayout.LayoutParams(-1, -1, Gravity.TOP | Gravity.LEFT));
        }
        nativeScreen = new NativeLcdUiView(this, this::sendNativeEvent,
                this::onNativeTextFieldFocusChanged, frostedGlassActive, root);
        root.addView(nativeScreen, new FrameLayout.LayoutParams(-1, -1));
        nativeScreen.setCommandPopupDimHost(root,
                (source, amount) -> updateRuntimePopupSystemBarDim(source, amount));
        overlays = new NativeOverlays(this, this::sendNativeEvent, root,
                gameplayBlurTarget, root,
                new NativeOverlays.GlassListener() {
                    @Override public void onPopupBlurChanged(
                            BlurView blurView, boolean shown, int cornerRadiusDp) {
                        if (shown) registerRuntimePopupGlassBlurView(
                                blurView, true, cornerRadiusDp);
                        else unregisterRuntimePopupGlassBlurView(blurView);
                    }

                    @Override public void onPopupDimChanged(boolean shown) {
                        updateRuntimePopupSystemBarDim(overlays,
                                shown ? 77f / 255f : 0f);
                    }
                });
        nativeScreen.setVisibility(View.GONE);
        keyboardInput = createKeyboardInput();
        FrameLayout.LayoutParams keyboardParams = new FrameLayout.LayoutParams(1, 1,
                Gravity.TOP | Gravity.LEFT);
        root.addView(keyboardInput, keyboardParams);
        fpsOverlay = new FpsOverlayView(this);
        fpsOverlay.setVisibility(View.GONE);
        FrameLayout.LayoutParams fpsParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.RIGHT);
        fpsParams.topMargin = dp(8);
        fpsParams.rightMargin = dp(10);
        root.addView(fpsOverlay, fpsParams);
        setupAutoClick();
        edgeMenu = new EdgeSwipeMenu(this);
        // Keep the escape/log controls available while a MIDlet is starting,
        // including when it fails before producing its first framebuffer frame.
        edgeMenu.setVisibility(View.VISIBLE);
        root.addView(edgeMenu, new FrameLayout.LayoutParams(-1, -1));
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            applyRuntimeInsets(insets);
            return insets;
        });
        String soundFontPath = getIntent().getStringExtra(
                AppPreferences.EXTRA_MIDI_SOUNDFONT_PATH);
        File soundBankFile = soundFontPath == null ? null : new File(soundFontPath);
        if (soundFontPath != null && !SoundFontFileStore.isUsable(soundBankFile)) {
            appendAudioDiagnostic(
                    "Selected MIDI soundbank is missing or invalid; using the Android default bank.");
            android.util.Log.e("RuntimeActivity",
                    "Selected MIDI soundbank is missing or invalid; audio will use the default bank.");
            Toast.makeText(this, AppLocalization.isEnglish(this)
                    ? "The selected MIDI soundbank is missing; using the Android default bank."
                    : "Không tìm thấy ngân hàng âm thanh MIDI đã chọn; tạm dùng ngân hàng mặc định.",
                    Toast.LENGTH_LONG).show();
            soundBankFile = null;
        }
        audio = new AndroidAudioController(new File(getCacheDir(), "freej2me-audio"),
                Environment.getExternalStorageDirectory(),
                new File(runtimeWorkDirectory(), "jsr75-files"),
                soundBankFile == null ? null : soundBankFile.getAbsolutePath(),
                this::sendAudioEvent, this::appendAudioDiagnostic);
        videoOutput = new VideoOutputController(this, gamePane, screenView, screen, audio);
        setContentView(root);
        legacyImeLayoutListener = this::updateLegacyImeBottomInset;
        root.getViewTreeObserver().addOnGlobalLayoutListener(legacyImeLayoutListener);
        loadGameplayBackdrop(gameplayBackdropUri);
        gamePane.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> updateCanvasLayout());
        root.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> {
            if (right <= left || bottom <= top) return;
            updateCanvasLayout();
            if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
                if (edgeMenu != null) edgeMenu.refreshForCurrentViewport();
                resizeResponsiveDialogs();
            }
        });
        updateCanvasLayout();
        root.requestApplyInsets();
        if (state != null && SessionLog.wasReplacedWithoutCleanEnd(
                sessionLogRoot(), android.os.Process.myPid())) {
            Toast.makeText(this,
                    AppLocalization.text(this,
                            "Android đã kết thúc tiến trình game; J2MEX không tự tải lại game."),
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        requestBackgroundNotificationPermissionThenLaunch();
    }

    protected int defaultSessionSlot() {
        return 0;
    }

    private void loadGameplayBackdrop(String wallpaperUri) {
        if (gameplayBackdropView == null) return;
        if (!frostedGlassActive || !AppPreferences.frostedGlassEnabled(this)
                || wallpaperUri == null || wallpaperUri.isEmpty()) {
            gameplayBackdropView.clear();
            applyGameplaySystemBarColors(false);
            invalidateGameplayCanvasBackdrop();
            invalidateRuntimeGlassBackdrop();
            return;
        }
        applyGameplaySystemBarColors(true);
        try {
            Uri uri = wallpaperUri == null || wallpaperUri.isEmpty()
                    ? null : Uri.parse(wallpaperUri);
            gameplayBackdropView.load(uri, gameplayBackdropWorker,
                    new LauncherWallpaperView.LoadCallback() {
                        @Override public void onLoaded() {
                            applyGameplaySystemBarColors(true);
                            invalidateGameplayCanvasBackdrop();
                            invalidateRuntimeGlassBackdrop();
                        }

                        @Override public void onFailed(Exception error) {
                            gameplayBackdropView.clear();
                            applyGameplaySystemBarColors(false);
                            invalidateGameplayCanvasBackdrop();
                            invalidateRuntimeGlassBackdrop();
                            android.util.Log.w("J2MEX",
                                    "Could not load the selected gameplay backdrop.", error);
                        }
                    });
        } catch (RuntimeException error) {
            gameplayBackdropView.clear();
            applyGameplaySystemBarColors(false);
            invalidateGameplayCanvasBackdrop();
            invalidateRuntimeGlassBackdrop();
            android.util.Log.w("J2MEX",
                    "Could not start loading the selected gameplay backdrop.", error);
        }
    }

    private void invalidateRuntimeGlassBackdrop() {
        if (frostedGlassActive) invalidateVisibleRuntimeGlassViews();
    }

    private void applyGameplaySystemBarColors(boolean wallpaperSelected) {
        Window window = getWindow();
        if (window == null) return;
        int color = wallpaperSelected ? Color.TRANSPARENT : UI_BACKGROUND;
        gameplayStatusBarColor = color;
        gameplayNavigationBarColor = color;
        applyRuntimeSystemBarAppearance();
    }

    private boolean isFrostedNativeUiActive() {
        return frostedGlassActive && (nativeVisible || textInputPanel != null);
    }

    private void applyRuntimeSystemBarAppearance() {
        Window window = getWindow();
        if (window == null) return;
        if (isFrostedNativeUiActive()) {
            if (runtimeSystemBarBackdrop == null) {
                runtimeSystemBarBackdrop = new RuntimeSystemBarBackdropDrawable(
                        null, UI_BACKGROUND,
                        GlassEffectLevels.overlayColor(GlassEffectLevels.LEVEL_1));
            }
            runtimeSystemBarBackdrop.setWallpaper(gameplayBackdropView == null
                    ? null : gameplayBackdropView.loadedWallpaperBitmap());
            // Keep the default theme's fitted content layout. This drawable
            // supplies the glass backdrop only in the uncovered system-bar area.
            window.setBackgroundDrawable(runtimeSystemBarBackdrop);
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(Color.TRANSPARENT);
        } else {
            window.setBackgroundDrawable(new ColorDrawable(UI_BACKGROUND));
            window.setStatusBarColor(gameplayStatusBarColor);
            window.setNavigationBarColor(isLegacyFrostedTextInputActive()
                    ? Color.TRANSPARENT : gameplayNavigationBarColor);
        }
        if (Build.VERSION.SDK_INT >= 29) {
            window.setStatusBarContrastEnforced(false);
            window.setNavigationBarContrastEnforced(false);
        }
    }

    private void updateRuntimePopupSystemBarDim(Object source, float amount) {
        if (source == null) return;
        if (amount <= 0f) {
            if (runtimePopupSystemBarDimRequests.remove(source) == null) return;
        } else {
            if (runtimePopupSystemBarDimRequests.isEmpty()) {
                undimmedStatusBarColor = getWindow().getStatusBarColor();
                undimmedNavigationBarColor = getWindow().getNavigationBarColor();
            }
            runtimePopupSystemBarDimRequests.put(source, Math.min(1f, amount));
        }

        if (runtimePopupSystemBarDimRequests.isEmpty()) {
            getWindow().setStatusBarColor(undimmedStatusBarColor);
            getWindow().setNavigationBarColor(undimmedNavigationBarColor);
            return;
        }

        float dimAmount = 0f;
        for (float request : runtimePopupSystemBarDimRequests.values())
            dimAmount = Math.max(dimAmount, request);
        if (frostedGlassActive) {
            // EdgeSwipe actions close the menu before opening their child popup.
            // Keep all runtime popup system bars on the shared in-window dim layer.
            getWindow().setStatusBarColor(Color.TRANSPARENT);
            getWindow().setNavigationBarColor(Color.TRANSPARENT);
            return;
        }
        getWindow().setStatusBarColor(dimSystemBarColor(
                undimmedStatusBarColor, dimAmount));
        getWindow().setNavigationBarColor(dimSystemBarColor(
                undimmedNavigationBarColor, dimAmount));
    }

    private int dimSystemBarColor(int color, float amount) {
        if (Color.alpha(color) < 255)
            return Color.argb(Math.round(amount * 255f), 0, 0, 0);
        float remaining = 1f - amount;
        return Color.rgb(Math.round(Color.red(color) * remaining),
                Math.round(Color.green(color) * remaining),
                Math.round(Color.blue(color) * remaining));
    }

    private void trackRuntimeDialogSystemBars(Dialog dialog) {
        Window window = dialog.getWindow();
        if (window == null || runtimeDialogSystemBarListeners.containsKey(dialog)) return;
        View decor = window.getDecorView();
        final boolean[] imeVisible = { isRuntimeImeVisible(decor) };
        ViewTreeObserver.OnGlobalLayoutListener imeListener = () -> {
            boolean nextImeVisible = isRuntimeImeVisible(decor);
            if (imeVisible[0] == nextImeVisible) return;
            imeVisible[0] = nextImeVisible;
            if (dialog.isShowing()) applyStatusBarPreference(window);
        };
        runtimeDialogImeListeners.put(dialog, imeListener);
        decor.getViewTreeObserver().addOnGlobalLayoutListener(imeListener);
        View.OnAttachStateChangeListener listener = new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) {
                updateRuntimePopupSystemBarDim(dialog, window.getAttributes().dimAmount);
            }

            @Override public void onViewDetachedFromWindow(View view) {
                updateRuntimePopupSystemBarDim(dialog, 0f);
                ViewTreeObserver observer = view.getViewTreeObserver();
                if (observer.isAlive())
                    observer.removeOnGlobalLayoutListener(imeListener);
                runtimeDialogImeListeners.remove(dialog);
                view.removeOnAttachStateChangeListener(this);
                runtimeDialogSystemBarListeners.remove(dialog);
            }
        };
        runtimeDialogSystemBarListeners.put(dialog, listener);
        decor.addOnAttachStateChangeListener(listener);
    }

    private void invalidateGameplayCanvasBackdrop() {
        if (canvasDecoration != null) canvasDecoration.refreshBackdropVisibility();
        if (runtimeGlassDecorationSource != null)
            runtimeGlassDecorationSource.refreshBackdropVisibility();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent == null) return;
        long requestedAt = intent.getLongExtra(EXTRA_LAUNCH_REQUEST_UPTIME, 0L);
        if (requestedAt > 0L) launchRequestUptimeMs = requestedAt;
        String requestedSession =
                intent.getStringExtra(RuntimeSessionStore.EXTRA_SESSION_ID);
        if (debugLogsEnabled && sessionLogStarted) {
            appendSessionLog("[session-route] onNewIntent requested="
                    + requestedSession + " current=" + sessionId);
            if (requestedAt > 0L) {
                appendSessionLog("[startup-timing] phase=existing-runtime-request-to-intent"
                        + " elapsedMs="
                        + Math.max(0L, SystemClock.elapsedRealtime() - requestedAt));
            }
        }
        if (BuildConfig.DIAGNOSTIC_BUILD) {
            J2MEXApplication.record("[task-route] " + getClass().getSimpleName()
                    + ".onNewIntent taskId=" + getTaskId()
                    + " taskRoot=" + isTaskRoot()
                    + " flags=0x" + Integer.toHexString(intent.getFlags())
                    + " requestedSession=" + requestedSession
                    + " currentSession=" + sessionId);
        }
        if (requestedSession != null && !requestedSession.equals(sessionId)) return;
        setIntent(intent);
        if (intent.hasExtra(AppPreferences.EXTRA_FROSTED_GLASS_ENABLED)) {
            frostedGlassActive = intent.getBooleanExtra(
                    AppPreferences.EXTRA_FROSTED_GLASS_ENABLED, false);
            if (nativeScreen != null)
                nativeScreen.setFrostedGlassEnabled(frostedGlassActive);
            if (textInputPanel != null)
                textInputPanel.setFrostedGlassEnabled(frostedGlassActive);
            updateNativeGlassVisibility(nativeVisible || textInputPanel != null);
        }
        if (intent.hasExtra(AppPreferences.EXTRA_LAUNCHER_WALLPAPER_URI)) {
            gameplayBackdropUri = intent.getStringExtra(
                    AppPreferences.EXTRA_LAUNCHER_WALLPAPER_URI);
            loadGameplayBackdrop(gameplayBackdropUri);
        }
        if (intent.getBooleanExtra(RuntimeSessionStore.EXTRA_CLOSE_SESSION, false))
            stopGame();
    }

    private void updateNativeGlassVisibility(boolean displayActive) {
        if (nativeGlassBlurView == null) return;
        boolean visible = frostedGlassActive && displayActive;
        nativeGlassBlurView.setVisibility(visible ? View.VISIBLE : View.GONE);
        // LCDUI's backdrop should sample only the selected wallpaper, not the
        // mirrored game frame or canvas decorations in the gameplay blur target.
        int gameFrameVisibility = visible ? View.GONE : View.VISIBLE;
        if (runtimeGlassFrameSource != null)
            runtimeGlassFrameSource.setVisibility(gameFrameVisibility);
        if (runtimeGlassDecorationSource != null)
            runtimeGlassDecorationSource.setVisibility(gameFrameVisibility);
        if (nativeGlassBlurView.isShown()) nativeGlassBlurView.postInvalidate();
        applyRuntimeSystemBarAppearance();
        refreshRuntimeGlassVisibility();
    }

    private void requestBackgroundNotificationPermissionThenLaunch() {
        boolean alreadyPrompted = getIntent().getBooleanExtra(
                AppPreferences.EXTRA_BACKGROUND_NOTIFICATION_PROMPTED, false)
                || AppPreferences.backgroundNotificationPrompted(this);
        if (keepGameInBackground && Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED
                && !alreadyPrompted) {
            AppPreferences.markBackgroundNotificationPrompted(this);
            requestPermissions(new String[]{
                    android.Manifest.permission.POST_NOTIFICATIONS
            }, REQUEST_BACKGROUND_NOTIFICATIONS);
            return;
        }
        chooseMidletThenLaunch();
    }

    private void applyStatusBarPreference() {
        applyStatusBarPreference(getWindow());
    }

    private boolean shouldHideNavigationBarWithStatusPreference() {
        return isFullScreenModeEnabled();
    }

    private boolean isFullScreenModeEnabled() {
        return isGameplayCanvasActive() && !statusBarVisible;
    }

    private boolean isCanvasStretchToFillActive() {
        return isGameplayCanvasActive()
                && gameSettings != null && gameSettings.canvasStretchToFill
                && !gameSettings.reserveGamepadArea;
    }

    private boolean isGameplayCanvasActive() {
        return initialDisplayReady && !stopping && !nativeVisible
                && textInputPanel == null;
    }

    private boolean shouldLayCanvasBehindSystemSafeAreas() {
        return isFullScreenModeEnabled() || isCanvasStretchToFillActive();
    }

    private int commandPopupBottomInset() {
        int inset = Math.max(0, gamePane.getHeight() - screenView.getHeight());
        inset = Math.max(inset,
                Math.max(cutoutSafeInsetBottom, navigationBarPopupInsetBottom));
        if (inset == 0) {
            int dimensionId = getResources().getIdentifier(
                    "navigation_bar_height", "dimen", "android");
            if (dimensionId != 0)
                inset = getResources().getDimensionPixelSize(dimensionId);
        }
        return inset + dp(8);
    }

    private boolean isRuntimeImeVisible(View source) {
        View decor = source != null && source.isAttachedToWindow()
                ? source.getRootView() : getWindow().getDecorView().getRootView();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsets insets = decor.getRootWindowInsets();
            return insets != null && insets.isVisible(WindowInsets.Type.ime());
        }
        Rect visibleFrame = new Rect();
        decor.getWindowVisibleDisplayFrame(visibleFrame);
        android.graphics.Point displaySize = new android.graphics.Point();
        getWindowManager().getDefaultDisplay().getRealSize(displaySize);
        return displaySize.y - visibleFrame.bottom >= dp(120);
    }

    private void applyStatusBarPreference(Window targetWindow) {
        if (targetWindow == null) return;
        boolean editingTextInput = isTextInputAdjustingForIme();
        boolean legacyTextInput = Build.VERSION.SDK_INT < Build.VERSION_CODES.R
                && editingTextInput;
        boolean legacyFrostedTextInput = isLegacyFrostedTextInputActive();
        boolean hideStatusBar = isFullScreenModeEnabled();
        boolean hideNavigationBar = shouldHideNavigationBarWithStatusPreference()
                || isCanvasStretchToFillActive();
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        if (!editingTextInput || legacyTextInput)
            flags |= View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
        if (targetWindow == getWindow()
                && (!legacyTextInput || legacyFrostedTextInput))
            flags |= View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        if (hideNavigationBar)
            flags |= View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R
                && (hideStatusBar || hideNavigationBar))
            flags |= View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
        if (hideStatusBar) {
            flags |= View.SYSTEM_UI_FLAG_FULLSCREEN;
            // On Android 10, FLAG_FULLSCREEN prevents adjustResize from moving
            // the LCDUI command bar above the keyboard. Keep the status bar
            // hidden with the decor flag while letting the window resize.
            if (legacyTextInput)
                targetWindow.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            else
                targetWindow.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        } else {
            targetWindow.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        }
        targetWindow.getDecorView().setSystemUiVisibility(flags);
        if (targetWindow == getWindow() && runtimePopupSystemBarDimRequests.isEmpty())
            applyRuntimeSystemBarAppearance();
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = targetWindow.getInsetsController();
            if (controller != null) {
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                if (hideStatusBar) controller.hide(WindowInsets.Type.statusBars());
                else controller.show(WindowInsets.Type.statusBars());
                if (hideNavigationBar) {
                    controller.hide(WindowInsets.Type.navigationBars());
                    navigationBarHiddenByRuntime = true;
                } else if (navigationBarHiddenByRuntime) {
                    controller.show(WindowInsets.Type.navigationBars());
                    navigationBarHiddenByRuntime = false;
                }
            }
        }
    }

    private boolean isTextInputAdjustingForIme() {
        return textInputPanel != null
                || Build.VERSION.SDK_INT < Build.VERSION_CODES.R && nativeTextFieldFocused;
    }

    private boolean isLegacyFrostedTextInputActive() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.R
                && frostedGlassActive && isTextInputAdjustingForIme();
    }

    private void onNativeTextFieldFocusChanged(boolean focused) {
        if (nativeTextFieldFocused == focused) return;
        nativeTextFieldFocused = focused;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) return;
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        applyStatusBarPreference();
        if (root != null) root.requestApplyInsets();
    }

    private final class RuntimePopup {
        private View panel;
        private PopupWindow popup;
        private View dimLayer;
        private View additionalDimLayer;
        private boolean popupLayerTracked;
        private int requestedWidth = ViewGroup.LayoutParams.WRAP_CONTENT;
        private int requestedPopupHeight = ViewGroup.LayoutParams.WRAP_CONTENT;
        private int verticalOffset;
        private ViewGroup additionalDimHost;
        private int additionalDimCornerRadiusDp;
        private BlurTarget blurTarget;
        private boolean glassAlreadyComposed;
        private int glassOverlayColor = GlassEffectLevels.overlayColor(
                GlassEffectLevels.LEVEL_1);
        private int glassBorderColor = EDGE_PANEL_STROKE_COLOR;
        private int windowElevationDp = 8;
        private boolean diffuseHaloEnabled;
        private int diffuseHaloCornerRadiusDp = 24;
        private boolean safeViewportSizing = true;
        private float dimAmount = 0.58f;
        private boolean cancelable = true;
        private boolean dismissedByAction;
        private boolean showRetryScheduled;
        private int showRetryCount;
        private int softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        private DialogInterface.OnCancelListener cancelListener;
        private DialogInterface.OnDismissListener dismissListener;

        void setContentView(View content) {
            panel = content;
            AppPopupScrollbars.hide(panel);
            glassAlreadyComposed = false;
        }

        void setGlassContentView(View content) {
            panel = content;
            AppPopupScrollbars.hide(panel);
            glassAlreadyComposed = true;
        }

        void setBlurTarget(BlurTarget target) {
            blurTarget = target;
        }

        void setAdditionalDimHost(ViewGroup host, int cornerRadiusDp) {
            additionalDimHost = host;
            additionalDimCornerRadiusDp = Math.max(0, cornerRadiusDp);
        }

        void setGlassOverlayColor(int color) {
            glassOverlayColor = color;
        }

        void setGlassBorderColor(int color) {
            glassBorderColor = color;
        }

        void setWindowElevationDp(int elevationDp) {
            windowElevationDp = Math.max(0, elevationDp);
        }

        void setDiffuseHaloEnabled(boolean enabled, int cornerRadiusDp) {
            diffuseHaloEnabled = enabled;
            diffuseHaloCornerRadiusDp = Math.max(0, cornerRadiusDp);
        }

        void setCancelable(boolean enabled) {
            cancelable = enabled;
            if (popup != null) popup.setOutsideTouchable(enabled);
        }

        void setDimAmount(float amount) {
            dimAmount = Math.max(0f, Math.min(1f, amount));
            updateDimLayer(dimLayer, false);
            updateDimLayer(additionalDimLayer, true);
            if (popup != null && popup.isShowing())
                updateRuntimePopupSystemBarDim(this, dimAmount);
        }

        void setPanelAlpha(float alpha) {
            if (panel != null) panel.setAlpha(Math.max(0f, Math.min(1f, alpha)));
        }

        void setSoftInputMode(int mode) {
            softInputMode = mode;
            if (popup != null) popup.setSoftInputMode(mode);
        }

        void setVerticalOffset(int value) {
            verticalOffset = value;
            if (popup != null && popup.isShowing())
                popup.update(0, verticalOffset, -1, -1);
        }

        void setSafeViewportSizing(boolean enabled) {
            safeViewportSizing = enabled;
        }

        void setOnCancelListener(DialogInterface.OnCancelListener listener) {
            cancelListener = listener;
        }

        void setOnDismissListener(DialogInterface.OnDismissListener listener) {
            dismissListener = listener;
        }

        void show() {
            if (panel == null) throw new IllegalStateException("Popup content was not set");
            AppPopupScrollbars.hide(panel);
            if (dismissedByAction || isFinishing() || isDestroyed()) return;
            if (root == null || !root.isAttachedToWindow() || root.getWindowToken() == null) {
                scheduleShowWhenWindowReady();
                return;
            }
            View popupContent = panel;
            BlurTarget glassSource = blurTarget != null ? blurTarget : gameplayBlurTarget;
            if ((glassSource == gameplayBlurTarget || !frostedGlassActive)
                    && edgeMenu != null) edgeMenu.transferDimToRuntimePopup();
            if (frostedGlassActive && glassSource != null && !glassAlreadyComposed) {
                RuntimeGlassSurface glass = createRuntimeGlassSurface(24,
                        GlassEffectLevels.POPUP, glassSource, glassBorderColor,
                        glassOverlayColor);
                glass.setExternallyRefreshed(true);
                glass.setOccludesGamepad(false);
                glass.setContent(panel);
                popupContent = glass;
            }

            popup = new PopupWindow(popupContent,
                    requestedWidth, requestedPopupHeight, true);
            popup.setWindowLayoutType(WindowManager.LayoutParams.TYPE_APPLICATION_SUB_PANEL);
            popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            popup.setElevation(dp(windowElevationDp));
            popup.setOutsideTouchable(cancelable);
            popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NEEDED);
            popup.setSoftInputMode(softInputMode);
            boolean dimInsideParent = additionalDimHost != null
                    && additionalDimHost != root;
            if (!dimInsideParent) {
                dimLayer = createDimLayer(false);
                root.addView(dimLayer, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
            }
            if (dimInsideParent) {
                additionalDimLayer = createDimLayer(true);
                additionalDimHost.addView(additionalDimLayer, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
            }

            popup.setOnDismissListener(() -> {
                updateRuntimePopupSystemBarDim(this, 0f);
                if (!dismissedByAction && cancelListener != null)
                    cancelListener.onCancel(null);
                removeDimLayer(dimLayer);
                removeDimLayer(additionalDimLayer);
                dimLayer = null;
                additionalDimLayer = null;
                if (dismissListener != null) dismissListener.onDismiss(null);
                if (popupLayerTracked) {
                    popupLayerTracked = false;
                    onRuntimePopupDismissed();
                }
                getWindow().getDecorView().post(RuntimeActivity.this::applyStatusBarPreference);
            });
            try {
                popup.showAtLocation(root, Gravity.CENTER, 0, verticalOffset);
            } catch (WindowManager.BadTokenException error) {
                android.util.Log.w("RuntimeActivity",
                        "Runtime popup deferred because its window token was rejected.", error);
                removeDimLayer(dimLayer);
                removeDimLayer(additionalDimLayer);
                dimLayer = null;
                additionalDimLayer = null;
                popup = null;
                showRetryCount++;
                scheduleShowWhenWindowReady();
                return;
            }
            if (!popupLayerTracked) {
                popupLayerTracked = true;
                onRuntimePopupShown();
            }
            updateRuntimePopupSystemBarDim(this, dimAmount);
            if (dimLayer instanceof AppPopupDimLayer)
                ((AppPopupDimLayer) dimLayer).attach(popup, root);
            resizeResponsiveDialogs();
        }

        private void scheduleShowWhenWindowReady() {
            if (showRetryScheduled || dismissedByAction || isFinishing() || isDestroyed()) return;
            if (showRetryCount >= 120) {
                android.util.Log.e("RuntimeActivity",
                        "Popup not shown because the runtime window never received a token.");
                return;
            }
            showRetryScheduled = true;
            getWindow().getDecorView().postDelayed(() -> {
                showRetryScheduled = false;
                if (dismissedByAction || isFinishing() || isDestroyed()) return;
                if (root != null && root.isAttachedToWindow() && root.getWindowToken() != null) {
                    showRetryCount = 0;
                    show();
                    return;
                }
                showRetryCount++;
                scheduleShowWhenWindowReady();
            }, 16L);
        }

        void dismiss() {
            dismissedByAction = true;
            showRetryScheduled = false;
            if (popup != null && popup.isShowing()) popup.dismiss();
        }

        boolean isShowing() {
            return popup != null && popup.isShowing();
        }

        boolean isShowingOrPending() {
            return isShowing() || showRetryScheduled;
        }

        void setSize(int sideMarginDp, int maxWidthDp, int requestedHeight) {
            int availableWidth = Math.max(dp(1),
                    currentViewportWidthPx() - dp(sideMarginDp));
            int width = Math.min(availableWidth, dp(maxWidthDp));
            int height = requestedHeight;
            if (safeViewportSizing) {
                int maxHeight = availableEdgeSwipePopupHeight();
                height = fitRuntimePopupContent(panel, width, maxHeight);
                verticalOffset = runtimePopupSafeCenterOffset();
            } else if (height == ViewGroup.LayoutParams.WRAP_CONTENT) {
                panel.measure(
                        View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                height = Math.max(dp(1), panel.getMeasuredHeight());
            }
            requestedWidth = width;
            requestedPopupHeight = height;
            if (popup != null && popup.isShowing())
                popup.update(0, verticalOffset, width, height);
        }

        private View createDimLayer(boolean additional) {
            View layer;
            if (!additional && diffuseHaloEnabled) {
                int color = Color.argb(Math.round(dimAmount * 255), 0, 0, 0);
                AppPopupDimLayer haloDim = new AppPopupDimLayer(
                        RuntimeActivity.this, color, diffuseHaloCornerRadiusDp);
                haloDim.setHaloVisible(dimAmount > 0f);
                layer = haloDim;
            } else {
                layer = new View(RuntimeActivity.this);
                updateDimLayer(layer, additional);
            }
            layer.setClickable(true);
            if (cancelable) layer.setOnClickListener(view -> cancel());
            return layer;
        }

        private void updateDimLayer(View layer, boolean additional) {
            if (layer != null) {
                int color = Color.argb(Math.round(dimAmount * 255), 0, 0, 0);
                if (layer instanceof AppPopupDimLayer) {
                    AppPopupDimLayer haloDim = (AppPopupDimLayer) layer;
                    haloDim.setDimColor(color);
                    haloDim.setHaloVisible(dimAmount > 0f);
                } else if (additional && additionalDimCornerRadiusDp > 0) {
                    layer.setBackground(roundDrawable(color,
                            dp(additionalDimCornerRadiusDp), Color.TRANSPARENT));
                } else {
                    layer.setBackgroundColor(color);
                }
            }
        }

        private void removeDimLayer(View layer) {
            if (layer != null && layer.getParent() instanceof ViewGroup)
                ((ViewGroup) layer.getParent()).removeView(layer);
        }

        private void cancel() {
            if (!cancelable) return;
            if (popup != null && popup.isShowing()) popup.dismiss();
        }
    }

    private void showRuntimeDialog(RuntimePopup popup) {
        popup.show();
    }

    private void onRuntimePopupShown() {
        activeRuntimePopupCount++;
        if (activeRuntimePopupCount != 1) return;
        if (gamepadControls != null) gamepadControls.setInputEnabled(false);
    }

    private void onRuntimePopupDismissed() {
        activeRuntimePopupCount = Math.max(0, activeRuntimePopupCount - 1);
        if (activeRuntimePopupCount != 0) return;
        if (gamepadControls != null) gamepadControls.setInputEnabled(true);
    }

    private void showRuntimeDialog(Dialog dialog) {
        Window window = dialog.getWindow();
        applyStatusBarPreference(window);
        trackRuntimeDialogSystemBars(dialog);
        dialog.setOnShowListener(ignored ->
                applyStatusBarPreference(dialog.getWindow()));
        dialog.show();
        if (dialog.getWindow() != null)
            AppPopupScrollbars.hide(dialog.getWindow().getDecorView());
        applyStatusBarPreference(dialog.getWindow());
        if (dialog.isShowing())
            updateRuntimePopupSystemBarDim(dialog, window.getAttributes().dimAmount);
    }

    private RuntimeGlassSurface createRuntimeGlassSurface(int cornerRadiusDp) {
        return createRuntimeGlassSurface(cornerRadiusDp, GlassEffectLevels.LEVEL_1);
    }

    private RuntimeGlassSurface createRuntimeGlassSurface(int cornerRadiusDp, int blurLevel) {
        return createRuntimeGlassSurface(cornerRadiusDp, blurLevel,
                gameplayBlurTarget, EDGE_PANEL_STROKE_COLOR);
    }

    private RuntimeGlassSurface createRuntimeGlassSurface(int cornerRadiusDp, int blurLevel,
            int borderColor) {
        return createRuntimeGlassSurface(cornerRadiusDp, blurLevel,
                gameplayBlurTarget, borderColor);
    }

    private RuntimeGlassSurface createRuntimeGlassSurface(int cornerRadiusDp, int blurLevel,
            BlurTarget blurTarget, int borderColor) {
        return createRuntimeGlassSurface(cornerRadiusDp, blurLevel, blurTarget,
                borderColor, GlassEffectLevels.overlayColor(blurLevel));
    }

    private RuntimeGlassSurface createEdgeMenuGlassSurface(int cornerRadiusDp,
            int blurLevel) {
        return createEdgeMenuGlassSurface(cornerRadiusDp, blurLevel,
                gameplayBlurTarget, EDGE_PANEL_STROKE_COLOR);
    }

    private RuntimeGlassSurface createEdgeMenuGlassSurface(int cornerRadiusDp,
            int blurLevel, int borderColor) {
        return createEdgeMenuGlassSurface(cornerRadiusDp, blurLevel,
                gameplayBlurTarget, borderColor);
    }

    private RuntimeGlassSurface createEdgeMenuGlassSurface(int cornerRadiusDp,
            int blurLevel, BlurTarget blurTarget, int borderColor) {
        return createRuntimeGlassSurface(cornerRadiusDp, blurLevel, blurTarget, borderColor);
    }

    private RuntimePopup createEdgeMenuPopup() {
        RuntimePopup popup = new RuntimePopup();
        if (frostedGlassActive) {
            popup.setGlassOverlayColor(
                    GlassEffectLevels.overlayColor(GlassEffectLevels.POPUP));
            popup.setGlassBorderColor(Color.TRANSPARENT);
            popup.setWindowElevationDp(6);
            popup.setDimAmount(RUNTIME_POPUP_DIM_AMOUNT);
        } else {
            popup.setDiffuseHaloEnabled(true, 24);
            popup.setWindowElevationDp(0);
            popup.setDimAmount(RUNTIME_POPUP_DIM_AMOUNT);
        }
        return popup;
    }

    private FrameLayout createNeumorphicControlSurface(View content, int cornerRadiusDp,
            int fillColor, int depthDp) {
        return createNeumorphicControlSurface(content, cornerRadiusDp, fillColor, depthDp, false);
    }

    private FrameLayout createNeumorphicControlSurface(View content, int cornerRadiusDp,
            int fillColor, int depthDp, boolean wrapContentWidth) {
        int shadowDepth = dp(depthDp);
        int shadowInset = Math.round(shadowDepth * 1.7f);
        View shadow = new View(this);
        shadow.setBackground(new NeumorphicCardDrawable(fillColor,
                COLOR_NEUMORPHIC_LIGHT, COLOR_NEUMORPHIC_DARK,
                dp(cornerRadiusDp), shadowDepth, shadowDepth));
        shadow.setClickable(false);
        shadow.setFocusable(false);
        shadow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        FrameLayout surface = new FrameLayout(this) {
            @Override protected void onLayout(boolean changed, int left, int top,
                    int right, int bottom) {
                super.onLayout(changed, left, top, right, bottom);
                int width = right - left;
                int height = bottom - top;
                shadow.layout(-shadowInset, -shadowInset,
                        width + shadowInset, height + shadowInset);
            }
        };
        surface.setClipChildren(false);
        surface.setClipToPadding(false);
        surface.addView(shadow, new FrameLayout.LayoutParams(0, 0));

        content.setBackground(null);
        content.setElevation(0f);
        content.setStateListAnimator(null);
        surface.addView(content, new FrameLayout.LayoutParams(
                wrapContentWidth ? ViewGroup.LayoutParams.WRAP_CONTENT
                        : ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        return surface;
    }

    private void updateNeumorphicControlFill(FrameLayout surface, int cornerRadiusDp,
            int fillColor, int depthDp) {
        if (surface == null || surface.getChildCount() == 0) return;
        View shadow = surface.getChildAt(0);
        int shadowDepth = dp(depthDp);
        shadow.setBackground(new NeumorphicCardDrawable(fillColor,
                COLOR_NEUMORPHIC_LIGHT, COLOR_NEUMORPHIC_DARK,
                dp(cornerRadiusDp), shadowDepth, shadowDepth));
    }

    private RuntimeGlassSurface createRuntimeGlassSurface(int cornerRadiusDp, int blurLevel,
            BlurTarget blurTarget, int borderColor, int overlayColor) {
        RuntimeGlassSurface surface = new RuntimeGlassSurface(this,
                frostedGlassActive ? blurTarget : null,
                dp(cornerRadiusDp), borderColor, blurLevel, overlayColor);
        runtimeGlassSurfaces.add(surface);
        surface.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) {
                surface.setBlurAutoUpdate(activityResumed
                        && shouldUpdateRuntimeGlassSurface(surface));
                refreshRuntimeGlassVisibility();
            }

            @Override public void onViewDetachedFromWindow(View view) {
                surface.setBlurAutoUpdate(false);
                runtimeGlassSurfaces.remove(surface);
                refreshRuntimeGlassVisibility();
            }
        });
        surface.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> {
                    surface.setBlurAutoUpdate(activityResumed
                            && shouldUpdateRuntimeGlassSurface(surface));
                    refreshRuntimeGlassVisibility();
                });
        surface.setBlurAutoUpdate(activityResumed
                && shouldUpdateRuntimeGlassSurface(surface));
        return surface;
    }

    private boolean shouldUpdateRuntimeGlassSurface(RuntimeGlassSurface surface) {
        return surface != null && surface.isShown();
    }

    private void refreshRuntimeGlassVisibility() {
        boolean visible = nativeGlassBlurView != null && nativeGlassBlurView.isShown();
        boolean frameInvalidationNeeded = false;
        ArrayList<GamepadControlView.GlassOcclusion> occlusions = new ArrayList<>();
        for (RuntimeGlassSurface surface : runtimeGlassSurfaces) {
            if (surface.isShown()) {
                visible = true;
                if ((surface.isBlurAutoUpdateEnabled() || surface.isExternallyRefreshed())
                        && surface.frameSourceInvalidationEnabled())
                    frameInvalidationNeeded = true;
                if (!surface.occludesGamepad()) continue;
                android.graphics.Rect visibleBounds = new android.graphics.Rect();
                if (surface.getGlobalVisibleRect(visibleBounds) && !visibleBounds.isEmpty()) {
                    RectF bounds = new RectF(visibleBounds);
                    occlusions.add(new GamepadControlView.GlassOcclusion(
                            bounds, surface.glassCornerRadiusPx()));
                }
            }
        }
        for (BlurView blurView : externalRuntimeGlassBlurViews) {
            if (!blurView.isShown()) continue;
            visible = true;
            frameInvalidationNeeded = true;
            if (nonOccludingRuntimeGlassBlurViews.contains(blurView)) continue;
            android.graphics.Rect visibleBounds = new android.graphics.Rect();
            if (blurView.getWidth() > 0 && blurView.getHeight() > 0
                    && blurView.getGlobalVisibleRect(visibleBounds)
                    && !visibleBounds.isEmpty()) {
                RectF bounds = new RectF(visibleBounds);
                Integer cornerRadiusDp = externalRuntimeGlassBlurRadii.get(blurView);
                occlusions.add(new GamepadControlView.GlassOcclusion(
                        bounds, dp(cornerRadiusDp == null
                                ? AppPopupDimensions.UPDATE_PANEL_CORNER_RADIUS_DP
                                : cornerRadiusDp)));
            }
        }
        runtimeGlassVisible = visible;
        runtimeGlassFrameInvalidationNeeded = frameInvalidationNeeded;
        if (gamepadControls != null)
            gamepadControls.setGlassOcclusions(occlusions);
    }

    void registerRuntimePopupGlassBlurView(BlurView blurView) {
        registerRuntimePopupGlassBlurView(blurView, true,
                AppPopupDimensions.UPDATE_PANEL_CORNER_RADIUS_DP);
    }

    void registerRuntimePopupGlassBlurView(BlurView blurView, boolean occludesGamepad) {
        registerRuntimePopupGlassBlurView(blurView, occludesGamepad,
                AppPopupDimensions.UPDATE_PANEL_CORNER_RADIUS_DP);
    }

    void registerRuntimePopupGlassBlurView(BlurView blurView, boolean occludesGamepad,
            int cornerRadiusDp) {
        if (blurView == null) return;
        boolean alreadyRegistered = externalRuntimeGlassBlurViews.contains(blurView);
        if (!alreadyRegistered) externalRuntimeGlassBlurViews.add(blurView);
        externalRuntimeGlassBlurRadii.put(blurView, Math.max(0, cornerRadiusDp));
        if (occludesGamepad) nonOccludingRuntimeGlassBlurViews.remove(blurView);
        else nonOccludingRuntimeGlassBlurViews.add(blurView);
        if (!alreadyRegistered) {
            blurView.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View view) {
                    refreshRuntimeGlassVisibility();
                }

                @Override public void onViewDetachedFromWindow(View view) {
                    externalRuntimeGlassBlurViews.remove(blurView);
                    nonOccludingRuntimeGlassBlurViews.remove(blurView);
                    externalRuntimeGlassBlurRadii.remove(blurView);
                    refreshRuntimeGlassVisibility();
                }
            });
            blurView.addOnLayoutChangeListener((view, left, top, right, bottom,
                    oldLeft, oldTop, oldRight, oldBottom) -> refreshRuntimeGlassVisibility());
        }
        refreshRuntimeGlassVisibility();
    }

    void unregisterRuntimePopupGlassBlurView(BlurView blurView) {
        if (blurView == null) return;
        externalRuntimeGlassBlurViews.remove(blurView);
        nonOccludingRuntimeGlassBlurViews.remove(blurView);
        externalRuntimeGlassBlurRadii.remove(blurView);
        refreshRuntimeGlassVisibility();
    }

    private void updateRuntimeGlassFrameSource(int width, int height, int[] pixels) {
        FrameView source = runtimeGlassFrameSource;
        if (source == null || nativeGlassBlurView != null && nativeGlassBlurView.isShown()
                || !runtimeGlassVisible && !runtimeCommandPopupPriming
                || !activityResumed) return;
        long now = SystemClock.elapsedRealtime();
        if (now - lastRuntimeGlassFrameAt < 33) return;
        lastRuntimeGlassFrameAt = now;
        synchronized (latestFramebufferLock) {
            source.frame(width, height, pixels);
            CanvasDecorationView decoration = runtimeGlassDecorationSource;
            if (decoration != null) decoration.setSourceSize(width, height);
        }
        if (runtimeGlassFrameInvalidationNeeded)
            runOnUiThread(this::invalidateVisibleRuntimeGlassViews);
    }

    private boolean primeRuntimeGlassFrameSource() {
        FrameView source = runtimeGlassFrameSource;
        if (source == null || nativeGlassBlurView != null && nativeGlassBlurView.isShown())
            return false;
        synchronized (latestFramebufferLock) {
            if (latestFramebufferPixels == null
                    || latestFramebufferWidth <= 0 || latestFramebufferHeight <= 0)
                return false;
            source.frame(latestFramebufferWidth, latestFramebufferHeight,
                    latestFramebufferPixels);
            CanvasDecorationView decoration = runtimeGlassDecorationSource;
            if (decoration != null)
                decoration.setSourceSize(latestFramebufferWidth, latestFramebufferHeight);
        }
        lastRuntimeGlassFrameAt = SystemClock.elapsedRealtime();
        return true;
    }

    private void showCommandPopupAfterSourceFrame(NativeScreen snapshot, View anchor,
            int bottomInset, boolean gameplayVisible, boolean sourcePrimed) {
        int generation = ++pendingCommandPopupGeneration;
        Runnable showPopup = () -> {
            if (generation != pendingCommandPopupGeneration || stopping
                    || isFinishing() || isDestroyed()) return;
            runtimeCommandPopupPriming = false;
            overlays.showCommands(snapshot, anchor, bottomInset, gameplayVisible,
                    Math.max(cutoutSafeInsetLeft, navigationBarInsetLeft));
        };
        if (!gameplayVisible || !sourcePrimed || root == null) {
            runtimeCommandPopupPriming = false;
            showPopup.run();
            return;
        }

        runtimeCommandPopupPriming = true;
        gameplayBlurTarget.invalidate();
        root.invalidate();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                && root.isHardwareAccelerated()) {
            ViewTreeObserver observer = root.getViewTreeObserver();
            if (observer.isAlive()) {
                observer.registerFrameCommitCallback(
                        () -> runOnUiThread(showPopup));
                return;
            }
        }
        root.postOnAnimation(() -> root.postOnAnimation(showPopup));
    }

    private void invalidateVisibleRuntimeGlassViews() {
        if (nativeGlassBlurView != null && nativeGlassBlurView.isShown())
            nativeGlassBlurView.postInvalidate();
        for (RuntimeGlassSurface surface : new ArrayList<>(runtimeGlassSurfaces)) {
            if (surface.isShown()
                    && (surface.isBlurAutoUpdateEnabled() || surface.isExternallyRefreshed())
                    && surface.frameSourceInvalidationEnabled())
                surface.invalidateBlur();
        }
        for (BlurView blurView : new ArrayList<>(externalRuntimeGlassBlurViews)) {
            if (blurView.isShown()) blurView.postInvalidate();
        }
    }

    BlurTarget updatePopupGlassBlurTarget() {
        return frostedGlassActive ? gameplayBlurTarget : null;
    }

    boolean isRuntimeFrostedGlassActive() {
        return frostedGlassActive;
    }

    private void applyRuntimeInsets(WindowInsets insets) {
        if (root == null || gamePane == null || controlsLayer == null) return;
        boolean statusBarVisibleInCurrentMode =
                !isGameplayCanvasActive() || statusBarVisible;
        int safeLeft = 0;
        int safeTop = 0;
        int safeRight = 0;
        int safeBottom = 0;
        int navigationLeft = 0;
        int navigationRight = 0;
        int navigationBottom = 0;
        int stableNavigationBottom = 0;
        int imeBottomInset = 0;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                && insets.isVisible(WindowInsets.Type.ime())) {
            imeBottomInset = insets.getInsets(WindowInsets.Type.ime()).bottom;
        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R
                && isTextInputAdjustingForIme()) {
            imeBottomInset = legacyImeBottomInset;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            visibleStatusBarInsetTop =
                    insets.getInsets(WindowInsets.Type.statusBars()).top;
            popupStableStatusBarInsetTop =
                    insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top;
            stableNavigationBottom =
                    insets.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars()).bottom;
        } else if (statusBarVisibleInCurrentMode) {
            visibleStatusBarInsetTop = Math.max(
                    insets.getStableInsetTop(), insets.getSystemWindowInsetTop());
            popupStableStatusBarInsetTop = visibleStatusBarInsetTop;
        } else {
            visibleStatusBarInsetTop = 0;
            popupStableStatusBarInsetTop = Math.max(
                    insets.getStableInsetTop(), insets.getSystemWindowInsetTop());
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            android.graphics.Insets navigationInsets =
                    insets.getInsets(WindowInsets.Type.navigationBars());
            navigationLeft = Math.max(navigationInsets.left, insets.getStableInsetLeft());
            navigationRight = Math.max(navigationInsets.right, insets.getStableInsetRight());
            navigationBottom = Math.max(navigationInsets.bottom, insets.getStableInsetBottom());
        } else {
            navigationLeft = Math.max(
                    insets.getSystemWindowInsetLeft(), insets.getStableInsetLeft());
            navigationRight = Math.max(
                    insets.getSystemWindowInsetRight(), insets.getStableInsetRight());
            navigationBottom = Math.max(0, insets.getStableInsetBottom());
            // TextField focus alone does not mean the keyboard is visible.
            // Use the current system inset when the IME is actually hidden,
            // so transparent glass input still avoids a visible button bar.
            if (navigationBottom == 0
                    && !isRuntimeImeVisible(getWindow().getDecorView()))
                navigationBottom = Math.max(0, insets.getSystemWindowInsetBottom());
        }
        navigationBarPopupInsetBottom = Math.max(navigationBottom, stableNavigationBottom);
        if (isCanvasStretchToFillActive()) {
            // Canvas stretch intentionally uses the hidden navigation area.
            navigationLeft = 0;
            navigationRight = 0;
            navigationBottom = 0;
        }
        if (isFullScreenModeEnabled()) {
            navigationLeft = 0;
            navigationRight = 0;
            navigationBottom = 0;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R
                && isTextInputAdjustingForIme()
                && !isLegacyFrostedTextInputActive()) {
            // Android already fits non-glass input above system bars. Frosted
            // input stays edge-to-edge so its backdrop reaches the nav bar;
            // the native UI retains the actual insets above.
            navigationLeft = 0;
            navigationRight = 0;
            navigationBottom = 0;
        }
        if (cameraSafeAreaEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            android.view.DisplayCutout cutout = insets.getDisplayCutout();
            if (cutout != null) {
                safeLeft = cutout.getSafeInsetLeft();
                safeTop = cutout.getSafeInsetTop();
                safeRight = cutout.getSafeInsetRight();
                safeBottom = cutout.getSafeInsetBottom();
            }
        }
        cutoutSafeInsetLeft = safeLeft;
        cutoutSafeInsetTop = safeTop;
        cutoutSafeInsetRight = safeRight;
        cutoutSafeInsetBottom = safeBottom;
        navigationBarInsetLeft = navigationLeft;
        navigationBarInsetRight = navigationRight;
        navigationBarInsetBottom = navigationBottom;
        boolean editingTextInput = isTextInputAdjustingForIme();
        boolean legacyTextInput = Build.VERSION.SDK_INT < Build.VERSION_CODES.R
                && editingTextInput;
        boolean fitLegacyTextInput = !editingTextInput || legacyTextInput;
        boolean stretchCanvas = isCanvasStretchToFillActive();
        int topInset;
        if (stretchCanvas) {
            topInset = statusBarVisibleInCurrentMode ? insets.getStableInsetTop() : 0;
            if (statusBarVisibleInCurrentMode && topInset <= 0)
                topInset = insets.getSystemWindowInsetTop();
        } else {
            topInset = fitLegacyTextInput && statusBarVisibleInCurrentMode
                    ? insets.getStableInsetTop() : 0;
            if (fitLegacyTextInput && statusBarVisibleInCurrentMode && topInset <= 0)
                topInset = insets.getSystemWindowInsetTop();
        }
        statusBarInsetTop = Math.max(0, topInset);
        boolean fullScreenMode = isFullScreenModeEnabled();
        int fpsEdgePadding = dp(12);
        if (fpsOverlay != null) {
            FrameLayout.LayoutParams fpsParams =
                    (FrameLayout.LayoutParams) fpsOverlay.getLayoutParams();
            int fpsTop = (fullScreenMode ? 0
                    : Math.max(statusBarInsetTop, cutoutSafeInsetTop)) + fpsEdgePadding;
            int fpsRight = (fullScreenMode ? 0
                    : Math.max(cutoutSafeInsetRight, navigationBarInsetRight)) + fpsEdgePadding;
            if (fpsParams.topMargin != fpsTop || fpsParams.rightMargin != fpsRight) {
                fpsParams.topMargin = fpsTop;
                fpsParams.rightMargin = fpsRight;
                fpsOverlay.setLayoutParams(fpsParams);
            }
        }
        FrameLayout.LayoutParams gameParams =
                (FrameLayout.LayoutParams)gamePane.getLayoutParams();
        if (gameParams.topMargin != statusBarInsetTop) {
            gameParams.topMargin = statusBarInsetTop;
            gamePane.setLayoutParams(gameParams);
        }
        FrameLayout.LayoutParams nativeParams =
                (FrameLayout.LayoutParams)nativeScreen.getLayoutParams();
        int nativeTopInset = fullScreenMode ? 0
                : Math.max(statusBarInsetTop, cutoutSafeInsetTop);
        int nativeBottomInset = fullScreenMode ? 0
                : nativeVisible && textInputPanel == null
                        ? Math.max(Math.max(cutoutSafeInsetBottom, navigationBarInsetBottom),
                                imeBottomInset)
                        : Math.max(cutoutSafeInsetBottom, navigationBarInsetBottom);
        int nativeLeftInset = fullScreenMode ? 0
                : Math.max(cutoutSafeInsetLeft, navigationBarInsetLeft);
        int nativeRightInset = fullScreenMode ? 0
                : Math.max(cutoutSafeInsetRight, navigationBarInsetRight);
        if (nativeParams.topMargin != nativeTopInset
                || nativeParams.leftMargin != nativeLeftInset
                || nativeParams.rightMargin != nativeRightInset
                || nativeParams.bottomMargin != nativeBottomInset) {
            nativeParams.topMargin = nativeTopInset;
            nativeParams.leftMargin = nativeLeftInset;
            nativeParams.rightMargin = nativeRightInset;
            nativeParams.bottomMargin = nativeBottomInset;
            nativeScreen.setLayoutParams(nativeParams);
        }
        FrameLayout.LayoutParams controlsParams =
                (FrameLayout.LayoutParams)controlsLayer.getLayoutParams();
        // Keep gamepad coordinates anchored to the full window. Insets affect
        // the canvas and other UI, not the gamepad template's origin or size.
        if (controlsParams.topMargin != 0 || controlsParams.leftMargin != 0
                || controlsParams.rightMargin != 0 || controlsParams.bottomMargin != 0) {
            controlsParams.topMargin = 0;
            controlsParams.leftMargin = 0;
            controlsParams.rightMargin = 0;
            controlsParams.bottomMargin = 0;
            controlsLayer.setLayoutParams(controlsParams);
        }
        if (gamepadControls != null) gamepadControls.setCoordinateOriginTopInset(0);
        int gamepadSafeLeft = fullScreenMode ? 0
                : Math.max(cutoutSafeInsetLeft, navigationBarInsetLeft);
        int gamepadSafeTop = fullScreenMode ? 0 : cutoutSafeInsetTop;
        int gamepadSafeRight = fullScreenMode ? 0
                : Math.max(cutoutSafeInsetRight, navigationBarInsetRight);
        int gamepadSafeBottom = fullScreenMode ? 0
                : Math.max(cutoutSafeInsetBottom, navigationBarInsetBottom);
        if (gamepadControls != null) gamepadControls.setSafeInsets(
                gamepadSafeLeft, gamepadSafeTop, gamepadSafeRight, gamepadSafeBottom);
        if (autoClickOverlay != null) autoClickOverlay.setSafeInsets(
                fullScreenMode ? 0
                        : Math.max(cutoutSafeInsetLeft, navigationBarInsetLeft),
                fullScreenMode ? 0 : Math.max(statusBarInsetTop, cutoutSafeInsetTop),
                fullScreenMode ? 0
                        : Math.max(cutoutSafeInsetRight, navigationBarInsetRight),
                fullScreenMode ? 0
                        : Math.max(cutoutSafeInsetBottom, navigationBarInsetBottom));
        updateEdgeMenuSafeInsets();
        if (textInputPanel != null) {
            FrameLayout.LayoutParams inputParams =
                    (FrameLayout.LayoutParams)textInputPanel.getLayoutParams();
            int inputTop = Math.max(visibleStatusBarInsetTop, cutoutSafeInsetTop);
            int inputLeft = Math.max(cutoutSafeInsetLeft, navigationBarInsetLeft);
            int inputRight = Math.max(cutoutSafeInsetRight, navigationBarInsetRight);
            int inputBottom = Math.max(Math.max(cutoutSafeInsetBottom,
                    navigationBarInsetBottom), imeBottomInset);
            if (inputParams.topMargin != inputTop
                    || inputParams.leftMargin != inputLeft
                    || inputParams.rightMargin != inputRight
                    || inputParams.bottomMargin != inputBottom) {
                inputParams.topMargin = inputTop;
                inputParams.leftMargin = inputLeft;
                inputParams.rightMargin = inputRight;
                inputParams.bottomMargin = inputBottom;
                textInputPanel.setLayoutParams(inputParams);
            }
        }
        updateCanvasLayout();
    }

    private void updateEdgeMenuSafeInsets() {
        if (edgeMenu == null) return;
        boolean fullScreenMode = isFullScreenModeEnabled();
        edgeMenu.setContentSafeInsets(
                fullScreenMode ? 0
                        : Math.max(cutoutSafeInsetLeft, navigationBarInsetLeft),
                fullScreenMode ? 0
                        : Math.max(statusBarInsetTop, cutoutSafeInsetTop),
                fullScreenMode ? 0
                        : Math.max(cutoutSafeInsetRight, navigationBarInsetRight),
                fullScreenMode ? 0
                        : Math.max(cutoutSafeInsetBottom, navigationBarInsetBottom));
    }

    private void updateLegacyImeBottomInset() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R || root == null) return;
        int inset = 0;
        if (isTextInputAdjustingForIme()) {
            Rect visibleFrame = new Rect();
            getWindow().getDecorView().getWindowVisibleDisplayFrame(visibleFrame);
            int[] rootPosition = new int[2];
            root.getLocationOnScreen(rootPosition);
            int rootBottom = rootPosition[1] + root.getHeight();
            // Measure only the part of this window still covered by the IME.
            // Using the physical display bottom here also counts the navigation
            // area that Android has already removed from a resized, non-glass
            // window, pushing the LCDUI command bar up a second time.
            int obscuredBottom = Math.max(0, rootBottom - visibleFrame.bottom);
            if (obscuredBottom >= dp(120)) inset = obscuredBottom;
        }
        if (legacyImeBottomInset == inset) return;
        legacyImeBottomInset = inset;
        applyStatusBarPreference();
        root.requestApplyInsets();
    }

    private boolean isLandscape() {
        return getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
    }

    private void applyRequestedOrientation() {
        switch (gameSettings.orientationMode) {
            case GameSettings.ORIENTATION_PORTRAIT:
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                break;
            case GameSettings.ORIENTATION_LANDSCAPE:
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
                break;
            default:
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                break;
        }
    }

    private boolean isLandscapeViewport() {
        int width = root == null ? 0 : root.getWidth();
        int height = root == null ? 0 : root.getHeight();
        if (pendingViewportOrientation != Configuration.ORIENTATION_UNDEFINED) {
            boolean pendingLandscape = pendingViewportOrientation
                    == Configuration.ORIENTATION_LANDSCAPE;
            if (width > 0 && height > 0 && (width > height) == pendingLandscape) {
                pendingViewportOrientation = Configuration.ORIENTATION_UNDEFINED;
            } else {
                return pendingLandscape;
            }
        }
        if (width > 0 && height > 0) return width > height;
        width = gamePane == null ? 0 : gamePane.getWidth();
        height = gamePane == null ? 0 : gamePane.getHeight();
        if (width > 0 && height > 0) return width > height;
        width = controlsLayer == null ? 0 : controlsLayer.getWidth();
        height = controlsLayer == null ? 0 : controlsLayer.getHeight();
        if (width > 0 && height > 0) return width > height;
        return isLandscape();
    }

    private void updateCanvasLayout() {
        if (gamePane == null || gamepadControls == null || screen == null
                || screenView == null || gameSettings == null || controlsLayer == null) return;
        // During rotation, use the new configuration until measured bounds catch up;
        // otherwise measured window bounds are more current than Configuration.
        boolean landscape = isLandscapeViewport();
        boolean controlsVisible = initialDisplayReady && gamepadVisibleForSession
                && !nativeVisible && textInputPanel == null;
        if (controlsLayer.getVisibility() != (controlsVisible ? View.VISIBLE : View.GONE)) {
            controlsLayer.setVisibility(controlsVisible ? View.VISIBLE : View.GONE);
        }
        int reservedBottom = 0;
        int reservedLeft = 0;
        int reservedRight = 0;
        boolean separateCanvas = gameSettings.reserveGamepadArea;
        boolean reserveControls = separateCanvas && controlsVisible;
        if (reserveControls && controlsLayer.getWidth() > 0 && controlsLayer.getHeight() > 0) {
            int gamepadGap = dp(8);
            if (landscape) {
                int[] reservedSides = gamepadControls.reservedSideWidths(
                        controlsLayer.getWidth(), controlsLayer.getHeight());
                if (reservedSides[0] > 0) reservedLeft = reservedSides[0] + gamepadGap;
                if (reservedSides[1] > 0) reservedRight = reservedSides[1] + gamepadGap;
            } else {
                reservedBottom = gamepadControls.reservedHeight(
                        gamepadControls.getWidth(), gamepadControls.getHeight());
                if (reservedBottom > 0) reservedBottom += gamepadGap;
            }
        }
        boolean stretchToFill = isCanvasStretchToFillActive();
        int edgeInset = gameSettings.canvasOutlineEnabled ? dp(8) : 0;
        boolean drawBehindSystemSafeAreas = shouldLayCanvasBehindSystemSafeAreas();
        int topSafeInset = drawBehindSystemSafeAreas ? 0
                : Math.max(0, cutoutSafeInsetTop - statusBarInsetTop);
        int topMargin = stretchToFill || drawBehindSystemSafeAreas ? edgeInset
                : Math.max(edgeInset, topSafeInset + edgeInset);
        int bottomSafeInset = drawBehindSystemSafeAreas ? 0
                : Math.max(cutoutSafeInsetBottom, navigationBarInsetBottom);
        int leftSafeInset = drawBehindSystemSafeAreas ? 0
                : Math.max(cutoutSafeInsetLeft, navigationBarInsetLeft);
        int rightSafeInset = drawBehindSystemSafeAreas ? 0
                : Math.max(cutoutSafeInsetRight, navigationBarInsetRight);
        int bottomMargin = stretchToFill ? edgeInset
                : Math.max(reservedBottom, bottomSafeInset) + edgeInset;
        int leftMargin = stretchToFill ? edgeInset
                : Math.max(reservedLeft, leftSafeInset) + edgeInset;
        int rightMargin = stretchToFill ? edgeInset
                : Math.max(reservedRight, rightSafeInset) + edgeInset;
        if (drawBehindSystemSafeAreas) topMargin = edgeInset;
        FrameLayout.LayoutParams params =
                (FrameLayout.LayoutParams)screenView.getLayoutParams();
        if (params.width != FrameLayout.LayoutParams.MATCH_PARENT
                || params.height != FrameLayout.LayoutParams.MATCH_PARENT
                || params.gravity != (Gravity.TOP | Gravity.LEFT)
                || params.topMargin != topMargin
                || params.bottomMargin != bottomMargin
                || params.leftMargin != leftMargin
                || params.rightMargin != rightMargin) {
            params.width = FrameLayout.LayoutParams.MATCH_PARENT;
            params.height = FrameLayout.LayoutParams.MATCH_PARENT;
            params.gravity = Gravity.TOP | Gravity.LEFT;
            params.topMargin = topMargin;
            params.bottomMargin = bottomMargin;
            params.leftMargin = leftMargin;
            params.rightMargin = rightMargin;
            screenView.setLayoutParams(params);
        }
        FrameLayout.LayoutParams decorationParams =
                (FrameLayout.LayoutParams)canvasDecoration.getLayoutParams();
        if (decorationParams.width != FrameLayout.LayoutParams.MATCH_PARENT
                || decorationParams.height != FrameLayout.LayoutParams.MATCH_PARENT
                || decorationParams.gravity != (Gravity.TOP | Gravity.LEFT)
                || decorationParams.topMargin != topMargin
                || decorationParams.bottomMargin != bottomMargin
                || decorationParams.leftMargin != leftMargin
                || decorationParams.rightMargin != rightMargin) {
            decorationParams.width = FrameLayout.LayoutParams.MATCH_PARENT;
            decorationParams.height = FrameLayout.LayoutParams.MATCH_PARENT;
            decorationParams.gravity = Gravity.TOP | Gravity.LEFT;
            decorationParams.topMargin = topMargin;
            decorationParams.bottomMargin = bottomMargin;
            decorationParams.leftMargin = leftMargin;
            decorationParams.rightMargin = rightMargin;
            canvasDecoration.setLayoutParams(decorationParams);
        }
        int canvasScale = separateCanvas || stretchToFill ? 100 : gameSettings.canvasScale;
        int canvasPosition = separateCanvas ? (landscape ? 1 : 0) : gameSettings.canvasPosition;
        screen.setCanvasPresentation(canvasScale, canvasPosition, stretchToFill);
        if (runtimeGlassFrameSource != null) {
            FrameLayout.LayoutParams paneParams =
                    (FrameLayout.LayoutParams) gamePane.getLayoutParams();
            FrameLayout.LayoutParams screenParams =
                    (FrameLayout.LayoutParams) screenView.getLayoutParams();
            FrameLayout.LayoutParams sourceParams = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    Gravity.TOP | Gravity.LEFT);
            sourceParams.topMargin = paneParams.topMargin + screenParams.topMargin;
            sourceParams.bottomMargin = paneParams.bottomMargin + screenParams.bottomMargin;
            sourceParams.leftMargin = paneParams.leftMargin + screenParams.leftMargin;
            sourceParams.rightMargin = paneParams.rightMargin + screenParams.rightMargin;
            runtimeGlassFrameSource.setLayoutParams(sourceParams);
            runtimeGlassFrameSource.setCanvasPresentation(
                    canvasScale, canvasPosition, stretchToFill);
            if (runtimeGlassDecorationSource != null) {
                FrameLayout.LayoutParams liveDecorationParams =
                        (FrameLayout.LayoutParams) canvasDecoration.getLayoutParams();
                FrameLayout.LayoutParams sourceDecorationParams =
                        new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                Gravity.TOP | Gravity.LEFT);
                sourceDecorationParams.topMargin =
                        paneParams.topMargin + liveDecorationParams.topMargin;
                sourceDecorationParams.bottomMargin =
                        paneParams.bottomMargin + liveDecorationParams.bottomMargin;
                sourceDecorationParams.leftMargin =
                        paneParams.leftMargin + liveDecorationParams.leftMargin;
                sourceDecorationParams.rightMargin =
                        paneParams.rightMargin + liveDecorationParams.rightMargin;
                runtimeGlassDecorationSource.setLayoutParams(sourceDecorationParams);
                runtimeGlassDecorationSource.setCanvasPresentation(
                        canvasScale, canvasPosition, stretchToFill);
                runtimeGlassDecorationSource.setOutlineEnabled(
                        gameSettings.canvasOutlineEnabled);
            }
        }
        canvasDecoration.setCanvasPresentation(canvasScale, canvasPosition, stretchToFill);
        canvasDecoration.setOutlineEnabled(gameSettings.canvasOutlineEnabled);
        if (videoOutput != null) videoOutput.updateLayout();
    }

    private void configureDisplayCutoutWindow() {
        cameraSafeAreaEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return;
        WindowManager.LayoutParams attributes = getWindow().getAttributes();
        int mode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                ? WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                : WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        if (attributes.layoutInDisplayCutoutMode != mode) {
            attributes.layoutInDisplayCutoutMode = mode;
            getWindow().setAttributes(attributes);
        }
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable roundDrawable(int color, int radiusPx, int strokeColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radiusPx);
        drawable.setStroke(dp(1), strokeColor);
        return drawable;
    }

    private void setRuntimeFocusOutline(View view, int radiusDp, int normalFill,
            int focusedFill) {
        if (!frostedGlassActive || view == null) return;
        view.setFocusable(true);
        view.setBackground(roundDrawable(normalFill, dp(radiusDp), Color.TRANSPARENT));
        view.setOnFocusChangeListener((focusedView, focused) ->
                focusedView.setBackground(roundDrawable(
                        focused ? focusedFill : normalFill, dp(radiusDp),
                        focused ? UI_FOCUS_ACCENT : Color.TRANSPARENT)));
    }

    private void styleMemoryInput(EditText field, boolean compact) {
        styleMemoryInput(field, compact, 12);
    }

    private void styleMemoryInput(EditText field, boolean compact, int cornerRadiusDp) {
        int verticalPadding = dp(compact ? 8 : 10);
        NativeTextFieldStyle.apply(field);
        if (frostedGlassActive) {
            StateListDrawable outline = new StateListDrawable();
            outline.addState(new int[]{android.R.attr.state_focused},
                    roundDrawable(Color.TRANSPARENT, dp(cornerRadiusDp), UI_ACCENT));
            outline.addState(new int[]{android.R.attr.state_pressed},
                    new GlassEdgeDrawable(dp(cornerRadiusDp), dp(1)));
            outline.addState(new int[0],
                    new GlassEdgeDrawable(dp(cornerRadiusDp), dp(1)));
            field.setBackground(outline);
        } else {
            field.setBackground(null);
            field.setTextColor(UI_TEXT);
            field.setHintTextColor(0xFF8290A2);
        }
        field.setTextSize(16);
        field.setHeight(dp(AppPopupDimensions.STANDARD_ACTION_MIN_HEIGHT_DP));
        field.setPadding(dp(AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP), verticalPadding,
                dp(AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP), verticalPadding);
    }

    private EditText createKeyboardInput() {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        input.setTextColor(Color.TRANSPARENT);
        input.setBackgroundColor(Color.TRANSPARENT);
        input.setAlpha(0.01f);
        input.setCursorVisible(false);
        // This hidden input must not become the Activity's restored focus target.
        // It is made focusable only while the user explicitly opens the gameplay IME.
        input.setFocusable(false);
        input.setFocusableInTouchMode(false);
        input.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(256)});
        input.addTextChangedListener(new TextWatcher() {
            private boolean clearingCommittedText;
            private int changedStart;
            private int removedCount;
            private int insertedCount;

            @Override public void beforeTextChanged(CharSequence text, int start,
                    int count, int after) { }

            @Override public void onTextChanged(CharSequence text, int start,
                    int before, int count) {
                changedStart = start;
                removedCount = before;
                insertedCount = count;
            }

            @Override public void afterTextChanged(Editable editable) {
                if (clearingCommittedText) return;
                int composingStart = BaseInputConnection.getComposingSpanStart(editable);
                int composingEnd = BaseInputConnection.getComposingSpanEnd(editable);
                int changedEnd = changedStart + insertedCount;
                boolean composing = composingStart >= 0 && composingEnd > composingStart
                        && composingStart < changedEnd && composingEnd > changedStart;
                if (composing) return;

                if (insertedCount > 0 && changedStart >= 0
                        && changedEnd <= editable.length()) {
                    String committed = editable.subSequence(changedStart, changedEnd).toString();
                    clearingCommittedText = true;
                    editable.delete(changedStart, changedEnd);
                    clearingCommittedText = false;
                    for (int offset = 0; offset < committed.length();) {
                        int codePoint = committed.codePointAt(offset);
                        key(codePoint, true);
                        key(codePoint, false);
                        offset += Character.charCount(codePoint);
                    }
                } else if (removedCount > 0) {
                    key(8, true);
                    key(8, false);
                }
            }
        });
        input.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_GO) {
                hideGameKeyboard();
                return true;
            }
            return false;
        });
        return input;
    }

    private void showGameKeyboard() {
        if (keyboardInput == null || textInputPanel != null) return;
        if (edgeMenu != null) edgeMenu.closeMenu();
        getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
        keyboardRequested = true;
        keyboardInput.setFocusable(true);
        keyboardInput.setFocusableInTouchMode(true);
        keyboardInput.setText("");
        keyboardInput.requestFocus();
        keyboardInput.post(() -> {
            if (!keyboardRequested || !hasWindowFocus() || isFinishing() || isDestroyed()) return;
            InputMethodManager manager = (InputMethodManager)
                    getSystemService(INPUT_METHOD_SERVICE);
            if (manager != null)
                manager.showSoftInput(keyboardInput, InputMethodManager.SHOW_IMPLICIT);
        });
    }

    private void hideGameKeyboard() {
        keyboardRequested = false;
        getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                        | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if (keyboardInput == null) return;
        InputMethodManager manager = (InputMethodManager)
                getSystemService(INPUT_METHOD_SERVICE);
        if (manager != null && keyboardInput.getWindowToken() != null)
            manager.hideSoftInputFromWindow(keyboardInput.getWindowToken(), 0);
        keyboardInput.clearFocus();
        keyboardInput.setFocusable(false);
        keyboardInput.setFocusableInTouchMode(false);
    }

    private void showMemoryEditor() {
        if (memoryEditorDisclaimerAccepted) {
            openMemoryEditor();
            return;
        }
        RuntimePopup dialog = createEdgeMenuPopup();
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.PANEL_TOP_PADDING_DP),
                dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.PANEL_BOTTOM_PADDING_DP));
        card.setBackground(roundDrawable(EDGE_PANEL_COLOR, dp(24),
                Color.TRANSPARENT));

        TextView title = new TextView(this);
        title.setText(AppLocalization.text(this, "Trình sửa bộ nhớ"));
        title.setTextColor(UI_TEXT);
        styleRuntimePopupTitle(title);
        card.addView(title);

        TextView description = new TextView(this);
        description.setText(AppLocalization.text(this,
                "Chỉ dành cho game offline. Khi xác nhận, kết nối Internet bên ngoài của game "
                        + "bị chặn đến khi khởi động lại; Wi-Fi/dữ liệu di động và các ứng dụng "
                        + "khác vẫn hoạt động, kết nối local/LAN vẫn được phép. Có xác nhận không?"));
        addRuntimePopupDescription(card, description);

        TextView cancel = dialogAction(AppLocalization.text(this, "Hủy"));
        TextView proceed = primaryDialogAction(AppLocalization.text(this, "Xác nhận"));
        cancel.setTextColor(UI_MUTED);
        proceed.setTextColor(UI_ACCENT);
        addEdgeSwipePopupFooter(card, null, cancel, proceed);
        cancel.setOnClickListener(view -> dialog.dismiss());
        proceed.setOnClickListener(view -> {
            dialog.dismiss();
            openMemoryEditor();
        });

        dialog.setContentView(card);
        dialog.setCancelable(true);
        showRuntimeDialog(dialog);
        registerResponsiveDialog(dialog,
                () -> setDialogWindowSize(dialog,
                        AppPopupDimensions.RUNTIME_DIALOG_SIDE_MARGIN_DP,
                        AppPopupDimensions.WIDE_DIALOG_MAX_WIDTH_DP,
                        ViewGroup.LayoutParams.WRAP_CONTENT),
                null);
    }

    private void openMemoryEditor() {
        sendMemoryEditorRequest(0, "", 0, "", reply -> {
            if (!reply.success) {
                Toast.makeText(this, AppLocalization.text(this, reply.message),
                        Toast.LENGTH_LONG).show();
                return;
            }
            memoryEditorDisclaimerAccepted = true;
            MemoryEditorDialog editor = new MemoryEditorDialog();
            editor.restoreSession(memoryEditorSessionSnapshot);
            memoryEditorSessionSnapshot = null;
            memoryEditorDialog = editor;
            editor.show();
        });
    }

    private final class MemoryEditorDialog {
        private static final long TEMPORARY_HIDE_HOLD_MS = 100L;
        private final String[] filterTypes = {
                "All", "Int8", "Int16", "UInt16", "Int32", "Int64", "Float32", "Float64"
        };
        private final RuntimePopup dialog = createEdgeMenuPopup();
        private final Handler temporaryHideHandler = new Handler(Looper.getMainLooper());
        private final Runnable temporaryHideTask = () -> onTemporaryHideTimeout();
        private final EditText query = new EditText(RuntimeActivity.this);
        private final TextView status = new TextView(RuntimeActivity.this);
        private final LinearLayout results = new LinearLayout(RuntimeActivity.this);
        private final TextView pageLabel = new TextView(RuntimeActivity.this);
        private final LinkedHashSet<Integer> selectedCandidateIds =
                new LinkedHashSet<Integer>();
        private final LinkedHashMap<Integer, String> candidateValues =
                new LinkedHashMap<Integer, String>();
        private final LinkedHashMap<Integer, TextView> liveValueViews =
                new LinkedHashMap<Integer, TextView>();
        private final Handler historyRefreshHandler = new Handler(Looper.getMainLooper());
        private final Runnable historyRefreshTask = () -> refreshHistoryValues();
        private TextView searchAction;
        private View searchActionSurface;
        private FrameLayout resetSearchAction;
        private FrameLayout temporaryHideAction;
        private LinearLayout filterAction;
        private TextView filterValue;
        private MainActivity.IconView dropdownArrow;
        private FrameLayout previousPageAction;
        private FrameLayout nextPageAction;
        private FrameLayout batchEditAction;
        private PopupWindow filterPopup;
        private LinearLayout card;
        private LinearLayout titleRow;
        private FrameLayout modeTabsTrack;
        private View modeTabsSurface;
        private LinearLayout modeTabs;
        private View selectedTabIndicator;
        private LinearLayout searchRow;
        private FrameLayout queryContainer;
        private LinearLayout resultToolbar;
        private LinearLayout pageControls;
        private ScrollView resultsScroll;
        private FrameLayout resultsViewport;
        private FrameLayout landscapeFooter;
        private FrameLayout popupRoot;
        private BlurTarget popupContentBlurTarget;
        private RuntimeGlassSurface dialogGlassSurface;
        private View filterDismissLayer;
        private RuntimeGlassSurface filterGlassOverlay;
        private RuntimePopup batchEditPopup;
        private TextView searchTab;
        private TextView historyTab;
        private boolean landscapeLayout;
        private boolean historyMode;
        private boolean historyRequestPending;
        private boolean hasSearchBaseline;
        private boolean hasRefinedSearch;
        private boolean searchRequestPending;
        private boolean hidePressInProgress;
        private boolean temporarilyHidden;
        private boolean hiddenForBatchEdit;
        private boolean keyboardVisibleBeforeHide;
        private PopupValidationMessage.Field queryValidation;
        private String selectedFilter = "All";
        private int currentPage;
        private int currentPageCount = 1;
        private int initialSearchTotal;
        private int historyTotal;
        private int pendingRestoreScrollY = -1;
        private boolean closing;

        private void onTemporaryHideTimeout() {
            setTemporarilyHidden(hidePressInProgress && dialog.isShowing());
        }

        private void restoreSession(MemoryEditorSessionSnapshot saved) {
            if (saved == null) return;
            query.setText(saved.queryText);
            selectedFilter = saved.selectedFilter;
            currentPage = saved.currentPage;
            currentPageCount = saved.currentPageCount;
            initialSearchTotal = saved.initialSearchTotal;
            historyTotal = saved.historyTotal;
            historyMode = saved.historyMode;
            hasSearchBaseline = saved.hasSearchBaseline;
            hasRefinedSearch = saved.hasRefinedSearch;
            selectedCandidateIds.addAll(saved.selectedCandidateIds);
            candidateValues.putAll(saved.candidateValues);
            pendingRestoreScrollY = saved.scrollY;
        }

        void show() {
            // Keep the approved Memory Editor height and split footer geometry.
            dialog.setSafeViewportSizing(false);
            boolean landscape = getResources().getConfiguration().orientation
                    == Configuration.ORIENTATION_LANDSCAPE;
            landscapeLayout = landscape;
            card = new LinearLayout(RuntimeActivity.this);
            card.setOrientation(LinearLayout.VERTICAL);
            int horizontalPadding = dp(landscape ? 14 : 18);
            card.setPadding(horizontalPadding, dp(landscape ? 10 : 16),
                    horizontalPadding, dp(landscape ? 9 : 14));
            card.setBackground(roundDrawable(EDGE_PANEL_COLOR, dp(24),
                    Color.TRANSPARENT));

            titleRow = new LinearLayout(RuntimeActivity.this);
            titleRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView title = new TextView(RuntimeActivity.this);
            title.setText(AppLocalization.text(RuntimeActivity.this, "Trình sửa bộ nhớ"));
            title.setTextColor(UI_TEXT);
            styleRuntimePopupTitle(title);
            titleRow.addView(title, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            createTemporaryHideAction();
            LinearLayout.LayoutParams temporaryHideParams = new LinearLayout.LayoutParams(
                    dp(40), dp(40));
            temporaryHideParams.rightMargin = dp(2);
            titleRow.addView(temporaryHideAction, temporaryHideParams);
            TextView close = dialogAction(
                    AppLocalization.text(RuntimeActivity.this, "Đóng"));
            close.setTextColor(UI_ACCENT);
            close.setTextSize(14);
            close.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            close.setSingleLine(true);
            titleRow.addView(close);
            close.setOnClickListener(view -> close());

            createFilterAction();
            createBatchEditAction();
            createModeTabs();

            searchRow = new LinearLayout(RuntimeActivity.this);
            searchRow.setOrientation(LinearLayout.HORIZONTAL);
            searchRow.setGravity(Gravity.CENTER_VERTICAL);
            if (!frostedGlassActive) {
                searchRow.setClipChildren(false);
                searchRow.setClipToPadding(false);
            }

            query.setSingleLine(true);
            String queryHintText = AppLocalization.text(RuntimeActivity.this, "Giá trị số");
            query.setHint(queryHintText);
            AppInputHintStyle.apply(query);
            query.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED
                    | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            query.setHintTextColor(0xFF8290A2);
            queryContainer = new FrameLayout(RuntimeActivity.this);
            queryContainer.setClipChildren(false);
            queryContainer.addView(query, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            resetSearchAction = MainActivity.iconButton(RuntimeActivity.this,
                    MainActivity.IconView.YOUTUBE_SEARCHED_FOR, "Tìm mới");
            resetSearchAction.setVisibility(View.GONE);
            resetSearchAction.setOnClickListener(view -> resetSearch());
            resetSearchAction.setFocusable(true);
            View resetSearchIcon = resetSearchAction.getChildAt(0);
            if (resetSearchIcon != null) resetSearchIcon.setTranslationX(-dp(2));
            FrameLayout.LayoutParams resetParams = new FrameLayout.LayoutParams(
                    dp(40), ViewGroup.LayoutParams.MATCH_PARENT,
                    Gravity.RIGHT | Gravity.CENTER_VERTICAL);
            queryContainer.addView(resetSearchAction, resetParams);
            int queryHeight = dp(AppPopupDimensions.STANDARD_ACTION_MIN_HEIGHT_DP);
            LinearLayout.LayoutParams queryParams = new LinearLayout.LayoutParams(
                    0, queryHeight, 1f);
            View querySurface;
            if (frostedGlassActive) {
                query.setBackgroundColor(Color.TRANSPARENT);
                queryContainer.setBackground(memorySearchInputBackground(query.hasFocus()));
                query.setOnFocusChangeListener((view, focused) ->
                        queryContainer.setBackground(memorySearchInputBackground(focused)));
                querySurface = queryContainer;
            } else {
                querySurface = createNeumorphicControlSurface(
                        queryContainer, NativeTextFieldStyle.CORNER_RADIUS_DP,
                        COLOR_NEUMORPHIC_FACE, 4);
            }
            queryValidation = PopupValidationMessage.wrapField(
                    RuntimeActivity.this, querySurface, query);
            queryValidation.setOnVisibilityChangedListener(visible -> {
                if (resetSearchAction != null)
                    resetSearchAction.setVisibility(!visible && hasSearchBaseline && !historyMode
                            ? View.VISIBLE : View.GONE);
            });
            searchRow.addView(queryValidation.view(), queryParams);
            searchAction = primaryDialogAction(
                    AppLocalization.text(RuntimeActivity.this, "Tìm kiếm"));
            searchAction.setTextColor(UI_BACKGROUND);
            searchAction.setTextSize(14);
            searchAction.setBackground(roundDrawable(UI_ACCENT, dp(24), Color.TRANSPARENT));
            searchAction.setMinHeight(dp(AppPopupDimensions.STANDARD_ACTION_MIN_HEIGHT_DP));
            searchAction.setPadding(dp(AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP),
                    dp(AppPopupDimensions.SPACE_3_DP),
                    dp(AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP),
                    dp(AppPopupDimensions.SPACE_3_DP));
            LinearLayout.LayoutParams searchActionParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    frostedGlassActive ? ViewGroup.LayoutParams.WRAP_CONTENT
                            : dp(AppPopupDimensions.STANDARD_ACTION_MIN_HEIGHT_DP));
            searchActionParams.leftMargin = dp(8);
            searchActionSurface = frostedGlassActive
                    ? searchAction
                    : createNeumorphicControlSurface(searchAction, 24, UI_ACCENT, 4, true);
            searchRow.addView(searchActionSurface, searchActionParams);
            setRuntimeFocusOutline(searchAction, 24, UI_ACCENT, UI_ACCENT);
            searchAction.setOnClickListener(view -> animateSearchAction());

            status.setText("");
            status.setTextColor(UI_TEXT);
            status.setTextSize(14);
            status.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
            status.setSingleLine(true);
            status.setPadding(dp(8), dp(4), 0, dp(4));
            updateFilterLabel();
            updateSearchAction();

            resultToolbar = new LinearLayout(RuntimeActivity.this);
            resultToolbar.setOrientation(LinearLayout.HORIZONTAL);
            resultToolbar.setGravity(Gravity.CENTER_VERTICAL);

            resultsScroll = new EdgeFadeScrollView(RuntimeActivity.this);
            resultsScroll.setClipChildren(true);
            resultsScroll.setClipToPadding(true);
            resultsViewport = new FrameLayout(RuntimeActivity.this);
            resultsViewport.setClipChildren(true);
            resultsViewport.setClipToPadding(true);
            results.setOrientation(LinearLayout.VERTICAL);
            int rowShadowBleed = dp(8);
            results.setPadding(rowShadowBleed, dp(6), rowShadowBleed, dp(6));
            if (!frostedGlassActive) {
                // Let each neumorphic row draw into the spacing reserved around
                // it. The ScrollView itself clips the list to its viewport.
                results.setClipChildren(false);
                results.setClipToPadding(false);
            }
            resultsScroll.addView(results, new ScrollView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            resultsViewport.addView(resultsScroll, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            pageControls = new LinearLayout(RuntimeActivity.this);
            pageControls.setOrientation(LinearLayout.HORIZONTAL);
            pageControls.setGravity(Gravity.CENTER);
            previousPageAction = pageArrow("‹", "Trang trước");
            nextPageAction = pageArrow("›", "Trang sau");
            pageLabel.setTextColor(UI_MUTED);
            pageLabel.setTextSize(13);
            pageLabel.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams pageLabelParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pageLabelParams.leftMargin = dp(12);
            pageLabelParams.rightMargin = dp(12);
            pageControls.addView(previousPageAction);
            pageControls.addView(pageLabel, pageLabelParams);
            pageControls.addView(nextPageAction);
            previousPageAction.setOnClickListener(view -> requestPage(currentPage - 1));
            nextPageAction.setOnClickListener(view -> requestPage(currentPage + 1));

            landscapeFooter = new FrameLayout(RuntimeActivity.this);
            updatePager(currentPage, currentPageCount);

            composeLayout(landscape);
            if (frostedGlassActive && gameplayBlurTarget != null) {
                popupRoot = new FrameLayout(RuntimeActivity.this);
                popupRoot.setClipChildren(false);
                popupContentBlurTarget = new BlurTarget(RuntimeActivity.this);
                dialogGlassSurface = createEdgeMenuGlassSurface(24,
                        GlassEffectLevels.POPUP, gameplayBlurTarget,
                        Color.TRANSPARENT);
                dialogGlassSurface.setOccludesGamepad(false);
                dialogGlassSurface.setContent(card);
                popupContentBlurTarget.addView(dialogGlassSurface,
                        new FrameLayout.LayoutParams(-1, -1));
                popupRoot.addView(popupContentBlurTarget,
                        new FrameLayout.LayoutParams(-1, -1));
            } else {
                popupRoot = new FrameLayout(RuntimeActivity.this);
                popupRoot.setClipChildren(false);
                popupRoot.setClipToPadding(false);
                popupRoot.addView(card, new FrameLayout.LayoutParams(-1, -1));
            }
            PopupValidationMessage.Host validationHost =
                    PopupValidationMessage.wrapPopup(RuntimeActivity.this, popupRoot);
            queryValidation.setHost(validationHost);
            if (dialogGlassSurface != null)
                dialog.setGlassContentView(validationHost);
            else
                dialog.setContentView(validationHost);
            dialog.setCancelable(true);
            dialog.setDimAmount(frostedGlassActive
                    ? RUNTIME_POPUP_DIM_AMOUNT : 0.60f);
            DialogInterface.OnDismissListener dismissListener = ignored -> {
                historyRefreshHandler.removeCallbacks(historyRefreshTask);
                temporaryHideHandler.removeCallbacks(temporaryHideTask);
                hidePressInProgress = false;
                temporarilyHidden = false;
                dismissMemoryTypeFilter();
                dismissBatchEditPopup();
                if (!closing) sendMemoryEditorRequest(4, "", 0, "", null);
                if (memoryEditorDialog == this) {
                    memoryEditorSessionSnapshot = snapshotSession();
                    memoryEditorDialog = null;
                }
            };
            showRuntimeDialog(dialog);
            dialog.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            registerResponsiveDialog(dialog, this::resizeToAvailableArea, dismissListener);
            refreshHistoryCount();
            if (historyMode) {
                requestHistoryPage(currentPage, true);
                startHistoryRefresh();
            } else if (hasSearchBaseline) {
                requestPage(currentPage);
            }
        }

        private void createTemporaryHideAction() {
            temporaryHideAction = MainActivity.iconButton(RuntimeActivity.this,
                    MainActivity.IconView.VISIBILITY_OFF, "Giữ để tạm ẩn");
            View eyeIcon = temporaryHideAction.getChildAt(0);
            if (eyeIcon != null) eyeIcon.setTranslationY(dp(1));
            temporaryHideAction.setOnClickListener(view -> Toast.makeText(
                    RuntimeActivity.this,
                    AppLocalization.text(RuntimeActivity.this, "Giữ để tạm ẩn"),
                    Toast.LENGTH_SHORT).show());
            temporaryHideAction.setOnTouchListener((view, event) -> {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        hidePressInProgress = true;
                        temporaryHideHandler.removeCallbacks(temporaryHideTask);
                        temporaryHideHandler.postDelayed(
                                temporaryHideTask, TEMPORARY_HIDE_HOLD_MS);
                        return true;
                    case MotionEvent.ACTION_UP:
                        boolean hidden = temporarilyHidden;
                        hidePressInProgress = false;
                        temporaryHideHandler.removeCallbacks(temporaryHideTask);
                        if (hidden) setTemporarilyHidden(false);
                        else view.performClick();
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        hidePressInProgress = false;
                        temporaryHideHandler.removeCallbacks(temporaryHideTask);
                        setTemporarilyHidden(false);
                        return true;
                    default:
                        return true;
                }
            });
        }

        private void setTemporarilyHidden(boolean hidden) {
            if (temporarilyHidden == hidden) return;
            if (hidden) {
                if (!dialog.isShowing()) return;
                dismissMemoryTypeFilter();
                dismissBatchEditPopup();
                keyboardVisibleBeforeHide = isImeVisible();
                if (keyboardVisibleBeforeHide) {
                    android.view.inputmethod.InputMethodManager inputMethodManager =
                            (android.view.inputmethod.InputMethodManager) getSystemService(
                                    Context.INPUT_METHOD_SERVICE);
                    if (inputMethodManager != null)
                        inputMethodManager.hideSoftInputFromWindow(query.getWindowToken(), 0);
                }
                temporarilyHidden = true;
                dialog.setDimAmount(0f);
                dialog.setPanelAlpha(0f);
                if (dialogGlassSurface != null) {
                    dialogGlassSurface.setBlurAutoUpdate(false);
                    dialogGlassSurface.setOccludesGamepad(false);
                    refreshRuntimeGlassVisibility();
                }
                return;
            }

            temporarilyHidden = false;
            dialog.setPanelAlpha(1f);
            dialog.setDimAmount(frostedGlassActive
                    ? RUNTIME_POPUP_DIM_AMOUNT : 0.60f);
            if (dialogGlassSurface != null) {
                dialogGlassSurface.setOccludesGamepad(false);
                dialogGlassSurface.setBlurAutoUpdate(activityResumed
                        && shouldUpdateRuntimeGlassSurface(dialogGlassSurface));
                refreshRuntimeGlassVisibility();
            }
            if (keyboardVisibleBeforeHide && activityResumed && dialog.isShowing()
                    && query.hasFocus()) {
                query.postDelayed(() -> {
                    if (temporarilyHidden || !activityResumed || !dialog.isShowing()
                            || !query.hasFocus()) return;
                    android.view.inputmethod.InputMethodManager inputMethodManager =
                            (android.view.inputmethod.InputMethodManager) getSystemService(
                                    Context.INPUT_METHOD_SERVICE);
                    if (inputMethodManager != null)
                        inputMethodManager.showSoftInput(query,
                                android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
                }, 100L);
            }
            keyboardVisibleBeforeHide = false;
        }

        private void setHiddenForBatchEdit(boolean hidden) {
            if (hiddenForBatchEdit == hidden) return;
            hiddenForBatchEdit = hidden;
            if (!hidden) {
                if (!dialog.isShowing() || closing || temporarilyHidden) return;
                dialog.setPanelAlpha(1f);
                dialog.setDimAmount(frostedGlassActive
                        ? RUNTIME_POPUP_DIM_AMOUNT : 0.60f);
                if (dialogGlassSurface != null) {
                    dialogGlassSurface.setOccludesGamepad(false);
                    dialogGlassSurface.setBlurAutoUpdate(activityResumed
                            && shouldUpdateRuntimeGlassSurface(dialogGlassSurface));
                }
                refreshRuntimeGlassVisibility();
                return;
            }
            if (!dialog.isShowing()) return;
            dialog.setDimAmount(0f);
            dialog.setPanelAlpha(0f);
            if (dialogGlassSurface != null) {
                dialogGlassSurface.setBlurAutoUpdate(false);
                dialogGlassSurface.setOccludesGamepad(false);
            }
            refreshRuntimeGlassVisibility();
        }

        private boolean isImeVisible() {
            View decor = getWindow().getDecorView();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.view.WindowInsets insets = decor.getRootWindowInsets();
                if (insets != null)
                    return insets.isVisible(android.view.WindowInsets.Type.ime());
            }
            android.graphics.Rect visibleFrame = new android.graphics.Rect();
            decor.getWindowVisibleDisplayFrame(visibleFrame);
            return decor.getRootView().getHeight() - visibleFrame.bottom > dp(120);
        }

        void resizeToAvailableArea() {
            if (!dialog.isShowing()) return;
            boolean landscape = isLandscapeViewport();
            if (landscape != landscapeLayout) {
                landscapeLayout = landscape;
                composeLayout(landscape);
            }
            boolean centerInSafeViewport = isPortraitFullscreenPopupSafeViewport()
                    || landscape && !isFullScreenModeEnabled();
            dialog.setVerticalOffset(centerInSafeViewport
                    ? runtimePopupSafeCenterOffset() : 0);
            setDialogWindowSize(dialog, AppPopupDimensions.RUNTIME_DIALOG_SIDE_MARGIN_DP,
                    AppPopupDimensions.WIDE_DIALOG_MAX_WIDTH_DP, availableDialogHeight());
        }

        private void composeLayout(boolean landscape) {
            dismissMemoryTypeFilter();
            card.removeAllViews();
            searchRow.removeView(filterAction);
            resultToolbar.removeAllViews();
            landscapeFooter.removeAllViews();

            int horizontalPadding = dp(landscape ? 14 : 18);
            card.setPadding(horizontalPadding, dp(landscape ? 10 : 16),
                    horizontalPadding, dp(landscape ? 9 : 14));
            if (!frostedGlassActive) {
                // Let fixed controls draw their shadows; the results get a
                // separate clipped viewport below.
                card.setClipChildren(false);
                card.setClipToPadding(false);
                titleRow.setClipChildren(false);
                titleRow.setClipToPadding(false);
                searchRow.setClipChildren(false);
                searchRow.setClipToPadding(false);
                resultToolbar.setClipChildren(false);
                resultToolbar.setClipToPadding(false);
            }
            card.addView(titleRow);
            LinearLayout.LayoutParams tabsParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(40));
            tabsParams.topMargin = dp(landscape ? 5 : 8);
            card.addView(modeTabsSurface != null ? modeTabsSurface : modeTabsTrack, tabsParams);

            searchRow.setVisibility(historyMode ? View.GONE : View.VISIBLE);
            updateSearchAction();
            if (landscape && !historyMode) {
                LinearLayout.LayoutParams filterParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                filterParams.rightMargin = dp(8);
                searchRow.addView(filterAction, 0, filterParams);
            } else {
                if (!landscape) {
                    int toolbarLeftPadding = historyMode ? 0 : dp(4);
                    resultToolbar.setPadding(toolbarLeftPadding, 0, dp(4), 0);
                    if (!historyMode) resultToolbar.addView(filterAction);
                    LinearLayout.LayoutParams batchParams = new LinearLayout.LayoutParams(
                            dp(42), dp(22));
                    batchParams.leftMargin = historyMode ? 0 : dp(4);
                    resultToolbar.addView(batchEditAction, batchParams);
                    View spacer = new View(RuntimeActivity.this);
                    resultToolbar.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
                    status.setPadding(dp(8), 0, 0, 0);
                    resultToolbar.addView(status);
                }
            }

            styleMemoryInput(query, landscape,
                    NativeTextFieldStyle.CORNER_RADIUS_DP);
            query.setPadding(query.getPaddingLeft(), query.getPaddingTop(),
                    dp(AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP + 40),
                    query.getPaddingBottom());
            LinearLayout.LayoutParams searchRowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            searchRowParams.topMargin = dp(10);
            card.addView(searchRow, searchRowParams);
            if (!landscape) {
                LinearLayout.LayoutParams toolbarParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(22));
                toolbarParams.topMargin = dp(8);
                card.addView(resultToolbar, toolbarParams);
            }

            LinearLayout.LayoutParams resultsParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            int rowShadowBleed = dp(8);
            resultsParams.leftMargin = -rowShadowBleed;
            resultsParams.rightMargin = -rowShadowBleed;
            resultsParams.topMargin = dp(landscape ? 8 : 10);
            card.addView(resultsViewport, resultsParams);
            if (landscape) {
                int footerHeight = dp(40);
                landscapeFooter.setMinimumHeight(footerHeight);
                LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, footerHeight);
                footerParams.topMargin = dp(2);
                FrameLayout.LayoutParams editParams = new FrameLayout.LayoutParams(
                        dp(42), footerHeight, Gravity.LEFT | Gravity.CENTER_VERTICAL);
                landscapeFooter.addView(batchEditAction, editParams);
                FrameLayout.LayoutParams controlsParams = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, footerHeight, Gravity.CENTER);
                landscapeFooter.addView(pageControls, controlsParams);
                status.setPadding(0, dp(4), 0, dp(4));
                FrameLayout.LayoutParams statusParams = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, footerHeight,
                        Gravity.RIGHT | Gravity.CENTER_VERTICAL);
                landscapeFooter.addView(status, statusParams);
                card.addView(landscapeFooter, footerParams);
            } else {
                LinearLayout.LayoutParams pagerParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(22));
                pagerParams.topMargin = dp(6);
                card.addView(pageControls, pagerParams);
            }
            View batchEditIcon = batchEditAction.getChildAt(0);
            if (batchEditIcon != null) {
                batchEditIcon.animate().cancel();
                batchEditIcon.setTranslationX(!landscape && historyMode ? -dp(4) : 0f);
            }
            card.requestLayout();
        }

        private void createFilterAction() {
            filterAction = new LinearLayout(RuntimeActivity.this);
            filterAction.setOrientation(LinearLayout.HORIZONTAL);
            filterAction.setGravity(Gravity.CENTER_VERTICAL);
            filterAction.setMinimumHeight(dp(22));
            filterValue = new TextView(RuntimeActivity.this);
            filterValue.setTextColor(UI_ACCENT);
            filterValue.setTextSize(14);
            filterValue.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            filterAction.addView(filterValue);
            dropdownArrow = new MainActivity.IconView(
                    RuntimeActivity.this, MainActivity.IconView.CHEVRON);
            dropdownArrow.setActive(true);
            LinearLayout.LayoutParams arrowParams = new LinearLayout.LayoutParams(
                    dp(22), dp(22));
            arrowParams.leftMargin = dp(7);
            filterAction.addView(dropdownArrow, arrowParams);
            filterAction.setContentDescription(AppLocalization.text(RuntimeActivity.this,
                    "Chọn kiểu dữ liệu"));
            filterAction.setClickable(true);
            filterAction.setFocusable(true);
            setRuntimeFocusOutline(filterAction, 12, Color.TRANSPARENT, 0x22FFFFFF);
            filterAction.setOnClickListener(view -> showMemoryTypeFilter());
            updateFilterLabel();
        }

        private void createBatchEditAction() {
            batchEditAction = MainActivity.iconButton(RuntimeActivity.this,
                    MainActivity.IconView.EDIT, "Sửa các giá trị đã chọn");
            View icon = batchEditAction.getChildAt(0);
            if (icon instanceof MainActivity.IconView)
                ((MainActivity.IconView) icon).setActive(true);
            batchEditAction.setOnClickListener(view -> editSelectedEntries());
            updateBatchEditAction();
        }

        private void createModeTabs() {
            modeTabsTrack = new FrameLayout(RuntimeActivity.this);
            modeTabsTrack.setClipChildren(true);
            modeTabsTrack.setClipToPadding(true);
            modeTabsTrack.addOnLayoutChangeListener((view, left, top, right, bottom,
                    oldLeft, oldTop, oldRight, oldBottom) -> positionTabIndicator());

            modeTabs = new LinearLayout(RuntimeActivity.this);
            modeTabs.setOrientation(LinearLayout.HORIZONTAL);
            modeTabs.setGravity(Gravity.CENTER_VERTICAL);
            modeTabs.setPadding(dp(MEMORY_MODE_TABS_INSET_DP),
                    dp(MEMORY_MODE_TABS_INSET_DP), dp(MEMORY_MODE_TABS_INSET_DP),
                    dp(MEMORY_MODE_TABS_INSET_DP));
            if (frostedGlassActive) {
                android.graphics.drawable.GradientDrawable fill = roundDrawable(
                        MEMORY_GLASS_STATIC_FILL,
                        dp(MEMORY_MODE_TABS_GLASS_RADIUS_DP), Color.TRANSPARENT);
                modeTabsTrack.setBackground(new android.graphics.drawable.LayerDrawable(
                        new android.graphics.drawable.Drawable[] {
                                fill,
                                new GlassEdgeDrawable(
                                        dp(MEMORY_MODE_TABS_GLASS_RADIUS_DP), dp(1))
                        }));
                modeTabsTrack.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
                modeTabsTrack.setClipToOutline(true);
                modeTabsSurface = modeTabsTrack;
            } else {
                modeTabsSurface = createNeumorphicControlSurface(
                        modeTabsTrack, MEMORY_MODE_TABS_GLASS_RADIUS_DP,
                        COLOR_NEUMORPHIC_FACE, 4);
                modeTabsTrack.setBackground(roundDrawable(Color.TRANSPARENT,
                        dp(MEMORY_MODE_TABS_GLASS_RADIUS_DP), Color.TRANSPARENT));
                modeTabsTrack.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
                modeTabsTrack.setClipToOutline(true);
            }
            selectedTabIndicator = new View(RuntimeActivity.this);
            selectedTabIndicator.setClickable(false);
            selectedTabIndicator.setFocusable(false);
            modeTabsTrack.addView(selectedTabIndicator,
                    new FrameLayout.LayoutParams(0, 0, Gravity.TOP | Gravity.LEFT));
            modeTabsTrack.addView(modeTabs, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            searchTab = memoryModeTab("Tìm kiếm");
            historyTab = memoryModeTab("");
            modeTabs.addView(searchTab, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            modeTabs.addView(historyTab, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            searchTab.setOnClickListener(view -> selectHistoryMode(false));
            historyTab.setOnClickListener(view -> selectHistoryMode(true));
            updateModeTabs();
        }

        private android.graphics.drawable.Drawable memorySearchInputBackground(
                boolean focused) {
            int radius = dp(NativeTextFieldStyle.CORNER_RADIUS_DP);
            if (focused) return roundDrawable(MEMORY_GLASS_STATIC_FILL,
                    radius, UI_ACCENT);
            android.graphics.drawable.GradientDrawable fill = roundDrawable(
                    MEMORY_GLASS_STATIC_FILL, radius, Color.TRANSPARENT);
            return new android.graphics.drawable.LayerDrawable(
                    new android.graphics.drawable.Drawable[] {
                            fill,
                            new GlassEdgeDrawable(radius, dp(1))
                    });
        }

        private TextView memoryModeTab(String label) {
            TextView tab = new TextView(RuntimeActivity.this);
            tab.setText(label);
            tab.setTextSize(13);
            tab.setGravity(Gravity.CENTER);
            tab.setSingleLine(true);
            tab.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tab.setPadding(dp(6), 0, dp(6), 0);
            tab.setFocusable(true);
            tab.setClickable(true);
            tab.setOnFocusChangeListener((view, focused) -> updateModeTabs());
            return tab;
        }

        private void updateModeTabs() {
            if (searchTab == null || historyTab == null) return;
            searchTab.setText(AppLocalization.text(RuntimeActivity.this, "Tìm kiếm"));
            historyTab.setText(AppLocalization.text(RuntimeActivity.this, "Đã sửa")
                    + " (" + historyTotal + ")");
            int selectedTextColor = frostedGlassActive ? UI_BACKGROUND : UI_TEXT;
            searchTab.setTextColor(historyMode ? UI_MUTED : selectedTextColor);
            historyTab.setTextColor(historyMode ? selectedTextColor : UI_MUTED);
            searchTab.setTypeface(Typeface.create("sans-serif-medium",
                    historyMode ? Typeface.NORMAL : Typeface.BOLD));
            historyTab.setTypeface(Typeface.create("sans-serif-medium",
                    historyMode ? Typeface.BOLD : Typeface.NORMAL));
            int selectedCornerRadiusDp = Math.max(0,
                    MEMORY_MODE_TABS_GLASS_RADIUS_DP - MEMORY_MODE_TABS_INSET_DP);
            TextView selectedTab = historyMode ? historyTab : searchTab;
            if (frostedGlassActive) {
                selectedTabIndicator.setBackground(roundDrawable(UI_ACCENT,
                        dp(selectedCornerRadiusDp), selectedTab.hasFocus()
                                ? UI_FOCUS_ACCENT : Color.TRANSPARENT));
            } else {
                selectedTabIndicator.setBackground(NeumorphicCardDrawable.inset(
                        COLOR_NEUMORPHIC_LIGHT, COLOR_NEUMORPHIC_DARK,
                        dp(selectedCornerRadiusDp), dp(4)));
            }
            positionTabIndicator();
        }

        private void positionTabIndicator() {
            if (modeTabsTrack == null || selectedTabIndicator == null) return;
            int trackWidth = modeTabsTrack.getWidth();
            int trackHeight = modeTabsTrack.getHeight();
            if (trackWidth <= 0 || trackHeight <= 0) return;
            int inset = dp(MEMORY_MODE_TABS_INSET_DP);
            int width = Math.max(dp(1), (trackWidth - inset * 2) / 2);
            int height = Math.max(dp(1), trackHeight - inset * 2);
            ViewGroup.LayoutParams current = selectedTabIndicator.getLayoutParams();
            boolean sizeChanged = !(current instanceof FrameLayout.LayoutParams)
                    || current.width != width || current.height != height
                    || ((FrameLayout.LayoutParams) current).leftMargin != inset
                    || ((FrameLayout.LayoutParams) current).topMargin != inset;
            if (sizeChanged) {
                FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(width, height,
                        Gravity.TOP | Gravity.LEFT);
                params.leftMargin = inset;
                params.topMargin = inset;
                selectedTabIndicator.setLayoutParams(params);
            }
            float targetX = historyMode ? width : 0f;
            selectedTabIndicator.setTranslationX(targetX);
        }

        private void selectHistoryMode(boolean showHistory) {
            if (historyMode == showHistory) return;
            historyMode = showHistory;
            selectedCandidateIds.clear();
            candidateValues.clear();
            liveValueViews.clear();
            results.removeAllViews();
            historyRefreshHandler.removeCallbacks(historyRefreshTask);
            historyRequestPending = false;
            updateBatchEditAction();
            updateModeTabs();
            composeLayout(isLandscapeViewport());
            resultsScroll.scrollTo(0, 0);
            animateModeSwitch(showHistory);
            updatePager(0, 1);
            if (historyMode) {
                currentPage = 0;
                status.setText(resultCountLabel(historyTotal));
                requestHistoryPage(0, true);
                startHistoryRefresh();
            } else {
                InputMethodManager inputMethodManager = (InputMethodManager)
                        getSystemService(Context.INPUT_METHOD_SERVICE);
                if (inputMethodManager != null)
                    inputMethodManager.hideSoftInputFromWindow(query.getWindowToken(), 0);
                if (hasSearchBaseline) {
                    currentPage = 0;
                    requestPage(0);
                } else if (query.getText().toString().trim().isEmpty()) {
                    currentPage = 0;
                    status.setText("");
                } else {
                    runSearch();
                }
            }
        }

        private void animateModeSwitch(boolean showHistory) {
            if (resultsScroll != null) {
                resultsScroll.animate().cancel();
                resultsScroll.setAlpha(0.78f);
                resultsScroll.setTranslationX(dp(showHistory ? 12 : -12));
                resultsScroll.animate().alpha(1f).translationX(0f).setDuration(200L)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                        .start();
            }
        }

        private void refreshHistoryCount() {
            sendMemoryEditorRequest(BluetoothProtocol.MEMORY_EDITOR_HISTORY_PAGE,
                    "", 0, "", "All", 0, reply -> {
                        if (!reply.success) return;
                        historyTotal = reply.total;
                        updateModeTabs();
                    });
        }

        private void requestHistoryPage(int pageIndex, boolean render) {
            sendMemoryEditorRequest(BluetoothProtocol.MEMORY_EDITOR_HISTORY_PAGE,
                    "", 0, "", "All", pageIndex, reply -> {
                        if (!reply.success) {
                            if (historyMode) {
                                status.setText(AppLocalization.text(RuntimeActivity.this,
                                        reply.message));
                                results.removeAllViews();
                            }
                            return;
                        }
                        historyTotal = reply.total;
                        updateModeTabs();
                        if (historyMode && render) showResults(reply);
                    });
        }

        private void startHistoryRefresh() {
            historyRefreshHandler.removeCallbacks(historyRefreshTask);
            if (historyMode && activityResumed && dialog.isShowing())
                historyRefreshHandler.post(historyRefreshTask);
        }

        private void onActivityPause() {
            historyRefreshHandler.removeCallbacks(historyRefreshTask);
            temporaryHideHandler.removeCallbacks(temporaryHideTask);
            hidePressInProgress = false;
            setTemporarilyHidden(false);
        }

        private void onActivityResume() {
            startHistoryRefresh();
        }

        private void refreshHistoryValues() {
            if (!historyMode || !activityResumed || !dialog.isShowing() || closing) return;
            if (historyRequestPending) {
                historyRefreshHandler.postDelayed(historyRefreshTask, 500);
                return;
            }
            historyRequestPending = true;
            sendMemoryEditorRequest(BluetoothProtocol.MEMORY_EDITOR_HISTORY_PAGE,
                    "", 0, "", "All", currentPage, reply -> {
                        historyRequestPending = false;
                        if (historyMode && reply.success) {
                            historyTotal = reply.total;
                            updateModeTabs();
                            updatePager(reply.pageIndex, reply.pageCount);
                            if (hasSameVisibleHistoryRows(reply.entries)) {
                                for (MemoryEditorEntry entry : reply.entries) {
                                    candidateValues.put(entry.id, entry.value);
                                    TextView liveValue = liveValueViews.get(entry.id);
                                    if (liveValue != null) liveValue.setText(entry.value);
                                }
                                status.setText(resultCountLabel(reply.total));
                            } else {
                                showResults(reply);
                            }
                        }
                        if (historyMode && activityResumed && dialog.isShowing())
                            historyRefreshHandler.postDelayed(historyRefreshTask, 500);
                    });
        }

        private boolean hasSameVisibleHistoryRows(ArrayList<MemoryEditorEntry> entries) {
            if (entries.size() != liveValueViews.size()) return false;
            for (MemoryEditorEntry entry : entries)
                if (!liveValueViews.containsKey(entry.id)) return false;
            return true;
        }

        private void runSearch() {
            if (searchRequestPending || historyMode) return;
            String value = query.getText().toString().trim().replace(',', '.');
            if (value.isEmpty()) {
                queryValidation.showError(AppLocalization.text(
                        RuntimeActivity.this, "Nhập giá trị số"));
                return;
            }
            boolean refine = hasSearchBaseline;
            status.setText(AppLocalization.text(RuntimeActivity.this,
                    refine ? "Đang lọc…" : "Đang tìm kiếm…"));
            if (!refine) {
                results.removeAllViews();
                liveValueViews.clear();
                selectedCandidateIds.clear();
                candidateValues.clear();
                updateBatchEditAction();
                updatePager(0, 1);
                currentPage = 0;
            }
            setSearchRequestPending(true);
            sendMemoryEditorRequest(refine ? 2 : 1, value, 0, "", selectedFilter, 0, reply -> {
                setSearchRequestPending(false);
                if (!reply.success) {
                    if (refine) {
                        status.setText(AppLocalization.text(RuntimeActivity.this,
                                reply.message));
                    } else {
                        showResults(reply);
                    }
                    return;
                }
                if (refine) {
                    hasRefinedSearch = true;
                } else {
                    hasSearchBaseline = reply.total > 0;
                    hasRefinedSearch = false;
                    initialSearchTotal = reply.total;
                    if (hasSearchBaseline) {
                        query.setText("");
                    }
                }
                selectedCandidateIds.clear();
                candidateValues.clear();
                updateBatchEditAction();
                updateSearchAction();
                showResults(reply);
            });
        }

        private void setSearchRequestPending(boolean pending) {
            searchRequestPending = pending;
            query.setEnabled(!pending);
            searchAction.setEnabled(!pending);
            if (searchActionSurface != null)
                searchActionSurface.setAlpha(pending ? 0.62f : 1f);
            else
                searchAction.setAlpha(pending ? 0.62f : 1f);
            filterAction.setEnabled(!pending);
            resultsScroll.setEnabled(!pending);
            if (resetSearchAction != null) resetSearchAction.setEnabled(!pending);
            updateBatchEditAction();
        }

        private void updateSearchAction() {
            if (searchAction == null) return;
            searchAction.setText(AppLocalization.text(RuntimeActivity.this,
                    hasSearchBaseline ? "Lọc tiếp" : "Tìm kiếm"));
            String hint = AppLocalization.text(RuntimeActivity.this,
                    hasSearchBaseline ? "Giá trị hiện tại" : "Giá trị số");
            query.setHint(hint);
            AppInputHintStyle.apply(query);
            if (resetSearchAction != null)
                resetSearchAction.setVisibility(hasSearchBaseline && !historyMode
                        && (queryValidation == null || !queryValidation.hasError())
                                ? View.VISIBLE : View.GONE);
            searchAction.setEnabled(!searchRequestPending);
            if (searchActionSurface != null)
                searchActionSurface.setAlpha(searchRequestPending ? 0.62f : 1f);
            else
                searchAction.setAlpha(searchRequestPending ? 0.62f : 1f);
            query.setEnabled(!searchRequestPending);
            if (resetSearchAction != null)
                resetSearchAction.setEnabled(!searchRequestPending);
        }

        private void animateSearchAction() {
            View button = searchActionSurface != null ? searchActionSurface : searchAction;
            if (button != null) {
                button.animate().cancel();
                button.setScaleX(1f);
                button.setScaleY(1f);
                button.animate().scaleX(0.95f).scaleY(0.95f).setDuration(75L)
                        .withEndAction(() -> button.animate().scaleX(1f).scaleY(1f)
                                .setDuration(130L).start())
                        .start();
            }
            runSearch();
        }

        private void resetSearch() {
            if (searchRequestPending) return;
            hasSearchBaseline = false;
            hasRefinedSearch = false;
            initialSearchTotal = 0;
            query.setText("");
            selectedCandidateIds.clear();
            candidateValues.clear();
            liveValueViews.clear();
            results.removeAllViews();
            status.setText("");
            updateBatchEditAction();
            updatePager(0, 1);
            updateSearchAction();
        }

        private void showMemoryTypeFilter() {
            if (frostedGlassActive && filterGlassOverlay != null
                    && filterGlassOverlay.getVisibility() == View.VISIBLE) {
                dismissMemoryTypeFilter();
                return;
            }
            if (filterPopup != null && filterPopup.isShowing()) {
                dismissMemoryTypeFilter();
                return;
            }
            LinearLayout options = new LinearLayout(RuntimeActivity.this);
            options.setOrientation(LinearLayout.VERTICAL);
            options.setPadding(0, 0, 0, 0);
            ScrollView optionScroller = new EdgeFadeScrollView(RuntimeActivity.this);
            optionScroller.setFillViewport(false);
            optionScroller.setVerticalScrollBarEnabled(false);
            optionScroller.setHorizontalScrollBarEnabled(false);
            optionScroller.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
            optionScroller.setBackground(roundDrawable(
                    frostedGlassActive ? Color.TRANSPARENT : COLOR_NEUMORPHIC_FACE, dp(16),
                    Color.TRANSPARENT));
            optionScroller.setClipToOutline(true);
            optionScroller.setClipChildren(true);
            optionScroller.setClipToPadding(true);
            optionScroller.addView(options, new ScrollView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            for (String type : filterTypes) {
                TextView option = new TextView(RuntimeActivity.this);
                option.setText(filterLabel(type));
                option.setTextColor(type.equals(selectedFilter) ? UI_ACCENT : UI_TEXT);
                option.setTextSize(14);
                option.setGravity(Gravity.CENTER_VERTICAL);
                option.setPadding(dp(14), dp(10), dp(14), dp(10));
                option.setFocusable(true);
                option.setClickable(true);
                option.setBackground(roundDrawable(
                        frostedGlassActive
                                ? type.equals(selectedFilter) ? 0x22FFFFFF : Color.TRANSPARENT
                                : type.equals(selectedFilter)
                                        ? COLOR_NEUMORPHIC_SELECTED : Color.TRANSPARENT,
                        dp(0), Color.TRANSPARENT));
                option.setOnFocusChangeListener((view, focused) -> {
                    boolean active = focused || type.equals(selectedFilter);
                    option.setTextColor(active ? UI_ACCENT : UI_TEXT);
                    int fill = frostedGlassActive
                            ? type.equals(selectedFilter) ? 0x22FFFFFF
                                    : focused ? 0x18FFFFFF : Color.TRANSPARENT
                            : active ? COLOR_NEUMORPHIC_SELECTED : Color.TRANSPARENT;
                    view.setBackground(roundDrawable(
                            fill, dp(0), focused && frostedGlassActive
                                    ? UI_FOCUS_ACCENT : Color.TRANSPARENT));
                });
                options.addView(option, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            android.graphics.Rect visibleFrame = new android.graphics.Rect();
            getWindow().getDecorView().getWindowVisibleDisplayFrame(visibleFrame);
            int[] anchorPosition = new int[2];
            filterAction.getLocationOnScreen(anchorPosition);
            int spaceBelow = visibleFrame.bottom
                    - (anchorPosition[1] + filterAction.getHeight()) - dp(5);
            int spaceAbove = anchorPosition[1] - visibleFrame.top - dp(8);
            boolean landscape = isLandscapeViewport();
            boolean showAbove = !landscape && spaceAbove > spaceBelow;
            int popupWidth = Math.max(dp(148), filterAction.getWidth());
            popupWidth = Math.min(popupWidth, Math.max(dp(148), visibleFrame.width() - dp(32)));
            options.measure(
                    View.MeasureSpec.makeMeasureSpec(popupWidth, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            int popupHeight;
            if (landscape) {
                popupHeight = Math.max(dp(1), spaceBelow - dp(12));
            } else {
                int availablePopupHeight = Math.max(spaceBelow, spaceAbove);
                int naturalContentHeight = options.getMeasuredHeight();
                popupHeight = Math.max(dp(1), Math.min(
                        Math.min(dp(360), naturalContentHeight), availablePopupHeight));
            }
            int rowLeftOnScreen;
            if (results.getChildCount() > 0) {
                int[] firstRowLocation = new int[2];
                results.getChildAt(0).getLocationOnScreen(firstRowLocation);
                rowLeftOnScreen = firstRowLocation[0];
            } else {
                int[] resultsLocation = new int[2];
                results.getLocationOnScreen(resultsLocation);
                rowLeftOnScreen = resultsLocation[0] + results.getPaddingLeft();
            }
            if (frostedGlassActive && popupRoot != null
                    && popupContentBlurTarget != null) {
                int rootWidth = Math.max(dp(148), popupRoot.getWidth());
                int rootHeight = Math.max(dp(1), popupRoot.getHeight());
                popupWidth = Math.min(popupWidth, Math.max(dp(148), rootWidth - dp(12)));
                popupHeight = Math.min(popupHeight, Math.max(dp(1), rootHeight - dp(12)));
                if (filterDismissLayer == null) {
                    filterDismissLayer = new View(RuntimeActivity.this);
                    filterDismissLayer.setBackgroundColor(Color.TRANSPARENT);
                    filterDismissLayer.setClickable(true);
                    filterDismissLayer.setOnClickListener(view -> dismissMemoryTypeFilter());
                    filterDismissLayer.setVisibility(View.GONE);
                    popupRoot.addView(filterDismissLayer,
                            new FrameLayout.LayoutParams(-1, -1));
                }
                if (filterGlassOverlay == null) {
                    filterGlassOverlay = createRuntimeGlassSurface(16,
                            GlassEffectLevels.LEVEL_2, popupContentBlurTarget,
                            Color.TRANSPARENT);
                    filterGlassOverlay.setContent(optionScroller);
                    View filterEdge = new View(RuntimeActivity.this);
                    filterEdge.setBackground(new GlassEdgeDrawable(dp(16), dp(1)));
                    filterGlassOverlay.setBorderOverlay(filterEdge);
                    filterGlassOverlay.setVisibility(View.GONE);
                    popupRoot.addView(filterGlassOverlay,
                            new FrameLayout.LayoutParams(0, 0));
                } else {
                    filterGlassOverlay.setContent(optionScroller);
                }
                int[] rootPosition = new int[2];
                int[] overlayAnchorPosition = new int[2];
                popupRoot.getLocationOnScreen(rootPosition);
                filterAction.getLocationOnScreen(overlayAnchorPosition);
                int left = rowLeftOnScreen - rootPosition[0];
                int top = showAbove
                        ? overlayAnchorPosition[1] - rootPosition[1] - popupHeight
                        : overlayAnchorPosition[1] - rootPosition[1]
                                + filterAction.getHeight() + dp(5);
                left = Math.max(0, Math.min(left, rootWidth - popupWidth));
                top = Math.max(0, Math.min(top, rootHeight - popupHeight));
                FrameLayout.LayoutParams overlayParams = new FrameLayout.LayoutParams(
                        popupWidth, popupHeight, Gravity.TOP | Gravity.LEFT);
                overlayParams.leftMargin = left;
                overlayParams.topMargin = top;
                filterGlassOverlay.setLayoutParams(overlayParams);
                filterDismissLayer.setVisibility(View.VISIBLE);
                filterGlassOverlay.setBlurAutoUpdate(activityResumed);
                filterGlassOverlay.bringToFront();
                filterGlassOverlay.animate().cancel();
                filterGlassOverlay.setAlpha(0f);
                filterGlassOverlay.setTranslationY(showAbove ? dp(8) : -dp(8));
                filterGlassOverlay.setVisibility(View.VISIBLE);
                animateFilterPopupIn(filterGlassOverlay);
                refreshRuntimeGlassVisibility();
                dropdownArrow.animate().cancel();
                dropdownArrow.animate().rotation(180f).setDuration(150).start();
                for (int i = 0; i < filterTypes.length; i++) {
                    String type = filterTypes[i];
                    TextView option = (TextView) options.getChildAt(i);
                    option.setOnClickListener(view -> {
                        dismissMemoryTypeFilter();
                        selectMemoryTypeFilter(type);
                    });
                }
                return;
            }
            View popupContent = optionScroller;
            PopupWindow popup = new PopupWindow(popupContent, popupWidth, popupHeight, true);
            popup.setWindowLayoutType(WindowManager.LayoutParams.TYPE_APPLICATION_SUB_PANEL);
            popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            popup.setOutsideTouchable(true);
            popup.setElevation(0);
            filterPopup = popup;
            AppPopupDimLayer filterHaloLayer = null;
            if (popupRoot != null) {
                AppPopupDimLayer haloLayer = new AppPopupDimLayer(
                        RuntimeActivity.this, Color.TRANSPARENT, 16, 8, 0x70000000);
                haloLayer.setClickable(false);
                haloLayer.setFocusable(false);
                haloLayer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                haloLayer.setOutlineProvider(new android.view.ViewOutlineProvider() {
                    @Override public void getOutline(View view, android.graphics.Outline outline) {
                        outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(24));
                    }
                });
                haloLayer.setClipToOutline(true);
                haloLayer.setAlpha(0f);
                haloLayer.setTranslationY(showAbove ? dp(8) : -dp(8));
                popupRoot.addView(haloLayer, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
                filterHaloLayer = haloLayer;
            }
            final AppPopupDimLayer attachedHaloLayer = filterHaloLayer;
            popup.setOnDismissListener(() -> {
                if (attachedHaloLayer != null) {
                    attachedHaloLayer.detach();
                    if (attachedHaloLayer.getParent() instanceof ViewGroup)
                        ((ViewGroup) attachedHaloLayer.getParent()).removeView(attachedHaloLayer);
                }
                dropdownArrow.animate().cancel();
                dropdownArrow.animate().rotation(0f).setDuration(150).start();
                if (filterPopup == popup) filterPopup = null;
            });
            for (int i = 0; i < filterTypes.length; i++) {
                String type = filterTypes[i];
                TextView option = (TextView) options.getChildAt(i);
                option.setOnClickListener(view -> {
                    dismissMemoryTypeFilter();
                    selectMemoryTypeFilter(type);
                });
            }
            int verticalOffset = showAbove
                    ? -filterAction.getHeight() - popupHeight : dp(5);
            int horizontalOffset = rowLeftOnScreen - anchorPosition[0];
            popupContent.setAlpha(0f);
            popupContent.setTranslationY(showAbove ? dp(8) : -dp(8));
            popup.showAsDropDown(filterAction, horizontalOffset, verticalOffset);
            if (attachedHaloLayer != null) {
                attachedHaloLayer.attach(popup, popupRoot);
                animateFilterPopupIn(attachedHaloLayer);
            }
            animateFilterPopupIn(popupContent);
            dropdownArrow.animate().cancel();
            dropdownArrow.animate().rotation(180f).setDuration(150).start();
        }

        private void animateFilterPopupIn(View surface) {
            surface.animate().cancel();
            surface.animate().alpha(1f).translationY(0f).setDuration(180L)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .start();
        }

        private void dismissMemoryTypeFilter() {
            if (filterPopup != null && filterPopup.isShowing()) {
                filterPopup.dismiss();
            }
            if (filterGlassOverlay != null
                    && filterGlassOverlay.getVisibility() != View.GONE) {
                filterGlassOverlay.setBlurAutoUpdate(false);
                filterGlassOverlay.setVisibility(View.GONE);
                if (filterDismissLayer != null)
                    filterDismissLayer.setVisibility(View.GONE);
                dropdownArrow.animate().cancel();
                dropdownArrow.animate().rotation(0f).setDuration(150).start();
                refreshRuntimeGlassVisibility();
            }
        }

        private void selectMemoryTypeFilter(String type) {
            if (type.equals(selectedFilter)) return;
            selectedFilter = type;
            updateFilterLabel();
            selectedCandidateIds.clear();
            candidateValues.clear();
            updateBatchEditAction();
            if (hasSearchBaseline) {
                currentPage = 0;
                requestPage(0);
                return;
            }
            hasRefinedSearch = false;
            initialSearchTotal = 0;
            updateSearchAction();
            if (!query.getText().toString().trim().isEmpty()) runSearch();
            else {
                results.removeAllViews();
                liveValueViews.clear();
                status.setText("");
                updatePager(0, 1);
            }
        }

        private String filterLabel(String type) {
            return "All".equals(type)
                    ? AppLocalization.text(RuntimeActivity.this, "Tất cả") : type;
        }

        private void updateFilterLabel() {
            if (filterValue != null) filterValue.setText(filterLabel(selectedFilter));
        }

        private void updateBatchEditAction() {
            if (batchEditAction == null) return;
            boolean enabled = !searchRequestPending && !selectedCandidateIds.isEmpty();
            batchEditAction.setEnabled(enabled);
            batchEditAction.setVisibility(enabled ? View.VISIBLE : View.GONE);
            batchEditAction.setAlpha(1f);
            String label = AppLocalization.text(RuntimeActivity.this,
                    "Sửa các giá trị đã chọn");
            label += " (" + selectedCandidateIds.size() + ")";
            batchEditAction.setContentDescription(label);
        }

        private FrameLayout pageArrow(String symbol, String description) {
            FrameLayout arrow = MainActivity.iconButton(RuntimeActivity.this,
                    MainActivity.IconView.CHEVRON, description);
            arrow.setRotation("‹".equals(symbol) ? 90f : -90f);
            return arrow;
        }

        private void updatePager(int pageIndex, int pageCount) {
            currentPageCount = Math.max(1, pageCount);
            currentPage = Math.max(0, Math.min(pageIndex, Math.max(0, pageCount - 1)));
            pageLabel.setText(AppLocalization.text(RuntimeActivity.this, "Trang")
                    + " " + (currentPage + 1) + "/" + currentPageCount);
            previousPageAction.setEnabled(currentPage > 0);
            nextPageAction.setEnabled(currentPage + 1 < currentPageCount);
            previousPageAction.setAlpha(currentPage > 0 ? 1f : 0.38f);
            nextPageAction.setAlpha(currentPage + 1 < currentPageCount ? 1f : 0.38f);
        }

        private void requestPage(int pageIndex) {
            if (pageIndex < 0 || pageIndex >= currentPageCount) return;
            int operation = historyMode
                    ? BluetoothProtocol.MEMORY_EDITOR_HISTORY_PAGE : 5;
            String requestedFilter = selectedFilter;
            sendMemoryEditorRequest(operation, "", 0, "", requestedFilter,
                    pageIndex, reply -> {
                        if (!requestedFilter.equals(selectedFilter)) return;
                        if (historyMode && reply.success) {
                            historyTotal = reply.total;
                            updateModeTabs();
                        }
                        showResults(reply);
                    });
        }

        private void showResults(MemoryEditorReply reply) {
            if (!reply.success) {
                results.removeAllViews();
                liveValueViews.clear();
                status.setText(AppLocalization.text(RuntimeActivity.this, reply.message));
                updatePager(0, 1);
                pendingRestoreScrollY = -1;
                return;
            }
            if (historyMode) {
                historyTotal = reply.total;
                updateModeTabs();
            }
            status.setText(resultCountLabel(reply.total));
            updatePager(reply.pageIndex, reply.pageCount);
            results.removeAllViews();
            liveValueViews.clear();
            resultsScroll.scrollTo(0, 0);
            for (MemoryEditorEntry entry : reply.entries)
                candidateValues.put(entry.id, entry.value);
            if (reply.entries.isEmpty()) {
                TextView empty = new TextView(RuntimeActivity.this);
                String emptyMessage = historyMode && !reply.message.isEmpty()
                        ? reply.message : "Không có kết quả";
                empty.setText(AppLocalization.text(RuntimeActivity.this, emptyMessage));
                empty.setTextColor(UI_MUTED);
                empty.setTextSize(16);
                empty.setGravity(Gravity.CENTER);
                boolean landscape = getResources().getConfiguration().orientation
                        == Configuration.ORIENTATION_LANDSCAPE;
                empty.setPadding(0, dp(landscape ? 16 : 32), 0, dp(landscape ? 16 : 32));
                results.addView(empty);
                pendingRestoreScrollY = -1;
                return;
            }
            boolean landscape = getResources().getConfiguration().orientation
                    == Configuration.ORIENTATION_LANDSCAPE;
            for (MemoryEditorEntry entry : reply.entries) {
                LinearLayout row = new LinearLayout(RuntimeActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setFocusable(true);
                row.setClickable(true);
                row.setPadding(dp(landscape ? 12 : 14), dp(landscape ? 7 : 10),
                        dp(landscape ? 12 : 14), dp(landscape ? 7 : 10));
                CheckBox checkbox = new CheckBox(RuntimeActivity.this);
                checkbox.setButtonTintList(new ColorStateList(
                        new int[][] { new int[] { android.R.attr.state_checked }, new int[0] },
                        new int[] { UI_ACCENT, UI_CONTROL_MUTED }));
                checkbox.setContentDescription(AppLocalization.text(RuntimeActivity.this,
                        "Chọn giá trị"));
                checkbox.setChecked(selectedCandidateIds.contains(entry.id));
                LinearLayout.LayoutParams checkboxParams = new LinearLayout.LayoutParams(
                        dp(40), ViewGroup.LayoutParams.MATCH_PARENT);
                checkboxParams.rightMargin = dp(6);
                row.addView(checkbox, checkboxParams);
                LinearLayout content = new LinearLayout(RuntimeActivity.this);
                content.setOrientation(LinearLayout.VERTICAL);
                content.setGravity(Gravity.CENTER_VERTICAL);
                row.addView(content, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                LinearLayout valueRow = new LinearLayout(RuntimeActivity.this);
                valueRow.setOrientation(LinearLayout.HORIZONTAL);
                valueRow.setGravity(Gravity.CENTER_VERTICAL);
                content.addView(valueRow, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                TextView value = new TextView(RuntimeActivity.this);
                value.setText(entry.value);
                value.setTextColor(UI_TEXT);
                value.setTextSize(landscape ? 16 : 18);
                value.setTypeface(android.graphics.Typeface.create("sans-serif-medium",
                        android.graphics.Typeface.NORMAL));
                valueRow.addView(value, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                if (historyMode) liveValueViews.put(entry.id, value);
                TextView type = new TextView(RuntimeActivity.this);
                type.setText(entry.type);
                type.setTextColor(frostedGlassActive ? UI_TEXT : UI_ACCENT);
                type.setTextSize(12);
                type.setPadding(dp(8), dp(4), dp(8), dp(4));
                type.setBackground(roundDrawable(
                        frostedGlassActive ? 0x4DFFFFFF : 0xFF243951,
                        dp(frostedGlassActive ? 16 : 10),
                        Color.TRANSPARENT));
                valueRow.addView(type);
                if (historyMode && !entry.originalValue.isEmpty()) {
                    TextView original = new TextView(RuntimeActivity.this);
                    original.setText(AppLocalization.text(RuntimeActivity.this, "Gốc")
                            + ": " + entry.originalValue);
                    original.setTextColor(UI_DESCRIPTION);
                    original.setTextSize(landscape ? 10 : 11);
                    LinearLayout.LayoutParams originalParams = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
                    originalParams.topMargin = dp(2);
                    content.addView(original, originalParams);
                }
                TextView metadata = new TextView(RuntimeActivity.this);
                metadata.setText(entry.location + "  ·  "
                        + AppLocalization.text(RuntimeActivity.this, entry.referenceKind));
                metadata.setTextColor(UI_DESCRIPTION);
                metadata.setTextSize(landscape ? 11 : 12);
                metadata.setMaxLines(2);
                metadata.setEllipsize(android.text.TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams metadataParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                metadataParams.topMargin = dp(3);
                content.addView(metadata, metadataParams);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rowParams.bottomMargin = dp(landscape ? 10 : 12);
                final FrameLayout neumorphicRowSurface = frostedGlassActive
                        ? null
                        : createNeumorphicControlSurface(row, 16,
                                checkbox.isChecked() ? COLOR_MEMORY_ROW_SELECTED
                                        : COLOR_NEUMORPHIC_FACE,
                                4);
                results.addView(neumorphicRowSurface != null ? neumorphicRowSurface : row,
                        rowParams);
                Runnable updateSelectedAppearance = () -> {
                    if (frostedGlassActive) {
                        row.setBackground(roundDrawable(
                                checkbox.isChecked()
                                        ? GlassEffectLevels.FOCUSED_ROW_OVERLAY_COLOR
                                        : row.hasFocus()
                                                ? GlassEffectLevels.FOCUSED_ROW_OVERLAY_COLOR
                                                : MEMORY_GLASS_STATIC_FILL,
                                dp(18), Color.TRANSPARENT));
                    } else {
                        updateNeumorphicControlFill(neumorphicRowSurface, 16,
                                checkbox.isChecked() ? COLOR_MEMORY_ROW_SELECTED
                                        : COLOR_NEUMORPHIC_FACE,
                                4);
                    }
                };
                updateSelectedAppearance.run();
                row.setOnFocusChangeListener((view, focused) -> updateSelectedAppearance.run());
                checkbox.setOnCheckedChangeListener((button, checked) -> {
                    if (checked) selectedCandidateIds.add(entry.id);
                    else selectedCandidateIds.remove(entry.id);
                    updateSelectedAppearance.run();
                    updateBatchEditAction();
                });
                row.setOnClickListener(view -> checkbox.setChecked(!checkbox.isChecked()));
            }
            if (pendingRestoreScrollY >= 0) {
                int restoreY = pendingRestoreScrollY;
                pendingRestoreScrollY = -1;
                resultsScroll.post(() -> resultsScroll.scrollTo(0, restoreY));
            }
        }

        private String memoryResultCount(int total) {
            if (AppLocalization.isEnglish(RuntimeActivity.this))
                return total + (total == 1 ? " result" : " results");
            return total + " kết quả";
        }

        private String resultCountLabel(int total) {
            if (!historyMode && hasRefinedSearch) {
                if (AppLocalization.isEnglish(RuntimeActivity.this))
                    return total + "/" + initialSearchTotal + " results";
                return total + "/" + initialSearchTotal + " kết quả";
            }
            return memoryResultCount(total);
        }

        private void editSelectedEntries() {
            if (selectedCandidateIds.isEmpty()) return;
            boolean landscape = getResources().getConfiguration().orientation
                    == Configuration.ORIENTATION_LANDSCAPE;
            dismissMemoryTypeFilter();
            dismissBatchEditPopup();
            query.clearFocus();
            LinearLayout card = new LinearLayout(RuntimeActivity.this);
            card.setOrientation(LinearLayout.VERTICAL);
            if (!frostedGlassActive) {
                card.setClipChildren(false);
                card.setClipToPadding(false);
            }
            card.setPadding(
                    dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                    dp(AppPopupDimensions.PANEL_TOP_PADDING_DP),
                    dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                    dp(AppPopupDimensions.PANEL_BOTTOM_PADDING_DP));
            card.setBackground(roundDrawable(EDGE_PANEL_COLOR, dp(24),
                    Color.TRANSPARENT));

            TextView title = new TextView(RuntimeActivity.this);
            title.setText(AppLocalization.text(RuntimeActivity.this, "Sửa hàng loạt"));
            title.setTextColor(UI_TEXT);
            styleRuntimePopupTitle(title);
            card.addView(title);

            TextView metadata = new TextView(RuntimeActivity.this);
            int selectedCount = selectedCandidateIds.size();
            String selectedCountLabel = selectedCount + " "
                    + AppLocalization.text(RuntimeActivity.this, "giá trị được chọn");
            metadata.setText(selectedCountLabel);
            metadata.setSingleLine(true);
            metadata.setEllipsize(android.text.TextUtils.TruncateAt.END);
            addRuntimePopupDescription(card, metadata);

            EditText value = new EditText(RuntimeActivity.this);
            value.setSingleLine(true);
            value.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED
                    | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            styleMemoryInput(value, landscape, NativeTextFieldStyle.CORNER_RADIUS_DP);
            if (!frostedGlassActive) NativeTextFieldStyle.apply(value);
            value.setHint(AppLocalization.text(RuntimeActivity.this, "Giá trị cần áp dụng"));
            AppInputHintStyle.apply(value);
            value.setText(initialSelectedValue());
            value.setSelection(value.length());
            value.setFocusable(true);
            value.setFocusableInTouchMode(true);
            LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    frostedGlassActive
                            ? dp(AppPopupDimensions.STANDARD_ACTION_MIN_HEIGHT_DP)
                            : ViewGroup.LayoutParams.WRAP_CONTENT);
            valueParams.topMargin = dp(AppPopupDimensions.SPACE_4_DP);
            View valueSurface;
            if (frostedGlassActive && popupContentBlurTarget != null) {
                RuntimeGlassSurface valueGlass = createRuntimeGlassSurface(
                        NativeTextFieldStyle.CORNER_RADIUS_DP,
                        GlassEffectLevels.LEVEL_2, gameplayBlurTarget, Color.TRANSPARENT);
                FrameLayout valueInputContainer = new FrameLayout(RuntimeActivity.this);
                valueGlass.setContent(valueInputContainer);
                valueInputContainer.addView(value, new FrameLayout.LayoutParams(-1, -1));
                valueSurface = valueGlass;
            } else {
                valueSurface = value;
            }
            PopupValidationMessage.Field valueValidation =
                    PopupValidationMessage.wrapField(RuntimeActivity.this, valueSurface, value);
            card.addView(valueValidation.view(), valueParams);

            TextView cancel = dialogAction(AppLocalization.text(RuntimeActivity.this, "Hủy"));
            TextView save = primaryDialogAction(
                    AppLocalization.text(RuntimeActivity.this, "Xác nhận"));
            save.setTextColor(UI_ACCENT);
            cancel.setTextColor(UI_MUTED);
            addEdgeSwipePopupFooter(card, null, cancel, save);
            PopupValidationMessage.Host popupHost =
                    PopupValidationMessage.wrapPopup(RuntimeActivity.this, card);
            valueValidation.setHost(popupHost);
            cancel.setOnClickListener(view -> dismissBatchEditPopup());
            save.setOnClickListener(view -> {
                String newValue = value.getText().toString().trim();
                if (newValue.isEmpty()) {
                    valueValidation.showError(AppLocalization.text(RuntimeActivity.this,
                            "Nhập giá trị số"));
                    return;
                }
                int[] ids = new int[selectedCandidateIds.size()];
                int index = 0;
                for (Integer id : selectedCandidateIds) ids[index++] = id;
                save.setEnabled(false);
                int operation = historyMode
                        ? BluetoothProtocol.MEMORY_EDITOR_HISTORY_EDIT_ALL : 6;
                sendMemoryEditorRequest(operation, "", 0, newValue, selectedFilter,
                        currentPage, ids, reply -> {
                            save.setEnabled(true);
                            if (!reply.success) {
                                valueValidation.showError(AppLocalization.text(RuntimeActivity.this,
                                        "Giá trị không hợp lệ hoặc đã thay đổi."));
                                return;
                            }
                            selectedCandidateIds.clear();
                            updateBatchEditAction();
                            dismissBatchEditPopup();
                            showResults(reply);
                            if (!historyMode) refreshHistoryCount();
                        });
            });

            RuntimePopup popup = createEdgeMenuPopup();
            batchEditPopup = popup;
            popup.setBlurTarget(gameplayBlurTarget);
            // The runtime framebuffer is brighter than the launcher's popup backdrop.
            // Add a small neutral tint so the same glass level reads consistently.
            popup.setGlassOverlayColor(0x3D181818);
            popup.setContentView(popupHost);
            popup.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
                    | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            setHiddenForBatchEdit(true);
            showRuntimeDialog(popup);
            registerResponsiveDialog(popup,
                    () -> setDialogWindowSize(popup,
                            AppPopupDimensions.RUNTIME_DIALOG_SIDE_MARGIN_DP,
                            AppPopupDimensions.WIDE_DIALOG_MAX_WIDTH_DP,
                            ViewGroup.LayoutParams.WRAP_CONTENT),
                    ignored -> {
                        if (batchEditPopup == popup) batchEditPopup = null;
                        setHiddenForBatchEdit(false);
                    });
            value.requestFocus();
            value.postDelayed(() -> {
                if (batchEditPopup != popup || !popup.isShowing()) return;
                InputMethodManager inputMethodManager = (InputMethodManager)
                        getSystemService(Context.INPUT_METHOD_SERVICE);
                if (inputMethodManager != null)
                    inputMethodManager.showSoftInput(value, InputMethodManager.SHOW_IMPLICIT);
            }, 160);
        }

        private void dismissBatchEditPopup() {
            RuntimePopup popup = batchEditPopup;
            batchEditPopup = null;
            if (popup != null && popup.isShowing()) popup.dismiss();
        }

        private String initialSelectedValue() {
            String selectedValue = "";
            for (Integer id : selectedCandidateIds) {
                String currentValue = candidateValues.get(id);
                if (currentValue != null && !currentValue.isEmpty()
                        && !"unavailable".equalsIgnoreCase(currentValue))
                    selectedValue = currentValue;
            }
            return selectedValue;
        }

        private MemoryEditorSessionSnapshot snapshotSession() {
            return new MemoryEditorSessionSnapshot(query.getText().toString(), selectedFilter,
                    currentPage, currentPageCount, initialSearchTotal, historyTotal,
                    resultsScroll == null ? 0 : resultsScroll.getScrollY(), historyMode,
                    hasSearchBaseline, hasRefinedSearch, selectedCandidateIds, candidateValues);
        }

        private void close() {
            closing = true;
            sendMemoryEditorRequest(4, "", 0, "", null);
            dialog.dismiss();
        }
    }

    private void showEmulationSpeedDialog() {
        final int startingSpeed = Math.min(
                BluetoothProtocol.MAX_EMULATION_SPEED_PERCENT, emulationSpeedPercent);
        final RuntimePopup dialog = createEdgeMenuPopup();
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.PANEL_TOP_PADDING_DP),
                dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.PANEL_BOTTOM_PADDING_DP));
        card.setBackground(roundDrawable(EDGE_PANEL_COLOR, dp(24),
                Color.TRANSPARENT));

        TextView title = new TextView(this);
        title.setText(AppLocalization.text(this, "Tốc độ giả lập"));
        title.setTextColor(UI_TEXT);
        styleRuntimePopupTitle(title);
        card.addView(title);

        TextView description = new TextView(this);
        description.setText(AppLocalization.text(this,
                "Thay đổi tốc độ đồng hồ MIDlet và các độ trễ được hỗ trợ. "
                        + "Âm thanh và giao diện Android vẫn ở tốc độ bình thường."));
        addRuntimePopupDescription(card, description);

        TextView value = new TextView(this);
        value.setTextColor(UI_ACCENT);
        value.setTextSize(20);
        LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        valueParams.topMargin = dp(10);
        card.addView(value, valueParams);

        SeekBar seekBar = new SeekBar(this);
        seekBar.setMax(EMULATION_SPEED_PRESETS.length - 1);
        int initialIndex = nearestSpeedPreset(emulationSpeedPercent);
        seekBar.setProgress(initialIndex);
        seekBar.setProgressTintList(android.content.res.ColorStateList.valueOf(UI_ACCENT));
        seekBar.setThumbTintList(android.content.res.ColorStateList.valueOf(UI_ACCENT));
        seekBar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF455770));
        setRuntimeFocusOutline(seekBar, 16, Color.TRANSPARENT, 0x22FFFFFF);
        LinearLayout.LayoutParams seekParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        seekParams.topMargin = dp(8);
        card.addView(seekBar, seekParams);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int percent = EMULATION_SPEED_PRESETS[Math.max(0,
                        Math.min(EMULATION_SPEED_PRESETS.length - 1, progress))];
                value.setText(formatSpeed(percent));
                if (fromUser) setEmulationSpeed(percent);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
        value.setText(formatSpeed(emulationSpeedPercent));
        LinearLayout range = new LinearLayout(this);
        range.setOrientation(LinearLayout.HORIZONTAL);
        TextView minimum = new TextView(this);
        minimum.setText("0.25x");
        minimum.setTextColor(UI_MUTED);
        minimum.setTextSize(14);
        TextView maximum = new TextView(this);
        maximum.setText(formatSpeed(BluetoothProtocol.MAX_EMULATION_SPEED_PERCENT));
        maximum.setTextColor(UI_MUTED);
        maximum.setTextSize(14);
        range.addView(minimum, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        maximum.setGravity(Gravity.RIGHT);
        range.addView(maximum, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(range);

        TextView confirm = primaryDialogAction(AppLocalization.text(this, "Xác nhận"));
        TextView reset = dialogAction(AppLocalization.text(this, "Thiết lập lại"));
        TextView cancel = dialogAction(AppLocalization.text(this, "Hủy"));
        cancel.setTextColor(UI_MUTED);
        reset.setTextColor(UI_ACCENT);
        reset.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        reset.setSingleLine(true);
        reset.setEllipsize(android.text.TextUtils.TruncateAt.END);
        confirm.setTextColor(UI_ACCENT);
        addEdgeSwipePopupFooter(card, reset, cancel, confirm);
        reset.setOnClickListener(view -> {
            seekBar.setProgress(nearestSpeedPreset(100));
            setEmulationSpeed(100);
        });
        cancel.setOnClickListener(view -> {
            setEmulationSpeed(startingSpeed);
            dialog.dismiss();
        });
        confirm.setOnClickListener(view -> dialog.dismiss());
        dialog.setContentView(card);
        dialog.setCancelable(true);
        dialog.setOnCancelListener(ignored -> setEmulationSpeed(startingSpeed));
        showRuntimeDialog(dialog);
        registerResponsiveDialog(dialog,
                () -> setDialogWindowSize(dialog,
                        AppPopupDimensions.RUNTIME_DIALOG_SIDE_MARGIN_DP,
                        AppPopupDimensions.WIDE_DIALOG_MAX_WIDTH_DP,
                        ViewGroup.LayoutParams.WRAP_CONTENT),
                null);
    }

    private TextView dialogAction(String label) {
        TextView button = new TextView(this);
        button.setText(label);
        button.setTextColor(0xFF9FC2FF);
        button.setTextSize(14);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.SPACE_3_DP),
                dp(AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.SPACE_3_DP));
        button.setMinHeight(dp(AppPopupDimensions.STANDARD_ACTION_MIN_HEIGHT_DP));
        button.setFocusable(true);
        button.setClickable(true);
        setRuntimeFocusOutline(button, 12, Color.TRANSPARENT, 0x22FFFFFF);
        return button;
    }

    private TextView primaryDialogAction(String label) {
        TextView button = dialogAction(label);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        return button;
    }

    private int nearestSpeedPreset(int percent) {
        int nearest = 0;
        for (int index = 1; index < EMULATION_SPEED_PRESETS.length; index++) {
            if (Math.abs(EMULATION_SPEED_PRESETS[index] - percent)
                    < Math.abs(EMULATION_SPEED_PRESETS[nearest] - percent)) nearest = index;
        }
        return nearest;
    }

    private static String formatSpeed(int percent) {
        if (percent % 100 == 0) return (percent / 100) + "x";
        String result = String.format(Locale.US, "%.2f", percent / 100f);
        while (result.endsWith("0")) result = result.substring(0, result.length() - 1);
        if (result.endsWith(".")) result = result.substring(0, result.length() - 1);
        return result + "x";
    }

    private void setEmulationSpeed(int percent) {
        int bounded = Math.max(25,
                Math.min(BluetoothProtocol.MAX_EMULATION_SPEED_PERCENT, percent));
        emulationSpeedPercent = bounded;
        send(BluetoothProtocol.SET_SPEED, bounded);
    }

    private int currentViewportWidthPx() {
        if (root != null && root.getWidth() > 0) return root.getWidth();
        Rect visibleFrame = new Rect();
        getWindow().getDecorView().getWindowVisibleDisplayFrame(visibleFrame);
        if (visibleFrame.width() > 0) return visibleFrame.width();
        return getResources().getDisplayMetrics().widthPixels;
    }

    private void setDialogWindowSize(RuntimePopup dialog, int sideMarginDp, int maxWidthDp,
            int height) {
        dialog.setSize(sideMarginDp, maxWidthDp, height);
    }

    private void setDialogWindowSize(Dialog dialog, int sideMarginDp, int maxWidthDp,
            int height) {
        Window window = dialog.getWindow();
        if (window == null) return;
        int availableWidth = Math.max(dp(1), currentViewportWidthPx() - dp(sideMarginDp));
        window.setLayout(Math.min(availableWidth, dp(maxWidthDp)), height);
        WindowManager.LayoutParams attributes = window.getAttributes();
        int safeCenterOffset = isPortraitFullscreenPopupSafeViewport()
                ? runtimePopupSafeCenterOffset() : 0;
        if (attributes.y != safeCenterOffset) {
            attributes.y = safeCenterOffset;
            window.setAttributes(attributes);
        }
    }

    private void registerResponsiveDialog(RuntimePopup dialog, Runnable resize,
            DialogInterface.OnDismissListener onDismiss) {
        ResponsiveDialog entry = new ResponsiveDialog(dialog, resize);
        responsiveDialogs.add(entry);
        dialog.setOnDismissListener(dismissed -> {
            responsiveDialogs.remove(entry);
            if (onDismiss != null) onDismiss.onDismiss(dismissed);
            getWindow().getDecorView().post(this::applyStatusBarPreference);
        });
        resize.run();
    }

    private void registerResponsiveDialog(Dialog dialog, Runnable resize,
            DialogInterface.OnDismissListener onDismiss) {
        ResponsiveDialog entry = new ResponsiveDialog(dialog, resize);
        responsiveDialogs.add(entry);
        applyStatusBarPreference(dialog.getWindow());
        dialog.setOnDismissListener(dismissed -> {
            responsiveDialogs.remove(entry);
            if (onDismiss != null) onDismiss.onDismiss(dismissed);
            getWindow().getDecorView().post(this::applyStatusBarPreference);
        });
        resize.run();
    }

    private void resizeResponsiveDialogs() {
        for (ResponsiveDialog entry : new ArrayList<>(responsiveDialogs)) {
            if (!entry.isShowing()) {
                responsiveDialogs.remove(entry);
            } else {
                entry.resize.run();
            }
        }
    }

    private int availableDialogHeight() {
        boolean landscape = isLandscapeViewport();
        int verticalClearanceDp = landscape
                ? AppPopupDimensions.LANDSCAPE_MODAL_VERTICAL_EDGE_CLEARANCE_DP * 2
                : AppPopupDimensions.PORTRAIT_DIALOG_SIDE_MARGIN_DP;
        return availableDialogHeight(verticalClearanceDp);
    }

    private int availableEdgeSwipePopupHeight() {
        int height = root != null && root.getHeight() > 0
                ? root.getHeight() : getResources().getDisplayMetrics().heightPixels;
        int clearanceDp = isLandscapeViewport()
                ? AppPopupDimensions.LANDSCAPE_MODAL_VERTICAL_EDGE_CLEARANCE_DP
                : AppPopupDimensions.MODAL_VERTICAL_EDGE_CLEARANCE_DP;
        return Math.max(dp(1), height - runtimePopupTopSafeInset()
                - runtimePopupBottomSafeInset() - dp(clearanceDp * 2));
    }

    private int runtimePopupSafeCenterOffset() {
        return (runtimePopupTopSafeInset() - runtimePopupBottomSafeInset()) / 2;
    }

    private boolean isPortraitFullscreenPopupSafeViewport() {
        return !isLandscapeViewport() && isGameplayCanvasActive()
                && (isFullScreenModeEnabled() || isCanvasStretchToFillActive());
    }

    private int runtimePopupTopSafeInset() {
        int inset = Math.max(visibleStatusBarInsetTop, cutoutSafeInsetTop);
        if (isPortraitFullscreenPopupSafeViewport()) {
            inset = Math.max(inset, popupStableStatusBarInsetTop);
            if (inset == 0) {
                int dimensionId = getResources().getIdentifier(
                        "status_bar_height", "dimen", "android");
                if (dimensionId != 0)
                    inset = getResources().getDimensionPixelSize(dimensionId);
            }
        }
        return inset;
    }

    private int runtimePopupBottomSafeInset() {
        int bottomInset = cutoutSafeInsetBottom;
        boolean navigationVisible = !navigationBarHiddenByRuntime
                && !isFullScreenModeEnabled() && !isCanvasStretchToFillActive();
        boolean reserveNavigationArea = navigationVisible
                || isPortraitFullscreenPopupSafeViewport();
        if (reserveNavigationArea) {
            bottomInset = Math.max(bottomInset, navigationBarPopupInsetBottom);
            if (isPortraitFullscreenPopupSafeViewport()
                    && bottomInset <= cutoutSafeInsetBottom) {
                int dimensionId = getResources().getIdentifier(
                        "navigation_bar_height", "dimen", "android");
                if (dimensionId != 0)
                    bottomInset = Math.max(bottomInset,
                            getResources().getDimensionPixelSize(dimensionId));
            }
        }
        return bottomInset;
    }

    private int availableDialogHeight(int verticalMarginDp) {
        int available = root != null && root.getHeight() > 0
                ? root.getHeight() : getResources().getDisplayMetrics().heightPixels;
        android.graphics.Rect visibleFrame = new android.graphics.Rect();
        getWindow().getDecorView().getWindowVisibleDisplayFrame(visibleFrame);
        boolean portraitFullscreenSafeArea = isPortraitFullscreenPopupSafeViewport();
        if (!portraitFullscreenSafeArea && visibleFrame.height() > dp(200))
            available = Math.min(available, visibleFrame.height());
        boolean landscape = isLandscapeViewport();
        int margin = dp(verticalMarginDp);
        int minimum = landscape ? dp(180) : dp(220);
        if (portraitFullscreenSafeArea) {
            available = Math.max(dp(1), available
                    - runtimePopupTopSafeInset() - runtimePopupBottomSafeInset());
            return Math.max(dp(1), available - margin);
        }
        return Math.max(minimum, available - margin);
    }

    private int fitRuntimePopupContent(View content, int width, int maxHeight) {
        ScrollView scroll = findRuntimePopupScrollView(content);
        View viewport = scroll == null ? null
                : findRuntimePopupScrollViewport(content, scroll);
        ViewGroup.LayoutParams viewportParams =
                viewport == null ? null : viewport.getLayoutParams();
        if (viewportParams != null) {
            viewportParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            if (viewportParams instanceof LinearLayout.LayoutParams)
                ((LinearLayout.LayoutParams) viewportParams).weight = 0f;
            viewport.setLayoutParams(viewportParams);
        }

        content.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int measuredHeight = content.getMeasuredHeight();
        if (measuredHeight > maxHeight && viewport != null && viewportParams != null) {
            int naturalScrollHeight = viewport.getMeasuredHeight();
            int fixedHeight = Math.max(0, measuredHeight - naturalScrollHeight);
            int maxScrollHeight = Math.max(0, maxHeight - fixedHeight);
            viewportParams.height = Math.min(naturalScrollHeight, maxScrollHeight);
            viewport.setLayoutParams(viewportParams);
            content.measure(
                    View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            measuredHeight = content.getMeasuredHeight();
        }
        return Math.max(dp(1), Math.min(maxHeight, measuredHeight));
    }

    private ScrollView findRuntimePopupScrollView(View view) {
        if (view instanceof ScrollView) return (ScrollView) view;
        if (!(view instanceof ViewGroup)) return null;
        ViewGroup group = (ViewGroup) view;
        for (int index = 0; index < group.getChildCount(); index++) {
            ScrollView found = findRuntimePopupScrollView(group.getChildAt(index));
            if (found != null) return found;
        }
        return null;
    }

    private View findRuntimePopupScrollViewport(View content, ScrollView scroll) {
        View viewport = scroll;
        android.view.ViewParent parent = viewport.getParent();
        while (parent instanceof ViewGroup && parent != content) {
            viewport = (View) parent;
            parent = viewport.getParent();
        }
        return parent == content ? viewport : scroll;
    }

    /** Uses the runtime content viewport, not a visible-frame bound that may shrink with a popup. */
    private int availableAutoClickPopupHeight() {
        return availableEdgeSwipePopupHeight();
    }

    private void toggleGamepadForSession() {
        gamepadVisibleForSession = !gamepadVisibleForSession;
        if (!gamepadVisibleForSession && gamepadControls != null)
            gamepadControls.cancelActiveTouches();
        updateCanvasLayout();
    }

    // ---- Auto click ----

    private static final int AUTO_CLICK_SHADOW_BLEED_DP = 16;
    private static final int[] AUTO_CLICK_KEYS = {
            -6, -7, -1, -2, -3, -4, -5, '1', '2', '3', '4', '5', '6', '7', '8', '9', '*', '0', '#'};
    private HandlerThread autoClickThread;
    private Handler autoClickHandler;
    private final Set<Integer> heldAutoKeys = new HashSet<>();
    private final RectF autoClickCanvas = new RectF();
    private AutoClickStore.Data autoClickData;
    private AutoClickOverlay autoClickOverlay;
    private File autoClickJar;
    private volatile boolean userTouchingCanvas;
    private boolean autoClickHiddenForOverview;

    private final AutoClickEngine autoClickEngine = new AutoClickEngine(new AutoClickEngine.Host() {
        @Override public long now() { return SystemClock.uptimeMillis(); }

        @Override public void schedule(Runnable task, long atMillis) {
            if (autoClickHandler != null) autoClickHandler.postAtTime(task, atMillis);
        }

        @Override public void unschedule(Runnable task) {
            if (autoClickHandler != null) autoClickHandler.removeCallbacks(task);
        }

        @Override public boolean press(AutoClickEngine.Action action) {
            if (!canAutoClick()) return false;
            if (action.point) {
                if (userTouchingCanvas || !gameSettings.touchEnabled) return false;
                send(3, autoClickX(action), autoClickY(action));
            } else {
                synchronized (heldKeyLock) {
                    if (heldAutoKeys.contains(action.keyCode)) return false;
                }
                dispatchAutoKey(action.keyCode, true);
            }
            return true;
        }

        @Override public void release(AutoClickEngine.Action action) {
            if (action.point) send(5, autoClickX(action), autoClickY(action));
            else dispatchAutoKey(action.keyCode, false);
        }
    });

    private void dispatchAutoKey(int code, boolean down) {
        dispatchKey(code, down, heldAutoKeys, 1);
    }

    private int autoClickX(AutoClickEngine.Action action) {
        return Math.round(action.x * Math.max(0, gameSettings.canvasWidth - 1));
    }

    private int autoClickY(AutoClickEngine.Action action) {
        return Math.round(action.y * Math.max(0, gameSettings.canvasHeight - 1));
    }

    private boolean canAutoClick() {
        if (stopping || runtimeHostExited || !initialDisplayReady || nativeVisible) return false;
        if (!activityResumed) return shouldKeepRuntimeInBackground();
        return textInputPanel == null && activeRuntimePopupCount == 0
                && (edgeMenu == null || !edgeMenu.open);
    }

    private void userPointer(int action, int x, int y) {
        if (action == 3) {
            userTouchingCanvas = true;
            autoClickEngine.releasePointer();
        } else if (action == 5) {
            userTouchingCanvas = false;
        }
        send(action, x, y);
    }

    private void setupAutoClick() {
        autoClickThread = new HandlerThread("J2MEX-AutoClick",
                android.os.Process.THREAD_PRIORITY_DEFAULT);
        autoClickThread.start();
        autoClickHandler = new Handler(autoClickThread.getLooper());
        String jarPath = getIntent().getStringExtra("jar");
        autoClickJar = jarPath == null ? null : new File(jarPath);
        autoClickData = AutoClickStore.load(autoClickJar);
        autoClickOverlay = new AutoClickOverlay(this, new AutoClickOverlay.Listener() {
            @Override public boolean canvasBounds(RectF output) {
                if (screen == null || screenView == null || !screenView.isShown()
                        || !screen.getCanvasBounds(autoClickCanvas)) return false;
                int[] canvasOrigin = new int[2];
                int[] overlayOrigin = new int[2];
                screenView.getLocationInWindow(canvasOrigin);
                autoClickOverlay.getLocationInWindow(overlayOrigin);
                output.set(autoClickCanvas);
                output.offset(canvasOrigin[0] - overlayOrigin[0],
                        canvasOrigin[1] - overlayOrigin[1]);
                return true;
            }

            @Override public List<AutoClickEngine.Action> actions() {
                return autoClickData.actions;
            }

            @Override public void toggleRunning() {
                if (autoClickEngine.isRunning()) {
                    stopAutoClick();
                } else if (autoClickData.actions.isEmpty()) {
                    showAutoClickActions();
                } else {
                    autoClickOverlay.setExpanded(false);
                    autoClickOverlay.setRunning(true);
                    autoClickEngine.start(autoClickData.actions);
                }
            }

            @Override public void editActions() { showAutoClickActions(); }

            @Override public void closeAutoClick() {
                stopAutoClick();
                autoClickOverlay.setExpanded(false);
                autoClickOverlay.setVisibility(View.GONE);
            }

            @Override public void buttonMoved(float x, float y) {
                autoClickData.buttonX = x;
                autoClickData.buttonY = y;
                saveAutoClick();
            }

            @Override public void pointMoved(AutoClickEngine.Action action, boolean finished) {
                if (finished) saveAutoClick();
            }

            @Override public void pointDragStarted() {
                autoClickEngine.releasePointer();
            }
        });
        autoClickOverlay.setPosition(autoClickData.buttonX, autoClickData.buttonY);
        autoClickOverlay.setVisibility(View.GONE);
        root.addView(autoClickOverlay, new FrameLayout.LayoutParams(-1, -1));
    }

    private void showAutoClick() {
        if (autoClickOverlay == null) return;
        autoClickOverlay.setVisibility(View.VISIBLE);
        autoClickOverlay.setExpanded(true);
    }

    private void stopAutoClick() {
        autoClickEngine.stop();
        if (autoClickOverlay == null) return;
        autoClickOverlay.setRunning(false);
    }

    private void saveAutoClick() {
        if (!AutoClickStore.save(autoClickJar, autoClickData))
            showRuntimeToast("Không thể lưu auto click.");
    }

    private String autoClickKeyName(int code) {
        switch (code) {
            case -6: return "L";
            case -7: return "R";
            case -1: return "↑";
            case -2: return "↓";
            case -3: return "←";
            case -4: return "→";
            case -5: return "F";
            default: return String.valueOf((char) code);
        }
    }

    private String autoClickActionLabel(int index, AutoClickEngine.Action action) {
        String label = action.point ? AppLocalization.text(this, "Điểm chạm")
                : AppLocalization.text(this, "Phím") + " " + autoClickKeyName(action.keyCode);
        return (index + 1) + ". " + label;
    }

    private static String fitAutoClickSummary(String text, TextView view, int availableWidth) {
        if (availableWidth <= 0) return "";
        android.text.TextPaint paint = view.getPaint();
        if (paint.measureText(text) <= availableWidth) return text;
        String ellipsis = "...";
        float ellipsisWidth = paint.measureText(ellipsis);
        if (ellipsisWidth > availableWidth) return "";
        int end = text.length();
        while (end > 0 && paint.measureText(text, 0, end) + ellipsisWidth > availableWidth)
            end--;
        return text.substring(0, end).trim() + ellipsis;
    }

    private LinearLayout autoClickCard(String titleText) {
        return autoClickCard(titleText, null);
    }

    private LinearLayout autoClickCard(String titleText, TextView headerAction) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.PANEL_TOP_PADDING_DP),
                dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.PANEL_BOTTOM_PADDING_DP));
        card.setClipChildren(false);
        card.setClipToPadding(false);
        card.setBackground(roundDrawable(EDGE_PANEL_COLOR, dp(24), Color.TRANSPARENT));
        TextView title = new TextView(this);
        title.setText(AppLocalization.text(this, titleText));
        title.setTextColor(UI_TEXT);
        styleRuntimePopupTitle(title);
        if (headerAction == null) {
            card.addView(title);
        } else {
            LinearLayout titleRow = new LinearLayout(this);
            titleRow.setGravity(Gravity.CENTER_VERTICAL);
            titleRow.addView(title, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            headerAction.setTextColor(UI_ACCENT);
            headerAction.setTextSize(14);
            headerAction.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            headerAction.setSingleLine(true);
            titleRow.addView(headerAction);
            card.addView(titleRow);
        }
        return card;
    }

    private void addAutoClickDescription(LinearLayout card, String value) {
        TextView description = new TextView(this);
        description.setText(AppLocalization.text(this, value));
        addRuntimePopupDescription(card, description);
    }

    /** Standard EdgeSwipe footer: equal 16dp clearances and stable left/right anchoring. */
    private void addEdgeSwipePopupFooter(LinearLayout panel, TextView leftAction,
            TextView cancel, TextView primary) {
        addEdgeSwipePopupFooter(panel, leftAction, cancel, primary, UI_ACCENT, UI_MUTED);
    }

    private void addEdgeSwipePopupFooter(LinearLayout panel, TextView leftAction,
            TextView cancel, TextView primary, int leftActionColor, int cancelColor) {
        if (cancel != null) cancel.setTextColor(cancelColor);
        primary.setTextColor(UI_ACCENT);
        if (leftAction != null) {
            leftAction.setTextColor(leftActionColor);
            leftAction.setSingleLine(true);
        }
        AppPopupFooter.add(this, panel, leftAction, cancel, primary);
    }

    private View autoClickControlSurface(View content, int cornerRadiusDp) {
        if (frostedGlassActive) {
            FrameLayout surface = new FrameLayout(this);
            surface.setClipChildren(true);
            surface.setClipToPadding(true);
            surface.setBackground(roundDrawable(MEMORY_GLASS_STATIC_FILL,
                    dp(cornerRadiusDp), Color.TRANSPARENT));
            surface.setClipToOutline(true);
            content.setElevation(0f);
            content.setStateListAnimator(null);
            surface.addView(content, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            return surface;
        }
        return createAutoClickNeumorphicSurface(content, cornerRadiusDp);
    }

    private FrameLayout createAutoClickNeumorphicSurface(View content, int cornerRadiusDp) {
        int shadowDepth = dp(4);
        int horizontalBleed = dp(isLandscapeViewport() ? 14
                : AUTO_CLICK_SHADOW_BLEED_DP);
        int verticalBleed = Math.round(shadowDepth * 1.7f);
        View shadow = new View(this);
        shadow.setBackground(new NeumorphicCardDrawable(COLOR_NEUMORPHIC_FACE,
                COLOR_NEUMORPHIC_LIGHT, COLOR_NEUMORPHIC_DARK,
                dp(cornerRadiusDp), shadowDepth, shadowDepth,
                horizontalBleed, verticalBleed));
        shadow.setClickable(false);
        shadow.setFocusable(false);
        shadow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        FrameLayout surface = new FrameLayout(this) {
            @Override protected void onLayout(boolean changed, int left, int top,
                    int right, int bottom) {
                super.onLayout(changed, left, top, right, bottom);
                shadow.layout(-horizontalBleed, -verticalBleed,
                        right - left + horizontalBleed, bottom - top + verticalBleed);
            }
        };
        surface.setClipChildren(false);
        surface.setClipToPadding(false);
        surface.addView(shadow, new FrameLayout.LayoutParams(0, 0));
        content.setBackground(null);
        content.setElevation(0f);
        content.setStateListAnimator(null);
        surface.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return surface;
    }

    /** Keep the title and actions fixed while only the action list scrolls. */
    private void showAutoClickBodyPopup(RuntimePopup dialog, LinearLayout card,
            ScrollView bodyScroll, LinearLayout bodyContent) {
        showAutoClickBodyPopup(dialog, card, bodyScroll, bodyScroll, bodyContent,
                AppPopupDimensions.RUNTIME_DIALOG_SIDE_MARGIN_DP,
                AppPopupDimensions.WIDE_DIALOG_MAX_WIDTH_DP, null);
    }

    private void showAutoClickBodyPopup(RuntimePopup dialog, LinearLayout card,
            ScrollView bodyScroll, View bodyViewport, LinearLayout bodyContent,
            int sideMarginDp, int maxWidthDp) {
        showAutoClickBodyPopup(dialog, card, bodyScroll, bodyViewport, bodyContent,
                sideMarginDp, maxWidthDp, null);
    }

    private void showAutoClickBodyPopup(RuntimePopup dialog, LinearLayout card,
            ScrollView bodyScroll, View bodyViewport, LinearLayout bodyContent,
            int sideMarginDp, int maxWidthDp, Runnable beforeResize) {
        bodyScroll.setVerticalScrollBarEnabled(false);
        bodyScroll.setFillViewport(false);
        dialog.setContentView(card);
        dialog.setCancelable(true);
        showRuntimeDialog(dialog);
        Runnable resize = () -> {
            if (beforeResize != null) beforeResize.run();
            resizeAutoClickBodyPopup(dialog, card, bodyViewport, bodyContent,
                    sideMarginDp, maxWidthDp);
        };
        registerResponsiveDialog(dialog, resize, null);
        // The initial measurement can include the popup's short visible frame. Recalculate
        // from the activity viewport after the popup has completed its first layout pass.
        getWindow().getDecorView().postOnAnimation(() -> {
            if (dialog.isShowing()) resize.run();
        });
    }

    private void resizeAutoClickBodyPopup(RuntimePopup dialog, LinearLayout card,
            View bodyViewport, LinearLayout bodyContent, int sideMarginDp, int maxWidthDp) {
        int width = Math.min(Math.max(dp(1), currentViewportWidthPx() - dp(sideMarginDp)),
                dp(maxWidthDp));
        int innerWidth = Math.max(dp(1), width - card.getPaddingLeft()
                - card.getPaddingRight());
        int bodyWidth = innerWidth;
        ViewGroup.LayoutParams viewportParams = bodyViewport.getLayoutParams();
        if (viewportParams instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams margins =
                    (ViewGroup.MarginLayoutParams) viewportParams;
            bodyWidth -= margins.leftMargin + margins.rightMargin;
        }
        bodyContent.measure(
                View.MeasureSpec.makeMeasureSpec(Math.max(dp(1), bodyWidth),
                        View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));

        viewportParams.height = 0;
        bodyViewport.setLayoutParams(viewportParams);
        card.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int availableHeight = availableAutoClickPopupHeight();
        int maxBodyHeight = Math.max(dp(48), availableHeight - card.getMeasuredHeight());
        viewportParams.height = Math.min(bodyContent.getMeasuredHeight(), maxBodyHeight);
        bodyViewport.setLayoutParams(viewportParams);
        card.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        dialog.setVerticalOffset(runtimePopupSafeCenterOffset());
        setDialogWindowSize(dialog, sideMarginDp, maxWidthDp,
                Math.min(card.getMeasuredHeight(), availableHeight));
    }

    private void focusAutoClickInput(RuntimePopup dialog, EditText field) {
        field.requestFocus();
        field.postDelayed(() -> {
            if (!dialog.isShowing()) return;
            InputMethodManager manager = (InputMethodManager)
                    getSystemService(Context.INPUT_METHOD_SERVICE);
            if (manager != null)
                manager.showSoftInput(field, InputMethodManager.SHOW_IMPLICIT);
        }, 160);
    }

    private void showAutoClickActions() {
        stopAutoClick();
        autoClickOverlay.setExpanded(false);
        RuntimePopup dialog = createEdgeMenuPopup();
        LinearLayout card = autoClickCard("Auto click");
        ArrayList<TextView> actionHeadings = new ArrayList<>();
        ArrayList<LinearLayout> actionItems = new ArrayList<>();
        LinearLayout listContent = new LinearLayout(this);
        listContent.setOrientation(LinearLayout.VERTICAL);
        int rowShadowBleed = dp(isLandscapeViewport() ? 14
                : AUTO_CLICK_SHADOW_BLEED_DP);
        listContent.setPadding(rowShadowBleed, dp(6), rowShadowBleed, dp(6));
        if (!frostedGlassActive) {
            listContent.setClipChildren(false);
            listContent.setClipToPadding(false);
        }
        ScrollView listScroll = new EdgeFadeScrollView(this);
        listScroll.setClipChildren(true);
        listScroll.setClipToPadding(true);
        listScroll.addView(listContent, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout listViewport = new FrameLayout(this);
        listViewport.setClipChildren(true);
        listViewport.setClipToPadding(true);
        listViewport.addView(listScroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        listParams.leftMargin = -rowShadowBleed;
        listParams.rightMargin = -rowShadowBleed;
        listParams.topMargin = dp(12);
        card.addView(listViewport, listParams);
        TextView empty = runtimeSettingsText(
                AppLocalization.text(this, "Chưa có tác vụ. Hãy thêm phím hoặc điểm chạm."),
                14, UI_MUTED);
        if (autoClickData.actions.isEmpty()) listContent.addView(empty);
        for (int index = 0; index < autoClickData.actions.size(); index++) {
            AutoClickEngine.Action action = autoClickData.actions.get(index);
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setClipChildren(false);
            item.setClipToPadding(false);
            TextView heading = runtimeSettingsText("", 13, UI_ACCENT);
            heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            heading.setText(autoClickActionLabel(index, action));
            heading.setPadding(dp(4), 0, 0, 0);
            item.addView(heading, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setClipChildren(false);
            row.setClipToPadding(false);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
            rowParams.topMargin = dp(6);

            String timingSummary = AppLocalization.text(this, "Sau") + " "
                    + action.delayMs + "ms"
                    + " · " + AppLocalization.text(this, "Lặp") + " "
                    + action.intervalMs + "ms"
                    + " · " + AppLocalization.text(this, "Giữ") + " "
                    + action.holdMs + "ms";
            TextView timing = runtimeSettingsText(timingSummary, 13, UI_TEXT);
            timing.setSingleLine(true);
            timing.setGravity(Gravity.CENTER_VERTICAL);
            timing.setPadding(dp(14), 0, dp(10), 0);
            timing.addOnLayoutChangeListener((view, left, top, right, bottom,
                    oldLeft, oldTop, oldRight, oldBottom) -> {
                int availableWidth = timing.getWidth()
                        - timing.getPaddingLeft() - timing.getPaddingRight();
                String fitted = fitAutoClickSummary(
                        timingSummary, timing, availableWidth);
                if (!fitted.contentEquals(timing.getText())) timing.setText(fitted);
            });
            timing.setClickable(true);
            timing.setFocusable(true);
            setRuntimeFocusOutline(timing, 14, Color.TRANSPARENT, 0x22FFFFFF);
            timing.setOnClickListener(view -> {
                dialog.dismiss();
                showAutoClickTiming(action);
            });
            row.addView(autoClickControlSurface(timing, 14),
                    new LinearLayout.LayoutParams(0, dp(50), 1f));

            FrameLayout remove = new FrameLayout(this);
            remove.setClickable(true);
            remove.setFocusable(true);
            remove.setContentDescription(AppLocalization.text(this, "Xóa"));
            ImageView deleteIcon = new ImageView(this);
            deleteIcon.setImageResource(R.drawable.google_icon_delete);
            deleteIcon.setImageTintList(ColorStateList.valueOf(0x80FFFFFF));
            deleteIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            remove.addView(deleteIcon, new FrameLayout.LayoutParams(
                    dp(20), dp(20), Gravity.CENTER));
            remove.setOnClickListener(view -> {
                int scrollY = listScroll.getScrollY();
                autoClickData.actions.remove(action);
                saveAutoClick();
                autoClickOverlay.invalidate();
                listContent.removeView(item);
                int removedIndex = actionItems.indexOf(item);
                if (removedIndex >= 0) {
                    actionItems.remove(removedIndex);
                    actionHeadings.remove(removedIndex);
                }
                for (int rowIndex = 0; rowIndex < autoClickData.actions.size(); rowIndex++) {
                    actionHeadings.get(rowIndex).setText(
                            autoClickActionLabel(
                                    rowIndex, autoClickData.actions.get(rowIndex)));
                    LinearLayout.LayoutParams updatedParams =
                            (LinearLayout.LayoutParams) actionItems.get(rowIndex).getLayoutParams();
                    updatedParams.bottomMargin =
                            rowIndex == autoClickData.actions.size() - 1 ? 0 : dp(12);
                    actionItems.get(rowIndex).setLayoutParams(updatedParams);
                }
                if (autoClickData.actions.isEmpty() && empty.getParent() == null)
                    listContent.addView(empty, 0);
                else if (!autoClickData.actions.isEmpty() && empty.getParent() == listContent)
                    listContent.removeView(empty);
                listContent.post(() -> {
                    resizeAutoClickBodyPopup(dialog, card, listViewport, listContent,
                            AppPopupDimensions.RUNTIME_DIALOG_SIDE_MARGIN_DP,
                            AppPopupDimensions.WIDE_DIALOG_MAX_WIDTH_DP);
                    listScroll.post(() -> {
                        int maxScrollY = Math.max(0, listContent.getHeight()
                                - listScroll.getHeight());
                        listScroll.scrollTo(0, Math.min(scrollY, maxScrollY));
                    });
                });
            });
            LinearLayout.LayoutParams removeParams = new LinearLayout.LayoutParams(
                    dp(52), dp(50));
            removeParams.leftMargin = dp(12);
            row.addView(autoClickControlSurface(remove, 14), removeParams);
            item.addView(row, rowParams);
            LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            itemParams.bottomMargin = index == autoClickData.actions.size() - 1 ? 0 : dp(12);
            listContent.addView(item, itemParams);
            actionHeadings.add(heading);
            actionItems.add(item);
        }
        TextView close = dialogAction(AppLocalization.text(this, "Đóng"));
        TextView addKey = primaryDialogAction(AppLocalization.text(this, "Thêm phím"));
        close.setOnClickListener(view -> dialog.dismiss());
        addKey.setOnClickListener(view -> {
            dialog.dismiss();
            showAutoClickKeys();
        });
        addEdgeSwipePopupFooter(card, null, close, addKey, UI_ACCENT, UI_MUTED);
        showAutoClickBodyPopup(dialog, card, listScroll, listViewport, listContent,
                AppPopupDimensions.RUNTIME_DIALOG_SIDE_MARGIN_DP,
                AppPopupDimensions.WIDE_DIALOG_MAX_WIDTH_DP);
    }

    private void showAutoClickKeys() {
        RuntimePopup dialog = createEdgeMenuPopup();
        LinearLayout card = autoClickCard("Chọn phím");
        TextView description = new TextView(this);
        description.setText(AppLocalization.text(this, "Chọn một hoặc nhiều phím"));
        addRuntimePopupDescription(card, description);

        Set<Integer> alreadyAdded = new HashSet<>();
        for (AutoClickEngine.Action action : autoClickData.actions)
            if (!action.point) alreadyAdded.add(action.keyCode);
        Set<Integer> chosen = new java.util.LinkedHashSet<>();
        Set<Integer> removed = new HashSet<>();
        TextView cancel = dialogAction(AppLocalization.text(this, "Hủy"));
        TextView addPoint = dialogAction(AppLocalization.text(this, "Thêm điểm"));
        addPoint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        TextView add = primaryDialogAction(AppLocalization.text(this, "Xác nhận"));
        add.setEnabled(false);
        add.setAlpha(0.45f);
        java.util.function.IntSupplier pendingActionCount = () -> {
            int count = autoClickData.actions.size() + chosen.size();
            for (AutoClickEngine.Action action : autoClickData.actions)
                if (!action.point && removed.contains(action.keyCode)) count--;
            return count;
        };
        Runnable updateAddButton = () -> {
            boolean hasChanges = !chosen.isEmpty() || !removed.isEmpty();
            boolean canAdd = hasChanges
                    && pendingActionCount.getAsInt() <= AutoClickStore.MAX_ACTIONS;
            add.setEnabled(canAdd);
            add.setAlpha(canAdd ? 1f : 0.45f);
        };

        LinearLayout keyGrid = new LinearLayout(this);
        keyGrid.setOrientation(LinearLayout.VERTICAL);
        keyGrid.setClipChildren(true);
        keyGrid.setClipToPadding(true);
        int unselectedKeyFill = frostedGlassActive ? MEMORY_GLASS_STATIC_FILL : 0x4D404752;
        ScrollView keyScroll = new EdgeFadeScrollView(this);
        keyScroll.setFillViewport(false);
        keyScroll.setClipChildren(true);
        keyScroll.setClipToPadding(true);
        keyScroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        keyScroll.addView(keyGrid, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout keyViewport = new FrameLayout(this);
        keyViewport.setClipChildren(true);
        keyViewport.setClipToPadding(true);
        keyViewport.addView(keyScroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        int[] renderedColumns = {0};
        Runnable rebuildKeyGrid = () -> {
            int columns = isLandscapeViewport() ? 5 : 4;
            if (renderedColumns[0] == columns) return;
            renderedColumns[0] = columns;
            keyGrid.removeAllViews();
            int rowCount = (AUTO_CLICK_KEYS.length + columns - 1) / columns;
            int keyFaceHeightDp = AppPopupDimensions.STANDARD_ACTION_MIN_HEIGHT_DP;
            int cellGapDp = AppPopupDimensions.SPACE_2_DP;
            int cellInsetDp = cellGapDp / 2;
            for (int rowIndex = 0; rowIndex < rowCount; rowIndex++) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setClipChildren(true);
                row.setClipToPadding(true);
                int firstIndex = rowIndex * columns;
                int itemCount = Math.min(columns, AUTO_CLICK_KEYS.length - firstIndex);
                int leadingEmptyCells = itemCount < columns ? (columns - itemCount) / 2 : 0;
                for (int column = 0; column < columns; column++) {
                    int itemIndex = column - leadingEmptyCells;
                    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                            0, dp(keyFaceHeightDp), 1f);
                    params.setMargins(dp(cellInsetDp), dp(cellInsetDp),
                            dp(cellInsetDp), dp(cellInsetDp));
                    if (itemIndex < 0 || itemIndex >= itemCount) {
                        row.addView(new View(this), params);
                        continue;
                    }
                    int code = AUTO_CLICK_KEYS[firstIndex + itemIndex];
                    boolean wasAdded = alreadyAdded.contains(code);
                    TextView key = new TextView(this);
                    key.setText(autoClickKeyName(code));
                    key.setTextColor(wasAdded ? 0xFF0E1826 : UI_TEXT);
                    key.setTextSize(14);
                    key.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                    key.setGravity(Gravity.CENTER);
                    key.setPadding(0, 0, 0, 0);
                    key.setSelected(wasAdded);
                    key.setFocusable(true);
                    key.setClickable(true);
                    key.setBackground(roundDrawable(
                            wasAdded ? GamepadControlView.KEY_PRESSED_BG
                                    : unselectedKeyFill,
                            dp(12), Color.TRANSPARENT));
                    key.setOnClickListener(view -> {
                        if (alreadyAdded.contains(code)) {
                            if (!removed.add(code)) removed.remove(code);
                        } else if (chosen.contains(code)) {
                            chosen.remove(code);
                        } else {
                            if (pendingActionCount.getAsInt() >= AutoClickStore.MAX_ACTIONS) {
                                showRuntimeToast("Đã đạt tối đa 20 tác vụ.");
                                return;
                            }
                            chosen.add(code);
                        }
                        boolean selected = alreadyAdded.contains(code)
                                ? !removed.contains(code) : chosen.contains(code);
                        view.setSelected(selected);
                        ((TextView) view).setTextColor(selected ? 0xFF0E1826 : UI_TEXT);
                        view.setBackground(roundDrawable(
                                selected ? GamepadControlView.KEY_PRESSED_BG
                                        : unselectedKeyFill,
                                dp(12), Color.TRANSPARENT));
                        updateAddButton.run();
                    });
                    row.addView(key, params);
                }
                keyGrid.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(keyFaceHeightDp + cellGapDp)));
            }
            keyScroll.scrollTo(0, 0);
            keyGrid.requestLayout();
            updateAddButton.run();
        };
        rebuildKeyGrid.run();

        LinearLayout.LayoutParams keyScrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        keyScrollParams.topMargin = dp(4);
        int keyCellInsetDp = AppPopupDimensions.SPACE_2_DP / 2;
        keyScrollParams.leftMargin = dp(AppPopupDimensions.RUNTIME_FOOTER_CLEARANCE_DP)
                - card.getPaddingLeft() - dp(keyCellInsetDp);
        keyScrollParams.rightMargin = dp(AppPopupDimensions.RUNTIME_FOOTER_CLEARANCE_DP)
                - card.getPaddingRight() - dp(keyCellInsetDp);
        card.addView(keyViewport, keyScrollParams);
        Runnable commitSelection = () -> {
            boolean changed = false;
            for (int index = autoClickData.actions.size() - 1; index >= 0; index--) {
                AutoClickEngine.Action action = autoClickData.actions.get(index);
                if (!action.point && removed.contains(action.keyCode)) {
                    autoClickData.actions.remove(index);
                    changed = true;
                }
            }
            Set<Integer> presentNow = new HashSet<>();
            for (AutoClickEngine.Action action : autoClickData.actions)
                if (!action.point) presentNow.add(action.keyCode);
            int slots = AutoClickStore.MAX_ACTIONS - autoClickData.actions.size();
            for (int code : chosen) {
                if (slots <= 0) break;
                if (!presentNow.add(code)) continue;
                autoClickData.actions.add(AutoClickEngine.Action.key(code));
                slots--;
                changed = true;
            }
            if (changed) saveAutoClick();
        };
        addPoint.setOnClickListener(view -> {
            if (!gameSettings.touchEnabled) {
                showRuntimeToast("Game đang tắt Chế độ cảm ứng nên không dùng được điểm chạm.");
                return;
            }
            commitSelection.run();
            dialog.dismiss();
            showAutoClickPointCount();
        });
        cancel.setOnClickListener(view -> {
            dialog.dismiss();
            showAutoClickActions();
        });
        add.setOnClickListener(view -> {
            if (chosen.isEmpty() && removed.isEmpty()) return;
            commitSelection.run();
            dialog.dismiss();
            showAutoClickActions();
        });
        addEdgeSwipePopupFooter(card, addPoint, cancel, add);
        showAutoClickBodyPopup(dialog, card, keyScroll, keyViewport, keyGrid,
                AppPopupDimensions.RUNTIME_DIALOG_SIDE_MARGIN_DP,
                AppPopupDimensions.WIDE_DIALOG_MAX_WIDTH_DP, rebuildKeyGrid);
    }

    private void showAutoClickPointCount() {
        int remaining = Math.max(0,
                AutoClickStore.MAX_ACTIONS - autoClickData.actions.size());
        RuntimePopup dialog = createEdgeMenuPopup();
        LinearLayout card = autoClickCard("Thêm điểm");
        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setClipChildren(true);
        fields.setClipToPadding(true);
        fields.setPadding(0, dp(8), 0, 0);
        EditText countField = addAutoClickTimeField(fields, "Số điểm muốn thêm",
                remaining == 0 ? 0 : 1);
        countField.setText("");
        countField.setHint(AppLocalization.isEnglish(this)
                ? "Less than or equal to " + remaining
                : "Nhỏ hơn hoặc bằng " + remaining);
        AppInputHintStyle.apply(countField);
        if (remaining == 0) {
            countField.setEnabled(false);
            countField.setAlpha(0.55f);
        } else {
            countField.addTextChangedListener(new TextWatcher() {
                private boolean changing;

                @Override public void beforeTextChanged(CharSequence value, int start,
                        int count, int after) { }

                @Override public void onTextChanged(CharSequence value, int start,
                        int before, int count) {
                    if (changing || value.length() == 0) return;
                    long entered;
                    try {
                        entered = Long.parseLong(value.toString());
                    } catch (NumberFormatException error) {
                        return;
                    }
                    if (entered <= remaining) return;
                    changing = true;
                    countField.setText(Integer.toString(remaining));
                    countField.setSelection(countField.length());
                    changing = false;
                }

                @Override public void afterTextChanged(android.text.Editable value) { }
            });
        }
        ScrollView fieldsScroll = new EdgeFadeScrollView(this);
        fieldsScroll.setClipToPadding(false);
        fieldsScroll.addView(fields, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams fieldsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fieldsParams.topMargin = dp(4);
        card.addView(fieldsScroll, fieldsParams);

        TextView cancel = dialogAction(AppLocalization.text(this, "Hủy"));
        TextView add = primaryDialogAction(AppLocalization.text(this, "Xác nhận"));
        add.setEnabled(remaining > 0);
        add.setAlpha(remaining > 0 ? 1f : 0.45f);
        cancel.setOnClickListener(view -> {
            dialog.dismiss();
            showAutoClickActions();
        });
        add.setOnClickListener(view -> {
            int availableNow = Math.max(0,
                    AutoClickStore.MAX_ACTIONS - autoClickData.actions.size());
            if (availableNow <= 0) return;
            long entered = autoClickTime(countField, 1);
            int amount = (int) Math.max(1L, Math.min((long) availableNow, entered));
            addDistributedAutoClickPoints(amount);
            dialog.dismiss();
            showAutoClickActions();
        });
        addEdgeSwipePopupFooter(card, null, cancel, add);
        dialog.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        showAutoClickBodyPopup(dialog, card, fieldsScroll, fields);
        if (remaining > 0) focusAutoClickInput(dialog, countField);
    }

    private void addDistributedAutoClickPoints(int count) {
        int remaining = Math.max(0,
                AutoClickStore.MAX_ACTIONS - autoClickData.actions.size());
        int amount = Math.min(Math.max(0, count), remaining);
        if (amount == 0) return;

        boolean hasCanvas = screen != null && screen.getCanvasBounds(autoClickCanvas);
        float canvasWidth = hasCanvas ? autoClickCanvas.width()
                : Math.max(1, gameSettings.canvasWidth);
        float canvasHeight = hasCanvas ? autoClickCanvas.height()
                : Math.max(1, gameSettings.canvasHeight);
        float aspect = canvasWidth / canvasHeight;
        int existingPoints = 0;
        ArrayList<float[]> occupied = new ArrayList<>();
        for (AutoClickEngine.Action action : autoClickData.actions) {
            if (action.point) {
                existingPoints++;
                occupied.add(new float[]{action.x, action.y});
            }
        }

        int totalPoints = existingPoints + amount;
        int columns = Math.max(1, (int) Math.ceil(Math.sqrt(totalPoints * aspect)));
        int rows = Math.max(1, (int) Math.ceil(totalPoints / (float) columns));
        ArrayList<float[]> candidates = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                candidates.add(new float[]{
                        (column + 0.5f) / columns,
                        (row + 0.5f) / rows
                });
            }
        }

        for (int index = 0; index < amount; index++) {
            float[] target;
            if (occupied.isEmpty()) {
                target = candidates.remove(0);
            } else {
                int bestIndex = 0;
                double bestDistance = -1d;
                for (int candidateIndex = 0; candidateIndex < candidates.size();
                        candidateIndex++) {
                    float[] candidate = candidates.get(candidateIndex);
                    double nearest = Double.MAX_VALUE;
                    for (float[] used : occupied) {
                        double dx = (candidate[0] - used[0]) * canvasWidth;
                        double dy = (candidate[1] - used[1]) * canvasHeight;
                        nearest = Math.min(nearest, dx * dx + dy * dy);
                    }
                    if (nearest > bestDistance) {
                        bestDistance = nearest;
                        bestIndex = candidateIndex;
                    }
                }
                target = candidates.remove(bestIndex);
            }
            occupied.add(target);
            autoClickData.actions.add(
                    AutoClickEngine.Action.point(target[0], target[1]).sanitize());
        }
        saveAutoClick();
        autoClickOverlay.invalidate();
    }

    private EditText addAutoClickTimeField(LinearLayout card, String label, long value) {
        LinearLayout fieldGroup = new LinearLayout(this);
        fieldGroup.setOrientation(LinearLayout.VERTICAL);
        fieldGroup.setPadding(0, dp(4), 0, 0);
        TextView caption = autoClickFieldCaption(label);
        fieldGroup.addView(caption, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        EditText field = createAutoClickTimeInput(value);
        fieldGroup.addView(field, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams groupParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        groupParams.bottomMargin = 0;
        card.addView(fieldGroup, groupParams);
        return field;
    }

    private TextView autoClickFieldCaption(String label) {
        TextView caption = runtimeSettingsText(label, 13, UI_ACCENT);
        caption.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        caption.setLineSpacing(dp(3), 1f);
        caption.setPaddingRelative(dp(2), 0, 0, dp(4));
        return caption;
    }

    private EditText createAutoClickTimeInput(long value) {
        EditText field = new EditText(this);
        field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        field.setFilters(new android.text.InputFilter[]{
                new android.text.InputFilter.LengthFilter(6)});
        field.setText(Long.toString(value));
        field.setSelectAllOnFocus(true);
        field.setSingleLine(true);
        NativeTextFieldStyle.apply(field);
        field.setTextSize(16);
        field.setHeight(dp(AppPopupDimensions.STANDARD_ACTION_MIN_HEIGHT_DP));
        field.setGravity(Gravity.CENTER_VERTICAL);
        field.setPadding(dp(AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP),
                dp(8), dp(AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP), dp(8));
        return field;
    }

    private LinearLayout addAutoClickTimingField(LinearLayout container, String label,
            EditText field, boolean lastField) {
        LinearLayout group = new LinearLayout(this);
        group.setOrientation(LinearLayout.VERTICAL);
        group.setGravity(Gravity.START);
        group.setPadding(0, dp(4), 0, dp(lastField ? 0 : 4));
        TextView caption = autoClickFieldCaption(label);
        group.addView(caption, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        group.addView(field, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams groupParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        groupParams.bottomMargin = lastField ? 0 : dp(4);
        container.addView(group, groupParams);
        return group;
    }

    private static long autoClickTime(EditText field, long fallback) {
        try {
            return Long.parseLong(field.getText().toString());
        } catch (NumberFormatException error) {
            return fallback;
        }
    }

    private void showAutoClickTiming(AutoClickEngine.Action action) {
        RuntimePopup dialog = createEdgeMenuPopup();
        LinearLayout card = autoClickCard("Thời gian");
        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setClipChildren(true);
        fields.setClipToPadding(true);
        fields.setPadding(0, dp(8), 0, 0);
        EditText delay = createAutoClickTimeInput(action.delayMs);
        EditText interval = createAutoClickTimeInput(action.intervalMs);
        EditText hold = createAutoClickTimeInput(action.holdMs);
        delay.setHint(AppLocalization.text(this, "Tối thiểu 0 ms"));
        interval.setHint(AppLocalization.text(this, "Tối thiểu 50 ms"));
        hold.setHint(AppLocalization.text(this, "Tối thiểu 50 ms"));
        AppInputHintStyle.apply(delay);
        AppInputHintStyle.apply(interval);
        AppInputHintStyle.apply(hold);
        addAutoClickTimingField(fields, "Bắt đầu sau khi bật (ms)", delay, false);
        addAutoClickTimingField(fields, "Lặp lại mỗi (ms)", interval, false);
        addAutoClickTimingField(fields, "Thời gian giữ (ms)", hold, true);
        ScrollView fieldsScroll = new EdgeFadeScrollView(this);
        fieldsScroll.setClipChildren(true);
        fieldsScroll.setClipToPadding(true);
        fieldsScroll.setFillViewport(false);
        fieldsScroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        fieldsScroll.addView(fields, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout fieldsViewport = new FrameLayout(this);
        fieldsViewport.setClipChildren(true);
        fieldsViewport.setClipToPadding(true);
        fieldsViewport.addView(fieldsScroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        LinearLayout.LayoutParams fieldsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fieldsParams.topMargin = dp(4);
        card.addView(fieldsViewport, fieldsParams);
        TextView cancel = dialogAction(AppLocalization.text(this, "Hủy"));
        TextView save = primaryDialogAction(AppLocalization.text(this, "Xác nhận"));
        cancel.setOnClickListener(view -> {
            dialog.dismiss();
            showAutoClickActions();
        });
        save.setOnClickListener(view -> {
            action.delayMs = autoClickTime(delay, action.delayMs);
            action.intervalMs = autoClickTime(interval, action.intervalMs);
            action.holdMs = autoClickTime(hold, action.holdMs);
            action.sanitize();
            saveAutoClick();
            dialog.dismiss();
            showAutoClickActions();
        });
        addEdgeSwipePopupFooter(card, null, cancel, save);
        dialog.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        showAutoClickBodyPopup(dialog, card, fieldsScroll, fieldsViewport, fields,
                AppPopupDimensions.RUNTIME_DIALOG_SIDE_MARGIN_DP,
                AppPopupDimensions.WIDE_DIALOG_MAX_WIDTH_DP);
        focusAutoClickInput(dialog, delay);
    }

    private void showRuntimeSettings() {
        RuntimePopup dialog = createEdgeMenuPopup();
        runtimeSettingsDialog = dialog;

        LinearLayout panel = new LinearLayout(this);
        runtimeSettingsPanel = panel;
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setClipChildren(false);
        panel.setClipToPadding(false);
        panel.setPadding(dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.CONTENT_POPUP_TOP_PADDING_DP),
                dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.CONTENT_POPUP_BOTTOM_PADDING_DP));
        panel.setBackground(roundDrawable(EDGE_PANEL_COLOR, dp(24),
                Color.TRANSPARENT));

        TextView title = runtimeSettingsText("Cài đặt nhanh", 18, UI_TEXT);
        styleRuntimePopupTitle(title);
        panel.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout viewport = new FrameLayout(this);
        runtimeSettingsViewport = viewport;
        viewport.setClipChildren(true);
        viewport.setClipToPadding(true);

        ScrollView scroll = new EdgeFadeScrollView(this);
        runtimeSettingsScroll = scroll;
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        int switchGlowGutter = dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP);
        scroll.setPadding(switchGlowGutter, 0, switchGlowGutter, 0);
        // Let the Switch ripple extend beyond its content row. The separate viewport
        // clips that overflow to the scroll area's height, keeping header/footer clear.
        scroll.setClipChildren(false);
        scroll.setClipToPadding(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setClipChildren(false);
        content.setClipToPadding(false);
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        viewport.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams viewportParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        viewportParams.topMargin = dp(AppPopupDimensions.CONTENT_POPUP_BODY_TOP_GAP_DP);
        viewportParams.leftMargin = -switchGlowGutter;
        viewportParams.rightMargin = -switchGlowGutter;
        panel.addView(viewport, viewportParams);

        boolean[] draftSettings = {
                fpsEnabled,
                !statusBarVisible,
                keepGameInBackground,
                vibrationEnabled
        };
        addRuntimeSettingsSwitch(content, "Hiển thị FPS",
                "Hiển thị tốc độ khung hình.",
                draftSettings[0], true, enabled -> draftSettings[0] = enabled);
        addRuntimeSettingsSwitch(content, "Hoạt động dưới nền",
                "Duy trì chạy nền, giảm thiểu khả năng khởi động lại hoặc mất kết nối dữ liệu",
                draftSettings[2], true, enabled -> draftSettings[2] = enabled);
        addRuntimeSettingsSwitch(content, "Hiển thị toàn màn hình",
                "Ẩn thanh trạng thái và thanh điều hướng, cho phép hiển thị toàn màn hình khi chơi",
                draftSettings[1], true, enabled -> draftSettings[1] = enabled);
        addRuntimeSettingsSwitch(content, "Rung",
                "Cho phép game yêu cầu rung.",
                draftSettings[3], true, enabled -> draftSettings[3] = enabled);

        TextView cancel = dialogAction(AppLocalization.text(this, "Hủy"));
        cancel.setTextColor(UI_MUTED);
        TextView confirm = primaryDialogAction(AppLocalization.text(this, "Xác nhận"));
        confirm.setTextColor(UI_ACCENT);
        addEdgeSwipePopupFooter(panel, null, cancel, confirm);
        cancel.setOnClickListener(view -> dialog.dismiss());
        confirm.setOnClickListener(view -> {
            fpsEnabled = draftSettings[0];
            updateFpsOverlayVisibility();

            statusBarVisible = !draftSettings[1];
            applyStatusBarPreference();
            updateEdgeMenuSafeInsets();
            if (root != null) {
                root.requestApplyInsets();
                updateCanvasLayout();
            }
            if (edgeMenu != null) edgeMenu.refreshForCurrentViewport();

            boolean requestBackgroundPermission = draftSettings[2]
                    && !keepGameInBackground && Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                            != PackageManager.PERMISSION_GRANTED;
            keepGameInBackground = draftSettings[2];
            vibrationEnabled = draftSettings[3];
            if (vibrationController != null)
                vibrationController.setEnabled(vibrationEnabled);
            updateAudioOutput();
            AppPreferences.syncRuntimeSettingsToMain(this, fpsEnabled, debugLogsEnabled,
                    statusBarVisible, keepGameInBackground, vibrationEnabled);
            dialog.dismiss();
            BackgroundGameService.applyBackgroundActivitySetting(
                    this, keepGameInBackground);
            if (requestBackgroundPermission) {
                requestPermissions(new String[]{
                        android.Manifest.permission.POST_NOTIFICATIONS
                }, REQUEST_BACKGROUND_SETTINGS_NOTIFICATIONS);
            }
        });
        DialogInterface.OnDismissListener dismissListener = ignored -> {
            if (runtimeSettingsDialog == dialog) {
                runtimeSettingsDialog = null;
                runtimeSettingsPanel = null;
                runtimeSettingsViewport = null;
                runtimeSettingsScroll = null;
            }
        };
        dialog.setContentView(panel);
        dialog.setCancelable(true);
        dialog.setDimAmount(frostedGlassActive
                ? RUNTIME_POPUP_DIM_AMOUNT : 0.58f);
        showRuntimeDialog(dialog);
        registerResponsiveDialog(dialog, this::resizeRuntimeSettingsDialog, dismissListener);
    }

    private void resizeRuntimeSettingsDialog() {
        if (runtimeSettingsDialog == null || !runtimeSettingsDialog.isShowing()) return;
        boolean landscape = isLandscapeViewport();
        int height = ViewGroup.LayoutParams.WRAP_CONTENT;
        boolean constrainHeight = false;

        if (landscape && runtimeSettingsPanel != null) {
            LinearLayout.LayoutParams viewportParams =
                    (LinearLayout.LayoutParams) runtimeSettingsViewport.getLayoutParams();
            viewportParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            viewportParams.weight = 0f;
            runtimeSettingsViewport.setLayoutParams(viewportParams);

            FrameLayout.LayoutParams scrollParams =
                    (FrameLayout.LayoutParams) runtimeSettingsScroll.getLayoutParams();
            scrollParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            runtimeSettingsScroll.setLayoutParams(scrollParams);

            ViewGroup.LayoutParams panelParams = runtimeSettingsPanel.getLayoutParams();
            if (panelParams == null) {
                panelParams = new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
            } else {
                panelParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            }
            runtimeSettingsPanel.setLayoutParams(panelParams);

            int availableWidth = Math.max(dp(1),
                    currentViewportWidthPx() - dp(AppPopupDimensions.RUNTIME_DIALOG_SIDE_MARGIN_DP));
            int measureWidth = Math.min(availableWidth,
                    dp(AppPopupDimensions.WIDE_DIALOG_MAX_WIDTH_DP));
            runtimeSettingsPanel.measure(
                    View.MeasureSpec.makeMeasureSpec(measureWidth, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));

            int maxHeight = availableEdgeSwipePopupHeight();
            constrainHeight = runtimeSettingsPanel.getMeasuredHeight() > maxHeight;
            if (constrainHeight) height = maxHeight;
        }

        if (runtimeSettingsViewport != null) {
            LinearLayout.LayoutParams viewportParams =
                    (LinearLayout.LayoutParams) runtimeSettingsViewport.getLayoutParams();
            viewportParams.height = constrainHeight ? 0 : ViewGroup.LayoutParams.WRAP_CONTENT;
            viewportParams.weight = constrainHeight ? 1f : 0f;
            runtimeSettingsViewport.setLayoutParams(viewportParams);
        }
        if (runtimeSettingsScroll != null) {
            FrameLayout.LayoutParams scrollParams =
                    (FrameLayout.LayoutParams) runtimeSettingsScroll.getLayoutParams();
            scrollParams.height = constrainHeight
                    ? ViewGroup.LayoutParams.MATCH_PARENT
                    : ViewGroup.LayoutParams.WRAP_CONTENT;
            runtimeSettingsScroll.setLayoutParams(scrollParams);
        }
        if (runtimeSettingsPanel != null) {
            ViewGroup.LayoutParams panelParams = runtimeSettingsPanel.getLayoutParams();
            if (panelParams == null) {
                panelParams = new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, height);
            } else {
                panelParams.height = height;
            }
            runtimeSettingsPanel.setLayoutParams(panelParams);
        }
        setDialogWindowSize(runtimeSettingsDialog,
                AppPopupDimensions.RUNTIME_DIALOG_SIDE_MARGIN_DP,
                AppPopupDimensions.WIDE_DIALOG_MAX_WIDTH_DP,
                height);
    }

    private String runtimeLanguageChoiceLabel() {
        int choice = AppPreferences.languageChoice(this);
        if (choice == 1) return AppLocalization.text(this, "Tiếng Việt");
        if (choice == 2) return "English";
        boolean vietnamese = "Tiếng Việt".equals(AppPreferences.automaticLanguage(this));
        return AppLocalization.text(this, vietnamese ? "Theo thiết bị" : "System");
    }

    private LinearLayout runtimeSettingsCard(LinearLayout parent, String section,
            boolean levelTwoGlass) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClipChildren(false);
        card.setClipToPadding(false);
        RuntimeGlassSurface glassCard = null;
        FrameLayout neumorphicCard = null;
        if (frostedGlassActive && levelTwoGlass) {
            glassCard = createEdgeMenuGlassSurface(18, GlassEffectLevels.LEVEL_2);
            glassCard.setContent(card);
        } else if (frostedGlassActive) {
            card.setBackground(roundDrawable(0x99192434, dp(18), 0x334B5E7A));
            card.setClipToOutline(true);
        } else {
            neumorphicCard = createNeumorphicControlSurface(
                    card, 18, COLOR_NEUMORPHIC_FACE, 4);
        }
        card.setPadding(dp(14), dp(8), dp(14), dp(10));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.setMargins(dp(2), dp(4), dp(2), dp(10));
        parent.addView(glassCard != null ? glassCard
                : neumorphicCard != null ? neumorphicCard : card, cardParams);

        TextView heading = runtimeSettingsText(section, 14, UI_ACCENT);
        heading.setTypeface(Typeface.MONOSPACE);
        heading.setPadding(dp(2), dp(6), dp(2), dp(4));
        card.addView(heading, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return card;
    }

    private void addRuntimeSettingsSwitch(LinearLayout parent, String label,
            String description, boolean checked, boolean enabled,
            RuntimeBooleanSetting setting) {
        boolean rowEnabled = enabled && setting != null;
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        row.setPadding(dp(2), dp(5), dp(2), dp(5));
        parent.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        textColumn.addView(runtimeSettingsText(
                label, 15, rowEnabled ? UI_TEXT : UI_DESCRIPTION));
        TextView detail = runtimeSettingsText(description, 12, UI_DESCRIPTION);
        detail.setPadding(0, dp(3), dp(6), 0);
        textColumn.addView(detail);
        row.addView(textColumn, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch toggle = new Switch(this);
        toggle.setContentDescription(AppLocalization.text(this, label));
        toggle.setChecked(checked);
        toggle.setEnabled(rowEnabled);
        Drawable switchBackground = toggle.getBackground();
        if (switchBackground != null) {
            // Switch.draw() limits its background ripple hotspot to the thumb bounds.
            // Expand the drawable on the trailing edge so the touch glow is not cut
            // off at the Switch view's right edge inside the popup.
            toggle.setBackground(new InsetDrawable(
                    switchBackground.mutate(), 0, 0, -dp(20), 0));
        }
        toggle.setPadding(0, 0, 0, 0);
        toggle.setThumbTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{UI_ACCENT, UI_CONTROL_MUTED}));
        toggle.setTrackTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{0xFF5368D8, 0xFF46505D}));
        row.addView(toggle, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)));
        row.setContentDescription(AppLocalization.text(this, label) + ". "
                + AppLocalization.text(this, description));
        if (rowEnabled) {
            toggle.setOnCheckedChangeListener((button, value) -> setting.set(value));
            row.setClickable(true);
            row.setFocusable(true);
            row.setBackground(roundDrawable(Color.TRANSPARENT, dp(12), Color.TRANSPARENT));
            row.setOnFocusChangeListener((view, focused) -> view.setBackground(roundDrawable(
                    focused && frostedGlassActive ? 0x22FFFFFF : Color.TRANSPARENT, dp(12),
                    focused && frostedGlassActive ? UI_FOCUS_ACCENT : Color.TRANSPARENT)));
            row.setOnClickListener(view -> toggle.toggle());
        }
    }

    private void addRuntimeSettingsRow(LinearLayout parent, String label,
            String description, String value, View.OnClickListener listener) {
        boolean rowEnabled = listener != null;
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(2), dp(10), dp(2), dp(10));
        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        textColumn.addView(runtimeSettingsText(
                label, 15, rowEnabled ? UI_TEXT : UI_DESCRIPTION));
        if (description != null && !description.isEmpty()) {
            TextView detail = runtimeSettingsText(description, 12, UI_DESCRIPTION);
            detail.setPadding(0, dp(3), dp(4), 0);
            textColumn.addView(detail);
        }
        row.addView(textColumn, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (value != null && !value.isEmpty()) {
            TextView valueView = runtimeSettingsText(
                    value, 13, rowEnabled ? UI_ACCENT : UI_DESCRIPTION);
            valueView.setGravity(Gravity.CENTER);
            valueView.setMaxWidth(dp(140));
            valueView.setMaxLines(2);
            valueView.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(valueView, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        if (listener != null) {
            row.setClickable(true);
            row.setFocusable(true);
            row.setBackground(roundDrawable(Color.TRANSPARENT, dp(10), 0));
            row.setOnFocusChangeListener((view, focused) -> view.setBackground(roundDrawable(
                    focused && frostedGlassActive ? 0x22FFFFFF : Color.TRANSPARENT, dp(12),
                    focused && frostedGlassActive ? UI_FOCUS_ACCENT : Color.TRANSPARENT)));
            row.setOnClickListener(listener);
        }
        parent.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void addRuntimeUpdateRow(LinearLayout parent) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(2), dp(10), dp(2), dp(10));
        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        textColumn.addView(runtimeSettingsText("Cập nhật", 15, UI_TEXT));
        runtimeUpdateDescription = runtimeSettingsText(
                "Chưa kiểm tra phiên bản mới", 12, UI_DESCRIPTION);
        runtimeUpdateDescription.setPadding(0, dp(3), dp(4), 0);
        textColumn.addView(runtimeUpdateDescription);
        row.addView(textColumn, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        runtimeUpdateAction = runtimeSettingsText(
                runtimeAvailableUpdate == null ? "Kiểm tra" : "Tải về", 13, UI_ACCENT);
        runtimeUpdateAction.setGravity(Gravity.CENTER);
        row.addView(runtimeUpdateAction, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setClickable(true);
        row.setFocusable(true);
        row.setBackground(roundDrawable(Color.TRANSPARENT, dp(10), 0));
        row.setOnFocusChangeListener((view, focused) -> view.setBackground(roundDrawable(
                focused && frostedGlassActive ? 0x22FFFFFF : Color.TRANSPARENT, dp(12),
                focused && frostedGlassActive ? UI_FOCUS_ACCENT : Color.TRANSPARENT)));
        row.setOnClickListener(view -> showRuntimeUpdateCheck());
        parent.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        refreshRuntimeUpdateRow();
    }

    private void refreshRuntimeUpdateRow() {
        if (runtimeUpdateDescription == null || runtimeUpdateAction == null) return;
        String state = checkingForUpdate ? "Đang kiểm tra cập nhật…"
                : runtimeAvailableUpdate == null ? "Chưa kiểm tra phiên bản mới"
                : "Đã có bản cập nhật mới";
        runtimeUpdateDescription.setText(AppLocalization.text(this, state));
        runtimeUpdateAction.setText(AppLocalization.text(this,
                runtimeAvailableUpdate == null ? "Kiểm tra" : "Tải về"));
    }

    private TextView runtimeSettingsText(String value, int size, int color) {
        TextView text = new TextView(this);
        text.setText(AppLocalization.text(this, value));
        text.setTextColor(color);
        text.setTextSize(size);
        text.setLineSpacing(dp(2), 1f);
        return text;
    }

    private void styleRuntimePopupTitle(TextView title) {
        title.setTextSize(AppPopupDimensions.POPUP_TITLE_TEXT_SIZE_SP);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    }

    private void addRuntimePopupDescription(LinearLayout panel, TextView description) {
        description.setTextColor(UI_MUTED);
        description.setTextSize(AppPopupDimensions.POPUP_DESCRIPTION_TEXT_SIZE_SP);
        description.setLineSpacing(
                dp(AppPopupDimensions.POPUP_DESCRIPTION_LINE_SPACING_DP), 1f);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(AppPopupDimensions.POPUP_TITLE_DESCRIPTION_GAP_DP);
        panel.addView(description, params);
    }

    private interface RuntimeBooleanSetting {
        void set(boolean enabled);
    }

    private void showRuntimeUpdateCheck() {
        if (runtimeAvailableUpdate != null) {
            AppUpdateUi.download(this, runtimeAvailableUpdate);
            return;
        }
        if (checkingForUpdate) return;
        checkingForUpdate = true;
        refreshRuntimeUpdateRow();
        AppUpdateUi.check(this, (release, error) -> {
            checkingForUpdate = false;
            runtimeAvailableUpdate = release;
            if (error != null && runtimeUpdateDescription != null) {
                runtimeUpdateDescription.setText(AppLocalization.text(this,
                        "Không kiểm tra được cập nhật"));
            } else if (release == null && runtimeUpdateDescription != null) {
                runtimeUpdateDescription.setText(AppLocalization.text(this,
                        "Hiện chưa có bản cập nhật"));
            } else if (runtimeUpdateDescription != null) {
                runtimeUpdateDescription.setText(AppLocalization.text(this,
                        "Đã có bản cập nhật mới"));
            }
            refreshRuntimeUpdateAction();
        });
    }

    private void refreshRuntimeUpdateAction() {
        if (runtimeUpdateAction != null) runtimeUpdateAction.setText(AppLocalization.text(this,
                runtimeAvailableUpdate == null ? "Kiểm tra" : "Tải về"));
    }

    private void showRuntimeIntroduction() {
        boolean english = AppLocalization.isEnglish(this);
        try {
            showRuntimeSettingsInfo(english ? "About" : "Giới thiệu",
                    AboutPopupContent.create(this, UI_TEXT, UI_ACCENT), true);
        } catch (IOException error) {
            showRuntimeToast(AppLocalization.text(this, "Không thể thực hiện"));
        }
    }

    private void showRuntimeSettingsInfo(String title, View content, boolean scrollable) {
        RuntimePopup dialog = createEdgeMenuPopup();
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.SPACE_4_DP),
                dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.PANEL_BOTTOM_PADDING_DP));
        panel.setBackground(roundDrawable(EDGE_PANEL_COLOR, dp(24),
                Color.TRANSPARENT));
        TextView heading = runtimeSettingsText(title, 18, UI_TEXT);
        styleRuntimePopupTitle(heading);
        panel.addView(heading, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final ScrollView scroll = scrollable ? new EdgeFadeScrollView(this) : null;
        if (scrollable) {
            scroll.setVerticalScrollBarEnabled(false);
            scroll.addView(content, new ScrollView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            scrollParams.topMargin = dp(12);
            panel.addView(scroll, scrollParams);
        } else {
            content.setPadding(0, dp(12), 0, 0);
            panel.addView(content, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        TextView close = primaryDialogAction(AppLocalization.text(this, "Đóng"));
        addEdgeSwipePopupFooter(panel, null, null, close);
        dialog.setContentView(panel);
        dialog.setCancelable(true);
        showRuntimeDialog(dialog);
        registerResponsiveDialog(dialog, () -> {
            setDialogWindowSize(dialog, AppPopupDimensions.RUNTIME_DIALOG_SIDE_MARGIN_DP,
                    AppPopupDimensions.WIDE_DIALOG_MAX_WIDTH_DP,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }, null);
        close.setOnClickListener(view -> dialog.dismiss());
    }

    private void captureCanvasScreenshot() {
        if (nativeVisible || !initialDisplayReady || screenView == null
                || screenView.getWidth() <= 0 || screenView.getHeight() <= 0) {
            showRuntimeToast("Chưa có canvas game để chụp.");
            return;
        }
        RectF canvasBounds = new RectF();
        if (screen == null || !screen.getCanvasBounds(canvasBounds)) {
            showRuntimeToast("Chưa có canvas game để chụp.");
            return;
        }
        int width = screenView.getWidth();
        int height = screenView.getHeight();
        Bitmap bitmap;
        try {
            bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        } catch (OutOfMemoryError error) {
            showRuntimeToast("Không thể chụp ảnh màn hình.");
            return;
        }
        if (screenView instanceof SurfaceView) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                bitmap.recycle();
                showRuntimeToast("Chụp ảnh kèm bộ lọc cần Android 8.0 trở lên.");
                return;
            }
            // PixelCopy reads the final GLSurfaceView output, including its selected one-pass filter.
            PixelCopy.request((SurfaceView) screenView, bitmap, result -> {
                if (result != PixelCopy.SUCCESS) {
                    bitmap.recycle();
                    showRuntimeToast("Không thể chụp ảnh màn hình.");
                    return;
                }
                if (canvasDecoration != null) canvasDecoration.draw(new Canvas(bitmap));
                saveCanvasCrop(bitmap, canvasBounds);
            }, new Handler(Looper.getMainLooper()));
            return;
        }
        screenView.draw(new Canvas(bitmap));
        if (canvasDecoration != null) canvasDecoration.draw(new Canvas(bitmap));
        saveCanvasCrop(bitmap, canvasBounds);
    }

    private void saveCanvasCrop(Bitmap viewportBitmap, RectF canvasBounds) {
        int left = Math.max(0, (int) Math.floor(canvasBounds.left));
        int top = Math.max(0, (int) Math.floor(canvasBounds.top));
        int right = Math.min(viewportBitmap.getWidth(), (int) Math.ceil(canvasBounds.right));
        int bottom = Math.min(viewportBitmap.getHeight(), (int) Math.ceil(canvasBounds.bottom));
        if (right <= left || bottom <= top) {
            viewportBitmap.recycle();
            showRuntimeToast("Không thể chụp ảnh màn hình.");
            return;
        }
        Bitmap cropped;
        try {
            cropped = Bitmap.createBitmap(viewportBitmap, left, top,
                    right - left, bottom - top);
        } catch (RuntimeException | OutOfMemoryError error) {
            viewportBitmap.recycle();
            android.util.Log.w("FreeJ2ME", "Could not crop canvas screenshot", error);
            showRuntimeToast("Không thể chụp ảnh màn hình.");
            return;
        }
        if (cropped != viewportBitmap) viewportBitmap.recycle();
        saveCanvasScreenshot(cropped);
    }

    private void saveCanvasScreenshot(Bitmap bitmap) {
        new Thread(() -> {
            Uri insertedUri = null;
            try {
                String name = "J2MEX_" + System.currentTimeMillis() + ".png";
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                    values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                    values.put(MediaStore.Images.Media.RELATIVE_PATH,
                            Environment.DIRECTORY_PICTURES + "/J2MEX");
                    values.put(MediaStore.Images.Media.IS_PENDING, 1);
                    insertedUri = getContentResolver().insert(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                    if (insertedUri == null) throw new IOException("Could not create image entry");
                    try (OutputStream output = getContentResolver().openOutputStream(insertedUri)) {
                        if (output == null || !bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
                            throw new IOException("Could not encode screenshot");
                    }
                    ContentValues ready = new ContentValues();
                    ready.put(MediaStore.Images.Media.IS_PENDING, 0);
                    getContentResolver().update(insertedUri, ready, null, null);
                } else {
                    boolean sharedStorage = Build.VERSION.SDK_INT < Build.VERSION_CODES.M
                            || checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE")
                                    == PackageManager.PERMISSION_GRANTED;
                    File base = sharedStorage
                            ? Environment.getExternalStoragePublicDirectory(
                                    Environment.DIRECTORY_PICTURES)
                            : getExternalFilesDir(Environment.DIRECTORY_PICTURES);
                    if (base == null) throw new IOException("No writable image directory");
                    File directory = new File(base, "J2MEX");
                    if (!directory.isDirectory() && !directory.mkdirs())
                        throw new IOException("Could not create image directory");
                    File image = new File(directory, name);
                    try (FileOutputStream output = new FileOutputStream(image)) {
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
                            throw new IOException("Could not encode screenshot");
                    }
                    MediaScannerConnection.scanFile(this, new String[]{image.getAbsolutePath()},
                            new String[]{"image/png"}, null);
                }
                showRuntimeToast("Đã lưu ảnh vào thư mục Pictures/J2MEX.");
            } catch (Exception error) {
                if (insertedUri != null) {
                    try { getContentResolver().delete(insertedUri, null, null); }
                    catch (RuntimeException ignored) { }
                }
                android.util.Log.w("FreeJ2ME", "Could not save canvas screenshot", error);
                showRuntimeToast("Không thể lưu ảnh chụp.");
            } finally {
                bitmap.recycle();
            }
        }, "J2MEX-Screenshot").start();
    }

    private void showRuntimeToast(String message) {
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed())
                Toast.makeText(this, AppLocalization.text(this, message),
                        Toast.LENGTH_SHORT).show();
        });
    }

    private final class EdgeSwipeMenu extends FrameLayout {
        private final View handle;
        private final View popupDimScrim;
        private final View panelHalo;
        private final int panelHaloInset;
        private final RuntimeGlassSurface panel;
        private final LinearLayout panelContent;
        private final HorizontalScrollView actionPager;
        private final LinearLayout pageStrip;
        private final LinearLayout actionRows;
        private final LinearLayout logRows;
        private final View[] pageDots = new View[2];
        private final View logAction;
        private LinearLayout currentActionRow;
        private int actionCount;
        private int currentPage;
        private volatile boolean open;
        private float downX;
        private int contentTopInset;
        private int contentLeftInset;
        private int contentRightInset;
        private int contentBottomInset;

        EdgeSwipeMenu(Context context) {
            super(context);
            setClipChildren(false);
            setClipToPadding(false);

            popupDimScrim = new View(context);
            popupDimScrim.setBackgroundColor(Color.BLACK);
            popupDimScrim.setAlpha(0f);
            popupDimScrim.setVisibility(View.GONE);
            popupDimScrim.setClickable(true);
            popupDimScrim.setOnClickListener(view -> closeMenu());
            addView(popupDimScrim, new FrameLayout.LayoutParams(-1, -1));

            panel = createEdgeMenuGlassSurface(24, GlassEffectLevels.POPUP,
                    Color.TRANSPARENT);
            panel.setOccludesGamepad(false);
            // This BlurView shares the Activity window and follows normal draw
            // traversal; source-frame invalidation here would duplicate snapshots.
            panel.setFrameSourceInvalidationEnabled(false);
            if (!frostedGlassActive)
                panel.setBackground(roundDrawable(EDGE_PANEL_COLOR, dp(24), Color.TRANSPARENT));
            panelContent = new LinearLayout(context);
            panelContent.setOrientation(LinearLayout.VERTICAL);
            panelContent.setPadding(dp(10), dp(12), dp(10), dp(8));
            panel.setContent(panelContent);
            panel.setElevation(frostedGlassActive ? dp(6) : 0f);
            panel.setVisibility(View.GONE);
            FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(
                    dp(360), dp(180),
                    Gravity.TOP | Gravity.LEFT);
            if (!frostedGlassActive) {
                panelHaloInset = AppPopupDimLayer.haloInsetPx(context);
                panelHalo = AppPopupDimLayer.createHaloView(context, 24);
                panelHalo.setVisibility(View.GONE);
                FrameLayout.LayoutParams haloParams = new FrameLayout.LayoutParams(
                        dp(360) + panelHaloInset * 2, dp(180) + panelHaloInset * 2,
                        Gravity.TOP | Gravity.LEFT);
                haloParams.setMargins(-panelHaloInset, -panelHaloInset, 0, 0);
                addView(panelHalo, haloParams);
            } else {
                panelHaloInset = 0;
                panelHalo = null;
            }
            addView(panel, panelParams);

            actionPager = new HorizontalScrollView(context);
            actionPager.setHorizontalScrollBarEnabled(false);
            actionPager.setFillViewport(true);
            actionPager.setOverScrollMode(View.OVER_SCROLL_NEVER);
            pageStrip = new LinearLayout(context);
            pageStrip.setOrientation(LinearLayout.HORIZONTAL);
            actionPager.addView(pageStrip, new HorizontalScrollView.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
            actionRows = new LinearLayout(context);
            actionRows.setOrientation(LinearLayout.VERTICAL);
            logRows = new LinearLayout(context);
            logRows.setOrientation(LinearLayout.VERTICAL);
            pageStrip.addView(actionRows, new LinearLayout.LayoutParams(
                    dp(340), ViewGroup.LayoutParams.MATCH_PARENT));
            pageStrip.addView(logRows, new LinearLayout.LayoutParams(
                    dp(340), ViewGroup.LayoutParams.MATCH_PARENT));
            panelContent.addView(actionPager, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(152)));

            LinearLayout pageIndicator = new LinearLayout(context);
            pageIndicator.setGravity(Gravity.CENTER);
            pageIndicator.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams indicatorParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(8));
            panelContent.addView(pageIndicator, indicatorParams);
            pageIndicator.setTranslationY(-dp(4));
            for (int index = 0; index < pageDots.length; index++) {
                final int page = index;
                View dot = new View(context);
                dot.setClickable(true);
                dot.setFocusable(true);
                LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(
                        dp(5), dp(5));
                dotParams.setMargins(dp(3), 0, dp(3), 0);
                pageIndicator.addView(dot, dotParams);
                dot.setOnClickListener(view -> scrollToPage(page));
                dot.setOnFocusChangeListener((view, focused) ->
                        updatePageIndicator(currentPage));
                pageDots[index] = dot;
            }
            updatePageIndicator(0);
            actionPager.getViewTreeObserver().addOnScrollChangedListener(() -> {
                int pageWidth = actionRows.getWidth();
                if (pageWidth > 0)
                    updatePageIndicator(actionPager.getScrollX() >= pageWidth / 2 ? 1 : 0);
            });
            actionPager.setOnTouchListener((view, event) -> {
                if (event.getActionMasked() == MotionEvent.ACTION_UP)
                    postDelayed(this::snapToPage, 100);
                return false;
            });

            addAction(EdgeActionIcon.SETTINGS, "Cài đặt nhanh",
                    RuntimeActivity.this::showRuntimeSettings);
            addAction(EdgeActionIcon.AUTO_CLICK, "Auto click",
                    RuntimeActivity.this::showAutoClick);
            addAction(EdgeActionIcon.SCREENSHOT, "Chụp màn hình",
                    RuntimeActivity.this::captureCanvasScreenshot);
            addAction(EdgeActionIcon.KEYBOARD, "Bàn phím",
                    RuntimeActivity.this::showGameKeyboard);
            addAction(EdgeActionIcon.MULTITASK, "Tác vụ",
                    RuntimeActivity.this::openSessionManager);
            addAction(EdgeActionIcon.SPEED, "Tốc độ giả lập",
                    RuntimeActivity.this::showEmulationSpeedDialog);
            addAction(EdgeActionIcon.MEMORY, "Trình sửa bộ nhớ",
                    RuntimeActivity.this::showMemoryEditor);
            addAction(EdgeActionIcon.EXIT, "Thoát game",
                    RuntimeActivity.this::confirmStopGame);
            LinearLayout logRow = new LinearLayout(RuntimeActivity.this);
            logRow.setOrientation(LinearLayout.HORIZONTAL);
            logRows.addView(logRow, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(76)));
            logAction = createActionButton(EdgeActionIcon.LOG, "Lưu log",
                    () -> HostFiles.requestLog(RuntimeActivity.this));
            logRow.addView(createActionButton(EdgeActionIcon.GAMEPAD, "Gamepad",
                    RuntimeActivity.this::toggleGamepadForSession),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            logRow.addView(logAction, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            logRow.addView(new View(RuntimeActivity.this), new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 2f));
            setLogActionEnabled(debugLogsEnabled);

            handle = new View(context) {
                private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
                @Override protected void onDraw(Canvas canvas) {
                    super.onDraw(canvas);
                    float x = dp(1) + handleTouchLeftExpansion();
                    float width = dp(4);
                    float top = dp(10);
                    float bottom = getHeight() - dp(10);
                    paint.setColor(0x70FFFFFF);
                    canvas.drawRoundRect(x, top, x + width, bottom,
                            width / 2f, width / 2f, paint);
                }
            };
            handle.setContentDescription(AppLocalization.text(RuntimeActivity.this,
                    "Vuốt sang phải để mở menu nhanh"));
            handle.setClickable(true);
            FrameLayout.LayoutParams handleParams = new FrameLayout.LayoutParams(
                    dp(24), dp(88), Gravity.TOP | Gravity.LEFT);
            addView(handle, handleParams);
            handle.setOnTouchListener((view, event) -> {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getRawX();
                        return true;
                    case MotionEvent.ACTION_UP:
                        float delta = event.getRawX() - downX;
                        if (!open && delta >= dp(32)) openMenu();
                        else if (open && delta <= -dp(24)) closeMenu();
                        else if (open) closeMenu();
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        return true;
                    default:
                        return true;
                }
            });
            setOnTouchListener((view, event) -> {
                if (!open) return false;
                if (event.getActionMasked() == MotionEvent.ACTION_UP) closeMenu();
                return true;
            });
        }

        private LinearLayout addAction(int icon, String description, Runnable action) {
            if (actionCount % 4 == 0) {
                currentActionRow = new LinearLayout(RuntimeActivity.this);
                currentActionRow.setOrientation(LinearLayout.HORIZONTAL);
                actionRows.addView(currentActionRow, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(76)));
            }
            LinearLayout button = createActionButton(icon, description, action);
            currentActionRow.addView(button, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            actionCount++;
            return button;
        }

        private LinearLayout createActionButton(int icon, String description, Runnable action) {
            LinearLayout button = new LinearLayout(RuntimeActivity.this);
            button.setOrientation(LinearLayout.VERTICAL);
            button.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            button.setPadding(dp(2), dp(4), dp(2), dp(1));
            button.setContentDescription(AppLocalization.text(
                    RuntimeActivity.this, description));
            button.setFocusable(true);
            button.setClickable(true);
            if (frostedGlassActive) {
                button.setBackground(roundDrawable(Color.TRANSPARENT, dp(14), Color.TRANSPARENT));
                button.setOnFocusChangeListener((view, focused) -> view.setBackground(roundDrawable(
                        focused ? 0x22FFFFFF : Color.TRANSPARENT, dp(14),
                        focused ? UI_FOCUS_ACCENT : Color.TRANSPARENT)));
            }
            EdgeActionIcon image = new EdgeActionIcon(RuntimeActivity.this, icon);
            button.addView(image, new LinearLayout.LayoutParams(dp(26), dp(26)));
            TextView label = new TextView(RuntimeActivity.this);
            label.setText(AppLocalization.text(RuntimeActivity.this, description));
            label.setTextColor(UI_TEXT);
            label.setTextSize(10.5f);
            label.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            label.setMaxLines(2);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(32));
            labelParams.topMargin = dp(3);
            button.addView(label, labelParams);
            button.setOnClickListener(view -> {
                closeMenuImmediately();
                action.run();
            });
            button.setOnTouchListener((view, event) -> {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN)
                    view.setAlpha(0.65f);
                else if (event.getActionMasked() == MotionEvent.ACTION_UP
                        || event.getActionMasked() == MotionEvent.ACTION_CANCEL)
                    view.setAlpha(1f);
                return false;
            });
            return button;
        }

        private void updatePageIndicator(int selectedPage) {
            currentPage = Math.max(0, Math.min(1, selectedPage));
            for (int index = 0; index < pageDots.length; index++) {
                View dot = pageDots[index];
                if (dot != null)
                    dot.setBackground(roundDrawable(index == currentPage
                            ? UI_ACCENT : UI_MUTED, dp(6),
                            frostedGlassActive && dot.hasFocus()
                                    ? UI_FOCUS_ACCENT : Color.TRANSPARENT));
            }
        }

        private void scrollToPage(int page) {
            int width = actionRows.getWidth();
            if (width <= 0) return;
            int selectedPage = Math.max(0, Math.min(1, page));
            currentPage = selectedPage;
            actionPager.smoothScrollTo(selectedPage * width, 0);
            updatePageIndicator(selectedPage);
        }

        private void snapToPage() {
            int width = actionRows.getWidth();
            if (width <= 0) return;
            scrollToPage(actionPager.getScrollX() >= width / 2 ? 1 : 0);
        }

        private void setLogActionEnabled(boolean enabled) {
            logAction.setEnabled(enabled);
            logAction.setAlpha(enabled ? 1f : 0.34f);
            logAction.setContentDescription(AppLocalization.text(RuntimeActivity.this,
                    enabled ? "Lưu log" : "Lưu log (bật Ghi log để gỡ lỗi trong mục Khác)"));
        }

        private void openMenu() {
            if (open) return;
            updatePanelWidth(getWidth() > 0 ? getWidth() : currentViewportWidthPx());
            open = true;
            if (frostedGlassActive) {
                // The game may have finished its first frame while no glass surface
                // was open, so seed the blur target before showing EdgeSwipe.
                primeRuntimeGlassFrameSource();
                if (gameplayBlurTarget != null) gameplayBlurTarget.invalidate();
            }
            updateRuntimePopupSystemBarDim(this, RUNTIME_POPUP_DIM_AMOUNT);
            popupDimScrim.animate().cancel();
            popupDimScrim.setVisibility(View.VISIBLE);
            popupDimScrim.setAlpha(0f);
            popupDimScrim.animate()
                    .alpha(RUNTIME_POPUP_DIM_AMOUNT)
                    .setDuration(220)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .start();
            panel.setBlurAutoUpdate(frostedGlassActive);
            panel.animate().cancel();
            panel.setVisibility(View.VISIBLE);
            refreshRuntimeGlassVisibility();
            float hiddenX = -Math.max(panel.getWidth(), dp(360)) - dp(20);
            panel.setAlpha(0f);
            panel.setTranslationX(hiddenX);
            if (panelHalo != null) {
                syncPanelHaloBounds();
                panelHalo.animate().cancel();
                panelHalo.setVisibility(View.VISIBLE);
                panelHalo.setAlpha(0f);
                panelHalo.setTranslationX(hiddenX);
            }
            actionPager.scrollTo(0, 0);
            updatePageIndicator(0);
            setClickable(true);
            bringToFront();
            handle.bringToFront();
            panel.post(() -> {
                if (!open) return;
                panel.animate().cancel();
                panel.animate()
                        .translationX(0f)
                        .alpha(1f)
                        .setDuration(220)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                        .start();
                if (panelHalo != null) {
                    panelHalo.animate().cancel();
                    panelHalo.animate()
                            .translationX(0f)
                            .alpha(1f)
                            .setDuration(220)
                            .setInterpolator(new android.view.animation.DecelerateInterpolator())
                            .start();
                }
            });
        }

        void toggleMenu() {
            if (open) closeMenu();
            else openMenu();
        }

        void closeMenu() {
            if (!open && panel.getVisibility() == View.GONE) return;
            open = false;
            updateRuntimePopupSystemBarDim(this, 0f);
            setClickable(false);
            panel.setBlurAutoUpdate(false);
            popupDimScrim.animate().cancel();
            popupDimScrim.animate()
                    .alpha(0f)
                    .setDuration(180)
                    .setInterpolator(new android.view.animation.AccelerateInterpolator())
                    .withEndAction(() -> {
                        if (!open) {
                            popupDimScrim.setVisibility(View.GONE);
                        }
                    })
                    .start();
            panel.animate().cancel();
            if (panelHalo != null) panelHalo.animate().cancel();
            if (panel.getVisibility() == View.GONE) {
                popupDimScrim.setVisibility(View.GONE);
                if (panelHalo != null) panelHalo.setVisibility(View.GONE);
                return;
            }
            float closedX = -Math.max(panel.getWidth(), dp(360)) - dp(20);
            panel.animate()
                    .translationX(closedX)
                    .alpha(0f)
                    .setDuration(180)
                    .setInterpolator(new android.view.animation.AccelerateInterpolator())
                    .withEndAction(() -> {
                         if (!open) {
                             panel.setVisibility(View.GONE);
                             refreshRuntimeGlassVisibility();
                         }
                    })
                    .start();
            if (panelHalo != null) {
                panelHalo.animate()
                        .translationX(closedX)
                        .alpha(0f)
                        .setDuration(180)
                        .setInterpolator(new android.view.animation.AccelerateInterpolator())
                        .withEndAction(() -> {
                            if (!open) panelHalo.setVisibility(View.GONE);
                        })
                        .start();
            }
        }

        private void closeMenuImmediately() {
            if (!open && panel.getVisibility() == View.GONE) return;
            open = false;
            updateRuntimePopupSystemBarDim(this, 0f);
            setClickable(false);
            panel.setBlurAutoUpdate(false);

            popupDimScrim.animate().cancel();
            popupDimScrim.setAlpha(0f);
            popupDimScrim.setVisibility(View.GONE);

            float closedX = -Math.max(panel.getWidth(), dp(360)) - dp(20);
            panel.animate().cancel();
            panel.setTranslationX(closedX);
            panel.setAlpha(0f);
            panel.setVisibility(View.GONE);

            if (panelHalo != null) {
                panelHalo.animate().cancel();
                panelHalo.setTranslationX(closedX);
                panelHalo.setAlpha(0f);
                panelHalo.setVisibility(View.GONE);
            }
            refreshRuntimeGlassVisibility();
        }

        void transferDimToRuntimePopup() {
            if (popupDimScrim.getVisibility() == View.VISIBLE) {
                popupDimScrim.animate().cancel();
                popupDimScrim.setAlpha(0f);
                popupDimScrim.setVisibility(View.GONE);
            }
        }

        void setContentSafeInsets(int left, int top, int right, int bottom) {
            int nextLeft = Math.max(0, left);
            int nextTop = Math.max(0, top);
            int nextRight = Math.max(0, right);
            int nextBottom = Math.max(0, bottom);
            if (contentLeftInset == nextLeft && contentTopInset == nextTop
                    && contentRightInset == nextRight
                    && contentBottomInset == nextBottom) return;
            contentLeftInset = nextLeft;
            contentTopInset = nextTop;
            contentRightInset = nextRight;
            contentBottomInset = nextBottom;
            updatePanelWidth(getWidth());
            updatePosition(getHeight());
        }

        private void updatePanelWidth(int viewportWidth) {
            if (viewportWidth <= 0) return;
            int safeWidth = Math.max(dp(1),
                    viewportWidth - contentLeftInset - contentRightInset);
            int widthLimit = Math.max(dp(1), safeWidth - dp(24));
            int preferredWidth = Math.min(dp(360), Math.round(safeWidth * 0.90f));
            int nextWidth = Math.min(preferredWidth, widthLimit);
            FrameLayout.LayoutParams panelParams =
                    (FrameLayout.LayoutParams) panel.getLayoutParams();
            if (panelParams.width != nextWidth) {
                panelParams.width = nextWidth;
                panel.setLayoutParams(panelParams);
            }
            syncPanelHaloBounds();
            int pageWidth = Math.max(dp(1),
                    nextWidth - panelContent.getPaddingLeft() - panelContent.getPaddingRight());
            for (LinearLayout page : new LinearLayout[]{actionRows, logRows}) {
                LinearLayout.LayoutParams pageParams =
                        (LinearLayout.LayoutParams) page.getLayoutParams();
                if (pageParams.width != pageWidth) {
                    pageParams.width = pageWidth;
                    page.setLayoutParams(pageParams);
                }
            }
            ViewGroup.LayoutParams stripParams = pageStrip.getLayoutParams();
            int stripWidth = pageWidth * 2;
            if (stripParams.width != stripWidth) {
                stripParams.width = stripWidth;
                pageStrip.setLayoutParams(stripParams);
            }
            alignCurrentPageAfterLayout();
        }

        private void alignCurrentPageAfterLayout() {
            int pageToKeep = currentPage;
            actionPager.post(() -> {
                int pageWidth = actionRows.getWidth();
                if (pageWidth <= 0) return;
                actionPager.scrollTo(pageToKeep * pageWidth, 0);
                updatePageIndicator(pageToKeep);
            });
        }

        void refreshForCurrentViewport() {
            int width = getWidth() > 0 ? getWidth() : currentViewportWidthPx();
            if (width <= 0) return;
            updatePanelWidth(width);
            panel.requestLayout();
            requestLayout();
            post(() -> {
                int actualWidth = getWidth();
                if (actualWidth > 0) updatePanelWidth(actualWidth);
                actionPager.requestLayout();
                alignCurrentPageAfterLayout();
                if (getHeight() > 0) updatePosition(getHeight());
            });
        }

        @Override protected void onSizeChanged(int width, int height,
                int oldWidth, int oldHeight) {
            super.onSizeChanged(width, height, oldWidth, oldHeight);
            updatePanelWidth(width);
            updatePosition(height);
            panel.post(() -> {
                if (getHeight() > 0) updatePosition(getHeight());
            });
        }

        private int handleTouchLeftExpansion() {
            return !isFullScreenModeEnabled() && isLandscapeViewport()
                    ? contentLeftInset : 0;
        }

        private void updatePosition(int height) {
            int availableHeight = Math.max(0, height - contentTopInset - contentBottomInset);
            int panelHeight = panel.getMeasuredHeight() > 0
                    ? panel.getMeasuredHeight() : dp(176);
            int desiredTop = contentTopInset + Math.round(availableHeight * 0.15f);
            int maxTop = Math.max(contentTopInset + dp(8),
                    height - contentBottomInset - panelHeight - dp(12));
            int top = Math.max(contentTopInset + dp(8), Math.min(desiredTop, maxTop));
            FrameLayout.LayoutParams handleParams =
                    (FrameLayout.LayoutParams) handle.getLayoutParams();
            int handleTouchExpansion = handleTouchLeftExpansion();
            handleParams.width = dp(24) + handleTouchExpansion;
            handleParams.topMargin = top;
            handleParams.leftMargin = (isFullScreenModeEnabled() ? 0 : contentLeftInset)
                    - handleTouchExpansion + dp(1);
            handle.setLayoutParams(handleParams);
            handle.invalidate();
            FrameLayout.LayoutParams panelParams =
                    (FrameLayout.LayoutParams) panel.getLayoutParams();
            panelParams.topMargin = top;
            panelParams.leftMargin = contentLeftInset + dp(10);
            panelParams.gravity = Gravity.TOP | Gravity.LEFT;
            panel.setLayoutParams(panelParams);
            syncPanelHaloBounds();
            if (open) {
                panel.animate().cancel();
                panel.setVisibility(View.VISIBLE);
                panel.setTranslationX(0f);
                panel.setAlpha(1f);
                if (panelHalo != null) {
                    panelHalo.animate().cancel();
                    panelHalo.setVisibility(View.VISIBLE);
                    panelHalo.setTranslationX(0f);
                    panelHalo.setAlpha(1f);
                }
            }
        }

        private void syncPanelHaloBounds() {
            if (panelHalo == null) return;
            FrameLayout.LayoutParams panelParams =
                    (FrameLayout.LayoutParams) panel.getLayoutParams();
            FrameLayout.LayoutParams haloParams =
                    (FrameLayout.LayoutParams) panelHalo.getLayoutParams();
            int haloWidth = panelParams.width + panelHaloInset * 2;
            int haloHeight = panelParams.height + panelHaloInset * 2;
            int left = panelParams.leftMargin - panelHaloInset;
            int top = panelParams.topMargin - panelHaloInset;
            if (haloParams.width == haloWidth && haloParams.height == haloHeight
                    && haloParams.leftMargin == left && haloParams.topMargin == top) return;
            haloParams.width = haloWidth;
            haloParams.height = haloHeight;
            haloParams.gravity = Gravity.TOP | Gravity.LEFT;
            haloParams.setMargins(left, top, 0, 0);
            panelHalo.setLayoutParams(haloParams);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (!open) return false;
            if (event.getActionMasked() == MotionEvent.ACTION_UP) closeMenu();
            return true;
        }
    }

    private final class EdgeActionIcon extends ImageView {
        static final int EXIT = 1;
        static final int LOG = 2;
        static final int KEYBOARD = 3;
        static final int SPEED = 4;
        static final int MEMORY = 5;
        static final int SETTINGS = 6;
        static final int GAMEPAD = 7;
        static final int SCREENSHOT = 8;
        static final int MULTITASK = 9;
        static final int AUTO_CLICK = 10;

        EdgeActionIcon(Context context, int type) {
            super(context);
            setImageResource(iconResource(type));
            setColorFilter(UI_TEXT);
            setScaleType(ScaleType.FIT_CENTER);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        private int iconResource(int icon) {
            switch (icon) {
                case EXIT: return R.drawable.edge_exit;
                case LOG: return R.drawable.edge_log;
                case KEYBOARD: return R.drawable.edge_keyboard;
                case SPEED: return R.drawable.edge_speed;
                case MEMORY: return R.drawable.edge_memory;
                case SETTINGS: return R.drawable.edge_settings;
                case GAMEPAD: return R.drawable.edge_gamepad;
                case SCREENSHOT: return R.drawable.edge_screenshot;
                case MULTITASK: return R.drawable.edge_multitask;
                case AUTO_CLICK: return R.drawable.edge_autoclick;
                default: throw new IllegalArgumentException("Unknown edge icon " + icon);
            }
        }
    }

    private void chooseMidletThenLaunch() {
        String jarPath = getIntent().getStringExtra("jar");
        if (jarPath == null) {
            startEngineThread();
            return;
        }
        Thread chooser = new Thread(() -> {
            List<GameLibrary.MidletDescriptor> entries;
            try {
                entries = GameLibrary.readMidlets(new File(jarPath));
            } catch (IOException error) {
                entries = Collections.emptyList();
            }
            final List<GameLibrary.MidletDescriptor> choices = entries;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (choices.size() <= 1) {
                    if (choices.size() == 1) {
                        selectedMidletClass = choices.get(0).className;
                        selectedMidletName = choices.get(0).name;
                    }
                    startEngineThread();
                    return;
                }
                showMidletSelectionDialog(choices);
            });
        }, "MIDletChooser");
        chooser.setDaemon(true);
        chooser.start();
    }

    private void showMidletSelectionDialog(List<GameLibrary.MidletDescriptor> choices) {
        RuntimePopup dialog = new RuntimePopup();
        boolean glassEnabled = frostedGlassActive && gameplayBlurTarget != null;
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.PANEL_TOP_PADDING_DP),
                dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.PANEL_BOTTOM_PADDING_DP));
        panel.setBackground(roundDrawable(
                glassEnabled ? Color.TRANSPARENT : EDGE_PANEL_COLOR,
                dp(24), Color.TRANSPARENT));

        TextView title = new TextView(this);
        title.setText(AppLocalization.text(this, "Chọn MIDlet"));
        title.setTextColor(UI_TEXT);
        styleRuntimePopupTitle(title);
        panel.addView(title);

        ScrollView choicesScroll = new EdgeFadeScrollView(this);
        choicesScroll.setFillViewport(false);
        choicesScroll.setVerticalScrollBarEnabled(false);
        LinearLayout choicesList = new LinearLayout(this);
        choicesList.setOrientation(LinearLayout.VERTICAL);
        choicesScroll.addView(choicesList, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        for (int index = 0; index < choices.size(); index++) {
            GameLibrary.MidletDescriptor choice = choices.get(index);
            TextView option = new TextView(this);
            option.setText(choice.name);
            option.setTextColor(UI_TEXT);
            option.setTextSize(16);
            option.setGravity(Gravity.CENTER_VERTICAL);
            option.setMinHeight(dp(AppPopupDimensions.STANDARD_ACTION_MIN_HEIGHT_DP));
            option.setPadding(0, dp(AppPopupDimensions.SPACE_1_DP),
                    0, dp(AppPopupDimensions.SPACE_1_DP));
            LinearLayout.LayoutParams optionParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            optionParams.topMargin = dp(index == 0 ? AppPopupDimensions.SPACE_2_DP : 0);
            choicesList.addView(option, optionParams);
            option.setOnClickListener(view -> {
                selectedMidletClass = choice.className;
                selectedMidletName = choice.name;
                dialog.dismiss();
                startEngineThread();
            });
        }
        LinearLayout.LayoutParams choicesParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        choicesParams.topMargin = dp(AppPopupDimensions.SPACE_2_DP);
        panel.addView(choicesScroll, choicesParams);

        if (glassEnabled) {
            RuntimeGlassSurface glass = createRuntimeGlassSurface(24,
                    GlassEffectLevels.LEVEL_1, gameplayBlurTarget,
                    Color.TRANSPARENT, Color.TRANSPARENT);
            glass.setContent(panel);
            dialog.setGlassContentView(glass);
        } else {
            dialog.setContentView(panel);
        }
        dialog.setDiffuseHaloEnabled(true, 24);
        dialog.setWindowElevationDp(0);
        dialog.setCancelable(true);
        dialog.setOnCancelListener(ignored -> finish());
        dialog.setDimAmount(0.20f);
        showRuntimeDialog(dialog);
        registerResponsiveDialog(dialog,
                () -> setDialogWindowSize(dialog,
                        AppPopupDimensions.RUNTIME_DIALOG_SIDE_MARGIN_DP,
                        AppPopupDimensions.WIDE_DIALOG_MAX_WIDTH_DP,
                        ViewGroup.LayoutParams.WRAP_CONTENT),
                null);
    }

    private synchronized void startEngineThread() {
        if (runtimeLaunchStarted || isFinishing() || isDestroyed()) return;
        runtimeLaunchStarted = true;
        try {
            RuntimeSessionStore.updateProcessId(this, sessionId, android.os.Process.myPid(),
                    getClass().getName());
        } catch (IOException error) {
            android.util.Log.e("J2MEX", "Cannot persist runtime session process", error);
        }
        startBackgroundServiceIfEnabled();
        new Thread(this::launchEngine, "RuntimeLauncher").start();
    }

    private void launchEngine() {
        long runtimeEngineThreadStartedUptimeMs = SystemClock.elapsedRealtime();
        File networkProxyConfig = null;
        try {
            String jarPath = getIntent().getStringExtra("jar");
            File jar = jarPath == null ? null : new File(jarPath);
            File work = runtimeWorkDirectory();
            if (debugLogsEnabled) {
                String version = "unknown";
                try {
                    version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                } catch (Exception ignored) { }
                String header = "J2MEX " + version + " (code " + BuildConfig.VERSION_CODE + ")"
                        + "; native TextBox/List/Form; headless framebuffer host\nMIDlet="
                        + (jar == null ? "(missing path)" : jar.getAbsolutePath())
                        + "\nAndroid=" + Build.VERSION.RELEASE
                        + " ABI=" + Arrays.toString(Build.SUPPORTED_ABIS)
                        + "\nAndroid device locale=" + Locale.getDefault().toLanguageTag()
                        + "\nAndroid font renderer="
                        + (gameSettings.bitmapFontEnabled ? "CoreBridge bitmap atlas"
                                : "Paint/Canvas system font")
                        + "; font scale=" + BuildConfig.FONT_SCALE_PERCENT + "/100 ("
                        + BuildConfig.FONT_SCALE_PERCENT + "%)"
                        + "\nDisplay filter=" + GameSettings.filterModeName(gameSettings.filterMode)
                        + "\nAndroid font raster Y offset=1 px"
                        + "\nFACE_MONOSPACE=Typeface.MONOSPACE (not the default sans face)"
                        + "\nSelected MIDlet=" + (selectedMidletClass == null
                                ? "(manifest default)" : selectedMidletName + " [" + selectedMidletClass + "]")
                        + "\nRun stage=preparing runtime\n";
                try {
                    SessionLog.begin(
                            sessionLogRoot(), work, header, android.os.Process.myPid());
                    sessionLogStarted = true;
                    appendSessionLog("[startup-timing] phase=runtime-engine-thread-start"
                            + " requestToThreadMs="
                            + elapsedSinceLaunchRequest(runtimeEngineThreadStartedUptimeMs)
                            + " activityToThreadMs="
                            + elapsedSince(runtimeActivityCreatedUptimeMs,
                                    runtimeEngineThreadStartedUptimeMs));
                    flushPendingAudioDiagnostics();
                    recordRuntimeState("runtime-start");
                    appendControllerInputConfiguration();
                    backgroundServiceHandler.removeCallbacks(memoryDiagnosticsRunnable);
                    backgroundServiceHandler.postDelayed(memoryDiagnosticsRunnable, 60_000L);
                } catch (IOException logError) {
                    android.util.Log.e("FreeJ2ME", "Cannot begin diagnostic session", logError);
                    update("Không thể khởi tạo log chẩn đoán: " + logError.getMessage());
                }
            }
            if (jar == null) throw new IOException("Thiếu đường dẫn MIDlet JAR");
            if (!jar.isFile()) throw new IOException("Không tìm thấy MIDlet JAR");
            HostFiles.mkdir(work);
            if (!debugLogsEnabled) {
                try {
                    SessionLog.beginRuntimeMarker(
                            sessionLogRoot(), work, android.os.Process.myPid());
                } catch (IOException markerError) {
                    android.util.Log.w("FreeJ2ME", "Cannot persist runtime process marker",
                            markerError);
                }
            }
            File audioCache = new File(
                    new File(getCacheDir(), "freej2me-audio"), sessionId);
            resetAudioCache(audioCache);
            networkProxyConfig = NetworkProxyLibrary.writeRuntimeConfig(
                    this, gameSettings.networkProfileId, sessionId);
            File nativeCache = new File(
                    new File(getCacheDir(), "runtime-sessions"), sessionId);
            HostFiles.mkdir(nativeCache);
            File runtime = new File(getFilesDir(), "runtime");
            String token = UUID.randomUUID().toString();
            fontServer = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
            fontServer.setSoTimeout(45000);
            Thread fontThread = new Thread(new AndroidSystemFontServer(fontServer, token,
                    BuildConfig.FONT_SCALE_PERCENT, gameSettings.bitmapFontEnabled, getAssets()),
                    "AndroidPaintFontServer");
            fontThread.setDaemon(true);
            fontThread.start();
            server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
            server.setSoTimeout(45000);
            frameReaderThread = new Thread(() -> readFrames(token), "AndroidFramebuffer");
            frameReaderThread.start();
            appendSessionLog("[startup] Android font bridge port=" + fontServer.getLocalPort()
                    + "; AWT font rendering disabled");
            String cp = new File(getFilesDir(), "engine.jar") + ":" + new File(getFilesDir(), "bridge.jar");
            String deviceLocale = Locale.getDefault().toLanguageTag();
            String nativeLogPath = debugLogsEnabled && sessionLogStarted
                    ? new File(sessionLogRoot(), "latestlog.txt").getAbsolutePath()
                    : "/dev/null";
            ArrayList<String> launchArguments = new ArrayList<>(Arrays.asList(
                    jar.toURI().toASCIIString(),
                    Integer.toString(gameSettings.canvasWidth),
                    Integer.toString(gameSettings.canvasHeight),
                    Integer.toString(server.getLocalPort()),
                    token, work.getAbsolutePath(), audioCache.getCanonicalPath(),
                    Integer.toString(displayRefreshHz), deviceLocale,
                    Integer.toString(fontServer.getLocalPort()),
                    "--j2mex-touch-input=" + gameSettings.touchEnabled,
                    "--j2mex-ui-language=" + AppLocalization.languageTag(this)));
            if (selectedMidletClass != null)
                launchArguments.add("--j2mex-midlet-class=" + selectedMidletClass);
            if (debugLogsEnabled && sessionLogStarted)
                launchArguments.add("--j2mex-render-profile=true");
            if (debugLogsEnabled && sessionLogStarted)
                launchArguments.add("--j2mex-memory-diagnostics=true");
            launchArguments.add("--j2mex-shared-storage="
                    + Environment.getExternalStorageDirectory().getCanonicalPath());
            launchArguments.add("--j2mex-network-proxy-config="
                    + networkProxyConfig.getAbsolutePath());
            int viewportWidth = screenView != null && screenView.getWidth() > 0
                    ? screenView.getWidth()
                    : getResources().getDisplayMetrics().widthPixels;
            int viewportHeight = screenView != null && screenView.getHeight() > 0
                    ? screenView.getHeight()
                    : getResources().getDisplayMetrics().heightPixels;
            int renderScale = GameSettings.resolveRenderScale(
                    gameSettings.renderResolutionMode,
                    gameSettings.canvasWidth, gameSettings.canvasHeight,
                    viewportWidth, viewportHeight);
            long expectedFramebufferBytes = (long) gameSettings.canvasWidth
                    * gameSettings.canvasHeight * renderScale * renderScale * 4L;
            int sharedFramebufferCapacity = (int) Math.min(
                    FramebufferProtocol.MAX_BYTES,
                    Math.max(4L, expectedFramebufferBytes));
            sharedFramebuffer = NativeHost.createSharedFramebuffer(sharedFramebufferCapacity);
            appendSessionLog("[frame-transport] shared-native="
                    + (sharedFramebuffer != null) + " capacity="
                    + sharedFramebufferCapacity);
            launchArguments.add("--j2mex-render-scale=" + renderScale);
            launchArguments.add("--j2mex-bitmap-upscale=" + gameSettings.bitmapUpscalingMode);
            launchArguments.add("--j2mex-shared-framebuffer="
                    + (sharedFramebuffer != null));
            launchArguments.add("--j2mex-separate-physical-keypad-directions="
                    + BuildConfig.SEPARATE_PHYSICAL_KEYPAD_DIRECTIONS);
            screen.setRenderScale(renderScale);
            android.util.Log.i("J2MEX", "Render resolution requested="
                    + GameSettings.renderResolutionModeName(gameSettings.renderResolutionMode)
                    + ", actual=" + renderScale + "x, output="
                    + gameSettings.canvasWidth * renderScale + "x"
                    + gameSettings.canvasHeight * renderScale + ", viewport="
                    + viewportWidth + "x" + viewportHeight);
            appendSessionLog("[render-resolution] requested="
                    + GameSettings.renderResolutionModeName(gameSettings.renderResolutionMode)
                    + "; effective=" + renderScale + "x; output="
                    + (gameSettings.canvasWidth * renderScale) + "x"
                    + (gameSettings.canvasHeight * renderScale) + "; viewport="
                    + viewportWidth + "x" + viewportHeight);
            int result;
            try {
                nativeHostStartedUptimeMs = SystemClock.elapsedRealtime();
                appendSessionLog("[startup-timing] phase=native-host-start"
                        + " requestToNativeMs="
                        + elapsedSinceLaunchRequest(nativeHostStartedUptimeMs)
                        + " activityToNativeMs="
                        + elapsedSince(runtimeActivityCreatedUptimeMs,
                                nativeHostStartedUptimeMs));
                result = NativeHost.launch(runtime.getAbsolutePath(), work.getAbsolutePath(),
                        nativeCache.getAbsolutePath(), cp, nativeLogPath,
                        launchArguments.toArray(new String[0]));
            } finally {
                if (networkProxyConfig != null && !networkProxyConfig.delete())
                    android.util.Log.w("J2MEX", "Could not remove temporary network settings");
                networkProxyConfig = null;
                Thread reader = frameReaderThread;
                boolean readerStopped = reader == null;
                if (reader != null) {
                    try {
                        reader.join(1000L);
                        readerStopped = !reader.isAlive();
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                    }
                }
                if (readerStopped) {
                    NativeHost.releaseSharedFramebuffer();
                    sharedFramebuffer = null;
                } else {
                    android.util.Log.w("J2MEX",
                            "Keeping shared framebuffer alive because receiver has not stopped");
                }
            }
            runtimeHostExited = true;
            SessionLog.markRuntimeEnded(sessionLogRoot(), android.os.Process.myPid(),
                    "native-host-return-" + result);
            appendSessionLog("[runtime-exit] native host result=" + result);
            update(result == -21
                    ? "Heap native không tương thích với Java 8. Hãy xuất log để xem chi tiết."
                    : "Java đã dừng (mã " + result + "). Xuất log để xem chi tiết.");
            clearEndedRuntimeSession();
        } catch (Throwable error) {
            if (networkProxyConfig != null && !networkProxyConfig.delete())
                android.util.Log.w("J2MEX", "Could not remove temporary network settings");
            runtimeHostExited = true;
            Thread reader = frameReaderThread;
            if (sharedFramebuffer != null && (reader == null || !reader.isAlive())) {
                NativeHost.releaseSharedFramebuffer();
                sharedFramebuffer = null;
            }
            update("Khởi động thất bại: " + error + ". Hãy lưu log từ menu cạnh trái.");
            appendError(error);
            clearEndedRuntimeSession();
        }
    }

    private File runtimeWorkDirectory() {
        String jarPath = getIntent().getStringExtra("jar");
        File jar = jarPath == null ? null : new File(jarPath);
        File jarParent = jar == null ? null : jar.getParentFile();
        return jarParent == null
                ? new File(getFilesDir(), "failed-launch-data")
                : new File(jarParent, "data");
    }

    private long elapsedSinceLaunchRequest(long finishedAtUptimeMs) {
        return elapsedSince(launchRequestUptimeMs, finishedAtUptimeMs);
    }

    private static long elapsedSince(long startedAtUptimeMs, long finishedAtUptimeMs) {
        return startedAtUptimeMs > 0L
                ? Math.max(0L, finishedAtUptimeMs - startedAtUptimeMs) : -1L;
    }

    private void clearEndedRuntimeSession() {
        backgroundServiceHandler.post(() -> {
            if (sessionId == null || sessionId.isEmpty()) return;
            RuntimeSessionStore.remove(this, sessionId);
            BackgroundGameService.stop(this, sessionSlot);
            RuntimeSessionStore.Session foreground = RuntimeSessionStore.foreground(this);
            RuntimeSessionStore.publishAudioOwner(this,
                    foreground == null ? null : foreground.id);
        });
    }

    private static String systemTypefaceFamilyName(Typeface typeface, String fallback) {
        try {
            java.lang.reflect.Method method =
                    Typeface.class.getMethod("getSystemFontFamilyName");
            Object name = method.invoke(typeface);
            if (name != null && !name.toString().trim().isEmpty()) return name.toString();
        } catch (Exception ignored) { }
        return fallback;
    }

    private static String androidPaintWidthProfile(Typeface family) {
        String probe = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
                + "ÀÁẠẢÃĂẰẮẶẲẴÂẦẤẬẨẪĐÈÉẸẺẼÊỀẾỆỂỄÌÍỊỈĨÒÓỌỎÕÔỒỐỘỔỖƠỜỚỢỞỠÙÚỤỦŨƯỪỨỰỬỮỲÝỴỶỸ"
                + "àáạảãăằắặẳẵâầấậẩẫđèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹ"
                + " .,,:;!?+-_()[]{}";
        char[] characters = probe.toCharArray();
        StringBuilder profile = new StringBuilder();
        for (int style = 0; style <= Typeface.BOLD_ITALIC; style++) {
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setTypeface(Typeface.create(family, style));
            paint.setTextSize(100f);
            float[] widths = new float[characters.length];
            paint.getTextWidths(characters, 0, characters.length, widths);
            double totalWidth = 0d;
            for (float width : widths) totalWidth += width;
            if (style > 0) profile.append(',');
            profile.append(Double.toString(totalWidth));
        }
        return profile.toString();
    }

    private File ensureAndroidFontMetrics() throws IOException {
        Typeface[] families = {Typeface.DEFAULT, Typeface.SANS_SERIF, Typeface.MONOSPACE};
        String signature = systemTypefaceFamilyName(families[0], "system") + ":"
                + androidPaintWidthProfile(families[0]) + "|"
                + systemTypefaceFamilyName(families[1], "sans-serif") + ":"
                + androidPaintWidthProfile(families[1]) + "|"
                + systemTypefaceFamilyName(families[2], "monospace") + ":"
                + androidPaintWidthProfile(families[2]);
        int fingerprint = signature.hashCode();
        String fingerprintText = Integer.toHexString(fingerprint);
        File output = new File(getCacheDir(), "font-metrics-v" + FONT_METRICS_VERSION
                + "-" + fingerprintText + ".bin");
        if (isValidAndroidFontMetrics(output, fingerprint)) return output;

        File temporary = new File(output.getParentFile(), output.getName() + ".tmp");
        char[] characters = new char[FONT_METRICS_CHARACTERS];
        for (int i = 0; i < characters.length; i++) characters[i] = (char)i;
        float[] chunkWidths = new float[FONT_METRICS_CHUNK_SIZE];
        Typeface[] allFamilies = {Typeface.DEFAULT, Typeface.SANS_SERIF, Typeface.MONOSPACE};
        try (DataOutputStream data = new DataOutputStream(new BufferedOutputStream(
                new FileOutputStream(temporary), 65536))) {
            data.writeInt(FONT_METRICS_MAGIC);
            data.writeInt(FONT_METRICS_VERSION);
            data.writeInt(fingerprint);
            data.writeInt(FONT_METRICS_FAMILIES);
            data.writeInt(FONT_METRICS_STYLES);
            data.writeInt(FONT_METRICS_CHARACTERS);
            for (Typeface family : allFamilies) {
                for (int style = 0; style < FONT_METRICS_STYLES; style++) {
                    Paint paint = new Paint();
                    paint.setTypeface(Typeface.create(family, style));
                    paint.setTextSize(100f);
                    data.writeFloat(paint.getFontSpacing() / 100f);
                    for (int start = 0; start < characters.length;
                            start += FONT_METRICS_CHUNK_SIZE) {
                        int count = Math.min(FONT_METRICS_CHUNK_SIZE, characters.length - start);
                        paint.getTextWidths(characters, start, count, chunkWidths);
                        for (int i = 0; i < count; i++) data.writeFloat(chunkWidths[i]);
                    }
                }
            }
            data.flush();
        } catch (IOException error) {
            temporary.delete();
            throw error;
        } catch (RuntimeException error) {
            temporary.delete();
            throw new IOException("Android Paint could not measure its font families", error);
        }
        if (!temporary.renameTo(output)) {
            temporary.delete();
            if (!isValidAndroidFontMetrics(output, fingerprint))
                throw new IOException("Could not save Android Paint font metrics");
        }
        return output;
    }

    private static boolean isValidAndroidFontMetrics(File file, int fingerprint) {
        long expectedLength = 24L + (long)FONT_METRICS_FAMILIES * FONT_METRICS_STYLES
                * (4L + (long)FONT_METRICS_CHARACTERS * 4L);
        if (!file.isFile() || file.length() != expectedLength) return false;
        try (DataInputStream data = new DataInputStream(new FileInputStream(file))) {
            return data.readInt() == FONT_METRICS_MAGIC
                    && data.readInt() == FONT_METRICS_VERSION
                    && data.readInt() == fingerprint
                    && data.readInt() == FONT_METRICS_FAMILIES
                    && data.readInt() == FONT_METRICS_STYLES
                    && data.readInt() == FONT_METRICS_CHARACTERS;
        } catch (IOException ignored) {
            return false;
        }
    }

    private String findConfiguredAndroidFontPath(String familyName) throws IOException {
        File config = new File("/system/etc/fonts.xml");
        if (config.isFile()) {
            try (InputStream input = new FileInputStream(config)) {
                org.xmlpull.v1.XmlPullParser parser = android.util.Xml.newPullParser();
                parser.setInput(input, "UTF-8");
                boolean inDefaultSans = false;
                int event = parser.getEventType();
                while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                    if (event == org.xmlpull.v1.XmlPullParser.START_TAG) {
                        String tag = parser.getName();
                        if ("family".equals(tag)) {
                            inDefaultSans = familyName.equals(parser.getAttributeValue(null, "name"));
                        } else if (inDefaultSans && "font".equals(tag)) {
                            String weightValue = parser.getAttributeValue(null, "weight");
                            int weight = 400;
                            if (weightValue != null) {
                                try { weight = Integer.parseInt(weightValue); }
                                catch (NumberFormatException ignored) { }
                            }
                            String style = parser.getAttributeValue(null, "style");
                            String name = parser.nextText().trim();
                            if (weight == 400 && (style == null || !"italic".equalsIgnoreCase(style))) {
                                File candidate = systemFontFile(name);
                                String lowerName = name.toLowerCase(Locale.ROOT);
                                if ((lowerName.endsWith(".ttf") || lowerName.endsWith(".otf"))
                                        && candidate.isFile() && candidate.canRead())
                                    return candidate.getCanonicalPath();
                            }
                        }
                    } else if (event == org.xmlpull.v1.XmlPullParser.END_TAG
                            && "family".equals(parser.getName())) {
                        inDefaultSans = false;
                    }
                    event = parser.next();
                }
            } catch (Exception ignored) {
                // Try the known Android default sans-serif files below.
            }
        }

        String[] candidates = "monospace".equals(familyName)
                ? new String[]{"/system/fonts/DroidSansMono.ttf", "/system/fonts/RobotoMono-Regular.ttf",
                        "/system/fonts/NotoSansMono-Regular.ttf"}
                : new String[]{"/system/fonts/Roboto-Regular.ttf", "/system/fonts/RobotoStatic-Regular.ttf",
                        "/system/fonts/SamsungOneUI-Regular.ttf", "/system/fonts/SamsungOne.ttf",
                        "/system/fonts/NotoSans-Regular.ttf"};
        for (String path : candidates) {
            File candidate = new File(path);
            if (candidate.isFile() && candidate.canRead()) return candidate.getCanonicalPath();
        }
        throw new IOException("Không tìm thấy font " + familyName + " hệ thống trong /system/etc/fonts.xml");
    }

    private TypefaceFontMatch findMatchingAndroidTypefaceFont(String familyName,
            Typeface activeTypeface, String configuredFallbackPath) throws IOException {
        char[] probe = FONT_MATCH_PROBE.toCharArray();
        Paint activePaint = new Paint();
        activePaint.setTypeface(activeTypeface);
        activePaint.setTextSize(100f);
        float[] activeWidths = new float[probe.length];
        activePaint.getTextWidths(probe, 0, probe.length, activeWidths);

        File cachedMatch = new File(getCacheDir(), "font-source-v1-" + familyName + "-"
                + Integer.toHexString(Arrays.hashCode(activeWidths)) + ".bin");
        TypefaceFontMatch cached = readTypefaceFontMatch(cachedMatch);
        if (cached != null) return cached;

        TreeSet<String> candidates = new TreeSet<>();
        File configuredFallback = new File(configuredFallbackPath);
        if (configuredFallback.isFile() && configuredFallback.canRead())
            candidates.add(configuredFallback.getCanonicalPath());
        File[] fontDirectories = {
                new File("/system/fonts"),
                new File("/system_ext/fonts"),
                new File("/product/fonts"),
                new File("/vendor/fonts")
        };
        for (File directory : fontDirectories) collectTypefaceFontFiles(directory, candidates);

        String bestPath = configuredFallback.getCanonicalPath();
        double bestScore = Double.POSITIVE_INFINITY;
        for (String path : candidates) {
            try {
                Typeface candidateTypeface = Typeface.createFromFile(path);
                Paint candidatePaint = new Paint();
                candidatePaint.setTypeface(candidateTypeface);
                candidatePaint.setTextSize(100f);
                float[] candidateWidths = new float[probe.length];
                candidatePaint.getTextWidths(probe, 0, probe.length, candidateWidths);
                double difference = 0d;
                for (int i = 0; i < probe.length; i++)
                    difference += Math.abs(activeWidths[i] - candidateWidths[i]);
                double score = difference / probe.length;
                if (score < bestScore) {
                    bestScore = score;
                    bestPath = path;
                }
            } catch (RuntimeException ignored) {
                // Some device font files are collections or use formats Typeface cannot open.
            }
        }
        TypefaceFontMatch match = new TypefaceFontMatch(bestPath, bestScore);
        saveTypefaceFontMatch(cachedMatch, match);
        return match;
    }

    private static TypefaceFontMatch readTypefaceFontMatch(File file) {
        if (!file.isFile()) return null;
        try (DataInputStream input = new DataInputStream(new BufferedInputStream(
                new FileInputStream(file)))) {
            String path = input.readUTF();
            double score = input.readDouble();
            File font = new File(path);
            return font.isFile() && font.canRead()
                    ? new TypefaceFontMatch(font.getCanonicalPath(), score) : null;
        } catch (IOException ignored) {
            return null;
        }
    }

    private static void saveTypefaceFontMatch(File file, TypefaceFontMatch match) {
        try (DataOutputStream output = new DataOutputStream(new BufferedOutputStream(
                new FileOutputStream(file)))) {
            output.writeUTF(match.path);
            output.writeDouble(match.score);
        } catch (IOException ignored) { }
    }

    private static void collectTypefaceFontFiles(File directory, Set<String> output) {
        File[] entries = directory.listFiles();
        if (entries == null) return;
        for (File entry : entries) {
            String name = entry.getName().toLowerCase(Locale.ROOT);
            if (entry.isFile() && entry.canRead()
                    && (name.endsWith(".ttf") || name.endsWith(".otf"))) {
                try { output.add(entry.getCanonicalPath()); }
                catch (IOException ignored) { }
            }
        }
    }

    private static File systemFontFile(String name) {
        File declared = new File(name);
        if (declared.isAbsolute()) return declared;
        File[] directories = {
                new File("/system/fonts"),
                new File("/system_ext/fonts"),
                new File("/product/fonts"),
                new File("/vendor/fonts")
        };
        for (File directory : directories) {
            File candidate = new File(directory, name);
            if (candidate.isFile()) return candidate;
        }
        return new File(directories[0], name);
    }

    private void readFrames(String token) {
        try {
            while (!stopping) {
                Socket candidate = server.accept(); candidate.setSoTimeout(10000); candidate.setTcpNoDelay(true);
                DataInputStream incoming = new DataInputStream(new BufferedInputStream(candidate.getInputStream(), 65536));
                if (!token.equals(incoming.readUTF())) { candidate.close(); continue; }
                socket = candidate; socket.setSoTimeout(0);
                commands = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
                send(14, displayRefreshHz);
                send(RuntimeHostProtocol.SET_RENDERING_ENABLED,
                        sessionVisible && screenInteractive ? 1 : 0);
                ByteBuffer sharedBytes = sharedFramebuffer;
                IntBuffer sharedPixelBuffer = null;
                byte[] bytes = null;
                int[] pixels = null;
                IntBuffer pixelBuffer = null;
                long lastFrameAt = 0, intervalTotal = 0, intervalMax = 0;
                long readTotal = 0, readMax = 0, decodeTotal = 0, decodeMax = 0;
                long bitmapTotal = 0, bitmapMax = 0;
                long lastSlowFrameLogAt = 0;
                long lastAndroidPerfLogAt = SystemClock.elapsedRealtime();
                long lastProcessCpuTimeMs = android.os.Process.getElapsedCpuTime();
                PowerManager performancePowerManager =
                        (PowerManager) getSystemService(Context.POWER_SERVICE);
                int sampleFrames = 0, longIntervals = 0;
                int lastFrameWidth = 0, lastFrameHeight = 0;
                boolean directSharedShaderLogged = false;
                while (!stopping) {
                    int type = incoming.readInt();
                    if (type == 1) {
                        int width = incoming.readInt(), height = incoming.readInt();
                        boolean canvasResolutionChanged =
                                width != lastFrameWidth || height != lastFrameHeight;
                        long readStarted = System.nanoTime();
                        int frameSequence = sharedPixelBuffer == null ? 0 : incoming.readInt();
                        if (width < 1 || height < 1
                                || width > FramebufferProtocol.MAX_EDGE
                                || height > FramebufferProtocol.MAX_EDGE)
                            throw new IOException("Kích thước framebuffer không hợp lệ: "
                                    + width + "x" + height + " (tối đa "
                                    + FramebufferProtocol.MAX_EDGE + " px mỗi cạnh)");
                        lastFrameWidth = width;
                        lastFrameHeight = height;
                        long readFinished = System.nanoTime();
                        if (sharedPixelBuffer != null
                                && (long)width * height > sharedPixelBuffer.capacity())
                            throw new IOException("Khung hình vượt vùng đệm dùng chung");
                        boolean directSharedShaderFrame = sharedPixelBuffer != null
                                && sharedBytes != null
                                && screen instanceof ShaderFrameView
                                && ((ShaderFrameView)screen).frameSharedBgra(
                                        width, height, sharedBytes);
                        if (directSharedShaderFrame && !directSharedShaderLogged) {
                            appendSessionLog("[frame-presentation] shared-BGRA staging=active");
                            directSharedShaderLogged = true;
                        }
                        boolean needsSoftwarePixels =
                                !directSharedShaderFrame || runtimeGlassFrameSource != null;
                        if (needsSoftwarePixels) {
                            if (pixels == null || pixels.length != width * height) {
                                pixels = new int[width * height];
                                if (sharedPixelBuffer == null) {
                                    bytes = new byte[width * height * 4];
                                    pixelBuffer = ByteBuffer.wrap(bytes)
                                            .order(FramebufferProtocol.PIXEL_BYTE_ORDER)
                                            .asIntBuffer();
                                }
                            }
                            if (sharedPixelBuffer == null) {
                                incoming.readFully(bytes);
                                readFinished = System.nanoTime();
                            }
                            synchronized (latestFramebufferLock) {
                                if (sharedPixelBuffer == null) {
                                    pixelBuffer.clear();
                                    pixelBuffer.get(pixels);
                                } else {
                                    sharedPixelBuffer.position(0);
                                    sharedPixelBuffer.get(pixels, 0, width * height);
                                }
                                latestFramebufferPixels = pixels;
                                latestFramebufferWidth = width;
                                latestFramebufferHeight = height;
                            }
                        }
                        long decodeFinished = System.nanoTime();
                        if (!directSharedShaderFrame) {
                            screen.frame(width, height, pixels);
                        }
                        if (needsSoftwarePixels) {
                            updateRuntimeGlassFrameSource(width, height, pixels);
                        }
                        if (canvasDecoration != null)
                            canvasDecoration.setSourceSize(width, height);
                        if (videoOutput != null
                                && (frameCount == 0 || canvasResolutionChanged))
                            runOnUiThread(() -> {
                                if (videoOutput != null) videoOutput.updateLayout();
                            });
                        if (sharedPixelBuffer != null)
                            send(FramebufferProtocol.FRAME_ACK_COMMAND, frameSequence);
                        frameCount++;
                        if (!startupFrameTimingLogged) {
                            startupFrameTimingLogged = true;
                            long firstFrameUptimeMs = SystemClock.elapsedRealtime();
                            appendSessionLog("[startup-timing] phase=android-first-frame"
                                    + " requestToFrameMs="
                                    + elapsedSinceLaunchRequest(firstFrameUptimeMs)
                                    + " activityToFrameMs="
                                    + elapsedSince(runtimeActivityCreatedUptimeMs,
                                            firstFrameUptimeMs)
                                    + " nativeToFrameMs="
                                    + elapsedSince(nativeHostStartedUptimeMs,
                                            firstFrameUptimeMs));
                        }
                        if (!initialDisplayReady && awaitingInitialCanvasFrame
                                && frameCount > initialCanvasFrameBaseline) {
                            awaitingInitialCanvasFrame = false;
                            initialDisplayReady = true;
                            runOnUiThread(() -> {
                                if (gamePane != null && !nativeVisible
                                        && textInputPanel == null)
                                    gamePane.setVisibility(View.VISIBLE);
                                if (edgeMenu != null && textInputPanel == null)
                                    edgeMenu.setVisibility(View.VISIBLE);
                                if (isGameplayCanvasActive()) {
                                    applyStatusBarPreference();
                                    if (root != null) {
                                        root.requestApplyInsets();
                                        root.postOnAnimation(() -> {
                                            if (!isGameplayCanvasActive()) return;
                                            applyStatusBarPreference();
                                            root.requestApplyInsets();
                                        });
                                    }
                                }
                                updateFpsOverlayVisibility();
                                updateCanvasLayout();
                            });
                        }
                        recordFrameForFps();
                        long bitmapFinished = System.nanoTime();
                        if (!nativeVisible && (frameCount == 1 || frameCount % 300 == 0))
                            update("Đang nhận hình " + width + "×" + height + " • frame " + frameCount);
                        long interval = lastFrameAt == 0 ? 0 : readFinished - lastFrameAt;
                        if (lastFrameAt != 0) {
                            intervalTotal += interval;
                            intervalMax = Math.max(intervalMax, interval);
                            if (interval > 1_000_000_000L / displayRefreshHz * 3 / 2) longIntervals++;
                        }
                        lastFrameAt = readFinished;
                        readTotal += readFinished - readStarted;
                        readMax = Math.max(readMax, readFinished - readStarted);
                        decodeTotal += decodeFinished - readFinished;
                        decodeMax = Math.max(decodeMax, decodeFinished - readFinished);
                        long bitmapCost = bitmapFinished - decodeFinished;
                        bitmapTotal += bitmapCost;
                        bitmapMax = Math.max(bitmapMax, bitmapCost);
                        sampleFrames++;
                        if (sampleFrames >= 300) {
                            String uiDrawStats = screen.drainFrameStats();
                            boolean slowFramePipeline = longIntervals >= 3
                                    || readMax > 10_000_000L
                                    || decodeMax > 10_000_000L
                                    || bitmapMax > 16_000_000L;
                            long now = System.nanoTime();
                            if (debugLogsEnabled && slowFramePipeline
                                    && (lastSlowFrameLogAt == 0
                                            || now - lastSlowFrameLogAt >= 15_000_000_000L)) {
                                try {
                                    SessionLog.append(sessionLogRoot(), String.format(Locale.US,
                                            "[frame-pipeline] slow window frames=%d gapAvg/Max=%.2f/%.2fms " +
                                            ">1.5vsync=%d readAvg/Max=%.2f/%.2fms " +
                                            "decodeAvg/Max=%.2f/%.2fms bitmapAvg/Max=%.2f/%.2fms %s",
                                            sampleFrames,
                                            intervalTotal / ((sampleFrames - 1) * 1_000_000.0),
                                            intervalMax / 1_000_000.0, longIntervals,
                                            readTotal / (sampleFrames * 1_000_000.0), readMax / 1_000_000.0,
                                            decodeTotal / (sampleFrames * 1_000_000.0), decodeMax / 1_000_000.0,
                                            bitmapTotal / (sampleFrames * 1_000_000.0), bitmapMax / 1_000_000.0,
                                            uiDrawStats));
                                    lastSlowFrameLogAt = now;
                                } catch (IOException error) {
                                    android.util.Log.w("FreeJ2ME", "Cannot append slow frame stats", error);
                                }
                            }
                            long androidPerfNow = SystemClock.elapsedRealtime();
                            if (debugLogsEnabled && sessionLogStarted
                                    && androidPerfNow - lastAndroidPerfLogAt >= 10_000L) {
                                long processCpuNowMs = android.os.Process.getElapsedCpuTime();
                                long intervalMs = androidPerfNow - lastAndroidPerfLogAt;
                                long processCpuDeltaMs = Math.max(0L,
                                        processCpuNowMs - lastProcessCpuTimeMs);
                                long cpuPermilleOneCore = intervalMs > 0
                                        ? processCpuDeltaMs * 1000L / intervalMs : -1L;
                                int thermalStatus = -1;
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                                        && performancePowerManager != null) {
                                    try {
                                        thermalStatus =
                                                performancePowerManager.getCurrentThermalStatus();
                                    } catch (RuntimeException ignored) { }
                                }
                                try {
                                    SessionLog.append(sessionLogRoot(), String.format(Locale.US,
                                            "[android-perf] intervalMs=%d processCpuDeltaMs=%d " +
                                            "cpuPermilleOneCore=%d thermalStatus=%d",
                                            intervalMs, processCpuDeltaMs,
                                            cpuPermilleOneCore, thermalStatus));
                                } catch (IOException error) {
                                    android.util.Log.w("FreeJ2ME",
                                            "Cannot append Android performance stats", error);
                                }
                                lastAndroidPerfLogAt = androidPerfNow;
                                lastProcessCpuTimeMs = processCpuNowMs;
                            }
                            intervalTotal = intervalMax = readTotal = readMax = 0;
                            decodeTotal = decodeMax = bitmapTotal = bitmapMax = 0;
                            sampleFrames = longIntervals = 0;
                        }
                    } else if (type == 2 || type == 3) {
                        String message = incoming.readUTF();
                        if (message.startsWith("[frame-host]")) {
                            // HeadlessMain already writes these summaries to the native console log.
                        } else if (message.startsWith("[frame-transport] mode=")) {
                            boolean useShared = message.endsWith("shared-native");
                            if (useShared) {
                                if (sharedBytes == null)
                                    throw new IOException("Host selected an unavailable shared framebuffer");
                                sharedPixelBuffer = sharedBytes.duplicate()
                                        .order(FramebufferProtocol.PIXEL_BYTE_ORDER).asIntBuffer();
                            }
                            appendSessionLog(message);
                        } else update(message);
                    }
                    else if (type == 4) {
                        int requestId = incoming.readInt();
                        String title = incoming.readUTF();
                        String value = readText(incoming);
                        int maxSize = incoming.readInt();
                        int constraints = incoming.readInt();
                        int count = incoming.readInt();
                        if (count < 0 || count > 256) throw new IOException("Số lệnh TextBox không hợp lệ");
                        String[] inputCommands = new String[count];
                        for (int i = 0; i < count; i++) inputCommands[i] = incoming.readUTF();
                        int typeCount = incoming.readInt();
                        if (typeCount != count) throw new IOException("Thiếu loại lệnh TextBox");
                        int[] inputCommandTypes = new int[typeCount];
                        for (int i = 0; i < typeCount; i++) inputCommandTypes[i] = incoming.readInt();
                        int defaultCommand = incoming.readInt();
                        if (defaultCommand < -1 || defaultCommand >= count)
                            throw new IOException("Lệnh TextBox mặc định không hợp lệ");
                        showTextInput(requestId, title, value, maxSize, constraints,
                                inputCommands, inputCommandTypes, defaultCommand);
                    } else if (type == 5) {
                        update(incoming.readUTF());
                        runOnUiThread(this::stopGame);
                    } else if (type == 6) {
                        dismissTextInput();
                    } else if (type == 7) {
                        NativeScreen snapshot = NativeScreen.read(incoming);
                        if (snapshot.kind == NativeScreen.FRAMEBUFFER && !initialDisplayReady) {
                            initialCanvasFrameBaseline = frameCount;
                            awaitingInitialCanvasFrame = true;
                        } else if (snapshot.kind != NativeScreen.COMMAND_MENU) {
                            initialDisplayReady = true;
                            awaitingInitialCanvasFrame = false;
                        }
                        nativeVisible = snapshot.kind == NativeScreen.LIST || snapshot.kind == NativeScreen.FORM
                                || snapshot.kind == NativeScreen.ALERT;
                        runOnUiThread(() -> showNativeScreen(snapshot));
                    } else if (type == 8) {
                        int action = incoming.readInt();
                        int playerId = incoming.readInt();
                        String text = incoming.readUTF();
                        String extra = incoming.readUTF();
                        long value = incoming.readLong();
                        int number = incoming.readInt();
                        int flags = incoming.readInt();
                        if (debugLogsEnabled) {
                            try {
                                SessionLog.append(sessionLogRoot(), "[audio-host] command action=" + action
                                        + " player=" + playerId + " number=" + number + " flags=" + flags);
                            } catch (IOException error) { appendError(error); }
                        }
                        if (action == AudioProtocol.VIDEO_CONTROL) {
                            if (videoOutput != null)
                                videoOutput.handle(playerId, text, extra);
                        } else {
                            if (action == AudioProtocol.RELEASE && videoOutput != null)
                                videoOutput.hidePlayer(playerId);
                            if (audio != null)
                                audio.handle(action, playerId, text, extra, value, number, flags);
                        }
                    } else if (type == RuntimeHostProtocol.HOTSPOT_MEMORY_RESPONSE) {
                        long usedBytes = Math.max(0L, incoming.readLong());
                        long maxBytes = Math.max(0L, incoming.readLong());
                        Intent memoryUpdate = new Intent(
                                RuntimeSessionStore.ACTION_HOTSPOT_MEMORY_UPDATE)
                                .setPackage(getPackageName())
                                .putExtra(RuntimeSessionStore.EXTRA_SESSION_ID, sessionId)
                                .putExtra(RuntimeSessionStore.EXTRA_HOTSPOT_MEMORY_USED, usedBytes)
                                .putExtra(RuntimeSessionStore.EXTRA_HOTSPOT_MEMORY_MAX, maxBytes);
                        sendBroadcast(memoryUpdate);
                    } else if (type == RuntimeHostProtocol.VIBRATION_REQUEST) {
                        long durationMillis = incoming.readLong();
                        int strength = incoming.readInt();
                        if (vibrationController != null)
                            vibrationController.vibrateForGame(durationMillis, strength);
                    } else if (type == RuntimeHostProtocol.EXTERNAL_URL_REQUEST) {
                        String url = incoming.readUTF();
                        runOnUiThread(() -> openExternalUrl(url));
                    } else if (type == BluetoothProtocol.MEMORY_EDITOR_REPLY) {
                        int requestId = incoming.readInt();
                        int operation = incoming.readInt();
                        boolean success = incoming.readBoolean();
                        String message = incoming.readUTF();
                        int total = incoming.readInt();
                        int pageIndex = incoming.readInt();
                        int pageCount = incoming.readInt();
                        int count = incoming.readInt();
                        if (total < 0 || pageCount < 1 || pageIndex < 0
                                || pageIndex >= pageCount || count < 0 || count > 100
                                || count > total)
                            throw new IOException("Invalid memory-editor response");
                        ArrayList<MemoryEditorEntry> entries = new ArrayList<>(count);
                        for (int index = 0; index < count; index++) {
                            entries.add(new MemoryEditorEntry(incoming.readInt(),
                                    incoming.readUTF(), incoming.readUTF(), incoming.readUTF(),
                                    incoming.readUTF(), incoming.readUTF()));
                        }
                        MemoryEditorReply reply = new MemoryEditorReply(requestId, operation,
                                success, message, total, pageIndex, pageCount, entries);
                        MemoryEditorCallback callback =
                                memoryEditorReplies.remove(requestId);
                        if (callback != null) runOnUiThread(() -> callback.onReply(reply));
                    } else if (type == BluetoothProtocol.HOST_REQUEST) {
                        int requestId = incoming.readInt();
                        int operation = incoming.readInt();
                        int flags = incoming.readInt();
                        int number = incoming.readInt();
                        String value = incoming.readUTF();
                        String extra = incoming.readUTF();
                        int length = incoming.readInt();
                        if (length < 0 || length > 1048576) throw new IOException("Bluetooth request too large");
                        byte[] data = new byte[length];
                        incoming.readFully(data);
                        appendBluetoothLog("host request received id=" + requestId
                                + " operation=" + operation + " flags=" + flags);
                        enqueueBluetoothRequest(new BluetoothRequest(requestId, operation, flags, number,
                                value, extra, data));
                    }
                    else {
                        if (debugLogsEnabled) {
                            try {
                                SessionLog.append(sessionLogRoot(), "[frame-rx] invalid-type=" + type
                                        + " after-frames=" + frameCount + " last-size="
                                        + lastFrameWidth + "x" + lastFrameHeight
                                        + " native-ui=" + nativeVisible);
                            } catch (IOException logError) { appendError(logError); }
                        }
                        throw new IOException("Sai giao thức framebuffer: " + type);
                    }
                }
                break;
            }
        } catch (Throwable error) {
            if (!stopping) {
                update("Kết nối engine dừng: " + error + ". Hãy lưu log từ menu cạnh trái.");
                appendError(error);
            }
        }
    }
    private int readDisplayRefreshRate() {
        try {
            float refreshRate = getWindowManager().getDefaultDisplay().getRefreshRate();
            if (Float.isNaN(refreshRate) || Float.isInfinite(refreshRate) || refreshRate < 30f) return 60;
            int hz = Math.round(refreshRate);
            return Math.max(30, Math.min(240, hz));
        } catch (RuntimeException error) { return 60; }
    }
    private void updateDisplayRefreshRate() {
        int refreshRate = readDisplayRefreshRate();
        if (refreshRate == displayRefreshHz) return;
        displayRefreshHz = refreshRate;
        if (screen != null) screen.setRefreshRateHz(refreshRate);
        send(14, refreshRate);
    }
    private static void resetAudioCache(File directory) throws IOException {
        if (directory.exists()) {
            File canonical = directory.getCanonicalFile();
            File parent = canonical.getParentFile();
            if (parent == null || !canonical.getName().equals("freej2me-audio"))
                throw new IOException("Invalid audio cache path");
            File[] files = canonical.listFiles();
            if (files == null) throw new IOException("Cannot list audio cache");
            for (File file : files) deleteAudioFile(file);
        }
        if (!directory.exists() && !directory.mkdirs())
            throw new IOException("Cannot create audio cache");
    }
    private static void deleteAudioFile(File file) throws IOException {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children == null) throw new IOException("Cannot clear audio cache");
            for (File child : children) deleteAudioFile(child);
        }
        if (!file.delete()) throw new IOException("Cannot delete stale audio cache file");
    }

    private void installDiagnosticCrashHandler() {
        previousUncaughtExceptionHandler = Thread.getDefaultUncaughtExceptionHandler();
        diagnosticUncaughtExceptionHandler = (thread, error) -> {
            if (debugLogsEnabled && sessionLogStarted) {
                try {
                    SessionLog.appendUncaught(sessionLogRoot(), thread, error);
                } catch (IOException logError) {
                    android.util.Log.e("FreeJ2ME", "Cannot persist runtime crash report",
                            logError);
                }
            }
            if (previousUncaughtExceptionHandler != null) {
                previousUncaughtExceptionHandler.uncaughtException(thread, error);
            } else {
                android.util.Log.e("FreeJ2ME", "Uncaught runtime exception", error);
                android.os.Process.killProcess(android.os.Process.myPid());
                System.exit(10);
            }
        };
        Thread.setDefaultUncaughtExceptionHandler(diagnosticUncaughtExceptionHandler);
    }

    private void restoreDiagnosticCrashHandler() {
        if (Thread.getDefaultUncaughtExceptionHandler() == diagnosticUncaughtExceptionHandler) {
            Thread.setDefaultUncaughtExceptionHandler(previousUncaughtExceptionHandler);
        }
        diagnosticUncaughtExceptionHandler = null;
        previousUncaughtExceptionHandler = null;
    }

    private File sessionLogRoot() {
        File root = SessionLog.sessionDirectory(getFilesDir(), sessionId);
        if (!root.isDirectory() && !root.mkdirs())
            android.util.Log.w("J2MEX", "Cannot create per-session diagnostic folder");
        return root;
    }

    private void appendSessionLog(String line) {
        if (!debugLogsEnabled || !sessionLogStarted) return;
        try {
            SessionLog.append(sessionLogRoot(), line);
        } catch (IOException error) {
            android.util.Log.w("FreeJ2ME", "Cannot append runtime diagnostic log", error);
        }
    }

    private void appendControllerInputConfiguration() {
        if (!debugLogsEnabled || !sessionLogStarted) return;
        StringBuilder mappings = new StringBuilder();
        for (int index = 0; physicalKeyMappings != null
                && index < physicalKeyMappings.size(); index++) {
            int input = physicalKeyMappings.keyAt(index);
            if (!isDpadKeyCode(input) && !GamepadAxisInput.isAxisKeyCode(input)) continue;
            if (mappings.length() > 0) mappings.append(", ");
            int target = physicalKeyMappings.valueAt(index);
            mappings.append(controllerInputName(input)).append("->")
                    .append(PhysicalKeyMapping.targetLabel(this, target))
                    .append('(').append(target).append(')');
        }
        appendSessionLog("[controller-input-config] capture=enabled eventClock=uptimeMillis"
                + " startWallMs=" + System.currentTimeMillis()
                + " startUptimeMs=" + SystemClock.uptimeMillis()
                + " numericSeparation="
                + BuildConfig.SEPARATE_PHYSICAL_KEYPAD_DIRECTIONS
                + " duplicateDpadFilter=" + BuildConfig.SUPPRESS_ANALOG_DPAD_DUPLICATES
                + " duplicateDpadGraceMs="
                + AnalogDpadDuplicatePolicy.RELEASE_GRACE_MS
                + " mappings={" + mappings + "}");
    }

    private boolean isDpadKeyCode(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_DPAD_UP
                || keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                || keyCode == KeyEvent.KEYCODE_DPAD_LEFT
                || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                || keyCode == KeyEvent.KEYCODE_DPAD_CENTER;
    }

    private boolean isControllerKeyEvent(KeyEvent event) {
        if (event == null) return false;
        InputDevice device = event.getDevice();
        int sources = device == null ? event.getSource() : device.getSources();
        return event.isFromSource(InputDevice.SOURCE_GAMEPAD)
                || event.isFromSource(InputDevice.SOURCE_DPAD)
                || (sources & InputDevice.SOURCE_CLASS_JOYSTICK)
                        == InputDevice.SOURCE_CLASS_JOYSTICK
                || (sources & InputDevice.SOURCE_GAMEPAD)
                        == InputDevice.SOURCE_GAMEPAD;
    }

    private String controllerInputName(int inputCode) {
        switch (inputCode) {
            case HAT_UP_INPUT: return "HAT_UP";
            case HAT_DOWN_INPUT: return "HAT_DOWN";
            case HAT_LEFT_INPUT: return "HAT_LEFT";
            case HAT_RIGHT_INPUT: return "HAT_RIGHT";
            default:
                String axisName = GamepadAxisInput.keyLabel(this, inputCode);
                if (axisName != null) return axisName;
                if (inputCode >= 0) return KeyEvent.keyCodeToString(inputCode);
                return Integer.toString(inputCode);
        }
    }

    private String formatControllerInputStates(Set<Integer> inputs) {
        if (inputs == null || inputs.isEmpty()) return "none";
        ArrayList<Integer> ordered = new ArrayList<>(inputs);
        Collections.sort(ordered);
        StringBuilder text = new StringBuilder();
        for (int input : ordered) {
            if (text.length() > 0) text.append(',');
            int target = targetForControllerAxisInput(input);
            text.append(controllerInputName(input)).append('[').append(input).append("]->")
                    .append(target == 0 ? "unmapped"
                            : PhysicalKeyMapping.targetLabel(this, target) + "(" + target + ")");
        }
        return text.toString();
    }

    private String formatControllerAxisValues(MotionEvent event) {
        InputDevice device = event.getDevice();
        if (device == null) return "unavailable";
        StringBuilder values = new StringBuilder();
        HashSet<Integer> seenAxes = new HashSet<>();
        for (InputDevice.MotionRange range : device.getMotionRanges()) {
            int axis = range.getAxis();
            if (!seenAxes.add(axis)) continue;
            if (values.length() > 0) values.append(',');
            values.append(MotionEvent.axisToString(axis)).append('=')
                    .append(String.format(Locale.US, "%.3f", event.getAxisValue(axis)));
        }
        return values.length() == 0 ? "no-motion-ranges" : values.toString();
    }

    private void recordControllerDeviceInfo(InputDevice device, int source, long eventTime) {
        if (!debugLogsEnabled || !sessionLogStarted || device == null) return;
        synchronized (controllerInputTraceLock) {
            if (!controllerTraceDevicesLogged.add(device.getId())) return;
        }
        StringBuilder ranges = new StringBuilder();
        HashSet<Integer> seenAxes = new HashSet<>();
        for (InputDevice.MotionRange range : device.getMotionRanges()) {
            if (!seenAxes.add(range.getAxis())) continue;
            if (ranges.length() > 0) ranges.append(',');
            ranges.append(MotionEvent.axisToString(range.getAxis()))
                    .append("[min=").append(String.format(Locale.US, "%.3f", range.getMin()))
                    .append(",max=").append(String.format(Locale.US, "%.3f", range.getMax()))
                    .append(",flat=").append(String.format(Locale.US, "%.3f", range.getFlat()))
                    .append(']');
        }
        appendControllerInputTrace("[controller-device] t=" + eventTime
                + " id=" + device.getId()
                + " name=" + device.getName()
                + " vendor=" + device.getVendorId()
                + " product=" + device.getProductId()
                + " deviceSources=0x" + Integer.toHexString(device.getSources())
                + " eventSource=0x" + Integer.toHexString(source)
                + " ranges={" + ranges + "}");
    }

    private void appendControllerInputTrace(String line) {
        if (!debugLogsEnabled || !sessionLogStarted || line == null) return;
        synchronized (controllerInputTraceLock) {
            controllerInputTrace.addLast(line);
            while (controllerInputTrace.size() > MAX_CONTROLLER_INPUT_TRACE_EVENTS)
                controllerInputTrace.removeFirst();
        }
    }

    private void recordControllerMotionTrace(
            MotionEvent event, Set<Integer> before, Set<Integer> after, boolean handled) {
        if (!debugLogsEnabled || !sessionLogStarted || event == null
                || !GamepadAxisInput.isGamepadEvent(event)) return;
        InputDevice device = event.getDevice();
        if (device == null) return;
        recordControllerDeviceInfo(device, event.getSource(), event.getEventTime());
        appendControllerInputTrace("[controller-motion] t=" + event.getEventTime()
                + " action=" + MotionEvent.actionToString(event.getActionMasked())
                + " device=" + device.getId()
                + " source=0x" + Integer.toHexString(event.getSource())
                + " axes={" + formatControllerAxisValues(event) + "}"
                + " trackedBefore={" + formatControllerInputStates(before) + "}"
                + " trackedAfter={" + formatControllerInputStates(after) + "}"
                + " handled=" + handled);
    }

    private void recordControllerKeyTrace(
            KeyEvent event, String action, boolean suppressed, int mappedCode) {
        if (!debugLogsEnabled || !sessionLogStarted || !isControllerKeyEvent(event)) return;
        InputDevice device = event.getDevice();
        recordControllerDeviceInfo(device, event.getSource(), event.getEventTime());
        Set<Integer> active = device == null ? null : controllerAxisInputs.get(device.getId());
        String mapped = mappedCode == 0 ? "unmapped"
                : PhysicalKeyMapping.targetLabel(this, mappedCode) + "(" + mappedCode + ")";
        appendControllerInputTrace("[controller-key] t=" + event.getEventTime()
                + " action=" + action
                + " device=" + event.getDeviceId()
                + " source=0x" + Integer.toHexString(event.getSource())
                + " key=" + KeyEvent.keyCodeToString(event.getKeyCode())
                + "(" + event.getKeyCode() + ")"
                + " scanCode=" + event.getScanCode()
                + " repeat=" + event.getRepeatCount()
                + " mapped=" + mapped
                + " suppressed=" + suppressed
                + " trackedAxes={" + formatControllerInputStates(active) + "}");
        if (event.getRepeatCount() == 0 || event.getAction() == KeyEvent.ACTION_UP)
            flushControllerInputTraceToSessionLog();
    }

    private void flushControllerInputTraceToSessionLog() {
        if (!debugLogsEnabled || !sessionLogStarted) return;
        ArrayList<String> lines = new ArrayList<>();
        synchronized (controllerInputTraceLock) {
            while (!controllerInputTrace.isEmpty())
                lines.add(controllerInputTrace.removeFirst());
        }
        if (lines.isEmpty()) return;
        File logRoot = sessionLogRoot();
        try {
            lastControllerInputTraceWrite = controllerInputLogWriter.submit(() -> {
                try {
                    SessionLog.appendBatch(logRoot, lines);
                } catch (IOException error) {
                    android.util.Log.w("FreeJ2ME",
                            "Cannot append controller input trace", error);
                }
            });
        } catch (RejectedExecutionException error) {
            android.util.Log.w("FreeJ2ME",
                    "Controller input trace writer is no longer available", error);
        }
    }

    private void flushAndWaitForControllerInputTrace() {
        flushControllerInputTraceToSessionLog();
        Future<?> write = lastControllerInputTraceWrite;
        if (write == null) return;
        try {
            write.get(2, TimeUnit.SECONDS);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException error) {
            android.util.Log.w("FreeJ2ME",
                    "Controller input trace did not finish before log export", error);
        }
    }

    private void appendAudioDiagnostic(String message) {
        if (!debugLogsEnabled || message == null) return;
        synchronized (audioDiagnosticLock) {
            if (!sessionLogStarted) {
                if (pendingAudioDiagnostics.size() < 32)
                    pendingAudioDiagnostics.add(message);
                return;
            }
            appendSessionLog("[audio-midi] " + message);
        }
    }

    private void flushPendingAudioDiagnostics() {
        synchronized (audioDiagnosticLock) {
            if (!sessionLogStarted) return;
            for (String message : pendingAudioDiagnostics)
                appendSessionLog("[audio-midi] " + message);
            pendingAudioDiagnostics.clear();
        }
    }

    private void recordRuntimeState(String event) {
        if (!debugLogsEnabled || !sessionLogStarted) return;
        boolean interactive = true;
        PowerManager manager = (PowerManager) getSystemService(POWER_SERVICE);
        if (manager != null) interactive = manager.isInteractive();
        Socket engineSocket = socket;
        boolean engineConnected = engineSocket != null
                && engineSocket.isConnected() && !engineSocket.isClosed();
        appendSessionLog("[runtime-state] event=" + event
                + " pid=" + android.os.Process.myPid()
                + " interactive=" + interactive
                + " runtimeStarted=" + runtimeLaunchStarted
                + " backgroundEnabled=" + keepGameInBackground
                + " transitionPending=" + backgroundTransitionPending
                + " engineTransport=" + (engineConnected ? "connected" : "disconnected")
                + " " + BackgroundGameService.diagnosticState());
        appendRuntimeMemorySnapshot(event);
    }

    private void appendRuntimeMemorySnapshot(String event) {
        if (!debugLogsEnabled || !sessionLogStarted) return;
        long androidHeapUsed = 0L;
        long androidHeapCommitted = 0L;
        long androidHeapMax = 0L;
        java.lang.Runtime androidRuntime = java.lang.Runtime.getRuntime();
        androidHeapCommitted = androidRuntime.totalMemory();
        androidHeapUsed = androidHeapCommitted - androidRuntime.freeMemory();
        androidHeapMax = androidRuntime.maxMemory();
        long nativeHeapAllocated = android.os.Debug.getNativeHeapAllocatedSize();
        int totalPss = -1;
        int dalvikPss = -1;
        int nativePss = -1;
        int otherPss = -1;
        try {
            ActivityManager manager =
                    (ActivityManager) getSystemService(ACTIVITY_SERVICE);
            android.os.Debug.MemoryInfo[] infos = manager == null ? null
                    : manager.getProcessMemoryInfo(
                            new int[]{android.os.Process.myPid()});
            if (infos != null && infos.length > 0) {
                android.os.Debug.MemoryInfo info = infos[0];
                totalPss = info.getTotalPss();
                dalvikPss = info.dalvikPss;
                nativePss = info.nativePss;
                otherPss = info.otherPss;
            }
        } catch (RuntimeException error) {
            appendSessionLog("[memory] event=" + event
                    + " process-memory-query-failed=" + error.getClass().getSimpleName());
        }
        appendSessionLog(String.format(Locale.US,
                "[memory] event=%s pid=%d androidHeapUsedKb=%d androidHeapCommittedKb=%d "
                        + "androidHeapMaxKb=%d androidNativeHeapKb=%d totalPssKb=%d "
                        + "dalvikPssKb=%d nativePssKb=%d otherPssKb=%d",
                event, android.os.Process.myPid(), androidHeapUsed / 1024L,
                androidHeapCommitted / 1024L, androidHeapMax / 1024L,
                nativeHeapAllocated / 1024L, totalPss, dalvikPss, nativePss, otherPss));
    }

    private void appendError(Throwable error) {
        if (!debugLogsEnabled) return;
        if (!sessionLogStarted) {
            android.util.Log.e("FreeJ2ME", "Runtime error before diagnostic logging started",
                    error);
            return;
        }
        try (PrintWriter writer = new PrintWriter(new FileWriter(HostFiles.log(this), true))) {
            error.printStackTrace(writer);
        } catch (IOException ignored) { android.util.Log.e("FreeJ2ME", "Cannot write error log", error); }
    }
    private void appendBluetoothLog(String message) {
        if (!debugLogsEnabled || !sessionLogStarted) return;
        try (PrintWriter writer = new PrintWriter(new FileWriter(HostFiles.log(this), true))) {
            writer.println("[bluetooth] " + message);
        } catch (IOException ignored) {
            android.util.Log.w("FreeJ2ME", "Cannot append Bluetooth diagnostic log", ignored);
        }
    }
    private void update(String text) {
        if (!debugLogsEnabled || text == null || text.startsWith("Đang nhận hình")) return;
        android.util.Log.d("FreeJ2ME", text);
    }

    private void recordFrameForFps() {
        if (!fpsEnabled) return;
        long now = SystemClock.elapsedRealtime();
        fpsIntervalFrames++;
        if (fpsIntervalStart == 0) {
            fpsIntervalStart = now;
            return;
        }
        long elapsed = now - fpsIntervalStart;
        if (elapsed < 1000) return;
        int fps = Math.round(fpsIntervalFrames * 1000f / Math.max(1, elapsed));
        fpsIntervalFrames = 0;
        fpsIntervalStart = now;
        runOnUiThread(() -> {
            if (fpsOverlay == null || isFinishing() || isDestroyed()) return;
            fpsOverlay.setFps(fps);
        });
    }

    private void updateFpsOverlayVisibility() {
        if (fpsOverlay == null) return;
        int visibility = initialDisplayReady && fpsEnabled
                && !nativeVisible && textInputPanel == null
                ? View.VISIBLE : View.GONE;
        if (fpsOverlay.getVisibility() != visibility) fpsOverlay.setVisibility(visibility);
    }

    private final class FpsOverlayView extends View {
        private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int measuredWidth;
        private final int measuredHeight;
        private String label = "— FPS";

        FpsOverlayView(Context context) {
            super(context);
            setWillNotDraw(false);
            setClickable(false);
            setFocusable(false);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            textPaint.setColor(UI_TEXT);
            textPaint.setTextSize(12f * getResources().getDisplayMetrics().scaledDensity);
            textPaint.setTypeface(Typeface.MONOSPACE);
            TextView originalSize = new TextView(context);
            originalSize.setText("9999 FPS");
            originalSize.setTextSize(12);
            originalSize.setTypeface(Typeface.MONOSPACE);
            originalSize.setPadding(dp(10), dp(5), dp(10), dp(5));
            originalSize.measure(
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            measuredWidth = originalSize.getMeasuredWidth();
            measuredHeight = originalSize.getMeasuredHeight();
            backgroundPaint.setColor(0x78404752);
            borderPaint.setColor(0x88DCE1EB);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(dp(1));
            textPaint.setTextAlign(Paint.Align.LEFT);
        }

        void setFps(int fps) {
            String next = fps + " FPS";
            if (next.equals(label)) return;
            label = next;
            invalidate();
        }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(measuredWidth, measuredHeight);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float halfStroke = borderPaint.getStrokeWidth() / 2f;
            float visibleWidth = Math.min(getWidth(),
                    (float) Math.ceil(textPaint.measureText(label)) + dp(20));
            float left = getWidth() - visibleWidth;
            RectF bounds = new RectF(left + halfStroke, halfStroke,
                    getWidth() - halfStroke, getHeight() - halfStroke);
            float radius = dp(14);
            canvas.drawRoundRect(bounds, radius, radius, backgroundPaint);
            canvas.drawRoundRect(bounds, radius, radius, borderPaint);
            Paint.FontMetrics metrics = textPaint.getFontMetrics();
            float baseline = dp(5) - metrics.top;
            canvas.drawText(label, left + dp(10), baseline, textPaint);
        }
    }
    private void sendMemoryEditorRequest(int operation, String query, int candidateId,
            String value, MemoryEditorCallback callback) {
        sendMemoryEditorRequest(operation, query, candidateId, value, "All", 0, callback);
    }

    private void sendMemoryEditorRequest(int operation, String query, int candidateId,
            String value, String typeFilter, int pageIndex, MemoryEditorCallback callback) {
        sendMemoryEditorRequest(operation, query, candidateId, value, typeFilter,
                pageIndex, new int[0], callback);
    }

    private void sendMemoryEditorRequest(int operation, String query, int candidateId,
            String value, String typeFilter, int pageIndex, int[] selectedIds,
            MemoryEditorCallback callback) {
        int requestId = nextMemoryEditorRequest.incrementAndGet();
        if (callback != null) memoryEditorReplies.put(requestId, callback);
        if (sender.isShutdown()) {
            memoryEditorReplies.remove(requestId);
            return;
        }
        sender.execute(() -> {
            try {
                DataOutputStream stream = commands;
                if (stream == null) throw new IOException("Engine is not connected");
                stream.writeByte(BluetoothProtocol.MEMORY_EDITOR_COMMAND);
                stream.writeInt(operation);
                if (operation == 0) stream.writeBoolean(true);
                stream.writeInt(requestId);
                stream.writeUTF(query == null ? "" : query);
                stream.writeInt(candidateId);
                stream.writeUTF(value == null ? "" : value);
                stream.writeUTF(typeFilter == null ? "All" : typeFilter);
                stream.writeInt(pageIndex);
                int[] ids = selectedIds == null ? new int[0] : selectedIds;
                if (ids.length > 20000) throw new IOException("Too many selected values");
                stream.writeInt(ids.length);
                for (int id : ids) stream.writeInt(id);
                stream.flush();
            } catch (IOException error) {
                MemoryEditorCallback failed = memoryEditorReplies.remove(requestId);
                if (failed != null) runOnUiThread(() -> failed.onReply(
                        new MemoryEditorReply(requestId, operation, false,
                                error.getMessage(), 0, 0, 1, new ArrayList<>())));
            }
        });
    }

    private void send(int type, int... values) {
        if (commands == null || sender.isShutdown()) return;
        sender.execute(() -> {
            try {
                DataOutputStream stream = commands;
                if (stream == null) return;
                stream.writeByte(type); for (int value : values) stream.writeInt(value); stream.flush();
            } catch (IOException error) { if (!stopping) update("Không gửi được điều khiển: " + error); }
        });
    }

    private void openExternalUrl(String value) {
        Uri uri = Uri.parse(value);
        String scheme = uri.getScheme();
        if (uri.getHost() == null || scheme == null
                || (!"http".equalsIgnoreCase(scheme)
                        && !"https".equalsIgnoreCase(scheme))) {
            Toast.makeText(this, AppLocalization.text(this,
                    "Liên kết này không được hỗ trợ."), Toast.LENGTH_LONG).show();
            return;
        }

        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        intent.addCategory(Intent.CATEGORY_BROWSABLE);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException error) {
            Toast.makeText(this, AppLocalization.text(this,
                    "Không tìm thấy trình duyệt để mở liên kết."), Toast.LENGTH_LONG).show();
        }
    }

    private void enqueueBluetoothRequest(BluetoothRequest request) {
        runOnUiThread(() -> {
            if (stopping || isFinishing() || isDestroyed()) {
                sendBluetoothResponse(request.id, false, "Bluetooth host is stopping");
                return;
            }
            bluetoothQueue.addLast(request);
            processBluetoothQueue();
        });
    }

    private void processBluetoothQueue() {
        if (activeBluetoothRequest != null || bluetoothQueue.isEmpty() || stopping) return;
        activeBluetoothRequest = bluetoothQueue.removeFirst();
        String[] required = bluetoothPermissions(activeBluetoothRequest.flags);
        ArrayList<String> missing = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            for (String permission : required)
                if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) missing.add(permission);
        }
        appendBluetoothLog("permission check operation=" + activeBluetoothRequest.operation
                + " required=" + java.util.Arrays.toString(required)
                + " missing=" + missing);
        if (!missing.isEmpty()) {
            appendBluetoothLog("requesting runtime permissions " + missing);
            requestPermissions(missing.toArray(new String[missing.size()]), REQUEST_BT_PERMISSIONS);
            return;
        }
        continueBluetoothRequest();
    }

    private String[] bluetoothPermissions(int flags) {
        ArrayList<String> permissions = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if ((flags & BluetoothProtocol.NEED_SCAN) != 0)
                permissions.add(android.Manifest.permission.BLUETOOTH_SCAN);
            if ((flags & BluetoothProtocol.NEED_CONNECT) != 0)
                permissions.add(android.Manifest.permission.BLUETOOTH_CONNECT);
            if ((flags & BluetoothProtocol.NEED_ADVERTISE) != 0)
                permissions.add(android.Manifest.permission.BLUETOOTH_ADVERTISE);
        } else if ((flags & BluetoothProtocol.NEED_SCAN) != 0
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            permissions.add(android.Manifest.permission.ACCESS_FINE_LOCATION);
        }
        return permissions.toArray(new String[permissions.size()]);
    }

    private BluetoothAdapter bluetoothAdapter() {
        BluetoothManager manager = (BluetoothManager)getSystemService(BLUETOOTH_SERVICE);
        return manager == null ? null : manager.getAdapter();
    }

    private void continueBluetoothRequest() {
        BluetoothRequest request = activeBluetoothRequest;
        if (request == null || stopping) return;
        if (request.operation == BluetoothProtocol.CLOSE) {
            runBluetoothWorker(request, null);
            return;
        }
        BluetoothAdapter adapter = bluetoothAdapter();
        if (adapter == null) {
            finishBluetoothRequest(false, "This device has no Bluetooth adapter");
            return;
        }
        try {
            if (request.operation == BluetoothProtocol.CANCEL_INQUIRY) {
                try { adapter.cancelDiscovery(); }
                catch (SecurityException ignored) { }
                unregisterBluetoothDiscoveryReceiver();
                finishBluetoothRequest(true, "");
                return;
            }
            if (!adapter.isEnabled()) {
                startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), REQUEST_BT_ENABLE);
                return;
            }
            switch (request.operation) {
                case BluetoothProtocol.ACCESS:
                    finishBluetoothRequest(true, "");
                    break;
                case BluetoothProtocol.START_INQUIRY:
                    startBluetoothInquiry(adapter);
                    break;
                case BluetoothProtocol.SET_DISCOVERABLE: {
                    long now = SystemClock.elapsedRealtime();
                    if (adapter.getScanMode() == BluetoothAdapter.SCAN_MODE_CONNECTABLE_DISCOVERABLE) {
                        appendBluetoothLog("discoverability already active; skipping system prompt");
                        finishBluetoothRequest(true, "");
                        return;
                    }
                    if (now < discoverabilityGrantedUntil) {
                        appendBluetoothLog("discoverability already approved for this duration; skipping prompt");
                        finishBluetoothRequest(true, "");
                        return;
                    }
                    if (discoverabilityDeclinedForSession) {
                        appendBluetoothLog("discoverability was declined earlier in this game session");
                        finishBluetoothRequest(false, "Bluetooth discoverability was declined");
                        return;
                    }
                    appendBluetoothLog("requesting system discoverability consent for "
                            + DEFAULT_DISCOVERABLE_SECONDS + " seconds");
                    startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
                            .putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, DEFAULT_DISCOVERABLE_SECONDS),
                            REQUEST_BT_DISCOVERABLE);
                    break;
                }
                case BluetoothProtocol.GET_LOCAL_NAME:
                    finishBluetoothRequest(true, adapter.getName());
                    break;
                case BluetoothProtocol.FETCH_UUIDS:
                    startBluetoothUuidFetch(adapter, request);
                    break;
                case BluetoothProtocol.OPEN_SERVER:
                case BluetoothProtocol.OPEN_CLIENT:
                case BluetoothProtocol.ACCEPT:
                case BluetoothProtocol.READ:
                case BluetoothProtocol.WRITE:
                case BluetoothProtocol.AVAILABLE:
                case BluetoothProtocol.CLOSE:
                case BluetoothProtocol.GET_BONDED:
                    runBluetoothWorker(request, adapter);
                    break;
                default:
                    finishBluetoothRequest(false, "Unsupported Bluetooth operation");
                    break;
            }
        } catch (SecurityException error) {
            finishBluetoothRequest(false, "Bluetooth permission denied");
        } catch (RuntimeException error) {
            appendError(error);
            finishBluetoothRequest(false, "Bluetooth request failed: " + error.getMessage());
        }
    }

    private void runBluetoothWorker(BluetoothRequest request, BluetoothAdapter adapter) {
        activeBluetoothRequest = null;
        processBluetoothQueue();
        bluetoothWorkers.execute(() -> {
            BluetoothResult result;
            try {
                result = executeBluetoothIo(request, adapter);
            } catch (SecurityException error) {
                result = new BluetoothResult(false, 0, "Bluetooth permission denied", null);
            } catch (IOException | RuntimeException error) {
                result = new BluetoothResult(false, 0,
                        error.getMessage() == null ? error.toString() : error.getMessage(), null);
            }
            sendBluetoothResponse(request.id, result.accepted, result.number, result.detail, result.data);
        });
    }

    private BluetoothResult executeBluetoothIo(BluetoothRequest request, BluetoothAdapter adapter)
            throws IOException {
        switch (request.operation) {
            case BluetoothProtocol.OPEN_SERVER: {
                int colon = request.value.indexOf(':');
                if (colon <= 0) throw new IOException("Invalid Bluetooth server request");
                String serviceName = request.value.substring(colon + 1);
                if (serviceName.length() == 0) serviceName = "FreeJ2ME";
                java.util.UUID uuid = java.util.UUID.fromString(toJavaUuid(request.extra));
                boolean secure = request.number != 0;
                BluetoothServerSocket server = secure
                        ? adapter.listenUsingRfcommWithServiceRecord(serviceName, uuid)
                        : adapter.listenUsingInsecureRfcommWithServiceRecord(serviceName, uuid);
                int id = nextBluetoothHandle.incrementAndGet();
                bluetoothServers.put(Integer.valueOf(id), server);
                return new BluetoothResult(true, id, "", null);
            }
            case BluetoothProtocol.OPEN_CLIENT: {
                String address = colonAddress(request.value);
                BluetoothDevice device = adapter.getRemoteDevice(address);
                boolean secure = (request.number & 0x100) != 0;
                java.util.UUID uuid = java.util.UUID.fromString(toJavaUuid(request.extra));
                if (adapter.isDiscovering()) adapter.cancelDiscovery();
                BluetoothSocket socket = secure
                        ? device.createRfcommSocketToServiceRecord(uuid)
                        : device.createInsecureRfcommSocketToServiceRecord(uuid);
                try {
                    socket.connect();
                } catch (IOException error) {
                    try { socket.close(); } catch (IOException closeError) { error.addSuppressed(closeError); }
                    throw error;
                }
                int id = nextBluetoothHandle.incrementAndGet();
                bluetoothSockets.put(Integer.valueOf(id), socket);
                return new BluetoothResult(true, id, "", null);
            }
            case BluetoothProtocol.ACCEPT: {
                BluetoothServerSocket server = bluetoothServers.get(Integer.valueOf(request.number));
                if (server == null) throw new IOException("Bluetooth server is closed");
                BluetoothSocket socket = server.accept();
                int id = nextBluetoothHandle.incrementAndGet();
                bluetoothSockets.put(Integer.valueOf(id), socket);
                return new BluetoothResult(true, id, "", null);
            }
            case BluetoothProtocol.READ: {
                BluetoothSocket socket = bluetoothSockets.get(Integer.valueOf(request.number));
                if (socket == null) throw new IOException("Bluetooth connection is closed");
                int requested = 1024;
                try { requested = Integer.parseInt(request.extra); }
                catch (NumberFormatException ignored) { }
                requested = Math.max(1, Math.min(65536, requested));
                byte[] buffer = new byte[requested];
                int count = socket.getInputStream().read(buffer);
                if (count <= 0) return new BluetoothResult(true, count, "", new byte[0]);
                return new BluetoothResult(true, count, "", Arrays.copyOf(buffer, count));
            }
            case BluetoothProtocol.WRITE: {
                BluetoothSocket socket = bluetoothSockets.get(Integer.valueOf(request.number));
                if (socket == null) throw new IOException("Bluetooth connection is closed");
                socket.getOutputStream().write(request.data);
                socket.getOutputStream().flush();
                return new BluetoothResult(true, request.data.length, "", null);
            }
            case BluetoothProtocol.AVAILABLE: {
                BluetoothSocket socket = bluetoothSockets.get(Integer.valueOf(request.number));
                if (socket == null) throw new IOException("Bluetooth connection is closed");
                return new BluetoothResult(true, socket.getInputStream().available(), "", null);
            }
            case BluetoothProtocol.CLOSE: {
                Integer id = Integer.valueOf(request.number);
                BluetoothSocket socket = bluetoothSockets.remove(id);
                if (socket != null) {
                    socket.close();
                    return new BluetoothResult(true, 0, "", null);
                }
                BluetoothServerSocket server = bluetoothServers.remove(id);
                if (server != null) {
                    server.close();
                    return new BluetoothResult(true, 0, "", null);
                }
                return new BluetoothResult(true, 0, "", null);
            }
            case BluetoothProtocol.GET_BONDED: {
                java.util.Set<BluetoothDevice> devices = adapter.getBondedDevices();
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                DataOutputStream output = new DataOutputStream(bytes);
                output.writeInt(devices.size());
                for (BluetoothDevice device : devices) {
                    output.writeUTF(device.getAddress().replace(":", ""));
                    String name;
                    try { name = device.getName(); }
                    catch (SecurityException ignored) { name = ""; }
                    output.writeUTF(name == null ? "" : name);
                }
                output.flush();
                return new BluetoothResult(true, devices.size(), "", bytes.toByteArray());
            }
            default:
                throw new IOException("Unsupported Bluetooth I/O operation");
        }
    }

    private static String toJavaUuid(String value) throws IOException {
        if (value == null || value.length() != 32) throw new IOException("Invalid Bluetooth UUID");
        return value.substring(0, 8) + "-" + value.substring(8, 12) + "-"
                + value.substring(12, 16) + "-" + value.substring(16, 20) + "-"
                + value.substring(20);
    }

    private static String colonAddress(String address) throws IOException {
        if (address == null) throw new IOException("Bluetooth address is missing");
        String hex = address.replace(":", "").toUpperCase(Locale.US);
        if (hex.length() != 12) throw new IOException("Invalid Bluetooth address");
        StringBuilder result = new StringBuilder(17);
        for (int i = 0; i < 12; i += 2) {
            if (i != 0) result.append(':');
            result.append(hex, i, i + 2);
        }
        return result.toString();
    }

    private void startBluetoothInquiry(BluetoothAdapter adapter) {
        unregisterBluetoothDiscoveryReceiver();
        IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        bluetoothDiscoveryReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                    BluetoothDevice device;
                    if (Build.VERSION.SDK_INT >= 33)
                        device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice.class);
                    else
                        device = (BluetoothDevice)intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                    if (device == null) return;
                    try {
                        BluetoothClass deviceClass = device.getBluetoothClass();
                        sendBluetoothEvent(BluetoothProtocol.DEVICE_FOUND, device.getAddress(),
                                device.getName(), deviceClass == null ? 0 : deviceClass.getDeviceClass(),
                                BluetoothProtocol.INQUIRY_COMPLETED);
                    } catch (SecurityException error) {
                        sendBluetoothEvent(BluetoothProtocol.DEVICE_FOUND, device.getAddress(),
                                "", 0, BluetoothProtocol.INQUIRY_COMPLETED);
                    }
                } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
                    unregisterBluetoothDiscoveryReceiver();
                    sendBluetoothEvent(BluetoothProtocol.INQUIRY_FINISHED, "", "", 0,
                            BluetoothProtocol.INQUIRY_COMPLETED);
                }
            }
        };
        if (Build.VERSION.SDK_INT >= 33)
            registerReceiver(bluetoothDiscoveryReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(bluetoothDiscoveryReceiver, filter);
        boolean started = adapter.startDiscovery();
        if (!started) unregisterBluetoothDiscoveryReceiver();
        finishBluetoothRequest(started, started ? "" : "Bluetooth discovery could not start");
    }

    private void startBluetoothUuidFetch(BluetoothAdapter adapter, BluetoothRequest request) {
        try {
            BluetoothDevice target = adapter.getRemoteDevice(colonAddress(request.value));
            unregisterBluetoothUuidReceiver();
            IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_UUID);
            bluetoothUuidReceiver = new BroadcastReceiver() {
                @Override public void onReceive(Context context, Intent intent) {
                    BluetoothDevice device;
                    if (Build.VERSION.SDK_INT >= 33)
                        device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice.class);
                    else
                        device = (BluetoothDevice)intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                    if (device == null || !request.value.equalsIgnoreCase(device.getAddress().replace(":", ""))) return;
                    StringBuilder found = new StringBuilder();
                    android.os.Parcelable[] parcelables =
                            intent.getParcelableArrayExtra(BluetoothDevice.EXTRA_UUID);
                    if (parcelables != null) for (android.os.Parcelable parcelable : parcelables) {
                        if (!(parcelable instanceof android.os.ParcelUuid)) continue;
                        if (found.length() != 0) found.append(',');
                        found.append(((android.os.ParcelUuid)parcelable).getUuid().toString()
                                .replace("-", "").toUpperCase(Locale.US));
                    }
                    sendBluetoothEvent(BluetoothProtocol.UUIDS_FOUND, request.value,
                            found.toString(), 0, 0);
                    unregisterBluetoothUuidReceiver();
                }
            };
            if (Build.VERSION.SDK_INT >= 33)
                registerReceiver(bluetoothUuidReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(bluetoothUuidReceiver, filter);
            boolean started = target.fetchUuidsWithSdp();
            if (!started) unregisterBluetoothUuidReceiver();
            finishBluetoothRequest(started, started ? "" : "Bluetooth service query could not start");
        } catch (SecurityException error) {
            unregisterBluetoothUuidReceiver();
            finishBluetoothRequest(false, "Bluetooth permission denied");
        } catch (IOException | IllegalArgumentException error) {
            unregisterBluetoothUuidReceiver();
            finishBluetoothRequest(false, error.getMessage());
        }
    }

    private void unregisterBluetoothUuidReceiver() {
        BroadcastReceiver receiver = bluetoothUuidReceiver;
        bluetoothUuidReceiver = null;
        if (receiver != null) {
            try { unregisterReceiver(receiver); }
            catch (IllegalArgumentException ignored) { }
        }
    }

    private void unregisterBluetoothDiscoveryReceiver() {
        BroadcastReceiver receiver = bluetoothDiscoveryReceiver;
        bluetoothDiscoveryReceiver = null;
        if (receiver != null) {
            try { unregisterReceiver(receiver); }
            catch (IllegalArgumentException ignored) { }
        }
    }

    private void finishBluetoothRequest(boolean accepted, String detail) {
        BluetoothRequest request = activeBluetoothRequest;
        activeBluetoothRequest = null;
        if (request != null) sendBluetoothResponse(request.id, accepted, detail);
        processBluetoothQueue();
    }

    private void sendBluetoothResponse(int id, boolean accepted, String detail) {
        sendBluetoothResponse(id, accepted, 0, detail, new byte[0]);
    }

    private void sendBluetoothResponse(int id, boolean accepted, int number, String detail, byte[] data) {
        if (commands == null || sender.isShutdown()) return;
        sender.execute(() -> {
            try {
                DataOutputStream stream = commands;
                if (stream == null) return;
                stream.writeByte(BluetoothProtocol.ENGINE_RESPONSE);
                stream.writeInt(id);
                stream.writeBoolean(accepted);
                stream.writeInt(number);
                stream.writeUTF(detail == null ? "" : detail);
                byte[] payload = data == null ? new byte[0] : data;
                if (payload.length > 1048576) throw new IOException("Bluetooth response too large");
                stream.writeInt(payload.length);
                stream.write(payload);
                stream.flush();
            } catch (IOException error) {
                if (!stopping) update("Không gửi được phản hồi Bluetooth: " + error);
            }
        });
    }

    private void sendBluetoothEvent(int event, String address, String name, int deviceClass, int result) {
        if (commands == null || sender.isShutdown()) return;
        sender.execute(() -> {
            try {
                DataOutputStream stream = commands;
                if (stream == null) return;
                stream.writeByte(BluetoothProtocol.ENGINE_EVENT);
                stream.writeInt(event);
                stream.writeUTF(address == null ? "" : address);
                stream.writeUTF(name == null ? "" : name);
                stream.writeInt(deviceClass);
                stream.writeInt(result);
                stream.flush();
            } catch (IOException error) {
                if (!stopping) update("Không gửi được sự kiện Bluetooth: " + error);
            }
        });
    }
    private void key(int code, boolean down) {
        key(code, down, false);
    }

    private void key(int code, boolean down, boolean physical) {
        if (overlays != null && overlays.key(code, down)) return;
        dispatchKey(code, down, physical ? heldPhysicalKeys : heldVirtualKeys,
                physical ? RuntimeHostProtocol.PHYSICAL_KEY_PRESSED : 1);
    }

    private void dispatchKey(int code, boolean down, Set<Integer> sourceKeys, int command) {
        synchronized (heldKeyLock) {
            if (down) {
                if (!sourceKeys.add(code)) return;
                if (heldKeys.add(code)) {
                    heldKeyPressCommands.put(code, command);
                    send(command, code);
                }
                return;
            }
            if (!sourceKeys.remove(code)
                    || heldPhysicalKeys.contains(code) || heldVirtualKeys.contains(code)
                    || heldAutoKeys.contains(code)
                    || !heldKeys.remove(code)) return;
            Integer pressCommand = heldKeyPressCommands.remove(code);
            int releaseCommand = pressCommand == null ? 2
                    : pressCommand == RuntimeHostProtocol.PHYSICAL_KEY_PRESSED
                            ? RuntimeHostProtocol.PHYSICAL_KEY_RELEASED : 2;
            send(releaseCommand, code);
        }
    }

    private void releaseForegroundHeldKeys() {
        synchronized (heldKeyLock) {
            Set<Integer> foregroundKeys = new HashSet<>(heldPhysicalKeys);
            foregroundKeys.addAll(heldVirtualKeys);
            for (int code : foregroundKeys) {
                if (heldAutoKeys.contains(code)) continue;
                if (!heldKeys.remove(code)) continue;
                Integer pressCommand = heldKeyPressCommands.remove(code);
                int releaseCommand = pressCommand == null ? 2
                        : pressCommand == RuntimeHostProtocol.PHYSICAL_KEY_PRESSED
                                ? RuntimeHostProtocol.PHYSICAL_KEY_RELEASED : 2;
                send(releaseCommand, code);
            }
            heldPhysicalKeys.clear();
            heldVirtualKeys.clear();
        }
        physicalInputEvents.clear();
        physicalInputCounts.clear();
        controllerAxisInputs.clear();
        controllerAxisReleaseTimes.clear();
        suppressedControllerKeyEvents.clear();
    }

    private void releaseAllHeldKeys() {
        synchronized (heldKeyLock) {
            for (int code : new HashSet<>(heldKeys)) {
                Integer pressCommand = heldKeyPressCommands.remove(code);
                int releaseCommand = pressCommand == null ? 2
                        : pressCommand == RuntimeHostProtocol.PHYSICAL_KEY_PRESSED
                                ? RuntimeHostProtocol.PHYSICAL_KEY_RELEASED : 2;
                send(releaseCommand, code);
            }
            heldKeys.clear();
            heldPhysicalKeys.clear();
            heldVirtualKeys.clear();
            heldAutoKeys.clear();
            heldKeyPressCommands.clear();
        }
        physicalInputEvents.clear();
        physicalInputCounts.clear();
        controllerAxisInputs.clear();
        controllerAxisReleaseTimes.clear();
        suppressedControllerKeyEvents.clear();
    }
    private void showNativeScreen(NativeScreen snapshot) {
        if (stopping || isDestroyed()) return;
        if (snapshot.kind == NativeScreen.COMMAND_MENU) {
            // Keep the existing PopupWindow menu, but prime its mirrored blur
            // source before it opens over gameplay.
            boolean gameplayVisible = gamePane.getVisibility() == View.VISIBLE;
            runtimeCommandPopupPriming = gameplayVisible;
            boolean sourcePrimed = gameplayVisible && primeRuntimeGlassFrameSource();
            releaseAllHeldKeys();
            View commandAnchor = leftSoftKeyAnchor != null && leftSoftKeyAnchor.isShown()
                    ? leftSoftKeyAnchor : root;
            showCommandPopupAfterSourceFrame(snapshot, commandAnchor,
                    commandPopupBottomInset(),
                    gameplayVisible, sourcePrimed);
            return;
        }
        pendingCommandPopupGeneration++;
        runtimeCommandPopupPriming = false;
        if (textInputPanel == null && edgeMenu != null)
            edgeMenu.setVisibility(View.VISIBLE);
        overlays.clear();
        boolean nativeMode = snapshot.kind != NativeScreen.FRAMEBUFFER;
        updateNativeGlassVisibility(nativeMode || textInputPanel != null);
        if (nativeMode) {
            if (gamepadControls != null) gamepadControls.cancelActiveTouches();
            releaseAllHeldKeys();
            dismissTextInput();
            gamePane.setVisibility(View.GONE);
            nativeScreen.setVisibility(View.VISIBLE);
            nativeScreen.show(snapshot);
        } else {
            nativeScreen.clear(); nativeScreen.setVisibility(View.GONE);
            gamePane.setVisibility(initialDisplayReady ? View.VISIBLE : View.INVISIBLE);
        }
        applyStatusBarPreference();
        if (root != null) root.requestApplyInsets();
        updateFpsOverlayVisibility();
        updateCanvasLayout();
    }
    private void sendNativeEvent(NativeScreen.Event event) {
        if (commands == null || sender.isShutdown()) return;
        sender.execute(() -> {
            try {
                DataOutputStream stream = commands;
                if (stream == null) return;
                stream.writeByte(11); NativeScreen.writeEvent(stream, event); stream.flush();
            } catch (IOException error) {
                if (!stopping) { update("Không gửi được sự kiện LCDUI: " + error); appendError(error); }
            }
        });
    }
    private void sendAudioEvent(int event, int playerId, long value, String detail) {
        if (debugLogsEnabled) {
            String state;
            switch (event) {
                case AudioProtocol.PREPARED: state = "prepared"; break;
                case AudioProtocol.STARTED: state = "started"; break;
                case AudioProtocol.STOPPED: state = "stopped"; break;
                case AudioProtocol.COMPLETED: state = "completed"; break;
                case AudioProtocol.ERROR: state = "decoder error"; break;
                case AudioProtocol.SEEK_COMPLETE: state = "seek-complete"; break;
                case AudioProtocol.VIDEO_SIZE: state = "video-size"; break;
                default: state = "event-" + event;
            }
            try {
                SessionLog.append(sessionLogRoot(), "[audio] player=" + playerId + " " + state
                        + (value >= 0 ? " duration-us=" + value : "") + (detail == null || detail.isEmpty() ? "" : " " + detail));
            } catch (IOException error) { appendError(error); }
        }
        if (commands == null || sender.isShutdown()) return;
        sender.execute(() -> {
            try {
                DataOutputStream stream = commands;
                if (stream == null) return;
                stream.writeByte(13);
                stream.writeInt(event);
                stream.writeInt(playerId);
                stream.writeLong(value);
                String message = detail == null ? "" : detail;
                if (message.length() > 8192) message = message.substring(0, 8192);
                stream.writeUTF(message);
                stream.flush();
            } catch (IOException error) {
                if (!stopping) update("Không gửi được trạng thái âm thanh: " + error);
            }
        });
    }
    private static String readText(DataInputStream stream) throws IOException {
        int length = stream.readInt();
        if (length < 0 || length > 1048576) throw new IOException("Nội dung nhập quá dài");
        byte[] bytes = new byte[length];
        stream.readFully(bytes);
        return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
    }
    private void sendTextInput(int requestId, String value) {
        if (commands == null || sender.isShutdown()) return;
        sender.execute(() -> {
            try {
                DataOutputStream stream = commands;
                if (stream == null) return;
                stream.writeByte(6);
                stream.writeInt(requestId);
                byte[] bytes = (value == null ? "" : value).getBytes(java.nio.charset.StandardCharsets.UTF_8);
                if (bytes.length > 1048576) throw new IOException("Nội dung nhập quá dài");
                stream.writeInt(bytes.length);
                stream.write(bytes);
                stream.flush();
            } catch (IOException error) { if (!stopping) update("Không gửi được nội dung nhập: " + error); }
        });
    }
    private void sendTextInputResult(int requestId, String value, int commandIndex) {
        if (commands == null || sender.isShutdown()) return;
        sender.execute(() -> {
            try {
                DataOutputStream stream = commands;
                if (stream == null) return;
                stream.writeByte(12);
                stream.writeInt(requestId);
                byte[] bytes = (value == null ? "" : value).getBytes(java.nio.charset.StandardCharsets.UTF_8);
                if (bytes.length > 1048576) throw new IOException("Nội dung nhập quá dài");
                stream.writeInt(bytes.length);
                stream.write(bytes);
                stream.writeInt(commandIndex);
                stream.flush();
            } catch (IOException error) { if (!stopping) update("Không gửi được nội dung nhập: " + error); }
        });
    }
    private void showTextInput(int requestId, String title, String value, int maxSize, int constraints,
            String[] inputCommands, int[] inputCommandTypes, int defaultCommand) {
        runOnUiThread(() -> {
            if (stopping || isFinishing() || isDestroyed()) return;
            dismissTextInput();
            hideGameKeyboard();
            getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            overlays.clear();
            textInputRequestId = requestId;
            if (edgeMenu != null) edgeMenu.setVisibility(View.GONE);
            gamePane.setVisibility(View.GONE);
            nativeScreen.setVisibility(View.GONE);
            updateNativeGlassVisibility(true);
            textInputPanel = new NativeTextInputView(this, title, value, maxSize, constraints,
                    inputCommands, inputCommandTypes, defaultCommand, new NativeTextInputView.Listener() {
                public void submit(String text, int commandIndex) {
                    if (textInputRequestId != requestId) return;
                    sendTextInputResult(requestId, text, commandIndex);
                    dismissTextInput();
                }

                public void cancel() {
                    if (textInputRequestId != requestId) return;
                    sendTextInputCancel(requestId);
                    dismissTextInput();
                }
            }, root);
            textInputPanel.setCommandPopupDimHost(root,
                    (source, amount) -> updateRuntimePopupSystemBarDim(source, amount));
            applyStatusBarPreference();
            FrameLayout.LayoutParams inputParams = new FrameLayout.LayoutParams(-1, -1);
            inputParams.topMargin =
                    Math.max(visibleStatusBarInsetTop, cutoutSafeInsetTop);
            root.addView(textInputPanel, inputParams);
            root.requestApplyInsets();
            updateFpsOverlayVisibility();
            updateCanvasLayout();
        });
    }
    private void dismissTextInput() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            runOnUiThread(this::dismissTextInput);
            return;
        }
        NativeTextInputView panel = textInputPanel;
        if (panel == null) return;
        android.view.inputmethod.InputMethodManager manager =
                (android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
        if (manager != null && panel.getWindowToken() != null)
            manager.hideSoftInputFromWindow(panel.getWindowToken(), 0);
        if (panel.getParent() == root) root.removeView(panel);
        textInputPanel = null;
        updateNativeGlassVisibility(nativeVisible);
        textInputRequestId = -1;
        keyboardRequested = false;
        getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if (edgeMenu != null) edgeMenu.setVisibility(View.VISIBLE);
        if (nativeVisible) {
            nativeScreen.setVisibility(View.VISIBLE);
            gamePane.setVisibility(View.GONE);
        } else {
            gamePane.setVisibility(initialDisplayReady ? View.VISIBLE : View.INVISIBLE);
            nativeScreen.setVisibility(View.GONE);
        }
        applyStatusBarPreference();
        if (root != null) root.requestApplyInsets();
        updateFpsOverlayVisibility();
        updateCanvasLayout();
    }

    private void sendTextInputCancel(int requestId) {
        if (commands == null || sender.isShutdown()) return;
        sender.execute(() -> {
            try {
                DataOutputStream stream = commands;
                if (stream == null) return;
                stream.writeByte(8);
                stream.writeInt(requestId);
                stream.flush();
            } catch (IOException error) {
                if (!stopping) update("Không hủy được nội dung nhập: " + error);
            }
        });
    }
    private int code(KeyEvent event) {
        return PhysicalKeyMapping.codeForEvent(physicalKeyMappings, event);
    }

    private long physicalKeyIdentity(KeyEvent event) {
        return ((long) event.getDeviceId() << 32) | (event.getKeyCode() & 0xffffffffL);
    }

    private void pressPhysicalInput(long identity, int code) {
        if (code == 0 || physicalInputEvents.containsKey(identity)) return;
        physicalInputEvents.put(identity, code);
        int count = physicalInputCounts.getOrDefault(code, 0);
        physicalInputCounts.put(code, count + 1);
        if (count == 0) key(code, true, true);
    }

    private boolean releasePhysicalInput(long identity) {
        Integer code = physicalInputEvents.remove(identity);
        if (code == null) return false;
        int count = physicalInputCounts.getOrDefault(code, 0);
        if (count <= 1) {
            physicalInputCounts.remove(code);
            key(code, false, true);
        } else {
            physicalInputCounts.put(code, count - 1);
        }
        return true;
    }

    private static final int HAT_UP_INPUT = -201;
    private static final int HAT_DOWN_INPUT = -202;
    private static final int HAT_LEFT_INPUT = -203;
    private static final int HAT_RIGHT_INPUT = -204;

    private long controllerAxisIdentity(int deviceId, int inputCode) {
        long input = 0x40000000L + (inputCode & 0x3fffffffL);
        return ((long) deviceId << 32) | input;
    }

    private int targetForControllerAxisInput(int inputCode) {
        switch (inputCode) {
            case HAT_UP_INPUT: return physicalKeyMappings.get(KeyEvent.KEYCODE_DPAD_UP, 0);
            case HAT_DOWN_INPUT:
                return physicalKeyMappings.get(KeyEvent.KEYCODE_DPAD_DOWN, 0);
            case HAT_LEFT_INPUT:
                return physicalKeyMappings.get(KeyEvent.KEYCODE_DPAD_LEFT, 0);
            case HAT_RIGHT_INPUT:
                return physicalKeyMappings.get(KeyEvent.KEYCODE_DPAD_RIGHT, 0);
            default: return physicalKeyMappings.get(inputCode, 0);
        }
    }

    private boolean updateControllerAxisInputs(MotionEvent event) {
        if (event.getActionMasked() != MotionEvent.ACTION_MOVE
                && event.getActionMasked() != MotionEvent.ACTION_CANCEL)
            return false;
        if (!GamepadAxisInput.isGamepadEvent(event)) return false;
        InputDevice device = event.getDevice();
        if (device == null) return false;

        Set<Integer> active = new HashSet<>();
        for (int inputCode : GamepadAxisInput.activeKeyCodes(event))
            active.add(inputCode);
        if (event.getActionMasked() != MotionEvent.ACTION_CANCEL) {
            float hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X);
            float hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y);
            if (hatY <= -0.5f) active.add(HAT_UP_INPUT);
            if (hatY >= 0.5f) active.add(HAT_DOWN_INPUT);
            if (hatX <= -0.5f) active.add(HAT_LEFT_INPUT);
            if (hatX >= 0.5f) active.add(HAT_RIGHT_INPUT);
        }

        int deviceId = device.getId();
        Set<Integer> previous = controllerAxisInputs.get(deviceId);
        if (previous == null) previous = new HashSet<>();
        boolean handled = false;
        for (int inputCode : previous) {
            if (active.contains(inputCode)) continue;
            if (isAnalogStickDirectionInput(inputCode)) {
                controllerAxisReleaseTimes
                        .computeIfAbsent(deviceId, ignored -> new HashMap<>())
                        .put(inputCode, event.getEventTime());
            }
            long identity = controllerAxisIdentity(deviceId, inputCode);
            handled |= releasePhysicalInput(identity);
        }
        for (int inputCode : active) {
            if (previous.contains(inputCode)) continue;
            int target = targetForControllerAxisInput(inputCode);
            if (target == 0) continue;
            long identity = controllerAxisIdentity(deviceId, inputCode);
            pressPhysicalInput(identity, target);
            handled = true;
        }
        if (active.isEmpty()) controllerAxisInputs.remove(deviceId);
        else controllerAxisInputs.put(deviceId, active);
        return handled;
    }

    private boolean isAnalogStickDirectionInput(int inputCode) {
        return inputCode == GamepadAxisInput.LEFT_STICK_UP
                || inputCode == GamepadAxisInput.LEFT_STICK_DOWN
                || inputCode == GamepadAxisInput.LEFT_STICK_LEFT
                || inputCode == GamepadAxisInput.LEFT_STICK_RIGHT
                || inputCode == GamepadAxisInput.RIGHT_STICK_UP
                || inputCode == GamepadAxisInput.RIGHT_STICK_DOWN
                || inputCode == GamepadAxisInput.RIGHT_STICK_LEFT
                || inputCode == GamepadAxisInput.RIGHT_STICK_RIGHT;
    }

    private int analogInputForDpadKey(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP: return GamepadAxisInput.LEFT_STICK_UP;
            case KeyEvent.KEYCODE_DPAD_DOWN: return GamepadAxisInput.LEFT_STICK_DOWN;
            case KeyEvent.KEYCODE_DPAD_LEFT: return GamepadAxisInput.LEFT_STICK_LEFT;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return GamepadAxisInput.LEFT_STICK_RIGHT;
            default: return 0;
        }
    }

    private int rightAnalogInputForDpadKey(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP: return GamepadAxisInput.RIGHT_STICK_UP;
            case KeyEvent.KEYCODE_DPAD_DOWN: return GamepadAxisInput.RIGHT_STICK_DOWN;
            case KeyEvent.KEYCODE_DPAD_LEFT: return GamepadAxisInput.RIGHT_STICK_LEFT;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return GamepadAxisInput.RIGHT_STICK_RIGHT;
            default: return 0;
        }
    }

    private int movementTargetForDpadKey(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP: return PhysicalKeyMapping.UP;
            case KeyEvent.KEYCODE_DPAD_DOWN: return PhysicalKeyMapping.DOWN;
            case KeyEvent.KEYCODE_DPAD_LEFT: return PhysicalKeyMapping.LEFT;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return PhysicalKeyMapping.RIGHT;
            default: return 0;
        }
    }

    private int keypadTargetForDpadKey(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP: return '2';
            case KeyEvent.KEYCODE_DPAD_DOWN: return '8';
            case KeyEvent.KEYCODE_DPAD_LEFT: return '4';
            case KeyEvent.KEYCODE_DPAD_RIGHT: return '6';
            default: return 0;
        }
    }

    private boolean shouldSuppressAnalogDpadDuplicate(KeyEvent event) {
        if (!BuildConfig.SUPPRESS_ANALOG_DPAD_DUPLICATES
                || event == null || event.getDevice() == null) return false;
        InputDevice device = event.getDevice();
        if (device.getId() < 0) return false;
        boolean controllerKey = event.isFromSource(InputDevice.SOURCE_GAMEPAD)
                || event.isFromSource(InputDevice.SOURCE_DPAD)
                || (device.getSources() & InputDevice.SOURCE_CLASS_JOYSTICK)
                        == InputDevice.SOURCE_CLASS_JOYSTICK;
        if (!controllerKey) return false;

        int movementTarget = movementTargetForDpadKey(event.getKeyCode());
        int keypadTarget = keypadTargetForDpadKey(event.getKeyCode());
        int dpadTarget = physicalKeyMappings.get(event.getKeyCode(), 0);
        Set<Integer> active = controllerAxisInputs.get(device.getId());
        int leftStickInput = analogInputForDpadKey(event.getKeyCode());
        int rightStickInput = rightAnalogInputForDpadKey(event.getKeyCode());
        Map<Integer, Long> releaseTimes =
                controllerAxisReleaseTimes.get(device.getId());
        return isConflictingAnalogDpadPair(
                        dpadTarget, leftStickInput, movementTarget, keypadTarget,
                        active, releaseTimes, event.getEventTime())
                || isConflictingAnalogDpadPair(
                        dpadTarget, rightStickInput, movementTarget, keypadTarget,
                        active, releaseTimes, event.getEventTime());
    }

    private boolean isConflictingAnalogDpadPair(
            int dpadTarget,
            int analogInput,
            int movementTarget,
            int keypadTarget,
            Set<Integer> active,
            Map<Integer, Long> releaseTimes,
            long eventTime) {
        if (movementTarget == 0 || keypadTarget == 0 || analogInput == 0) return false;
        int analogTarget = physicalKeyMappings.get(analogInput, 0);
        boolean analogActive = active != null && active.contains(analogInput);
        Long releasedAt = releaseTimes == null ? null : releaseTimes.get(analogInput);
        return AnalogDpadDuplicatePolicy.shouldSuppress(
                dpadTarget, analogTarget, movementTarget, keypadTarget,
                analogActive,
                releasedAt == null ? Long.MIN_VALUE : releasedAt,
                eventTime);
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if (!nativeVisible && gameSettings != null
                && GamepadAxisInput.isGamepadEvent(event)
                && (event.getActionMasked() == MotionEvent.ACTION_MOVE
                        || event.getActionMasked() == MotionEvent.ACTION_CANCEL)) {
            InputDevice device = event.getDevice();
            Set<Integer> before = device == null ? new HashSet<>()
                    : new HashSet<>(controllerAxisInputs.getOrDefault(
                            device.getId(), Collections.emptySet()));
            boolean handled = updateControllerAxisInputs(event);
            Set<Integer> after = device == null ? Collections.emptySet()
                    : new HashSet<>(controllerAxisInputs.getOrDefault(
                            device.getId(), Collections.emptySet()));
            recordControllerMotionTrace(event, before, after, handled);
            if (handled) return true;
        }
        return super.dispatchGenericMotionEvent(event);
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (nativeVisible) return super.onKeyDown(keyCode, event);
        long identity = physicalKeyIdentity(event);
        boolean alreadySuppressed = suppressedControllerKeyEvents.contains(identity);
        boolean suppress = !alreadySuppressed && shouldSuppressAnalogDpadDuplicate(event);
        int mappedCode = code(event);
        recordControllerKeyTrace(event, "down", alreadySuppressed || suppress, mappedCode);
        if (alreadySuppressed) return true;
        if (suppress) {
            suppressedControllerKeyEvents.add(identity);
            return true;
        }
        if (physicalInputEvents.containsKey(identity)) return true;
        if (mappedCode == 0) return super.onKeyDown(keyCode, event);
        pressPhysicalInput(identity, mappedCode);
        return true;
    }

    @Override public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (nativeVisible) return super.onKeyUp(keyCode, event);
        long identity = physicalKeyIdentity(event);
        boolean wasSuppressed = suppressedControllerKeyEvents.contains(identity);
        recordControllerKeyTrace(event, "up", wasSuppressed, code(event));
        if (suppressedControllerKeyEvents.remove(identity)) return true;
        return releasePhysicalInput(identity)
                || super.onKeyUp(keyCode, event);
    }
    @Override protected void onResume() {
        super.onResume();
        activityResumed = true;
        for (RuntimeGlassSurface surface : runtimeGlassSurfaces)
            surface.setBlurAutoUpdate(shouldUpdateRuntimeGlassSurface(surface));
        if (memoryEditorDialog != null) memoryEditorDialog.onActivityResume();
        sessionOverviewOpening = false;
        sessionOverviewLaunched = false;
        sessionOverviewTimeout = null;
        if (autoClickHiddenForOverview && autoClickOverlay != null) {
            autoClickHiddenForOverview = false;
            autoClickOverlay.setVisibility(View.VISIBLE);
        }
        backgroundTransitionPending = false;
        sessionVisible = !stopping;
        PowerManager powerManager =
                (PowerManager) getSystemService(Context.POWER_SERVICE);
        screenInteractive = powerManager == null || powerManager.isInteractive();
        updateAudioOutput();
        updateRendererVisibility();
        if (sessionId != null && !stopping) {
            try {
                RuntimeSessionStore.setForeground(this, sessionId);
                backgroundAudioOwner = true;
                RuntimeSessionStore.publishAudioOwner(this, sessionId);
                RuntimeSessionStore.updateProcessId(
                        this, sessionId, android.os.Process.myPid(), getClass().getName());
            } catch (IOException error) {
                android.util.Log.e("J2MEX", "Cannot update active runtime session", error);
            }
        }
        if (keepGameInBackground && !stopping) {
            cancelPendingBackgroundServiceStop();
            if (runtimeLaunchStarted) startBackgroundServiceIfEnabled();
        } else {
            scheduleBackgroundServiceStop();
        }
        AppUpdateManager.resumePendingInstall(this);
        if (textInputPanel == null) hideGameKeyboard();
        if (screen instanceof ShaderFrameView) ((ShaderFrameView)screen).onResume();
        if (displayManager != null && !displayListenerRegistered) {
            displayManager.registerDisplayListener(displayListener, new Handler(Looper.getMainLooper()));
            displayListenerRegistered = true;
        }
        updateDisplayRefreshRate();
        recordRuntimeState("onResume");
    }
    @Override protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(runtimeScreenStateReceiver, filter,
                        Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(runtimeScreenStateReceiver, filter);
            }
            screenStateReceiverRegistered = true;
        } catch (RuntimeException error) {
            android.util.Log.w("J2MEX",
                    "Could not observe screen state for canvas rendering", error);
        }
        PowerManager powerManager =
                (PowerManager) getSystemService(Context.POWER_SERVICE);
        screenInteractive = powerManager == null || powerManager.isInteractive();
        updateRendererVisibility();
        updateAudioOutput();
    }

    private void updateRendererVisibility() {
        boolean visible = sessionVisible && screenInteractive && !stopping;
        if (runtimeLaunchStarted && !runtimeHostExited)
            send(RuntimeHostProtocol.SET_RENDERING_ENABLED, visible ? 1 : 0);
    }

    private void updateAudioOutput() {
        if (audio == null) return;
        boolean enabled = !stopping
                && (sessionVisible || keepGameInBackground && backgroundAudioOwner);
        audio.setOutputEnabled(enabled);
    }

    private void registerAudioOwnerReceiver() {
        IntentFilter filter = new IntentFilter(RuntimeSessionStore.ACTION_AUDIO_OWNER_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(audioOwnerReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(audioOwnerReceiver, filter);
        }
        audioOwnerReceiverRegistered = true;
    }

    private void registerHeapQueryReceiver() {
        IntentFilter filter = new IntentFilter(RuntimeSessionStore.ACTION_HOTSPOT_MEMORY_QUERY);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(heapQueryReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(heapQueryReceiver, filter);
        }
        heapQueryReceiverRegistered = true;
    }

    private void registerBackgroundActivityReceiver() {
        IntentFilter filter =
                new IntentFilter(AppPreferences.ACTION_BACKGROUND_ACTIVITY_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(backgroundActivityReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(backgroundActivityReceiver, filter);
        }
        backgroundActivityReceiverRegistered = true;
    }

    private void registerVibrationSettingsReceiver() {
        IntentFilter filter =
                new IntentFilter(AppPreferences.ACTION_VIBRATION_SETTING_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(vibrationSettingsReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(vibrationSettingsReceiver, filter);
        }
        vibrationSettingsReceiverRegistered = true;
    }

    private void registerWallpaperAppearanceReceiver() {
        IntentFilter filter =
                new IntentFilter(AppPreferences.ACTION_WALLPAPER_APPEARANCE_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(wallpaperAppearanceReceiver, filter,
                    Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(wallpaperAppearanceReceiver, filter);
        }
        wallpaperAppearanceReceiverRegistered = true;
    }

    private void applyVibrationSetting(boolean enabled) {
        vibrationEnabled = enabled;
        if (vibrationController != null) vibrationController.setEnabled(enabled);
    }

    @Override protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        if (shouldKeepRuntimeInBackground()) {
            backgroundTransitionPending = true;
            startBackgroundServiceIfEnabled();
        }
    }
    @Override public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        configureDisplayCutoutWindow();
        applyStatusBarPreference();
        if (root != null) {
            pendingViewportOrientation = configuration.orientation;
            root.requestApplyInsets();
            root.requestLayout();
            updateCanvasLayout();
            root.post(() -> {
                updateCanvasLayout();
                if (edgeMenu != null) edgeMenu.refreshForCurrentViewport();
                resizeResponsiveDialogs();
                // An open keyboard keeps the previous orientation until input restarts.
                View focused = getCurrentFocus();
                InputMethodManager inputManager =
                        (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (focused instanceof EditText && focused != keyboardInput
                        && inputManager != null) inputManager.restartInput(focused);
                root.postOnAnimation(() -> {
                    if (overlays == null) return;
                    View commandAnchor = leftSoftKeyAnchor != null
                            && leftSoftKeyAnchor.isShown() ? leftSoftKeyAnchor : root;
                    overlays.refreshForCurrentViewport(commandAnchor,
                            commandPopupBottomInset(),
                            gamePane.getVisibility() == View.VISIBLE,
                            Math.max(cutoutSafeInsetLeft, navigationBarInsetLeft));
                    if (nativeScreen != null)
                        nativeScreen.refreshCommandMenuForCurrentViewport();
                });
            });
        }
    }
    @Override protected void onPause() {
        recordRuntimeState("onPause");
        activityResumed = false;
        for (RuntimeGlassSurface surface : runtimeGlassSurfaces)
            surface.setBlurAutoUpdate(false);
        if (memoryEditorDialog != null) memoryEditorDialog.onActivityPause();
        sessionVisible = false;
        updateAudioOutput();
        updateRendererVisibility();
        // Retry after the activity begins pausing: the first foreground-service request can
        // race the launcher/Recents transition on some Android builds.
        if (backgroundTransitionPending && shouldKeepRuntimeInBackground())
            startBackgroundServiceIfEnabled();
        if (textInputPanel == null) hideGameKeyboard();
        if (screen instanceof ShaderFrameView) ((ShaderFrameView)screen).onPause();
        if (gamepadControls != null) gamepadControls.cancelActiveTouches();
        if (!shouldKeepRuntimeInBackground()) stopAutoClick();
        else if (autoClickOverlay != null
                && autoClickOverlay.getVisibility() == View.VISIBLE) {
            autoClickHiddenForOverview = true;
            autoClickOverlay.setVisibility(View.GONE);
        }
        userTouchingCanvas = false;
        if (displayManager != null && displayListenerRegistered) {
            displayManager.unregisterDisplayListener(displayListener);
            displayListenerRegistered = false;
        }
        releaseForegroundHeldKeys();
        super.onPause();
    }

    @Override protected void onStop() {
        recordRuntimeState("onStop");
        if (screenStateReceiverRegistered) {
            try {
                unregisterReceiver(runtimeScreenStateReceiver);
            } catch (RuntimeException error) {
                android.util.Log.w("J2MEX", "Could not unregister runtime screen listener", error);
            }
            screenStateReceiverRegistered = false;
        }
        super.onStop();
    }

    @Override public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        appendSessionLog("[memory-pressure] level=" + level);
        if (level >= TRIM_MEMORY_RUNNING_LOW) recordRuntimeState("trim-memory-" + level);
    }

    @Override public void onLowMemory() {
        super.onLowMemory();
        recordRuntimeState("onLowMemory");
    }

    private boolean shouldKeepRuntimeInBackground() {
        return keepGameInBackground && runtimeLaunchStarted && !stopping
                && !isFinishing() && !isDestroyed();
    }

    private void startBackgroundServiceIfEnabled() {
        if (!shouldKeepRuntimeInBackground()) return;
        cancelPendingBackgroundServiceStop();
        RuntimeSessionStore.Session session =
                RuntimeSessionStore.find(this, sessionId);
        if (!BackgroundGameService.start(this, session)
                && Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            android.util.Log.w("J2MEX",
                    "Background mode is enabled, but notification permission is not granted.");
        }
    }

    private void cancelPendingBackgroundServiceStop() {
        if (pendingBackgroundServiceStop == null) return;
        backgroundServiceHandler.removeCallbacks(pendingBackgroundServiceStop);
        pendingBackgroundServiceStop = null;
    }

    private void scheduleBackgroundServiceStop() {
        cancelPendingBackgroundServiceStop();
        pendingBackgroundServiceStop = () -> {
            pendingBackgroundServiceStop = null;
            if (!backgroundTransitionPending && !isFinishing() && !isDestroyed())
                BackgroundGameService.stop(this, sessionSlot);
        };
        backgroundServiceHandler.postDelayed(pendingBackgroundServiceStop, 500);
    }
    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            applyStatusBarPreference();
            if (keyboardInput != null && textInputPanel == null && !keyboardRequested) {
                hideGameKeyboard();
            }
        }
    }
    private void openSessionManager() {
        if (sessionOverviewOpening) return;
        sessionOverviewOpening = true;
        // Keep the automation alive for this session, but hide its button from the preview.
        if (autoClickOverlay != null && autoClickOverlay.getVisibility() == View.VISIBLE) {
            autoClickHiddenForOverview = true;
            autoClickOverlay.setVisibility(View.GONE);
        }
        if (edgeMenu != null) {
            edgeMenu.closeMenu();
            edgeMenu.setVisibility(View.GONE);
        }
        if (sessionId != null) RuntimeSessionPreviewStore.delete(this, sessionId);
        captureSessionCanvasPreview();
    }

    private void captureSessionCanvasPreview() {
        if (nativeVisible || !initialDisplayReady || screenView == null
                || screen == null || sessionId == null
                || screenView.getWidth() <= 0 || screenView.getHeight() <= 0) {
            launchSessionOverview();
            return;
        }

        RectF canvasBounds = new RectF();
        if (!screen.getCanvasBounds(canvasBounds)) {
            launchSessionOverview();
            return;
        }
        int sourceWidth = screenView.getWidth();
        int sourceHeight = screenView.getHeight();
        int left = Math.max(0, (int) Math.floor(canvasBounds.left));
        int top = Math.max(0, (int) Math.floor(canvasBounds.top));
        int right = Math.min(sourceWidth, (int) Math.ceil(canvasBounds.right));
        int bottom = Math.min(sourceHeight, (int) Math.ceil(canvasBounds.bottom));
        if (right <= left || bottom <= top) {
            launchSessionOverview();
            return;
        }
        Rect sourceRect = new Rect(left, top, right, bottom);
        float scale = Math.min(1f, 900f / Math.max(sourceRect.width(), sourceRect.height()));
        int previewWidth = Math.max(1, Math.round(sourceRect.width() * scale));
        int previewHeight = Math.max(1, Math.round(sourceRect.height() * scale));
        final Bitmap bitmap;
        try {
            bitmap = Bitmap.createBitmap(previewWidth, previewHeight, Bitmap.Config.ARGB_8888);
        } catch (OutOfMemoryError error) {
            android.util.Log.w("J2MEX", "Not enough memory for task preview", error);
            launchSessionOverview();
            return;
        }

        sessionOverviewTimeout = this::launchSessionOverview;
        backgroundServiceHandler.postDelayed(sessionOverviewTimeout, 500);
        if (screenView instanceof SurfaceView) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                bitmap.recycle();
                launchSessionOverview();
                return;
            }
            android.view.Surface surface =
                    ((SurfaceView) screenView).getHolder().getSurface();
            if (surface == null || !surface.isValid()) {
                bitmap.recycle();
                launchSessionOverview();
                return;
            }
            // This surface contains the final filtered output; no intermediate shader target is read.
            PixelCopy.request(surface, sourceRect, bitmap, result -> {
                if (result != PixelCopy.SUCCESS) {
                    bitmap.recycle();
                    android.util.Log.w("J2MEX",
                            "Canvas preview capture failed: " + result);
                    launchSessionOverview();
                    return;
                }
                saveSessionCanvasPreview(bitmap);
            }, new Handler(Looper.getMainLooper()));
            return;
        }

        Canvas captureCanvas = new Canvas(bitmap);
        captureCanvas.scale(scale, scale);
        captureCanvas.translate(-sourceRect.left, -sourceRect.top);
        screenView.draw(captureCanvas);
        saveSessionCanvasPreview(bitmap);
    }

    private void saveSessionCanvasPreview(Bitmap bitmap) {
        String capturedSessionId = sessionId;
        Thread writer = new Thread(() -> {
            RuntimeSessionPreviewStore.save(this, capturedSessionId, bitmap);
            bitmap.recycle();
            runOnUiThread(this::launchSessionOverview);
        }, "SessionPreviewWriter");
        writer.setDaemon(true);
        writer.start();
    }

    private void launchSessionOverview() {
        if (sessionOverviewLaunched) return;
        sessionOverviewLaunched = true;
        if (sessionOverviewTimeout != null) {
            backgroundServiceHandler.removeCallbacks(sessionOverviewTimeout);
            sessionOverviewTimeout = null;
        }
        Intent intent = new Intent(this, SessionOverviewActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (sessionId != null)
            intent.putExtra(RuntimeSessionStore.EXTRA_SESSION_ID, sessionId);
        if (BuildConfig.DIAGNOSTIC_BUILD) {
            J2MEXApplication.record("[task-route] launch SessionOverviewActivity"
                    + " from=" + getClass().getSimpleName()
                    + " taskId=" + getTaskId()
                    + " taskRoot=" + isTaskRoot()
                    + " session=" + sessionId
                    + " flags=0x" + Integer.toHexString(intent.getFlags()));
        }
        startActivity(intent);
    }

    private void confirmStopGame() {
        if (stopping) return;
        RuntimePopup dialog = createEdgeMenuPopup();
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.PANEL_TOP_PADDING_DP),
                dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.PANEL_BOTTOM_PADDING_DP));
        panel.setBackground(roundDrawable(EDGE_PANEL_COLOR, dp(24),
                Color.TRANSPARENT));

        TextView title = runtimeSettingsText("Thoát game?", 18, UI_TEXT);
        styleRuntimePopupTitle(title);
        panel.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView message = runtimeSettingsText(
                "Bạn có chắc chắn muốn thoát khỏi game hiện tại không?",
                AppPopupDimensions.POPUP_DESCRIPTION_TEXT_SIZE_SP, UI_MUTED);
        addRuntimePopupDescription(panel, message);

        TextView cancel = dialogAction(AppLocalization.text(this, "Hủy"));
        TextView confirm = primaryDialogAction(AppLocalization.text(this, "Thoát"));
        cancel.setTextColor(UI_MUTED);
        confirm.setTextColor(UI_ACCENT);
        addEdgeSwipePopupFooter(panel, null, cancel, confirm);

        dialog.setContentView(panel);
        dialog.setCancelable(true);
        dialog.setDimAmount(frostedGlassActive
                ? RUNTIME_POPUP_DIM_AMOUNT : 0.58f);
        showRuntimeDialog(dialog);
        registerResponsiveDialog(dialog,
                () -> setDialogWindowSize(dialog,
                        AppPopupDimensions.RUNTIME_DIALOG_SIDE_MARGIN_DP,
                        AppPopupDimensions.WIDE_DIALOG_MAX_WIDTH_DP,
                        ViewGroup.LayoutParams.WRAP_CONTENT),
                null);
        cancel.setOnClickListener(view -> dialog.dismiss());
        confirm.setOnClickListener(view -> {
            dialog.dismiss();
            stopGame();
        });
    }

    private void stopGame() {
        if (stopping) return;
        appendSessionLog("[runtime-stop] user-confirmed at=" + System.currentTimeMillis());
        send(9); stopping = true; update("Đang dừng MIDlet…");
        new Handler(Looper.getMainLooper()).postDelayed(this::finish, 350);
    }
    @Override public void onBackPressed() {
        if (textInputPanel != null) {
            textInputPanel.handleSystemBack();
            return;
        }
        if (edgeMenu != null) {
            edgeMenu.toggleMenu();
            return;
        }
        super.onBackPressed();
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (AppUpdateManager.isInstallPermissionRequest(request)) {
            AppUpdateManager.resumePendingInstall(this);
            return;
        }
        if (request == REQUEST_BT_ENABLE) {
            BluetoothAdapter adapter = bluetoothAdapter();
            if (result == RESULT_OK && adapter != null && adapter.isEnabled())
                continueBluetoothRequest();
            else finishBluetoothRequest(false, "Bluetooth was not enabled");
            return;
        }
        if (request == REQUEST_BT_DISCOVERABLE) {
            boolean accepted = result != RESULT_CANCELED;
            if (accepted) {
                int duration = result > 0
                        ? Math.min(DEFAULT_DISCOVERABLE_SECONDS, result)
                        : DEFAULT_DISCOVERABLE_SECONDS;
                discoverabilityGrantedUntil = SystemClock.elapsedRealtime() + duration * 1000L;
                appendBluetoothLog("system discoverability consent accepted; result=" + result
                        + "; cachedSeconds=" + duration);
            } else {
                discoverabilityDeclinedForSession = true;
                appendBluetoothLog("system discoverability consent declined; suppressing retries this session");
            }
            finishBluetoothRequest(accepted,
                    accepted ? "" : "Bluetooth discoverability was declined");
            return;
        }
        if (request == HostFiles.EXPORT_LOG && result == RESULT_OK && data != null && data.getData() != null) {
            try {
                flushAndWaitForControllerInputTrace();
                HostFiles.exportLog(this, data.getData());
                update("Đã lưu log.");
            }
            catch (IOException error) { update("Không xuất được log: " + error); }
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_BACKGROUND_NOTIFICATIONS) {
            chooseMidletThenLaunch();
            return;
        }
        if (requestCode == REQUEST_BACKGROUND_SETTINGS_NOTIFICATIONS) {
            if (keepGameInBackground
                    && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                            == PackageManager.PERMISSION_GRANTED) {
                startBackgroundServiceIfEnabled();
            }
            return;
        }
        if (requestCode != REQUEST_BT_PERMISSIONS) return;
        boolean granted = grantResults.length > 0;
        for (int result : grantResults) granted &= result == PackageManager.PERMISSION_GRANTED;
        appendBluetoothLog("runtime permission result granted=" + granted
                + " permissions=" + java.util.Arrays.toString(permissions));
        if (granted) continueBluetoothRequest();
        else finishBluetoothRequest(false, "Bluetooth permission was declined");
    }
    @Override protected void onDestroy() {
        backgroundServiceHandler.removeCallbacks(memoryDiagnosticsRunnable);
        stopAutoClick();
        if (autoClickThread != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2)
                autoClickThread.quitSafely();
            else
                autoClickThread.quit();
            autoClickThread = null;
            autoClickHandler = null;
        }
        recordRuntimeState("onDestroy");
        flushAndWaitForControllerInputTrace();
        controllerInputLogWriter.shutdown();
        restoreDiagnosticCrashHandler();
        if (gameplayBackdropView != null) gameplayBackdropView.clear();
        gameplayBackdropWorker.shutdownNow();
        if (audioOwnerReceiverRegistered) {
            try {
                unregisterReceiver(audioOwnerReceiver);
            } catch (RuntimeException error) {
                android.util.Log.w("J2MEX", "Could not unregister audio-owner listener", error);
            }
            audioOwnerReceiverRegistered = false;
        }
        if (heapQueryReceiverRegistered) {
            try {
                unregisterReceiver(heapQueryReceiver);
            } catch (RuntimeException error) {
                android.util.Log.w("J2MEX", "Could not unregister heap-query listener", error);
            }
            heapQueryReceiverRegistered = false;
        }
        if (backgroundActivityReceiverRegistered) {
            try {
                unregisterReceiver(backgroundActivityReceiver);
            } catch (RuntimeException error) {
                android.util.Log.w("J2MEX",
                        "Could not unregister background-setting listener", error);
            }
            backgroundActivityReceiverRegistered = false;
        }
        if (vibrationSettingsReceiverRegistered) {
            try {
                unregisterReceiver(vibrationSettingsReceiver);
            } catch (RuntimeException error) {
                android.util.Log.w("J2MEX",
                        "Could not unregister vibration-setting listener", error);
            }
            vibrationSettingsReceiverRegistered = false;
        }
        if (wallpaperAppearanceReceiverRegistered) {
            try {
                unregisterReceiver(wallpaperAppearanceReceiver);
            } catch (RuntimeException error) {
                android.util.Log.w("J2MEX",
                        "Could not unregister wallpaper-appearance listener", error);
            }
            wallpaperAppearanceReceiverRegistered = false;
        }
        super.onDestroy();
        if (overlays != null) overlays.clear();
        if (videoOutput != null) videoOutput.close();
        if (audio != null) audio.close();
        if (isFinishing()) {
            if (!runtimeHostExited) {
                SessionLog.markRuntimeEnded(sessionLogRoot(), android.os.Process.myPid(),
                        "activity-finishing");
            }
            try {
                SessionLog.promote(sessionLogRoot(), getFilesDir());
            } catch (IOException error) {
                android.util.Log.w("J2MEX", "Cannot promote latest runtime log", error);
            }
            RuntimeSessionStore.remove(this, sessionId);
            backgroundTransitionPending = false;
            cancelPendingBackgroundServiceStop();
            BackgroundGameService.stop(this, sessionSlot);
            stopping = true; commands = null; sender.shutdownNow();
            unregisterBluetoothDiscoveryReceiver();
            unregisterBluetoothUuidReceiver();
            activeBluetoothRequest = null;
            bluetoothQueue.clear();
            bluetoothWorkers.shutdownNow();
            for (BluetoothSocket bluetoothSocket : bluetoothSockets.values()) {
                try { bluetoothSocket.close(); } catch (IOException ignored) { }
            }
            bluetoothSockets.clear();
            for (BluetoothServerSocket bluetoothServer : bluetoothServers.values()) {
                try { bluetoothServer.close(); } catch (IOException ignored) { }
            }
            bluetoothServers.clear();
            try {
                if (socket != null) socket.close();
                if (server != null) server.close();
                if (fontServer != null) fontServer.close();
            } catch (IOException ignored) { }
            android.os.Process.killProcess(android.os.Process.myPid());
        }
    }
}
