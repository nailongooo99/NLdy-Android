package ink.pengfei.douyin.ui;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

/** Native View port of COUI ProgressIndicator.kt's COUILoadingView ring.
 * The arc makes one turn per second; lifecycle uses Drawable callbacks.
 */
public final class CouiProgressDrawable extends Drawable implements Animatable {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int color;
    private final float density;
    private int alpha=255;
    private boolean running;
    private final Runnable next=new Runnable() {
        @Override public void run() {
            if(!running || !isVisible()) return;
            invalidateSelf();
            scheduleSelf(this,SystemClock.uptimeMillis()+16);
        }
    };
    public CouiProgressDrawable(int color,float density) {
        this.density=Math.max(.1f,density);
        this.color=color;
        paint.setStrokeCap(Paint.Cap.ROUND);
    }
    @Override public void draw(Canvas c) {
        Rect b=getBounds();
        float d=Math.min(b.width(),b.height());
        if(d<=0) return;
        float stroke=Math.max(1f,d*(d/density<=22f?2.67f/18f:3.33f/26f));
        float pad=stroke/2f;
        android.graphics.RectF ring=new android.graphics.RectF(b.exactCenterX()-d/2+pad,
            b.exactCenterY()-d/2+pad,b.exactCenterX()+d/2-pad,b.exactCenterY()+d/2-pad);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setColor(color);
        paint.setAlpha(Math.round(alpha*(color>>>24)/255f*(color==CouiTokens.DARK.accent?.25f:.15f)));
        c.drawOval(ring,paint);
        paint.setAlpha(Math.round(alpha*(color>>>24)/255f));
        float cycle=(SystemClock.uptimeMillis()%1000)*360f/1000f;
        float sweep=(2f-Math.abs(180f-cycle)/180f)*60f;
        c.drawArc(ring,cycle-30f-90f,sweep,false,paint);
    }
    @Override public void start() {
        if(running) return;
        running=true;
        if(isVisible()) scheduleSelf(next,SystemClock.uptimeMillis()+16);
    }
    @Override public void stop() { running=false;unscheduleSelf(next); }
    @Override public boolean isRunning() {return running;}
    @Override public boolean setVisible(boolean visible,boolean restart) {
        boolean changed=super.setVisible(visible,restart);
        unscheduleSelf(next);
        if(visible&&running) {
            scheduleSelf(next,SystemClock.uptimeMillis()+16);
        }
        return changed;
    }
    @Override public void setAlpha(int alpha) { this.alpha=alpha;invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter filter) {paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity() {return PixelFormat.TRANSLUCENT;}
}
