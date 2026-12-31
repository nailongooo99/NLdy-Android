package ink.pengfei.douyin.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

/** 细线进度条：扩大触摸区域，拖动时显示圆点；放手时才请求播放器跳转。 */
public class SeekLine extends View {
    public interface DragListener {
        boolean onStart();
        void onPreview(int progress);
        void onFinish(int progress, boolean cancelled);
    }

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float trackH, dotR, inset;
    private int max = 1000, progress, preview;
    private boolean edgeToEdge, dragging;
    private int pointerId = -1;
    private DragListener dragListener;

    public SeekLine(Context c) {
        super(c);
        trackH = Ui.dp(c, 4);
        dotR = Ui.dp(c, 5);
        inset = dotR + Ui.dp(c, 12);
        track.setColor(CouiTokens.DARK.sliderBackground);
        fill.setColor(CouiTokens.WHITE);
        dot.setColor(CouiTokens.WHITE);
        setContentDescription("视频播放进度");
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    public void setDragListener(DragListener listener) { dragListener = listener; }
    public boolean isDragging() { return dragging; }

    public void setMax(int value) {
        max = Math.max(1, value);
        progress = Math.min(max, progress);
        invalidate();
    }

    public void setEdgeToEdge(boolean value) {
        edgeToEdge = value;
        requestLayout();
        invalidate();
    }

    public void setProgress(int value) {
        int v = Math.max(0, Math.min(max, value));
        if (v == progress) return;
        progress = v;
        if (!dragging) invalidate();
    }

    private float left() { return edgeToEdge ? 0 : inset; }
    private float right() { return edgeToEdge ? getWidth() : getWidth() - inset; }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec),
                resolveSize(Ui.dp(getContext(), 36), heightSpec));
    }

    @Override protected void onDraw(Canvas canvas) {
        float cy = edgeToEdge && !dragging ? getHeight() - trackH / 2f : getHeight() / 2f;
        float l = left(), r = right();
        if (r <= l) return;
        float x = l + (r - l) * ((dragging ? preview : progress) / (float) max);
        float half = (dragging ? trackH * 1.5f : trackH) / 2f;
        canvas.drawRoundRect(l, cy - half, r, cy + half, half, half, track);
        canvas.drawRoundRect(l, cy - half, x, cy + half, half, half, fill);
        if (dragging || !edgeToEdge) {
            canvas.drawCircle(Math.max(dotR, Math.min(getWidth() - dotR, x)), cy, dotR, dot);
        }
    }

    private void previewAt(float x) {
        preview = PlaybackGesture.progress(x, left(), right(), max);
        if (dragListener != null) dragListener.onPreview(preview);
        invalidate();
    }

    public void cancelDrag() {
        finish(true);
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
    }

    private void finish(boolean cancelled) {
        if (!dragging) return;
        dragging = false;
        pointerId = -1;
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
        if (dragListener != null) dragListener.onFinish(preview, cancelled);
        invalidate();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (!isEnabled() || dragListener == null || !dragListener.onStart()) return false;
                dragging = true;
                pointerId = e.getPointerId(0);
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                previewAt(e.getX());
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging) return true;
                int i = e.findPointerIndex(pointerId);
                if (i < 0) finish(true); else previewAt(e.getX(i));
                return true;
            case MotionEvent.ACTION_UP:
                if (dragging) {
                    previewAt(e.getX());
                    finish(false);
                    performClick();
                }
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                finish(true);
                // Consume the remainder of this multi-touch sequence; the feed must not swipe.
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_CANCEL:
                cancelDrag();
                return true;
            default:
                return true;
        }
    }

    @Override public boolean performClick() { super.performClick(); return true; }

    @Override public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);
        if (!hasWindowFocus) cancelDrag();
    }

    @Override protected void onDetachedFromWindow() {
        cancelDrag();
        super.onDetachedFromWindow();
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.SeekBar");
        info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(
                AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT, 0, max, progress));
        info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
        info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
    }

    @Override public boolean performAccessibilityAction(int action, android.os.Bundle args) {
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                || action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) {
            if (dragListener == null || !dragListener.onStart()) return false;
            int next = Math.max(0, Math.min(max, progress
                    + (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ? 50 : -50)));
            dragListener.onPreview(next);
            dragListener.onFinish(next, false);
            return true;
        }
        return super.performAccessibilityAction(action, args);
    }
}
