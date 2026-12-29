/*
 * Adapted from J2ME Loader's KeyMapperActivity.
 *
 * Copyright 2018-2019 Nikita Shakarun
 * Copyright 2020-2022 Yury Kharchenko
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.recompile.freej2me.lite;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.SparseIntArray;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import eightbitlab.com.blurview.BlurTarget;
import eightbitlab.com.blurview.BlurView;
import eightbitlab.com.blurview.BlurViewFacade;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class KeyMappingActivity extends LocalizedActivity {
    static final String EXTRA_MAPPING = "key_mapping.value";
    static final String EXTRA_RESULT = "key_mapping.result";
    private static final String STATE_MAPPING = "key_mapping.state";
    private static final int COLOR_BACKGROUND = Color.rgb(14, 24, 38);
    private static final int COLOR_CARD = Color.rgb(19, 30, 44);
    private static final int COLOR_NEUMORPHIC_FACE = 0xFF172235;
    private static final int COLOR_NEUMORPHIC_LIGHT = 0xFF263144;
    private static final int COLOR_NEUMORPHIC_DARK = 0xFF070C13;
    private static final int COLOR_SURFACE = Color.rgb(25, 36, 52);
    private static final int COLOR_BORDER = Color.rgb(61, 74, 94);
    private static final int COLOR_TEXT = Color.rgb(232, 239, 247);
    private static final int COLOR_MUTED = 0x80FFFFFF;
    private static final int COLOR_CONTROL_MUTED = Color.rgb(157, 170, 187);
    private static final int COLOR_ACCENT = Color.rgb(185, 195, 255);
    private static final int BACKDROP_DIM_COLOR = 0x1A000000;
    private static final int NO_CAPTURE = Integer.MIN_VALUE;

    private static final String[] SECTION_TITLES = {
            "Điều hướng", "Phím mềm", "Bàn phím số"
    };
    private static final int[][] SECTION_TARGETS = {
            {PhysicalKeyMapping.UP, PhysicalKeyMapping.DOWN,
                    PhysicalKeyMapping.LEFT, PhysicalKeyMapping.RIGHT,
                    PhysicalKeyMapping.FIRE},
            {PhysicalKeyMapping.SOFT_LEFT, PhysicalKeyMapping.SOFT_RIGHT,
                    PhysicalKeyMapping.SEND, PhysicalKeyMapping.END},
            {'1', '2', '3', '4', '5', '6', '7', '8', '9', '0', '*', '#'}
    };

    private SparseIntArray mappings;
    private final Map<Integer, TextView> mappedLabels = new LinkedHashMap<>();
    private final Map<Integer, FrameLayout> resetControls = new LinkedHashMap<>();
    private TextView captureHint;
    private boolean frostedGlassActive;
    private BlurTarget backdropTarget;
    private LauncherWallpaperView wallpaperView;
    private ExecutorService wallpaperWorker;
    private final ArrayList<BlurViewFacade> blurControllers = new ArrayList<>();
    private int captureTarget = NO_CAPTURE;
    private int capturedKeyCode = KeyEvent.KEYCODE_UNKNOWN;
    private int capturedDeviceId = -1;
    private PopupWindow activeResetPopup;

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
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            getWindow().setStatusBarContrastEnforced(false);
            getWindow().setNavigationBarContrastEnforced(false);
        }
        CutoutSafeArea.configureWindow(getWindow());
        View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(decor.getSystemUiVisibility()
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        String saved = state == null
                ? getIntent().getStringExtra(EXTRA_MAPPING)
                : state.getString(STATE_MAPPING);
        mappings = PhysicalKeyMapping.decode(saved);
        setContentView(createContent(customWallpaper));
        if (customWallpaper && wallpaperView != null && wallpaperWorker != null) {
            wallpaperView.load(Uri.parse(selectedWallpaper), wallpaperWorker,
                    new LauncherWallpaperView.LoadCallback() {
                        @Override public void onLoaded() { }

                        @Override public void onFailed(Exception error) {
                            android.util.Log.e("KeyMappingActivity",
                                    "Could not load selected launcher wallpaper.", error);
                        }
                    });
        }
    }

    private View createContent(boolean customWallpaper) {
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
                wallpaperWorker = Executors.newSingleThreadExecutor();
                wallpaperView = new LauncherWallpaperView(this);
                backdropTarget.addView(wallpaperView, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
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
        root.setClipChildren(true);
        root.setClipToPadding(true);
        root.setBackgroundColor(frostedGlassActive ? Color.TRANSPARENT : COLOR_BACKGROUND);
        CutoutSafeArea.install(root, true);
        screenRoot.addView(root, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        ScrollView scroll = new EdgeFadeScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipChildren(true);
        scroll.setClipToPadding(true);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        FrameLayout scrollViewport = new FrameLayout(this);
        scrollViewport.setClipChildren(true);
        scrollViewport.setClipToPadding(true);
        root.addView(scrollViewport, scrollParams);
        scrollViewport.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setClipChildren(false);
        content.setClipToPadding(false);
        content.setPadding(dp(20), dp(4), dp(20), dp(24));
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        for (int section = 0; section < SECTION_TITLES.length; section++) {
            addSection(content, SECTION_TITLES[section]);
            for (int target : SECTION_TARGETS[section]) addTargetRow(content, target);
        }
        updateMappedLabels();

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        footer.setClipChildren(false);
        footer.setClipToPadding(false);
        footer.setBackgroundColor(frostedGlassActive ? Color.TRANSPARENT : COLOR_BACKGROUND);
        root.addView(footer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        captureHint = bodyText("Chưa chọn hành động.", 13);
        captureHint.setTextColor(COLOR_MUTED);
        captureHint.setPadding(dp(20), dp(4), dp(20), dp(8));
        footer.addView(captureHint, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setClipChildren(false);
        actions.setClipToPadding(false);
        actions.setPadding(dp(16), dp(4), dp(16), dp(8));
        footer.addView(actions, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(58)));

        TextView save = actionButton("Lưu", true);
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(
                0, dp(42), 1f);
        saveParams.setMargins(0, 0, dp(8), 0);
        actions.addView(wrapActionButton(save, true), saveParams);
        save.setOnClickListener(view -> saveAndReturn());

        TextView reset = actionButton("Đặt lại", false);
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                0, dp(42), 1f);
        resetParams.setMargins(0, 0, dp(8), 0);
        actions.addView(wrapActionButton(reset, false), resetParams);
        reset.setOnClickListener(view -> resetMappings());

        TextView cancel = actionButton("Hủy", false);
        actions.addView(wrapActionButton(cancel, false),
                new LinearLayout.LayoutParams(0, dp(42), 1f));
        cancel.setOnClickListener(view -> finish());
        return screenRoot;
    }

    private void addSection(LinearLayout parent, String label) {
        TextView heading = bodyText(label, 13);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        heading.setTextColor(COLOR_ACCENT);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(12);
        params.bottomMargin = dp(8);
        heading.setPaddingRelative(dp(4), 0, 0, 0);
        parent.addView(heading, params);
    }

    private void addTargetRow(LinearLayout parent, int target) {
        LinearLayout rowContainer = new LinearLayout(this);
        rowContainer.setGravity(Gravity.CENTER_VERTICAL);
        rowContainer.setClipChildren(false);
        rowContainer.setClipToPadding(false);
        LinearLayout.LayoutParams rowContainerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        rowContainerParams.bottomMargin = dp(12);
        parent.addView(rowContainer, rowContainerParams);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), 0, dp(12), 0);
        boolean useGlass = frostedGlassActive && backdropTarget != null;
        row.setBackground(useGlass ? glassControlOutline(14) : null);
        row.setClickable(true);
        row.setFocusable(true);
        View surface = useGlass
                ? createGlassSurface(row, 14, GlassEffectLevels.LEVEL_2, 4)
                : createNeumorphicControlSurface(row, 14, COLOR_NEUMORPHIC_FACE, 4);
        rowContainer.addView(surface, new LinearLayout.LayoutParams(
                0, dp(50), 1f));

        TextView action = bodyText(PhysicalKeyMapping.targetLabel(this, target), 15);
        row.addView(action, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        TextView mapped = bodyText("", 13);
        mapped.setTextColor(COLOR_ACCENT);
        mapped.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        mapped.setSingleLine(true);
        mapped.setPadding(dp(6), 0, 0, 0);
        row.addView(mapped, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)));
        mappedLabels.put(target, mapped);

        FrameLayout resetControl = new FrameLayout(this);
        resetControl.setBackground(useGlass ? glassControlOutline(14) : null);
        ImageView resetIcon = new ImageView(this);
        resetIcon.setImageResource(R.drawable.google_icon_undo);
        resetIcon.setColorFilter(COLOR_ACCENT);
        resetIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout.LayoutParams resetIconParams = new FrameLayout.LayoutParams(
                dp(22), dp(22), Gravity.CENTER);
        resetControl.addView(resetIcon, resetIconParams);
        FrameLayout resetSurface = useGlass
                ? createGlassSurface(resetControl, 14, GlassEffectLevels.LEVEL_2, 4)
                : createNeumorphicControlSurface(
                        resetControl, 14, COLOR_NEUMORPHIC_FACE, 4);
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                dp(48), dp(48));
        resetParams.leftMargin = dp(12);
        rowContainer.addView(resetSurface, resetParams);
        resetControls.put(target, resetSurface);
        resetSurface.setVisibility(View.GONE);
        resetSurface.setClickable(true);
        resetSurface.setFocusable(true);
        resetSurface.setContentDescription(String.format(Locale.ROOT,
                AppLocalization.text(this, "Khôi phục ánh xạ cho %s"),
                PhysicalKeyMapping.targetLabel(this, target)));
        resetSurface.setOnClickListener(view -> {
            if ((PhysicalKeyMapping.hasTargetMapping(mappings, target)
                    && !PhysicalKeyMapping.isTargetDefault(mappings, target)))
                showResetConfirmation(target);
        });
        row.setOnClickListener(view -> beginCapture(target));
    }

    private void beginCapture(int target) {
        captureTarget = target;
        captureHint.setText(AppLocalization.text(this,
                "Nhấn phím, nút tay cầm hoặc nghiêng cần cho: ")
                + PhysicalKeyMapping.targetLabel(this, target));
        updateMappedLabels();
    }

    private void resetMappings() {
        mappings = PhysicalKeyMapping.defaults();
        captureTarget = NO_CAPTURE;
        captureHint.setText(AppLocalization.text(this, "Đã khôi phục ánh xạ mặc định."));
        updateMappedLabels();
    }

    private void updateMappedLabels() {
        for (Map.Entry<Integer, TextView> entry : mappedLabels.entrySet()) {
            int target = entry.getKey();
            TextView label = entry.getValue();
            label.setText(captureTarget == target
                    ? AppLocalization.text(this, "Nhấn phím…")
                    : PhysicalKeyMapping.mappedKeyLabel(this, mappings, target));
            label.setTextColor(captureTarget == target ? COLOR_ACCENT : COLOR_MUTED);
            label.setBackgroundColor(Color.TRANSPARENT);

            FrameLayout resetControl = resetControls.get(target);
            if (resetControl != null) {
                boolean alreadyDefault = PhysicalKeyMapping.isTargetDefault(mappings, target);
                boolean hasMapping = PhysicalKeyMapping.hasTargetMapping(mappings, target);
                boolean showReset = hasMapping && !alreadyDefault;
                resetControl.setVisibility(showReset ? View.VISIBLE : View.GONE);
                resetControl.setFocusable(showReset);
                resetControl.setImportantForAccessibility(showReset
                        ? View.IMPORTANT_FOR_ACCESSIBILITY_YES
                        : View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            }
        }
    }

    private void showResetConfirmation(int target) {
        if (activeResetPopup != null && activeResetPopup.isShowing()) return;

        String targetLabel = PhysicalKeyMapping.targetLabel(this, target);
        SparseIntArray conflicts = PhysicalKeyMapping.resetConflicts(mappings, target);
        StringBuilder message = new StringBuilder(String.format(Locale.ROOT,
                AppLocalization.text(this, "Khôi phục các phím mặc định cho %s?"),
                targetLabel));
        if (conflicts.size() > 0) {
            message.append("\n\n").append(String.format(Locale.ROOT,
                    AppLocalization.text(this,
                            "Các phím mặc định sau đang được gán cho hành động khác. Nếu tiếp tục, chúng sẽ chuyển sang %s:"),
                    targetLabel));
            for (int index = 0; index < conflicts.size(); index++) {
                message.append('\n').append(String.format(Locale.ROOT,
                        AppLocalization.text(this, "• %s — hiện đang gán cho %s"),
                        PhysicalKeyMapping.keyLabelForCapture(
                                this, conflicts.keyAt(index)),
                        PhysicalKeyMapping.targetLabel(this, conflicts.valueAt(index))));
            }
        }

        int cornerRadius = AppPopupDimensions.PANEL_CORNER_RADIUS_DP;
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.PANEL_TOP_PADDING_DP),
                dp(AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(AppPopupDimensions.PANEL_BOTTOM_PADDING_DP));
        panel.setBackground(round(COLOR_SURFACE, cornerRadius, Color.TRANSPARENT));

        TextView title = bodyText("Khôi phục ánh xạ?", AppPopupDimensions.POPUP_TITLE_TEXT_SIZE_SP);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        panel.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView description = bodyText(message.toString(),
                AppPopupDimensions.POPUP_DESCRIPTION_TEXT_SIZE_SP);
        description.setTextColor(COLOR_MUTED);
        description.setLineSpacing(dp(AppPopupDimensions.POPUP_DESCRIPTION_LINE_SPACING_DP), 1f);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        descriptionParams.topMargin =
                dp(AppPopupDimensions.POPUP_TITLE_DESCRIPTION_GAP_DP);
        panel.addView(description, descriptionParams);

        TextView cancel = popupActionButton("Hủy", false);
        TextView confirm = popupActionButton(
                AppLocalization.text(this, "Xác nhận"), true);
        AppPopupFooter.add(this, panel, null, cancel, confirm);

        PopupWindow popup = showResetPopup(panel, cornerRadius);
        cancel.setOnClickListener(view -> popup.dismiss());
        confirm.setOnClickListener(view -> {
            popup.dismiss();
            mappings = PhysicalKeyMapping.resetTarget(mappings, target);
            if (captureTarget == target) captureTarget = NO_CAPTURE;
            captureHint.setText(String.format(Locale.ROOT,
                    AppLocalization.text(this, "Đã khôi phục phím mặc định cho %s."),
                    targetLabel));
            updateMappedLabels();
        });
    }

    private TextView popupActionButton(String label, boolean primary) {
        TextView button = bodyText(label, 14);
        button.setGravity(Gravity.CENTER);
        button.setTypeface(Typeface.create("sans-serif-medium",
                primary ? Typeface.BOLD : Typeface.NORMAL));
        button.setTextColor(primary ? COLOR_ACCENT : COLOR_MUTED);
        button.setBackgroundColor(Color.TRANSPARENT);
        int horizontalPadding = dp(AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP);
        int verticalPadding = dp(AppPopupDimensions.SPACE_2_DP);
        button.setPadding(horizontalPadding, verticalPadding,
                horizontalPadding, verticalPadding);
        button.setMinHeight(dp(AppPopupDimensions.STANDARD_ACTION_MIN_HEIGHT_DP));
        button.setClickable(true);
        button.setFocusable(true);
        return button;
    }

    private PopupWindow showResetPopup(LinearLayout panel, int cornerRadius) {
        AppPopupScrollbars.hide(panel);
        FrameLayout contentRoot = findViewById(android.R.id.content);
        View popupContent = panel;
        BlurViewFacade[] popupBlurController = new BlurViewFacade[1];
        if (frostedGlassActive && backdropTarget != null) {
            panel.setBackground(round(Color.TRANSPARENT, cornerRadius, Color.TRANSPARENT));
            panel.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            panel.setClipToOutline(true);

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
            popupBlurController[0] = glass.setupWith(backdropTarget)
                    .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                    .setBlurRadius(GlassEffectLevels.blurRadius(GlassEffectLevels.POPUP))
                    .setOverlayColor(GlassEffectLevels.overlayColor(GlassEffectLevels.POPUP))
                    .setBlurAutoUpdate(true);
            blurControllers.add(popupBlurController[0]);
            glassContainer.addView(glass, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            glassContainer.addView(panel, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            popupContent = glassContainer;
        }

        AppPopupDimLayer dim = new AppPopupDimLayer(this, 0x80000000, cornerRadius);
        contentRoot.addView(dim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int popupWidth = Math.min(dp(AppPopupDimensions.MAX_POPUP_WIDTH_DP),
                screenWidth - dp(AppPopupDimensions.SCREEN_EDGE_GUTTER_DP * 2));
        PopupWindow popup = new PopupWindow(popupContent, popupWidth,
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setWindowLayoutType(WindowManager.LayoutParams.TYPE_APPLICATION_SUB_PANEL);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setElevation(0);
        popup.setOutsideTouchable(true);
        popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
        popup.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dim.setOnClickListener(view -> popup.dismiss());
        activeResetPopup = popup;
        popup.setOnDismissListener(() -> {
            if (popupBlurController[0] != null) {
                popupBlurController[0].setBlurAutoUpdate(false);
                blurControllers.remove(popupBlurController[0]);
            }
            if (dim.getParent() instanceof ViewGroup)
                ((ViewGroup) dim.getParent()).removeView(dim);
            if (activeResetPopup == popup) activeResetPopup = null;
        });
        popup.showAtLocation(contentRoot, Gravity.CENTER, 0, 0);
        dim.attach(popup, contentRoot);
        return popup;
    }

    private void saveAndReturn() {
        Intent result = new Intent();
        result.putExtra(EXTRA_RESULT, PhysicalKeyMapping.encode(mappings));
        setResult(RESULT_OK, result);
        finish();
    }

    private boolean capturePhysicalKey(int keyCode, int deviceId, boolean keyEvent) {
        if (captureTarget == NO_CAPTURE || isProtectedSystemKey(keyCode)) return false;
        mappings = PhysicalKeyMapping.assign(mappings, keyCode, captureTarget);
        captureHint.setText(AppLocalization.text(this, "Đã gán: ")
                + PhysicalKeyMapping.keyLabelForCapture(this, keyCode));
        capturedKeyCode = keyEvent ? keyCode : KeyEvent.KEYCODE_UNKNOWN;
        capturedDeviceId = keyEvent ? deviceId : -1;
        captureTarget = NO_CAPTURE;
        updateMappedLabels();
        return true;
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_UP
                && event.getKeyCode() == capturedKeyCode
                && event.getDeviceId() == capturedDeviceId) {
            capturedKeyCode = KeyEvent.KEYCODE_UNKNOWN;
            capturedDeviceId = -1;
            return true;
        }
        if (captureTarget != NO_CAPTURE && event.getAction() == KeyEvent.ACTION_DOWN) {
            int keyCode = event.getKeyCode();
            if (isProtectedSystemKey(keyCode)) return super.dispatchKeyEvent(event);
            if (event.getRepeatCount() != 0) return true;
            return capturePhysicalKey(keyCode, event.getDeviceId(), true);
        }
        return super.dispatchKeyEvent(event);
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if (captureTarget == NO_CAPTURE) return super.dispatchGenericMotionEvent(event);
        int axisKeyCode = GamepadAxisInput.captureKeyCode(event);
        if (axisKeyCode != 0
                && capturePhysicalKey(axisKeyCode, event.getDeviceId(), false))
            return true;
        if (!GamepadAxisInput.isGamepadEvent(event)
                || event.getActionMasked() != MotionEvent.ACTION_MOVE)
            return super.dispatchGenericMotionEvent(event);
        float hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X);
        float hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y);
        int keyCode = Math.abs(hatX) >= Math.abs(hatY)
                ? hatX < -0.5f ? KeyEvent.KEYCODE_DPAD_LEFT
                        : hatX > 0.5f ? KeyEvent.KEYCODE_DPAD_RIGHT
                                : KeyEvent.KEYCODE_UNKNOWN
                : hatY < -0.5f ? KeyEvent.KEYCODE_DPAD_UP
                        : hatY > 0.5f ? KeyEvent.KEYCODE_DPAD_DOWN
                                : KeyEvent.KEYCODE_UNKNOWN;
        if (keyCode != KeyEvent.KEYCODE_UNKNOWN
                && capturePhysicalKey(keyCode, event.getDeviceId(), false))
            return true;
        return super.dispatchGenericMotionEvent(event);
    }

    private boolean isProtectedSystemKey(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_HOME
                || keyCode == KeyEvent.KEYCODE_VOLUME_UP
                || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN;
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        outState.putString(STATE_MAPPING, PhysicalKeyMapping.encode(mappings));
        super.onSaveInstanceState(outState);
    }

    private TextView bodyText(String text, int sizeSp) {
        TextView view = new TextView(this);
        view.setText(AppLocalization.text(this, text));
        view.setTextColor(COLOR_TEXT);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private TextView actionButton(String text, boolean primary) {
        TextView button = bodyText(text, 14);
        button.setGravity(Gravity.CENTER);
        button.setTextColor(primary ? COLOR_BACKGROUND : COLOR_TEXT);
        button.setBackground(primary ? round(COLOR_ACCENT, 24, COLOR_ACCENT)
                : round(COLOR_SURFACE, 24, COLOR_BORDER));
        button.setClickable(true);
        button.setFocusable(true);
        return button;
    }

    private View wrapActionButton(TextView button, boolean primary) {
        if (frostedGlassActive && backdropTarget != null) {
            return primary ? wrapGlassRim(button, 24) : wrapGlassActionButton(button);
        }
        return createSoftShadowControlSurface(button, 24,
                primary ? COLOR_ACCENT : COLOR_NEUMORPHIC_FACE);
    }

    private FrameLayout wrapGlassRim(View content, int cornerRadius) {
        FrameLayout surface = new FrameLayout(this);
        surface.setBackground(round(Color.TRANSPARENT, cornerRadius, Color.TRANSPARENT));
        surface.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        surface.setClipToOutline(true);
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

    private FrameLayout createSoftShadowControlSurface(View content, int cornerRadiusDp,
            int fillColor) {
        int blurRadius = dp(7);
        int yOffset = dp(2);
        int shadowInset = SoftShadowCardDrawable.paddingFor(blurRadius, yOffset);
        View shadow = new View(this);
        shadow.setBackground(new SoftShadowCardDrawable(fillColor,
                SoftShadowCardDrawable.DEFAULT_SHADOW_COLOR,
                dp(cornerRadiusDp), blurRadius, yOffset));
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
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return surface;
    }

    private FrameLayout createNeumorphicControlSurface(View content, int cornerRadiusDp,
            int fillColor, int depthDp) {
        FrameLayout surface = new FrameLayout(this);
        surface.setClipChildren(false);
        surface.setClipToPadding(false);
        int shadowDepth = dp(depthDp);
        int shadowInset = Math.round(shadowDepth * 1.7f);
        View shadow = new View(this);
        shadow.setBackground(new NeumorphicCardDrawable(fillColor,
                COLOR_NEUMORPHIC_LIGHT, COLOR_NEUMORPHIC_DARK,
                dp(cornerRadiusDp), shadowDepth, shadowDepth));
        shadow.setClickable(false);
        shadow.setFocusable(false);
        shadow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout.LayoutParams shadowParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        shadowParams.setMargins(-shadowInset, -shadowInset, -shadowInset, -shadowInset);
        surface.addView(shadow, shadowParams);

        content.setBackground(null);
        content.setElevation(0f);
        content.setStateListAnimator(null);
        surface.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return surface;
    }

    private View wrapGlassActionButton(TextView button) {
        if (!frostedGlassActive || backdropTarget == null) return button;
        button.setBackground(glassControlOutline(24));
        button.setElevation(0);
        FrameLayout surface = createGlassSurface(
                button, 24, GlassEffectLevels.LEVEL_2, 4);
        addGlassRim(surface, 24);
        return surface;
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
        BlurViewFacade controller = glass.setupWith(backdropTarget)
                .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                .setBlurRadius(GlassEffectLevels.blurRadius(glassLevel))
                .setOverlayColor(GlassEffectLevels.overlayColor(glassLevel))
                .setBlurAutoUpdate(true);
        blurControllers.add(controller);
        surface.addView(glass, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        surface.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return surface;
    }

    private StateListDrawable glassControlOutline(int cornerRadius) {
        StateListDrawable backgrounds = new StateListDrawable();
        backgrounds.addState(new int[]{-android.R.attr.state_enabled},
                round(Color.TRANSPARENT, cornerRadius, Color.TRANSPARENT));
        backgrounds.addState(new int[]{android.R.attr.state_focused},
                round(Color.TRANSPARENT, cornerRadius, COLOR_ACCENT));
        backgrounds.addState(new int[]{android.R.attr.state_pressed},
                round(Color.TRANSPARENT, cornerRadius, Color.TRANSPARENT));
        backgrounds.addState(new int[0],
                round(Color.TRANSPARENT, cornerRadius, Color.TRANSPARENT));
        return backgrounds;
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
        for (BlurViewFacade controller : blurControllers)
            controller.setBlurAutoUpdate(true);
    }

    @Override protected void onPause() {
        for (BlurViewFacade controller : blurControllers)
            controller.setBlurAutoUpdate(false);
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (activeResetPopup != null) activeResetPopup.dismiss();
        for (BlurViewFacade controller : blurControllers)
            controller.setBlurAutoUpdate(false);
        blurControllers.clear();
        if (wallpaperView != null) wallpaperView.clear();
        if (wallpaperWorker != null) {
            wallpaperWorker.shutdownNow();
            wallpaperWorker = null;
        }
        super.onDestroy();
    }
}
