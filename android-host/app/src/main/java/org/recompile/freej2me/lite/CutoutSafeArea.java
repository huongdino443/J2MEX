package org.recompile.freej2me.lite;

import android.content.Context;
import android.graphics.Point;
import android.os.Build;
import android.view.Display;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;

/** Lets eligible app backgrounds extend behind display cutouts while keeping content inset. */
final class CutoutSafeArea {
    private CutoutSafeArea() { }

    static boolean shouldApplyCameraSafeArea(Context context) {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                && isDisplayWiderThan16By9(context);
    }

    static boolean isDisplayWiderThan16By9(Context context) {
        if (context == null) return false;
        Object service = context.getSystemService(Context.WINDOW_SERVICE);
        if (!(service instanceof WindowManager)) return false;
        Display display = ((WindowManager) service).getDefaultDisplay();
        if (display == null) return false;
        Point displaySize = new Point();
        display.getRealSize(displaySize);
        int shortSide = Math.min(displaySize.x, displaySize.y);
        int longSide = Math.max(displaySize.x, displaySize.y);
        return shortSide > 0 && (long) longSide * 9L > (long) shortSide * 16L;
    }

    static boolean isDisplayAtMost16By9(Context context) {
        if (context == null) return false;
        Object service = context.getSystemService(Context.WINDOW_SERVICE);
        if (!(service instanceof WindowManager)) return false;
        Display display = ((WindowManager) service).getDefaultDisplay();
        if (display == null) return false;
        Point displaySize = new Point();
        display.getRealSize(displaySize);
        int shortSide = Math.min(displaySize.x, displaySize.y);
        int longSide = Math.max(displaySize.x, displaySize.y);
        return shortSide > 0 && (long) longSide * 9L <= (long) shortSide * 16L;
    }

    static void configureWindow(Window window) {
        View decor = window.getDecorView();
        decor.setSystemUiVisibility(decor.getSystemUiVisibility()
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams attributes = window.getAttributes();
            int mode = shouldApplyCameraSafeArea(decor.getContext())
                    ? Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                            ? WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                            : WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    : WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;
            if (attributes.layoutInDisplayCutoutMode != mode) {
                attributes.layoutInDisplayCutoutMode = mode;
                window.setAttributes(attributes);
            }
        }

        if (Build.VERSION.SDK_INT >= 29) {
            window.setStatusBarContrastEnforced(false);
            window.setNavigationBarContrastEnforced(false);
        }
    }

    static void install(View contentRoot) {
        install(contentRoot, false);
    }

    static void install(View contentRoot, boolean reserveNavigationBars) {
        final int baseLeft = contentRoot.getPaddingLeft();
        final int baseTop = contentRoot.getPaddingTop();
        final int baseRight = contentRoot.getPaddingRight();
        final int baseBottom = contentRoot.getPaddingBottom();
        contentRoot.setOnApplyWindowInsetsListener((view, insets) -> {
            int safeLeft = 0;
            int safeTop = 0;
            int safeRight = 0;
            int safeBottom = 0;
            int navigationLeft = 0;
            int navigationRight = 0;
            int navigationBottom = 0;
            if (shouldApplyCameraSafeArea(contentRoot.getContext())) {
                android.view.DisplayCutout cutout = insets.getDisplayCutout();
                if (cutout != null) {
                    safeLeft = cutout.getSafeInsetLeft();
                    safeTop = cutout.getSafeInsetTop();
                    safeRight = cutout.getSafeInsetRight();
                    safeBottom = cutout.getSafeInsetBottom();
                }
            }
            if (reserveNavigationBars) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    android.graphics.Insets navigationInsets =
                            insets.getInsets(WindowInsets.Type.navigationBars());
                    navigationLeft = Math.max(navigationInsets.left,
                            insets.getStableInsetLeft());
                    navigationRight = Math.max(navigationInsets.right,
                            insets.getStableInsetRight());
                    navigationBottom = Math.max(navigationInsets.bottom,
                            insets.getStableInsetBottom());
                } else {
                    navigationLeft = Math.max(insets.getStableInsetLeft(),
                            insets.getSystemWindowInsetLeft());
                    navigationRight = Math.max(insets.getStableInsetRight(),
                            insets.getSystemWindowInsetRight());
                    navigationBottom = Math.max(insets.getStableInsetBottom(),
                            insets.getSystemWindowInsetBottom());
                }
                if (navigationLeft == 0 && navigationRight == 0 && navigationBottom == 0) {
                    boolean landscape = contentRoot.getResources().getConfiguration().orientation
                            == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
                    String dimensionName = landscape
                            ? "navigation_bar_width" : "navigation_bar_height";
                    int dimensionId = contentRoot.getResources().getIdentifier(
                            dimensionName, "dimen", "android");
                    if (dimensionId != 0) {
                        int fallbackInset = contentRoot.getResources()
                                .getDimensionPixelSize(dimensionId);
                        if (landscape) navigationRight = fallbackInset;
                        else navigationBottom = fallbackInset;
                    }
                }
            }
            int statusBarInset = insets.getStableInsetTop();
            if (statusBarInset <= 0) statusBarInset = insets.getSystemWindowInsetTop();
            int contentTop = Math.max(Math.max(0, statusBarInset), safeTop);
            int left = baseLeft + Math.max(safeLeft, navigationLeft);
            int top = baseTop + contentTop;
            int right = baseRight + Math.max(safeRight, navigationRight);
            int imeBottom = 0;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (insets.isVisible(WindowInsets.Type.ime()))
                    imeBottom = insets.getInsets(WindowInsets.Type.ime()).bottom;
            } else {
                int systemBottom = Math.max(0, insets.getSystemWindowInsetBottom());
                int stableBottom = Math.max(0, insets.getStableInsetBottom());
                int possibleImeBottom = systemBottom - stableBottom;
                int minimumImeInset = Math.round(
                        80f * contentRoot.getResources().getDisplayMetrics().density);
                if (possibleImeBottom > minimumImeInset)
                    imeBottom = possibleImeBottom;
            }
            int bottom = baseBottom + Math.max(Math.max(safeBottom, navigationBottom),
                    imeBottom);
            if (view.getPaddingLeft() != left || view.getPaddingTop() != top
                    || view.getPaddingRight() != right || view.getPaddingBottom() != bottom) {
                view.setPadding(left, top, right, bottom);
            }
            return insets;
        });
    }
}
