package ink.pengfei.douyin.ui;

/**
 * Bounded sampled optical adapter for the Glasmio regular navigation material.
 * The source specifies 5dp frost, 1.2/1.3 saturation, dark max-luma 0.6,
 * 0.2 light fill and separate stationary/lifted lenses. This portable
 * renderer implements blur and spatial refraction, not the native GPU SDF.
 * Coordinates are in the sampled texture; the host draws the contour at full resolution.
 */
public final class DockGlassOptics {
    private DockGlassOptics() {}
    public static final float FROST_DP=5f, CAPTURE_PADDING_DP=12f, REFRACTION_DP=6f;
    public static final int MAX_SAMPLE_WIDTH=300, NORMAL_INTERVAL_MS=42,
            LOW_RAM_INTERVAL_MS=84, LIVE_INTERVAL_MS=170, LIVE_LOW_RAM_INTERVAL_MS=300;
    private static final double[] LINEAR=new double[256];
    static {
        for(int i=0;i<256;i++) {
            double s=i/255d;
            LINEAR[i]=s<=.04045?s/12.92:Math.pow((s+.055)/1.055,2.4);
        }
    }

    public static final class Plan {
        public final int width,height,pad,sourceWidth,sourceHeight,blurRadius;
        public final float scaleX,scaleY,refraction,edgeWidth;
        public Plan(int physicalWidth,int physicalHeight,float density,boolean lowRam) {
            float d=Float.isNaN(density)||Float.isInfinite(density)||density<=0?1:density;
            int w=Math.max(1,physicalWidth),h=Math.max(1,physicalHeight);
            float nominal=(lowRam?.32f:.5f)/d;
            float scale=Math.min(nominal,MAX_SAMPLE_WIDTH/(float)w);
            scale=Math.min(scale,80f/h); // bounded even on unusually tall windows.
            width=Math.max(1,Math.round(w*scale));height=Math.max(1,Math.round(h*scale));
            scaleX=width/(float)w;scaleY=height/(float)h;
            float pixelsPerDp=Math.min(scaleX,scaleY)*d;
            pad=Math.max(3,Math.min(16,(int)Math.ceil(CAPTURE_PADDING_DP*pixelsPerDp)));
            sourceWidth=width+2*pad;sourceHeight=height+2*pad;
            blurRadius=Math.max(1,Math.min(5,Math.round(FROST_DP*pixelsPerDp*.8f)));
            refraction=REFRACTION_DP*pixelsPerDp;
            edgeWidth=Math.max(1f,Math.min(height*.5f,12f*pixelsPerDp));
        }
        public int inputLength(){return sourceWidth*sourceHeight;}
        public int outputLength(){return width*height;}
    }

    public static int interval(boolean live,boolean lowRam) {
        return live?(lowRam?LIVE_LOW_RAM_INTERVAL_MS:LIVE_INTERVAL_MS):
                (lowRam?LOW_RAM_INTERVAL_MS:NORMAL_INTERVAL_MS);
    }
    static int clamp(int v,int lo,int hi){return Math.max(lo,Math.min(hi,v));}
    private static int rgb(int r,int g,int b) {
        return 0xff000000|clamp(r,0,255)<<16|clamp(g,0,255)<<8|clamp(b,0,255);
    }
    private static int channel(int c,int shift){return c>>shift&255;}
    public static double luminance(int c) {
        return .2126*LINEAR[channel(c,16)]+.7152*LINEAR[channel(c,8)]+.0722*LINEAR[channel(c,0)];
    }
    public static double contrast(int c,boolean dark) {
        double y=luminance(c);
        return dark?1.05/(y+.05):(y+.05)/.05;
    }
    private static int contrastBound(int color,boolean dark) {
        if(contrast(color,dark)>=5.5) return color;
        int anchor=dark?GlasmioTokens.BLACK:GlasmioTokens.WHITE;
        float lo=0,hi=1;
        for(int n=0;n<8;n++) {
            float mid=(lo+hi)*.5f;
            if(contrast(GlasmioTokens.mix(color,anchor,mid),dark)>=5.5)hi=mid;
            else lo=mid;
        }
        return GlasmioTokens.mix(color,anchor,hi);
    }

    /** Face transfer from source semantic values; contrast bound is Android host adaptation. */
    public static int face(int sampled,boolean dark) {
        int c=GlasmioTokens.attenuate(sampled,dark,false);
        float r=channel(c,16),g=channel(c,8),b=channel(c,0);
        float l=.2126f*r+.7152f*g+.0722f*b;
        float sat=dark?1.3f:1.2f;
        c=rgb(Math.round(l+(r-l)*sat),Math.round(l+(g-l)*sat),Math.round(l+(b-l)*sat));
        // Keep the spatial backdrop visible, rather than painting the prior opaque gradient.
        c=GlasmioTokens.mix(c,GlasmioTokens.opaque(GlasmioTokens.palette(dark).container),dark?.30f:.36f);
        if(!dark)c=GlasmioTokens.mix(c,GlasmioTokens.WHITE,.2f);
        return contrastBound(c,dark);
    }

