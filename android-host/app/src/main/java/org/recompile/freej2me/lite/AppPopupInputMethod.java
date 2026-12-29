package org.recompile.freej2me.lite;

import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

/** Detects editable fields so popup windows allow the Android IME to attach. */
final class AppPopupInputMethod {
    private AppPopupInputMethod() { }

    static boolean containsEditor(View view) {
        if (view == null) return false;
        if (view instanceof EditText) return true;
        if (!(view instanceof ViewGroup)) return false;
        ViewGroup group = (ViewGroup) view;
        for (int index = 0; index < group.getChildCount(); index++) {
            if (containsEditor(group.getChildAt(index))) return true;
        }
        return false;
    }
}
