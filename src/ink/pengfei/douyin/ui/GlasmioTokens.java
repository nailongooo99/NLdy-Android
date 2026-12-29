package ink.pengfei.douyin.ui;

/*
 * Android host adapter for Glasmio (NEORUAA, Apache-2.0).
 * Reference: glasmio-core/.../GlassTokens.kt, GlasmioTheme.kt,
 * docs/design/typography.md and glasmio-ui/.../GlassBottomBar.kt.
 * No application-specific styles in this contract. Keep Java View and Compose
 * consumers on the same semantic values and platform font scaling.
 */
public final class GlasmioTokens {
    private GlasmioTokens() {}

    public static final int COMPACT_RADIUS=16, REGULAR_RADIUS=26, SHEET_RADIUS=38,
            CONTROL_HEIGHT=48, ICON_BUTTON_SIZE=44, NAV_HEIGHT=64, PAGE_INSET=16,
            EXTRA_SMALL_RADIUS=8, EXTRA_LARGE_RADIUS=44, GROUP_SPACING=20, FIELD_HEIGHT=52;
    public static final int WHITE=0xFFFFFFFF, BLACK=0xFF000000;
    public static final int PROGRESS_SPOKES=8, PROGRESS_TICK_MS=125, PROGRESS_SIZE=26;
    public static final float PROGRESS_ALPHA_STEP=.08f;
    public static final int NAV_LABEL_SIZE=10, NAV_ICON_SLOT=28, NAV_LENS_INSET=4;
    public static final int NAV_ICON_INK=18;

    public static final class Palette {
        public final boolean dark;
        public final int accent,content,secondary,tertiary,container,prominentContainer,subtleStroke,
                groupedBackground,elevatedBackground,separator,destructive,gray4,gray5,
                segmentedBackground,restingLens;
        private Palette(boolean dark) {
            this.dark=dark;
            accent=dark?0xFFFF4245:0xFFFF3B30;
            content=dark?WHITE:BLACK;
            secondary=dark?0xB2EBEBF5:0x94000000;
            tertiary=dark?0x4DEBEBF5:0x4D3C3C43;
            container=dark?0x8A1C1C1E:0xA3F8F8FA;
            prominentContainer=withAlpha(accent,dark?194:214);
            subtleStroke=dark?0x2BFFFFFF:0xA3FFFFFF;
            groupedBackground=dark?BLACK:0xFFF2F2F6;
            elevatedBackground=dark?0xFF1C1C1E:WHITE;
            separator=dark?0x2BFFFFFF:0xFFE6E6E6;
            destructive=dark?0xFFFF4245:0xFFFF383C;
            gray4=dark?0xFF3A3A3C:0xFFD1D1D6;
            gray5=dark?0xFF2C2C2E:0xFFE5E5EA;
            segmentedBackground=dark?0x1FFFFFFF:0x1F767680;
            restingLens=dark?0x1AFFFFFF:0x1A000000;
        }
    }
    public static final Palette LIGHT=new Palette(false), DARK=new Palette(true);
    public static Palette palette(boolean dark) { return dark?DARK:LIGHT; }

    public static int withAlpha(int rgb,int alpha) {
        return (rgb & 0x00FFFFFF)|(Math.max(0,Math.min(255,alpha))<<24);
    }
    public static int opaque(int color) { return color|0xFF000000; }
    public static int mix(int a,int b,float p) {
        return 0xFF000000 | (GlassPolicy.blendChannel(a>>16&255,b>>16&255,p)<<16)
                | (GlassPolicy.blendChannel(a>>8&255,b>>8&255,p)<<8)
                | GlassPolicy.blendChannel(a&255,b&255,p);
    }

    /** Snap legacy surface radii to GlasmioShapes; retain small utility marks and capsules. */
    public static float corner(float requested) {
        if((Float.isNaN(requested)||Float.isInfinite(requested))||requested<0f) return COMPACT_RADIUS;
        if(requested<=8f || requested>=44f) return requested;
        int[] roles={EXTRA_SMALL_RADIUS,COMPACT_RADIUS,REGULAR_RADIUS,SHEET_RADIUS,EXTRA_LARGE_RADIUS};
        int best=roles[0];
        for(int r:roles) if(Math.abs(r-requested)<Math.abs(best-requested))best=r;
        return best;
    }

    /** Default (Large) semantic typography from docs/design/typography.md. */
    public static final class TextPreset {
        public final int size,lineHeight,weight;
        public final float tracking;
        public final boolean italic;
        private TextPreset(int size,int lineHeight,int weight,float tracking) {this(size,lineHeight,weight,tracking,false);}
        private TextPreset(int size,int lineHeight,int weight,float tracking,boolean italic) {
            this.size=size;this.lineHeight=lineHeight;this.weight=weight;this.tracking=tracking;this.italic=italic;
        }
    }
    private static final TextPreset[] REGULAR={
        new TextPreset(11,13,400,.06f),new TextPreset(12,16,400,0),
        new TextPreset(13,18,400,-.08f),new TextPreset(15,20,400,-.23f),
        new TextPreset(16,21,400,-.31f),new TextPreset(17,22,400,-.43f),
        new TextPreset(20,25,400,-.45f),new TextPreset(22,28,400,-.26f),
        new TextPreset(28,34,400,.38f),new TextPreset(34,41,400,.40f)
    };
    public static TextPreset text(float requested,boolean emphasized) {
        TextPreset nearest=REGULAR[0];
        if(!Float.isNaN(requested)) for(TextPreset v:REGULAR)
            if(Math.abs(v.size-requested)<Math.abs(nearest.size-requested)) nearest=v;
        return emphasized?new TextPreset(nearest.size,nearest.lineHeight,
                nearest.size>=22?700:nearest.size==16?591:590,nearest.tracking,nearest.size==16):nearest;
    }

    /**
     * Portable sampled renderer's max-luma stage from native-materials.md.
     * This is the documented pre-face gain and chroma correction, not an
     * implementation of the original GPU refraction pipeline.
     */
    public static int attenuate(int rgb,boolean dark,boolean large) {
        if(!dark) return opaque(rgb);
        float r=(rgb>>16&255)/255f,g=(rgb>>8&255)/255f,b=(rgb&255)/255f;
        float y=.2126f*r+.7152f*g+.0722f*b;
        float maxLuma=large?.35f:.6f;
        float gain=Math.max(0f,Math.min(1f,1f-y*(1f-maxLuma)));
        float saturation=1f+.3f*(1f-gain);
        float neutral=gain*y;
        return 0xFF000000 | (byteChannel(neutral+(gain*r-neutral)*saturation)<<16)
            | (byteChannel(neutral+(gain*g-neutral)*saturation)<<8)
            | byteChannel(neutral+(gain*b-neutral)*saturation);
    }
    private static int byteChannel(float f) {return Math.round(Math.max(0f,Math.min(1f,f))*255f);}
}
