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
        check(CouiTokens.withAlpha(0,999)==0xFF000000 && CouiTokens.withAlpha(0,-1)==0,"alpha bounds");
        check(CouiTokens.attenuate(-1,true,false)!=-1,"video dark contrast fallback");
        System.out.println("PASS: "+checks+" COUI source-token and fallback checks.");
    }
}
