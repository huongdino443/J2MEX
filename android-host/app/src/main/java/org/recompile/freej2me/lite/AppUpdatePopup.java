package org.recompile.freej2me.lite;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.text.style.LeadingMarginSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;

import eightbitlab.com.blurview.BlurTarget;
import eightbitlab.com.blurview.BlurView;
import eightbitlab.com.blurview.BlurViewFacade;
import java.util.ArrayList;
import java.util.WeakHashMap;
/** App-styled popup and progress surfaces for update checks and downloads. */
final class AppUpdatePopup {
    private static final int COLOR_SURFACE = 0xFF192434;
    private static final int COLOR_TEXT = 0xFFE8EFF7;
    private static final int COLOR_MUTED = 0x80FFFFFF;
    private static final int COLOR_ACCENT = 0xFFB9C3FF;
    private static final int COLOR_BORDER = 0xFF3D4A5E;
    private static final WeakHashMap<Activity, ActivePopup> ACTIVE_POPUPS = new WeakHashMap<>();

    private AppUpdatePopup() {}

    private static final class ActivePopup {
        final PopupWindow window;
        final View panel;
        final ScrollView scroll;

        ActivePopup(PopupWindow window, View panel, ScrollView scroll) {
            this.window = window;
            this.panel = panel;
            this.scroll = scroll;
        }
    }

    static void onConfigurationChanged(Activity activity) {
        ActivePopup active = ACTIVE_POPUPS.get(activity);
        if (active == null || activity.isFinishing() || activity.isDestroyed()) return;
        View contentRoot = activity.findViewById(android.R.id.content);
        if (contentRoot == null) return;
        runAfterNextLayout(contentRoot, () -> {
            if (ACTIVE_POPUPS.get(activity) != active || !active.window.isShowing()
                    || activity.isFinishing() || activity.isDestroyed()) return;
            int popupWidth = AppPopupViewport.popupWidth(activity);
            if (active.scroll != null) {
                AppPopupViewport.fitScrollView(activity, active.panel, active.scroll,
                        popupWidth, AppPopupViewport.availableHeight(activity), 0);
            }
            active.window.update(0, AppPopupViewport.verticalCenterOffset(activity),
                    popupWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
        });
    }

    private static void runAfterNextLayout(View view, Runnable action) {
        android.view.ViewTreeObserver observer = view.getViewTreeObserver();
        if (!observer.isAlive()) {
            view.post(action);
            return;
        }
        android.view.ViewTreeObserver.OnPreDrawListener[] listener =
                new android.view.ViewTreeObserver.OnPreDrawListener[1];
        listener[0] = () -> {
            android.view.ViewTreeObserver current = view.getViewTreeObserver();
            if (current.isAlive()) current.removeOnPreDrawListener(listener[0]);
            view.post(action);
            return true;
        };
        observer.addOnPreDrawListener(listener[0]);
        view.requestLayout();
    }

    static final class Action {
        final String label;
        final boolean accent;
        final Runnable onClick;

        Action(String label, boolean accent, Runnable onClick) {
            this.label = label;
            this.accent = accent;
            this.onClick = onClick;
        }
    }

    static final class ProgressPopup {
        private final PopupWindow popup;
        private final ProgressBar progress;
        private final TextView percentage;

        ProgressPopup(PopupWindow popup, ProgressBar progress, TextView percentage) {
            this.popup = popup;
            this.progress = progress;
            this.percentage = percentage;
        }

        void setProgress(int value) {
            if (progress == null) return;
            if (value < 0) {
                progress.setIndeterminate(true);
                if (percentage != null) percentage.setText("");
            } else {
                progress.setIndeterminate(false);
                progress.setProgress(Math.max(0, Math.min(100, value)));
                if (percentage != null) percentage.setText(value + "%");
            }
        }

        void dismiss() {
            if (popup.isShowing()) popup.dismiss();
        }
    }

    static ProgressPopup showChecking(Activity activity) {
        LinearLayout panel = modalPanel(activity, "Cập nhật");
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(activity, 16), 0, 0);

        ProgressBar spinner = new ProgressBar(activity);
        spinner.setIndeterminate(true);
        tintIndeterminate(spinner);
        row.addView(spinner, new LinearLayout.LayoutParams(dp(activity, 28), dp(activity, 28)));

        TextView label = bodyText(activity, AppLocalization.text(
                activity, "Đang kiểm tra cập nhật…"));
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        labelParams.leftMargin = dp(activity, 14);
        row.addView(label, labelParams);
        panel.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return new ProgressPopup(showModal(activity, panel, false), null, null);
    }

