package org.recompile.freej2me.lite;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.view.animation.DecelerateInterpolator;

import eightbitlab.com.blurview.BlurTarget;
import eightbitlab.com.blurview.BlurView;
import eightbitlab.com.blurview.BlurViewFacade;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Shared-storage browser for selecting multiple MIDlet archives. */
public final class GameFileManagerActivity extends LocalizedActivity {
    static final String EXTRA_ROOT_PATH = "org.recompile.freej2me.lite.extra.ROOT_PATH";
    static final String EXTRA_SELECTED_FILES =
            "org.recompile.freej2me.lite.extra.SELECTED_GAME_FILES";
    static final String EXTRA_PICK_FOLDER =
            "org.recompile.freej2me.lite.extra.PICK_FOLDER";
    static final String EXTRA_PICK_STORAGE =
            "org.recompile.freej2me.lite.extra.PICK_STORAGE";
    static final String EXTRA_SELECTED_DIRECTORY =
            "org.recompile.freej2me.lite.extra.SELECTED_DIRECTORY";

    private static final int COLOR_BACKGROUND = 0xFF0E1826;
    private static final int COLOR_SURFACE = 0xFF192434;
    private static final int COLOR_SURFACE_SELECTED = 0xFF2B3548;
    private static final int COLOR_TEXT = 0xFFE8EFF7;
    private static final int COLOR_MUTED = 0x80FFFFFF;
    private static final int COLOR_CONTROL_MUTED = 0xFF9DAABB;
    private static final int COLOR_ACCENT = 0xFFB9C3FF;
    private static final int COLOR_BORDER = 0xFF34465A;
    private static final int COLOR_MORE_CARD = 0xFF172235;
    private static final int COLOR_MORE_CARD_LIGHT = 0xFF263144;
    private static final int COLOR_MORE_CARD_DARK = 0xFF070C13;
    private static final int BACKDROP_DIM_COLOR = 0x1A000000;
    private static final int GLASS_DIVIDER_COLOR = 0x33FFFFFF;
    private File storageRoot;
    private File currentDirectory;
    private boolean newestFirst;
    private final LinkedHashMap<String, File> selectedFiles = new LinkedHashMap<>();
    private final ArrayList<FileEntry> visibleEntries = new ArrayList<>();
    private final ArrayList<CheckBox> renderedChecks = new ArrayList<>();
    private final ExecutorService directoryWorker = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Future<?> directoryTask;
    private int directoryGeneration;
    private int visibleFileCount;
    private int selectedVisibleFileCount;
    private boolean loadingDirectory;
    private LinearLayout heading;
    private ScrollView directoryScroll;
    private LinearLayout rows;
    private LinearLayout[] landscapeColumns;
    private FrameLayout searchPanelSurface;
    private View searchShadow;
    private TextView pathView;
    private FrameLayout selectAllButton;
    private TextView sortButton;
    private FrameLayout searchButton;
    private LinearLayout searchPanel;
    private EditText searchField;
    private MainActivity.IconView selectAllGlyph;
    private boolean searchVisible;
    private String restoredSearchQuery = "";
    private int renderedEntryIndex;
    private int pendingDirectoryScrollY = -1;
    private boolean folderPicker;
    private boolean storagePicker;
    private TextView addButton;
    private View addButtonSurface;
    private SoftShadowCardDrawable addButtonShadowDrawable;
    private TextView selectionCount;
    private TextView emptyView;
    private TextView backCancelButton;
    private boolean frostedGlassActive;
    private BlurTarget backdropTarget;
    private LauncherWallpaperView wallpaperView;
    private ExecutorService wallpaperWorker;
    private final ArrayList<BlurViewFacade> blurControllers = new ArrayList<>();

    private static final class FileEntry {
        final File file;
        final String name;
        final boolean directory;
        final long modified;
        final String path;

        FileEntry(File file) {
            this.file = file;
            this.name = file.getName();
            this.directory = file.isDirectory();
            this.modified = file.lastModified();
            this.path = file.getAbsolutePath();
        }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        frostedGlassActive = AppPreferences.frostedGlassEnabled(this);
        String selectedWallpaper = frostedGlassActive
                ? AppPreferences.launcherWallpaperUri(this) : null;
        boolean customWallpaper = selectedWallpaper != null && !selectedWallpaper.isEmpty();
        getWindow().setStatusBarColor(customWallpaper ? Color.TRANSPARENT : COLOR_BACKGROUND);
        getWindow().setNavigationBarColor(customWallpaper
                ? Color.TRANSPARENT : COLOR_BACKGROUND);
        CutoutSafeArea.configureWindow(getWindow());
        View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(decor.getSystemUiVisibility()
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        String rootPath = getIntent().getStringExtra(EXTRA_ROOT_PATH);
        if (rootPath == null || rootPath.trim().isEmpty()) {
            finish();
            return;
        }
        storageRoot = canonical(new File(rootPath));
        currentDirectory = storageRoot;
        folderPicker = getIntent().getBooleanExtra(EXTRA_PICK_FOLDER, false);
        storagePicker = getIntent().getBooleanExtra(EXTRA_PICK_STORAGE, false);
        if (state != null) {
            newestFirst = state.getBoolean("file_manager.newest_first", false);
            searchVisible = state.getBoolean("file_manager.search_visible", false);
            restoredSearchQuery = state.getString("file_manager.search_query", "");
            pendingDirectoryScrollY = state.getInt("file_manager.scroll_y", 0);
            String directoryPath = state.getString("file_manager.directory");
            if (directoryPath != null) {
                File restoredDirectory = canonical(new File(directoryPath));
                if (restoredDirectory.isDirectory() && isInsideRoot(restoredDirectory))
                    currentDirectory = restoredDirectory;
            }
            ArrayList<String> selectedPaths =
                    state.getStringArrayList("file_manager.selected_paths");
            if (!folderPicker && selectedPaths != null) {
                for (String path : selectedPaths) {
                    File selected = canonical(new File(path));
                    if (selected.isFile() && selected.canRead()
                            && isSupported(selected.getName()) && isInsideRoot(selected))
                        selectedFiles.put(selected.getAbsolutePath(), selected);
                }
            }
        }
        buildInterface(customWallpaper);
        if (customWallpaper && wallpaperView != null) {
            wallpaperWorker = Executors.newSingleThreadExecutor();
            wallpaperView.load(Uri.parse(selectedWallpaper), wallpaperWorker,
                    new LauncherWallpaperView.LoadCallback() {
                        @Override public void onLoaded() { }

                        @Override public void onFailed(Exception error) {
                            android.util.Log.e("GameFileManagerActivity",
                                    "Could not load selected launcher wallpaper.", error);
                        }
                    });
        }
        if (searchVisible) {
            heading.setVisibility(View.GONE);
            searchPanel.setVisibility(View.VISIBLE);
            searchPanelSurface.setVisibility(View.VISIBLE);
            if (searchShadow != null) searchShadow.setVisibility(View.VISIBLE);
            searchField.setText(restoredSearchQuery);
        }
        refreshDirectory();
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("file_manager.directory", currentDirectory.getAbsolutePath());
        outState.putBoolean("file_manager.newest_first", newestFirst);
        outState.putBoolean("file_manager.search_visible", searchVisible);
        outState.putString("file_manager.search_query",
                searchField == null ? restoredSearchQuery : searchField.getText().toString());
        outState.putStringArrayList("file_manager.selected_paths",
                new ArrayList<>(selectedFiles.keySet()));
        outState.putInt("file_manager.scroll_y",
                directoryScroll == null ? 0 : directoryScroll.getScrollY());
    }

