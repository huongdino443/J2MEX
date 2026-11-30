package org.recompile.freej2me.lite;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import eightbitlab.com.blurview.BlurTarget;
import eightbitlab.com.blurview.BlurView;
import eightbitlab.com.blurview.BlurViewFacade;

/** One clipped frosted surface over the game frame and the live gamepad overlay. */
final class RuntimeGlassSurface extends FrameLayout {
    private final BlurViewFacade blurController;
    private final BlurView blurView;
    private final View border;
    private final int cornerRadiusPx;
    private View contentView;
    private boolean blurAutoUpdateEnabled;
    private boolean blurAutoUpdateAllowed = true;
    private boolean externallyRefreshed;
    private boolean viewportGatedBlurUpdates;
    private boolean occludesGamepad = true;
    private boolean frameSourceInvalidationEnabled = true;

    RuntimeGlassSurface(Context context, BlurTarget target, int cornerRadiusPx,
            int borderColor) {
        this(context, target, cornerRadiusPx, borderColor, GlassEffectLevels.LEVEL_1);
    }

    RuntimeGlassSurface(Context context, BlurTarget target, int cornerRadiusPx,
            int borderColor, int blurLevel) {
        this(context, target, cornerRadiusPx, borderColor, blurLevel,
                GlassEffectLevels.overlayColor(blurLevel));
    }

    RuntimeGlassSurface(Context context, BlurTarget target, int cornerRadiusPx,
            int borderColor, int blurLevel, int overlayColor) {
        super(context);
        this.cornerRadiusPx = Math.max(0, cornerRadiusPx);
        GradientDrawable clip = rounded(context, Color.TRANSPARENT,
                this.cornerRadiusPx, Color.TRANSPARENT);
        setBackground(clip);
        setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        setClipToOutline(true);
        setClipChildren(true);
        setClipToPadding(true);

        BlurViewFacade contentBlurController = null;
        BlurView contentBlurView = null;
        if (target != null) {
            contentBlurView = new BlurView(context);
            contentBlurView.setBackground(rounded(context, Color.TRANSPARENT,
                    cornerRadiusPx, Color.TRANSPARENT));
            contentBlurView.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            contentBlurView.setClipToOutline(true);
            contentBlurView.setClickable(false);
            contentBlurView.setFocusable(false);
            contentBlurView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            contentBlurController = contentBlurView.setupWith(target)
                    .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                    .setBlurRadius(GlassEffectLevels.blurRadius(blurLevel))
                    .setOverlayColor(overlayColor)
                    .setBlurAutoUpdate(false);
            addView(contentBlurView, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        blurController = contentBlurController;
        blurView = contentBlurView;
        border = new View(context);
        border.setBackground(rounded(context, Color.TRANSPARENT, cornerRadiusPx, borderColor));
        border.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        border.setClickable(false);
        border.setFocusable(false);
        addView(border, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    void setContent(View content) {
        setContent(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void setContent(View content, FrameLayout.LayoutParams layoutParams) {
        if (contentView != null && contentView.getParent() == this)
            removeView(contentView);
        if (content.getParent() instanceof ViewGroup)
            ((ViewGroup) content.getParent()).removeView(content);
        int cornerRadius = getBackground() instanceof GradientDrawable
                ? Math.round(((GradientDrawable) getBackground()).getCornerRadius()) : 0;
        content.setBackground(rounded(getContext(), Color.TRANSPARENT,
                cornerRadius, Color.TRANSPARENT));
        content.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        content.setClipToOutline(true);
        contentView = content;
        addView(content, Math.max(0, getChildCount() - 1), layoutParams);
    }

    void setBorderOverlay(View overlay) {
        if (border != null) border.setVisibility(View.GONE);
        if (overlay == null) return;
        overlay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        overlay.setClickable(false);
        overlay.setFocusable(false);
        addView(overlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    void setBlurAutoUpdate(boolean enabled) {
        boolean effective = enabled && blurAutoUpdateAllowed;
        if (blurController == null || blurAutoUpdateEnabled == effective) return;
        blurAutoUpdateEnabled = effective;
        blurController.setBlurAutoUpdate(effective);
    }

    boolean isBlurAutoUpdateEnabled() {
        return blurAutoUpdateEnabled;
    }

    void setExternallyRefreshed(boolean enabled) {
        externallyRefreshed = enabled;
        blurAutoUpdateAllowed = !enabled;
        if (blurView != null) {
            blurView.setLayerType(enabled ? View.LAYER_TYPE_HARDWARE : View.LAYER_TYPE_NONE,
                    null);
        }
        setBlurAutoUpdate(blurAutoUpdateEnabled);
    }

    boolean isExternallyRefreshed() {
        return externallyRefreshed;
    }

    void setViewportGatedBlurUpdates(boolean enabled) {
        viewportGatedBlurUpdates = enabled;
    }

    boolean hasViewportGatedBlurUpdates() {
        return viewportGatedBlurUpdates;
    }

    void setOccludesGamepad(boolean occludes) {
        occludesGamepad = occludes;
    }

    boolean occludesGamepad() {
        return occludesGamepad;
    }

    void setFrameSourceInvalidationEnabled(boolean enabled) {
        frameSourceInvalidationEnabled = enabled;
    }

    boolean frameSourceInvalidationEnabled() {
        return frameSourceInvalidationEnabled;
    }

    void invalidateBlur() {
        if (blurView != null) blurView.postInvalidate();
    }

    int glassCornerRadiusPx() {
        return cornerRadiusPx;
    }

    private static GradientDrawable rounded(Context context, int fillColor,
            int cornerRadiusPx, int strokeColor) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fillColor);
        shape.setCornerRadius(Math.max(0, cornerRadiusPx));
        if (strokeColor != Color.TRANSPARENT) {
            int strokeWidth = Math.max(1, Math.round(
                    context.getResources().getDisplayMetrics().density));
            shape.setStroke(strokeWidth, strokeColor);
        }
        return shape;
    }
}