    static ProgressPopup showDownloading(Activity activity) {
        LinearLayout panel = modalPanel(activity, "Cập nhật");
        TextView label = bodyText(activity, AppLocalization.text(activity, "Đang tải APK…"));
        label.setPadding(0, dp(activity, 12), 0, 0);
        panel.addView(label, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ProgressBar progress = new ProgressBar(activity, null,
                android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgress(0);
        progress.setIndeterminate(true);
        tintProgress(progress);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 6));
        progressParams.topMargin = dp(activity, 20);
        panel.addView(progress, progressParams);

        TextView percentage = bodyText(activity, "");
        percentage.setTextColor(COLOR_MUTED);
        LinearLayout.LayoutParams percentageParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        percentageParams.topMargin = dp(activity, 6);
        panel.addView(percentage, percentageParams);
        return new ProgressPopup(showModal(activity, panel, false), progress, percentage);
    }

    static void showAutomaticPrompt(Activity activity, AppUpdateManager.Release release) {
        String message = releaseMessage(release);
        showMessage(activity, "Đã có bản cập nhật mới!", message, true, false, true,
                new Action("Nhắc lại sau", false,
                        () -> AppUpdateManager.remindAutomaticUpdateLater(activity)),
                new Action("Tải về", true, () -> AppUpdateUi.download(activity, release)));
    }

    static void showManualRelease(Activity activity, AppUpdateManager.Release release) {
        String message = releaseMessage(release);
        showMessage(activity, "Đã có bản cập nhật mới!", message, true, true, true,
                new Action("Github", true,
                        () -> AppUpdateUi.openReleasePage(activity, release)),
                new Action("Hủy", false, null),
                new Action("Tải về", true,
                        () -> AppUpdateUi.download(activity, release)));
    }

    static void showMessage(Activity activity, String title, String message,
            boolean scrollable, boolean dismissOnOutside, Action... actions) {
        showMessage(activity, title, message, scrollable, dismissOnOutside, false, actions);
    }

    static void showResultMessage(Activity activity, String title, String message,
            boolean scrollable, boolean dismissOnOutside, Action... actions) {
        showMessage(activity, title, message, scrollable, dismissOnOutside, false, actions);
    }