    private void buildInterface(boolean customWallpaper) {
        FrameLayout screenRoot = new FrameLayout(this);
        if (!frostedGlassActive) screenRoot.setClipChildren(false);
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
                dimmer.setBackgroundColor(BACKDROP_DIM_COLOR);
                dimmer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                backdropTarget.addView(dimmer, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
            }
            screenRoot.addView(backdropTarget, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(frostedGlassActive ? Color.TRANSPARENT : COLOR_BACKGROUND);
        root.setPadding(dp(16), dp(8), dp(16), dp(12));
        if (!frostedGlassActive) {
            root.setClipChildren(false);
            root.setClipToPadding(false);
        }
        CutoutSafeArea.install(root, true);
        screenRoot.addView(root, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        FrameLayout headerContainer = new FrameLayout(this);
        if (!frostedGlassActive) headerContainer.setClipChildren(false);
        root.addView(headerContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(66)));

        heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        headerContainer.addView(heading, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout titleBlock = new LinearLayout(this);
        titleBlock.setOrientation(LinearLayout.VERTICAL);
        titleBlock.setGravity(Gravity.CENTER_VERTICAL);
        heading.addView(titleBlock, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        TextView title = new TextView(this);
        title.setText(AppLocalization.text(this, storagePicker
                ? "Lưu trữ" : folderPicker ? "Chọn thư mục" : "Chọn tệp"));
        title.setTextColor(COLOR_TEXT);
        title.setTextSize(22);
        title.setTypeface(android.graphics.Typeface.create(
                "sans-serif", android.graphics.Typeface.BOLD));
        titleBlock.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        pathView = new TextView(this);
        pathView.setTextColor(COLOR_TEXT);
        pathView.setTextSize(13);
        pathView.setSingleLine(true);
        pathView.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        pathView.setPadding(0, dp(1), 0, 0);
        pathView.setContentDescription(AppLocalization.text(this,
                "Đường dẫn hiện tại, chạm để lên thư mục cha"));
        pathView.setOnClickListener(view -> goToParent());
        titleBlock.addView(pathView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        selectAllButton = createHeaderButton("Chọn tất cả", false);
        selectAllGlyph = new MainActivity.IconView(this, MainActivity.IconView.SELECT_ALL);
        selectAllButton.addView(selectAllGlyph, centeredIconParams());
        heading.addView(selectAllButton, new LinearLayout.LayoutParams(dp(40), dp(40)));
        selectAllButton.setOnClickListener(view -> toggleVisibleSelection());
        if (folderPicker) selectAllButton.setVisibility(View.GONE);

        sortButton = new TextView(this);
        sortButton.setText("A-Z");
        sortButton.setTextColor(COLOR_TEXT);
        sortButton.setTextSize(13);
        sortButton.setTypeface(android.graphics.Typeface.create(
                "sans-serif-medium", android.graphics.Typeface.NORMAL));
        sortButton.setGravity(Gravity.CENTER);
        sortButton.setSingleLine(true);
        sortButton.setPadding(dp(7), 0, dp(7), 0);
        sortButton.setBackground(selectableBackground(20));
        sortButton.setFocusable(true);
        sortButton.setClickable(true);
        int sortButtonWidth = Math.max(dp(44), (int) Math.ceil(Math.max(
                sortButton.getPaint().measureText("A-Z"),
                sortButton.getPaint().measureText("Mới"))) + dp(14));
        LinearLayout.LayoutParams sortParams = new LinearLayout.LayoutParams(
                sortButtonWidth, dp(40));
        sortParams.leftMargin = dp(2);
        heading.addView(sortButton, sortParams);
        sortButton.setOnClickListener(view -> {
            newestFirst = !newestFirst;
            sortButton.setText(AppLocalization.text(this, newestFirst ? "Mới" : "A-Z"));
        sortButton.setContentDescription(AppLocalization.text(this, newestFirst
                ? "Sắp xếp mới nhất trước. Chạm để sắp xếp A–Z."
                : "Sắp xếp A–Z. Chạm để sắp xếp mới nhất trước."));
            refreshDirectory();
        });

        searchButton = createHeaderButton("Tìm tệp", false);
        MainActivity.IconView searchGlyph =
                new MainActivity.IconView(this, MainActivity.IconView.SEARCH);
        searchButton.addView(searchGlyph, centeredIconParams());
        LinearLayout.LayoutParams searchButtonParams =
                new LinearLayout.LayoutParams(dp(40), dp(40));
        searchButtonParams.leftMargin = dp(2);
        heading.addView(searchButton, searchButtonParams);
        searchButton.setOnClickListener(view -> openSearch());

        searchPanelSurface = new FrameLayout(this);
        int searchHeight = dp(frostedGlassActive ? 50 : 46);
        int searchShadowDepth = dp(6);
        int searchShadowPadding = Math.round(searchShadowDepth * 1.7f);
        searchPanelSurface.setBackground(frostedGlassActive
                ? rounded(Color.TRANSPARENT, 30, 0)
                : rounded(Color.TRANSPARENT, 24, 0));
        searchPanelSurface.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        searchPanelSurface.setClipToOutline(frostedGlassActive);
        if (!frostedGlassActive) {
            searchShadow = new View(this);
            searchShadow.setBackground(new NeumorphicCardDrawable(Color.TRANSPARENT,
                    COLOR_MORE_CARD_LIGHT, COLOR_MORE_CARD_DARK, dp(24),
                    searchShadowDepth, searchShadowDepth));
            searchShadow.setClickable(false);
            searchShadow.setFocusable(false);
            searchShadow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            FrameLayout.LayoutParams shadowParams = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    searchHeight + searchShadowPadding * 2, Gravity.CENTER);
            headerContainer.addView(searchShadow, shadowParams);
            headerContainer.addOnLayoutChangeListener((view, left, top, right, bottom,
                    oldLeft, oldTop, oldRight, oldBottom) -> {
                        int expandedWidth = right - left + searchShadowPadding * 2;
                        int expandedHeight = searchHeight + searchShadowPadding * 2;
                        ViewGroup.LayoutParams params = searchShadow.getLayoutParams();
                        if (params.width != expandedWidth || params.height != expandedHeight) {
                            params.width = expandedWidth;
                            params.height = expandedHeight;
                            searchShadow.setLayoutParams(params);
                        }
                    });
            searchShadow.setVisibility(View.GONE);
        }
        BlurView searchGlass = addGlassLayer(
                searchPanelSurface, 30, GlassEffectLevels.LEVEL_2, false);
        if (searchGlass != null) {
            NavigationGlassEdgeView edge = new NavigationGlassEdgeView(this, 30);
            edge.setClickable(false);
            edge.setFocusable(false);
            edge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            searchGlass.addView(edge, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
        }

        searchPanel = new LinearLayout(this);
        searchPanel.setOrientation(LinearLayout.HORIZONTAL);
        searchPanel.setGravity(Gravity.CENTER_VERTICAL);
        searchPanel.setPadding(dp(14), 0, dp(8), 0);
        searchPanel.setBackground(frostedGlassActive
                ? rounded(Color.TRANSPARENT, 30, 0)
                : rounded(COLOR_MORE_CARD, 24, 0));
        FrameLayout.LayoutParams searchPanelParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                searchHeight, Gravity.CENTER);
        searchPanelSurface.addView(searchPanel, searchPanelParams);
        searchPanelSurface.setVisibility(View.GONE);
        FrameLayout.LayoutParams searchSurfaceParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                searchHeight, Gravity.CENTER);
        headerContainer.addView(searchPanelSurface, searchSurfaceParams);

        MainActivity.IconView inputSearchGlyph =
                new MainActivity.IconView(this, MainActivity.IconView.SEARCH);
        searchPanel.addView(inputSearchGlyph, new LinearLayout.LayoutParams(dp(22), dp(22)));
        searchField = new EditText(this);
        searchField.setSingleLine(true);
        searchField.setTextSize(16);
        searchField.setTextColor(COLOR_TEXT);
        searchField.setHintTextColor(COLOR_MUTED);
        searchField.setHint(AppLocalization.text(this, "Tìm tệp..."));
        AppInputHintStyle.apply(searchField);
        searchField.setBackgroundColor(Color.TRANSPARENT);
        searchField.setPadding(dp(10), 0, dp(4), 0);
        searchField.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        searchField.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                refreshDirectory();
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        searchPanel.addView(searchField, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        FrameLayout closeSearch = createHeaderButton("Đóng tìm kiếm", false);
        MainActivity.IconView closeGlyph =
                new MainActivity.IconView(this, MainActivity.IconView.CLEAR);
        closeSearch.addView(closeGlyph, centeredIconParams());
        searchPanel.addView(closeSearch, new LinearLayout.LayoutParams(dp(40), dp(40)));
        closeSearch.setOnClickListener(view -> closeSearch());

        View divider = new View(this);
        divider.setBackgroundColor(frostedGlassActive ? GLASS_DIVIDER_COLOR : COLOR_BORDER);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        dividerParams.topMargin = dp(5);
        root.addView(divider, dividerParams);

        FrameLayout listFrame = new FrameLayout(this);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        listParams.topMargin = dp(4);
        root.addView(listFrame, listParams);

        directoryScroll = new EdgeFadeScrollView(this);
        directoryScroll.setFillViewport(true);
        directoryScroll.setVerticalScrollBarEnabled(false);
        listFrame.addView(directoryScroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        directoryScroll.addView(rows, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        emptyView = new TextView(this);
        emptyView.setTextColor(COLOR_MUTED);
        emptyView.setTextSize(15);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setPadding(dp(24), dp(24), dp(24), dp(24));
        emptyView.setVisibility(View.GONE);
        listFrame.addView(emptyView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        View footerDivider = new View(this);
        footerDivider.setBackgroundColor(frostedGlassActive ? GLASS_DIVIDER_COLOR : COLOR_BORDER);
        LinearLayout.LayoutParams footerDividerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        footerDividerParams.topMargin = dp(8);
        root.addView(footerDivider, footerDividerParams);

        selectionCount = new TextView(this);
        selectionCount.setTextColor(COLOR_MUTED);
        selectionCount.setTextSize(12);
        selectionCount.setGravity(Gravity.CENTER_VERTICAL);
        selectionCount.setSingleLine(true);
        selectionCount.setEllipsize(TextUtils.TruncateAt.END);
        selectionCount.setPadding(dp(4), dp(6), dp(4), dp(2));
        root.addView(selectionCount, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(28)));

        final LinearLayout glassActions;
        final FrameLayout neumorphicActions;
        if (frostedGlassActive) {
            glassActions = new LinearLayout(this);
            glassActions.setGravity(Gravity.CENTER_VERTICAL);
            neumorphicActions = null;
        } else {
            glassActions = null;
            neumorphicActions = new FrameLayout(this);
            neumorphicActions.setClipChildren(false);
            neumorphicActions.setClipToPadding(false);
        }
        ViewGroup actions = frostedGlassActive ? glassActions : neumorphicActions;
        root.addView(actions, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));

        addButton = new TextView(this);
        addButton.setText(AppLocalization.text(this, "Thêm (0)"));
        addButton.setTextColor(COLOR_BACKGROUND);
        addButton.setTextSize(15);
        addButton.setTypeface(android.graphics.Typeface.create(
                "sans-serif-medium", android.graphics.Typeface.NORMAL));
        addButton.setGravity(Gravity.CENTER);
        addButton.setFocusable(true);
        addButton.setClickable(true);
        if (frostedGlassActive) {
            addButton.setBackground(rounded(COLOR_ACCENT, 28, 0));
            FrameLayout addSurface = new FrameLayout(this);
            addSurface.setBackground(rounded(Color.TRANSPARENT, 28, Color.TRANSPARENT));
            addSurface.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            addSurface.setClipToOutline(true);
            addSurface.addView(addButton, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            addGlassRim(addSurface, 28);
            addButtonSurface = addSurface;
            glassActions.addView(addSurface, new LinearLayout.LayoutParams(0, dp(48), 1f));
        } else {
            addButton.setBackgroundColor(Color.TRANSPARENT);
            addButtonSurface = createSoftShadowActionSurface(addButton, 28, COLOR_ACCENT);
            addButtonShadowDrawable =
                    (SoftShadowCardDrawable) addButtonSurface.getBackground();
            neumorphicActions.addView(addButtonSurface,
                    new FrameLayout.LayoutParams(0, 0, Gravity.TOP | Gravity.LEFT));
        }
        addButton.setOnClickListener(view -> {
            if (folderPicker) finishWithDirectory();
            else finishWithSelection();
        });

        backCancelButton = new TextView(this);
        backCancelButton.setText(AppLocalization.text(this, "Trở về"));
        backCancelButton.setTextColor(COLOR_TEXT);
        backCancelButton.setTextSize(15);
        backCancelButton.setGravity(Gravity.CENTER);
        backCancelButton.setFocusable(true);
        backCancelButton.setClickable(true);
        final View backCancelSurface;
        if (frostedGlassActive) {
            backCancelButton.setBackground(glassControlOutline(28));
            backCancelSurface = wrapGlassControl(
                    backCancelButton, 28, GlassEffectLevels.LEVEL_2);
            LinearLayout.LayoutParams backCancelParams = new LinearLayout.LayoutParams(
                    0, dp(48), 1f);
            backCancelParams.leftMargin = dp(10);
            glassActions.addView(backCancelSurface, backCancelParams);
        } else {
            backCancelButton.setBackgroundColor(Color.TRANSPARENT);
            backCancelSurface = createSoftShadowActionSurface(
                    backCancelButton, 28, COLOR_MORE_CARD);
            neumorphicActions.addView(backCancelSurface,
                    new FrameLayout.LayoutParams(0, 0, Gravity.TOP | Gravity.LEFT));
            layoutSoftShadowFooterActions(
                    neumorphicActions, addButtonSurface, backCancelSurface);
        }
        backCancelButton.setOnClickListener(view -> handleBackCancel());

        setContentView(screenRoot);
    }

    private FrameLayout createHeaderButton(String description, boolean glass) {
        FrameLayout button = new FrameLayout(this);
        button.setContentDescription(description);
        button.setBackground(frostedGlassActive && glass
                ? rounded(Color.TRANSPARENT, 20, 0) : selectableBackground(20));
        if (glass) addGlassLayer(button, 20, GlassEffectLevels.LEVEL_2, true);
        button.setFocusable(true);
        button.setClickable(true);
        return button;
    }

    private BlurView addGlassLayer(FrameLayout surface, int cornerRadius, int glassLevel,
            boolean rim) {
        if (!frostedGlassActive || backdropTarget == null) return null;
        surface.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        surface.setClipToOutline(true);
        BlurView glass = new BlurView(this);
        glass.setBackground(rim
                ? new GlassEdgeDrawable(dp(cornerRadius), dp(1))
                : rounded(Color.TRANSPARENT, cornerRadius, 0));
        glass.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        glass.setClipToOutline(true);
        glass.setClickable(false);
        glass.setFocusable(false);
        glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        try {
            BlurViewFacade controller = glass.setupWith(backdropTarget)
                    .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                    .setBlurRadius(GlassEffectLevels.blurRadius(glassLevel))
                    .setOverlayColor(GlassEffectLevels.overlayColor(glassLevel))
                    .setBlurAutoUpdate(true);
            surface.addView(glass, 0, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            blurControllers.add(controller);
            return glass;
        } catch (RuntimeException error) {
            android.util.Log.e("GameFileManagerActivity",
                    "Could not initialize a glass surface.", error);
            surface.setBackground(rounded(0xD9192434, cornerRadius, COLOR_BORDER));
            return null;
        }
    }

    private View wrapGlassControl(View content, int cornerRadius, int glassLevel) {
        if (!frostedGlassActive || backdropTarget == null) return content;
        FrameLayout surface = new FrameLayout(this);
        surface.setBackground(rounded(Color.TRANSPARENT, cornerRadius, Color.TRANSPARENT));
        surface.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        surface.setClipToOutline(true);
        surface.setElevation(dp(2));
        addGlassLayer(surface, cornerRadius, glassLevel, false);
        surface.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addGlassRim(surface, cornerRadius);
        return surface;
    }

    private void addGlassRim(FrameLayout surface, int cornerRadius) {
        NavigationGlassEdgeView edge =
                new NavigationGlassEdgeView(this, cornerRadius, false);
        edge.setClickable(false);
        edge.setFocusable(false);
        edge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        surface.addView(edge, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private View createSoftShadowActionSurface(View content, int cornerRadius, int fillColor) {
        FrameLayout surface = new FrameLayout(this);
        surface.setClipChildren(false);
        surface.setClipToPadding(false);
        int blurRadius = dp(7);
        int yOffset = dp(2);
        int shadowPadding = SoftShadowCardDrawable.paddingFor(blurRadius, yOffset);
        surface.setBackground(new SoftShadowCardDrawable(fillColor,
                SoftShadowCardDrawable.DEFAULT_SHADOW_COLOR,
                dp(cornerRadius), blurRadius, yOffset));
        FrameLayout.LayoutParams contentParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
        contentParams.setMargins(shadowPadding, shadowPadding,
                shadowPadding, shadowPadding);
        surface.addView(content, contentParams);
        return surface;
    }

    private void layoutSoftShadowFooterActions(FrameLayout actions,
            View primarySurface, View secondarySurface) {
        final int buttonHeight = dp(48);
        final int gap = dp(10);
        final int shadowInset = SoftShadowCardDrawable.paddingFor(dp(7), dp(2));
        actions.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> {
                    int availableWidth = actions.getWidth();
                    int availableHeight = actions.getHeight();
                    if (availableWidth <= gap || availableHeight <= 0) return;

                    int faceWidth = (availableWidth - gap) / 2;
                    int outerWidth = faceWidth + shadowInset * 2;
                    int outerHeight = buttonHeight + shadowInset * 2;
                    int outerTop = (availableHeight - outerHeight) / 2;
                    setNeumorphicActionBounds(primarySurface, outerWidth, outerHeight,
                            -shadowInset, outerTop);
                    setNeumorphicActionBounds(secondarySurface, outerWidth, outerHeight,
                            faceWidth + gap - shadowInset, outerTop);
                });
    }

    private void setNeumorphicActionBounds(View surface, int width,
            int height, int left, int top) {
        FrameLayout.LayoutParams params =
                (FrameLayout.LayoutParams) surface.getLayoutParams();
        if (params.width == width && params.height == height
                && params.leftMargin == left && params.topMargin == top) return;
        params.width = width;
        params.height = height;
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.setMargins(left, top, 0, 0);
        surface.setLayoutParams(params);
    }

    private StateListDrawable glassControlOutline(int cornerRadius) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{-android.R.attr.state_enabled},
                rounded(Color.TRANSPARENT, cornerRadius, Color.TRANSPARENT));
        states.addState(new int[]{android.R.attr.state_focused},
                rounded(Color.TRANSPARENT, cornerRadius, COLOR_ACCENT));
        states.addState(new int[]{android.R.attr.state_pressed},
                rounded(Color.TRANSPARENT, cornerRadius, Color.TRANSPARENT));
        states.addState(new int[0],
                rounded(Color.TRANSPARENT, cornerRadius, Color.TRANSPARENT));
        return states;
    }

    private FrameLayout.LayoutParams centeredIconParams() {
        return new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER);
    }

    private void openSearch() {
        if (searchVisible) {
            searchField.requestFocus();
            showSearchKeyboard();
            return;
        }
        searchVisible = true;
        heading.setVisibility(View.VISIBLE);
        heading.setAlpha(1f);
        heading.setTranslationY(0f);
        heading.animate().cancel();
        heading.animate().alpha(0f).translationY(-dp(10))
                .setDuration(190)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    if (searchVisible) heading.setVisibility(View.GONE);
                })
                .start();
        searchPanel.setVisibility(View.VISIBLE);
        searchPanelSurface.setVisibility(View.VISIBLE);
        searchPanelSurface.setAlpha(0f);
        searchPanelSurface.setTranslationY(-dp(12));
        searchPanelSurface.animate().cancel();
        if (searchShadow != null) {
            searchShadow.setVisibility(View.VISIBLE);
            searchShadow.setAlpha(0f);
            searchShadow.setTranslationY(-dp(12));
            searchShadow.animate().cancel();
            searchShadow.animate().alpha(1f).translationY(0f)
                    .setDuration(280)
                    .setStartDelay(24)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
        searchPanelSurface.animate().alpha(1f).translationY(0f)
                .setDuration(280)
                .setStartDelay(24)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    searchField.requestFocus();
                    showSearchKeyboard();
                })
                .start();
    }

    private void closeSearch() {
        if (!searchVisible) return;
        InputMethodManager input = (InputMethodManager)
                getSystemService(Context.INPUT_METHOD_SERVICE);
        input.hideSoftInputFromWindow(searchField.getWindowToken(), 0);
        searchField.clearFocus();
        searchField.setText("");
        searchVisible = false;
        searchPanelSurface.animate().cancel();
        if (searchShadow != null) {
            searchShadow.animate().cancel();
            searchShadow.animate().alpha(0f).translationY(-dp(12))
                    .setDuration(220)
                    .setInterpolator(new DecelerateInterpolator())
                    .withEndAction(() -> {
                        searchShadow.setVisibility(View.GONE);
                        searchShadow.setAlpha(1f);
                        searchShadow.setTranslationY(0f);
                    })
                    .start();
        }
        searchPanelSurface.animate().alpha(0f).translationY(-dp(12))
                .setDuration(220)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    searchPanelSurface.setVisibility(View.GONE);
                    searchPanelSurface.setAlpha(1f);
                    searchPanelSurface.setTranslationY(0f);
                })
                .start();
        heading.setVisibility(View.VISIBLE);
        heading.setAlpha(0f);
        heading.setTranslationY(-dp(10));
        heading.animate().cancel();
        heading.animate().alpha(1f).translationY(0f)
                .setDuration(240)
                .setStartDelay(24)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    private void showSearchKeyboard() {
        searchField.postDelayed(() -> {
            if (!searchVisible || isFinishing()) return;
            InputMethodManager input = (InputMethodManager)
                    getSystemService(Context.INPUT_METHOD_SERVICE);
            input.showSoftInput(searchField, InputMethodManager.SHOW_IMPLICIT);
        }, 80);
    }

