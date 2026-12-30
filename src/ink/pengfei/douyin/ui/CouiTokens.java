package ink.pengfei.douyin.ui;

/**
 * Legacy Android View bridge for COUI 2.3.0.
 * Color roles: Colors.kt lightColorScheme/darkColorScheme; geometry:
 * COUIRoundCorner.kt, Card.kt, Button.kt, TextField.kt and FloatingNavigationBar.kt.
 * Typography follows TextStyles.kt (COUI uses the platform font, never forced italic).
 */
public final class CouiTokens {
    private CouiTokens() {}
    public static final int COMPACT_RADIUS=12, REGULAR_RADIUS=24, SHEET_RADIUS=32,
            CONTROL_HEIGHT=44, ICON_BUTTON_SIZE=40, NAV_HEIGHT=56, PAGE_INSET=16,
            EXTRA_SMALL_RADIUS=8, EXTRA_LARGE_RADIUS=32, GROUP_SPACING=16, FIELD_HEIGHT=62;
    public static final int WHITE=0xFFFFFFFF, BLACK=0xFF000000;
    public static final int PROGRESS_SIZE=26;
    public static final int NAV_LABEL_SIZE=10, NAV_ICON_SLOT=24, NAV_ICON_INK=24;
    public static final class Palette {
        public final boolean dark;
        public final int accent,content,secondary,tertiary,container,prominentContainer,subtleStroke,
                groupedBackground,elevatedBackground,separator,destructive,gray4,gray5,
                segmentedBackground,segmentedIndicator,press;
        private Palette(boolean dark) {
            this.dark=dark;
            accent=dark?0xFF1A8CFF:0xFF0080FF;
            content=dark?0xE6FFFFFF:0xE6000000;
            secondary=dark?0x8AFFFFFF:0x8A000000;
            tertiary=dark?0x4DFFFFFF:0x42000000;
            container=dark?0xFF1E1E1E:0xFFFAFAFA;
            prominentContainer=accent;
            subtleStroke=dark?0x26FFFFFF:0x26000000;
            groupedBackground=dark?BLACK:0xFFF0F1F2;
            elevatedBackground=dark?0xFF1E1E1E:WHITE;
            separator=dark?0x33FFFFFF:0x1F000000;
            destructive=dark?0xFFFF6C61:0xFFDB382C;
            gray4=dark?0xFF353535:0xFFEBEBEB;
            gray5=dark?0xFF262626:0xFFE6E6E6;
            segmentedBackground=dark?0x26FFFFFF:0x14000000;
            // COUI 2.3.0 TabRowWithContour / SegmentButton indicator, not the former dock lens.
            segmentedIndicator=dark?0x33FFFFFF:0xB2FFFFFF;
            press=dark?0x33FFFFFF:0x1F000000; // native press color (no dock lens)
        }
    }
    public static final Palette LIGHT=new Palette(false), DARK=new Palette(true);
    public static Palette palette(boolean dark) { return dark?DARK:LIGHT; }
    public static int withAlpha(int rgb,int alpha) {
        return (rgb&0x00FFFFFF)|(Math.max(0,Math.min(255,alpha))<<24);
    }
    public static int opaque(int color) { return color|0xFF000000; }
    public static int mix(int a,int b,float p) {
        return 0xFF000000 | (GlassPolicy.blendChannel(a>>16&255,b>>16&255,p)<<16)
                | (GlassPolicy.blendChannel(a>>8&255,b>>8&255,p)<<8)
                | GlassPolicy.blendChannel(a&255,b&255,p);
    }
    public static float corner(float requested) {
        if((Float.isNaN(requested)||Float.isInfinite(requested))||requested<0) return COMPACT_RADIUS;
        if(requested>=44f || requested<=4f) return requested;
        int[] roles={4,8,10,12,16,20,24,28,32};
        int best=roles[0];
        for(int r:roles) if(Math.abs(r-requested)<Math.abs(best-requested)) best=r;
        return best;
    }
    public static final class TextPreset {
        public final int size,lineHeight,weight;
        public final float tracking=0f;
        public final boolean italic=false;
        private TextPreset(int size,int lineHeight,int weight) {
            this.size=size;this.lineHeight=lineHeight;this.weight=weight;
        }
    }
    private static final int[][] TYPE={
        {10,14,500},{12,16,500},{13,18,500},{14,20,500},{15,20,500},{16,22,500},
        {18,24,550},{20,28,500},{24,34,600},{28,40,500},{32,46,600},{36,50,600},{48,56,500}};
    public static TextPreset text(float requested,boolean emphasized) {
        int[] nearest=TYPE[0];
        if(!Float.isNaN(requested)) for(int[] v:TYPE)
            if(Math.abs(v[0]-requested)<Math.abs(nearest[0]-requested)) nearest=v;
        return new TextPreset(nearest[0],nearest[1],emphasized?nearest[2]:400);
    }
    /** Bounded video-control fallback: foreground remains legible on changing video. */
    public static int attenuate(int rgb,boolean dark,boolean large) {
        if(!dark)return opaque(rgb);
        return mix(opaque(rgb),0xFF262626,large?.83f:.72f);
    }
}
