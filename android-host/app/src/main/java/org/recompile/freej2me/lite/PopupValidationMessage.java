package org.recompile.freej2me.lite;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Displays an input error inside its owning popup instead of a separately layered window. */
final class PopupValidationMessage {
    private static final int ERROR_COLOR = 0xFFFF785A;
    private static final int BUBBLE_SURFACE = 0xFF252B36;
    private static final int BUBBLE_TEXT = 0xFFF7F8FB;
    private static final int ICON_SIZE_DP = 26;
    private static final int ICON_RIGHT_MARGIN_DP = 8;

    private PopupValidationMessage() { }

    interface VisibilityListener {
        void onErrorVisibilityChanged(boolean visible);
    }

    static Host wrapPopup(Context context, View content) {
        return new Host(context, content);
    }

    static View contentOf(View view) {
        return view instanceof Host ? ((Host) view).content : view;
    }

    static Field wrapField(Context context, View fieldSurface, EditText input) {
        return new Field(context, fieldSurface, input);
    }

    static final class Field {
        private final FrameLayout container;
        private final EditText input;
        private final TextView indicator;
        private final int initialPaddingLeft;
        private final int initialPaddingTop;
        private final int initialPaddingBottom;
        private int paddingRightBeforeError;
        private Host host;
        private String message;
        private VisibilityListener visibilityListener;

        private Field(Context context, View fieldSurface, EditText input) {
            this.input = input;
            initialPaddingLeft = input.getPaddingLeft();
            initialPaddingTop = input.getPaddingTop();
            initialPaddingBottom = input.getPaddingBottom();

            container = new FrameLayout(context);
            container.setClipChildren(false);
            container.setClipToPadding(false);
            container.addView(fieldSurface, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));

            indicator = createIndicator(context);
            indicator.setElevation(dp(context, 12));
            FrameLayout.LayoutParams indicatorParams = new FrameLayout.LayoutParams(
                    dp(context, ICON_SIZE_DP), dp(context, ICON_SIZE_DP),
                    Gravity.RIGHT | Gravity.CENTER_VERTICAL);
            indicatorParams.rightMargin = dp(context, ICON_RIGHT_MARGIN_DP);
            container.addView(indicator, indicatorParams);
            indicator.setOnClickListener(view -> {
                if (message == null || host == null) return;
                if (host.isShowingErrorFor(indicator)) {
                    host.hideError();
                } else {
                    host.showError(indicator, container, message);
                }
            });

            input.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(
                        CharSequence text, int start, int count, int after) { }

                @Override public void onTextChanged(
                        CharSequence text, int start, int before, int count) {
                    clearError();
                }

