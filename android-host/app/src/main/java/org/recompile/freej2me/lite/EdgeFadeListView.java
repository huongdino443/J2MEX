package org.recompile.freej2me.lite;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.ListView;

/** ListView that fades clipped rows into the actual backdrop at both ends. */
class EdgeFadeListView extends ListView {
    private static final float FADE_LENGTH_DP = 36f;

    EdgeFadeListView(Context context) {
        super(context);
        configureFadingEdge();
    }

    EdgeFadeListView(Context context, AttributeSet attrs) {
        super(context, attrs);
        configureFadingEdge();
    }

    private void configureFadingEdge() {
        setVerticalFadingEdgeEnabled(true);
        setFadingEdgeLength(Math.round(FADE_LENGTH_DP
                * getResources().getDisplayMetrics().density));
    }
}
