package org.recompile.freej2me.lite;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** Movable in-game auto click button, toolbar, and draggable target markers. */
final class AutoClickOverlay extends FrameLayout {
    interface Listener {
        boolean canvasBounds(RectF output);
        List<AutoClickEngine.Action> actions();
        void toggleRunning();
        void editActions();
        void closeAutoClick();
        void pointMoved(AutoClickEngine.Action action, boolean finished);
        void pointDragStarted();
        void buttonMoved(float x, float y);
    }

    private static final int ACCENT = 0xFFB5C1FF;
    private static final int TEXT = 0xFFF2F4FA;
    private static final int TOOLBAR_GAP_DP = 8;

    private final Listener listener;
    private final ImageView button;
    private final LinearLayout toolbar;
    private final TextView runAction;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF canvas = new RectF();
    private final int size;
    private float positionX = 1f, positionY = 0.35f;
    private boolean running;
    private boolean dragging;
    private int draggedPoint = -1;
    private int safeInsetLeft, safeInsetTop, safeInsetRight, safeInsetBottom;
    private float downRawX, downRawY, downX, downY;

    AutoClickOverlay(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        size = dp(52);
        setWillNotDraw(false);

        button = new ImageView(context);
        button.setImageResource(R.drawable.edge_autoclick);
        button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int buttonIconInset = dp(14);
        button.setPadding(buttonIconInset, buttonIconInset,
                buttonIconInset, buttonIconInset);
        button.setClickable(true);
        button.setFocusable(true);
        button.setContentDescription("Auto click");
        addView(button, new LayoutParams(size, size, Gravity.TOP | Gravity.LEFT));
        button.setOnTouchListener((view, event) -> drag(event));
        button.setOnClickListener(view -> toggleExpanded());

        toolbar = new LinearLayout(context);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setBackground(round(GamepadControlView.KEY_BG, dp(22),
                GamepadControlView.KEY_STROKE));
        toolbar.setVisibility(GONE);
        runAction = toolbarAction(context, "Bật");
        runAction.setOnClickListener(view -> listener.toggleRunning());
        toolbarAction(context, "Thiết lập").setOnClickListener(view -> listener.editActions());
        toolbarAction(context, "Đóng").setOnClickListener(view -> listener.closeAutoClick());
        addView(toolbar, new LayoutParams(LayoutParams.WRAP_CONTENT, dp(44),
                Gravity.TOP | Gravity.LEFT));
        styleButton();
    }

    private TextView label(Context context, String text) {
        TextView view = new TextView(context);
        view.setText(AppLocalization.text(context, text));
        view.setTextSize(12);
        view.setTypeface(android.graphics.Typeface.create("sans-serif-medium",
                android.graphics.Typeface.BOLD));
        view.setGravity(Gravity.CENTER);
        view.setClickable(true);
        view.setFocusable(true);
        return view;
    }

