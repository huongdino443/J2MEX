package org.recompile.freej2me.lite;

import android.app.Activity;
import android.graphics.Rect;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.WindowInsets;
import android.widget.ScrollView;

/** Shared safe-area sizing and scroll fitting for app-owned modal popups. */
final class AppPopupViewport {
    private AppPopupViewport() { }

    static View safeRoot(Activity activity) {
        if (activity instanceof MainActivity)
            return ((MainActivity) activity).popupSafeRoot();
        if (activity instanceof GameSettingsActivity)
            return ((GameSettingsActivity) activity).popupSafeRoot();
        View contentRoot = activity.findViewById(android.R.id.content);
        if (contentRoot instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) contentRoot;
            if (group.getChildCount() == 1) return group.getChildAt(0);
        }
        return contentRoot;
    }

    static int availableHeight(Activity activity) {
        return availableHeight(activity, safeRoot(activity));
    }

    static int availableHeight(Activity activity, View safeRoot) {
        if (safeRoot != null && safeRoot.getHeight() > 0) {
            int[] insets = systemInsets(activity);
            int topInset = Math.max(safeRoot.getPaddingTop(), insets[0]);
            int bottomInset = Math.max(safeRoot.getPaddingBottom(), insets[1]);
            int height = safeRoot.getHeight() - topInset - bottomInset;
            if (height > 0) return height;
        }
        int[] insets = systemInsets(activity);
        View decor = activity.getWindow().getDecorView();
        int height = decor.getHeight() - insets[0] - insets[1];
        if (height > 0) return height;
        Rect visibleFrame = new Rect();
        decor.getWindowVisibleDisplayFrame(visibleFrame);
        if (visibleFrame.height() > 0) return visibleFrame.height();
        return Math.max(0, activity.getResources().getDisplayMetrics().heightPixels
                - insets[0] - insets[1]);
    }

    static int availableWidth(Activity activity) {
        return availableWidth(activity, safeRoot(activity));
    }

    static int availableWidth(Activity activity, View safeRoot) {
        if (safeRoot != null && safeRoot.getWidth() > 0) {
            int width = safeRoot.getWidth() - safeRoot.getPaddingLeft()
                    - safeRoot.getPaddingRight();
            if (width > 0) return width;
        }
        int[] insets = systemInsets(activity);
        View decor = activity.getWindow().getDecorView();
        int width = decor.getWidth() - insets[2] - insets[3];
        if (width > 0) return width;
        Rect visibleFrame = new Rect();
        decor.getWindowVisibleDisplayFrame(visibleFrame);
        if (visibleFrame.width() > 0) return visibleFrame.width();
        return Math.max(0, activity.getResources().getDisplayMetrics().widthPixels
                - insets[2] - insets[3]);
    }

    static int popupWidth(Activity activity) {
        int safeWidth = availableWidth(activity);
        int edgeGutters = dp(activity, AppPopupDimensions.SCREEN_EDGE_GUTTER_DP * 2);
        return Math.max(0, Math.min(dp(activity, AppPopupDimensions.MAX_POPUP_WIDTH_DP),
                safeWidth - edgeGutters));
    }

    static int verticalCenterOffset(Activity activity) {
        if (activity instanceof GameSettingsActivity) {
            int[] insets = systemInsets(activity);
            return Math.round((insets[0] - insets[1]) * 0.5f);
        }
        View safeRoot = safeRoot(activity);
        if (safeRoot != null && safeRoot.getHeight() > 0) {
            int[] insets = systemInsets(activity);
            int topInset = Math.max(safeRoot.getPaddingTop(), insets[0]);
            int bottomInset = Math.max(safeRoot.getPaddingBottom(), insets[1]);
            return Math.round((topInset - bottomInset) * 0.5f);
        }
        int[] insets = systemInsets(activity);
        return Math.round((insets[0] - insets[1]) * 0.5f);
    }

    static int maxPanelHeight(Activity activity, int availableHeight) {
        int clearanceDp = AppPopupDimensions.MODAL_VERTICAL_EDGE_CLEARANCE_DP;
        boolean landscape = activity.getResources().getConfiguration().orientation
                == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        boolean standardizedPopupFamily = activity instanceof GameSettingsActivity
                || activity instanceof MainActivity;
        if (landscape && standardizedPopupFamily) {
            clearanceDp = AppPopupDimensions.LANDSCAPE_MODAL_VERTICAL_EDGE_CLEARANCE_DP;
        }
        int clearance = dp(activity, clearanceDp * 2);
        return Math.max(0, availableHeight - clearance);
    }

    static int fitScrollView(Activity activity, View panel, ScrollView scroll,
            int popupWidth, int availableHeight, int portraitScrollCapDp) {
        View viewport = findScrollViewport(panel, scroll);
        ViewGroup.LayoutParams params = viewport.getLayoutParams();
        if (params == null) return 0;

        params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        viewport.setLayoutParams(params);
        panel.measure(View.MeasureSpec.makeMeasureSpec(popupWidth, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));

        int naturalScrollHeight = viewport.getMeasuredHeight();
        int fixedChromeHeight = Math.max(0, panel.getMeasuredHeight() - naturalScrollHeight);
        int maxScrollHeight = Math.max(0,
                maxPanelHeight(activity, availableHeight) - fixedChromeHeight);
        boolean portrait = activity.getResources().getConfiguration().orientation
                != android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        if (portrait && portraitScrollCapDp > 0)
            maxScrollHeight = Math.min(maxScrollHeight, dp(activity, portraitScrollCapDp));

        int fittedHeight = Math.min(naturalScrollHeight, maxScrollHeight);
        params.height = fittedHeight < naturalScrollHeight
                ? fittedHeight : ViewGroup.LayoutParams.WRAP_CONTENT;
        viewport.setLayoutParams(params);
        panel.measure(View.MeasureSpec.makeMeasureSpec(popupWidth, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        return fittedHeight;
    }

    private static View findScrollViewport(View panel, ScrollView scroll) {
        View viewport = scroll;
        ViewParent parent = viewport.getParent();
        while (parent instanceof ViewGroup && parent != panel) {
            viewport = (View) parent;
            parent = viewport.getParent();
        }
        return parent == panel ? viewport : scroll;
    }

    private static int[] systemInsets(Activity activity) {
        int[] result = new int[4]; // top, bottom, left, right
        View decor = activity.getWindow().getDecorView();
        WindowInsets insets = decor.getRootWindowInsets();
        if (insets == null) return result;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            android.graphics.Insets safe = insets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars()
                            | WindowInsets.Type.displayCutout());
            result[0] = safe.top;
            result[1] = safe.bottom;
            result[2] = safe.left;
            result[3] = safe.right;
            return result;
        }
        result[0] = Math.max(insets.getStableInsetTop(), insets.getSystemWindowInsetTop());
        result[1] = Math.max(insets.getStableInsetBottom(), insets.getSystemWindowInsetBottom());
        result[2] = Math.max(insets.getStableInsetLeft(), insets.getSystemWindowInsetLeft());
        result[3] = Math.max(insets.getStableInsetRight(), insets.getSystemWindowInsetRight());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            android.view.DisplayCutout cutout = insets.getDisplayCutout();
            if (cutout != null) {
                result[0] = Math.max(result[0], cutout.getSafeInsetTop());
                result[1] = Math.max(result[1], cutout.getSafeInsetBottom());
                result[2] = Math.max(result[2], cutout.getSafeInsetLeft());
                result[3] = Math.max(result[3], cutout.getSafeInsetRight());
            }
        }
        return result;
    }

    private static int dp(Activity activity, int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
