package org.recompile.freej2me.lite;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** A subtle glossy rim for controls placed on glass surfaces. */
public final class GlassEdgeDrawable extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF outer = new RectF();
    private final float cornerRadius;
    private final float strokeWidth;
    private int alpha = 255;

    public GlassEdgeDrawable(float cornerRadiusPx, float strokeWidthPx) {
        cornerRadius = Math.max(0f, cornerRadiusPx);
        strokeWidth = Math.max(0.5f, strokeWidthPx);
        paint.setStyle(Paint.Style.STROKE);
    }

    @Override protected void onBoundsChange(Rect bounds) {
        super.onBoundsChange(bounds);
        outer.set(bounds);
        outer.inset(strokeWidth * 0.5f, strokeWidth * 0.5f);
    }

    @Override public void draw(Canvas canvas) {
        if (outer.width() <= 0 || outer.height() <= 0) return;
        int save = canvas.save();
        paint.setAlpha(alpha);
        paint.setStrokeWidth(strokeWidth);
        paint.setShader(new LinearGradient(outer.left, outer.top, outer.right, outer.bottom,
                new int[]{0x88FFFFFF, 0x24FFFFFF, 0x62FFFFFF},
                new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
        float outerRadius = Math.max(0f, cornerRadius - strokeWidth * 0.5f);
        canvas.drawRoundRect(outer, outerRadius, outerRadius, paint);
        canvas.restoreToCount(save);
    }

    @Override public void setAlpha(int alpha) {
        this.alpha = Math.max(0, Math.min(255, alpha));
        invalidateSelf();
    }

    @Override public void setColorFilter(android.graphics.ColorFilter colorFilter) {
        paint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override public int getOpacity() {
        return android.graphics.PixelFormat.TRANSLUCENT;
    }

    @Override public void getOutline(Outline outline) {
        Rect bounds = getBounds();
        outline.setRoundRect(bounds, Math.min(cornerRadius,
                Math.min(bounds.width(), bounds.height()) * 0.5f));
    }
}