    private TextView toolbarAction(Context context, String text) {
        TextView view = label(context, text);
        view.setTextSize(14);
        view.setTextColor(0xFFFFFFFF);
        view.setPadding(dp(8), 0, dp(8), 0);
        toolbar.addView(view, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        return view;
    }

    void setPosition(float x, float y) {
        positionX = Math.max(0f, Math.min(1f, x));
        positionY = Math.max(0f, Math.min(1f, y));
        requestLayout();
    }

    void setSafeInsets(int left, int top, int right, int bottom) {
        left = Math.max(0, left);
        top = Math.max(0, top);
        right = Math.max(0, right);
        bottom = Math.max(0, bottom);
        if (safeInsetLeft == left && safeInsetTop == top
                && safeInsetRight == right && safeInsetBottom == bottom) return;
        safeInsetLeft = left;
        safeInsetTop = top;
        safeInsetRight = right;
        safeInsetBottom = bottom;
        requestLayout();
    }

    void setRunning(boolean value) {
        running = value;
        runAction.setText(AppLocalization.text(getContext(), value ? "Dừng" : "Bật"));
        styleButton();
        requestLayout();
        invalidate();
    }

    void setExpanded(boolean expanded) {
        toolbar.setVisibility(expanded ? VISIBLE : GONE);
        requestLayout();
        invalidate();
    }

    private void toggleExpanded() {
        setExpanded(toolbar.getVisibility() != VISIBLE);
    }

    private void styleButton() {
        boolean highlighted = running;
        GradientDrawable background = round(
                highlighted ? GamepadControlView.KEY_PRESSED_BG : GamepadControlView.KEY_BG,
                size / 2, GamepadControlView.KEY_STROKE);
        button.setBackground(background);
        button.setColorFilter(highlighted ? 0xFF0E1826 : 0xFFFFFFFF);
    }

    private int preferredToolbarWidth() {
        float widestLabel = 0f;
        for (int index = 0; index < toolbar.getChildCount(); index++) {
            TextView action = (TextView) toolbar.getChildAt(index);
            widestLabel = Math.max(widestLabel,
                    action.getPaint().measureText(action.getText().toString()));
        }
        int segmentWidth = Math.max(dp(60), (int) Math.ceil(widestLabel) + dp(16));
        return segmentWidth * toolbar.getChildCount();
    }

    private boolean drag(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downRawX = event.getRawX();
                downRawY = event.getRawY();
                downX = button.getLeft();
                downY = button.getTop();
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = event.getRawX() - downRawX;
                float dy = event.getRawY() - downRawY;
                int slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
                if (!dragging && Math.hypot(dx, dy) < slop) return true;
                dragging = true;
                setPosition(normalizePosition(downX + dx,
                                minimumButtonX(getWidth()), maximumButtonX(getWidth())),
                        normalizePosition(downY + dy,
                                minimumButtonY(getHeight()), maximumButtonY(getHeight())));
                return true;
            case MotionEvent.ACTION_UP:
                if (dragging) listener.buttonMoved(positionX, positionY);
                else button.performClick();
                return true;
            default:
                return true;
        }
    }

