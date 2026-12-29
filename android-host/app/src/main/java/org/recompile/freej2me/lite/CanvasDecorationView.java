package org.recompile.freej2me.lite;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Fills the letterbox area with the app background or wallpaper and draws the optional outline. */
final class CanvasDecorationView extends View {
    private static final int FALLBACK_BACKGROUND = Color.rgb(14, 24, 38);

    private final Paint maskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wallpaperPaint =
            new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF destination = new RectF();
    private final Path outsidePath = new Path();
    private LauncherWallpaperView wallpaperBackdrop;
    private volatile int sourceWidth;
    private volatile int sourceHeight;
    private volatile int scalePercent = 100;
    private volatile int position;
    private volatile boolean stretchToFill;
    private volatile boolean enabled = true;

    CanvasDecorationView(Context context) {
        super(context);
        maskPaint.setColor(FALLBACK_BACKGROUND);
        wallpaperPaint.setAlpha(255);
        borderPaint.setColor(Color.BLACK);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp(2));
        setFocusable(false);
        setClickable(false);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void setSourceSize(int width, int height) {
        if (sourceWidth == width && sourceHeight == height) return;
        sourceWidth = Math.max(0, width);
        sourceHeight = Math.max(0, height);
        postInvalidateOnAnimation();
    }

    void setCanvasPresentation(int scale, int canvasPosition, boolean stretchToFill) {
        scalePercent = Math.max(50, Math.min(100, scale));
        position = Math.max(0, Math.min(2, canvasPosition));
        this.stretchToFill = stretchToFill;
        invalidate();
    }

    void setWallpaperBackdrop(LauncherWallpaperView backdrop) {
        wallpaperBackdrop = backdrop;
        refreshBackdropVisibility();
    }

    void setOutlineEnabled(boolean value) {
        enabled = value;
        refreshBackdropVisibility();
    }

    void refreshBackdropVisibility() {
        boolean hasWallpaper = wallpaperBackdrop != null
                && wallpaperBackdrop.hasLoadedWallpaper();
        setVisibility(enabled || hasWallpaper ? View.VISIBLE : View.GONE);
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        LauncherWallpaperView backdrop = wallpaperBackdrop;
        boolean hasWallpaper = backdrop != null && backdrop.hasLoadedWallpaper();
        if (!enabled && !hasWallpaper) return;
        int width = sourceWidth;
        int height = sourceHeight;
        int viewportWidth = getWidth();
        int viewportHeight = getHeight();
        if (width <= 0 || height <= 0 || viewportWidth <= 0 || viewportHeight <= 0) return;

        if (stretchToFill) {
            destination.set(0f, 0f, viewportWidth, viewportHeight);
        } else {
            float scale = Math.min(viewportWidth / (float) width,
                    viewportHeight / (float) height) * scalePercent / 100f;
            float canvasWidth = width * scale;
            float canvasHeight = height * scale;
            float top = position == 2 ? viewportHeight - canvasHeight
                    : position == 1 ? (viewportHeight - canvasHeight) / 2f : 0f;
            destination.set((viewportWidth - canvasWidth) / 2f, top,
                    (viewportWidth + canvasWidth) / 2f, top + canvasHeight);
        }

        float radius = enabled
                ? Math.min(dp(10), Math.min(destination.width(),
                        destination.height()) / 2f)
                : 0f;
        outsidePath.reset();
        outsidePath.setFillType(Path.FillType.EVEN_ODD);
        outsidePath.addRect(0, 0, viewportWidth, viewportHeight, Path.Direction.CW);
        if (enabled) {
            outsidePath.addRoundRect(destination, radius, radius, Path.Direction.CW);
        } else {
            outsidePath.addRect(destination, Path.Direction.CW);
        }
        if (hasWallpaper) {
            int[] location = new int[2];
            getLocationOnScreen(location);
            canvas.save();
            canvas.clipPath(outsidePath);
            backdrop.drawWallpaper(
                    canvas, location[0], location[1], wallpaperPaint.getAlpha());
            canvas.restore();
        } else {
            canvas.drawPath(outsidePath, maskPaint);
        }

        if (enabled) {
            float inset = borderPaint.getStrokeWidth() / 2f;
            RectF border = new RectF(destination);
            border.inset(inset, inset);
            float borderRadius = Math.max(0f, radius - inset);
            canvas.drawRoundRect(border, borderRadius, borderRadius, borderPaint);
        }
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
