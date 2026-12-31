package ink.pengfei.douyin.ui;

/**
 * Legacy Android View bridge for COUI 2.3.0.
 * Color roles: Colors.kt lightColorScheme/darkColorScheme; geometry:
 * COUIRoundCorner.kt, Card.kt, Button.kt, TextField.kt and FloatingNavigationBar.kt.
 * Typography follows TextStyles.kt (COUI uses the platform font, never forced italic).
 */
public final class CouiTokens {
    private CouiTokens() {}
    public static final int COMPACT_RADIUS=12, REGULAR_RADIUS=24, SHEET_RADIUS=45,
            CONTROL_HEIGHT=44, ICON_BUTTON_SIZE=40, NAV_HEIGHT=56, PAGE_INSET=16,
            EXTRA_SMALL_RADIUS=8, EXTRA_LARGE_RADIUS=32, GROUP_SPACING=16, FIELD_HEIGHT=62,
            FIELD_RADIUS=10, CARD_RADIUS=24, DIALOG_RADIUS=45, DIALOG_WIDTH=360,
            DIALOG_PADDING=24, BUTTON_PADDING=12, BUTTON_HEIGHT=44;
    public static final int WHITE=0xFFFFFFFF, BLACK=0xFF000000;
    public static final int PROGRESS_SIZE=26;
    public static final int NAV_LABEL_SIZE=10, NAV_ICON_SLOT=24, NAV_ICON_INK=24;
    public static final class Palette {
        public final boolean dark;
        public final int accent,content,secondary,tertiary,container,prominentContainer,subtleStroke,
                groupedBackground,elevatedBackground,separator,destructive,gray4,gray5,
                segmentedBackground,segmentedIndicator,press, primaryText, secondaryVariant,
                disabledPrimary, disabledOnPrimary, disabledSecondary, disabledOnSecondary,
                dialogButton, fieldDisabled, hint, focusOutline, selection, dragHandle, mask,
                card, cardPressed, sliderBackground, labelSecondaryVariant, labelPrimaryVariant;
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
            press=dark?0x33FFFFFF:0x1F000000;
            // Colors.kt: use the actual semantic role rather than the nearest opaque gray.
            primaryText=dark?0xFF5C9DFF:0xFF0080FF;
            secondaryVariant=dark?0x26FFFFFF:0x14000000;
            disabledPrimary=dark?0x4D1A8CFF:0x4D0080FF;
            disabledOnPrimary=dark?0x29FFFFFF:0x8AFFFFFF;
            disabledSecondary=dark?0x1AFFFFFF:0x14000000;
            disabledOnSecondary=dark?0x28FFFFFF:0x42000000;
            dialogButton=dark?0x1AFFFFFF:0x14000000;
            fieldDisabled=dark?0x19FFFFFF:0x19000000;
            hint=tertiary; // hintNeutral
            focusOutline=dark?0x665C9DFF:0x660080FF;
            selection=dark?0x401A8CFF:0x260080FF;
            dragHandle=dark?0x40FFFFFF:0x29000000;
            mask=dark?0x99000000:0x33000000;
            card=dark?0x1AFFFFFF:WHITE;
            cardPressed=dark?0x33FFFFFF:0xFFE6E6E6;
            sliderBackground=dark?0x33FFFFFF:0x1F000000;
            labelSecondaryVariant=dark?0x66FFFFFF:0x66000000;
            labelPrimaryVariant=dark?0xB8FFFFFF:0xB8000000;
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
        // Keep explicit source dimensions intact: 10dp input, 24dp card, 45dp sheet.
        // The upstream squircle clamps to the actual bounds at draw time.
        return requested;
    }
    public static final class TextPreset {
        public final int size,weight;
        public final float lineHeight;
        public final float tracking=0f;
        public final boolean italic=false;
        private TextPreset(int size,float lineHeight,int weight) {
            this.size=size;this.lineHeight=lineHeight;this.weight=weight;
        }
    }
    // TextStyles.kt: lineSpacingMultiplier × COUIFontMetricsHeight (not rounded dp/sp).
    private static final float[][] TYPE={
        {10,1.2f,500},{12,1.143f,500},{13,1.1739f,500},{14,1.2245f,500},
        {15,1.1321f,500},{16,1.158f,500},{18,1.1429f,550},{20,1.1831f,500},
        {24,1.2f,600},{28,1.2245f,500},{32,1.2322f,600},{36,1.191f,600},
        {48,1f,500},{72,1.1384f,500}};
    private static final float FONT_METRICS_HEIGHT=1.1719f;
    public static TextPreset text(float requested,boolean emphasized) {
        float[] nearest=TYPE[0];
        if(!Float.isNaN(requested)&&!Float.isInfinite(requested)) for(float[] v:TYPE)
            if(Math.abs(v[0]-requested)<Math.abs(nearest[0]-requested)) nearest=v;
        return new TextPreset((int)nearest[0],nearest[0]*nearest[1]*FONT_METRICS_HEIGHT,emphasized?(int)nearest[2]:400);
    }
    /** Bounded video-control fallback: foreground remains legible on changing video. */
    public static int attenuate(int rgb,boolean dark,boolean large) {
        if(!dark)return opaque(rgb);
        return mix(opaque(rgb),0xFF262626,large?.83f:.72f);
    }
}
