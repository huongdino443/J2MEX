package org.recompile.freej2me.lite;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.RadioButton;
import android.widget.SeekBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import eightbitlab.com.blurview.BlurTarget;
import eightbitlab.com.blurview.BlurView;
import eightbitlab.com.blurview.BlurViewFacade;
import java.io.File;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class GameSettingsActivity extends LocalizedActivity {
    static final String EXTRA_JAR = "game_settings.jar";
    static final String EXTRA_TITLE = "game_settings.title";
    static final String EXTRA_LAUNCH_AFTER_SAVE = "game_settings.launch_after_save";
    private static final int REQUEST_GAMEPAD_EDITOR = 7301;
    private static final int COLOR_BACKGROUND = Color.rgb(14, 24, 38);
    private static final int COLOR_CARD = Color.rgb(19, 30, 44);
    private static final int COLOR_SURFACE = Color.rgb(25, 36, 52);
    private static final int COLOR_BORDER = Color.rgb(61, 74, 94);
    private static final int COLOR_TEXT = Color.rgb(232, 239, 247);
    private static final int COLOR_GLASS_SLIDER_TRACK = 0x3DE8EFF7;
    private static final int COLOR_MUTED = 0x80FFFFFF;
    private static final int COLOR_DISABLED_TEXT = 0x73E8EFF7;
    private static final int COLOR_CONTROL_MUTED = Color.rgb(157, 170, 187);
    private static final int COLOR_ACCENT = Color.rgb(185, 195, 255);
    private static final int VALUE_BUTTON_WIDTH_DP = 150;
    private static final int SELECTED_VALUE_MAX_WIDTH_DP = 160;
    private static final int SETTINGS_ROW_HEIGHT_DP = 52;
    private static final int SETTINGS_ROW_TOP_MARGIN_DP = 2;
    private static final int BACKDROP_DIM_COLOR = 0x1A000000;
    private static final String[] PRESETS = {
            "240 × 320", "320 × 240", "320 × 480", "352 × 416", "360 × 640", "480 × 800"
    };
    private static final int[][] PRESET_SIZES = {
            {240, 320}, {320, 240}, {320, 480}, {352, 416}, {360, 640}, {480, 800}
    };
    private static final String[] POSITIONS = {"Trên", "Giữa", "Dưới"};
    private static final int REQUEST_KEY_MAPPING = 7302;

    private File jar;
    private String gameTitle;
    private boolean launchAfterSave;
    private GameSettings settings;
    private EditText widthInput;
    private EditText heightInput;
    private ScrollView settingsScroll;
    private Switch reserveGamepadSwitch;
    private Switch canvasStretchSwitch;
    private Switch canvasOutlineSwitch;
    private Switch touchEnabledSwitch;
    private Switch gamepadEnabledSwitch;
    private Switch bitmapFontSwitch;
    private TextView filterButton;
    private TextView positionButton;
    private TextView renderResolutionButton;
    private TextView bitmapUpscalingButton;
    private TextView orientationButton;
    private TextView scaleValue;
    private TextView scaleLabel;
    private SeekBar scaleSeekBar;
    private CanvasScaleTrackView scaleTrackView;
    private CanvasScaleThumbView scaleThumbView;
    private LinearLayout positionRow;
    private LinearLayout scaleRow;
    private LinearLayout bitmapUpscalingRow;
    private TextView gamepadLayoutButton;
    private TextView editTemplateButton;
    private TextView deleteTemplateButton;
    private PopupWindow activePopup;
    private View activePopupDim;
    private boolean frostedGlassActive;
    private BlurTarget settingsBackdropTarget;
    private LauncherWallpaperView settingsWallpaperView;
    private ExecutorService wallpaperWorker;
    private final ArrayList<BlurViewFacade> settingsBlurControllers = new ArrayList<>();
    private final Map<View, BlurViewFacade> glassControllerByContent = new IdentityHashMap<>();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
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

        String jarPath = getIntent().getStringExtra(EXTRA_JAR);
        if (jarPath == null || jarPath.isEmpty()) {
            finish();
            return;
        }
        jar = new File(jarPath);
        gameTitle = getIntent().getStringExtra(EXTRA_TITLE);
        if (gameTitle == null || gameTitle.trim().isEmpty()) {
            gameTitle = "Thiết lập game";
        }
        launchAfterSave = getIntent().getBooleanExtra(EXTRA_LAUNCH_AFTER_SAVE, false);
        settings = GameSettings.load(this, jar);
        settings.gamepadLayoutId = GamepadTemplateLibrary.resolveId(
                this, settings.gamepadLayoutId);
        restoreTransientSettings(state);

        FrameLayout screenRoot = new FrameLayout(this);
        if (frostedGlassActive) {
            settingsBackdropTarget = new BlurTarget(this);
            settingsBackdropTarget.setBackgroundColor(Color.TRANSPARENT);
            View background = new View(this);
            background.setBackgroundColor(COLOR_BACKGROUND);
            settingsBackdropTarget.addView(background, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            screenRoot.addView(settingsBackdropTarget, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            if (customWallpaper) {
                wallpaperWorker = Executors.newSingleThreadExecutor();
                settingsWallpaperView = new LauncherWallpaperView(this);
                settingsBackdropTarget.addView(settingsWallpaperView,
                        new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT));
                View dimmer = new View(this);
                dimmer.setBackgroundColor(BACKDROP_DIM_COLOR);
                dimmer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                settingsBackdropTarget.addView(dimmer, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
            }
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(frostedGlassActive ? Color.TRANSPARENT : COLOR_BACKGROUND);
        CutoutSafeArea.install(root, true);
        screenRoot.addView(root, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(16), dp(8), dp(16), dp(4));
        root.addView(toolbar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(60)));

        TextView cancel = actionButton("Hủy", false);
        toolbar.addView(wrapGlassActionButton(cancel, 24),
                new LinearLayout.LayoutParams(dp(82), dp(42)));
        TextView title = new TextView(this);
        MainActivity.setTextWithLiteralDots(title, gameTitle, 1);
        title.setTextColor(COLOR_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setGravity(Gravity.CENTER);
        title.setSingleLine(true);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        titleParams.setMargins(dp(8), 0, dp(8), 0);
        toolbar.addView(title, titleParams);
        TextView save = actionButton(launchAfterSave ? "Bắt đầu" : "Lưu", true);
        toolbar.addView(save, new LinearLayout.LayoutParams(dp(82), dp(42)));
        save.setOnClickListener(view -> saveAndReturn());
        cancel.setOnClickListener(view -> finish());

        settingsScroll = new EdgeFadeScrollView(this);
        settingsScroll.setFillViewport(true);
        settingsScroll.setClipToPadding(false);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(settingsScroll, scrollParams);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(8), dp(20), dp(28));
        settingsScroll.addView(content, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        LinearLayout displayCard = settingsCard(content);
        addSection(displayCard, "Hiển thị");
        addCanvasSizeControls(displayCard);

        LinearLayout orientationRow = addValueRow(displayCard, "Hướng xoay");
        orientationButton = selectedValueButton(orientationLabel(settings.orientationMode));
        orientationRow.addView(orientationButton,
                selectedValueLayoutParams());
        orientationButton.setOnClickListener(view -> showOrientationPicker());
        orientationRow.setOnClickListener(view -> showOrientationPicker());

        reserveGamepadSwitch = addSwitch(displayCard, "Chừa chỗ cho gamepad",
                settings.reserveGamepadArea);
        reserveGamepadSwitch.setContentDescription(
                "Canvas neo phía trên và không chồng lên gamepad");
        reserveGamepadSwitch.setOnCheckedChangeListener((button, checked) ->
                updateCanvasControlAvailability());
        canvasOutlineSwitch = addSwitch(displayCard, "Đường bao",
                settings.canvasOutlineEnabled);
        canvasStretchSwitch = addSwitch(displayCard, "Kéo giãn toàn màn hình",
                settings.canvasStretchToFill);
        canvasStretchSwitch.setContentDescription(AppLocalization.text(this,
                "Kéo giãn Canvas phủ kín vùng hiển thị, không giữ tỷ lệ khung hình."));
        canvasStretchSwitch.setOnCheckedChangeListener((button, checked) ->
                updateCanvasControlAvailability());

        positionRow = addValueRow(displayCard, "Vị trí Canvas");
        positionButton = selectedValueButton(POSITIONS[settings.canvasPosition]);
        positionRow.addView(positionButton, selectedValueLayoutParams());
        positionButton.setOnClickListener(view -> showPositionPicker());
        positionRow.setOnClickListener(view -> showPositionPicker());

        scaleRow = new LinearLayout(this);
        scaleRow.setOrientation(LinearLayout.VERTICAL);
        scaleRow.setClipChildren(false);
        scaleRow.setClipToPadding(false);
        LinearLayout.LayoutParams scaleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(78));
        scaleParams.topMargin = dp(2);
        displayCard.addView(scaleRow, scaleParams);
        LinearLayout scaleHeading = new LinearLayout(this);
        scaleHeading.setGravity(Gravity.CENTER_VERTICAL);
        scaleRow.addView(scaleHeading, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(30)));
        scaleLabel = bodyText("Tỷ lệ Canvas", 15);
        scaleHeading.addView(scaleLabel, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        scaleValue = bodyText(settings.canvasScale + "%", 15);
        scaleValue.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        scaleValue.setPadding(0, 0, dp(4), 0);
        setSelectedValueText(scaleValue, settings.canvasScale + "%");
        scaleValue.setTextColor(COLOR_ACCENT);
        scaleHeading.addView(scaleValue, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT));
        FrameLayout scaleSliderFrame = new FrameLayout(this);
        LinearLayout.LayoutParams seekParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        seekParams.topMargin = dp(-1);
        scaleRow.addView(scaleSliderFrame, seekParams);
        scaleTrackView = new CanvasScaleTrackView(this, dp(8),
                COLOR_ACCENT, frostedGlassActive ? COLOR_GLASS_SLIDER_TRACK : COLOR_BORDER);
        scaleTrackView.setPadding(0, 0, 0, 0);
        scaleTrackView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        scaleSliderFrame.addView(scaleTrackView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        scaleThumbView = new CanvasScaleThumbView(this, dp(8), dp(2),
                0xFFFFFFFF, COLOR_ACCENT);
        scaleThumbView.setPadding(dp(4), 0, dp(4), 0);
        scaleThumbView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        scaleSliderFrame.addView(scaleThumbView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        scaleSeekBar = new SeekBar(this);
        scaleSeekBar.setBackgroundColor(Color.TRANSPARENT);
        scaleSeekBar.setPaddingRelative(dp(4), 0, dp(4), 0);
        scaleSeekBar.setMax(50);
        scaleSeekBar.setProgress(settings.canvasScale - 50);
        float scaleFraction = scaleSeekBar.getProgress() / 50f;
        scaleTrackView.setProgressFraction(scaleFraction);
        scaleThumbView.setProgressFraction(scaleFraction);
        scaleSeekBar.setThumb(getDrawable(R.drawable.canvas_scale_thumb));
        scaleSeekBar.setThumbTintList(ColorStateList.valueOf(Color.TRANSPARENT));
        scaleSeekBar.setProgressDrawable(new ColorDrawable(Color.TRANSPARENT));
        scaleSliderFrame.addView(scaleSeekBar, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        scaleSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                setSelectedValueText(scaleValue, (progress + 50) + "%");
                float fraction = progress / (float) seekBar.getMax();
                scaleTrackView.setProgressFraction(fraction);
                scaleThumbView.setProgressFraction(fraction);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });

        LinearLayout renderCard = settingsCard(content);
        addSection(renderCard, "Kết xuất");

        LinearLayout renderResolutionRow = addValueRow(renderCard, "Độ phân giải tăng cường");
        renderResolutionButton = selectedValueButton(
                AppLocalization.text(this, renderResolutionLabel(settings.renderResolutionMode)));
        renderResolutionRow.addView(renderResolutionButton, selectedValueLayoutParams());
        renderResolutionButton.setOnClickListener(view -> showRenderResolutionPicker());
        renderResolutionRow.setOnClickListener(view -> showRenderResolutionPicker());

        bitmapUpscalingRow = addValueRow(renderCard, "Đồ hoạ 2D nâng cao");
        bitmapUpscalingButton = selectedValueButton(
                AppLocalization.text(this, bitmapUpscalingLabel(settings.bitmapUpscalingMode)));
        bitmapUpscalingRow.addView(bitmapUpscalingButton, selectedValueLayoutParams());
        bitmapUpscalingButton.setOnClickListener(view -> showBitmapUpscalingPicker());
        bitmapUpscalingRow.setOnClickListener(view -> showBitmapUpscalingPicker());
        updateBitmapUpscalingAvailability();

        LinearLayout filterRow = addValueRow(renderCard, "Bộ lọc");
        filterButton = selectedValueButton(
                AppLocalization.text(this, filterModeLabel(settings.filterMode)));
        filterRow.addView(filterButton, selectedValueLayoutParams());
        filterButton.setOnClickListener(view -> showFilterPicker());
        filterRow.setOnClickListener(view -> showFilterPicker());
        bitmapFontSwitch = addSwitch(renderCard, "Font chữ bitmap",
                settings.bitmapFontEnabled);

        LinearLayout gamepadCard = settingsCard(content);
        addSection(gamepadCard, "Điều khiển");
        touchEnabledSwitch = addSwitch(gamepadCard, "Chế độ cảm ứng",
                settings.touchEnabled);
        touchEnabledSwitch.setContentDescription(
                "Bật để game nhận và nhận diện sự kiện chạm; không điều khiển việc hiện gamepad ảo.");
        gamepadEnabledSwitch = addSwitch(gamepadCard, "Hiển thị gamepad ảo",
                settings.gamepadEnabled);
        gamepadEnabledSwitch.setContentDescription(
                "Chỉ điều khiển việc hiện gamepad ảo, độc lập với chế độ cảm ứng của game.");
        LinearLayout layoutRow = addValueRow(gamepadCard, "Bố cục");
        gamepadLayoutButton = selectedValueButton(
                GamepadTemplateLibrary.get(this, settings.gamepadLayoutId).name);
        layoutRow.addView(gamepadLayoutButton,
                selectedValueLayoutParams());
        gamepadLayoutButton.setOnClickListener(view -> showGamepadLayoutPicker());
        layoutRow.setOnClickListener(view -> showGamepadLayoutPicker());

        LinearLayout templateActions = new LinearLayout(this);
        templateActions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        actionsParams.topMargin = dp(4);
        gamepadCard.addView(templateActions, actionsParams);
        TextView createTemplateButton = actionButton("Tạo mẫu", false);
        templateActions.addView(wrapGlassActionButton(createTemplateButton, 24),
                new LinearLayout.LayoutParams(0, dp(42), 1f));
        editTemplateButton = actionButton("Sửa", false);
        LinearLayout.LayoutParams editParams = new LinearLayout.LayoutParams(0, dp(42), .75f);
        editParams.setMargins(dp(6), 0, dp(6), 0);
        templateActions.addView(wrapGlassActionButton(editTemplateButton, 24), editParams);
        deleteTemplateButton = actionButton("Xóa", false);
        templateActions.addView(wrapGlassActionButton(deleteTemplateButton, 24),
                new LinearLayout.LayoutParams(0, dp(42), .75f));
        createTemplateButton.setOnClickListener(view -> openGamepadEditor(null));
        editTemplateButton.setOnClickListener(view -> chooseCustomTemplate(false));
        deleteTemplateButton.setOnClickListener(view -> chooseCustomTemplate(true));
        addKeyMappingRow(gamepadCard);
        updateTemplateActions();
        updateCanvasControlAvailability();

        if (state != null) {
            widthInput.setText(state.getString("game_settings.width_input",
                    widthInput.getText().toString()));
            heightInput.setText(state.getString("game_settings.height_input",
                    heightInput.getText().toString()));
        }
        setContentView(screenRoot);
        if (customWallpaper && settingsWallpaperView != null && wallpaperWorker != null) {
            Uri wallpaperUri = Uri.parse(selectedWallpaper);
            settingsWallpaperView.load(wallpaperUri, wallpaperWorker,
                    new LauncherWallpaperView.LoadCallback() {
                        @Override public void onLoaded() { }

                        @Override public void onFailed(Exception error) {
                            android.util.Log.e("GameSettingsActivity",
                                    "Could not load selected launcher wallpaper.", error);
                        }
                    });
        }
        if (state != null) {
            int scrollY = Math.max(0, state.getInt("game_settings.scroll_y", 0));
            settingsScroll.post(() -> settingsScroll.scrollTo(0, scrollY));
        }
    }

    private void restoreTransientSettings(Bundle state) {
        if (state == null) return;
        settings.canvasPosition = Math.max(0, Math.min(POSITIONS.length - 1,
                state.getInt("game_settings.canvas_position", settings.canvasPosition)));
        settings.orientationMode = Math.max(GameSettings.ORIENTATION_SYSTEM,
                Math.min(GameSettings.ORIENTATION_LANDSCAPE,
                        state.getInt("game_settings.orientation_mode",
                                settings.orientationMode)));
        settings.canvasScale = Math.max(50, Math.min(100,
                state.getInt("game_settings.canvas_scale", settings.canvasScale)));
        settings.renderResolutionMode = Math.max(GameSettings.RENDER_RESOLUTION_AUTO,
                Math.min(GameSettings.RENDER_RESOLUTION_4X,
                        state.getInt("game_settings.render_resolution_mode",
                                settings.renderResolutionMode)));
        settings.bitmapUpscalingMode = Math.max(GameSettings.BITMAP_UPSCALING_NEAREST,
                Math.min(GameSettings.BITMAP_UPSCALING_XBR_LV3,
                        state.getInt("game_settings.bitmap_upscaling_mode",
                                settings.bitmapUpscalingMode)));
        settings.reserveGamepadArea = state.getBoolean(
                "game_settings.reserve_gamepad", settings.reserveGamepadArea);
        settings.canvasOutlineEnabled = state.getBoolean(
                "game_settings.canvas_outline", settings.canvasOutlineEnabled);
        settings.canvasStretchToFill = state.getBoolean(
                "game_settings.canvas_stretch_to_fill", settings.canvasStretchToFill);
        settings.touchEnabled = state.getBoolean(
                "game_settings.touch_enabled", settings.touchEnabled);
        settings.gamepadEnabled = state.getBoolean(
                "game_settings.gamepad_enabled", settings.gamepadEnabled);
        settings.bitmapFontEnabled = state.getBoolean(
                "game_settings.bitmap_font_enabled", settings.bitmapFontEnabled);
        settings.filterMode = Math.max(GameSettings.FILTER_NONE,
                Math.min(GameSettings.FILTER_LCD,
                        state.getInt("game_settings.filter_mode", settings.filterMode)));
        settings.physicalKeyMappings = state.getString(
                "game_settings.physical_key_mappings", settings.physicalKeyMappings);
        String layoutId = state.getString("game_settings.layout_id");
        if (layoutId != null)
            settings.gamepadLayoutId = GamepadTemplateLibrary.resolveId(this, layoutId);
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (settings == null) return;
        outState.putString("game_settings.width_input", widthInput == null
                ? Integer.toString(settings.canvasWidth) : widthInput.getText().toString());
        outState.putString("game_settings.height_input", heightInput == null
                ? Integer.toString(settings.canvasHeight) : heightInput.getText().toString());
        outState.putInt("game_settings.canvas_position", settings.canvasPosition);
        outState.putInt("game_settings.orientation_mode", settings.orientationMode);
        outState.putInt("game_settings.canvas_scale", scaleSeekBar == null
                ? settings.canvasScale : scaleSeekBar.getProgress() + 50);
        outState.putInt("game_settings.render_resolution_mode",
                settings.renderResolutionMode);
        outState.putInt("game_settings.bitmap_upscaling_mode",
                settings.bitmapUpscalingMode);
        outState.putBoolean("game_settings.reserve_gamepad", reserveGamepadSwitch == null
                ? settings.reserveGamepadArea : reserveGamepadSwitch.isChecked());
        outState.putBoolean("game_settings.canvas_outline", canvasOutlineSwitch == null
                ? settings.canvasOutlineEnabled : canvasOutlineSwitch.isChecked());
        outState.putBoolean("game_settings.canvas_stretch_to_fill",
                canvasStretchSwitch == null
                        ? settings.canvasStretchToFill : canvasStretchSwitch.isChecked());
        outState.putBoolean("game_settings.touch_enabled", touchEnabledSwitch == null
                ? settings.touchEnabled : touchEnabledSwitch.isChecked());
        outState.putBoolean("game_settings.gamepad_enabled", gamepadEnabledSwitch == null
                ? settings.gamepadEnabled : gamepadEnabledSwitch.isChecked());
        outState.putBoolean("game_settings.bitmap_font_enabled", bitmapFontSwitch == null
                ? settings.bitmapFontEnabled : bitmapFontSwitch.isChecked());
        outState.putInt("game_settings.filter_mode", settings.filterMode);
        outState.putString("game_settings.physical_key_mappings",
                settings.physicalKeyMappings);
        outState.putString("game_settings.layout_id", settings.gamepadLayoutId);
        outState.putInt("game_settings.scroll_y",
                settingsScroll == null ? 0 : settingsScroll.getScrollY());
    }

    private void addCanvasSizeControls(LinearLayout content) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(SETTINGS_ROW_HEIGHT_DP));
        rowParams.topMargin = dp(8);
        content.addView(row, rowParams);

        widthInput = dimensionInput(settings.canvasWidth);
        row.addView(wrapGlassInput(widthInput, 12),
                new LinearLayout.LayoutParams(0, dp(44), 1f));

        ImageButton swap = iconButton(R.drawable.ic_swap_dimensions,
                "Đổi chiều rộng và chiều cao");
        LinearLayout.LayoutParams swapParams = new LinearLayout.LayoutParams(dp(40), dp(44));
        swapParams.setMargins(dp(8), 0, dp(8), 0);
        row.addView(swap, swapParams);
        swap.setOnClickListener(view -> {
            String width = widthInput.getText().toString();
            widthInput.setText(heightInput.getText().toString());
            heightInput.setText(width);
        });

        heightInput = dimensionInput(settings.canvasHeight);
        row.addView(wrapGlassInput(heightInput, 12),
                new LinearLayout.LayoutParams(0, dp(44), 1f));

        ImageButton preset = iconButton(R.drawable.ic_canvas_presets, "Chọn preset canvas");
        LinearLayout.LayoutParams presetParams = new LinearLayout.LayoutParams(dp(40), dp(44));
        presetParams.leftMargin = dp(8);
        row.addView(preset, presetParams);
        preset.setOnClickListener(view -> showPresetPicker());
    }

    private ImageButton iconButton(int drawable, String description) {
        ImageButton button = new ImageButton(this);
        button.setImageResource(drawable);
        button.setImageTintList(ColorStateList.valueOf(COLOR_TEXT));
        button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        button.setPadding(0, dp(10), 0, dp(10));
        button.setBackgroundColor(Color.TRANSPARENT);
        button.setElevation(0f);
        button.setContentDescription(AppLocalization.text(this, description));
        button.setClickable(true);
        button.setFocusable(true);
        return button;
    }

    private EditText dimensionInput(int value) {
        EditText input = new EditText(this);
        input.setText(Integer.toString(value));
        input.setTextColor(COLOR_TEXT);
        input.setHintTextColor(COLOR_MUTED);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        input.setGravity(Gravity.CENTER);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        input.setPadding(dp(8), 0, dp(8), 0);
        input.setBackground(frostedGlassActive && settingsBackdropTarget != null
                ? glassInputOutline(12)
                : round(COLOR_SURFACE, 12, COLOR_BORDER));
        return input;
    }

    private View wrapGlassInput(EditText input, int cornerRadius) {
        if (!frostedGlassActive || settingsBackdropTarget == null) return input;
        FrameLayout surface = new FrameLayout(this);
        surface.setBackground(round(Color.TRANSPARENT, cornerRadius, Color.TRANSPARENT));
        surface.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        surface.setClipToOutline(true);
        surface.setElevation(dp(7));

        BlurView glass = new BlurView(this);
        glass.setBackground(round(Color.TRANSPARENT, cornerRadius, 0));
        glass.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        glass.setClipToOutline(true);
        glass.setClickable(false);
        glass.setFocusable(false);
        glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        BlurViewFacade controller = glass.setupWith(settingsBackdropTarget)
                .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                .setBlurRadius(GlassEffectLevels.blurRadius(GlassEffectLevels.LEVEL_2))
                .setOverlayColor(GlassEffectLevels.overlayColor(GlassEffectLevels.LEVEL_2))
                .setBlurAutoUpdate(true);
        settingsBlurControllers.add(controller);
        surface.addView(glass, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        surface.addView(input, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return surface;
    }

    private View wrapGlassActionButton(View button, int cornerRadius) {
        if (!frostedGlassActive || settingsBackdropTarget == null) return button;
        button.setBackground(glassControlOutline(cornerRadius));
        button.setElevation(0);
        return createGlassSurface(button, cornerRadius, GlassEffectLevels.LEVEL_2, 4);
    }

    private FrameLayout createGlassSurface(View content, int cornerRadius,
            int glassLevel, float elevationDp) {
        FrameLayout surface = new FrameLayout(this);
        surface.setBackground(round(Color.TRANSPARENT, cornerRadius, Color.TRANSPARENT));
        surface.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        surface.setClipToOutline(true);
        surface.setElevation(dp(elevationDp));

        BlurView glass = new BlurView(this);
        glass.setBackground(round(Color.TRANSPARENT, cornerRadius, 0));
        glass.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        glass.setClipToOutline(true);
        glass.setClickable(false);
        glass.setFocusable(false);
        glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        BlurViewFacade controller = glass.setupWith(settingsBackdropTarget)
                .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                .setBlurRadius(GlassEffectLevels.blurRadius(glassLevel))
                .setOverlayColor(GlassEffectLevels.overlayColor(glassLevel))
                .setBlurAutoUpdate(true);
        settingsBlurControllers.add(controller);
        glassControllerByContent.put(content, controller);
        surface.addView(glass, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        surface.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return surface;
    }

    private StateListDrawable glassInputOutline(int cornerRadius) {
        StateListDrawable backgrounds = new StateListDrawable();
        backgrounds.addState(new int[]{android.R.attr.state_focused},
                round(Color.TRANSPARENT, cornerRadius, COLOR_ACCENT));
        backgrounds.addState(new int[]{android.R.attr.state_pressed},
                new GlassEdgeDrawable(dp(cornerRadius), dp(1.1f)));
        backgrounds.addState(new int[0],
                new GlassEdgeDrawable(dp(cornerRadius), dp(1.1f)));
        return backgrounds;
    }

    private StateListDrawable glassControlOutline(int cornerRadius) {
        StateListDrawable backgrounds = new StateListDrawable();
        backgrounds.addState(new int[]{-android.R.attr.state_enabled},
                new GlassEdgeDrawable(dp(cornerRadius), dp(1.1f)));
        backgrounds.addState(new int[]{android.R.attr.state_focused},
                round(Color.TRANSPARENT, cornerRadius, COLOR_ACCENT));
        backgrounds.addState(new int[]{android.R.attr.state_pressed},
                new GlassEdgeDrawable(dp(cornerRadius), dp(1.1f)));
        backgrounds.addState(new int[0],
                new GlassEdgeDrawable(dp(cornerRadius), dp(1.1f)));
        return backgrounds;
    }

    private Switch addSwitch(LinearLayout parent, String label, boolean checked) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(SETTINGS_ROW_HEIGHT_DP));
        rowParams.topMargin = dp(SETTINGS_ROW_TOP_MARGIN_DP);
        parent.addView(row, rowParams);

        TextView labelView = bodyText(label, 15);
        labelView.setSingleLine(true);
        labelView.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(labelView, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        Switch control = new Switch(this);
        control.setId(View.generateViewId());
        control.setContentDescription(AppLocalization.text(this, label));
        control.setChecked(checked);
        control.setPadding(0, 0, 0, 0);
        control.setThumbTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{COLOR_ACCENT, COLOR_CONTROL_MUTED}));
        control.setTrackTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{0xFF5368D8, 0xFF46505D}));
        labelView.setLabelFor(control.getId());
        LinearLayout.LayoutParams switchParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(48));
        row.addView(control, switchParams);
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(view -> control.toggle());
        return control;
    }

    private LinearLayout addValueRow(LinearLayout parent, String label) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(SETTINGS_ROW_HEIGHT_DP));
        params.topMargin = dp(SETTINGS_ROW_TOP_MARGIN_DP);
        parent.addView(row, params);
        TextView text = bodyText(label, 15);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(text, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private void addSection(LinearLayout content, String label) {
        TextView section = bodyText(label, 12);
        section.setTextColor(COLOR_ACCENT);
        section.setTypeface(Typeface.MONOSPACE);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = content.getChildCount() == 0 ? 0 : dp(12);
        content.addView(section, params);
    }

    private LinearLayout settingsCard(LinearLayout parent) {
        FrameLayout surface = new FrameLayout(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(10);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        if (frostedGlassActive && settingsBackdropTarget != null) {
            surface.setBackground(round(Color.TRANSPARENT, 18, Color.TRANSPARENT));
            surface.setClipToOutline(true);
            surface.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            surface.setElevation(dp(4));
            card.setBackgroundColor(Color.TRANSPARENT);

            BlurView glass = new BlurView(this);
            glass.setBackground(round(Color.TRANSPARENT, 18, 0));
            glass.setClipToOutline(true);
            glass.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            glass.setClickable(false);
            glass.setFocusable(false);
            glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            BlurViewFacade controller = glass.setupWith(settingsBackdropTarget)
                    .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                    .setBlurRadius(GlassEffectLevels.blurRadius(GlassEffectLevels.MORE_CARDS))
                    .setOverlayColor(GlassEffectLevels.overlayColor(GlassEffectLevels.MORE_CARDS))
                    .setBlurAutoUpdate(true);
            settingsBlurControllers.add(controller);
            surface.addView(glass, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            card.setBackground(round(COLOR_CARD, 18, COLOR_BORDER));
        }
        surface.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        parent.addView(surface, params);
        return card;
    }

    private TextView bodyText(String text, int sizeSp) {
        TextView view = new TextView(this);
        view.setText(AppLocalization.text(this, text));
        view.setTextColor(COLOR_TEXT);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        view.setLineSpacing(dp(2), 1f);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private TextView valueButton(String label) {
        TextView button = bodyText(label, 15);
        button.setGravity(Gravity.CENTER);
        button.setBackground(round(COLOR_SURFACE, 12, COLOR_BORDER));
        button.setClickable(true);
        button.setFocusable(true);
        return button;
    }

    private TextView plainValueButton(String label) {
        TextView button = bodyText(label, 15);
        button.setTextColor(COLOR_ACCENT);
        button.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        button.setPadding(0, 0, dp(4), 0);
        button.setClickable(true);
        button.setFocusable(true);
        return button;
    }

    private TextView selectedValueButton(String label) {
        TextView button = plainValueButton(label);
        setSelectedValueText(button, label);
        button.setSingleLine(true);
        button.setEllipsize(TextUtils.TruncateAt.END);
        button.setMinWidth(dp(56));
        button.setMaxWidth(dp(SELECTED_VALUE_MAX_WIDTH_DP));
        return button;
    }

    private void setSelectedValueText(TextView view, String text) {
        view.setText(text);
        setSelectedValueTypeface(view);
    }

    private void setSelectedValueTypeface(TextView view) {
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
    }

    private LinearLayout.LayoutParams selectedValueLayoutParams() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
    }

    private TextView actionButton(String label, boolean primary) {
        TextView button = bodyText(label, 14);
        button.setGravity(Gravity.CENTER);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setTextColor(primary ? COLOR_BACKGROUND : COLOR_TEXT);
        button.setBackground(round(primary ? COLOR_ACCENT : COLOR_SURFACE, 24,
                primary ? COLOR_ACCENT : COLOR_BORDER));
        button.setClickable(true);
        button.setFocusable(true);
        if ("Lưu".equals(label)) {
            button.setElevation(0f);
            button.setStateListAnimator(null);
        } else if (frostedGlassActive) {
            button.setElevation(dp(primary ? 5 : 4));
        }
        return button;
    }

    private void showPresetPicker() {
        showChoicePopup("Preset canvas", PRESETS, selectedCanvasPresetIndex(), index -> {
            widthInput.setText(Integer.toString(PRESET_SIZES[index][0]));
            heightInput.setText(Integer.toString(PRESET_SIZES[index][1]));
        });
    }

    private int selectedCanvasPresetIndex() {
        if (widthInput == null || heightInput == null) return -1;
        try {
            int width = Integer.parseInt(widthInput.getText().toString().trim());
            int height = Integer.parseInt(heightInput.getText().toString().trim());
            for (int index = 0; index < PRESET_SIZES.length; index++) {
                if (PRESET_SIZES[index][0] == width && PRESET_SIZES[index][1] == height)
                    return index;
            }
        } catch (NumberFormatException ignored) { }
        return -1;
    }

    private void showGamepadLayoutPicker() {
        java.util.List<GamepadTemplate> templates = GamepadTemplateLibrary.all(this);
        String[] labels = new String[templates.size()];
        for (int index = 0; index < templates.size(); index++) {
            GamepadTemplate template = templates.get(index);
            labels[index] = template.name;
        }
        int selectedIndex = -1;
        for (int index = 0; index < templates.size(); index++) {
            if (templates.get(index).id.equals(settings.gamepadLayoutId)) {
                selectedIndex = index;
                break;
            }
        }
        showChoicePopup("Bố cục gamepad", labels, selectedIndex, index -> {
            settings.gamepadLayoutId = templates.get(index).id;
            setSelectedValueText(gamepadLayoutButton,
                    AppLocalization.text(this, templates.get(index).name));
            updateTemplateActions();
        });
    }

    private void chooseCustomTemplate(boolean delete) {
        java.util.List<GamepadTemplate> templates = GamepadTemplateLibrary.custom(this);
        if (templates.isEmpty()) {
            Toast.makeText(this, AppLocalization.text(this, delete
                    ? "Chưa có mẫu tùy chỉnh để xóa."
                    : "Chưa có mẫu tùy chỉnh để sửa."), Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[templates.size()];
        for (int index = 0; index < templates.size(); index++)
            labels[index] = templates.get(index).name;
        showChoicePopup(delete ? "Chọn mẫu cần xóa" : "Chọn mẫu cần sửa",
                labels, -1, index -> {
                    GamepadTemplate selected = templates.get(index);
                    if (delete) confirmDeleteTemplate(selected);
                    else openGamepadEditor(selected.id);
                });
    }

    private void confirmDeleteTemplate(GamepadTemplate template) {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(18), dp(20), dp(16));
        content.setBackground(round(COLOR_SURFACE, 24, COLOR_BORDER));
        TextView title = bodyText("Xóa mẫu gamepad?", 19);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        content.addView(title);
        TextView message = bodyText("“" + template.name
                + "” sẽ bị xóa. Game đang dùng mẫu này sẽ chuyển về Mẫu 1.", 15);
        message.setTextColor(COLOR_MUTED);
        LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(-1, -2);
        messageParams.topMargin = dp(10);
        content.addView(message, messageParams);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams buttonsParams = new LinearLayout.LayoutParams(-1, dp(52));
        buttonsParams.topMargin = dp(18);
        content.addView(buttons, buttonsParams);
        TextView cancel = actionButton("Hủy", false);
        LinearLayout.LayoutParams cancelParams = new LinearLayout.LayoutParams(0, dp(44), 1f);
        buttons.addView(wrapGlassActionButton(cancel, 24), cancelParams);
        TextView remove = actionButton("Xóa", true);
        LinearLayout.LayoutParams removeParams = new LinearLayout.LayoutParams(0, dp(44), 1f);
        removeParams.leftMargin = dp(10);
        buttons.addView(remove, removeParams);
        PopupWindow popup = showPopup(content);
        remove.setOnClickListener(view -> {
            try {
                GamepadTemplateLibrary.delete(this, template.id);
                if (template.id.equals(settings.gamepadLayoutId))
                    settings.gamepadLayoutId = "builtin:0";
                setSelectedValueText(gamepadLayoutButton,
                        GamepadTemplateLibrary.get(this, settings.gamepadLayoutId).name);
                updateTemplateActions();
                popup.dismiss();
            } catch (Exception error) {
                Toast.makeText(this, AppLocalization.text(this, error.getMessage() == null
                        ? "Không thể xóa mẫu gamepad." : error.getMessage()),
                        Toast.LENGTH_LONG).show();
            }
        });
        cancel.setOnClickListener(view -> popup.dismiss());
    }

    private void openGamepadEditor(String templateId) {
        Intent intent = new Intent(this, GamepadEditorActivity.class);
        if (templateId == null) {
            intent.putExtra(GamepadEditorActivity.EXTRA_SOURCE_ID, settings.gamepadLayoutId);
        } else {
            intent.putExtra(GamepadEditorActivity.EXTRA_TEMPLATE_ID, templateId);
        }
        startActivityForResult(intent, REQUEST_GAMEPAD_EDITOR);
    }

    private void addKeyMappingRow(LinearLayout parent) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        rowParams.topMargin = dp(2);
        parent.addView(row, rowParams);

        TextView title = bodyText("Ánh xạ phím", 15);
        row.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        TextView editMapping = plainValueButton("Tùy chỉnh");
        setSelectedValueTypeface(editMapping);
        row.addView(editMapping, new LinearLayout.LayoutParams(
                dp(VALUE_BUTTON_WIDTH_DP), LinearLayout.LayoutParams.MATCH_PARENT));
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(view -> openKeyMappingEditor());
        editMapping.setOnClickListener(view -> openKeyMappingEditor());
    }

    private void openKeyMappingEditor() {
        Intent intent = new Intent(this, KeyMappingActivity.class);
        intent.putExtra(KeyMappingActivity.EXTRA_MAPPING, settings.physicalKeyMappings);
        startActivityForResult(intent, REQUEST_KEY_MAPPING);
    }

    private void updateTemplateActions() {
        if (editTemplateButton == null || deleteTemplateButton == null) return;
        boolean editable = !GamepadTemplateLibrary.custom(this).isEmpty();
        editTemplateButton.setEnabled(editable);
        deleteTemplateButton.setEnabled(editable);
        if (frostedGlassActive && settingsBackdropTarget != null) {
            editTemplateButton.setAlpha(1f);
            editTemplateButton.setTextColor(
                    editable ? COLOR_TEXT : COLOR_DISABLED_TEXT);
            deleteTemplateButton.setAlpha(1f);
            deleteTemplateButton.setTextColor(
                    editable ? COLOR_TEXT : COLOR_DISABLED_TEXT);
            setGlassSurfaceLevel(editTemplateButton,
                    editable ? GlassEffectLevels.LEVEL_2 : GlassEffectLevels.LEVEL_1);
            setGlassSurfaceLevel(deleteTemplateButton,
                    editable ? GlassEffectLevels.LEVEL_2 : GlassEffectLevels.LEVEL_1);
        } else {
            editTemplateButton.setTextColor(COLOR_TEXT);
            editTemplateButton.setAlpha(editable ? 1f : .45f);
            deleteTemplateButton.setTextColor(COLOR_TEXT);
            deleteTemplateButton.setAlpha(editable ? 1f : .45f);
        }
    }

    private void setGlassSurfaceLevel(View content, int level) {
        BlurViewFacade controller = glassControllerByContent.get(content);
        if (controller == null) return;
        controller.setBlurRadius(GlassEffectLevels.blurRadius(level));
        controller.setOverlayColor(GlassEffectLevels.overlayColor(level));
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_KEY_MAPPING) {
            if (resultCode == RESULT_OK && data != null) {
                settings.physicalKeyMappings = data.getStringExtra(
                        KeyMappingActivity.EXTRA_RESULT);
                if (settings.physicalKeyMappings == null) settings.physicalKeyMappings = "";
            }
            return;
        }
        if (requestCode != REQUEST_GAMEPAD_EDITOR || resultCode != RESULT_OK || data == null)
            return;
        String id = data.getStringExtra(GamepadEditorActivity.EXTRA_RESULT_ID);
        if (id == null) return;
        settings.gamepadLayoutId = GamepadTemplateLibrary.resolveId(this, id);
        setSelectedValueText(gamepadLayoutButton,
                GamepadTemplateLibrary.get(this, settings.gamepadLayoutId).name);
        updateTemplateActions();
    }

    private void showPositionPicker() {
        showChoicePopup("Vị trí Canvas", POSITIONS, settings.canvasPosition, index -> {
            settings.canvasPosition = index;
            setSelectedValueText(positionButton,
                    AppLocalization.text(this, POSITIONS[index]));
        });
    }

    private void showFilterPicker() {
        String[] modes = {"Không dùng", "CRT Grid", "LCD"};
        showChoicePopup("Bộ lọc", modes, settings.filterMode, index -> {
            settings.filterMode = index;
            setSelectedValueText(filterButton,
                    AppLocalization.text(this, modes[index]));
        });
    }

    private void showBitmapUpscalingPicker() {
        if (bitmapUpscalingRow == null || !bitmapUpscalingRow.isEnabled()) return;
        String[] modes = {"Mặc định", "Song tuyến tính", "MMPX", "xBR Lv3"};
        showChoicePopup("Đồ hoạ 2D nâng cao", modes, settings.bitmapUpscalingMode, index -> {
            settings.bitmapUpscalingMode = index;
            setSelectedValueText(bitmapUpscalingButton,
                    AppLocalization.text(this, modes[index]));
        });
    }

    private void showRenderResolutionPicker() {
        String[] modes = {"Không", "2×", "3×", "4×", "Tự động"};
        showChoicePopup("Độ phân giải tăng cường", modes,
                renderResolutionChoiceIndex(settings.renderResolutionMode), index -> {
            int[] values = {
                GameSettings.RENDER_RESOLUTION_DEFAULT,
                GameSettings.RENDER_RESOLUTION_2X,
                GameSettings.RENDER_RESOLUTION_3X,
                GameSettings.RENDER_RESOLUTION_4X,
                GameSettings.RENDER_RESOLUTION_AUTO
            };
            settings.renderResolutionMode = values[index];
            setSelectedValueText(renderResolutionButton,
                    AppLocalization.text(this, modes[index]));
            updateBitmapUpscalingAvailability();
        });
    }

    private void updateBitmapUpscalingAvailability() {
        if (bitmapUpscalingRow == null || bitmapUpscalingButton == null) return;
        boolean enabled = settings.renderResolutionMode != GameSettings.RENDER_RESOLUTION_DEFAULT;
        bitmapUpscalingRow.setEnabled(enabled);
        bitmapUpscalingButton.setEnabled(enabled);
        bitmapUpscalingRow.setAlpha(enabled ? 1f : 0.45f);
    }

    private String bitmapUpscalingLabel(int mode) {
        switch (mode) {
            case GameSettings.BITMAP_UPSCALING_BILINEAR: return "Song tuyến tính";
            case GameSettings.BITMAP_UPSCALING_MMPX: return "MMPX";
            case GameSettings.BITMAP_UPSCALING_XBR_LV3: return "xBR Lv3";
            default: return "Mặc định";
        }
    }

    private int renderResolutionChoiceIndex(int mode) {
        switch (mode) {
            case GameSettings.RENDER_RESOLUTION_2X: return 1;
            case GameSettings.RENDER_RESOLUTION_3X: return 2;
            case GameSettings.RENDER_RESOLUTION_4X: return 3;
            case GameSettings.RENDER_RESOLUTION_AUTO: return 4;
            default: return 0;
        }
    }

    private String renderResolutionLabel(int mode) {
        switch (mode) {
            case GameSettings.RENDER_RESOLUTION_2X: return "2×";
            case GameSettings.RENDER_RESOLUTION_3X: return "3×";
            case GameSettings.RENDER_RESOLUTION_4X: return "4×";
            case GameSettings.RENDER_RESOLUTION_AUTO: return "Tự động";
            default: return "Không";
        }
    }

    private void showOrientationPicker() {
        String[] modes = {"Theo hệ thống", "Dọc", "Ngang"};
        showChoicePopup("Hướng xoay", modes, settings.orientationMode, index -> {
            settings.orientationMode = index;
            setSelectedValueText(orientationButton,
                    AppLocalization.text(this, modes[index]));
        });
    }

    private String orientationLabel(int mode) {
        switch (mode) {
            case GameSettings.ORIENTATION_PORTRAIT: return "Dọc";
            case GameSettings.ORIENTATION_LANDSCAPE: return "Ngang";
            default: return "Theo hệ thống";
        }
    }

    private String filterModeLabel(int mode) {
        switch (mode) {
            case GameSettings.FILTER_NONE: return "Không dùng";
            case GameSettings.FILTER_LCD: return "LCD";
            default: return "CRT Grid";
        }
    }

    private interface ChoiceListener {
        void onSelected(int index);
    }

    private void showChoicePopup(String title, String[] choices, int selectedIndex,
            ChoiceListener listener) {
        String translatedTitle = AppLocalization.text(this, title);
        String[] translatedChoices = AppLocalization.texts(this, choices);
        LinearLayout panel = popupPanel(translatedTitle);
        int rowHeight = dp(AppPopupDimensions.CHOICE_ROW_HEIGHT_DP);
        int rowGap = dp(AppPopupDimensions.SPACE_1_DP);
        int maxListHeight = Math.max(dp(140),
                Math.round(getResources().getDisplayMetrics().heightPixels * 0.62f));
        int contentHeight = rowHeight * choices.length
                + rowGap * Math.max(0, choices.length - 1);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        final PopupWindow[] popupRef = new PopupWindow[1];
        for (int index = 0; index < translatedChoices.length; index++) {
            final int choiceIndex = index;
            RadioButton option = new RadioButton(this);
            option.setText(translatedChoices[index]);
            boolean selected = index == selectedIndex;
            option.setTextColor(COLOR_TEXT);
            option.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            option.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            option.setGravity(Gravity.CENTER_VERTICAL);
            option.setSingleLine(true);
            option.setEllipsize(TextUtils.TruncateAt.END);
            option.setPadding(dp(6), 0, dp(4), 0);
            option.setButtonTintList(new ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{COLOR_ACCENT, COLOR_CONTROL_MUTED}));
            option.setChecked(selected);
            option.setBackgroundColor(Color.TRANSPARENT);
            option.setClickable(true);
            option.setFocusable(false);
            option.setFocusableInTouchMode(false);
            LinearLayout.LayoutParams optionParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, rowHeight);
            if (index < choices.length - 1) optionParams.bottomMargin = rowGap;
            list.addView(option, optionParams);
            option.setOnClickListener(view -> {
                PopupWindow popup = popupRef[0];
                if (popup != null && popup.isShowing()) popup.dismiss();
                if (listener != null) listener.onSelected(choiceIndex);
            });
        }

        if (contentHeight > maxListHeight) {
            ScrollView listScroll = new EdgeFadeScrollView(this);
            listScroll.setFillViewport(false);
            listScroll.setVerticalScrollBarEnabled(false);
            listScroll.addView(list, new ScrollView.LayoutParams(
                    ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
            panel.addView(listScroll, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, maxListHeight));
        } else {
            panel.addView(list, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        popupRef[0] = showPopup(panel);
    }

    private LinearLayout popupPanel(String title) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.PANEL_TOP_PADDING_DP),
                dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.PANEL_BOTTOM_PADDING_DP));
        panel.setBackground(round(COLOR_SURFACE,
                AppPopupDimensions.PANEL_CORNER_RADIUS_DP, COLOR_BORDER));
        TextView heading = bodyText(title, 18);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headingParams.bottomMargin = dp(AppPopupDimensions.SPACE_4_DP);
        panel.addView(heading, headingParams);
        return panel;
    }

    private PopupWindow showPopup(View panel) {
        if (activePopup != null) activePopup.dismiss();
        FrameLayout contentRoot = findViewById(android.R.id.content);
        View dim = new View(this);
        dim.setBackgroundColor(0x80000000);
        dim.setClickable(true);
        contentRoot.addView(dim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int popupWidth = Math.min(dp(AppPopupDimensions.MAX_POPUP_WIDTH_DP),
                screenWidth - dp(AppPopupDimensions.SCREEN_EDGE_GUTTER_DP * 2));
        View popupContent = panel;
        final BlurViewFacade[] popupGlassController = new BlurViewFacade[1];
        if (frostedGlassActive && settingsBackdropTarget != null) {
            int cornerRadius = AppPopupDimensions.PANEL_CORNER_RADIUS_DP;
            panel.setBackground(new ColorDrawable(Color.TRANSPARENT));
            panel.setClipToOutline(true);
            panel.setOutlineProvider(ViewOutlineProvider.BACKGROUND);

            FrameLayout glassContainer = new FrameLayout(this);
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(Color.TRANSPARENT);
            shape.setCornerRadius(dp(cornerRadius));
            glassContainer.setBackground(shape);
            glassContainer.setClipToOutline(true);
            glassContainer.setOutlineProvider(ViewOutlineProvider.BACKGROUND);

            BlurView glass = new BlurView(this);
            glass.setBackground(round(Color.TRANSPARENT, cornerRadius, 0));
            glass.setClipToOutline(true);
            glass.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            glass.setClickable(false);
            glass.setFocusable(false);
            glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            popupGlassController[0] = glass.setupWith(settingsBackdropTarget)
                    .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                    .setBlurRadius(GlassEffectLevels.blurRadius(GlassEffectLevels.POPUP))
                    .setOverlayColor(GlassEffectLevels.overlayColor(GlassEffectLevels.POPUP))
                    .setBlurAutoUpdate(true);
            settingsBlurControllers.add(popupGlassController[0]);
            glassContainer.addView(glass, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            glassContainer.addView(panel, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            popupContent = glassContainer;
        }
        PopupWindow popup = new PopupWindow(popupContent, popupWidth,
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setElevation(dp(AppPopupDimensions.POPUP_ELEVATION_DP));
        popup.setOutsideTouchable(true);
        popup.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dim.setOnClickListener(view -> popup.dismiss());
        activePopup = popup;
        activePopupDim = dim;
        popup.setOnDismissListener(() -> {
            if (popupGlassController[0] != null) {
                popupGlassController[0].setBlurAutoUpdate(false);
                settingsBlurControllers.remove(popupGlassController[0]);
            }
            disableGlassSurfacesWithin(panel);
            if (dim.getParent() instanceof ViewGroup) {
                ((ViewGroup) dim.getParent()).removeView(dim);
            }
            if (activePopup == popup) {
                activePopup = null;
                activePopupDim = null;
            }
        });
        popup.showAtLocation(contentRoot, Gravity.CENTER, 0, 0);
        return popup;
    }

    private void disableGlassSurfacesWithin(View ancestor) {
        Iterator<Map.Entry<View, BlurViewFacade>> iterator =
                glassControllerByContent.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<View, BlurViewFacade> entry = iterator.next();
            if (!isWithinView(entry.getKey(), ancestor)) continue;
            entry.getValue().setBlurAutoUpdate(false);
            settingsBlurControllers.remove(entry.getValue());
            iterator.remove();
        }
    }

    private boolean isWithinView(View view, View ancestor) {
        View current = view;
        while (current != null) {
            if (current == ancestor) return true;
            android.view.ViewParent parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
        }
        return false;
    }

    private void updateCanvasControlAvailability() {
        if (reserveGamepadSwitch == null || positionRow == null || scaleRow == null) return;
        boolean reserveArea = reserveGamepadSwitch.isChecked();
        boolean stretchEnabled = !reserveArea;
        boolean manualPlacementEnabled = stretchEnabled
                && (canvasStretchSwitch == null || !canvasStretchSwitch.isChecked());
        if (canvasStretchSwitch != null) {
            canvasStretchSwitch.setEnabled(stretchEnabled);
            canvasStretchSwitch.setAlpha(stretchEnabled ? 1f : 0.45f);
            ViewGroup switchRow = (ViewGroup) canvasStretchSwitch.getParent();
            if (switchRow.getChildCount() > 0) {
                View label = switchRow.getChildAt(0);
                if (label instanceof TextView) {
                    ((TextView) label).setTextColor(COLOR_TEXT);
                    label.setAlpha(stretchEnabled ? 1f : 0.45f);
                }
            }
        }
        positionRow.setEnabled(manualPlacementEnabled);
        positionButton.setEnabled(manualPlacementEnabled);
        scaleRow.setEnabled(manualPlacementEnabled);
        scaleSeekBar.setEnabled(manualPlacementEnabled);
        positionRow.setAlpha(manualPlacementEnabled ? 1f : 0.45f);
        scaleLabel.setTextColor(manualPlacementEnabled ? COLOR_TEXT : COLOR_DISABLED_TEXT);
        scaleValue.setTextColor(manualPlacementEnabled ? COLOR_ACCENT : COLOR_DISABLED_TEXT);
        scaleTrackView.setAlpha(manualPlacementEnabled ? 1f : 0.45f);
        scaleThumbView.setAlpha(manualPlacementEnabled ? 1f : 0.45f);
    }

    private void saveAndReturn() {
        int width;
        int height;
        try {
            width = Integer.parseInt(widthInput.getText().toString().trim());
            height = Integer.parseInt(heightInput.getText().toString().trim());
        } catch (NumberFormatException error) {
            Toast.makeText(this, AppLocalization.text(this,
                    "Nhập chiều rộng và chiều cao Canvas hợp lệ."),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (width < GameSettings.MIN_CANVAS_SIZE || width > GameSettings.MAX_CANVAS_SIZE
                || height < GameSettings.MIN_CANVAS_SIZE
                || height > GameSettings.MAX_CANVAS_SIZE) {
            Toast.makeText(this, AppLocalization.text(this,
                    "Kích thước Canvas phải từ 64 đến 2048."),
                    Toast.LENGTH_SHORT).show();
            return;
        }

        settings.canvasWidth = width;
        settings.canvasHeight = height;
        settings.canvasScale = scaleSeekBar.getProgress() + 50;
        settings.reserveGamepadArea = reserveGamepadSwitch.isChecked();
        settings.canvasStretchToFill = canvasStretchSwitch.isChecked();
        settings.canvasOutlineEnabled = canvasOutlineSwitch.isChecked();
        settings.touchEnabled = touchEnabledSwitch.isChecked();
        settings.gamepadEnabled = gamepadEnabledSwitch.isChecked();
        settings.bitmapFontEnabled = bitmapFontSwitch.isChecked();
        if (!settings.save(this, jar)) {
            Toast.makeText(this, AppLocalization.text(
                    this, "Không thể lưu cài đặt game."),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        Intent result = new Intent();
        result.putExtra(EXTRA_JAR, jar.getAbsolutePath());
        result.putExtra(EXTRA_TITLE, gameTitle);
        result.putExtra(EXTRA_LAUNCH_AFTER_SAVE, launchAfterSave);
        setResult(RESULT_OK, result);
        finish();
    }

    private GradientDrawable round(int color, int radiusDp, int strokeColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        drawable.setStroke(dp(1), strokeColor);
        return drawable;
    }

    private int dp(float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics()));
    }

    @Override protected void onResume() {
        super.onResume();
        for (BlurViewFacade controller : settingsBlurControllers)
            controller.setBlurAutoUpdate(true);
    }

    @Override protected void onPause() {
        for (BlurViewFacade controller : settingsBlurControllers)
            controller.setBlurAutoUpdate(false);
        super.onPause();
    }

    @Override protected void onDestroy() {
        for (BlurViewFacade controller : settingsBlurControllers)
            controller.setBlurAutoUpdate(false);
        settingsBlurControllers.clear();
        glassControllerByContent.clear();
        if (settingsWallpaperView != null) settingsWallpaperView.clear();
        if (wallpaperWorker != null) {
            wallpaperWorker.shutdownNow();
            wallpaperWorker = null;
        }
        if (activePopup != null) activePopup.dismiss();
        if (activePopupDim != null && activePopupDim.getParent() instanceof ViewGroup) {
            ((ViewGroup) activePopupDim.getParent()).removeView(activePopupDim);
            activePopupDim = null;
        }
        super.onDestroy();
    }
}