                @Override public void afterTextChanged(Editable text) { }
            });
        }

        View view() {
            return container;
        }

        void setHost(Host owner) {
            host = owner;
            if (message != null)
                host.showError(indicator, container, message);
        }

        void setOnVisibilityChangedListener(VisibilityListener listener) {
            visibilityListener = listener;
        }

        boolean hasError() {
            return message != null;
        }

        void showError(String text) {
            boolean firstError = message == null;
            message = text == null || text.trim().isEmpty()
                    ? AppLocalization.text(input.getContext(),
                            "Giá trị không hợp lệ hoặc đã thay đổi.")
                    : text;
            if (firstError) {
                paddingRightBeforeError = input.getPaddingRight();
                input.setPadding(initialPaddingLeft, initialPaddingTop,
                        paddingRightBeforeError + dp(input.getContext(), ICON_SIZE_DP + 8),
                        initialPaddingBottom);
            }
            indicator.setVisibility(View.VISIBLE);
            indicator.setContentDescription(AppLocalization.text(input.getContext(),
                    "Lỗi nhập liệu"));
            if (host != null)
                host.showError(indicator, container, message);
            if (firstError && visibilityListener != null)
                visibilityListener.onErrorVisibilityChanged(true);
        }

        void clearError() {
            if (message == null) return;
            message = null;
            if (host != null) host.hideErrorFor(indicator);
            input.setPadding(initialPaddingLeft, initialPaddingTop,
                    paddingRightBeforeError, initialPaddingBottom);
            indicator.setVisibility(View.GONE);
            if (visibilityListener != null) visibilityListener.onErrorVisibilityChanged(false);
        }
    }

    static final class Host extends FrameLayout {
        private final View content;
        private final TextView bubble;
        private View anchor;
        private View widthAnchor;

        private Host(Context context, View content) {
            super(context);
            this.content = content;
            setClipChildren(false);
            setClipToPadding(false);
            setBackgroundColor(Color.TRANSPARENT);
            // Pass fixed popup bounds through so weighted content keeps its approved height.
            addView(content, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));

            bubble = new TextView(context);
            bubble.setTextColor(BUBBLE_TEXT);
            bubble.setTextSize(13);
            bubble.setPadding(dp(context, 12), dp(context, 8),
                    dp(context, 12), dp(context, 8));
            GradientDrawable background = new GradientDrawable();
            background.setColor(BUBBLE_SURFACE);
            background.setCornerRadius(dp(context, 8));
            background.setStroke(dp(context, 1), ERROR_COLOR);
            bubble.setBackground(background);
            bubble.setElevation(dp(context, 8));
            bubble.setVisibility(View.GONE);
            bubble.setClickable(true);
            bubble.setOnClickListener(view -> hideError());
            addView(bubble, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        void showError(View errorAnchor, View errorWidthAnchor, String errorMessage) {
            anchor = errorAnchor;
            widthAnchor = errorWidthAnchor;
            bubble.setText(errorMessage);
            bubble.setVisibility(View.VISIBLE);
            bubble.announceForAccessibility(errorMessage);
            requestLayout();
            invalidate();
        }

        void hideErrorFor(View errorAnchor) {
            if (anchor == errorAnchor) hideError();
        }

        void hideError() {
            anchor = null;
            widthAnchor = null;
            bubble.setVisibility(View.GONE);
        }

        boolean isShowingErrorFor(View errorAnchor) {
            return bubble.getVisibility() == View.VISIBLE && anchor == errorAnchor;
        }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            View popupContent = getChildAt(0);
            measureChildWithMargins(popupContent, widthMeasureSpec, 0,
                    heightMeasureSpec, 0);
            int measuredWidth = resolveSizeAndState(
                    popupContent.getMeasuredWidth() + getPaddingLeft() + getPaddingRight(),
                    widthMeasureSpec, popupContent.getMeasuredState());
            int measuredHeight = resolveSizeAndState(
                    popupContent.getMeasuredHeight() + getPaddingTop() + getPaddingBottom(),
                    heightMeasureSpec,
                    popupContent.getMeasuredState() << MEASURED_HEIGHT_STATE_SHIFT);
            setMeasuredDimension(measuredWidth, measuredHeight);

            if (bubble.getVisibility() == View.VISIBLE) {
                int widthLimit = widthAnchor == null ? measuredWidth
                        : widthAnchor.getMeasuredWidth();
                if (widthLimit <= 0) widthLimit = measuredWidth;
                int maxWidth = Math.max(1,
                        Math.min(widthLimit, measuredWidth - getPaddingLeft() - getPaddingRight()));
                int maxHeight = Math.max(1, measuredHeight - dp(getContext(), 16));
                bubble.measure(
                        MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.AT_MOST),
                        MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST));
            }
        }

        @Override protected void onLayout(boolean changed, int left, int top,
                int right, int bottom) {
            View popupContent = getChildAt(0);
            popupContent.layout(getPaddingLeft(), getPaddingTop(),
                    right - left - getPaddingRight(), bottom - top - getPaddingBottom());
            if (bubble.getVisibility() != View.VISIBLE || anchor == null
                    || widthAnchor == null) return;

            int[] hostLocation = new int[2];
            int[] anchorLocation = new int[2];
            int[] widthAnchorLocation = new int[2];
            getLocationInWindow(hostLocation);
            anchor.getLocationInWindow(anchorLocation);
            widthAnchor.getLocationInWindow(widthAnchorLocation);
            int anchorTop = anchorLocation[1] - hostLocation[1];
            int anchorRight = anchorLocation[0] - hostLocation[0] + anchor.getWidth();
            int widthAnchorLeft = widthAnchorLocation[0] - hostLocation[0];
            int widthAnchorRight = widthAnchorLeft + widthAnchor.getWidth();
            int bubbleWidth = bubble.getMeasuredWidth();
            int bubbleHeight = bubble.getMeasuredHeight();
            int horizontalInset = dp(getContext(), 8);
            int minX = Math.max(horizontalInset, widthAnchorLeft);
            int maxX = Math.max(minX, Math.min(getWidth() - bubbleWidth - horizontalInset,
                    widthAnchorRight - bubbleWidth));
            int x = Math.max(minX, Math.min(anchorRight - bubbleWidth, maxX));

            int gap = dp(getContext(), 6);
            int y = anchorTop - bubbleHeight - gap;
            if (y < horizontalInset)
                y = anchorTop + anchor.getHeight() + gap;
            y = Math.max(horizontalInset,
                    Math.min(y, getHeight() - bubbleHeight - horizontalInset));
            bubble.layout(x, y, x + bubbleWidth, y + bubbleHeight);
        }

        @Override public boolean dispatchTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN
                    && bubble.getVisibility() == View.VISIBLE
                    && !contains(bubble, event.getX(), event.getY())
                    && !contains(anchor, event.getX(), event.getY())) {
                hideError();
            }
            return super.dispatchTouchEvent(event);
        }

        private boolean contains(View view, float x, float y) {
            if (view == null || view.getVisibility() != View.VISIBLE) return false;
            int[] hostLocation = new int[2];
            int[] viewLocation = new int[2];
            getLocationInWindow(hostLocation);
            view.getLocationInWindow(viewLocation);
            float localX = viewLocation[0] - hostLocation[0];
            float localY = viewLocation[1] - hostLocation[1];
            return x >= localX && x <= localX + view.getWidth()
                    && y >= localY && y <= localY + view.getHeight();
        }
    }

    private static TextView createIndicator(Context context) {
        TextView indicator = new TextView(context);
        indicator.setText("!");
        indicator.setTextColor(ERROR_COLOR);
        indicator.setTextSize(17);
        indicator.setTypeface(android.graphics.Typeface.create(
                "sans-serif-medium", android.graphics.Typeface.BOLD));
        indicator.setGravity(Gravity.CENTER);
        GradientDrawable circle = new GradientDrawable();
        circle.setColor(Color.TRANSPARENT);
        circle.setCornerRadius(dp(context, ICON_SIZE_DP));
        circle.setStroke(dp(context, 2), ERROR_COLOR);
        indicator.setBackground(circle);
        indicator.setVisibility(View.GONE);
        indicator.setFocusable(false);
        indicator.setClickable(true);
        return indicator;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
