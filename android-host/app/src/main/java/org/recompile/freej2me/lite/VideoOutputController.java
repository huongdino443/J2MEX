package org.recompile.freej2me.lite;

import android.app.Activity;
import android.graphics.RectF;
import android.graphics.SurfaceTexture;
import android.util.Log;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.FrameLayout;
import java.util.HashMap;

/** Places Android-decoded video over the MIDlet's logical LCD canvas. */
final class VideoOutputController {
    private static final String TAG = "J2MEXVideo";

    private final Activity activity;
    private final FrameLayout container;
    private final View screenView;
    private final FramePresentation presentation;
    private final org.recompile.freej2me.lite.audio.AndroidAudioController audio;
    private final HashMap<Integer, Output> outputs = new HashMap<>();
    private boolean closed;

    VideoOutputController(Activity activity, FrameLayout container, View screenView,
            FramePresentation presentation,
            org.recompile.freej2me.lite.audio.AndroidAudioController audio) {
        this.activity = activity;
        this.container = container;
        this.screenView = screenView;
        this.presentation = presentation;
        this.audio = audio;
        screenView.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> updateLayout());
        container.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> updateLayout());
    }

    void handle(int playerId, String mode, String encodedState) {
        if (mode == null || "none".equals(mode)) {
            runOnUiThread(() -> release(playerId));
            return;
        }
        if (!"direct".equals(mode)) {
            Log.w(TAG, "Ignoring unsupported video display mode: " + mode);
            return;
        }
        final DisplayState state;
        try {
            state = DisplayState.parse(encodedState);
        } catch (IllegalArgumentException error) {
            Log.e(TAG, "Ignoring invalid video display state for player " + playerId, error);
            return;
        }
        runOnUiThread(() -> show(playerId, state));
    }

    void hidePlayer(int playerId) {
        runOnUiThread(() -> {
            Output output = outputs.get(playerId);
            if (output != null) output.view.setVisibility(View.GONE);
        });
    }

    void updateLayout() {
        if (closed) return;
        for (Output output : outputs.values()) updateLayout(output);
    }

    void close() {
        if (closed) return;
        closed = true;
        for (Output output : outputs.values()) {
            output.disposed = true;
            detachSurface(output);
            if (output.view.getParent() == container) container.removeView(output.view);
        }
        outputs.clear();
    }

    private void show(int playerId, DisplayState state) {
        if (closed) return;
        Output output = outputs.get(playerId);
        if (output == null) {
            output = createOutput(playerId);
            outputs.put(playerId, output);
        }
        output.state = state;
        updateLayout(output);
    }

    private Output createOutput(int playerId) {
        Output output = new Output(playerId);
        TextureView view = new TextureView(activity);
        output.view = view;
        view.setClickable(false);
        view.setFocusable(false);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        view.setVisibility(View.GONE);
        view.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override public void onSurfaceTextureAvailable(
                    SurfaceTexture surfaceTexture, int width, int height) {
                if (output.disposed) return;
                output.surfaceTexture = surfaceTexture;
                output.surface = new Surface(surfaceTexture);
                if (audio != null) audio.setVideoSurface(playerId, output.surface, null);
                updateLayout(output);
            }

            @Override public void onSurfaceTextureSizeChanged(
                    SurfaceTexture surfaceTexture, int width, int height) {
                updateLayout(output);
            }

            @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture surfaceTexture) {
                output.surfaceTexture = null;
                detachSurface(output);
                return true;
            }

            @Override public void onSurfaceTextureUpdated(SurfaceTexture surfaceTexture) { }
        });
        int screenIndex = container.indexOfChild(screenView);
        int outputIndex = screenIndex < 0 ? container.getChildCount() : screenIndex + 1;
        container.addView(view, outputIndex, new FrameLayout.LayoutParams(1, 1));
        return output;
    }

    private void updateLayout(Output output) {
        if (closed || output.disposed || output.state == null || !output.state.visible) {
            output.view.setVisibility(View.GONE);
            return;
        }
        RectF canvas = new RectF();
        boolean hasCanvas = presentation.getCanvasBounds(canvas);
        if ((!hasCanvas || canvas.width() <= 0f || canvas.height() <= 0f)
                && screenView.getWidth() > 0 && screenView.getHeight() > 0) {
            canvas.set(0f, 0f, screenView.getWidth(), screenView.getHeight());
            hasCanvas = true;
        }
        if (!hasCanvas || canvas.width() <= 0f || canvas.height() <= 0
                || output.state.canvasWidth <= 0 || output.state.canvasHeight <= 0) {
            output.view.setVisibility(View.GONE);
            return;
        }

        float scaleX = canvas.width() / output.state.canvasWidth;
        float scaleY = canvas.height() / output.state.canvasHeight;
        float logicalX = output.state.fullScreen ? 0 : output.state.x;
        float logicalY = output.state.fullScreen ? 0 : output.state.y;
        float logicalWidth = output.state.fullScreen
                ? output.state.canvasWidth : output.state.width;
        float logicalHeight = output.state.fullScreen
                ? output.state.canvasHeight : output.state.height;
        float left = canvas.left + logicalX * scaleX;
        float top = canvas.top + logicalY * scaleY;
        float right = left + logicalWidth * scaleX;
        float bottom = top + logicalHeight * scaleY;
        left = Math.max(canvas.left, left);
        top = Math.max(canvas.top, top);
        right = Math.min(canvas.right, right);
        bottom = Math.min(canvas.bottom, bottom);
        if (right <= left || bottom <= top) {
            output.view.setVisibility(View.GONE);
            return;
        }

        int x = screenView.getLeft() + Math.round(left);
        int y = screenView.getTop() + Math.round(top);
        int width = Math.max(1, (int)Math.ceil(right) - Math.round(left));
        int height = Math.max(1, (int)Math.ceil(bottom) - Math.round(top));
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams)output.view.getLayoutParams();
        if (params == null) params = new FrameLayout.LayoutParams(width, height);
        params.width = width;
        params.height = height;
        params.leftMargin = x;
        params.topMargin = y;
        params.rightMargin = 0;
        params.bottomMargin = 0;
        output.view.setLayoutParams(params);
        output.view.setVisibility(View.VISIBLE);
    }

    private void release(int playerId) {
        Output output = outputs.remove(playerId);
        if (output == null) {
            if (audio != null) audio.setVideoSurface(playerId, null, null);
            return;
        }
        output.disposed = true;
        detachSurface(output);
        if (output.view.getParent() == container) container.removeView(output.view);
    }

    private void detachSurface(Output output) {
        Surface surface = output.surface;
        output.surface = null;
        if (audio == null) {
            if (surface != null) surface.release();
            return;
        }
        audio.setVideoSurface(output.playerId, null, () -> {
            if (surface != null) surface.release();
        });
    }

    private void runOnUiThread(Runnable runnable) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        activity.runOnUiThread(runnable);
    }

    private static final class Output {
        final int playerId;
        TextureView view;
        SurfaceTexture surfaceTexture;
        Surface surface;
        DisplayState state;
        boolean disposed;

        Output(int playerId) { this.playerId = playerId; }
    }

    private static final class DisplayState {
        final int x;
        final int y;
        final int width;
        final int height;
        final int canvasWidth;
        final int canvasHeight;
        final boolean fullScreen;
        final boolean visible;

        DisplayState(int x, int y, int width, int height, int canvasWidth,
                int canvasHeight, boolean fullScreen, boolean visible) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.canvasWidth = canvasWidth;
            this.canvasHeight = canvasHeight;
            this.fullScreen = fullScreen;
            this.visible = visible;
        }

        static DisplayState parse(String encoded) {
            if (encoded == null) throw new IllegalArgumentException("Missing video state");
            String[] values = encoded.split(",", -1);
            if (values.length != 8)
                throw new IllegalArgumentException("Expected eight video state values");
            try {
                int x = Integer.parseInt(values[0]);
                int y = Integer.parseInt(values[1]);
                int width = Integer.parseInt(values[2]);
                int height = Integer.parseInt(values[3]);
                int canvasWidth = Integer.parseInt(values[4]);
                int canvasHeight = Integer.parseInt(values[5]);
                if (width < 1 || height < 1 || canvasWidth < 1 || canvasHeight < 1)
                    throw new IllegalArgumentException("Video sizes must be positive");
                return new DisplayState(x, y, width, height, canvasWidth, canvasHeight,
                        Boolean.parseBoolean(values[6]), Boolean.parseBoolean(values[7]));
            } catch (NumberFormatException error) {
                throw new IllegalArgumentException("Invalid numeric video state", error);
            }
        }
    }
}
