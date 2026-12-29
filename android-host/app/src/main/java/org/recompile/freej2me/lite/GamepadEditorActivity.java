package org.recompile.freej2me.lite;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;

public final class GamepadEditorActivity extends LocalizedActivity {
    static final String EXTRA_SOURCE_ID = "gamepad_editor.source_id";
    static final String EXTRA_TEMPLATE_ID = "gamepad_editor.template_id";
    static final String EXTRA_RESULT_ID = "gamepad_editor.result_id";

    private static final int BG = 0xFF000000;
    private static final int TOOL_BG = -15263715;
    private static final int TOOL_SELECTED = 0xFFB9C3FF;
    private static final int TOOL_STROKE = -10065806;
    private static final int TOOL_SELECTED_STROKE = 0xFFB9C3FF;
    private static final int TOOL_TEXT = -986894;
    private static final int TOOL_TEXT_ON_ACCENT = 0xFF0E1826;
    private static final int VISIBILITY_SURFACE = Color.rgb(25, 36, 52);
    private static final int VISIBILITY_BORDER = Color.rgb(61, 74, 94);
    private static final int VISIBILITY_TEXT = Color.rgb(232, 239, 247);

    private static final class OverflowLabel extends TextView {
        OverflowLabel(android.content.Context context) {
            super(context);
        }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int unconstrainedWidth = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
            super.onMeasure(unconstrainedWidth, heightMeasureSpec);
            setMeasuredDimension(getMeasuredWidth(), getMeasuredHeight());
        }
    }

    private GamepadTemplate template;
    private GamepadTemplate.Layout current;
    private String editingId;
    private String savedName;
    private FrameLayout root;
    private Board board;
    private LinearLayout toolPanel;
    private Button gridTool;
    private Button saveTool;
    private ToolHub toolHub;
    private FrameLayout visibilityPopup;
    private boolean landscape;
    private boolean gridEnabled = true;
    private boolean toolMenuOpen;
    private int selected = -1;
    private int systemInsetLeft;
    private int systemInsetTop;
    private int systemInsetRight;
    private int systemInsetBottom;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        editingId = getIntent().getStringExtra(EXTRA_TEMPLATE_ID);
        if (editingId == null || editingId.isEmpty()) {
            template = GamepadTemplateLibrary.createDraft(this);
        } else {
            template = GamepadTemplateLibrary.get(this, editingId);
            if (!template.isCustom()) {
                Toast.makeText(this, AppLocalization.text(this,
                        "Không thể sửa mẫu dựng sẵn."), Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            savedName = template.name;
        }
        landscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        current = template.layout(landscape);
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            updateSystemInsets(insets);
            return insets;
        });
        board = new Board(this);
        root.addView(board, new FrameLayout.LayoutParams(-1, -1));
        buildFloatingTools();
        setContentView(root);
        updateSystemBars();
        root.requestApplyInsets();
    }

    @Override public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        dismissVisibilityPopup();
        boolean nextLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE;
        if (nextLandscape != landscape) {
            landscape = nextLandscape;
            current = template.layout(landscape);
            selected = -1;
            buildFloatingTools();
            updateSystemBars();
            root.requestApplyInsets();
            if (board != null) board.invalidate();
        }
    }

    private void updateSystemInsets(android.view.WindowInsets insets) {
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            android.graphics.Insets bars = insets.getInsets(
                    android.view.WindowInsets.Type.systemBars());
            systemInsetLeft = bars.left;
            systemInsetTop = bars.top;
            systemInsetRight = bars.right;
            systemInsetBottom = bars.bottom;
        } else {
            systemInsetLeft = insets.getSystemWindowInsetLeft();
            systemInsetTop = insets.getSystemWindowInsetTop();
            systemInsetRight = insets.getSystemWindowInsetRight();
            systemInsetBottom = insets.getSystemWindowInsetBottom();
        }
        android.view.DisplayCutout cutout = insets.getDisplayCutout();
        if (cutout != null) {
            systemInsetLeft = Math.max(systemInsetLeft, cutout.getSafeInsetLeft());
            systemInsetTop = Math.max(systemInsetTop, cutout.getSafeInsetTop());
            systemInsetRight = Math.max(systemInsetRight, cutout.getSafeInsetRight());
            systemInsetBottom = Math.max(systemInsetBottom, cutout.getSafeInsetBottom());
        }
        restoreToolHubPosition();
        if (board != null) board.invalidate();
    }

    private void updateSystemBars() {
        android.view.Window window = getWindow();
        window.setBackgroundDrawable(new ColorDrawable(BG));
        window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        int keyFill = GamepadControlView.KEY_BG;
        int systemBarScrim = Color.argb(Color.alpha(keyFill) / 2,
                Color.red(keyFill), Color.green(keyFill), Color.blue(keyFill));
        window.setStatusBarColor(systemBarScrim);
        window.setNavigationBarColor(systemBarScrim);
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            window.setAttributes(attributes);
        }
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            window.setStatusBarContrastEnforced(false);
            window.setNavigationBarContrastEnforced(false);
        }
        window.getDecorView().setBackgroundColor(BG);
        window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        if (android.os.Build.VERSION.SDK_INT >= 30
                && window.getInsetsController() != null) {
            window.getInsetsController().show(android.view.WindowInsets.Type.systemBars());
        }
    }

    @Override protected void onDestroy() {
        dismissVisibilityPopup();
        super.onDestroy();
    }

    @Override public void onBackPressed() {
        if (visibilityPopup != null) {
            dismissVisibilityPopup();
            return;
        }
        super.onBackPressed();
    }

    private void buildFloatingTools() {
        if (root == null) return;
        if (toolPanel != null) root.removeView(toolPanel);
        if (toolHub != null) root.removeView(toolHub);
        toolMenuOpen = false;

        toolPanel = buildToolPanel();
        toolPanel.setVisibility(View.GONE);
        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(
                dp(232), dp(120), Gravity.TOP | Gravity.LEFT);
        root.addView(toolPanel, panelParams);

        toolHub = new ToolHub();
        toolHub.setContentDescription(AppLocalization.text(this, "Công cụ chỉnh bố cục"));
        toolHub.setFocusable(true);
        toolHub.setElevation(dp(6));
        toolHub.setBackgroundDrawable(hubBackground());
        root.addView(toolHub, new FrameLayout.LayoutParams(dp(56), dp(56),
                Gravity.TOP | Gravity.LEFT));
        toolHub.setOnTouchListener(this::onToolHubTouch);
        toolHub.setOnClickListener(view -> toggleToolMenu());
        root.post(this::restoreToolHubPosition);
    }

    private LinearLayout buildToolPanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(0, 0, 0, 0);
        panel.setClipToPadding(false);
        panel.setClickable(false);

        LinearLayout firstRow = new LinearLayout(this);
        firstRow.setOrientation(LinearLayout.HORIZONTAL);
        firstRow.setGravity(Gravity.CENTER);
        LinearLayout secondRow = new LinearLayout(this);
        secondRow.setOrientation(LinearLayout.HORIZONTAL);
        secondRow.setGravity(Gravity.CENTER);
        panel.addView(firstRow, new LinearLayout.LayoutParams(-1, 0, 1));
        panel.addView(secondRow, new LinearLayout.LayoutParams(-1, 0, 1));

        gridTool = addTool(firstRow, "Lưới", 0);
        addTool(firstRow, "Đổi kích thước", 1);
        addTool(secondRow, "Ẩn nút", 2);
        saveTool = addTool(secondRow, savedName == null ? "Lưu" : "Đã lưu", 3);
        return panel;
    }

    private Button addTool(LinearLayout parent, String label, int action) {
        Button button = new Button(this);
        button.setText(AppLocalization.text(this, label));
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        button.setTextColor(TOOL_TEXT);
        button.setGravity(Gravity.CENTER);
        button.setTransformationMethod(null);
        button.setSingleLine(false);
        button.setMaxLines(2);
        button.setEllipsize(null);
        button.setPadding(dp(2), 0, dp(2), 0);
        button.setBackgroundDrawable(toolBackground());
        button.setFocusable(true);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        if (action == 3) {
            button.setElevation(0f);
            button.setStateListAnimator(null);
        }
        button.setSelected(action == 0 && gridEnabled);
        if (action == 0 && gridEnabled) button.setTextColor(TOOL_TEXT_ON_ACCENT);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
        params.setMargins(dp(3), dp(3), dp(3), dp(3));
        parent.addView(button, params);
        button.setOnClickListener(view -> {
            runToolAction(action);
        });
        return button;
    }

    private void runToolAction(int action) {
        if (action == 0) {
            gridEnabled = !gridEnabled;
            if (gridTool != null) {
                gridTool.setSelected(gridEnabled);
                gridTool.setTextColor(gridEnabled ? TOOL_TEXT_ON_ACCENT : TOOL_TEXT);
            }
            if (gridEnabled) {
                snapAll(current);
                markUnsaved();
            }
            board.invalidate();
        } else if (action == 1) {
            cycleSize();
        } else if (action == 2) {
            showVisibilityPicker();
        } else {
            saveTemplate();
        }
    }

    private boolean onToolHubTouch(View view, MotionEvent event) {
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) view.getLayoutParams();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                view.setPressed(true);
                view.setTag(new float[]{event.getRawX(), event.getRawY(),
                        params.leftMargin, params.topMargin, 0});
                return true;
            case MotionEvent.ACTION_MOVE: {
                float[] start = (float[]) view.getTag();
                if (start == null) return true;
                float dx = event.getRawX() - start[0];
                float dy = event.getRawY() - start[1];
                if (start[4] == 0 && Math.hypot(dx, dy)
                        > ViewConfiguration.get(this).getScaledTouchSlop()) start[4] = 1;
                if (start[4] != 0) {
                    setToolHubPosition(Math.round(start[2] + dx),
                            Math.round(start[3] + dy));
                    if (toolMenuOpen) positionToolPanel();
                }
                return true;
            }
            case MotionEvent.ACTION_UP: {
                float[] start = (float[]) view.getTag();
                view.setPressed(false);
                view.setTag(null);
                if (start != null && start[4] != 0) {
                    saveToolHubPosition();
                } else {
                    view.performClick();
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                view.setPressed(false);
                view.setTag(null);
                return true;
            default:
                return true;
        }
    }

    private void toggleToolMenu() {
        if (toolMenuOpen) hideToolMenu(true);
        else showToolMenu();
    }

    private void showToolMenu() {
        if (toolPanel == null || toolHub == null) return;
        toolMenuOpen = true;
        toolHub.setContentDescription(AppLocalization.text(this, "Đóng công cụ"));
        toolHub.setSelected(true);
        toolHub.invalidate();
        positionToolPanel();
        toolPanel.setVisibility(View.VISIBLE);
        toolPanel.setAlpha(0f);
        toolPanel.setScaleX(.94f);
        toolPanel.setScaleY(.94f);
        toolPanel.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(160).start();
    }

    private void hideToolMenu(boolean animate) {
        if (!toolMenuOpen) return;
        toolMenuOpen = false;
        if (toolHub != null) {
            toolHub.setContentDescription(AppLocalization.text(this, "Mở công cụ"));
            toolHub.setSelected(false);
            toolHub.invalidate();
        }
        if (toolPanel == null) return;
        toolPanel.animate().cancel();
        if (!animate) {
            toolPanel.setVisibility(View.GONE);
            toolPanel.setAlpha(1f);
            toolPanel.setScaleX(1f);
            toolPanel.setScaleY(1f);
            return;
        }
        toolPanel.animate().alpha(0f).scaleX(.94f).scaleY(.94f)
                .setDuration(120).withEndAction(() -> {
                    if (!toolMenuOpen && toolPanel != null) {
                        toolPanel.setVisibility(View.GONE);
                        toolPanel.setAlpha(1f);
                        toolPanel.setScaleX(1f);
                        toolPanel.setScaleY(1f);
                    }
                }).start();
    }

    private void positionToolPanel() {
        if (root == null || toolHub == null || toolPanel == null
                || root.getWidth() <= 0 || root.getHeight() <= 0) return;
        FrameLayout.LayoutParams hubParams =
                (FrameLayout.LayoutParams) toolHub.getLayoutParams();
        FrameLayout.LayoutParams panelParams =
                (FrameLayout.LayoutParams) toolPanel.getLayoutParams();
        int gap = dp(8);
        int margin = dp(8);
        int panelWidth = panelParams.width;
        int panelHeight = panelParams.height;
        int hubWidth = toolHub.getWidth() > 0 ? toolHub.getWidth() : dp(56);
        int hubHeight = toolHub.getHeight() > 0 ? toolHub.getHeight() : dp(56);
        int minX = systemInsetLeft + margin;
        int minY = systemInsetTop + margin;
        int maxX = Math.max(minX, root.getWidth() - systemInsetRight - panelWidth - margin);
        int maxY = Math.max(minY, root.getHeight() - systemInsetBottom - panelHeight - margin);
        int[][] candidates = {
                {hubParams.leftMargin + hubWidth + gap, hubParams.topMargin},
                {hubParams.leftMargin - panelWidth - gap, hubParams.topMargin},
                {hubParams.leftMargin, hubParams.topMargin + hubHeight + gap},
                {hubParams.leftMargin, hubParams.topMargin - panelHeight - gap}
        };
        int bestX = minX;
        int bestY = minY;
        long bestScore = Long.MAX_VALUE;
        for (int[] candidate : candidates) {
            int x = Math.max(minX, Math.min(maxX, candidate[0]));
            int y = Math.max(minY, Math.min(maxY, candidate[1]));
            int overlapWidth = Math.max(0, Math.min(x + panelWidth,
                    hubParams.leftMargin + hubWidth) - Math.max(x, hubParams.leftMargin));
            int overlapHeight = Math.max(0, Math.min(y + panelHeight,
                    hubParams.topMargin + hubHeight) - Math.max(y, hubParams.topMargin));
            long overlap = (long) overlapWidth * overlapHeight;
            long displacement = Math.abs(x - candidate[0]) + Math.abs(y - candidate[1]);
            long score = overlap * 10000L + displacement * 10L
                    + Math.abs(x - hubParams.leftMargin)
                    + Math.abs(y - hubParams.topMargin);
            if (score < bestScore) {
                bestScore = score;
                bestX = x;
                bestY = y;
            }
        }
        panelParams.leftMargin = bestX;
        panelParams.topMargin = bestY;
        toolPanel.setLayoutParams(panelParams);
    }

    private void restoreToolHubPosition() {
        if (root == null || toolHub == null || root.getWidth() <= 0 || root.getHeight() <= 0)
            return;
        String orientation = landscape ? "landscape" : "portrait";
        android.content.SharedPreferences prefs = getSharedPreferences(
                "gamepad_editor_tools", MODE_PRIVATE);
        int margin = dp(12);
        int minX = systemInsetLeft + margin;
        int minY = systemInsetTop + margin;
        int maxX = Math.max(minX, root.getWidth() - systemInsetRight - dp(56) - margin);
        int maxY = Math.max(minY, root.getHeight() - systemInsetBottom - dp(56) - margin);
        float xRatio = prefs.getFloat(orientation + "_x", 1f);
        float yRatio = prefs.getFloat(orientation + "_y", 0f);
        setToolHubPosition(Math.round(minX + (maxX - minX) * xRatio),
                Math.round(minY + (maxY - minY) * yRatio));
        if (toolMenuOpen) positionToolPanel();
    }

    private void setToolHubPosition(int x, int y) {
        if (root == null || toolHub == null || root.getWidth() <= 0 || root.getHeight() <= 0)
            return;
        FrameLayout.LayoutParams params =
                (FrameLayout.LayoutParams) toolHub.getLayoutParams();
        int width = toolHub.getWidth() > 0 ? toolHub.getWidth() : dp(56);
        int height = toolHub.getHeight() > 0 ? toolHub.getHeight() : dp(56);
        int margin = dp(8);
        int minX = systemInsetLeft + margin;
        int minY = systemInsetTop + margin;
        int maxX = Math.max(minX, root.getWidth() - systemInsetRight - width - margin);
        int maxY = Math.max(minY, root.getHeight() - systemInsetBottom - height - margin);
        params.leftMargin = Math.max(minX, Math.min(maxX, x));
        params.topMargin = Math.max(minY, Math.min(maxY, y));
        toolHub.setLayoutParams(params);
    }

    private void saveToolHubPosition() {
        if (root == null || toolHub == null || root.getWidth() <= 0 || root.getHeight() <= 0)
            return;
        FrameLayout.LayoutParams params =
                (FrameLayout.LayoutParams) toolHub.getLayoutParams();
        int margin = dp(12);
        int minX = systemInsetLeft + margin;
        int minY = systemInsetTop + margin;
        int maxX = Math.max(minX, root.getWidth() - systemInsetRight - toolHub.getWidth() - margin);
        int maxY = Math.max(minY, root.getHeight() - systemInsetBottom - toolHub.getHeight() - margin);
        String orientation = landscape ? "landscape" : "portrait";
        getSharedPreferences("gamepad_editor_tools", MODE_PRIVATE).edit()
                .putFloat(orientation + "_x", Math.max(0f, Math.min(1f,
                        (params.leftMargin - minX) / (float) Math.max(1, maxX - minX))))
                .putFloat(orientation + "_y", Math.max(0f, Math.min(1f,
                        (params.topMargin - minY) / (float) Math.max(1, maxY - minY))))
                .apply();
    }

    private StateListDrawable toolBackground() {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},
                drawable(-13947847, TOOL_SELECTED_STROKE, dp(9)));
        states.addState(new int[]{android.R.attr.state_focused},
                drawable(-13947847, TOOL_SELECTED_STROKE, dp(9)));
        states.addState(new int[]{android.R.attr.state_selected},
                drawable(TOOL_SELECTED, TOOL_SELECTED_STROKE, dp(9)));
        states.addState(new int[0], drawable(TOOL_BG, TOOL_STROKE, dp(9)));
        return states;
    }

    private StateListDrawable hubBackground() {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},
                drawable(TOOL_SELECTED, TOOL_SELECTED_STROKE, dp(28)));
        states.addState(new int[]{android.R.attr.state_selected},
                drawable(TOOL_SELECTED, TOOL_SELECTED_STROKE, dp(28)));
        states.addState(new int[]{android.R.attr.state_focused},
                drawable(TOOL_SELECTED, TOOL_SELECTED_STROKE, dp(28)));
        states.addState(new int[0], drawable(TOOL_BG, TOOL_STROKE, dp(28)));
        return states;
    }

    private GradientDrawable drawable(int fill, int stroke) {
        return drawable(fill, stroke, dp(9));
    }

    private GradientDrawable drawable(int fill, int stroke, int radius) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(fill);
        result.setCornerRadius(radius);
        result.setStroke(dp(1), stroke);
        return result;
    }

    private final class ToolHub extends View {
        private final android.graphics.drawable.Drawable appGridIcon;
        private final android.graphics.drawable.Drawable closeIcon;

        ToolHub() {
            super(GamepadEditorActivity.this);
            appGridIcon = getDrawable(R.drawable.google_icon_apps).mutate();
            closeIcon = getDrawable(R.drawable.google_icon_close).mutate();
            setClickable(true);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            android.graphics.drawable.Drawable icon = toolMenuOpen ? closeIcon : appGridIcon;
            icon.setTint(toolMenuOpen ? TOOL_TEXT_ON_ACCENT : TOOL_TEXT);
            int size = dp(24);
            int left = (getWidth() - size) / 2;
            int top = (getHeight() - size) / 2;
            icon.setBounds(left, top, left + size, top + size);
            icon.draw(canvas);
        }

        @Override public boolean performClick() {
            super.performClick();
            return true;
        }
    }

    private void showVisibilityPicker() {
        dismissVisibilityPopup();
        int itemCount = current.keys.size();
        int columnCount = landscape ? Math.max(1, (itemCount + 2) / 3) : 3;
        int rowCount = landscape
                ? 3 : Math.max(1, (itemCount + columnCount - 1) / columnCount);
        int panelHorizontalPadding = dp(landscape ? 16 : 20);
        String[] labels = new String[itemCount];
        for (int index = 0; index < itemCount; index++) {
            GamepadTemplate.Key key = current.keys.get(index);
            labels[index] = key.code == GamepadTemplate.JOYSTICK_CODE
                    ? "🕹️"
                    : AppLocalization.text(this, key.label);
        }

        int[] landscapeColumnWidths = new int[columnCount];
        int availableWidth = root == null ? 0
                : root.getWidth() - root.getPaddingLeft() - root.getPaddingRight();
        if (availableWidth <= 0)
            availableWidth = getResources().getDisplayMetrics().widthPixels;
        int popupWidth = landscape
                ? Math.max(dp(1), Math.round(availableWidth * .82f))
                : Math.max(dp(1), Math.min(dp(400), availableWidth - dp(32)));
        int choicesWidth = landscape
                ? popupWidth - panelHorizontalPadding * 2 : 0;
        if (landscape) {
            int columnWidth = Math.max(0, (choicesWidth - columnCount * dp(4))
                    / columnCount);
            int extraPixels = Math.max(0, choicesWidth - columnCount * dp(4)
                    - columnWidth * columnCount);
            for (int column = 0; column < columnCount; column++) {
                landscapeColumnWidths[column] = columnWidth
                        + (column < extraPixels ? 1 : 0);
            }
        }

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(panelHorizontalPadding, dp(18), panelHorizontalPadding, dp(12));
        panel.setBackground(drawable(VISIBILITY_SURFACE, VISIBILITY_BORDER, dp(20)));
        panel.setElevation(dp(8));

        TextView title = new TextView(this);
        title.setText(AppLocalization.text(this, "Các nút"));
        title.setTextColor(VISIBILITY_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        title.setTypeface(android.graphics.Typeface.create(
                "sans-serif-medium", android.graphics.Typeface.NORMAL));
        panel.addView(title, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout choices = new LinearLayout(this);
        choices.setOrientation(LinearLayout.VERTICAL);
        choices.setClipChildren(false);
        choices.setClipToPadding(false);
        LinearLayout.LayoutParams choicesParams = new LinearLayout.LayoutParams(
                landscape ? choicesWidth : -1, -2);
        choicesParams.topMargin = dp(10);
        panel.addView(choices, choicesParams);

        CheckBox[] checks = new CheckBox[itemCount];
        int keyIndex = 0;
        for (int rowIndex = 0; rowIndex < rowCount; rowIndex++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setClipChildren(false);
            row.setClipToPadding(false);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    landscape ? choicesWidth : -1, dp(48));
            if (rowIndex > 0) rowParams.topMargin = dp(3);
            choices.addView(row, rowParams);

            int columnIndex = 0;
            while (columnIndex < columnCount) {
                if (keyIndex >= current.keys.size()) {
                    View spacer = new View(this);
                    LinearLayout.LayoutParams spacerParams = new LinearLayout.LayoutParams(
                            landscape ? landscapeColumnWidths[columnIndex] : 0,
                            1, landscape ? 0f : 1f);
                    spacerParams.leftMargin = dp(2);
                    spacerParams.rightMargin = dp(2);
                    row.addView(spacer, spacerParams);
                    columnIndex++;
                    continue;
                }

                final int index = keyIndex++;
                GamepadTemplate.Key key = current.keys.get(index);
                String labelText = labels[index];
                String accessibleLabel = key.code == GamepadTemplate.JOYSTICK_CODE
                        ? AppLocalization.text(this, "Joystick") : labelText;
                LinearLayout cell = new LinearLayout(this);
                cell.setOrientation(LinearLayout.HORIZONTAL);
                cell.setGravity(Gravity.CENTER_VERTICAL);
                cell.setPadding(dp(landscape ? 0 : 4), 0, 0, 0);
                cell.setClipChildren(false);
                cell.setClipToPadding(false);

                CheckBox check = new CheckBox(this);
                check.setButtonTintList(new ColorStateList(
                        new int[][]{{android.R.attr.state_checked}, {}},
                        new int[]{TOOL_SELECTED, VISIBILITY_BORDER}));
                check.setMinWidth(0);
                check.setMinimumWidth(0);
                check.setMinHeight(dp(48));
                check.setPadding(0, 0, 0, 0);
                check.setChecked(key.visible);
                check.setOnClickListener(view -> {
                    if (!setKeyVisible(current, index, check.isChecked())) {
                        Toast.makeText(this, AppLocalization.text(this,
                                "Cần vùng trống 3×3 để hiện joystick."),
                                Toast.LENGTH_SHORT).show();
                    }
                    for (int keyPosition = 0; keyPosition < checks.length; keyPosition++)
                        checks[keyPosition].setChecked(current.keys.get(keyPosition).visible);
                    if (selected >= 0 && !current.keys.get(selected).visible) selected = -1;
                    markUnsaved();
                    board.invalidate();
                });
                check.setContentDescription(accessibleLabel);
                cell.addView(check, new LinearLayout.LayoutParams(
                        dp(28), -1));

                TextView label = new OverflowLabel(this);
                label.setText(labelText);
                label.setTextColor(VISIBILITY_TEXT);
                label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                label.setSingleLine(true);
                label.setEllipsize(null);
                label.setHorizontallyScrolling(true);
                label.setGravity(Gravity.CENTER_VERTICAL);
                label.setPadding(0, 0, dp(8), 0);
                LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-2, -1);
                labelParams.leftMargin = dp(8);
                cell.addView(label, labelParams);
                cell.setContentDescription(accessibleLabel);
                cell.setClickable(true);
                cell.setFocusable(true);
                cell.setOnClickListener(view -> check.performClick());

                LinearLayout.LayoutParams cellParams = new LinearLayout.LayoutParams(
                        landscape ? landscapeColumnWidths[columnIndex] : 0,
                        -1, landscape ? 0f : 1f);
                cellParams.leftMargin = dp(2);
                cellParams.rightMargin = dp(2);
                row.addView(cell, cellParams);
                checks[index] = check;
                columnIndex++;
            }
        }
        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(-1, -2);
        actionsParams.topMargin = dp(8);
        panel.addView(actions, actionsParams);
        TextView done = new TextView(this);
        done.setText(AppLocalization.text(this, "Xong"));
        done.setTextColor(TOOL_SELECTED);
        done.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        done.setTypeface(android.graphics.Typeface.create(
                "sans-serif-medium", android.graphics.Typeface.BOLD));
        done.setGravity(Gravity.CENTER);
        done.setMinWidth(dp(64));
        done.setMinHeight(dp(48));
        done.setPadding(dp(14), dp(8), dp(14), dp(8));
        done.setClickable(true);
        done.setFocusable(true);
        actions.addView(done);

        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(0x80000000);
        overlay.setElevation(dp(12));
        overlay.setClickable(true);
        overlay.setFocusableInTouchMode(true);
        overlay.setOnClickListener(view -> dismissVisibilityPopup());
        overlay.setOnKeyListener((view, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_BACK
                    && event.getAction() == KeyEvent.ACTION_UP) {
                dismissVisibilityPopup();
                return true;
            }
            return keyCode == KeyEvent.KEYCODE_BACK;
        });
        panel.setClickable(true);
        panel.setOnClickListener(view -> { });
        panel.setElevation(dp(10));

        done.setOnClickListener(view -> {
            board.invalidate();
            dismissVisibilityPopup();
        });
        int unspecified = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        panel.measure(View.MeasureSpec.makeMeasureSpec(
                popupWidth, View.MeasureSpec.EXACTLY), unspecified);
        board.prepareGeometry();
        int popupLeft = Math.round(board.getLeft() + board.gridX
                + (board.gridWidth - popupWidth) / 2f);
        int popupTop = Math.round(board.getTop() + board.gridY
                + (board.gridHeight - panel.getMeasuredHeight()) / 2f);
        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(
                popupWidth, panel.getMeasuredHeight(), Gravity.TOP | Gravity.LEFT);
        panelParams.leftMargin = popupLeft;
        panelParams.topMargin = popupTop;
        overlay.addView(panel, panelParams);
        root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        visibilityPopup = overlay;
        overlay.requestFocus();
    }

    private void dismissVisibilityPopup() {
        if (visibilityPopup == null) return;
        FrameLayout overlay = visibilityPopup;
        visibilityPopup = null;
        if (overlay.getParent() instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) overlay.getParent()).removeView(overlay);
        }
    }

    private boolean setKeyVisible(GamepadTemplate.Layout layout, int index, boolean visible) {
        GamepadTemplate.Key key = layout.keys.get(index);
        boolean[] previous = new boolean[layout.keys.size()];
        for (int i = 0; i < layout.keys.size(); i++)
            previous[i] = layout.keys.get(i).visible;
        key.visible = visible;
        if (key.code == GamepadTemplate.JOYSTICK_CODE && visible) {
            for (GamepadTemplate.Key other : layout.keys)
                if (isDirection(other.code)) other.visible = false;
            if (!GamepadTemplateLibrary.free(layout, index, key.x, key.y)) {
                boolean placed = false;
                for (int y = 0; y <= layout.rows - 3 && !placed; y++) {
                    for (int x = 0; x <= layout.columns - 3; x++) {
                        if (GamepadTemplateLibrary.free(layout, index, x, y)) {
                            key.x = x;
                            key.y = y;
                            placed = true;
                            break;
                        }
                    }
                }
                if (!placed) {
                    for (int i = 0; i < layout.keys.size(); i++)
                        layout.keys.get(i).visible = previous[i];
                    return false;
                }
            }
        } else if (isDirection(key.code) && visible) {
            GamepadTemplate.Key joystick = findKey(layout, GamepadTemplate.JOYSTICK_CODE);
            if (joystick != null) joystick.visible = false;
        }
        return true;
    }

    private static boolean isDirection(int code) {
        return code == -1 || code == -2 || code == -3 || code == -4
                || code == GamepadTemplate.DIAGONAL_UP_LEFT_CODE
                || code == GamepadTemplate.DIAGONAL_UP_RIGHT_CODE
                || code == GamepadTemplate.DIAGONAL_DOWN_LEFT_CODE
                || code == GamepadTemplate.DIAGONAL_DOWN_RIGHT_CODE;
    }

    private static GamepadTemplate.Key findKey(GamepadTemplate.Layout layout, int code) {
        for (GamepadTemplate.Key key : layout.keys) if (key.code == code) return key;
        return null;
    }

    private void cycleSize() {
        if (selected < 0 || selected >= current.keys.size()) {
            Toast.makeText(this, AppLocalization.text(this,
                    "Chạm vào một nút trước."), Toast.LENGTH_SHORT).show();
            return;
        }
        GamepadTemplate.Key key = current.keys.get(selected);
        if (key.code == GamepadTemplate.JOYSTICK_CODE) return;
        int oldSize = key.size;
        key.size = (key.size + 1) % 3;
        boolean fitsGrid = key.x >= 0f && key.y >= 0f
                && key.x + key.width() <= current.columns
                && key.y + key.height() <= current.rows;
        if (fitsGrid && (!gridEnabled
                || GamepadTemplateLibrary.free(current, selected, key.x, key.y))) {
            markUnsaved();
            if (gridEnabled) snapAll(current);
        } else {
            key.size = oldSize;
            Toast.makeText(this, AppLocalization.text(this,
                    "Không đủ chỗ cho cỡ tiếp theo."),
                    Toast.LENGTH_SHORT).show();
        }
        board.invalidate();
    }

    private void saveTemplate() {
        if (savedName != null && (editingId == null || editingId.isEmpty())) {
            Toast.makeText(this, AppLocalization.text(this, "Đã lưu " + savedName),
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        try {
            String resultId;
            if (editingId == null || editingId.isEmpty()) {
                resultId = GamepadTemplateLibrary.saveNew(this, template);
                savedName = GamepadTemplateLibrary.get(this, resultId).name;
                editingId = resultId;
            } else {
                GamepadTemplateLibrary.update(this, editingId, template);
                resultId = editingId;
                savedName = template.name;
            }
            saveTool.setText(AppLocalization.text(this, "Đã lưu"));
            Intent result = new Intent();
            result.putExtra(EXTRA_RESULT_ID, resultId);
            setResult(RESULT_OK, result);
            Toast.makeText(this, AppLocalization.text(this, "Đã lưu " + savedName),
                    Toast.LENGTH_SHORT).show();
            finish();
        } catch (Exception error) {
            Toast.makeText(this, AppLocalization.text(this, error.getMessage() == null
                    ? "Không thể lưu mẫu gamepad." : error.getMessage()),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void markUnsaved() {
        if (savedName == null) return;
        savedName = null;
        if (saveTool != null) saveTool.setText(AppLocalization.text(this, "Lưu"));
    }

    private void snapAll(GamepadTemplate.Layout layout) {
        for (int index = 0; index < layout.keys.size(); index++) {
            GamepadTemplate.Key key = layout.keys.get(index);
            snapOne(layout, index, Math.round(key.x * 2), Math.round(key.y * 2));
        }
    }

    private void snapOne(GamepadTemplate.Layout layout, int index, int targetX, int targetY) {
        GamepadTemplate.Key key = layout.keys.get(index);
        int maxX = Math.max(0, layout.columns - key.width()) * 2;
        int maxY = Math.max(0, layout.rows - key.height()) * 2;
        long best = Long.MAX_VALUE;
        int bestX = Math.round(key.x * 2);
        int bestY = Math.round(key.y * 2);
        for (int y = 0; y <= maxY; y++) {
            for (int x = 0; x <= maxX; x++) {
                if (!GamepadTemplateLibrary.free(layout, index, x / 2f, y / 2f)) continue;
                long dx = x - targetX;
                long dy = y - targetY;
                long distance = dx * dx + dy * dy;
                if (distance < best) {
                    best = distance;
                    bestX = x;
                    bestY = y;
                }
            }
        }
        if (best != Long.MAX_VALUE) {
            key.x = bestX / 2f;
            key.y = bestY / 2f;
        }
    }

    private int dp(float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics()));
    }

    private final class Board extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float gridX;
        private float gridY;
        private float cell;
        private float gridWidth;
        private float gridHeight;
        private float keyGap;
        private float displayLeft;
        private float displayTop;
        private float displayRight;
        private float displayBottom;
        private int dragging = -1;
        private float screenWidth;
        private float screenHeight;

        Board(Activity context) { super(context); }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (current == null || getWidth() <= 0 || getHeight() <= 0) return;
            prepareGeometry();
            canvas.drawColor(BG);
            if (gridEnabled) {
                paint.setColor(1430077770);
                paint.setStrokeWidth(dp(1));
                float halfCell = cell / 2f;
                int firstColumn = (int) Math.ceil((displayLeft - gridX) / halfCell);
                int lastColumn = (int) Math.floor((displayRight - gridX) / halfCell);
                for (int column = firstColumn; column <= lastColumn; column++) {
                    float x = gridX + halfCell * column;
                    canvas.drawLine(x, displayTop, x, displayBottom, paint);
                }
                int firstRow = (int) Math.ceil((displayTop - gridY) / halfCell);
                int lastRow = (int) Math.floor((displayBottom - gridY) / halfCell);
                for (int row = firstRow; row <= lastRow; row++) {
                    float y = gridY + halfCell * row;
                    canvas.drawLine(displayLeft, y, displayRight, y, paint);
                }
            }
            drawKeys(canvas);
        }

        private void prepareGeometry() {
            int[] display = GamepadTemplateLibrary.realDisplaySize(GamepadEditorActivity.this);
            int portraitWidth = Math.min(display[0], display[1]);
            int portraitHeight = Math.max(display[0], display[1]);
            screenWidth = landscape ? portraitHeight : portraitWidth;
            screenHeight = landscape ? portraitWidth : portraitHeight;
            current.screenWidth = Math.round(screenWidth);
            current.screenHeight = Math.round(screenHeight);
            float screenCell = GamepadTemplateLibrary.gridCell(
                    GamepadEditorActivity.this, current,
                    Math.round(screenWidth), Math.round(screenHeight));
            float availableWidth = Math.max(1, getWidth());
            float availableHeight = Math.max(1, getHeight());
            float scale = Math.min(1f, Math.min(
                    availableWidth / screenWidth, availableHeight / screenHeight));
            cell = screenCell * scale;
            gridWidth = current.columns * cell;
            gridHeight = current.rows * cell;
            float scaledScreenWidth = screenWidth * scale;
            float scaledScreenHeight = screenHeight * scale;
            int[] realDisplay = GamepadTemplateLibrary.realDisplaySize(
                    GamepadEditorActivity.this);
            int[] boardLocation = new int[2];
            getLocationOnScreen(boardLocation);
            displayLeft = -boardLocation[0];
            displayTop = -boardLocation[1];
            displayRight = realDisplay[0] - boardLocation[0];
            displayBottom = realDisplay[1] - boardLocation[1];
            float screenLeft = (realDisplay[0] - scaledScreenWidth) / 2f;
            float screenTop = (realDisplay[1] - scaledScreenHeight) / 2f;
            gridX = screenLeft + current.gridOriginXRatio * scaledScreenWidth
                    - boardLocation[0];
            gridY = screenTop + current.gridOriginYRatio * scaledScreenHeight
                    - boardLocation[1];
            keyGap = GamepadTemplateLibrary.gridGap(GamepadEditorActivity.this,
                    Math.round(Math.min(screenWidth, screenHeight)))
                    * Math.min(1f, cell / Math.max(1f, screenCell));
        }

        private void drawKeys(Canvas canvas) {
            for (int index = 0; index < current.keys.size(); index++) {
                GamepadTemplate.Key key = current.keys.get(index);
                if (!key.visible || key.code == GamepadTemplate.JOYSTICK_CODE) continue;
                float left = Math.round(gridX + key.x * cell)
                        + Math.max(0, Math.round(keyGap / 2f));
                float top = Math.round(gridY + key.y * cell)
                        + Math.max(0, Math.round(keyGap / 2f));
                float width = Math.max(1, Math.round(key.width() * cell - keyGap));
                float height = Math.max(1, Math.round(key.height() * cell - keyGap));
                RectF rect = new RectF(left, top, left + width, top + height);
                boolean isSelected = index == selected;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(GamepadControlView.KEY_BG);
                if (key.size == 2) canvas.drawCircle(rect.centerX(), rect.centerY(),
                        Math.min(width, height) / 2f, paint);
                else canvas.drawRoundRect(rect, dp(12), dp(12), paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(isSelected ? 2 : 1));
                paint.setColor(isSelected ? TOOL_SELECTED_STROKE
                        : GamepadControlView.KEY_STROKE);
                if (key.size == 2) canvas.drawCircle(rect.centerX(), rect.centerY(),
                        Math.min(width, height) / 2f, paint);
                else canvas.drawRoundRect(rect, dp(12), dp(12), paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.WHITE);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(Math.max(dp(14), cell * .34f));
                canvas.drawText(key.label, rect.centerX(),
                        rect.centerY() - (paint.ascent() + paint.descent()) / 2f, paint);
            }
            drawJoystick(canvas);
        }

        private void drawJoystick(Canvas canvas) {
            for (GamepadTemplate.Key key : current.keys) {
                if (!key.visible || key.code != GamepadTemplate.JOYSTICK_CODE) continue;
                float left = Math.round(gridX + key.x * cell)
                        + Math.max(0, Math.round(keyGap / 2f));
                float top = Math.round(gridY + key.y * cell)
                        + Math.max(0, Math.round(keyGap / 2f));
                float width = Math.max(1, Math.round(key.width() * cell - keyGap));
                float height = Math.max(1, Math.round(key.height() * cell - keyGap));
                float centerX = left + width / 2f;
                float centerY = top + height / 2f;
                float radius = Math.min(width, height) / 3f;
                float thumbRadius = Math.max(3, Math.round(radius * .8f)) / 2f;
                boolean isSelected = current.keys.indexOf(key) == selected;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(GamepadControlView.KEY_BG);
                canvas.drawCircle(centerX, centerY, radius, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(1, Math.round(radius / 45f)));
                paint.setColor(GamepadControlView.JOYSTICK_STROKE);
                canvas.drawCircle(centerX, centerY, radius, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(GamepadControlView.JOYSTICK_IDLE);
                canvas.drawCircle(centerX, centerY, thumbRadius, paint);
                if (isSelected) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(dp(2));
                    paint.setColor(TOOL_SELECTED_STROKE);
                    canvas.drawRect(gridX + key.x * cell, gridY + key.y * cell,
                            gridX + (key.x + key.width()) * cell,
                            gridY + (key.y + key.height()) * cell, paint);
                }
            }
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            prepareGeometry();
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                dragging = hit(event.getX(), event.getY());
                selected = dragging;
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE && dragging >= 0) {
                GamepadTemplate.Key key = current.keys.get(dragging);
                float x = ((event.getX() - gridX) / cell) - key.width() / 2f;
                float y = ((event.getY() - gridY) / cell) - key.height() / 2f;
                if (gridEnabled) snapOne(current, dragging,
                        Math.round((x + x)), Math.round(y + y));
                else {
                    key.x = Math.max(0, Math.min(current.columns - key.width(), x));
                    key.y = Math.max(0, Math.min(current.rows - key.height(), y));
                }
                markUnsaved();
                invalidate();
                return true;
            }
            if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)
                    && dragging >= 0) {
                dragging = -1;
                return true;
            }
            return true;
        }

        private int hit(float x, float y) {
            for (int index = current.keys.size() - 1; index >= 0; index--) {
                GamepadTemplate.Key key = current.keys.get(index);
                if (!key.visible) continue;
                float left = gridX + key.x * cell;
                float top = gridY + key.y * cell;
                if (x >= left && x <= left + key.width() * cell
                        && y >= top && y <= top + key.height() * cell) return index;
            }
            return -1;
        }
    }
}