    private static void showMessage(Activity activity, String title, String message,
            boolean scrollable, boolean dismissOnOutside, boolean markdown, Action... actions) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        LinearLayout panel = modalPanel(activity, title);
        addMessageBody(activity, panel, message, scrollable, markdown);
        panel.setPadding(dp(activity, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(activity, AppPopupDimensions.CONTENT_POPUP_TOP_PADDING_DP),
                dp(activity, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(activity, AppPopupDimensions.CONTENT_POPUP_BOTTOM_PADDING_DP));

        ArrayList<TextView> buttons = new ArrayList<>(actions.length);
        if (actions.length > 0) {
            if (actions.length == 1) {
                TextView button = actionButton(activity, actions[0].label, actions[0].accent);
                AppPopupFooter.add(activity, panel, null, null, button);
                buttons.add(button);
            } else if (actions.length == 2) {
                TextView cancel = actionButton(activity, actions[0].label, actions[0].accent);
                TextView primary = actionButton(activity, actions[1].label, actions[1].accent);
                AppPopupFooter.add(activity, panel, null, cancel, primary);
                buttons.add(cancel);
                buttons.add(primary);
            } else if (actions.length == 3) {
                TextView left = actionButton(activity, actions[0].label, actions[0].accent);
                TextView cancel = actionButton(activity, actions[1].label, actions[1].accent);
                TextView primary = actionButton(activity, actions[2].label, actions[2].accent);
                AppPopupFooter.add(activity, panel, left, cancel, primary);
                buttons.add(left);
                buttons.add(cancel);
                buttons.add(primary);
            } else {
                LinearLayout actionRow = new LinearLayout(activity);
                actionRow.setOrientation(LinearLayout.HORIZONTAL);
                actionRow.setGravity(Gravity.CENTER_VERTICAL);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(activity, AppPopupDimensions.FOOTER_HEIGHT_DP));
                rowParams.topMargin = dp(activity,
                        AppPopupDimensions.FOOTER_TOP_GAP_DP);
                rowParams.leftMargin = dp(activity,
                        AppPopupDimensions.FOOTER_EDGE_CLEARANCE_DP) - panel.getPaddingLeft();
                rowParams.rightMargin = dp(activity,
                        AppPopupDimensions.FOOTER_EDGE_CLEARANCE_DP) - panel.getPaddingRight();
                rowParams.bottomMargin = dp(activity,
                        AppPopupDimensions.FOOTER_EDGE_CLEARANCE_DP) - panel.getPaddingBottom();
                panel.addView(actionRow, rowParams);
                for (int i = 0; i < actions.length; i++) {
                    Action action = actions[i];
                    TextView button = actionButton(activity, action.label, action.accent);
                    int horizontalGravity = i == 0 ? Gravity.START : Gravity.END;
                    button.setGravity(horizontalGravity | Gravity.CENTER_VERTICAL);
                    button.setMinimumHeight(dp(activity,
                            AppPopupDimensions.FOOTER_HEIGHT_DP));
                    LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                    actionRow.addView(button, buttonParams);
                    buttons.add(button);
                }
            }
        }

        ScrollView scroll = findPopupScrollView(panel);
        if (scroll != null && actions.length > 0) {
            ScrollCueOverlay.installAtFooterSeam(activity, panel, scroll,
                    AppPopupDimensions.FOOTER_TOP_GAP_DP,
                    updatePopupGlassBlurTarget(activity));
        }

        PopupWindow popup = showModal(activity, panel, dismissOnOutside);
        for (int i = 0; i < actions.length; i++) {
            Action action = actions[i];
            buttons.get(i).setOnClickListener(view -> {
                popup.dismiss();
                if (action.onClick != null) action.onClick.run();
            });
        }
    }

    private static String releaseMessage(AppUpdateManager.Release release) {
        String notes = release.notes == null ? "" : release.notes.trim();
        if (!notes.isEmpty()) return notes;
        String version = release.tag == null ? "" : release.tag.trim();
        if (version.startsWith("v") || version.startsWith("V")) version = version.substring(1);
        return "## J2MEX " + version;
    }

