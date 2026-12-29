package org.recompile.freej2me.lite;

import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.TypefaceSpan;
import android.widget.EditText;

/** Applies the shared compact monospace style to input placeholders only. */
public final class AppInputHintStyle {
    private static final float SIZE_SCALE = 0.85f;

    private AppInputHintStyle() { }

    public static void apply(EditText field) {
        if (field == null) return;
        CharSequence hint = field.getHint();
        if (hint == null || hint.length() == 0) return;

        SpannableString styled = new SpannableString(hint);
        for (AbsoluteSizeSpan span : styled.getSpans(
                0, styled.length(), AbsoluteSizeSpan.class)) {
            styled.removeSpan(span);
        }
        for (RelativeSizeSpan span : styled.getSpans(
                0, styled.length(), RelativeSizeSpan.class)) {
            styled.removeSpan(span);
        }
        for (TypefaceSpan span : styled.getSpans(
                0, styled.length(), TypefaceSpan.class)) {
            styled.removeSpan(span);
        }
        styled.setSpan(new TypefaceSpan("monospace"), 0, styled.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        styled.setSpan(new RelativeSizeSpan(SIZE_SCALE), 0, styled.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        field.setHint(styled);
    }
}
