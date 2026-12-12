package org.recompile.freej2me.lite;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

final class CanvasScaleThumbView extends View {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float thumbRadius;
    private final float borderWidth;
    private final int fillColor;
    private final int borderColor;
    private float progressFraction;
    private float touchEffectFraction;
    private ValueAnimator touchAnimator;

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
        glowPaint.setStyle(Paint.Style.FILL);
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);
    }

    void setTracking(boolean tracking) {
        float target = tracking ? 1f : 0f;
        if (Math.abs(touchEffectFraction - target) < 0.001f) return;
        if (touchAnimator != null) touchAnimator.cancel();
        touchAnimator = ValueAnimator.ofFloat(touchEffectFraction, target);
        touchAnimator.setDuration(120);
        touchAnimator.addUpdateListener(animator -> {
            touchEffectFraction = (float) animator.getAnimatedValue();
            invalidate();
        });
        touchAnimator.start();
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

        if (touchEffectFraction > 0f) {
            glowPaint.setColor(android.graphics.Color.argb(
                    Math.round(72f * touchEffectFraction),
                    android.graphics.Color.red(borderColor),
                    android.graphics.Color.green(borderColor),
                    android.graphics.Color.blue(borderColor)));
            canvas.drawCircle(centerX, centerY,
                    visibleRadius + borderWidth * 2.5f * touchEffectFraction, glowPaint);
        }

        fillPaint.setColor(fillColor);
        canvas.drawCircle(centerX, centerY, visibleRadius, fillPaint);
        borderPaint.setColor(borderColor);
        canvas.drawCircle(centerX, centerY, visibleRadius, borderPaint);
    }

    @Override protected void onDetachedFromWindow() {
        if (touchAnimator != null) {
            touchAnimator.cancel();
            touchAnimator = null;
        }
        touchEffectFraction = 0f;
        super.onDetachedFromWindow();
    }
}
