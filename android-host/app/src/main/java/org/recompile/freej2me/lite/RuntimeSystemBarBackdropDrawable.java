package org.recompile.freej2me.lite;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Backdrop visible behind transparent system bars when the content is inset. */
final class RuntimeSystemBarBackdropDrawable extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final int fallbackColor;
    private final int overlayColor;
    private Bitmap wallpaper;
    private int alpha = 255;
    private ColorFilter colorFilter;

    RuntimeSystemBarBackdropDrawable(Bitmap wallpaper, int fallbackColor, int overlayColor) {
        this.wallpaper = wallpaper;
        this.fallbackColor = fallbackColor;
        this.overlayColor = overlayColor;
    }

    void setWallpaper(Bitmap nextWallpaper) {
        if (wallpaper == nextWallpaper) return;
        wallpaper = nextWallpaper;
        invalidateSelf();
    }

    @Override public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        if (bounds.isEmpty()) return;

        paint.setAlpha(alpha);
        paint.setColorFilter(colorFilter);
        Bitmap source = wallpaper;
        if (source != null && !source.isRecycled()) {
            float scale = Math.max(bounds.width() / (float) source.getWidth(),
                    bounds.height() / (float) source.getHeight());
            float width = source.getWidth() * scale;
            float height = source.getHeight() * scale;
            RectF destination = new RectF(
                    bounds.centerX() - width / 2f,
                    bounds.centerY() - height / 2f,
                    bounds.centerX() + width / 2f,
                    bounds.centerY() + height / 2f);
            canvas.drawBitmap(source, null, destination, paint);
        } else {
            paint.setColor(fallbackColor);
            canvas.drawRect(bounds, paint);
        }

        paint.setColorFilter(null);
        paint.setColor(overlayColor);
        paint.setAlpha(alpha);
        canvas.drawRect(bounds, paint);
    }

    @Override public void setAlpha(int value) {
        alpha = Math.max(0, Math.min(255, value));
        invalidateSelf();
    }

    @Override public void setColorFilter(ColorFilter value) {
        colorFilter = value;
        invalidateSelf();
    }

    @Override public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
