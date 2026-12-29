package ink.pengfei.douyin.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.Outline;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/**
 * NLdy's Java View material. Geometry and semantic roles reference Glasmio's
 * GlassTokens.kt and docs/design-reference.md (Apache-2.0). No Compose, private
 * APIs, per-frame framebuffer capture, or Apple assets. The optical face uses
 * the already throttled video colour samples, with a conservative opaque fallback.
 */
public final class GlassMaterial extends Drawable {
    public static final int COMPACT_RADIUS = 16, REGULAR_RADIUS = 26, SHEET_RADIUS = 38;
    public static final int CONTROL_HEIGHT = 48, NAV_HEIGHT = 64, PAGE_INSET = 16;
    private final float radius, edge;
    private final boolean dark, prominent, video;
    private Bitmap softSample;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path outline = new Path();
    private final RectF rect = new RectF();
    private Shader face, rim, glint;
    private int backdropTop, backdropBottom, opacity = 255;
    private ColorFilter filter;

    public GlassMaterial(Context context, float radiusDp, boolean dark, boolean prominent, boolean video) {
        radius = Ui.dp(context, radiusDp);
        edge = Math.max(1f, context.getResources().getDisplayMetrics().density * .65f);
        this.dark = dark;
        this.prominent = prominent;
        this.video = video;
        backdropTop = backdropBottom = dark ? 0xFF1C1C1E : 0xFFF2F2F6;
    }

    /** Only opaque colour values; caller retains ownership of all sampled bitmaps. */
    public void setBackdrop(int top, int bottom) {
        if (backdropTop == top && backdropBottom == bottom) return;
        backdropTop = top;
        backdropBottom = bottom;
        rebuild(getBounds());
        invalidateSelf();
    }

    /**
     * Build a tiny, prefiltered backdrop from the existing video sample. The
     * input may be recycled by its owner immediately after this call. Never
     * sample every frame or retain the original video bitmap.
     */
    public void setFrameSample(Bitmap frame, float l, float t, float r, float b) {
        if (frame == null || frame.isRecycled() || !video) return;
        int[] pixels = new int[64];
        for (int y=0;y<8;y++) for (int x=0;x<8;x++) {
            float u=l+(r-l)*(x+.5f)/8f, v=t+(b-t)*(y+.5f)/8f;
            int sx=GlassPolicy.pixel(u, frame.getWidth()), sy=GlassPolicy.pixel(v, frame.getHeight());
            int cr=0,cg=0,cb=0;
            for (int dy=-1;dy<=1;dy++) for (int dx=-1;dx<=1;dx++) {
                int color=frame.getPixel(Math.max(0,Math.min(frame.getWidth()-1,sx+dx)),
                        Math.max(0,Math.min(frame.getHeight()-1,sy+dy)));
                cr+=Color.red(color); cg+=Color.green(color); cb+=Color.blue(color);
            }
            // Compress high luminance before blending so white controls remain readable.
            pixels[y*8+x]=Color.rgb(cr/18,cg/18,cb/18);
        }
        softSample=Bitmap.createBitmap(pixels,8,8,Bitmap.Config.ARGB_8888);
        invalidateSelf();
    }

    public void resetSample() {
        softSample=null;
        setBackdrop(dark ? 0xFF1C1C1E : 0xFFF2F2F6, dark ? 0xFF1C1C1E : 0xFFF2F2F6);
        invalidateSelf();
    }

    private static int mix(int a, int b, float t) {
        return Color.rgb(GlassPolicy.blendChannel(Color.red(a),Color.red(b),t),
                GlassPolicy.blendChannel(Color.green(a),Color.green(b),t),
                GlassPolicy.blendChannel(Color.blue(a),Color.blue(b),t));
    }

    @Override protected void onBoundsChange(Rect bounds) {
        super.onBoundsChange(bounds);
        rebuild(bounds);
    }

