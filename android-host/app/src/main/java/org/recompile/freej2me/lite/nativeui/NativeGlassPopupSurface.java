package org.recompile.freej2me.lite.nativeui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import eightbitlab.com.blurview.BlurTarget;
import eightbitlab.com.blurview.BlurView;
import eightbitlab.com.blurview.BlurViewFacade;
import org.recompile.freej2me.lite.GlassEffectLevels;

/** A real blur surface for PopupWindows, sampled from the activity below. */
final class NativeGlassPopupSurface extends FrameLayout {
    private final BlurViewFacade blurController;
    private final BlurView blurView;

    NativeGlassPopupSurface(Context context, BlurTarget target, View content,
            int cornerRadiusDp) {
        this(context, target, content, cornerRadiusDp, true,
                GlassEffectLevels.LEVEL_2);
    }

    NativeGlassPopupSurface(Context context, BlurTarget target, View content,
            int cornerRadiusDp, boolean blurAutoUpdate) {
        this(context, target, content, cornerRadiusDp, blurAutoUpdate,
                GlassEffectLevels.LEVEL_2);
    }

    NativeGlassPopupSurface(Context context, BlurTarget target, View content,
            int cornerRadiusDp, boolean blurAutoUpdate, int blurLevel) {
        this(context, target, content, cornerRadiusDp,
                blurAutoUpdate, blurLevel, true);
    }

    NativeGlassPopupSurface(Context context, BlurTarget target, View content,
            int cornerRadiusDp, boolean blurAutoUpdate, int blurLevel,
            boolean showOutline) {
        super(context);
        int radius = NativeUiStyle.dp(context, cornerRadiusDp);
        GradientDrawable clip = rounded(context, radius, Color.TRANSPARENT);
        setBackground(clip);
        setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        setClipToOutline(true);
        setClipChildren(true);
        setClipToPadding(true);

        blurView = new BlurView(context);
        blurView.setBackground(rounded(context, radius, Color.TRANSPARENT));
        blurView.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        blurView.setClipToOutline(true);
        blurView.setClickable(false);
        blurView.setFocusable(false);
        blurView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        blurController = blurView.setupWith(target)
                .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                .setBlurRadius(GlassEffectLevels.blurRadius(blurLevel))
                .setOverlayColor(GlassEffectLevels.overlayColor(blurLevel))
                .setBlurAutoUpdate(blurAutoUpdate);
        addView(blurView, new LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        content.setBackgroundColor(Color.TRANSPARENT);
        addView(content, new LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        if (showOutline) {
            View outline = new View(context);
            outline.setBackground(NativeUiStyle.glassEdge(context, cornerRadiusDp));
            outline.setClickable(false);
            outline.setFocusable(false);
            outline.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            addView(outline, new LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        }
    }

    void stopBlur() {
        blurController.setBlurAutoUpdate(false);
    }

    BlurView blurView() {
        return blurView;
    }

    void invalidateBlur() {
        blurView.postInvalidate();
    }

    private static GradientDrawable rounded(Context context, int radius, int strokeColor) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.TRANSPARENT);
        shape.setCornerRadius(radius);
        if (strokeColor != Color.TRANSPARENT) {
            shape.setStroke(Math.max(1, NativeUiStyle.dp(context, 1)), strokeColor);
        }
        return shape;
    }
}
