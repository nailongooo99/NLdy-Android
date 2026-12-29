package ink.pengfei.douyin.ui;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

/**
 * Glasmio source-derived eight-spoke indicator, 45-degree ticks at 125 ms.
 * Reference: glasmio-scaffold/.../GlasmioPullToRefreshBox.kt.
 * No timer survives ProgressBar detachment; scheduling uses Drawable callbacks.
 */
public final class GlasmioProgressDrawable extends Drawable implements Animatable {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int color;
    private int tick,alpha=255;
    private boolean running;
    private final Runnable next=new Runnable() {
        @Override public void run() {
            if(!running || !isVisible()) return;
            tick=(tick+1)%GlasmioTokens.PROGRESS_SPOKES;
            invalidateSelf();
            scheduleSelf(this,SystemClock.uptimeMillis()+GlasmioTokens.PROGRESS_TICK_MS);
        }
    };
    public GlasmioProgressDrawable(int color) {
        this.color=color;
        paint.setStrokeCap(Paint.Cap.ROUND);
    }
    @Override public void draw(Canvas c) {
        Rect b=getBounds();
        float d=Math.min(b.width(),b.height());
        if(d<=0) return;
        c.save();
        c.translate(b.exactCenterX(),b.exactCenterY());
        c.rotate(tick*360f/GlasmioTokens.PROGRESS_SPOKES);
        paint.setStrokeWidth(Math.max(1f,d*.11f));
        for(int i=0;i<GlasmioTokens.PROGRESS_SPOKES;i++) {
            paint.setColor(color);
            paint.setAlpha(Math.round(alpha*(color>>>24)/255f*(.12f+i*GlasmioTokens.PROGRESS_ALPHA_STEP)));
            c.drawLine(0,-d*.20f,0,-d*.41f,paint);
            c.rotate(360f/GlasmioTokens.PROGRESS_SPOKES);
        }
        c.restore();
    }
    @Override public void start() {
        if(running) return;
        running=true;
        if(isVisible()) scheduleSelf(next,SystemClock.uptimeMillis()+GlasmioTokens.PROGRESS_TICK_MS);
    }
    @Override public void stop() { running=false;unscheduleSelf(next); }
    @Override public boolean isRunning() {return running;}
    @Override public boolean setVisible(boolean visible,boolean restart) {
        boolean changed=super.setVisible(visible,restart);
        unscheduleSelf(next);
        if(visible&&running) {
            if(restart) tick=0;
            scheduleSelf(next,SystemClock.uptimeMillis()+GlasmioTokens.PROGRESS_TICK_MS);
        }
        return changed;
    }
    @Override public void setAlpha(int alpha) { this.alpha=alpha;invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter filter) {paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity() {return PixelFormat.TRANSLUCENT;}
}
