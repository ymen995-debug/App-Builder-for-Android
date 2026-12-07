package com.sherlock.facesearch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

/**
 * Displays bounding boxes around detected faces and lets the user tap one to select it.
 */
public class FaceOverlayView extends View {

    public interface OnFaceSelectedListener {
        void onFaceSelected(int index, Rect bitmapRect);
    }

    private final List<Rect> bitmapFaces = new ArrayList<>();
    private final List<RectF> viewFaces = new ArrayList<>();
    private int selectedIndex = 0;
    private int imageWidth = 1;
    private int imageHeight = 1;
    private OnFaceSelectedListener listener;

    private final Paint selectedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint unselectedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public FaceOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        selectedPaint.setStyle(Paint.Style.STROKE);
        selectedPaint.setStrokeWidth(6f);
        selectedPaint.setColor(ContextCompat.getColor(context, R.color.face_box_selected));

        unselectedPaint.setStyle(Paint.Style.STROKE);
        unselectedPaint.setStrokeWidth(4f);
        unselectedPaint.setColor(ContextCompat.getColor(context, R.color.face_box_unselected));
    }

    public void setOnFaceSelectedListener(OnFaceSelectedListener listener) {
        this.listener = listener;
    }

    public void setFaces(List<Rect> faces, int bmpWidth, int bmpHeight) {
        bitmapFaces.clear();
        bitmapFaces.addAll(faces);
        imageWidth = Math.max(1, bmpWidth);
        imageHeight = Math.max(1, bmpHeight);
        selectedIndex = 0;
        recalculateViewRects();
        invalidate();
    }

    public void clearFaces() {
        bitmapFaces.clear();
        viewFaces.clear();
        selectedIndex = -1;
        invalidate();
    }

    @Nullable
    public Rect getSelectedBitmapRect() {
        if (selectedIndex >= 0 && selectedIndex < bitmapFaces.size()) {
            return bitmapFaces.get(selectedIndex);
        }
        return null;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        recalculateViewRects();
    }

    private void recalculateViewRects() {
        viewFaces.clear();
        if (getWidth() == 0 || getHeight() == 0 || bitmapFaces.isEmpty()) {
            return;
        }
        float scale = Math.min((float) getWidth() / imageWidth, (float) getHeight() / imageHeight);
        float dx = (getWidth() - imageWidth * scale) / 2f;
        float dy = (getHeight() - imageHeight * scale) / 2f;

        for (Rect r : bitmapFaces) {
            viewFaces.add(new RectF(
                    r.left * scale + dx,
                    r.top * scale + dy,
                    r.right * scale + dx,
                    r.bottom * scale + dy
            ));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        for (int i = 0; i < viewFaces.size(); i++) {
            RectF box = viewFaces.get(i);
            Paint paint = (i == selectedIndex) ? selectedPaint : unselectedPaint;
            canvas.drawRoundRect(box, 14f, 14f, paint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP && !viewFaces.isEmpty()) {
            float x = event.getX();
            float y = event.getY();
            for (int i = 0; i < viewFaces.size(); i++) {
                if (viewFaces.get(i).contains(x, y)) {
                    selectedIndex = i;
                    invalidate();
                    if (listener != null) {
                        listener.onFaceSelected(i, bitmapFaces.get(i));
                    }
                    return true;
                }
            }
        }
        return super.onTouchEvent(event);
    }
}
