package org.recompile.freej2me.lite;

import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.PopupWindow;

/** Dim layer with an even, soft halo positioned behind an app-owned popup. */
public final class AppPopupDimLayer extends FrameLayout {
    private static final int DEFAULT_HALO_BLUR_RADIUS_DP = 20;
    private static final int DEFAULT_HALO_SHADOW_COLOR = 0x42000000;
    private final PopupHaloView haloView;
    private final ViewTreeObserver.OnGlobalLayoutListener rootLayoutListener =
            this::updateHaloBounds;
    private final OnLayoutChangeListener rootSizeListener =
            (view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) ->
                    updateHaloBounds();
    private final OnLayoutChangeListener popupSizeListener =
            (view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) ->
                    updateHaloBounds();

    private ViewGroup attachedRoot;
    private View attachedPopupContent;
    private PopupWindow attachedPopup;
    private ViewTreeObserver attachedObserver;

    public AppPopupDimLayer(Context context, int dimColor, int cornerRadiusDp) {
        this(context, dimColor, cornerRadiusDp, DEFAULT_HALO_BLUR_RADIUS_DP,
                DEFAULT_HALO_SHADOW_COLOR);
    }

    AppPopupDimLayer(Context context, int dimColor, int cornerRadiusDp,
            int blurRadiusDp, int shadowColor) {
        super(context);
        setBackground(new ColorDrawable(dimColor));
        setClickable(true);
        setClipChildren(false);
        setClipToPadding(false);

        float density = getResources().getDisplayMetrics().density;
        int blurRadius = Math.max(1, Math.round(blurRadiusDp * density));
        int inset = Math.round(blurRadius * 1.6f);
        float cornerRadius = cornerRadiusDp * density;
        haloView = new PopupHaloView(context, inset, blurRadius,
                cornerRadius, shadowColor);
        haloView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        haloView.setClickable(false);
        haloView.setFocusable(false);
        addView(haloView, new FrameLayout.LayoutParams(0, 0));
    }

    static int haloInsetPx(Context context) {
        float density = context.getResources().getDisplayMetrics().density;
        int blurRadius = Math.round(20 * density);
        return Math.round(blurRadius * 1.6f);
    }

    static View createHaloView(Context context, int cornerRadiusDp) {
        float density = context.getResources().getDisplayMetrics().density;
        int blurRadius = Math.round(20 * density);
        int inset = Math.round(blurRadius * 1.6f);
        PopupHaloView view = new PopupHaloView(context, inset, blurRadius,
                cornerRadiusDp * density, 0x42000000);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        view.setClickable(false);
        view.setFocusable(false);
        return view;
    }

    void setDimColor(int dimColor) {
        setBackground(new ColorDrawable(dimColor));
    }

    void setHaloVisible(boolean visible) {
        haloView.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
    }

    public void attach(PopupWindow popup, ViewGroup root) {
        detach();
        attachedPopup = popup;
        attachedRoot = root;
        attachedPopupContent = popup.getContentView();
        if (attachedPopupContent != null)
            attachedPopupContent.addOnLayoutChangeListener(popupSizeListener);
        root.addOnLayoutChangeListener(rootSizeListener);
        attachedObserver = root.getViewTreeObserver();
        if (attachedObserver.isAlive())
            attachedObserver.addOnGlobalLayoutListener(rootLayoutListener);
        post(this::updateHaloBounds);
    }

    public void detach() {
        if (attachedPopupContent != null)
            attachedPopupContent.removeOnLayoutChangeListener(popupSizeListener);
        if (attachedRoot != null) {
            attachedRoot.removeOnLayoutChangeListener(rootSizeListener);
            if (attachedObserver != null && attachedObserver.isAlive())
                attachedObserver.removeOnGlobalLayoutListener(rootLayoutListener);
        }
        attachedPopupContent = null;
        attachedRoot = null;
        attachedPopup = null;
        attachedObserver = null;
    }

    private void updateHaloBounds() {
        if (attachedPopup == null || !attachedPopup.isShowing()
                || attachedPopupContent == null || attachedRoot == null) return;
        int width = attachedPopupContent.getWidth();
        int height = attachedPopupContent.getHeight();
        if (width <= 0 || height <= 0) return;

        int[] popupLocation = new int[2];
        int[] rootLocation = new int[2];
        attachedPopupContent.getLocationOnScreen(popupLocation);
        attachedRoot.getLocationOnScreen(rootLocation);
        popupLocation[0] -= Math.round(attachedPopupContent.getTranslationX());
        popupLocation[1] -= Math.round(attachedPopupContent.getTranslationY());
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) haloView.getLayoutParams();
        int inset = haloView.inset;
        int haloWidth = width + inset * 2;
        int haloHeight = height + inset * 2;
        int left = popupLocation[0] - rootLocation[0] - inset;
        int top = popupLocation[1] - rootLocation[1] - inset;
        if (params.width == haloWidth && params.height == haloHeight
                && params.leftMargin == left && params.topMargin == top) return;
        params.width = haloWidth;
        params.height = haloHeight;
        params.gravity = android.view.Gravity.TOP | android.view.Gravity.LEFT;
        params.setMargins(left, top, 0, 0);
        haloView.setLayoutParams(params);
    }

    @Override protected void onDetachedFromWindow() {
        detach();
        super.onDetachedFromWindow();
    }

    private static final class PopupHaloView extends View {
        private final int inset;
        private final float blurRadius;
        private final float cornerRadius;
        private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF popupShape = new RectF();

        PopupHaloView(Context context, int inset, float blurRadius,
                float cornerRadius, int shadowColor) {
            super(context);
            this.inset = inset;
            this.blurRadius = blurRadius;
            this.cornerRadius = cornerRadius;
            shadowPaint.setColor(shadowColor);
            shadowPaint.setMaskFilter(
                    new BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL));
            clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            popupShape.set(inset, inset, getWidth() - inset, getHeight() - inset);
            int save = canvas.saveLayer(0, 0, getWidth(), getHeight(), null);
            canvas.drawRoundRect(popupShape, cornerRadius, cornerRadius, shadowPaint);
            canvas.drawRoundRect(popupShape, cornerRadius, cornerRadius, clearPaint);
            canvas.restoreToCount(save);
        }
    }
}
