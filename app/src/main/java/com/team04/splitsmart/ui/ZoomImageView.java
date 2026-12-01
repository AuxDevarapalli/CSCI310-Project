package com.team04.splitsmart.ui;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageView;

/**
 * An image view for reading receipts (Project 2.5): the photo starts fitted to the screen, can
 * be pinched up to 5x, dragged around while zoomed, and double-tapped to zoom in or back out.
 */
public class ZoomImageView extends AppCompatImageView {
    private static final float MAX_ZOOM = 5f;
    private static final float DOUBLE_TAP_ZOOM = 2.5f;

    private final Matrix matrix = new Matrix();
    private final RectF bounds = new RectF();
    private ScaleGestureDetector scaleDetector;
    private GestureDetector gestureDetector;
    /** Current zoom relative to "fit to screen". */
    private float zoom = 1f;

    public ZoomImageView(@NonNull Context context) {
        super(context);
        init(context);
    }

    public ZoomImageView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ZoomImageView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        init(context);
    }

    private void init(Context context) {
        setScaleType(ScaleType.MATRIX);
        scaleDetector = new ScaleGestureDetector(context,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override
                    public boolean onScale(@NonNull ScaleGestureDetector detector) {
                        zoomBy(detector.getScaleFactor(), detector.getFocusX(),
                                detector.getFocusY());
                        return true;
                    }
                });
        gestureDetector = new GestureDetector(context,
                new GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onDoubleTap(@NonNull MotionEvent e) {
                        if (zoom > 1.01f) {
                            fitToView();
                        } else {
                            zoomBy(DOUBLE_TAP_ZOOM, e.getX(), e.getY());
                        }
                        return true;
                    }

                    @Override
                    public boolean onScroll(@Nullable MotionEvent first, @NonNull MotionEvent e,
                                            float dx, float dy) {
                        if (zoom <= 1.01f) {
                            return false;
                        }
                        matrix.postTranslate(-dx, -dy);
                        keepInside();
                        return true;
                    }
                });
    }

    /** Current zoom relative to "fit to screen" (1 = whole receipt visible). */
    public float getZoom() {
        return zoom;
    }

    @Override
    public void setImageDrawable(@Nullable Drawable drawable) {
        super.setImageDrawable(drawable);
        fitToView();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        fitToView();
    }

    /** Shows the whole image, centered. */
    public void fitToView() {
        Drawable drawable = getDrawable();
        int width = getWidth();
        int height = getHeight();
        if (drawable == null || width == 0 || height == 0 || matrix == null) {
            return;
        }
        float imageWidth = drawable.getIntrinsicWidth();
        float imageHeight = drawable.getIntrinsicHeight();
        if (imageWidth <= 0 || imageHeight <= 0) {
            return;
        }
        float scale = Math.min(width / imageWidth, height / imageHeight);
        matrix.setScale(scale, scale);
        matrix.postTranslate((width - imageWidth * scale) / 2f,
                (height - imageHeight * scale) / 2f);
        zoom = 1f;
        setImageMatrix(matrix);
    }

    private void zoomBy(float factor, float focusX, float focusY) {
        float target = Math.max(1f, Math.min(MAX_ZOOM, zoom * factor));
        float applied = target / zoom;
        zoom = target;
        matrix.postScale(applied, applied, focusX, focusY);
        keepInside();
    }

    /** Centers the image when it is smaller than the view and removes empty edges otherwise. */
    private void keepInside() {
        Drawable drawable = getDrawable();
        if (drawable == null) {
            return;
        }
        bounds.set(0, 0, drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight());
        matrix.mapRect(bounds);
        float dx = shift(bounds.left, bounds.right, getWidth());
        float dy = shift(bounds.top, bounds.bottom, getHeight());
        matrix.postTranslate(dx, dy);
        setImageMatrix(matrix);
    }

    private static float shift(float start, float end, int viewSize) {
        float size = end - start;
        if (size <= viewSize) {
            return (viewSize - size) / 2f - start;
        }
        if (start > 0) {
            return -start;
        }
        if (end < viewSize) {
            return viewSize - end;
        }
        return 0;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);
        gestureDetector.onTouchEvent(event);
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            performClick();
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