    private void refreshDirectory() {
        currentDirectory = canonical(currentDirectory);
        final File requestedDirectory = currentDirectory;
        final String query = searchVisible && searchField != null
                ? searchField.getText().toString().trim().toLowerCase(Locale.ROOT) : "";
        final boolean sortNewest = newestFirst;
        final boolean foldersOnly = folderPicker;
        final int generation = ++directoryGeneration;
        pathView.setText(requestedDirectory.getAbsolutePath());
        if (directoryTask != null) directoryTask.cancel(true);
        rows.removeAllViews();
        renderedChecks.clear();
        landscapeColumns = null;
        renderedEntryIndex = 0;
        visibleEntries.clear();
        visibleFileCount = 0;
        selectedVisibleFileCount = 0;

        loadingDirectory = true;
        showEmpty("Đang đọc thư mục...");
        updateSelection();
        final HashSet<String> selectedSnapshot = new HashSet<>(selectedFiles.keySet());
        directoryTask = directoryWorker.submit(() -> {
            ArrayList<FileEntry> result = new ArrayList<>();
            String error = null;
            try {
                if (!requestedDirectory.isDirectory() || !requestedDirectory.canRead()
                        || !isInsideRoot(requestedDirectory)) {
                    error = "Không thể đọc thư mục này. Hãy cấp quyền truy cập bộ nhớ trong Cài đặt.";
                } else {
                    File[] children = requestedDirectory.listFiles();
                    if (children == null) {
                        error = "Không thể liệt kê nội dung thư mục này.";
                    } else {
                        for (File child : children) {
                            if (Thread.currentThread().isInterrupted()) return;
                            File canonicalChild = canonical(child);
                            if (child.isDirectory()) {
                                if (!child.getName().startsWith(".") && child.canRead()
                                        && isInsideRoot(canonicalChild)
                                        && matchesQuery(child.getName(), query)) {
                                    result.add(new FileEntry(canonicalChild));
                                }
                            } else if (!foldersOnly && child.isFile()
                                    && isSupported(child.getName())
                                    && child.canRead() && isInsideRoot(canonicalChild)
                                    && matchesQuery(child.getName(), query)) {
                                result.add(new FileEntry(canonicalChild));
                            }
                        }
                    }
                }
            } catch (SecurityException errorReading) {
                error = "Không thể đọc thư mục này. Hãy kiểm tra quyền truy cập bộ nhớ.";
            }
            if (Thread.currentThread().isInterrupted()) return;
            Collections.sort(result, new Comparator<FileEntry>() {
                @Override public int compare(FileEntry left, FileEntry right) {
                    if (left.directory != right.directory) return left.directory ? -1 : 1;
                    if (sortNewest && left.modified != right.modified) {
                        return left.modified > right.modified ? -1 : 1;
                    }
                    return left.name.compareToIgnoreCase(right.name);
                }
            });
            int files = 0;
            int selected = 0;
            for (FileEntry entry : result) {
                if (entry.directory) continue;
                files++;
                if (selectedSnapshot.contains(entry.path)) selected++;
            }
            final int resultFileCount = files;
            final int resultSelectedCount = selected;
            final String emptyMessage = error != null ? error
                    : query.isEmpty()
                    ? foldersOnly ? "Thư mục này chưa có thư mục con."
                    : "Thư mục này chưa có thư mục con hoặc tệp JAR, ZIP."
                    : "Không tìm thấy tệp khớp với nội dung tìm kiếm.";
            mainHandler.post(() -> {
                if (generation != directoryGeneration || isFinishing() || isDestroyed()) return;
                loadingDirectory = false;
                visibleEntries.clear();
                visibleEntries.addAll(result);
                visibleFileCount = resultFileCount;
                selectedVisibleFileCount = resultSelectedCount;
                if (visibleEntries.isEmpty()) {
                    showEmpty(emptyMessage);
                } else {
                    emptyView.setVisibility(View.GONE);
                    rows.setVisibility(View.VISIBLE);
                    prepareEntryLayout();
                    for (FileEntry entry : visibleEntries) addEntryRow(entry);
                }
                updateSelection();
                if (pendingDirectoryScrollY >= 0) {
                    int restoreY = pendingDirectoryScrollY;
                    pendingDirectoryScrollY = -1;
                    directoryScroll.post(() -> directoryScroll.scrollTo(0, restoreY));
                }
            });
        });
    }

