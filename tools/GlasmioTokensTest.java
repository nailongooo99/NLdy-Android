package ink.pengfei.douyin.ui;
public final class GlasmioTokensTest {
    private static int count;
    private static void check(boolean pass,String msg) {if(!pass)throw new AssertionError(msg);count++;}
    public static void main(String[] args) {
        GlasmioTokens.Palette d=GlasmioTokens.DARK,l=GlasmioTokens.LIGHT;
        check(d.groupedBackground==0xFF000000 && l.groupedBackground==0xFFF2F2F6,"group background");
        check(d.elevatedBackground==0xFF1C1C1E && l.elevatedBackground==0xFFFFFFFF,"raised surface");
        check(d.secondary==0xB2EBEBF5 && l.secondary==0x94000000,"semantic secondary");
        check(d.tertiary==0x4DEBEBF5 && l.tertiary==0x4D3C3C43,"semantic tertiary");
        check(d.container==0x8A1C1C1E && l.container==0xA3F8F8FA,"regular glass opacity");
        check(d.prominentContainer==0xC2FF4245 && l.prominentContainer==0xD6FF3B30,"prominent opacity");
        check(d.accent==0xFFFF4245 && l.accent==0xFFFF3B30,"source accent");
        check(d.restingLens==0x1AFFFFFF && l.restingLens==0x1A000000,"fallback lens");
        check(d.separator==0x2BFFFFFF && l.separator==0xFFE6E6E6,"separator");
        check(d.gray4==0xFF3A3A3C && l.gray4==0xFFD1D1D6,"system gray 4");
        check(d.gray5==0xFF2C2C2E && l.gray5==0xFFE5E5EA,"system gray 5");
        check(GlasmioTokens.SHEET_RADIUS==38 && GlasmioTokens.CONTROL_HEIGHT==48 &&
                GlasmioTokens.REGULAR_RADIUS==26 && GlasmioTokens.COMPACT_RADIUS==16,"source geometry");
        check(GlasmioTokens.NAV_HEIGHT==64 && GlasmioTokens.NAV_LENS_INSET==4,"nav geometry");
        check(GlasmioTokens.PROGRESS_SPOKES==8 && GlasmioTokens.PROGRESS_TICK_MS==125,"progress timing");
        int[][] sizes={{11,13},{12,16},{13,18},{15,20},{16,21},{17,22},{20,25},{22,28},{28,34},{34,41}};
        for(int[] pair:sizes) {
            GlasmioTokens.TextPreset p=GlasmioTokens.text(pair[0],false);
            check(p.size==pair[0] && p.lineHeight==pair[1] && p.weight==400,"semantic type "+pair[0]);
            check(GlasmioTokens.text(pair[0],true).weight==(pair[0]>=22?700:pair[0]==16?591:590),"emphasis");
        }
        check(GlasmioTokens.text(16,true).italic && !GlasmioTokens.text(16,false).italic,"source Callout emphasized variant");
        check(GlasmioTokens.corner(22)==26 && GlasmioTokens.corner(14)==16 && GlasmioTokens.corner(100)==100,"shared legacy corner roles");
        check(GlasmioTokens.text(14,false).size==13,"nearest reference size");
        check(GlasmioTokens.text(17,false).tracking==-.43f,"body tracking");
        check(GlasmioTokens.attenuate(-1,true,false)==0xFF999999,"small glass max luma");
        check(GlasmioTokens.attenuate(-1,true,true)==0xFF595959,"large glass max luma");
        check(GlasmioTokens.attenuate(0xFFFF3300,false,false)==0xFFFF3300,"light max luma identity");
        check(GlasmioTokens.attenuate(0,true,true)==0xFF000000,"black stays black");
        check(GlasmioTokens.withAlpha(0xFF000000,1000)==0xFF000000,"alpha upper bound");
        check(GlasmioTokens.withAlpha(0xFF000000,-1)==0,"alpha lower bound");
        System.out.println("PASS: "+count+" Glasmio visual token and fallback checks.");
    }
}
