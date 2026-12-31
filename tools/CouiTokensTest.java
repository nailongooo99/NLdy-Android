package ink.pengfei.douyin.ui;
public final class CouiTokensTest {
    private static int checks;
    private static void check(boolean pass,String label) {if(!pass)throw new AssertionError(label);checks++;}
    public static void main(String[] args) {
        CouiTokens.Palette l=CouiTokens.LIGHT,d=CouiTokens.DARK;
        check(l.accent==0xFF0080FF && d.accent==0xFF1A8CFF,"COUI primary");
        check(l.groupedBackground==0xFFF0F1F2 && d.groupedBackground==0xFF000000,"COUI grouped page");
        check(l.elevatedBackground==0xFFFFFFFF && d.elevatedBackground==0xFF1E1E1E,"COUI raised surface");
        check(l.container==0xFFFAFAFA && d.container==0xFF1E1E1E,"COUI bar fallback");
        check(l.content==0xE6000000 && d.content==0xE6FFFFFF,"COUI labelPrimary");
        check(l.secondary==0x8A000000 && d.secondary==0x8AFFFFFF,"COUI labelSecondary");
        check(CouiTokens.palette(false).segmentedIndicator==0xB2FFFFFF
                && CouiTokens.palette(true).segmentedIndicator==0x33FFFFFF,"COUI segmented selection indicator");
        check(l.separator==0x1F000000 && d.separator==0x33FFFFFF,"COUI divider");
        check(l.destructive==0xFFDB382C && d.destructive==0xFFFF6C61,"COUI error");
        check(CouiTokens.NAV_HEIGHT==56 && CouiTokens.NAV_ICON_SLOT==24 && CouiTokens.NAV_LABEL_SIZE==10,"COUI dock sizes");
        check(CouiTokens.CONTROL_HEIGHT==44 && CouiTokens.FIELD_HEIGHT==62,"COUI control sizes");
        for(int size:new int[]{10,12,13,14,15,16,18,20,24,28,32,36,48}) {
            CouiTokens.TextPreset normal=CouiTokens.text(size,false),strong=CouiTokens.text(size,true);
            check(normal.size==size && normal.lineHeight>=size && normal.weight==400,"body "+size);
            check(strong.weight>=500 && !strong.italic,"headline "+size);
        }
        check(CouiTokens.corner(Float.NaN)==12 && CouiTokens.corner(100)==100,"corner bounds");
        check(CouiTokens.corner(10)==10 && CouiTokens.corner(45)==45,"source geometry is not quantized");
        check(CouiTokens.DIALOG_RADIUS==45 && CouiTokens.DIALOG_WIDTH==360 &&
                CouiTokens.DIALOG_PADDING==24 && CouiTokens.FIELD_RADIUS==10 &&
                CouiTokens.CARD_RADIUS==24 && CouiTokens.SHEET_RADIUS==45,"dialog/sheet/card/input source dimensions");
        check(l.card==0xFFFFFFFF && d.card==0x1AFFFFFF,"card source role");
        check(l.cardPressed==0xFFE6E6E6 && d.cardPressed==0x33FFFFFF,"card pressed role");
        check(l.primaryText==0xFF0080FF && d.primaryText==0xFF5C9DFF,"primary text role");
        check(l.mask==0x33000000 && d.mask==0x99000000,"scheme-specific mask");
        check(l.dragHandle==0x29000000 && d.dragHandle==0x40FFFFFF,"bottom sheet grip");
        check(l.disabledPrimary==0x4D0080FF && d.disabledPrimary==0x4D1A8CFF,"disabled primary fill");
        check(l.disabledOnPrimary==0x8AFFFFFF && d.disabledOnPrimary==0x29FFFFFF,"disabled primary foreground");
        check(l.disabledSecondary==0x14000000 && d.disabledSecondary==0x1AFFFFFF,"disabled secondary fill");
        check(l.disabledOnSecondary==0x42000000 && d.disabledOnSecondary==0x28FFFFFF,"disabled secondary foreground");
        check(l.focusOutline==0x660080FF && d.focusOutline==0x665C9DFF,"focus outline");
        check(l.selection==0x260080FF && d.selection==0x401A8CFF,"edit text selection");
        check(l.fieldDisabled==0x19000000 && d.fieldDisabled==0x19FFFFFF,"disabled text field");
        check(l.sliderBackground==0x1F000000 && d.sliderBackground==0x33FFFFFF,"slider role");
        check(Math.abs(CouiTokens.text(28,true).lineHeight-28f*1.2245f*1.1719f)<.0001f,
                "exact COUI headline line box");
        check(Math.abs(CouiTokens.text(16,false).lineHeight-16f*1.158f*1.1719f)<.0001f,
                "exact COUI body line box");
        check(CouiTokens.text(72,true).size==72 && CouiTokens.text(18,true).weight==550,"display and headline steps");
        check(CouiTokens.withAlpha(0,999)==0xFF000000 && CouiTokens.withAlpha(0,-1)==0,"alpha bounds");
        check(CouiTokens.attenuate(-1,true,false)!=-1,"video dark contrast fallback");
        System.out.println("PASS: "+checks+" COUI source-token and fallback checks.");
    }
}
