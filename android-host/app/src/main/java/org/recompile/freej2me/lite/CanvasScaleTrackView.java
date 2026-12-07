package org.recompile.freej2me.lite;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

final class CanvasScaleTrackView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF trackBounds = new RectF();
    private final RectF leftCapBounds = new RectF();
    private final Path segmentPath = new Path();
    private final float trackHeight;
    private final int activeColor;
    private final int inactiveColor;
    private float progressFraction;

    CanvasScaleTrackView(Context context, float trackHeight, int activeColor,
            int inactiveColor) {
        super(context);
        this.trackHeight = trackHeight;
        this.activeColor = activeColor;
        this.inactiveColor = inactiveColor;
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);
    }

    void setProgressFraction(float fraction) {
        progressFraction = Math.max(0f, Math.min(1f, fraction));
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        if (width <= trackHeight) return;
        float centerY = getHeight() * 0.5f;
        float top = centerY - trackHeight * 0.5f;
        float bottom = centerY + trackHeight * 0.5f;
        float radius = trackHeight * 0.5f;
        float progressLeft = radius;
        float progressRight = width - radius;
        if (progressRight <= progressLeft) return;

        // Extend the rail to the thumb's outer edge so both endpoints keep
        // the same total length when the thumb reaches minimum or maximum.
        trackBounds.set(0f, top, width, bottom);
        paint.setColor(inactiveColor);
        canvas.drawRoundRect(trackBounds, radius, radius, paint);

        float boundary = progressLeft + (progressRight - progressLeft) * progressFraction;
        if (progressFraction >= 1f) {
            paint.setColor(activeColor);
            canvas.drawRoundRect(trackBounds, radius, radius, paint);
        } else if (progressFraction > 0f) {
            paint.setColor(activeColor);
            // The progress starts with a true semicircle centered at the
            // minimum thumb position; its leading edge stays flat.
            float activeRight = Math.max(boundary, progressLeft);
            leftCapBounds.set(0f, top, trackHeight, bottom);
            segmentPath.reset();
            segmentPath.moveTo(progressLeft, top);
            segmentPath.lineTo(activeRight, top);
            segmentPath.lineTo(activeRight, bottom);
            segmentPath.lineTo(progressLeft, bottom);
            segmentPath.arcTo(leftCapBounds, 90f, 180f, false);
            segmentPath.close();
            canvas.drawPath(segmentPath, paint);
        }

    }
}