    @Override protected void onLayout(boolean changed, int left, int top,
            int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        int width = right - left, height = bottom - top;
        int x = positionedX(width);
        int y = positionedY(height);
        button.layout(x, y, x + size, y + size);
        if (toolbar.getVisibility() != VISIBLE) return;
        int[] position = chooseToolbarPosition(width, height, x, y,
                toolbar.getMeasuredWidth(), toolbar.getMeasuredHeight());
        toolbar.layout(position[0], position[1],
                position[0] + toolbar.getMeasuredWidth(),
                position[1] + toolbar.getMeasuredHeight());
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        if (toolbar.getVisibility() != VISIBLE) return;

        int width = getMeasuredWidth();
        int safeWidth = Math.max(0, safeRightBound(width) - safeLeftBound(width));
        int barWidth = Math.min(preferredToolbarWidth(), safeWidth);
        toolbar.measure(
                MeasureSpec.makeMeasureSpec(barWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(dp(44), MeasureSpec.EXACTLY));
    }

    private int[] chooseToolbarPosition(int width, int height, int buttonX, int buttonY,
            int barWidth, int barHeight) {
        int gap = dp(TOOLBAR_GAP_DP);
        int minX = safeLeftBound(width);
        int maxX = Math.max(minX, safeRightBound(width) - barWidth);
        int minY = safeTopBound(height);
        int maxY = Math.max(minY, safeBottomBound(height) - barHeight);
        int leftX = buttonX - barWidth - gap;
        int rightX = buttonX + size + gap;
        boolean leftFits = leftX >= minX;
        boolean rightFits = rightX <= safeRightBound(width) - barWidth;
        boolean preferLeft = buttonX + size / 2 > width / 2;

        if (preferLeft && leftFits)
            return new int[]{leftX,
                    clamp(buttonY + (size - barHeight) / 2, minY, maxY)};
        if (!preferLeft && rightFits)
            return new int[]{rightX,
                    clamp(buttonY + (size - barHeight) / 2, minY, maxY)};
        if (leftFits)
            return new int[]{leftX,
                    clamp(buttonY + (size - barHeight) / 2, minY, maxY)};
        if (rightFits)
            return new int[]{rightX,
                    clamp(buttonY + (size - barHeight) / 2, minY, maxY)};

        // Neither horizontal side can fit the full action bar. Try below and above
        // the floating button, matching the movable tool hub in GamepadEditorActivity.
        int alignedX = clamp(buttonX, minX, maxX);
        int belowY = buttonY + size + gap;
        int aboveY = buttonY - barHeight - gap;
        int roomBelow = safeBottomBound(height) - belowY;
        int roomAbove = aboveY - minY;
        if (roomBelow >= barHeight) return new int[]{alignedX, belowY};
        if (roomAbove >= barHeight) return new int[]{alignedX, aboveY};

        int[] below = {alignedX, clamp(belowY, minY, maxY)};
        int[] above = {alignedX, clamp(aboveY, minY, maxY)};
        long belowScore = toolbarOverlapScore(
                buttonX, buttonY, below[0], below[1], barWidth, barHeight);
        long aboveScore = toolbarOverlapScore(
                buttonX, buttonY, above[0], above[1], barWidth, barHeight);
        return belowScore <= aboveScore ? below : above;
    }

    private long toolbarOverlapScore(int buttonX, int buttonY, int barX, int barY,
            int barWidth, int barHeight) {
        int overlapWidth = Math.max(0,
                Math.min(barX + barWidth, buttonX + size) - Math.max(barX, buttonX));
        int overlapHeight = Math.max(0,
                Math.min(barY + barHeight, buttonY + size) - Math.max(barY, buttonY));
        long overlap = (long) overlapWidth * overlapHeight;
        return overlap * 10000L + Math.abs(barX - buttonX) + Math.abs(barY - buttonY);
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private int positionedX(int width) {
        return Math.round(minimumButtonX(width)
                + positionX * (maximumButtonX(width) - minimumButtonX(width)));
    }

    private int positionedY(int height) {
        return Math.round(minimumButtonY(height)
                + positionY * (maximumButtonY(height) - minimumButtonY(height)));
    }

    private int minimumButtonX(int width) {
        return Math.min(safeLeftBound(width), Math.max(0, width - size));
    }

    private int maximumButtonX(int width) {
        return Math.max(minimumButtonX(width),
                Math.max(0, safeRightBound(width) - size));
    }

    private int minimumButtonY(int height) {
        return Math.min(safeTopBound(height), Math.max(0, height - size));
    }

    private int maximumButtonY(int height) {
        return Math.max(minimumButtonY(height),
                Math.max(0, safeBottomBound(height) - size));
    }

    private int safeLeftBound(int width) {
        return Math.min(width, Math.max(0, safeInsetLeft));
    }

    private int safeRightBound(int width) {
        return Math.max(safeLeftBound(width), width - Math.min(width, safeInsetRight));
    }

    private int safeTopBound(int height) {
        return Math.min(height, Math.max(0, safeInsetTop));
    }

    private int safeBottomBound(int height) {
        return Math.max(safeTopBound(height), height - Math.min(height, safeInsetBottom));
    }

    private static float normalizePosition(float value, int minimum, int maximum) {
        if (maximum <= minimum) return 0f;
        return Math.max(0f, Math.min(1f, (value - minimum) / (maximum - minimum)));
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent event) {
        if (event.getActionMasked() != MotionEvent.ACTION_DOWN)
            return draggedPoint != -1;
        // The floating AUTO control and its toolbar take priority over target markers
        // underneath them. Otherwise a marker can intercept the press before its child.
        if (inside(button, event.getX(), event.getY())
                || toolbar.getVisibility() == VISIBLE
                        && inside(toolbar, event.getX(), event.getY())) {
            draggedPoint = -1;
            return false;
        }
        if (!listener.canvasBounds(canvas)) return false;
        List<AutoClickEngine.Action> actions = listener.actions();
        float hitRadius = dp(25);
        float hitRadiusSquared = hitRadius * hitRadius;
        float nearestDistanceSquared = Float.MAX_VALUE;
        int nearest = -1;
        for (int index = 0; index < actions.size(); index++) {
            AutoClickEngine.Action action = actions.get(index);
            if (!action.point) continue;
            float x = canvas.left + action.x * canvas.width();
            float y = canvas.top + action.y * canvas.height();
            float dx = event.getX() - x;
            float dy = event.getY() - y;
            float distanceSquared = dx * dx + dy * dy;
            if (distanceSquared <= hitRadiusSquared
                    && distanceSquared < nearestDistanceSquared) {
                nearestDistanceSquared = distanceSquared;
                nearest = index;
            }
        }
        if (nearest >= 0) {
            if (running) {
                // Consume touches on locked markers instead of accidentally forwarding
                // an attempted drag to the game underneath.
                draggedPoint = -2;
                return true;
            }
            draggedPoint = nearest;
            listener.pointDragStarted();
            return true;
        }
        return false;
    }

    private static boolean inside(View child, float x, float y) {
        return x >= child.getLeft() && x < child.getRight()
                && y >= child.getTop() && y < child.getBottom();
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (draggedPoint == -2) {
            if (event.getActionMasked() == MotionEvent.ACTION_UP
                    || event.getActionMasked() == MotionEvent.ACTION_CANCEL)
                draggedPoint = -1;
            return true;
        }
        if (draggedPoint >= 0) {
            if (event.getActionMasked() == MotionEvent.ACTION_MOVE) {
                movePoint(event.getX(), event.getY(), false);
            } else if (event.getActionMasked() == MotionEvent.ACTION_UP
                    || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                movePoint(event.getX(), event.getY(), true);
                draggedPoint = -1;
                return true;
            }
            return true;
        }

        return false;
    }

    private void movePoint(float x, float y, boolean finished) {
        if (draggedPoint < 0 || !listener.canvasBounds(canvas)
                || canvas.width() <= 0f || canvas.height() <= 0f) return;
        List<AutoClickEngine.Action> actions = listener.actions();
        if (draggedPoint >= actions.size()) return;
        AutoClickEngine.Action action = actions.get(draggedPoint);
        if (!action.point) return;
        action.x = Math.max(0f, Math.min(1f, (x - canvas.left) / canvas.width()));
        action.y = Math.max(0f, Math.min(1f, (y - canvas.top) / canvas.height()));
        listener.pointMoved(action, finished);
        invalidate();
    }

    @Override protected void onDraw(Canvas target) {
        super.onDraw(target);
        if (!listener.canvasBounds(canvas)) return;
        List<AutoClickEngine.Action> actions = listener.actions();
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(dp(12));
        paint.setTypeface(android.graphics.Typeface.create(
                "sans-serif-medium", android.graphics.Typeface.BOLD));
        for (int index = 0; index < actions.size(); index++) {
            AutoClickEngine.Action action = actions.get(index);
            if (!action.point) continue;
            float x = canvas.left + action.x * canvas.width();
            float y = canvas.top + action.y * canvas.height();
            paint.setColor(running ? GamepadControlView.KEY_BG : 0xCC111927);
            paint.setStyle(Paint.Style.FILL);
            target.drawCircle(x, y, dp(18), paint);
            paint.setColor(ACCENT);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2.5f));
            target.drawCircle(x, y, dp(18), paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(TEXT);
            target.drawText(Integer.toString(index + 1), x, y + dp(4.5f), paint);
        }
    }

    private GradientDrawable round(int color, int radius) {
        return round(color, radius, 0);
    }

    private GradientDrawable round(int color, int radius, int strokeColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        if (strokeColor != 0) drawable.setStroke(dp(1), strokeColor);
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