    /** Separable box blur with clamped boundaries. Arrays are caller-owned and reused. */
    public static void blur(int[] src,int[] tmp,int[] dst,int w,int h,int radius) {
        int r=Math.max(0,Math.min(8,radius)),n=2*r+1;
        for(int y=0;y<h;y++) {
            int row=y*w,sr=0,sg=0,sb=0;
            for(int k=-r;k<=r;k++){int c=src[row+clamp(k,0,w-1)];sr+=channel(c,16);sg+=channel(c,8);sb+=channel(c,0);}
            for(int x=0;x<w;x++) {
                tmp[row+x]=rgb((sr+n/2)/n,(sg+n/2)/n,(sb+n/2)/n);
                int out=src[row+clamp(x-r,0,w-1)],in=src[row+clamp(x+r+1,0,w-1)];
                sr+=channel(in,16)-channel(out,16);sg+=channel(in,8)-channel(out,8);sb+=channel(in,0)-channel(out,0);
            }
        }
        for(int x=0;x<w;x++){
            int sr=0,sg=0,sb=0;
            for(int k=-r;k<=r;k++){int c=tmp[clamp(k,0,h-1)*w+x];sr+=channel(c,16);sg+=channel(c,8);sb+=channel(c,0);}
            for(int y=0;y<h;y++){
                dst[y*w+x]=rgb((sr+n/2)/n,(sg+n/2)/n,(sb+n/2)/n);
                int out=tmp[clamp(y-r,0,h-1)*w+x],in=tmp[clamp(y+r+1,0,h-1)*w+x];
                sr+=channel(in,16)-channel(out,16);sg+=channel(in,8)-channel(out,8);sb+=channel(in,0)-channel(out,0);
            }
        }
    }
    public static int bilinear(int[] pixels,int w,int h,float x,float y) {
        x=Math.max(0,Math.min(w-1,x));y=Math.max(0,Math.min(h-1,y));
        int ix=(int)x,iy=(int)y,ix2=Math.min(w-1,ix+1),iy2=Math.min(h-1,iy+1);
        float tx=x-ix,ty=y-iy;
        int a=pixels[iy*w+ix],b=pixels[iy*w+ix2],c=pixels[iy2*w+ix],d=pixels[iy2*w+ix2];
        return GlasmioTokens.mix(GlasmioTokens.mix(a,b,tx),GlasmioTokens.mix(c,d,tx),ty);
    }

    /** Normal of the capsule's inner edge; distortion disappears smoothly in the center. */
    public static float displacement(Plan p,float x,float y) {
        float r=Math.min(p.width,p.height)*.5f;
        if(r<=0)return 0;
        float cx=p.width>=p.height?Math.max(r,Math.min(p.width-r,x)):p.width*.5f;
        float cy=p.width>=p.height?p.height*.5f:Math.max(r,Math.min(p.height-r,y));
        float dx=x-cx,dy=y-cy;
        float len=(float)Math.sqrt(dx*dx+dy*dy);
        if(len<.001f)return 0;
        float depth=r-len;
        float u=Math.max(0,Math.min(1,1-depth/p.edgeWidth));
        return p.refraction*u*u;
    }
    /** Render one low-resolution optical texture. This changes sample coordinates, not just tint. */
    public static void render(Plan p,int[] source,int[] temp,int[] filtered,int[] output,boolean dark) {
        if(source.length!=p.inputLength()||temp.length!=source.length||filtered.length!=source.length||
                output.length!=p.outputLength())throw new IllegalArgumentException("dock buffers");
        blur(source,temp,filtered,p.sourceWidth,p.sourceHeight,p.blurRadius);
        float rad=Math.min(p.width,p.height)*.5f;
        for(int y=0;y<p.height;y++)for(int x=0;x<p.width;x++){
            float px=x+.5f,py=y+.5f;
            float cx=p.width>=p.height?Math.max(rad,Math.min(p.width-rad,px)):p.width*.5f;
            float cy=p.width>=p.height?p.height*.5f:Math.max(rad,Math.min(p.height-rad,py));
            float nx=px-cx,ny=py-cy,d=(float)Math.sqrt(nx*nx+ny*ny);
            float shift=displacement(p,px,py);
            if(d>.001f){nx/=d;ny/=d;}else{nx=ny=0;}
            float sx=x+p.pad,sy=y+p.pad;
            int inner=bilinear(filtered,p.sourceWidth,p.sourceHeight,sx-nx*shift,sy-ny*shift);
            int outside=bilinear(filtered,p.sourceWidth,p.sourceHeight,sx+nx*shift*.45f,sy+ny*shift*.45f);
            int undistorted=bilinear(filtered,p.sourceWidth,p.sourceHeight,sx,sy);
            int refracted=GlasmioTokens.mix(inner,outside,.16f);
            // Mix original-coordinate frost with the two spatial samples, as a bounded adapter.
            output[y*p.width+x]=face(GlasmioTokens.mix(refracted,undistorted,.18f),dark);
        }
    }
}
