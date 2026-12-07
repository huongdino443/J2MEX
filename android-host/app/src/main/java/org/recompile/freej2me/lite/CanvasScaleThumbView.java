package org.recompile.freej2me.lite;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

final class CanvasScaleThumbView extends View {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float thumbRadius;
    private final float borderWidth;
    private final int fillColor;
    private final int borderColor;
    private float progressFraction;

    CanvasScaleThumbView(Context context, float thumbDiameter, float borderWidth,
            int fillColor, int borderColor) {
        super(context);
        thumbRadius = thumbDiameter * 0.5f;
        this.borderWidth = borderWidth;
        this.fillColor = fillColor;
        this.borderColor = borderColor;
        fillPaint.setStyle(Paint.Style.FILL);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(borderWidth);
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
        float left = getPaddingLeft();
        float right = getWidth() - getPaddingRight();
        if (right <= left) return;

        float centerY = getHeight() * 0.5f;
        float centerX = left + (right - left) * progressFraction;
        float visibleRadius = Math.max(0f, thumbRadius - borderWidth * 0.5f);

        fillPaint.setColor(fillColor);
        canvas.drawCircle(centerX, centerY, visibleRadius, fillPaint);
        borderPaint.setColor(borderColor);
        canvas.drawCircle(centerX, centerY, visibleRadius, borderPaint);
    }
}
