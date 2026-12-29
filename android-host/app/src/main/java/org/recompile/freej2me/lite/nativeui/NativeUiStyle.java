package org.recompile.freej2me.lite.nativeui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.ProgressBar;
import org.recompile.freej2me.lite.GlassEffectLevels;
import org.recompile.freej2me.lite.GlassEdgeDrawable;
import org.recompile.freej2me.lite.R;

/** Shared visual tokens for Android's native LCDUI presentation. */
final class NativeUiStyle {
    static final int GROUPED_BACKGROUND = 0xFF0E1826;
    static final int SURFACE = 0xFF192434;
    static final int MENU_SURFACE = 0xFF192434;
    static final int FIELD_SURFACE = 0xFF172235;
    static final int INTERACTIVE_SURFACE = 0xFF172235;
    static final int BUTTON_SURFACE = 0xFF192434;
    static final int LIST_SELECTED_SURFACE = 0xFF2B3548;
    static final int DIVIDER = 0xFF26354A;
    static final int BUTTON_OUTLINE = 0xFF3D4A5E;
    private static final int FILTER_BUTTON_OUTLINE = 0x463D4A5E;
    static final int FIELD_OUTLINE = 0xFF3D4A5E;
    static final int INTERACTIVE_OUTLINE = 0xFF34445B;
    static final int TITLE_DIVIDER_INSET_DP = 8;
    static final int COMMAND_DIVIDER_INSET_DP = 8;
    static final int TITLE_BAR_HEIGHT_DP = 46;
    static final int ACCENT = 0xFFB9C3FF;
    static final int ACCENT_CONTAINER = 0xFF2F313A;
    static final int MENU_OUTLINE = 0xFF3D4A5E;
    static final int MENU_RADIUS_DP = 14;
    static final int COMMAND_BUTTON_HEIGHT_DP = 48;
    static final int COMMAND_MENU_ROW_HEIGHT_DP = 52;
    static final int COMMAND_BUTTON_RADIUS_DP = 24;
    static final int COMMAND_MENU_SCREEN_EDGE_INSET_DP = 12;
    static final int TEXT_LINE_SPACING_DP = 3;
    static final int COMMAND_MENU_BUTTON_GAP_DP = 24;
    private static final int FOCUS_ACCENT = 0xFF8797EF;
    // Keep active frosted-glass states consistent with focused rows.
    private static final int GLASS_ACTIVE_OVERLAY = GlassEffectLevels.FOCUSED_ROW_OVERLAY_COLOR;
    // Match the focused result row in the memory editor.
    private static final int MEMORY_RESULT_FOCUS_OVERLAY =
            GlassEffectLevels.FOCUSED_ROW_OVERLAY_COLOR;
    // Level 2 uses the same blur radius as level 1 with this lighter tint.
    private static final int GLASS_LEVEL_2_OVERLAY = 0x33FFFFFF;
    private static final int GLASS_CONTROL_OUTLINE = 0x80DCE1EB;
    private static final int GLASS_DIVIDER = 0x33FFFFFF;
    static final int ON_ACCENT_CONTAINER = 0xFFE5E1E9;
    private static final int PRIMARY_TEXT = 0xFFE8EFF7;
    private static final int SECONDARY_TEXT = 0x80FFFFFF;
    private static final int SECONDARY_CONTROL = 0xFF9DAABB;
    private static final int CHOICE_PRIMARY_TEXT = 0xFFE5E1E9;
    private static final int MENU_PRIMARY_TEXT = 0xFFE8EFF7;
    private static boolean frostedGlassEnabled;

    private NativeUiStyle() { }

    static void setFrostedGlassEnabled(boolean enabled) {
        frostedGlassEnabled = enabled;
    }

    static boolean isFrostedGlassEnabled() {
        return frostedGlassEnabled;
    }

    static int dividerColor() {
        return frostedGlassEnabled ? GLASS_DIVIDER : DIVIDER;
    }

