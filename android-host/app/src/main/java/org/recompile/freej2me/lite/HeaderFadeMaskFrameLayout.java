package org.recompile.freej2me.lite;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.widget.FrameLayout;

/** Masks only the scrolling viewport in screen-aligned coordinates. */
final class HeaderFadeMaskFrameLayout extends FrameLayout {
    private final Paint maskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final PorterDuffXfermode destinationIn =
            new PorterDuffXfermode(PorterDuff.Mode.DST_IN);
    private final int fadeLength;
    private int fadeStart = -1;
    private LinearGradient mask;

    HeaderFadeMaskFrameLayout(Context context, int fadeLength) {
        super(context);
        this.fadeLength = Math.max(1, fadeLength);
        setWillNotDraw(false);
    }

    void setHeaderFadeStart(int top) {
        if (fadeStart == top) return;
        fadeStart = top;
        mask = top < 0 ? null : new LinearGradient(
                0f, top, 0f, top + fadeLength,
                Color.TRANSPARENT, Color.WHITE, Shader.TileMode.CLAMP);
        invalidate();
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        int width = getWidth();
        int height = getHeight();
        if (fadeStart < 0 || fadeStart >= height || width <= 0 || mask == null) {
            super.dispatchDraw(canvas);
            return;
        }

        int layer = canvas.saveLayer(0f, fadeStart, width, height, null);
        super.dispatchDraw(canvas);
        maskPaint.setShader(mask);
        maskPaint.setXfermode(destinationIn);
        canvas.drawRect(0f, fadeStart, width, height, maskPaint);
        canvas.restoreToCount(layer);
        maskPaint.setXfermode(null);
        maskPaint.setShader(null);
    }
}
