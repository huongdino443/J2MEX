package org.recompile.freej2me.lite;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;
import eightbitlab.com.blurview.BlurTarget;
import eightbitlab.com.blurview.BlurView;
import eightbitlab.com.blurview.BlurViewFacade;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Android-style task switcher for the current five-session runtime pool. */
public final class SessionOverviewActivity extends LocalizedActivity {
    static final String EXTRA_OPEN_HOME = "org.recompile.freej2me.lite.OPEN_HOME_FROM_OVERVIEW";

    private static final int COLOR_BACKGROUND = Color.rgb(14, 24, 38);
    private static final int COLOR_SURFACE = Color.rgb(25, 36, 52);
    private static final int COLOR_TASK_PREVIEW_FALLBACK = Color.rgb(23, 34, 53);
    private static final int COLOR_TEXT = Color.rgb(232, 239, 247);
    private static final int COLOR_MUTED = 0x80FFFFFF;
    private static final int COLOR_ACCENT = Color.rgb(185, 195, 255);
    private static final int COLOR_BORDER = 0xFF56647A;
    private static final int TASK_CARD_CORNER_RADIUS_DP = 20;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService assetLoader = Executors.newSingleThreadExecutor();
    private final ArrayList<RuntimeSessionStore.Session> sessions = new ArrayList<>();
    private final Map<String, Bitmap> previews = new HashMap<>();
    private final Map<String, Bitmap> rotatedPreviews = new HashMap<>();
    private final Map<String, Bitmap> gameIcons = new HashMap<>();
    private final Map<String, SessionCard> cards = new HashMap<>();
    private final Set<String> loadingAssets = new HashSet<>();
    private final ArrayList<BlurViewFacade> glassControllers = new ArrayList<>();
    private BlurTarget windowRoot;
    private BlurTarget taskContentTarget;
    private FrameLayout root;
    private BlurTarget backdropTarget;
    private LauncherWallpaperView wallpaperView;
    private ExecutorService wallpaperWorker;
    private CarouselStage carousel;
    private LinearLayout portraitHeader;
    private GameIconView portraitHeaderIcon;
    private TextView portraitHeaderTitle;
    private LinearLayout bottomActions;
    private TextView homeButton;
    private ImageView exitButton;
    private TextView heapValue;
    private PopupWindow activeTaskPopup;
    private BlurViewFacade activeTaskPopupGlassController;
    private View activeTaskPopupDim;
    private int taskPopupStatusBarColor;
    private int taskPopupNavigationBarColor;
    private boolean taskPopupSystemBarsDimmed;
    private String selectedSessionId;
    private boolean homeLaunchPending;
    private boolean emptyReturnScheduled;
    private boolean heapUpdateReceiverRegistered;
    private boolean sessionRegistryReceiverRegistered;
    private boolean frostedGlassActive;
    private boolean overviewResumed;
    private String heapSampleSessionId;
    private long heapSampleAt;
    private final Runnable heapQueryAction = new Runnable() {
        @Override public void run() {
            if (isFinishing() || isDestroyed()) return;
            requestSelectedHeap();
            mainHandler.postDelayed(this, 1_000L);
        }
    };
    private final BroadcastReceiver heapUpdateReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent == null
                    || !RuntimeSessionStore.ACTION_HOTSPOT_MEMORY_UPDATE.equals(
                            intent.getAction())) return;
            String sessionId = intent.getStringExtra(RuntimeSessionStore.EXTRA_SESSION_ID);
            if (sessionId == null || !sessionId.equals(selectedSessionId)) return;
            long usedBytes = intent.getLongExtra(
                    RuntimeSessionStore.EXTRA_HOTSPOT_MEMORY_USED, -1L);
            long maxBytes = intent.getLongExtra(
                    RuntimeSessionStore.EXTRA_HOTSPOT_MEMORY_MAX, -1L);
            if (usedBytes < 0 || maxBytes <= 0) return;
            heapSampleSessionId = sessionId;
            heapSampleAt = android.os.SystemClock.elapsedRealtime();
            heapValue.setText(formatHeap(usedBytes, maxBytes));
        }
    };
    private final BroadcastReceiver sessionRegistryReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent != null
                    && RuntimeSessionStore.ACTION_SESSION_REGISTRY_CHANGED
                            .equals(intent.getAction())) {
                refreshSessions();
            }
        }
    };
    private final Runnable emptyReturnAction = () -> {
        emptyReturnScheduled = false;
        if (isFinishing() || isDestroyed()) return;
        refreshSessions();
        if (sessions.isEmpty()) returnToHome();
    };
    static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        frostedGlassActive = AppPreferences.frostedGlassEnabled(this);
        String selectedWallpaper = frostedGlassActive
                ? AppPreferences.launcherWallpaperUri(this) : null;
        boolean customWallpaper = selectedWallpaper != null && !selectedWallpaper.isEmpty();
        if (state != null) selectedSessionId = state.getString("overview.selectedSession");
        if (selectedSessionId == null && getIntent() != null)
            selectedSessionId = getIntent().getStringExtra(RuntimeSessionStore.EXTRA_SESSION_ID);

        Window window = getWindow();
        window.setStatusBarColor(customWallpaper ? Color.TRANSPARENT : COLOR_BACKGROUND);
        window.setNavigationBarColor(customWallpaper
                ? Color.TRANSPARENT : COLOR_BACKGROUND);
        window.setBackgroundDrawable(new ColorDrawable(COLOR_BACKGROUND));
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
        CutoutSafeArea.configureWindow(window);
        View decor = window.getDecorView();
        decor.setSystemUiVisibility(decor.getSystemUiVisibility()
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            window.setStatusBarContrastEnforced(false);
            window.setNavigationBarContrastEnforced(false);
        }

        windowRoot = new BlurTarget(this);
        windowRoot.setBackgroundColor(COLOR_BACKGROUND);
        windowRoot.setClipChildren(false);
        taskContentTarget = new BlurTarget(this);
        taskContentTarget.setBackgroundColor(Color.TRANSPARENT);
        taskContentTarget.setClipChildren(false);
        windowRoot.addView(taskContentTarget, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (frostedGlassActive) {
            backdropTarget = new BlurTarget(this);
            backdropTarget.setBackgroundColor(Color.TRANSPARENT);
            View background = new View(this);
            background.setBackgroundColor(COLOR_BACKGROUND);
            backdropTarget.addView(background, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            if (customWallpaper) {
                wallpaperView = new LauncherWallpaperView(this);
                backdropTarget.addView(wallpaperView, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
                View dimmer = new View(this);
                dimmer.setBackgroundColor(0x1A000000);
                dimmer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                backdropTarget.addView(dimmer, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
            }
            taskContentTarget.addView(backdropTarget, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        root = new FrameLayout(this);
        root.setBackgroundColor(frostedGlassActive ? Color.TRANSPARENT : COLOR_BACKGROUND);
        root.setClipChildren(false);
        CutoutSafeArea.install(root, true);
        taskContentTarget.addView(root, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        carousel = new CarouselStage(this);
        carousel.setClipChildren(false);
        carousel.setClipToPadding(false);
        FrameLayout.LayoutParams carouselParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        root.addView(carousel, carouselParams);

        portraitHeader = new LinearLayout(this);
        portraitHeader.setGravity(Gravity.CENTER_VERTICAL);
        portraitHeader.setPadding(dp(this, 4), 0, 0, 0);
        portraitHeader.setVisibility(View.GONE);
        portraitHeader.setElevation(dp(this, 18));
        portraitHeaderIcon = new GameIconView(this);
        portraitHeaderIcon.setGlassAppearance(frostedGlassActive);
        portraitHeaderIcon.setGlassOutlineVisible(false);
        portraitHeader.addView(portraitHeaderIcon, new LinearLayout.LayoutParams(
                dp(this, 30), dp(this, 30)));
        portraitHeaderTitle = new TextView(this);
        portraitHeaderTitle.setTextColor(COLOR_TEXT);
        portraitHeaderTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        portraitHeaderTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        portraitHeaderTitle.setSingleLine(true);
        installSlideTitleTruncation(portraitHeaderTitle);
        LinearLayout.LayoutParams portraitTitleParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        portraitTitleParams.setMargins(dp(this, 10), 0, dp(this, 6), 0);
        portraitHeader.addView(portraitHeaderTitle, portraitTitleParams);
        carousel.addView(portraitHeader);

        bottomActions = new LinearLayout(this);
        bottomActions.setOrientation(LinearLayout.HORIZONTAL);
        bottomActions.setGravity(Gravity.CENTER);
        homeButton = new TextView(this);
        homeButton.setText(AppLocalization.text(this, "Trang chủ"));
        homeButton.setTextColor(COLOR_BACKGROUND);
        homeButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        homeButton.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        homeButton.setGravity(Gravity.CENTER);
        homeButton.setPadding(dp(this, 24), 0, dp(this, 24), 0);
        homeButton.setBackground(pill(COLOR_ACCENT, dp(this, 40), 0));
        homeButton.setElevation(0f);
        homeButton.setClickable(true);
        homeButton.setFocusable(true);
        homeButton.setOnClickListener(view -> returnToHome());
        bottomActions.addView(homeButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(this, 42)));

        exitButton = new ImageView(this);
        exitButton.setImageResource(R.drawable.edge_exit);
        exitButton.setImageTintList(android.content.res.ColorStateList.valueOf(COLOR_BACKGROUND));
        exitButton.setScaleType(ImageView.ScaleType.FIT_CENTER);
        exitButton.setPadding(dp(this, 11), dp(this, 11), dp(this, 11), dp(this, 11));
        exitButton.setBackground(pill(COLOR_ACCENT, dp(this, 21), 0));
        exitButton.setContentDescription(AppLocalization.text(this, "Dừng game"));
        exitButton.setElevation(0f);
        exitButton.setClickable(true);
        exitButton.setFocusable(true);
        exitButton.setOnClickListener(view -> {
            RuntimeSessionStore.Session selected = findSession(selectedSessionId);
            if (selected != null) confirmClose(selected);
        });
        LinearLayout.LayoutParams exitParams = new LinearLayout.LayoutParams(
                dp(this, 42), dp(this, 42));
        exitParams.leftMargin = dp(this, 8);
        bottomActions.addView(exitButton, exitParams);

        heapValue = new TextView(this);
        heapValue.setText("--/-- MiB");
        heapValue.setTextColor(COLOR_MUTED);
        heapValue.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        heapValue.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        heapValue.setSingleLine(true);
        heapValue.setGravity(Gravity.CENTER);
        heapValue.setElevation(dp(this, 16));
        heapValue.setVisibility(View.GONE);

        setContentView(windowRoot);
        root.requestApplyInsets();
        if (customWallpaper && wallpaperView != null) {
            wallpaperWorker = Executors.newSingleThreadExecutor();
            wallpaperView.load(Uri.parse(selectedWallpaper), wallpaperWorker,
                    new LauncherWallpaperView.LoadCallback() {
                        @Override public void onLoaded() { }

                        @Override public void onFailed(Exception error) {
                            android.util.Log.e("SessionOverviewActivity",
                                    "Could not load selected launcher wallpaper.", error);
                        }
                    });
        }

        refreshSessions();
        // A PixelCopy callback may finish just after the overview starts.
        mainHandler.postDelayed(this::refreshSessions, 700);
        mainHandler.postDelayed(this::refreshSessions, 1_500);
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("overview.selectedSession", selectedSessionId);
        super.onSaveInstanceState(state);
    }

    @Override protected void onResume() {
        super.onResume();
        overviewResumed = true;
        RuntimeSessionStore.Session audioOwner = RuntimeSessionStore.foreground(this);
        RuntimeSessionStore.publishAudioOwner(this,
                audioOwner == null ? null : audioOwner.id);
        refreshSessions();
        for (BlurViewFacade controller : glassControllers)
            controller.setBlurAutoUpdate(true);
        if (activeTaskPopupGlassController != null)
            activeTaskPopupGlassController.setBlurAutoUpdate(true);
        mainHandler.removeCallbacks(heapQueryAction);
        mainHandler.post(heapQueryAction);
    }

    @Override protected void onPause() {
        overviewResumed = false;
        for (BlurViewFacade controller : glassControllers)
            controller.setBlurAutoUpdate(false);
        if (activeTaskPopupGlassController != null)
            activeTaskPopupGlassController.setBlurAutoUpdate(false);
        mainHandler.removeCallbacks(heapQueryAction);
        super.onPause();
    }

    @Override protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(
                RuntimeSessionStore.ACTION_HOTSPOT_MEMORY_UPDATE);
        IntentFilter sessionsFilter = new IntentFilter(
                RuntimeSessionStore.ACTION_SESSION_REGISTRY_CHANGED);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(heapUpdateReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            registerReceiver(sessionRegistryReceiver, sessionsFilter,
                    Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(heapUpdateReceiver, filter);
            registerReceiver(sessionRegistryReceiver, sessionsFilter);
        }
        heapUpdateReceiverRegistered = true;
        sessionRegistryReceiverRegistered = true;
    }

    @Override protected void onStop() {
        if (heapUpdateReceiverRegistered) {
            try {
                unregisterReceiver(heapUpdateReceiver);
            } catch (RuntimeException error) {
                android.util.Log.w("J2MEX", "Could not unregister heap-update listener", error);
            }
            heapUpdateReceiverRegistered = false;
        }
        if (sessionRegistryReceiverRegistered) {
            try {
                unregisterReceiver(sessionRegistryReceiver);
            } catch (RuntimeException error) {
                android.util.Log.w("J2MEX", "Could not unregister session listener", error);
            }
            sessionRegistryReceiverRegistered = false;
        }
        super.onStop();
    }

    @Override protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        for (BlurViewFacade controller : glassControllers)
            controller.setBlurAutoUpdate(false);
        glassControllers.clear();
        if (activeTaskPopupGlassController != null) {
            activeTaskPopupGlassController.setBlurAutoUpdate(false);
            activeTaskPopupGlassController = null;
        }
        if (wallpaperView != null) wallpaperView.clear();
        if (wallpaperWorker != null) wallpaperWorker.shutdownNow();
        if (heapUpdateReceiverRegistered) {
            try {
                unregisterReceiver(heapUpdateReceiver);
            } catch (RuntimeException ignored) { }
            heapUpdateReceiverRegistered = false;
        }
        if (sessionRegistryReceiverRegistered) {
            try {
                unregisterReceiver(sessionRegistryReceiver);
            } catch (RuntimeException ignored) { }
            sessionRegistryReceiverRegistered = false;
        }
        if (activeTaskPopup != null) activeTaskPopup.dismiss();
        restoreSystemBarsAfterTaskPopup();
        assetLoader.shutdownNow();
        for (Bitmap bitmap : previews.values()) {
            if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle();
        }
        for (Bitmap bitmap : rotatedPreviews.values()) {
            if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle();
        }
        for (Bitmap bitmap : gameIcons.values()) {
            if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle();
        }
        previews.clear();
        rotatedPreviews.clear();
        gameIcons.clear();
        super.onDestroy();
    }

    @Override public void onBackPressed() {
        super.onBackPressed();
    }

    private void refreshSessions() {
        if (isFinishing() || isDestroyed()) return;
        if (!sessions.isEmpty()) {
            mainHandler.removeCallbacks(emptyReturnAction);
            emptyReturnScheduled = false;
        }
        pruneStaleSessions();
        ArrayList<RuntimeSessionStore.Session> current =
                new ArrayList<>(RuntimeSessionStore.list(this));
        sessions.clear();
        sessions.addAll(current);
        Set<String> activeIds = new HashSet<>();
        for (RuntimeSessionStore.Session session : sessions) activeIds.add(session.id);
        discardClosedSessionAssets(activeIds);
        if (findSession(selectedSessionId) == null) {
            RuntimeSessionStore.Session foreground = RuntimeSessionStore.foreground(this);
            selectedSessionId = foreground == null
                    ? (sessions.isEmpty() ? null : sessions.get(0).id) : foreground.id;
        }
        if (heapSampleSessionId != null && !heapSampleSessionId.equals(selectedSessionId)) {
            heapSampleSessionId = null;
            heapSampleAt = 0L;
            heapValue.setText("--/-- MiB");
        }
        renderCards();
    }

    private void discardClosedSessionAssets(Set<String> activeIds) {
        for (String id : new HashSet<>(previews.keySet())) {
            if (activeIds.contains(id)) continue;
            recycle(previews.remove(id));
            recycle(rotatedPreviews.remove(id));
        }
        for (String id : new HashSet<>(rotatedPreviews.keySet())) {
            if (!activeIds.contains(id)) recycle(rotatedPreviews.remove(id));
        }
        for (String id : new HashSet<>(gameIcons.keySet())) {
            if (activeIds.contains(id)) continue;
            recycle(gameIcons.remove(id));
        }
        loadingAssets.retainAll(activeIds);
    }

    private void pruneStaleSessions() {
        for (RuntimeSessionStore.Session session : RuntimeSessionStore.list(this)) {
            if (session.processId <= 0
                    && System.currentTimeMillis() - session.startedAt < 120_000L) continue;
            if (!isProcessAlive(session) || !new File(session.jarPath).isFile()) {
                RuntimeSessionStore.remove(this, session.id);
                BackgroundGameService.stop(this, session.slot);
            }
        }
    }

    private boolean isProcessAlive(RuntimeSessionStore.Session session) {
        if (session == null || session.processId <= 0) return false;
        ActivityManager manager = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        if (manager == null) return false;
        List<ActivityManager.RunningAppProcessInfo> processes =
                manager.getRunningAppProcesses();
        if (processes == null) return false;
        String expected = RuntimeSessionStore.processName(this, session.slot);
        for (ActivityManager.RunningAppProcessInfo process : processes) {
            if (process.pid == session.processId && expected.equals(process.processName))
                return true;
        }
        return false;
    }

    private void renderCards() {
        if (carousel == null) return;
        for (BlurViewFacade controller : glassControllers)
            controller.setBlurAutoUpdate(false);
        glassControllers.clear();
        for (SessionCard card : cards.values()) card.disposeFallbackGlassView();
        carousel.removeAllViews();
        cards.clear();
        if (sessions.isEmpty()) {
            bottomActions.setVisibility(View.GONE);
            if (!emptyReturnScheduled) {
                emptyReturnScheduled = true;
                mainHandler.postDelayed(emptyReturnAction, 1_000L);
            }
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(this, 26), dp(this, 20), dp(this, 26), dp(this, 100));
            TextView emptyMessage = new TextView(this);
            emptyMessage.setText(AppLocalization.text(this, "Không có tác vụ đang chạy"));
            emptyMessage.setTextColor(COLOR_TEXT);
            emptyMessage.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
            emptyMessage.setGravity(Gravity.CENTER);
            empty.addView(emptyMessage);
            carousel.addView(empty, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            carousel.addView(portraitHeader);
            heapValue.setVisibility(View.GONE);
            updateSelectedChrome();
            return;
        }
        mainHandler.removeCallbacks(emptyReturnAction);
        emptyReturnScheduled = false;
        for (RuntimeSessionStore.Session session : sessions) {
            SessionCard card = new SessionCard(this, session);
            cards.put(session.id, card);
            Bitmap preview = previews.get(session.id);
            Bitmap icon = gameIcons.get(session.id);
            card.setPreview(preview);
            card.setGameIcon(icon);
            card.setHighlighted(session.foreground);
            card.setOnClickListener(view -> openSession(session));
            carousel.addView(card);
            loadAssets(session);
        }
        carousel.addView(portraitHeader);
        FrameLayout.LayoutParams actionsParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(this, 42),
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        actionsParams.bottomMargin = dp(this, 24);
        if (bottomActions.getParent() == null) root.addView(bottomActions, actionsParams);
        else bottomActions.setLayoutParams(actionsParams);
        bottomActions.bringToFront();
        bottomActions.setVisibility(View.VISIBLE);
        carousel.addView(heapValue, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        heapValue.setVisibility(View.VISIBLE);
        updateSelectedChrome();
        carousel.requestLayout();
    }

    private void requestSelectedHeap() {
        RuntimeSessionStore.Session selected = findSession(selectedSessionId);
        if (selected == null || heapValue == null || heapValue.getVisibility() != View.VISIBLE)
            return;
        if (heapSampleSessionId != null && !heapSampleSessionId.equals(selected.id)) {
            heapSampleSessionId = null;
            heapSampleAt = 0L;
        }
        if (heapSampleSessionId == null
                || android.os.SystemClock.elapsedRealtime() - heapSampleAt > 2_500L) {
            heapSampleSessionId = null;
            heapValue.setText("--/-- MiB");
        }
        Intent query = new Intent(RuntimeSessionStore.ACTION_HOTSPOT_MEMORY_QUERY)
                .setPackage(getPackageName())
                .putExtra(RuntimeSessionStore.EXTRA_SESSION_ID, selected.id);
        sendBroadcast(query);
    }

    private static String formatHeap(long usedBytes, long maxBytes) {
        long mebibyte = 1024L * 1024L;
        long used = Math.round(usedBytes / (double) mebibyte);
        long maximum = Math.round(maxBytes / (double) mebibyte);
        return String.format(Locale.US, "%d/%d MiB", Math.min(used, maximum), maximum);
    }

    private void updateSelectedChrome() {
        boolean portrait = isPortraitOverview();
        RuntimeSessionStore.Session selected = findSession(selectedSessionId);
        if (portraitHeader != null) {
            portraitHeader.setVisibility(portrait && selected != null ? View.VISIBLE : View.GONE);
            if (selected != null) {
                setSlideTitle(portraitHeaderTitle, selected.title);
                portraitHeaderIcon.setSessionArtwork(
                        gameIcons.get(selected.id), selected.title);
            }
        }
        for (RuntimeSessionStore.Session session : sessions) {
            SessionCard card = cards.get(session.id);
            if (card != null)
                card.setSelected(session.id.equals(selectedSessionId), portrait);
        }
    }

    private void installSlideTitleTruncation(TextView title) {
        title.setEllipsize(null);
        title.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> fitSlideTitle(title));
    }

    private void setSlideTitle(TextView title, String fullTitle) {
        title.setTag(fullTitle == null ? "" : fullTitle);
        title.setText(fullTitle == null ? "" : fullTitle);
        title.post(() -> fitSlideTitle(title));
    }

    private void fitSlideTitle(TextView title) {
        Object taggedTitle = title.getTag();
        if (!(taggedTitle instanceof String)) return;
        int availableWidth = title.getWidth()
                - title.getTotalPaddingLeft() - title.getTotalPaddingRight();
        if (availableWidth <= 0) return;
        String fullTitle = (String) taggedTitle;
        String fittedTitle = truncateSlideTitle(fullTitle, title.getPaint(), availableWidth);
        if (!TextUtils.equals(fittedTitle, title.getText())) title.setText(fittedTitle);
    }

    private String truncateSlideTitle(String title, Paint paint, int width) {
        if (title == null || title.isEmpty() || width <= 0
                || paint.measureText(title) <= width) return title == null ? "" : title;
        String suffix = "...";
        if (paint.measureText(suffix) > width) return "";
        int codePointCount = title.codePointCount(0, title.length());
        int low = 0;
        int high = codePointCount;
        while (low < high) {
            int middle = (low + high + 1) / 2;
            String prefix = title.substring(0, title.offsetByCodePoints(0, middle));
            if (paint.measureText(prefix + suffix) <= width) low = middle;
            else high = middle - 1;
        }
        return title.substring(0, title.offsetByCodePoints(0, low)) + suffix;
    }

    private boolean isPortraitOverview() {
        int orientation = getResources().getConfiguration().orientation;
        if (orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT) return true;
        if (orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) return false;
        return getResources().getDisplayMetrics().heightPixels
                >= getResources().getDisplayMetrics().widthPixels;
    }

    private void loadAssets(RuntimeSessionStore.Session session) {
        if (previews.containsKey(session.id) && gameIcons.containsKey(session.id)
                || !loadingAssets.add(session.id)) return;
        assetLoader.execute(() -> {
            Bitmap preview = RuntimeSessionPreviewStore.load(this, session.id);
            Bitmap icon = null;
            File jar = new File(session.jarPath);
            if (jar.isFile()) {
                try {
                    icon = GameLibrary.readGame(jar, session.title).icon;
                } catch (IOException | RuntimeException error) {
                    android.util.Log.w("J2MEX", "Could not load session card icon", error);
                }
            }
            final Bitmap loadedPreview = preview;
            final Bitmap loadedIcon = icon;
            mainHandler.post(() -> {
                loadingAssets.remove(session.id);
                if (isFinishing() || isDestroyed()
                        || findSession(session.id) == null) {
                    recycle(loadedPreview);
                    recycle(loadedIcon);
                    return;
                }
                if (loadedPreview != null) previews.put(session.id, loadedPreview);
                if (loadedIcon != null) gameIcons.put(session.id, loadedIcon);
                SessionCard card = cards.get(session.id);
                if (card != null) {
                    card.setPreview(loadedPreview);
                    card.setGameIcon(loadedIcon);
                }
                if (session.id.equals(selectedSessionId)) updateSelectedChrome();
            });
        });
    }

    private void openSession(RuntimeSessionStore.Session session) {
        if (session == null) return;
        if (session.processId <= 0 && System.currentTimeMillis() - session.startedAt < 120_000L) {
            Toast.makeText(this, AppLocalization.text(this, "Game đang khởi động."),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        File jar = new File(session.jarPath);
        if (!jar.isFile() || !isProcessAlive(session)) {
            RuntimeSessionStore.remove(this, session.id);
            BackgroundGameService.stop(this, session.slot);
            refreshSessions();
            Toast.makeText(this, AppLocalization.text(this,
                    "Game này không còn chạy. Hãy mở lại từ thư viện."),
                    Toast.LENGTH_LONG).show();
            return;
        }
        MainActivity.setLauncherHomePinned(this, false);
        try {
            RuntimeSessionStore.setForeground(this, session.id);
        } catch (IOException error) {
            showError(error);
            return;
        }
        selectedSessionId = session.id;
        Intent intent = new Intent(this, runtimeActivityFor(session));
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra("jar", jar.getAbsolutePath());
        intent.putExtra("title", session.title);
        intent.putExtra(RuntimeSessionStore.EXTRA_SESSION_ID, session.id);
        intent.putExtra(RuntimeSessionStore.EXTRA_SESSION_SLOT, session.slot);
        AppPreferences.addRuntimeSnapshotExtras(this, intent);
        startActivity(intent);
        finish();
    }

    private Class<? extends RuntimeActivity> runtimeActivityFor(
            RuntimeSessionStore.Session session) {
        Class<? extends RuntimeActivity> recorded =
                RuntimeSessionStore.activityClassForSession(session);
        if (recorded != null) return recorded;
        if (session.slot >= 2) {
            switch (session.slot) {
                case 2: return RuntimeThirdActivity.class;
                case 3: return RuntimeFourthActivity.class;
                case 4: return RuntimeFifthActivity.class;
                default: throw new IllegalArgumentException("Unsupported runtime slot");
            }
        }
        int orientation = GameSettings.load(this, new File(session.jarPath)).orientationMode;
        if (session.slot == 0) {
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

    private void confirmClose(RuntimeSessionStore.Session session) {
        boolean vietnamese = "Tiếng Việt".equals(AppPreferences.automaticLanguage(this));
        showTaskPopup(
                AppLocalization.text(this, vietnamese ? "Dừng game này?" : "Stop this game?"),
                AppLocalization.text(this, vietnamese
                        ? "Phiên game sẽ bị đóng và kết nối hiện tại sẽ kết thúc."
                        : "This game session will close and its current connections will end."),
                vietnamese ? "Xác nhận" : "Confirm",
                vietnamese ? "Hủy" : "Cancel",
                () -> closeSession(session));
    }

    private void closeSession(RuntimeSessionStore.Session session) {
        if (session == null) return;
        if (!isProcessAlive(session)) {
            RuntimeSessionStore.remove(this, session.id);
            BackgroundGameService.stop(this, session.slot);
            refreshSessions();
            return;
        }
        Intent intent = new Intent(this, runtimeActivityFor(session));
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra("jar", session.jarPath);
        intent.putExtra("title", session.title);
        intent.putExtra(RuntimeSessionStore.EXTRA_SESSION_ID, session.id);
        intent.putExtra(RuntimeSessionStore.EXTRA_SESSION_SLOT, session.slot);
        intent.putExtra(RuntimeSessionStore.EXTRA_CLOSE_SESSION, true);
        startActivity(intent);
    }

    private void returnToHome() {
        if (homeLaunchPending) return;
        homeLaunchPending = true;
        MainActivity.setLauncherHomePinned(this, true);
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(EXTRA_OPEN_HOME, true);
        if (BuildConfig.DIAGNOSTIC_BUILD) {
            J2MEXApplication.record("[task-route] SessionOverview.returnToHome"
                    + " taskId=" + getTaskId()
                    + " taskRoot=" + isTaskRoot()
                    + " selectedSession=" + selectedSessionId
                    + " mainFlags=0x" + Integer.toHexString(intent.getFlags()));
        }
        startActivity(intent);
        finish();
    }

    private RuntimeSessionStore.Session findSession(String sessionId) {
        if (sessionId == null) return null;
        for (RuntimeSessionStore.Session session : sessions) {
            if (sessionId.equals(session.id)) return session;
        }
        return null;
    }

    private void showError(Throwable error) {
        String message = error == null ? null : error.getMessage();
        if (message == null || message.trim().isEmpty())
            message = error == null ? "Không thể thực hiện." : error.toString();
        showTaskPopup(AppLocalization.text(this, "Không thể thực hiện"),
                AppLocalization.text(this, message), "Đóng", null, null);
    }

    private void showTaskPopup(String title, String message, String primaryLabel,
            String cancelLabel, Runnable primaryAction) {
        if (activeTaskPopup != null) activeTaskPopup.dismiss();
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(this, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(this, AppPopupDimensions.PANEL_TOP_PADDING_DP),
                dp(this, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(this, AppPopupDimensions.PANEL_BOTTOM_PADDING_DP));
        panel.setBackground(frostedGlassActive
                ? pill(Color.TRANSPARENT,
                        dp(this, AppPopupDimensions.PANEL_CORNER_RADIUS_DP), 0)
                : pill(COLOR_SURFACE,
                        dp(this, AppPopupDimensions.PANEL_CORNER_RADIUS_DP), 0));
        panel.setElevation(0);

        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextColor(COLOR_TEXT);
        heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        panel.addView(heading, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView body = new TextView(this);
        body.setText(message);
        body.setTextColor(COLOR_TEXT);
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        body.setLineSpacing(dp(this, 2), 1f);
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bodyParams.topMargin = dp(this, AppPopupDimensions.SECTION_GAP_DP);
        panel.addView(body, bodyParams);

        AppPopupScrollbars.hide(panel);
        View popupContent = panel;
        if (frostedGlassActive && windowRoot != null) {
            int radius = AppPopupDimensions.PANEL_CORNER_RADIUS_DP;
            FrameLayout surface = new FrameLayout(this);
            surface.setBackground(pill(Color.TRANSPARENT, dp(this, radius), 0));
            surface.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            surface.setClipToOutline(true);
            BlurView glass = createGlassView(
                    this, radius, GlassEffectLevels.POPUP, windowRoot, true);
            if (glass != null) {
                surface.addView(glass, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
                surface.addView(panel, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
                popupContent = surface;
            }
        } else if (frostedGlassActive) {
            panel.setBackground(pill(0xD9192434,
                    dp(this, AppPopupDimensions.PANEL_CORNER_RADIUS_DP), 0));
        }
        PopupWindow popup = new PopupWindow(popupContent,
                Math.min(dp(this, AppPopupDimensions.MAX_POPUP_WIDTH_DP),
                        getResources().getDisplayMetrics().widthPixels
                                - dp(this, AppPopupDimensions.SCREEN_EDGE_GUTTER_DP * 2)),
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setElevation(0);
        popup.setOutsideTouchable(true);
        popup.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        TextView primaryButton = taskActionButton(primaryLabel, COLOR_ACCENT, true);
        TextView cancelButton = null;
        if (cancelLabel != null) {
            cancelButton = taskActionButton(cancelLabel, COLOR_MUTED, false);
            cancelButton.setOnClickListener(view -> popup.dismiss());
        }
        AppPopupFooter.add(this, panel, null, cancelButton, primaryButton);
        primaryButton.setOnClickListener(view -> {
            popup.dismiss();
            if (primaryAction != null) primaryAction.run();
        });

        ViewGroup contentRoot = findViewById(android.R.id.content);
        AppPopupDimLayer dim = new AppPopupDimLayer(this, 0x80000000,
                AppPopupDimensions.PANEL_CORNER_RADIUS_DP);
        contentRoot.addView(dim, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        dim.setOnClickListener(view -> popup.dismiss());
        activeTaskPopup = popup;
        activeTaskPopupDim = dim;
        dimSystemBarsForTaskPopup();
        BlurViewFacade popupGlassController = activeTaskPopupGlassController;
        popup.setOnDismissListener(() -> {
            if (dim.getParent() instanceof ViewGroup)
                ((ViewGroup) dim.getParent()).removeView(dim);
            if (popupGlassController != null) {
                popupGlassController.setBlurAutoUpdate(false);
            }
            if (activeTaskPopupGlassController == popupGlassController) {
                activeTaskPopupGlassController = null;
            }
            if (activeTaskPopup == popup) {
                activeTaskPopup = null;
                activeTaskPopupDim = null;
                restoreSystemBarsAfterTaskPopup();
            }
        });
        popup.showAtLocation(contentRoot, Gravity.CENTER, 0, 0);
        dim.attach(popup, contentRoot);
    }

    private void dimSystemBarsForTaskPopup() {
        if (taskPopupSystemBarsDimmed) return;
        Window window = getWindow();
        taskPopupStatusBarColor = window.getStatusBarColor();
        taskPopupNavigationBarColor = window.getNavigationBarColor();
        boolean dimStatusBar = !frostedGlassActive
                || Color.alpha(taskPopupStatusBarColor) == 255;
        boolean dimNavigationBar = !frostedGlassActive
                || Color.alpha(taskPopupNavigationBarColor) == 255;
        if (!dimStatusBar && !dimNavigationBar) return;
        taskPopupSystemBarsDimmed = true;
        if (dimStatusBar)
            window.setStatusBarColor(dimTaskPopupSystemBarColor(taskPopupStatusBarColor));
        if (dimNavigationBar)
            window.setNavigationBarColor(dimTaskPopupSystemBarColor(
                    taskPopupNavigationBarColor));
    }

    private int dimTaskPopupSystemBarColor(int color) {
        if (Color.alpha(color) < 255) return 0x80000000;
        return Color.rgb(Color.red(color) / 2,
                Color.green(color) / 2, Color.blue(color) / 2);
    }

    private void restoreSystemBarsAfterTaskPopup() {
        if (!taskPopupSystemBarsDimmed) return;
        Window window = getWindow();
        window.setStatusBarColor(taskPopupStatusBarColor);
        window.setNavigationBarColor(taskPopupNavigationBarColor);
        taskPopupSystemBarsDimmed = false;
    }

    private TextView taskActionButton(String label, int color, boolean primary) {
        TextView button = new TextView(this);
        button.setText(AppLocalization.text(this, label));
        button.setTextColor(color);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        button.setTypeface(Typeface.create("sans-serif-medium",
                primary ? Typeface.BOLD : Typeface.NORMAL));
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(this, AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP),
                dp(this, AppPopupDimensions.SPACE_2_DP),
                dp(this, AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP),
                dp(this, AppPopupDimensions.SPACE_2_DP));
        button.setMinHeight(dp(this, AppPopupDimensions.STANDARD_ACTION_MIN_HEIGHT_DP));
        button.setMinWidth(dp(this, 64));
        button.setClickable(true);
        button.setFocusable(true);
        return button;
    }

    private void addGlassLayer(FrameLayout surface, int cornerRadiusDp, int glassLevel,
            BlurTarget source) {
        if (!frostedGlassActive || source == null) return;
        int radius = dp(this, cornerRadiusDp);
        surface.setBackground(topBarShape(Color.TRANSPARENT, radius, 0));
        surface.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        surface.setClipToOutline(true);
        BlurView glass = createGlassView(this, cornerRadiusDp, glassLevel, source, false);
        if (glass == null) {
            surface.setBackground(topBarShape(0xD9192434, radius, COLOR_BORDER));
            return;
        }
        glass.setBackground(topBarShape(Color.TRANSPARENT, radius, 0));
        glass.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        glass.setClipToOutline(true);
        surface.addView(glass, 0, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private BlurView createGlassView(Context context, int cornerRadiusDp, int glassLevel,
            BlurTarget source, boolean popup) {
        return createGlassView(new BlurView(context), context, cornerRadiusDp,
                glassLevel, source, popup);
    }

    private BlurView createGlassView(BlurView glass, Context context, int cornerRadiusDp,
            int glassLevel, BlurTarget source, boolean popup) {
        if (!frostedGlassActive || source == null) return null;
        int radius = dp(context, cornerRadiusDp);
        glass.setBackground(pill(Color.TRANSPARENT, radius, 0));
        glass.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        glass.setClipToOutline(true);
        glass.setClickable(false);
        glass.setFocusable(false);
        glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        try {
            BlurViewFacade controller = glass.setupWith(source)
                    .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                    .setBlurRadius(GlassEffectLevels.blurRadius(glassLevel))
                    .setOverlayColor(GlassEffectLevels.overlayColor(glassLevel))
                    .setBlurAutoUpdate(overviewResumed);
            if (popup) activeTaskPopupGlassController = controller;
            else glassControllers.add(controller);
            return glass;
        } catch (RuntimeException error) {
            android.util.Log.e("SessionOverviewActivity",
                    "Could not initialize a task overview glass surface.", error);
            return null;
        }
    }

    private static void recycle(Bitmap bitmap) {
        if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle();
    }

    private Bitmap previewForOverview(String sessionId, Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled()) return null;
        boolean imageLandscape = bitmap.getWidth() > bitmap.getHeight();
        boolean overviewLandscape = !isPortraitOverview();
        if (imageLandscape == overviewLandscape) return bitmap;
        Bitmap cached = rotatedPreviews.get(sessionId);
        if (cached != null && !cached.isRecycled()) return cached;
        Matrix rotation = new Matrix();
        rotation.setRotate(overviewLandscape ? -90f : 90f);
        Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(),
                bitmap.getHeight(), rotation, true);
        rotatedPreviews.put(sessionId, rotated);
        return rotated;
    }

    private static GradientDrawable pill(int color, int radius, int stroke) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(color);
        result.setCornerRadius(radius);
        if (stroke != 0) result.setStroke(1, stroke);
        return result;
    }

    private static GradientDrawable topBarShape(int color, int radius, int stroke) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(color);
        float corner = radius;
        result.setCornerRadii(new float[]{
                corner, corner, corner, corner, 0f, 0f, 0f, 0f
        });
        if (stroke != 0) result.setStroke(1, stroke);
        return result;
    }

    private static GradientDrawable bottomRoundedShape(int color, int radius, int stroke) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(color);
        float corner = radius;
        result.setCornerRadii(new float[]{
                0f, 0f, 0f, 0f, corner, corner, corner, corner
        });
        if (stroke != 0) result.setStroke(1, stroke);
        return result;
    }

    private final class TaskCardGlassView extends BlurView {
        final SessionCard owner;

        TaskCardGlassView(Context context, SessionCard owner) {
            super(context);
            this.owner = owner;
        }
    }

    private final class CarouselStage extends FrameLayout {
        private final int touchSlop = ViewConfiguration.get(getContext()).getScaledPagingTouchSlop();
        private float downX;
        private float downY;
        private boolean dragging;
        private boolean animateNextLayout;

        CarouselStage(Context context) {
            super(context);
        }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            int width = MeasureSpec.getSize(widthMeasureSpec);
            int height = MeasureSpec.getSize(heightMeasureSpec);
            boolean landscape = width > height;
            int cardWidth = Math.round(width * (landscape ? 0.67f : 0.84f));
            int cardHeight = Math.round(height * (landscape ? 0.78f : 0.70f));
            for (int index = 0; index < getChildCount(); index++) {
                View child = getChildAt(index);
                if (child instanceof SessionCard || child instanceof TaskCardGlassView) {
                    child.measure(MeasureSpec.makeMeasureSpec(cardWidth, MeasureSpec.EXACTLY),
                            MeasureSpec.makeMeasureSpec(cardHeight, MeasureSpec.EXACTLY));
                } else if (child == heapValue) {
                    child.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
                            MeasureSpec.makeMeasureSpec(
                                    dp(SessionOverviewActivity.this, 28), MeasureSpec.AT_MOST));
                } else if (child == portraitHeader) {
                    child.measure(MeasureSpec.makeMeasureSpec(cardWidth, MeasureSpec.EXACTLY),
                            MeasureSpec.makeMeasureSpec(dp(SessionOverviewActivity.this, 48),
                                    MeasureSpec.EXACTLY));
                } else {
                    child.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
                }
            }
        }

        @Override protected void onLayout(boolean changed, int left, int top, int right,
                int bottom) {
            int width = right - left;
            int height = bottom - top;
            boolean landscape = width > height;
            int cardWidth = Math.round(width * (landscape ? 0.67f : 0.84f));
            int cardHeight = Math.round(height * (landscape ? 0.78f : 0.70f));
            int selectedIndex = selectedIndex();
            for (int index = 0; index < getChildCount(); index++) {
                View child = getChildAt(index);
                if (child == portraitHeader) {
                    SessionCard selectedCard = cards.get(selectedSessionId);
                    if (landscape || selectedCard == null || child.getVisibility() != View.VISIBLE) {
                        child.layout(0, 0, 0, 0);
                    } else {
                        int headerHeight = child.getMeasuredHeight();
                        int cardTop = (height - cardHeight) / 2
                                - dp(SessionOverviewActivity.this, 16);
                        int headerTop = cardTop - headerHeight;
                        int headerLeft = (width - child.getMeasuredWidth()) / 2;
                        child.layout(headerLeft, headerTop,
                                headerLeft + child.getMeasuredWidth(), headerTop + headerHeight);
                    }
                    continue;
                }
                if (child == heapValue) {
                    if (sessions.isEmpty() || child.getVisibility() != View.VISIBLE) {
                        child.layout(0, 0, 0, 0);
                    } else {
                        int heapWidth = child.getMeasuredWidth();
                        int heapHeight = child.getMeasuredHeight();
                        if (landscape) {
                            int cardLeft = (width - cardWidth) / 2;
                            int cardTop = (height - cardHeight) / 2
                                    - dp(SessionOverviewActivity.this, 16);
                            int heapLeft = Math.max(cardLeft,
                                    cardLeft + cardWidth
                                            - dp(SessionOverviewActivity.this, 14) - heapWidth);
                            int heapTop = cardTop
                                    + (dp(SessionOverviewActivity.this, 64) - heapHeight) / 2;
                            child.layout(heapLeft, heapTop,
                                    heapLeft + heapWidth, heapTop + heapHeight);
                        } else {
                            FrameLayout.LayoutParams actionsParams =
                                    (FrameLayout.LayoutParams) bottomActions.getLayoutParams();
                            int homeTop = height - actionsParams.bottomMargin
                                    - bottomActions.getMeasuredHeight();
                            int cardTop = (height - cardHeight) / 2
                                    - dp(SessionOverviewActivity.this, 16);
                            int cardBottom = cardTop + cardHeight;
                            int gapCenter = (cardBottom + homeTop) / 2;
                            int heapTop = gapCenter - heapHeight / 2;
                            int heapLeft = (width - heapWidth) / 2;
                            child.layout(heapLeft, heapTop,
                                    heapLeft + heapWidth, heapTop + heapHeight);
                        }
                    }
                    child.setElevation(dp(SessionOverviewActivity.this, 16));
                    continue;
                }
                if (child instanceof TaskCardGlassView) {
                    SessionCard owner = ((TaskCardGlassView) child).owner;
                    int cardIndex = sessions.indexOf(owner.session);
                    boolean selected = cardIndex == selectedIndex;
                    int glassLeft = (width - cardWidth) / 2;
                    int glassTop = (height - cardHeight) / 2
                            - dp(SessionOverviewActivity.this, 16);
                    child.layout(glassLeft, glassTop,
                            glassLeft + cardWidth, glassTop + cardHeight);
                    float scale = selected ? 1f : 0.83f;
                    int relativeIndex = cardIndex - selectedIndex;
                    float translationX = selected ? 0f : relativeIndex * width * 0.58f;
                    float translationY = selected ? 0f
                            : dp(SessionOverviewActivity.this, 4);
                    float alpha = selected ? 1f : 0.76f;
                    float glassZ = dp(SessionOverviewActivity.this,
                            selected ? 12 : 3) - 1f;
                    owner.updateFallbackGlassPlacement(cardWidth, cardHeight,
                            translationX, translationY, scale, alpha,
                            glassZ, animateNextLayout);
                    continue;
                }
                if (!(child instanceof SessionCard)) {
                    child.layout(0, 0, width, height);
                    continue;
                }
                int centerTop = (height - cardHeight) / 2
                        - dp(SessionOverviewActivity.this, 16);
                child.layout((width - cardWidth) / 2, centerTop,
                        (width + cardWidth) / 2, centerTop + cardHeight);
                int cardIndex = sessions.indexOf(((SessionCard) child).session);
                boolean selected = cardIndex == selectedIndex;
                float scale = selected ? 1f : 0.83f;
                float offset = width * 0.58f;
                int relativeIndex = cardIndex - selectedIndex;
                float translationX = selected ? 0f : relativeIndex * offset;
                float translationY = selected ? 0f : dp(SessionOverviewActivity.this, 4);
                float alpha = selected ? 1f : 0.76f;
                child.setElevation(dp(SessionOverviewActivity.this, selected ? 12 : 3));
                if (animateNextLayout) {
                    child.animate().cancel();
                    child.animate().translationX(translationX)
                            .translationY(translationY)
                            .scaleX(scale).scaleY(scale)
                            .alpha(alpha)
                            .setDuration(220).start();
                } else {
                    child.setScaleX(scale);
                    child.setScaleY(scale);
                    child.setAlpha(alpha);
                    child.setTranslationX(translationX);
                    child.setTranslationY(translationY);
                }
            }
            if (animateNextLayout) {
                animateNextLayout = false;
            }
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = event.getX();
                    downY = event.getY();
                    dragging = false;
                    break;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getX() - downX;
                    float dy = event.getY() - downY;
                    if (Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy)) {
                        dragging = true;
                        return true;
                    }
                    break;
                default:
                    break;
            }
            return false;
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_UP && dragging) {
                float dx = event.getX() - downX;
                moveSelection(dx < 0 ? 1 : -1);
                dragging = false;
                return true;
            }
            if (event.getActionMasked() == MotionEvent.ACTION_CANCEL) dragging = false;
            return true;
        }

        void updatePosition() {
            animateNextLayout = true;
            requestLayout();
            invalidate();
        }
    }

    private int selectedIndex() {
        for (int index = 0; index < sessions.size(); index++) {
            if (sessions.get(index).id.equals(selectedSessionId)) return index;
        }
        return 0;
    }

    private void moveSelection(int offset) {
        if (sessions.size() < 2) return;
        int index = (selectedIndex() + offset + sessions.size()) % sessions.size();
        selectedSessionId = sessions.get(index).id;
        heapSampleSessionId = null;
        heapSampleAt = 0L;
        heapValue.setText("--/-- MiB");
        updateSelectedChrome();
        mainHandler.removeCallbacks(heapQueryAction);
        mainHandler.post(heapQueryAction);
        carousel.updatePosition();
    }

    private final class SessionCard extends FrameLayout {
        final RuntimeSessionStore.Session session;
        private final BlurTarget cardContentTarget;
        private final ImageView previewView;
        private TaskCardGlassView fallbackGlassView;
        private final GameIconView iconView;
        private final View fallbackView;
        private final TextView stateView;
        private final FrameLayout topBar;
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path cardClipPath = new Path();
        private final RectF cardClipBounds = new RectF();

        SessionCard(Context context, RuntimeSessionStore.Session session) {
            super(context);
            this.session = session;
            setBackground(pill(frostedGlassActive
                            ? Color.TRANSPARENT : COLOR_TASK_PREVIEW_FALLBACK,
                    dp(context, TASK_CARD_CORNER_RADIUS_DP), 0));
            setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            setClipToOutline(true);
            setClickable(true);
            setFocusable(true);
            setContentDescription(session.title);

            ViewGroup previewContainer = this;
            if (frostedGlassActive && backdropTarget != null) {
                cardContentTarget = new BlurTarget(context);
                cardContentTarget.setBackground(pill(
                        Color.TRANSPARENT, dp(context, TASK_CARD_CORNER_RADIUS_DP), 0));
                cardContentTarget.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
                cardContentTarget.setClipToOutline(true);
                View cardBackground = new View(context);
                cardBackground.setBackgroundColor(Color.TRANSPARENT);
                cardContentTarget.addView(cardBackground, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
                addView(cardContentTarget, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
                previewContainer = cardContentTarget;
            } else {
                cardContentTarget = null;
            }

            previewView = new ImageView(context);
            previewView.setBackground(pill(
                    frostedGlassActive ? Color.TRANSPARENT : COLOR_TASK_PREVIEW_FALLBACK,
                    dp(context, TASK_CARD_CORNER_RADIUS_DP), 0));
            previewView.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            previewView.setClipToOutline(true);
            previewView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            previewView.setVisibility(View.GONE);
            previewContainer.addView(previewView, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            LinearLayout fallback = new LinearLayout(context);
            fallback.setGravity(Gravity.CENTER);
            fallback.setOrientation(LinearLayout.VERTICAL);
            fallback.setBackgroundColor(
                    frostedGlassActive ? Color.TRANSPARENT : COLOR_TASK_PREVIEW_FALLBACK);
            iconView = new GameIconView(context);
            iconView.setGlassAppearance(frostedGlassActive);
            iconView.setGlassOutlineVisible(false);
            fallback.addView(iconView, new LinearLayout.LayoutParams(
                    dp(context, 72), dp(context, 72)));
            TextView unavailable = new TextView(context);
            unavailable.setText(AppLocalization.text(context, "Ảnh xem trước không khả dụng"));
            unavailable.setTextColor(COLOR_MUTED);
            unavailable.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            unavailable.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams unavailableParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            unavailableParams.topMargin = dp(context, 10);
            fallback.addView(unavailable, unavailableParams);
            previewContainer.addView(fallback, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            fallbackView = fallback;

            topBar = new FrameLayout(context);
            topBar.setBackground(frostedGlassActive
                    ? topBarShape(Color.TRANSPARENT,
                            dp(context, TASK_CARD_CORNER_RADIUS_DP), 0)
                    : new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                            new int[]{0xE60E1826, 0xA60E1826}));
            if (frostedGlassActive)
                addGlassLayer(topBar, TASK_CARD_CORNER_RADIUS_DP, GlassEffectLevels.LEVEL_2,
                        cardContentTarget == null ? backdropTarget : cardContentTarget);
            LinearLayout topBarContent = new LinearLayout(context);
            topBarContent.setGravity(Gravity.CENTER_VERTICAL);
            topBarContent.setPadding(dp(context, 14), dp(context, 12),
                    dp(context, 8), dp(context, 12));
            topBarContent.setBackgroundColor(Color.TRANSPARENT);
            topBar.addView(topBarContent, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT, Gravity.TOP));
            FrameLayout.LayoutParams topParams = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 64),
                    Gravity.TOP);
            addView(topBar, topParams);

            GameIconView headerIcon = new GameIconView(context);
            headerIcon.setGlassAppearance(frostedGlassActive);
            headerIcon.setGlassOutlineVisible(false);
            headerIcon.setContentDescription(
                    AppLocalization.text(context, "Icon game"));
            topBarContent.addView(headerIcon, new LinearLayout.LayoutParams(
                    dp(context, 30), dp(context, 30)));
            // Keep the fallback and header artwork in sync without retaining a second view.
            this.headerIcon = headerIcon;

            TextView title = new TextView(context);
            setSlideTitle(title, session.title);
            title.setTextColor(COLOR_TEXT);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            title.setSingleLine(true);
            installSlideTitleTruncation(title);
            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            titleParams.setMargins(dp(context, 10), 0, dp(context, 8), 0);
            topBarContent.addView(title, titleParams);

            View heapSlot = new View(context);
            heapSlot.setVisibility(View.INVISIBLE);
            heapSlot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            topBarContent.addView(heapSlot, new LinearLayout.LayoutParams(
                    dp(context, 84), dp(context, 40)));

            stateView = new TextView(context);
            stateView.setTextColor(COLOR_TEXT);
            stateView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            stateView.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            stateView.setPadding(dp(context, 12), dp(context, 7),
                    dp(context, 12), dp(context, 7));
            FrameLayout.LayoutParams stateParams = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.LEFT);
            stateParams.setMargins(dp(context, 14), 0, 0, dp(context, 14));
            stateView.setBackground(pill(
                    frostedGlassActive ? 0x4DFFFFFF : 0xCC0E1826,
                    dp(context, 16), 0));
            addView(stateView, stateParams);

            updateHighlight();
        }

        private final GameIconView headerIcon;

        void setPreview(Bitmap bitmap) {
            if (bitmap != null && !bitmap.isRecycled()) {
                previewView.setImageBitmap(
                        previewForOverview(session.id, bitmap));
                previewView.setVisibility(View.VISIBLE);
                fallbackView.setVisibility(View.GONE);
                if (fallbackGlassView != null)
                    fallbackGlassView.setVisibility(View.GONE);
            } else {
                previewView.setImageDrawable(null);
                previewView.setVisibility(View.GONE);
                fallbackView.setVisibility(View.VISIBLE);
                if (frostedGlassActive && cardContentTarget != null)
                    ensureFallbackGlassView();
                if (fallbackGlassView != null)
                    fallbackGlassView.setVisibility(View.VISIBLE);
            }
            requestLayout();
        }

        private void ensureFallbackGlassView() {
            if (fallbackGlassView != null || carousel == null
                    || backdropTarget == null) return;
            fallbackGlassView = (TaskCardGlassView) createGlassView(
                    new TaskCardGlassView(getContext(), this), getContext(),
                    TASK_CARD_CORNER_RADIUS_DP,
                    GlassEffectLevels.MORE_CARDS, backdropTarget, false);
            if (fallbackGlassView == null) return;
            fallbackGlassView.setClickable(false);
            fallbackGlassView.setFocusable(false);
            fallbackGlassView.setImportantForAccessibility(
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            fallbackGlassView.setBackground(pill(
                    Color.TRANSPARENT, dp(getContext(), TASK_CARD_CORNER_RADIUS_DP), 0));
            fallbackGlassView.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            fallbackGlassView.setClipToOutline(true);
            carousel.addView(fallbackGlassView, new FrameLayout.LayoutParams(0, 0));
        }

        void updateFallbackGlassPlacement(int width, int height, float translationX,
                float translationY, float scale, float alpha, float glassZ,
                boolean animate) {
            if (fallbackGlassView == null || fallbackView.getVisibility() != View.VISIBLE)
                return;
            float pivotX = width / 2f;
            float pivotY = height / 2f;
            if (fallbackGlassView.getPivotX() != pivotX)
                fallbackGlassView.setPivotX(pivotX);
            if (fallbackGlassView.getPivotY() != pivotY)
                fallbackGlassView.setPivotY(pivotY);
            if (animate) {
                fallbackGlassView.animate().cancel();
                fallbackGlassView.animate()
                        .translationX(translationX)
                        .translationY(translationY)
                        .scaleX(scale)
                        .scaleY(scale)
                        .alpha(alpha)
                        .setDuration(220L)
                        .start();
            } else {
                fallbackGlassView.animate().cancel();
                fallbackGlassView.setTranslationX(translationX);
                fallbackGlassView.setTranslationY(translationY);
                fallbackGlassView.setScaleX(scale);
                fallbackGlassView.setScaleY(scale);
                fallbackGlassView.setAlpha(alpha);
            }
            fallbackGlassView.setZ(glassZ);
            fallbackGlassView.setVisibility(View.VISIBLE);
        }

        void disposeFallbackGlassView() {
            if (fallbackGlassView != null) {
                if (fallbackGlassView.getParent() instanceof ViewGroup) {
                    ViewGroup parent = (ViewGroup) fallbackGlassView.getParent();
                    parent.removeView(fallbackGlassView);
                }
                fallbackGlassView = null;
            }
        }

        void setSelected(boolean selected, boolean externalPortraitHeader) {
            topBar.setVisibility(selected && !externalPortraitHeader
                    ? View.VISIBLE : View.GONE);
        }

        void setGameIcon(Bitmap bitmap) {
            iconView.setSessionArtwork(bitmap, session.title);
            headerIcon.setSessionArtwork(bitmap, session.title);
        }

        void setHighlighted(boolean active) {
            stateView.setText(AppLocalization.text(SessionOverviewActivity.this,
                    active ? "Đang hiển thị" : "Đang chạy nền"));
            stateView.setTextColor(frostedGlassActive
                    ? COLOR_BACKGROUND : active ? COLOR_ACCENT : COLOR_MUTED);
            updateHighlight();
        }

        private void updateHighlight() {
            invalidate();
        }

        @Override protected void dispatchDraw(Canvas canvas) {
            float radius = dp(getContext(), TASK_CARD_CORNER_RADIUS_DP);
            cardClipBounds.set(0, 0, getWidth(), getHeight());
            cardClipPath.reset();
            cardClipPath.addRoundRect(cardClipBounds, radius, radius, Path.Direction.CW);
            int clipSave = canvas.save();
            canvas.clipPath(cardClipPath);
            super.dispatchDraw(canvas);
            canvas.restoreToCount(clipSave);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(dp(getContext(), session.foreground ? 1.7f : 1f));
            borderPaint.setColor(session.foreground ? COLOR_ACCENT
                    : frostedGlassActive ? 0x88FFFFFF : COLOR_BORDER);
            float inset = borderPaint.getStrokeWidth() * 0.5f;
            RectF bounds = new RectF(inset, inset, getWidth() - inset, getHeight() - inset);
            float borderRadius = Math.max(0f, radius - inset);
            canvas.drawRoundRect(bounds, borderRadius, borderRadius, borderPaint);
        }

    }
}
