package org.recompile.freej2me.lite;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.LruCache;

/** Soft even dark drop shadow around a rounded surface, matching the landscape nav glow. */
public final class SoftShadowCardDrawable extends Drawable {
    public static final int DEFAULT_SHADOW_COLOR = 0xB8050A12;

    private static final int CACHE_LIMIT_BYTES = 8 * 1024 * 1024;
    private static final LruCache<String, Bitmap> BITMAP_CACHE =
            new LruCache<String, Bitmap>(CACHE_LIMIT_BYTES) {
                @Override protected int sizeOf(String key, Bitmap value) {
                    return value.getByteCount();
                }
            };

    private final int fillColor;
    private final int shadowColor;
    private final float cornerRadius;
    private final float blurRadius;
    private final float yOffset;
    private final int shadowPadding;
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG
            | Paint.FILTER_BITMAP_FLAG);
    private final Paint facePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private Bitmap largeBitmap;
    private String largeBitmapKey;
    private int alpha = 255;
    private int faceAlpha = 255;
    private ColorFilter colorFilter;

    public SoftShadowCardDrawable(int fillColor, int shadowColor,
            float cornerRadius, float blurRadius, float yOffset) {
        this.fillColor = fillColor;
        this.shadowColor = shadowColor;
        this.cornerRadius = cornerRadius;
        this.blurRadius = Math.max(1f, blurRadius);
        this.yOffset = yOffset;
        this.shadowPadding = paddingFor(this.blurRadius, yOffset);
    }

    public static int paddingFor(float blurRadius, float yOffset) {
        return Math.round(Math.max(1f, blurRadius) * 1.5f + Math.abs(yOffset));
    }

    public int shadowPadding() {
        return shadowPadding;
    }

    public void setFaceAlpha(int alpha) {
        faceAlpha = Math.max(0, Math.min(255, alpha));
        invalidateSelf();
    }

    @Override public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        int width = bounds.width();
        int height = bounds.height();
        if (width <= shadowPadding * 2 || height <= shadowPadding * 2) return;

        String key = cacheKey(width, height);
        if (largeBitmapKey != null && !largeBitmapKey.equals(key)) {
            largeBitmap = null;
            largeBitmapKey = null;
        }
        Bitmap bitmap = key.equals(largeBitmapKey) ? largeBitmap : BITMAP_CACHE.get(key);
        if (bitmap == null || bitmap.isRecycled()) {
            bitmap = render(width, height);
            if (bitmap == null) return;
            if (bitmap.getByteCount() > CACHE_LIMIT_BYTES / 4) {
                largeBitmap = bitmap;
                largeBitmapKey = key;
            } else {
                BITMAP_CACHE.put(key, bitmap);
                largeBitmap = null;
                largeBitmapKey = null;
            }
        }

        bitmapPaint.setAlpha(alpha);
        bitmapPaint.setColorFilter(colorFilter);
        canvas.drawBitmap(bitmap, bounds.left, bounds.top, bitmapPaint);

        if (Color.alpha(fillColor) == 0) return;
        RectF shape = new RectF(bounds.left + shadowPadding, bounds.top + shadowPadding,
                bounds.right - shadowPadding, bounds.bottom - shadowPadding);
        float radius = Math.min(cornerRadius,
                Math.min(shape.width(), shape.height()) / 2f);
        facePaint.setColor(fillColor);
        facePaint.setAlpha(Math.round(alpha * (faceAlpha / 255f)
                * (Color.alpha(fillColor) / 255f)));
        facePaint.setColorFilter(colorFilter);
        canvas.drawRoundRect(shape, radius, radius, facePaint);
    }

    private Bitmap render(int width, int height) {
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        RectF shape = new RectF(shadowPadding, shadowPadding + yOffset,
                width - shadowPadding, height - shadowPadding + yOffset);
        float radius = Math.min(cornerRadius,
                Math.min(shape.width(), shape.height()) / 2f);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(shadowColor);
        paint.setMaskFilter(new BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL));
        canvas.drawRoundRect(shape, radius, radius, paint);
        return bitmap;
    }

    private String cacheKey(int width, int height) {
        return width + "x" + height + "|" + shadowColor + "|"
                + Float.floatToIntBits(cornerRadius) + "|"
                + Float.floatToIntBits(blurRadius) + "|"
                + Float.floatToIntBits(yOffset);
    }

    @Override public void setAlpha(int alpha) {
        this.alpha = Math.max(0, Math.min(255, alpha));
        invalidateSelf();
    }

    @Override public void setColorFilter(ColorFilter colorFilter) {
        this.colorFilter = colorFilter;
        invalidateSelf();
    }

    @Override public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
