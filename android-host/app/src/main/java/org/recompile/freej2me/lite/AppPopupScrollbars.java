package org.recompile.freej2me.lite;

import android.view.View;
import android.view.ViewGroup;

/** Hides scrollbar indicators inside app-owned popups without disabling scrolling. */
final class AppPopupScrollbars {
    private AppPopupScrollbars() { }

    static void hide(View view) {
        if (view == null) return;
        view.setVerticalScrollBarEnabled(false);
        view.setHorizontalScrollBarEnabled(false);
        if (!(view instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup) view;
        for (int index = 0; index < group.getChildCount(); index++)
            hide(group.getChildAt(index));
    }
}
