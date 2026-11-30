package org.recompile.freej2me.lite;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Translucent, borderless fill for launcher cards that are inside a BlurTarget. */
final class GlassSurfaceDrawable extends Drawable {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private final float cornerRadius;
    private final int tintColor;

    GlassSurfaceDrawable(float cornerRadiusPx, int tintColor) {
        cornerRadius = Math.max(0f, cornerRadiusPx);
        this.tintColor = tintColor;
    }

    @Override protected void onBoundsChange(Rect bounds) {
        super.onBoundsChange(bounds);
        this.bounds.set(bounds);
        fillPaint.setShader(new LinearGradient(0f, this.bounds.top, 0f, this.bounds.bottom,
                new int[]{tintColor, withAlpha(tintColor, 0.78f),
                        withAlpha(tintColor, 0.96f)},
                new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
    }

    @Override public void draw(Canvas canvas) {
        if (bounds.width() <= 0 || bounds.height() <= 0) return;
        float radius = Math.min(cornerRadius,
                Math.min(bounds.width(), bounds.height()) * 0.5f);
        int save = canvas.save();
        canvas.drawRoundRect(bounds, radius, radius, fillPaint);
        canvas.restoreToCount(save);
    }

    @Override public void setAlpha(int alpha) {
        fillPaint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override public void setColorFilter(android.graphics.ColorFilter colorFilter) {
        fillPaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override public int getOpacity() {
        return android.graphics.PixelFormat.TRANSLUCENT;
    }

    @Override public void getOutline(Outline outline) {
        Rect rect = getBounds();
        outline.setRoundRect(rect, Math.min(cornerRadius,
                Math.min(rect.width(), rect.height()) * 0.5f));
    }

    private static int withAlpha(int color, float factor) {
        return Color.argb(Math.round(Color.alpha(color) * factor),
                Color.red(color), Color.green(color), Color.blue(color));
    }
}
