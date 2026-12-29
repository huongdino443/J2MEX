package org.recompile.freej2me.lite;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.util.LruCache;

public final class NeumorphicCardDrawable extends Drawable {
    private static final int CACHE_LIMIT_BYTES = 12 * 1024 * 1024;
    private static final LruCache<String, Bitmap> BITMAP_CACHE =
            new LruCache<String, Bitmap>(CACHE_LIMIT_BYTES) {
                @Override protected int sizeOf(String key, Bitmap value) {
                    return value.getByteCount();
                }
            };

    private final int fillColor;
    private final int lightColor;
    private final int darkColor;
    private final float cornerRadius;
    private final float depth;
    private final float lightBlurDepth;
    private final float shadowPaddingX;
    private final float shadowPaddingY;
    private final boolean gradientFace;
    private final boolean inset;
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG
            | Paint.FILTER_BITMAP_FLAG);
    private final Paint facePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private Bitmap largeBitmap;
    private String largeBitmapKey;
    private int alpha = 255;
    private int faceAlpha = 255;
    private ColorFilter colorFilter;

    public NeumorphicCardDrawable(int fillColor, int lightColor, int darkColor,
            float cornerRadius, float depth, float lightBlurDepth) {
        this(fillColor, lightColor, darkColor, cornerRadius, depth, lightBlurDepth,
                false, false, Float.NaN, Float.NaN);
    }

    NeumorphicCardDrawable(int fillColor, int lightColor, int darkColor,
            float cornerRadius, float depth, float lightBlurDepth, boolean gradientFace) {
        this(fillColor, lightColor, darkColor, cornerRadius, depth, lightBlurDepth,
                gradientFace, false, Float.NaN, Float.NaN);
    }

    NeumorphicCardDrawable(int fillColor, int lightColor, int darkColor,
            float cornerRadius, float depth, float lightBlurDepth, float shadowPadding) {
        this(fillColor, lightColor, darkColor, cornerRadius, depth, lightBlurDepth,
                false, false, Math.max(0f, shadowPadding), Math.max(0f, shadowPadding));
    }

    NeumorphicCardDrawable(int fillColor, int lightColor, int darkColor,
            float cornerRadius, float depth, float lightBlurDepth,
            float shadowPaddingX, float shadowPaddingY) {
        this(fillColor, lightColor, darkColor, cornerRadius, depth, lightBlurDepth,
                false, false, Math.max(0f, shadowPaddingX), Math.max(0f, shadowPaddingY));
    }

    private NeumorphicCardDrawable(int fillColor, int lightColor, int darkColor,
            float cornerRadius, float depth, float lightBlurDepth,
            boolean gradientFace, boolean inset,
            float requestedShadowPaddingX, float requestedShadowPaddingY) {
        this.fillColor = fillColor;
        this.lightColor = lightColor;
        this.darkColor = darkColor;
        this.cornerRadius = cornerRadius;
        this.depth = depth;
        this.lightBlurDepth = lightBlurDepth;
        float defaultShadowPadding = Math.round(depth * 1.7f);
        this.shadowPaddingX = inset ? 0f : Float.isNaN(requestedShadowPaddingX)
                ? defaultShadowPadding : requestedShadowPaddingX;
        this.shadowPaddingY = inset ? 0f : Float.isNaN(requestedShadowPaddingY)
                ? defaultShadowPadding : requestedShadowPaddingY;
        this.gradientFace = gradientFace;
        this.inset = inset;
    }

    public static NeumorphicCardDrawable inset(int lightColor, int darkColor,
            float cornerRadius, float depth) {
        return new NeumorphicCardDrawable(Color.TRANSPARENT, lightColor, darkColor,
                cornerRadius, depth, depth, false, true, 0f, 0f);
    }

    @Override public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        int width = bounds.width();
        int height = bounds.height();
        if (width <= shadowPaddingX * 2 || height <= shadowPaddingY * 2) return;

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
        if (inset) return;

        RectF shape = new RectF(bounds.left + shadowPaddingX, bounds.top + shadowPaddingY,
                bounds.right - shadowPaddingX, bounds.bottom - shadowPaddingY);
        float radius = Math.min(cornerRadius,
                Math.min(shape.width(), shape.height()) / 2f);
        facePaint.setAlpha(Math.round(alpha * (faceAlpha / 255f)));
        facePaint.setColorFilter(colorFilter);
        if (gradientFace) {
            facePaint.setShader(new LinearGradient(shape.left, shape.top,
                    shape.right, shape.bottom,
                    blend(fillColor, Color.WHITE, 0.04f),
                    blend(fillColor, Color.BLACK, 0.04f),
                    Shader.TileMode.CLAMP));
        } else {
            facePaint.setShader(null);
            facePaint.setColor(fillColor);
        }
        canvas.drawRoundRect(shape, radius, radius, facePaint);
        facePaint.setShader(null);
    }

    private Bitmap render(int width, int height) {
        if (inset) return renderInset(width, height);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        RectF shape = new RectF(shadowPaddingX, shadowPaddingY,
                width - shadowPaddingX, height - shadowPaddingY);
        float radius = Math.min(cornerRadius,
                Math.min(shape.width(), shape.height()) / 2f);
        float offset = depth * 0.55f;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setMaskFilter(new BlurMaskFilter(depth, BlurMaskFilter.Blur.NORMAL));

        paint.setColor(darkColor);
        canvas.drawRoundRect(offset(shape, offset), radius, radius, paint);
        paint.setColor(lightColor);
        paint.setMaskFilter(new BlurMaskFilter(
                lightBlurDepth, BlurMaskFilter.Blur.NORMAL));
        canvas.drawRoundRect(offset(shape, -offset), radius, radius, paint);
        return bitmap;
    }

    private Bitmap renderInset(int width, int height) {
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        RectF shape = new RectF(0, 0, width, height);
        float radius = Math.min(cornerRadius,
                Math.min(shape.width(), shape.height()) / 2f);
        Path clipPath = new Path();
        clipPath.addRoundRect(shape, radius, radius, Path.Direction.CW);
        canvas.clipPath(clipPath);

        float pad = Math.max(depth * 3f, 8f);
        Path wall = new Path();
        wall.setFillType(Path.FillType.EVEN_ODD);
        wall.addRect(-pad, -pad, width + pad, height + pad, Path.Direction.CW);
        wall.addRoundRect(shape, radius, radius, Path.Direction.CW);

        float offset = depth * 0.6f;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.FILL);
        paint.setMaskFilter(new BlurMaskFilter(depth, BlurMaskFilter.Blur.NORMAL));

        canvas.save();
        canvas.translate(offset, offset);
        paint.setColor(darkColor);
        canvas.drawPath(wall, paint);
        canvas.restore();

        canvas.save();
        canvas.translate(-offset, -offset);
        paint.setColor(lightColor);
        canvas.drawPath(wall, paint);
        canvas.restore();

        return bitmap;
    }

    private static int blend(int from, int to, float amount) {
        float inverse = 1f - amount;
        return Color.argb(
                Math.round(Color.alpha(from) * inverse + Color.alpha(to) * amount),
                Math.round(Color.red(from) * inverse + Color.red(to) * amount),
                Math.round(Color.green(from) * inverse + Color.green(to) * amount),
                Math.round(Color.blue(from) * inverse + Color.blue(to) * amount));
    }

    private String cacheKey(int width, int height) {
        return width + "x" + height + "|" + (inset ? "in|" : "out|") + fillColor + "|"
                + lightColor + "|" + darkColor + "|"
                + Float.floatToIntBits(cornerRadius) + "|"
                + Float.floatToIntBits(depth) + "|"
                + Float.floatToIntBits(lightBlurDepth) + "|"
                + Float.floatToIntBits(shadowPaddingX) + "|"
                + Float.floatToIntBits(shadowPaddingY);
    }

    private static RectF offset(RectF source, float amount) {
        RectF result = new RectF(source);
        result.offset(amount, amount);
        return result;
    }

    @Override public void setAlpha(int alpha) {
        this.alpha = Math.max(0, Math.min(255, alpha));
        invalidateSelf();
    }

    void setFaceAlpha(int alpha) {
        faceAlpha = Math.max(0, Math.min(255, alpha));
        invalidateSelf();
    }

    @Override public void setColorFilter(ColorFilter colorFilter) {
        this.colorFilter = colorFilter;
        invalidateSelf();
    }

    @Override public int getOpacity() {
        return android.graphics.PixelFormat.TRANSLUCENT;
    }
}