    private void prepareEntryLayout() {
        renderedEntryIndex = 0;
        renderedChecks.clear();
        landscapeColumns = null;
        if (!isLandscape()) return;

        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.HORIZONTAL);
        rows.addView(grid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        landscapeColumns = new LinearLayout[]{new LinearLayout(this), new LinearLayout(this)};
        for (int index = 0; index < landscapeColumns.length; index++) {
            LinearLayout column = landscapeColumns[index];
            column.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams columnParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (index > 0) columnParams.leftMargin = dp(12);
            grid.addView(column, columnParams);
        }
    }

    private boolean isLandscape() {
        return getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
    }

    private boolean matchesQuery(String name, String query) {
        return query.isEmpty() || name.toLowerCase(Locale.ROOT).contains(query);
    }

    private void showEmpty(String message) {
        rows.setVisibility(View.GONE);
        emptyView.setText(AppLocalization.text(this, message));
        emptyView.setVisibility(View.VISIBLE);
    }

    private void addEntryRow(final FileEntry entry) {
        int entryIndex = renderedEntryIndex++;
        renderedChecks.add(null);
        LinearLayout rowContainer = landscapeColumns == null
                ? rows : landscapeColumns[entryIndex % landscapeColumns.length];
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(4), dp(8), dp(4));
        row.setBackground(frostedGlassActive
                ? glassRowBackground() : selectableBackground(0));
        row.setFocusable(true);
        row.setClickable(true);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(60));
        rowContainer.addView(row, rowParams);

