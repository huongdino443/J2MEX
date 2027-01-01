package org.recompile.freej2me.lite;

import android.app.Activity;
import android.app.ActivityManager;
import android.Manifest;
import android.content.Intent;
import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.InputType;
import android.text.Layout;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextWatcher;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ForegroundColorSpan;
import android.text.util.Linkify;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewPropertyAnimator;
import android.view.ViewOutlineProvider;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.EditText;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import eightbitlab.com.blurview.BlurTarget;
import eightbitlab.com.blurview.BlurView;
import eightbitlab.com.blurview.BlurViewFacade;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.recompile.freej2me.lite.nativeui.NativeTextFieldStyle;

    public final class MainActivity extends LocalizedActivity {
    private static MainActivity activeInstance;
    private static final int PICK_FILE_MANAGER = 73;
    private static final int REQUEST_STORAGE_PERMISSION = 74;
    private static final int REQUEST_ALL_FILES_SETTINGS = 75;
    private static final int REQUEST_GAME_SETTINGS = 76;
    private static final int PICK_STORAGE_FOLDER = 77;
    private static final int REQUEST_POST_NOTIFICATIONS = 78;
    private static final int PICK_LAUNCHER_WALLPAPER = 79;
    private static final int PICK_MIDI_SOUNDFONT = 80;
    private static final int REQUEST_SETTINGS_PROFILE = 81;
    private static final String STATE_PENDING_EXTERNAL_GAME_URI =
            "main.pendingExternalGameUri";
    private static final String EXTRA_EXTERNAL_GAME_OPEN_HANDLED =
            "org.recompile.freej2me.lite.EXTRA_EXTERNAL_GAME_OPEN_HANDLED";
    private static final String LAUNCHER_STATE_PREFS = "j2mex_launcher_state";
    private static final String PREF_RETURN_HOME_AFTER_OVERVIEW =
            "return_home_after_task_overview";
    private static final int TAB_HOME = 0;
    private static final int TAB_COLLECTION = 1;
    private static final int TAB_ADD = 2;
    private static final int TAB_SEARCH = 3;
    private static final int TAB_MORE = 4;
    private static final int GAME_GRID_BOTTOM_PADDING_DP = 80;
    private static final int CENTERED_LANDSCAPE_BOTTOM_PADDING_DP = 56;
    private static final int OTHER_CONTENT_BOTTOM_PADDING_DP = GAME_GRID_BOTTOM_PADDING_DP;
    private static final int PORTRAIT_CONTENT_BOTTOM_PADDING_DP = 72;
    private static final int COLLECTION_CARD_TOP_GAP_DP = 8;
    private static final int COLLECTION_CARD_BOTTOM_GAP_DP = 8;
    private static final int NAVIGATION_BAR_BASE_BOTTOM_MARGIN_DP = 8;
    private static final int NAVIGATION_BAR_HEIGHT_DP = 64;
    private static final int PORTRAIT_NAVIGATION_BAR_HEIGHT_DP = 56;
    private static final int PORTRAIT_NAVIGATION_TOP_SHADOW_DP = 8;
    private static final int NAVIGATION_HIDE_EXTRA_DP = 24;
    private static final int LAUNCHER_BACKDROP_DIM_COLOR = 0x1A000000;
    private static final int MIN_FROSTED_GLASS_API = Build.VERSION_CODES.LOLLIPOP;
    private static final long NAVIGATION_HIDE_DURATION_MS = 190L;
    private static final long NAVIGATION_SHOW_DURATION_MS = 210L;

    private static final int COLOR_BACKGROUND = Color.rgb(14, 24, 38);
    private static final int COLOR_MORE_CARD_SOLID = Color.rgb(23, 34, 53);
    private static final float MORE_ROW_TEXT_WEIGHT = 0.75f;
    private static final float MORE_ROW_ACTION_WEIGHT = 0.25f;
    private static final int COLOR_SURFACE = Color.rgb(25, 36, 52);
    private static final int COLOR_COLLECTION_INPUT_FOCUSED = COLOR_MORE_CARD_SOLID;
    private static final int COLOR_SURFACE_SELECTED = Color.rgb(43, 53, 72);
    private static final int COLOR_NAVIGATION_SELECTED = Color.rgb(52, 62, 80);
    private static final int COLOR_TEXT = Color.rgb(232, 239, 247);
    private static final int COLOR_MUTED = 0x80FFFFFF;
    private static final int COLOR_CONTROL_MUTED = Color.rgb(157, 170, 187);
    private static final int COLOR_DESCRIPTION = 0x80FFFFFF;
    private static final int COLOR_DISABLED_DESCRIPTION = 0x66FFFFFF;
    private static final int COLOR_ACCENT = Color.rgb(185, 195, 255);
    private static final int NAVIGATION_BAR_COLOR = COLOR_MORE_CARD_SOLID;
    private static final int NAVIGATION_BAR_STROKE = 0x463D4A5E;

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final ExecutorService libraryWorker = Executors.newSingleThreadExecutor(
            task -> new Thread(task, "GameLibraryRefresh"));
    private final ExecutorService wallpaperWorker = Executors.newSingleThreadExecutor();
    private final ArrayList<GameLibrary.Game> games = new ArrayList<>();
    private final HashMap<String, GameLibrary.Game> pendingImportedGames = new HashMap<>();
    private final ArrayList<GameCollectionStore.Collection> collections = new ArrayList<>();
    private final HashMap<String, GameDataTransfer.Summary> gameDataSummaries =
            new HashMap<>();
    private final ArrayList<BlurView> headerGlassViews = new ArrayList<>();
    private final ArrayList<BlurViewFacade> headerGlassControllers = new ArrayList<>();
    private final ArrayList<MoreGlassCard> moreGlassCards = new ArrayList<>();
    private final ArrayList<BlurViewFacade> collectionGlassControllers = new ArrayList<>();
    private final ArrayList<BlurViewFacade> activePopupInnerGlassControllers =
            new ArrayList<>();
    private LinearLayout root;
    private LinearLayout header;
    private LinearLayout contentColumn;
    private FrameLayout contentStage;
    private ScrollView contentScroll;
    private HeaderFadeMaskFrameLayout contentFadeContainer;
    private BlurTarget contentBlurTarget;
    private BlurTarget popupBlurTarget;
    private BlurTarget glassBackdropTarget;
    private BlurTarget navigationBackdropTarget;
    private LauncherWallpaperView launcherWallpaperView;
    private View glassBackdropDimmer;
    private GridLayout gameGrid;
    private EditText searchField;
    private ProgressBar progress;
    private TextView homeTitle;
    private View sortButton;
    private View viewModeButton;
    private View latestLogExportRow;
    private TextView updateDescription;
    private TextView updateAction;
    private AppUpdateManager.Release availableUpdate;
    private AppUpdateManager.Release pendingAutomaticUpdate;
    private boolean checkingForUpdate;
    private boolean automaticUpdateCheckRunning;
    private boolean activityResumed;
    private View multitaskHomeButton;
    private TextView multitaskHomeBadge;
    private View navigationGlow;
    private View navigationFooterTopShadow;
    private View navigationFooter;
    private FrameLayout navigationBar;
    private BlurView navigationGlassView;
    private BlurViewFacade navigationGlassController;
    private NavigationGlassEdgeView navigationGlassEdge;
    private LinearLayout navigationItemsRow;
    private View navigationIndicator;
    private PopupWindow activeStyledPopup;
    private final Map<PopupWindow, Runnable> popupDismissCallbacks = new IdentityHashMap<>();
    private PopupWindow activeAnchoredPopup;
    private View activePopupDim;
    private BlurView activePopupGlass;
    private View activePopupPanel;
    private ScrollView activePopupScrollView;
    private int activePopupPortraitScrollCapDp;
    private android.view.ViewTreeObserver activeInputPopupObserver;
    private android.view.ViewTreeObserver.OnGlobalLayoutListener activeInputPopupLayoutListener;
    private int activeInputPopupYOffset;
    private final View[] navigationItems = new View[5];
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean busy;
    private String pendingMidiSoundBankMigrationPath;
    private volatile boolean runtimeReady;
    private boolean libraryScanComplete;
    private boolean skipNextResumeLibraryRefresh;
    private boolean hasBeenResumed;
    private boolean alphabetical;
    private boolean homeListMode;
    private int currentScreen = TAB_HOME;
    private int homeScrollY;
    private int collectionScrollY;
    private int searchScrollY;
    private int moreScrollY;
    private int lastDiagnosticCollectionScrollBucket = Integer.MIN_VALUE;
    private int activeNavigationTab = TAB_HOME;
    private float lastScrollTouchY;
    private float lastScrollTouchX;
    private int navigationGestureDirection;
    private int navigationGestureDistance;
    private int lastScrollDirection;
    private int lastContentScrollY;
    private int scrollRestoreGeneration;
    private int collapsingHeaderOffset;
    private boolean suppressHeaderScrollTracking;
    private boolean navigationIndicatorLaidOut;
    private boolean navigationHidden;
    private boolean searchCloseAnimating;
    private boolean openManagerAfterStorageGrant;
    private boolean folderPickerAfterStorageGrant;
    private boolean waitingForAllFilesSettings;
    private String restoredSearchQuery;
    private boolean headerOverlayMode;
    private Uri pendingExternalGameUri;
    private boolean launcherRuntimeReturnPending;
    private boolean pendingSessionManagerOpen;
    private String pendingRuntimeSessionId;
    private boolean pendingHomeOpen;

    static int dp(Activity activity, int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    static TextView text(Activity activity, String value, int size) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(Color.rgb(232, 239, 247));
        view.setPadding(dp(activity, 4), dp(activity, 8), dp(activity, 4), dp(activity, 8));
        return view;
    }

    static android.widget.Button button(Activity activity, String value) {
        android.widget.Button button = new android.widget.Button(activity);
        button.setText(value);
        button.setAllCaps(false);
        button.setTextSize(15);
        return button;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        boolean requestedHome = getIntent() != null
                && getIntent().getBooleanExtra(SessionOverviewActivity.EXTRA_OPEN_HOME, false);
        if (requestedHome) setLauncherHomePinned(this, true);
        boolean openSessionManager = getIntent() != null
                && getIntent().getBooleanExtra(
                        RuntimeSessionStore.EXTRA_OPEN_SESSION_MANAGER, false);
        pendingRuntimeSessionId = getIntent() == null ? null
                : getIntent().getStringExtra(RuntimeSessionStore.EXTRA_RETURN_TO_SESSION);
        pendingHomeOpen = requestedHome || (isLauncherIntent(getIntent())
                && isLauncherHomePinned(this));
        launcherRuntimeReturnPending = isLauncherIntent(getIntent())
                && !openSessionManager && pendingRuntimeSessionId == null && !pendingHomeOpen;
        pendingSessionManagerOpen = openSessionManager;
        activeInstance = this;
        if (state != null) {
            int savedScreen = state.getInt("main.currentScreen", TAB_HOME);
            currentScreen = savedScreen == TAB_COLLECTION || savedScreen == TAB_SEARCH
                    || savedScreen == TAB_MORE
                    ? savedScreen : TAB_HOME;
            homeScrollY = state.getInt("main.homeScrollY", 0);
            collectionScrollY = state.getInt("main.collectionScrollY", 0);
            searchScrollY = state.getInt("main.searchScrollY", 0);
            moreScrollY = state.getInt("main.moreScrollY", 0);
            restoredSearchQuery = state.getString("main.searchQuery", "");
            String pendingUri = state.getString(STATE_PENDING_EXTERNAL_GAME_URI);
            if (pendingUri != null && !pendingUri.isEmpty()) {
                pendingExternalGameUri = Uri.parse(pendingUri);
            }
        }
        if (openSessionManager) {
            launcherRuntimeReturnPending = false;
            pendingHomeOpen = false;
        }
        if (pendingExternalGameUri == null) captureExternalGameOpen(getIntent());
        Window window = getWindow();
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        CutoutSafeArea.configureWindow(window);
        configureLauncherSystemBars(window);
        if (hasStorageAccess()) {
            initializeApplicationInterface();
        } else {
            window.setBackgroundDrawable(new ColorDrawable(COLOR_BACKGROUND));
            requestStoragePermissionOnFirstLaunch();
        }
    }

    private boolean interfaceInitialized;

    private static void configureLauncherSystemBars(Window window) {
        if (window == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
            window.setDecorFitsSystemWindows(false);
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
            window.setNavigationBarDividerColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            window.setNavigationBarContrastEnforced(false);
        View decor = window.getDecorView();
        decor.setSystemUiVisibility(decor.getSystemUiVisibility()
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    private void initializeApplicationInterface() {
        if (interfaceInitialized) return;
        interfaceInitialized = true;
        alphabetical = getPreferences(0).getBoolean("sortAlphabetical", false);
        homeListMode = getPreferences(0).getBoolean("homeListMode", false);
        try {
            GameStorage.initialize(this);
            collections.addAll(GameCollectionStore.load(this));
        } catch (IOException error) {
            interfaceInitialized = false;
            showError(error);
            return;
        }
        buildInterface();
        renderHeader();
        if (currentScreen == TAB_SEARCH && searchField != null
                && restoredSearchQuery != null && !restoredSearchQuery.isEmpty()) {
            searchField.setText(restoredSearchQuery);
        }
        setActiveNavigation(currentScreen);
        renderGames(scrollYForCurrentScreen());
        prepareRuntimeOnStartup();
        processPendingExternalGameOpen();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        if (contentScroll != null) saveCurrentScroll();
        state.putInt("main.currentScreen", currentScreen);
        state.putInt("main.homeScrollY", homeScrollY);
        state.putInt("main.collectionScrollY", collectionScrollY);
        state.putInt("main.searchScrollY", searchScrollY);
        state.putInt("main.moreScrollY", moreScrollY);
        state.putString("main.searchQuery", searchField == null
                ? restoredSearchQuery : searchField.getText().toString());
        if (pendingExternalGameUri != null) {
            state.putString(STATE_PENDING_EXTERNAL_GAME_URI,
                    pendingExternalGameUri.toString());
        }
        super.onSaveInstanceState(state);
    }

    @Override public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (activeAnchoredPopup != null && activeAnchoredPopup.isShowing())
            activeAnchoredPopup.dismiss();
        if (!interfaceInitialized || root == null || popupBlurTarget == null) return;

        saveCurrentScroll();
        configureHeaderPlacement();
        renderHeader();

        FrameLayout previousNavigationBar = navigationBar;
        int navigationIndex = popupBlurTarget.indexOfChild(previousNavigationBar);
        if (navigationIndex >= 0) popupBlurTarget.removeView(previousNavigationBar);
        navigationBar = createNavigationBar();
        if (navigationIndex >= 0) {
            popupBlurTarget.addView(navigationBar, navigationIndex,
                    new FrameLayout.LayoutParams(0, 0, Gravity.TOP | Gravity.LEFT));
        }

        setActiveNavigation(currentScreen);
        updateHomeMultitaskButtonVisibility();
        renderGames(scrollYForCurrentScreen());
        refreshFrostedGlassAppearance();

        View contentRoot = findViewById(android.R.id.content);
        if (contentRoot != null) {
            runAfterConfigurationLayout(contentRoot, newConfig.orientation, () -> {
                if (isFinishing() || isDestroyed()) return;
                updateNavigationSurfaceGeometry();
                syncNavigationGlassOverlay();
                resizeActiveStyledPopupForViewport();
                AppUpdatePopup.onConfigurationChanged(this);
            });
        }
    }

    private void runAfterConfigurationLayout(
            View view, int expectedOrientation, Runnable action) {
        if (view == null) return;
        final boolean expectedLandscape =
                expectedOrientation == Configuration.ORIENTATION_LANDSCAPE;
        final boolean[] completed = {false};
        final View.OnLayoutChangeListener[] listener = new View.OnLayoutChangeListener[1];
        Runnable finish = () -> {
            if (completed[0]) return;
            completed[0] = true;
            view.removeOnLayoutChangeListener(listener[0]);
            view.post(action);
        };
        Runnable checkOrientation = () -> {
            boolean hasExpectedOrientation = view.getWidth() > 0 && view.getHeight() > 0
                    && (view.getWidth() > view.getHeight()) == expectedLandscape;
            if (hasExpectedOrientation) finish.run();
        };
        listener[0] = (changed, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> checkOrientation.run();
        view.addOnLayoutChangeListener(listener[0]);
        view.post(checkOrientation);
        view.postDelayed(finish, 500);
        view.requestLayout();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (BuildConfig.DIAGNOSTIC_BUILD) {
            J2MEXApplication.record("[task-route] MainActivity.onNewIntent"
                    + " taskId=" + getTaskId()
                    + " taskRoot=" + isTaskRoot()
                    + " action=" + (intent == null ? null : intent.getAction())
                    + " flags=0x" + (intent == null ? "0"
                            : Integer.toHexString(intent.getFlags()))
                    + " returnSession=" + (intent == null ? null
                            : intent.getStringExtra(RuntimeSessionStore.EXTRA_RETURN_TO_SESSION))
                    + " openOverview=" + (intent != null && intent.getBooleanExtra(
                            RuntimeSessionStore.EXTRA_OPEN_SESSION_MANAGER, false)));
        }
        boolean requestedHome = intent != null
                && intent.getBooleanExtra(SessionOverviewActivity.EXTRA_OPEN_HOME, false);
        if (requestedHome) setLauncherHomePinned(this, true);
        pendingSessionManagerOpen = intent != null
                && intent.getBooleanExtra(
                        RuntimeSessionStore.EXTRA_OPEN_SESSION_MANAGER, false);
        pendingRuntimeSessionId = intent == null ? null
                : intent.getStringExtra(RuntimeSessionStore.EXTRA_RETURN_TO_SESSION);
        pendingHomeOpen = requestedHome || (isLauncherIntent(intent)
                && isLauncherHomePinned(this));
        launcherRuntimeReturnPending = isLauncherIntent(intent)
                && !pendingSessionManagerOpen && pendingRuntimeSessionId == null
                && !pendingHomeOpen;
        if (pendingSessionManagerOpen || pendingRuntimeSessionId != null || pendingHomeOpen)
            launcherRuntimeReturnPending = false;
        captureExternalGameOpen(intent);
        processPendingExternalGameOpen();
        if (activityResumed && interfaceInitialized) {
            if (pendingHomeOpen) {
                pendingHomeOpen = false;
                if (currentScreen != TAB_HOME) changeScreen(TAB_HOME);
            }
            if (pendingSessionManagerOpen) {
                pendingSessionManagerOpen = false;
                openSessionOverview();
            } else {
                openPendingRuntimeSession();
            }
        }
    }

    private static boolean isLauncherIntent(Intent intent) {
        return intent != null
                && Intent.ACTION_MAIN.equals(intent.getAction())
                && intent.hasCategory(Intent.CATEGORY_LAUNCHER);
    }

    static boolean isLauncherHomePinned(Context context) {
        return context.getSharedPreferences(LAUNCHER_STATE_PREFS, Context.MODE_PRIVATE)
                .getBoolean(PREF_RETURN_HOME_AFTER_OVERVIEW, false);
    }

    static void setLauncherHomePinned(Context context, boolean pinned) {
        context.getSharedPreferences(LAUNCHER_STATE_PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(PREF_RETURN_HOME_AFTER_OVERVIEW, pinned).apply();
    }

    private void captureExternalGameOpen(Intent intent) {
        if (intent == null || !Intent.ACTION_VIEW.equals(intent.getAction())
                || intent.getBooleanExtra(EXTRA_EXTERNAL_GAME_OPEN_HANDLED, false)) {
            return;
        }
        Uri uri = intent.getData();
        if (uri != null) pendingExternalGameUri = uri;
    }

    private void processPendingExternalGameOpen() {
        if (pendingExternalGameUri == null || !interfaceInitialized || busy
                || !hasStorageAccess()) {
            return;
        }
        Uri uri = pendingExternalGameUri;
        pendingExternalGameUri = null;
        Intent current = getIntent();
        if (current != null && Intent.ACTION_VIEW.equals(current.getAction())
                && uri.equals(current.getData())) {
            Intent handled = new Intent(current);
            handled.putExtra(EXTRA_EXTERNAL_GAME_OPEN_HANDLED, true);
            setIntent(handled);
        }
        startImportTask(
                () -> GameImportManager.importDocuments(
                        this, Collections.singletonList(uri)),
                this::openImportedGames);
    }

    private int scrollYForCurrentScreen() {
        if (currentScreen == TAB_COLLECTION) return collectionScrollY;
        if (currentScreen == TAB_SEARCH) return searchScrollY;
        if (currentScreen == TAB_MORE) return moreScrollY;
        return homeScrollY;
    }

    private void buildInterface() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COLOR_BACKGROUND);
        // Draw launcher content behind the transparent system navigation bar.
        // Android continues to own the system bar's button and gesture touch region.
        CutoutSafeArea.install(root, true, false);

        header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(COLOR_BACKGROUND);
        header.setClickable(true);
        header.setPadding(dp(this, 20), dp(this, 10), dp(this, 16), dp(this, 10));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setIndeterminate(true);
        progress.setVisibility(View.GONE);

        contentStage = new FrameLayout(this);

        contentScroll = new EdgeFadeScrollView(this) {
            @Override public boolean onInterceptTouchEvent(MotionEvent event) {
                int action = event.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_UP
                        || action == MotionEvent.ACTION_CANCEL) {
                    trackNavigationGesture(event);
                }
                return super.onInterceptTouchEvent(event);
            }

            @Override public boolean onTouchEvent(MotionEvent event) {
                trackNavigationGesture(event);
                return super.onTouchEvent(event);
            }
        };
        contentScroll.setFillViewport(true);
        contentScroll.setClipToPadding(false);
        contentScroll.setVerticalScrollBarEnabled(false);
        contentScroll.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> syncHeaderOverlayClip());
        contentBlurTarget = new BlurTarget(this);
        contentBlurTarget.setBackgroundColor(Color.TRANSPARENT);
        contentFadeContainer = new HeaderFadeMaskFrameLayout(this,
                dp(this, 28));
        contentFadeContainer.addView(contentScroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        contentBlurTarget.addView(contentFadeContainer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        contentStage.addView(contentBlurTarget, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        contentColumn = new LinearLayout(this);
        contentColumn.setOrientation(LinearLayout.VERTICAL);
        contentColumn.setPadding(dp(this, 12), dp(this, 8), dp(this, 12),
                dp(this, GAME_GRID_BOTTOM_PADDING_DP));
        contentScroll.addView(contentColumn, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        navigationGlow = new GlowView(this, 36, 12, 16, 8, 12);
        navigationGlow.setVisibility(View.GONE);

        navigationBar = createNavigationBar();

        glassBackdropTarget = new BlurTarget(this);
        glassBackdropTarget.setBackgroundColor(Color.TRANSPARENT);
        View glassBackdropLayer = new View(this);
        glassBackdropLayer.setBackgroundColor(COLOR_BACKGROUND);
        glassBackdropLayer.setClickable(false);
        glassBackdropLayer.setFocusable(false);
        glassBackdropTarget.addView(glassBackdropLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        navigationBackdropTarget = new BlurTarget(this);
        navigationBackdropTarget.setBackgroundColor(Color.TRANSPARENT);
        navigationBackdropTarget.addView(glassBackdropTarget, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        glassBackdropDimmer = new View(this);
        glassBackdropDimmer.setBackgroundColor(LAUNCHER_BACKDROP_DIM_COLOR);
        glassBackdropDimmer.setClickable(false);
        glassBackdropDimmer.setFocusable(false);
        glassBackdropDimmer.setVisibility(View.GONE);
        glassBackdropDimmer.setImportantForAccessibility(
                View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        navigationBackdropTarget.addView(glassBackdropDimmer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        navigationBackdropTarget.addView(root, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        navigationGlassView = new BlurView(this);
        navigationGlassView.setBackground(rounded(Color.TRANSPARENT, 36, 0));
        navigationGlassView.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        navigationGlassView.setClipToOutline(true);
        navigationGlassView.setClickable(false);
        navigationGlassView.setFocusable(false);
        navigationGlassView.setImportantForAccessibility(
                View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        try {
            navigationGlassController = navigationGlassView.setupWith(navigationBackdropTarget)
                    .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                    .setBlurRadius(GlassEffectLevels.blurRadius(
                            GlassEffectLevels.LEVEL_2))
                    .setOverlayColor(GlassEffectLevels.overlayColor(
                            GlassEffectLevels.LEVEL_2));
        } catch (RuntimeException error) {
            android.util.Log.e("MainActivity", "Could not initialize navigation BlurView.",
                    error);
            navigationGlassController = null;
        }
        navigationGlassEdge = new NavigationGlassEdgeView(this, 36f, false);
        navigationGlassEdge.setClickable(false);
        navigationGlassEdge.setFocusable(false);
        navigationGlassEdge.setImportantForAccessibility(
                View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        navigationGlassView.addView(navigationGlassEdge, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        navigationGlassView.setVisibility(View.GONE);

        navigationBar.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> syncNavigationGlassOverlay());
        contentScroll.getViewTreeObserver().addOnScrollChangedListener(() -> {
            handleContentScroll();
        });
        configureHeaderPlacement();
        setContentColumnLayout(false);
        popupBlurTarget = new BlurTarget(this);
        popupBlurTarget.setBackgroundColor(COLOR_BACKGROUND);
        popupBlurTarget.addView(navigationBackdropTarget, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        navigationFooterTopShadow = new View(this);
        navigationFooterTopShadow.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                new int[]{0x38050A12, 0x14050A12, 0x00050A12}));
        navigationFooterTopShadow.setClickable(false);
        navigationFooterTopShadow.setFocusable(false);
        navigationFooterTopShadow.setImportantForAccessibility(
                View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        navigationFooterTopShadow.setVisibility(View.GONE);
        popupBlurTarget.addView(navigationFooterTopShadow, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, Gravity.TOP | Gravity.LEFT));
        navigationFooter = new View(this);
        navigationFooter.setBackgroundColor(NAVIGATION_BAR_COLOR);
        navigationFooter.setClickable(false);
        navigationFooter.setFocusable(false);
        navigationFooter.setImportantForAccessibility(
                View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        navigationFooter.setVisibility(View.GONE);
        popupBlurTarget.addView(navigationFooter, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, Gravity.TOP | Gravity.LEFT));
        popupBlurTarget.addView(navigationGlassView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, Gravity.TOP | Gravity.LEFT));
        popupBlurTarget.addView(navigationGlow, new FrameLayout.LayoutParams(
                0, 0, Gravity.TOP | Gravity.LEFT));
        popupBlurTarget.addView(navigationBar, new FrameLayout.LayoutParams(
                0, 0, Gravity.TOP | Gravity.LEFT));
        launcherWallpaperView = new LauncherWallpaperView(this);
        glassBackdropTarget.addView(launcherWallpaperView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(popupBlurTarget);
        updateLauncherWallpaperLayer(false);
        root.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            updateNavigationSurfaceGeometry();
            updateContentColumnBottomPadding();
            syncNavigationGlassOverlay();
            syncHeaderOverlayClip();
        });
    }

    private void configureHeaderPlacement() {
        boolean overlay = isLandscape()
                && (currentScreen == TAB_HOME || currentScreen == TAB_COLLECTION
                        || currentScreen == TAB_MORE);
        boolean attachedCorrectly = contentStage.getParent() == root
                && header.getParent() == (overlay ? contentStage : root)
                && progress.getParent() == (overlay ? contentStage : root);
        if (headerOverlayMode == overlay && attachedCorrectly) return;

        header.animate().cancel();
        if (header.getParent() instanceof ViewGroup)
            ((ViewGroup) header.getParent()).removeView(header);
        if (progress.getParent() instanceof ViewGroup)
            ((ViewGroup) progress.getParent()).removeView(progress);
        if (contentStage.getParent() instanceof ViewGroup)
            ((ViewGroup) contentStage.getParent()).removeView(contentStage);

        headerOverlayMode = overlay;
        collapsingHeaderOffset = 0;
        lastContentScrollY = 0;
        header.setVisibility(View.VISIBLE);
        header.setAlpha(1f);
        header.setTranslationY(0f);
        progress.setTranslationY(0f);
        syncHeaderOverlayClip();

        if (overlay) {
            root.addView(contentStage, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            FrameLayout.LayoutParams progressParams = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(this, 2), Gravity.TOP);
            progressParams.topMargin = dp(this, 70);
            contentStage.addView(progress, progressParams);
            contentStage.addView(header, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(this, 70), Gravity.TOP));
            header.bringToFront();
        } else {
            root.addView(header, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(this, 70)));
            root.addView(progress, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(this, 2)));
            root.addView(contentStage, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        }
        syncHeaderOverlayClip();
    }

    private void syncHeaderOverlayClip() {
        if (contentScroll == null || header == null) return;
        if (!headerOverlayMode || header.getParent() != contentStage) {
            if (contentFadeContainer != null)
                contentFadeContainer.setClipBounds(null);
            if (contentFadeContainer != null)
                contentFadeContainer.setHeaderFadeStart(-1);
            return;
        }
        if (contentFadeContainer == null) return;
        int width = contentFadeContainer.getWidth();
        int height = contentFadeContainer.getHeight();
        if (width <= 0 || height <= 0) return;

        int clipTop = Math.round(header.getBottom() + header.getTranslationY());
        clipTop = Math.max(0, Math.min(height, clipTop));
        contentFadeContainer.setClipBounds(new Rect(0, clipTop, width, height));
        boolean fadeBelowHeader = clipTop > 0 && header.getAlpha() > 0f;
        // Android 10's Mali RenderThread crashes while HWUI copies this offscreen DST_IN
        // layer during landscape scrolling. Keep the header clip, but skip the fade layer.
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q)
            fadeBelowHeader = false;
        contentFadeContainer.setHeaderFadeStart(fadeBelowHeader ? clipTop : -1);
    }

    private FrameLayout createNavigationBar() {
        boolean horizontalItems = isLandscape();
        FrameLayout bar = new FrameLayout(this);
        bar.setBackground(rounded(NAVIGATION_BAR_COLOR, 36, NAVIGATION_BAR_STROKE));
        bar.setElevation(0);
        bar.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        bar.setClipToOutline(true);

        navigationIndicator = new View(this);
        navigationIndicator.setBackground(rounded(COLOR_NAVIGATION_SELECTED, 32, 0));
        navigationIndicator.setClickable(false);
        navigationIndicator.setFocusable(false);
        bar.addView(navigationIndicator, new FrameLayout.LayoutParams(0, 0,
                Gravity.TOP | Gravity.LEFT));

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(this, horizontalItems ? 10 : 7),
                dp(this, horizontalItems ? 10 : 4),
                dp(this, horizontalItems ? 10 : 7),
                dp(this, horizontalItems ? 10 : 0));
        row.setTranslationY(horizontalItems ? 0f : dp(this, 1));
        row.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> {
            updateNavigationSelectionAppearance();
            positionNavigationIndicator(false);
        });
        navigationItemsRow = row;
        bar.addView(row, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        boolean vietnamese = "Tiếng Việt".equals(AppPreferences.automaticLanguage(this));
        String[] labels = vietnamese
                ? new String[]{"Trang chủ", "Bộ sưu tập", "Thêm", "Tìm kiếm", "Khác"}
                : new String[]{"Home", "Collections", "Add", "Search", "More"};
        int[] icons = {
                IconView.HOME, IconView.FOLDER, IconView.ADD, IconView.SEARCH, IconView.MORE
        };
        for (int i = 0; i < labels.length; i++) {
            final int tab = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(horizontalItems
                    ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(this, horizontalItems ? 0 : 2),
                    dp(this, horizontalItems ? 2 : 1),
                    dp(this, horizontalItems ? 0 : 2),
                    dp(this, horizontalItems ? 2 : 1));
            item.setClickable(true);
            item.setFocusable(true);
            item.setContentDescription(labels[i]);

            FrameLayout iconFocus = new FrameLayout(this);
            iconFocus.setBackgroundColor(Color.TRANSPARENT);
            iconFocus.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            IconView icon = new IconView(this, icons[i]);
            int iconSize = horizontalItems ? 23 : 21;
            iconFocus.addView(icon, new FrameLayout.LayoutParams(
                    dp(this, iconSize), dp(this, iconSize), Gravity.CENTER));

            TextView label = new TextView(this);
            label.setText(labels[i]);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            if (!horizontalItems)
                label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            label.setSingleLine(true);
            label.setTextColor(COLOR_MUTED);
            LinearLayout.LayoutParams labelParams;
            if (horizontalItems) {
                LinearLayout focusGroup = new LinearLayout(this);
                focusGroup.setOrientation(LinearLayout.HORIZONTAL);
                focusGroup.setGravity(Gravity.CENTER);
                focusGroup.setPadding(0, 0, 0, 0);
                focusGroup.addView(iconFocus, new LinearLayout.LayoutParams(
                        dp(this, 30), dp(this, 30)));

                label.setGravity(Gravity.CENTER_VERTICAL | Gravity.CENTER_HORIZONTAL);
                label.setEllipsize(android.text.TextUtils.TruncateAt.END);
                labelParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.MATCH_PARENT);
                labelParams.leftMargin = dp(this, 4);
                focusGroup.addView(label, labelParams);
                item.addView(focusGroup, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            } else {
                item.addView(iconFocus, new LinearLayout.LayoutParams(
                        dp(this, 56), dp(this, 34)));
                label.setGravity(Gravity.CENTER);
                labelParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                labelParams.topMargin = dp(this, 1);
                item.addView(label, labelParams);
            }
            item.setTag(new NavigationState(icon, label, iconFocus));
            LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            itemParams.setMargins(dp(this, 2), 0, dp(this, 2), 0);
            row.addView(item, itemParams);
            navigationItems[i] = item;
            item.addOnLayoutChangeListener((view, left, top, right, bottom,
                    oldLeft, oldTop, oldRight, oldBottom) ->
                    {
                        if (horizontalItems) {
                            int contentWidth = item.getWidth()
                                    - item.getPaddingLeft() - item.getPaddingRight();
                            int maxLabelWidth = Math.max(dp(this, 24), contentWidth
                                    - dp(this, 30 + 4));
                            if (label.getMaxWidth() != maxLabelWidth)
                                label.setMaxWidth(maxLabelWidth);
                        }
                        positionNavigationIndicator(false);
                    });
            item.setOnClickListener(v -> selectNavigation(tab));
        }
        return bar;
    }

    private final class HeaderActionButton extends FrameLayout {
        private final int faceInset;

        HeaderActionButton(Context context, int faceInset) {
            super(context);
            this.faceInset = faceInset;
        }

        @Override public boolean dispatchTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN && faceInset > 0) {
                float x = event.getX();
                float y = event.getY();
                if (x < faceInset || y < faceInset
                        || x >= getWidth() - faceInset
                        || y >= getHeight() - faceInset) {
                    return false;
                }
            }
            return super.dispatchTouchEvent(event);
        }
    }

    private FrameLayout createHeaderActionButton(int cornerRadiusDp, int iconType,
            String description) {
        int shadowInset = headerActionShadowInset();
        FrameLayout button = new HeaderActionButton(this, shadowInset);
        if (isFrostedGlassActive()) {
            button.setBackground(rounded(Color.TRANSPARENT, cornerRadiusDp, 0));
        } else {
            int shadowDepth = dp(this, 4);
            button.setBackground(new NeumorphicCardDrawable(
                    COLOR_MORE_CARD_SOLID, 0xFF263144, 0xFF070C13,
                    dp(this, cornerRadiusDp), shadowDepth, shadowDepth));
        }
        button.setContentDescription(AppLocalization.text(this, description));
        button.setFocusable(true);
        button.setClickable(true);

        if (isFrostedGlassActive()) {
            BlurView glass = new BlurView(this);
            glass.setBackground(rounded(Color.TRANSPARENT, cornerRadiusDp, 0));
            glass.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            glass.setClipToOutline(true);
            glass.setClickable(false);
            glass.setFocusable(false);
            glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            BlurViewFacade controller = glass.setupWith(glassBackdropTarget)
                    .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                    .setBlurRadius(GlassEffectLevels.blurRadius(
                            GlassEffectLevels.LEVEL_2))
                    .setOverlayColor(GlassEffectLevels.overlayColor(
                            GlassEffectLevels.LEVEL_2))
                    .setBlurAutoUpdate(activityResumed);
            headerGlassViews.add(glass);
            headerGlassControllers.add(controller);

            NavigationGlassEdgeView edge =
                    new NavigationGlassEdgeView(this, cornerRadiusDp);
            edge.setClickable(false);
            edge.setFocusable(false);
            edge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            glass.addView(edge, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            button.addView(glass, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
        }

        IconView icon = new IconView(this, iconType);
        button.addView(icon, new FrameLayout.LayoutParams(dp(this, 23), dp(this, 23),
                Gravity.CENTER));
        return button;
    }

    private int headerActionShadowInset() {
        return isFrostedGlassActive() ? 0 : Math.round(dp(this, 4) * 1.7f);
    }

    private LinearLayout.LayoutParams headerActionLayoutParams(int rightMarginDp) {
        int actionSize = dp(this, 46);
        int shadowInset = headerActionShadowInset();
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                actionSize + shadowInset * 2, actionSize + shadowInset * 2);
        params.leftMargin = -shadowInset;
        params.rightMargin = Math.max(0, dp(this, rightMarginDp) - shadowInset);
        return params;
    }

    private void updateHeaderGlassSurfaces(boolean enabled) {
        boolean active = enabled && glassBackdropTarget != null;
        for (int index = 0; index < headerGlassViews.size(); index++) {
            BlurView view = headerGlassViews.get(index);
            view.setVisibility(active ? View.VISIBLE : View.GONE);
            headerGlassControllers.get(index)
                    .setBlurEnabled(active)
                    .setBlurAutoUpdate(active && activityResumed)
                    .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                    .setOverlayColor(active
                            ? GlassEffectLevels.overlayColor(
                                    GlassEffectLevels.LEVEL_2)
                            : Color.TRANSPARENT);
        }
    }

    private void setNavigationGlassOverlayEnabled(boolean enabled) {
        if (navigationBar == null || navigationGlassView == null) return;
        boolean active = enabled && navigationGlassController != null;
        boolean footerLayout = !isLandscape();
        if (navigationGlow != null) {
            navigationGlow.setVisibility(active || footerLayout
                    ? View.GONE : View.VISIBLE);
            navigationGlow.setTranslationY(navigationBar.getTranslationY());
            navigationGlow.setAlpha(navigationBar.getAlpha());
        }
        if (navigationFooterTopShadow != null) {
            navigationFooterTopShadow.setVisibility(footerLayout && !active
                    ? View.VISIBLE : View.GONE);
            navigationFooterTopShadow.setTranslationY(navigationBar.getTranslationY());
            navigationFooterTopShadow.setAlpha(navigationBar.getAlpha());
        }
        if (navigationFooter != null)
            navigationFooter.setVisibility(footerLayout && !active
                    ? View.VISIBLE : View.GONE);
        navigationGlassView.setVisibility(active ? View.VISIBLE : View.GONE);
        if (navigationGlassController != null) {
            navigationGlassController.setBlurEnabled(active)
                    .setBlurAutoUpdate(active && activityResumed)
                    .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                    .setOverlayColor(active
                            ? GlassEffectLevels.overlayColor(GlassEffectLevels.LEVEL_2)
                            : Color.TRANSPARENT);
        }
        if (navigationGlassEdge != null)
            navigationGlassEdge.setVisibility(active && !footerLayout
                    ? View.VISIBLE : View.GONE);
        navigationGlassView.setBackground(rounded(
                Color.TRANSPARENT, footerLayout ? 0 : 36, 0));
        navigationGlassView.setClipToOutline(!footerLayout);
        navigationBar.setBackground(rounded(
                active || footerLayout ? Color.TRANSPARENT : NAVIGATION_BAR_COLOR,
                footerLayout ? 0 : 36,
                active || footerLayout ? 0 : NAVIGATION_BAR_STROKE));
        navigationBar.setClipToOutline(!footerLayout);
        navigationBar.setClickable(true);
        if (navigationIndicator != null) {
            navigationIndicator.setBackground(rounded(active
                    ? COLOR_ACCENT
                    : COLOR_NAVIGATION_SELECTED, 32, 0));
            navigationIndicator.setVisibility(View.VISIBLE);
        }
        positionNavigationIndicator(false);
        updateNavigationSelectionAppearance();
        updateNavigationSurfaceGeometry();
        syncNavigationGlassOverlay();
    }

    private void updateNavigationSurfaceGeometry() {
        if (navigationBar == null || popupBlurTarget == null || contentStage == null
                || contentStage.getWidth() <= 0 || contentStage.getHeight() <= 0
                || popupBlurTarget.getWidth() <= 0 || popupBlurTarget.getHeight() <= 0) return;
        boolean footerLayout = !isLandscape();
        int[] stageLocation = new int[2];
        int[] parentLocation = new int[2];
        contentStage.getLocationInWindow(stageLocation);
        popupBlurTarget.getLocationInWindow(parentLocation);
        int stageLeft = stageLocation[0] - parentLocation[0];
        int stageTop = stageLocation[1] - parentLocation[1];
        int sideMargin = footerLayout ? 0 : dp(this, 12);
        int barHeight = dp(this, footerLayout
                ? PORTRAIT_NAVIGATION_BAR_HEIGHT_DP : NAVIGATION_BAR_HEIGHT_DP);
        int bottomMargin = dp(this, NAVIGATION_BAR_BASE_BOTTOM_MARGIN_DP);
        int barLeft = footerLayout ? 0 : stageLeft + sideMargin;
        int bottomInset = footerLayout ? additionalNavigationBottomInset() : 0;
        int barTop = stageTop + contentStage.getHeight()
                - bottomInset - bottomMargin - barHeight;
        int barWidth = footerLayout ? popupBlurTarget.getWidth()
                : Math.max(0, contentStage.getWidth() - sideMargin * 2);
        layoutNavigationSurface(navigationBar, barLeft, barTop, barWidth, barHeight);

        int footerHeight = Math.max(0, popupBlurTarget.getHeight() - barTop);
        int surfaceHeight = footerLayout ? footerHeight : barHeight;
        int surfaceWidth = footerLayout ? popupBlurTarget.getWidth() : barWidth;
        int surfaceLeft = footerLayout ? 0 : barLeft;
        layoutNavigationSurface(navigationGlassView, surfaceLeft, barTop,
                surfaceWidth, surfaceHeight);
        int topShadowHeight = dp(this, PORTRAIT_NAVIGATION_TOP_SHADOW_DP);
        layoutNavigationSurface(navigationFooterTopShadow,
                footerLayout ? 0 : 0,
                barTop - topShadowHeight,
                footerLayout ? surfaceWidth : 0,
                footerLayout ? topShadowHeight : 0);
        layoutNavigationSurface(navigationFooter, surfaceLeft, barTop,
                surfaceWidth, surfaceHeight);
        int glowInset = dp(this, 12);
        int glowTopInset = dp(this, 16);
        int glowHeight = dp(this, 88);
        layoutNavigationSurface(navigationGlow,
                footerLayout ? 0 : barLeft - glowInset,
                barTop - glowTopInset,
                footerLayout ? 0 : barWidth + glowInset * 2,
                footerLayout ? 0 : glowHeight);
    }

    private void layoutNavigationSurface(View surface, int left, int top,
            int width, int height) {
        if (surface == null
                || !(surface.getLayoutParams() instanceof FrameLayout.LayoutParams)) return;
        FrameLayout.LayoutParams params =
                (FrameLayout.LayoutParams) surface.getLayoutParams();
        if (params.width == width && params.height == height
                && params.leftMargin == left && params.topMargin == top
                && params.rightMargin == 0 && params.bottomMargin == 0) return;
        params.width = width;
        params.height = height;
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.setMargins(left, top, 0, 0);
        surface.setLayoutParams(params);
    }

    private void syncNavigationGlassOverlay() {
        if (navigationGlassView == null || navigationBar == null) return;
        navigationGlassView.setTranslationY(navigationBar.getTranslationY());
        navigationGlassView.setAlpha(navigationBar.getAlpha());
    }

    private View createHomeMultitaskButton() {
        FrameLayout button = createHeaderActionButton(
                24, IconView.MULTITASK, "Tác vụ");
        multitaskHomeBadge = new TextView(this);
        multitaskHomeBadge.setTextColor(Color.WHITE);
        multitaskHomeBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        multitaskHomeBadge.setTypeface(Typeface.create("sans-serif-bold", Typeface.NORMAL));
        multitaskHomeBadge.setGravity(Gravity.CENTER);
        multitaskHomeBadge.setMinWidth(dp(this, 18));
        multitaskHomeBadge.setMinHeight(dp(this, 18));
        multitaskHomeBadge.setPadding(dp(this, 4), 0, dp(this, 4), 0);
        multitaskHomeBadge.setBackground(rounded(0xFFF44336, 10, 0));
        FrameLayout.LayoutParams badgeParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(this, 18),
                Gravity.TOP | Gravity.RIGHT);
        int shadowInset = headerActionShadowInset();
        badgeParams.setMargins(0, shadowInset, shadowInset, 0);
        button.addView(multitaskHomeBadge, badgeParams);
        button.setOnClickListener(view -> openSessionOverview());
        return button;
    }

    private void updateHomeMultitaskBadge() {
        if (multitaskHomeBadge == null || multitaskHomeButton == null) return;
        int count = 0;
        long now = System.currentTimeMillis();
        for (RuntimeSessionStore.Session session : RuntimeSessionStore.list(this)) {
            boolean launchPending = session.processId <= 0
                    && now - session.startedAt < 120_000L;
            if (launchPending || isRuntimeSessionProcessAlive(session)) count++;
        }
        multitaskHomeBadge.setText(count > 0 ? Integer.toString(count) : "");
        multitaskHomeBadge.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
        multitaskHomeBadge.setContentDescription(Integer.toString(count));
        multitaskHomeButton.setContentDescription(
                AppLocalization.text(this, "Tác vụ") + (count > 0 ? ", " + count : ""));
    }

    private void updateHomeMultitaskButtonVisibility() {
        if (multitaskHomeButton != null)
            multitaskHomeButton.setVisibility(
                    currentScreen == TAB_HOME ? View.VISIBLE : View.GONE);
    }

    private void selectNavigation(int tab) {
        if (busy) return;
        if (tab == TAB_ADD) {
            showAddSourcePopup(navigationItems[TAB_ADD], false);
            return;
        }
        if (tab == TAB_MORE) {
            changeScreen(TAB_MORE);
            return;
        }
        changeScreen(tab);
    }

    private void setActiveNavigation(int selected) {
        activeNavigationTab = selected;
        updateNavigationSelectionAppearance();
        positionNavigationIndicator(true);
    }

    private void updateNavigationSelectionAppearance() {
        boolean glass = isFrostedGlassActive();
        boolean landscape = isLandscape();
        int selectedIconColor = !glass ? COLOR_ACCENT
                : landscape ? COLOR_BACKGROUND : Color.WHITE;
        int selectedLabelColor = !glass ? COLOR_ACCENT
                : landscape ? COLOR_BACKGROUND : Color.WHITE;
        for (int i = 0; i < navigationItems.length; i++) {
            View item = navigationItems[i];
            if (item == null) continue;
            boolean active = i == activeNavigationTab;
            NavigationState state = (NavigationState) item.getTag();
            state.icon.setActive(active);
            state.icon.setActiveColor(selectedIconColor);
            state.label.setTextColor(active ? selectedLabelColor : COLOR_TEXT);
            state.label.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT);
        }
    }

    private void positionNavigationIndicator(boolean animate) {
        if (navigationIndicator == null || navigationItemsRow == null
                || activeNavigationTab < 0 || activeNavigationTab >= navigationItems.length) return;
        View item = navigationItems[activeNavigationTab];
        if (item == null) return;
        NavigationState state = (NavigationState) item.getTag();
        boolean horizontalItems = isLandscape();
        View target = horizontalItems ? item : state.iconFocus;
        if (target == null) return;
        if (target.getWidth() <= 0 || target.getHeight() <= 0) {
            navigationItemsRow.post(() -> positionNavigationIndicator(false));
            return;
        }

        FrameLayout.LayoutParams params =
                (FrameLayout.LayoutParams) navigationIndicator.getLayoutParams();
        int leftExpansion = 0;
        int rightExpansion = 0;
        if (horizontalItems) {
            ViewGroup.LayoutParams targetParams = item.getLayoutParams();
            if (targetParams instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams itemParams = (LinearLayout.LayoutParams) targetParams;
                leftExpansion = Math.max(0, itemParams.leftMargin);
                rightExpansion = Math.max(0, itemParams.rightMargin);
            }
        }
        int targetLeft = 0;
        int targetTop = 0;
        View current = target;
        while (current != navigationItemsRow) {
            targetLeft += current.getLeft();
            targetTop += current.getTop();
            if (!(current.getParent() instanceof View)) return;
            current = (View) current.getParent();
        }
        targetTop += Math.round(navigationItemsRow.getTranslationY());
        params.width = target.getWidth() + leftExpansion + rightExpansion;
        params.height = target.getHeight();
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.leftMargin = 0;
        params.topMargin = navigationItemsRow.getTop() + targetTop;
        float destinationX = navigationItemsRow.getLeft() + targetLeft - leftExpansion;
        applyNavigationIndicatorGeometry(navigationIndicator, params, destinationX, animate);
        navigationIndicatorLaidOut = true;
    }

    private void applyNavigationIndicatorGeometry(View indicator,
            FrameLayout.LayoutParams sourceParams, float destinationX, boolean animate) {
        if (indicator == null) return;
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(sourceParams);
        indicator.setLayoutParams(params);
        indicator.animate().cancel();
        if (animate && navigationIndicatorLaidOut) {
            indicator.animate().translationX(destinationX)
                    .setDuration(230)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        } else {
            indicator.setTranslationX(destinationX);
        }
    }

    private void renderHeader() {
        header.removeAllViews();
        headerGlassViews.clear();
        headerGlassControllers.clear();
        sortButton = null;
        viewModeButton = null;
        multitaskHomeButton = null;
        if (currentScreen == TAB_SEARCH) {
            header.setPadding(dp(this, 6), 0, dp(this, 6), 0);
            FrameLayout searchFrame = new FrameLayout(this);
            LinearLayout searchBox = new LinearLayout(this);
            searchBox.setGravity(Gravity.CENTER_VERTICAL);
            searchBox.setPadding(dp(this, 15), 0, dp(this, 14), 0);
            boolean glassSearch = isFrostedGlassActive() && glassBackdropTarget != null;
            searchBox.setBackground(rounded(glassSearch
                    ? Color.TRANSPARENT : COLOR_MORE_CARD_SOLID, 30, 0));
            searchBox.setElevation(0);
            IconView icon = new IconView(this, IconView.SEARCH);
            icon.setActive(false);
            searchBox.addView(icon, new LinearLayout.LayoutParams(dp(this, 22), dp(this, 22)));
            if (searchField == null) {
                searchField = new EditText(this);
                searchField.setSingleLine(true);
                searchField.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
                searchField.setTextColor(COLOR_TEXT);
                searchField.setHintTextColor(COLOR_MUTED);
                searchField.setHint(AppLocalization.text(this, "Tìm ứng dụng..."));
                AppInputHintStyle.apply(searchField);
                searchField.setBackgroundColor(Color.TRANSPARENT);
                searchField.setPadding(dp(this, 12), 0, dp(this, 4), 0);
                searchField.setSelectAllOnFocus(false);
                searchField.addTextChangedListener(new TextWatcher() {
                    @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
                    @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                        int y = contentScroll.getScrollY();
                        renderGames(y);
                    }
                    @Override public void afterTextChanged(Editable s) { }
                });
            }
            if (searchField.getParent() != null) {
                ((ViewGroup) searchField.getParent()).removeView(searchField);
            }
            searchBox.addView(searchField, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            FrameLayout clearSearchButton = new FrameLayout(this);
            clearSearchButton.setContentDescription(
                    AppLocalization.text(this, "Xóa nội dung tìm kiếm"));
            clearSearchButton.setClickable(true);
            clearSearchButton.setFocusable(false);
            clearSearchButton.setOnClickListener(v -> changeScreen(TAB_HOME));
            IconView clearSearchIcon = new IconView(this, IconView.CLEAR);
            clearSearchButton.addView(clearSearchIcon, new FrameLayout.LayoutParams(
                    dp(this, 22), dp(this, 22), Gravity.CENTER));
            searchBox.addView(clearSearchButton, new LinearLayout.LayoutParams(
                    dp(this, 36), ViewGroup.LayoutParams.MATCH_PARENT));
            FrameLayout.LayoutParams searchBoxParams = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(this, 50), Gravity.CENTER);
            searchBoxParams.setMargins(dp(this, 10), 0, dp(this, 10), 0);
            if (!glassSearch) {
                int shadowDepth = dp(this, 6);
                int shadowPadding = Math.round(shadowDepth * 1.7f);
                FrameLayout shadow = new FrameLayout(this);
                shadow.setBackground(new NeumorphicCardDrawable(
                        Color.TRANSPARENT, 0xFF263144, 0xFF070C13,
                        dp(this, 30), shadowDepth, shadowDepth));
                shadow.setClickable(false);
                shadow.setFocusable(false);
                shadow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                searchFrame.addView(shadow, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(this, 50) + shadowPadding * 2, Gravity.CENTER));
            }
            if (glassSearch) {
                BlurView glass = new BlurView(this);
                glass.setBackground(rounded(Color.TRANSPARENT, 30, 0));
                glass.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
                glass.setClipToOutline(true);
                glass.setClickable(false);
                glass.setFocusable(false);
                glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                BlurViewFacade controller = glass.setupWith(glassBackdropTarget)
                        .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                        .setBlurRadius(GlassEffectLevels.blurRadius(
                                GlassEffectLevels.LEVEL_2))
                        .setOverlayColor(GlassEffectLevels.overlayColor(
                                GlassEffectLevels.LEVEL_2))
                        .setBlurAutoUpdate(activityResumed);
                NavigationGlassEdgeView edge =
                        new NavigationGlassEdgeView(this, 30);
                edge.setClickable(false);
                edge.setFocusable(false);
                edge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                glass.addView(edge, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
                headerGlassViews.add(glass);
                headerGlassControllers.add(controller);
                FrameLayout.LayoutParams glassParams = new FrameLayout.LayoutParams(
                        searchBoxParams.width, searchBoxParams.height, searchBoxParams.gravity);
                glassParams.setMargins(searchBoxParams.leftMargin, searchBoxParams.topMargin,
                        searchBoxParams.rightMargin, searchBoxParams.bottomMargin);
                searchFrame.addView(glass, glassParams);
            }
            searchFrame.addView(searchBox, searchBoxParams);
            header.addView(searchFrame, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            int shadowInset = (currentScreen == TAB_HOME || currentScreen == TAB_COLLECTION)
                    ? headerActionShadowInset() : 0;
            header.setPadding(dp(this, 20), dp(this, 10) - shadowInset,
                    dp(this, 16) - shadowInset, dp(this, 10) - shadowInset);
            boolean vietnamese = "Tiếng Việt".equals(AppPreferences.automaticLanguage(this));
            String title = currentScreen == TAB_COLLECTION
                    ? (vietnamese ? "Bộ sưu tập" : "Collections")
                    : currentScreen == TAB_MORE
                            ? (vietnamese ? "Khác" : "More") : "J2MEX";
            homeTitle = new TextView(this);
            if ("J2MEX".equals(title)) {
                SpannableString brandTitle = new SpannableString(title);
                int xIndex = title.indexOf('X');
                if (xIndex >= 0) {
                    brandTitle.setSpan(new ForegroundColorSpan(COLOR_ACCENT),
                            xIndex, xIndex + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                homeTitle.setText(brandTitle);
            } else {
                homeTitle.setText(title);
            }
            homeTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP,
                    currentScreen == TAB_COLLECTION || currentScreen == TAB_MORE ? 22 : 27);
            homeTitle.setTextColor(COLOR_TEXT);
            homeTitle.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            homeTitle.setTranslationY(-dp(this, 1));
            header.addView(homeTitle, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            if (currentScreen == TAB_HOME) {
                multitaskHomeButton = createHomeMultitaskButton();
                updateHomeMultitaskBadge();
                LinearLayout.LayoutParams multitaskParams = headerActionLayoutParams(8);
                header.addView(multitaskHomeButton, multitaskParams);

                int currentViewIcon = homeListMode ? IconView.LIST_ALT : IconView.GRID;
                String currentViewDescription = homeListMode
                        ? "Hiển thị dạng danh sách" : "Hiển thị dạng lưới";
                viewModeButton = createHeaderActionButton(
                        24, currentViewIcon, currentViewDescription);
                LinearLayout.LayoutParams viewModeParams = headerActionLayoutParams(8);
                header.addView(viewModeButton, viewModeParams);
                viewModeButton.setOnClickListener(view -> {
                    int restoreY = contentScroll == null ? homeScrollY
                            : contentScroll.getScrollY();
                    homeScrollY = restoreY;
                    homeListMode = !homeListMode;
                    getPreferences(0).edit()
                            .putBoolean("homeListMode", homeListMode).apply();
                    renderHeader();
                    renderGames(restoreY);
                });
            }

            if (currentScreen != TAB_MORE) {
                boolean collectionScreen = currentScreen == TAB_COLLECTION;
                FrameLayout action = createHeaderActionButton(24,
                        collectionScreen ? IconView.ADD : IconView.FILTER,
                        collectionScreen ? "Tạo bộ sưu tập" : "Sắp xếp game");
                action.setOnClickListener(collectionScreen
                        ? view -> showCreateCollectionPopup(null)
                        : this::showSortMenu);
                header.addView(action, headerActionLayoutParams(0));
                sortButton = action;
            }
        }
    }

    private void changeScreen(int screen) {
        if (searchCloseAnimating) return;
        if (screen == currentScreen) {
            int active = screen == TAB_COLLECTION ? TAB_COLLECTION
                    : screen == TAB_SEARCH ? TAB_SEARCH
                    : screen == TAB_MORE ? TAB_MORE : TAB_HOME;
            setActiveNavigation(active);
            return;
        }
        if (currentScreen == TAB_SEARCH && screen != TAB_SEARCH) {
            animateSearchClose(screen);
            return;
        }
        applyScreenChange(screen);
    }

    private void animateSearchClose(int destination) {
        searchCloseAnimating = true;
        if (searchField != null) {
            searchField.setText("");
            InputMethodManager input = (InputMethodManager)
                    getSystemService(Context.INPUT_METHOD_SERVICE);
            input.hideSoftInputFromWindow(searchField.getWindowToken(), 0);
            searchField.clearFocus();
        }
        header.animate().cancel();
        header.animate().alpha(0f).translationY(-dp(this, 28))
                .setDuration(280)
                .setInterpolator(new DecelerateInterpolator())
                .setUpdateListener(animation -> syncHeaderOverlayClip())
                .withEndAction(() -> {
                    header.setTranslationY(0f);
                    syncHeaderOverlayClip();
                    searchCloseAnimating = false;
                    applyScreenChange(destination);
                })
                .start();
    }

    private void applyScreenChange(int screen) {
        if (screen == currentScreen) return;
        if (screen != TAB_HOME) setLauncherHomePinned(this, false);
        saveCurrentScroll();
        if (screen != TAB_SEARCH && searchField != null) {
            InputMethodManager input = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            input.hideSoftInputFromWindow(searchField.getWindowToken(), 0);
            searchField.clearFocus();
        }
        currentScreen = screen;
        configureHeaderPlacement();
        collapsingHeaderOffset = 0;
        lastContentScrollY = 0;
        header.setTranslationY(0f);
        progress.setTranslationY(0f);
        header.animate().cancel();
        header.setAlpha(0f);
        syncHeaderOverlayClip();
        boolean openingSearch = screen == TAB_SEARCH;
        boolean openingHome = screen == TAB_HOME;
        boolean openingCollections = screen == TAB_COLLECTION;
        boolean openingMore = screen == TAB_MORE;
        boolean droppingHeader = openingSearch || openingHome || openingCollections
                || openingMore;
        header.setTranslationY(droppingHeader ? -dp(this, 24) : 0f);
        syncHeaderOverlayClip();
        renderHeader();
        header.animate().alpha(1f).translationY(0f)
                .setUpdateListener(animation -> syncHeaderOverlayClip())
                .setDuration(droppingHeader ? 330 : 280)
                .setStartDelay(droppingHeader ? 16 : 0)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        int active = screen == TAB_COLLECTION ? TAB_COLLECTION
                : screen == TAB_SEARCH ? TAB_SEARCH
                : screen == TAB_MORE ? TAB_MORE : TAB_HOME;
        setActiveNavigation(active);
        setNavigationHidden(false, true);
        updateHomeMultitaskButtonVisibility();
        int y = screen == TAB_HOME ? homeScrollY
                : screen == TAB_COLLECTION ? collectionScrollY
                : screen == TAB_MORE ? moreScrollY : 0;
        if (screen == TAB_COLLECTION) {
            lastDiagnosticCollectionScrollBucket = Integer.MIN_VALUE;
            recordCollectionDiagnostic("open-start restoreY=" + y, 0);
        }
        contentColumn.animate().cancel();
        contentColumn.setAlpha(0f);
        contentColumn.setTranslationY(dp(this, 12));
        renderGames(y);
        if (screen == TAB_COLLECTION)
            recordCollectionDiagnostic("render-complete", 0);
        contentColumn.animate().alpha(1f).translationY(0f)
                .setDuration(260).setInterpolator(new DecelerateInterpolator()).start();
        if (screen == TAB_SEARCH && searchField != null) {
            EditText focusedSearch = searchField;
            searchField.postDelayed(() -> {
                if (currentScreen != TAB_SEARCH || searchCloseAnimating) return;
                focusedSearch.requestFocus();
                InputMethodManager input = (InputMethodManager)
                        getSystemService(Context.INPUT_METHOD_SERVICE);
                input.showSoftInput(focusedSearch, InputMethodManager.SHOW_IMPLICIT);
            }, 80);
        }
    }

    private void saveCurrentScroll() {
        if (currentScreen == TAB_HOME) homeScrollY = contentScroll.getScrollY();
        else if (currentScreen == TAB_COLLECTION) collectionScrollY = contentScroll.getScrollY();
        else if (currentScreen == TAB_SEARCH) searchScrollY = contentScroll.getScrollY();
        else if (currentScreen == TAB_MORE) moreScrollY = contentScroll.getScrollY();
    }

    private void renderGames(int restoreY) {
        if (contentColumn == null) return;
        if (currentScreen == TAB_COLLECTION) {
            renderCollections(restoreY);
            return;
        }
        if (currentScreen == TAB_MORE) {
            renderMore(restoreY);
            return;
        }
        long renderStarted = android.os.SystemClock.elapsedRealtime();
        if (currentScreen == TAB_HOME && games.isEmpty()
                && (!runtimeReady || !libraryScanComplete)) {
            contentColumn.removeAllViews();
            setContentColumnLayout(true);
            restoreContentScroll(0);
            return;
        }
        contentColumn.removeAllViews();
        ArrayList<GameLibrary.Game> visible = new ArrayList<>();
        String query = currentScreen == TAB_SEARCH && searchField != null
                ? searchField.getText().toString().trim().toLowerCase(Locale.ROOT) : "";
        boolean waitingForSearchQuery = currentScreen == TAB_SEARCH && query.isEmpty();
        if (!waitingForSearchQuery) {
            for (GameLibrary.Game game : games) {
                if (query.isEmpty()
                        || game.title.toLowerCase(Locale.ROOT).contains(query)
                        || game.sourceName.toLowerCase(Locale.ROOT).contains(query)) {
                    visible.add(game);
                }
            }
        }
        Comparator<GameLibrary.Game> comparator;
        if (currentScreen == TAB_COLLECTION || alphabetical) {
            comparator = (left, right) -> left.title.compareToIgnoreCase(right.title);
        } else {
            IdentityHashMap<GameLibrary.Game, Long> modifiedTimes = new IdentityHashMap<>();
            for (GameLibrary.Game game : visible)
                modifiedTimes.put(game, game.jar.lastModified());
            comparator = (left, right) -> Long.compare(
                    modifiedTimes.get(right), modifiedTimes.get(left));
        }
        Collections.sort(visible, comparator);
        Set<String> runningSessionPaths = getRunningSessionJarPaths();

        if (visible.isEmpty()) {
            setContentColumnLayout(true);
            addEmptyState(query, isLandscape());
        } else {
            setContentColumnLayout(false);
            if (currentScreen == TAB_HOME && homeListMode) {
                renderGameList(visible, runningSessionPaths);
            } else {
                gameGrid = new GridLayout(this);
                int columns = isLandscape() ? 6 : 3;
                gameGrid.setColumnCount(columns);
                gameGrid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
                gameGrid.setUseDefaultMargins(false);
                int screenWidth = getResources().getDisplayMetrics().widthPixels;
                int contentWidth = screenWidth - dp(this, 48);
                int cellWidth = Math.max(dp(this, 54), contentWidth / columns);
                int iconSize = Math.min(dp(this, 124), Math.round(cellWidth * 0.92f));
                for (int i = 0; i < visible.size(); i++) {
                    GameLibrary.Game game = visible.get(i);
                    boolean runningInBackground =
                            isGamePathRunning(game.jar, runningSessionPaths);
                    gameGrid.addView(createGameCell(game, iconSize, i / columns, i % columns,
                                    runningInBackground),
                            gridCellParams(i / columns, i % columns));
                }
                int filledCellCount = ((visible.size() + columns - 1) / columns) * columns;
                for (int i = visible.size(); i < filledCellCount; i++) {
                    View spacer = new View(this);
                    spacer.setVisibility(View.INVISIBLE);
                    gameGrid.addView(spacer, gridCellParams(i / columns, i % columns));
                }
                contentColumn.addView(gameGrid, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        }
        restoreContentScroll(restoreY);
        if (BuildConfig.DEBUG && currentScreen == TAB_HOME) {
            android.util.Log.d("J2MEX-Startup", "Rendered " + visible.size()
                    + " game entries in "
                    + (android.os.SystemClock.elapsedRealtime() - renderStarted) + "ms");
        }
    }

    private void pruneStaleRuntimeSessions() {
        for (RuntimeSessionStore.Session session : RuntimeSessionStore.list(this)) {
            if (isRuntimeSessionLaunchPending(session)) continue;
            if (!isRuntimeSessionProcessAlive(session)
                    || !new File(session.jarPath).isFile()) {
                RuntimeSessionStore.remove(this, session.id);
                BackgroundGameService.stop(this, session.slot);
            }
        }
    }

    private Set<String> getRunningSessionJarPaths() {
        HashSet<String> paths = new HashSet<>();
        long now = System.currentTimeMillis();
        for (RuntimeSessionStore.Session session : RuntimeSessionStore.list(this)) {
            boolean launchPending = session.processId <= 0
                    && now - session.startedAt < 120_000L;
            if (!launchPending && !isRuntimeSessionProcessAlive(session)) continue;
            paths.add(session.jarPath);
            paths.add(new File(session.jarPath).getAbsolutePath());
        }
        return paths;
    }

    private boolean isGamePathRunning(File jar, Set<String> runningPaths) {
        if (runningPaths.contains(jar.getAbsolutePath())) return true;
        try {
            return runningPaths.contains(jar.getCanonicalPath());
        } catch (IOException ignored) {
            return false;
        }
    }

    private void renderCollections(int restoreY) {
        for (BlurViewFacade controller : collectionGlassControllers)
            controller.setBlurAutoUpdate(false);
        collectionGlassControllers.clear();
        contentColumn.removeAllViews();
        setContentColumnLayout(collections.isEmpty());
        if (collections.isEmpty()) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER);
            int emptyVerticalPadding = isLandscape() ? 0 : 72;
            int emptyBottomPadding = isLandscape() ? 0 : 48;
            empty.setPadding(dp(this, 24), dp(this, emptyVerticalPadding),
                    dp(this, 24), dp(this, emptyBottomPadding));

            TextView title = new TextView(this);
            title.setText(AppLocalization.text(this, "Chưa có bộ sưu tập"));
            title.setTextColor(COLOR_TEXT);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            title.setGravity(Gravity.CENTER);
            title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            empty.addView(title);

            TextView description = new TextView(this);
            description.setText(AppLocalization.text(
                    this, "Tạo bộ sưu tập để sắp xếp các game của bạn."));
            description.setTextColor(COLOR_MUTED);
            description.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            description.setLineSpacing(dp(this, 2), 1f);
            description.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            descriptionParams.topMargin = dp(this, 8);
            empty.addView(description, descriptionParams);

            TextView create = styledFilledActionButton("Tạo bộ sưu tập");
            create.setOnClickListener(v -> showCreateCollectionPopup(null));
            LinearLayout.LayoutParams createParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            createParams.topMargin = dp(this, 20);
            empty.addView(create, createParams);
            contentColumn.addView(empty, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            Set<String> runningSessionPaths = getRunningSessionJarPaths();
            for (GameCollectionStore.Collection collection : collections) {
                contentColumn.addView(
                        createCollectionCard(collection, runningSessionPaths));
            }
        }

        restoreContentScroll(restoreY);
    }

    private void renderMore(int restoreY) {
        contentColumn.removeAllViews();
        moreGlassCards.clear();
        latestLogExportRow = null;
        setContentColumnLayout(false);
        boolean vietnamese = "Tiếng Việt".equals(AppPreferences.automaticLanguage(this));
        MoreGlassCard preferencesSurface = moreCard();
        LinearLayout preferencesCard = preferencesSurface.content;
        addMoreSection(preferencesCard, vietnamese ? "Tùy chọn" : "Preferences");
        addMoreSwitch(preferencesCard,
                vietnamese ? "Hiển thị FPS" : "Show FPS",
                vietnamese ? "Hiển thị tốc độ khung hình."
                        : "Show the frame rate.",
                AppPreferences.showFps(this), AppPreferences::setShowFps);
        addMoreSwitch(preferencesCard,
                vietnamese ? "Hoạt động dưới nền" : "Background activity",
                vietnamese
                        ? "Duy trì chạy nền, giảm thiểu khả năng khởi động lại hoặc mất kết nối dữ liệu"
                        : "Keep running in the background, reducing the chance of restarts or data connection loss.",
                AppPreferences.keepGameInBackground(this), (context, enabled) -> {
                    AppPreferences.setKeepGameInBackground(context, enabled);
                    BackgroundGameService.applyBackgroundActivitySetting(context, enabled);
                    if (enabled && Build.VERSION.SDK_INT >= 33
                            && checkSelfPermission(
                                    android.Manifest.permission.POST_NOTIFICATIONS)
                                    != PackageManager.PERMISSION_GRANTED) {
                        AppPreferences.markBackgroundNotificationPrompted(context);
                        requestPermissions(new String[]{
                                android.Manifest.permission.POST_NOTIFICATIONS
                        }, REQUEST_POST_NOTIFICATIONS);
                    }
                });
        addMoreSwitch(preferencesCard,
                "Hiển thị toàn màn hình",
                "Ẩn thanh trạng thái và thanh điều hướng, cho phép hiển thị toàn màn hình khi chơi",
                !AppPreferences.statusBarVisible(this),
                (context, enabled) ->
                        AppPreferences.setStatusBarVisible(context, !enabled));

        addMoreSwitch(preferencesCard,
                vietnamese ? "Rung" : "Vibration",
                vietnamese ? "Cho phép game yêu cầu rung."
                        : "Allow games to request vibration.",
                AppPreferences.vibrationEnabled(this), AppPreferences::setVibrationEnabled);

        addMoreSwitch(preferencesCard,
                vietnamese ? "Ghi log để gỡ lỗi" : "Diagnostic logging",
                vietnamese ? "Cho phép ghi log runtime và bật chức năng lưu log trong menu cạnh."
                        : "Write runtime logs and enable log export in the edge menu.",
                AppPreferences.debugLogsEnabled(this), (context, enabled) -> {
                    AppPreferences.setDebugLogsEnabled(context, enabled);
                    setLatestLogExportRowEnabled(enabled);
                });
        latestLogExportRow = addMoreRow(preferencesCard,
                vietnamese ? "Xuất log gần nhất" : "Export latest log",
                vietnamese ? "Cần bật ghi log trước để lưu nhật ký"
                        : "Enable logging to save a diagnostic log.",
                vietnamese ? "Xuất" : "Export",
                null);
        setLatestLogExportRowEnabled(AppPreferences.debugLogsEnabled(this));
        addMoreRow(preferencesCard,
                vietnamese ? "Ngôn ngữ ứng dụng" : "App language",
                vietnamese ? "Chọn ngôn ngữ hoặc dựa theo thiết bị."
                        : "Choose a language or follow the device.",
                languageChoiceLabel(), view -> showLanguagePopup());
        boolean soundBankLocked = isMidiSoundBankLocked();
        String soundFontPath = migrateLegacyMidiSoundBank();
        String midiSoundBankLabel = midiSoundBankSummaryLabel(soundFontPath, vietnamese);
        LinearLayout midiSoundBankRow = addMoreRow(preferencesCard,
                vietnamese ? "Trình phát MIDI" : "MIDI player",
                vietnamese
                        ? "Chọn bộ phát MIDI cho các trò chơi."
                        : "Choose the MIDI player for games.",
                midiSoundBankLabel,
                view -> showMidiSoundFontPopup(), !soundBankLocked);
        TextView midiSoundBankValue =
                (TextView) midiSoundBankRow.getChildAt(midiSoundBankRow.getChildCount() - 1);
        midiSoundBankValue.setContentDescription(midiSoundBankLabel);
        contentColumn.addView(preferencesSurface);

        MoreGlassCard appearanceSurface = moreCard();
        LinearLayout appearanceCard = appearanceSurface.content;
        addMoreSection(appearanceCard, vietnamese ? "Giao diện" : "Appearance");
        boolean frostedGlassSupported = Build.VERSION.SDK_INT >= MIN_FROSTED_GLASS_API
                && navigationGlassController != null;
        String frostedDescription = frostedGlassSupported
                ? (vietnamese
                        ? "Hiệu ứng Frosted Glass được áp dụng cho các thành phần trong giao diện"
                        : "Frosted Glass is applied to interface elements.")
                : Build.VERSION.SDK_INT < MIN_FROSTED_GLASS_API
                        ? (vietnamese ? "Yêu cầu Android 5.0 trở lên."
                                : "Android 5.0 or later is required.")
                        : (vietnamese ? "Không thể khởi tạo BlurView trên thiết bị này."
                                : "BlurView could not be initialized.");
        addMoreSwitch(appearanceCard, "Kính mờ", frostedDescription,
                AppPreferences.frostedGlassEnabled(this), frostedGlassSupported,
                (context, enabled) -> {
                    AppPreferences.setFrostedGlassEnabled(context, enabled);
                    refreshFrostedGlassAppearance();
                    updateLauncherWallpaperLayer(false);
                    if (currentScreen == TAB_MORE && contentScroll != null) {
                        renderMore(contentScroll.getScrollY());
                    }
                });
        boolean wallpaperOptionsEnabled = isFrostedGlassActive();
        String selectedWallpaper = AppPreferences.launcherWallpaperUri(this);
        boolean hasWallpaper = selectedWallpaper != null && !selectedWallpaper.isEmpty();
        boolean wallpaperBlurEnabled = wallpaperOptionsEnabled && hasWallpaper;
        addMoreSwitch(appearanceCard, "Làm mờ hình nền",
                "Thêm hiệu ứng blur cho hình nền",
                AppPreferences.wallpaperBlurEnabled(this), wallpaperBlurEnabled,
                (context, enabled) -> {
                    AppPreferences.setWallpaperBlurEnabled(context, enabled);
                    updateLauncherWallpaperLayer(false);
                });
        addMoreRow(appearanceCard, "Đổi hình nền",
                "Chọn một hình nền có sẵn trong thư viện điện thoại",
                "Chọn ảnh", view -> chooseLauncherWallpaper(), wallpaperOptionsEnabled);
        if (hasWallpaper) {
            addMoreRow(appearanceCard, "Khôi phục mặc định",
                    "Loại bỏ nền hiện tại, quay về nền gốc của J2MEX",
                    "Khôi phục", view -> clearLauncherWallpaper(),
                    wallpaperOptionsEnabled);
        }
        contentColumn.addView(appearanceSurface);

        MoreGlassCard storageSurface = moreCard();
        LinearLayout storageCard = storageSurface.content;
        addMoreSection(storageCard, vietnamese ? "Lưu trữ" : "Storage");
        String storagePath;
        try {
            storagePath = GameStorage.root(this).getAbsolutePath();
        } catch (IOException error) {
            storagePath = vietnamese
                    ? "Không thể đọc thư mục lưu hiện tại."
                    : "The current storage folder is unavailable.";
        }
        addMoreRow(storageCard,
                vietnamese ? "Cấu hình tùy chỉnh" : "Custom configuration",
                vietnamese ? "Chọn cấu hình mặc định cho game cài mới."
                        : "Choose the default configuration for new games.",
                defaultSettingsProfileLabel(vietnamese),
                view -> showSettingsProfilePopup());
        addMoreRow(storageCard,
                vietnamese ? "Thư mục làm việc" : "Working folder",
                storagePath,
                vietnamese ? "Chọn" : "Choose",
                view -> chooseStorageLocation());
        contentColumn.addView(storageSurface);

        MoreGlassCard infoSurface = moreCard();
        LinearLayout infoCard = infoSurface.content;
        addMoreSection(infoCard, vietnamese ? "Thông tin" : "About");
        addUpdateRow(infoCard);
        addMoreRow(infoCard,
                vietnamese ? "Giới thiệu" : "About",
                vietnamese ? "Tổng quan ứng dụng và giấy phép thành phần."
                        : "Project information and component licenses.",
                vietnamese ? "Xem" : "View", view -> showIntroduction());
        if (BuildConfig.DIAGNOSTIC_BUILD) {
            addMoreRow(infoCard,
                    vietnamese ? "Chẩn đoán tay cầm" : "Controller diagnostics",
                    vietnamese
                            ? "Ghi lại phím D-pad và trục analog để kiểm tra tay cầm."
                            : "Record D-pad keys and analog axes to inspect a controller.",
                    vietnamese ? "Mở" : "Open",
                    view -> startActivity(new Intent(this,
                            ControllerInputDiagnosticsActivity.class)));
        }
        contentColumn.addView(infoSurface);

        restoreContentScroll(restoreY);
    }

    private void setLatestLogExportRowEnabled(boolean enabled) {
        if (latestLogExportRow == null) return;
        latestLogExportRow.setEnabled(enabled);
        latestLogExportRow.setClickable(enabled);
        latestLogExportRow.setFocusable(enabled);
        latestLogExportRow.setBackground(enabled ? rounded(Color.TRANSPARENT, 10, 0) : null);
        latestLogExportRow.setOnClickListener(enabled
                ? view -> HostFiles.requestLog(this) : null);
        if (latestLogExportRow instanceof LinearLayout) {
            LinearLayout row = (LinearLayout) latestLogExportRow;
            if (row.getChildCount() > 0 && row.getChildAt(0) instanceof LinearLayout) {
                LinearLayout textColumn = (LinearLayout) row.getChildAt(0);
                if (textColumn.getChildCount() > 0
                        && textColumn.getChildAt(0) instanceof TextView) {
                    ((TextView) textColumn.getChildAt(0)).setTextColor(
                            enabled ? COLOR_TEXT : COLOR_DESCRIPTION);
                }
                if (textColumn.getChildCount() > 1
                        && textColumn.getChildAt(1) instanceof TextView) {
                    ((TextView) textColumn.getChildAt(1)).setTextColor(COLOR_DESCRIPTION);
                }
            }
            if (row.getChildCount() > 1 && row.getChildAt(1) instanceof TextView) {
                ((TextView) row.getChildAt(1)).setTextColor(
                        enabled ? COLOR_ACCENT : COLOR_DESCRIPTION);
            }
        }
    }

    static void onRuntimePreferencesUpdated() {
        MainActivity activity = activeInstance;
        if (activity == null) return;
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()
                    || activity.currentScreen != TAB_MORE || activity.contentScroll == null) {
                return;
            }
            activity.renderMore(activity.contentScroll.getScrollY());
        });
    }

    private void restoreContentScroll(int restoreY) {
        int target = Math.max(0, restoreY);
        int generation = ++scrollRestoreGeneration;
        suppressHeaderScrollTracking = true;
        lastContentScrollY = target;
        contentScroll.scrollTo(0, target);
        contentScroll.post(() -> {
            contentScroll.scrollTo(0, target);
            lastContentScrollY = contentScroll.getScrollY();
            if (generation == scrollRestoreGeneration) {
                suppressHeaderScrollTracking = false;
            }
        });
    }

    private MoreGlassCard moreCard() {
        MoreGlassCard card = new MoreGlassCard(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(dp(this, 6), dp(this, 6), dp(this, 6), dp(this, 12));
        card.setLayoutParams(params);
        card.applyAppearance(isFrostedGlassActive());
        moreGlassCards.add(card);
        return card;
    }

    private final class MoreGlassCard extends FrameLayout {
        final LinearLayout content;
        final BlurView glass;
        final BlurViewFacade controller;

        MoreGlassCard(Context context) {
            super(context);
            setClipToOutline(true);
            setOutlineProvider(ViewOutlineProvider.BACKGROUND);

            glass = new BlurView(context);
            glass.setBackground(rounded(Color.TRANSPARENT, 18, 0));
            glass.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            glass.setClipToOutline(true);
            glass.setClickable(false);
            glass.setFocusable(false);
            glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            controller = glass.setupWith(glassBackdropTarget)
                    .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                    .setBlurRadius(GlassEffectLevels.blurRadius(GlassEffectLevels.MORE_CARDS))
                    .setOverlayColor(Color.TRANSPARENT);
            addView(glass, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));

            content = new LinearLayout(context);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setPadding(dp(MainActivity.this, 14), dp(MainActivity.this, 8),
                    dp(MainActivity.this, 14), dp(MainActivity.this, 10));
            addView(content, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            applyAppearance(isFrostedGlassActive());
        }

        void applyAppearance(boolean active) {
            if (active) {
                setBackground(rounded(Color.TRANSPARENT, 18, 0));
                setClipToOutline(true);
                setPadding(0, 0, 0, 0);
                content.setPadding(dp(MainActivity.this, 14), dp(MainActivity.this, 8),
                        dp(MainActivity.this, 14), dp(MainActivity.this, 10));
                setMoreCardMargins(0);
                setElevation(dp(MainActivity.this, 8));
            } else {
                int depth = dp(MainActivity.this, 6);
                int pad = Math.round(depth * 1.7f);
                setBackground(new NeumorphicCardDrawable(
                        COLOR_MORE_CARD_SOLID, 0xFF263144, 0xFF070C13,
                        dp(MainActivity.this, 18), depth, depth));
                setClipToOutline(false);
                setPadding(pad, pad, pad, pad);
                content.setPadding(dp(MainActivity.this, 14), dp(MainActivity.this, 8),
                        dp(MainActivity.this, 14), dp(MainActivity.this, 10));
                setMoreCardMargins(pad);
                setElevation(0);
            }
            controller.setBlurEnabled(active)
                    .setBlurAutoUpdate(active && activityResumed)
                    .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                    .setOverlayColor(active
                            ? GlassEffectLevels.overlayColor(GlassEffectLevels.MORE_CARDS)
                            : Color.TRANSPARENT);
            glass.setVisibility(active ? View.VISIBLE : View.GONE);
        }

        private void setMoreCardMargins(int shadowPadding) {
            ViewGroup.LayoutParams rawParams = getLayoutParams();
            if (!(rawParams instanceof LinearLayout.LayoutParams)) return;
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) rawParams;
            int horizontal = dp(MainActivity.this, 6) - shadowPadding;
            int top = dp(MainActivity.this, 6) - shadowPadding;
            int bottom = dp(MainActivity.this, 12) - shadowPadding;
            params.setMargins(horizontal, top, horizontal, bottom);
            setLayoutParams(params);
        }
    }

    private void updateMoreGlassCards() {
        for (MoreGlassCard card : moreGlassCards) card.applyAppearance(isFrostedGlassActive());
    }

    private void addMoreSection(LinearLayout parent, String title) {
        TextView heading = moreBodyText(title, 13);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        heading.setTextColor(COLOR_ACCENT);
        heading.setPadding(dp(this, 2), dp(this, 6), dp(this, 2), dp(this, 4));
        parent.addView(heading, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void addMoreSwitch(LinearLayout parent, String title, String description,
            boolean checked, MoreSwitchListener listener) {
        addMoreSwitch(parent, title, description, checked, true, listener);
    }

    private void addMoreSwitch(LinearLayout parent, String title, String description,
            boolean checked, boolean enabled, MoreSwitchListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(this, 2), dp(this, 5), dp(this, 2), dp(this, 5));
        parent.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        TextView label = moreBodyText(title, 15);
        label.setTextColor(enabled ? COLOR_TEXT : COLOR_DISABLED_DESCRIPTION);
        textColumn.addView(label);
        TextView detail = moreDescriptionText(description);
        if (!enabled) detail.setTextColor(COLOR_DISABLED_DESCRIPTION);
        detail.setPadding(0, dp(this, 3), dp(this, 6), 0);
        textColumn.addView(detail);
        row.addView(textColumn, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, MORE_ROW_TEXT_WEIGHT));

        LinearLayout actionColumn = new LinearLayout(this);
        actionColumn.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        row.addView(actionColumn, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, MORE_ROW_ACTION_WEIGHT));
        Switch toggle = new Switch(this);
        toggle.setChecked(checked);
        toggle.setThumbTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{COLOR_ACCENT, COLOR_CONTROL_MUTED}));
        toggle.setTrackTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{0xFF5368D8, 0xFF46505D}));
        toggle.setEnabled(enabled);
        toggle.setAlpha(enabled ? 1f : 0.5f);
        actionColumn.addView(toggle, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(this, 48)));
        if (enabled) {
            toggle.setOnCheckedChangeListener((button, value) -> listener.set(this, value));
        }
        row.setContentDescription(AppLocalization.text(this, title) + ". "
                + AppLocalization.text(this, description));
        if (enabled) row.setOnClickListener(view -> toggle.setChecked(!toggle.isChecked()));
        row.setEnabled(enabled);
    }

    private interface MoreSwitchListener {
        void set(Context context, boolean enabled);
    }

    private LinearLayout addMoreRow(LinearLayout parent, String title, String description,
            String value, View.OnClickListener listener) {
        return addMoreRow(parent, title, description, value, listener, true);
    }

    private LinearLayout addMoreRow(LinearLayout parent, String title, String description,
            String value, View.OnClickListener listener, boolean enabled) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(this, 2), dp(this, 10), dp(this, 2), dp(this, 10));
        TextView label = moreBodyText(title, 15);
        label.setTextColor(listener != null && enabled
                ? COLOR_TEXT : COLOR_DISABLED_DESCRIPTION);
        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        textColumn.addView(label);
        if (description != null && !description.isEmpty()) {
            TextView detail = moreDescriptionText(description);
            detail.setTextColor(enabled ? COLOR_DESCRIPTION : COLOR_DISABLED_DESCRIPTION);
            detail.setPadding(0, dp(this, 3), dp(this, 4), 0);
            textColumn.addView(detail);
        }
        boolean hasValue = value != null && !value.isEmpty();
        row.addView(textColumn, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                hasValue ? MORE_ROW_TEXT_WEIGHT : 1f));
        if (value != null && !value.isEmpty()) {
            TextView valueView = moreBodyText(value, 13);
            valueView.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            valueView.setTextColor(listener != null && enabled
                    ? COLOR_ACCENT : COLOR_DISABLED_DESCRIPTION);
            valueView.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            setMoreActionLabel(valueView, AppLocalization.text(this, value));
            row.addView(valueView, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, MORE_ROW_ACTION_WEIGHT));
        }
        if (listener != null && enabled) {
            row.setClickable(true);
            row.setFocusable(true);
            row.setBackground(rounded(Color.TRANSPARENT, 10, 0));
            row.setOnClickListener(listener);
        } else {
            row.setClickable(false);
            row.setFocusable(false);
        }
        row.setEnabled(enabled);
        parent.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private void addUpdateRow(LinearLayout parent) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(this, 2), dp(this, 10), dp(this, 2), dp(this, 10));
        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        textColumn.addView(moreBodyText("Cập nhật", 15));
        updateDescription = moreDescriptionText("Chưa kiểm tra phiên bản mới");
        updateDescription.setPadding(0, dp(this, 3), dp(this, 4), 0);
        textColumn.addView(updateDescription);
        row.addView(textColumn, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, MORE_ROW_TEXT_WEIGHT));
        updateAction = moreBodyText(availableUpdate == null ? "Kiểm tra" : "Tải về", 13);
        updateAction.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        updateAction.setTextColor(COLOR_ACCENT);
        updateAction.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        setMoreActionLabel(updateAction,
                AppLocalization.text(this, availableUpdate == null ? "Kiểm tra" : "Tải về"));
        row.addView(updateAction, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, MORE_ROW_ACTION_WEIGHT));
        row.setClickable(true);
        row.setFocusable(true);
        row.setBackground(rounded(Color.TRANSPARENT, 10, 0));
        row.setOnClickListener(view -> showUpdateCheck());
        parent.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        refreshUpdateRow();
    }

    private void refreshUpdateRow() {
        if (updateDescription == null || updateAction == null) return;
        String state = checkingForUpdate ? "Đang kiểm tra cập nhật…"
                : availableUpdate != null ? "Đã có bản cập nhật mới"
                : "Chưa kiểm tra phiên bản mới";
        updateDescription.setText(AppLocalization.text(this, state));
        setMoreActionLabel(updateAction, AppLocalization.text(this,
                availableUpdate == null ? "Kiểm tra" : "Tải về"));
    }

    private static final class MoreActionLabelState {
        String fullText;
        View.OnLayoutChangeListener listener;
    }

    private void setMoreActionLabel(TextView view, String fullText) {
        Object tag = view.getTag();
        MoreActionLabelState state = tag instanceof MoreActionLabelState
                ? (MoreActionLabelState) tag : new MoreActionLabelState();
        if (state.listener != null) view.removeOnLayoutChangeListener(state.listener);
        state.fullText = fullText;
        view.setTag(state);
        view.setSingleLine(true);
        view.setEllipsize(null);
        view.setText(fullText);
        view.setContentDescription(fullText);
        if (state.listener == null) {
            state.listener = (target, left, top, right, bottom,
                    oldLeft, oldTop, oldRight, oldBottom) ->
                    fitMoreActionLabel(view, state);
        }
        view.addOnLayoutChangeListener(state.listener);
        view.post(() -> fitMoreActionLabel(view, state));
    }

    private void fitMoreActionLabel(TextView view, MoreActionLabelState state) {
        int availableWidth = view.getWidth()
                - view.getTotalPaddingLeft() - view.getTotalPaddingRight();
        if (availableWidth <= 0) return;
        String fitted = fitTextWithLiteralDots(
                state.fullText, view.getPaint(), availableWidth, 1);
        if (!fitted.contentEquals(view.getText())) view.setText(fitted);
    }

    private TextView moreBodyText(String value, int size) {
        TextView text = new TextView(this);
        text.setText(AppLocalization.text(this, value));
        text.setTextColor(COLOR_TEXT);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        text.setLineSpacing(dp(this, 2), 1f);
        return text;
    }

    private TextView moreDescriptionText(String value) {
        TextView text = moreBodyText(value, 12);
        text.setTextColor(COLOR_DESCRIPTION);
        return text;
    }

    private String languageChoiceLabel() {
        int choice = AppPreferences.languageChoice(this);
        if (choice == 1) return "Tiếng Việt";
        if (choice == 2) return "English";
        boolean vietnamese = "Tiếng Việt".equals(AppPreferences.automaticLanguage(this));
        return vietnamese ? "Mặc định" : "System";
    }

    private void showLanguagePopup() {
        boolean vietnamese = "Tiếng Việt".equals(AppPreferences.automaticLanguage(this));
        String[] options = vietnamese
                ? new String[]{"Theo cài đặt hệ thống", "English", "Tiếng Việt"}
                : new String[]{"System default", "English", "Tiếng Việt"};
        LinearLayout panel = collectionModalPanel(
                vietnamese ? "Ngôn ngữ J2MEX" : "J2MEX language");
        LinearLayout choices = new LinearLayout(this);
        choices.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams choicesParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        choicesParams.topMargin = dp(this, 8);
        panel.addView(choices, choicesParams);
        int selected = AppPreferences.languageChoice(this);
        for (int i = 0; i < options.length; i++) {
            final int choice = i == 0 ? 0 : i == 1 ? 2 : 1;
            RadioButton option = new RadioButton(this);
            option.setText(options[i]);
            option.setTextColor(COLOR_TEXT);
            option.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            option.setButtonTintList(new ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{COLOR_ACCENT, COLOR_CONTROL_MUTED}));
            option.setMinHeight(dp(this, AppPopupDimensions.MORE_OPTION_ROW_HEIGHT_DP));
            option.setPadding(dp(this, 6), 0, dp(this, 4), 0);
            option.setChecked(choice == selected);
            option.setFocusable(false);
            option.setFocusableInTouchMode(false);
            option.setBackgroundColor(Color.TRANSPARENT);
            choices.addView(option, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            option.setOnClickListener(view -> {
                AppPreferences.setLanguageChoice(this, choice);
                if (activeStyledPopup != null) activeStyledPopup.dismiss();
                recreate();
            });
        }
        showModalPopup(panel, false);
    }

    private String defaultSettingsProfileLabel(boolean vietnamese) {
        try {
            GameSettingsProfileLibrary.Profile profile =
                    GameSettingsProfileLibrary.defaultProfile(this);
            if (profile != null) {
                return profile.name.length() <= 14
                        ? profile.name : profile.name.substring(0, 12).trim() + "...";
            }
        } catch (IOException error) {
            android.util.Log.e("MainActivity", "Could not read configuration profiles", error);
        }
        return vietnamese ? "Mặc định" : "Default";
    }

    private void showSettingsProfilePopup() {
        showSettingsProfilePopup(0);
    }

    private void showSettingsProfilePopup(int restoreScrollY) {
        boolean vietnamese = "Tiếng Việt".equals(AppPreferences.automaticLanguage(this));
        List<GameSettingsProfileLibrary.Profile> profiles;
        String defaultId;
        try {
            profiles = GameSettingsProfileLibrary.all(this);
            GameSettingsProfileLibrary.Profile selected =
                    GameSettingsProfileLibrary.defaultProfile(this);
            defaultId = selected == null ? null : selected.id;
        } catch (IOException error) {
            showSettingsProfileError(error);
            return;
        }
        LinearLayout panel = collectionModalPanel(
                vietnamese ? "Cấu hình tùy chỉnh" : "Custom configuration");
        panel.setPadding(dp(this, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(this, AppPopupDimensions.INFO_PANEL_TOP_PADDING_DP),
                dp(this, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(this, AppPopupDimensions.INFO_PANEL_BOTTOM_PADDING_DP));

        ScrollView listScroll = new EdgeFadeScrollView(this);
        listScroll.setFillViewport(false);
        listScroll.setVerticalScrollBarEnabled(false);
        LinearLayout choices = new LinearLayout(this);
        choices.setOrientation(LinearLayout.VERTICAL);
        listScroll.addView(choices, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        addSettingsProfileOption(choices, vietnamese ? "Mặc định" : "Default",
                null, defaultId == null, listScroll);
        for (GameSettingsProfileLibrary.Profile profile : profiles)
            addSettingsProfileOption(choices, profile.name, profile,
                    profile.id.equals(defaultId), listScroll);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(this, choices.getChildCount() * AppPopupDimensions.MORE_OPTION_ROW_HEIGHT_DP));
        listParams.topMargin = dp(this, 8);
        panel.addView(listScroll, listParams);

        TextView cancel = styledActionButton(vietnamese ? "Hủy" : "Cancel", false);
        TextView create = styledActionButton(vietnamese ? "Tạo mới" : "Create new", true);
        AppPopupFooter.add(this, panel, null, cancel, create);
        int popupWidth = AppPopupViewport.popupWidth(this);
        fitModalScrollView(panel, listScroll, popupWidth, modalViewportHeightPx());
        PopupWindow popup = showModalPopup(panel, false);
        if (restoreScrollY > 0) {
            listScroll.post(() -> {
                if (popup.isShowing()) listScroll.scrollTo(0, restoreScrollY);
            });
        }
        cancel.setOnClickListener(view -> popup.dismiss());
        create.setOnClickListener(view -> {
            popup.dismiss();
            openSettingsProfileEditor("");
        });
    }

    private void addSettingsProfileOption(LinearLayout parent, String label,
            GameSettingsProfileLibrary.Profile profile, boolean selected,
            ScrollView parentScroll) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        RadioButton option = new RadioButton(this) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                if (MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED) {
                    int availableWidth = Math.max(0, MeasureSpec.getSize(widthMeasureSpec)
                            - getCompoundPaddingLeft() - getCompoundPaddingRight());
                    String fitted = fitMidiSoundBankLabel(label, getPaint(), availableWidth);
                    if (!fitted.contentEquals(getText())) setText(fitted);
                }
                super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            }
        };
        option.setText(label);
        option.setContentDescription(label);
        option.setTextColor(COLOR_TEXT);
        option.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        option.setSingleLine(true);
        option.setButtonTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{COLOR_ACCENT, COLOR_CONTROL_MUTED}));
        option.setMinHeight(dp(this, AppPopupDimensions.MORE_OPTION_ROW_HEIGHT_DP));
        option.setPadding(dp(this, 4), 0, dp(this, 4), 0);
        option.setChecked(selected);
        option.setFocusable(false);
        option.setFocusableInTouchMode(false);
        option.setBackgroundColor(Color.TRANSPARENT);
        row.addView(option, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (profile != null) {
            ImageView edit = settingsProfileIcon(R.drawable.google_icon_edit, "Sửa hồ sơ");
            row.addView(edit);
            edit.setOnClickListener(view -> {
                if (activeStyledPopup != null) activeStyledPopup.dismiss();
                openSettingsProfileEditor(profile.id);
            });
            ImageView remove = settingsProfileIcon(R.drawable.google_icon_delete, "Xóa hồ sơ");
            remove.setTranslationX(dp(this, 8));
            edit.setTranslationX(dp(this, 8));
            row.addView(remove);
            remove.setOnClickListener(view -> showDeleteSettingsProfileConfirmation(
                    profile, parentScroll.getScrollY()));
        }
        parent.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        View.OnClickListener choose = view -> {
            try {
                GameSettingsProfileLibrary.setDefault(profile == null ? null : profile.id);
            } catch (IOException error) {
                showSettingsProfileError(error);
            }
            if (activeStyledPopup != null) activeStyledPopup.dismiss();
            refreshMoreScreen();
        };
        option.setOnClickListener(choose);
        row.setOnClickListener(choose);
    }

    private ImageView settingsProfileIcon(int drawable, String description) {
        ImageView icon = new ImageView(this);
        icon.setImageResource(drawable);
        icon.setImageTintList(ColorStateList.valueOf(COLOR_DESCRIPTION));
        icon.setScaleType(ImageView.ScaleType.CENTER);
        icon.setContentDescription(AppLocalization.text(this, description));
        icon.setClickable(true);
        icon.setFocusable(true);
        icon.setMinimumWidth(dp(this, 48));
        icon.setMinimumHeight(dp(this, 48));
        return icon;
    }

    private void showDeleteSettingsProfileConfirmation(
            GameSettingsProfileLibrary.Profile profile, int parentScrollY) {
        boolean vietnamese = "Tiếng Việt".equals(AppPreferences.automaticLanguage(this));
        LinearLayout panel = collectionModalPanel(
                vietnamese ? "Xóa hồ sơ?" : "Delete profile?");
        TextView message = moreDescriptionText(vietnamese
                ? "“" + profile.name + "” sẽ bị xóa. Game đã cài không thay đổi."
                : "“" + profile.name + "” will be deleted. Installed games won't change.");
        message.setPadding(0, dp(this, 10), 0, 0);
        panel.addView(message);
        TextView cancel = styledActionButton(vietnamese ? "Hủy" : "Cancel", false);
        TextView confirm = styledActionButton(vietnamese ? "Xác nhận" : "Confirm", true);
        AppPopupFooter.add(this, panel, null, cancel, confirm);
        PopupWindow previous = activeStyledPopup;
        Runnable returnToParent = previous != null && previous.isShowing()
                ? () -> showSettingsProfilePopup(parentScrollY) : null;
        PopupWindow popup = showConfirmationPopup(panel, returnToParent);
        cancel.setOnClickListener(view -> popup.dismiss());
        confirm.setOnClickListener(view -> {
            try {
                GameSettingsProfileLibrary.delete(this, profile.id);
                Toast.makeText(this, AppLocalization.text(this, "Đã xóa hồ sơ."),
                        Toast.LENGTH_SHORT).show();
            } catch (IOException error) {
                showSettingsProfileError(error);
            }
            refreshMoreScreen();
            popup.dismiss();
        });
    }

    private void openSettingsProfileEditor(String profileId) {
        Intent intent = new Intent(this, GameSettingsActivity.class);
        intent.putExtra(GameSettingsActivity.EXTRA_PROFILE_ID, profileId);
        startActivityForResult(intent, REQUEST_SETTINGS_PROFILE);
    }

    private void refreshMoreScreen() {
        if (currentScreen == TAB_MORE && contentScroll != null)
            renderMore(contentScroll.getScrollY());
    }

    private void showSettingsProfileError(IOException error) {
        android.util.Log.e("MainActivity", "Configuration profile action failed", error);
        Toast.makeText(this, AppLocalization.text(this, error.getMessage()),
                Toast.LENGTH_LONG).show();
    }

    private void showMidiSoundFontPopup() {
        showMidiSoundFontPopup(0);
    }

    private void showMidiSoundFontPopup(int restoreScrollY) {
        if (isMidiSoundBankLocked()) {
            Toast.makeText(this, AppLocalization.text(this,
                    "Không thể đổi ngân hàng âm thanh khi game đang chạy."),
                    Toast.LENGTH_LONG).show();
            return;
        }
        boolean vietnamese = "Tiếng Việt".equals(AppPreferences.automaticLanguage(this));
        LinearLayout panel = collectionModalPanel(
                vietnamese ? "Trình phát MIDI" : "MIDI player");
        panel.setPadding(dp(this, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(this, AppPopupDimensions.INFO_PANEL_TOP_PADDING_DP),
                dp(this, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(this, AppPopupDimensions.INFO_PANEL_BOTTOM_PADDING_DP));

        String selectedPath = migrateLegacyMidiSoundBank();
        File directory = SoundFontFileStore.directory(Environment.getExternalStorageDirectory());
        ScrollView listScroll = new ScrollView(this);
        listScroll.setFillViewport(false);
        LinearLayout choices = new LinearLayout(this);
        choices.setOrientation(LinearLayout.VERTICAL);
        listScroll.addView(choices, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addMidiSoundBankOption(choices,
                vietnamese ? "Android (mặc định)" : "Android (default)",
                null, selectedPath == null, null);
        boolean selectedBankListed = selectedPath == null;
        List<File> banks = SoundFontFileStore.list(directory);
        for (File bank : banks) {
            boolean selected = bank.getAbsolutePath().equals(selectedPath);
            selectedBankListed |= selected;
            addMidiSoundBankOption(choices,
                    bank.getName(),
                    bank.getAbsolutePath(), selected, bank);
        }
        if (selectedPath != null && !selectedBankListed) {
            File legacy = new File(selectedPath);
            addMidiSoundBankOption(choices, legacy.getName(), selectedPath, true, null);
        }

        int estimatedListHeight = dp(this, Math.max(1, choices.getChildCount())
                * AppPopupDimensions.MORE_OPTION_ROW_HEIGHT_DP);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, estimatedListHeight);
        listParams.topMargin = dp(this, 8);
        panel.addView(listScroll, listParams);

        TextView cancelButton = styledActionButton(vietnamese ? "Hủy" : "Cancel", false);
        TextView importButton = styledActionButton(
                vietnamese ? "Nhập từ bộ nhớ" : "Import from storage", true);
        AppPopupFooter.add(this, panel, null, cancelButton, importButton);
        fitModalScrollView(panel, listScroll,
                AppPopupViewport.popupWidth(this), modalViewportHeightPx());
        PopupWindow popup = showModalPopup(panel, false);
        if (restoreScrollY > 0) {
            listScroll.post(() -> {
                if (popup.isShowing()) listScroll.scrollTo(0, restoreScrollY);
            });
        }
        cancelButton.setOnClickListener(view -> popup.dismiss());
        importButton.setOnClickListener(view -> {
            popup.dismiss();
            chooseMidiSoundFont();
        });
    }

    private void addMidiSoundBankOption(LinearLayout parent, String label, String path,
            boolean selected, File deletableBank) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        RadioButton option = new RadioButton(this) {
            private String fullLabel = label;

            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int widthMode = MeasureSpec.getMode(widthMeasureSpec);
                if (widthMode == MeasureSpec.EXACTLY || widthMode == MeasureSpec.AT_MOST) {
                    int availableWidth = Math.max(0, MeasureSpec.getSize(widthMeasureSpec)
                            - getCompoundPaddingLeft() - getCompoundPaddingRight());
                    String fittedLabel = fitMidiSoundBankLabel(
                            fullLabel, getPaint(), availableWidth);
                    if (!fittedLabel.contentEquals(getText())) setText(fittedLabel);
                }
                super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            }
        };
        option.setText(label);
        option.setContentDescription(label);
        option.setTextColor(COLOR_TEXT);
        option.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        option.setSingleLine(true);
        option.setEllipsize(null);
        option.setButtonTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{COLOR_ACCENT, COLOR_CONTROL_MUTED}));
        option.setMinHeight(dp(this, AppPopupDimensions.MORE_OPTION_ROW_HEIGHT_DP));
        option.setPadding(dp(this, 4), 0, dp(this, 4), 0);
        option.setChecked(selected);
        option.setFocusable(false);
        option.setFocusableInTouchMode(false);
        option.setBackgroundColor(Color.TRANSPARENT);
        row.addView(option, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (deletableBank != null) {
            ImageView remove = new ImageView(this);
            remove.setImageResource(R.drawable.google_icon_delete);
            remove.setImageTintList(ColorStateList.valueOf(COLOR_DESCRIPTION));
            remove.setScaleType(ImageView.ScaleType.CENTER);
            remove.setContentDescription(AppLocalization.text(this, "Xóa"));
            remove.setBackgroundColor(Color.TRANSPARENT);
            remove.setClickable(true);
            remove.setFocusable(true);
            remove.setMinimumWidth(dp(this, 48));
            remove.setMinimumHeight(dp(this, 48));
            remove.setTranslationX(dp(this, 8));
            row.addView(remove);
            remove.setOnClickListener(view -> showDeleteMidiSoundBankConfirmation(
                    deletableBank, parent.getParent() instanceof ScrollView
                            ? ((ScrollView) parent.getParent()).getScrollY() : 0));
        }
        parent.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        View.OnClickListener choose = view -> {
            if (isMidiSoundBankLocked()) {
                if (activeStyledPopup != null) activeStyledPopup.dismiss();
                Toast.makeText(this, AppLocalization.text(this,
                        "Không thể đổi ngân hàng âm thanh khi game đang chạy."),
                        Toast.LENGTH_LONG).show();
                return;
            }
            AppPreferences.setMidiSoundFontPath(this, path);
            if (activeStyledPopup != null) activeStyledPopup.dismiss();
            if (currentScreen == TAB_MORE && contentScroll != null)
                renderMore(contentScroll.getScrollY());
        };
        option.setOnClickListener(choose);
        row.setOnClickListener(choose);
    }

    private String fitMidiSoundBankLabel(String label, TextPaint paint, int availableWidth) {
        if (availableWidth <= 0 || paint.measureText(label) <= availableWidth) return label;
        final String ellipsis = "...";
        if (paint.measureText(ellipsis) > availableWidth) return ellipsis;
        int end = label.length();
        while (end > 0) {
            end -= Character.charCount(label.codePointBefore(end));
            String candidate = label.substring(0, end) + ellipsis;
            if (paint.measureText(candidate) <= availableWidth) return candidate;
        }
        return ellipsis;
    }

    private String midiSoundBankSummaryLabel(String selectedPath, boolean vietnamese) {
        if (selectedPath == null) return "Android";
        File selected = new File(selectedPath);
        return SoundFontFileStore.isUsable(selected)
                ? selected.getName()
                : (vietnamese ? "Không khả dụng" : "Unavailable");
    }

    private void showDeleteMidiSoundBankConfirmation(File bank, int parentScrollY) {
        boolean vietnamese = "Tiếng Việt".equals(AppPreferences.automaticLanguage(this));
        LinearLayout panel = collectionModalPanel(vietnamese ? "Xóa chứ?" : "Delete it?");
        TextView message = moreDescriptionText((vietnamese
                ? "Xóa " : "Delete ")
                + bank.getName()
                + (vietnamese
                        ? " khỏi thư mục lưu trữ?"
                        : " from the storage folder?"));
        message.setTextColor(COLOR_DESCRIPTION);
        message.setPadding(0, dp(this, 10), 0, 0);
        panel.addView(message);
        TextView cancel = styledActionButton(vietnamese ? "Hủy" : "Cancel", false);
        TextView confirm = styledActionButton(vietnamese ? "Xác nhận" : "Confirm", true);
        AppPopupFooter.add(this, panel, null, cancel, confirm);
        PopupWindow previous = activeStyledPopup;
        Runnable returnToParent = previous != null && previous.isShowing()
                ? () -> showMidiSoundFontPopup(parentScrollY) : null;
        PopupWindow popup = showConfirmationPopup(panel, returnToParent);
        cancel.setOnClickListener(view -> popup.dismiss());
        confirm.setOnClickListener(view -> {
            if (isMidiSoundBankLocked()) {
                Toast.makeText(this, AppLocalization.text(this,
                        "Không thể xóa ngân hàng âm thanh khi game đang chạy."),
                        Toast.LENGTH_LONG).show();
                popup.dismiss();
                return;
            }
            worker.execute(() -> {
                try {
                    File directory = SoundFontFileStore.directory(
                            Environment.getExternalStorageDirectory());
                    String selected = AppPreferences.midiSoundFontPath(this);
                    SoundFontFileStore.delete(directory, bank);
                    if (bank.getAbsolutePath().equals(selected))
                        AppPreferences.setMidiSoundFontPath(this, null);
                    mainHandler.post(() -> {
                        Toast.makeText(this, AppLocalization.text(this, "Đã xóa."),
                                Toast.LENGTH_SHORT).show();
                        if (currentScreen == TAB_MORE && contentScroll != null)
                            renderMore(contentScroll.getScrollY());
                        popup.dismiss();
                    });
                } catch (IOException error) {
                    mainHandler.post(() -> Toast.makeText(this,
                            AppLocalization.text(this, "Không thể xóa tệp."),
                            Toast.LENGTH_LONG).show());
                    mainHandler.post(popup::dismiss);
                    android.util.Log.e("MainActivity", "Could not delete MIDI soundbank", error);
                }
            });
        });
    }

    private void chooseMidiSoundFont() {
        if (isMidiSoundBankLocked()) {
            Toast.makeText(this, AppLocalization.text(this,
                    "Không thể nhập ngân hàng âm thanh khi game đang chạy."),
                    Toast.LENGTH_LONG).show();
            return;
        }
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        picker.addCategory(Intent.CATEGORY_OPENABLE);
        picker.setType("*/*");
        picker.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivityForResult(picker, PICK_MIDI_SOUNDFONT);
        } catch (android.content.ActivityNotFoundException error) {
            Toast.makeText(this, AppLocalization.isEnglish(this)
                    ? "No file picker is available." : "Không thể mở bộ chọn tệp.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void importMidiSoundFont(Uri uri) {
        if (isMidiSoundBankLocked()) {
            Toast.makeText(this, AppLocalization.text(this,
                    "Không thể nhập ngân hàng âm thanh khi game đang chạy."),
                    Toast.LENGTH_LONG).show();
            return;
        }
        worker.execute(() -> {
            try {
                String path = copyMidiSoundFont(uri);
                mainHandler.post(() -> {
                    AppPreferences.setMidiSoundFontPath(this, path);
                    Toast.makeText(this, AppLocalization.isEnglish(this)
                            ? "MIDI soundbank imported and selected."
                            : "Đã nhập và chọn ngân hàng âm thanh MIDI.",
                            Toast.LENGTH_SHORT).show();
                    if (currentScreen == TAB_MORE && contentScroll != null)
                        renderMore(contentScroll.getScrollY());
                });
            } catch (IOException error) {
                mainHandler.post(() -> {
                    String message = AppLocalization.isEnglish(this)
                            ? "Could not import the SF2/DLS soundbank."
                            : "Không thể nhập ngân hàng âm thanh SF2/DLS.";
                    Toast.makeText(this, message,
                            Toast.LENGTH_LONG).show();
                    android.util.Log.e("MainActivity", "Could not import MIDI soundbank", error);
                });
            }
        });
    }

    private String copyMidiSoundFont(Uri uri) throws IOException {
        if (isMidiSoundBankLocked())
            throw new IOException("Cannot import a MIDI soundbank while a game is running");
        File directory = SoundFontFileStore.directory(Environment.getExternalStorageDirectory());
        String displayName = midiSoundBankDisplayName(uri);
        try (java.io.InputStream input = getContentResolver().openInputStream(uri)) {
            return SoundFontFileStore.importBank(input, displayName, directory).getAbsolutePath();
        }
    }

    private String midiSoundBankDisplayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (column >= 0) {
                    String name = cursor.getString(column);
                    if (name != null && !name.trim().isEmpty()) return name;
                }
            }
        } catch (RuntimeException error) {
            android.util.Log.w("MainActivity", "Could not read soundbank filename", error);
        }
        return "soundfont.sf2";
    }

    private String migrateLegacyMidiSoundBank() {
        String selectedPath = AppPreferences.midiSoundFontPath(this);
        if (selectedPath == null || selectedPath.isEmpty()) return null;
        File selected = new File(selectedPath);
        if (!SoundFontFileStore.isUsable(selected)) return selectedPath;
        File directory = SoundFontFileStore.directory(Environment.getExternalStorageDirectory());
        if (SoundFontFileStore.isInside(selected, directory)) return selected.getAbsolutePath();
        if (!selectedPath.equals(pendingMidiSoundBankMigrationPath)) {
            pendingMidiSoundBankMigrationPath = selectedPath;
            worker.execute(() -> {
                String migratedPath = null;
                try (java.io.InputStream input = new java.io.FileInputStream(selected)) {
                    migratedPath = SoundFontFileStore.importBank(
                            input, selected.getName(), directory).getAbsolutePath();
                } catch (IOException error) {
                    android.util.Log.w("MainActivity",
                            "Could not migrate the old private MIDI soundbank", error);
                }
                final String completedPath = migratedPath;
                mainHandler.post(() -> {
                    if (selectedPath.equals(pendingMidiSoundBankMigrationPath))
                        pendingMidiSoundBankMigrationPath = null;
                    if (completedPath == null
                            || !selectedPath.equals(AppPreferences.midiSoundFontPath(this)))
                        return;
                    AppPreferences.setMidiSoundFontPath(this, completedPath);
                    if (currentScreen == TAB_MORE && contentScroll != null)
                        renderMore(contentScroll.getScrollY());
                });
            });
        }
        return selectedPath;
    }

    private boolean isMidiSoundBankLocked() {
        pruneStaleRuntimeSessions();
        return !RuntimeSessionStore.list(this).isEmpty();
    }

    private void updateNavigationLanguage() {
        boolean vietnamese = "Tiếng Việt".equals(AppPreferences.automaticLanguage(this));
        String[] labels = vietnamese
                ? new String[]{"Trang chủ", "Bộ sưu tập", "Tác vụ", "Tìm kiếm", "Khác"}
                : new String[]{"Home", "Collections", "Tasks", "Search", "More"};
        for (int i = 0; i < navigationItems.length; i++) {
            if (navigationItems[i] == null) continue;
            NavigationState state = (NavigationState) navigationItems[i].getTag();
            state.label.setText(labels[i]);
            navigationItems[i].setContentDescription(labels[i]);
        }
    }

    private View createCollectionCard(GameCollectionStore.Collection collection,
            Set<String> runningSessionPaths) {
        boolean useGlass = isFrostedGlassActive() && glassBackdropTarget != null;
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int shadowDepth = useGlass ? 0 : dp(this, 6);
        int shadowPadding = Math.round(shadowDepth * 1.7f);
        card.setBackground(useGlass
                ? rounded(Color.TRANSPARENT, 16, 0)
                : new NeumorphicCardDrawable(
                        COLOR_MORE_CARD_SOLID, 0xFF263144, 0xFF070C13,
                        dp(this, 16), shadowDepth, shadowDepth));
        card.setClipToOutline(false);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.setMargins(dp(this, 2) - shadowPadding,
                dp(this, COLLECTION_CARD_TOP_GAP_DP) - shadowPadding,
                dp(this, 2) - shadowPadding,
                dp(this, COLLECTION_CARD_BOTTOM_GAP_DP) - shadowPadding);
        FrameLayout glassCard = null;
        if (useGlass) {
            glassCard = new FrameLayout(this);
            glassCard.setBackground(rounded(Color.TRANSPARENT, 16, 0));
            glassCard.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            glassCard.setClipToOutline(true);
            glassCard.setElevation(dp(this, 8));
            glassCard.setLayoutParams(cardParams);

            BlurView glass = new BlurView(this);
            glass.setBackground(rounded(Color.TRANSPARENT, 16, 0));
            glass.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            glass.setClipToOutline(true);
            glass.setClickable(false);
            glass.setFocusable(false);
            glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            BlurViewFacade controller = glass.setupWith(glassBackdropTarget)
                    .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                    .setBlurRadius(GlassEffectLevels.blurRadius(GlassEffectLevels.MORE_CARDS))
                    .setOverlayColor(GlassEffectLevels.overlayColor(GlassEffectLevels.MORE_CARDS))
                    .setBlurAutoUpdate(activityResumed);
            collectionGlassControllers.add(controller);
            glassCard.addView(glass, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            card.setPadding(shadowPadding, shadowPadding, shadowPadding, shadowPadding);
            card.setLayoutParams(cardParams);
        }

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);

        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        headerRow.setPadding(dp(this, 14), dp(this, 6), dp(this, 8), dp(this, 6));
        headerRow.setMinimumHeight(dp(this, 64));

        IconView folder = new IconView(this, IconView.FOLDER);
        folder.setActive(true);
        headerRow.addView(folder, new LinearLayout.LayoutParams(dp(this, 25), dp(this, 25)));

        TextView name = new TextView(this);
        setTextWithLiteralDots(name, collection.name, 1);
        name.setContentDescription(collection.name);
        name.setTextColor(COLOR_TEXT);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        nameParams.leftMargin = dp(this, 14);
        headerRow.addView(name, nameParams);

        FrameLayout edit = collectionIconButton(IconView.EDIT, "Chỉnh sửa " + collection.name);
        edit.setOnClickListener(v -> showCollectionActions(edit, collection));
        headerRow.addView(edit, new LinearLayout.LayoutParams(dp(this, 42), dp(this, 48)));

        FrameLayout expand = collectionIconButton(IconView.CHEVRON,
                collection.expanded ? "Thu gọn bộ sưu tập" : "Mở bộ sưu tập");
        expand.setRotation(collection.expanded ? 180f : 0f);
        expand.setOnClickListener(v -> {
            toggleCollectionExpansion(collection, body, expand);
        });
        headerRow.addView(expand, new LinearLayout.LayoutParams(dp(this, 42), dp(this, 48)));
        headerRow.setOnClickListener(v -> {
            toggleCollectionExpansion(collection, body, expand);
        });
        card.addView(headerRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ArrayList<GameLibrary.Game> items = gamesInCollection(collection);
        if (!items.isEmpty()) {
            body.setPadding(0, 0, 0, dp(this, 8));
        }
        if (items.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(AppLocalization.text(this,
                    "Chưa có mục nào trong bộ sưu tập này."));
            empty.setTextColor(COLOR_MUTED);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(this, 16), dp(this, 4), dp(this, 16), dp(this, 20));
            body.addView(empty, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            View divider = new View(this);
            divider.setBackgroundColor(0x333D4A5E);
            LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(this, 1));
            dividerParams.setMargins(dp(this, 14), 0, dp(this, 14), dp(this, 4));
            body.addView(divider, dividerParams);
            if (isLandscape()) {
                GridLayout gameGrid = new GridLayout(this);
                gameGrid.setColumnCount(2);
                gameGrid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
                gameGrid.setUseDefaultMargins(false);
                for (int i = 0; i < items.size(); i++) {
                    gameGrid.addView(createCollectionGameRow(
                                    collection, items.get(i), runningSessionPaths),
                            gridCellParams(i / 2, i % 2));
                }
                body.addView(gameGrid, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            } else {
                for (GameLibrary.Game game : items) {
                    body.addView(createCollectionGameRow(
                                    collection, game, runningSessionPaths),
                            new LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT));
                }
            }
        }
        body.setVisibility(collection.expanded ? View.VISIBLE : View.GONE);
        card.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (glassCard != null) {
            glassCard.addView(card, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return glassCard;
        }
        return card;
    }

    private void toggleCollectionExpansion(GameCollectionStore.Collection collection,
            View body, View arrow) {
        boolean expanding = !collection.expanded;
        collection.expanded = expanding;
        saveCollections();
        TransitionManager.beginDelayedTransition(contentColumn,
                new AutoTransition().setDuration(240)
                        .setInterpolator(new DecelerateInterpolator()));
        body.setVisibility(expanding ? View.VISIBLE : View.GONE);
        arrow.animate().cancel();
        arrow.animate().rotation(expanding ? 180f : 0f)
                .setDuration(220)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    private FrameLayout collectionIconButton(int iconType, String description) {
        return iconButton(this, iconType, description);
    }

    static FrameLayout iconButton(Activity activity, int iconType, String description) {
        FrameLayout button = new FrameLayout(activity);
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.TRANSPARENT);
        background.setCornerRadius(dp(activity, 24));
        button.setBackground(background);
        button.setContentDescription(AppLocalization.text(activity, description));
        button.setClickable(true);
        button.setFocusable(true);
        IconView icon = new IconView(activity, iconType);
        button.addView(icon, new FrameLayout.LayoutParams(dp(activity, 22), dp(activity, 22),
                Gravity.CENTER));
        return button;
    }

    private View createCollectionGameRow(GameCollectionStore.Collection collection,
            GameLibrary.Game game, Set<String> runningSessionPaths) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(this, 14), dp(this, 6), dp(this, 14), dp(this, 6));
        row.setMinimumHeight(dp(this, 62));
        row.setClickable(true);
        row.setFocusable(true);
        boolean runningInBackground =
                isGamePathRunning(game.jar, runningSessionPaths);
        row.setContentDescription(game.title + (runningInBackground
                ? ", " + AppLocalization.text(this, "Đang chạy nền") : "")
                + ", " + AppLocalization.text(this, "Khởi chạy"));

        GameIconView icon = new GameIconView(this);
        icon.setCornerRadiusDp(8);
        icon.setArtwork(game.icon, game.title);
        icon.setGlassAppearance(isFrostedGlassActive());
        icon.setGlassOutlineVisible(false);
        FrameLayout iconFrame = new FrameLayout(this);
        iconFrame.addView(icon, new FrameLayout.LayoutParams(
                dp(this, 46), dp(this, 46)));
        if (runningInBackground) {
            addBackgroundRunningIndicator(iconFrame, icon, dp(this, 46), true);
        }
        row.addView(iconFrame, new LinearLayout.LayoutParams(
                dp(this, 46), dp(this, 46)));

        TextView title = new TextView(this);
        setTextWithLiteralDots(title, game.title, 1);
        title.setTextColor(COLOR_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleParams.leftMargin = dp(this, 12);
        row.addView(title, titleParams);

        row.setOnClickListener(v -> openGame(game));
        row.setOnLongClickListener(v -> {
            RuntimeSessionStore.Session running = findRunningSessionForGame(game);
            ArrayList<String> menuItems = new ArrayList<>(Arrays.asList(
                    "Khởi chạy", "Thiết lập", "Đặt lại dữ liệu", "Gỡ cài đặt",
                    "Đổi tên", "Thông tin"));
            int renamePosition = menuItems.indexOf("Đổi tên");
            int infoPosition = menuItems.indexOf("Thông tin");
            int syncPosition = menuItems.size();
            menuItems.add("Đồng bộ dữ liệu");
            int removePosition = menuItems.size();
            menuItems.add("Gỡ khỏi bộ sưu tập");
            int stopPosition = -1;
            if (running != null) {
                stopPosition = menuItems.size();
                menuItems.add("Dừng lại");
            }
            Set<Integer> disabledPositions = Collections.emptySet();
            if (running != null) {
                disabledPositions = new HashSet<>();
                disabledPositions.add(1);
                disabledPositions.add(2);
                disabledPositions.add(syncPosition);
            }
            final int finalSyncPosition = syncPosition;
            final int finalRenamePosition = renamePosition;
            final int finalInfoPosition = infoPosition;
            final int finalRemovePosition = removePosition;
            final int finalStopPosition = stopPosition;
            showStyledPopup(v, menuItems.toArray(new String[0]),
                    false, false, position -> {
                if (position == 0) {
                    openGame(game);
                } else if (position == 1) {
                    openGameSettings(game.jar, game.title, false);
                } else if (position == 2) {
                    confirmResetGameData(game);
                } else if (position == 3) {
                    confirmUninstallGame(game);
                } else if (position == finalRenamePosition) {
                    showRenameGamePopup(game);
                } else if (position == finalInfoPosition) {
                    showGameInfo(game);
                } else if (position == finalSyncPosition) {
                    showGameDataSyncPicker(game);
                } else if (position == finalStopPosition && running != null) {
                    confirmStopRunningGame(running);
                } else if (position == finalRemovePosition) {
                    collection.gamePaths.remove(gamePath(game));
                    saveCollections();
                    renderCollections(contentScroll.getScrollY());
                }
            }, null, disabledPositions, dp(this, 24), iconFrame);
            return true;
        });
        return row;
    }

    private ArrayList<GameLibrary.Game> gamesInCollection(
            GameCollectionStore.Collection collection) {
        ArrayList<GameLibrary.Game> result = new ArrayList<>();
        for (String path : collection.gamePaths) {
            GameLibrary.Game game = findGameByPath(path);
            if (game != null) result.add(game);
        }
        return result;
    }

    private GameLibrary.Game findGameByPath(String path) {
        for (GameLibrary.Game game : games) {
            if (gamePath(game).equals(path)) return game;
        }
        return null;
    }

    private String gamePath(GameLibrary.Game game) {
        return game.jar.getAbsolutePath();
    }

    private void saveCollections() {
        try {
            GameCollectionStore.save(this, collections);
        } catch (IOException error) {
            showError(error);
        }
    }

    private TextView styledActionButton(String label, boolean primary) {
        TextView button = new TextView(this);
        button.setText(AppLocalization.text(this, label));
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        button.setTypeface(Typeface.create("sans-serif-medium",
                primary ? Typeface.BOLD : Typeface.NORMAL));
        button.setGravity(Gravity.CENTER);
        button.setTextColor(primary ? COLOR_ACCENT : COLOR_MUTED);
        button.setBackgroundColor(Color.TRANSPARENT);
        button.setPadding(dp(this, AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP),
                dp(this, AppPopupDimensions.SPACE_2_DP),
                dp(this, AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP),
                dp(this, AppPopupDimensions.SPACE_2_DP));
        button.setMinHeight(dp(this, AppPopupDimensions.STANDARD_ACTION_MIN_HEIGHT_DP));
        button.setClickable(true);
        button.setFocusable(true);
        return button;
    }

    private TextView styledFilledActionButton(String label) {
        TextView button = new TextView(this);
        button.setText(AppLocalization.text(this, label));
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setGravity(Gravity.CENTER);
        button.setTextColor(COLOR_BACKGROUND);
        button.setBackground(rounded(COLOR_ACCENT, 24, 0));
        button.setPadding(dp(this, 20), dp(this, 12), dp(this, 20), dp(this, 12));
        button.setMinHeight(dp(this, AppPopupDimensions.STANDARD_ACTION_MIN_HEIGHT_DP));
        button.setClickable(true);
        button.setFocusable(true);
        return button;
    }

    private interface CollectionNameListener {
        void onSave(String name);
    }

    private LinearLayout collectionModalPanel(String title) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(this, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(this, AppPopupDimensions.PANEL_TOP_PADDING_DP),
                dp(this, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(this, AppPopupDimensions.PANEL_BOTTOM_PADDING_DP));
        panel.setBackground(rounded(COLOR_SURFACE,
                AppPopupDimensions.PANEL_CORNER_RADIUS_DP, 0));
        panel.setElevation(0);

        TextView heading = new TextView(this);
        heading.setText(AppLocalization.text(this, title));
        heading.setTextColor(COLOR_TEXT);
        heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        panel.addView(heading, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return panel;
    }

    private PopupWindow showModalPopup(View panel, boolean needsInputMethod) {
        return showModalPopup(panel, needsInputMethod, true);
    }

    private PopupWindow showModalPopup(View panel, boolean needsInputMethod,
            boolean dismissOnOutside) {
        return showModalPopup(panel, needsInputMethod, dismissOnOutside,
                new ColorDrawable(Color.TRANSPARENT));
    }

    private PopupWindow showModalPopup(View panel, boolean needsInputMethod,
            boolean dismissOnOutside, Drawable popupBackground) {
        return showModalPopup(panel, needsInputMethod, dismissOnOutside, popupBackground,
                GlassEffectLevels.POPUP);
    }

    private PopupWindow showModalPopup(View panel, boolean needsInputMethod,
            boolean dismissOnOutside, Drawable popupBackground, int glassLevel) {
        return showModalPopup(panel, needsInputMethod, dismissOnOutside,
                popupBackground, glassLevel, popupBlurTarget);
    }

    private PopupWindow showModalPopup(View panel, boolean needsInputMethod,
            boolean dismissOnOutside, Drawable popupBackground, int glassLevel,
            BlurTarget blurSource) {
        return showModalPopup(panel, needsInputMethod, dismissOnOutside, popupBackground,
                glassLevel, blurSource, false);
    }

    private PopupWindow showModalPopup(View panel, boolean needsInputMethod,
            boolean dismissOnOutside, Drawable popupBackground, int glassLevel,
            BlurTarget blurSource, boolean keyboardOverlaysPopup) {
        if (activeStyledPopup != null) {
            popupDismissCallbacks.remove(activeStyledPopup);
            activeStyledPopup.dismiss();
        }
        AppPopupScrollbars.hide(panel);
        View popupPanel = PopupValidationMessage.contentOf(panel);
        boolean inputMethodRequired = needsInputMethod
                || AppPopupInputMethod.containsEditor(popupPanel);
        boolean useGlass = isPopupGlassAvailable(blurSource);
        int cornerRadius = AppPopupDimensions.PANEL_CORNER_RADIUS_DP;
        View popupContent = panel;
        if (useGlass) {
            preparePopupGlassSurface(popupPanel, cornerRadius);
            popupContent = createPopupGlassContainer(
                    panel, cornerRadius, glassLevel, false, blurSource);
        }
        FrameLayout contentRoot = findViewById(android.R.id.content);
        AppPopupDimLayer dim = new AppPopupDimLayer(
                this, 0x80000000, cornerRadius);
        contentRoot.addView(dim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        int popupWidth = AppPopupViewport.popupWidth(this);
        PopupWindow popup = new PopupWindow(popupContent, popupWidth,
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setWindowLayoutType(WindowManager.LayoutParams.TYPE_APPLICATION_SUB_PANEL);
        popup.setBackgroundDrawable(useGlass
                ? rounded(Color.TRANSPARENT, cornerRadius, 0) : popupBackground);
        popup.setElevation(0);
        popup.setOutsideTouchable(dismissOnOutside);
        popup.setInputMethodMode(inputMethodRequired
                ? PopupWindow.INPUT_METHOD_NEEDED : PopupWindow.INPUT_METHOD_NOT_NEEDED);
        popup.setSoftInputMode(keyboardOverlaysPopup
                ? WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
                : WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if (dismissOnOutside) dim.setOnClickListener(view -> popup.dismiss());
        activeStyledPopup = popup;
        activePopupDim = dim;
        activePopupPanel = popupPanel;
        activePopupScrollView = findPopupScrollView(popupPanel);
        popup.setOnDismissListener(() -> {
            removeActiveInputPopupKeyboardListener();
            removeActivePopupGlass();
            clearActivePopupInnerGlass();
            if (dim.getParent() instanceof ViewGroup) {
                ((ViewGroup) dim.getParent()).removeView(dim);
            }
            if (activeStyledPopup == popup) {
                activeStyledPopup = null;
                activePopupDim = null;
                activePopupPanel = null;
                activePopupScrollView = null;
                activePopupPortraitScrollCapDp = 0;
                syncNavigationGlassOverlay();
            }
            Runnable afterDismiss = popupDismissCallbacks.remove(popup);
            if (afterDismiss != null)
                getWindow().getDecorView().post(afterDismiss);
        });
        popup.showAtLocation(contentRoot, Gravity.CENTER, 0, modalPopupCenterOffsetYPx());
        dim.attach(popup, contentRoot);
        if (inputMethodRequired && !keyboardOverlaysPopup)
            trackInputPopupKeyboard(popup, contentRoot);
        syncNavigationGlassOverlay();
        return popup;
    }

    private ScrollView findPopupScrollView(View view) {
        if (view instanceof ScrollView) return (ScrollView) view;
        if (!(view instanceof ViewGroup)) return null;
        ViewGroup group = (ViewGroup) view;
        for (int index = 0; index < group.getChildCount(); index++) {
            ScrollView found = findPopupScrollView(group.getChildAt(index));
            if (found != null) return found;
        }
        return null;
    }

    private void resizeActiveStyledPopupForViewport() {
        PopupWindow popup = activeStyledPopup;
        View panel = activePopupPanel;
        if (popup == null || panel == null || !popup.isShowing()) return;

        int popupWidth = AppPopupViewport.popupWidth(this);
        ScrollView scroll = activePopupScrollView;
        if (scroll != null)
            fitModalScrollView(panel, scroll, popupWidth, modalViewportHeightPx(),
                    activePopupPortraitScrollCapDp);
        popup.update(0, modalPopupCenterOffsetYPx(),
                popupWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private int fitModalScrollView(
            View panel, ScrollView scroll, int popupWidth, int viewportHeight) {
        return fitModalScrollView(panel, scroll, popupWidth, viewportHeight, 0);
    }

    private int fitModalScrollView(View panel, ScrollView scroll,
            int popupWidth, int viewportHeight, int portraitScrollCapDp) {
        return AppPopupViewport.fitScrollView(this, panel, scroll, popupWidth,
                viewportHeight, portraitScrollCapDp);
    }

    private void trackInputPopupKeyboard(PopupWindow popup, FrameLayout contentRoot) {
        View decor = getWindow().getDecorView();
        activeInputPopupYOffset = 0;
        activeInputPopupObserver = decor.getViewTreeObserver();
        activeInputPopupLayoutListener = () ->
                adjustInputPopupForKeyboard(popup, contentRoot, decor);
        activeInputPopupObserver.addOnGlobalLayoutListener(activeInputPopupLayoutListener);
        decor.post(() -> adjustInputPopupForKeyboard(popup, contentRoot, decor));
    }

    private void adjustInputPopupForKeyboard(PopupWindow popup, FrameLayout contentRoot,
            View decor) {
        if (popup == null || !popup.isShowing() || popup != activeStyledPopup
                || contentRoot == null || decor == null) return;
        Rect visibleFrame = new Rect();
        decor.getWindowVisibleDisplayFrame(visibleFrame);
        int[] decorPosition = new int[2];
        decor.getLocationOnScreen(decorPosition);
        int screenBottom = Math.max(
                decorPosition[1] + decor.getRootView().getHeight(),
                getResources().getDisplayMetrics().heightPixels);
        boolean keyboardVisible = screenBottom - visibleFrame.bottom > dp(this, 120);
        int keyboardTop = visibleFrame.bottom;
        if (Build.VERSION.SDK_INT >= 30) {
            android.view.WindowInsets insets = decor.getRootWindowInsets();
            if (insets != null
                    && insets.isVisible(android.view.WindowInsets.Type.ime())) {
                keyboardVisible = true;
                int imeBottom = insets.getInsets(
                        android.view.WindowInsets.Type.ime()).bottom;
                int insetKeyboardTop = screenBottom - imeBottom;
                if (imeBottom > 0 && insetKeyboardTop <= visibleFrame.bottom
                        && visibleFrame.bottom - insetKeyboardTop < dp(this, 120)) {
                    keyboardTop = insetKeyboardTop;
                }
            }
        }

        int yOffset = activeInputPopupYOffset;
        View popupContent = popup.getContentView();
        if (keyboardVisible) {
            int popupHeight = popupContent.getHeight();
            if (popupHeight <= 0) popupHeight = popup.getHeight();
            int[] popupPosition = new int[2];
            popupContent.getLocationOnScreen(popupPosition);
            int actualBottom = popupPosition[1] + popupHeight;
            int desiredBottom = keyboardTop - dp(this, 8);
            int correction = desiredBottom - actualBottom;
            if (Math.abs(correction) > 1) yOffset += correction;
        } else {
            yOffset = 0;
        }

        if (yOffset != activeInputPopupYOffset) {
            activeInputPopupYOffset = yOffset;
            popup.update(0, yOffset, -1, -1);
        }
    }

    private void removeActiveInputPopupKeyboardListener() {
        if (activeInputPopupObserver != null && activeInputPopupLayoutListener != null
                && activeInputPopupObserver.isAlive()) {
            activeInputPopupObserver.removeOnGlobalLayoutListener(
                    activeInputPopupLayoutListener);
        }
        activeInputPopupObserver = null;
        activeInputPopupLayoutListener = null;
        activeInputPopupYOffset = 0;
    }

    private boolean isPopupGlassAvailable(BlurTarget blurSource) {
        return isFrostedGlassActive() && blurSource != null && root != null;
    }

    private boolean isPopupGlassAvailable() {
        return isPopupGlassAvailable(popupBlurTarget);
    }

    BlurTarget updatePopupGlassBlurTarget() {
        return isFrostedGlassActive() ? popupBlurTarget : null;
    }

    private void preparePopupGlassSurface(View panel, int cornerRadius) {
        panel.setBackground(rounded(Color.TRANSPARENT, cornerRadius, 0));
        panel.setClipToOutline(true);
        panel.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        panel.setElevation(0);
    }

    private StateListDrawable popupGlassInputOutline(int cornerRadius) {
        StateListDrawable backgrounds = new StateListDrawable();
        backgrounds.addState(new int[]{android.R.attr.state_focused},
                rounded(Color.TRANSPARENT, cornerRadius, COLOR_ACCENT));
        backgrounds.addState(new int[]{android.R.attr.state_pressed},
                new GlassEdgeDrawable(dp(this, cornerRadius), dp(this, 1)));
        backgrounds.addState(new int[0],
                new GlassEdgeDrawable(dp(this, cornerRadius), dp(this, 1)));
        return backgrounds;
    }

    private final class PopupInputGlass extends FrameLayout {
        final BlurViewFacade controller;

        PopupInputGlass(View input, int cornerRadius, BlurTarget blurSource) {
            super(MainActivity.this);
            setBackground(rounded(Color.TRANSPARENT, cornerRadius, 0));
            setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            setClipToOutline(true);
            setElevation(dp(MainActivity.this, 7));

            BlurView glass = new BlurView(MainActivity.this);
            glass.setBackground(rounded(Color.TRANSPARENT, cornerRadius, 0));
            glass.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            glass.setClipToOutline(true);
            glass.setClickable(false);
            glass.setFocusable(false);
            glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            controller = glass.setupWith(blurSource)
                    .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                    .setBlurRadius(GlassEffectLevels.blurRadius(GlassEffectLevels.LEVEL_2))
                    .setOverlayColor(GlassEffectLevels.overlayColor(GlassEffectLevels.LEVEL_2))
                    .setBlurAutoUpdate(activityResumed);
            addView(glass, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            addView(input, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
    }

    private FrameLayout createPopupGlassContainer(View panel, int cornerRadius,
            int glassLevel, boolean fixedSize) {
        return createPopupGlassContainer(panel, cornerRadius, glassLevel, fixedSize,
                popupBlurTarget);
    }

    private FrameLayout createPopupGlassContainer(View panel, int cornerRadius,
            int glassLevel, boolean fixedSize, BlurTarget blurSource) {
        BlurView glass = new BlurView(this);
        glass.setBackground(rounded(Color.TRANSPARENT, cornerRadius, 0));
        glass.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        glass.setClipToOutline(true);
        glass.setClickable(false);
        glass.setFocusable(false);
        glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        glass.setupWith(blurSource)
                .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                .setBlurRadius(GlassEffectLevels.blurRadius(glassLevel))
                .setOverlayColor(GlassEffectLevels.overlayColor(glassLevel));

        FrameLayout container = new PopupGlassContainer(this, glass, panel, fixedSize);
        container.setBackground(rounded(Color.TRANSPARENT, cornerRadius, 0));
        container.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        container.setClipToOutline(true);
        container.setElevation(0);
        activePopupGlass = glass;
        return container;
    }

    private static final class PopupGlassContainer extends FrameLayout {
        private final View glass;
        private final View content;
        private final boolean fixedSize;

        PopupGlassContainer(Context context, View glass, View content, boolean fixedSize) {
            super(context);
            this.glass = glass;
            this.content = content;
            this.fixedSize = fixedSize;
            addView(glass, new FrameLayout.LayoutParams(0, 0));
            addView(content, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    fixedSize ? ViewGroup.LayoutParams.MATCH_PARENT
                            : ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            if (fixedSize) {
                super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            } else {
                int widthPadding = getPaddingLeft() + getPaddingRight();
                int heightPadding = getPaddingTop() + getPaddingBottom();
                int childWidthSpec = getChildMeasureSpec(widthMeasureSpec, widthPadding,
                        ViewGroup.LayoutParams.MATCH_PARENT);
                int childHeightSpec = getChildMeasureSpec(heightMeasureSpec, heightPadding,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                content.measure(childWidthSpec, childHeightSpec);
                int measuredWidth = resolveSizeAndState(
                        content.getMeasuredWidth() + widthPadding,
                        widthMeasureSpec, content.getMeasuredState());
                int measuredHeight = resolveSizeAndState(
                        content.getMeasuredHeight() + heightPadding,
                        heightMeasureSpec,
                        content.getMeasuredState() << MEASURED_HEIGHT_STATE_SHIFT);
                setMeasuredDimension(measuredWidth, measuredHeight);
            }
            int glassWidth = Math.max(0, getMeasuredWidth() - getPaddingLeft()
                    - getPaddingRight());
            int glassHeight = Math.max(0, getMeasuredHeight() - getPaddingTop()
                    - getPaddingBottom());
            glass.measure(
                    MeasureSpec.makeMeasureSpec(glassWidth, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(glassHeight, MeasureSpec.EXACTLY));
        }

        @Override protected void onLayout(boolean changed, int left, int top,
                int right, int bottom) {
            int contentLeft = getPaddingLeft();
            int contentTop = getPaddingTop();
            int contentRight = Math.max(contentLeft, right - left - getPaddingRight());
            int contentBottom = Math.max(contentTop, bottom - top - getPaddingBottom());
            glass.layout(contentLeft, contentTop, contentRight, contentBottom);
            int contentHeight = fixedSize ? contentBottom - contentTop
                    : content.getMeasuredHeight();
            content.layout(contentLeft, contentTop, contentRight,
                    Math.min(contentBottom, contentTop + contentHeight));
        }
    }

    private PopupWindow showConfirmationPopup(LinearLayout panel) {
        return showModalPopup(panel, false);
    }

    private PopupWindow showConfirmationPopup(
            LinearLayout panel, Runnable returnToParentPopup) {
        PopupWindow popup = showConfirmationPopup(panel);
        if (returnToParentPopup != null)
            popupDismissCallbacks.put(popup, returnToParentPopup);
        return popup;
    }

    private void removeActivePopupGlass() {
        activePopupGlass = null;
    }

    private void clearActivePopupInnerGlass() {
        for (BlurViewFacade controller : activePopupInnerGlassControllers)
            controller.setBlurAutoUpdate(false);
        activePopupInnerGlassControllers.clear();
    }

    private void showCreateCollectionPopup(GameLibrary.Game gameToAdd) {
        showCollectionNamePopup("Tạo bộ sưu tập", "", null, name -> {
            GameCollectionStore.Collection collection =
                    new GameCollectionStore.Collection(name);
            if (gameToAdd != null) {
                collection.gamePaths.add(gamePath(gameToAdd));
                collection.expanded = true;
            }
            collections.add(0, collection);
            saveCollections();
            if (currentScreen == TAB_COLLECTION) {
                renderCollections(contentScroll.getScrollY());
            }
            Toast.makeText(this, AppLocalization.text(this, gameToAdd == null
                    ? "Đã tạo bộ sưu tập." : "Đã tạo bộ sưu tập và thêm game."),
                    Toast.LENGTH_SHORT).show();
        });
    }

    private void showRenameCollectionPopup(GameCollectionStore.Collection collection) {
        showCollectionNamePopup("Đổi tên bộ sưu tập", collection.name, collection.id, name -> {
            collection.name = name;
            saveCollections();
            renderCollections(contentScroll.getScrollY());
        });
    }

    private void showCollectionNamePopup(String title, String initialName,
            String ignoredCollectionId, CollectionNameListener listener) {
        LinearLayout panel = collectionModalPanel(title);
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        NativeTextFieldStyle.apply(input, COLOR_COLLECTION_INPUT_FOCUSED);
        PopupInputGlass inputGlass = null;
        View inputSurface = input;
        if (isPopupGlassAvailable(glassBackdropTarget)) {
            input.setBackground(popupGlassInputOutline(
                    NativeTextFieldStyle.CORNER_RADIUS_DP));
            inputGlass = new PopupInputGlass(input,
                    NativeTextFieldStyle.CORNER_RADIUS_DP, glassBackdropTarget);
            inputSurface = inputGlass;
        }
        input.setHint(AppLocalization.text(this, "Tên bộ sưu tập"));
        AppInputHintStyle.apply(input);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setPadding(dp(this, 14), dp(this, 12), dp(this, 14), dp(this, 12));
        input.setText(initialName);
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(this, AppPopupDimensions.STANDARD_ACTION_MIN_HEIGHT_DP));
        inputParams.topMargin = dp(this, 16);
        PopupValidationMessage.Field validation =
                PopupValidationMessage.wrapField(this, inputSurface, input);
        panel.addView(validation.view(), inputParams);
        PopupValidationMessage.Host popupHost = PopupValidationMessage.wrapPopup(this, panel);
        validation.setHost(popupHost);

        TextView cancel = styledActionButton("Hủy", false);
        TextView confirm = styledActionButton("Xác nhận", true);
        AppPopupFooter.add(this, panel, null, cancel, confirm);

        PopupWindow popup = showModalPopup(popupHost, true, true,
                new ColorDrawable(Color.TRANSPARENT), GlassEffectLevels.POPUP,
                glassBackdropTarget);
        if (inputGlass != null)
            activePopupInnerGlassControllers.add(inputGlass.controller);
        cancel.setOnClickListener(v -> popup.dismiss());
        confirm.setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) {
                validation.showError(
                        AppLocalization.text(this, "Nhập tên bộ sưu tập"));
                input.requestFocus();
                return;
            }
            if (collectionNameExists(name, ignoredCollectionId)) {
                validation.showError(
                        AppLocalization.text(this, "Tên bộ sưu tập đã tồn tại"));
                input.requestFocus();
                return;
            }
            hidePopupKeyboard(input);
            popup.dismiss();
            if (listener != null) listener.onSave(name);
        });
        input.requestFocus();
        input.setSelection(input.length());
        input.postDelayed(() -> {
            if (popup.isShowing()) {
                ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE))
                        .showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
            }
        }, 160);
    }

    private boolean collectionNameExists(String name, String ignoredCollectionId) {
        for (GameCollectionStore.Collection collection : collections) {
            if (ignoredCollectionId != null && collection.id.equals(ignoredCollectionId)) continue;
            if (collection.name.equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    private void hidePopupKeyboard(View view) {
        InputMethodManager input = (InputMethodManager)
                getSystemService(Context.INPUT_METHOD_SERVICE);
        input.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }

    private void hidePopupKeyboardThen(View view, Runnable action) {
        InputMethodManager input = (InputMethodManager)
                getSystemService(Context.INPUT_METHOD_SERVICE);
        View decor = getWindow().getDecorView();
        boolean keyboardWasVisible = isPopupKeyboardVisible(decor);
        if (input != null) input.hideSoftInputFromWindow(view.getWindowToken(), 0);
        if (!keyboardWasVisible) {
            decor.post(action);
            return;
        }

        final boolean[] completed = {false};
        final android.view.ViewTreeObserver.OnGlobalLayoutListener[] listener = {null};
        Runnable finish = new Runnable() {
            @Override public void run() {
                if (completed[0]) return;
                completed[0] = true;
                decor.removeCallbacks(this);
                android.view.ViewTreeObserver observer = decor.getViewTreeObserver();
                if (listener[0] != null && observer.isAlive())
                    observer.removeOnGlobalLayoutListener(listener[0]);
                if (!isFinishing() && !isDestroyed()) action.run();
            }
        };
        listener[0] = () -> {
            if (!isPopupKeyboardVisible(decor)) decor.post(finish);
        };
        decor.getViewTreeObserver().addOnGlobalLayoutListener(listener[0]);
        decor.postDelayed(finish, 600);
    }

    private boolean isPopupKeyboardVisible(View decor) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            android.view.WindowInsets insets = decor.getRootWindowInsets();
            if (insets != null)
                return insets.isVisible(android.view.WindowInsets.Type.ime());
        }
        Rect visibleFrame = new Rect();
        decor.getWindowVisibleDisplayFrame(visibleFrame);
        int[] decorPosition = new int[2];
        decor.getLocationOnScreen(decorPosition);
        int screenBottom = Math.max(decorPosition[1] + decor.getRootView().getHeight(),
                getResources().getDisplayMetrics().heightPixels);
        return screenBottom - visibleFrame.bottom > dp(this, 120);
    }

    private void showCollectionActions(View anchor,
            GameCollectionStore.Collection collection) {
        showStyledPopup(anchor, new String[]{"Thêm game", "Đổi tên", "Xóa bộ sưu tập"},
                false, true, position -> {
            if (position == 0) {
                showCollectionGamePicker(collection);
            } else if (position == 1) {
                showRenameCollectionPopup(collection);
            } else if (position == 2) {
                showDeleteCollectionConfirmation(collection);
            }
        }, null, Collections.emptySet(), dp(this, 24), null,
                dp(this, AppPopupDimensions.SPACE_3_DP));
    }

    private void showDeleteCollectionConfirmation(
            GameCollectionStore.Collection collection) {
        LinearLayout panel = collectionModalPanel("Xóa bộ sưu tập?");
        TextView message = new TextView(this);
        message.setText(AppLocalization.text(this, "“" + collection.name
                + "” sẽ bị xóa. Các game trong thư viện vẫn được giữ nguyên."));
        message.setTextColor(COLOR_MUTED);
        message.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        message.setLineSpacing(dp(this, 2), 1f);
        message.setPadding(0, dp(this, 12), 0, 0);
        panel.addView(message, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView cancel = styledActionButton("Hủy", false);
        TextView confirm = styledActionButton("Xác nhận", true);
        AppPopupFooter.add(this, panel, null, cancel, confirm);

        PopupWindow popup = showConfirmationPopup(panel);
        cancel.setOnClickListener(v -> popup.dismiss());
        confirm.setOnClickListener(v -> {
            collections.remove(collection);
            saveCollections();
            popup.dismiss();
            renderCollections(contentScroll.getScrollY());
        });
    }

    private void showCollectionGamePicker(GameCollectionStore.Collection collection) {
        LinearLayout panel = collectionModalPanel("Thêm game");
        ArrayList<GameLibrary.Game> selectableGames = new ArrayList<>(games);
        Collections.sort(selectableGames,
                (left, right) -> left.title.compareToIgnoreCase(right.title));

        ScrollView listScroll = new EdgeFadeScrollView(this);
        listScroll.setFillViewport(false);
        listScroll.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        ArrayList<CheckBox> checkBoxes = new ArrayList<>();
        if (selectableGames.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(AppLocalization.text(this, "Chưa có game trong thư viện."));
            empty.setTextColor(COLOR_MUTED);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(this, 12), dp(this, 28), dp(this, 12), dp(this, 28));
            list.addView(empty);
        } else {
            int[][] states = {{android.R.attr.state_checked}, {}};
            int[] colors = {COLOR_ACCENT, COLOR_CONTROL_MUTED};
            ColorStateList tint = new ColorStateList(states, colors);
            for (GameLibrary.Game game : selectableGames) {
                CheckBox checkBox = new CheckBox(this);
                setTextWithLiteralDots(checkBox, game.title, 1);
                checkBox.setTextColor(COLOR_TEXT);
                checkBox.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                checkBox.setSingleLine(true);
                checkBox.setButtonTintList(tint);
                checkBox.setPadding(dp(this, 4), dp(this, 4), dp(this, 8), dp(this, 4));
                checkBox.setMinHeight(dp(this, 50));
                checkBox.setChecked(collection.gamePaths.contains(gamePath(game)));
                checkBoxes.add(checkBox);
                list.addView(checkBox, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        }
        listScroll.addView(list, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        scrollParams.topMargin = dp(this, 12);
        panel.addView(listScroll, scrollParams);

        TextView cancel = styledActionButton("Hủy", false);
        TextView confirm = styledActionButton("Xác nhận", true);
        AppPopupFooter.add(this, panel, null, cancel, confirm);

        fitModalScrollView(panel, listScroll,
                AppPopupViewport.popupWidth(this), modalViewportHeightPx());
        PopupWindow popup = showModalPopup(panel, false);
        cancel.setOnClickListener(v -> popup.dismiss());
        confirm.setOnClickListener(v -> {
            collection.gamePaths.clear();
            for (int i = 0; i < selectableGames.size(); i++) {
                if (checkBoxes.get(i).isChecked()) {
                    collection.gamePaths.add(gamePath(selectableGames.get(i)));
                }
            }
            collection.expanded = true;
            saveCollections();
            popup.dismiss();
            renderCollections(contentScroll.getScrollY());
        });
    }

    private void showAddGameToCollectionPopup(View anchor, GameLibrary.Game game) {
        if (collections.isEmpty()) {
            showCreateCollectionPopup(game);
            return;
        }
        String[] labels = new String[collections.size() + 1];
        for (int i = 0; i < collections.size(); i++) labels[i] = collections.get(i).name;
        labels[labels.length - 1] = "Tạo bộ sưu tập mới";
        showStyledPopup(anchor, labels, false, false, position -> {
            if (position == collections.size()) {
                showCreateCollectionPopup(game);
            } else {
                addGameToCollection(collections.get(position), game);
            }
        });
    }

    private void addGameToCollection(GameCollectionStore.Collection collection,
            GameLibrary.Game game) {
        String path = gamePath(game);
        if (!collection.gamePaths.contains(path)) {
            collection.gamePaths.add(path);
            collection.expanded = true;
            saveCollections();
            Toast.makeText(this, AppLocalization.text(this,
                    "Đã thêm vào “" + collection.name + "”."),
                    Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, AppLocalization.text(this,
                    "Game đã có trong bộ sưu tập này."),
                    Toast.LENGTH_SHORT).show();
        }
        if (currentScreen == TAB_COLLECTION) {
            renderCollections(contentScroll.getScrollY());
        }
    }

    private void handleContentScroll() {
        if (contentScroll == null) return;
        int scrollY = contentScroll.getScrollY();
        int scrollDelta = scrollY - lastContentScrollY;
        if (BuildConfig.DIAGNOSTIC_BUILD && currentScreen == TAB_COLLECTION
                && scrollDelta != 0) {
            int bucket = Math.max(0, scrollY / Math.max(1, dp(this, 256)));
            if (bucket != lastDiagnosticCollectionScrollBucket) {
                lastDiagnosticCollectionScrollBucket = bucket;
                recordCollectionDiagnostic("scroll-bucket=" + bucket, scrollDelta);
            }
        }
        if (suppressHeaderScrollTracking) {
            lastContentScrollY = scrollY;
        } else {
            if (headerOverlayMode && scrollDelta != 0) {
                int maxOffset = dp(this, 70);
                collapsingHeaderOffset = Math.max(0,
                        Math.min(maxOffset, collapsingHeaderOffset + scrollDelta));
                float translation = -collapsingHeaderOffset;
                header.setTranslationY(translation);
                syncHeaderOverlayClip();
                progress.setTranslationY(translation);
            }
            lastContentScrollY = scrollY;
        }
        if (navigationHidden && (scrollY == 0 && lastScrollDirection < 0
                || isContentNearScrollEnd()))
            setNavigationHidden(false, true);
        syncNavigationGlassOverlay();
        if (scrollDelta != 0 && navigationGlassController != null
                && navigationGlassView != null
                && navigationGlassView.getVisibility() == View.VISIBLE) {
            if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
                // API 29's PreDrawBlurController can reuse its previous capture
                // when scrolling does not advance the BlurTarget generation.
                navigationGlassController.setBlurEnabled(true);
            } else {
                navigationGlassView.postInvalidateOnAnimation();
            }
        }
    }

    private void recordCollectionDiagnostic(String event, int scrollDelta) {
        if (!BuildConfig.DIAGNOSTIC_BUILD || currentScreen != TAB_COLLECTION) return;
        int scrollY = contentScroll == null ? 0 : contentScroll.getScrollY();
        int viewportHeight = contentScroll == null ? 0 : contentScroll.getHeight();
        int contentHeight = contentColumn == null ? 0 : contentColumn.getHeight();
        int expandedCount = 0;
        for (GameCollectionStore.Collection collection : collections) {
            if (collection.expanded) expandedCount++;
        }
        J2MEXApplication.record("[collection-diagnostic] event=" + event
                + ", scrollY=" + scrollY + ", delta=" + scrollDelta
                + ", content=" + contentHeight + "x" + viewportHeight
                + ", collections=" + collections.size()
                + ", expanded=" + expandedCount
                + ", glass=" + isFrostedGlassActive()
                + ", cardBlurViews=" + collectionGlassControllers.size()
                + ", orientation=" + (isLandscape() ? "landscape" : "portrait")
                + ", api=" + Build.VERSION.SDK_INT);
    }

    private void trackNavigationGesture(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastScrollTouchY = event.getY();
                lastScrollTouchX = event.getX();
                navigationGestureDirection = 0;
                navigationGestureDistance = 0;
                break;
            case MotionEvent.ACTION_MOVE: {
                float currentY = event.getY();
                int movement = Math.round(lastScrollTouchY - currentY);
                int horizontalMovement = Math.round(lastScrollTouchX - event.getX());
                if (movement != 0 && Math.abs(movement) >= Math.abs(horizontalMovement)) {
                    int direction = movement > 0 ? 1 : -1;
                    int distance = Math.abs(movement);
                    navigationGestureDistance = navigationGestureDirection == direction
                            ? navigationGestureDistance + distance : distance;
                    navigationGestureDirection = direction;
                    lastScrollDirection = direction;
                    int minScroll = dp(this, 16);
                    int hideThreshold = dp(this, 28);
                    int showThreshold = dp(this, 8);
                    if (direction > 0 && contentScroll.getScrollY() > minScroll
                            && navigationGestureDistance >= hideThreshold) {
                        int revealBeforeEnd = Math.max(
                                dp(this, 72), Math.max(hideThreshold, distance));
                        if (contentScrollRemaining() <= revealBeforeEnd) {
                            if (navigationHidden) setNavigationHidden(false, true);
                        } else {
                            setNavigationHidden(true, true);
                        }
                    } else if (direction < 0
                            && navigationGestureDistance >= showThreshold) {
                        if (navigationHidden) setNavigationHidden(false, true);
                    }
                }
                lastScrollTouchY = currentY;
                lastScrollTouchX = event.getX();
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                navigationGestureDirection = 0;
                navigationGestureDistance = 0;
                break;
            default:
                break;
        }
    }

    private boolean isContentNearScrollEnd() {
        return contentScrollRemaining() <= dp(this, 72)
                && contentScroll != null && contentScroll.getChildCount() > 0
                && contentScroll.getChildAt(0).getHeight()
                        > contentScroll.getHeight() - contentScroll.getPaddingTop()
                                - contentScroll.getPaddingBottom();
    }

    private int contentScrollRemaining() {
        if (contentScroll == null || contentScroll.getChildCount() == 0) return 0;
        int viewportHeight = contentScroll.getHeight()
                - contentScroll.getPaddingTop() - contentScroll.getPaddingBottom();
        int maxScroll = Math.max(0,
                contentScroll.getChildAt(0).getHeight() - viewportHeight);
        return Math.max(0, maxScroll - contentScroll.getScrollY());
    }

    private void setNavigationHidden(boolean hidden, boolean animate) {
        if (navigationHidden == hidden) return;
        navigationHidden = hidden;
        if (!hidden) {
            configureLauncherSystemBars(getWindow());
            updateNavigationSurfaceGeometry();
            if (isFrostedGlassActive() && navigationGlassController != null) {
                navigationGlassController
                        .setBlurEnabled(true)
                        .setBlurAutoUpdate(activityResumed);
                navigationGlassView.invalidate();
            }
            if (contentScroll != null) contentScroll.invalidate();
        }
        int distance = navigationHiddenDistance();
        float translation = hidden ? distance : 0f;
        float alpha = hidden ? 0f : 1f;
        View[] views = {navigationGlow, navigationFooterTopShadow, navigationFooter, navigationBar};
        for (View view : views) {
            if (view == null) continue;
            view.animate().cancel();
            if (animate) {
                ViewPropertyAnimator animator = view.animate().translationY(translation)
                        .alpha(alpha)
                        .setDuration(hidden
                                ? NAVIGATION_HIDE_DURATION_MS : NAVIGATION_SHOW_DURATION_MS)
                        .setInterpolator(new DecelerateInterpolator());
                if (view == navigationBar)
                    animator.setUpdateListener(animation -> syncNavigationGlassOverlay());
                animator.start();
            } else {
                view.setTranslationY(translation);
                view.setAlpha(alpha);
            }
        }
        syncNavigationGlassOverlay();
    }

    private int navigationHiddenDistance() {
        int height = navigationBar != null && navigationBar.getHeight() > 0
                ? navigationBar.getHeight()
                : dp(this, isLandscape()
                        ? NAVIGATION_BAR_HEIGHT_DP : PORTRAIT_NAVIGATION_BAR_HEIGHT_DP);
        int distance = height + dp(this, NAVIGATION_HIDE_EXTRA_DP);
        if (navigationFooter != null && navigationFooter.getVisibility() == View.VISIBLE)
            distance = Math.max(distance, navigationFooter.getHeight());
        if (navigationGlassView != null
                && navigationGlassView.getVisibility() == View.VISIBLE)
            distance = Math.max(distance, navigationGlassView.getHeight());
        return distance;
    }

    private boolean isFrostedGlassRequested() {
        return AppPreferences.frostedGlassEnabled(this);
    }

    private boolean isFrostedGlassActive() {
        return Build.VERSION.SDK_INT >= MIN_FROSTED_GLASS_API
                && isFrostedGlassRequested() && navigationGlassController != null;
    }

    private void chooseLauncherWallpaper() {
        if (launcherWallpaperView == null) {
            Toast.makeText(this, AppLocalization.text(this,
                    "Không thể mở bộ chọn ảnh."), Toast.LENGTH_LONG).show();
            return;
        }
        Intent picker = Build.VERSION.SDK_INT >= 33
                ? new Intent(MediaStore.ACTION_PICK_IMAGES)
                : createWallpaperDocumentPicker();
        picker.setType("image/*");
        picker.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(picker, PICK_LAUNCHER_WALLPAPER);
        } catch (android.content.ActivityNotFoundException unavailable) {
            if (Build.VERSION.SDK_INT >= 33) {
                try {
                    startActivityForResult(createWallpaperDocumentPicker(),
                            PICK_LAUNCHER_WALLPAPER);
                    return;
                } catch (android.content.ActivityNotFoundException ignored) {
                    unavailable.addSuppressed(ignored);
                }
            }
            Toast.makeText(this, AppLocalization.text(this,
                    "Không thể mở bộ chọn ảnh."), Toast.LENGTH_LONG).show();
            android.util.Log.e("MainActivity", "No image picker is available.", unavailable);
        }
    }

    private Intent createWallpaperDocumentPicker() {
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        picker.addCategory(Intent.CATEGORY_OPENABLE);
        picker.setType("image/*");
        picker.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        return picker;
    }

    private void applySelectedLauncherWallpaper(Intent data) {
        Uri uri = data == null ? null : data.getData();
        if (uri == null) return;

        try {
            getContentResolver().takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException error) {
            Toast.makeText(this, AppLocalization.text(this,
                    "Không thể tải hình nền đã chọn."), Toast.LENGTH_LONG).show();
            android.util.Log.e("MainActivity", "Could not keep access to selected wallpaper.",
                    error);
            return;
        }

        String previous = AppPreferences.launcherWallpaperUri(this);
        if (previous != null && !previous.equals(uri.toString())) {
            releaseLauncherWallpaperPermission(previous);
        }
        AppPreferences.setLauncherWallpaperUri(this, uri.toString());
        updateLauncherWallpaperLayer(true);
        if (currentScreen == TAB_MORE && contentScroll != null) {
            renderMore(contentScroll.getScrollY());
        }
    }

    private void clearLauncherWallpaper() {
        String previous = AppPreferences.launcherWallpaperUri(this);
        if (previous != null) releaseLauncherWallpaperPermission(previous);
        AppPreferences.setLauncherWallpaperUri(this, null);
        updateLauncherWallpaperLayer(false);
        if (currentScreen == TAB_MORE && contentScroll != null) {
            renderMore(contentScroll.getScrollY());
        }
        Toast.makeText(this, AppLocalization.text(this, "Đã khôi phục hình nền mặc định."),
                Toast.LENGTH_SHORT).show();
    }

    private void releaseLauncherWallpaperPermission(String value) {
        try {
            getContentResolver().releasePersistableUriPermission(
                    Uri.parse(value), Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (IllegalArgumentException | SecurityException ignored) {
            android.util.Log.w("MainActivity", "Wallpaper URI permission was already released.");
        }
    }

    private void updateLauncherWallpaperLayer(boolean showAppliedToast) {
        if (launcherWallpaperView == null) return;
        String value = AppPreferences.launcherWallpaperUri(this);
        if (value == null || value.isEmpty() || !isFrostedGlassActive()) {
            launcherWallpaperView.clear();
            refreshFrostedGlassAppearance();
            return;
        }

        refreshFrostedGlassAppearance();
        Uri uri = Uri.parse(value);
        launcherWallpaperView.load(uri, wallpaperWorker,
                new LauncherWallpaperView.LoadCallback() {
                    @Override public void onLoaded() {
                        if (isFinishing() || isDestroyed()) return;
                        refreshAndroid10NavigationGlassCapture();
                        if (showAppliedToast) {
                            Toast.makeText(MainActivity.this,
                                    AppLocalization.text(MainActivity.this,
                                            "Đã áp dụng hình nền."),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override public void onFailed(Exception error) {
                        if (isFinishing() || isDestroyed()) return;
                        String selected = AppPreferences.launcherWallpaperUri(
                                MainActivity.this);
                        if (selected == null || !selected.equals(uri.toString())) return;
                        releaseLauncherWallpaperPermission(selected);
                        AppPreferences.setLauncherWallpaperUri(MainActivity.this, null);
                        launcherWallpaperView.clear();
                        refreshFrostedGlassAppearance();
                        Toast.makeText(MainActivity.this, AppLocalization.text(
                                MainActivity.this, "Không thể tải hình nền đã chọn."),
                                Toast.LENGTH_LONG).show();
                        android.util.Log.e("MainActivity",
                                "Could not load selected launcher wallpaper.", error);
                        if (currentScreen == TAB_MORE && contentScroll != null) {
                            renderMore(contentScroll.getScrollY());
                        }
                    }
                });
    }

    private void refreshFrostedGlassAppearance() {
        boolean requested = isFrostedGlassRequested();
        setNavigationGlassOverlayEnabled(requested);
        boolean enabled = isFrostedGlassActive();
        String wallpaperUri = AppPreferences.launcherWallpaperUri(this);
        boolean customWallpaper = enabled
                && wallpaperUri != null && !wallpaperUri.isEmpty();
        if (glassBackdropDimmer != null) {
            glassBackdropDimmer.setVisibility(customWallpaper ? View.VISIBLE : View.GONE);
        }
        updateHeaderGlassSurfaces(enabled);
        updateMoreGlassCards();
        if (root != null) {
            root.setBackgroundColor(customWallpaper ? Color.TRANSPARENT : COLOR_BACKGROUND);
            if (navigationGlassController != null)
                navigationGlassController.setFrameClearDrawable(
                        new ColorDrawable(Color.TRANSPARENT));
        }
        if (header != null) {
            header.setBackgroundColor(headerOverlayMode && enabled || customWallpaper
                    ? Color.TRANSPARENT : COLOR_BACKGROUND);
        }
        syncHeaderOverlayClip();
        if (navigationBar != null) {
            updateNavigationSelectionAppearance();
            navigationBar.setElevation(0);
        }
        syncNavigationGlassOverlay();
        refreshAndroid10NavigationGlassCapture();
    }

    private void refreshAndroid10NavigationGlassCapture() {
        if (Build.VERSION.SDK_INT != Build.VERSION_CODES.Q || !activityResumed
                || !isFrostedGlassActive() || navigationGlassController == null
                || navigationGlassView == null
                || navigationGlassView.getVisibility() != View.VISIBLE) {
            return;
        }
        // API 29 can keep BlurView's first pre-draw sample until the target changes.
        navigationGlassController.setBlurEnabled(true);
    }

    private GridLayout.LayoutParams gridCellParams(int row, int column) {
        GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(row), GridLayout.spec(column, 1f));
        params.width = 0;
        params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        params.setMargins(dp(this, 2), dp(this, 2), dp(this, 2), dp(this, 2));
        return params;
    }

    private void renderGameList(List<GameLibrary.Game> visible,
            Set<String> runningSessionPaths) {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        for (int index = 0; index < visible.size(); index++) {
            GameLibrary.Game game = visible.get(index);
            boolean runningInBackground = isGamePathRunning(game.jar, runningSessionPaths);
            list.addView(createGameListRow(game, runningInBackground),
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            if (index < visible.size() - 1) {
                View divider = new View(this);
                divider.setBackgroundColor(0x35FFFFFF);
                LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(this, 1));
                list.addView(divider, dividerParams);
            }
        }
        contentColumn.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private View createGameListRow(GameLibrary.Game game, boolean runningInBackground) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(this, 4), dp(this, 10), dp(this, 4), dp(this, 10));
        row.setClickable(true);
        row.setFocusable(true);
        String vendor = game.vendor.isEmpty()
                ? AppLocalization.text(this, "Không rõ nhà cung cấp") : game.vendor;
        String version = game.version.isEmpty() ? "—" : game.version;
        row.setContentDescription(game.title + ", " + vendor + ", " + version
                + (runningInBackground
                        ? ", " + AppLocalization.text(this, "Đang chạy nền") : "")
                + ", " + AppLocalization.text(this, "Khởi chạy"));

        int iconSize = dp(this, 56);
        GameIconView icon = new GameIconView(this);
        icon.setArtwork(game.icon, game.title);
        icon.setGlassAppearance(isFrostedGlassActive());
        icon.setContentDescription(game.title + " icon");
        FrameLayout iconFrame = new FrameLayout(this);
        iconFrame.addView(icon, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (runningInBackground) {
            addBackgroundRunningIndicator(iconFrame, icon, iconSize);
        }
        row.addView(iconFrame, new LinearLayout.LayoutParams(iconSize, iconSize));

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams detailsParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        detailsParams.leftMargin = dp(this, 12);
        row.addView(details, detailsParams);

        TextView title = new TextView(this);
        setTextWithLiteralDots(title, game.title, 1);
        title.setTextColor(COLOR_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        title.setSingleLine(true);
        details.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout metadata = new LinearLayout(this);
        metadata.setOrientation(LinearLayout.HORIZONTAL);
        metadata.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams metadataParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        metadataParams.topMargin = dp(this, 2);
        details.addView(metadata, metadataParams);

        TextView vendorText = new TextView(this);
        vendorText.setText(vendor);
        vendorText.setTextColor(COLOR_MUTED);
        vendorText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        vendorText.setSingleLine(true);
        setTextWithLiteralDots(vendorText, vendor, 1);
        metadata.addView(vendorText, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView versionText = new TextView(this);
        versionText.setText(version);
        versionText.setTextColor(COLOR_MUTED);
        versionText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        versionText.setSingleLine(true);
        setTextWithLiteralDots(versionText, version, 1);
        versionText.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams versionParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        versionParams.leftMargin = dp(this, 8);
        metadata.addView(versionText, versionParams);

        row.setOnClickListener(view -> openGame(game));
        row.setOnLongClickListener(view -> {
            showGameMenu(view, iconFrame, game);
            return true;
        });
        return row;
    }

    private View createGameCell(GameLibrary.Game game, int iconSize, int row, int column,
            boolean runningInBackground) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        cell.setPadding(dp(this, 4), dp(this, 3), dp(this, 4), dp(this, 3));
        cell.setClickable(true);
        cell.setFocusable(true);
        cell.setContentDescription(game.title + (runningInBackground
                ? ", " + AppLocalization.text(this, "Đang chạy nền") : "")
                + ", " + AppLocalization.text(this, "Khởi chạy"));

        GameIconView icon = new GameIconView(this);
        icon.setArtwork(game.icon, game.title);
        icon.setContentDescription(game.title + " icon");
        FrameLayout iconFrame = new FrameLayout(this);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(iconSize, iconSize);
        iconParams.gravity = Gravity.CENTER_HORIZONTAL;
        icon.setGlassAppearance(isFrostedGlassActive());
        iconFrame.addView(icon, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (runningInBackground) {
            addBackgroundRunningIndicator(iconFrame, icon, iconSize);
        }
        cell.addView(iconFrame, iconParams);

        TextView title = new TextView(this);
        setTextWithLiteralDots(title, game.title, 2);
        title.setTextColor(COLOR_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        title.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        title.setMaxLines(2);
        title.setMinLines(2);
        title.setPadding(dp(this, 1), dp(this, 7), dp(this, 1), 0);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = dp(this, 1);
        cell.addView(title, titleParams);
        cell.setOnClickListener(v -> openGame(game));
        cell.setOnLongClickListener(v -> {
            showGameMenu(v, iconFrame, game);
            return true;
        });
        return cell;
    }

    private void addBackgroundRunningIndicator(
            FrameLayout iconFrame, GameIconView icon, int iconSize) {
        addBackgroundRunningIndicator(iconFrame, icon, iconSize, false);
    }

    private void addBackgroundRunningIndicator(
            FrameLayout iconFrame, GameIconView icon, int iconSize,
            boolean compactCollectionIcon) {
        icon.setRunningInBackground(true);

        int indicatorSize;
        if (compactCollectionIcon) {
            indicatorSize = Math.min(dp(this, 30), iconSize - dp(this, 8));
        } else {
            int badgeWidth = Math.min(dp(this, 52),
                    Math.max(dp(this, 34), Math.round(iconSize * 0.48f)));
            indicatorSize = Math.round(badgeWidth * 0.93f);
        }

        ImageView playIndicator = new ImageView(this);
        Drawable playIcon = getDrawable(R.drawable.google_icon_play_circle).mutate();
        playIcon.setTint(GameIconView.BACKGROUND_RUNNING_COLOR);
        playIndicator.setImageDrawable(playIcon);
        playIndicator.setScaleType(ImageView.ScaleType.FIT_CENTER);
        playIndicator.setClickable(false);
        playIndicator.setFocusable(false);
        playIndicator.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        iconFrame.addView(playIndicator, new FrameLayout.LayoutParams(
                indicatorSize, indicatorSize, Gravity.CENTER));
    }

    static void setTextWithLiteralDots(TextView view, String value, int maxLines) {
        view.setText(value);
        view.setEllipsize(null);
        view.setMaxLines(maxLines);
        view.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override public void onLayoutChange(View target, int left, int top, int right,
                    int bottom, int oldLeft, int oldTop, int oldRight, int oldBottom) {
                int availableWidth = view.getWidth()
                        - view.getTotalPaddingLeft() - view.getTotalPaddingRight();
                if (availableWidth > 0) {
                    view.removeOnLayoutChangeListener(this);
                    view.setText(fitTextWithLiteralDots(
                            value, view.getPaint(), availableWidth, maxLines));
                }
            }
        });
    }

    static String fitTextWithLiteralDots(
            String value, TextPaint paint, int width, int maxLines) {
        if (value == null || value.isEmpty() || width <= 0
                || titleLineCount(value, paint, width) <= maxLines) {
            return value;
        }

        int codePointCount = value.codePointCount(0, value.length());
        int low = 0;
        int high = codePointCount;
        while (low < high) {
            int middle = (low + high + 1) / 2;
            String prefix = value.substring(0, value.offsetByCodePoints(0, middle));
            String candidate = trimTitleEnd(prefix) + "...";
            if (titleLineCount(candidate, paint, width) <= maxLines) low = middle;
            else high = middle - 1;
        }

        String prefix = value.substring(0, value.offsetByCodePoints(0, low));
        int wordBoundary = Math.max(prefix.lastIndexOf(' '), prefix.lastIndexOf('\n'));
        if (wordBoundary >= prefix.length() * 0.55f) {
            prefix = prefix.substring(0, wordBoundary);
        }
        prefix = trimTitleEnd(prefix);
        String fitted = prefix + "...";
        while (!prefix.isEmpty() && titleLineCount(fitted, paint, width) > maxLines) {
            int end = prefix.offsetByCodePoints(prefix.length(), -1);
            prefix = trimTitleEnd(prefix.substring(0, end));
            fitted = prefix + "...";
        }
        return fitted;
    }

    private static int titleLineCount(String value, TextPaint paint, int width) {
        StaticLayout layout = new StaticLayout(value, paint, width,
                Layout.Alignment.ALIGN_CENTER, 1f, 0f, true);
        return layout.getLineCount();
    }

    private static String trimTitleEnd(String value) {
        int end = value.length();
        while (end > 0 && Character.isWhitespace(value.charAt(end - 1))) end--;
        return value.substring(0, end);
    }

    private void addEmptyState(String query, boolean landscape) {
        boolean waitingForSearchQuery = currentScreen == TAB_SEARCH && query.isEmpty();
        LinearLayout empty = new LinearLayout(this);
        empty.setOrientation(LinearLayout.VERTICAL);
        empty.setGravity(Gravity.CENTER);
        int verticalPadding = landscape ? 0 : 72;
        int bottomPadding = landscape ? 0 : 48;
        empty.setPadding(dp(this, 24), dp(this, verticalPadding),
                dp(this, 24), dp(this, bottomPadding));
        TextView title = new TextView(this);
        title.setGravity(Gravity.CENTER);
        title.setTextColor(COLOR_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setText(AppLocalization.text(this, waitingForSearchQuery ? "Tìm ứng dụng"
                : !query.isEmpty() ? "Không tìm thấy ứng dụng"
                : games.isEmpty() ? "Thư viện đang trống" : "Không có game phù hợp"));
        empty.addView(title);
        TextView description = new TextView(this);
        description.setGravity(Gravity.CENTER);
        description.setTextColor(COLOR_MUTED);
        description.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        description.setLineSpacing(dp(this, 2), 1f);
        description.setText(AppLocalization.text(this, waitingForSearchQuery
                ? "Nhập tên game để tìm kiếm."
                : !query.isEmpty()
                ? "Thử một tên khác hoặc xoá nội dung tìm kiếm."
                : games.isEmpty()
                    ? "Thêm game từ nhiều tệp cùng lúc."
                    : "Chưa có game nào trong danh sách này."));
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        descriptionParams.topMargin = dp(this, 8);
        empty.addView(description, descriptionParams);
        if (games.isEmpty() && query.isEmpty() && currentScreen != TAB_SEARCH) {
            TextView add = new TextView(this);
            add.setText(AppLocalization.text(this, "Thêm game"));
            add.setTextColor(COLOR_BACKGROUND);
            add.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            add.setGravity(Gravity.CENTER);
            add.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            add.setBackground(rounded(COLOR_ACCENT, 22, 0));
            add.setPadding(dp(this, 22), dp(this, 12), dp(this, 22), dp(this, 12));
            add.setOnClickListener(v -> showAddSourcePopup(add, true));
            LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            addParams.topMargin = dp(this, 20);
            empty.addView(add, addParams);
        }
        contentColumn.addView(empty, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void setContentColumnLayout(boolean centered) {
        if (contentColumn == null) return;
        boolean centerInLandscape = centered && isLandscape();
        int topPadding = headerOverlayMode ? 78 : 8;
        int bottomPadding = isLandscape()
                ? currentScreen == TAB_MORE ? OTHER_CONTENT_BOTTOM_PADDING_DP
                        : centerInLandscape ? CENTERED_LANDSCAPE_BOTTOM_PADDING_DP
                                : GAME_GRID_BOTTOM_PADDING_DP
                : PORTRAIT_CONTENT_BOTTOM_PADDING_DP;
        contentColumn.setPadding(dp(this, 12), dp(this, topPadding), dp(this, 12),
                dp(this, bottomPadding) + additionalNavigationBottomInset());
        boolean collectionCardShadows = currentScreen == TAB_COLLECTION
                && !isFrostedGlassActive();
        contentColumn.setClipToPadding(
                currentScreen != TAB_MORE && !collectionCardShadows);
        contentColumn.setGravity(centerInLandscape ? Gravity.CENTER : Gravity.TOP);
    }

    private void updateContentColumnBottomPadding() {
        if (contentColumn == null) return;
        boolean centerInLandscape = currentScreen != TAB_MORE && isLandscape()
                && contentColumn.getGravity() == Gravity.CENTER;
        int bottomPadding = isLandscape()
                ? currentScreen == TAB_MORE ? OTHER_CONTENT_BOTTOM_PADDING_DP
                        : centerInLandscape ? CENTERED_LANDSCAPE_BOTTOM_PADDING_DP
                                : GAME_GRID_BOTTOM_PADDING_DP
                : PORTRAIT_CONTENT_BOTTOM_PADDING_DP;
        int desired = dp(this, bottomPadding) + additionalNavigationBottomInset();
        if (contentColumn.getPaddingBottom() != desired)
            contentColumn.setPadding(contentColumn.getPaddingLeft(),
                    contentColumn.getPaddingTop(), contentColumn.getPaddingRight(),
                    desired);
    }

    private int additionalNavigationBottomInset() {
        if (isLandscape()) return 0;
        WindowInsets insets = getWindow().getDecorView().getRootWindowInsets();
        if (insets == null) return 0;

        int navigationBottom;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            navigationBottom = insets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.navigationBars()).bottom;
            if (insets.isVisible(WindowInsets.Type.ime())) return 0;
        } else {
            navigationBottom = insets.getStableInsetBottom();
            if (navigationBottom <= 0) return 0;
            int possibleImeBottom = insets.getSystemWindowInsetBottom()
                    - navigationBottom;
            if (possibleImeBottom > dp(this, 80)) return 0;
        }

        int cutoutBottom = 0;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                && insets.getDisplayCutout() != null)
            cutoutBottom = insets.getDisplayCutout().getSafeInsetBottom();
        return Math.max(0, navigationBottom - cutoutBottom);
    }

    private boolean isLandscape() {
        return getResources().getConfiguration().orientation
                == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
    }

    private void showSortMenu(View anchor) {
        showStyledPopup(anchor, new String[]{"Mới thêm trước", "Tên A–Z"},
                true, true, position -> {
            alphabetical = position == 1;
            getPreferences(0).edit().putBoolean("sortAlphabetical", alphabetical).apply();
            renderGames(contentScroll.getScrollY());
        });
    }

    private void showGameMenu(View anchor, View iconAnchor, GameLibrary.Game game) {
        RuntimeSessionStore.Session runningSession = findRunningSessionForGame(game);
        ArrayList<String> menuItems = new ArrayList<>(Arrays.asList(
                "Khởi chạy", "Thiết lập", "Thêm vào bộ sưu tập"));
        int syncPosition = menuItems.size();
        menuItems.add("Đồng bộ dữ liệu");
        menuItems.add("Đặt lại dữ liệu");
        menuItems.add("Gỡ cài đặt");
        int renamePosition = menuItems.size();
        menuItems.add("Đổi tên");
        int infoPosition = menuItems.size();
        menuItems.add("Thông tin");
        int stopPosition = -1;
        if (runningSession != null) {
            stopPosition = menuItems.size();
            menuItems.add("Dừng lại");
        }
        Set<Integer> disabledPositions;
        if (runningSession != null) {
            disabledPositions = new HashSet<>();
            disabledPositions.add(1);
            disabledPositions.add(syncPosition);
            disabledPositions.add(syncPosition + 1);
        } else {
            disabledPositions = Collections.emptySet();
        }
        final int stopIndex = stopPosition;
        final int finalSyncPosition = syncPosition;
        final int resetPosition = syncPosition + 1;
        final int uninstallPosition = resetPosition + 1;
        final RuntimeSessionStore.Session sessionToStop = runningSession;
        showStyledPopup(anchor, menuItems.toArray(new String[0]),
                false, false, position -> {
            if (position == stopIndex && sessionToStop != null) {
                confirmStopRunningGame(sessionToStop);
            } else if (position == 0) {
                openGame(game);
            } else if (position == 1) {
                openGameSettings(game.jar, game.title, false);
            } else if (position == 2) {
                showAddGameToCollectionPopup(anchor, game);
            } else if (position == finalSyncPosition) {
                showGameDataSyncPicker(game);
            } else if (position == resetPosition) {
                confirmResetGameData(game);
            } else if (position == uninstallPosition) {
                confirmUninstallGame(game);
            } else if (position == renamePosition) {
                showRenameGamePopup(game);
            } else if (position == infoPosition) {
                showGameInfo(game);
            }
        }, null, disabledPositions, dp(this, 24), iconAnchor);
    }

    private void showRenameGamePopup(GameLibrary.Game game) {
        if (busy || game == null || game.jar == null) return;
        LinearLayout panel = collectionModalPanel("Đổi tên game");
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setFilters(new android.text.InputFilter[]{
                new android.text.InputFilter.LengthFilter(80)
        });
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        NativeTextFieldStyle.apply(input, COLOR_COLLECTION_INPUT_FOCUSED);
        PopupInputGlass inputGlass = null;
        View inputSurface = input;
        if (isPopupGlassAvailable(glassBackdropTarget)) {
            input.setBackground(popupGlassInputOutline(
                    NativeTextFieldStyle.CORNER_RADIUS_DP));
            inputGlass = new PopupInputGlass(input,
                    NativeTextFieldStyle.CORNER_RADIUS_DP, glassBackdropTarget);
            inputSurface = inputGlass;
        }
        input.setHint(AppLocalization.text(this, "Tên game"));
        AppInputHintStyle.apply(input);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setPadding(dp(this, 14), dp(this, 12), dp(this, 14), dp(this, 12));
        input.setText(game.title);
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(this, AppPopupDimensions.STANDARD_ACTION_MIN_HEIGHT_DP));
        inputParams.topMargin = dp(this, 16);
        PopupValidationMessage.Field validation =
                PopupValidationMessage.wrapField(this, inputSurface, input);
        panel.addView(validation.view(), inputParams);
        PopupValidationMessage.Host popupHost = PopupValidationMessage.wrapPopup(this, panel);
        validation.setHost(popupHost);

        TextView restore = styledActionButton("Khôi phục", true);
        TextView cancel = styledActionButton("Hủy", false);
        TextView confirm = styledActionButton("Xác nhận", true);
        AppPopupFooter.add(this, panel, restore, cancel, confirm);

        PopupWindow popup = showModalPopup(popupHost, true, true,
                new ColorDrawable(Color.TRANSPARENT), GlassEffectLevels.POPUP,
                glassBackdropTarget);
        if (inputGlass != null)
            activePopupInnerGlassControllers.add(inputGlass.controller);
        restore.setOnClickListener(view -> {
            hidePopupKeyboard(input);
            popup.dismiss();
            restoreGameDisplayName(game);
        });
        cancel.setOnClickListener(view -> popup.dismiss());
        confirm.setOnClickListener(view -> {
            String title = input.getText().toString().trim();
            if (title.isEmpty()) {
                validation.showError(
                        AppLocalization.text(this, "Nhập tên game"));
                input.requestFocus();
                return;
            }
            hidePopupKeyboard(input);
            popup.dismiss();
            saveGameDisplayName(game, title);
        });
        input.requestFocus();
        input.setSelection(input.length());
        input.postDelayed(() -> {
            if (popup.isShowing()) {
                ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE))
                        .showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
            }
        }, 160);
    }

    private void saveGameDisplayName(GameLibrary.Game game, String title) {
        setBusy(true);
        worker.execute(() -> {
            String failure = null;
            try {
                GameLibrary.saveCustomTitle(game.jar.getParentFile(), title);
            } catch (IOException error) {
                failure = error.getMessage() == null
                        ? "Không thể đổi tên game." : error.getMessage();
            }
            final String result = failure;
            runOnUiThread(() -> {
                setBusy(false);
                if (result != null) {
                    showTransientMessage(result);
                    return;
                }
                for (int index = 0; index < games.size(); index++) {
                    if (games.get(index) == game) {
                        games.set(index, GameLibrary.withDisplayTitle(game, title));
                        break;
                    }
                }
                renderGames(contentScroll == null ? 0 : contentScroll.getScrollY());
                showTransientMessage("Đã đổi tên thành công");
            });
        });
    }

    private void restoreGameDisplayName(GameLibrary.Game game) {
        setBusy(true);
        worker.execute(() -> {
            String failure = null;
            try {
                GameLibrary.restoreDefaultTitle(game.jar.getParentFile());
            } catch (IOException error) {
                failure = error.getMessage() == null
                        ? "Không thể khôi phục tên game." : error.getMessage();
            }
            final String result = failure;
            runOnUiThread(() -> {
                setBusy(false);
                if (result != null) {
                    showTransientMessage(result);
                    return;
                }
                for (int index = 0; index < games.size(); index++) {
                    if (games.get(index) == game) {
                        games.set(index,
                                GameLibrary.withDisplayTitle(game, game.metadataTitle));
                        break;
                    }
                }
                renderGames(contentScroll == null ? 0 : contentScroll.getScrollY());
                showTransientMessage("Đã khôi phục về mặc định");
            });
        });
    }

    private void showGameDataSyncPicker(GameLibrary.Game target) {
        if (target == null || isGamePathRunning(target.jar, getRunningSessionJarPaths())) {
            showTransientMessage("Game đang chạy không thể nhận dữ liệu đồng bộ.");
            return;
        }
        ArrayList<GameLibrary.Game> sources = new ArrayList<>();
        Set<String> runningPaths = getRunningSessionJarPaths();
        for (GameLibrary.Game candidate : games) {
            if (gamePath(candidate).equals(gamePath(target))
                    || isGamePathRunning(candidate.jar, runningPaths)) continue;
            GameDataTransfer.Summary summary = gameDataSummaries.get(gamePath(candidate));
            if (summary != null && summary.hasData()) sources.add(candidate);
        }
        Collections.sort(sources,
                (left, right) -> left.title.compareToIgnoreCase(right.title));

        LinearLayout panel = collectionModalPanel("Đồng bộ dữ liệu");
        panel.setPadding(dp(this, 20), dp(this, 18), dp(this, 20), dp(this, 16));

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        search.setHint(AppLocalization.text(this, "Tìm game nguồn..."));
        AppInputHintStyle.apply(search);
        search.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        search.setPadding(dp(this, 14), dp(this, 10), dp(this, 14), dp(this, 10));
        NativeTextFieldStyle.apply(search, COLOR_COLLECTION_INPUT_FOCUSED);
        PopupInputGlass inputGlass = null;
        View searchSurface = search;
        if (isPopupGlassAvailable(glassBackdropTarget)) {
            search.setBackground(popupGlassInputOutline(
                    NativeTextFieldStyle.CORNER_RADIUS_DP));
            inputGlass = new PopupInputGlass(search,
                    NativeTextFieldStyle.CORNER_RADIUS_DP, glassBackdropTarget);
            searchSurface = inputGlass;
        }
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(this, 48));
        searchParams.topMargin =
                dp(this, AppPopupDimensions.CONTENT_POPUP_BODY_TOP_GAP_DP);
        panel.addView(searchSurface, searchParams);
        if (sources.isEmpty()) searchSurface.setVisibility(View.GONE);

        ScrollView scroll = new EdgeFadeScrollView(this);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(rows, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0);
        scrollParams.topMargin = dp(this, 8);
        panel.addView(scroll, scrollParams);

        TextView close = createSelectionPopupCloseButton();
        addSelectionPopupFooter(panel, close);

        final PopupWindow[] popupRef = new PopupWindow[1];
        Runnable updateRows = () -> {
            String query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            rows.removeAllViews();
            int shown = 0;
            for (GameLibrary.Game source : sources) {
                String searchText = (source.title + " " + source.vendor + " "
                        + source.version + " " + source.sourceName).toLowerCase(Locale.ROOT);
                if (!query.isEmpty() && !searchText.contains(query)) continue;
                if (shown > 0) {
                    View divider = new View(this);
                    divider.setBackgroundColor(0x35FFFFFF);
                    rows.addView(divider, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, dp(this, 1)));
                }
                GameDataTransfer.Summary summary = gameDataSummaries.get(gamePath(source));
                rows.addView(createGameDataSourceRow(source, summary, () -> {
                    PopupWindow popup = popupRef[0];
                    if (popup == null) return;
                    hidePopupKeyboardThen(search, () -> {
                        if (!popup.isShowing()) return;
                        popup.dismiss();
                        showGameDataSyncConfirmation(source, target, summary);
                    });
                }));
                shown++;
            }
            if (shown == 0) {
                TextView empty = new TextView(this);
                empty.setText(AppLocalization.text(this, sources.isEmpty()
                        ? "Chưa có game nào có dữ liệu để đồng bộ."
                        : "Không tìm thấy game nguồn phù hợp."));
                empty.setTextColor(COLOR_MUTED);
                empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                empty.setGravity(Gravity.CENTER);
                empty.setPadding(dp(this, 16), dp(this, 22), dp(this, 16), dp(this, 22));
                rows.addView(empty);
            }
        };
        updateRows.run();
        fitModalScrollView(panel, scroll,
                AppPopupViewport.popupWidth(this), modalViewportHeightPx());
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start,
                    int count, int after) { }
            @Override public void onTextChanged(CharSequence text, int start,
                    int before, int count) { updateRows.run(); }
            @Override public void afterTextChanged(Editable text) { }
        });

        PopupWindow popup = showModalPopup(panel, true, true,
                new ColorDrawable(Color.TRANSPARENT), GlassEffectLevels.POPUP,
                glassBackdropTarget, true);
        popupRef[0] = popup;
        if (inputGlass != null)
            activePopupInnerGlassControllers.add(inputGlass.controller);
        close.setOnClickListener(view -> {
            hidePopupKeyboard(search);
            popup.dismiss();
        });
        if (!sources.isEmpty()) {
            search.requestFocus();
            search.postDelayed(() -> {
                if (popup.isShowing()) {
                    ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE))
                            .showSoftInput(search, InputMethodManager.SHOW_IMPLICIT);
                }
            }, 160);
        }
    }

    private View createGameDataSourceRow(GameLibrary.Game game,
            GameDataTransfer.Summary summary, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(this, 4), dp(this, 10), dp(this, 4), dp(this, 10));
        row.setMinimumHeight(dp(this, 76));
        row.setBackground(new ColorDrawable(Color.TRANSPARENT));
        row.setClickable(true);
        row.setFocusable(true);

        GameIconView icon = new GameIconView(this);
        icon.setCornerRadiusDp(8);
        icon.setArtwork(game.icon, game.title);
        icon.setGlassAppearance(isFrostedGlassActive());
        row.addView(icon, new LinearLayout.LayoutParams(dp(this, 46), dp(this, 46)));

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams detailsParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        detailsParams.leftMargin = dp(this, 12);
        row.addView(details, detailsParams);

        TextView title = new TextView(this);
        setTextWithLiteralDots(title, game.title, 1);
        title.setTextColor(COLOR_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setSingleLine(true);
        details.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView metadata = new TextView(this);
        metadata.setTextColor(COLOR_MUTED);
        metadata.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        metadata.setSingleLine(true);
        String vendor = game.vendor.isEmpty()
                ? AppLocalization.text(this, "Không rõ nhà cung cấp") : game.vendor;
        String version = game.version.isEmpty() ? "—" : game.version;
        metadata.setText(vendor + " · v" + version);
        details.addView(metadata, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView saveSummary = new TextView(this);
        saveSummary.setTextColor(COLOR_MUTED);
        saveSummary.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        saveSummary.setSingleLine(true);
        saveSummary.setText(gameDataSummaryText(summary));
        details.addView(saveSummary, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowParams.bottomMargin = 0;
        row.setOnClickListener(view -> onClick.run());
        row.setOnFocusChangeListener((view, focused) ->
                row.setBackground(new ColorDrawable(focused ? 0x22FFFFFF : Color.TRANSPARENT)));
        row.setLayoutParams(rowParams);
        return row;
    }

    private String gameDataSummaryText(GameDataTransfer.Summary summary) {
        if (summary == null || summary.uncertain)
            return AppLocalization.text(this, "Dữ liệu cần kiểm tra");
        String filesLabel = AppLocalization.text(this, "Tệp");
        return summary.rmsStores + " RMS · " + summary.privateFiles + " " + filesLabel
                + " · " + formatFileSize(summary.bytes);
    }

    private void showGameDataSyncConfirmation(GameLibrary.Game source,
            GameLibrary.Game target, GameDataTransfer.Summary summary) {
        if (source == null || target == null) return;
        boolean english = AppLocalization.isEnglish(this);
        String message = english
                ? "Copy data from “" + source.title + "” to “" + target.title + "”?\n\n"
                        + gameDataSummaryText(summary) + ".\n\n"
                        + "All existing data for “" + target.title
                        + "” will be deleted and replaced with data from “" + source.title + "”."
                : "Sao chép dữ liệu từ “" + source.title + "” sang “" + target.title
                        + "”?\n\n" + gameDataSummaryText(summary) + ".\n\n"
                        + "Toàn bộ dữ liệu hiện có của “" + target.title
                        + "” sẽ bị xóa và thay bằng dữ liệu của “" + source.title + "”.";
        showStyledMessagePopup("Thay thế dữ liệu game?", message,
                "Đồng bộ dữ liệu", "Hủy",
                () -> startGameDataSync(source, target));
    }

    private void startGameDataSync(GameLibrary.Game source, GameLibrary.Game target) {
        if (busy || source == null || target == null) return;
        setBusy(true);
        worker.execute(() -> {
            String failure = null;
            GameDataTransfer.Summary updatedSummary = null;
            try {
                Set<String> runningPaths = getRunningSessionJarPaths();
                if (isGamePathRunning(source.jar, runningPaths))
                    throw new IOException("Game đang chạy không thể làm nguồn đồng bộ.");
                if (isGamePathRunning(target.jar, runningPaths))
                    throw new IOException("Game đang chạy không thể nhận dữ liệu đồng bộ.");
                File gamesRoot = GameStorage.gamesDirectory(this);
                List<GameLibrary.MidletDescriptor> sourceMidlets =
                        GameLibrary.readMidlets(source.jar);
                List<GameLibrary.MidletDescriptor> targetMidlets =
                        GameLibrary.readMidlets(target.jar);
                String sourceSuite = sourceMidlets.isEmpty()
                        ? "" : sourceMidlets.get(0).name;
                String targetSuite = targetMidlets.isEmpty()
                        ? "" : targetMidlets.get(0).name;
                GameDataTransfer.copy(gamesRoot, source.jar, target.jar,
                        sourceSuite, targetSuite);
                updatedSummary = GameDataTransfer.inspect(gamesRoot, target.jar);
                if (!updatedSummary.hasData())
                    throw new IOException("Không thể xác minh dữ liệu đã đồng bộ.");
            } catch (Exception error) {
                android.util.Log.e("J2MEX", "Could not sync game data", error);
                failure = error.getMessage();
            }
            final String result = failure;
            final GameDataTransfer.Summary finalSummary = updatedSummary;
            runOnUiThread(() -> {
                setBusy(false);
                if (result != null) {
                    String message = result.startsWith("Game ")
                            ? result : "Không thể đồng bộ dữ liệu game.";
                    Toast.makeText(this, AppLocalization.text(this, message),
                            Toast.LENGTH_LONG).show();
                    refreshLibrary();
                    return;
                }
                gameDataSummaries.put(gamePath(target), finalSummary);
                Toast.makeText(this, AppLocalization.text(this,
                        "Đã đồng bộ dữ liệu game."), Toast.LENGTH_LONG).show();
            });
        });
    }

    private void showTransientMessage(String message) {
        Toast.makeText(this, AppLocalization.text(this, message), Toast.LENGTH_LONG).show();
    }

    private void showGameInfo(GameLibrary.Game game) {
        if (game == null || game.jar == null) return;
        try {
            GameLibrary.GameInfo info = GameLibrary.readInfo(game.jar, game.sourceName);
            LinearLayout panel = collectionModalPanel("Thông tin");
            ScrollView scroll = new EdgeFadeScrollView(this);
            scroll.setFillViewport(false);
            scroll.setVerticalScrollBarEnabled(false);
            LinearLayout details = new LinearLayout(this);
            details.setOrientation(LinearLayout.VERTICAL);

            addGameInfoRow(details, "Tên hiển thị", game.title);
            if (!game.title.equals(info.title))
                addGameInfoRow(details, "Tên trong JAR", info.title);
            addGameInfoRow(details, "Nhà sản xuất", info.vendor);
            addGameInfoRow(details, "Phiên bản", info.version);
            addGameInfoRow(details, "Ghi chú", info.description);
            addGameInfoRow(details, "Trang thông tin", info.infoUrl);
            addGameInfoRow(details, "Tác giả", info.author);
            addGameInfoRow(details, "Bản quyền", info.copyright);
            addGameInfoRow(details, "MIDlet", joinValues(info.midletNames));
            addGameInfoRow(details, "Nền tảng MIDP", info.profile);
            addGameInfoRow(details, "Cấu hình Java", info.configuration);
            addGameInfoRow(details, "Quyền truy cập", info.permissions);
            addGameInfoRow(details, "Quyền tùy chọn", info.optionalPermissions);
            addGameInfoRow(details, "Địa chỉ JAR", info.jarUrl);
            addGameInfoRow(details, "Tên tệp gốc", info.sourceName);
            addGameInfoRow(details, "Kích thước tệp", formatFileSize(info.fileSize));
            addGameInfoRow(details, "Kích thước khai báo", info.jarSize);
            scroll.addView(details, new ScrollView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0);
            scrollParams.topMargin = dp(this, 12);
            panel.addView(scroll, scrollParams);

            panel.setPadding(dp(this, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                    dp(this, AppPopupDimensions.PANEL_TOP_PADDING_DP),
                    dp(this, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                    dp(this, AppPopupDimensions.PANEL_BOTTOM_PADDING_DP));
            TextView close = styledActionButton("Đóng", true);
            close.setMinHeight(dp(this, AppPopupDimensions.COMPACT_CLOSE_MIN_HEIGHT_DP));
            close.setPadding(dp(this, AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP),
                    0, dp(this, AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP), 0);
            AppPopupFooter.add(this, panel, null, null, close);

            int popupWidth = AppPopupViewport.popupWidth(this);
            fitModalScrollView(panel, scroll, popupWidth, modalViewportHeightPx());

            PopupWindow popup = showModalPopup(panel, false);
            close.setOnClickListener(view -> popup.dismiss());
        } catch (IOException error) {
            showStyledMessagePopup("Không thể đọc thông tin",
                    error.getMessage() == null ? "Không đọc được metadata trong tệp JAR."
                            : error.getMessage(),
                    "Đóng", null, null);
        }
    }

    private void addGameInfoRow(LinearLayout container, String label, String value) {
        if (value == null || value.trim().isEmpty()) return;
        TextView heading = new TextView(this);
        heading.setText(AppLocalization.text(this, label));
        heading.setTextColor(COLOR_ACCENT);
        heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headingParams.topMargin = dp(this, 9);
        container.addView(heading, headingParams);

        TextView content = new TextView(this);
        content.setText(value.trim());
        content.setTextColor(COLOR_TEXT);
        content.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        content.setLineSpacing(dp(this, 2), 1f);
        if (Build.VERSION.SDK_INT >= 23) {
            content.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY);
        }
        if ("Trang thông tin".equals(label) || "Địa chỉ JAR".equals(label)) {
            android.text.util.Linkify.addLinks(content, android.text.util.Linkify.WEB_URLS);
            content.setMovementMethod(android.text.method.LinkMovementMethod.getInstance());
        }
        container.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private String joinValues(List<String> values) {
        if (values == null || values.isEmpty()) return null;
        StringBuilder joined = new StringBuilder();
        for (String value : values) {
            if (value == null || value.trim().isEmpty()) continue;
            if (joined.length() > 0) joined.append(", ");
            joined.append(value.trim());
        }
        return joined.length() == 0 ? null : joined.toString();
    }

    private String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.ROOT, "%.1f KB", bytes / 1024f);
        return String.format(Locale.ROOT, "%.2f MB", bytes / (1024f * 1024f));
    }

    private RuntimeSessionStore.Session findRunningSessionForGame(GameLibrary.Game game) {
        if (game == null || game.jar == null) return null;
        RuntimeSessionStore.Session session =
                RuntimeSessionStore.findForJar(this, game.jar.getAbsolutePath());
        return session != null && session.processId > 0
                && isRuntimeSessionProcessAlive(session) ? session : null;
    }

    private void confirmStopRunningGame(RuntimeSessionStore.Session session) {
        showStyledMessagePopup("Dừng game này?",
                "Phiên game sẽ bị đóng và kết nối hiện tại sẽ kết thúc.",
                "Dừng", "Hủy", () -> stopRunningSession(session));
    }

    private void stopRunningSession(RuntimeSessionStore.Session session) {
        if (session == null) return;
        if (!isRuntimeSessionProcessAlive(session)) {
            RuntimeSessionStore.remove(this, session.id);
            BackgroundGameService.stop(this, session.slot);
            updateHomeMultitaskBadge();
            renderGames(contentScroll == null ? 0 : contentScroll.getScrollY());
            return;
        }
        File jar = new File(session.jarPath);
        Intent intent = new Intent(this, runtimeActivityFor(session));
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra("jar", jar.getAbsolutePath());
        intent.putExtra("title", session.title);
        intent.putExtra(RuntimeSessionStore.EXTRA_SESSION_ID, session.id);
        intent.putExtra(RuntimeSessionStore.EXTRA_SESSION_SLOT, session.slot);
        intent.putExtra(RuntimeSessionStore.EXTRA_CLOSE_SESSION, true);
        startActivity(intent);
    }

    private interface StyledPopupListener {
        void onSelected(int position);
    }

    private interface StyledPopupDismissListener {
        void onDismiss(boolean itemSelected);
    }

    private static final int POPUP_ARROW_LEFT = 0;
    private static final int POPUP_ARROW_RIGHT = 1;
    private static final int POPUP_ARROW_UP = 2;
    private static final int POPUP_ARROW_DOWN = 3;

    private static final class StyledPopoverPlacement {
        final int direction;
        final int left;
        final int top;
        final int menuWidth;
        final int menuHeight;
        final int shellWidth;
        final int shellHeight;
        final int menuOffsetX;
        final int menuOffsetY;
        final int arrowCenter;
        final int arrowDepth;
        final int arrowBase;
        final long score;

        StyledPopoverPlacement(int direction, int left, int top, int menuWidth,
                int menuHeight, int menuOffsetX, int menuOffsetY, int arrowCenter,
                int arrowDepth, int arrowBase) {
            this.direction = direction;
            this.left = left;
            this.top = top;
            this.menuWidth = menuWidth;
            this.menuHeight = menuHeight;
            this.menuOffsetX = menuOffsetX;
            this.menuOffsetY = menuOffsetY;
            this.arrowCenter = arrowCenter;
            this.arrowDepth = arrowDepth;
            this.arrowBase = arrowBase;
            shellWidth = menuWidth
                    + ((direction == POPUP_ARROW_LEFT || direction == POPUP_ARROW_RIGHT)
                            ? arrowDepth : 0);
            shellHeight = menuHeight
                    + ((direction == POPUP_ARROW_UP || direction == POPUP_ARROW_DOWN)
                            ? arrowDepth : 0);
            score = (long) menuWidth * menuHeight;
        }
    }

    private StyledPopoverPlacement calculateStyledPopoverPlacement(View anchor,
            FrameLayout contentRoot, Rect visibleFrame, int desiredWidth,
            int desiredHeight, int rowHeight, int cornerRadiusDp) {
        int[] rootLocation = new int[2];
        contentRoot.getLocationOnScreen(rootLocation);
        int rootWidth = contentRoot.getWidth();
        int rootHeight = contentRoot.getHeight();
        int edge = dp(this, AppPopupDimensions.SCREEN_EDGE_GUTTER_DP);
        int frameLeft = visibleFrame.width() > 0
                ? visibleFrame.left - rootLocation[0] : 0;
        int frameTop = visibleFrame.height() > 0
                ? visibleFrame.top - rootLocation[1] : 0;
        int frameRight = visibleFrame.width() > 0
                ? visibleFrame.right - rootLocation[0] : rootWidth;
        int frameBottom = visibleFrame.height() > 0
                ? visibleFrame.bottom - rootLocation[1] : rootHeight;
        int safeLeft = Math.max(edge, frameLeft + edge);
        int safeTop = Math.max(edge, frameTop + edge);
        int safeRight = Math.min(rootWidth - edge, frameRight - edge);
        int safeBottom = Math.min(rootHeight - edge, frameBottom - edge);
        if (safeRight <= safeLeft || safeBottom <= safeTop) return null;

        Rect anchorBounds = new Rect();
        if (!anchor.getGlobalVisibleRect(anchorBounds)) {
            int[] anchorLocation = new int[2];
            anchor.getLocationOnScreen(anchorLocation);
            anchorBounds.set(anchorLocation[0], anchorLocation[1],
                    anchorLocation[0] + anchor.getWidth(),
                    anchorLocation[1] + anchor.getHeight());
        }
        int anchorLeft = anchorBounds.left - rootLocation[0];
        int anchorTop = anchorBounds.top - rootLocation[1];
        int anchorRight = anchorBounds.right - rootLocation[0];
        int anchorBottom = anchorBounds.bottom - rootLocation[1];
        int anchorCenterX = (anchorLeft + anchorRight) / 2;
        int anchorCenterY = (anchorTop + anchorBottom) / 2;

        int gap = dp(this, 4);
        int arrowDepth = dp(this, 10);
        int arrowBase = dp(this, 20);
        int minMenuWidth = Math.min(desiredWidth, dp(this, 196));
        int minMenuHeight = Math.min(desiredHeight, rowHeight + dp(this, 2));
        int menuCorner = dp(this, cornerRadiusDp);
        int safeWidth = safeRight - safeLeft;
        int safeHeight = safeBottom - safeTop;
        StyledPopoverPlacement best = null;

        int rightWidth = Math.min(desiredWidth,
                safeRight - anchorRight - gap - arrowDepth);
        if (rightWidth >= minMenuWidth && safeHeight >= minMenuHeight) {
            int menuHeight = Math.min(desiredHeight, safeHeight);
            int left = anchorRight + gap;
            int top = clamp(anchorCenterY - menuHeight / 2,
                    safeTop, safeBottom - menuHeight);
            int arrowCenter = clamp(anchorCenterY - top,
                    menuCorner + arrowBase / 2, menuHeight - menuCorner - arrowBase / 2);
            best = choosePopover(best, new StyledPopoverPlacement(
                    POPUP_ARROW_LEFT, left, top, rightWidth, menuHeight,
                    arrowDepth, 0, arrowCenter, arrowDepth, arrowBase));
        }

        int leftWidth = Math.min(desiredWidth,
                anchorLeft - gap - arrowDepth - safeLeft);
        if (leftWidth >= minMenuWidth && safeHeight >= minMenuHeight) {
            int menuHeight = Math.min(desiredHeight, safeHeight);
            int left = anchorLeft - gap - arrowDepth - leftWidth;
            int top = clamp(anchorCenterY - menuHeight / 2,
                    safeTop, safeBottom - menuHeight);
            int arrowCenter = clamp(anchorCenterY - top,
                    menuCorner + arrowBase / 2, menuHeight - menuCorner - arrowBase / 2);
            best = choosePopover(best, new StyledPopoverPlacement(
                    POPUP_ARROW_RIGHT, left, top, leftWidth, menuHeight,
                    0, 0, arrowCenter, arrowDepth, arrowBase));
        }

        if (safeWidth >= desiredWidth) {
            int belowHeight = Math.min(desiredHeight,
                    safeBottom - anchorBottom - gap - arrowDepth);
            if (belowHeight >= minMenuHeight) {
                int left = clamp(anchorCenterX - desiredWidth / 2,
                        safeLeft, safeRight - desiredWidth);
                int top = anchorBottom + gap;
                int arrowCenter = clamp(anchorCenterX - left,
                        menuCorner + arrowBase / 2,
                        desiredWidth - menuCorner - arrowBase / 2);
                best = choosePopover(best, new StyledPopoverPlacement(
                        POPUP_ARROW_UP, left, top, desiredWidth, belowHeight,
                        0, arrowDepth, arrowCenter, arrowDepth, arrowBase));
            }

            int aboveHeight = Math.min(desiredHeight,
                    anchorTop - safeTop - gap - arrowDepth);
            if (aboveHeight >= minMenuHeight) {
                int left = clamp(anchorCenterX - desiredWidth / 2,
                        safeLeft, safeRight - desiredWidth);
                int top = anchorTop - gap - arrowDepth - aboveHeight;
                int arrowCenter = clamp(anchorCenterX - left,
                        menuCorner + arrowBase / 2,
                        desiredWidth - menuCorner - arrowBase / 2);
                best = choosePopover(best, new StyledPopoverPlacement(
                        POPUP_ARROW_DOWN, left, top, desiredWidth, aboveHeight,
                        0, 0, arrowCenter, arrowDepth, arrowBase));
            }
        }

        if (best != null) return best;

        int fallbackWidth = Math.min(desiredWidth, safeWidth);
        int fallbackHeight = Math.min(desiredHeight,
                Math.max(minMenuHeight, safeHeight - arrowDepth));
        boolean below = safeBottom - anchorBottom >= anchorTop - safeTop;
        int fallbackLeft = clamp(anchorCenterX - fallbackWidth / 2,
                safeLeft, safeRight - fallbackWidth);
        int fallbackTop = below
                ? clamp(anchorBottom + gap, safeTop, safeBottom - fallbackHeight - arrowDepth)
                : clamp(anchorTop - gap - arrowDepth - fallbackHeight,
                        safeTop, safeBottom - fallbackHeight - arrowDepth);
        int fallbackCenter = clamp(anchorCenterX - fallbackLeft,
                menuCorner + arrowBase / 2, fallbackWidth - menuCorner - arrowBase / 2);
        return new StyledPopoverPlacement(
                below ? POPUP_ARROW_UP : POPUP_ARROW_DOWN,
                fallbackLeft, fallbackTop, fallbackWidth, fallbackHeight,
                0, below ? arrowDepth : 0, fallbackCenter, arrowDepth, arrowBase);
    }

    private StyledPopoverPlacement choosePopover(StyledPopoverPlacement current,
            StyledPopoverPlacement candidate) {
        return current == null || candidate.score > current.score ? candidate : current;
    }

    private static int clamp(int value, int minimum, int maximum) {
        if (maximum < minimum) return minimum;
        return Math.max(minimum, Math.min(value, maximum));
    }

    private void showStyledPopup(View anchor, String[] labels,
            boolean belowAnchor, boolean alignRight, StyledPopupListener listener) {
        showStyledPopup(anchor, labels, belowAnchor, alignRight, listener, null);
    }

    private void showStyledPopup(View anchor, String[] labels,
            boolean belowAnchor, boolean alignRight, StyledPopupListener listener,
            StyledPopupDismissListener dismissListener) {
        showStyledPopup(anchor, labels, belowAnchor, alignRight, listener, dismissListener,
                Collections.emptySet());
    }

    private void showStyledPopup(View anchor, String[] labels,
            boolean belowAnchor, boolean alignRight, StyledPopupListener listener,
            StyledPopupDismissListener dismissListener, Set<Integer> disabledPositions) {
        showStyledPopup(anchor, labels, belowAnchor, alignRight, listener, dismissListener,
                disabledPositions, dp(this, 24));
    }

    private void showStyledPopup(View anchor, String[] labels,
            boolean belowAnchor, boolean alignRight, StyledPopupListener listener,
            StyledPopupDismissListener dismissListener, Set<Integer> disabledPositions,
            int aboveAnchorGapPx) {
        showStyledPopup(anchor, labels, belowAnchor, alignRight, listener, dismissListener,
                disabledPositions, aboveAnchorGapPx, null);
    }

    private void showStyledPopup(View anchor, String[] labels,
            boolean belowAnchor, boolean alignRight, StyledPopupListener listener,
            StyledPopupDismissListener dismissListener, Set<Integer> disabledPositions,
            int aboveAnchorGapPx, View popoverAnchor) {
        showStyledPopup(anchor, labels, belowAnchor, alignRight, listener, dismissListener,
                disabledPositions, aboveAnchorGapPx, popoverAnchor, 0);
    }

    private void showStyledPopup(View anchor, String[] labels,
            boolean belowAnchor, boolean alignRight, StyledPopupListener listener,
            StyledPopupDismissListener dismissListener, Set<Integer> disabledPositions,
            int aboveAnchorGapPx, View popoverAnchor, int topClearancePx) {
        if (anchor == null || labels == null || labels.length == 0) return;
        final String[] displayedLabels = AppLocalization.texts(this, labels);
        final Set<Integer> disabledItems = disabledPositions == null
                ? Collections.emptySet() : disabledPositions;
        if (activeStyledPopup != null) activeStyledPopup.dismiss();
        final boolean[] itemSelected = {false};

        View positionAnchor = popoverAnchor == null ? anchor : popoverAnchor;
        Rect visibleFrame = new Rect();
        positionAnchor.getWindowVisibleDisplayFrame(visibleFrame);
        int viewportWidth = visibleFrame.width() > 0
                ? visibleFrame.width() : getResources().getDisplayMetrics().widthPixels;
        int viewportHeight = visibleFrame.height() > 0
                ? visibleFrame.height() : getResources().getDisplayMetrics().heightPixels;
        int[] anchorLocation = new int[2];
        positionAnchor.getLocationOnScreen(anchorLocation);

        android.util.DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
        int shortestSide = Math.min(displayMetrics.widthPixels, displayMetrics.heightPixels);
        int viewportLeft = visibleFrame.width() > 0 ? visibleFrame.left : 0;
        int viewportRight = visibleFrame.width() > 0
                ? visibleFrame.right : viewportLeft + viewportWidth;
        int sideMargin = dp(this, 12);
        int width = Math.min(Math.round(shortestSide * 0.6f),
                Math.max(1, viewportWidth - sideMargin * 2));
        int rowHeight = dp(this, 52);
        int maximumHeight = Math.max(rowHeight + dp(this, 2), viewportHeight - dp(this, 16));
        int height = Math.min(displayedLabels.length * rowHeight + dp(this, 2), maximumHeight);
        FrameLayout contentRoot = findViewById(android.R.id.content);
        StyledPopoverPlacement popoverPlacement = popoverAnchor == null ? null
                : calculateStyledPopoverPlacement(popoverAnchor, contentRoot,
                        visibleFrame, width, height, rowHeight, 14);
        if (popoverPlacement != null) {
            width = popoverPlacement.menuWidth;
            height = popoverPlacement.menuHeight;
        }

        boolean useGlass = isPopupGlassAvailable();
        int cornerRadius = 14;
        EdgeFadeListView menu = new EdgeFadeListView(this);
        menu.setBackground(useGlass
                ? rounded(Color.TRANSPARENT, cornerRadius, 0)
                : rounded(COLOR_SURFACE, cornerRadius, 0));
        menu.setClipToOutline(true);
        menu.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        menu.setPadding(0, 0, 0, 0);
        menu.setDivider(new ColorDrawable(Color.TRANSPARENT));
        menu.setDividerHeight(0);
        menu.setSelector(new ColorDrawable(Color.TRANSPARENT));
        menu.setVerticalScrollBarEnabled(false);
        menu.setFocusable(true);
        menu.setFocusableInTouchMode(true);

        final int[] focusedPosition = {0};
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_list_item_1, displayedLabels) {
            @Override public boolean areAllItemsEnabled() {
                return disabledItems.isEmpty();
            }

            @Override public boolean isEnabled(int position) {
                return !disabledItems.contains(position);
            }

            @Override public View getView(int position, View recycled, ViewGroup parent) {
                TextView row = (TextView) super.getView(position, recycled, parent);
                boolean enabled = isEnabled(position);
                row.setText(displayedLabels[position]);
                row.setEnabled(enabled);
                row.setTextColor(enabled ? COLOR_TEXT : COLOR_MUTED);
                row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
                row.setSingleLine(true);
                row.setEllipsize(android.text.TextUtils.TruncateAt.END);
                row.setMinHeight(rowHeight);
                row.setPadding(dp(MainActivity.this, 18), dp(MainActivity.this, 10),
                        dp(MainActivity.this, 18), dp(MainActivity.this, 10));
                row.setBackground(commandMenuRowBackground(useGlass));
                row.setSelected(enabled && position == focusedPosition[0]);
                return row;
            }
        };
        menu.setAdapter(adapter);
        menu.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onNothingSelected(AdapterView<?> parent) { }
            @Override public void onItemSelected(AdapterView<?> parent, View view,
                    int position, long id) {
                if (position >= 0 && focusedPosition[0] != position) {
                    focusedPosition[0] = position;
                    adapter.notifyDataSetChanged();
                }
            }
        });

        View popupContent = useGlass
                ? createPopupGlassContainer(menu, cornerRadius,
                        GlassEffectLevels.POPUP, true)
                : menu;
        AppPopupScrollbars.hide(popupContent);
        int popupWidth = width;
        int popupHeight = height;
        if (popoverPlacement != null) {
            popupWidth = popoverPlacement.menuWidth;
            popupHeight = popoverPlacement.menuHeight;
        }
        PopupWindow popup = new PopupWindow(popupContent, popupWidth, popupHeight, true);
        popup.setWindowLayoutType(WindowManager.LayoutParams.TYPE_APPLICATION_SUB_PANEL);
        popup.setBackgroundDrawable(useGlass
                ? rounded(Color.TRANSPARENT, cornerRadius, 0)
                : new ColorDrawable(Color.TRANSPARENT));
        popup.setElevation(0);
        popup.setOutsideTouchable(true);
        popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
        popup.setClippingEnabled(true);

        AppPopupDimLayer dim = new AppPopupDimLayer(
                this, 0x80000000, cornerRadius);
        contentRoot.addView(dim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        dim.setOnClickListener(view -> popup.dismiss());
        activeStyledPopup = popup;
        activeAnchoredPopup = popup;
        activePopupDim = dim;
        popup.setOnDismissListener(() -> {
            removeActivePopupGlass();
            if (dim.getParent() instanceof ViewGroup) {
                ((ViewGroup) dim.getParent()).removeView(dim);
            }
            if (activeStyledPopup == popup) {
                activeStyledPopup = null;
                activePopupDim = null;
                syncNavigationGlassOverlay();
            }
            if (activeAnchoredPopup == popup) activeAnchoredPopup = null;
            if (dismissListener != null) dismissListener.onDismiss(itemSelected[0]);
        });
        menu.setSelection(0);

        if (popoverPlacement != null) {
            popup.showAtLocation(contentRoot, Gravity.TOP | Gravity.LEFT,
                    popoverPlacement.left + popoverPlacement.menuOffsetX,
                    popoverPlacement.top + popoverPlacement.menuOffsetY);
        } else {
            int popupLeft = alignRight
                    ? viewportRight - width - sideMargin
                    : Math.max(viewportLeft + sideMargin, anchorLocation[0]);
            popupLeft = Math.max(viewportLeft + sideMargin,
                    Math.min(popupLeft, viewportRight - sideMargin - width));
            int horizontalOffset = popupLeft - anchorLocation[0];
            if (belowAnchor) {
                popup.showAsDropDown(anchor, horizontalOffset, dp(this, 8));
            } else if (topClearancePx > 0) {
                int[] rootLocation = new int[2];
                contentRoot.getLocationOnScreen(rootLocation);
                int visibleTop = visibleFrame.height() > 0
                        ? visibleFrame.top - rootLocation[1] : 0;
                int visibleBottom = visibleFrame.height() > 0
                        ? visibleFrame.bottom - rootLocation[1] : contentRoot.getHeight();
                int popupTop = anchorLocation[1] - rootLocation[1] - height
                        - aboveAnchorGapPx;
                int safeTop = Math.max(0, visibleTop) + topClearancePx;
                int safeBottom = Math.min(contentRoot.getHeight(), visibleBottom)
                        - sideMargin;
                popupTop = clamp(popupTop, safeTop, safeBottom - height);
                popup.showAtLocation(contentRoot, Gravity.TOP | Gravity.LEFT,
                        popupLeft - rootLocation[0], popupTop);
            } else {
                popup.showAsDropDown(anchor, horizontalOffset,
                        -height - anchor.getHeight() - aboveAnchorGapPx);
            }
        }
        dim.attach(popup, contentRoot);
        syncNavigationGlassOverlay();
        menu.requestFocus();
        menu.setSelection(0);
        menu.setOnItemClickListener((parent, view, position, id) -> {
            if (position < 0 || position >= displayedLabels.length
                    || disabledItems.contains(position)) return;
            itemSelected[0] = true;
            popup.dismiss();
            if (listener != null) listener.onSelected(position);
        });
    }

    private android.graphics.drawable.Drawable commandMenuRowBackground(boolean useGlass) {
        android.graphics.drawable.StateListDrawable states =
                new android.graphics.drawable.StateListDrawable();
        int[][] activeStates = {
                {android.R.attr.state_focused},
                {android.R.attr.state_activated},
                {android.R.attr.state_selected},
                {android.R.attr.state_pressed}
        };
        for (int[] state : activeStates) {
            states.addState(state, useGlass
                    ? new ColorDrawable(GlassEffectLevels.ACTIVE_NEUTRAL_OVERLAY_COLOR)
                    : rounded(COLOR_SURFACE_SELECTED, 0, 0));
        }
        states.addState(new int[0], rounded(Color.TRANSPARENT, 0, 0));
        return states;
    }

    private void showUpdateCheck() {
        if (availableUpdate != null) {
            AppUpdateUi.download(this, availableUpdate);
            return;
        }
        if (checkingForUpdate) return;
        checkingForUpdate = true;
        refreshUpdateRow();
        AppUpdateUi.check(this, (release, error) -> {
            checkingForUpdate = false;
            availableUpdate = release;
            if (error != null) {
                if (updateDescription != null) {
                    updateDescription.setText(AppLocalization.text(this,
                            "Không kiểm tra được cập nhật"));
                }
            } else if (release == null && updateDescription != null) {
                updateDescription.setText(AppLocalization.text(this,
                        "Hiện chưa có bản cập nhật"));
            } else if (updateDescription != null) {
                updateDescription.setText(AppLocalization.text(this,
                        "Đã có bản cập nhật mới"));
            }
            refreshUpdateAction();
        });
    }

    private void refreshUpdateAction() {
        if (updateAction != null) setMoreActionLabel(updateAction, AppLocalization.text(this,
                availableUpdate == null ? "Kiểm tra" : "Tải về"));
    }

    private void showIntroduction() {
        boolean english = AppLocalization.isEnglish(this);
        try {
            showInfoPopup(english ? "About" : "Giới thiệu",
                    AboutPopupContent.create(this, COLOR_TEXT, COLOR_ACCENT), true);
        } catch (IOException error) {
            showError(error);
        }
    }

    private void showInfoPopup(String title, View content, boolean scrollable) {
        LinearLayout panel = collectionModalPanel(title);
        panel.setPadding(dp(this, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(this, AppPopupDimensions.CONTENT_POPUP_TOP_PADDING_DP),
                dp(this, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(this, AppPopupDimensions.CONTENT_POPUP_BOTTOM_PADDING_DP));
        ScrollView scroll = null;
        if (scrollable) {
            scroll = new EdgeFadeScrollView(this);
            scroll.setFillViewport(false);
            scroll.setVerticalScrollBarEnabled(false);
            scroll.addView(content, new ScrollView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            scrollParams.topMargin = dp(this, AppPopupDimensions.CONTENT_POPUP_BODY_TOP_GAP_DP);
            panel.addView(scroll, scrollParams);
        } else {
            content.setPadding(0, dp(this, AppPopupDimensions.CONTENT_POPUP_BODY_TOP_GAP_DP),
                    0, 0);
            panel.addView(content, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        TextView close = createInfoPopupCloseButton();
        addInfoPopupFooter(panel, close);
        if (scroll != null) {
            int popupWidth = AppPopupViewport.popupWidth(this);
            fitModalScrollView(panel, scroll, popupWidth, modalViewportHeightPx(),
                    AppPopupDimensions.ABOUT_PORTRAIT_SCROLL_CAP_DP);
            if (currentScreen == TAB_MORE) {
                ScrollCueOverlay.installAtFooterSeam(this, panel, scroll,
                        AppPopupDimensions.FOOTER_TOP_GAP_DP,
                        isFrostedGlassActive() ? popupBlurTarget : null);
            }
        }
        PopupWindow popup = showModalPopup(panel, false);
        if (scroll != null)
            activePopupPortraitScrollCapDp =
                    AppPopupDimensions.ABOUT_PORTRAIT_SCROLL_CAP_DP;
        close.setOnClickListener(view -> popup.dismiss());
    }

    int modalViewportHeightPx() {
        return AppPopupViewport.availableHeight(this, root);
    }

    View popupSafeRoot() {
        return root;
    }

    private int modalPopupCenterOffsetYPx() {
        return AppPopupViewport.verticalCenterOffset(this);
    }

    private TextView createInfoPopupCloseButton() {
        String label = "Tiếng Việt".equals(AppPreferences.automaticLanguage(this))
                ? "Đóng" : "Close";
        TextView close = styledActionButton(label, true);
        close.setPadding(dp(this, AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP),
                0, dp(this, AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP), 0);
        close.setMinHeight(dp(this, AppPopupDimensions.CONTENT_POPUP_FOOTER_HEIGHT_DP));
        return close;
    }

    private TextView createSelectionPopupCloseButton() {
        String label = "Tiếng Việt".equals(AppPreferences.automaticLanguage(this))
                ? "Đóng" : "Close";
        TextView close = styledActionButton(label, true);
        close.setPadding(dp(this, AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP),
                0, dp(this, AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP), 0);
        close.setMinHeight(dp(this, AppPopupDimensions.COMPACT_CLOSE_MIN_HEIGHT_DP));
        return close;
    }

    private void addInfoPopupFooter(LinearLayout panel, TextView close) {
        AppPopupFooter.add(this, panel, null, null, close);
    }

    private void addSelectionPopupFooter(LinearLayout panel, TextView close) {
        AppPopupFooter.add(this, panel, null, null, close);
    }

    private void requestStoragePermissionOnFirstLaunch() {
        if (isFinishing() || isDestroyed() || hasStorageAccess()) return;
        ensureStorageAccess(false);
    }

    private void showAddSourcePopup(View anchor, boolean belowAnchor) {
        if (busy) return;
        if (activeStyledPopup != null) activeStyledPopup.dismiss();
        int previousNavigationTab = activeNavigationTab;
        showStyledPopup(anchor, new String[]{"Chọn tệp", "Chọn thư mục"},
                belowAnchor, true, position -> openGameFileManager(position == 1),
                itemSelected -> {
                    if (!itemSelected) setActiveNavigation(previousNavigationTab);
                }, Collections.emptySet(), isLandscape()
                        ? dp(this, 24) : addSourcePopupGapFromNavigationBar(anchor));
    }

    private int addSourcePopupGapFromNavigationBar(View anchor) {
        int sideMargin = dp(this, 12);
        if (anchor == null || navigationBar == null || navigationBar.getHeight() <= 0)
            return sideMargin;

        int[] anchorLocation = new int[2];
        int[] barLocation = new int[2];
        anchor.getLocationOnScreen(anchorLocation);
        navigationBar.getLocationOnScreen(barLocation);
        int anchorInset = Math.max(0, anchorLocation[1] - barLocation[1]);
        return sideMargin + anchorInset;
    }

    private void openGameFileManager(boolean folderPicker) {
        if (busy) return;
        ensureStorageAccess(true, folderPicker);
    }

    private void ensureStorageAccess(boolean openManagerAfterGrant) {
        ensureStorageAccess(openManagerAfterGrant, false);
    }

    private void ensureStorageAccess(boolean openManagerAfterGrant, boolean folderPicker) {
        if (StorageAccessPolicy.usesAllFilesAccess(Build.VERSION.SDK_INT)) {
            if (Environment.isExternalStorageManager()) {
                if (!interfaceInitialized) initializeApplicationInterface();
                if (openManagerAfterGrant) launchGameFileManager(folderPicker);
                return;
            }
            openManagerAfterStorageGrant = openManagerAfterGrant;
            folderPickerAfterStorageGrant = openManagerAfterGrant && folderPicker;
            waitingForAllFilesSettings = true;
            try {
                Intent settings = new Intent(
                        android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                settings.setData(Uri.parse("package:" + getPackageName()));
                startActivityForResult(settings, REQUEST_ALL_FILES_SETTINGS);
            } catch (android.content.ActivityNotFoundException error) {
                try {
                    startActivityForResult(new Intent(
                            android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),
                            REQUEST_ALL_FILES_SETTINGS);
                } catch (android.content.ActivityNotFoundException unavailable) {
                    waitingForAllFilesSettings = false;
                    openManagerAfterStorageGrant = false;
                    folderPickerAfterStorageGrant = false;
                    showError(new IOException(
                            "Thiết bị không hỗ trợ trang cấp quyền truy cập bộ nhớ.", unavailable));
                }
            }
            return;
        }

        if (hasLegacyStoragePermission() && !interfaceInitialized) {
            initializeApplicationInterface();
        }
        if (!hasLegacyStoragePermission()) {
            openManagerAfterStorageGrant = openManagerAfterGrant;
            folderPickerAfterStorageGrant = openManagerAfterGrant && folderPicker;
            ArrayList<String> permissions = new ArrayList<>();
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE);
            if (StorageAccessPolicy.requiresLegacyWritePermission(Build.VERSION.SDK_INT)) {
                permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            }
            requestPermissions(permissions.toArray(new String[0]),
                    REQUEST_STORAGE_PERMISSION);
            return;
        }
        if (openManagerAfterGrant) launchGameFileManager(folderPicker);
    }

    private boolean hasLegacyStoragePermission() {
        int sdk = Build.VERSION.SDK_INT;
        if (!StorageAccessPolicy.usesLegacyRuntimePermissions(sdk)) return sdk < 23;
        boolean canRead = checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
        boolean canWrite = !StorageAccessPolicy.requiresLegacyWritePermission(sdk)
                || checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
        return StorageAccessPolicy.hasLegacyAccess(sdk, canRead, canWrite);
    }

    private boolean hasStorageAccess() {
        int sdk = Build.VERSION.SDK_INT;
        if (StorageAccessPolicy.usesAllFilesAccess(sdk))
            return Environment.isExternalStorageManager();
        return hasLegacyStoragePermission();
    }

    private void launchGameFileManager(boolean folderPicker) {
        File storageRoot = Environment.getExternalStorageDirectory();
        Intent intent = new Intent(this, GameFileManagerActivity.class);
        intent.putExtra(GameFileManagerActivity.EXTRA_ROOT_PATH,
                storageRoot.getAbsolutePath());
        intent.putExtra(GameFileManagerActivity.EXTRA_PICK_FOLDER, folderPicker);
        startActivityForResult(intent, PICK_FILE_MANAGER);
    }

    private void chooseStorageLocation() {
        if (busy) return;
        if (!hasStorageAccess()) {
            ensureStorageAccess(false);
            return;
        }
        Intent intent = new Intent(this, GameFileManagerActivity.class);
        intent.putExtra(GameFileManagerActivity.EXTRA_ROOT_PATH,
                Environment.getExternalStorageDirectory().getAbsolutePath());
        intent.putExtra(GameFileManagerActivity.EXTRA_PICK_FOLDER, true);
        intent.putExtra(GameFileManagerActivity.EXTRA_PICK_STORAGE, true);
        startActivityForResult(intent, PICK_STORAGE_FOLDER);
    }

    private void applyStorageLocation(String directory) {
        if (busy || directory == null || directory.trim().isEmpty()) return;
        setBusy(true);
        worker.execute(() -> {
            String failure = null;
            ArrayList<GameCollectionStore.Collection> loadedCollections = null;
            try {
                GameStorage.setRoot(this, new File(directory));
                loadedCollections = GameCollectionStore.load(this);
            } catch (Exception error) {
                failure = error.getMessage() == null
                        ? "Không thể đổi thư mục lưu game." : error.getMessage();
            }
            final String result = failure;
            final ArrayList<GameCollectionStore.Collection> restored = loadedCollections;
            runOnUiThread(() -> {
                setBusy(false);
                if (result != null) {
                    showError(new IOException(result));
                    return;
                }
                collections.clear();
                if (restored != null) collections.addAll(restored);
                libraryScanComplete = false;
                if (currentScreen == TAB_MORE) {
                    renderMore(contentScroll == null ? 0 : contentScroll.getScrollY());
                }
                refreshLibrary();
                Toast.makeText(this, AppLocalization.text(this,
                        "Đã đổi thư mục lưu game."), Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void refreshLibrary() {
        if (isFinishing() || isDestroyed() || libraryWorker.isShutdown()) return;
        if (!activityResumed && !hasBeenResumed) skipNextResumeLibraryRefresh = true;
        libraryWorker.execute(() -> {
            List<GameLibrary.Game> found;
            try {
                found = GameLibrary.scan(this);
            } catch (IOException error) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) showError(error);
                });
                return;
            }
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (remapCollectionPaths(found)) saveCollections();
                ArrayList<GameLibrary.Game> displayGames = new ArrayList<>(found);
                HashSet<String> scannedPaths = new HashSet<>();
                for (GameLibrary.Game game : found) scannedPaths.add(gamePath(game));
                java.util.Iterator<Map.Entry<String, GameLibrary.Game>> pendingIterator =
                        pendingImportedGames.entrySet().iterator();
                while (pendingIterator.hasNext()) {
                    Map.Entry<String, GameLibrary.Game> entry = pendingIterator.next();
                    if (scannedPaths.contains(entry.getKey())) {
                        pendingIterator.remove();
                    } else {
                        displayGames.add(entry.getValue());
                    }
                }
                games.clear();
                games.addAll(displayGames);
                gameDataSummaries.clear();
                libraryScanComplete = true;
                renderGames(contentScroll.getScrollY());
            });
            try {
                GameLibrary.persistDiskCache(this, found);
            } catch (IOException error) {
                android.util.Log.w("J2MEX", "Could not save the game-library cache", error);
            }
            // Save inspection stays off the main thread and begins after the initial render.
            HashMap<String, GameDataTransfer.Summary> dataSummaries = new HashMap<>();
            try {
                File gamesRoot = GameStorage.gamesDirectory(this);
                for (GameLibrary.Game game : found) {
                    try {
                        dataSummaries.put(gamePath(game),
                                GameDataTransfer.inspect(gamesRoot, game.jar));
                    } catch (IOException error) {
                        android.util.Log.w("J2MEX", "Could not inspect game save data",
                                error);
                        dataSummaries.put(gamePath(game),
                                GameDataTransfer.Summary.unknown());
                    }
                }
            } catch (IOException error) {
                android.util.Log.w("J2MEX", "Could not inspect game save data", error);
                for (GameLibrary.Game game : found)
                    dataSummaries.put(gamePath(game), GameDataTransfer.Summary.unknown());
            }
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                gameDataSummaries.clear();
                gameDataSummaries.putAll(dataSummaries);
            });
        });
    }

    private boolean remapCollectionPaths(List<GameLibrary.Game> found) {
        HashMap<String, String> movedPaths = new HashMap<>();
        for (GameLibrary.Game game : found) {
            if (game.previousJarPath != null) {
                movedPaths.put(game.previousJarPath, game.jar.getAbsolutePath());
            }
        }
        if (movedPaths.isEmpty()) return false;
        boolean changed = false;
        for (GameCollectionStore.Collection collection : collections) {
            for (int index = collection.gamePaths.size() - 1; index >= 0; index--) {
                String replacement = movedPaths.get(collection.gamePaths.get(index));
                if (replacement == null) continue;
                if (collection.gamePaths.contains(replacement)) {
                    collection.gamePaths.remove(index);
                } else {
                    collection.gamePaths.set(index, replacement);
                }
                changed = true;
            }
        }
        return changed;
    }

    private void prepareAndLaunch(File jar, String name) {
        if (busy) return;
        final long launchRequestUptimeMs = android.os.SystemClock.elapsedRealtime();
        setLauncherHomePinned(this, false);
        setBusy(true);
        worker.execute(() -> {
            try {
                if (!runtimeReady) {
                    HostFiles.prepare(this);
                    runtimeReady = true;
                }
                File selected = jar == null ? new File(getFilesDir(), "sample.jar") : jar;
                if (!selected.isFile()) throw new IOException("Không còn tìm thấy JAR đã chọn");
                getPreferences(0).edit()
                        .putString("recentPath", selected.getAbsolutePath())
                        .putString("recentName", name).apply();
                runOnUiThread(() -> {
                    setBusy(false);
                    if (isFinishing() || isDestroyed()) return;
                    pruneStaleRuntimeSessions();
                    RuntimeSessionStore.Session existing =
                            RuntimeSessionStore.findForJar(this, selected.getAbsolutePath());
                    if (existing != null) {
                        if (existing.processId > 0 && isRuntimeSessionProcessAlive(existing)) {
                            HostFiles.recordRuntimeSessionRoute(
                                    this, existing, "reuse-existing-session");
                            openRuntimeSession(existing);
                            return;
                        }
                        if (isRuntimeSessionLaunchPending(existing)) {
                            Toast.makeText(this, AppLocalization.text(this,
                                    "Đang khởi động."), Toast.LENGTH_SHORT).show();
                            return;
                        }
                        RuntimeSessionStore.remove(this, existing.id);
                        BackgroundGameService.stop(this, existing.slot);
                    }
                    RuntimeSessionStore.Session session;
                    try {
                        session = RuntimeSessionStore.reserve(
                                this, selected.getAbsolutePath(), name);
                    } catch (IOException error) {
                        showError(error);
                        return;
                    }
                    if (session == null) {
                        showError(new IOException(
                        "Đang chạy tối đa 5 game. Hãy đóng một phiên trước khi mở game khác."));
                        return;
                    }
                    Class<? extends RuntimeActivity> runtimeActivity =
                            runtimeActivityFor(selected, session.slot);
                    Intent intent = new Intent(this, runtimeActivity);
                    intent.putExtra("jar", selected.getAbsolutePath());
                    intent.putExtra("title", session.title);
                    intent.putExtra(RuntimeSessionStore.EXTRA_SESSION_ID, session.id);
                    intent.putExtra(RuntimeSessionStore.EXTRA_SESSION_SLOT, session.slot);
                    intent.putExtra(RuntimeActivity.EXTRA_LAUNCH_REQUEST_UPTIME,
                            launchRequestUptimeMs);
                    AppPreferences.addRuntimeSnapshotExtras(this, intent);
                    boolean launchStateSaved = jar == null
                            || GameSettings.markLaunched(this, selected);
                    HostFiles.recordRuntimeSessionRoute(this, session, "launch-request");
                    try {
                        startActivity(intent);
                    } catch (RuntimeException error) {
                        RuntimeSessionStore.remove(this, session.id);
                        showError(error);
                        return;
                    }
                    if (!launchStateSaved) {
                        Toast.makeText(this, AppLocalization.text(this,
                                "Không thể lưu trạng thái cài đặt game."),
                                Toast.LENGTH_LONG).show();
                    }
                });
            } catch (Throwable error) {
                runOnUiThread(() -> {
                    setBusy(false);
                    showError(error);
                });
            }
        });
    }

    private void openGame(GameLibrary.Game game) {
        if (game == null || game.jar == null || !game.jar.isFile() || busy) return;
        setLauncherHomePinned(this, false);
        if (GameSettings.hasLaunched(this, game.jar)) {
            prepareAndLaunch(game.jar, game.title);
        } else {
            openGameSettings(game.jar, game.title, true);
        }
    }

    private Class<? extends RuntimeActivity> runtimeActivityFor(
            RuntimeSessionStore.Session session) {
        Class<? extends RuntimeActivity> recorded =
                RuntimeSessionStore.activityClassForSession(session);
        if (recorded != null) return recorded;
        return runtimeActivityFor(new File(session.jarPath), session.slot);
    }

    private Class<? extends RuntimeActivity> runtimeActivityFor(File jar, int slot) {
        if (slot >= 2) {
            switch (slot) {
                case 2: return RuntimeThirdActivity.class;
                case 3: return RuntimeFourthActivity.class;
                case 4: return RuntimeFifthActivity.class;
                default: throw new IllegalArgumentException("Unsupported runtime slot");
            }
        }
        int orientation = GameSettings.load(this, jar).orientationMode;
        if (slot == 0) {
            if (orientation == GameSettings.ORIENTATION_LANDSCAPE)
                return RuntimeLandscapeActivity.class;
            if (orientation == GameSettings.ORIENTATION_PORTRAIT)
                return RuntimePortraitActivity.class;
            return RuntimeActivity.class;
        }
        if (orientation == GameSettings.ORIENTATION_LANDSCAPE)
            return RuntimeSecondLandscapeActivity.class;
        if (orientation == GameSettings.ORIENTATION_PORTRAIT)
            return RuntimeSecondPortraitActivity.class;
        return RuntimeSecondActivity.class;
    }

    private boolean isRuntimeSessionProcessAlive(RuntimeSessionStore.Session session) {
        if (session == null || session.processId <= 0) return false;
        ActivityManager manager = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        if (manager == null) return false;
        List<ActivityManager.RunningAppProcessInfo> processes = manager.getRunningAppProcesses();
        if (processes == null) return false;
        String expectedName = RuntimeSessionStore.processName(this, session.slot);
        for (ActivityManager.RunningAppProcessInfo process : processes) {
            if (process.pid == session.processId && expectedName.equals(process.processName))
                return true;
        }
        return false;
    }

    private boolean openRuntimeSession(RuntimeSessionStore.Session session) {
        if (session == null) return false;
        if (isRuntimeSessionLaunchPending(session)) {
            Toast.makeText(this, AppLocalization.text(this,
                    "Đang khởi động."), Toast.LENGTH_SHORT).show();
            return false;
        }
        File jar = new File(session.jarPath);
        if (!jar.isFile() || !isRuntimeSessionProcessAlive(session)) {
            RuntimeSessionStore.remove(this, session.id);
            BackgroundGameService.stop(this, session.slot);
            renderGames(contentScroll == null ? 0 : contentScroll.getScrollY());
            Toast.makeText(this, AppLocalization.text(this,
                    "Game này không còn chạy. Hãy mở lại từ thư viện."),
                    Toast.LENGTH_LONG).show();
            return false;
        }
        setLauncherHomePinned(this, false);
        try {
            RuntimeSessionStore.setForeground(this, session.id);
        } catch (IOException error) {
            showError(error);
            return false;
        }
        Intent intent = new Intent(this, runtimeActivityFor(session));
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra("jar", jar.getAbsolutePath());
        intent.putExtra("title", session.title);
        intent.putExtra(RuntimeSessionStore.EXTRA_SESSION_ID, session.id);
        intent.putExtra(RuntimeSessionStore.EXTRA_SESSION_SLOT, session.slot);
        intent.putExtra(RuntimeActivity.EXTRA_LAUNCH_REQUEST_UPTIME,
                android.os.SystemClock.elapsedRealtime());
        AppPreferences.addRuntimeSnapshotExtras(this, intent);
        HostFiles.recordRuntimeSessionRoute(this, session, "resume-request");
        startActivity(intent);
        return true;
    }

    private void openSessionOverview() {
        Intent intent = new Intent(this, SessionOverviewActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        RuntimeSessionStore.Session foreground = RuntimeSessionStore.foreground(this);
        if (foreground != null)
            intent.putExtra(RuntimeSessionStore.EXTRA_SESSION_ID, foreground.id);
        startActivity(intent);
    }

    private boolean isRuntimeSessionLaunchPending(RuntimeSessionStore.Session session) {
        return session != null && session.processId <= 0
                && System.currentTimeMillis() - session.startedAt < 120_000L;
    }

    private boolean returnToActiveRuntime() {
        RuntimeSessionStore.Session session = RuntimeSessionStore.foreground(this);
        if (session == null) return false;
        if (!isRuntimeSessionProcessAlive(session)
                || !new File(session.jarPath).isFile()) {
            RuntimeSessionStore.remove(this, session.id);
            BackgroundGameService.stop(this, session.slot);
            return false;
        }
        return openRuntimeSession(session);
    }

    private void openGameSettings(File jar, String name, boolean launchAfterSave) {
        if (busy || jar == null || !jar.isFile()) return;
        Intent intent = new Intent(this, GameSettingsActivity.class);
        intent.putExtra(GameSettingsActivity.EXTRA_JAR, jar.getAbsolutePath());
        intent.putExtra(GameSettingsActivity.EXTRA_TITLE, name);
        intent.putExtra(GameSettingsActivity.EXTRA_LAUNCH_AFTER_SAVE, launchAfterSave);
        startActivityForResult(intent, REQUEST_GAME_SETTINGS);
    }

    private void confirmResetGameData(GameLibrary.Game game) {
        LinearLayout panel = collectionModalPanel("Đặt lại dữ liệu game?");
        TextView message = new TextView(this);
        boolean vietnamese = "Tiếng Việt".equals(AppPreferences.automaticLanguage(this));
        message.setText(vietnamese
                ? "Dữ liệu lưu của “" + game.title
                        + "” (RMS và FileConnection) sẽ bị xóa vĩnh viễn. "
                        + "Tệp game và thiết lập điều khiển vẫn được giữ."
                : "Saved data for “" + game.title
                        + "” (RMS and FileConnection files) will be permanently deleted. "
                        + "The game JAR and control settings will remain.");
        message.setTextColor(COLOR_MUTED);
        message.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        message.setLineSpacing(dp(this, 2), 1f);
        message.setPadding(0, dp(this, 12), 0, 0);
        panel.addView(message, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView cancel = styledActionButton("Hủy", false);
        TextView confirm = styledActionButton(
                AppLocalization.text(this, "Xác nhận"), true);
        AppPopupFooter.add(this, panel, null, cancel, confirm);

        PopupWindow popup = showConfirmationPopup(panel);
        cancel.setOnClickListener(view -> popup.dismiss());
        confirm.setOnClickListener(view -> {
            popup.dismiss();
            resetGameData(game);
        });
    }

    private void resetGameData(GameLibrary.Game game) {
        if (busy || game == null || game.jar == null) return;
        setBusy(true);
        worker.execute(() -> {
            String failure = null;
            try {
                GameStorage.resetGameData(this, game.jar);
            } catch (Exception error) {
                failure = error.getMessage() == null
                        ? "Không thể đặt lại dữ liệu game." : error.getMessage();
            }
            final String result = failure;
            runOnUiThread(() -> {
                setBusy(false);
                if (result != null) {
                    showError(new IOException(result));
                } else {
                    // The cached summary still describes the save data that was just removed.
                    // Update it immediately so data sync becomes available without waiting for
                    // another full library scan and deferred save inspection.
                    gameDataSummaries.put(gamePath(game), GameDataTransfer.Summary.empty());
                    Toast.makeText(this, AppLocalization.text(this,
                            "Đã đặt lại dữ liệu game."), Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void confirmUninstallGame(GameLibrary.Game game) {
        LinearLayout panel = collectionModalPanel("Gỡ cài đặt game?");
        TextView message = new TextView(this);
        boolean vietnamese = "Tiếng Việt".equals(AppPreferences.automaticLanguage(this));
        message.setText(vietnamese
                ? "“" + game.title + "” sẽ bị gỡ khỏi thư viện và các bộ sưu tập. Toàn bộ thư mục "
                        + "game trong J2MEX/games sẽ bị xóa, gồm JAR, dữ liệu RMS/FileConnection "
                        + "và thiết lập. Tệp JAR nguồn ban đầu không bị xóa."
                : "“" + game.title + "” will be removed from the library and collections. Its "
                        + "entire J2MEX/games folder will be deleted, including the JAR, "
                        + "RMS/FileConnection data, and settings. The original source JAR "
                        + "will not be deleted.");
        message.setTextColor(COLOR_MUTED);
        message.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        message.setLineSpacing(dp(this, 2), 1f);
        message.setPadding(0, dp(this, 12), 0, 0);
        panel.addView(message, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView cancel = styledActionButton("Hủy", false);
        TextView confirm = styledActionButton(
                AppLocalization.text(this, "Xác nhận"), true);
        AppPopupFooter.add(this, panel, null, cancel, confirm);

        PopupWindow popup = showConfirmationPopup(panel);
        cancel.setOnClickListener(view -> popup.dismiss());
        confirm.setOnClickListener(view -> {
            popup.dismiss();
            uninstallGame(game);
        });
    }

    private void uninstallGame(GameLibrary.Game game) {
        if (busy || game == null || game.jar == null) return;
        File jar = game.jar;
        setBusy(true);
        worker.execute(() -> {
            String failure = null;
            try {
                GameStorage.deleteGameDirectory(this, jar);
            } catch (Exception error) {
                failure = error.getMessage() == null
                        ? "Không thể gỡ cài đặt game." : error.getMessage();
            }
            final String result = failure;
            runOnUiThread(() -> {
                setBusy(false);
                if (result != null) {
                    Toast.makeText(this, AppLocalization.text(this, result),
                            Toast.LENGTH_LONG).show();
                    refreshLibrary();
                    return;
                }
                String path = gamePath(game);
                games.remove(game);
                for (GameCollectionStore.Collection collection : collections) {
                    collection.gamePaths.remove(path);
                }
                saveCollections();
                renderGames(contentScroll == null ? 0 : contentScroll.getScrollY());
                Toast.makeText(this, AppLocalization.text(this,
                        "Đã gỡ game và xóa toàn bộ thư mục dữ liệu."),
                        Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void prepareRuntimeOnStartup() {
        try {
            if (HostFiles.isPrepared(this)) {
                runtimeReady = true;
                refreshLibrary();
                return;
            }
        } catch (IOException error) {
            showError(error);
            return;
        }
        setBusy(true);
        worker.execute(() -> {
            try {
                HostFiles.prepare(this);
                runtimeReady = true;
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setBusy(false);
                    refreshLibrary();
                });
            } catch (Throwable error) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setBusy(false);
                    showError(error);
                });
            }
        });
    }

    private void setBusy(boolean value) {
        busy = value;
        progress.setVisibility(value ? View.VISIBLE : View.GONE);
        if (sortButton != null) sortButton.setEnabled(!value);
        if (viewModeButton != null) viewModeButton.setEnabled(!value);
        if (multitaskHomeButton != null) multitaskHomeButton.setEnabled(!value);
        if (navigationItems[TAB_ADD] != null)
            navigationItems[TAB_ADD].setEnabled(!value);
    }

    private void showError(Throwable error) {
        if (!isFinishing() && !isDestroyed()) {
            String message = error == null ? null : error.getMessage();
            if (message == null || message.trim().isEmpty())
                message = error == null ? "Không thể thực hiện." : error.toString();
            showStyledMessagePopup("Không thể thực hiện", message,
                    "Đóng", null, null);
        }
    }

    private void showStyledMessagePopup(String title, String message,
            String primaryLabel, String cancelLabel, Runnable primaryAction) {
        LinearLayout panel = collectionModalPanel(title);
        TextView body = new TextView(this);
        body.setText(AppLocalization.text(this, message));
        body.setTextColor(COLOR_MUTED);
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        body.setLineSpacing(dp(this, 2), 1f);
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bodyParams.topMargin = dp(this, 12);
        panel.addView(body, bodyParams);

        TextView cancel = null;
        if (cancelLabel != null) {
            cancel = styledActionButton(cancelLabel, false);
        }
        TextView primary = styledActionButton(primaryLabel, true);
        AppPopupFooter.add(this, panel, null, cancel, primary);

        PopupWindow popup = cancelLabel != null && primaryAction != null
                ? showConfirmationPopup(panel) : showModalPopup(panel, false);
        if (cancel != null) cancel.setOnClickListener(view -> popup.dismiss());
        primary.setOnClickListener(view -> {
            popup.dismiss();
            if (primaryAction != null) primaryAction.run();
        });
    }

    private void showImportedGameSelectionPopup(List<GameLibrary.Game> candidates) {
        LinearLayout panel = collectionModalPanel("Chọn game để mở");
        ScrollView scroll = new EdgeFadeScrollView(this);
        scroll.setFillViewport(false);
        LinearLayout options = new LinearLayout(this);
        options.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(options, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        ArrayList<TextView> optionViews = new ArrayList<>();
        for (GameLibrary.Game game : candidates) {
            TextView option = new TextView(this);
            setTextWithLiteralDots(option, game.title, 2);
            option.setTextColor(COLOR_TEXT);
            option.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            option.setGravity(Gravity.CENTER_VERTICAL);
            option.setPadding(dp(this, AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP),
                    dp(this, AppPopupDimensions.SPACE_2_DP),
                    dp(this, AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP),
                    dp(this, AppPopupDimensions.SPACE_2_DP));
            option.setMinHeight(dp(this, AppPopupDimensions.LIST_ITEM_MIN_HEIGHT_DP));
            option.setBackground(rounded(COLOR_SURFACE_SELECTED, 12, 0x463D4A5E));
            option.setClickable(true);
            option.setFocusable(true);
            LinearLayout.LayoutParams optionParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            optionParams.bottomMargin = dp(this, AppPopupDimensions.SPACE_2_DP);
            options.addView(option, optionParams);
            optionViews.add(option);
        }
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        scrollParams.topMargin = dp(this, AppPopupDimensions.SECTION_GAP_DP);
        panel.addView(scroll, scrollParams);

        TextView close = styledActionButton("Đóng", true);
        AppPopupFooter.add(this, panel, null, null, close);

        fitModalScrollView(panel, scroll,
                AppPopupViewport.popupWidth(this), modalViewportHeightPx());
        PopupWindow popup = showModalPopup(panel, false);
        close.setOnClickListener(view -> popup.dismiss());
        for (int index = 0; index < optionViews.size(); index++) {
            final GameLibrary.Game game = candidates.get(index);
            optionViews.get(index).setOnClickListener(view -> {
                popup.dismiss();
                openGame(game);
            });
        }
    }

    @Override protected void onResume() {
        super.onResume();
        configureLauncherSystemBars(getWindow());
        activityResumed = true;
        hasBeenResumed = true;
        refreshFrostedGlassAppearance();
        for (BlurViewFacade controller : collectionGlassControllers)
            controller.setBlurAutoUpdate(true);
        for (BlurViewFacade controller : activePopupInnerGlassControllers)
            controller.setBlurAutoUpdate(true);
        if (!AppPreferences.keepGameInBackground(this))
            BackgroundGameService.applyBackgroundActivitySetting(this, false);
        updateHomeMultitaskBadge();
        if (pendingHomeOpen && interfaceInitialized) {
            pendingHomeOpen = false;
            if (currentScreen != TAB_HOME) changeScreen(TAB_HOME);
        }
        if (pendingSessionManagerOpen && interfaceInitialized) {
            pendingSessionManagerOpen = false;
            openSessionOverview();
        }
        if (openPendingRuntimeSession()) return;
        if (launcherRuntimeReturnPending) {
            launcherRuntimeReturnPending = false;
            if (returnToActiveRuntime()) return;
        }
        RuntimeSessionStore.Session audioOwner = RuntimeSessionStore.foreground(this);
        RuntimeSessionStore.publishAudioOwner(this,
                audioOwner == null ? null : audioOwner.id);
        AppUpdateManager.resumePendingInstall(this);
        completeStorageSettingsReturn();
        processPendingExternalGameOpen();
        if (contentScroll != null) {
            if (currentScreen == TAB_MORE) renderMore(contentScroll.getScrollY());
            if (skipNextResumeLibraryRefresh) {
                skipNextResumeLibraryRefresh = false;
            } else {
                refreshLibrary();
            }
        }
        if (pendingAutomaticUpdate != null && interfaceInitialized
                && pendingExternalGameUri == null && !checkingForUpdate) {
            AppUpdateManager.Release release = pendingAutomaticUpdate;
            pendingAutomaticUpdate = null;
            showAutomaticUpdatePrompt(release);
        } else {
            checkForAutomaticUpdateOnStartup();
        }
    }

    private boolean openPendingRuntimeSession() {
        if (pendingRuntimeSessionId == null || !interfaceInitialized) return false;
        String requestedSessionId = pendingRuntimeSessionId;
        pendingRuntimeSessionId = null;
        RuntimeSessionStore.Session requestedSession =
                RuntimeSessionStore.find(this, requestedSessionId);
        if (requestedSession != null && openRuntimeSession(requestedSession)) {
            return true;
        } else {
            updateHomeMultitaskBadge();
            if (requestedSession == null) {
                Toast.makeText(this, AppLocalization.text(this,
                        "Game này không còn chạy. Hãy mở lại từ thư viện."),
                        Toast.LENGTH_LONG).show();
            }
        }
        return true;
    }

    @Override protected void onPause() {
        activityResumed = false;
        updateHeaderGlassSurfaces(false);
        if (navigationGlassController != null)
            navigationGlassController.setBlurAutoUpdate(false);
        for (MoreGlassCard card : moreGlassCards)
            card.controller.setBlurAutoUpdate(false);
        for (BlurViewFacade controller : collectionGlassControllers)
            controller.setBlurAutoUpdate(false);
        for (BlurViewFacade controller : activePopupInnerGlassControllers)
            controller.setBlurAutoUpdate(false);
        super.onPause();
    }

    private void checkForAutomaticUpdateOnStartup() {
        if (automaticUpdateCheckRunning || !interfaceInitialized || pendingExternalGameUri != null
                || checkingForUpdate) return;
        if (!AppUpdateManager.shouldCheckAutomatically(this)) return;
        automaticUpdateCheckRunning = true;
        AppUpdateManager.check(this, (release, error) -> {
            automaticUpdateCheckRunning = false;
            if (error != null || isFinishing() || isDestroyed() || checkingForUpdate) return;
            if (release == null) {
                AppUpdateManager.recordAutomaticCheck(this);
                return;
            }
            if (!activityResumed) {
                pendingAutomaticUpdate = release;
                return;
            }
            showAutomaticUpdatePrompt(release);
        });
    }

    private void showAutomaticUpdatePrompt(AppUpdateManager.Release release) {
        availableUpdate = release;
        refreshUpdateRow();
        refreshUpdateAction();
        AppUpdateManager.recordAutomaticCheck(this);
        AppUpdateUi.showAutomaticPrompt(this, release);
    }

    private void completeStorageSettingsReturn() {
        if (!waitingForAllFilesSettings) return;
        waitingForAllFilesSettings = false;
        boolean granted = hasStorageAccess();
        boolean openManager = openManagerAfterStorageGrant;
        boolean folderPicker = folderPickerAfterStorageGrant;
        openManagerAfterStorageGrant = false;
        folderPickerAfterStorageGrant = false;
        if (granted) {
            if (!interfaceInitialized) initializeApplicationInterface();
            if (openManager) launchGameFileManager(folderPicker);
        } else {
            if (!interfaceInitialized) initializeApplicationInterface();
            showStorageAccessRequiredPopup();
        }
        processPendingExternalGameOpen();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                                     int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_POST_NOTIFICATIONS) return;
        if (requestCode != REQUEST_STORAGE_PERMISSION) return;
        boolean granted = grantResults.length > 0;
        for (int result : grantResults) {
            if (result != PackageManager.PERMISSION_GRANTED) {
                granted = false;
                break;
            }
        }
        boolean openManager = openManagerAfterStorageGrant;
        boolean folderPicker = folderPickerAfterStorageGrant;
        openManagerAfterStorageGrant = false;
        folderPickerAfterStorageGrant = false;
        if (granted) {
            if (!interfaceInitialized) initializeApplicationInterface();
            if (openManager) launchGameFileManager(folderPicker);
        } else {
            if (!interfaceInitialized) initializeApplicationInterface();
            showStorageAccessRequiredPopup();
        }
        processPendingExternalGameOpen();
    }

    @Override public void onBackPressed() {
        if (interfaceInitialized && !hasStorageAccess()) {
            if (activeStyledPopup == null) showStorageAccessRequiredPopup();
            return;
        }
        if (currentScreen == TAB_SEARCH) {
            changeScreen(TAB_HOME);
        } else if (currentScreen == TAB_COLLECTION || currentScreen == TAB_MORE) {
            changeScreen(TAB_HOME);
        } else {
            super.onBackPressed();
        }
    }

    private void showStorageAccessRequiredPopup() {
        if (activeStyledPopup != null || hasStorageAccess()) return;
        LinearLayout panel = collectionModalPanel("Cần quyền truy cập bộ nhớ");
        TextView message = new TextView(this);
        message.setText(AppLocalization.text(this,
                "J2MEX cần quyền truy cập bộ nhớ để duyệt thư mục và tìm game. Hãy cấp quyền để tiếp tục, hoặc thoát ứng dụng."));
        message.setTextColor(COLOR_MUTED);
        message.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        message.setLineSpacing(dp(this, 2), 1f);
        LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        messageParams.topMargin = dp(this, 10);
        panel.addView(message, messageParams);

        TextView exit = styledActionButton("Thoát", false);
        TextView grant = styledActionButton("Cấp quyền", true);
        AppPopupFooter.add(this, panel, null, exit, grant);

        PopupWindow popup = showModalPopup(panel, false);
        popup.setFocusable(false);
        popup.setOutsideTouchable(false);
        if (activePopupDim != null) activePopupDim.setOnClickListener(null);
        grant.setOnClickListener(view -> {
            popup.dismiss();
            ensureStorageAccess(false);
        });
        exit.setOnClickListener(view -> {
            popup.dismiss();
            finish();
        });
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == PICK_LAUNCHER_WALLPAPER) {
            if (result == RESULT_OK && data != null) {
                applySelectedLauncherWallpaper(data);
            }
            return;
        }
        if (request == REQUEST_SETTINGS_PROFILE) {
            refreshMoreScreen();
            return;
        }
        if (request == PICK_MIDI_SOUNDFONT) {
            if (result == RESULT_OK && data != null && data.getData() != null) {
                importMidiSoundFont(data.getData());
            }
            return;
        }
        if (AppUpdateManager.isInstallPermissionRequest(request)) {
            AppUpdateManager.resumePendingInstall(this);
            return;
        }
        if (request == REQUEST_GAME_SETTINGS) {
            if (result == RESULT_OK && data != null && !busy) {
                String jarPath = data.getStringExtra(GameSettingsActivity.EXTRA_JAR);
                String title = data.getStringExtra(GameSettingsActivity.EXTRA_TITLE);
                boolean launch = data.getBooleanExtra(
                        GameSettingsActivity.EXTRA_LAUNCH_AFTER_SAVE, false);
                if (launch && jarPath != null) prepareAndLaunch(new File(jarPath), title);
            }
            return;
        }
        if (request == REQUEST_ALL_FILES_SETTINGS) {
            completeStorageSettingsReturn();
            return;
        }
        if (request == PICK_STORAGE_FOLDER) {
            if (result != RESULT_OK || data == null || busy) return;
            String directory = data.getStringExtra(
                    GameFileManagerActivity.EXTRA_SELECTED_DIRECTORY);
            if (directory != null) applyStorageLocation(directory);
            return;
        }
        if (request == PICK_FILE_MANAGER) {
            if (interfaceInitialized) setActiveNavigation(currentScreen);
            if (result != RESULT_OK || data == null || busy) return;
            String directory = data.getStringExtra(
                    GameFileManagerActivity.EXTRA_SELECTED_DIRECTORY);
            if (directory != null) {
                importDirectory(directory);
                return;
            }
            ArrayList<String> selected = data.getStringArrayListExtra(
                    GameFileManagerActivity.EXTRA_SELECTED_FILES);
            if (selected != null && !selected.isEmpty()) importFiles(selected);
            return;
        }
        if (request == HostFiles.EXPORT_LOG) {
            if (result != RESULT_OK || data == null || data.getData() == null) return;
            try {
                HostFiles.exportLog(this, data.getData());
                Toast.makeText(this, AppLocalization.text(this, "Đã lưu log."),
                        Toast.LENGTH_SHORT).show();
            } catch (IOException error) {
                showError(error);
            }
            return;
        }
        if (result != RESULT_OK || data == null || busy) return;
    }

    private void importFiles(List<String> paths) {
        ArrayList<File> files = new ArrayList<>();
        for (String path : paths) files.add(new File(path));
        startImportTask(() -> GameImportManager.importFiles(this, files));
    }

    private void importDirectory(String path) {
        File directory = new File(path);
        startImportTask(() -> GameImportManager.importDirectory(this, directory));
    }

    private interface ImportTask {
        GameImportManager.Result run();
    }

    private void startImportTask(ImportTask task) {
        startImportTask(task, null);
    }

    private interface ImportCompletion {
        void onComplete(GameImportManager.Result result);
    }

    private void startImportTask(ImportTask task, ImportCompletion completion) {
        setBusy(true);
        worker.execute(() -> {
            GameImportManager.Result imported;
            try {
                imported = task.run();
            } catch (Throwable error) {
                imported = new GameImportManager.Result();
                imported.errors.add(error.getMessage() == null
                        ? error.getClass().getSimpleName() : error.getMessage());
            }
            GameImportManager.Result finalResult = imported;
            runOnUiThread(() -> {
                setBusy(false);
                if (isFinishing() || isDestroyed()) return;
                changeScreen(TAB_HOME);
                addImportedGamesImmediately(finalResult.games);
                refreshLibrary();
                if (completion != null) {
                    completion.onComplete(finalResult);
                } else if (finalResult.errors.isEmpty()) {
                    Toast.makeText(this, finalResult.summary(this), Toast.LENGTH_LONG).show();
                } else {
                    showStyledMessagePopup("Hoàn tất thêm game", finalResult.summary(this),
                            "Đóng", null, null);
                }
                processPendingExternalGameOpen();
            });
        });
    }

    private void addImportedGamesImmediately(List<GameLibrary.Game> importedGames) {
        if (importedGames == null || importedGames.isEmpty()) return;
        HashSet<String> existingPaths = new HashSet<>();
        for (GameLibrary.Game game : games) existingPaths.add(gamePath(game));

        boolean changed = false;
        for (GameLibrary.Game game : importedGames) {
            String path = gamePath(game);
            pendingImportedGames.put(path, game);
            if (existingPaths.add(path)) {
                games.add(game);
                changed = true;
            }
        }
        if (changed) {
            renderGames(contentScroll == null ? 0 : contentScroll.getScrollY());
        }
    }

    private void openImportedGames(GameImportManager.Result result) {
        ArrayList<GameLibrary.Game> candidates = new ArrayList<>();
        ArrayList<String> seenPaths = new ArrayList<>();
        for (GameLibrary.Game game : result.games) {
            String path = game.jar.getAbsolutePath();
            if (!seenPaths.contains(path)) {
                seenPaths.add(path);
                candidates.add(game);
            }
        }
        if (candidates.isEmpty()) {
            showStyledMessagePopup("Không thể mở game", result.summary(this),
                    "Đóng", null, null);
            return;
        }
        Runnable openSelection = () -> {
            if (candidates.size() == 1) {
                openGame(candidates.get(0));
                return;
            }
            showImportedGameSelectionPopup(candidates);
        };
        if (result.errors.isEmpty()) {
            openSelection.run();
        } else {
            showStyledMessagePopup("Hoàn tất thêm game", result.summary(this),
                    "Tiếp tục", "Đóng", openSelection);
        }
    }

    private GradientDrawable rounded(int fill, int radiusDp, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(this, radiusDp));
        if (stroke != 0) drawable.setStroke(dp(this, 1), stroke);
        return drawable;
    }

    private static final class NavigationState {
        final IconView icon;
        final TextView label;
        final View iconFocus;
        NavigationState(IconView icon, TextView label, View iconFocus) {
            this.icon = icon;
            this.label = label;
            this.iconFocus = iconFocus;
        }
    }

    private final class GlowView extends View {
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int cornerRadiusDp;
        private final int horizontalInsetDp;
        private final int topInsetDp;
        private final int bottomInsetDp;
        private final int blurRadiusDp;

        GlowView(Context context, int cornerRadiusDp, int horizontalInsetDp,
                int topInsetDp, int bottomInsetDp, int blurRadiusDp) {
            super(context);
            this.cornerRadiusDp = cornerRadiusDp;
            this.horizontalInsetDp = horizontalInsetDp;
            this.topInsetDp = topInsetDp;
            this.bottomInsetDp = bottomInsetDp;
            this.blurRadiusDp = blurRadiusDp;
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float horizontalInset = dp(MainActivity.this, horizontalInsetDp);
            float left = horizontalInset;
            float top = dp(MainActivity.this, topInsetDp);
            float right = Math.max(left, getWidth() - horizontalInset);
            float bottom = Math.max(top, getHeight()
                    - dp(MainActivity.this, bottomInsetDp));
            float radius = Math.min(dp(MainActivity.this, cornerRadiusDp),
                    Math.min((right - left) / 2f, (bottom - top) / 2f));
            glowPaint.setColor(0x0C070E18);
            glowPaint.setShadowLayer(dp(MainActivity.this, blurRadiusDp), 0f,
                    dp(MainActivity.this, 3), 0xB8050A12);
            canvas.drawRoundRect(left, top, right, bottom, radius, radius, glowPaint);
            glowPaint.clearShadowLayer();
        }
    }

    static final class IconView extends View {
        static final int HOME = 1;
        static final int FOLDER = 2;
        static final int ADD = 3;
        static final int SEARCH = 4;
        static final int MORE = 5;
        static final int FILTER = 6;
        static final int CLEAR = 7;
        static final int EDIT = 8;
        static final int CHEVRON = 9;
        static final int MULTITASK = 10;
        static final int GRID = 11;
        static final int LIST = 12;
        static final int SELECT_ALL = 13;
        static final int VISIBILITY_OFF = 14;
        static final int YOUTUBE_SEARCHED_FOR = 15;
        static final int LIST_ALT = 16;

        private final int type;
        private final android.graphics.drawable.Drawable icon;
        private final Rect iconBounds = new Rect();
        private boolean active;
        private int activeColor = COLOR_ACCENT;

        IconView(Context context, int type) {
            super(context);
            this.type = type;
            int resource = drawableForType(type);
            android.graphics.drawable.Drawable drawable = context.getDrawable(resource);
            if (drawable == null)
                throw new IllegalStateException("Missing Google Material icon: " + type);
            icon = drawable.mutate();
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        private static int drawableForType(int type) {
            switch (type) {
                case HOME: return R.drawable.google_icon_home;
                case FOLDER: return R.drawable.google_icon_folder_open;
                case ADD: return R.drawable.google_icon_add;
                case SEARCH: return R.drawable.google_icon_search;
                case MORE: return R.drawable.google_icon_more_horiz;
                case FILTER: return R.drawable.google_icon_filter_list;
                case CLEAR: return R.drawable.google_icon_close;
                case EDIT: return R.drawable.google_icon_edit;
                case CHEVRON: return R.drawable.google_icon_expand_more;
                case MULTITASK: return R.drawable.edge_multitask;
                case GRID: return R.drawable.google_icon_grid_view;
                case LIST: return R.drawable.google_icon_view_list;
                case SELECT_ALL: return R.drawable.google_icon_select_all;
                case VISIBILITY_OFF: return R.drawable.google_icon_visibility_off;
                case YOUTUBE_SEARCHED_FOR: return R.drawable.google_icon_youtube_searched_for;
                case LIST_ALT: return R.drawable.google_icon_list_alt;
                default: throw new IllegalArgumentException("Unknown icon type: " + type);
            }
        }

        void setActive(boolean selected) {
            active = selected;
            invalidate();
        }

        void setActiveColor(int color) {
            activeColor = color;
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int size = Math.min(getWidth(), getHeight());
            if (size <= 0) return;
            int left = (getWidth() - size) / 2;
            int top = (getHeight() - size) / 2;
            iconBounds.set(left, top, left + size, top + size);
            icon.setTint(active ? activeColor
                    : type == CLEAR ? Color.rgb(190, 201, 215) : COLOR_TEXT);
            icon.setBounds(iconBounds);
            icon.draw(canvas);
        }
    }

    @Override protected void onDestroy() {
        if (activeInstance == this) activeInstance = null;
        if (navigationGlassController != null)
            navigationGlassController.setBlurAutoUpdate(false);
        for (MoreGlassCard card : moreGlassCards)
            card.controller.setBlurAutoUpdate(false);
        for (BlurViewFacade controller : collectionGlassControllers)
            controller.setBlurAutoUpdate(false);
        collectionGlassControllers.clear();
        clearActivePopupInnerGlass();
        if (activeStyledPopup != null) activeStyledPopup.dismiss();
        if (activePopupDim != null && activePopupDim.getParent() instanceof ViewGroup) {
            ((ViewGroup) activePopupDim.getParent()).removeView(activePopupDim);
            activePopupDim = null;
        }
        wallpaperWorker.shutdownNow();
        libraryWorker.shutdown();
        worker.shutdown();
        super.onDestroy();
    }
}
