package org.recompile.freej2me.lite;

import android.content.Context;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.util.Log;
import android.view.MotionEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** GLES2 single-pass presentation for the optional CRT Grid and LCD filters. */
final class ShaderFrameView extends GLSurfaceView implements FramePresentation {
    private static final String TAG = "J2MEX-FILTER";
    private static final float BACKGROUND_RED = 14f / 255f;
    private static final float BACKGROUND_GREEN = 24f / 255f;
    private static final float BACKGROUND_BLUE = 38f / 255f;
    private final FrameView.Pointer pointer;
    private final RendererImpl renderer;
    private final int filterMode;
    private volatile int sourceWidth;
    private volatile int sourceHeight;
    private volatile int canvasScalePercent = 100;
    private volatile int canvasPosition;
    private volatile boolean stretchToFill;
    private volatile boolean pointerInputEnabled = true;
    private volatile int pointerLogicalWidth;
    private volatile int pointerLogicalHeight;
    private volatile int renderScale = 1;
    private boolean touching;

    ShaderFrameView(Context context, FrameView.Pointer pointer, int refreshRateHz,
            int initialSourceWidth, int initialSourceHeight, int filterMode) {
        super(context);
        this.pointer = pointer;
        this.filterMode = filterMode;
        sourceWidth = Math.max(1, initialSourceWidth);
        sourceHeight = Math.max(1, initialSourceHeight);
        setEGLContextClientVersion(2);
        setEGLConfigChooser(8, 8, 8, 8, 16, 0);
        getHolder().setFormat(PixelFormat.TRANSLUCENT);
        setPreserveEGLContextOnPause(true);
        renderer = new RendererImpl(this);
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setRefreshRateHz(refreshRateHz);
        setContentDescription(filterDescription(true));
    }

    @Override public void setPointerInputEnabled(boolean enabled) {
        pointerInputEnabled = enabled;
        if (!enabled) touching = false;
        setContentDescription(filterDescription(enabled));
    }

    private String filterDescription(boolean touchEnabled) {
        String filterName = filterMode == GameSettings.FILTER_LCD ? "LCD" : "CRT Grid";
        return touchEnabled
                ? "Màn hình MIDlet, hỗ trợ cảm ứng, bộ lọc " + filterName
                : "Màn hình MIDlet, không nhận sự kiện chạm, bộ lọc " + filterName;
    }

    @Override public void setRefreshRateHz(int refreshRateHz) {
        renderer.setRefreshRateHz(refreshRateHz);
    }

    @Override public void setCanvasPresentation(int scalePercent, int position,
            boolean stretchToFill) {
        canvasScalePercent = Math.max(50, Math.min(100, scalePercent));
        canvasPosition = Math.max(0, Math.min(2, position));
        this.stretchToFill = stretchToFill;
        requestRender();
    }
    @Override public void setPointerLogicalSize(int width, int height) {
        pointerLogicalWidth = Math.max(1, width);
        pointerLogicalHeight = Math.max(1, height);
    }
    @Override public void setRenderScale(int scale) {
        renderScale = Math.max(1, Math.min(4, scale));
    }
    @Override public boolean getCanvasBounds(RectF output) {
        calculateDestination(getWidth(), getHeight(), sourceWidth, sourceHeight,
                canvasScalePercent, canvasPosition, stretchToFill, output);
        return !output.isEmpty();
    }

    @Override public void frame(int width, int height, int[] pixels) {
        if (width < 1 || height < 1 || pixels == null
                || (long)width * height > pixels.length) return;
        sourceWidth = width;
        sourceHeight = height;
        renderer.submitFrame(width, height, pixels);
        requestRender();
    }

    boolean frameSharedBgra(int width, int height, ByteBuffer sharedPixels) {
        if (width < 1 || height < 1 || sharedPixels == null
                || (long)width * height * 4L > sharedPixels.capacity()
                || !renderer.canUseSharedBgraFrame()) return false;
        if (!renderer.submitSharedBgraFrame(width, height, sharedPixels)) return false;
        sourceWidth = width;
        sourceHeight = height;
        requestRender();
        return true;
    }