    static Drawable glassEdge(Context context, int radiusDp) {
        float strokeWidth = Math.max(0.5f,
                context.getResources().getDisplayMetrics().density);
        return new GlassEdgeDrawable(dp(context, radiusDp), strokeWidth);
    }

    static int themedOutlineColor(int fallback) {
        return outline(fallback);
    }

    static int backgroundColor(int color) {
        return frostedGlassEnabled && color == GROUPED_BACKGROUND
                ? Color.TRANSPARENT : color;
    }

    static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static int primaryText(Context context) {
        return PRIMARY_TEXT;
    }

    static int secondaryText(Context context) {
        return SECONDARY_TEXT;
    }

    static int choicePrimaryText(Context context) {
        return CHOICE_PRIMARY_TEXT;
    }

    static int menuPrimaryText(Context context) {
        return MENU_PRIMARY_TEXT;
    }

    static int accent(Context context) {
        return ACCENT;
    }

    static Drawable card(Context context, int radiusDp) {
        return shape(context, SURFACE, outline(BUTTON_OUTLINE), radiusDp);
    }

    static Drawable menuSurface(Context context) {
        return shape(context, MENU_SURFACE, outline(MENU_OUTLINE), MENU_RADIUS_DP);
    }

    static Drawable commandMenuSurface(Context context) {
        return gradient(context, MENU_SURFACE, Color.TRANSPARENT,
                dp(context, MENU_RADIUS_DP));
    }

    static Drawable dropdownSurface(Context context) {
        return menuSurface(context);
    }

    static int menuWidth(Context context, int availableWidth, int leftInset) {
        return commandMenuWidth(context, availableWidth, leftInset);
    }

    static int commandMenuWidth(Context context, int availableWidth, int leftInset) {
        android.util.DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        int shortSide = Math.min(metrics.widthPixels, metrics.heightPixels);
        int viewport = availableWidth > 0
                ? Math.min(availableWidth, shortSide) : shortSide;
        int inset = Math.max(0, leftInset);
        int maximum = Math.max(1, viewport - inset * 2);
        // Anchor width to the shorter display side so rotation cannot widen it.
        int fixedWidth = Math.round(shortSide * 0.6f);
        return Math.min(fixedWidth, maximum);
    }

    static int commandMenuHeight(Context context, int rowCount, int availableHeight) {
        int rowHeight = dp(context, COMMAND_MENU_ROW_HEIGHT_DP);
        int desired = Math.max(rowHeight, Math.max(0, rowCount) * rowHeight) + dp(context, 2);
        return Math.max(1, Math.min(desired, Math.max(1, availableHeight)));
    }

    static int menuHeight(Context context, int rowCount, int availableHeight) {
        int rowHeight = dp(context, COMMAND_MENU_ROW_HEIGHT_DP);
        int desired = Math.max(rowHeight, Math.max(0, rowCount) * rowHeight) + dp(context, 2);
        return Math.min(desired, Math.max(rowHeight + dp(context, 2), availableHeight));
    }

    static Drawable spinnerControl(Context context) {
        return new LayerDrawable(new Drawable[]{
                control(context), new DropdownArrowDrawable(context, SECONDARY_CONTROL, ACCENT)
        });
    }

    static Drawable control(Context context) {
        return control(context, FIELD_SURFACE);
    }

