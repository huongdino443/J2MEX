package org.recompile.freej2me.lite;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** Subtle edge reflections drawn over the navigation blur, behind its controls. */
public final class NavigationGlassEdgeView extends View {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint upperReflection = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private final float density;
    private final float cornerRadiusDp;
    private final boolean drawFill;
    private float radius;
    private Shader verticalEdgeShader;
    private Shader horizontalReflectionShader;

    public NavigationGlassEdgeView(Context context) {
        this(context, 36f);
    }

    public NavigationGlassEdgeView(Context context, float cornerRadiusDp) {
        this(context, cornerRadiusDp, true);
    }

    public NavigationGlassEdgeView(Context context, float cornerRadiusDp, boolean drawFill) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        this.cornerRadiusDp = cornerRadiusDp;
        this.drawFill = drawFill;
        fillPaint.setColor(0x0C909090);
        edgePaint.setStyle(Paint.Style.STROKE);
        edgePaint.setStrokeWidth(Math.max(1f, density * 0.85f));
        edgePaint.setStrokeJoin(Paint.Join.ROUND);
        edgePaint.setStrokeCap(Paint.Cap.ROUND);
        upperReflection.setStyle(Paint.Style.STROKE);
        upperReflection.setStrokeWidth(Math.max(1f, density * 0.7f));
        upperReflection.setStrokeCap(Paint.Cap.ROUND);
        setWillNotDraw(false);
    }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        float inset = density * 0.75f;
        bounds.set(inset, inset, width - inset, height - inset);
        if (bounds.width() <= 0 || bounds.height() <= 0) return;
        radius = Math.min(cornerRadiusDp * density,
                Math.min(bounds.width(), bounds.height()) * 0.5f);
        verticalEdgeShader = new LinearGradient(0f, bounds.top, 0f, bounds.bottom,
                new int[]{0x24F4F4F4, 0x18EEEEEE, 0x10EEEEEE, 0x20CCCCCC},
                new float[]{0f, 0.28f, 0.72f, 1f}, Shader.TileMode.CLAMP);
        horizontalReflectionShader = new LinearGradient(bounds.left + radius,
                bounds.top + 1f, bounds.right - radius, bounds.top + 1f,
                new int[]{0x00FFFFFF, 0x20FFFFFF, 0x2AFFFFFF, 0x20FFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.22f, 0.5f, 0.78f, 1f}, Shader.TileMode.CLAMP);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (bounds.width() <= 0 || bounds.height() <= 0) return;
        if (drawFill) canvas.drawRoundRect(bounds, radius, radius, fillPaint);
        edgePaint.setShader(verticalEdgeShader);
        canvas.drawRoundRect(bounds, radius, radius, edgePaint);
        upperReflection.setShader(horizontalReflectionShader);
        canvas.drawLine(bounds.left + radius, bounds.top + 1f,
                bounds.right - radius, bounds.top + 1f, upperReflection);
    }
}
