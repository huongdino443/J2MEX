package org.recompile.freej2me.lite;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.ScrollView;

/** ScrollView that fades clipped content into the actual backdrop at both ends. */
class EdgeFadeScrollView extends ScrollView {
    private static final float FADE_LENGTH_DP = 36f;

    EdgeFadeScrollView(Context context) {
        super(context);
        configureFadingEdge();
    }

    EdgeFadeScrollView(Context context, AttributeSet attrs) {
        super(context, attrs);
        configureFadingEdge();
    }

    private void configureFadingEdge() {
        setVerticalFadingEdgeEnabled(true);
        setFadingEdgeLength(Math.round(FADE_LENGTH_DP
                * getResources().getDisplayMetrics().density));
    }
}