    static Drawable control(Context context, int focusedSurface) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused},
                shape(context, focusedSurface,
                        frostedGlassEnabled ? FOCUS_ACCENT : ACCENT, 8));
        states.addState(new int[]{android.R.attr.state_pressed},
                frostedGlassEnabled
                        ? activeControl(context, FIELD_SURFACE, outline(FIELD_OUTLINE), 8)
                        : shape(context, FIELD_SURFACE, FIELD_OUTLINE, 8));
        states.addState(new int[0],
                shape(context, FIELD_SURFACE, outline(FIELD_OUTLINE), 8));
        return states;
    }

    static Drawable choiceRow(Context context) {
        StateListDrawable states = new StateListDrawable();
        int activeFill = frostedGlassEnabled ? GLASS_ACTIVE_OVERLAY : LIST_SELECTED_SURFACE;
        states.addState(new int[]{android.R.attr.state_pressed},
                shape(context, activeFill, Color.TRANSPARENT, 0));
        states.addState(new int[0], shape(context, Color.TRANSPARENT, Color.TRANSPARENT, 0));
        return states;
    }

    static Drawable commandMenuRow(Context context) {
        StateListDrawable states = new StateListDrawable();
        int[][] selected = new int[][]{
                {android.R.attr.state_focused},
                {android.R.attr.state_activated},
                {android.R.attr.state_selected},
                {android.R.attr.state_pressed}
        };
        int activeFill = frostedGlassEnabled ? GLASS_ACTIVE_OVERLAY : LIST_SELECTED_SURFACE;
        for (int[] state : selected) {
            states.addState(state,
                    shape(context, activeFill, Color.TRANSPARENT, 0));
        }
        states.addState(new int[0],
                shape(context, Color.TRANSPARENT, Color.TRANSPARENT, 0));
        return states;
    }

    static Drawable listRowSelector(Context context) {
        return listRowSelector(context, true);
    }

    static Drawable activeListRowSelector(Context context) {
        return listRowSelector(context, false);
    }

    private static Drawable listRowSelector(Context context, boolean includeFocus) {
        StateListDrawable states = new StateListDrawable();
        if (includeFocus) {
            states.addState(new int[]{android.R.attr.state_focused},
                    shape(context, listRowFocusFill(), Color.TRANSPARENT, 0));
        }
        int[][] activeStates = {
                {android.R.attr.state_activated},
                {android.R.attr.state_selected},
                {android.R.attr.state_pressed}
        };
        for (int[] state : activeStates) {
            states.addState(state, activeListRow(context));
        }
        states.addState(new int[0], shape(context, Color.TRANSPARENT, Color.TRANSPARENT, 0));
        return states;
    }

    static Drawable activeListRow(Context context) {
        return shape(context, listRowActiveFill(), Color.TRANSPARENT, 0);
    }

    static Drawable focusedListRow(Context context) {
        return shape(context, listRowFocusFill(), Color.TRANSPARENT, 0);
    }

    private static int listRowActiveFill() {
        return frostedGlassEnabled ? GLASS_ACTIVE_OVERLAY : LIST_SELECTED_SURFACE;
    }

    private static int listRowFocusFill() {
        return frostedGlassEnabled ? MEMORY_RESULT_FOCUS_OVERLAY : LIST_SELECTED_SURFACE;
    }

    static void styleProgress(Context context, ProgressBar progress) {
        ColorStateList accent = ColorStateList.valueOf(ACCENT);
        progress.setIndeterminateTintList(accent);
        progress.setProgressTintList(accent);
        progress.setProgressBackgroundTintList(
                ColorStateList.valueOf(outline(BUTTON_OUTLINE)));
    }

    static void styleSlider(Context context, android.widget.SeekBar slider) {
        ColorStateList accent = ColorStateList.valueOf(ACCENT);
        int thumbSafeInset = dp(context, 16);
        slider.setPaddingRelative(thumbSafeInset, slider.getPaddingTop(),
                thumbSafeInset, slider.getPaddingBottom());
        slider.setProgressTintList(accent);
        slider.setThumbTintList(accent);
        slider.setProgressBackgroundTintList(
                ColorStateList.valueOf(outline(INTERACTIVE_OUTLINE)));
    }

    static Drawable interactive(Context context) {
        return ripple(context, INTERACTIVE_SURFACE, outline(INTERACTIVE_OUTLINE), 10);
    }

    static Drawable itemPress(Context context) {
        return ripple(context, Color.TRANSPARENT, Color.TRANSPARENT, 8,
                frostedGlassEnabled ? GLASS_ACTIVE_OVERLAY : 0xAA2B3548);
    }

    static Drawable formButton(Context context, boolean enabled) {
        int stroke = Color.TRANSPARENT;
        if (enabled) return ripple(context, ACCENT, stroke,
                COMMAND_BUTTON_RADIUS_DP, 0x33B9C3FF);
        return shape(context, ACCENT, stroke,
                COMMAND_BUTTON_RADIUS_DP);
    }

    static void styleFormButton(Context context, TextView button, boolean enabled) {
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setGravity(android.view.Gravity.CENTER);
        button.setIncludeFontPadding(false);
        button.setSingleLine(true);
        button.setEllipsize(android.text.TextUtils.TruncateAt.END);
        button.setPadding(dp(context, 12), 0, dp(context, 12), 0);
        button.setTextColor(GROUPED_BACKGROUND);
        button.setBackground(formButton(context, enabled));
    }

    private static Drawable buttonBackground(Context context) {
        return buttonBackground(context, true);
    }

    private static Drawable buttonBackground(Context context, boolean glassRim) {
        if (!frostedGlassEnabled) {
            return ripple(context, BUTTON_SURFACE, FILTER_BUTTON_OUTLINE,
                    COMMAND_BUTTON_RADIUS_DP);
        }
        StateListDrawable states = new StateListDrawable();
        int[][] activeStates = {
                {android.R.attr.state_focused},
                {android.R.attr.state_activated},
                {android.R.attr.state_selected},
                {android.R.attr.state_pressed}
        };
        for (int[] state : activeStates) {
            if (glassRim) {
                states.addState(state, activeControl(context, BUTTON_SURFACE,
                        outline(FILTER_BUTTON_OUTLINE), COMMAND_BUTTON_RADIUS_DP));
            } else {
                states.addState(state, new LayerDrawable(new Drawable[]{
                        shape(context, BUTTON_SURFACE, Color.TRANSPARENT,
                                COMMAND_BUTTON_RADIUS_DP),
                        shape(context, GLASS_ACTIVE_OVERLAY, Color.TRANSPARENT,
                                COMMAND_BUTTON_RADIUS_DP)
                }));
            }
        }
        states.addState(new int[0],
                ripple(context, BUTTON_SURFACE,
                        glassRim ? outline(FILTER_BUTTON_OUTLINE) : Color.TRANSPARENT,
                        COMMAND_BUTTON_RADIUS_DP));
        return states;
    }

    private static Drawable activeControl(Context context, int fill, int outline,
            int radiusDp) {
        if (!frostedGlassEnabled) return shape(context, fill, outline, radiusDp);
        return new LayerDrawable(new Drawable[]{
                shape(context, fill, Color.TRANSPARENT, radiusDp),
                shape(context, GLASS_ACTIVE_OVERLAY, Color.TRANSPARENT, radiusDp),
                shape(context, Color.TRANSPARENT, outline, radiusDp)
        });
    }

    private static Drawable ripple(Context context, int fill, int stroke, int radiusDp) {
        return ripple(context, fill, stroke, radiusDp, 0x33B9C3FF);
    }

    private static Drawable ripple(Context context, int fill, int stroke, int radiusDp, int rippleColor) {
        Drawable content = shape(context, fill, stroke, radiusDp);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, null);
    }

    private static Drawable shape(Context context, int fill, int stroke, int radiusDp) {
        int radius = dp(context, radiusDp);
        if (frostedGlassEnabled && stroke == GLASS_CONTROL_OUTLINE && fill != ACCENT) {
            Drawable edge = glassEdge(context, radiusDp);
            if (Color.alpha(fill) != 0xFF) return edge;
            Drawable levelTwoTint = gradient(context, GLASS_LEVEL_2_OVERLAY,
                    Color.TRANSPARENT, radius);
            return new LayerDrawable(new Drawable[]{levelTwoTint, edge});
        }
        if (!frostedGlassEnabled || Color.alpha(fill) != 0xFF) {
            return gradient(context, fill, stroke, radius);
        }

        // Primary actions keep their lavender fill; dark glass surfaces must
        // not retain an almost-opaque legacy fill over the blurred backdrop.
        if (fill == ACCENT) {
            int accentFill = (fill & 0x00FFFFFF) | 0xD9000000;
            return gradient(context, accentFill, stroke, radius);
        }
        Drawable levelTwoTint = gradient(context, GLASS_LEVEL_2_OVERLAY,
                Color.TRANSPARENT, radius);
        if (stroke == Color.TRANSPARENT) return levelTwoTint;
        Drawable outline = gradient(context, Color.TRANSPARENT, stroke, radius);
        return new LayerDrawable(new Drawable[]{levelTwoTint, outline});
    }

    private static int outline(int fallback) {
        return frostedGlassEnabled ? GLASS_CONTROL_OUTLINE : fallback;
    }

    private static GradientDrawable gradient(Context context, int fill, int stroke,
            int radiusPx) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(radiusPx);
        if (stroke != Color.TRANSPARENT) {
            shape.setStroke(Math.max(1, dp(context, 1)), stroke);
        }
        return shape;
    }

    private static final class DropdownArrowDrawable extends Drawable {
        private final float rightInset;
        private final int iconSize;
        private final android.graphics.drawable.Drawable icon;
        private final int mutedColor;
        private final int focusedColor;
        private boolean focused;

        DropdownArrowDrawable(Context context, int mutedColor, int focusedColor) {
            rightInset = dp(context, 18);
            iconSize = Math.round(dp(context, 24));
            icon = context.getDrawable(R.drawable.google_icon_arrow_drop_down).mutate();
            this.mutedColor = mutedColor;
            this.focusedColor = focusedColor;
        }

        @Override public void draw(Canvas canvas) {
            float centerX = getBounds().right - rightInset;
            float centerY = getBounds().exactCenterY();
            int left = Math.round(centerX - iconSize / 2f);
            int top = Math.round(centerY - iconSize / 2f);
            icon.setTint(focused ? focusedColor : mutedColor);
            icon.setBounds(left, top, left + iconSize, top + iconSize);
            icon.draw(canvas);
        }

        @Override public boolean isStateful() { return true; }

        @Override protected boolean onStateChange(int[] state) {
            boolean next = false;
            for (int value : state) if (value == android.R.attr.state_focused) {
                next = true;
                break;
            }
            if (focused == next) return false;
            focused = next;
            invalidateSelf();
            return true;
        }

        @Override public void setAlpha(int alpha) { icon.setAlpha(alpha); invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter filter) {
            icon.setColorFilter(filter);
            invalidateSelf();
        }
        @Override public int getOpacity() { return icon.getOpacity(); }
    }

    static void styleButton(Context context, Button button, boolean prominent) {
        button.setAllCaps(false);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        button.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        button.setGravity(android.view.Gravity.CENTER);
        button.setIncludeFontPadding(false);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(dp(context, 16), 0, dp(context, 16), 0);
        button.setBackgroundTintList(null);
        button.setTextColor(PRIMARY_TEXT);
        button.setBackground(buttonBackground(context));
        button.setElevation(0);
        button.setStateListAnimator(null);
    }

    static void styleCommandButton(Context context, Button button, boolean prominent) {
        button.setAllCaps(false);
        button.setSingleLine(true);
        button.setEllipsize(android.text.TextUtils.TruncateAt.END);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setGravity(android.view.Gravity.CENTER);
        button.setIncludeFontPadding(false);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(dp(context, 12), 0, dp(context, 12), 0);
        button.setBackgroundTintList(null);
        button.setElevation(0);
        button.setStateListAnimator(null);
        if (prominent) {
            button.setTextColor(GROUPED_BACKGROUND);
            button.setBackground(formButton(context, true));
        } else {
            button.setTextColor(PRIMARY_TEXT);
            button.setBackground(buttonBackground(context, false));
        }
    }

}
