package ink.pengfei.douyin.ui;

public final class GlassPolicyTest {
    private static int checks=0;
    private static void check(boolean ok, String label) {
        if(!ok) throw new AssertionError(label);
        checks++;
    }
    public static void main(String[] args) {
        int[][] sizes={{320,480},{360,720},{412,915},{600,960},{1024,600},{220,160},{1,1}};
        for(float d:new float[]{1f,2f,3f,4f}) for(int[] s:sizes) {
            int w=(int)(s[0]*d),h=(int)(s[1]*d);
            GlassPolicy.SheetSize p=GlassPolicy.sheet(w,h,d);
            check(p.width>0 && p.width<=w,"sheet width");
            check(p.height>0 && p.height<=h,"sheet height");
            check(p.side==(s[0]>=600 && s[0]>s[1]),"wide mode");
        }
        check(GlassPolicy.sheet(360,700,1).height==462,"portrait detent");
        check(GlassPolicy.sheet(900,500,1).width==440,"wide sheet cap");
        check(GlassPolicy.sheet(600,400,1).width==300,"compact landscape preserves half of media viewport");
        check(GlassPolicy.blendChannel(255,0,.5f)==128,"blend midpoint");
        check(GlassPolicy.blendChannel(0,255,2)==255,"blend upper bound");
        check(GlassPolicy.blendChannel(0,255,-1)==0,"blend lower bound");
        check(GlassPolicy.blendChannel(30,80,Float.NaN)==30,"NaN fallback");
        check(GlassPolicy.pixel(-.5f,16)==0,"negative sample");
        check(GlassPolicy.pixel(1.5f,16)==15,"positive sample");
        check(GlassPolicy.pixel(.5f,1)==0,"one-pixel sample");
        check(GlassPolicy.sheet(200,300,Float.NaN).width==184,"invalid density fallback");
        System.out.println("PASS: "+checks+" glass geometry and colour checks.");
    }
}