    @Override public String drainFrameStats() {
        return renderer.drainFrameStats();
    }

    @Override public synchronized boolean onTouchEvent(MotionEvent event) {
        if (!pointerInputEnabled) {
            touching = false;
            return true;
        }
        RectF destination = destinationForTouch();
        if (sourceWidth <= 0 || sourceHeight <= 0 || destination.isEmpty()) return true;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN)
            touching = destination.contains(event.getX(), event.getY());
        if (!touching) return true;
        int logicalWidth = pointerLogicalWidth > 0 ? pointerLogicalWidth : sourceWidth;
        int logicalHeight = pointerLogicalHeight > 0 ? pointerLogicalHeight : sourceHeight;
        int x = Math.max(0, Math.min(logicalWidth - 1,
                (int)((event.getX() - destination.left)
                        * logicalWidth / destination.width())));
        int y = Math.max(0, Math.min(logicalHeight - 1,
                (int)((event.getY() - destination.top)
                        * logicalHeight / destination.height())));
        if (action == MotionEvent.ACTION_DOWN) pointer.send(3, x, y);
        else if (action == MotionEvent.ACTION_MOVE) pointer.send(4, x, y);
        else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            pointer.send(5, x, y);
            touching = false;
            performClick();
        }
        return true;
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }

    private RectF destinationForTouch() {
        RectF result = new RectF();
        calculateDestination(getWidth(), getHeight(), sourceWidth, sourceHeight,
                canvasScalePercent, canvasPosition, stretchToFill, result);
        return result;
    }

    private static void calculateDestination(int viewportWidth, int viewportHeight,
            int sourceWidth, int sourceHeight, int scalePercent, int position,
            boolean stretchToFill, RectF output) {
        if (viewportWidth <= 0 || viewportHeight <= 0 || sourceWidth <= 0 || sourceHeight <= 0) {
            output.setEmpty();
            return;
        }
        if (stretchToFill) {
            output.set(0f, 0f, viewportWidth, viewportHeight);
            return;
        }
        float scale = Math.min(viewportWidth / (float)sourceWidth,
                viewportHeight / (float)sourceHeight) * scalePercent / 100f;
        float width = sourceWidth * scale;
        float height = sourceHeight * scale;
        float top = position == 2 ? viewportHeight - height
                : position == 1 ? (viewportHeight - height) / 2f : 0f;
        output.set((viewportWidth - width) / 2f, top,
                (viewportWidth + width) / 2f, top + height);
    }

    private static final class RendererImpl implements GLSurfaceView.Renderer {
        private static final int GL_FRAMEBUFFER = 36160;
        private static final int GL_TEXTURE_2D = 3553;
        private static final int GL_RGB = 6407;
        private static final int GL_BGRA_EXT = 0x80E1;
        private static final int GL_UNSIGNED_SHORT_5_6_5 = 33635;
        private static final int GL_TEXTURE0 = 33984;
        private static final int GL_COLOR_BUFFER_BIT = 16384;
        private static final int GL_VERTEX_SHADER = 35633;
        private static final int GL_FRAGMENT_SHADER = 35632;
        private static final int GL_COMPILE_STATUS = 35713;
        private static final int GL_LINK_STATUS = 35714;
        private static final int GL_UNPACK_ALIGNMENT = 3317;

        private static final float[] QUAD = {
                -1f, -1f, 0f, 1f,
                 1f, -1f, 1f, 1f,
                -1f,  1f, 0f, 0f,
                 1f,  1f, 1f, 0f
        };
        private final ShaderFrameView owner;
        private final Object frameLock = new Object();
        private final Object statsLock = new Object();
        private int[] pendingPixels = new int[0];
        private int[] sparePixels = new int[0];
        private ByteBuffer pendingSharedBgra;
        private ByteBuffer spareSharedBgra;
        private int pendingWidth;
        private int pendingHeight;
        private boolean frameQueued;
        private boolean pendingIsSharedBgra;
        private boolean hasFrame;
        private int sourceWidth;
        private int sourceHeight;
        private int viewportWidth;
        private int viewportHeight;
        private int outputWidth;
        private int outputHeight;
        private int outputX;
        private int outputY;
        private int sourceTexture;
        private Program directFilterProgram;
        private ByteBuffer uploadBgraBytes;
        private IntBuffer uploadBgraPixels;
        private volatile boolean bgraUploadSupported;
        private ShortBuffer uploadPixels;
        private long expectedIntervalNanos;
        private long lastDrawNanos;
        private long renderedFrames;
        private long intervalTotalNanos;
        private long intervalMaxNanos;
        private long drawTotalNanos;
        private long drawMaxNanos;

        RendererImpl(ShaderFrameView owner) {
            this.owner = owner;
            sourceWidth = owner.sourceWidth;
            sourceHeight = owner.sourceHeight;
            setRefreshRateHz(60);
        }

        void setRefreshRateHz(int refreshRateHz) {
            expectedIntervalNanos = 1_000_000_000L
                    / Math.max(30, Math.min(240, refreshRateHz));
        }

        void submitFrame(int width, int height, int[] pixels) {
            int count = width * height;
            synchronized (frameLock) {
                if (pendingPixels.length != count) {
                    pendingPixels = new int[count];
                    sparePixels = new int[count];
                }
                System.arraycopy(pixels, 0, pendingPixels, 0, count);
                pendingWidth = width;
                pendingHeight = height;
                pendingIsSharedBgra = false;
                frameQueued = true;
            }
        }

        boolean canUseSharedBgraFrame() {
            return bgraUploadSupported && sourceTexture != 0;
        }

        boolean submitSharedBgraFrame(int width, int height, ByteBuffer source) {
            if (!canUseSharedBgraFrame()) return false;
            int byteCount = width * height * 4;
            if (source.capacity() < byteCount) return false;
            synchronized (frameLock) {
                if (!bgraUploadSupported) return false;
                if (pendingSharedBgra == null || pendingSharedBgra.capacity() != byteCount) {
                    pendingSharedBgra = ByteBuffer.allocateDirect(byteCount)
                            .order(ByteOrder.nativeOrder());
                    spareSharedBgra = ByteBuffer.allocateDirect(byteCount)
                            .order(ByteOrder.nativeOrder());
                    pendingPixels = new int[0];
                    sparePixels = new int[0];
                }
                ByteBuffer sourceBytes = source.duplicate();
                sourceBytes.position(0);
                sourceBytes.limit(byteCount);
                pendingSharedBgra.clear();
                pendingSharedBgra.put(sourceBytes);
                pendingSharedBgra.position(0);
                pendingWidth = width;
                pendingHeight = height;
                pendingIsSharedBgra = true;
                frameQueued = true;
            }
            return true;
        }

        @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
            sourceTexture = 0;
            directFilterProgram = null;
            String directShader = owner.filterMode == GameSettings.FILTER_LCD
                    ? "shaders/lcd_direct.frag" : "shaders/crt_grid_direct.frag";
            String filterName = owner.filterMode == GameSettings.FILTER_LCD ? "LCD" : "CRT Grid";
            directFilterProgram = createProgram(directShader, "single-pass " + filterName);
            if (directFilterProgram != null) {
                Log.i(TAG, "Using single-pass " + filterName + " filter");
            } else {
                Log.e(TAG, "Single-pass " + filterName
                        + " shader unavailable; filter output will be blank");
            }
            String extensions = GLES20.glGetString(GLES20.GL_EXTENSIONS);
            bgraUploadSupported = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN
                    && hasExtension(extensions, "GL_EXT_texture_format_BGRA8888");
            if (bgraUploadSupported)
                Log.i(TAG, "Using direct BGRA frame upload to avoid per-pixel RGB565 conversion");
            else
                Log.i(TAG, "Direct BGRA upload unavailable; using RGB565 conversion");
            GLES20.glDisable(GLES20.GL_DEPTH_TEST);
            GLES20.glDisable(GLES20.GL_CULL_FACE);
            GLES20.glEnable(GLES20.GL_BLEND);
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
            while (GLES20.glGetError() != GLES20.GL_NO_ERROR) { }
            ensureSourceTexture();
            if (bgraUploadSupported && GLES20.glGetError() != GLES20.GL_NO_ERROR) {
                Log.w(TAG, "BGRA texture allocation failed; using RGB565 frame upload");
                bgraUploadSupported = false;
                ensureSourceTexture();
            }
        }

        @Override public void onSurfaceChanged(GL10 gl, int width, int height) {
            viewportWidth = width;
            viewportHeight = height;
            GLES20.glViewport(0, 0, width, height);
            updateOutputGeometry();
        }

        @Override public void onDrawFrame(GL10 gl) {
            long started = System.nanoTime();
            int[] frame = null;
            ByteBuffer sharedBgraFrame = null;
            int newWidth = 0;
            int newHeight = 0;
            synchronized (frameLock) {
                if (frameQueued) {
                    if (pendingIsSharedBgra) {
                        sharedBgraFrame = pendingSharedBgra;
                        pendingSharedBgra = spareSharedBgra;
                        spareSharedBgra = sharedBgraFrame;
                    } else {
                        frame = pendingPixels;
                        pendingPixels = sparePixels;
                        sparePixels = frame;
                    }
                    newWidth = pendingWidth;
                    newHeight = pendingHeight;
                    frameQueued = false;
                    pendingIsSharedBgra = false;
                }
            }
            if (frame != null || sharedBgraFrame != null) {
                if (newWidth != sourceWidth || newHeight != sourceHeight) {
                    sourceWidth = newWidth;
                    sourceHeight = newHeight;
                    ensureSourceTexture();
                    updateOutputGeometry();
                }
                if (sharedBgraFrame != null)
                    uploadSharedBgraFrame(sharedBgraFrame, newWidth, newHeight);
                else uploadFrame(frame, newWidth, newHeight);
                hasFrame = true;
            }
            if (!hasFrame || viewportWidth <= 0 || viewportHeight <= 0) {
                clearViewport();
                recordDraw(started);
                return;
            }
            updateOutputGeometry();
            if (directFilterProgram != null) {
                GLES20.glBindFramebuffer(GL_FRAMEBUFFER, 0);
                GLES20.glViewport(0, 0, viewportWidth, viewportHeight);
                clearViewport();
                drawProgram(directFilterProgram, sourceTexture, viewportWidth, viewportHeight,
                        outputX, outputY, outputWidth, outputHeight, sourceWidth, sourceHeight);
            } else {
                GLES20.glBindFramebuffer(GL_FRAMEBUFFER, 0);
                GLES20.glViewport(0, 0, viewportWidth, viewportHeight);
                clearViewport();
            }
            GLES20.glBindTexture(GL_TEXTURE_2D, 0);
            GLES20.glBindFramebuffer(GL_FRAMEBUFFER, 0);
            recordDraw(started);
        }

        private void clearViewport() {
            GLES20.glClearColor(BACKGROUND_RED, BACKGROUND_GREEN, BACKGROUND_BLUE, 1f);
            GLES20.glClear(GL_COLOR_BUFFER_BIT);
        }

        String drainFrameStats() {
            synchronized (statsLock) {
                String result = String.format(Locale.US,
                        "glDraws=%d gapAvg/Max=%.2f/%.2fms >1.5vsync=%d drawCallAvg/Max=%.2f/%.2fms",
                        renderedFrames,
                        renderedFrames < 2 ? 0
                                : intervalTotalNanos / ((renderedFrames - 1) * 1_000_000.0),
                        intervalMaxNanos / 1_000_000.0,
                        renderedFrames < 2 ? 0 : countLateIntervals(),
                        renderedFrames == 0 ? 0
                                : drawTotalNanos / (renderedFrames * 1_000_000.0),
                        drawMaxNanos / 1_000_000.0);
                renderedFrames = intervalTotalNanos = intervalMaxNanos = 0;
                drawTotalNanos = drawMaxNanos = 0;
                lateIntervals = 0;
                return result;
            }
        }

        private long lateIntervals;

        private long countLateIntervals() {
            return lateIntervals;
        }

        private void recordDraw(long started) {
            long finished = System.nanoTime();
            synchronized (statsLock) {
                if (lastDrawNanos != 0) {
                    long interval = started - lastDrawNanos;
                    intervalTotalNanos += interval;
                    intervalMaxNanos = Math.max(intervalMaxNanos, interval);
                    if (interval > expectedIntervalNanos * 3 / 2) lateIntervals++;
                }
                lastDrawNanos = started;
                renderedFrames++;
                long cost = finished - started;
                drawTotalNanos += cost;
                drawMaxNanos = Math.max(drawMaxNanos, cost);
            }
        }

        private void ensureSourceTexture() {
            if (sourceWidth <= 0 || sourceHeight <= 0) return;
            if (sourceTexture != 0) {
                GLES20.glDeleteTextures(1, new int[]{sourceTexture}, 0);
                sourceTexture = 0;
            }
            int[] ids = new int[1];
            GLES20.glGenTextures(1, ids, 0);
            sourceTexture = ids[0];
            GLES20.glBindTexture(GL_TEXTURE_2D, sourceTexture);
            if (bgraUploadSupported) {
                GLES20.glTexImage2D(GL_TEXTURE_2D, 0, GL_BGRA_EXT,
                        sourceWidth, sourceHeight, 0, GL_BGRA_EXT,
                        GLES20.GL_UNSIGNED_BYTE, null);
            } else {
                GLES20.glTexImage2D(GL_TEXTURE_2D, 0, GL_RGB, sourceWidth, sourceHeight,
                        0, GL_RGB, GL_UNSIGNED_SHORT_5_6_5, null);
            }
            setTextureParameters(GLES20.GL_NEAREST);
            GLES20.glBindTexture(GL_TEXTURE_2D, 0);
        }

        private void uploadFrame(int[] pixels, int width, int height) {
            int count = width * height;
            if (bgraUploadSupported) {
                int byteCount = count * 4;
                if (uploadBgraBytes == null || uploadBgraBytes.capacity() != byteCount) {
                    uploadBgraBytes = ByteBuffer.allocateDirect(byteCount)
                            .order(ByteOrder.nativeOrder());
                    uploadBgraPixels = uploadBgraBytes.asIntBuffer();
                }
                uploadBgraPixels.clear();
                uploadBgraPixels.put(pixels, 0, count);
                uploadBgraPixels.position(0);
                GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 4);
                GLES20.glBindTexture(GL_TEXTURE_2D, sourceTexture);
                GLES20.glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, width, height,
                        GL_BGRA_EXT, GLES20.GL_UNSIGNED_BYTE, uploadBgraPixels);
                int uploadError = GLES20.glGetError();
                GLES20.glBindTexture(GL_TEXTURE_2D, 0);
                if (uploadError == GLES20.GL_NO_ERROR) return;
                Log.w(TAG, "BGRA frame upload failed (GL error " + uploadError
                        + "); switching to RGB565");
                bgraUploadSupported = false;
                ensureSourceTexture();
            }
            if (uploadPixels == null || uploadPixels.capacity() != count) {
                ByteBuffer bytes = ByteBuffer.allocateDirect(count * 2)
                        .order(ByteOrder.nativeOrder());
                uploadPixels = bytes.asShortBuffer();
            }
            uploadPixels.clear();
            for (int index = 0; index < count; index++) {
                int color = pixels[index];
                int red = (color >>> 16) & 0xff;
                int green = (color >>> 8) & 0xff;
                int blue = color & 0xff;
                uploadPixels.put((short)(((red >>> 3) << 11)
                        | ((green >>> 2) << 5) | (blue >>> 3)));
            }
            uploadPixels.position(0);
            GLES20.glPixelStorei(GL_UNPACK_ALIGNMENT, 2);
            GLES20.glBindTexture(GL_TEXTURE_2D, sourceTexture);
            GLES20.glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, width, height,
                    GL_RGB, GL_UNSIGNED_SHORT_5_6_5, uploadPixels);
            GLES20.glBindTexture(GL_TEXTURE_2D, 0);
        }

        private void uploadSharedBgraFrame(ByteBuffer frameBytes, int width, int height) {
            int byteCount = width * height * 4;
            ByteBuffer upload = frameBytes.duplicate();
            upload.position(0);
            upload.limit(byteCount);
            GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 4);
            GLES20.glBindTexture(GL_TEXTURE_2D, sourceTexture);
            GLES20.glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, width, height,
                    GL_BGRA_EXT, GLES20.GL_UNSIGNED_BYTE, upload);
            int uploadError = GLES20.glGetError();
            GLES20.glBindTexture(GL_TEXTURE_2D, 0);
            if (uploadError == GLES20.GL_NO_ERROR) return;

            Log.w(TAG, "Shared BGRA frame upload failed (GL error " + uploadError
                    + "); switching to RGB565");
            bgraUploadSupported = false;
            ensureSourceTexture();
            int[] pixels = new int[width * height];
            frameBytes.duplicate().order(ByteOrder.nativeOrder())
                    .asIntBuffer().get(pixels);
            uploadFrame(pixels, width, height);
        }

        private void updateOutputGeometry() {
            if (viewportWidth <= 0 || viewportHeight <= 0) return;
            RectF destination = new RectF();
            calculateDestination(viewportWidth, viewportHeight, sourceWidth, sourceHeight,
                    owner.canvasScalePercent, owner.canvasPosition,
                    owner.stretchToFill, destination);
            if (destination.isEmpty()) {
                outputWidth = outputHeight = 0;
                return;
            }
            outputWidth = Math.max(1, Math.round(destination.width()));
            outputHeight = Math.max(1, Math.round(destination.height()));
            outputX = Math.round(destination.left);
            int top = Math.round(destination.top);
            outputY = viewportHeight - top - outputHeight;
        }

        private void setTextureParameters(int filter) {
            GLES20.glTexParameteri(GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, filter);
            GLES20.glTexParameteri(GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, filter);
            GLES20.glTexParameteri(GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S,
                    GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexParameteri(GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T,
                    GLES20.GL_CLAMP_TO_EDGE);
        }

        private static boolean hasExtension(String extensions, String wanted) {
            if (extensions == null || wanted == null || wanted.isEmpty()) return false;
            for (String extension : extensions.split(" "))
                if (wanted.equals(extension)) return true;
            return false;
        }

        private void drawProgram(Program program, int texture, int screenWidth,
                int screenHeight, int offsetX, int offsetY, int width, int height,
                int inputWidth, int inputHeight) {
            GLES20.glUseProgram(program.id);
            GLES20.glActiveTexture(GL_TEXTURE0);
            GLES20.glBindTexture(GL_TEXTURE_2D, texture);
            if (program.texture >= 0) GLES20.glUniform1i(program.texture, 0);
            if (program.outputSize >= 0)
                GLES20.glUniform2f(program.outputSize, width, height);
            if (program.screenSize >= 0)
                GLES20.glUniform2f(program.screenSize, screenWidth, screenHeight);
            if (program.outputOffset >= 0)
                GLES20.glUniform2f(program.outputOffset, offsetX, offsetY);
            if (program.sourceSize >= 0)
                GLES20.glUniform2f(program.sourceSize, inputWidth, inputHeight);
            if (program.renderScale >= 0)
                GLES20.glUniform1f(program.renderScale, owner.renderScale);
            if (program.gridStrength >= 0) GLES20.glUniform1f(program.gridStrength, 0.3f);
            if (program.subpixelStrength >= 0)
                GLES20.glUniform1f(program.subpixelStrength, 0.2f);
            if (program.lcdBrightness >= 0)
                GLES20.glUniform1f(program.lcdBrightness, 1.15f);

            owner.quadBufferPosition(0);
            GLES20.glEnableVertexAttribArray(program.position);
            GLES20.glVertexAttribPointer(program.position, 2, GLES20.GL_FLOAT,
                    false, 16, owner.quadBuffer());
            owner.quadBufferPosition(2);
            GLES20.glEnableVertexAttribArray(program.texCoord);
            GLES20.glVertexAttribPointer(program.texCoord, 2, GLES20.GL_FLOAT,
                    false, 16, owner.quadBuffer());
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
            GLES20.glDisableVertexAttribArray(program.position);
            GLES20.glDisableVertexAttribArray(program.texCoord);
            owner.quadBufferPosition(0);
        }

        private Program createProgram(String fragmentPath, String label) {
            String vertex = readShader("shaders/vertex.vert");
            String fragment = readShader(fragmentPath);
            if (vertex == null || fragment == null) return null;
            Program result = linkProgram(vertex, fragment);
            if (result == null) {
                Log.e(TAG, label + " shader program failed; no alternate path will be used");
            }
            return result;
        }

        private String readShader(String path) {
            StringBuilder source = new StringBuilder();
            try (InputStream input = owner.getContext().getAssets().open(path);
                    BufferedReader reader = new BufferedReader(new InputStreamReader(
                            input, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) source.append(line).append('\n');
                return source.toString();
            } catch (IOException error) {
                Log.e(TAG, "Cannot load shader " + path, error);
                return null;
            }
        }

        private Program linkProgram(String vertexSource, String fragmentSource) {
            int vertex = compileShader(GL_VERTEX_SHADER, vertexSource);
            if (vertex == 0) return null;
            int fragment = compileShader(GL_FRAGMENT_SHADER, fragmentSource);
            if (fragment == 0) {
                GLES20.glDeleteShader(vertex);
                return null;
            }
            int id = GLES20.glCreateProgram();
            GLES20.glAttachShader(id, vertex);
            GLES20.glAttachShader(id, fragment);
            GLES20.glLinkProgram(id);
            int[] status = new int[1];
            GLES20.glGetProgramiv(id, GL_LINK_STATUS, status, 0);
            GLES20.glDeleteShader(vertex);
            GLES20.glDeleteShader(fragment);
            if (status[0] == 0) {
                Log.e(TAG, "GL program link failed: " + GLES20.glGetProgramInfoLog(id));
                GLES20.glDeleteProgram(id);
                return null;
            }
            return new Program(id);
        }

        private int compileShader(int type, String source) {
            int shader = GLES20.glCreateShader(type);
            GLES20.glShaderSource(shader, source);
            GLES20.glCompileShader(shader);
            int[] status = new int[1];
            GLES20.glGetShaderiv(shader, GL_COMPILE_STATUS, status, 0);
            if (status[0] == 0) {
                Log.e(TAG, "GL shader compile failed: " + GLES20.glGetShaderInfoLog(shader));
                GLES20.glDeleteShader(shader);
                return 0;
            }
            return shader;
        }
    }

    private FloatBuffer quadBuffer;

    private FloatBuffer quadBuffer() {
        if (quadBuffer == null) {
            ByteBuffer bytes = ByteBuffer.allocateDirect(16 * 4)
                    .order(ByteOrder.nativeOrder());
            quadBuffer = bytes.asFloatBuffer();
            quadBuffer.put(RendererImpl.QUAD);
            quadBuffer.position(0);
        }
        return quadBuffer;
    }

    private void quadBufferPosition(int position) {
        quadBuffer().position(position);
    }

    private static final class Program {
        final int id;
        final int position;
        final int texCoord;
        final int texture;
        final int outputSize;
        final int screenSize;
        final int outputOffset;
        final int sourceSize;
        final int renderScale;
        final int gridStrength;
        final int subpixelStrength;
        final int lcdBrightness;

        Program(int id) {
            this.id = id;
            position = GLES20.glGetAttribLocation(id, "aPosition");
            texCoord = GLES20.glGetAttribLocation(id, "aTexCoord");
            texture = GLES20.glGetUniformLocation(id, "uTexture");
            outputSize = GLES20.glGetUniformLocation(id, "uOutputSize");
            screenSize = GLES20.glGetUniformLocation(id, "uScreenSize");
            outputOffset = GLES20.glGetUniformLocation(id, "uOutputOffset");
            sourceSize = GLES20.glGetUniformLocation(id, "uSrcSize");
            renderScale = GLES20.glGetUniformLocation(id, "uRenderScale");
            gridStrength = GLES20.glGetUniformLocation(id, "uGridStrength");
            subpixelStrength = GLES20.glGetUniformLocation(id, "uSubpixelStrength");
            lcdBrightness = GLES20.glGetUniformLocation(id, "uLcdBrightness");
        }
    }

}
