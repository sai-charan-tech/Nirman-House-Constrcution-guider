package com.nirman.app.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Simple tap-to-draw plot boundary view.
 * Tap on the view to add boundary points; when editable, points are drawn
 * as connected lines (and closed into a polygon once there are 3+ points).
 */
public class PlotOverlayView extends View {

    private final List<float[]> points = new ArrayList<>();
    private boolean editable = false;

    private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public PlotOverlayView(Context context) {
        super(context);
        init();
    }

    public PlotOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public PlotOverlayView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        pointPaint.setColor(Color.parseColor("#1677FF"));
        pointPaint.setStyle(Paint.Style.FILL);

        linePaint.setColor(Color.parseColor("#1677FF"));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(6f);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        fillPaint.setColor(Color.parseColor("#331677FF"));
        fillPaint.setStyle(Paint.Style.FILL);

        setClickable(true);
        setFocusable(true);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!editable) return super.onTouchEvent(event);

        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            points.add(new float[]{event.getX(), event.getY()});
            invalidate();
            performClick();
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (points.isEmpty()) return;

        if (points.size() >= 3) {
            Path fillPath = new Path();
            fillPath.moveTo(points.get(0)[0], points.get(0)[1]);
            for (int i = 1; i < points.size(); i++) {
                fillPath.lineTo(points.get(i)[0], points.get(i)[1]);
            }
            fillPath.close();
            canvas.drawPath(fillPath, fillPaint);
        }

        Path linePath = new Path();
        linePath.moveTo(points.get(0)[0], points.get(0)[1]);
        for (int i = 1; i < points.size(); i++) {
            linePath.lineTo(points.get(i)[0], points.get(i)[1]);
        }
        if (points.size() >= 3) {
            linePath.close();
        }
        canvas.drawPath(linePath, linePaint);

        for (float[] p : points) {
            canvas.drawCircle(p[0], p[1], 10f, pointPaint);
        }
    }

    /** Enables or disables tap-to-add-point editing. */
    public void setEditable(boolean editable) {
        this.editable = editable;
    }

    /** Removes the most recently added point, if any. */
    public void undoLastPoint() {
        if (!points.isEmpty()) {
            points.remove(points.size() - 1);
            invalidate();
        }
    }

    /** Clears all boundary points. */
    public void clearPoints() {
        points.clear();
        invalidate();
    }

    /** Returns the number of boundary points currently placed. */
    public int getPointCount() {
        return points.size();
    }

    /** Resets to a default rectangular placeholder shape, centered in the view. */
    public void resetDefaultShape() {
        points.clear();
        int w = getWidth() > 0 ? getWidth() : 400;
        int h = getHeight() > 0 ? getHeight() : 300;
        float marginX = w * 0.2f;
        float marginY = h * 0.2f;
        points.add(new float[]{marginX, marginY});
        points.add(new float[]{w - marginX, marginY});
        points.add(new float[]{w - marginX, h - marginY});
        points.add(new float[]{marginX, h - marginY});
        invalidate();
    }
}