    private void rebuild(Rect b) {
        rect.set(b.left + edge, b.top + edge, b.right - edge, b.bottom - edge);
        outline.reset();
        if (rect.width() <= 0 || rect.height() <= 0) { face = rim = glint = null; return; }
        float r = Math.min(radius, Math.min(rect.width(), rect.height()) / 2f);
        float l = rect.left, t = rect.top, rr = rect.right, bb = rect.bottom;
        // Gentle continuous tangent transitions, clamped at capsule end caps.
        float k = r * .68f;
        outline.moveTo(l+r, t); outline.lineTo(rr-r,t);
        outline.cubicTo(rr-r+k,t,rr,t+r-k,rr,t+r);
        outline.lineTo(rr,bb-r); outline.cubicTo(rr,bb-r+k,rr-r+k,bb,rr-r,bb);
        outline.lineTo(l+r,bb); outline.cubicTo(l+r-k,bb,l,bb-r+k,l,bb-r);
        outline.lineTo(l,t+r); outline.cubicTo(l,t+r-k,l+r-k,t,l+r,t);
        outline.close();

        int base = dark ? 0xFF1C1C1E : 0xFFF8F8FA;
        // Strong tint maintains readable content even over high luminance video.
        float diffusion = dark ? .72f : .78f;
        int top = mix(backdropTop, base, diffusion);
        int bottom = mix(backdropBottom, base, diffusion);
        if (prominent) {
            top = mix(top, dark ? Color.WHITE : 0xFFD1D1D6, dark ? .24f : .45f);
            bottom = mix(bottom, dark ? Color.WHITE : 0xFFD1D1D6, dark ? .17f : .32f);
        }
        face = new LinearGradient(l,t,rr,bb, new int[]{
            mix(top,Color.WHITE,dark?.10f:.40f), top, bottom, mix(bottom,Color.BLACK,dark?.23f:.05f)
        }, new float[]{0f,.22f,.73f,1f}, Shader.TileMode.CLAMP);
        rim = new LinearGradient(l,t,rr,bb,new int[]{
            dark ? 0xA8FFFFFF : 0xFFFFFFFF, dark ? 0x20FFFFFF : 0x809999AA,
            dark ? 0x38FFFFFF : 0x40BBBBCC, dark ? 0x78FFFFFF : 0xE6FFFFFF
        },new float[]{0f,.38f,.70f,1f},Shader.TileMode.CLAMP);
        glint = new LinearGradient(l,t,l,bb, new int[]{
            dark ? 0x40FFFFFF : 0x9FFFFFFF, 0x00FFFFFF, 0x00FFFFFF,
            dark ? 0x1CFFFFFF : 0x50FFFFFF
        },new float[]{0f,.17f,.83f,1f},Shader.TileMode.CLAMP);
    }

    @Override public void draw(Canvas c) {
        if (face == null) return;
        paint.setColorFilter(filter);
        paint.setStyle(Paint.Style.FILL);
        if (softSample != null) {
            int save=c.save();
            c.clipPath(outline);
            paint.setShader(null); paint.setFilterBitmap(true); paint.setAlpha(opacity);
            c.drawBitmap(softSample,null,rect,paint);
            c.restoreToCount(save);
        }
        paint.setShader(face);
        paint.setAlpha(softSample != null ? Math.round(opacity*.79f) : opacity);
        c.drawPath(outline,paint);
        paint.setAlpha(opacity);
        paint.setShader(glint); c.drawPath(outline,paint);
        if (isPressed()) {
            paint.setShader(null); paint.setColor(dark ? 0x26FFFFFF : 0x16000000);
            paint.setAlpha(Math.round(Color.alpha(paint.getColor()) * opacity / 255f));
            c.drawPath(outline,paint);
        }
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(edge);
        paint.setShader(rim); paint.setAlpha(opacity); c.drawPath(outline,paint);
        paint.setShader(null); paint.setStyle(Paint.Style.FILL);
    }

    private boolean isPressed() {
        for (int s : getState()) if (s == android.R.attr.state_pressed) return true;
        return false;
    }
    @Override public boolean isStateful() { return true; }
    @Override protected boolean onStateChange(int[] state) { invalidateSelf(); return true; }
    @Override public void setAlpha(int value) { opacity = value; invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter value) { filter = value; invalidateSelf(); }
    @Override public void getOutline(Outline out) {
        if (!getBounds().isEmpty()) {
            out.setRoundRect(getBounds(), Math.min(radius,
                    Math.min(getBounds().width(),getBounds().height())/2f));
            out.setAlpha(opacity/255f);
        }
    }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