    private static void addMessageBody(Activity activity, LinearLayout panel,
            String message, boolean scrollable, boolean markdown) {
        CharSequence content = AppLocalization.text(activity, message);
        if (markdown) content = formatReleaseMarkdown(activity, content.toString());
        TextView body = bodyText(activity, content);
        if (markdown) body.setTextIsSelectable(true);
        int popupWidth = AppPopupViewport.popupWidth(activity);
        int bodyWidth = Math.max(0, popupWidth
                - dp(activity, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP * 2));
        body.measure(View.MeasureSpec.makeMeasureSpec(bodyWidth, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int measuredBodyHeight = body.getMeasuredHeight();
        int maxBodyHeight = maxUpdateBodyHeight(activity);
        if (scrollable || measuredBodyHeight > maxBodyHeight) {
            ScrollView scroll = new EdgeFadeScrollView(activity);
            scroll.setFillViewport(false);
            scroll.setVerticalScrollBarEnabled(false);
            scroll.addView(body, new ScrollView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            int maxHeight = Math.max(0, Math.min(maxBodyHeight, measuredBodyHeight));
            LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, maxHeight);
            scrollParams.topMargin = dp(activity, AppPopupDimensions.CONTENT_POPUP_BODY_TOP_GAP_DP);
            panel.addView(scroll, scrollParams);
        } else {
            body.setPadding(0, dp(activity, AppPopupDimensions.CONTENT_POPUP_BODY_TOP_GAP_DP),
                    0, 0);
            panel.addView(body, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private static int maxUpdateBodyHeight(Activity activity) {
        View contentRoot = activity.findViewById(android.R.id.content);
        int availableHeight = AppPopupViewport.availableHeight(activity);
        int fixedDp = AppPopupDimensions.UPDATE_POPUP_FIXED_CHROME_DP;
        int availableBodyHeight = AppPopupViewport.maxPanelHeight(activity, availableHeight)
                - dp(activity, fixedDp);
        return Math.max(0, availableBodyHeight);
    }

    private static LinearLayout modalPanel(Activity activity, String title) {
        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(activity, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(activity, AppPopupDimensions.UPDATE_PANEL_TOP_PADDING_DP),
                dp(activity, AppPopupDimensions.PANEL_HORIZONTAL_PADDING_DP),
                dp(activity, AppPopupDimensions.PANEL_BOTTOM_PADDING_DP));
        GradientDrawable background = new GradientDrawable();
        background.setColor(COLOR_SURFACE);
        background.setCornerRadius(dp(activity, AppPopupDimensions.UPDATE_PANEL_CORNER_RADIUS_DP));
        background.setStroke(dp(activity, 1), Color.TRANSPARENT);
        panel.setBackground(background);
        panel.setElevation(0);

        TextView heading = new TextView(activity);
        heading.setText(AppLocalization.text(activity, title));
        heading.setTextColor(COLOR_TEXT);
        heading.setTextSize(18);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        panel.addView(heading, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return panel;
    }

    private static CharSequence formatReleaseMarkdown(Activity activity, String markdown) {
        SpannableStringBuilder formatted = new SpannableStringBuilder();
        String[] lines = markdown.split("\\r?\\n", -1);
        for (int index = 0; index < lines.length; index++) {
            String line = lines[index];
            int headingLevel = 0;
            while (headingLevel < line.length() && line.charAt(headingLevel) == '#')
                headingLevel++;
            boolean heading = headingLevel > 0 && headingLevel < line.length()
                    && Character.isWhitespace(line.charAt(headingLevel));
            if (heading) line = line.substring(headingLevel).trim();

            boolean listItem = false;
            String listPrefix = "";
            if (!heading && (line.startsWith("- ") || line.startsWith("* "))) {
                listItem = true;
                listPrefix = "\u2022 ";
                line = line.substring(2);
            } else if (!heading) {
                int period = line.indexOf(". ");
                if (period > 0 && line.substring(0, period).matches("\\d+")) {
                    listItem = true;
                    listPrefix = line.substring(0, period + 2);
                    line = line.substring(period + 2);
                }
            }

            int paragraphStart = formatted.length();
            if (!listPrefix.isEmpty()) formatted.append(listPrefix);
            appendInlineMarkdown(formatted, line);
            if (heading) {
                formatted.setSpan(new StyleSpan(Typeface.BOLD), paragraphStart,
                        formatted.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                float scale = headingLevel <= 2 ? 1.25f : headingLevel <= 4 ? 1.12f : 1.05f;
                formatted.setSpan(new RelativeSizeSpan(scale), paragraphStart,
                        formatted.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            if (index < lines.length - 1) formatted.append('\n');
            if (listItem) {
                formatted.setSpan(new LeadingMarginSpan.Standard(0, dp(activity, 18)),
                        paragraphStart, formatted.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return formatted;
    }

    private static void appendInlineMarkdown(SpannableStringBuilder output, String text) {
        int cursor = 0;
        while (cursor < text.length()) {
            int start = text.indexOf("**", cursor);
            if (start < 0) {
                output.append(text.substring(cursor));
                break;
            }
            int end = text.indexOf("**", start + 2);
            if (end < 0) {
                output.append(text.substring(cursor));
                break;
            }
            output.append(text.substring(cursor, start));
            int boldStart = output.length();
            output.append(text.substring(start + 2, end));
            output.setSpan(new StyleSpan(Typeface.BOLD), boldStart, output.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            cursor = end + 2;
        }
    }

    private static TextView bodyText(Activity activity, CharSequence text) {
        TextView body = new TextView(activity);
        body.setText(text);
        body.setTextColor(COLOR_TEXT);
        body.setTextSize(14);
        body.setLineSpacing(dp(activity, 2), 1f);
        return body;
    }

    private static TextView actionButton(Activity activity, String label, boolean accent) {
        TextView button = new TextView(activity);
        button.setText(AppLocalization.text(activity, label));
        button.setTextColor(accent ? COLOR_ACCENT : COLOR_MUTED);
        button.setTextSize(14);
        button.setTypeface(Typeface.create("sans-serif-medium",
                accent ? Typeface.BOLD : Typeface.NORMAL));
        button.setGravity(Gravity.CENTER);
        button.setBackgroundColor(Color.TRANSPARENT);
        button.setPadding(dp(activity, AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP),
                dp(activity, AppPopupDimensions.SPACE_2_DP),
                dp(activity, AppPopupDimensions.ACTION_HORIZONTAL_PADDING_DP),
                dp(activity, AppPopupDimensions.SPACE_2_DP));
        button.setMinHeight(dp(activity, AppPopupDimensions.CONTENT_POPUP_FOOTER_HEIGHT_DP));
        button.setClickable(true);
        button.setFocusable(true);
        if (isFrostedGlassActive(activity)) {
            button.setBackground(rounded(activity, Color.TRANSPARENT,
                    dp(activity, 12), Color.TRANSPARENT));
            button.setOnFocusChangeListener((view, focused) -> view.setBackground(rounded(
                    activity, focused ? 0x22FFFFFF : Color.TRANSPARENT,
                    dp(activity, 12), focused ? 0xFF8797EF : Color.TRANSPARENT)));
        }
        return button;
    }

    private static PopupWindow showModal(Activity activity, View panel, boolean dismissOnOutside) {
        AppPopupScrollbars.hide(panel);
        FrameLayout contentRoot = activity.findViewById(android.R.id.content);
        RuntimeActivity runtimeActivity = activity instanceof RuntimeActivity
                ? (RuntimeActivity) activity : null;
        AppPopupDimLayer popupDim = new AppPopupDimLayer(activity, 0x80000000,
                AppPopupDimensions.UPDATE_PANEL_CORNER_RADIUS_DP);
        contentRoot.addView(popupDim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        int popupWidth = AppPopupViewport.popupWidth(activity);
        ScrollView scroll = findPopupScrollView(panel);
        if (scroll != null) {
            AppPopupViewport.fitScrollView(activity, panel, scroll, popupWidth,
                    AppPopupViewport.availableHeight(activity), 0);
        }
        BlurTarget blurTarget = updatePopupGlassBlurTarget(activity);
        View popupContent = panel;
        final BlurViewFacade[] glassController = new BlurViewFacade[1];
        final BlurView[] runtimeGlassView = new BlurView[1];
        if (blurTarget != null) {
            int cornerRadius = AppPopupDimensions.UPDATE_PANEL_CORNER_RADIUS_DP;
            panel.setBackground(new ColorDrawable(Color.TRANSPARENT));
            panel.setClipToOutline(true);
            panel.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            panel.setElevation(0);

            FrameLayout glassContainer = new FrameLayout(activity);
            GradientDrawable containerShape = new GradientDrawable();
            containerShape.setColor(Color.TRANSPARENT);
            containerShape.setCornerRadius(dp(activity, cornerRadius));
            glassContainer.setBackground(containerShape);
            glassContainer.setClipToOutline(true);
            glassContainer.setOutlineProvider(ViewOutlineProvider.BACKGROUND);

            BlurView glass = new BlurView(activity);
            GradientDrawable glassShape = new GradientDrawable();
            glassShape.setColor(Color.TRANSPARENT);
            glassShape.setCornerRadius(dp(activity, cornerRadius));
            glass.setBackground(glassShape);
            glass.setClipToOutline(true);
            glass.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            glass.setClickable(false);
            glass.setFocusable(false);
            glass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            glassController[0] = glass.setupWith(blurTarget)
                    .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                    .setBlurRadius(GlassEffectLevels.blurRadius(GlassEffectLevels.POPUP))
                    .setOverlayColor(GlassEffectLevels.overlayColor(GlassEffectLevels.POPUP))
                    .setBlurAutoUpdate(true);
            if (runtimeActivity != null) {
                runtimeGlassView[0] = glass;
                runtimeActivity.registerRuntimePopupGlassBlurView(glass);
            }
            glassContainer.addView(glass, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            glassContainer.addView(panel, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            popupContent = glassContainer;
        }
        PopupWindow popup = new PopupWindow(popupContent, popupWidth,
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        ActivePopup active = new ActivePopup(popup, panel, findPopupScrollView(panel));
        ACTIVE_POPUPS.put(activity, active);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setElevation(0);
        popup.setOutsideTouchable(dismissOnOutside);
        popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
        popup.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if (dismissOnOutside) popupDim.setOnClickListener(view -> popup.dismiss());
        popup.setOnDismissListener(() -> {
            if (ACTIVE_POPUPS.get(activity) == active) ACTIVE_POPUPS.remove(activity);
            if (glassController[0] != null) glassController[0].setBlurAutoUpdate(false);
            if (runtimeActivity != null && runtimeGlassView[0] != null)
                runtimeActivity.unregisterRuntimePopupGlassBlurView(runtimeGlassView[0]);
            if (popupDim.getParent() instanceof ViewGroup) {
                ((ViewGroup) popupDim.getParent()).removeView(popupDim);
            }
        });
        popup.showAtLocation(contentRoot, Gravity.CENTER, 0,
                AppPopupViewport.verticalCenterOffset(activity));
        popupDim.attach(popup, contentRoot);
        return popup;
    }

    private static ScrollView findPopupScrollView(View view) {
        if (view instanceof ScrollView) return (ScrollView) view;
        if (!(view instanceof ViewGroup)) return null;
        ViewGroup group = (ViewGroup) view;
        for (int index = 0; index < group.getChildCount(); index++) {
            ScrollView found = findPopupScrollView(group.getChildAt(index));
            if (found != null) return found;
        }
        return null;
    }

    private static BlurTarget updatePopupGlassBlurTarget(Activity activity) {
        if (activity instanceof MainActivity)
            return ((MainActivity) activity).updatePopupGlassBlurTarget();
        if (activity instanceof RuntimeActivity)
            return ((RuntimeActivity) activity).updatePopupGlassBlurTarget();
        return null;
    }

    private static void tintIndeterminate(ProgressBar progress) {
        if (Build.VERSION.SDK_INT >= 21) {
            progress.setIndeterminateTintList(ColorStateList.valueOf(COLOR_ACCENT));
        }
    }

    private static void tintProgress(ProgressBar progress) {
        if (Build.VERSION.SDK_INT >= 21) {
            progress.setProgressTintList(ColorStateList.valueOf(COLOR_ACCENT));
            progress.setIndeterminateTintList(ColorStateList.valueOf(COLOR_ACCENT));
            progress.setProgressBackgroundTintList(
                    ColorStateList.valueOf(0x663D4A5E));
        }
    }

    private static int dp(Activity activity, int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private static boolean isFrostedGlassActive(Activity activity) {
        if (activity instanceof RuntimeActivity)
            return ((RuntimeActivity) activity).isRuntimeFrostedGlassActive();
        return AppPreferences.frostedGlassEnabled(activity);
    }

    private static GradientDrawable rounded(Activity activity, int fillColor,
            int cornerRadiusPx, int strokeColor) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fillColor);
        shape.setCornerRadius(cornerRadiusPx);
        shape.setStroke(Math.max(1, dp(activity, 1)), strokeColor);
        return shape;
    }
}
