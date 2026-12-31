package org.recompile.freej2me.lite;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.View;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.BitmapDrawable;
import android.widget.FrameLayout;
import android.widget.ImageView;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;

/** Full-screen launcher wallpaper, optionally blurred before it is displayed. */
final class LauncherWallpaperView extends FrameLayout {
    interface LoadCallback {
        void onLoaded();
        void onFailed(Exception error);
    }

    private final ImageView imageView;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private int loadGeneration;

    LauncherWallpaperView(Context context) {
        super(context);
        setBackgroundColor(android.graphics.Color.TRANSPARENT);
        setVisibility(View.GONE);

        imageView = new ImageView(context);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imageView.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        addView(imageView, new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    void load(Uri uri, ExecutorService executor, LoadCallback callback) {
        final int generation = ++loadGeneration;
        if (uri == null) {
            clear();
            return;
        }
        setVisibility(View.VISIBLE);
        executor.execute(() -> {
            Bitmap bitmap;
            try {
                bitmap = decodeAndBlurWallpaper(uri);
            } catch (Exception error) {
                mainHandler.post(() -> {
                    if (generation == loadGeneration) callback.onFailed(error);
                });
                return;
            }
            mainHandler.post(() -> {
                if (generation != loadGeneration) {
                    bitmap.recycle();
                    return;
                }
                imageView.setImageBitmap(bitmap);
                setVisibility(View.VISIBLE);
                callback.onLoaded();
            });
        });
    }

    void clear() {
        loadGeneration++;
        imageView.setImageDrawable(null);
        setVisibility(View.GONE);
    }

    boolean hasLoadedWallpaper() {
        return imageView.getDrawable() != null;
    }

    Bitmap loadedWallpaperBitmap() {
        Drawable drawable = imageView.getDrawable();
        return drawable instanceof BitmapDrawable
                ? ((BitmapDrawable) drawable).getBitmap() : null;
    }

    void drawWallpaper(Canvas canvas, int targetScreenX, int targetScreenY, int alpha) {
        Drawable drawable = imageView.getDrawable();
        if (drawable == null || imageView.getWidth() <= 0 || imageView.getHeight() <= 0)
            return;
        int[] imageLocation = new int[2];
        imageView.getLocationOnScreen(imageLocation);
        canvas.save();
        canvas.translate(imageLocation[0] - targetScreenX, imageLocation[1] - targetScreenY);
        canvas.saveLayerAlpha(0, 0, imageView.getWidth(), imageView.getHeight(), alpha);
        imageView.draw(canvas);
        canvas.restore();
        canvas.restore();
    }

    private Bitmap decodeAndBlurWallpaper(Uri uri) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream stream = getContext().getContentResolver().openInputStream(uri)) {
            if (stream == null) throw new IOException("The selected image could not be opened.");
            BitmapFactory.decodeStream(stream, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("The selected file is not a readable image.");
        }

        DisplayMetrics metrics = getResources().getDisplayMetrics();
        int screenEdge = Math.max(metrics.widthPixels, metrics.heightPixels);
        int targetEdge = Math.max(1024, screenEdge * 3 / 4);
        int sampleSize = 1;
        while (sampleSize <= (1 << 29)
                && Math.max(bounds.outWidth / (sampleSize * 2),
                        bounds.outHeight / (sampleSize * 2)) >= targetEdge) {
            sampleSize *= 2;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSize;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap source;
        try (InputStream stream = getContext().getContentResolver().openInputStream(uri)) {
            if (stream == null) throw new IOException("The selected image could not be opened.");
            source = BitmapFactory.decodeStream(stream, null, options);
        }
        if (source == null) throw new IOException("The selected file is not a readable image.");
        return blurWallpaper(source);
    }

    private Bitmap blurWallpaper(Bitmap source) {
        if (!AppPreferences.wallpaperBlurEnabled(getContext())) return source;

        int sourceWidth = source.getWidth();
        int sourceHeight = source.getHeight();
        int width = Math.max(1, sourceWidth / 4);
        int height = Math.max(1, sourceHeight / 4);
        Bitmap reduced = Bitmap.createScaledBitmap(source, width, height, true);
        int[] pixels = new int[width * height];
        int[] temporary = new int[pixels.length];
        reduced.getPixels(pixels, 0, width, 0, 0, width, height);
        if (reduced != source) reduced.recycle();

        int blurRadius = Math.max(2, Math.min(3,
                Math.max(sourceWidth, sourceHeight) / 320));
        for (int pass = 0; pass < 3; pass++) {
            blurHorizontal(pixels, temporary, width, height, blurRadius);
            blurVertical(temporary, pixels, width, height, blurRadius);
        }

        Bitmap blurredReduced = Bitmap.createBitmap(
                pixels, width, height, Bitmap.Config.ARGB_8888);
        Bitmap blurred = Bitmap.createScaledBitmap(
                blurredReduced, sourceWidth, sourceHeight, true);
        if (blurred != blurredReduced) blurredReduced.recycle();
        source.recycle();
        return blurred;
    }

    private static void blurHorizontal(
            int[] input, int[] output, int width, int height, int radius) {
        int window = radius * 2 + 1;
        for (int y = 0; y < height; y++) {
            int row = y * width;
            int alpha = 0, red = 0, green = 0, blue = 0;
            for (int offset = -radius; offset <= radius; offset++) {
                int color = input[row + clamp(offset, 0, width - 1)];
                alpha += color >>> 24;
                red += (color >>> 16) & 0xff;
                green += (color >>> 8) & 0xff;
                blue += color & 0xff;
            }
            for (int x = 0; x < width; x++) {
                output[row + x] = ((alpha / window) << 24)
                        | ((red / window) << 16)
                        | ((green / window) << 8)
                        | (blue / window);
                int remove = input[row + clamp(x - radius, 0, width - 1)];
                int add = input[row + clamp(x + radius + 1, 0, width - 1)];
                alpha += (add >>> 24) - (remove >>> 24);
                red += ((add >>> 16) & 0xff) - ((remove >>> 16) & 0xff);
                green += ((add >>> 8) & 0xff) - ((remove >>> 8) & 0xff);
                blue += (add & 0xff) - (remove & 0xff);
            }
        }
    }

    private static void blurVertical(
            int[] input, int[] output, int width, int height, int radius) {
        int window = radius * 2 + 1;
        for (int x = 0; x < width; x++) {
            int alpha = 0, red = 0, green = 0, blue = 0;
            for (int offset = -radius; offset <= radius; offset++) {
                int color = input[clamp(offset, 0, height - 1) * width + x];
                alpha += color >>> 24;
                red += (color >>> 16) & 0xff;
                green += (color >>> 8) & 0xff;
                blue += color & 0xff;
            }
            for (int y = 0; y < height; y++) {
                output[y * width + x] = ((alpha / window) << 24)
                        | ((red / window) << 16)
                        | ((green / window) << 8)
                        | (blue / window);
                int remove = input[clamp(y - radius, 0, height - 1) * width + x];
                int add = input[clamp(y + radius + 1, 0, height - 1) * width + x];
                alpha += (add >>> 24) - (remove >>> 24);
                red += ((add >>> 16) & 0xff) - ((remove >>> 16) & 0xff);
                green += ((add >>> 8) & 0xff) - ((remove >>> 8) & 0xff);
                blue += (add & 0xff) - (remove & 0xff);
            }
        }
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