        FrameLayout iconSurface = new FrameLayout(this);
        iconSurface.setBackground(frostedGlassActive
                ? rounded(0x2AFFFFFF, 12, 0x44FFFFFF)
                : rounded(COLOR_SURFACE, 12, 0));
        row.addView(iconSurface, new LinearLayout.LayoutParams(dp(42), dp(42)));
        FileGlyph glyph = new FileGlyph(this, entry.directory, entry.name);
        iconSurface.addView(glyph, new FrameLayout.LayoutParams(dp(30), dp(30), Gravity.CENTER));

        TextView name = new TextView(this);
        name.setText(entry.name);
        name.setTextColor(COLOR_TEXT);
        name.setTextSize(15);
        name.setGravity(Gravity.CENTER_VERTICAL);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        nameParams.leftMargin = dp(12);
        row.addView(name, nameParams);

        if (entry.directory) {
            TextView arrow = new TextView(this);
            arrow.setText("›");
            arrow.setTextColor(COLOR_MUTED);
            arrow.setTextSize(26);
            arrow.setGravity(Gravity.CENTER);
            row.addView(arrow, new LinearLayout.LayoutParams(dp(32),
                    ViewGroup.LayoutParams.MATCH_PARENT));
            row.setContentDescription(AppLocalization.text(this, "Mở thư mục " + entry.name));
            row.setOnClickListener(view -> {
                currentDirectory = entry.file;
                refreshDirectory();
            });
        } else {
            CheckBox check = new CheckBox(this);
            check.setButtonTintList(new ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, new int[]{}},
                    new int[]{COLOR_ACCENT, COLOR_CONTROL_MUTED}));
            check.setFocusable(false);
            check.setClickable(false);
            check.setChecked(selectedFiles.containsKey(entry.path));
            renderedChecks.set(entryIndex, check);
            row.addView(check, new LinearLayout.LayoutParams(dp(42),
                    ViewGroup.LayoutParams.MATCH_PARENT));
            row.setContentDescription(AppLocalization.text(this, "Chọn tệp " + entry.name));
            row.setOnClickListener(view -> toggleFile(entry, check));
        }

        View divider = new View(this);
        divider.setBackgroundColor(frostedGlassActive ? GLASS_DIVIDER_COLOR : COLOR_BORDER);
        rowContainer.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
    }

    private void toggleFile(FileEntry entry, CheckBox check) {
        String path = entry.path;
        if (selectedFiles.containsKey(path)) {
            selectedFiles.remove(path);
            if (selectedVisibleFileCount > 0) selectedVisibleFileCount--;
            check.setChecked(false);
        } else {
            selectedFiles.put(path, entry.file);
            selectedVisibleFileCount++;
            check.setChecked(true);
        }
        updateSelection();
    }

    private void toggleVisibleSelection() {
        boolean allSelected = visibleFileCount > 0
                && selectedVisibleFileCount == visibleFileCount;
        for (FileEntry entry : visibleEntries) {
            if (entry.directory) continue;
            String path = entry.path;
            if (allSelected) selectedFiles.remove(path);
            else selectedFiles.put(path, entry.file);
        }
        selectedVisibleFileCount = allSelected ? 0 : visibleFileCount;
        updateSelection();
        updateRenderedChecks();
    }

    private void updateSelection() {
        int count = selectedFiles.size();
        if (folderPicker) {
            selectionCount.setVisibility(View.VISIBLE);
            selectionCount.setText(AppLocalization.text(this,
                    storagePicker ? "Chọn một thư mục để lưu trữ" : "Chọn thư mục để quét"));
            addButton.setText(AppLocalization.text(this,
                    storagePicker ? "Dùng thư mục này" : "Chọn thư mục này"));
            boolean canChoose = !loadingDirectory && currentDirectory.isDirectory()
                    && currentDirectory.canRead();
            addButton.setEnabled(canChoose);
            updateAddButtonAppearance(canChoose);
            backCancelButton.setText(AppLocalization.text(this, "Trở về"));
            backCancelButton.setContentDescription(currentDirectory.equals(storageRoot)
                    ? "Quay lại trang trước" : "Trở về thư mục cha");
            selectAllButton.setEnabled(false);
            return;
        }
        selectionCount.setVisibility(View.VISIBLE);
        addButton.setText(AppLocalization.text(this, "Thêm (" + count + ")"));
        addButton.setEnabled(count > 0);
        updateAddButtonAppearance(count > 0);
        selectionCount.setText(AppLocalization.text(this, count == 0 ? "Chưa chọn tệp nào"
                : "Đã chọn " + count + " tệp"));
        backCancelButton.setText(AppLocalization.text(this, count > 0 ? "Hủy" : "Trở về"));
        backCancelButton.setContentDescription(count > 0
                ? "Hủy chọn và quay lại"
                : currentDirectory.equals(storageRoot)
                ? "Quay lại trang trước" : "Trở về thư mục cha");
        boolean allVisibleSelected = visibleFileCount > 0
                && selectedVisibleFileCount == visibleFileCount;
        selectAllButton.setEnabled(visibleFileCount > 0 && !loadingDirectory);
        selectAllButton.setAlpha(visibleFileCount > 0 && !loadingDirectory ? 1f : 0.45f);
        selectAllButton.setContentDescription(allVisibleSelected
                ? "Bỏ chọn tất cả tệp đang hiển thị" : "Chọn tất cả tệp đang hiển thị");
        selectAllGlyph.setActive(allVisibleSelected);
    }

    private void updateAddButtonAppearance(boolean enabled) {
        float alpha = enabled ? 1f : 0.55f;
        if (addButtonShadowDrawable != null) {
            // Keep the shadow fully visible; fade only the face and label.
            addButtonShadowDrawable.setFaceAlpha(Math.round(alpha * 255));
            addButtonSurface.setAlpha(1f);
            addButton.setAlpha(alpha);
            return;
        }
        // Preserve the existing disabled appearance in frosted-glass mode.
        addButtonSurface.setAlpha(alpha);
    }

    private void updateRenderedChecks() {
        for (int index = 0; index < visibleEntries.size()
                && index < renderedChecks.size(); index++) {
            FileEntry entry = visibleEntries.get(index);
            CheckBox check = renderedChecks.get(index);
            if (!entry.directory && check != null)
                check.setChecked(selectedFiles.containsKey(entry.path));
        }
    }

    private void handleBackCancel() {
        if (!selectedFiles.isEmpty()) {
            finish();
        } else if (!currentDirectory.equals(storageRoot)) {
            goToParent();
        } else {
            finish();
        }
    }

    private void goToParent() {
        if (currentDirectory.equals(storageRoot)) return;
        File parent = currentDirectory.getParentFile();
        if (parent != null && isInsideRoot(parent)) {
            currentDirectory = parent;
            refreshDirectory();
        }
    }

    private void finishWithSelection() {
        if (selectedFiles.isEmpty()) return;
        Intent result = new Intent();
        result.putStringArrayListExtra(EXTRA_SELECTED_FILES,
                new ArrayList<>(selectedFiles.keySet()));
        setResult(RESULT_OK, result);
        finish();
    }

    private void finishWithDirectory() {
        if (!folderPicker || !currentDirectory.isDirectory() || !currentDirectory.canRead()) return;
        Intent result = new Intent();
        result.putExtra(EXTRA_SELECTED_DIRECTORY, currentDirectory.getAbsolutePath());
        setResult(RESULT_OK, result);
        finish();
    }

    @Override public void onBackPressed() {
        if (searchVisible) {
            closeSearch();
            return;
        }
        if (!currentDirectory.equals(storageRoot)) goToParent();
        else super.onBackPressed();
    }

    private boolean isSupported(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.endsWith(".jar") || lower.endsWith(".zip");
    }

    private boolean isInsideRoot(File candidate) {
        if (candidate == null) return false;
        try {
            String rootPath = storageRoot.getCanonicalPath();
            String candidatePath = candidate.getCanonicalPath();
            return candidatePath.equals(rootPath)
                    || candidatePath.startsWith(rootPath + File.separator);
        } catch (IOException error) {
            return false;
        }
    }

    private File canonical(File file) {
        try {
            return file.getCanonicalFile();
        } catch (IOException error) {
            return file.getAbsoluteFile();
        }
    }

    private StateListDrawable selectableBackground(int radius) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused},
                rounded(COLOR_SURFACE_SELECTED, radius, 0));
        states.addState(new int[]{android.R.attr.state_pressed},
                rounded(COLOR_SURFACE_SELECTED, radius, 0));
        states.addState(new int[0], rounded(android.graphics.Color.TRANSPARENT, radius, 0));
        return states;
    }

    private StateListDrawable glassRowBackground() {
        StateListDrawable states = new StateListDrawable();
        int[][] activeStates = {
                {android.R.attr.state_focused},
                {android.R.attr.state_pressed}
        };
        for (int[] state : activeStates) {
            states.addState(state, new ColorDrawable(
                    GlassEffectLevels.ACTIVE_NEUTRAL_OVERLAY_COLOR));
        }
        states.addState(new int[0], new ColorDrawable(Color.TRANSPARENT));
        return states;
    }

    private GradientDrawable rounded(int color, int radiusDp, int strokeColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) drawable.setStroke(dp(1), strokeColor);
        return drawable;
    }

    @Override protected void onDestroy() {
        directoryGeneration++;
        if (directoryTask != null) directoryTask.cancel(true);
        directoryWorker.shutdownNow();
        for (BlurViewFacade controller : blurControllers)
            controller.setBlurAutoUpdate(false);
        blurControllers.clear();
        if (wallpaperView != null) wallpaperView.clear();
        if (wallpaperWorker != null) wallpaperWorker.shutdownNow();
        mainHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override protected void onResume() {
        super.onResume();
        for (BlurViewFacade controller : blurControllers)
            controller.setBlurAutoUpdate(true);
    }

    @Override protected void onPause() {
        for (BlurViewFacade controller : blurControllers)
            controller.setBlurAutoUpdate(false);
        super.onPause();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class FileGlyph extends View {
        private final android.graphics.drawable.Drawable icon;

        FileGlyph(Activity activity, boolean directory, String fileName) {
            super(activity);
            String lower = fileName.toLowerCase(Locale.ROOT);
            boolean zip = lower.endsWith(".zip");
            int iconResource = directory ? R.drawable.google_icon_folder_open
                    : zip ? R.drawable.google_icon_archive
                    : R.drawable.google_icon_insert_drive_file;
            icon = activity.getDrawable(iconResource).mutate();
            icon.setTint(directory ? COLOR_ACCENT
                    : zip ? 0xFFFFC66E : 0xFF6ED6E8);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            icon.setBounds(0, 0, getWidth(), getHeight());
            icon.draw(canvas);
        }
    }
}
