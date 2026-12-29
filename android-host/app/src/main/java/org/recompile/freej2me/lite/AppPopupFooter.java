package org.recompile.freej2me.lite;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

/** Shared footer geometry and action order for app-owned popup panels. */
final class AppPopupFooter {
    private AppPopupFooter() { }

    static LinearLayout add(Context context, LinearLayout panel, View leftAction,
            View cancelAction, View primaryAction) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClipChildren(false);
        row.setClipToPadding(false);

        if (leftAction != null) addAction(context, row, leftAction);
        boolean hasRightActions = cancelAction != null || primaryAction != null;
        if (hasRightActions) {
            row.addView(new View(context), new LinearLayout.LayoutParams(
                    0, dp(context, 1), 1f));
            if (cancelAction != null) addAction(context, row, cancelAction);
            if (primaryAction != null) {
                if (cancelAction != null)
                    row.addView(new View(context), new LinearLayout.LayoutParams(
                            dp(context, AppPopupDimensions.FOOTER_ACTION_GAP_DP), 1));
                addAction(context, row, primaryAction);
            }
        }

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(context, AppPopupDimensions.FOOTER_HEIGHT_DP));
        params.topMargin = dp(context, AppPopupDimensions.FOOTER_TOP_GAP_DP);
        params.leftMargin = dp(context, AppPopupDimensions.FOOTER_EDGE_CLEARANCE_DP)
                - panel.getPaddingLeft();
        params.rightMargin = dp(context, AppPopupDimensions.FOOTER_EDGE_CLEARANCE_DP)
                - panel.getPaddingRight();
        params.bottomMargin = dp(context, AppPopupDimensions.FOOTER_EDGE_CLEARANCE_DP)
                - panel.getPaddingBottom();
        panel.addView(row, params);
        return row;
    }

    private static void addAction(Context context, LinearLayout row, View action) {
        action.setMinimumHeight(dp(context, AppPopupDimensions.FOOTER_HEIGHT_DP));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
        row.addView(action, params);
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
